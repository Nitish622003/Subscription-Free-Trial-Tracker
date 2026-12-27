package com.app.myapplication.ui.shell

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.app.myapplication.R
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppFab
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppSnackbar
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.theme.StitchType
import com.app.myapplication.ui.localized
import com.app.myapplication.ui.screens.AddEditScreen
import com.app.myapplication.ui.screens.BillingScreen
import com.app.myapplication.ui.screens.CalendarScreen
import com.app.myapplication.ui.screens.CancelledScreen
import com.app.myapplication.ui.screens.DetailScreen
import com.app.myapplication.ui.screens.DraftsScreen
import com.app.myapplication.ui.screens.ForgotPasswordScreen
import com.app.myapplication.ui.screens.HomeScreen
import com.app.myapplication.ui.screens.InsightsScreen
import com.app.myapplication.ui.screens.PaywallScreen
import com.app.myapplication.ui.screens.SettingsAccountScreen
import com.app.myapplication.ui.screens.SettingsAlertsScreen
import com.app.myapplication.ui.screens.SettingsAppearanceScreen
import com.app.myapplication.ui.screens.SettingsBackupScreen
import com.app.myapplication.ui.screens.SettingsDefaultsScreen
import com.app.myapplication.ui.screens.SettingsNotificationsScreen
import com.app.myapplication.ui.screens.SettingsPremiumScreen
import com.app.myapplication.ui.screens.SettingsPrivacyScreen
import com.app.myapplication.ui.screens.SettingsScreen
import com.app.myapplication.ui.screens.SettingsSecurityScreen
import com.app.myapplication.ui.screens.SignInScreen
import com.app.myapplication.ui.screens.SignUpScreen
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.spatialEnter
import com.app.myapplication.ui.theme.spatialExit
import com.app.myapplication.ui.theme.toColor

internal enum class TopTab(@get:StringRes val labelRes: Int, val icon: ImageVector, val route: Any) {
    HOME(R.string.home_title, Ms.Autorenew, HomeRoute),
    INSIGHTS(R.string.insights_route, Ms.BarChart, InsightsRoute),
    CALENDAR(R.string.calendar_route, Ms.CalendarMonth, CalendarRoute),
    SETTINGS(R.string.settings_title, Ms.Settings, SettingsRoute)
}

internal fun currentTopTab(route: Any?): TopTab? = when (route) {
    HomeRoute -> TopTab.HOME
    InsightsRoute -> TopTab.INSIGHTS
    CalendarRoute -> TopTab.CALENDAR
    SettingsRoute, SettingsAccountRoute, SettingsPremiumRoute, SettingsSecurityRoute,
    SettingsAppearanceRoute, SettingsDefaultsRoute, SettingsNotificationsRoute,
    SettingsBackupRoute, SettingsAlertsRoute, SettingsPrivacyRoute -> TopTab.SETTINGS
    else -> null
}

/**
 * Root shell: one Material 3 [Scaffold] owns the status-bar inset, the adaptive
 * navigation (compact bottom bar, medium rail, expanded rail + detail pane), the FAB and
 * the snackbar host. Screens migrated in Layer 3 receive a content area that is already
 * inset-correct.
 */
