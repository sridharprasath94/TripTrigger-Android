package com.flash.triptrigger.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.flash.triptrigger.feature.map.presentation.screen.MapScreen

@Composable
fun NavGraph() {

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "map"
    ) {

        composable("map") {
            MapScreen()
        }
    }
}