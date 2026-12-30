package com.example.carrom

import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot

object BoardGeometry {
    const val COIN_RADIUS = 0.0255f
    const val STRIKER_RADIUS = 0.0315f
    const val COIN_MASS = 1.0f
    const val STRIKER_MASS = 2.0f

    const val POCKET_INSET = 0.046f
    const val POCKET_RADIUS = 0.056f
    const val BASELINE_Y = 0.82f
    const val BASELINE_MIN_X = 0.17f
    const val BASELINE_MAX_X = 0.83f
    const val CENTER_X = 0.5f
    const val CENTER_Y = 0.5f

    const val RESTITUTION_WALL = 0.84f
    const val RESTITUTION_COIN = 0.94f
    const val MAX_STRIKER_SPEED = 2.55f
    const val MIN_LAUNCH_POWER = 0.08f
    const val STOP_SPEED_THRESHOLD = 0.012f

    val pockets: List<Offset> = listOf(
        Offset(POCKET_INSET, POCKET_INSET),
        Offset(1f - POCKET_INSET, POCKET_INSET),
        Offset(POCKET_INSET, 1f - POCKET_INSET),
        Offset(1f - POCKET_INSET, 1f - POCKET_INSET),
    )

    fun distance(a: Offset, b: Offset): Float = hypot(a.x - b.x, a.y - b.y)
}

enum class PieceType {
    WHITE,
    BLACK,
    QUEEN,
    STRIKER,
}

data class CarromPiece(
    val id: Int,
    val type: PieceType,
    val pos: Offset,
    val vel: Offset = Offset.Zero,
    val radius: Float = if (type == PieceType.STRIKER) BoardGeometry.STRIKER_RADIUS else BoardGeometry.COIN_RADIUS,
    val mass: Float = if (type == PieceType.STRIKER) BoardGeometry.STRIKER_MASS else BoardGeometry.COIN_MASS,
    val pocketed: Boolean = false,
    val pocketTarget: Offset? = null,
    val sinkProgress: Float = 0f,
    val isHighlightedTarget: Boolean = false,
)

enum class GameMode {
    PRACTICE,
    MATCH,
    DRILL,
}

enum class SurfaceSpeed(val label: String, val frictionPerSecond: Float) {
    SLOW("Slow", 1.85f),
    CLUB("Club", 1.32f),
    FAST("Fast", 0.96f),
}

enum class DragStyle(val label: String) {
    PULL_BACK("Pull Back"),
    POINT("Point"),
}

enum class DrillCategory(val label: String) {
    ALL("All"),
    BANK("Bank"),
    CUT("Cut"),
    QUEEN("Queen"),
    PRO("Pro"),
}

enum class DrillDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
    PRO("Pro"),
}

data class DrillPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: DrillCategory,
    val difficulty: DrillDifficulty,
    val parShots: Int,
    val strikerX: Float,
    val recommendedBounce: Int,
    val tip: String,
    val pieces: List<CarromPiece>,
)

data class TrajectoryPrediction(
    val strikerPath: List<Offset> = emptyList(),
    val ghostBall: Offset? = null,
    val targetCoinId: Int? = null,
    val targetCoinPath: List<Offset> = emptyList(),
    val strikerDeflectPath: List<Offset> = emptyList(),
    val lockedPocketIndex: Int? = null,
    val strikerScratchPocketIndex: Int? = null,
    val angleDegrees: Float = 0f,
    val bounceCount: Int = 0,
)

data class BoardSnapshot(
    val pieces: List<CarromPiece>,
    val whitePocketed: Int,
    val blackPocketed: Int,
    val queenState: QueenState,
    val totalShots: Int,
    val streak: Int,
    val currentTurnIsWhite: Boolean,
    val drillAttempts: Int,
)

enum class QueenState {
    ON_BOARD,
    PENDING_COVER,
    COVERED_WHITE,
    COVERED_BLACK,
}

data class PhysicsStepResult(
    val pieces: List<CarromPiece>,
    val newlyPocketed: List<PieceType>,
    val coinCollisions: Int,
    val wallBounces: Int,
    val maxImpactStrength: Float,
)

data class CarromSettings(
    val guideDepth: Int = 2, // 0 = Off, 1, 2, 3
    val showDeflection: Boolean = true,
    val showGhostBall: Boolean = true,
    val showPocketLock: Boolean = true,
    val surfaceSpeed: SurfaceSpeed = SurfaceSpeed.CLUB,
    val dragStyle: DragStyle = DragStyle.PULL_BACK,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
)

enum class AppTab {
    BOARD,
    SHOTS,
    TIPS,
}

data class CarromUiState(
    val activeTab: AppTab = AppTab.BOARD,
    val gameMode: GameMode = GameMode.PRACTICE,
    val activeDrill: DrillPreset? = null,
    val pieces: List<CarromPiece> = emptyList(),
    val strikerBaselineX: Float = 0.5f,
    val isMoving: Boolean = false,
    val isAiming: Boolean = false,
    val aimVector: Offset? = null, // Unit direction vector
    val aimPower: Float = 0f, // 0..1
    val prediction: TrajectoryPrediction = TrajectoryPrediction(),
    val whitePocketed: Int = 0,
    val blackPocketed: Int = 0,
    val queenState: QueenState = QueenState.ON_BOARD,
    val currentTurnIsWhite: Boolean = true,
    val totalShots: Int = 0,
    val streak: Int = 0,
    val drillAttempts: Int = 0,
    val drillCleared: Boolean = false,
    val boardCleared: Boolean = false,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false,
    val bannerIsSuccess: Boolean = false,
    val canUndo: Boolean = false,
    val settings: CarromSettings = CarromSettings(),
    val selectedCategory: DrillCategory = DrillCategory.ALL,
    val clearedDrillIds: Set<String> = emptySet(),
    val bestShotByDrill: Map<String, Int> = emptyMap(),
)
