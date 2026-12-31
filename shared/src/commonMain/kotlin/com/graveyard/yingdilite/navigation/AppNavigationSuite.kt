package com.graveyard.yingdilite.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation3.runtime.NavKey
import com.graveyard.core.designsystem.icons.AppIcon

data class TopLevelDestination(
    val key: NavKey,
    val label: String,
    /** 未选中时显示的线性图标。 */
    val icon: AppIcon,
    /** 选中时显示的填充图标；只有单一版本的图标可省略，默认与 [icon] 相同。 */
    val selectedIcon: AppIcon = icon,
)

/**
 * 在场景装饰器中使用的 M3 Expressive 自适应导航组件：
 * - 窄屏竖屏（[NavigationSuiteType.ShortNavigationBarCompact]）：图标在上、等宽分布的 [ShortNavigationBar]；
 * - 横屏或中等宽度（[NavigationSuiteType.ShortNavigationBarMedium]）：图标在左、居中紧凑分布的 [ShortNavigationBar]；
 * - 宽屏/平板/桌面（[NavigationSuiteType.WideNavigationRailCollapsed]）：默认折叠态 [WideNavigationRail]，
 *   避免挤压双栏/三栏阅读正文宽度。
 */
@Composable
fun AppNavigationSuite(
    currentKey: NavKey,
    destinations: List<TopLevelDestination>,
    onNavigate: (NavKey) -> Unit,
    layoutType: NavigationSuiteType,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = colorScheme.surfaceContainer

    when (layoutType) {
        NavigationSuiteType.ShortNavigationBarCompact,
        NavigationSuiteType.ShortNavigationBarMedium,
        NavigationSuiteType.NavigationBar,
        -> {
            val isMediumHorizontal = layoutType == NavigationSuiteType.ShortNavigationBarMedium
            val arrangement = if (isMediumHorizontal) {
                ShortNavigationBarArrangement.Centered
            } else {
                ShortNavigationBarArrangement.EqualWeight
            }
            val iconPosition = if (isMediumHorizontal) {
                NavigationItemIconPosition.Start
            } else {
                NavigationItemIconPosition.Top
            }
            val itemColors = ShortNavigationBarItemDefaults.colors()

            ShortNavigationBar(
                modifier = modifier,
                containerColor = containerColor,
                arrangement = arrangement,
            ) {
                destinations.forEach { destination ->
                    val selected = destination.key == currentKey
                    ShortNavigationBarItem(
                        selected = selected,
                        onClick = { onNavigate(destination.key) },
                        icon = { DestinationIcon(destination = destination, selected = selected) },
                        label = { DestinationLabel(label = destination.label) },
                        iconPosition = iconPosition,
                        colors = itemColors,
                    )
                }
            }
        }

        NavigationSuiteType.WideNavigationRailCollapsed,
        NavigationSuiteType.WideNavigationRailExpanded,
        NavigationSuiteType.NavigationRail,
        NavigationSuiteType.NavigationDrawer,
        -> {
            val railExpanded = (layoutType == NavigationSuiteType.WideNavigationRailExpanded) ||
                (layoutType == NavigationSuiteType.NavigationDrawer)
            val targetValue = if (railExpanded) {
                WideNavigationRailValue.Expanded
            } else {
                WideNavigationRailValue.Collapsed
            }
            val railState = rememberWideNavigationRailState(initialValue = targetValue)
            LaunchedEffect(targetValue) {
                if (railState.targetValue != targetValue) {
                    railState.snapTo(targetValue)
                }
            }
            val itemColors = WideNavigationRailItemDefaults.colors()

            WideNavigationRail(
                modifier = modifier,
                state = railState,
                colors = WideNavigationRailDefaults.colors(
                    containerColor = containerColor,
                ),
            ) {
                destinations.forEach { destination ->
                    val selected = destination.key == currentKey
                    WideNavigationRailItem(
                        selected = selected,
                        onClick = { onNavigate(destination.key) },
                        icon = { DestinationIcon(destination = destination, selected = selected) },
                        label = { DestinationLabel(label = destination.label) },
                        railExpanded = railExpanded,
                        iconPosition = WideNavigationRailItemDefaults.iconPositionFor(railExpanded),
                        colors = itemColors,
                    )
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun DestinationIcon(
    destination: TopLevelDestination,
    selected: Boolean,
) {
    Icon(
        imageVector = (if (selected) destination.selectedIcon else destination.icon).imageVector,
        contentDescription = destination.label,
    )
}

@Composable
private fun DestinationLabel(label: String) {
    Text(
        text = label,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
