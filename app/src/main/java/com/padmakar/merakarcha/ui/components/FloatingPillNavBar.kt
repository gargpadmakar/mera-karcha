package com.padmakar.merakarcha.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.theme.MotionTokens
import com.padmakar.merakarcha.ui.viewmodel.AppTab

@Composable
fun FloatingPillNavBar(
    selectedTab: AppTab,
    isAddSheetOpen: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val haptics = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(pillShape)
                .background(colors.surfaceNav)
                .border(1.dp, colors.cardBorderBrush, pillShape)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NavPillItem(
                label = stringResource(R.string.nav_home),
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                selected = selectedTab == AppTab.HOME,
                testTag = "nav_home",
                onClick = { onSelectTab(AppTab.HOME) },
                modifier = Modifier.weight(1f)
            )
            NavPillItem(
                label = stringResource(R.string.nav_stats),
                selectedIcon = Icons.Rounded.PieChart,
                unselectedIcon = Icons.Outlined.PieChart,
                selected = selectedTab == AppTab.STATS,
                testTag = "nav_stats",
                onClick = { onSelectTab(AppTab.STATS) },
                modifier = Modifier.weight(1f)
            )

            // Center morphing "+" orb button
            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = when {
                    fabPressed -> 0.90f
                    isAddSheetOpen -> 1.06f
                    else -> 1f
                },
                animationSpec = MotionTokens.BouncySpring,
                label = "fab_scale"
            )
            val fabRotation by animateFloatAsState(
                targetValue = if (isAddSheetOpen) 45f else 0f,
                animationSpec = MotionTokens.BouncySpring,
                label = "fab_rotation"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(52.dp)
                    .graphicsLayer {
                        scaleX = fabScale
                        scaleY = fabScale
                    }
                    .clip(CircleShape)
                    .background(colors.accentGradient)
                    .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = null
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAddClick()
                    }
                    .testTag("fab_add_expense"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_add_expense),
                    tint = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { rotationZ = fabRotation }
                )
            }

            NavPillItem(
                label = stringResource(R.string.nav_search),
                selectedIcon = Icons.Rounded.Search,
                unselectedIcon = Icons.Outlined.Search,
                selected = selectedTab == AppTab.SEARCH,
                testTag = "nav_search",
                onClick = { onSelectTab(AppTab.SEARCH) },
                modifier = Modifier.weight(1f)
            )
            NavPillItem(
                label = stringResource(R.string.nav_settings),
                selectedIcon = Icons.Rounded.Tune,
                unselectedIcon = Icons.Outlined.Tune,
                selected = selectedTab == AppTab.SETTINGS,
                testTag = "nav_settings",
                onClick = { onSelectTab(AppTab.SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavPillItem(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val iconColor by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.textMuted,
        label = "nav_icon_tint"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 20.dp else 0.dp,
        animationSpec = MotionTokens.DpIndicatorSpring,
        label = "nav_indicator_width"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = iconColor,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .width(indicatorWidth.coerceAtLeast(0.dp))
                .height(3.dp)
                .clip(CircleShape)
                .background(colors.accentGradient)
        )
    }
}

@Composable
fun AdaptiveSideNavRail(
    selectedTab: AppTab,
    isAddSheetOpen: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val haptics = LocalHapticFeedback.current
    val railShape = RoundedCornerShape(32.dp)

    val fabInteraction = remember { MutableInteractionSource() }
    val fabPressed by fabInteraction.collectIsPressedAsState()
    val fabScale by animateFloatAsState(
        targetValue = when {
            fabPressed -> 0.90f
            isAddSheetOpen -> 1.06f
            else -> 1f
        },
        animationSpec = MotionTokens.BouncySpring,
        label = "rail_fab_scale"
    )
    val fabRotation by animateFloatAsState(
        targetValue = if (isAddSheetOpen) 45f else 0f,
        animationSpec = MotionTokens.BouncySpring,
        label = "rail_fab_rotation"
    )

    Column(
        modifier = modifier
            .padding(start = 16.dp, top = 16.dp, bottom = 16.dp)
            .width(84.dp)
            .clip(railShape)
            .background(colors.surfaceNav)
            .border(1.dp, colors.cardBorderBrush, railShape)
            .padding(vertical = 18.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .graphicsLayer {
                    scaleX = fabScale
                    scaleY = fabScale
                }
                .clip(CircleShape)
                .background(colors.accentGradient)
                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .clickable(
                    interactionSource = fabInteraction,
                    indication = null
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAddClick()
                }
                .testTag("rail_fab_add_expense"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_expense),
                tint = Color.White,
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer { rotationZ = fabRotation }
            )
        }

        NavPillItem(
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Rounded.Home,
            unselectedIcon = Icons.Outlined.Home,
            selected = selectedTab == AppTab.HOME,
            testTag = "rail_nav_home",
            onClick = { onSelectTab(AppTab.HOME) },
            modifier = Modifier.fillMaxWidth()
        )
        NavPillItem(
            label = stringResource(R.string.nav_stats),
            selectedIcon = Icons.Rounded.PieChart,
            unselectedIcon = Icons.Outlined.PieChart,
            selected = selectedTab == AppTab.STATS,
            testTag = "rail_nav_stats",
            onClick = { onSelectTab(AppTab.STATS) },
            modifier = Modifier.fillMaxWidth()
        )
        NavPillItem(
            label = stringResource(R.string.nav_search),
            selectedIcon = Icons.Rounded.Search,
            unselectedIcon = Icons.Outlined.Search,
            selected = selectedTab == AppTab.SEARCH,
            testTag = "rail_nav_search",
            onClick = { onSelectTab(AppTab.SEARCH) },
            modifier = Modifier.fillMaxWidth()
        )
        NavPillItem(
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Rounded.Tune,
            unselectedIcon = Icons.Outlined.Tune,
            selected = selectedTab == AppTab.SETTINGS,
            testTag = "rail_nav_settings",
            onClick = { onSelectTab(AppTab.SETTINGS) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
