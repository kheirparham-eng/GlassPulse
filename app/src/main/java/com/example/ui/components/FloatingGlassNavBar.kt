package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LibraryTab
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted

@Composable
fun FloatingGlassNavBar(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    favoritesCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val navShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(
                elevation = 18.dp,
                shape = navShape,
                ambientColor = palette.primary.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.85f)
            )
            .clip(navShape)
            .background(palette.navSurface)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = 0.08f),
                        Color.Transparent,
                        palette.secondary.copy(alpha = 0.08f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.07f)
                    )
                ),
                shape = navShape
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("floating_glass_nav_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LibraryTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                GlassNavTabItem(
                    tab = tab,
                    isSelected = isSelected,
                    accentColor = palette.primary,
                    badgeCount = if (tab == LibraryTab.FAVORITES) favoritesCount else 0,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GlassNavTabItem(
    tab: LibraryTab,
    isSelected: Boolean,
    accentColor: Color,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "navIconScale"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) accentColor else TextMuted,
        animationSpec = tween(220),
        label = "navContentColor"
    )
    val pillBg by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(220),
        label = "navPillBg"
    )
    val pillBorder by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = 0.40f) else Color.Transparent,
        animationSpec = tween(220),
        label = "navPillBorder"
    )

    val icon: ImageVector = when (tab) {
        LibraryTab.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
        LibraryTab.ALBUMS -> if (isSelected) Icons.Filled.Album else Icons.Outlined.Album
        LibraryTab.PLAYLISTS -> Icons.AutoMirrored.Filled.QueueMusic
        LibraryTab.FAVORITES -> if (isSelected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    }

    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(pillBg)
            .border(1.dp, pillBorder, RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .testTag("nav_tab_${tab.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = contentColor,
                    modifier = Modifier
                        .size(21.dp)
                        .scale(iconScale)
                )
                if (badgeCount > 0 && !isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accentColor)
                    )
                }
            }
            Text(
                text = tab.label,
                color = contentColor,
                fontSize = 10.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
