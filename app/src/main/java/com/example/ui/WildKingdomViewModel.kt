package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WildKingdomRepository
import com.example.engine.ArenaFightState
import com.example.engine.ArenaOutcome
import com.example.engine.BattleRoyaleState
import com.example.engine.EntityKind
import com.example.engine.WildAudioEngine
import com.example.engine.WorldSimState
import com.example.engine.WorldSimulationEngine
import com.example.model.CameraPerspective
import com.example.model.FamilyMember
import com.example.model.GameCatalog
import com.example.model.LeaderboardEntry
import com.example.model.LifeStage
import com.example.model.MultiplayerRoom
import com.example.model.RoomMode
import com.example.model.SeasonType
import com.example.model.Species
import com.example.model.UserProfile
import com.example.model.WeatherType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class EvolutionStat {
    STRENGTH,
    SPEED,
    ENDURANCE,
    HUNTING,
}

class WildKingdomViewModel(
    private val repository: WildKingdomRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
) : ViewModel() {

    private val engine = WorldSimulationEngine()
    private val audio = WildAudioEngine()

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(profile ?: UserProfile(userId = currentUserId, displayName = initialDisplayName))
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val familyState: StateFlow<UiState<List<FamilyMember>>> = repository.observeFamilyMembers(currentUserId)
        .map<List<FamilyMember>, UiState<List<FamilyMember>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing family", root)
            emit(UiState.Error(root.message ?: "Failed to load family"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing leaderboard", root)
            emit(UiState.Error(root.message ?: "Failed to load leaderboard"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> = repository.observePublicRooms()
        .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing public rooms", root)
            emit(UiState.Error(root.message ?: "Failed to load servers"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> = repository.observeMyRooms(currentUserId)
        .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing my rooms", root)
            emit(UiState.Error(root.message ?: "Failed to load joined rooms"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _worldSim = MutableStateFlow(WorldSimState())
    val worldSim: StateFlow<WorldSimState> = _worldSim.asStateFlow()

    private val _arenaState = MutableStateFlow(ArenaFightState())
    val arenaState: StateFlow<ArenaFightState> = _arenaState.asStateFlow()

    private val _battleRoyale = MutableStateFlow(BattleRoyaleState())
    val battleRoyale: StateFlow<BattleRoyaleState> = _battleRoyale.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _audioMuted = MutableStateFlow(false)
    val audioMuted: StateFlow<Boolean> = _audioMuted.asStateFlow()

    private val _tvViewEnabled = MutableStateFlow(false)
    val tvViewEnabled: StateFlow<Boolean> = _tvViewEnabled.asStateFlow()

    private var worldLoopJob: Job? = null
    private var arenaLoopJob: Job? = null
    private var brLoopJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName)
        }
        initWorldFromProfile()
    }

    private fun currentProfile(): UserProfile {
        return (profileState.value as? UiState.Success)?.data
            ?: UserProfile(userId = currentUserId, displayName = initialDisplayName)
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun selectSpeciesAndEcosystem(speciesId: String, ecosystemId: String) {
        val current = currentProfile()
        val updated = current.copy(activeSpeciesId = speciesId, activeEcosystemId = ecosystemId)
        viewModelScope.launch {
            val res = repository.updateProgression(updated)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Cloud sync failed"
            } else {
                val sp = GameCatalog.findSpecies(speciesId)
                _worldSim.value = engine.createInitialWorld(ecosystemId, sp, updated)
                _statusBanner.value = "Selected ${sp.name} in ${GameCatalog.findEcosystem(ecosystemId).name}"
            }
        }
    }

    fun evolveAttribute(stat: EvolutionStat) {
        val current = currentProfile()
        val cost = 60L
        if (current.xp < cost) {
            _statusBanner.value = "Need $cost XP to evolve ${stat.name.lowercase()}"
            return
        }
        val nextXp = current.xp - cost
        val next = when (stat) {
            EvolutionStat.STRENGTH -> current.copy(xp = nextXp, strengthBonus = current.strengthBonus + 4L, dominanceRating = current.dominanceRating + 25L)
            EvolutionStat.SPEED -> current.copy(xp = nextXp, speedBonus = current.speedBonus + 4L, dominanceRating = current.dominanceRating + 25L)
            EvolutionStat.ENDURANCE -> current.copy(xp = nextXp, enduranceBonus = current.enduranceBonus + 4L, dominanceRating = current.dominanceRating + 25L)
            EvolutionStat.HUNTING -> current.copy(xp = nextXp, huntingBonus = current.huntingBonus + 4L, dominanceRating = current.dominanceRating + 25L)
        }
        viewModelScope.launch {
            val res = repository.updateProgression(next)
            _statusBanner.value = if (res.isSuccess) "Evolved ${stat.name.lowercase()}! (+25 Dominance)" else "Evolution save failed"
        }
    }

    fun updateClanName(clanName: String) {
        val current = currentProfile()
        viewModelScope.launch {
            val res = repository.updateProgression(current.copy(clanName = clanName.trim().take(32)))
            _statusBanner.value = if (res.isSuccess) "Joined clan '${clanName.trim()}'" else "Failed to update clan"
        }
    }

    private fun grantProgressionXp(xpGain: Long, arenaWin: Boolean = false, brWin: Boolean = false) {
        if (xpGain <= 0L && !arenaWin && !brWin) return
        val current = currentProfile()
        val totalXp = current.xp + xpGain
        val nextStage = LifeStage.forXp(totalXp).name
        val domBoost = xpGain / 2L + (if (arenaWin) 45L else 0L) + (if (brWin) 120L else 0L)
        val updated = current.copy(
            xp = totalXp,
            lifeStage = nextStage,
            dominanceRating = current.dominanceRating + domBoost,
            arenaWins = current.arenaWins + (if (arenaWin) 1L else 0L),
            battleRoyaleWins = current.battleRoyaleWins + (if (brWin) 1L else 0L),
        )
        viewModelScope.launch {
            repository.updateProgression(updated)
        }
    }

    // --- OPEN WORLD SIMULATION ---
    fun initWorldFromProfile(forceEcosystemId: String? = null, cameraOverride: CameraPerspective? = null) {
        val prof = currentProfile()
        val ecoId = forceEcosystemId ?: prof.activeEcosystemId
        val sp = GameCatalog.findSpecies(prof.activeSpeciesId)
        val world = engine.createInitialWorld(ecoId, sp, prof)
        _worldSim.value = if (cameraOverride != null) world.copy(cameraPerspective = cameraOverride) else world
    }

    fun setWorldLoopRunning(running: Boolean) {
        worldLoopJob?.cancel()
        if (!running) return
        worldLoopJob = viewModelScope.launch {
            while (true) {
                delay(33L)
                val prof = currentProfile()
                val sp = GameCatalog.findSpecies(prof.activeSpeciesId)
                _worldSim.update { engine.stepWorld(it, 0.033f, sp, prof) }
            }
        }
    }

    fun setWorldJoystick(jx: Float, jy: Float) {
        _worldSim.update { it.copy(joyX = jx, joyY = jy) }
    }

    fun toggleSprint() {
        _worldSim.update { it.copy(sprinting = !it.sprinting) }
    }

    fun toggleSleep() {
        _worldSim.update { it.copy(sleeping = !it.sleeping) }
    }

    fun toggleScentSense() {
        _worldSim.update { it.copy(scentSense = !it.scentSense) }
    }

    fun toggleAudioMute() {
        val next = !_audioMuted.value
        _audioMuted.value = next
        audio.muted = next
    }

    fun setTvViewEnabled(enabled: Boolean) {
        _tvViewEnabled.value = enabled
    }

    fun toggleTvView() {
        _tvViewEnabled.value = !_tvViewEnabled.value
    }

    fun setCameraPerspective(perspective: CameraPerspective) {
        _worldSim.update { it.copy(cameraPerspective = perspective) }
    }

    fun performWorldAction() {
        val prev = _worldSim.value
        val prof = currentProfile()
        val sp = GameCatalog.findSpecies(prof.activeSpeciesId)
        val (nextState, xpEarned) = engine.performWorldAction(prev, sp, prof)
        _worldSim.value = nextState
        when (prev.nearbyKind) {
            EntityKind.WATERHOLE -> audio.playWaterDrink()
            EntityKind.PREY, EntityKind.PREDATOR -> audio.playStrike()
            else -> audio.playRoar(sp.category)
        }
        if (xpEarned > 0L) grantProgressionXp(xpEarned)
    }

    fun triggerWorldSpecial() {
        val prev = _worldSim.value
        val prof = currentProfile()
        val sp = GameCatalog.findSpecies(prof.activeSpeciesId)
        val (nextState, xpEarned) = engine.triggerWorldSpecialAbility(prev, sp, prof)
        _worldSim.value = nextState
        if (prev.abilityCooldown <= 0f) {
            audio.playRoar(sp.category)
        }
        if (xpEarned > 0L) grantProgressionXp(xpEarned)
    }

    // God Mode Controls
    fun godChangeWeather(weather: WeatherType) {
        _worldSim.update { it.copy(weather = weather, eventFeed = (listOf("God Mode: Weather set to ${weather.label}") + it.eventFeed).take(4)) }
    }

    fun godChangeSeason(season: SeasonType) {
        _worldSim.update { it.copy(season = season, eventFeed = (listOf("God Mode: Season shifted to ${season.label}") + it.eventFeed).take(4)) }
    }

    fun godToggleDayNight() {
        _worldSim.update {
            val nextHour = if (it.timeOfDayHours in 6f..19f) 22.5f else 13.0f
            it.copy(timeOfDayHours = nextHour, eventFeed = (listOf(if (nextHour > 19f) "God Mode: Night fell across the realm" else "God Mode: Sun rose over the world") + it.eventFeed).take(4))
        }
    }

    fun godSpawnWildlife(kind: EntityKind) {
        val pool = GameCatalog.speciesInEcosystem(_worldSim.value.ecosystemId)
        val sp = pool[Random.nextInt(pool.size)]
        _worldSim.update { engine.godSpawnEntity(it, sp, kind) }
    }

    // --- FAMILY & GENERATION ---
    fun courtPartnerInSpecies(customName: String) {
        val prof = currentProfile()
        val sp = GameCatalog.findSpecies(prof.activeSpeciesId)
        val trait = GameCatalog.geneticTraits[Random.nextInt(GameCatalog.geneticTraits.size)]
        val name = customName.trim().ifBlank { "${sp.name.substringAfterLast(' ')} Mate" }
        viewModelScope.launch {
            val res = repository.addFamilyMember(
                name = name,
                speciesId = sp.id,
                role = "PARTNER",
                lifeStage = LifeStage.ADULT,
                geneticTrait = trait,
                generation = prof.generation,
            )
            _statusBanner.value = if (res.isSuccess) "Partner '$name' joined your ${sp.socialGroupName}!" else "Could not add partner"
        }
    }

    fun createOffspring(babyName: String) {
        val prof = currentProfile()
        val sp = GameCatalog.findSpecies(prof.activeSpeciesId)
        val trait = GameCatalog.geneticTraits[Random.nextInt(GameCatalog.geneticTraits.size)]
        val name = babyName.trim().ifBlank { "Cub Gen-${prof.generation + 1}" }
        viewModelScope.launch {
            val res = repository.addFamilyMember(
                name = name,
                speciesId = sp.id,
                role = "OFFSPRING",
                lifeStage = LifeStage.BABY,
                geneticTrait = trait,
                generation = prof.generation,
            )
            if (res.isSuccess) {
                grantProgressionXp(35L)
                _statusBanner.value = "New offspring '$name' born with trait '$trait'!"
            } else {
                _statusBanner.value = "Failed to raise offspring"
            }
        }
    }

    fun trainFamilyMember(member: FamilyMember) {
        val nextSkill = (member.skillLevel + 15L).coerceAtMost(100L)
        val nextStage = when {
            nextSkill >= 85L -> LifeStage.ALPHA
            nextSkill >= 55L -> LifeStage.ADULT
            nextSkill >= 30L -> LifeStage.JUVENILE
            else -> LifeStage.BABY
        }
        viewModelScope.launch {
            val res = repository.updateFamilyMember(
                memberId = member.id,
                name = member.name,
                lifeStage = nextStage,
                skillLevel = nextSkill,
                healthPercent = 100L,
            )
            if (res.isSuccess) {
                grantProgressionXp(20L)
                _statusBanner.value = "${member.name} trained to Lv.$nextSkill (${nextStage.label})"
            }
        }
    }

    fun advanceGeneration() {
        val prof = currentProfile()
        val nextGen = prof.generation + 1L
        val updated = prof.copy(
            generation = nextGen,
            lifeStage = LifeStage.BABY.name,
            strengthBonus = prof.strengthBonus + 2L,
            speedBonus = prof.speedBonus + 2L,
            enduranceBonus = prof.enduranceBonus + 2L,
            huntingBonus = prof.huntingBonus + 2L,
            dominanceRating = prof.dominanceRating + 60L,
        )
        viewModelScope.launch {
            val res = repository.updateProgression(updated)
            _statusBanner.value = if (res.isSuccess) "Generation $nextGen begun with inherited genetic bonuses!" else "Failed to advance generation"
        }
    }

    fun releaseFamilyMember(memberId: String) {
        viewModelScope.launch {
            repository.deleteFamilyMember(memberId)
        }
    }

    // --- 1V1 ARENA ---
    fun startArenaFight(enemySpeciesId: String, arenaEcosystemId: String, ranked: Boolean, tournamentMode: Boolean, round: Int = 1) {
        val prof = currentProfile()
        val playerSp = GameCatalog.findSpecies(prof.activeSpeciesId)
        val enemySp = GameCatalog.findSpecies(enemySpeciesId)
        _arenaState.value = engine.startArenaFight(playerSp, enemySp, arenaEcosystemId, ranked, tournamentMode, round, prof)
        arenaLoopJob?.cancel()
        arenaLoopJob = viewModelScope.launch {
            while (true) {
                delay(33L)
                val next = engine.stepArenaFight(_arenaState.value, 0.033f)
                _arenaState.value = next
                if (next.outcome != ArenaOutcome.ONGOING) break
            }
        }
    }

    fun arenaAttack(special: Boolean) {
        val prof = currentProfile()
        val prev = _arenaState.value
        val next = engine.arenaPlayerAttack(prev, special, prof)
        _arenaState.value = next
        if (next != prev) {
            if (special) audio.playRoar(GameCatalog.findSpecies(prev.playerSpeciesId).category) else audio.playStrike()
        }
        if (prev.outcome == ArenaOutcome.ONGOING && next.outcome == ArenaOutcome.VICTORY) {
            grantProgressionXp(xpGain = if (next.ranked) 85L else 45L, arenaWin = true)
        }
    }

    fun arenaDodge() {
        _arenaState.update { engine.arenaPlayerDodge(it) }
    }

    fun stopArena() {
        arenaLoopJob?.cancel()
        _arenaState.update { it.copy(active = false) }
    }

    // --- BATTLE ROYALE ---
    fun startBattleRoyale(teamMode: Boolean, totalCount: Int) {
        val prof = currentProfile()
        val sp = GameCatalog.findSpecies(prof.activeSpeciesId)
        _battleRoyale.value = engine.startBattleRoyale(sp, teamMode, totalCount, prof)
        brLoopJob?.cancel()
        brLoopJob = viewModelScope.launch {
            while (true) {
                delay(33L)
                val prev = _battleRoyale.value
                val next = engine.stepBattleRoyale(prev, 0.033f, sp, prof)
                _battleRoyale.value = next
                if (!prev.finished && next.finished) {
                    val won = next.placement == 1
                    grantProgressionXp(
                        xpGain = if (won) 180L else (next.kills * 25L + 30L),
                        brWin = won,
                    )
                    break
                }
            }
        }
    }

    fun setBattleRoyaleJoystick(jx: Float, jy: Float) {
        _battleRoyale.update { it.copy(joyX = jx, joyY = jy) }
    }

    fun battleRoyaleAttack() {
        val prof = currentProfile()
        val sp = GameCatalog.findSpecies(prof.activeSpeciesId)
        val prev = _battleRoyale.value
        val next = engine.battleRoyaleStrike(prev, sp, prof)
        _battleRoyale.value = next
        if (next != prev) audio.playStrike()
        if (!prev.finished && next.finished && next.placement == 1) {
            grantProgressionXp(xpGain = 180L, brWin = true)
        }
    }

    fun battleRoyaleAllyOrBetray() {
        val prev = _battleRoyale.value
        val next = engine.battleRoyaleAllianceOrBetray(prev)
        _battleRoyale.value = next
        if (!prev.finished && next.finished && next.placement == 1) {
            grantProgressionXp(xpGain = 180L, brWin = true)
        }
    }

    fun stopBattleRoyale() {
        brLoopJob?.cancel()
        _battleRoyale.update { it.copy(active = false) }
    }

    // --- MULTIPLAYER ROOMS ---
    fun createMultiplayerRoom(roomName: String, mode: RoomMode, ecosystemId: String, publicRoom: Boolean, inviteCode: String) {
        val prof = currentProfile()
        viewModelScope.launch {
            val res = repository.createRoom(prof.displayName, roomName, mode, ecosystemId, publicRoom, inviteCode)
            _statusBanner.value = if (res.isSuccess) "Server '$roomName' is live!" else "Failed to create room"
        }
    }

    fun joinMultiplayerRoom(room: MultiplayerRoom) {
        viewModelScope.launch {
            val res = repository.joinRoom(room)
            _statusBanner.value = if (res.isSuccess) "Joined '${room.roomName}'!" else "Could not join room"
        }
    }

    fun leaveMultiplayerRoom(room: MultiplayerRoom) {
        viewModelScope.launch {
            val res = repository.leaveOrCloseRoom(room)
            _statusBanner.value = if (res.isSuccess) "Left '${room.roomName}'" else "Could not update room"
        }
    }

    override fun onCleared() {
        super.onCleared()
        worldLoopJob?.cancel()
        arenaLoopJob?.cancel()
        brLoopJob?.cancel()
    }

    private companion object {
        const val TAG = "WildKingdomVM"
    }
}