@Composable
fun RenewalApp(
    vm: AppViewModel = viewModel(),
    deepLinkItemId: Long? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute: Any? = backStack?.resolveRoute()
    val spec = currentRoute?.destinationSpec()
    val reduced = RenewalTheme.reducedMotion

    val onboarded by vm.settings.onboardingDone
        .collectAsStateWithLifecycle<Boolean?>(initialValue = null)
    var frozenStart by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(onboarded) {
        if (frozenStart == null && onboarded != null) {
            frozenStart = if (onboarded == true) HomeRoute else SignInRoute
        }
    }

    var selectedDetailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var handledDeepLink by remember { mutableStateOf<Long?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()
    val messageText = message?.localized()
    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        val text = messageText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = text, duration = SnackbarDuration.Short)
        vm.clearMessage()
    }

    val undoPrompt by vm.undoPrompt.collectAsStateWithLifecycle()
    val undoName = undoPrompt?.name.orEmpty()
    val undoCount = undoPrompt?.count ?: 1
    val deletedMessage = if (undoCount > 1) stringResource(R.string.undo_bulk_deleted_message, undoCount)
    else stringResource(R.string.deleted_item_message, undoName)
    val markedPaidMessage = if (undoCount > 1) stringResource(R.string.undo_bulk_paid_message, undoCount)
    else stringResource(R.string.marked_paid_message, undoName)
    val cancelledMessage = if (undoCount > 1) stringResource(R.string.undo_bulk_cancelled_message, undoCount)
    else stringResource(R.string.cancelled_item_message, undoName)
    val pausedMessage = if (undoCount > 1) stringResource(R.string.undo_bulk_paused_message, undoCount)
    else stringResource(R.string.paused_item_message, undoName)
    val undoMessage = when (undoPrompt?.kind) {
        AppViewModel.UndoKind.DELETED -> deletedMessage
        AppViewModel.UndoKind.MARKED_PAID -> markedPaidMessage
        AppViewModel.UndoKind.CANCELLED -> cancelledMessage
        AppViewModel.UndoKind.PAUSED -> pausedMessage
        null -> ""
    }
    val undoLabel = stringResource(R.string.undo_action)
    LaunchedEffect(undoPrompt?.kind, undoPrompt?.name, undoPrompt?.restore?.id, undoPrompt?.count, undoPrompt?.paymentRecordIds) {
        val prompt = undoPrompt ?: return@LaunchedEffect
        if (undoMessage.isBlank()) return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(
            message = undoMessage,
            actionLabel = undoLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) vm.undo() else vm.dismissUndo()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RenewalTheme.colors.background.toColor())
    ) {
        if (frozenStart == null) return@Box
        val startDestination = frozenStart ?: HomeRoute
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val width = maxWidth
            val useRail = useNavigationRail(width)
            val twoPane = useTwoPane(width)
            val topLevel = spec?.topLevel == true
            val tab = currentTopTab(currentRoute)
            val isListDetailRoute = spec?.paneBehavior == PaneBehavior.LIST_DETAIL
            val showDetailPane = twoPane && selectedDetailId != null && isListDetailRoute
            val density = LocalDensity.current
            val imeOpen = WindowInsets.ime.getBottom(density) > WindowInsets.navigationBars.getBottom(density)
            val showBottomBar = showBottomNavigation(width, topLevel) && !imeOpen
            val showFab = spec?.showsAddAction == true && !imeOpen
            val detailId = selectedDetailId
            val paneWidth = detailPaneWidth(width)
            val homeOwnsChrome = currentRoute == HomeRoute
            val screenOwnsStatusBar = homeOwnsChrome ||
                currentRoute == SignInRoute ||
                currentRoute == SignUpRoute ||
                currentRoute == ForgotRoute ||
                currentRoute is DetailRoute
            val goTopLevel: (TopTab) -> Unit = { next ->
                selectedDetailId = null
                nav.navigateTopLevel(next.route)
            }
            // Home hosts its own Material 3 Scaffold (compact pinned top app bar + search
            // overlay), so the shell hands it the shared navigation bar, FAB and snackbar
            // instead of duplicating chrome around it.
            val homeBottomBar: @Composable () -> Unit = {
                if (showBottomBar) {
                    AppNavigationBar(current = tab, onSelect = goTopLevel)
                }
            }
            val homeFab: @Composable () -> Unit = {
                if (showFab) {
                    AppFab(
                        onClick = { nav.navigate(AddRoute) },
                        icon = AppIcons.Plus,
                        contentDescription = stringResource(R.string.add_item_desc),
                        compact = true
                    )
                }
            }
            val homeSnackbar: @Composable () -> Unit = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(horizontal = Spacing.md)
                ) { data -> AppSnackbar(data) }
            }

            LaunchedEffect(deepLinkItemId, twoPane, onboarded, frozenStart) {
                val id = deepLinkItemId
                if (id == null || id == 0L) {
                    handledDeepLink = null
                    return@LaunchedEffect
                }
                if (frozenStart == null || onboarded != true || handledDeepLink == id) return@LaunchedEffect
                handledDeepLink = id
                if (twoPane) {
                    nav.navigateTopLevel(HomeRoute)
                    selectedDetailId = id
                } else {
                    nav.navigate(DetailRoute(id))
                }
                onDeepLinkConsumed()
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (!screenOwnsStatusBar) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(Stitch.canvas)
                                .windowInsetsTopHeight(WindowInsets.statusBars)
                        )
                    }
                },
                bottomBar = {
                    if (showBottomBar && !homeOwnsChrome) {
                        AppNavigationBar(current = tab, onSelect = goTopLevel)
                    }
                },
                floatingActionButton = {
                    if (showFab && !homeOwnsChrome) {
                        AppFab(
                            onClick = { nav.navigate(AddRoute) },
                            icon = AppIcons.Plus,
                            contentDescription = stringResource(R.string.add_item_desc),
                            modifier = if (showBottomBar) Modifier else Modifier.navigationBarsPadding()
                        )
                    }
                },
                snackbarHost = {
                    if (!homeOwnsChrome) {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .then(if (showBottomBar) Modifier else Modifier.navigationBarsPadding())
                                .padding(horizontal = Spacing.md)
                        ) { data -> AppSnackbar(data) }
                    }
                }
            ) { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner)
                        .consumeWindowInsets(inner)
                ) {
                    if (useRail && topLevel) {
                        AppNavigationRail(
                            current = tab,
                            onSelect = goTopLevel,
                            modifier = Modifier
                                .fillMaxHeight()
                                .navigationBarsPadding()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(if (topLevel && !showBottomBar) Modifier.navigationBarsPadding() else Modifier)
                            .then(if (topLevel && !homeOwnsChrome) Modifier.imePadding() else Modifier)
                    ) {
                        RenewalNavHost(
                            nav = nav,
                            vm = vm,
                            startDestination = startDestination,
                            twoPane = twoPane,
                            onSelectDetail = { id -> selectedDetailId = id },
                            reducedMotion = reduced,
                            homeBottomBar = homeBottomBar,
                            homeFab = homeFab,
                            homeSnackbar = homeSnackbar
                        )
                    }
                    if (showDetailPane && detailId != null) {
                        Box(
                            modifier = Modifier
                                .width(paneWidth)
                                .fillMaxHeight()
                                .then(if (screenOwnsStatusBar) Modifier.statusBarsPadding() else Modifier)
                                .navigationBarsPadding()
                        ) {
                            DetailScreen(
                                vm = vm,
                                itemId = detailId,
                                onBack = { selectedDetailId = null },
                                onEdit = { id -> nav.navigate(EditRoute(id)) },
                                onOpenDuplicate = { id -> selectedDetailId = id },
                                inPane = true,
                                onOpenCancelled = { nav.navigate(CancelledRoute) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppNavigationBar(current: TopTab?, onSelect: (TopTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Stitch.card)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.06f))
        ) {
            Spacer(Modifier.fillMaxWidth().height(1.dp))
        }
        NavigationBar(
            containerColor = colors.surface,
            contentColor = colors.onSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.navigationBarsPadding()
        ) {
            TopTab.entries.forEach { tab ->
                val selected = tab == current
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(tab) },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = StitchType.sans(
                                size = 11.5.sp,
                                weight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                lineHeight = 14.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = 9.sp,
                                maxFontSize = 11.5.sp,
                                stepSize = 0.5.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    },
                    alwaysShowLabel = alwaysShowNavigationLabels(LocalDensity.current.fontScale),
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Stitch.emeraldPill,
                        selectedIconColor = Stitch.emeraldInk,
                        selectedTextColor = Stitch.emeraldInk,
                        unselectedIconColor = Stitch.slate,
                        unselectedTextColor = Stitch.slate
                    )
                )
            }
        }
    }
}

