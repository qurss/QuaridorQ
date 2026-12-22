package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptSilentGoogleSignIn
import com.example.auth.safeCreateCredentialManager
import com.example.auth.signOutGoogle
import com.example.data.FirebaseGuard
import com.example.game.AiDifficulty
import com.example.ui.AppOverlayScreen
import com.example.ui.MainTab
import com.example.ui.QuoridorViewModel
import com.example.game.CustomGameRules
import com.example.ui.screens.AiSetupScreen
import com.example.ui.screens.CosmeticsScreen
import com.example.ui.screens.CustomMatchScreen
import com.example.ui.screens.DailyQuestsScreen
import com.example.ui.screens.EntryLoginScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomePlayScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.OnlineMatchmakingScreen
import com.example.ui.screens.PrivateRoomScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PuzzlesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SocialScreen
import com.example.ui.screens.TournamentCupScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.theme.QuoridorTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val vm: QuoridorViewModel = viewModel(factory = QuoridorViewModel.Factory(context))
            val settings by vm.settings.collectAsStateWithLifecycle()

            QuoridorTheme(
                themeMode = settings.uiThemeMode,
                accentPaletteId = settings.accentPaletteId
            ) {
                QuoridorRootApp(vm = vm)
            }
        }
    }
}

@Composable
fun QuoridorRootApp(vm: QuoridorViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { safeCreateCredentialManager(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val showEntry by vm.showEntryScreen.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val overlay by vm.overlayScreen.collectAsStateWithLifecycle()
    val customInitialInfinite by vm.customInitialInfinite.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val currentUserId by vm.currentUserId.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val localMatches by vm.localMatches.collectAsStateWithLifecycle()
    val activeOnlineMatches by vm.activeOnlineMatches.collectAsStateWithLifecycle()
    val queueTicket by vm.queueTicket.collectAsStateWithLifecycle()
    val currentRoom by vm.currentRoom.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val friendRequests by vm.friendRequests.collectAsStateWithLifecycle()
    val roomInvites by vm.roomInvites.collectAsStateWithLifecycle()
    val leaderboardWeekly by vm.leaderboardWeekly.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val searchResult by vm.searchResult.collectAsStateWithLifecycle()
    val searchError by vm.searchError.collectAsStateWithLifecycle()
    val gameUi by vm.gameUi.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
    val firebaseStatus by vm.firebaseStatus.collectAsStateWithLifecycle()

    // Observe Firebase Auth state & silently restore previously authorized Google session
    DisposableEffect(Unit) {
        val auth = FirebaseGuard.safeAuth(context)
        val listener = FirebaseAuth.AuthStateListener { a ->
            val user = a.currentUser
            vm.onAuthStateChanged(user?.uid, user?.displayName)
        }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        vm.refreshFirebaseStatus(context)
        attemptSilentGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onSuccess = {
                val u = FirebaseGuard.safeAuth(context)?.currentUser
                vm.onAuthStateChanged(u?.uid, u?.displayName)
                vm.refreshFirebaseStatus(context)
            },
            onUnauthenticated = {
                vm.refreshFirebaseStatus(context)
            }
        )
    }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearSnackbar()
        }
    }

    var entryAuthError by remember { mutableStateOf<String?>(null) }

    val onAuthSuccess: () -> Unit = {
        entryAuthError = null
        val u = FirebaseGuard.safeAuth(context)?.currentUser
        vm.onAuthStateChanged(u?.uid, u?.displayName)
        vm.refreshFirebaseStatus(context)
        vm.enterLobby()
        vm.showMessage("Google hesabınızla giriş yapıldı.")
    }
    val onAuthError: (String) -> Unit = { msg ->
        if (showEntry) {
            entryAuthError = msg
        } else {
            vm.showMessage(msg)
        }
    }

    if (showEntry) {
        EntryLoginScreen(
            userProfile = userProfile,
            lowPerformanceMode = settings.lowPerformanceMode,
            authErrorMessage = entryAuthError,
            snackbarHostState = snackbarHostState,
            onDismissError = { entryAuthError = null },
            onContinueSignedIn = {
                entryAuthError = null
                vm.enterLobby()
            },
            onPlayAsGuest = {
                entryAuthError = null
                vm.enterLobby()
            },
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp
        val showChrome = overlay is AppOverlayScreen.None

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelTr
                                    )
                                },
                                label = { Text(tab.labelTr, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        MainTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelTr
                                    )
                                },
                                label = { Text(tab.labelTr) },
                                modifier = Modifier.testTag("${tab.testTag}_rail")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val active = overlay) {
                        AppOverlayScreen.AiSetup -> {
                            AiSetupScreen(
                                currentRatingHint = userProfile?.elo?.toInt() ?: settings.guestRatingEstimate,
                                onBack = { vm.closeOverlay() },
                                onOpenCustomMatch = { vm.openCustomMatch(initialInfiniteWalls = false) },
                                onStart = { count, diff, timer -> vm.startAiMatch(count, diff, timer) }
                            )
                        }
                        AppOverlayScreen.CustomMatch -> {
                            CustomMatchScreen(
                                boardThemeId = settings.boardThemeId,
                                wallStyleId = settings.wallStyleId,
                                defaultPlayerName = userProfile?.username ?: settings.guestDisplayName,
                                initialInfiniteWalls = customInitialInfinite,
                                onBack = { vm.closeOverlay() },
                                onStartCustomMatch = { vsAi, count, diff, rules ->
                                    vm.startCustomMatch(vsAi, count, diff, rules)
                                }
                            )
                        }
                        AppOverlayScreen.OnlineMatchmaking -> {
                            OnlineMatchmakingScreen(
                                userProfile = userProfile,
                                queueTicket = queueTicket,
                                onBack = { vm.closeOverlay() },
                                onStartQueue = { count, ranked -> vm.startMatchmaking(count, ranked) },
                                onCancelQueue = { vm.cancelMatchmaking() },
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = onAuthError
                            )
                        }
                        is AppOverlayScreen.PrivateRoomLobby -> {
                            PrivateRoomScreen(
                                userProfile = userProfile,
                                currentRoom = currentRoom,
                                friends = friends,
                                onBack = { vm.closeOverlay() },
                                onCreateRoom = { count, allowUndo, timer -> vm.createPrivateRoom(count, allowUndo, timer) },
                                onJoinRoom = { code -> vm.joinPrivateRoom(code) },
                                onToggleReady = { ready -> vm.toggleRoomReady(ready) },
                                onUpdateRoomSettings = { c, u, t -> vm.updateRoomSettings(c, u, t) },
                                onInviteFriend = { f -> vm.inviteFriendToRoom(f) },
                                onStartMatch = { vm.startRoomMatch() },
                                onCopyMessage = { msg ->
                                    vm.onCodeCopied()
                                    vm.showMessage(msg)
                                },
                                onAuthSuccess = onAuthSuccess,
                                onAuthError = onAuthError
                            )
                        }
                        AppOverlayScreen.Puzzles -> {
                            PuzzlesScreen(
                                settings = settings,
                                onBack = { vm.closeOverlay() },
                                onPuzzleSolved = { vm.onPuzzleSolved(it) }
                            )
                        }
                        AppOverlayScreen.Tutorial -> {
                            TutorialScreen(
                                settings = settings,
                                onBack = { vm.closeOverlay() },
                                onStartPracticeMatch = {
                                    vm.startAiMatch(2, AiDifficulty.KOLAY, 60)
                                }
                            )
                        }
                        AppOverlayScreen.TournamentCup -> {
                            TournamentCupScreen(
                                settings = settings,
                                onBack = { vm.closeOverlay() },
                                onStartRound = { roundIdx -> vm.startTournamentRound(roundIdx) },
                                onResetCup = { vm.resetTournamentCup() }
                            )
                        }
                        AppOverlayScreen.DailyQuests -> {
                            DailyQuestsScreen(
                                settings = settings,
                                onBack = { vm.closeOverlay() },
                                onClaimQuest = { qId -> vm.claimDailyQuest(qId) }
                            )
                        }
                        AppOverlayScreen.Cosmetics -> {
                            CosmeticsScreen(
                                settings = settings,
                                progress = vm.currentCosmeticProgress(settings, userProfile),
                                avatarId = userProfile?.avatarId ?: settings.selectedAvatarId,
                                onBack = { vm.closeOverlay() },
                                onSelectFrame = { vm.selectProfileFrame(it) },
                                onSelectAura = { vm.selectPawnAura(it) },
                                onSelectMoveAnim = { vm.selectMoveAnim(it) },
                                onSelectWallEffect = { vm.selectWallEffect(it) },
                                onSelectTitle = { vm.selectPlayerTitle(it) },
                                onPreviewFrameSound = { vm.playFramePreview(it) },
                                onPreviewAuraSound = { vm.playAuraPreview(it) },
                                onPreviewMoveSound = { vm.playMoveAnimPreview(it) },
                                onPreviewWallSound = { vm.playWallEffectPreview(it) },
                                onPreviewTitleSound = { vm.playTitlePreview(it) },
                                onSelectSoundTheme = { id ->
                                    vm.updateSettings { it.copy(soundThemeId = id) }
                                    vm.testSoundPreview()
                                },
                                onPreviewSoundCue = { vm.playSoundCuePreview(it) }
                            )
                        }
                        AppOverlayScreen.ActiveGame -> {
                            GameScreen(
                                ui = gameUi,
                                settings = settings,
                                currentUserId = currentUserId,
                                onBack = { vm.closeOverlay() },
                                onSetInputMode = { vm.setInputMode(it) },
                                onRotateWall = { vm.toggleWallOrientation() },
                                onCellTapped = { vm.onCellTapped(it) },
                                onWallAnchorTapped = { r, c -> vm.onWallAnchorTapped(r, c) },
                                onConfirmWall = { vm.confirmPreviewWall() },
                                onClearPreviewWall = { vm.clearPreviewWall() },
                                onMoveCursor = { dr, dc -> vm.moveKeyboardCursor(dr, dc) },
                                onConfirmCursor = { vm.confirmKeyboardCursor() },
                                onUndo = { vm.requestUndo() },
                                onRespondOnlineUndo = { vm.respondOnlineUndo(it) },
                                onHint = { vm.requestHint() },
                                onResign = { vm.resignMatch() },
                                onEnterAnalysis = { vm.enterAnalysisReplay() },
                                onScrubReplay = { vm.scrubReplay(it) },
                                onPlayAgain = {
                                    when (gameUi.mode) {
                                        com.example.game.GameMode.LOCAL_2P -> vm.startLocal2pMatch(gameUi.turnTimeSec)
                                        com.example.game.GameMode.TOURNAMENT -> vm.startTournamentRound(settings.tournamentRound)
                                        com.example.game.GameMode.CUSTOM -> {
                                            val rules = gameUi.lastCustomRules ?: gameUi.gameState.rules
                                            vm.startCustomMatch(gameUi.lastCustomVsAi, gameUi.gameState.playerCount, gameUi.aiDifficulty, rules)
                                        }
                                        else -> vm.startAiMatch(gameUi.gameState.playerCount, gameUi.aiDifficulty, gameUi.turnTimeSec)
                                    }
                                },
                                onToggleFlipBoard = { vm.toggleBoardFlip() },
                                onToggleSound = { vm.toggleSoundMuted() },
                                onTogglePathHint = { vm.toggleShortestPathHint() },
                                onEmote = { vm.onEmotePlayed() }
                            )
                        }
                        AppOverlayScreen.None -> {
                            when (selectedTab) {
                                MainTab.PLAY -> HomePlayScreen(
                                    userProfile = userProfile,
                                    settings = settings,
                                    activeOnlineMatches = activeOnlineMatches,
                                    onQuickPlayAi = {
                                        vm.startAiMatch(
                                            playerCount = 2,
                                            difficulty = AiDifficulty.UYARLANABILIR,
                                            turnTimeSec = 60
                                        )
                                    },
                                    onOpenAiSetup = { vm.navigateOverlay(AppOverlayScreen.AiSetup) },
                                    onStartLocal2p = { vm.startLocal2pMatch() },
                                    onOpenOnlineMatchmaking = { vm.navigateOverlay(AppOverlayScreen.OnlineMatchmaking) },
                                    onOpenPrivateRoom = { vm.navigateOverlay(AppOverlayScreen.PrivateRoomLobby()) },
                                    onOpenPuzzles = { vm.navigateOverlay(AppOverlayScreen.Puzzles) },
                                    onOpenTournamentCup = { vm.navigateOverlay(AppOverlayScreen.TournamentCup) },
                                    onOpenDailyQuests = { vm.navigateOverlay(AppOverlayScreen.DailyQuests) },
                                    onOpenTutorial = { vm.navigateOverlay(AppOverlayScreen.Tutorial) },
                                    onOpenCosmetics = { vm.navigateOverlay(AppOverlayScreen.Cosmetics) },
                                    onOpenCustomMatch = { vm.openCustomMatch(initialInfiniteWalls = false) },
                                    onQuickInfiniteWalls = {
                                        vm.startCustomMatch(
                                            vsAi = true,
                                            playerCount = 2,
                                            difficulty = AiDifficulty.ORTA,
                                            rules = CustomGameRules(
                                                infiniteWalls = true,
                                                turnTimeSec = 45,
                                                allowUndo = true,
                                                allowHints = true
                                            )
                                        )
                                    },
                                    onResumeOnlineMatch = { matchId -> vm.openOnlineMatch(matchId) },
                                    onAuthSuccess = onAuthSuccess,
                                    onAuthError = onAuthError
                                )
                                MainTab.SOCIAL -> SocialScreen(
                                    userProfile = userProfile,
                                    friends = friends,
                                    friendRequests = friendRequests,
                                    roomInvites = roomInvites,
                                    searchResult = searchResult,
                                    searchError = searchError,
                                    onSearch = { vm.searchPlayer(it) },
                                    onSendFriendRequest = { vm.sendFriendRequest(it) },
                                    onRespondFriendRequest = { req, accept -> vm.respondFriendRequest(req, accept) },
                                    onRemoveFriend = { vm.removeFriend(it) },
                                    onAcceptInvite = { vm.acceptRoomInvite(it) },
                                    onDeclineInvite = { vm.declineRoomInvite(it) },
                                    onAuthSuccess = onAuthSuccess,
                                    onAuthError = onAuthError
                                )
                                MainTab.LEADERBOARD -> LeaderboardScreen(
                                    userProfile = userProfile,
                                    weeklyMode = leaderboardWeekly,
                                    leaderboardState = leaderboardState,
                                    onToggleWeekly = { vm.setLeaderboardWeekly(it) },
                                    onAddFriend = { vm.sendFriendRequest(it) },
                                    onAuthSuccess = onAuthSuccess,
                                    onAuthError = onAuthError
                                )
                                MainTab.PROFILE -> ProfileScreen(
                                    userProfile = userProfile,
                                    settings = settings,
                                    localMatches = localMatches,
                                    onSaveProfile = { name, bio, avatar -> vm.saveProfile(name, bio, avatar) },
                                    onAnalyzeMatch = { vm.openAnalysisFromLocal(it) },
                                    onOpenCosmetics = { vm.navigateOverlay(AppOverlayScreen.Cosmetics) },
                                    onReturnToEntry = { vm.returnToEntryScreen() },
                                    onSignOut = {
                                        signOutGoogle(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeSignOut = { vm.cleanupBeforeSignOut() },
                                            onComplete = {
                                                vm.onAuthStateChanged(null, null)
                                                vm.showMessage("Hesabınızdan çıkış yapıldı.")
                                            }
                                        )
                                    },
                                    onAuthSuccess = onAuthSuccess,
                                    onAuthError = onAuthError
                                )
                                MainTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    onUpdateSettings = { vm.updateSettings(it) },
                                    onApplyLookPreset = { vm.applyLookPreset(it) },
                                    onTestSound = { vm.testSoundPreview() },
                                    firebaseStatus = firebaseStatus,
                                    onTestFirebaseConnection = { vm.testFirebaseConnection(context) },
                                    onOpenSoundGallery = { vm.navigateOverlay(AppOverlayScreen.Cosmetics) },
                                    onClearHistory = { vm.clearLocalHistory() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
