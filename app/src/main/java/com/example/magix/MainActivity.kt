package com.example.magix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.magix.ui.screens.TripDetailScreen
import com.example.magix.ui.screens.TripListScreen
import com.example.magix.ui.theme.MagixTheme
import com.example.magix.ui.viewmodel.TripViewModel
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalSharedTransitionApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MagixTheme {
                val navController = rememberNavController()
                val viewModel: TripViewModel = koinViewModel()
                val uiState by viewModel.uiState.collectAsState()

                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = "trip_list"
                    ) {
                        composable("trip_list") {
                            TripListScreen(
                                trips = uiState.trips,
                                isGenerating = uiState.isGenerating,
                                onTripClick = { id -> navController.navigate("trip_detail/$id") },
                                onGenerateClick = { loc, bud, days -> viewModel.generateTrip(loc, bud, days) },
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@composable
                            )
                        }
                        composable(
                            route = "trip_detail/{tripId}",
                            arguments = listOf(navArgument("tripId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
                            TripDetailScreen(
                                tripId = tripId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@composable
                            )
                        }
                    }
                }
            }
        }
    }
}