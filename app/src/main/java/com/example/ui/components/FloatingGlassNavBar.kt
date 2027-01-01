package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LibraryTab
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.bounceClickable

@Composable
fun FloatingGlassNavBar(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    favoritesCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val navShape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(
                elevation = 20.dp,
                shape = navShape,
                ambientColor = palette.primary.copy(alpha = 0.30f),
                spotColor = Color.Black.copy(alpha = 0.88f)
            )
            .clip(navShape)
            .background(palette.navSurface)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = 0.10f),
                        Color.Transparent,
                        palette.secondary.copy(alpha = 0.10f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.06f)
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
                    secondaryAccent = palette.secondary,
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
    secondaryAccent: Color,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "navIconScale"
    )
    val iconLift by animateDpAsState(
        targetValue = if (isSelected) (-1.5).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "navIconLift"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) accentColor else TextMuted,
        animationSpec = tween(220),
        label = "navContentColor"
    )
    val pillBg by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = 0.20f) else Color.Transparent,
        animationSpec = tween(220),
        label = "navPillBg"
    )
    val pillBorder by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = 0.48f) else Color.Transparent,
        animationSpec = tween(220),
        label = "navPillBorder"
    )

    val iconRes = when (tab) {
        LibraryTab.HOME -> if (isSelected) R.drawable.ic_glass_home_filled else R.drawable.ic_glass_home_outlined
        LibraryTab.ALBUMS -> if (isSelected) R.drawable.ic_glass_albums_filled else R.drawable.ic_glass_albums_outlined
        LibraryTab.PLAYLISTS -> if (isSelected) R.drawable.ic_glass_playlists_filled else R.drawable.ic_glass_playlists_outlined
        LibraryTab.FAVORITES -> if (isSelected) R.drawable.ic_glass_heart_filled else R.drawable.ic_glass_heart_outlined
    }

    Box(
        modifier = modifier
            .height(52.dp)
            .bounceClickable(targetScale = 0.90f, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(pillBg)
            .then(
                if (isSelected) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.16f),
                                secondaryAccent.copy(alpha = 0.06f)
                            )
                        )
                    )
                } else Modifier
            )
            .border(1.dp, pillBorder, RoundedCornerShape(24.dp))
            .testTag("nav_tab_${tab.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(modifier = Modifier.offset(y = iconLift)) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = tab.label,
                    tint = contentColor,
                    modifier = Modifier
                        .size(21.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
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