@Composable
private fun AppNavigationRail(
    current: TopTab?,
    onSelect: (TopTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val alwaysShowLabel = alwaysShowNavigationLabels(LocalDensity.current.fontScale)
    val colors = MaterialTheme.colorScheme
    NavigationRail(
        modifier = modifier.background(Stitch.card),
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        TopTab.entries.forEach { tab ->
            val selected = tab == current
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = StitchType.sans(
                            size = 11.5.sp,
                            weight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            lineHeight = 14.sp
                        ),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 9.sp,
                            maxFontSize = 11.5.sp,
                            stepSize = 0.5.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                },
                alwaysShowLabel = alwaysShowLabel,
                colors = NavigationRailItemDefaults.colors(
                    indicatorColor = Stitch.emeraldPill,
                    selectedIconColor = Stitch.emeraldInk,
                    selectedTextColor = Stitch.emeraldInk,
                    unselectedIconColor = Stitch.slate,
                    unselectedTextColor = Stitch.slate
                )
            )
        }
    }
}

@Composable
private fun RenewalNavHost(
    nav: NavHostController,
    vm: AppViewModel,
    startDestination: Any,
    twoPane: Boolean,
    onSelectDetail: (Long) -> Unit,
    reducedMotion: Boolean,
    homeBottomBar: @Composable () -> Unit,
    homeFab: @Composable () -> Unit,
    homeSnackbar: @Composable () -> Unit
) {
    // First launch lands on the mock Sign in screen: completing auth sets onboardingDone
    // and replaces the graph root with Home. When auth is opened from Settings (already
    // onboarded, Home is the root) completing simply pops back to Settings.
    val authAtRoot = startDestination == SignInRoute
    val finishAuth: () -> Unit = {
        if (authAtRoot) {
            nav.navigate(HomeRoute) {
                popUpTo(nav.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            nav.popBackStack()
        }
    }
    NavHost(
        navController = nav,
        startDestination = startDestination,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { spatialEnter(direction = 1, reduced = reducedMotion) },
        exitTransition = { spatialExit(direction = 1, reduced = reducedMotion) },
        popEnterTransition = { spatialEnter(direction = -1, reduced = reducedMotion) },
        popExitTransition = { spatialExit(direction = -1, reduced = reducedMotion) }
    ) {
        composable<HomeRoute> {
            HomeScreen(
                vm = vm,
                onAdd = { nav.navigate(AddRoute) },
                onOpen = { id -> if (twoPane) onSelectDetail(id) else nav.navigate(DetailRoute(id)) },
                onOpenDrafts = { nav.navigate(DraftsRoute) },
                onOpenInsights = { nav.navigateTopLevel(InsightsRoute) },
                onOpenCancelled = { nav.navigate(CancelledRoute) },
                bottomBar = homeBottomBar,
                floatingActionButton = homeFab,
                snackbarHost = homeSnackbar
            )
        }
        composable<InsightsRoute> {
            InsightsScreen(
                vm = vm,
                onOpenItem = { id -> if (twoPane) onSelectDetail(id) else nav.navigate(DetailRoute(id)) },
                onOpenSettings = { nav.navigateTopLevel(SettingsRoute) },
            )
        }
        composable<CalendarRoute> {
            CalendarScreen(
                vm = vm,
                onOpenItem = { id -> if (twoPane) onSelectDetail(id) else nav.navigate(DetailRoute(id)) },
                onOpenInsights = { nav.navigateTopLevel(InsightsRoute) },
                onAdd = { nav.navigate(AddRoute) },
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                vm = vm,
                onSignIn = { nav.navigate(SignInRoute) },
                onOpenDrafts = { nav.navigate(DraftsRoute) },
                onOpenPaywall = { nav.navigate(PaywallRoute) },
                onOpenBilling = { nav.navigate(BillingRoute) },
                onOpenAccount = { nav.navigate(SettingsAccountRoute) },
                onOpenPremium = { nav.navigate(SettingsPremiumRoute) },
                onOpenSecurity = { nav.navigate(SettingsSecurityRoute) },
                onOpenAppearance = { nav.navigate(SettingsAppearanceRoute) },
                onOpenDefaults = { nav.navigate(SettingsDefaultsRoute) },
                onOpenNotifications = { nav.navigate(SettingsNotificationsRoute) },
                onOpenBackup = { nav.navigate(SettingsBackupRoute) },
                onOpenAlerts = { nav.navigate(SettingsAlertsRoute) },
                onOpenPrivacy = { nav.navigate(SettingsPrivacyRoute) },
                onOpenCancelled = { nav.navigate(CancelledRoute) }
            )
        }
        composable<SettingsAlertsRoute> {
            SettingsAlertsScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
            )
        }
        composable<SettingsPrivacyRoute> {
            SettingsPrivacyScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
            )
        }
        composable<SettingsAccountRoute> {
            SettingsAccountScreen(
                vm = vm,
                onSignIn = { nav.navigate(SignInRoute) },
                onBack = { nav.popBackStack() },
            )
        }
        composable<SettingsPremiumRoute> {
            SettingsPremiumScreen(
                vm = vm,
                onOpenPaywall = { nav.navigate(PaywallRoute) },
                onOpenBilling = { nav.navigate(BillingRoute) },
                onBack = { nav.popBackStack() },
            )
        }
        composable<SettingsSecurityRoute> {
            SettingsSecurityScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
            )
        }
        composable<SettingsAppearanceRoute> {
            SettingsAppearanceScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
            )
        }
        composable<SettingsDefaultsRoute> {
            SettingsDefaultsScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
            )
        }
        composable<SettingsNotificationsRoute> {
            SettingsNotificationsScreen(
                vm = vm,
                onOpenDrafts = { nav.navigate(DraftsRoute) },
                onBack = { nav.popBackStack() },
            )
        }
        composable<SettingsBackupRoute> {
            SettingsBackupScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
            )
        }
        composable<DetailRoute> { entry ->
            val route = entry.toRoute<DetailRoute>()
            DetailScreen(
                vm = vm,
                itemId = route.id,
                onBack = { nav.popBackStack() },
                onEdit = { id -> nav.navigate(EditRoute(id)) },
                onOpenDuplicate = { id -> nav.navigate(DetailRoute(id)) },
                onOpenCancelled = { nav.navigate(CancelledRoute) },
            )
        }
        composable<AddRoute> {
            AddEditScreen(
                vm = vm,
                existing = null,
                onDone = { nav.popBackStack() },
                onBack = { nav.popBackStack() },
                onOpenDrafts = { nav.navigate(DraftsRoute) },
            )
        }
        composable<EditRoute> { entry ->
            val route = entry.toRoute<EditRoute>()
            val items by vm.items.collectAsStateWithLifecycle()
            val existing = items.firstOrNull { it.id == route.id }
            AddEditScreen(
                vm = vm,
                existing = existing,
                onDone = { nav.popBackStack() },
                onBack = { nav.popBackStack() },
            )
        }
        composable<SignInRoute> {
            SignInScreen(
                vm = vm,
                onSignUp = { nav.navigate(SignUpRoute) },
                onForgot = { nav.navigate(ForgotRoute) },
                onDone = finishAuth,
                onBack = finishAuth
            )
        }
        composable<SignUpRoute> {
            SignUpScreen(
                vm = vm,
                onBackToSignIn = { nav.popBackStack() },
                onDone = finishAuth
            )
        }
        composable<ForgotRoute> {
            ForgotPasswordScreen(
                vm = vm,
                onBack = { nav.popBackStack() }
            )
        }
        composable<DraftsRoute> {
            DraftsScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onCreateDraft = { nav.navigate(AddRoute) },
            )
        }
        composable<CancelledRoute> {
            CancelledScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
            )
        }
        composable<PaywallRoute> {
            PaywallScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
            )
        }
        composable<BillingRoute> {
            BillingScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenPaywall = { nav.navigate(PaywallRoute) },
            )
        }
    }
}

