package org.kenjinx.android.views

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.SettingsViewModel

class MainView {
    companion object {
        @Composable
        fun Main(mainViewModel: MainViewModel) {
            val navController = rememberNavController()
            mainViewModel.navController = navController
            val startDestination = remember {
                if (isFirstRunCompleted(mainViewModel.activity)) "home" else "welcome"
            }

            NavHost(navController = navController, startDestination = startDestination) {
                composable("welcome") { WelcomeViews.Main(navController, mainViewModel) }
                composable("home") { HomeViews.Home(mainViewModel.homeViewModel, navController) }
                composable(
                    route = "saves/{titleId}",
                    arguments = listOf(navArgument("titleId") { type = NavType.StringType })
                ) { backStackEntry ->
                    SavesViews.Main(navController, mainViewModel, backStackEntry.arguments?.getString("titleId") ?: "")
                }
                composable(
                    route = "mods/{titleId}",
                    arguments = listOf(navArgument("titleId") { type = NavType.StringType })
                ) { backStackEntry ->
                    ModsViews.Main(navController, mainViewModel, backStackEntry.arguments?.getString("titleId") ?: "")
                }
                composable(
                    route = "cheats/{titleId}",
                    arguments = listOf(navArgument("titleId") { type = NavType.StringType })
                ) { backStackEntry ->
                    CheatsViews.Main(navController, mainViewModel, backStackEntry.arguments?.getString("titleId") ?: "")
                }
                composable(
                    route = "updates/{titleId}",
                    arguments = listOf(navArgument("titleId") { type = NavType.StringType })
                ) { backStackEntry ->
                    TitleUpdateViews.Main(navController, mainViewModel, backStackEntry.arguments?.getString("titleId") ?: "")
                }
                composable(
                    route = "dlc/{titleId}",
                    arguments = listOf(navArgument("titleId") { type = NavType.StringType })
                ) { backStackEntry ->
                    DlcViews.Main(navController, mainViewModel, backStackEntry.arguments?.getString("titleId") ?: "")
                }
                composable("driver") { VulkanDriverViews.Main(navController, mainViewModel) }
                composable("user") { UserViews.Main(mainViewModel) }
                composable("game") { GameViews.Main() }
                composable("settings") {
                    val settingsViewModel = remember { SettingsViewModel(mainViewModel.activity) }
                    SettingViews.Main(settingsViewModel, mainViewModel)
                }
            }
        }
    }
}
