package com.stride.stepcounter.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stride.stepcounter.AppContainer
import com.stride.stepcounter.ui.history.HistoryScreen
import com.stride.stepcounter.ui.history.HistoryViewModel
import com.stride.stepcounter.ui.home.HomeScreen
import com.stride.stepcounter.ui.home.HomeViewModel
import com.stride.stepcounter.ui.settings.SettingsScreen
import com.stride.stepcounter.ui.settings.SettingsViewModel
import com.stride.stepcounter.ui.statistics.StatisticsScreen
import com.stride.stepcounter.ui.statistics.StatisticsViewModel

enum class StrideDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    STATISTICS("Statistics", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    HISTORY("History", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    SETTINGS("Settings", Icons.Rounded.Tune, Icons.Outlined.Tune)
}

/**
 * Helper that combines Scaffold's system-bar-aware [PaddingValues] with a screen's
 * visual content margins without ever double-applying system bar insets.
 */
@Composable
fun rememberScreenContentPadding(
    scaffoldPadding: PaddingValues,
    horizontal: androidx.compose.ui.unit.Dp = 20.dp,
    top: androidx.compose.ui.unit.Dp = 16.dp,
    bottom: androidx.compose.ui.unit.Dp = 24.dp
): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = scaffoldPadding.calculateStartPadding(layoutDirection) + horizontal,
        end = scaffoldPadding.calculateEndPadding(layoutDirection) + horizontal,
        top = scaffoldPadding.calculateTopPadding() + top,
        bottom = scaffoldPadding.calculateBottomPadding() + bottom
    )
}

@Composable
fun StrideAppRoot(
    appContainer: AppContainer,
    onRequestActivityPermission: () -> Unit
) {
    var currentTab by rememberSaveable { mutableStateOf(StrideDestination.HOME) }
    val context = LocalContext.current

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(appContainer.stepRepository, appContainer.stepSensorTracker)
    )
    val statisticsViewModel: StatisticsViewModel = viewModel(
        factory = StatisticsViewModel.Factory(appContainer.stepRepository)
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.Factory(appContainer.stepRepository)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            context = context,
            repository = appContainer.stepRepository,
            sensorTracker = appContainer.stepSensorTracker
        )
    )

    // Single source of truth for insets:
    // - Top + Horizontal come from WindowInsets.safeDrawing (status bar, cutouts, landscape side nav bars).
    // - Bottom is handled inside StrideBottomBar (navigationBars + bottom displayCutout), which Scaffold
    //   automatically measures and exposes in `innerPadding.calculateBottomPadding()`.
    //   This avoids jumping the bottom bar above the soft keyboard (IME) and prevents double padding.
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        ),
        bottomBar = {
            StrideBottomBar(
                current = currentTab,
                onSelect = { currentTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Mark Scaffold insets as consumed so nested composables never double-pad.
                .consumeWindowInsets(innerPadding)
        ) {
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(durationMillis = 210),
                label = "tabTransition"
            ) { tab ->
                when (tab) {
                    StrideDestination.HOME -> HomeScreen(
                        viewModel = homeViewModel,
                        contentPadding = innerPadding,
                        onRequestActivityPermission = onRequestActivityPermission,
                        onOpenStatistics = { currentTab = StrideDestination.STATISTICS }
                    )
                    StrideDestination.STATISTICS -> StatisticsScreen(
                        viewModel = statisticsViewModel,
                        contentPadding = innerPadding
                    )
                    StrideDestination.HISTORY -> HistoryScreen(
                        viewModel = historyViewModel,
                        contentPadding = innerPadding
                    )
                    StrideDestination.SETTINGS -> SettingsScreen(
                        viewModel = settingsViewModel,
                        contentPadding = innerPadding,
                        onRequestActivityPermission = onRequestActivityPermission
                    )
                }
            }

            // Soft opaque status-bar backing so scrolled cards/text never collide with clock & battery icons.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(innerPadding.calculateTopPadding())
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                    .align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun StrideBottomBar(
    current: StrideDestination,
    onSelect: (StrideDestination) -> Unit
) {
    // Exclude IME so the bottom bar stays anchored above the system Back/Home/Recents bar
    // or gesture pill instead of jumping above the keyboard.
    val bottomBarInsets = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    // Outer Surface extends seamlessly behind the transparent system navigation area.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(bottomBarInsets)
        ) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StrideDestination.entries.forEach { destination ->
                    val selected = destination == current
                    val tint = if (selected) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(destination) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = destination.label,
                                tint = if (selected) MaterialTheme.colorScheme.primary else tint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = destination.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = tint
                        )
                    }
                }
            }
        }
    }
}
