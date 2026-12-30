package com.movie.ticket.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.movie.ticket.ui.coupon.CouponsScreen
import com.movie.ticket.ui.favorite.FavoritesScreen
import com.movie.ticket.ui.home.HomeScreen
import com.movie.ticket.ui.admin.AdminHomeScreen
import com.movie.ticket.ui.admin.AdminMovieScreen
import com.movie.ticket.ui.admin.AdminOrderScreen
import com.movie.ticket.ui.admin.AdminRefundScreen
import com.movie.ticket.ui.admin.AdminScheduleScreen
import com.movie.ticket.ui.admin.AdminTicketsScreen
import com.movie.ticket.ui.admin.AdminUserScreen
import com.movie.ticket.ui.admin.TicketVerifyScreen
import com.movie.ticket.ui.login.LoginScreen
import com.movie.ticket.ui.login.RegisterScreen
import com.movie.ticket.ui.message.MessagesScreen
import com.movie.ticket.ui.movie.MovieDetailScreen
import com.movie.ticket.ui.order.ChangeScreen
import com.movie.ticket.ui.order.MyChangesScreen
import com.movie.ticket.ui.order.OrderDetailScreen
import com.movie.ticket.ui.order.OrdersScreen
import com.movie.ticket.ui.profile.EditProfileScreen
import com.movie.ticket.ui.profile.MemberScreen
import com.movie.ticket.ui.profile.ProfileScreen
import com.movie.ticket.ui.seat.SeatSelectScreen
import com.movie.ticket.ui.showtime.ShowtimesScreen
import com.movie.ticket.ui.theme.CinemaColors

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val SHOWTIMES = "showtimes?movieId={movieId}&cinemaId={cinemaId}"
    const val MOVIE = "movie/{movieId}"
    const val SEAT = "seat/{scheduleId}"
    const val ORDER = "order/{orderNo}"
    const val CHANGE = "change?orderNo={orderNo}"
    const val MY_CHANGES = "myChanges"
    const val COUPONS = "coupons"
    const val FAVORITES = "favorites"
    const val MESSAGES = "messages"
    const val MEMBER = "member"
    const val EDIT_PROFILE = "editProfile"

    // 管理员功能
    const val ADMIN = "admin"
    const val ADMIN_VERIFY = "admin/verify"
    const val ADMIN_TICKETS = "admin/tickets?keyword={keyword}"
    const val ADMIN_ORDERS = "admin/orders"
    const val ADMIN_REFUNDS = "admin/refunds"
    const val ADMIN_SCHEDULES = "admin/schedules"
    const val ADMIN_MOVIES = "admin/movies"
    const val ADMIN_USERS = "admin/users"

    fun showtimes(movieId: Long? = null, cinemaId: Long? = null): String =
        "showtimes?movieId=${movieId ?: 0}&cinemaId=${cinemaId ?: 0}"

    fun movie(id: Long): String = "movie/$id"    fun seat(id: Long): String = "seat/$id"
    fun order(orderNo: String): String = "order/$orderNo"
    fun change(orderNo: String): String = "change?orderNo=$orderNo"

    /** 电子票管理页，可按订单号预置搜索关键字 */
    fun adminTickets(keyword: String? = null): String =
        "admin/tickets?keyword=${keyword.orEmpty()}"
}

