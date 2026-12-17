package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.WildKingdomRepository
import com.example.model.CameraPerspective
import com.example.model.UserProfile
import com.example.ui.Arena1v1Screen
import com.example.ui.AuthScreen
import com.example.ui.BattleRoyaleScreen
import com.example.ui.FamilyScreen
import com.example.ui.MainMenuScreen
import com.example.ui.MultiplayerLeaderboardScreen
import com.example.ui.OpenWorldScreen
import com.example.ui.SpeciesSelectionScreen
import com.example.ui.TvGameHubScreen
import com.example.ui.UiState
import com.example.ui.WildKingdomViewModel
import com.example.ui.isAndroidTvDevice
import com.example.ui.theme.SavannaGold
import com.example.ui.theme.WildKingdomTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_MENU = "menu"
const val ROUTE_SPECIES = "species"
const val ROUTE_OPEN_WORLD = "open_world"
const val ROUTE_FAMILY = "family"
const val ROUTE_ARENA = "arena"
const val ROUTE_BATTLE_ROYALE = "battle_royale"
const val ROUTE_MULTIPLAYER = "multiplayer"

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WildKingdomTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            WildKingdomGameRoot(
                currentUserId = user.uid,
                displayName = user.displayName ?: "WildExplorer",
            )
        }
    }
}

