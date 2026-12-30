package com.example.carrom

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.hypot

sealed interface HapticCue {
    data object LightTick : HapticCue
    data object Strike : HapticCue
    data object Pocket : HapticCue
    data object Foul : HapticCue
}

class CarromViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = CarromPreferencesRepository(application.applicationContext)
    private val soundEngine = CarromSoundEngine()

    private val _uiState = MutableStateFlow(
        CarromUiState(
            pieces = CarromDrills.buildStandardRack(),
        )
    )
    val uiState: StateFlow<CarromUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<HapticCue>(extraBufferCapacity = 16)
    val haptics: SharedFlow<HapticCue> = _haptics.asSharedFlow()

    private val undoStack = ArrayDeque<BoardSnapshot>()
    private var physicsJob: Job? = null
    private var bannerJob: Job? = null
    private var shotPocketedThisTurn = mutableListOf<PieceType>()

    init {
        viewModelScope.launch {
            prefsRepo.storedFlow.collect { stored ->
                _uiState.update { state ->
                    val updatedPred = if (state.isAiming && state.aimVector != null) {
                        CarromPhysics.predictTrajectory(
                            state.pieces,
                            state.aimVector,
                            stored.settings.guideDepth,
                        )
                    } else {
                        state.prediction
                    }
                    state.copy(
                        settings = stored.settings,
                        clearedDrillIds = stored.clearedDrillIds,
                        bestShotByDrill = stored.bestShotByDrill,
                        prediction = updatedPred,
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectDrillCategory(category: DrillCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun switchGameMode(mode: GameMode) {
        if (mode == GameMode.DRILL) {
            val preset = _uiState.value.activeDrill ?: CarromDrills.presets.first()
            loadDrill(preset)
            return
        }
        cancelPhysics()
        undoStack.clear()
        _uiState.update { state ->
            state.copy(
                gameMode = mode,
                activeDrill = null,
                pieces = CarromDrills.buildStandardRack(),
                strikerBaselineX = 0.5f,
                isMoving = false,
                isAiming = false,
                aimVector = null,
                aimPower = 0f,
                prediction = TrajectoryPrediction(),
                whitePocketed = 0,
                blackPocketed = 0,
                queenState = QueenState.ON_BOARD,
                currentTurnIsWhite = true,
                totalShots = 0,
                streak = 0,
                drillAttempts = 0,
                drillCleared = false,
                boardCleared = false,
                bannerMessage = null,
                canUndo = false,
            )
        }
    }

    fun loadDrill(preset: DrillPreset) {
        cancelPhysics()
        undoStack.clear()
        val resolvedX = CarromPhysics.resolveStrikerOverlap(preset.pieces, preset.strikerX)
        val pieces = CarromDrills.withStrikerX(preset.pieces, resolvedX)
        _uiState.update { state ->
            val boostedSettings = if (state.settings.guideDepth in 1 until preset.recommendedBounce) {
                state.settings.copy(guideDepth = preset.recommendedBounce)
            } else {
                state.settings
            }
            if (boostedSettings != state.settings) {
                viewModelScope.launch { prefsRepo.saveSettings(boostedSettings) }
            }
            state.copy(
                activeTab = AppTab.BOARD,
                gameMode = GameMode.DRILL,
                activeDrill = preset,
                pieces = pieces,
                strikerBaselineX = resolvedX,
                isMoving = false,
                isAiming = false,
                aimVector = null,
                aimPower = 0f,
                prediction = TrajectoryPrediction(),
                whitePocketed = 0,
                blackPocketed = 0,
                queenState = QueenState.ON_BOARD,
                currentTurnIsWhite = true,
                drillAttempts = 0,
                drillCleared = false,
                boardCleared = false,
                bannerMessage = preset.tip,
                bannerIsError = false,
                bannerIsSuccess = false,
                canUndo = false,
                settings = boostedSettings,
            )
        }
    }

    fun loadNextDrill() {
        val current = _uiState.value.activeDrill
        val list = CarromDrills.presets
        val idx = if (current == null) 0 else (list.indexOfFirst { it.id == current.id } + 1) % list.size
        loadDrill(list[idx])
    }

    fun exitDrillToPractice() {
        switchGameMode(GameMode.PRACTICE)
    }

    fun resetBoard() {
        val state = _uiState.value
        val activeDrill = state.activeDrill
        if (state.gameMode == GameMode.DRILL && activeDrill != null) {
            loadDrill(activeDrill)
        } else {
            switchGameMode(state.gameMode)
        }
    }

    fun moveStrikerBaseline(desiredX: Float) {
        val state = _uiState.value
        if (state.isMoving) return
        val resolvedX = CarromPhysics.resolveStrikerOverlap(state.pieces, desiredX)
        val updated = CarromDrills.withStrikerX(state.pieces, resolvedX)
        _uiState.update {
            it.copy(
                strikerBaselineX = resolvedX,
                pieces = updated,
                prediction = if (it.isAiming && it.aimVector != null) {
                    CarromPhysics.predictTrajectory(updated, it.aimVector, it.settings.guideDepth)
                } else {
                    TrajectoryPrediction()
                },
            )
        }
    }

    fun updateAim(aimDirection: Offset?, power: Float) {
        val state = _uiState.value
        if (state.isMoving) return
        if (aimDirection == null || power < 0.02f) {
            _uiState.update {
                it.copy(
                    isAiming = false,
                    aimVector = null,
                    aimPower = 0f,
                    prediction = TrajectoryPrediction(),
                )
            }
            return
        }
        val mag = hypot(aimDirection.x, aimDirection.y)
        if (mag < 1e-4f) return
        val unit = Offset(aimDirection.x / mag, aimDirection.y / mag)
        val clampedPower = power.coerceIn(0f, 1f)
        val pred = CarromPhysics.predictTrajectory(
            pieces = state.pieces,
            aimDir = unit,
            maxBounces = state.settings.guideDepth,
        )
        _uiState.update {
            it.copy(
                isAiming = true,
                aimVector = unit,
                aimPower = clampedPower,
                prediction = pred,
            )
        }
    }

    fun cancelAim() {
        _uiState.update {
            it.copy(
                isAiming = false,
                aimVector = null,
                aimPower = 0f,
                prediction = TrajectoryPrediction(),
            )
        }
    }

    fun releaseShot() {
        val state = _uiState.value
        if (state.isMoving || !state.isAiming) return
        val dir = state.aimVector ?: return
        val power = state.aimPower
        if (power < BoardGeometry.MIN_LAUNCH_POWER) {
            cancelAim()
            return
        }

        // Save undo snapshot before shooting
        undoStack.addLast(
            BoardSnapshot(
                pieces = state.pieces,
                whitePocketed = state.whitePocketed,
                blackPocketed = state.blackPocketed,
                queenState = state.queenState,
                totalShots = state.totalShots,
                streak = state.streak,
                currentTurnIsWhite = state.currentTurnIsWhite,
                drillAttempts = state.drillAttempts,
            )
        )
        if (undoStack.size > 15) undoStack.removeFirst()

        val speed = BoardGeometry.MAX_STRIKER_SPEED * (0.28f + 0.72f * power)
        val launched = state.pieces.map { p ->
            if (p.type == PieceType.STRIKER) {
                p.copy(vel = Offset(dir.x * speed, dir.y * speed))
            } else {
                p
            }
        }

        if (state.settings.soundEnabled) soundEngine.playStrike(power)
        emitHaptic(HapticCue.Strike)

        shotPocketedThisTurn.clear()
        _uiState.update {
            it.copy(
                pieces = launched,
                isMoving = true,
                isAiming = false,
                aimVector = null,
                aimPower = 0f,
                prediction = TrajectoryPrediction(),
                totalShots = it.totalShots + 1,
                drillAttempts = if (it.gameMode == GameMode.DRILL) it.drillAttempts + 1 else it.drillAttempts,
                canUndo = undoStack.isNotEmpty(),
                bannerMessage = null,
            )
        }

        startPhysicsLoop()
    }

    fun undoLastShot() {
        val snap = undoStack.removeLastOrNull() ?: return
        cancelPhysics()
        val strikerX = snap.pieces.firstOrNull { it.type == PieceType.STRIKER }?.pos?.x ?: 0.5f
        _uiState.update {
            it.copy(
                pieces = snap.pieces,
                strikerBaselineX = strikerX,
                whitePocketed = snap.whitePocketed,
                blackPocketed = snap.blackPocketed,
                queenState = snap.queenState,
                totalShots = snap.totalShots,
                streak = snap.streak,
                currentTurnIsWhite = snap.currentTurnIsWhite,
                drillAttempts = snap.drillAttempts,
                isMoving = false,
                isAiming = false,
                aimVector = null,
                aimPower = 0f,
                prediction = TrajectoryPrediction(),
                drillCleared = false,
                boardCleared = false,
                bannerMessage = null,
                canUndo = undoStack.isNotEmpty(),
            )
        }
        emitHaptic(HapticCue.LightTick)
    }

    fun setGuideDepth(depth: Int) {
        updateSettings { it.copy(guideDepth = depth.coerceIn(0, 3)) }
        emitHaptic(HapticCue.LightTick)
    }

    fun updateSettings(transform: (CarromSettings) -> CarromSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { state ->
            val updatedPred = if (state.isAiming && state.aimVector != null) {
                CarromPhysics.predictTrajectory(state.pieces, state.aimVector, next.guideDepth)
            } else {
                state.prediction
            }
            state.copy(settings = next, prediction = updatedPred)
        }
        viewModelScope.launch { prefsRepo.saveSettings(next) }
    }

    private fun startPhysicsLoop() {
        cancelPhysics()
        physicsJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (true) {
                delay(14L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.028f)
                lastNs = nowNs

                val state = _uiState.value
                val result = CarromPhysics.step(
                    currentPieces = state.pieces,
                    dtSeconds = dt,
                    frictionPerSecond = state.settings.surfaceSpeed.frictionPerSecond,
                )

                if (state.settings.soundEnabled) {
                    if (result.newlyPocketed.isNotEmpty()) {
                        soundEngine.playPocketDrop()
                    } else if (result.coinCollisions > 0) {
                        soundEngine.playCoinClick(result.maxImpactStrength)
                    } else if (result.wallBounces > 0) {
                        soundEngine.playWallBounce(result.maxImpactStrength)
                    }
                }

                if (result.newlyPocketed.isNotEmpty()) {
                    shotPocketedThisTurn.addAll(result.newlyPocketed)
                    if (result.newlyPocketed.contains(PieceType.STRIKER)) {
                        emitHaptic(HapticCue.Foul)
                    } else {
                        emitHaptic(HapticCue.Pocket)
                    }
                }

                val stillMoving = CarromPhysics.isAnyMoving(result.pieces)
                _uiState.update { it.copy(pieces = result.pieces, isMoving = stillMoving) }

                if (!stillMoving) {
                    finalizeTurn(result.pieces)
                    break
                }
            }
        }
    }

    private fun finalizeTurn(settledPieces: List<CarromPiece>) {
        val state = _uiState.value
        val strikerPocketed = shotPocketedThisTurn.contains(PieceType.STRIKER)
        val whites = shotPocketedThisTurn.count { it == PieceType.WHITE }
        val blacks = shotPocketedThisTurn.count { it == PieceType.BLACK }
        val queenHitIn = shotPocketedThisTurn.contains(PieceType.QUEEN)

        var newWhite = state.whitePocketed + whites
        var newBlack = state.blackPocketed + blacks
        var newQueen = state.queenState
        var newStreak = state.streak
        var newTurnWhite = state.currentTurnIsWhite
        var workingPieces = settledPieces

        var message: String? = null
        var isErr = false
        var isSuccess = false

        if (strikerPocketed) {
            newStreak = 0
            message = "Foul: Striker pocketed"
            isErr = true
            if (state.gameMode == GameMode.MATCH) {
                newTurnWhite = !state.currentTurnIsWhite
            }
            if (queenHitIn && newQueen == QueenState.ON_BOARD) {
                workingPieces = respotQueen(workingPieces)
                newQueen = QueenState.ON_BOARD
                message = "Foul: Queen returned to center"
            }
        } else {
            val anyCoinPocketed = whites > 0 || blacks > 0 || queenHitIn
            if (anyCoinPocketed) {
                newStreak++
            } else {
                newStreak = 0
                if (state.gameMode == GameMode.MATCH) {
                    newTurnWhite = !state.currentTurnIsWhite
                }
            }

            if (queenHitIn && newQueen == QueenState.ON_BOARD) {
                if (whites > 0 || blacks > 0) {
                    newQueen = if (state.currentTurnIsWhite) QueenState.COVERED_WHITE else QueenState.COVERED_BLACK
                    message = "Queen covered! +3 bonus"
                    isSuccess = true
                } else {
                    newQueen = QueenState.PENDING_COVER
                    message = "Queen pocketed — pot a cover coin!"
                    isSuccess = true
                }
            } else if (newQueen == QueenState.PENDING_COVER) {
                val covered = if (state.gameMode == GameMode.MATCH) {
                    if (state.currentTurnIsWhite) whites > 0 else blacks > 0
                } else {
                    whites > 0 || blacks > 0
                }
                if (covered) {
                    newQueen = if (state.currentTurnIsWhite) QueenState.COVERED_WHITE else QueenState.COVERED_BLACK
                    message = "Queen covered! +3 bonus"
                    isSuccess = true
                } else {
                    workingPieces = respotQueen(workingPieces)
                    newQueen = QueenState.ON_BOARD
                    message = "Queen returned to center"
                    isErr = true
                }
            }
        }

        // Check drill completion or board clear
        var drillClearedNow = false
        var boardClearedNow = false
        val drill = state.activeDrill

        if (state.gameMode == GameMode.DRILL && drill != null) {
            val highlightedLeft = workingPieces.any { !it.pocketed && it.isHighlightedTarget }
            val nonStrikerLeft = workingPieces.any { !it.pocketed && it.type != PieceType.STRIKER }
            if (!highlightedLeft || !nonStrikerLeft) {
                drillClearedNow = true
                message = "Drill cleared in ${state.drillAttempts} shot${if (state.drillAttempts == 1) "" else "s"}!"
                isSuccess = true
                isErr = false
                viewModelScope.launch {
                    prefsRepo.markDrillCleared(drill.id, state.drillAttempts.coerceAtLeast(1))
                }
            }
        } else {
            val remainingCoins = workingPieces.count { !it.pocketed && it.type != PieceType.STRIKER }
            if (remainingCoins == 0) {
                boardClearedNow = true
                message = "Rack cleared in ${state.totalShots} shots!"
                isSuccess = true
                isErr = false
            }
        }

        val resolvedX = CarromPhysics.resolveStrikerOverlap(workingPieces, state.strikerBaselineX)
        workingPieces = CarromDrills.withStrikerX(workingPieces, resolvedX)

        _uiState.update {
            it.copy(
                pieces = workingPieces,
                strikerBaselineX = resolvedX,
                isMoving = false,
                whitePocketed = newWhite,
                blackPocketed = newBlack,
                queenState = newQueen,
                currentTurnIsWhite = newTurnWhite,
                streak = newStreak,
                drillCleared = drillClearedNow || it.drillCleared,
                boardCleared = boardClearedNow,
                bannerMessage = message,
                bannerIsError = isErr,
                bannerIsSuccess = isSuccess,
            )
        }

        if (message != null && !drillClearedNow && !boardClearedNow) {
            scheduleBannerDismiss()
        }
    }

    private fun respotQueen(pieces: List<CarromPiece>): List<CarromPiece> {
        return pieces.map { p ->
            if (p.type == PieceType.QUEEN) {
                p.copy(
                    pos = Offset(BoardGeometry.CENTER_X, BoardGeometry.CENTER_Y),
                    vel = Offset.Zero,
                    pocketed = false,
                    pocketTarget = null,
                    sinkProgress = 0f,
                )
            } else {
                p
            }
        }
    }

    private fun scheduleBannerDismiss() {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(bannerMessage = null) }
        }
    }

    private fun emitHaptic(cue: HapticCue) {
        if (_uiState.value.settings.hapticsEnabled) {
            _haptics.tryEmit(cue)
        }
    }

    private fun cancelPhysics() {
        physicsJob?.cancel()
        physicsJob = null
    }

    override fun onCleared() {
        cancelPhysics()
        bannerJob?.cancel()
        super.onCleared()
    }
}
