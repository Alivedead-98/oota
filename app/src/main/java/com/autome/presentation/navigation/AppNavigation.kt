package com.autome.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.autome.presentation.screens.FlowBuilderScreen
import com.autome.presentation.screens.LogsScreen
import com.autome.presentation.screens.RuleEditorScreen
import com.autome.presentation.screens.RuleListScreen

sealed class Screen(val route: String) {
    object RuleList   : Screen("rule_list")
    object RuleEditor : Screen("rule_editor?ruleId={ruleId}") {
        fun createRoute(ruleId: String? = null) =
            if (ruleId != null) "rule_editor?ruleId=$ruleId" else "rule_editor"
    }
    object Logs        : Screen("logs")
    object FlowBuilder : Screen("flow_builder")
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.RuleList.route) {

        composable(Screen.RuleList.route) {
            RuleListScreen(
                onAddRule       = { navController.navigate(Screen.RuleEditor.createRoute()) },
                onEditRule      = { id -> navController.navigate(Screen.RuleEditor.createRoute(id)) },
                onViewLogs      = { navController.navigate(Screen.Logs.route) },
                onFlowBuilder   = { navController.navigate(Screen.FlowBuilder.route) }
            )
        }

        composable(
            route = Screen.RuleEditor.route,
            arguments = listOf(
                navArgument("ruleId") {
                    type     = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStack ->
            val ruleId = backStack.arguments?.getString("ruleId")
            RuleEditorScreen(
                ruleId    = ruleId,
                onSaved   = { navController.popBackStack() },
                onCancel  = { navController.popBackStack() }
            )
        }

        composable(Screen.Logs.route) {
            LogsScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.FlowBuilder.route) {
            FlowBuilderScreen(
                onSaved  = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }
    }
}
