/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Profile screen for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §3 (colour roles), §4 (typography),
 * §5 (spacing) and §9.3 (tappable rows), plus the Stitch reference render this screen reproduces:
 * a brand bar, one identity card, two statistics tiles and a grouped destination list.
 *
 * ## Account-less by design
 *
 * The profile is **local**: `Settings.shared.localProfileName` and `localProfileAvatar` (a
 * base64 JPEG) are ordinary string preferences, written by the same DataStore as every other
 * setting. `Settings.exportBackupSettings()` exports every registered preference, so both travel
 * inside the existing backup file — the "Backup & import" row below is the whole "move my
 * account to another phone" story. No server, no credentials, no sign-up.
 *
 * YouTube Music sign-in stays available but optional, offered only as a plain row.
 * `AuthManager` is read here, never written.
 *
 * ## The reference card, minus the parts this app cannot source
 *
 * The reference identity card shows a handle, an e-mail address, a "HI-RES" badge and a join
 * date. None of those exist in this app: there is no handle column, no verified-audio flag and no
 * account creation date. Rather than invent them, the card renders only what the app really
 * stores — the display name, the `LOCAL` badge for an on-device profile, and the one secondary
 * line it can back with data (the signed-in e-mail, or the local-account caption).
 *
 * ## Monochrome, and no glass
 *
 * The whole destination resolves the app's neutral palette — the same one the collection screen
 * uses — so every Material control here reads black, white and grey from the shared colour scheme
 * rather than a screen-local one. No surface on this screen refracts a backdrop either:
 * liquid glass is reserved for the mini player, which the shell draws outside this subtree and
 * therefore keeps. Cards and tiles are opaque tonal fills with no rim — the fill alone separates
 * them from the page, exactly like the collection screen.
 *
 * The accent is deliberately monochrome. The reference uses a lavender accent, but this screen
 * stays inside the neutral ramp: the primary action and the badge are the `inverse_surface` /
 * `inverse_on_surface` pair, so the card reads as light-on-dark without introducing a colour that
 * exists nowhere else in the app.
 *
 * ## Statistics
 *
 * Both tiles read the real history database through [historyStatisticsTotals] and
 * [historyTimeBuckets]; nothing is sampled, estimated or cached across launches:
 *
 * - **Listening time** is `HistoryTotals.playTimeMs`, the sum of measured playback. Only events
 *   with `playTimeKnown` contribute, so imported legacy history that never recorded a duration
 *   does not inflate it.
 * - **Streak** is derived from the daily `%Y-%m-%d` buckets by walking back from today. A day
 *   without a single play breaks the run, and a run that ended yesterday still counts — a streak
 *   is not broken until a whole day has been missed.
 *
 * While either query is in flight the tile shows an em dash instead of a zero, because "0 hours"
 * and "not loaded yet" are different statements.
 *
 * ## Navigation
 *
 * This screen installs no navigation of its own. Every destination is reached through a
 * caller-supplied callback, so the caller decides what "Settings" or "Backup" means.
 *
 * ## Logout
 *
 * Logout is offered **only** when the caller supplies [onLogout], and it is a plain callback:
 * this screen never calls `AuthManager.clearAllCredentials()` itself. That is deliberate. The
 * verified logout flow in this app is not a simple state clear — it clears credentials and then
 * relaunches the app with `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK`
 * (`MetrolistApp.kt:952-964`). A screen that called the API directly would leave the app running
 * with a half-reset session. Making logout the caller's responsibility keeps that decision —
 * and that process restart — outside a presentation component.
 */

