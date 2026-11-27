package com.metrolist.shared.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.ui.tv.tvFocusHighlight

data class PlayerMenuAction(
    val icon: ImageVector,
    val title: String,
    val description: String? = null,
    val enabled: Boolean = true,
    val selected: Boolean? = null,
    val prominent: Boolean = false,
    val onLongClick: (() -> Unit)? = null,
    val isLoading: Boolean = false,
    /** Trailing chip, e.g. the "Permanen" tag on destructive rows. */
    val badge: String? = null,
    val onClick: () -> Unit,
)

private val MenuCardColor = Color(0xFF171717)
private val MenuDividerColor = Color(0xFF242424)
private val MenuIconColor = Color(0xFFD8D8D8)
private val MenuSecondaryColor = Color(0xFF8A8A8A)
private val MenuChevronColor = Color(0xFF5A5A5A)
private val MenuBadgeColor = Color(0xFF2A2A2A)
private val MenuBadgeTextColor = Color(0xFFE6E6E6)

@Composable
fun PlayerMenuActionGroup(
    actions: List<PlayerMenuAction>,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    if (actions.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        title?.takeIf { it.isNotBlank() }?.let { heading ->
            Text(
                text = heading.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = MenuSecondaryColor,
                modifier = Modifier.padding(start = 12.dp, bottom = 10.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MenuCardColor,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                actions.forEachIndexed { index, action ->
                    if (index > 0) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MenuDividerColor,
                            modifier = Modifier.padding(start = 52.dp),
                        )
                    }
                    PlayerMenuActionRow(action)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerMenuActionRow(action: PlayerMenuAction) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .animateContentSize()
                .alpha(if (action.enabled) 1f else 0.6f)
                .tvFocusHighlight(shape)
                .navigationPopupSource(shape)
                .then(
                    if (action.enabled) {
                        if (action.onLongClick != null) {
                            Modifier.combinedClickable(onClick = action.onClick, onLongClick = { action.onLongClick.invoke() })
                        } else {
                            Modifier.clickable(onClick = action.onClick)
                        }
                    } else {
                        Modifier
                    },
                ).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerMenuActionIcon(action, Modifier.size(22.dp), tint = MenuIconColor)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = action.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            action.description?.let { description ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MenuSecondaryColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val badge = action.badge
        when {
            badge != null -> {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MenuBadgeColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MenuBadgeTextColor,
                    )
                }
            }

            action.description != null -> {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = MetrolistIcons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MenuChevronColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerMenuPrimaryActions(
    actions: List<PlayerMenuAction>,
    modifier: Modifier = Modifier,
) {
    if (actions.isEmpty()) return

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        actions.forEachIndexed { index, action ->
            val shape =
                when {
                    actions.size == 1 -> RoundedCornerShape(20.dp)
                    index == 0 -> RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                    index == actions.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 28.dp, bottomEnd = 28.dp)
                    else -> RoundedCornerShape(6.dp)
                }
            Surface(
                shape = shape,
                color = MenuCardColor,
                contentColor = Color.White,
                modifier =
                    Modifier
                        .weight(1f)
                        .height(84.dp)
                        .semantics { role = Role.Button }
                        .tvFocusHighlight(shape)
                        .navigationPopupSource(shape)
                        .clip(shape)
                        .then(
                            if (action.enabled) {
                                if (action.onLongClick != null) {
                                    Modifier.combinedClickable(
                                        onClick = action.onClick,
                                        onLongClick = {
                                            action.onLongClick.invoke()
                                        },
                                    )
                                } else {
                                    Modifier.clickable(onClick = action.onClick)
                                }
                            } else {
                                Modifier
                            },
                        ),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    PlayerMenuActionIcon(action, Modifier.size(24.dp), tint = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = action.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFF2F2F2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerMenuActionIcon(
    action: PlayerMenuAction,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    if (action.isLoading) {
        ContainedLoadingIndicator(modifier)
    } else {
        Icon(action.icon, contentDescription = null, tint = tint, modifier = modifier)
    }
}