private fun NavController.navigateTopLevel(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavBackStackEntry.resolveRoute(): Any? = when {
    destination.hasRoute<HomeRoute>() -> HomeRoute
    destination.hasRoute<InsightsRoute>() -> InsightsRoute
    destination.hasRoute<CalendarRoute>() -> CalendarRoute
    destination.hasRoute<SettingsRoute>() -> SettingsRoute
    destination.hasRoute<SettingsAccountRoute>() -> SettingsAccountRoute
    destination.hasRoute<SettingsPremiumRoute>() -> SettingsPremiumRoute
    destination.hasRoute<SettingsSecurityRoute>() -> SettingsSecurityRoute
    destination.hasRoute<SettingsAppearanceRoute>() -> SettingsAppearanceRoute
    destination.hasRoute<SettingsDefaultsRoute>() -> SettingsDefaultsRoute
    destination.hasRoute<SettingsNotificationsRoute>() -> SettingsNotificationsRoute
    destination.hasRoute<SettingsBackupRoute>() -> SettingsBackupRoute
    destination.hasRoute<SettingsAlertsRoute>() -> SettingsAlertsRoute
    destination.hasRoute<SettingsPrivacyRoute>() -> SettingsPrivacyRoute
    destination.hasRoute<CancelledRoute>() -> CancelledRoute
    destination.hasRoute<DetailRoute>() -> toRoute<DetailRoute>()
    destination.hasRoute<EditRoute>() -> toRoute<EditRoute>()
    destination.hasRoute<AddRoute>() -> AddRoute
    destination.hasRoute<SignInRoute>() -> SignInRoute
    destination.hasRoute<SignUpRoute>() -> SignUpRoute
    destination.hasRoute<ForgotRoute>() -> ForgotRoute
    destination.hasRoute<DraftsRoute>() -> DraftsRoute
    destination.hasRoute<PaywallRoute>() -> PaywallRoute
    destination.hasRoute<BillingRoute>() -> BillingRoute
    else -> null
}
