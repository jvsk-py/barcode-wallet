package com.example.barcodewallet.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.barcodewallet.ui.addcode.AddCodeScreen
import com.example.barcodewallet.ui.home.HomeScreen
import com.example.barcodewallet.ui.viewcode.ViewCodeScreen
import com.example.barcodewallet.viewmodel.CodeViewModel

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object AddCode : Screen("add_code")
    object ViewCode : Screen("view_code/{codeId}") {
        fun createRoute(codeId: Int) = "view_code/$codeId"
    }
}

@Composable
fun NavGraph(
    navController: NavHostController,
    viewModel: CodeViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {

        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = viewModel,
                onAddClick = { navController.navigate(Screen.AddCode.route) },
                onItemClick = { codeId ->
                    navController.navigate(Screen.ViewCode.createRoute(codeId))
                }
            )
        }

        composable(Screen.AddCode.route) {
            AddCodeScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.ViewCode.route,
            arguments = listOf(navArgument("codeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val codeId = backStackEntry.arguments?.getInt("codeId")
            ViewCodeScreen(
                codeId = codeId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