private val MAIN_ROUTES = setOf("home", "showtimes", "orders", "profile")

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route?.substringBefore("?")

    Scaffold(
        containerColor = CinemaColors.Page,
        bottomBar = {
            if (currentRoute != null && currentRoute in MAIN_ROUTES) {
                AppBottomBar(currentRoute = currentRoute) { route ->
                    navController.navigate(if (route == "showtimes") Routes.showtimes() else route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onMovieClick = { navController.navigate(Routes.movie(it)) },
                    onBuy = { navController.navigate(Routes.showtimes(movieId = it)) },
                    onCinemaClick = { navController.navigate(Routes.showtimes(cinemaId = it)) },
                    onShowtimes = { navController.navigate(Routes.showtimes()) }
                )
            }

            composable(
                route = Routes.SHOWTIMES,
                arguments = listOf(
                    navArgument("movieId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("cinemaId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    }
                )
            ) { entry ->
                val movieId = entry.arguments?.getLong("movieId")?.takeIf { it > 0 }
                val cinemaId = entry.arguments?.getLong("cinemaId")?.takeIf { it > 0 }
                ShowtimesScreen(
                    initialMovieId = movieId,
                    initialCinemaId = cinemaId,
                    onBack = { navController.popBackStack() },
                    onSeat = { navController.navigate(Routes.seat(it)) }
                )
            }

            composable(Routes.LOGIN) {
                LoginScreen(
                    onBack = { navController.popBackStack() },
                    onLoggedIn = { navController.popBackStack() },
                    onRegister = { navController.navigate(Routes.REGISTER) }
                )
            }

            composable(Routes.REGISTER) {
                RegisterScreen(
                    onBack = { navController.popBackStack() },
                    onRegistered = {
                        val popped = navController.popBackStack(Routes.LOGIN, inclusive = true)
                        if (!popped) {
                            navController.navigate(Routes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }
                    },
                    onLogin = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.MOVIE,
                arguments = listOf(navArgument("movieId") { type = NavType.LongType })
            ) { entry ->
                val movieId = entry.arguments?.getLong("movieId") ?: 0L
                MovieDetailScreen(
                    movieId = movieId,
                    onBack = { navController.popBackStack() },
                    onBuy = { navController.navigate(Routes.showtimes(movieId = it)) },
                    onSeat = { navController.navigate(Routes.seat(it)) },
                    onShowtimes = { navController.navigate(Routes.showtimes(movieId = movieId)) },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(
                route = Routes.SEAT,
                arguments = listOf(navArgument("scheduleId") { type = NavType.LongType })
            ) { entry ->
                val scheduleId = entry.arguments?.getLong("scheduleId") ?: 0L
                SeatSelectScreen(
                    scheduleId = scheduleId,
                    onBack = { navController.popBackStack() },
                    onOrderCreated = { orderNo ->
                        navController.navigate(Routes.order(orderNo)) {
                            popUpTo(Routes.SEAT) { inclusive = true }
                        }
                    },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.ORDERS) {
                OrdersScreen(
                    onOpenOrder = { navController.navigate(Routes.order(it)) },
                    onChange = { navController.navigate(Routes.change(it)) },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(
                route = Routes.ORDER,
                arguments = listOf(navArgument("orderNo") { type = NavType.StringType })
            ) { entry ->
                val orderNo = entry.arguments?.getString("orderNo").orEmpty()
                OrderDetailScreen(
                    orderNo = orderNo,
                    onBack = { navController.popBackStack() },
                    onChange = { navController.navigate(Routes.change(it)) },
                    onDeleted = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(
                route = Routes.CHANGE,
                arguments = listOf(
                    navArgument("orderNo") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val orderNo = entry.arguments?.getString("orderNo").orEmpty()
                ChangeScreen(
                    orderNo = orderNo,
                    onBack = { navController.popBackStack() },
                    onChanged = {
                        navController.popBackStack()
                    },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.MY_CHANGES) {
                MyChangesScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onOrders = {
                        navController.navigate(Routes.ORDERS) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onCoupons = { navController.navigate(Routes.COUPONS) },
                    onFavorites = { navController.navigate(Routes.FAVORITES) },
                    onMessages = { navController.navigate(Routes.MESSAGES) },
                    onMember = { navController.navigate(Routes.MEMBER) },
                    onChanges = { navController.navigate(Routes.MY_CHANGES) },
                    onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                    onAdmin = { navController.navigate(Routes.ADMIN) },
                    onAdminVerify = { navController.navigate(Routes.ADMIN_VERIFY) }
                )
            }

            composable(Routes.COUPONS) {
                CouponsScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onBrowseShowtimes = { navController.navigate(Routes.showtimes()) }
                )
            }

            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { navController.navigate(Routes.movie(it)) },
                    onBuy = { navController.navigate(Routes.showtimes(movieId = it)) },
                    onShowtimes = { navController.navigate(Routes.showtimes()) },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.MESSAGES) {
                MessagesScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.MEMBER) {
                MemberScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.EDIT_PROFILE) {
                EditProfileScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            // ---------------- 管理后台（管理员权限） ----------------
            composable(Routes.ADMIN) {
                AdminHomeScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onVerify = { navController.navigate(Routes.ADMIN_VERIFY) },
                    onTickets = { navController.navigate(Routes.adminTickets()) },
                    onOrders = { navController.navigate(Routes.ADMIN_ORDERS) },
                    onMovies = { navController.navigate(Routes.ADMIN_MOVIES) },
                    onUsers = { navController.navigate(Routes.ADMIN_USERS) },
                    onRefunds = { navController.navigate(Routes.ADMIN_REFUNDS) },
                    onSchedules = { navController.navigate(Routes.ADMIN_SCHEDULES) }
                )
            }

            composable(Routes.ADMIN_VERIFY) {
                TicketVerifyScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(
                route = Routes.ADMIN_TICKETS,
                arguments = listOf(
                    navArgument("keyword") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                AdminTicketsScreen(
                    initialKeyword = entry.arguments?.getString("keyword").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.ADMIN_ORDERS) {
                AdminOrderScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onOpenTickets = { navController.navigate(Routes.adminTickets(it)) }
                )
            }

            composable(Routes.ADMIN_MOVIES) {
                AdminMovieScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.ADMIN_USERS) {
                AdminUserScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.ADMIN_REFUNDS) {
                AdminRefundScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }

            composable(Routes.ADMIN_SCHEDULES) {
                AdminScheduleScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.LOGIN) }
                )
            }
        }
    }
}

@Composable
private fun AppBottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    val items: List<Triple<String, String, ImageVector>> = listOf(
        Triple("home", "首页", Icons.Filled.Home),
        Triple("showtimes", "场次", Icons.Filled.DateRange),
        Triple("orders", "订单", Icons.Filled.ReceiptLong),
        Triple("profile", "我的", Icons.Filled.Person)
    )
    NavigationBar(
        containerColor = CinemaColors.Surface,
        tonalElevation = 0.dp
    ) {
        items.forEach { (route, label, icon) ->
            NavigationBarItem(
                selected = currentRoute == route,
                onClick = { onNavigate(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CinemaColors.Primary,
                    selectedTextColor = CinemaColors.Primary,
                    unselectedIconColor = CinemaColors.TextMuted,
                    unselectedTextColor = CinemaColors.TextMuted,
                    indicatorColor = CinemaColors.Primary.copy(alpha = 0.14f)
                )
            )
        }
    }
}
