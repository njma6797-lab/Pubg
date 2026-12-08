package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.NegmViewModel
import com.example.model.AppLanguage
import com.example.model.StringsProvider
import com.example.ui.screens.CharacterCustomizationScreen
import com.example.ui.screens.CharacterSelectionScreen
import com.example.ui.screens.CreateRoomScreen
import com.example.ui.screens.GameModeScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.JoinRoomScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.LocalMultiplayerScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.NegmBattleTheme

@Composable
fun NegmAppRoot(vm: NegmViewModel) {
    val profile by vm.profileState.collectAsStateWithLifecycle()
    val isArabic = profile.settings.language == AppLanguage.AR
    val strings = StringsProvider.get(profile.settings.language)
    val navController = rememberNavController()

    NegmBattleTheme(isArabic = isArabic) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            NavHost(
                navController = navController,
                startDestination = ScreenRoutes.SPLASH,
            ) {
                composable(ScreenRoutes.SPLASH) {
                    SplashScreen(
                        strings = strings,
                        onSplashFinished = {
                            val next = if (profile.loggedIn) ScreenRoutes.MAIN_MENU else ScreenRoutes.LOGIN
                            navController.navigate(next) {
                                popUpTo(ScreenRoutes.SPLASH) { inclusive = true }
                            }
                        },
                    )
                }

                composable(ScreenRoutes.LOGIN) {
                    LoginScreen(
                        vm = vm,
                        strings = strings,
                        onContinue = {
                            navController.navigate(ScreenRoutes.MAIN_MENU) {
                                popUpTo(ScreenRoutes.LOGIN) { inclusive = true }
                            }
                        },
                    )
                }

                composable(ScreenRoutes.MAIN_MENU) {
                    MainMenuScreen(
                        vm = vm,
                        strings = strings,
                        onNavigate = { route ->
                            if (route == ScreenRoutes.LOADING) {
                                navController.navigate(ScreenRoutes.LOADING)
                            } else {
                                navController.navigate(route)
                            }
                        },
                    )
                }

                composable(ScreenRoutes.CHARACTER_SELECT) {
                    CharacterSelectionScreen(
                        vm = vm,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onOpenCustomize = { navController.navigate(ScreenRoutes.CHARACTER_CUSTOMIZE) },
                    )
                }

                composable(ScreenRoutes.CHARACTER_CUSTOMIZE) {
                    CharacterCustomizationScreen(
                        vm = vm,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(ScreenRoutes.INVENTORY) {
                    InventoryScreen(
                        vm = vm,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(ScreenRoutes.GAME_MODE) {
                    GameModeScreen(
                        vm = vm,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onDeploySolo = { navController.navigate(ScreenRoutes.LOADING) },
                        onOpenLan = { navController.navigate(ScreenRoutes.LOCAL_MULTIPLAYER) },
                    )
                }

                composable(ScreenRoutes.LOCAL_MULTIPLAYER) {
                    LocalMultiplayerScreen(
                        vm = vm,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onCreateRoom = { navController.navigate(ScreenRoutes.CREATE_ROOM) },
                        onJoinRoom = { navController.navigate(ScreenRoutes.JOIN_ROOM) },
                    )
                }

                composable(ScreenRoutes.CREATE_ROOM) {
                    CreateRoomScreen(
                        vm = vm,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onRoomCreated = {
                            navController.navigate(ScreenRoutes.LOBBY) {
                                popUpTo(ScreenRoutes.CREATE_ROOM) { inclusive = true }
                            }
                        },
                    )
                }

                composable(ScreenRoutes.JOIN_ROOM) {
                    JoinRoomScreen(
                        vm = vm,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onJoinedLobby = {
                            navController.navigate(ScreenRoutes.LOBBY) {
                                popUpTo(ScreenRoutes.JOIN_ROOM) { inclusive = true }
                            }
                        },
                    )
                }

                composable(ScreenRoutes.LOBBY) {
                    LobbyScreen(
                        vm = vm,
                        strings = strings,
                        onLeaveLobby = {
                            navController.navigate(ScreenRoutes.LOCAL_MULTIPLAYER) {
                                popUpTo(ScreenRoutes.LOBBY) { inclusive = true }
                            }
                        },
                        onMatchStarting = {
                            navController.navigate(ScreenRoutes.LOADING) {
                                popUpTo(ScreenRoutes.LOBBY) { inclusive = true }
                            }
                        },
                    )
                }

                composable(ScreenRoutes.LOADING) {
                    LoadingScreen(
                        vm = vm,
                        strings = strings,
                        onLoaded = {
                            navController.navigate(ScreenRoutes.GAMEPLAY) {
                                popUpTo(ScreenRoutes.LOADING) { inclusive = true }
                            }
                        },
                    )
                }

                composable(ScreenRoutes.GAMEPLAY) {
                    GameplayScreen(
                        vm = vm,
                        strings = strings,
                        onMatchEnded = {
                            navController.navigate(ScreenRoutes.RESULTS) {
                                popUpTo(ScreenRoutes.GAMEPLAY) { inclusive = true }
                            }
                        },
                        onExitToMenu = {
                            navController.navigate(ScreenRoutes.MAIN_MENU) {
                                popUpTo(ScreenRoutes.MAIN_MENU) { inclusive = false }
                            }
                        },
                    )
                }

                composable(ScreenRoutes.RESULTS) {
                    ResultsScreen(
                        vm = vm,
                        strings = strings,
                        onPlayAgain = {
                            navController.navigate(ScreenRoutes.LOADING) {
                                popUpTo(ScreenRoutes.RESULTS) { inclusive = true }
                            }
                        },
                        onReturnMenu = {
                            navController.navigate(ScreenRoutes.MAIN_MENU) {
                                popUpTo(ScreenRoutes.MAIN_MENU) { inclusive = false }
                            }
                        },
                    )
                }

                composable(ScreenRoutes.SETTINGS) {
                    SettingsScreen(
                        vm = vm,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
