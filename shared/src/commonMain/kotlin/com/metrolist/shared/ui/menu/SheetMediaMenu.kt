@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.explicit
import com.metrolist.shared.generated.resources.show_less
import com.metrolist.shared.generated.resources.show_more
import com.metrolist.shared.ui.components.AutoPlaylistThumbnail
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.components.ExpandableText
import com.metrolist.shared.ui.components.PlayerMenuActionGroup
import com.metrolist.shared.ui.components.PlayerMenuPrimaryActions
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.components.isAutoPlaylistIcon
import com.metrolist.shared.ui.components.squareArtworkSlot
import com.metrolist.shared.ui.icons.SongStatusIcons
import com.metrolist.shared.ui.tv.tvFocusHighlight
import com.metrolist.shared.ui.utils.artistArtworkShape
import org.jetbrains.compose.resources.stringResource

@Composable
fun MediaMenuSheetContent(model: MediaMenuModel) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        AerisMediaMenuHeaderCard(model)
        model.description?.takeIf(String::isNotBlank)?.let { description ->
            ExpandableText(
                text = description,
                showMoreText = stringResource(Res.string.show_more),
                showLessText = stringResource(Res.string.show_less),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            )
        }
        if (model.primaryActions.isNotEmpty()) {
            PlayerMenuPrimaryActions(
                actions = model.primaryActions,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        model.actionGroups.forEachIndexed { index, actions ->
            if (actions.isNotEmpty()) {
                PlayerMenuActionGroup(
                    actions = actions,
                    title = model.actionGroupTitles.getOrNull(index),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** Card-style header: small caps eyebrow, title, subtitle and a white play pill on the right. */
@Composable
private fun AerisMediaMenuHeaderCard(model: MediaMenuModel) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF171717),
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                model.thumbnail.isAutoPlaylistIcon() -> {
                    AutoPlaylistThumbnail(model.thumbnail, Modifier.size(56.dp), RoundedCornerShape(8.dp))
                }

                model.thumbnail != null -> {
                    AsyncImage(
                        url = model.thumbnail,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .squareArtworkSlot(56.dp, model.thumbnailAspectRatio)
                                .clip(
                                    if (model.artistId != null) {
                                        artistArtworkShape(model.artistId)
                                    } else {
                                        RoundedCornerShape(8.dp)
                                    },
                                ),
                        contentScale = ContentScale.Crop,
                    )
                }

                model.fallbackIcon != null -> {
                    Box(
                        modifier =
                            Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF242424)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(model.fallbackIcon, contentDescription = null, modifier = Modifier.size(26.dp))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                model.eyebrow?.takeIf { it.isNotBlank() }?.let { eyebrow ->
                    Text(
                        text = eyebrow.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = Color(0xFF8A8A8A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = model.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                model.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                    Text(
                        text = model.subtitleLinks ?: AnnotatedString(subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9A9A9A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            model.headerActions.forEach { action ->
                val isPlay = action.prominent
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isPlay) Color.White else Color(0xFF2A2A2A))
                            .clickable(onClick = action.onClick)
                            .tvFocusHighlight(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (action.isLoading) {
                        ContainedLoadingIndicator(Modifier.size(22.dp), label = action.title)
                    } else {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.title,
                            tint = if (isPlay) Color.Black else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveMediaMenuHeader(
    title: String,
    subtitle: String?,
    thumbnail: String?,
    modifier: Modifier = Modifier,
    thumbnailAspectRatio: Float = 1f,
    fallbackIcon: ImageVector? = null,
    isExplicit: Boolean = false,
    artistId: String? = null,
    actions: List<MediaMenuHeaderAction> = emptyList(),
    subtitleLinks: AnnotatedString? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (thumbnail.isAutoPlaylistIcon()) {
            AutoPlaylistThumbnail(thumbnail, Modifier.size(64.dp), RoundedCornerShape(8.dp))
        } else if (thumbnail != null) {
            AsyncImage(
                url = thumbnail,
                contentDescription = null,
                modifier =
                    Modifier
                        .squareArtworkSlot(if (artistId != null) 80.dp else 64.dp, thumbnailAspectRatio)
                        .clip(if (artistId != null) artistArtworkShape(artistId) else RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
            )
        } else if (fallbackIcon != null) {
            Box(
                modifier =
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = if (artistId != null) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp),
                )
                if (isExplicit && subtitle.isNullOrBlank()) {
                    Spacer(Modifier.width(6.dp))
                    MediaMenuExplicitBadge()
                }
            }
            subtitle?.takeIf { it.isNotBlank() }?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = subtitleLinks ?: AnnotatedString(it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier
                                .weight(1f, fill = false)
                                .then(
                                    if (subtitleLinks == null) {
                                        Modifier.basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp)
                                    } else {
                                        Modifier
                                    },
                                ),
                    )
                    if (isExplicit) {
                        Spacer(Modifier.width(6.dp))
                        MediaMenuExplicitBadge()
                    }
                }
            }
        }

        if (actions.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                actions.forEach { action ->
                    when {
                        action.isToggle -> {
                            FilledTonalIconToggleButton(
                                checked = action.isChecked,
                                onCheckedChange = { action.onClick() },
                                modifier = Modifier.size(56.dp).tvFocusHighlight(CircleShape),
                                shapes = IconButtonDefaults.toggleableShapes(),
                                colors =
                                    IconButtonDefaults.filledTonalIconToggleButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        checkedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                            ) {
                                if (action.isLoading) {
                                    ContainedLoadingIndicator(Modifier.size(28.dp), label = action.contentDescription)
                                } else {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.contentDescription,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }

                        action.isPrimary -> {
                            FilledIconButton(
                                onClick = action.onClick,
                                modifier = Modifier.size(56.dp).tvFocusHighlight(RoundedCornerShape(16.dp)),
                                shapes = IconButtonDefaults.shapes(shape = RoundedCornerShape(16.dp)),
                            ) {
                                if (action.isLoading) {
                                    ContainedLoadingIndicator(Modifier.size(32.dp), label = action.contentDescription)
                                } else {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.contentDescription,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                        }

                        else -> {
                            FilledTonalIconButton(
                                onClick = action.onClick,
                                modifier = Modifier.size(56.dp).tvFocusHighlight(RoundedCornerShape(16.dp)),
                                shapes = IconButtonDefaults.shapes(shape = RoundedCornerShape(16.dp)),
                            ) {
                                if (action.isLoading) {
                                    ContainedLoadingIndicator(Modifier.size(28.dp), label = action.contentDescription)
                                } else {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.contentDescription,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MediaMenuExplicitBadge() {
    Icon(
        imageVector = SongStatusIcons.Explicit,
        contentDescription = stringResource(Res.string.explicit),
        tint = Color.Unspecified,
        modifier = Modifier.size(16.dp),
    )
}

data class MediaMenuHeaderAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val tint: Color? = null,
    val isPrimary: Boolean = false,
    val isToggle: Boolean = false,
    val isChecked: Boolean = false,
    val isLoading: Boolean = false,
)