package com.metrolist.android.ui.aeris.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.ui.aeris.components.AerisArtwork
import com.metrolist.android.ui.component.AdaptiveModalBottomSheet
import com.metrolist.android.ui.component.tabContentTopPadding
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisSpacing
import com.metrolist.android.ui.theme.aeris.aerisSheetRecess
import com.metrolist.shared.ui.components.ModalSheetMotion
import com.metrolist.shared.ui.components.ModalSheetState as SheetState
import com.metrolist.shared.ui.components.rememberModalSheetState
import com.metrolist.shared.auth.AuthManager
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.historyChanges
import com.metrolist.shared.db.historyStatisticsTotals
import com.metrolist.shared.db.historyTimeBuckets
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.account_user_icon
import com.metrolist.shared.generated.resources.aeris_change_photo
import com.metrolist.shared.generated.resources.aeris_developer
import com.metrolist.shared.generated.resources.aeris_developer_desc
import com.metrolist.shared.generated.resources.aeris_edit_name_subtitle
import com.metrolist.shared.generated.resources.aeris_edit_name_title
import com.metrolist.shared.generated.resources.aeris_edit_profile
import com.metrolist.shared.generated.resources.aeris_listener
import com.metrolist.shared.generated.resources.aeris_listening_streak
import com.metrolist.shared.generated.resources.aeris_local_account_desc
import com.metrolist.shared.generated.resources.aeris_local_badge
import com.metrolist.shared.generated.resources.aeris_local_name_memory
import com.metrolist.shared.generated.resources.aeris_local_offline_profile
import com.metrolist.shared.generated.resources.aeris_move_account_desc
import com.metrolist.shared.generated.resources.aeris_name_counter
import com.metrolist.shared.generated.resources.aeris_profile_name_helper
import com.metrolist.shared.generated.resources.aeris_profile_name_label
import com.metrolist.shared.generated.resources.aeris_save_changes
import com.metrolist.shared.generated.resources.aeris_settings_account_audio
import com.metrolist.shared.generated.resources.aeris_settings_section
import com.metrolist.shared.generated.resources.aeris_stat_days
import com.metrolist.shared.generated.resources.aeris_stat_hours
import com.metrolist.shared.generated.resources.aeris_stat_minutes
import com.metrolist.shared.generated.resources.aeris_youtube_optional
import com.metrolist.shared.generated.resources.app_name
import com.metrolist.shared.generated.resources.backup_restore_title
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.clear
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.logo
import com.metrolist.shared.generated.resources.logout
import com.metrolist.shared.generated.resources.menu_history
import com.metrolist.shared.generated.resources.search
import com.metrolist.shared.generated.resources.statistics
import com.metrolist.shared.generated.resources.total_time_listening
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import kotlin.math.min
import kotlin.time.Clock

/** Edge length of the profile avatar inside the hero card. */
private val AerisProfileAvatarSize = 88.dp

/** Edge length of the avatar in the brand bar. */
private val AerisProfileBarAvatarSize = 36.dp

/** Edge length of the brand logo tile. */
private val AerisProfileLogoTileSize = 36.dp

/** Diameter of the camera badge pinned to the hero avatar. */
private val AerisProfileCameraBadgeSize = 28.dp

/** Minimum height of a tappable row, matching the 48dp accessibility floor with room to spare. */
private val AerisProfileRowMinHeight = 56.dp

/** Height of the primary action pill. */
private val AerisProfileActionHeight = 44.dp

/**
 * Fixed height of a statistics tile.
 *
 * Pinned rather than intrinsic: both tiles hold one glyph, one figure and a two-line caption, so a
 * fixed height keeps them the same size while their captions differ in length.
 */
private val AerisProfileStatTileHeight = 140.dp

/** Edge length of the square icon tile that opens a destination row. */
private val AerisProfileRowIconTile = 36.dp

/** Maximum length of a display name, matching the rename sheet's counter. */
private const val AERIS_PROFILE_NAME_MAX_LENGTH = 24

/** Stored avatar edge. 256px JPEG is ~15 KB, so the base64 copy stays small inside the backup. */
private const val AERIS_PROFILE_AVATAR_PIXELS = 256

/** Milliseconds in one hour, used to turn measured playback into whole hours. */
private const val MILLIS_PER_HOUR = 3_600_000L

/** Milliseconds in one minute, the fallback unit for a library with under an hour of playback. */
private const val MILLIS_PER_MINUTE = 60_000L

/** Shown in a statistics tile while its query is still running. */
private const val AERIS_PROFILE_STAT_PLACEHOLDER = "—"

/**
 * The Aeris Profile screen: a local, account-less identity, two real listening statistics and the
 * app's own destinations.
 *
 * The brand bar sits outside the scroll so it never slides under the status bar; the rest of the
 * screen scrolls unconditionally, because the identity card plus the row list can exceed a short
 * landscape viewport and a conditional scroll would silently clip it.
 *
 * @param onSignIn Invoked from the optional "Sign in to YouTube Music" row.
 * @param onNavigateToSearch Opens the existing Search tab from the brand bar.
 * @param onNavigateToBackup Opens the existing Backup & import page — the way this profile and
 *   its library move to another device.
 * @param onLogout Invoked when "Log out" is pressed. When `null` the action is not rendered at
 *   all, so a caller that has no safe logout flow simply does not offer one.
 * @param authManager Source of the optional YouTube Music session. Defaults to a new
 *   [AuthManager], which reads straight through to the persisted settings.
 * @param modifier Layout modifier applied to the screen root.
 */
