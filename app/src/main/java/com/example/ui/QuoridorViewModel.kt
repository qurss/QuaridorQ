package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.data.FirestoreRepository
import com.example.data.FriendRecord
import com.example.data.FriendRequest
import com.example.data.LeaderboardEntry
import com.example.data.LocalMatchEntity
import com.example.data.LocalRepository
import com.example.data.MatchmakingTicket
import com.example.data.OnlineMatch
import com.example.data.PrivateRoom
import com.example.data.QuoridorDatabase
import com.example.data.RoomInvite
import com.example.data.UserProfile
import com.example.data.UserSettingsEntity
import com.example.data.formatTurkishFirestoreError
import com.example.game.AiDifficulty
import com.example.game.CosmeticProgress
import com.example.game.CosmeticsCatalog
import com.example.game.CustomGameRules
import com.example.game.DailyQuestCatalog
import com.example.game.EloSystem
import com.example.game.GameMode
import com.example.game.MatchAnalysis
import com.example.game.Position
import com.example.game.ProgressionSystem
import com.example.game.QuoridorAi
import com.example.game.QuoridorEngine
import com.example.game.QuoridorGameState
import com.example.game.QuoridorMove
import com.example.game.TacticalPuzzle
import com.example.game.TournamentCatalog
import com.example.game.Wall
import com.example.game.WallOrientation
import com.example.game.WallValidationResult
import com.example.game.turkishMessage
import com.example.audio.SoundCue
import com.example.data.FirebaseConnectionStatus
import com.example.data.FirebaseGuard
import com.example.ui.components.InputMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

sealed class UiStatus<out T> {
    data object Idle : UiStatus<Nothing>()
    data object Loading : UiStatus<Nothing>()
    data class Success<T>(val data: T) : UiStatus<T>()
    data class Error(val message: String) : UiStatus<Nothing>()
}

data class GameUiState(
    val mode: GameMode = GameMode.AI,
    val gameState: QuoridorGameState = QuoridorEngine.initialState(2),
    val aiDifficulty: AiDifficulty = AiDifficulty.ORTA,
    val botIndices: Set<Int> = setOf(1),
    val userPlayerIndex: Int = 0,
    val inputMode: InputMode = InputMode.PAWN,
    val wallOrientation: WallOrientation = WallOrientation.HORIZONTAL,
    val previewWall: Wall? = null,
    val previewWallValidation: WallValidationResult? = null,
    val validMoves: List<Position> = emptyList(),
    val shortestPath: List<Position> = emptyList(),
    val hintMove: QuoridorMove? = null,
    val isAiThinking: Boolean = false,
    val isSubmittingOnlineMove: Boolean = false,
    val onlineMatchId: String? = null,
    val onlineMatch: OnlineMatch? = null,
    val turnTimeSec: Int = 60,
    val remainingTurnSec: Int = 60,
    val opponentDisconnected: Boolean = false,
    val ranked: Boolean = false,
    val allowUndo: Boolean = true,
    val eloDeltaResult: Int? = null,
    val newAchievementsUnlocked: List<String> = emptyList(),
    val analysis: MatchAnalysis? = null,
    val isAnalyzingReplay: Boolean = false,
    val replayMoveNotations: List<String> = emptyList(),
    val replayMoveIndex: Int = 0,
    val keyboardCursor: Position = Position(8, 4),
    val statusBanner: String? = null,
    val matchStartedAtMs: Long = 0L,
    val turnStartedAtMs: Long = 0L,
    val xpEarnedResult: Int = 0,
    val leveledUpTo: Int? = null,
    val shakeTrigger: Int = 0,
    val lastInvalidPos: Position? = null,
    val newCosmeticsUnlocked: List<String> = emptyList(),
    val tournamentRoundIndex: Int? = null,
    val tournamentRoundLabel: String? = null,
    val lastCustomRules: CustomGameRules? = null,
    val lastCustomVsAi: Boolean = true
)

