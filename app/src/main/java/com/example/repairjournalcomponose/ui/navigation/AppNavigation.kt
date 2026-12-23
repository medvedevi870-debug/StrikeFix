package com.example.repairjournalcomponose.ui.navigation

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.repairjournalcomponose.data.BoopFaceSettingsStore
import com.example.repairjournalcomponose.ui.BoopFaceMascot
import com.example.repairjournalcomponose.ui.BoopFacePointerController
import com.example.repairjournalcomponose.ui.LocalBoopFacePointer
import com.example.repairjournalcomponose.ui.screens.BoopFaceSettingsScreen
import com.example.repairjournalcomponose.ui.screens.DetailScreen
import com.example.repairjournalcomponose.ui.screens.FilterScreen
import com.example.repairjournalcomponose.ui.screens.FormScreen
import com.example.repairjournalcomponose.ui.screens.ListScreen
import com.example.repairjournalcomponose.ui.screens.LoginScreen
import com.example.repairjournalcomponose.ui.screens.RegisterScreen
import com.example.repairjournalcomponose.ui.trackBoopFaceScreenPointer
import com.example.repairjournalcomponose.viewmodel.AuthViewModel
import com.example.repairjournalcomponose.viewmodel.TicketViewModel
import kotlin.math.roundToInt

@Composable
fun AppNavigation(
    ticketViewModel: TicketViewModel,
    authViewModel: AuthViewModel,
    boopFaceStore: BoopFaceSettingsStore
) {
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val isCheckingSession by authViewModel.isCheckingSession.collectAsStateWithLifecycle()
    val pointerController = remember { BoopFacePointerController() }
    val boopConfig by boopFaceStore.config.collectAsStateWithLifecycle()

    LaunchedEffect(currentUser) {
        ticketViewModel.setCurrentUser(currentUser)
    }

    var floatOffsetX by remember { mutableFloatStateOf(-16f) }
    var floatOffsetY by remember { mutableFloatStateOf(-120f) }

    CompositionLocalProvider(LocalBoopFacePointer provides pointerController) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .trackBoopFaceScreenPointer(pointerController)
        ) {
            when {
                isCheckingSession -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                currentUser == null -> {
                    val authNavController = rememberNavController()
                    NavHost(navController = authNavController, startDestination = "login") {
                        composable("login") {
                            LoginScreen(
                                navController = authNavController,
                                authViewModel = authViewModel
                            )
                        }
                        composable("register") {
                            RegisterScreen(
                                navController = authNavController,
                                authViewModel = authViewModel
                            )
                        }
                    }
                }

                else -> {
                    val user = currentUser!!
                    val mainNavController = rememberNavController()
                    val backStackEntry by mainNavController.currentBackStackEntryAsState()
                    val currentRoute = backStackEntry?.destination?.route

                    NavHost(navController = mainNavController, startDestination = "list") {
                        composable("list") {
                            ListScreen(
                                navController = mainNavController,
                                viewModel = ticketViewModel,
                                boopFaceStore = boopFaceStore,
                                currentUser = user,
                                onLogout = { authViewModel.logout() }
                            )
                        }
                        composable(
                            route = "form?id={id}",
                            arguments = listOf(
                                navArgument("id") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                }
                            )
                        ) { backStack ->
                            val rawId = backStack.arguments?.getLong("id") ?: -1L
                            val ticketId = rawId.takeIf { it > 0L }
                            FormScreen(
                                navController = mainNavController,
                                viewModel = ticketViewModel,
                                currentUser = user,
                                ticketId = ticketId
                            )
                        }
                        composable(
                            route = "detail/{id}",
                            arguments = listOf(
                                navArgument("id") {
                                    type = NavType.LongType
                                }
                            )
                        ) { backStack ->
                            val id = backStack.arguments?.getLong("id") ?: -1L
                            DetailScreen(
                                navController = mainNavController,
                                ticketId = id,
                                viewModel = ticketViewModel,
                                currentUser = user
                            )
                        }
                        composable("filters") {
                            FilterScreen(mainNavController, ticketViewModel)
                        }
                        composable("boopface_settings") {
                            BoopFaceSettingsScreen(mainNavController, boopFaceStore)
                        }
                    }

                    if (boopConfig.enabled &&
                        boopConfig.floatingEverywhere &&
                        currentRoute != null &&
                        currentRoute != "list" &&
                        currentRoute != "boopface_settings"
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset { IntOffset(floatOffsetX.roundToInt(), floatOffsetY.roundToInt()) }
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        floatOffsetX += dragAmount.x
                                        floatOffsetY += dragAmount.y
                                    }
                                }
                        ) {
                            BoopFaceMascot(
                                config = boopConfig,
                                sizeOverride = 76.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