@Composable
fun AerisProfileScreen(
    onSignIn: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToAbout: () -> Unit = {},
    onLogout: (() -> Unit)? = null,
    authManager: AuthManager = AuthManager(),
    modifier: Modifier = Modifier,
) {
    AerisProfileScreenContent(
        onSignIn = onSignIn,
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToStatistics = onNavigateToStatistics,
        onNavigateToHistory = onNavigateToHistory,
        onNavigateToBackup = onNavigateToBackup,
        onNavigateToAbout = onNavigateToAbout,
        onLogout = onLogout,
        authManager = authManager,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AerisProfileScreenContent(
    onSignIn: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onLogout: (() -> Unit)?,
    authManager: AuthManager,
    modifier: Modifier = Modifier,
) {
    // Reading these inside composition subscribes to the underlying snapshot state, so the
    // screen re-composes by itself when the profile or the session changes.
    val settings = Settings.shared
    val isLoggedIn = authManager.isLoggedIn
    val localName = settings.localProfileName
    val localAvatar = settings.localProfileAvatar
    val accountName = authManager.accountName
    val accountEmail = authManager.accountEmail
    val accountThumbnail = authManager.accountThumbnail

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editingName by remember { mutableStateOf(false) }

    // The sheet's state lives here rather than inside the dialog so the page can watch it move.
    //
    // The recess has to follow the sheet's *target*, not the `editingName` flag. Dismissing by
    // tapping the scrim, dragging down or pressing back goes through the sheet's `hide()`, which
    // only reports back once its spring has fully settled — measured at roughly 730 ms after the
    // sheet had already left the screen. Keying the recess off `editingName` alone left the page
    // frozen at the recessed size for that whole tail before it began returning, which is the delay.
    // `targetValue` flips the instant a hide *begins*, so the page returns *with* the sheet.
    //
    // The motion is the shared sheet spring rather than the theme's expressive one: on a
    // full-width panel the expressive overshoot reads as a wobble.
    val renameSheetState = rememberModalSheetState(spatialSpec = ModalSheetMotion.smooth())

    // The sheet's own buttons close it through the sheet's animation, so the panel slides down
    // instead of the dialog simply vanishing. `onDismissRequest` must *not* do this: it is called
    // after the sheet has already hidden, and hiding again would be a redundant second animation.
    val dismissRenameSheet: () -> Unit = {
        scope.launch {
            renameSheetState.hide()
            editingName = false
        }
    }

    val database = koinInject<MusicDatabase>()
    var listeningMs by remember(database) { mutableStateOf<Long?>(null) }
    var streakDays by remember(database) { mutableStateOf<Int?>(null) }

    LaunchedEffect(database) {
        // Both tiles want the whole library, so the window is open-ended instead of a rolling
        // period: the figure only grows as more music is played, and "today" never shifts the
        // range out from under it.
        database.historyChanges().collectLatest {
            try {
                val totals = database.historyStatisticsTotals(0L, Long.MAX_VALUE)
                val daily = database.historyTimeBuckets(0L, Long.MAX_VALUE, hourly = false, localTime = true)
                listeningMs = totals.playTimeMs
                streakDays = listeningStreak(daily.map { it.bucket })
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // A read failure leaves the tiles on their placeholder rather than showing a zero
                // that would claim the user has never listened to anything.
                listeningMs = null
                streakDays = null
            }
        }
    }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                scope.launch {
                    val encoded = withContext(Dispatchers.IO) { encodeProfileAvatar(context, uri) }
                    if (encoded != null) settings.localProfileAvatar = encoded
                }
            }
        }

    val thumbnailUrl = accountThumbnail.takeIf { isLoggedIn && it.isNotBlank() }
    val displayName = localName.ifBlank { accountName.takeIf { isLoggedIn }.orEmpty() }
    // The `LOCAL` badge follows the *source* of the identity on screen, not the mere presence of
    // a session: a signed-in account whose name or photo was overridden on this device is still
    // showing on-device data, and says so.
    val showsLocalBadge = localName.isNotBlank() || localAvatar.isNotBlank() || !isLoggedIn
    // Only data the app really stores, and only the line that matches the identity on screen: the
    // on-device caption whenever the card is showing local data, otherwise the signed-in address.
    // A session that stored no address gets no second line at all rather than an invented one. The
    // reference render's handle, HI-RES flag and join date have no column here.
    val secondaryLine =
        when {
            showsLocalBadge -> stringResource(Res.string.aeris_local_account_desc)
            else -> accountEmail.takeIf { it.isNotBlank() }
        }

    val hoursLabel = stringResource(Res.string.aeris_stat_hours)
    val minutesLabel = stringResource(Res.string.aeris_stat_minutes)
    val daysLabel = stringResource(Res.string.aeris_stat_days)

    val listeningStat =
        listeningMs?.let { ms ->
            val hours = ms / MILLIS_PER_HOUR
            if (hours > 0) {
                formatStatValue(hours) to hoursLabel
            } else {
                formatStatValue(ms / MILLIS_PER_MINUTE) to minutesLabel
            }
        }
    val streakStat = streakDays?.let { formatStatValue(it.toLong()) to daysLabel }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                // No background of its own: the opaque black canvas the shell paints behind the
                // scaffold is the page, and the tonal fills below sit directly on it.
                .padding(top = tabContentTopPadding())
                // The rename sheet lifts off this page, so the page is pushed back while it is
                // open. The shell's dock and mini player are drawn outside this subtree and stay
                // put, which is what makes the page read as receding behind them.
                //
                // Keyed on the sheet's *target* rather than just `editingName`: the moment a
                // dismissal starts, the target leaves Hidden and the page begins returning
                // alongside the sheet instead of waiting out the sheet's settle tail.
                .aerisSheetRecess(editingName && renameSheetState.targetValue != SheetValue.Hidden),
    ) {
        AerisProfileBrandBar(
            avatarBase64 = localAvatar,
            thumbnailUrl = thumbnailUrl,
            name = displayName,
            onSearch = onNavigateToSearch,
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AerisSpacing.gutter),
        ) {
            AerisProfileHeroCard(
                name = displayName,
                secondaryLine = secondaryLine,
                showLocalBadge = showsLocalBadge,
                avatarBase64 = localAvatar,
                thumbnailUrl = thumbnailUrl,
                onPickPhoto = { picker.launch("image/*") },
                onEditName = { editingName = true },
            )

            Spacer(Modifier.height(AerisSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AerisSpacing.sm),
            ) {
                AerisProfileStatTile(
                    icon = MetrolistIcons.Outlined.Schedule,
                    value = listeningStat?.first ?: AERIS_PROFILE_STAT_PLACEHOLDER,
                    unit = listeningStat?.second,
                    label = stringResource(Res.string.total_time_listening),
                    modifier = Modifier.weight(1f),
                )
                AerisProfileStatTile(
                    icon = MetrolistIcons.Outlined.LocalFireDepartment,
                    value = streakStat?.first ?: AERIS_PROFILE_STAT_PLACEHOLDER,
                    unit = streakStat?.second,
                    label = stringResource(Res.string.aeris_listening_streak),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(AerisSpacing.lg))

            Text(
                text = stringResource(Res.string.aeris_settings_section).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(start = AerisSpacing.xs, bottom = AerisSpacing.sm),
            )

            AerisProfileCardGroup {
                AerisProfileRow(
                    icon = MetrolistIcons.Outlined.Settings,
                    label = stringResource(Res.string.aeris_settings_account_audio),
                    onClick = onNavigateToSettings,
                )
                AerisProfileRow(
                    icon = MetrolistIcons.Outlined.Code,
                    label = stringResource(Res.string.aeris_developer),
                    description = stringResource(Res.string.aeris_developer_desc),
                    onClick = onNavigateToAbout,
                )
                AerisProfileRow(
                    icon = MetrolistIcons.Outlined.CloudUpload,
                    label = stringResource(Res.string.backup_restore_title),
                    description = stringResource(Res.string.aeris_move_account_desc),
                    onClick = onNavigateToBackup,
                )
                AerisProfileRow(
                    icon = MetrolistIcons.Outlined.History,
                    label = stringResource(Res.string.menu_history),
                    onClick = onNavigateToHistory,
                )
                AerisProfileRow(
                    icon = MetrolistIcons.Outlined.BarChart,
                    label = stringResource(Res.string.statistics),
                    onClick = onNavigateToStatistics,
                )
                if (!isLoggedIn) {
                    AerisProfileRow(
                        icon = MetrolistIcons.Outlined.AccountCircle,
                        label = stringResource(Res.string.aeris_youtube_optional),
                        onClick = onSignIn,
                    )
                }
                if (isLoggedIn && onLogout != null) {
                    AerisProfileRow(
                        icon = MetrolistIcons.Outlined.AccountCircle,
                        label = stringResource(Res.string.logout),
                        destructive = true,
                        onClick = onLogout,
                    )
                }
            }

            Spacer(Modifier.height(LocalMiniPlayerBottomInset.current + AerisSpacing.xl))
        }
    }

    if (editingName) {
        AerisProfileNameDialog(
            sheetState = renameSheetState,
            initialName = localName,
            // Called by the sheet itself once it has finished hiding (scrim tap, drag, back).
            // The sheet has already animated out by this point, so this only retires the dialog.
            onDismissRequest = { editingName = false },
            // Called by the sheet's own Batal/X controls, which need to animate the sheet down.
            onDismiss = dismissRenameSheet,
            onSave = {
                settings.localProfileName = it
                dismissRenameSheet()
            },
        )
    }
}

