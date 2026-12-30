package com.example.carrom

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object CarromDrills {
    fun buildStandardRack(): List<CarromPiece> {
        val list = mutableListOf<CarromPiece>()
        var id = 1
        // Queen at exact center
        list.add(
            CarromPiece(
                id = id++,
                type = PieceType.QUEEN,
                pos = Offset(BoardGeometry.CENTER_X, BoardGeometry.CENTER_Y),
            )
        )
        val r = BoardGeometry.COIN_RADIUS * 2.02f
        // Inner ring of 6 alternating coins
        for (i in 0 until 6) {
            val angle = (i * 60.0 - 90.0) * PI / 180.0
            val type = if (i % 2 == 0) PieceType.WHITE else PieceType.BLACK
            list.add(
                CarromPiece(
                    id = id++,
                    type = type,
                    pos = Offset(
                        BoardGeometry.CENTER_X + (cos(angle) * r).toFloat(),
                        BoardGeometry.CENTER_Y + (sin(angle) * r).toFloat(),
                    ),
                )
            )
        }
        // Outer ring of 12 coins
        val outerR = BoardGeometry.COIN_RADIUS * 3.92f
        for (i in 0 until 12) {
            val angle = (i * 30.0 - 90.0) * PI / 180.0
            val type = if (i % 2 == 0) PieceType.WHITE else PieceType.BLACK
            val adjustedR = if (i % 2 == 0) outerR * 0.96f else outerR * 0.89f
            list.add(
                CarromPiece(
                    id = id++,
                    type = type,
                    pos = Offset(
                        BoardGeometry.CENTER_X + (cos(angle) * adjustedR).toFloat(),
                        BoardGeometry.CENTER_Y + (sin(angle) * adjustedR).toFloat(),
                    ),
                )
            )
        }
        // Striker on baseline
        list.add(
            CarromPiece(
                id = 99,
                type = PieceType.STRIKER,
                pos = Offset(0.5f, BoardGeometry.BASELINE_Y),
            )
        )
        return list
    }

    val presets: List<DrillPreset> = listOf(
        DrillPreset(
            id = "straight_opener",
            title = "Straight Pocket Opener",
            subtitle = "Line up the center cut into the top-right pocket with ghost-ball precision.",
            category = DrillCategory.CUT,
            difficulty = DrillDifficulty.EASY,
            parShots = 1,
            strikerX = 0.28f,
            recommendedBounce = 1,
            tip = "Align the ghost-ball ring straight behind the coin along the diagonal pocket arrow.",
            pieces = listOf(
                CarromPiece(1, PieceType.WHITE, Offset(0.68f, 0.34f), isHighlightedTarget = true),
                CarromPiece(99, PieceType.STRIKER, Offset(0.28f, BoardGeometry.BASELINE_Y)),
            ),
        ),
        DrillPreset(
            id = "single_bank",
            title = "Single-Rail Bank",
            subtitle = "Rebound off the right cushion to drop the White coin into the top-left corner.",
            category = DrillCategory.BANK,
            difficulty = DrillDifficulty.EASY,
            parShots = 1,
            strikerX = 0.56f,
            recommendedBounce = 2,
            tip = "Aim at the mirror point on the right rail—equal angle in equals equal angle out.",
            pieces = listOf(
                CarromPiece(1, PieceType.WHITE, Offset(0.54f, 0.30f), isHighlightedTarget = true),
                CarromPiece(2, PieceType.BLACK, Offset(0.60f, 0.50f)),
                CarromPiece(3, PieceType.BLACK, Offset(0.46f, 0.48f)),
                CarromPiece(99, PieceType.STRIKER, Offset(0.56f, BoardGeometry.BASELINE_Y)),
            ),
        ),
        DrillPreset(
            id = "thin_cut_corner",
            title = "Thin Cut Slice",
            subtitle = "Slice a coin parked near the left cushion at a sharp 35° angle.",
            category = DrillCategory.CUT,
            difficulty = DrillDifficulty.MEDIUM,
            parShots = 1,
            strikerX = 0.62f,
            recommendedBounce = 1,
            tip = "Use medium-high power (65%) so the cut coin glides cleanly into the pocket jaw.",
            pieces = listOf(
                CarromPiece(1, PieceType.WHITE, Offset(0.18f, 0.29f), isHighlightedTarget = true),
                CarromPiece(2, PieceType.BLACK, Offset(0.32f, 0.45f)),
                CarromPiece(99, PieceType.STRIKER, Offset(0.62f, BoardGeometry.BASELINE_Y)),
            ),
        ),
        DrillPreset(
            id = "queen_cover",
            title = "Queen & Cover Drill",
            subtitle = "Drop the crimson Queen first, then cover it with a White coin.",
            category = DrillCategory.QUEEN,
            difficulty = DrillDifficulty.MEDIUM,
            parShots = 2,
            strikerX = 0.50f,
            recommendedBounce = 2,
            tip = "Watch the cyan deflection line after hitting the Queen to keep an easy cover angle.",
            pieces = listOf(
                CarromPiece(1, PieceType.QUEEN, Offset(0.50f, 0.38f), isHighlightedTarget = true),
                CarromPiece(2, PieceType.WHITE, Offset(0.24f, 0.28f), isHighlightedTarget = true),
                CarromPiece(3, PieceType.WHITE, Offset(0.76f, 0.30f)),
                CarromPiece(99, PieceType.STRIKER, Offset(0.50f, BoardGeometry.BASELINE_Y)),
            ),
        ),
        DrillPreset(
            id = "double_z_bank",
            title = "Double-Rail Z-Shot",
            subtitle = "Thread past two blocker coins using a crisp two-cushion rebound.",
            category = DrillCategory.BANK,
            difficulty = DrillDifficulty.HARD,
            parShots = 2,
            strikerX = 0.24f,
            recommendedBounce = 3,
            tip = "Switch the laser guide to 3× bounce and graze the right rail first around Y = 0.52.",
            pieces = listOf(
                CarromPiece(1, PieceType.WHITE, Offset(0.32f, 0.22f), isHighlightedTarget = true),
                CarromPiece(2, PieceType.BLACK, Offset(0.38f, 0.52f)),
                CarromPiece(3, PieceType.BLACK, Offset(0.50f, 0.46f)),
                CarromPiece(4, PieceType.BLACK, Offset(0.62f, 0.42f)),
                CarromPiece(99, PieceType.STRIKER, Offset(0.24f, BoardGeometry.BASELINE_Y)),
            ),
        ),
        DrillPreset(
            id = "combo_cannon",
            title = "Combo Cannon",
            subtitle = "Fire one White coin into a second coin resting beside the top pocket.",
            category = DrillCategory.PRO,
            difficulty = DrillDifficulty.HARD,
            parShots = 1,
            strikerX = 0.44f,
            recommendedBounce = 2,
            tip = "Hit the middle coin straight along the line connecting the two White discs.",
            pieces = listOf(
                CarromPiece(1, PieceType.WHITE, Offset(0.78f, 0.22f), isHighlightedTarget = true),
                CarromPiece(2, PieceType.WHITE, Offset(0.60f, 0.42f), isHighlightedTarget = true),
                CarromPiece(3, PieceType.BLACK, Offset(0.70f, 0.50f)),
                CarromPiece(99, PieceType.STRIKER, Offset(0.44f, BoardGeometry.BASELINE_Y)),
            ),
        ),
        DrillPreset(
            id = "back_pocket_rebound",
            title = "Back-Pocket Rebound",
            subtitle = "Rebound off the far top frame to pocket a coin behind your own baseline.",
            category = DrillCategory.BANK,
            difficulty = DrillDifficulty.PRO,
            parShots = 1,
            strikerX = 0.72f,
            recommendedBounce = 2,
            tip = "Classic tournament trick: bounce high off the top wall near the left third to return into bottom-left.",
            pieces = listOf(
                CarromPiece(1, PieceType.WHITE, Offset(0.18f, 0.74f), isHighlightedTarget = true),
                CarromPiece(2, PieceType.BLACK, Offset(0.36f, 0.64f)),
                CarromPiece(99, PieceType.STRIKER, Offset(0.72f, BoardGeometry.BASELINE_Y)),
            ),
        ),
        DrillPreset(
            id = "cluster_breaker",
            title = "Tournament Break",
            subtitle = "Practice reading the opening break rack and scattering the Queen safely.",
            category = DrillCategory.PRO,
            difficulty = DrillDifficulty.PRO,
            parShots = 4,
            strikerX = 0.50f,
            recommendedBounce = 2,
            tip = "Strike slightly off-center (left edge of the front coin) at 90% power for maximum spread.",
            pieces = buildStandardRack(),
        ),
    )

    fun withStrikerX(pieces: List<CarromPiece>, x: Float): List<CarromPiece> {
        val clampedX = x.coerceIn(BoardGeometry.BASELINE_MIN_X, BoardGeometry.BASELINE_MAX_X)
        return pieces.map { piece ->
            if (piece.type == PieceType.STRIKER) {
                piece.copy(
                    pos = Offset(clampedX, BoardGeometry.BASELINE_Y),
                    vel = Offset.Zero,
                    pocketed = false,
                    pocketTarget = null,
                    sinkProgress = 0f,
                )
            } else {
                piece
            }
        }
    }
}
