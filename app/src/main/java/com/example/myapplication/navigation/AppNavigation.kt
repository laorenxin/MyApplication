package com.example.myapplication.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.example.myapplication.NavTab
import com.example.myapplication.data.*
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.ui.cart.*
import com.example.myapplication.ui.chat.ChatScreen
import com.example.myapplication.ui.common.ViewModelFactory
import com.example.myapplication.ui.discovery.*
import com.example.myapplication.ui.meal_detail.MealDetailScreen
import com.example.myapplication.ui.meal_detail.MealDetailViewModel
import com.example.myapplication.ui.order_detail.OrderDetailScreen
import com.example.myapplication.ui.order_detail.OrderDetailViewModel
import com.example.myapplication.ui.profile.*
import kotlinx.coroutines.launch

@Composable
fun MainAppNavigation(
    factory: ViewModelFactory,
    userPrefs: UserPreferencesRepository,
    addressRepo: AddressRepository,
    orderRepo: OrderRepository,
    cartRepo: CartRepository,
    onLogout: () -> Unit
) {
    val bottomNavController = rememberNavController()
    val tabs = listOf(NavTab.Chat, NavTab.Discovery, NavTab.Cart, NavTab.Profile)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    
    val userProfile by userPrefs.userProfileFlow.collectAsState(initial = null)
    val userId = userProfile?.userId ?: ""
    val cartItems by (if (userId.isNotEmpty()) cartRepo.getCartItems(userId) else kotlinx.coroutines.flow.flowOf(emptyList())).collectAsState(initial = emptyList())
    val cartCount = cartItems.sumOf { it.quantity }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(tonalElevation = 8.dp) {
                val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
                val currentDest = navBackStackEntry?.destination
                tabs.forEach { tab ->
                    NavigationBarItem(
                        icon = {
                            BadgedBox(badge = { if (tab is NavTab.Cart && cartCount > 0) Badge { Text(cartCount.toString()) } }) {
                                Icon(tab.icon, contentDescription = null)
                            }
                        },
                        label = { Text(tab.label) },
                        selected = currentDest?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            bottomNavController.navigate(tab.route) {
                                popUpTo(bottomNavController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = bottomNavController,
            startDestination = NavTab.Chat.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(300)) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) + fadeOut() }
        ) {
            composable(NavTab.Chat.route) { 
                ChatScreen(viewModel(factory = factory)) { id -> bottomNavController.navigate("meal_detail/$id") } 
            }
            
            composable(NavTab.Discovery.route) {
                val discVM: DiscoveryViewModel = viewModel(factory = factory)
                DiscoveryScreen(discVM, { id -> bottomNavController.navigate("meal_detail/$id") }, { meal ->
                    scope.launch { 
                        cartRepo.addToCart(userId, meal)
                        snackbarHostState.showSnackbar("已加入购物车", withDismissAction = true)
                    }
                })
            }

            composable(NavTab.Cart.route) { 
                CartScreen(viewModel(factory = factory)) { bottomNavController.navigate("checkout") } 
            }

            composable("checkout") {
                val addresses by addressRepo.getAddressesForUser(userId).collectAsState(initial = emptyList())
                CheckoutScreen(
                    viewModel = viewModel(factory = factory),
                    userProfile = userProfile ?: com.example.myapplication.data.local.UserProfile(),
                    addresses = addresses,
                    onBack = { bottomNavController.popBackStack() },
                    onNavigateToAddresses = { bottomNavController.navigate("addresses") }
                )
            }

            composable(NavTab.Profile.route) {
                ProfileScreen(
                    userPrefs = userPrefs, 
                    orderRepository = orderRepo, 
                    onNavigateToAddresses = { bottomNavController.navigate("addresses") },
                    onNavigateToFavorites = { bottomNavController.navigate("favorites") },
                    onNavigateToSettings = { bottomNavController.navigate("settings") },
                    onNavigateToWeight = { bottomNavController.navigate("weight_tracker") },
                    onNavigateToWater = { bottomNavController.navigate("water_tracker") },
                    onOrderClick = { id -> bottomNavController.navigate("order_detail/$id") },
                    onLogout = onLogout)
            }

            composable("addresses") { AddressScreen(userId, addressRepo) { bottomNavController.popBackStack() } }
            composable("favorites") { 
                val favVM: FavoritesViewModel = viewModel(factory = factory)
                FavoritesScreen(favVM, { bottomNavController.popBackStack() }, { id -> bottomNavController.navigate("meal_detail/$id") }, { meal ->
                    scope.launch { 
                        cartRepo.addToCart(userId, meal)
                        snackbarHostState.showSnackbar("已加入购物车")
                    }
                })
            }
            composable("settings") { SettingsScreen(viewModel(factory = factory)) { bottomNavController.popBackStack() } }
            composable("weight_tracker") { WeightTrackerScreen(userId, viewModel(factory = factory)) { bottomNavController.popBackStack() } }
            composable("water_tracker") { WaterTrackerScreen(userId, viewModel(factory = factory)) { bottomNavController.popBackStack() } }
            
            composable(
                "order_detail/{orderId}", 
                arguments = listOf(navArgument("orderId") { type = NavType.IntType }),
                deepLinks = listOf(navDeepLink { uriPattern = "smartdiet://order_detail/{orderId}" })
            ) { backStackEntry ->
                val orderId = backStackEntry.arguments?.getInt("orderId") ?: 0
                val detailVM: OrderDetailViewModel = viewModel(factory = factory)
                OrderDetailScreen(detailVM, orderId) { bottomNavController.popBackStack() }
            }

            composable("meal_detail/{mealId}", arguments = listOf(navArgument("mealId") { type = NavType.IntType })) { backStackEntry ->
                val mealId = backStackEntry.arguments?.getInt("mealId") ?: 0
                val detailVM: MealDetailViewModel = viewModel(factory = factory)
                MealDetailScreen(
                    viewModel = detailVM, 
                    mealId = mealId, 
                    onBack = { bottomNavController.popBackStack() }, 
                    onAddToCart = {
                        scope.launch {
                            detailVM.meal.value?.let { meal ->
                                cartRepo.addToCart(userId, meal)
                                snackbarHostState.showSnackbar("已加入购物车")
                            }
                        }
                    },
                    onBuyNow = {
                        scope.launch {
                            detailVM.meal.value?.let { meal ->
                                cartRepo.addToCart(userId, meal)
                                bottomNavController.navigate("checkout")
                            }
                        }
                    }
                )
            }
        }
    }
}