/**
 * The brand bar: logo tile, wordmark, search and the profile avatar.
 *
 * The reference also carries a notification bell. This app has no notification destination, so
 * the bell is not rendered: every control here goes somewhere real.
 *
 * The avatar is decorative — the identity card below already offers the photo picker — so it is
 * drawn as an image rather than wrapped in a control that would announce a tap it does not have.
 */
@Composable
private fun AerisProfileBrandBar(
    avatarBase64: String,
    thumbnailUrl: String?,
    name: String,
    onSearch: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AerisSpacing.gutter)
                .padding(top = AerisSpacing.sm, bottom = AerisSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(AerisProfileLogoTileSize)
                    .clip(AerisComponentShapes.ThumbnailSmall)
                    .background(MaterialTheme.colorScheme.inverseSurface),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(Res.drawable.logo),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.inverseOnSurface),
                modifier = Modifier.size(AerisProfileLogoTileSize - 14.dp),
            )
        }

        Spacer(Modifier.width(AerisSpacing.sm + 2.dp))

        Text(
            text = stringResource(Res.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )

        AerisProfileBarIconButton(
            icon = MetrolistIcons.Outlined.Search,
            contentDescription = stringResource(Res.string.search),
            onClick = onSearch,
        )

        Spacer(Modifier.width(AerisSpacing.xs))

        AerisProfileAvatar(
            avatarBase64 = avatarBase64,
            thumbnailUrl = thumbnailUrl,
            name = name,
            size = AerisProfileBarAvatarSize,
        )
    }
}

