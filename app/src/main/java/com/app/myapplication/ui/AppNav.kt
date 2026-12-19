package com.app.myapplication.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.ui.theme.AppCardShapes
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object SettingsRoute
@Serializable object AddRoute
@Serializable object OnboardingRoute
@Serializable object SignInRoute
@Serializable object SignUpRoute
@Serializable object ForgotRoute
@Serializable object DraftsRoute
@Serializable object PaywallRoute
@Serializable object InsightsRoute
@Serializable object CalendarRoute
@Serializable object BillingRoute
@Serializable data class DetailRoute(val id: Long)
@Serializable data class EditRoute(val id: Long)

@Composable
fun RenewalApp(vm: AppViewModel = viewModel(), deepLinkItemId: Long? = null, onDeepLinkConsumed: () -> Unit = {}) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: ""
    val onboarded by vm.settings.onboardingDone.collectAsState(initial = true)
    val msg by vm.message.collectAsState()
    var selectedDetailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDetailPane by rememberSaveable { mutableStateOf(false) }
    val windowMetrics = androidx.window.layout.WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(androidx.compose.ui.platform.LocalContext.current)
    val maxDimensionDp = maxOf(windowMetrics.bounds.width(), windowMetrics.bounds.height()) / androidx.compose.ui.platform.LocalDensity.current.run { 160 }
    val minDimensionDp = minOf(windowMetrics.bounds.width(), windowMetrics.bounds.height()) / androidx.compose.ui.platform.LocalDensity.current.run { 160 }
    val useTwoPane = maxDimensionDp >= 600 && minDimensionDp >= 320
    LaunchedEffect(msg) { if (msg != null) vm.clearMessage() }
    LaunchedEffect(deepLinkItemId) {
        if (deepLinkItemId != null && deepLinkItemId != 0L) {
            if (useTwoPane) { selectedDetailId = deepLinkItemId; showDetailPane = true } else nav.navigate(DetailRoute(deepLinkItemId))
            onDeepLinkConsumed()
        }
    }
    val start = if (!onboarded) OnboardingRoute else HomeRoute
    val glassState = rememberGlassState()
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    val undoPrompt by vm.undoPrompt.collectAsState()
    val undoName = undoPrompt?.name.orEmpty()
    val deletedMessage = stringResource(R.string.deleted_item_message, undoName)
    val markedMessage = stringResource(R.string.marked_paid_message, undoName)
    val cancelledMessage = stringResource(R.string.cancelled_item_message, undoName)
    val undoLabel = stringResource(R.string.undo_action)
    LaunchedEffect(undoPrompt) {
        val prompt = undoPrompt ?: return@LaunchedEffect
        val message = when (prompt.kind) {
            AppViewModel.UndoKind.DELETED -> deletedMessage
            AppViewModel.UndoKind.MARKED_PAID -> markedMessage
            AppViewModel.UndoKind.CANCELLED -> cancelledMessage
        }
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoLabel,
            withDismissAction = true,
            duration = androidx.compose.material3.SnackbarDuration.Long
        )
        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.undo() else vm.dismissUndo()
    }
    val hideChrome = route.contains("Onboarding") || route.contains("Add") || route.contains("Edit") || route.contains("SignIn") || route.contains("SignUp") || route.contains("Forgot") || route.contains("Drafts") || route.contains("Paywall") || route.contains("Billing")
    Scaffold(
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (hideChrome || useTwoPane) return@Scaffold
            val scheme = MaterialTheme.colorScheme
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                NavigationBar(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 8.dp,
                            shape = AppCardShapes.hero,
                            ambientColor = scheme.onSurface.copy(alpha = 0.12f),
                            spotColor = scheme.onSurface.copy(alpha = 0.16f)
                        )
                        .clip(AppCardShapes.hero)
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), AppCardShapes.hero)
                        .glassBar(glassState)
                ) {
                    val colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = scheme.onPrimaryContainer,
                        selectedTextColor = scheme.primary,
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant,
                        indicatorColor = scheme.primaryContainer
                    )
                    NavigationBarItem(
                        selected = route.contains("Home"),
                        onClick = { nav.navigate(HomeRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.home_title)) },
                        label = { Text(stringResource(R.string.home_title), style = MaterialTheme.typography.labelMedium, fontWeight = if (route.contains("Home")) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1) },
                        colors = colors
                    )
                    NavigationBarItem(
                        selected = route.contains("Insights"),
                        onClick = { nav.navigate(InsightsRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.insights_route)) },
                        label = { Text(stringResource(R.string.insights_route), style = MaterialTheme.typography.labelMedium, fontWeight = if (route.contains("Insights")) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1) },
                        colors = colors
                    )
                    NavigationBarItem(
                        selected = route.contains("Calendar"),
                        onClick = { nav.navigate(CalendarRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(Icons.Filled.DateRange, contentDescription = stringResource(R.string.calendar_route)) },
                        label = { Text(stringResource(R.string.calendar_route), style = MaterialTheme.typography.labelMedium, fontWeight = if (route.contains("Calendar")) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1) },
                        colors = colors
                    )
                    NavigationBarItem(
                        selected = route.contains("Settings"),
                        onClick = { nav.navigate(SettingsRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title)) },
                        label = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.labelMedium, fontWeight = if (route.contains("Settings")) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1) },
                        colors = colors
                    )
                }
            }
        },
        floatingActionButton = {
            if (route.contains("Home")) FloatingActionButton(
                onClick = { nav.navigate(AddRoute) },
                shape = AppCardShapes.tile,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp, pressedElevation = 2.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_item_desc))
            }
        }
    ) { pad ->
        AmbientBackdrop {
        Row(Modifier.fillMaxSize().padding(pad)) {
            if (useTwoPane && !hideChrome) {
                NavigationRail(containerColor = androidx.compose.ui.graphics.Color.Transparent, modifier = Modifier.width(84.dp).glassBar(glassState)) {
                    val railColors = NavigationRailItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer, selectedTextColor = MaterialTheme.colorScheme.onSurface, unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant, unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant, indicatorColor = MaterialTheme.colorScheme.primaryContainer)
                    NavigationRailItem(selected = route.contains("Home"), onClick = { nav.navigate(HomeRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } }, icon = { Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.home_title)) }, label = { Text(stringResource(R.string.home_title)) }, colors = railColors)
                    NavigationRailItem(selected = route.contains("Insights"), onClick = { nav.navigate(InsightsRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } }, icon = { Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.insights_route)) }, label = { Text(stringResource(R.string.insights_route)) }, colors = railColors)
                    NavigationRailItem(selected = route.contains("Calendar"), onClick = { nav.navigate(CalendarRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } }, icon = { Icon(Icons.Filled.DateRange, contentDescription = stringResource(R.string.calendar_route)) }, label = { Text(stringResource(R.string.calendar_route)) }, colors = railColors)
                    NavigationRailItem(selected = route.contains("Settings"), onClick = { nav.navigate(SettingsRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } }, icon = { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title)) }, label = { Text(stringResource(R.string.settings_title)) }, colors = railColors)
                }
                androidx.compose.material3.VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.width(1.dp).fillMaxSize())
            }
            AnimatedContent(
                targetState = route,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 24 }) togetherWith
                        (fadeOut(spring(stiffness = Spring.StiffnessMedium)) + slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { -it / 24 })
                },
                label = "routeTransition"
            ) { targetRoute ->
            // targetRoute drives the transition; pane visibility below reads the live route.
            @Suppress("UNUSED_EXPRESSION") targetRoute
            NavHost(navController = nav, startDestination = start, modifier = Modifier.weight(1f)) {
            composable<HomeRoute> { HomeScreen(vm, onAdd = { nav.navigate(AddRoute) }, onOpen = { id -> if (useTwoPane) { selectedDetailId = id; showDetailPane = true } else nav.navigate(DetailRoute(id)) }, onOnboarding = { nav.navigate(OnboardingRoute) }, onOpenDrafts = { nav.navigate(DraftsRoute) }, onOpenInsights = { nav.navigate(InsightsRoute) }) }
            composable<SettingsRoute> { SettingsScreen(vm, onSignIn = { nav.navigate(SignInRoute) }, onOpenDrafts = { nav.navigate(DraftsRoute) }, onOpenPaywall = { nav.navigate(PaywallRoute) }, onOpenBilling = { nav.navigate(BillingRoute) }) }
            composable<SignInRoute> { SignInScreen(vm, onSignUp = { nav.navigate(SignUpRoute) }, onForgot = { nav.navigate(ForgotRoute) }, onDone = { nav.popBackStack() }) }
            composable<SignUpRoute> { SignUpScreen(vm, onBackToSignIn = { nav.popBackStack() }, onDone = { nav.popBackStack(SignInRoute, inclusive = true) }) }
            composable<ForgotRoute> { ForgotPasswordScreen(vm, onBack = { nav.popBackStack() }) }
            composable<DraftsRoute> { DraftsScreen(vm, onBack = { nav.popBackStack() }) }
            composable<PaywallRoute> { PaywallScreen(vm, onBack = { nav.popBackStack() }) }
            composable<InsightsRoute> { InsightsScreen(vm, onBack = { nav.popBackStack() }, onOpenItem = { id -> if (useTwoPane) { selectedDetailId = id; showDetailPane = true } else nav.navigate(DetailRoute(id)) }) }
            composable<BillingRoute> { BillingScreen(vm, onBack = { nav.popBackStack() }, onOpenPaywall = { nav.navigate(PaywallRoute) }) }
            composable<CalendarRoute> { CalendarScreen(vm, onOpen = { id -> if (useTwoPane) { selectedDetailId = id; showDetailPane = true } else nav.navigate(DetailRoute(id)) }, onOpenInsights = { nav.navigate(InsightsRoute) }) }
            composable<OnboardingRoute> { OnboardingScreen(vm) { nav.navigate(HomeRoute) { popUpTo(HomeRoute) { inclusive = true } } } }
            composable<AddRoute> { AddEditScreen(vm, existing = null, onDone = { nav.popBackStack() }, onBack = { nav.popBackStack() }) }
            composable<DetailRoute> { entry -> val a = entry.toRoute<DetailRoute>(); DetailScreen(vm, a.id, onBack = { if (useTwoPane) { showDetailPane = false; selectedDetailId = null } else nav.popBackStack() }, onEdit = { id -> nav.navigate(EditRoute(id)) }, onOpenDuplicate = { id -> if (useTwoPane) { selectedDetailId = id; showDetailPane = true } else nav.navigate(DetailRoute(id)) { launchSingleTop = true } }) }
            composable<EditRoute> { entry -> val a = entry.toRoute<EditRoute>(); val items by vm.items.collectAsState(); val ex = items.firstOrNull { it.id == a.id }; if (ex != null) AddEditScreen(vm, existing = ex, onDone = { nav.popBackStack() }, onBack = { nav.popBackStack() }) else Text(stringResource(R.string.loading_label)) }
            }
            }
            if (useTwoPane && showDetailPane && selectedDetailId != null && (route.contains("Home") || route.contains("Detail"))) {
                androidx.compose.material3.VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.width(1.dp).fillMaxSize())
                Column(Modifier.weight(1.05f).padding(horizontal = 10.dp)) {
                    DetailScreen(vm, selectedDetailId!!, onBack = { showDetailPane = false; selectedDetailId = null }, onEdit = { id -> nav.navigate(EditRoute(id)) }, onOpenDuplicate = { id -> selectedDetailId = id })
                }
            }
        }
        }
    }
}