@Composable
fun WildKingdomGameRoot(
    currentUserId: String,
    displayName: String,
) {
    val vm: WildKingdomViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WildKingdomViewModel(
                    repository = WildKingdomRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                )
            }
        },
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val familyState by vm.familyState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val publicRoomsState by vm.publicRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by vm.myRoomsState.collectAsStateWithLifecycle()
    val worldSim by vm.worldSim.collectAsStateWithLifecycle()
    val arenaState by vm.arenaState.collectAsStateWithLifecycle()
    val brState by vm.battleRoyale.collectAsStateWithLifecycle()
    val banner by vm.statusBanner.collectAsStateWithLifecycle()
    val audioMuted by vm.audioMuted.collectAsStateWithLifecycle()
    val tvViewEnabled by vm.tvViewEnabled.collectAsStateWithLifecycle()

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (isAndroidTvDevice(context)) {
            vm.setTvViewEnabled(true)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        if (banner != null) {
            snackbarHostState.showSnackbar(banner!!)
            vm.clearBanner()
        }
    }

    val navController = rememberNavController()
    val resolvedProfile = (profileState as? UiState.Success)?.data
        ?: UserProfile(userId = currentUserId, displayName = displayName)
    val familyCount = (familyState as? UiState.Success)?.data?.size ?: 0

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        if (profileState is UiState.Loading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SavannaGold)
            }
        } else {
            NavHost(
                navController = navController,
                startDestination = ROUTE_MENU,
            ) {
                composable(ROUTE_MENU) {
                    if (tvViewEnabled) {
                        TvGameHubScreen(
                            profileState = profileState,
                            familyCount = familyCount,
                            onToggleTvView = vm::toggleTvView,
                            onSelectEcosystem = { ecoId ->
                                vm.selectSpeciesAndEcosystem(resolvedProfile.activeSpeciesId, ecoId)
                            },
                            onNavigateOpenWorld = { godMode ->
                                vm.initWorldFromProfile(
                                    cameraOverride = if (godMode) CameraPerspective.GOD_MODE else CameraPerspective.THIRD_PERSON,
                                )
                                navController.navigate(ROUTE_OPEN_WORLD)
                            },
                            onNavigateSpecies = { navController.navigate(ROUTE_SPECIES) },
                            onNavigateFamily = { navController.navigate(ROUTE_FAMILY) },
                            onNavigateArena = { navController.navigate(ROUTE_ARENA) },
                            onNavigateBattleRoyale = { navController.navigate(ROUTE_BATTLE_ROYALE) },
                            onNavigateMultiplayer = { navController.navigate(ROUTE_MULTIPLAYER) },
                            innerPadding = innerPadding,
                        )
                    } else {
                        MainMenuScreen(
                            profileState = profileState,
                            familyCount = familyCount,
                            onToggleTvView = vm::toggleTvView,
                            onSelectEcosystem = { ecoId ->
                                vm.selectSpeciesAndEcosystem(resolvedProfile.activeSpeciesId, ecoId)
                            },
                            onNavigateOpenWorld = { godMode ->
                                vm.initWorldFromProfile(
                                    cameraOverride = if (godMode) CameraPerspective.GOD_MODE else CameraPerspective.THIRD_PERSON,
                                )
                                navController.navigate(ROUTE_OPEN_WORLD)
                            },
                            onNavigateSpecies = { navController.navigate(ROUTE_SPECIES) },
                            onNavigateFamily = { navController.navigate(ROUTE_FAMILY) },
                            onNavigateArena = { navController.navigate(ROUTE_ARENA) },
                            onNavigateBattleRoyale = { navController.navigate(ROUTE_BATTLE_ROYALE) },
                            onNavigateMultiplayer = { navController.navigate(ROUTE_MULTIPLAYER) },
                            innerPadding = innerPadding,
                        )
                    }
                }

                composable(ROUTE_SPECIES) {
                    SpeciesSelectionScreen(
                        profile = resolvedProfile,
                        isTvView = tvViewEnabled,
                        onSelectSpecies = { speciesId, ecoId ->
                            vm.selectSpeciesAndEcosystem(speciesId, ecoId)
                        },
                        onEvolveStat = { stat -> vm.evolveAttribute(stat) },
                        onBack = { navController.popBackStack() },
                        innerPadding = innerPadding,
                    )
                }

                composable(ROUTE_OPEN_WORLD) {
                    OpenWorldScreen(
                        profile = resolvedProfile,
                        simState = worldSim,
                        audioMuted = audioMuted,
                        isTvView = tvViewEnabled,
                        onSetRunning = vm::setWorldLoopRunning,
                        onJoystick = vm::setWorldJoystick,
                        onToggleSprint = vm::toggleSprint,
                        onToggleSleep = vm::toggleSleep,
                        onToggleScent = vm::toggleScentSense,
                        onToggleAudio = vm::toggleAudioMute,
                        onToggleTvView = vm::toggleTvView,
                        onCameraChange = vm::setCameraPerspective,
                        onPrimaryAction = vm::performWorldAction,
                        onSpecialAction = vm::triggerWorldSpecial,
                        onGodWeather = vm::godChangeWeather,
                        onGodSeason = vm::godChangeSeason,
                        onGodToggleDayNight = vm::godToggleDayNight,
                        onGodSpawn = vm::godSpawnWildlife,
                        onBack = { navController.popBackStack() },
                        innerPadding = innerPadding,
                    )
                }

                composable(ROUTE_FAMILY) {
                    FamilyScreen(
                        profile = resolvedProfile,
                        familyState = familyState,
                        isTvView = tvViewEnabled,
                        onCourtPartner = vm::courtPartnerInSpecies,
                        onCreateOffspring = vm::createOffspring,
                        onTrainMember = vm::trainFamilyMember,
                        onReleaseMember = vm::releaseFamilyMember,
                        onAdvanceGeneration = vm::advanceGeneration,
                        onBack = { navController.popBackStack() },
                        innerPadding = innerPadding,
                    )
                }

                composable(ROUTE_ARENA) {
                    Arena1v1Screen(
                        profile = resolvedProfile,
                        arenaState = arenaState,
                        isTvView = tvViewEnabled,
                        onToggleTvView = vm::toggleTvView,
                        onStartFight = vm::startArenaFight,
                        onAttack = vm::arenaAttack,
                        onDodge = vm::arenaDodge,
                        onStopArena = vm::stopArena,
                        onBack = { navController.popBackStack() },
                        innerPadding = innerPadding,
                    )
                }

                composable(ROUTE_BATTLE_ROYALE) {
                    BattleRoyaleScreen(
                        profile = resolvedProfile,
                        brState = brState,
                        isTvView = tvViewEnabled,
                        onToggleTvView = vm::toggleTvView,
                        onStartBr = vm::startBattleRoyale,
                        onJoystick = vm::setBattleRoyaleJoystick,
                        onStrike = vm::battleRoyaleAttack,
                        onAllianceOrBetray = vm::battleRoyaleAllyOrBetray,
                        onStopBr = vm::stopBattleRoyale,
                        onBack = { navController.popBackStack() },
                        innerPadding = innerPadding,
                    )
                }

                composable(ROUTE_MULTIPLAYER) {
                    MultiplayerLeaderboardScreen(
                        currentUserId = currentUserId,
                        profile = resolvedProfile,
                        publicRoomsState = publicRoomsState,
                        myRoomsState = myRoomsState,
                        leaderboardState = leaderboardState,
                        isTvView = tvViewEnabled,
                        onCreateRoom = vm::createMultiplayerRoom,
                        onJoinRoom = vm::joinMultiplayerRoom,
                        onLeaveRoom = vm::leaveMultiplayerRoom,
                        onUpdateClan = vm::updateClanName,
                        onBack = { navController.popBackStack() },
                        innerPadding = innerPadding,
                    )
                }
            }
        }
    }
}