/**
 * A borderless icon button for the brand bar.
 *
 * Kept local to this screen rather than added to `AerisIconButton`: that component documents a
 * 44dp floor and the `on_surface` / `on_surface_variant` roles, and this bar needs the same
 * contract without pulling the shared file into a redesign it was not written for.
 */
@Composable
private fun AerisProfileBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * The identity card: avatar, name, the local badge and the secondary line, over a full-width
 * primary action.
 *
 * A blank name falls back to a generic listener label rather than rendering an empty line or an
 * invented name. [secondaryLine] is `null` when the app has nothing real to say — a signed-in
 * session with no stored e-mail address — and the line is then omitted instead of being filled
 * with a caption that would contradict the session. The avatar is a photo-picker target with a
 * camera badge, and the labelled pill is the discoverable path to renaming — the two edits the
 * local profile actually supports.
 */
@Composable
private fun AerisProfileHeroCard(
    name: String,
    secondaryLine: String?,
    showLocalBadge: Boolean,
    avatarBase64: String,
    thumbnailUrl: String?,
    onPickPhoto: () -> Unit,
    onEditName: () -> Unit,
) {
    val displayName = name.ifBlank { stringResource(Res.string.aeris_listener) }

    AerisProfileCardGroup {
        Column(modifier = Modifier.padding(AerisSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Box(
                        modifier =
                            Modifier
                                .size(AerisProfileAvatarSize)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onPickPhoto),
                        contentAlignment = Alignment.Center,
                    ) {
                        AerisProfileAvatar(
                            avatarBase64 = avatarBase64,
                            thumbnailUrl = thumbnailUrl,
                            name = displayName,
                            size = AerisProfileAvatarSize,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(AerisProfileCameraBadgeSize)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.inverseSurface)
                                .clickable(role = Role.Button, onClick = onPickPhoto),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.PhotoCamera,
                            contentDescription = stringResource(Res.string.aeris_change_photo),
                            tint = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                Spacer(Modifier.width(AerisSpacing.md))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (showLocalBadge) {
                        Spacer(Modifier.height(AerisSpacing.sm))
                        Box(
                            modifier =
                                Modifier
                                    .clip(AerisComponentShapes.Pill)
                                    .background(MaterialTheme.colorScheme.inverseSurface)
                                    .padding(horizontal = AerisSpacing.sm, vertical = 3.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.aeris_local_badge),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                            )
                        }
                    }

                    Spacer(Modifier.height(AerisSpacing.xs + 2.dp))

                    if (secondaryLine != null) {
                        Text(
                            text = secondaryLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(AerisSpacing.md + 2.dp))

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(AerisProfileActionHeight)
                        .clip(AerisComponentShapes.Pill)
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .clickable(role = Role.Button, onClick = onEditName),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(AerisSpacing.sm))
                Text(
                    text = stringResource(Res.string.aeris_edit_profile),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        }
    }
}

/**
 * One statistics tile: a glyph, a figure with its unit, and a caption.
 *
 * [unit] is `null` only while the figure is [AERIS_PROFILE_STAT_PLACEHOLDER], so the tile never
 * pairs a dash with a unit it cannot justify.
 */
@Composable
private fun AerisProfileStatTile(
    icon: ImageVector,
    value: String,
    unit: String?,
    label: String,
    modifier: Modifier = Modifier,
) {
    AerisProfileCardGroup(modifier = modifier.height(AerisProfileStatTileHeight)) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(AerisSpacing.md),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alignByBaseline(),
                )
                if (unit != null) {
                    Spacer(Modifier.width(AerisSpacing.xs))
                    Text(
                        text = unit,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }

            Spacer(Modifier.height(AerisSpacing.xs))

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Rounded card that stacks [AerisProfileRow]s, or any other content, on an opaque tonal fill.
 *
 * No rim and no glass: the monochrome scheme's `surfaceContainer` step is what separates the card
 * from the black page, exactly like the collection screen's tiles. Liquid glass is reserved for the
 * mini player, so this card never samples a backdrop.
 */
@Composable
private fun AerisProfileCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = AerisComponentShapes.Card
    Column(
        modifier =
            modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
        content = content,
    )
}

/**
 * The profile picture at [size], preferring the locally stored photo, then the signed-in
 * thumbnail, then the initial of the display name.
 *
 * Draws nothing interactive: call sites that want a tap target wrap it themselves, which keeps
 * this composable usable in the decorative brand bar as well.
 */
@Composable
private fun AerisProfileAvatar(
    avatarBase64: String,
    thumbnailUrl: String?,
    name: String,
    size: Dp,
) {
    val avatar = remember(avatarBase64) { decodeProfileAvatar(avatarBase64) }
    val contentDescription = stringResource(Res.string.account_user_icon)

    when {
        avatar != null -> {
            Image(
                bitmap = avatar,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
            )
        }

        thumbnailUrl != null -> {
            AerisArtwork(
                url = thumbnailUrl,
                contentDescription = contentDescription,
                size = size,
                shape = CircleShape,
            )
        }

        else -> {
            Box(
                modifier =
                    Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name.take(1).uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AerisProfileNameDialog(
    sheetState: SheetState,
    initialName: String,
    onDismissRequest: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initialName.take(AERIS_PROFILE_NAME_MAX_LENGTH)) }
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFF2F2F2))

    AdaptiveModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = if (LocalIsTv.current) 328.dp else BottomSheetDefaults.SheetMaxWidth,
        shape = AerisComponentShapes.BottomSheet,
        containerColor = Color(0xFF141414),
        dragHandle = {
            Box(
                modifier =
                    Modifier
                        .padding(vertical = 12.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF3A3A3A)),
            )
        },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 23.dp)
                    .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF242424)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color(0xFFF2F2F2),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.aeris_edit_name_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFFFFFF),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(Res.string.aeris_edit_name_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFADADAD),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F1F1F)),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Close,
                        contentDescription = stringResource(Res.string.close),
                        modifier = Modifier.size(18.dp),
                        tint = Color(0xFFE1E1E1),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF161616))
                        .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF242424)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Person,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color(0xFFE1E1E1),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(Res.string.aeris_local_offline_profile),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF2F2F2),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(Res.string.aeris_local_name_memory),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFADADAD),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.aeris_profile_name_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFF2F2F2),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(Res.string.aeris_name_counter, value.length),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF8A8A8A),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1C1C1C))
                        .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it.take(AERIS_PROFILE_NAME_MAX_LENGTH) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = textStyle,
                    cursorBrush = SolidColor(Color(0xFFF2F2F2)),
                )
                if (value.isNotEmpty()) {
                    IconButton(onClick = { value = "" }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = MetrolistIcons.Filled.Clear,
                            contentDescription = stringResource(Res.string.clear),
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFF8A8A8A),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = Color(0xFF8A8A8A),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.aeris_profile_name_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFAAAAAA),
                )
            }

            Spacer(Modifier.height(24.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF171717),
                            contentColor = Color(0xFFE1E1E1),
                        ),
                    // No rim: the tonal fill is what separates this control from the sheet, the
                    // same rule the collection screen follows.
                    border = null,
                ) {
                    Text(stringResource(Res.string.cancel))
                }
                Button(
                    onClick = { onSave(value.trim()) },
                    modifier =
                        Modifier
                            .weight(2f)
                            .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFFFFF),
                            contentColor = Color(0xFF000000),
                        ),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.aeris_save_changes))
                }
            }
        }
    }
}