class QuoridorViewModel(
    private val localRepo: LocalRepository,
    private val cloudRepo: FirestoreRepository,
    val soundManager: SoundManager
) : ViewModel() {

    private val _showEntryScreen = MutableStateFlow(true)
    val showEntryScreen: StateFlow<Boolean> = _showEntryScreen.asStateFlow()

    private val _selectedTab = MutableStateFlow(MainTab.PLAY)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _overlayScreen = MutableStateFlow<AppOverlayScreen>(AppOverlayScreen.None)
    val overlayScreen: StateFlow<AppOverlayScreen> = _overlayScreen.asStateFlow()

    private val _customInitialInfinite = MutableStateFlow(false)
    val customInitialInfinite: StateFlow<Boolean> = _customInitialInfinite.asStateFlow()

    private val _settings = MutableStateFlow(UserSettingsEntity())
    val settings: StateFlow<UserSettingsEntity> = _settings.asStateFlow()

    val localMatches: StateFlow<List<LocalMatchEntity>> = localRepo.recentMatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _currentUserId = MutableStateFlow<String?>(FirebaseGuard.safeAuth()?.currentUser?.uid)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private val _leaderboardWeekly = MutableStateFlow(false)
    val leaderboardWeekly: StateFlow<Boolean> = _leaderboardWeekly.asStateFlow()

    private val _leaderboardState = MutableStateFlow<UiStatus<List<LeaderboardEntry>>>(UiStatus.Idle)
    val leaderboardState: StateFlow<UiStatus<List<LeaderboardEntry>>> = _leaderboardState.asStateFlow()

    private val _friends = MutableStateFlow<List<FriendRecord>>(emptyList())
    val friends: StateFlow<List<FriendRecord>> = _friends.asStateFlow()

    private val _friendRequests = MutableStateFlow<List<FriendRequest>>(emptyList())
    val friendRequests: StateFlow<List<FriendRequest>> = _friendRequests.asStateFlow()

    private val _roomInvites = MutableStateFlow<List<RoomInvite>>(emptyList())
    val roomInvites: StateFlow<List<RoomInvite>> = _roomInvites.asStateFlow()

    private val _activeOnlineMatches = MutableStateFlow<List<OnlineMatch>>(emptyList())
    val activeOnlineMatches: StateFlow<List<OnlineMatch>> = _activeOnlineMatches.asStateFlow()

    private val _queueTicket = MutableStateFlow<MatchmakingTicket?>(null)
    val queueTicket: StateFlow<MatchmakingTicket?> = _queueTicket.asStateFlow()

    private val _currentRoom = MutableStateFlow<PrivateRoom?>(null)
    val currentRoom: StateFlow<PrivateRoom?> = _currentRoom.asStateFlow()

    private val _searchResult = MutableStateFlow<LeaderboardEntry?>(null)
    val searchResult: StateFlow<LeaderboardEntry?> = _searchResult.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _firebaseStatus = MutableStateFlow<FirebaseConnectionStatus>(FirebaseConnectionStatus.Checking)
    val firebaseStatus: StateFlow<FirebaseConnectionStatus> = _firebaseStatus.asStateFlow()

    private val _gameUi = MutableStateFlow(GameUiState())
    val gameUi: StateFlow<GameUiState> = _gameUi.asStateFlow()

    private var userListenersJob: Job? = null
    private var leaderboardJob: Job? = null
    private var roomJob: Job? = null
    private var onlineMatchJob: Job? = null
    private var timerJob: Job? = null
    private var heartbeatJob: Job? = null
    private var aiJob: Job? = null
    private var savedFinishedMatchId: String? = null

    init {
        viewModelScope.launch {
            localRepo.settings.collect { stored ->
                val resolved = stored ?: UserSettingsEntity()
                _settings.value = resolved
                soundManager.soundEnabled = resolved.soundEnabled
                soundManager.soundVolume = resolved.soundVolume
                soundManager.hapticsEnabled = resolved.hapticsEnabled
                soundManager.soundThemeId = resolved.soundThemeId
                soundManager.equippedAuraId = resolved.selectedPawnAuraId
            }
        }
        viewModelScope.launch {
            localRepo.getSettings()
        }
    }

    fun enterLobby() {
        soundManager.playSheetOpen()
        _showEntryScreen.value = false
    }

    fun returnToEntryScreen() {
        soundManager.playSheetClose()
        _overlayScreen.value = AppOverlayScreen.None
        _showEntryScreen.value = true
    }

    fun selectTab(tab: MainTab) {
        soundManager.playTabSelect(tab.ordinal)
        _selectedTab.value = tab
    }

    fun navigateOverlay(screen: AppOverlayScreen) {
        soundManager.playSheetOpen()
        _overlayScreen.value = screen
    }

    fun openCustomMatch(initialInfiniteWalls: Boolean = false) {
        soundManager.playSheetOpen()
        _customInitialInfinite.value = initialInfiniteWalls
        _overlayScreen.value = AppOverlayScreen.CustomMatch
    }

    fun applyLookPreset(preset: com.example.ui.theme.CustomizationCatalog.CuratedLookPreset) {
        soundManager.playThemeApply()
        updateSettings {
            it.copy(
                uiThemeMode = preset.uiThemeMode,
                accentPaletteId = preset.accentPaletteId,
                boardThemeId = preset.boardThemeId,
                wallStyleId = preset.wallStyleId,
                pawnStyleId = preset.pawnStyleId,
                primaryPawnColorIndex = preset.primaryPawnColorIndex
            )
        }
        showMessage("Stil uygulandı: ${preset.titleTr}")
    }

    fun closeOverlay() {
        soundManager.playSheetClose()
        if (_overlayScreen.value is AppOverlayScreen.ActiveGame) {
            timerJob?.cancel()
            heartbeatJob?.cancel()
            aiJob?.cancel()
        }
        _overlayScreen.value = AppOverlayScreen.None
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- Auth Lifecycle ---

    fun onAuthStateChanged(uid: String?, displayName: String?) {
        val prev = _currentUserId.value
        _currentUserId.value = uid
        if (uid.isNullOrBlank()) {
            detachCloudListeners()
            _userProfile.value = null
            _friends.value = emptyList()
            _friendRequests.value = emptyList()
            _roomInvites.value = emptyList()
            _activeOnlineMatches.value = emptyList()
            _queueTicket.value = null
            _currentRoom.value = null
            _leaderboardState.value = UiStatus.Idle
            return
        }
        if (prev != uid) {
            detachCloudListeners()
            viewModelScope.launch {
                val res = cloudRepo.ensureProfileExists(displayName ?: "Oyuncu")
                res.onSuccess { profile ->
                    _userProfile.value = profile
                    attachCloudListeners(uid)
                }.onFailure { err ->
                    showMessage(formatTurkishFirestoreError(err))
                }
            }
        }
    }

    suspend fun cleanupBeforeSignOut() {
        detachCloudListeners()
        try {
            cloudRepo.cancelMatchmaking()
        } catch (_: Exception) {
        }
    }

    private fun detachCloudListeners() {
        userListenersJob?.cancel()
        leaderboardJob?.cancel()
        roomJob?.cancel()
        onlineMatchJob?.cancel()
        heartbeatJob?.cancel()
    }

    private fun attachCloudListeners(uid: String) {
        userListenersJob?.cancel()
        userListenersJob = viewModelScope.launch {
            launch {
                cloudRepo.observeProfile(uid)
                    .catch { err -> handleFlowError(err) }
                    .collect { profile -> if (profile != null) _userProfile.value = profile }
            }
            launch {
                cloudRepo.observeFriends(uid)
                    .catch { err -> handleFlowError(err) }
                    .collect { _friends.value = it }
            }
            launch {
                cloudRepo.observeIncomingFriendRequests(uid)
                    .catch { err -> handleFlowError(err) }
                    .collect { _friendRequests.value = it }
            }
            launch {
                cloudRepo.observeIncomingInvites(uid)
                    .catch { err -> handleFlowError(err) }
                    .collect { _roomInvites.value = it }
            }
            launch {
                cloudRepo.observeActiveMatches(uid)
                    .catch { err -> handleFlowError(err) }
                    .collect { _activeOnlineMatches.value = it }
            }
            launch {
                cloudRepo.observeMyQueueTicket(uid)
                    .catch { err -> handleFlowError(err) }
                    .collect { ticket ->
                        _queueTicket.value = ticket
                        if (ticket != null && ticket.status == "matched" && ticket.matchId.isNotBlank()) {
                            if (_overlayScreen.value is AppOverlayScreen.OnlineMatchmaking) {
                                openOnlineMatch(ticket.matchId)
                            }
                        }
                    }
            }
        }
        observeLeaderboard(weekly = _leaderboardWeekly.value)
    }

    private fun handleFlowError(error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        showMessage(formatTurkishFirestoreError(fsError ?: error))
    }

    fun setLeaderboardWeekly(weekly: Boolean) {
        _leaderboardWeekly.value = weekly
        observeLeaderboard(weekly)
    }

    private fun observeLeaderboard(weekly: Boolean) {
        if (_currentUserId.value.isNullOrBlank()) return
        leaderboardJob?.cancel()
        _leaderboardState.value = UiStatus.Loading
        leaderboardJob = viewModelScope.launch {
            cloudRepo.observeLeaderboard(weeklyMode = weekly)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _leaderboardState.value = UiStatus.Error(formatTurkishFirestoreError(fsError ?: error))
                }
                .collect { entries ->
                    _leaderboardState.value = UiStatus.Success(entries)
                }
        }
    }

    fun refreshFirebaseStatus(context: Context) {
        _firebaseStatus.value = FirebaseGuard.diagnose(context)
    }

    fun testFirebaseConnection(context: Context) {
        soundManager.playButtonClick()
        _firebaseStatus.value = FirebaseConnectionStatus.Checking
        viewModelScope.launch {
            val status = cloudRepo.checkConnection(context)
            _firebaseStatus.value = status
            if (status.isHealthy) {
                soundManager.playConnectionOk()
            } else {
                soundManager.playConnectionError()
            }
            showMessage("${status.titleTr}: ${status.detailTr}")
        }
    }

    // --- Settings Persistence ---

    fun updateSettings(transform: (UserSettingsEntity) -> UserSettingsEntity) {
        val prev = _settings.value
        val updated = transform(prev)
        _settings.value = updated
        soundManager.soundEnabled = updated.soundEnabled
        soundManager.soundVolume = updated.soundVolume
        soundManager.hapticsEnabled = updated.hapticsEnabled
        soundManager.soundThemeId = updated.soundThemeId
        soundManager.equippedAuraId = updated.selectedPawnAuraId
        // Distinct toggle feedback for switches
        val toggledBool: Boolean? = when {
            prev.hapticsEnabled != updated.hapticsEnabled -> updated.hapticsEnabled
            prev.animationsEnabled != updated.animationsEnabled -> updated.animationsEnabled
            prev.visualEffectsEnabled != updated.visualEffectsEnabled -> updated.visualEffectsEnabled
            prev.lowPerformanceMode != updated.lowPerformanceMode -> updated.lowPerformanceMode
            prev.showValidMoves != updated.showValidMoves -> updated.showValidMoves
            prev.showEvalBar != updated.showEvalBar -> updated.showEvalBar
            prev.notificationsEnabled != updated.notificationsEnabled -> updated.notificationsEnabled
            prev.allowFriendInvites != updated.allowFriendInvites -> updated.allowFriendInvites
            prev.publicProfileVisible != updated.publicProfileVisible -> updated.publicProfileVisible
            else -> null
        }
        if (toggledBool != null) {
            soundManager.playToggle(toggledBool)
        }
        viewModelScope.launch {
            localRepo.saveSettings(updated)
            if (!_currentUserId.value.isNullOrBlank()) {
                cloudRepo.syncPreferencesToCloud(updated)
            }
        }
    }

    fun testSoundPreview() {
        soundManager.playTestPreview()
    }

    fun playAuraPreview(auraId: String) {
        soundManager.playAuraSignature(auraId)
    }

    fun playFramePreview(frameId: String) {
        val item = CosmeticsCatalog.profileFrame(frameId)
        soundManager.playRarityChime(item.rarity, isTitle = false)
    }

    fun playMoveAnimPreview(animId: String) {
        soundManager.playMoveAnimPreview(animId)
    }

    fun playWallEffectPreview(effectId: String) {
        soundManager.playWallEffectPreview(effectId)
    }

    fun playTitlePreview(titleId: String) {
        val item = CosmeticsCatalog.playerTitle(titleId)
        soundManager.playRarityChime(item.rarity, isTitle = true)
    }

    fun playSoundCuePreview(cue: SoundCue) {
        soundManager.playCue(cue)
    }

    fun onEmotePlayed() {
        soundManager.playEmote()
    }

    fun onCodeCopied() {
        soundManager.playCopyCode()
    }

    fun clearLocalHistory() {
        soundManager.playWallCancel()
        viewModelScope.launch {
            localRepo.clearLocalHistory()
            showMessage("Yerel maç geçmişi temizlendi.")
        }
    }

    fun toggleBoardFlip() {
        soundManager.playBoardFlip()
        updateSettings { it.copy(boardFlipped = !it.boardFlipped) }
    }

    fun toggleSoundMuted() {
        val nextEnabled = !_settings.value.soundEnabled
        updateSettings { it.copy(soundEnabled = nextEnabled) }
        if (nextEnabled) soundManager.playToggle(true)
    }

    fun toggleShortestPathHint() {
        soundManager.playPathToggle()
        updateSettings { it.copy(showShortestPathHint = !it.showShortestPathHint) }
    }

    fun currentCosmeticProgress(
        s: UserSettingsEntity = _settings.value,
        p: UserProfile? = _userProfile.value
    ): CosmeticProgress {
        val solvedCount = s.solvedPuzzleIdsCsv.split(",").count { it.isNotBlank() }
        val level = ProgressionSystem.computeLevelInfo(s.xp).level
        val totalWins = s.guestWins + (p?.wins?.toInt() ?: 0)
        val bestStreak = maxOf(s.guestStreak, p?.streak?.toInt() ?: 0)
        return CosmeticProgress(
            totalMatches = s.totalMatchesPlayed,
            totalWins = totalWins,
            tournamentCups = s.tournamentCupsWon,
            solvedPuzzles = solvedCount,
            level = level,
            bestStreak = bestStreak
        )
    }

    fun selectProfileFrame(id: String) {
        val item = CosmeticsCatalog.profileFrame(id)
        val prog = currentCosmeticProgress()
        if (!CosmeticsCatalog.isFrameUnlocked(item, prog)) {
            soundManager.playInvalidMove()
            showMessage("${item.titleTr} kilitli: ${item.requirement.shortRequirementText()}")
            return
        }
        soundManager.playRarityChime(item.rarity, isTitle = false)
        updateSettings { it.copy(selectedProfileFrameId = item.id) }
        showMessage("Çerçeve seçildi: ${item.titleTr}")
    }

    fun selectPawnAura(id: String) {
        val item = CosmeticsCatalog.pawnAura(id)
        val prog = currentCosmeticProgress()
        if (!CosmeticsCatalog.isAuraUnlocked(item, prog)) {
            soundManager.playInvalidMove()
            showMessage("${item.titleTr} kilitli: ${item.requirement.shortRequirementText()}")
            return
        }
        soundManager.playAuraSignature(item.id)
        updateSettings { it.copy(selectedPawnAuraId = item.id) }
        showMessage("Piyon aurası seçildi: ${item.titleTr}")
    }

    fun selectMoveAnim(id: String) {
        val item = CosmeticsCatalog.moveAnim(id)
        val prog = currentCosmeticProgress()
        if (!CosmeticsCatalog.isMoveAnimUnlocked(item, prog)) {
            soundManager.playInvalidMove()
            showMessage("${item.titleTr} kilitli: ${item.requirement.shortRequirementText()}")
            return
        }
        soundManager.playMoveAnimPreview(item.id)
        updateSettings { it.copy(selectedMoveAnimId = item.id) }
        showMessage("Hareket animasyonu seçildi: ${item.titleTr}")
    }

    fun selectWallEffect(id: String) {
        val item = CosmeticsCatalog.wallEffect(id)
        val prog = currentCosmeticProgress()
        if (!CosmeticsCatalog.isWallEffectUnlocked(item, prog)) {
            soundManager.playInvalidMove()
            showMessage("${item.titleTr} kilitli: ${item.requirement.shortRequirementText()}")
            return
        }
        soundManager.playWallEffectPreview(item.id)
        updateSettings { it.copy(selectedWallEffectId = item.id) }
        showMessage("Duvar efekti seçildi: ${item.titleTr}")
    }

    fun selectPlayerTitle(id: String) {
        val item = CosmeticsCatalog.playerTitle(id)
        val prog = currentCosmeticProgress()
        if (!CosmeticsCatalog.isTitleUnlocked(item, prog)) {
            soundManager.playInvalidMove()
            showMessage("${item.titleTr} kilitli: ${item.requirement.shortRequirementText()}")
            return
        }
        soundManager.playRarityChime(item.rarity, isTitle = true)
        updateSettings { it.copy(selectedTitleId = item.id) }
        showMessage("Ünvan seçildi: ${item.titleTr}")
    }

    // --- Progression: Daily Quests, Puzzles & Tournament ---

    fun claimDailyQuest(questId: String) {
        val def = DailyQuestCatalog.DAILY_QUESTS.firstOrNull { it.id == questId } ?: return
        viewModelScope.launch {
            val s = localRepo.getSettings()
            val (today, progressMap, claimedSet) = DailyQuestCatalog.normalizedForToday(
                s.dailyQuestDate, s.dailyQuestProgressCsv, s.dailyQuestClaimedCsv
            )
            val current = progressMap[questId] ?: 0
            if (current < def.target || questId in claimedSet) return@launch

            val prevLevel = ProgressionSystem.computeLevelInfo(s.xp).level
            val newXp = s.xp + def.rewardXp
            val nextLevel = ProgressionSystem.computeLevelInfo(newXp).level
            val updated = s.copy(
                xp = newXp,
                dailyQuestDate = today,
                dailyQuestProgressCsv = DailyQuestCatalog.encodeProgress(progressMap),
                dailyQuestClaimedCsv = DailyQuestCatalog.encodeClaimed(claimedSet + questId)
            )
            localRepo.saveSettings(updated)
            if (nextLevel > prevLevel) {
                soundManager.playLevelUp()
                showMessage("+${def.rewardXp} XP! Tebrikler, Seviye $nextLevel oldunuz!")
            } else {
                soundManager.playQuestClaim()
                showMessage("Görev ödülü alındı: +${def.rewardXp} XP")
            }
        }
    }

    fun onPuzzleSolved(puzzle: TacticalPuzzle) {
        viewModelScope.launch {
            val s = localRepo.getSettings()
            val solved = s.solvedPuzzleIdsCsv.split(",").filter { it.isNotBlank() }.toSet()
            val firstTime = puzzle.id !in solved
            val xpGain = if (firstTime) puzzle.rewardXp else 0

            val (today, progressMap, claimedSet) = DailyQuestCatalog.normalizedForToday(
                s.dailyQuestDate, s.dailyQuestProgressCsv, s.dailyQuestClaimedCsv
            )
            val updatedProgress = DailyQuestCatalog.incrementQuest(progressMap, "solve_puzzle", 1)
            val updated = s.copy(
                xp = s.xp + xpGain,
                solvedPuzzleIdsCsv = (solved + puzzle.id).sorted().joinToString(","),
                dailyQuestDate = today,
                dailyQuestProgressCsv = DailyQuestCatalog.encodeProgress(updatedProgress),
                dailyQuestClaimedCsv = DailyQuestCatalog.encodeClaimed(claimedSet)
            )
            val prevCosm = currentCosmeticProgress(s, _userProfile.value)
            localRepo.saveSettings(updated)
            val nextCosm = currentCosmeticProgress(updated, _userProfile.value)
            val unlockedCosm = CosmeticsCatalog.newlyUnlockedTitles(prevCosm, nextCosm)
            if (unlockedCosm.isNotEmpty()) {
                soundManager.playUnlock()
                showMessage("Bulmaca çözüldü! +$xpGain XP • Açıldı: ${unlockedCosm.joinToString(", ")}")
            } else if (firstTime) {
                soundManager.playPuzzleSolved()
                showMessage("Bulmaca çözüldü! +${puzzle.rewardXp} XP")
            } else {
                soundManager.playPuzzleStep()
                showMessage("Bulmaca tekrar doğru çözüldü!")
            }
        }
    }

    fun startTournamentRound(roundIndex: Int) {
        val round = TournamentCatalog.ROUNDS.getOrNull(roundIndex) ?: TournamentCatalog.ROUNDS.first()
        aiJob?.cancel()
        onlineMatchJob?.cancel()
        heartbeatJob?.cancel()
        savedFinishedMatchId = null

        val myName = _userProfile.value?.username ?: _settings.value.guestDisplayName
        val names = listOf(myName, "${round.opponentNameTr} (${round.difficulty.labelTr})")
        val bots = setOf(1)
        val initial = QuoridorEngine.initialState(2, names, bots)

        _gameUi.value = buildFreshGameUi(
            mode = GameMode.TOURNAMENT,
            state = initial,
            difficulty = round.difficulty,
            bots = bots,
            userIdx = 0,
            turnTimeSec = 60,
            ranked = false,
            allowUndo = false
        ).copy(
            tournamentRoundIndex = round.index,
            tournamentRoundLabel = round.titleTr
        )
        _overlayScreen.value = AppOverlayScreen.ActiveGame
        soundManager.playTournamentStart()
        startTurnTimer()
    }

    fun resetTournamentCup() {
        updateSettings { it.copy(tournamentRound = 0) }
        showMessage("Turnuva kupası 1. turdan sıfırlandı.")
    }

    // --- Profile & Social ---

    fun saveProfile(newUsername: String, newBio: String, newAvatarId: String, onDone: () -> Unit = {}) {
        val profile = _userProfile.value
        if (profile == null) {
            updateSettings { it.copy(guestDisplayName = newUsername.trim().ifBlank { "Misafir Oyuncu" }, selectedAvatarId = newAvatarId) }
            showMessage("Misafir profili güncellendi.")
            onDone()
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.updateProfileDetails(profile, newUsername, newBio, newAvatarId)
            res.onSuccess {
                showMessage("Profiliniz kaydedildi.")
                onDone()
            }.onFailure { err ->
                showMessage(formatTurkishFirestoreError(err))
            }
        }
    }

    fun searchPlayer(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 3) {
            _searchError.value = "Aramak için en az 3 karakter girin."
            _searchResult.value = null
            return
        }
        _searchError.value = null
        viewModelScope.launch {
            val res = cloudRepo.searchPlayerByUsername(trimmed)
            res.onSuccess { entry ->
                _searchResult.value = entry
                if (entry == null) _searchError.value = "Oyuncu bulunamadı."
            }.onFailure { err ->
                _searchError.value = formatTurkishFirestoreError(err)
            }
        }
    }

    fun sendFriendRequest(target: LeaderboardEntry) {
        val profile = _userProfile.value ?: return
        viewModelScope.launch {
            cloudRepo.sendFriendRequest(profile, target)
                .onSuccess {
                    soundManager.playSocialPing()
                    showMessage("${target.username} oyuncusuna arkadaşlık isteği gönderildi.")
                }
                .onFailure { err ->
                    soundManager.playConnectionError()
                    showMessage(formatTurkishFirestoreError(err))
                }
        }
    }

    fun respondFriendRequest(request: FriendRequest, accept: Boolean) {
        val profile = _userProfile.value ?: return
        viewModelScope.launch {
            cloudRepo.respondFriendRequest(request, accept, profile)
                .onSuccess {
                    if (accept) soundManager.playSocialPing() else soundManager.playWallCancel()
                    showMessage(if (accept) "${request.fromUsername} arkadaş listenize eklendi." else "İstek reddedildi.")
                }
                .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
        }
    }

    fun removeFriend(friend: FriendRecord) {
        viewModelScope.launch {
            cloudRepo.removeFriend(friend.friendUid)
                .onSuccess {
                    soundManager.playWallCancel()
                    showMessage("${friend.username} arkadaş listesinden çıkarıldı.")
                }
                .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
        }
    }

    // --- Matchmaking & Private Rooms ---

    fun startMatchmaking(playerCount: Int, ranked: Boolean) {
        val profile = _userProfile.value ?: run {
            soundManager.playInvalidMove()
            showMessage("Çevrimiçi eşleşme için Google ile giriş yapın.")
            return
        }
        viewModelScope.launch {
            cloudRepo.enterMatchmakingQueue(profile, playerCount, ranked)
                .onSuccess { matchId ->
                    if (matchId != null) {
                        soundManager.playMatchFound()
                        openOnlineMatch(matchId)
                    } else {
                        soundManager.playSocialPing()
                    }
                }
                .onFailure { err ->
                    soundManager.playConnectionError()
                    showMessage(formatTurkishFirestoreError(err))
                }
        }
    }

    fun cancelMatchmaking() {
        viewModelScope.launch {
            cloudRepo.cancelMatchmaking()
                .onSuccess { showMessage("Eşleşme araması iptal edildi.") }
        }
    }

    fun createPrivateRoom(playerCount: Int, allowUndo: Boolean, turnTimeSec: Int) {
        val profile = _userProfile.value ?: run {
            showMessage("Özel oda oluşturmak için Google ile giriş yapın.")
            return
        }
        viewModelScope.launch {
            cloudRepo.createPrivateRoom(
                profile = profile,
                playerCount = playerCount,
                ranked = false, // Private rooms are unranked by default
                allowUndo = allowUndo,
                turnTimeSec = turnTimeSec
            ).onSuccess { code ->
                watchRoom(code)
                _overlayScreen.value = AppOverlayScreen.PrivateRoomLobby(code)
            }.onFailure { err ->
                showMessage(formatTurkishFirestoreError(err))
            }
        }
    }

    fun joinPrivateRoom(code: String) {
        val profile = _userProfile.value ?: run {
            showMessage("Odaya katılmak için Google ile giriş yapın.")
            return
        }
        viewModelScope.launch {
            cloudRepo.joinPrivateRoom(code, profile)
                .onSuccess { validCode ->
                    watchRoom(validCode)
                    _overlayScreen.value = AppOverlayScreen.PrivateRoomLobby(validCode)
                }
                .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
        }
    }

    fun watchRoom(code: String) {
        roomJob?.cancel()
        roomJob = viewModelScope.launch {
            cloudRepo.observeRoom(code)
                .catch { err -> handleFlowError(err) }
                .collect { room ->
                    _currentRoom.value = room
                    if (room != null && room.status == "started" && room.matchId.isNotBlank()) {
                        if (_overlayScreen.value is AppOverlayScreen.PrivateRoomLobby) {
                            openOnlineMatch(room.matchId)
                        }
                    }
                }
        }
    }

    fun toggleRoomReady(ready: Boolean) {
        val room = _currentRoom.value ?: return
        viewModelScope.launch {
            cloudRepo.toggleRoomReady(room, ready)
                .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
        }
    }

    fun updateRoomSettings(playerCount: Int, allowUndo: Boolean, turnTimeSec: Int) {
        val room = _currentRoom.value ?: return
        viewModelScope.launch {
            cloudRepo.updateRoomSettings(room.roomCode, playerCount, allowUndo, turnTimeSec)
                .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
        }
    }

    fun inviteFriendToRoom(friend: FriendRecord) {
        val room = _currentRoom.value ?: return
        val profile = _userProfile.value ?: return
        viewModelScope.launch {
            cloudRepo.sendRoomInvite(room, profile, friend.friendUid)
                .onSuccess { showMessage("${friend.username} oyuncusuna oda daveti gönderildi.") }
                .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
        }
    }

    fun acceptRoomInvite(invite: RoomInvite) {
        viewModelScope.launch {
            cloudRepo.respondRoomInvite(invite.docId, accept = true)
            joinPrivateRoom(invite.roomCode)
        }
    }

    fun declineRoomInvite(invite: RoomInvite) {
        viewModelScope.launch {
            cloudRepo.respondRoomInvite(invite.docId, accept = false)
        }
    }

    fun startRoomMatch() {
        val room = _currentRoom.value ?: return
        viewModelScope.launch {
            cloudRepo.startRoomMatch(room)
                .onSuccess { matchId -> openOnlineMatch(matchId) }
                .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
        }
    }

    // --- Game Launchers ---

    fun startAiMatch(playerCount: Int, difficulty: AiDifficulty, turnTimeSec: Int = 60) {
        aiJob?.cancel()
        onlineMatchJob?.cancel()
        heartbeatJob?.cancel()
        savedFinishedMatchId = null

        val myName = _userProfile.value?.username ?: _settings.value.guestDisplayName
        val names = if (playerCount == 2) {
            listOf(myName, "Bot (${difficulty.labelTr})")
        } else {
            listOf(myName, "Bot Doğu", "Bot Kuzey", "Bot Batı")
        }
        val bots = (1 until playerCount).toSet()
        val initial = QuoridorEngine.initialState(playerCount, names, bots)

        _gameUi.value = buildFreshGameUi(
            mode = GameMode.AI,
            state = initial,
            difficulty = difficulty,
            bots = bots,
            userIdx = 0,
            turnTimeSec = turnTimeSec,
            ranked = false,
            allowUndo = true
        )
        _overlayScreen.value = AppOverlayScreen.ActiveGame
        soundManager.playMatchStart()
        startTurnTimer()
    }

    fun startLocal2pMatch(turnTimeSec: Int = 90) {
        aiJob?.cancel()
        onlineMatchJob?.cancel()
        heartbeatJob?.cancel()
        savedFinishedMatchId = null

        val names = listOf("Oyuncu 1 (Fildişi)", "Oyuncu 2 (Abanoz)")
        val initial = QuoridorEngine.initialState(2, names, emptySet())
        _gameUi.value = buildFreshGameUi(
            mode = GameMode.LOCAL_2P,
            state = initial,
            difficulty = AiDifficulty.ORTA,
            bots = emptySet(),
            userIdx = 0,
            turnTimeSec = turnTimeSec,
            ranked = false,
            allowUndo = true
        )
        _overlayScreen.value = AppOverlayScreen.ActiveGame
        soundManager.playMatchStart()
        startTurnTimer()
    }

    fun startCustomMatch(
        vsAi: Boolean,
        playerCount: Int,
        difficulty: AiDifficulty,
        rules: CustomGameRules
    ) {
        aiJob?.cancel()
        onlineMatchJob?.cancel()
        heartbeatJob?.cancel()
        savedFinishedMatchId = null

        val safeCount = if (vsAi && playerCount == 4) 4 else 2
        val defaultP1 = _userProfile.value?.username ?: _settings.value.guestDisplayName
        val p1 = rules.customPlayer1Name.ifBlank { defaultP1 }
        val names = if (!vsAi) {
            listOf(p1, rules.customPlayer2Name.ifBlank { "Oyuncu 2" })
        } else if (safeCount == 2) {
            listOf(p1, "Bot (${difficulty.labelTr})")
        } else {
            listOf(p1, "Bot Doğu", "Bot Kuzey", "Bot Batı")
        }
        val bots = if (vsAi) (1 until safeCount).toSet() else emptySet()
        val initial = QuoridorEngine.initialState(safeCount, names, bots, rules = rules)
        val banner = buildList {
            val ruleStr = rules.summaryBadgeTr()
            if (ruleStr.isNotBlank()) add(ruleStr)
            if (initial.currentPlayerIndex != 0) add("İlk hamle: ${initial.currentPlayer.name}")
        }.joinToString(" • ").ifBlank { null }

        _gameUi.value = buildFreshGameUi(
            mode = GameMode.CUSTOM,
            state = initial,
            difficulty = difficulty,
            bots = bots,
            userIdx = 0,
            turnTimeSec = rules.turnTimeSec,
            ranked = false,
            allowUndo = rules.allowUndo
        ).copy(
            statusBanner = banner,
            lastCustomRules = rules,
            lastCustomVsAi = vsAi
        )
        _overlayScreen.value = AppOverlayScreen.ActiveGame
        soundManager.playMatchStart()
        if (vsAi && initial.currentPlayerIndex in bots) {
            triggerAiTurn()
        } else {
            startTurnTimer()
        }
    }

    fun openAnalysisFromLocal(match: LocalMatchEntity) {
        aiJob?.cancel()
        onlineMatchJob?.cancel()
        heartbeatJob?.cancel()
        timerJob?.cancel()

        val names = parseJsonStringList(match.playerNamesJson)
        val moves = parseJsonStringList(match.movesJson)
        val rebuilt = QuoridorEngine.replay(
            playerCount = match.playerCount,
            playerNames = names,
            botIndices = emptySet(),
            moveNotations = moves
        )
        _gameUi.value = GameUiState(
            mode = GameMode.ANALYSIS,
            gameState = rebuilt,
            isAnalyzingReplay = true,
            replayMoveNotations = moves,
            replayMoveIndex = moves.size,
            analysis = EloSystem.analyzeMatch(rebuilt),
            shortestPath = QuoridorEngine.findShortestPath(rebuilt.players[0], rebuilt.horizontalWalls, rebuilt.verticalWalls),
            statusBanner = "Analiz Modu: Hamleleri ileri/geri sarabilirsiniz."
        )
        _overlayScreen.value = AppOverlayScreen.ActiveGame
    }

    fun openOnlineMatch(matchId: String) {
        aiJob?.cancel()
        onlineMatchJob?.cancel()
        heartbeatJob?.cancel()
        savedFinishedMatchId = null

        val uid = _currentUserId.value ?: return
        _overlayScreen.value = AppOverlayScreen.ActiveGame

        onlineMatchJob = viewModelScope.launch {
            cloudRepo.observeMatch(matchId)
                .catch { err -> handleFlowError(err) }
                .collect { match ->
                    if (match == null) return@collect
                    val myIdx = match.playerUids.indexOf(uid).coerceAtLeast(0)
                    val rebuilt = QuoridorEngine.replay(
                        playerCount = match.playerCount.toInt(),
                        playerNames = match.playerNames,
                        botIndices = emptySet(),
                        moveNotations = match.moves
                    )
                    val resignedSet = match.resignedUids.mapNotNull { rUid ->
                        match.playerUids.indexOf(rUid).takeIf { it >= 0 }
                    }.toSet()
                    val winnerIdx = match.winnerUid.takeIf { it.isNotBlank() }?.let { wUid ->
                        match.playerUids.indexOf(wUid).takeIf { it >= 0 }
                    }
                    val finalState = rebuilt.copy(
                        resignedPlayerIndices = resignedSet,
                        winnerIndex = winnerIdx ?: rebuilt.winnerIndex,
                        currentPlayerIndex = match.currentTurnIndex.toInt().coerceIn(0, rebuilt.playerCount - 1)
                    )

                    val now = System.currentTimeMillis()
                    val oppDisconnected = match.status == "active" && match.playerUids.any { otherUid ->
                        otherUid != uid && otherUid !in match.resignedUids &&
                            (match.lastHeartbeatMs[otherUid]?.let { now - it > 35_000L } ?: false)
                    }

                    val validMoves = if (finalState.currentPlayerIndex == myIdx && !finalState.isFinished) {
                        QuoridorEngine.getValidPawnMoves(finalState, myIdx)
                    } else emptyList()

                    val prevMoveCount = _gameUi.value.gameState.moveNumber
                    val prevTurnIndex = _gameUi.value.gameState.currentPlayerIndex
                    if (finalState.moveNumber > prevMoveCount) {
                        val lastNotation = match.moves.lastOrNull() ?: ""
                        if (lastNotation.startsWith("W:")) soundManager.playWallPlace() else soundManager.playPawnMove()
                        if (!finalState.isFinished && finalState.currentPlayerIndex != prevTurnIndex) {
                            if (finalState.currentPlayerIndex == myIdx) soundManager.playYourTurn() else soundManager.playOpponentTurn()
                        }
                    }

                    _gameUi.update { prev ->
                        prev.copy(
                            mode = if (match.ranked) GameMode.ONLINE_MATCH else GameMode.PRIVATE_ROOM,
                            gameState = finalState,
                            userPlayerIndex = myIdx,
                            botIndices = emptySet(),
                            onlineMatchId = match.docId,
                            onlineMatch = match,
                            ranked = match.ranked,
                            allowUndo = match.allowUndo && !match.ranked,
                            turnTimeSec = match.turnTimeSec.toInt(),
                            validMoves = validMoves,
                            shortestPath = QuoridorEngine.findShortestPath(finalState.players[myIdx], finalState.horizontalWalls, finalState.verticalWalls),
                            opponentDisconnected = oppDisconnected,
                            previewWall = null,
                            previewWallValidation = null,
                            hintMove = null,
                            isSubmittingOnlineMove = false,
                            statusBanner = when {
                                oppDisconnected -> "Rakibin bağlantısı kesilmiş görünüyor. Yeniden bağlanması bekleniyor…"
                                match.undoStatus == "pending" && match.undoRequesterUid != uid -> "Rakip son hamleyi geri almak istiyor."
                                else -> null
                            },
                            analysis = if (finalState.isFinished) EloSystem.analyzeMatch(finalState) else null,
                            replayMoveNotations = if (finalState.isFinished) match.moves else emptyList(),
                            replayMoveIndex = match.moves.size
                        )
                    }

                    if (finalState.isFinished && savedFinishedMatchId != match.docId) {
                        savedFinishedMatchId = match.docId
                        handleMatchFinished(finalState, match)
                    } else if (!finalState.isFinished) {
                        startTurnTimer()
                    }
                }
        }

        // Send periodic presence heartbeat while online match is open
        heartbeatJob = viewModelScope.launch {
            while (true) {
                val m = _gameUi.value.onlineMatch
                if (m != null && m.status == "active") {
                    cloudRepo.sendHeartbeat(matchId, m.lastHeartbeatMs)
                }
                delay(12_000L)
            }
        }
    }

    private fun buildFreshGameUi(
        mode: GameMode,
        state: QuoridorGameState,
        difficulty: AiDifficulty,
        bots: Set<Int>,
        userIdx: Int,
        turnTimeSec: Int,
        ranked: Boolean,
        allowUndo: Boolean
    ): GameUiState {
        val now = System.currentTimeMillis()
        return GameUiState(
            mode = mode,
            gameState = state,
            aiDifficulty = difficulty,
            botIndices = bots,
            userPlayerIndex = userIdx,
            validMoves = QuoridorEngine.getValidPawnMoves(state, state.currentPlayerIndex),
            shortestPath = QuoridorEngine.findShortestPath(state.players[userIdx], state.horizontalWalls, state.verticalWalls),
            turnTimeSec = turnTimeSec,
            remainingTurnSec = turnTimeSec,
            ranked = ranked,
            allowUndo = allowUndo,
            keyboardCursor = state.players[userIdx].position,
            matchStartedAtMs = now,
            turnStartedAtMs = now
        )
    }

    // --- Interactive Controls ---

    fun setInputMode(mode: InputMode) {
        soundManager.playModeSwitch(isWallMode = mode == InputMode.WALL)
        _gameUi.update {
            it.copy(
                inputMode = mode,
                previewWall = null,
                previewWallValidation = null,
                statusBanner = if (mode == InputMode.WALL) "Duvar yerleştirmek için iki kare arasındaki bir kesişime dokunun." else null
            )
        }
    }

    fun toggleWallOrientation() {
        soundManager.playWallRotate()
        _gameUi.update { cur ->
            val nextOrient = cur.wallOrientation.toggled()
            val updatedPreview = cur.previewWall?.copy(orientation = nextOrient)
            val validation = updatedPreview?.let { QuoridorEngine.validateWallPlacement(cur.gameState, it) }
            cur.copy(
                wallOrientation = nextOrient,
                previewWall = updatedPreview,
                previewWallValidation = validation,
                statusBanner = validation?.takeIf { it != WallValidationResult.VALID }?.turkishMessage()
            )
        }
    }

    fun onCellTapped(target: Position) {
        val ui = _gameUi.value
        if (ui.isAnalyzingReplay || ui.gameState.isFinished || ui.isAiThinking || ui.isSubmittingOnlineMove) return
        if (!isHumanTurn(ui)) return

        if (target in ui.validMoves) {
            executeMove(QuoridorMove.PawnMove(target))
        } else {
            soundManager.playInvalidMove()
            _gameUi.update {
                it.copy(
                    shakeTrigger = it.shakeTrigger + 1,
                    lastInvalidPos = target,
                    statusBanner = "Geçersiz kare. Yeşil işaretli karelere ilerleyebilirsiniz."
                )
            }
        }
    }

    fun onWallAnchorTapped(row: Int, col: Int) {
        val ui = _gameUi.value
        if (ui.isAnalyzingReplay || ui.gameState.isFinished || ui.isAiThinking || ui.isSubmittingOnlineMove) return
        if (!isHumanTurn(ui)) return

        val candidate = Wall(row, col, ui.wallOrientation)
        val validation = QuoridorEngine.validateWallPlacement(ui.gameState, candidate)

        // Second tap on same valid preview confirms placement immediately
        if (ui.previewWall == candidate && validation == WallValidationResult.VALID) {
            executeMove(QuoridorMove.PlaceWall(candidate))
        } else {
            if (validation != WallValidationResult.VALID) {
                soundManager.playInvalidMove()
            } else {
                soundManager.playWallPreview()
            }
            _gameUi.update {
                it.copy(
                    previewWall = candidate,
                    previewWallValidation = validation,
                    shakeTrigger = if (validation != WallValidationResult.VALID) it.shakeTrigger + 1 else it.shakeTrigger,
                    statusBanner = if (validation == WallValidationResult.VALID) {
                        "Yerleştirmek için tekrar dokunun veya 'Onayla'ya basın."
                    } else validation.turkishMessage()
                )
            }
        }
    }

    fun confirmPreviewWall() {
        val ui = _gameUi.value
        val wall = ui.previewWall ?: return
        if (ui.previewWallValidation == WallValidationResult.VALID) {
            executeMove(QuoridorMove.PlaceWall(wall))
        } else {
            soundManager.playInvalidMove()
        }
    }

    fun clearPreviewWall() {
        soundManager.playWallCancel()
        _gameUi.update { it.copy(previewWall = null, previewWallValidation = null, statusBanner = null) }
    }

    // Keyboard & mouse controls for ChromeOS / tablets
    fun moveKeyboardCursor(dr: Int, dc: Int) {
        _gameUi.update { ui ->
            if (ui.inputMode == InputMode.PAWN) {
                val nr = (ui.keyboardCursor.row + dr).coerceIn(0, 8)
                val nc = (ui.keyboardCursor.col + dc).coerceIn(0, 8)
                ui.copy(keyboardCursor = Position(nr, nc))
            } else {
                val base = ui.previewWall ?: Wall(4, 4, ui.wallOrientation)
                val nw = Wall(
                    (base.row + dr).coerceIn(0, 7),
                    (base.col + dc).coerceIn(0, 7),
                    ui.wallOrientation
                )
                val v = QuoridorEngine.validateWallPlacement(ui.gameState, nw)
                ui.copy(previewWall = nw, previewWallValidation = v, statusBanner = v.turkishMessage())
            }
        }
    }

    fun confirmKeyboardCursor() {
        val ui = _gameUi.value
        if (ui.inputMode == InputMode.PAWN) onCellTapped(ui.keyboardCursor) else confirmPreviewWall()
    }

    fun requestHint() {
        val ui = _gameUi.value
        if (ui.ranked || ui.mode == GameMode.ONLINE_MATCH || !ui.gameState.rules.allowHints || ui.gameState.isFinished || ui.isAiThinking) {
            soundManager.playInvalidMove()
            showMessage("Bu maç modunda ipucu devre dışı.")
            return
        }
        viewModelScope.launch {
            val hint = withContext(Dispatchers.Default) {
                QuoridorAi.suggestHint(ui.gameState)
            }
            if (hint != null) {
                soundManager.playHint()
                _gameUi.update {
                    it.copy(
                        hintMove = hint,
                        inputMode = if (hint is QuoridorMove.PlaceWall) InputMode.WALL else InputMode.PAWN,
                        statusBanner = "Önerilen hamle: ${hint.toTurkishLabel()}"
                    )
                }
            }
        }
    }

    fun requestUndo() {
        val ui = _gameUi.value
        if (ui.isAnalyzingReplay || ui.gameState.moveNumber == 0) return
        if (ui.mode == GameMode.ONLINE_MATCH || ui.mode == GameMode.PRIVATE_ROOM) {
            if (!ui.allowUndo || ui.ranked) {
                showMessage("Dereceli maçlarda geri alma kapalıdır.")
                return
            }
            val matchId = ui.onlineMatchId ?: return
            viewModelScope.launch {
                cloudRepo.requestUndoOnline(matchId)
                    .onSuccess { showMessage("Geri alma isteği rakibe gönderildi.") }
                    .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
            }
            return
        }

        // Local undo (AI mode undoes full round so player regains their turn)
        aiJob?.cancel()
        val isVsBots = ui.botIndices.isNotEmpty()
        val steps = if ((ui.mode == GameMode.AI || (ui.mode == GameMode.CUSTOM && isVsBots)) &&
            ui.gameState.moveNumber >= ui.gameState.playerCount &&
            ui.gameState.currentPlayerIndex == ui.userPlayerIndex
        ) {
            ui.gameState.playerCount
        } else 1
        val reverted = QuoridorEngine.undoMoves(ui.gameState, steps, ui.botIndices)
        soundManager.playUndo()
        _gameUi.update {
            it.copy(
                gameState = reverted,
                validMoves = QuoridorEngine.getValidPawnMoves(reverted, reverted.currentPlayerIndex),
                shortestPath = QuoridorEngine.findShortestPath(reverted.players[it.userPlayerIndex], reverted.horizontalWalls, reverted.verticalWalls),
                previewWall = null,
                previewWallValidation = null,
                hintMove = null,
                isAiThinking = false,
                statusBanner = "Hamle geri alındı.",
                analysis = null
            )
        }
    }

    fun respondOnlineUndo(accept: Boolean) {
        val matchId = _gameUi.value.onlineMatchId ?: return
        viewModelScope.launch {
            cloudRepo.respondUndoOnline(matchId, accept)
                .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
        }
    }

    fun resignMatch() {
        val ui = _gameUi.value
        if (ui.gameState.isFinished) return
        if (ui.mode == GameMode.ONLINE_MATCH || ui.mode == GameMode.PRIVATE_ROOM) {
            val matchId = ui.onlineMatchId ?: return
            soundManager.playResign()
            viewModelScope.launch {
                cloudRepo.resignOnlineMatch(matchId)
                    .onFailure { err -> showMessage(formatTurkishFirestoreError(err)) }
            }
            return
        }
        aiJob?.cancel()
        timerJob?.cancel()
        soundManager.playResign()
        val resigned = QuoridorEngine.resignPlayer(ui.gameState, ui.gameState.currentPlayerIndex)
        _gameUi.update {
            it.copy(
                gameState = resigned,
                validMoves = emptyList(),
                analysis = EloSystem.analyzeMatch(resigned)
            )
        }
        handleMatchFinished(resigned, null)
    }

    fun enterAnalysisReplay() {
        soundManager.playSheetOpen()
        val ui = _gameUi.value
        val notations = ui.gameState.moveHistory.map { it.notation }
        _gameUi.update {
            it.copy(
                isAnalyzingReplay = true,
                replayMoveNotations = notations,
                replayMoveIndex = notations.size,
                statusBanner = "Analiz Modu: ${notations.size} hamle"
            )
        }
    }

    fun scrubReplay(index: Int) {
        val ui = _gameUi.value
        val target = index.coerceIn(0, ui.replayMoveNotations.size)
        if (target != ui.replayMoveIndex) {
            soundManager.playReplayTick()
        }
        val rebuilt = QuoridorEngine.replay(
            playerCount = ui.gameState.playerCount,
            playerNames = ui.gameState.playerNames,
            botIndices = emptySet(),
            moveNotations = ui.replayMoveNotations,
            moveCount = target,
            rules = ui.gameState.rules,
            initialHorizontalWalls = ui.gameState.initialHorizontalWalls,
            initialVerticalWalls = ui.gameState.initialVerticalWalls
        )
        _gameUi.update {
            it.copy(
                gameState = rebuilt,
                replayMoveIndex = target,
                shortestPath = QuoridorEngine.findShortestPath(rebuilt.players[0], rebuilt.horizontalWalls, rebuilt.verticalWalls),
                statusBanner = "Hamle $target / ${ui.replayMoveNotations.size}"
            )
        }
    }

    private fun isHumanTurn(ui: GameUiState): Boolean = when (ui.mode) {
        GameMode.LOCAL_2P -> true
        GameMode.AI, GameMode.TOURNAMENT, GameMode.CUSTOM -> ui.gameState.currentPlayerIndex !in ui.botIndices
        GameMode.ONLINE_MATCH, GameMode.PRIVATE_ROOM -> ui.gameState.currentPlayerIndex == ui.userPlayerIndex
        GameMode.ANALYSIS -> false
    }

    private fun executeMove(move: QuoridorMove) {
        val ui = _gameUi.value
        if (ui.mode == GameMode.ONLINE_MATCH || ui.mode == GameMode.PRIVATE_ROOM) {
            val matchId = ui.onlineMatchId ?: return
            _gameUi.update { it.copy(isSubmittingOnlineMove = true, previewWall = null, previewWallValidation = null) }
            viewModelScope.launch {
                cloudRepo.submitOnlineMove(matchId, move, ui.gameState.moveNumber)
                    .onFailure { err ->
                        soundManager.playInvalidMove()
                        _gameUi.update {
                            it.copy(
                                isSubmittingOnlineMove = false,
                                statusBanner = formatTurkishFirestoreError(err)
                            )
                        }
                    }
            }
            return
        }

        val elapsed = (System.currentTimeMillis() - ui.turnStartedAtMs).coerceAtLeast(0L)
        val result = QuoridorEngine.applyMove(ui.gameState, move, elapsed)
        result.onFailure { err ->
            soundManager.playInvalidMove()
            _gameUi.update { it.copy(statusBanner = err.message ?: "Geçersiz hamle") }
        }.onSuccess { nextState ->
            playMoveSound(ui.gameState, move)
            val now = System.currentTimeMillis()
            val nextValid = if (!nextState.isFinished && nextState.currentPlayerIndex !in ui.botIndices) {
                QuoridorEngine.getValidPawnMoves(nextState, nextState.currentPlayerIndex)
            } else emptyList()

            _gameUi.update {
                it.copy(
                    gameState = nextState,
                    validMoves = nextValid,
                    shortestPath = QuoridorEngine.findShortestPath(nextState.players[it.userPlayerIndex], nextState.horizontalWalls, nextState.verticalWalls),
                    previewWall = null,
                    previewWallValidation = null,
                    hintMove = null,
                    statusBanner = null,
                    lastInvalidPos = null,
                    turnStartedAtMs = now,
                    remainingTurnSec = it.turnTimeSec,
                    keyboardCursor = nextState.currentPlayer.position
                )
            }

            if (nextState.isFinished) {
                handleMatchFinished(nextState, null)
            } else if ((ui.mode == GameMode.AI || ui.mode == GameMode.TOURNAMENT || ui.mode == GameMode.CUSTOM) && nextState.currentPlayerIndex in ui.botIndices) {
                triggerAiTurn()
            } else {
                startTurnTimer()
            }
        }
    }

    private fun triggerAiTurn() {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _gameUi.update { it.copy(isAiThinking = true, statusBanner = "${it.gameState.currentPlayer.name} düşünüyor…") }
            val ui = _gameUi.value
            val playerElo = _userProfile.value?.elo?.toInt() ?: _settings.value.guestRatingEstimate
            val totalGuest = (_settings.value.guestWins + _settings.value.guestLosses).coerceAtLeast(1)
            val winRate = _settings.value.guestWins.toFloat() / totalGuest

            val moveStart = System.currentTimeMillis()
            val chosen = withContext(Dispatchers.Default) {
                delay(280L) // Brief natural pacing feel
                QuoridorAi.chooseBestMove(ui.gameState, ui.aiDifficulty, playerElo, winRate)
            }
            val elapsed = System.currentTimeMillis() - moveStart
            val nextResult = QuoridorEngine.applyMove(ui.gameState, chosen, elapsed)
            nextResult.onSuccess { nextState ->
                playMoveSound(ui.gameState, chosen)
                val nextValid = if (!nextState.isFinished && nextState.currentPlayerIndex !in ui.botIndices) {
                    QuoridorEngine.getValidPawnMoves(nextState, nextState.currentPlayerIndex)
                } else emptyList()

                _gameUi.update {
                    it.copy(
                        gameState = nextState,
                        isAiThinking = false,
                        validMoves = nextValid,
                        shortestPath = QuoridorEngine.findShortestPath(nextState.players[it.userPlayerIndex], nextState.horizontalWalls, nextState.verticalWalls),
                        statusBanner = "${ui.gameState.currentPlayer.name}: ${chosen.toTurkishLabel()}",
                        turnStartedAtMs = System.currentTimeMillis(),
                        remainingTurnSec = it.turnTimeSec
                    )
                }
                if (nextState.isFinished) {
                    handleMatchFinished(nextState, null)
                } else if (nextState.currentPlayerIndex in ui.botIndices) {
                    triggerAiTurn()
                } else {
                    startTurnTimer()
                }
            }.onFailure {
                _gameUi.update { it.copy(isAiThinking = false) }
            }
        }
    }

    private fun startTurnTimer() {
        timerJob?.cancel()
        val ui = _gameUi.value
        if (ui.turnTimeSec <= 0 || ui.gameState.isFinished || ui.isAnalyzingReplay) return
        _gameUi.update { it.copy(remainingTurnSec = ui.turnTimeSec) }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _gameUi.value
                if (cur.gameState.isFinished || cur.isAnalyzingReplay) break
                val nextSec = (cur.remainingTurnSec - 1).coerceAtLeast(0)
                _gameUi.update { it.copy(remainingTurnSec = nextSec) }
                if (nextSec in 1..10 && isHumanTurn(cur)) {
                    soundManager.playLowTimeTick(nextSec)
                }
                if (nextSec == 0 && (cur.mode == GameMode.AI || cur.mode == GameMode.TOURNAMENT || cur.mode == GameMode.CUSTOM) && cur.gameState.currentPlayerIndex !in cur.botIndices) {
                    soundManager.playTimeout()
                    showMessage("Süre doldu! Otomatik en iyi güvenli hamle uygulandı.")
                    val fallback = QuoridorEngine.getValidPawnMoves(cur.gameState).firstOrNull()
                    if (fallback != null) executeMove(QuoridorMove.PawnMove(fallback))
                    break
                }
            }
        }
    }

    private fun playMoveSound(prevState: QuoridorGameState, move: QuoridorMove) {
        when (move) {
            is QuoridorMove.PlaceWall -> soundManager.playWallPlace()
            is QuoridorMove.PawnMove -> {
                val from = prevState.currentPlayer.position
                val dr = kotlin.math.abs(move.target.row - from.row)
                val dc = kotlin.math.abs(move.target.col - from.col)
                when {
                    dr >= 1 && dc >= 1 -> soundManager.playDiagonalJump()
                    dr + dc >= 2 -> soundManager.playJumpMove()
                    else -> soundManager.playPawnMove()
                }
            }
        }
    }

    private fun handleMatchFinished(finalState: QuoridorGameState, onlineMatch: OnlineMatch?) {
        timerJob?.cancel()
        heartbeatJob?.cancel()
        val ui = _gameUi.value
        val analysis = EloSystem.analyzeMatch(finalState)
        val userWon = finalState.winnerIndex == ui.userPlayerIndex
        if (userWon) soundManager.playVictory() else soundManager.playDefeat()

        val myStats = analysis.playerStats.getOrNull(ui.userPlayerIndex)
        val bestDelay = myStats?.bestWallDelay ?: 0
        val duration = (System.currentTimeMillis() - ui.matchStartedAtMs).coerceAtLeast(0L)

        _gameUi.update {
            it.copy(
                analysis = analysis,
                isAiThinking = false,
                validMoves = emptyList(),
                replayMoveNotations = finalState.moveHistory.map { m -> m.notation },
                replayMoveIndex = finalState.moveHistory.size
            )
        }

        // Persist match locally in Room for history & analysis replay
        viewModelScope.launch {
            val entity = LocalMatchEntity(
                mode = ui.mode.labelTr,
                playerCount = finalState.playerCount,
                difficulty = if (ui.mode == GameMode.AI) ui.aiDifficulty.labelTr else null,
                playerNamesJson = JSONArray(finalState.playerNames).toString(),
                movesJson = JSONArray(finalState.moveHistory.map { it.notation }).toString(),
                winnerIndex = finalState.winnerIndex,
                userPlayerIndex = ui.userPlayerIndex,
                moveCount = finalState.moveHistory.size,
                bestWallDelay = bestDelay,
                durationMs = duration
            )
            localRepo.recordLocalMatch(entity)

            if (onlineMatch != null && onlineMatch.ranked) {
                // Only online ranked matches modify cloud ELO!
                val profile = _userProfile.value
                if (profile != null) {
                    val prevAch = profile.achievements.toSet()
                    val res = cloudRepo.applyRankedResultForSelf(onlineMatch, profile, bestDelay)
                    res.onSuccess { delta ->
                        val unlocked = EloSystem.evaluateUnlockedAchievements(
                            existing = prevAch,
                            didWin = userWon,
                            moveCount = finalState.moveHistory.size,
                            bestWallDelay = bestDelay,
                            aiDifficulty = null,
                            isOnline = true,
                            newStreak = if (userWon) profile.streak.toInt() + 1 else 0,
                            newElo = (profile.elo.toInt() + delta)
                        ) - prevAch
                        _gameUi.update {
                            it.copy(
                                eloDeltaResult = delta,
                                newAchievementsUnlocked = unlocked.toList()
                            )
                        }
                    }
                }
            } else if (ui.mode == GameMode.AI || ui.mode == GameMode.TOURNAMENT) {
                val s = localRepo.getSettings()
                val newEst = s.guestRatingEstimate + EloSystem.calculateDelta(
                    playerElo = s.guestRatingEstimate,
                    opponentElo = ui.aiDifficulty.ratingHint,
                    score = if (userWon) 1.0 else 0.0,
                    gamesPlayed = s.guestWins + s.guestLosses
                )
                val prevAch = s.guestAchievementsCsv.split(",").filter { it.isNotBlank() }.toSet()
                val newAch = EloSystem.evaluateUnlockedAchievements(
                    existing = prevAch,
                    didWin = userWon,
                    moveCount = finalState.moveHistory.size,
                    bestWallDelay = bestDelay,
                    aiDifficulty = ui.aiDifficulty,
                    isOnline = false,
                    newStreak = if (userWon) s.guestStreak + 1 else 0,
                    newElo = newEst
                )
                localRepo.updateGuestStats(userWon, newEst, newAch)
                _gameUi.update {
                    it.copy(newAchievementsUnlocked = (newAch - prevAch).toList())
                }
            }

            // Award XP, update Daily Quests, and advance Tournament Cup progression
            val currentSettings = localRepo.getSettings()
            val prevWinsForDiff = if (userWon && (ui.mode == GameMode.AI || ui.mode == GameMode.TOURNAMENT)) {
                (currentSettings.guestWins - 1).coerceAtLeast(0)
            } else {
                currentSettings.guestWins
            }
            val prevCosm = currentCosmeticProgress(
                s = currentSettings.copy(guestWins = prevWinsForDiff),
                p = _userProfile.value
            )

            var xpGain = if (userWon) 35 else 10
            var nextRound = currentSettings.tournamentRound
            var nextCups = currentSettings.tournamentCupsWon

            if (ui.mode == GameMode.TOURNAMENT) {
                val playedRound = ui.tournamentRoundIndex ?: currentSettings.tournamentRound
                if (userWon) {
                    xpGain = TournamentCatalog.ROUNDS.getOrNull(playedRound)?.rewardXp ?: 60
                    if (playedRound >= TournamentCatalog.ROUNDS.lastIndex) {
                        nextCups += 1
                        nextRound = 0
                        soundManager.playTournamentWin()
                        showMessage("Büyük Turnuva Kupası'nı kazandınız! (+$xpGain XP)")
                    } else {
                        nextRound = playedRound + 1
                    }
                } else {
                    nextRound = 0
                }
            }

            val (today, progressMap, claimedSet) = DailyQuestCatalog.normalizedForToday(
                currentSettings.dailyQuestDate,
                currentSettings.dailyQuestProgressCsv,
                currentSettings.dailyQuestClaimedCsv
            )
            var nextProgress = DailyQuestCatalog.incrementQuest(progressMap, "play_5_matches", 1)
            if (finalState.playerCount == 4) {
                nextProgress = DailyQuestCatalog.incrementQuest(nextProgress, "play_4p_match", 1)
            }
            if (userWon && ui.mode != GameMode.LOCAL_2P) {
                nextProgress = DailyQuestCatalog.incrementQuest(nextProgress, "win_match", 1)
                if (ui.mode == GameMode.TOURNAMENT) {
                    nextProgress = DailyQuestCatalog.incrementQuest(nextProgress, "tournament_round_win", 1)
                }
                if (ui.mode == GameMode.AI && ui.aiDifficulty in setOf(AiDifficulty.ZOR, AiDifficulty.UZMAN, AiDifficulty.SAMPIYON)) {
                    nextProgress = DailyQuestCatalog.incrementQuest(nextProgress, "win_hard_ai", 1)
                }
                if (ui.mode == GameMode.AI && ui.aiDifficulty == AiDifficulty.SAMPIYON) {
                    nextProgress = DailyQuestCatalog.incrementQuest(nextProgress, "win_champion_ai", 1)
                }
                val currentStreak = maxOf(currentSettings.guestStreak, _userProfile.value?.streak?.toInt() ?: 0)
                nextProgress = DailyQuestCatalog.setQuestProgress(nextProgress, "win_streak_2", currentStreak)
            }
            if (bestDelay >= 3) {
                nextProgress = DailyQuestCatalog.incrementQuest(nextProgress, "smart_wall", 1)
            }
            if (bestDelay >= 4) {
                nextProgress = DailyQuestCatalog.incrementQuest(nextProgress, "smart_wall_hard", 1)
            }

            val prevLevel = ProgressionSystem.computeLevelInfo(currentSettings.xp).level
            val nextXp = currentSettings.xp + xpGain
            val nextLevel = ProgressionSystem.computeLevelInfo(nextXp).level
            val nextMatches = currentSettings.totalMatchesPlayed + 1

            val savedSettings = currentSettings.copy(
                xp = nextXp,
                totalMatchesPlayed = nextMatches,
                tournamentRound = nextRound,
                tournamentCupsWon = nextCups,
                dailyQuestDate = today,
                dailyQuestProgressCsv = DailyQuestCatalog.encodeProgress(nextProgress),
                dailyQuestClaimedCsv = DailyQuestCatalog.encodeClaimed(claimedSet)
            )
            localRepo.saveSettings(savedSettings)

            val nextCosm = currentCosmeticProgress(savedSettings, _userProfile.value)
            val newlyUnlockedCosmetics = CosmeticsCatalog.newlyUnlockedTitles(prevCosm, nextCosm)

            _gameUi.update {
                it.copy(
                    xpEarnedResult = xpGain,
                    leveledUpTo = if (nextLevel > prevLevel) nextLevel else null,
                    newCosmeticsUnlocked = newlyUnlockedCosmetics
                )
            }
            if (nextLevel > prevLevel) {
                soundManager.playLevelUp()
            } else if (newlyUnlockedCosmetics.isNotEmpty()) {
                soundManager.playUnlock()
            }
            if (newlyUnlockedCosmetics.isNotEmpty()) {
                showMessage("Yeni koleksiyon açıldı: ${newlyUnlockedCosmetics.joinToString(", ")}")
            }
        }
    }

    private fun parseJsonStringList(raw: String): List<String> = try {
        val arr = JSONArray(raw)
        List(arr.length()) { arr.optString(it) }
    } catch (_: Exception) {
        emptyList()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            val localRepo = LocalRepository(QuoridorDatabase.getInstance(appCtx))
            val cloudRepo = FirestoreRepository(appCtx)
            val soundManager = SoundManager(appCtx)
            return QuoridorViewModel(localRepo, cloudRepo, soundManager) as T
        }
    }
}
