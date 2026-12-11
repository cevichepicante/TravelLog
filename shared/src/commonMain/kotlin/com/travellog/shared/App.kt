package com.travellog.shared

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.travellog.core.ui.component.TravelLogBottomBar
import com.travellog.core.ui.theme.TravelLogTheme
import com.travellog.shared.navigation.AppNavHost
import com.travellog.shared.navigation.Route

/** Android(MainActivity)와 iOS(MainViewController)가 함께 쓰는 앱 화면. Koin은 호출 전에 시작되어 있어야 한다. */
@Composable
fun App() {
    TravelLogTheme {
        val navController = rememberNavController()
        val currentBackStack by navController.currentBackStackEntryAsState()
        val currentRoute = currentBackStack?.destination?.route

        // 탭 바를 숨길 화면 목록
        val hideBottomBar = currentRoute?.startsWith("trip_detail/") == true ||
            currentRoute == Route.AddRecord.route

        Scaffold(
            bottomBar = {
                if (!hideBottomBar) {
                    TravelLogBottomBar(
                        currentRoute = currentRoute,
                        onTabSelected = { tab ->
                            navController.navigate(tab.route) {
                                popUpTo(Route.Map.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onAddClick = { navController.navigate(Route.AddRecord.route) },
                    )
                }
            },
        ) { innerPadding ->
            AppNavHost(navController = navController, modifier = Modifier.padding(innerPadding))
        }
    }
}