/**
 * One tappable destination row: icon tile, label, optional description and a chevron.
 *
 * Marked [Role.Button] rather than left as a bare clickable so assistive technology announces an
 * actionable control instead of an anonymous tap target. The icon is decorative
 * (`contentDescription = null`) because the adjacent label already names the destination.
 */
@Composable
private fun AerisProfileRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    description: String? = null,
    destructive: Boolean = false,
) {
    val labelColor =
        if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = AerisProfileRowMinHeight)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = AerisSpacing.md, vertical = AerisSpacing.sm + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(AerisProfileRowIconTile)
                    .clip(AerisComponentShapes.ThumbnailSmall)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(Modifier.width(AerisSpacing.sm + 4.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(AerisSpacing.sm))

        Icon(
            imageVector = MetrolistIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Consecutive days with at least one play, counted back from today.
 *
 * A run that stopped yesterday still counts: a streak only breaks once a whole day has passed
 * without a play. A run that stopped earlier, or a library with no playable days, returns `0`.
 */
private fun listeningStreak(buckets: List<String>): Int {
    val days =
        buckets
            .mapNotNull { bucket -> runCatching { LocalDate.parse(bucket) }.getOrNull() }
            .toSet()
    if (days.isEmpty()) return 0

    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    var cursor = if (today in days) today else today.minus(1, DateTimeUnit.DAY)
    var streak = 0
    while (cursor in days) {
        streak += 1
        cursor = cursor.minus(1, DateTimeUnit.DAY)
    }
    return streak
}

/** Groups thousands so a long listening total stays readable at tile size. */
private fun formatStatValue(value: Long): String = NumberFormat.getIntegerInstance().format(value)

/**
 * Centre-crops, downscales and JPEG-encodes the picked image into base64. Returns `null` for
 * anything that fails to decode, so a bad file simply leaves the current avatar untouched.
 */
private fun encodeProfileAvatar(
    context: Context,
    uri: Uri,
): String? =
    runCatching {
        val bytes =
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@runCatching null
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
        val side = min(decoded.width, decoded.height).coerceAtLeast(1)
        val square =
            Bitmap.createBitmap(
                decoded,
                (decoded.width - side) / 2,
                (decoded.height - side) / 2,
                side,
                side,
            )
        val scaled = Bitmap.createScaledBitmap(square, AERIS_PROFILE_AVATAR_PIXELS, AERIS_PROFILE_AVATAR_PIXELS, true)
        val out = ByteArrayOutputStream()
        check(scaled.compress(Bitmap.CompressFormat.JPEG, 82, out))
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()

private fun decodeProfileAvatar(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}
