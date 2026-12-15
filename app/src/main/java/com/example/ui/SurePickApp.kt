package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.OddsFormat
import com.example.ui.components.CustomerCareSheet
import com.example.ui.components.TipDetailSheet
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayTipsScreen
import com.example.ui.screens.VipPackagesScreen
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.IceText
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfMidnight
import com.example.ui.theme.TurfOutline
import com.example.ui.theme.TurfSurface

const val ROUTE_TODAY = "today"
const val ROUTE_VIP = "vip"
const val ROUTE_RESULTS = "results"
const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navTabs = listOf(
    NavTab(ROUTE_TODAY, R.string.nav_today, Icons.Filled.Today, Icons.Outlined.Today),
    NavTab(ROUTE_VIP, R.string.nav_vip, Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium),
    NavTab(ROUTE_RESULTS, R.string.nav_results, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    NavTab(ROUTE_SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurePickApp(
    viewModel: SurePickViewModel,
    requestedRoute: String? = null,
    onConsumeRequestedRoute: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_TODAY
    var isCustomerCareOpen by rememberSaveable { mutableStateOf(false) }

    if (uiState.selectedTip != null) {
        BackHandler { viewModel.closeTipDetail() }
    } else if (isCustomerCareOpen) {
        BackHandler { isCustomerCareOpen = false }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(requestedRoute) {
        if (requestedRoute == ROUTE_VIP) {
            viewModel.openVipFilter(null)
            navigateToTab(ROUTE_VIP)
            onConsumeRequestedRoute()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = TurfMidnight,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = TurfSurface,
                        titleContentColor = IceText
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = EmeraldContainer,
                                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "DAILY EDGE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { isCustomerCareOpen = true },
                            modifier = Modifier.testTag("top_customer_care_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SupportAgent,
                                contentDescription = stringResource(R.string.customer_care_title),
                                tint = EmeraldBright,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Surface(
                            onClick = { viewModel.toggleOddsFormat() },
                            modifier = Modifier.testTag("toggle_odds_format_button"),
                            shape = RoundedCornerShape(99.dp),
                            color = TurfCard,
                            border = BorderStroke(1.dp, TurfOutline)
                        ) {
                            Text(
                                text = if (uiState.oddsFormat == OddsFormat.DECIMAL) "DEC" else "US",
                                style = MaterialTheme.typography.labelMedium,
                                color = IceText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { viewModel.refresh() },
                            modifier = Modifier.testTag("top_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.refresh_picks),
                                tint = EmeraldBright,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = TurfSurface,
                        contentColor = IceText
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                icon = {
                                    TabIcon(
                                        tab = tab,
                                        selected = selected
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldBright,
                                    selectedTextColor = EmeraldBright,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = MutedSlate,
                                    unselectedTextColor = MutedSlate
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = TurfSurface,
                        contentColor = IceText
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                                icon = {
                                    TabIcon(
                                        tab = tab,
                                        selected = selected
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldBright,
                                    selectedTextColor = EmeraldBright,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = MutedSlate,
                                    unselectedTextColor = MutedSlate
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_TODAY,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_TODAY) {
                        TodayTipsScreen(
                            state = uiState,
                            onMarketFilterSelected = viewModel::setMarketFilter,
                            onTierFilterSelected = viewModel::setTierFilter,
                            onWeekDaySelected = viewModel::setWeekDayFilter,
                            onLeagueSelected = viewModel::setLeagueFilter,
                            onRefresh = viewModel::refresh,
                            onTipClick = viewModel::openTipDetail,
                            onSelectCardMarket = viewModel::selectCardMarket,
                            onOpenCustomerCare = { isCustomerCareOpen = true },
                            onOpenVipPackage = { pkgType ->
                                viewModel.openVipFilter(pkgType)
                                navigateToTab(ROUTE_VIP)
                            }
                        )
                    }
                    composable(ROUTE_VIP) {
                        VipPackagesScreen(
                            state = uiState,
                            onSelectFilter = viewModel::selectVipFilter,
                            onRegeneratePackage = viewModel::regenerateVipPackage,
                            onLegClick = viewModel::openTipDetailById,
                            onRefreshSlate = viewModel::refresh,
                            onOpenCustomerCare = { isCustomerCareOpen = true },
                            onToggleVipAlerts = viewModel::setVipNotificationsEnabled,
                            onSendVipAlertNow = { viewModel.sendDailyVipAlertNow(context) }
                        )
                    }
                    composable(ROUTE_RESULTS) {
                        ResultsScreen(
                            state = uiState,
                            onTipClick = viewModel::openTipDetail
                        )
                    }
                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            state = uiState,
                            onOddsFormatSelected = viewModel::setOddsFormat,
                            onDefaultMarketSelected = viewModel::setDefaultMarket,
                            onToggleVipAlerts = viewModel::setVipNotificationsEnabled,
                            onRefreshSlate = viewModel::refresh,
                            onClearCacheAndResync = viewModel::clearCacheAndResync
                        )
                    }
                }
            }

            uiState.selectedTip?.let { tip ->
                TipDetailSheet(
                    tip = tip,
                    initialMarket = uiState.activeMarketFor(tip),
                    oddsFormat = uiState.oddsFormat,
                    onDismiss = viewModel::closeTipDetail
                )
            }

            if (isCustomerCareOpen) {
                CustomerCareSheet(
                    onDismiss = { isCustomerCareOpen = false }
                )
            }
        }
    }
}

@Composable
private fun TabIcon(
    tab: NavTab,
    selected: Boolean
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
}
