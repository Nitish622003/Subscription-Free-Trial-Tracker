package com.app.myapplication.ui.shell

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.app.myapplication.ui.localized
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppIconButton
import com.app.myapplication.ui.design.components.AppIconButtonStyle
import com.app.myapplication.ui.design.components.BrandMark
import com.app.myapplication.ui.design.effects.AuroraBackdrop
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.GlassDock
import com.app.myapplication.ui.design.effects.glassSurface
import com.app.myapplication.ui.design.effects.pressScale
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.AppThemeFamily
import com.app.myapplication.ui.design.theme.Layout
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.blendArgb
import com.app.myapplication.ui.design.theme.toColor
import com.app.myapplication.ui.screens.AddEditScreen
import com.app.myapplication.ui.screens.BillingScreen
import com.app.myapplication.ui.screens.CalendarScreen
import com.app.myapplication.ui.screens.DetailScreen
import com.app.myapplication.ui.screens.DraftsScreen
import com.app.myapplication.ui.screens.ForgotPasswordScreen
import com.app.myapplication.ui.screens.HomeScreen
import com.app.myapplication.ui.screens.InsightsScreen
import com.app.myapplication.ui.screens.OnboardingScreen
import com.app.myapplication.ui.screens.PaywallScreen
import com.app.myapplication.ui.screens.SettingsScreen
import com.app.myapplication.ui.screens.SignInScreen
import com.app.myapplication.ui.screens.SignUpScreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.collect

private enum class TopTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.home_title, AppIcons.Home),
    INSIGHTS(R.string.insights_route, AppIcons.PieChart),
    CALENDAR(R.string.calendar_route, AppIcons.Calendar),
    SETTINGS(R.string.settings_title, AppIcons.Settings);

    fun route(): Any = when (this) {
        HOME -> HomeRoute
        INSIGHTS -> InsightsRoute
        CALENDAR -> CalendarRoute
        SETTINGS -> SettingsRoute
    }
}

private fun currentTopTab(route: Any?): TopTab = when (route) {
    InsightsRoute -> TopTab.INSIGHTS
    CalendarRoute -> TopTab.CALENDAR
    SettingsRoute -> TopTab.SETTINGS
    else -> TopTab.HOME
}

