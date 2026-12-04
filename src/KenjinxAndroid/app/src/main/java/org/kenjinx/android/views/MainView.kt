package org.kenjinx.android.views

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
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
                composable("saves") { SavesViews.Main(navController, mainViewModel) }
                composable("mods") { ModsViews.Main(navController, mainViewModel) }
                composable("cheats") { CheatsViews.Main(navController, mainViewModel) }
                composable("updates") { TitleUpdateViews.Main(navController, mainViewModel) }
                composable("dlc") { DlcViews.Main(navController, mainViewModel) }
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
