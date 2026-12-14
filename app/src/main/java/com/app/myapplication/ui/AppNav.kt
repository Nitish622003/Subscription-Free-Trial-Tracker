package com.app.myapplication.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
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
@Serializable data class DetailRoute(val id: Long)
@Serializable data class EditRoute(val id: Long)

@Composable
fun RenewalApp(vm: AppViewModel = viewModel(), deepLinkItemId: Long? = null, onDeepLinkConsumed: () -> Unit = {}) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: ""
    val onboarded by vm.settings.onboardingDone.collectAsState(initial = true)
    val msg by vm.message.collectAsState()
    LaunchedEffect(msg) { if (msg != null) vm.clearMessage() }
    LaunchedEffect(deepLinkItemId) {
        if (deepLinkItemId != null && deepLinkItemId != 0L) { nav.navigate(DetailRoute(deepLinkItemId)); onDeepLinkConsumed() }
    }
    val start = if (!onboarded) OnboardingRoute else HomeRoute
    Scaffold(
        bottomBar = {
            if (route.contains("Onboarding") || route.contains("Add") || route.contains("Edit") || route.contains("SignIn") || route.contains("SignUp") || route.contains("Forgot") || route.contains("Drafts") || route.contains("Paywall")) return@Scaffold
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    val colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer, selectedTextColor = MaterialTheme.colorScheme.onSurface, unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant, unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant, indicatorColor = MaterialTheme.colorScheme.primaryContainer)
                    NavigationBarItem(
                        selected = route.contains("Home"),
                        onClick = { nav.navigate(HomeRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.home_title)) },
                        label = { Text(stringResource(R.string.home_title), style = MaterialTheme.typography.labelMedium) },
                        colors = colors
                    )
                    NavigationBarItem(
                        selected = route.contains("Settings"),
                        onClick = { nav.navigate(SettingsRoute) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title)) },
                        label = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.labelMedium) },
                        colors = colors
                    )
                }
            }
        },
        floatingActionButton = {
            if (route.contains("Home")) FloatingActionButton(onClick = { nav.navigate(AddRoute) }, shape = RoundedCornerShape(16.dp), containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_item_desc))
            }
        }
    ) { pad ->
        NavHost(navController = nav, startDestination = start, modifier = Modifier.padding(pad)) {
            composable<HomeRoute> { HomeScreen(vm, onAdd = { nav.navigate(AddRoute) }, onOpen = { nav.navigate(DetailRoute(it)) }, onOnboarding = { nav.navigate(OnboardingRoute) }, onOpenDrafts = { nav.navigate(DraftsRoute) }) }
            composable<SettingsRoute> { SettingsScreen(vm, onSignIn = { nav.navigate(SignInRoute) }, onOpenDrafts = { nav.navigate(DraftsRoute) }, onOpenPaywall = { nav.navigate(PaywallRoute) }) }
            composable<SignInRoute> { SignInScreen(vm, onSignUp = { nav.navigate(SignUpRoute) }, onForgot = { nav.navigate(ForgotRoute) }, onDone = { nav.popBackStack() }) }
            composable<SignUpRoute> { SignUpScreen(vm, onBackToSignIn = { nav.popBackStack() }, onDone = { nav.popBackStack(SignInRoute, inclusive = true) }) }
            composable<ForgotRoute> { ForgotPasswordScreen(vm, onBack = { nav.popBackStack() }) }
            composable<DraftsRoute> { DraftsScreen(vm, onBack = { nav.popBackStack() }) }
            composable<PaywallRoute> { PaywallScreen(vm, onBack = { nav.popBackStack() }) }
            composable<OnboardingRoute> { OnboardingScreen(vm) { nav.navigate(HomeRoute) { popUpTo(HomeRoute) { inclusive = true } } } }
            composable<AddRoute> { AddEditScreen(vm, existing = null, onDone = { nav.popBackStack() }, onBack = { nav.popBackStack() }) }
            composable<DetailRoute> { entry -> val a = entry.toRoute<DetailRoute>(); DetailScreen(vm, a.id, onBack = { nav.popBackStack() }, onEdit = { id -> nav.navigate(EditRoute(id)) }, onOpenDuplicate = { id -> nav.navigate(DetailRoute(id)) { launchSingleTop = true } }) }
            composable<EditRoute> { entry -> val a = entry.toRoute<EditRoute>(); val items by vm.items.collectAsState(); val ex = items.firstOrNull { it.id == a.id }; if (ex != null) AddEditScreen(vm, existing = ex, onDone = { nav.popBackStack() }, onBack = { nav.popBackStack() }) else Text(stringResource(R.string.loading_label)) }
        }
    }
}