@Composable
fun RenewalApp(
    vm: AppViewModel = viewModel(),
    deepLinkItemId: Long? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val nav = rememberNavController()
    val hazeState = rememberHazeState()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute: Any? = backStack?.resolveRoute()
    val spec = currentRoute?.destinationSpec()

    val onboarded by produceState<Boolean?>(initialValue = null) {
        vm.settings.onboardingDone.collect { value = it }
    }
    var frozenStart by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(onboarded) {
        if (frozenStart == null && onboarded != null) {
            frozenStart = if (onboarded == true) HomeRoute else OnboardingRoute
        }
    }

    var selectedDetailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var handledDeepLink by remember { mutableStateOf<Long?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val message by vm.message.collectAsState()
    val messageText = message?.localized()
    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        val text = messageText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = text, duration = SnackbarDuration.Short)
        vm.clearMessage()
    }

    val undoPrompt by vm.undoPrompt.collectAsState()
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

    AuroraBackdrop(hazeState = hazeState, modifier = Modifier.fillMaxSize()) {
        if (frozenStart == null) return@AuroraBackdrop
        val startDestination = frozenStart ?: HomeRoute
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val twoPane = maxWidth >= 840.dp
            val tab = currentTopTab(currentRoute)
            val isListDetailRoute = spec?.paneBehavior == PaneBehavior.LIST_DETAIL
            val showDetailPane = twoPane && selectedDetailId != null && isListDetailRoute
            val density = LocalDensity.current
            val imeOpen = WindowInsets.ime.getBottom(density) > WindowInsets.navigationBars.getBottom(density)
            val dockVisible = !useRail && spec != null && !spec.hidesDock && !imeOpen
            val detailId = selectedDetailId
            val detailPaneWidth = ((maxWidth - 96.dp) * 0.46f).coerceIn(360.dp, 520.dp)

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

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && spec?.topLevel == true) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassRail(
                            hazeState = hazeState,
                            currentTab = tab,
                            onSelect = { next ->
                                selectedDetailId = null
                                nav.navigateTopLevel(next.route())
                            },
                            onAdd = { nav.navigate(AddRoute) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        RenewalNavHost(
                            nav = nav,
                            vm = vm,
                            startDestination = startDestination,
                            twoPane = twoPane,
                            onSelectDetail = { id -> selectedDetailId = id },
                            hazeState = hazeState
                        )
                    }
                    if (showDetailPane && detailId != null) {
                        Box(
                            modifier = Modifier
                                .width(detailPaneWidth)
                                .fillMaxHeight()
                        ) {
                            DetailScreen(
                                vm = vm,
                                itemId = detailId,
                                onBack = { selectedDetailId = null },
                                onEdit = { id -> nav.navigate(EditRoute(id)) },
                                onOpenDuplicate = { id -> selectedDetailId = id },
                                hazeState = hazeState,
                                inPane = true
                            )
                        }
                    }
                }
            }

            val systemLook = AppTheme.theme.family == AppThemeFamily.SYSTEM_GLASS
            AnimatedVisibility(
                visible = dockVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (systemLook) {
                            Modifier
                        } else {
                            Modifier
                                .navigationBarsPadding()
                                .padding(bottom = 12.dp)
                        }
                    ),
                enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160))
            ) {
                if (systemLook) {
                    IosTabBar(
                        hazeState = hazeState,
                        currentTab = tab,
                        onSelect = { next ->
                            selectedDetailId = null
                            nav.navigateTopLevel(next.route())
                        },
                        onAdd = { nav.navigate(AddRoute) }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.sm),
                        contentAlignment = Alignment.Center
                    ) {
                        PhoneDock(
                            hazeState = hazeState,
                            currentTab = tab,
                            onSelect = { next ->
                                selectedDetailId = null
                                nav.navigateTopLevel(next.route())
                            },
                            onAdd = { nav.navigate(AddRoute) },
                            modifier = Modifier
                                .widthIn(max = 430.dp)
                                .fillMaxWidth()
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (dockVisible) 88.dp else 12.dp
                    )
            ) { data ->
                GlassSnackbar(data = data, hazeState = hazeState)
            }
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
    hazeState: HazeState
) {
    val reduced = AppTheme.reducedMotion
    NavHost(
        navController = nav,
        startDestination = startDestination,
        modifier = Modifier.fillMaxSize(),
        enterTransition = {
            if (reduced) fadeIn(tween(120))
            else fadeIn(tween(260)) + slideInHorizontally(tween(320)) { it / 12 }
        },
        exitTransition = {
            if (reduced) fadeOut(tween(100))
            else fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { -it / 18 }
        },
        popEnterTransition = {
            if (reduced) fadeIn(tween(120))
            else fadeIn(tween(240)) + slideInHorizontally(tween(300)) { -it / 14 }
        },
        popExitTransition = {
            if (reduced) fadeOut(tween(100))
            else fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { it / 10 }
        }
    ) {
        composable<HomeRoute> {
            HomeScreen(
                vm = vm,
                onAdd = { nav.navigate(AddRoute) },
                onOpen = { id -> if (twoPane) onSelectDetail(id) else nav.navigate(DetailRoute(id)) },
                onOpenDrafts = { nav.navigate(DraftsRoute) },
                onOpenInsights = { nav.navigateTopLevel(InsightsRoute) },
                hazeState = hazeState
            )
        }
        composable<InsightsRoute> {
            InsightsScreen(
                vm = vm,
                onOpenItem = { id -> if (twoPane) onSelectDetail(id) else nav.navigate(DetailRoute(id)) },
                onOpenSettings = { nav.navigateTopLevel(SettingsRoute) },
                hazeState = hazeState
            )
        }
        composable<CalendarRoute> {
            CalendarScreen(
                vm = vm,
                onOpenItem = { id -> if (twoPane) onSelectDetail(id) else nav.navigate(DetailRoute(id)) },
                onOpenInsights = { nav.navigateTopLevel(InsightsRoute) },
                hazeState = hazeState
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                vm = vm,
                onSignIn = { nav.navigate(SignInRoute) },
                onOpenDrafts = { nav.navigate(DraftsRoute) },
                onOpenPaywall = { nav.navigate(PaywallRoute) },
                onOpenBilling = { nav.navigate(BillingRoute) },
                hazeState = hazeState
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
                hazeState = hazeState
            )
        }
        composable<AddRoute> {
            AddEditScreen(
                vm = vm,
                existing = null,
                onDone = { nav.popBackStack() },
                onBack = { nav.popBackStack() },
                hazeState = hazeState
            )
        }
        composable<EditRoute> { entry ->
            val route = entry.toRoute<EditRoute>()
            val items by vm.items.collectAsState()
            val existing = items.firstOrNull { it.id == route.id }
            AddEditScreen(
                vm = vm,
                existing = existing,
                onDone = { nav.popBackStack() },
                onBack = { nav.popBackStack() },
                hazeState = hazeState
            )
        }
        composable<OnboardingRoute> {
            OnboardingScreen(
                vm = vm,
                onDone = {
                    nav.navigate(HomeRoute) {
                        popUpTo(nav.graph.findStartDestination().id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable<SignInRoute> {
            SignInScreen(
                vm = vm,
                onSignUp = { nav.navigate(SignUpRoute) },
                onForgot = { nav.navigate(ForgotRoute) },
                onDone = { nav.popBackStack() },
                onBack = { nav.popBackStack() }
            )
        }
        composable<SignUpRoute> {
            SignUpScreen(
                vm = vm,
                onBackToSignIn = { nav.popBackStack() },
                onDone = { nav.popBackStack() }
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
                hazeState = hazeState
            )
        }
        composable<PaywallRoute> {
            PaywallScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                hazeState = hazeState
            )
        }
        composable<BillingRoute> {
            BillingScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenPaywall = { nav.navigate(PaywallRoute) },
                hazeState = hazeState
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
    destination.hasRoute<DetailRoute>() -> toRoute<DetailRoute>()
    destination.hasRoute<EditRoute>() -> toRoute<EditRoute>()
    destination.hasRoute<AddRoute>() -> AddRoute
    destination.hasRoute<OnboardingRoute>() -> OnboardingRoute
    destination.hasRoute<SignInRoute>() -> SignInRoute
    destination.hasRoute<SignUpRoute>() -> SignUpRoute
    destination.hasRoute<ForgotRoute>() -> ForgotRoute
    destination.hasRoute<DraftsRoute>() -> DraftsRoute
    destination.hasRoute<PaywallRoute>() -> PaywallRoute
    destination.hasRoute<BillingRoute>() -> BillingRoute
    else -> null
}

@Composable
private fun PhoneDock(
    hazeState: HazeState,
    currentTab: TopTab,
    onSelect: (TopTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassDock(hazeState = hazeState, modifier = modifier) {
        DockTab(TopTab.HOME, currentTab == TopTab.HOME, { onSelect(TopTab.HOME) }, Modifier.weight(1f))
        DockTab(TopTab.INSIGHTS, currentTab == TopTab.INSIGHTS, { onSelect(TopTab.INSIGHTS) }, Modifier.weight(1f))
        DockAddButton(onAdd = onAdd, modifier = Modifier.width(48.dp))
        DockTab(TopTab.CALENDAR, currentTab == TopTab.CALENDAR, { onSelect(TopTab.CALENDAR) }, Modifier.weight(1f))
        DockTab(TopTab.SETTINGS, currentTab == TopTab.SETTINGS, { onSelect(TopTab.SETTINGS) }, Modifier.weight(1f))
    }
}

/**
 * Compact dock label that stays legible on narrow 360dp phones and in longer locales without
 * ellipsizing, and self-sizes down instead of clipping at large system font scales. The line box
 * is capped in dp so the fixed-height dock never overflows vertically when text is scaled.
 */
@Composable
private fun dockTabLabelStyle(maxSize: Int): TextStyle {
    val density = LocalDensity.current
    return AppTheme.type.labelSmall.copy(
        fontSize = maxSize.sp,
        lineHeight = with(density) { 16.dp.toSp() },
        letterSpacing = 0.sp
    )
}

@Composable
private fun DockTab(
    tab: TopTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val label = stringResource(tab.labelRes)
    val labelStyle = dockTabLabelStyle(11)
    val tint by animateColorAsState(
        targetValue = if (selected) tokens.onPrimaryContainer.toColor() else tokens.muted.toColor(),
        animationSpec = tween(220),
        label = "dockTint"
    )
    val indicator by animateColorAsState(
        targetValue = if (selected) tokens.primaryContainer.toColor() else tokens.primaryContainer.toColor().copy(alpha = 0f),
        animationSpec = tween(220),
        label = "dockIndicator"
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .semantics(mergeDescendants = true) {}
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(bounded = false, color = tokens.primary.toColor()),
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // A clean, fixed-size capsule behind the icon only. Previously the whole
            // icon+label column was clipped into a tall rounded rectangle, which read as
            // a lopsided blob once the label auto-sized.
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 28.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(indicator),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = labelStyle,
                fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 5.5.sp,
                    maxFontSize = 11.sp,
                    stepSize = 0.5.sp
                )
            )
        }
    }
}

@Composable
private fun DockAddButton(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = AppTheme.tokens
    val shapes = AppTheme.shapes
    val label = stringResource(R.string.add_item_desc)
    val interaction = remember { MutableInteractionSource() }
    val start = tokens.primary.toColor()
    val end = tokens.secondary.toColor()
    Box(modifier = modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .pressScale(interaction)
                .size(46.dp)
                .shadow(elevation = 10.dp, shape = CircleShape, clip = false, ambientColor = start, spotColor = start)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(start, end)), CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(bounded = false, color = tokens.onPrimary.toColor()),
                    role = Role.Button,
                    onClickLabel = label,
                    onClick = onAdd
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Plus,
                contentDescription = label,
                tint = tokens.onPrimary.toColor(),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun GlassRail(
    hazeState: HazeState,
    currentTab: TopTab,
    onSelect: (TopTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        hazeState = hazeState,
        modifier = modifier
            .width(80.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(percent = 50),
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
        elevation = 16.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BrandMark(size = 32)
            Spacer(Modifier.height(8.dp))
            TopTab.entries.forEach { tab ->
                RailTab(
                    tab = tab,
                    selected = tab == currentTab,
                    onClick = { onSelect(tab) }
                )
            }
            Spacer(Modifier.height(8.dp))
            RailAddButton(onAdd = onAdd)
        }
    }
}

@Composable
private fun RailTab(
    tab: TopTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = AppTheme.tokens
    val label = stringResource(tab.labelRes)
    val tint by animateColorAsState(
        targetValue = if (selected) tokens.onPrimaryContainer.toColor() else tokens.muted.toColor(),
        animationSpec = tween(220),
        label = "railTint"
    )
    val indicator by animateColorAsState(
        targetValue = if (selected) tokens.primaryContainer.toColor() else tokens.primaryContainer.toColor().copy(alpha = 0f),
        animationSpec = tween(220),
        label = "railIndicator"
    )
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(bounded = false, color = tokens.primary.toColor()),
                role = Role.Tab,
                onClick = onClick
            )
            .clip(RoundedCornerShape(18.dp))
            .background(indicator)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = AppTheme.type.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RailAddButton(onAdd: () -> Unit) {
    val tokens = AppTheme.tokens
    val label = stringResource(R.string.add_item_desc)
    val interaction = remember { MutableInteractionSource() }
    val start = tokens.primary.toColor()
    val end = tokens.secondary.toColor()
    Box(
        modifier = Modifier
            .pressScale(interaction)
            .size(44.dp)
            .shadow(elevation = 8.dp, shape = CircleShape, clip = false, ambientColor = start, spotColor = start)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(start, end)), CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, color = tokens.onPrimary.toColor()),
                role = Role.Button,
                onClickLabel = label,
                onClick = onAdd
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.Plus,
            contentDescription = label,
            tint = tokens.onPrimary.toColor(),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun GlassSnackbar(data: SnackbarData, hazeState: HazeState) {
    val tokens = AppTheme.tokens
    val shapes = AppTheme.shapes
    val actionLabel = data.visuals.actionLabel
    Row(
        modifier = Modifier
            .padding(vertical = 4.dp)
            .widthIn(max = 560.dp)
            .glassSurface(
                hazeState = hazeState,
                shape = shapes.pill,
                tintAlpha = (tokens.glassAlpha + 0.26f).coerceAtMost(0.94f),
                elevation = 14.dp
            )
            .heightIn(min = 48.dp)
            .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = data.visuals.message,
            style = AppTheme.type.bodyMedium,
            color = tokens.onSurface.toColor(),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null) {
            AppButton(
                label = actionLabel,
                onClick = { data.performAction() },
                style = AppButtonStyle.TEXT,
                compact = true
            )
        }
        if (data.visuals.withDismissAction) {
            AppIconButton(
                icon = AppIcons.Close,
                contentDescription = stringResource(R.string.dismiss_action),
                onClick = { data.dismiss() },
                style = AppIconButtonStyle.GHOST
            )
        }
    }
}


/** Native-style bottom tab bar used by the SYSTEM_GLASS family (flat, hairline, blurred). */
@Composable
private fun IosTabBar(
    hazeState: HazeState,
    currentTab: TopTab,
    onSelect: (TopTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(
                hazeState = hazeState,
                shape = RectangleShape,
                tintAlpha = 0.9f,
                blurRadius = 22.dp
            )
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(tokens.outlineSoft.toColor())
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosTabItem(TopTab.HOME, currentTab == TopTab.HOME, { onSelect(TopTab.HOME) }, Modifier.weight(1f))
            IosTabItem(TopTab.INSIGHTS, currentTab == TopTab.INSIGHTS, { onSelect(TopTab.INSIGHTS) }, Modifier.weight(1f))
            IosAddTab(onAdd = onAdd, modifier = Modifier.weight(1f))
            IosTabItem(TopTab.CALENDAR, currentTab == TopTab.CALENDAR, { onSelect(TopTab.CALENDAR) }, Modifier.weight(1f))
            IosTabItem(TopTab.SETTINGS, currentTab == TopTab.SETTINGS, { onSelect(TopTab.SETTINGS) }, Modifier.weight(1f))
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun IosTabItem(
    tab: TopTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    val tint = if (selected) tokens.primary.toColor() else tokens.muted.toColor()
    val labelStyle = dockTabLabelStyle(12)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .semantics(mergeDescendants = true) {}
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(bounded = false, color = tokens.primary.toColor()),
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = stringResource(tab.labelRes),
            style = labelStyle,
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 7.sp,
                maxFontSize = 12.sp,
                stepSize = 0.5.sp
            )
        )
    }
}

@Composable
private fun IosAddTab(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = AppTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(R.string.add_item_desc)
    val labelStyle = dockTabLabelStyle(12)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .semantics(mergeDescendants = true) {}
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, color = tokens.primary.toColor()),
                role = Role.Button,
                onClickLabel = label,
                onClick = onAdd
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = AppIcons.Plus,
            contentDescription = null,
            tint = tokens.primary.toColor(),
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = label,
            style = labelStyle,
            color = tokens.primary.toColor(),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 7.sp,
                maxFontSize = 12.sp,
                stepSize = 0.5.sp
            )
        )
    }
}

