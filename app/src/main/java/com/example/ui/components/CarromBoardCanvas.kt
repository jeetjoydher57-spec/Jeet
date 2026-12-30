package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.carrom.BoardGeometry
import com.example.carrom.CarromPiece
import com.example.carrom.CarromSettings
import com.example.carrom.DragStyle
import com.example.carrom.PieceType
import com.example.carrom.TrajectoryPrediction
import com.example.ui.theme.BirchLight
import com.example.ui.theme.BirchMid
import com.example.ui.theme.BirchWarmEdge
import com.example.ui.theme.BoardInk
import com.example.ui.theme.BoardRed
import com.example.ui.theme.CoinBlackMid
import com.example.ui.theme.CoinBlackRim
import com.example.ui.theme.CoinBlackTop
import com.example.ui.theme.CoinQueenMid
import com.example.ui.theme.CoinQueenRim
import com.example.ui.theme.CoinQueenTop
import com.example.ui.theme.CoinWhiteMid
import com.example.ui.theme.CoinWhiteRim
import com.example.ui.theme.CoinWhiteTop
import com.example.ui.theme.FoulCoral
import com.example.ui.theme.FrameBrass
import com.example.ui.theme.FrameDark
import com.example.ui.theme.FrameHighlight
import com.example.ui.theme.FrameMid
import com.example.ui.theme.LaserAmber
import com.example.ui.theme.LaserEmerald
import com.example.ui.theme.LaserSky
import com.example.ui.theme.PocketRim
import com.example.ui.theme.PocketWell
import com.example.ui.theme.StrikerGoldAccent
import com.example.ui.theme.StrikerIvoryMid
import com.example.ui.theme.StrikerIvoryTop
import com.example.ui.theme.StrikerRing
import com.example.ui.theme.WoodGrainLine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private const val FRAME_FRACTION = 0.082f

@Composable
fun CarromBoardCanvas(
    pieces: List<CarromPiece>,
    prediction: TrajectoryPrediction,
    settings: CarromSettings,
    isMoving: Boolean,
    isAiming: Boolean,
    aimVector: Offset?,
    aimPower: Float,
    contentDescriptionText: String,
    onAimUpdate: (direction: Offset?, power: Float) -> Unit,
    onShotRelease: () -> Unit,
    onAimCancel: () -> Unit,
    onStrikerSlide: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentPieces by rememberUpdatedState(pieces)
    val currentMoving by rememberUpdatedState(isMoving)
    val currentDragStyle by rememberUpdatedState(settings.dragStyle)
    val currentOnAimUpdate by rememberUpdatedState(onAimUpdate)
    val currentOnRelease by rememberUpdatedState(onShotRelease)
    val currentOnCancel by rememberUpdatedState(onAimCancel)
    val currentOnSlide by rememberUpdatedState(onStrikerSlide)

    val pulseTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("carrom_board_canvas")
            .semantics { contentDescription = contentDescriptionText }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (currentMoving) return@awaitEachGesture

                    val boardPx = size.width.toFloat()
                    val framePx = boardPx * FRAME_FRACTION
                    val innerPx = boardPx - framePx * 2f

                    fun toBoard(pt: Offset): Offset = Offset(
                        ((pt.x - framePx) / innerPx).coerceIn(-0.12f, 1.12f),
                        ((pt.y - framePx) / innerPx).coerceIn(-0.12f, 1.12f),
                    )

                    val downBoard = toBoard(down.position)
                    val striker = currentPieces.firstOrNull { it.type == PieceType.STRIKER && !it.pocketed }
                        ?: return@awaitEachGesture

                    // Allow quick direct drag of striker along baseline when touching far left/right on baseline
                    val distToStriker = hypot(downBoard.x - striker.pos.x, downBoard.y - striker.pos.y)
                    val nearBaseline = kotlin.math.abs(downBoard.y - BoardGeometry.BASELINE_Y) < 0.085f
                    val slidingMode = nearBaseline && distToStriker > 0.075f &&
                        downBoard.x in (BoardGeometry.BASELINE_MIN_X - 0.04f)..(BoardGeometry.BASELINE_MAX_X + 0.04f)

                    if (slidingMode) {
                        currentOnSlide(downBoard.x)
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                currentOnSlide(toBoard(change.position).x)
                                change.consume()
                            } else {
                                break
                            }
                        } while (true)
                        return@awaitEachGesture
                    }

                    // Otherwise aim mode (Pull-Back slingshot OR Direct Point)
                    var lastPower = 0f
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (lastPower >= BoardGeometry.MIN_LAUNCH_POWER) {
                                currentOnRelease()
                            } else {
                                currentOnCancel()
                            }
                            break
                        }

                        val curBoard = toBoard(change.position)
                        val rawVec = when (currentDragStyle) {
                            DragStyle.PULL_BACK -> {
                                // Pull relative to down or striker so aiming anywhere feels effortless
                                val anchor = if (distToStriker < 0.2f) striker.pos else downBoard
                                Offset(anchor.x - curBoard.x, anchor.y - curBoard.y)
                            }
                            DragStyle.POINT -> {
                                Offset(curBoard.x - striker.pos.x, curBoard.y - striker.pos.y)
                            }
                        }

                        val dragDist = hypot(rawVec.x, rawVec.y)
                        val maxPullDist = if (currentDragStyle == DragStyle.PULL_BACK) 0.28f else 0.62f
                        val power = ((dragDist - 0.025f) / maxPullDist).coerceIn(0f, 1f)
                        lastPower = power
                        if (dragDist > 0.025f) {
                            currentOnAimUpdate(rawVec, power)
                        } else {
                            currentOnAimUpdate(null, 0f)
                        }
                        change.consume()
                    } while (true)
                }
            },
    ) {
        val boardPx = size.width
        val framePx = boardPx * FRAME_FRACTION
        val innerPx = boardPx - framePx * 2f

        fun bPt(offset: Offset): Offset = Offset(
            framePx + offset.x * innerPx,
            framePx + offset.y * innerPx,
        )

        // 1. Mitered dark walnut outer frame
        drawBoardFrame(boardPx, framePx)

        // 2. Birchwood playing field with procedural subtle grain
        drawBirchSurface(framePx, innerPx)

        // 3. Corner pockets & woven depth
        drawPockets(framePx, innerPx, prediction, settings.showPocketLock, pulse)

        // 4. Authentic tournament board markings (rose centerpiece, arrows, baselines)
        drawBoardMarkings(framePx, innerPx)

        // 5. Laser trajectory aim overlay (beneath coins so ghost ring sits cleanly)
        if (isAiming && aimVector != null && !isMoving) {
            drawTrajectoryGuide(
                framePx = framePx,
                innerPx = innerPx,
                prediction = prediction,
                settings = settings,
                striker = pieces.firstOrNull { it.type == PieceType.STRIKER && !it.pocketed },
                aimVector = aimVector,
                aimPower = aimPower,
                pulse = pulse,
            )
        }

        // 6. Pieces (coins first, striker on top)
        val sortedPieces = pieces.sortedBy { if (it.type == PieceType.STRIKER) 2 else if (it.pocketed) 0 else 1 }
        for (piece in sortedPieces) {
            if (piece.pocketed && piece.sinkProgress >= 1f) continue
            val isPredictedTarget = isAiming && prediction.targetCoinId == piece.id && settings.guideDepth > 0
            drawCarromPiece(
                piece = piece,
                center = bPt(piece.pos),
                radiusPx = piece.radius * innerPx,
                isPredictedTarget = isPredictedTarget,
                pulse = pulse,
            )
        }
    }
}

private fun DrawScope.drawBoardFrame(boardPx: Float, framePx: Float) {
    val outerCorner = CornerRadius(boardPx * 0.042f, boardPx * 0.042f)
    // Outer walnut body
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(FrameHighlight, FrameMid, FrameDark),
            start = Offset(0f, 0f),
            end = Offset(boardPx, boardPx),
        ),
        size = Size(boardPx, boardPx),
        cornerRadius = outerCorner,
    )

    // Subtle brass bevel trim outside inner recess
    val trimInset = framePx * 0.22f
    drawRoundRect(
        color = FrameBrass.copy(alpha = 0.28f),
        topLeft = Offset(trimInset, trimInset),
        size = Size(boardPx - trimInset * 2f, boardPx - trimInset * 2f),
        cornerRadius = CornerRadius(boardPx * 0.03f, boardPx * 0.03f),
        style = Stroke(width = boardPx * 0.004f),
    )

    // Corner brass inlays
    val bracketLen = framePx * 0.72f
    val bracketOff = framePx * 0.14f
    val strokeW = boardPx * 0.007f
    val brassColor = FrameBrass.copy(alpha = 0.55f)
    // Top-left
    drawLine(brassColor, Offset(bracketOff, bracketOff + bracketLen), Offset(bracketOff, bracketOff), strokeW, StrokeCap.Round)
    drawLine(brassColor, Offset(bracketOff, bracketOff), Offset(bracketOff + bracketLen, bracketOff), strokeW, StrokeCap.Round)
    // Top-right
    drawLine(brassColor, Offset(boardPx - bracketOff - bracketLen, bracketOff), Offset(boardPx - bracketOff, bracketOff), strokeW, StrokeCap.Round)
    drawLine(brassColor, Offset(boardPx - bracketOff, bracketOff), Offset(boardPx - bracketOff, bracketOff + bracketLen), strokeW, StrokeCap.Round)
    // Bottom-left
    drawLine(brassColor, Offset(bracketOff, boardPx - bracketOff - bracketLen), Offset(bracketOff, boardPx - bracketOff), strokeW, StrokeCap.Round)
    drawLine(brassColor, Offset(bracketOff, boardPx - bracketOff), Offset(bracketOff + bracketLen, boardPx - bracketOff), strokeW, StrokeCap.Round)
    // Bottom-right
    drawLine(brassColor, Offset(boardPx - bracketOff - bracketLen, boardPx - bracketOff), Offset(boardPx - bracketOff, boardPx - bracketOff), strokeW, StrokeCap.Round)
    drawLine(brassColor, Offset(boardPx - bracketOff, boardPx - bracketOff), Offset(boardPx - bracketOff, boardPx - bracketOff - bracketLen), strokeW, StrokeCap.Round)

    // Inner bevel shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.52f),
        topLeft = Offset(framePx - 2f, framePx - 2f),
        size = Size(boardPx - framePx * 2f + 4f, boardPx - framePx * 2f + 4f),
        cornerRadius = CornerRadius(boardPx * 0.018f, boardPx * 0.018f),
    )
}

private fun DrawScope.drawBirchSurface(framePx: Float, innerPx: Float) {
    val corner = CornerRadius(innerPx * 0.016f, innerPx * 0.016f)
    // Base creamy birch radial studio lighting
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(BirchLight, BirchMid, BirchWarmEdge),
            center = Offset(framePx + innerPx * 0.45f, framePx + innerPx * 0.36f),
            radius = innerPx * 0.85f,
        ),
        topLeft = Offset(framePx, framePx),
        size = Size(innerPx, innerPx),
        cornerRadius = corner,
    )

    // Subtle horizontal birch grain lines
    val grainCount = 26
    for (i in 1 until grainCount) {
        val y = framePx + innerPx * (i.toFloat() / grainCount)
        val alpha = if (i % 3 == 0) 0.11f else 0.055f
        val path = Path().apply {
            moveTo(framePx + 2f, y)
            cubicTo(
                framePx + innerPx * 0.32f,
                y + if (i % 2 == 0) 3.5f else -3.5f,
                framePx + innerPx * 0.68f,
                y + if (i % 2 == 0) -2.5f else 2.5f,
                framePx + innerPx - 2f,
                y,
            )
        }
        drawPath(path, WoodGrainLine.copy(alpha = alpha), style = Stroke(width = 1.4f))
    }

    // Inner cushion border line
    drawRoundRect(
        color = Color(0x40261409),
        topLeft = Offset(framePx, framePx),
        size = Size(innerPx, innerPx),
        cornerRadius = corner,
        style = Stroke(width = innerPx * 0.006f),
    )
}

private fun DrawScope.drawPockets(
    framePx: Float,
    innerPx: Float,
    prediction: TrajectoryPrediction,
    showPocketLock: Boolean,
    pulse: Float,
) {
    val pocketR = BoardGeometry.POCKET_RADIUS * innerPx
    BoardGeometry.pockets.forEachIndexed { idx, pocket ->
        val center = Offset(framePx + pocket.x * innerPx, framePx + pocket.y * innerPx)

        // Highlight glow if target coin is locked onto this pocket!
        if (showPocketLock && prediction.lockedPocketIndex == idx) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LaserEmerald.copy(alpha = 0.62f * pulse),
                        LaserEmerald.copy(alpha = 0.18f * pulse),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = pocketR * 1.95f,
                ),
                radius = pocketR * 1.95f,
                center = center,
            )
            drawCircle(
                color = LaserEmerald.copy(alpha = 0.9f),
                radius = pocketR * 1.24f,
                center = center,
                style = Stroke(width = innerPx * 0.009f),
            )
        } else if (showPocketLock && prediction.strikerScratchPocketIndex == idx) {
            drawCircle(
                color = FoulCoral.copy(alpha = 0.78f * pulse),
                radius = pocketR * 1.25f,
                center = center,
                style = Stroke(width = innerPx * 0.009f),
            )
        }

        // Leather rim ring
        drawCircle(
            color = PocketRim,
            radius = pocketR * 1.07f,
            center = center,
        )
        // Deep pocket well
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black, PocketWell, Color(0xFF1D120B)),
                center = center,
                radius = pocketR,
            ),
            radius = pocketR,
            center = center,
        )
        // Subtle woven mesh arcs inside pocket
        val netColor = Color.White.copy(alpha = 0.06f)
        drawCircle(netColor, pocketR * 0.68f, center, style = Stroke(width = 1.2f))
        drawLine(netColor, Offset(center.x - pocketR * 0.75f, center.y), Offset(center.x + pocketR * 0.75f, center.y), 1f)
        drawLine(netColor, Offset(center.x, center.y - pocketR * 0.75f), Offset(center.x, center.y + pocketR * 0.75f), 1f)
    }
}

private fun DrawScope.drawBoardMarkings(framePx: Float, innerPx: Float) {
    fun bPt(x: Float, y: Float) = Offset(framePx + x * innerPx, framePx + y * innerPx)
    val ink = BoardInk.copy(alpha = 0.78f)
    val red = BoardRed.copy(alpha = 0.92f)
    val center = bPt(0.5f, 0.5f)
    val fineW = innerPx * 0.0038f
    val medW = innerPx * 0.0056f

    // Center outer double ring
    val outerR = innerPx * 0.118f
    drawCircle(ink, outerR, center, style = Stroke(width = medW))
    drawCircle(ink, outerR * 0.9f, center, style = Stroke(width = fineW * 0.7f))

    // 8-point compass rose star inside center circle
    for (i in 0 until 8) {
        val deg = i * 45f
        val isCardinal = i % 2 == 0
        rotate(degrees = deg, pivot = center) {
            val tipLen = if (isCardinal) outerR * 0.88f else outerR * 0.68f
            val baseW = if (isCardinal) outerR * 0.18f else outerR * 0.13f
            val leftHalf = Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x - baseW, center.y - outerR * 0.22f)
                lineTo(center.x, center.y - tipLen)
                close()
            }
            val rightHalf = Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x + baseW, center.y - outerR * 0.22f)
                lineTo(center.x, center.y - tipLen)
                close()
            }
            drawPath(leftHalf, if (isCardinal) ink else red)
            drawPath(rightHalf, Color.Transparent)
            drawPath(rightHalf, ink, style = Stroke(width = fineW * 0.6f))
        }
    }

    // Center Queen red dot
    drawCircle(red, innerPx * 0.030f, center)
    drawCircle(ink, innerPx * 0.034f, center, style = Stroke(width = fineW))

    // Four baselines (bottom emphasized subtly since player shoots from bottom)
    drawBaseline(framePx, innerPx, 0f, isBottom = true)
    drawBaseline(framePx, innerPx, 180f, isBottom = false)
    drawBaseline(framePx, innerPx, 90f, isBottom = false)
    drawBaseline(framePx, innerPx, 270f, isBottom = false)

    // Diagonal corner arrows pointing to pockets
    val cornerAngles = listOf(0f, 90f, 180f, 270f)
    for (angle in cornerAngles) {
        rotate(degrees = angle, pivot = center) {
            val start = bPt(0.39f, 0.39f)
            val end = bPt(0.115f, 0.115f)
            drawLine(ink.copy(alpha = 0.7f), start, end, medW * 0.8f, StrokeCap.Round)

            // Arrowhead near pocket
            val headSize = innerPx * 0.024f
            val arrowHead = Path().apply {
                moveTo(end.x, end.y)
                lineTo(end.x + headSize * 0.9f, end.y + headSize * 0.22f)
                lineTo(end.x + headSize * 0.22f, end.y + headSize * 0.9f)
                close()
            }
            drawPath(arrowHead, ink.copy(alpha = 0.75f))

            // Subtle decorative arc around arrow base
            val arcCenter = bPt(0.26f, 0.26f)
            val arcR = innerPx * 0.048f
            drawArc(
                color = ink.copy(alpha = 0.45f),
                startAngle = 155f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(arcCenter.x - arcR, arcCenter.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = fineW * 0.75f, cap = StrokeCap.Round),
            )
        }
    }
}

private fun DrawScope.drawBaseline(framePx: Float, innerPx: Float, rotationDeg: Float, isBottom: Boolean) {
    val center = Offset(framePx + innerPx * 0.5f, framePx + innerPx * 0.5f)
    val ink = if (isBottom) BoardInk.copy(alpha = 0.92f) else BoardInk.copy(alpha = 0.58f)
    val red = if (isBottom) BoardRed else BoardRed.copy(alpha = 0.65f)
    val lineW = if (isBottom) innerPx * 0.0056f else innerPx * 0.0038f
    val circleR = innerPx * 0.024f
    val halfSpan = innerPx * (BoardGeometry.BASELINE_MAX_X - 0.5f)
    val yCenter = framePx + innerPx * BoardGeometry.BASELINE_Y
    val yOffset = circleR * 0.86f

    rotate(degrees = rotationDeg, pivot = center) {
        val leftX = center.x - halfSpan
        val rightX = center.x + halfSpan

        // Optional subtle highlight glow on active bottom baseline
        if (isBottom) {
            drawLine(
                color = FrameBrass.copy(alpha = 0.16f),
                start = Offset(leftX, yCenter),
                end = Offset(rightX, yCenter),
                strokeWidth = circleR * 2.1f,
                cap = StrokeCap.Round,
            )
        }

        // Parallel baseline tracks
        drawLine(ink, Offset(leftX, yCenter - yOffset), Offset(rightX, yCenter - yOffset), lineW)
        drawLine(ink, Offset(leftX, yCenter + yOffset), Offset(rightX, yCenter + yOffset), lineW)

        // End anchor circles
        for (ax in listOf(leftX, rightX)) {
            drawCircle(red, circleR * 0.96f, Offset(ax, yCenter))
            drawCircle(ink, circleR, Offset(ax, yCenter), style = Stroke(width = lineW * 0.85f))
            drawCircle(Color(0x55FFFFFF), circleR * 0.35f, Offset(ax - circleR * 0.25f, yCenter - circleR * 0.25f))
        }
    }
}

private fun DrawScope.drawTrajectoryGuide(
    framePx: Float,
    innerPx: Float,
    prediction: TrajectoryPrediction,
    settings: CarromSettings,
    striker: CarromPiece?,
    aimVector: Offset,
    aimPower: Float,
    pulse: Float,
) {
    fun bPt(offset: Offset) = Offset(framePx + offset.x * innerPx, framePx + offset.y * innerPx)

    // Power pull ring around striker (always shown when aiming, even if laser guide is Off!)
    if (striker != null) {
        val sCenter = bPt(striker.pos)
        val sRad = striker.radius * innerPx
        val powerColor = when {
            aimPower > 0.78f -> FoulCoral
            aimPower > 0.42f -> LaserAmber
            else -> LaserEmerald
        }
        val pullLen = sRad * (1.25f + aimPower * 2.35f)
        val pullEnd = Offset(sCenter.x - aimVector.x * pullLen, sCenter.y - aimVector.y * pullLen)

        // Tension ring
        drawCircle(
            color = powerColor.copy(alpha = 0.22f),
            radius = sRad * (1.35f + aimPower * 0.5f),
            center = sCenter,
        )
        drawCircle(
            color = powerColor.copy(alpha = 0.88f),
            radius = sRad * (1.3f + aimPower * 0.42f),
            center = sCenter,
            style = Stroke(width = innerPx * 0.008f),
        )
        // Slingshot vector behind striker
        drawLine(
            color = powerColor.copy(alpha = 0.85f),
            start = sCenter,
            end = pullEnd,
            strokeWidth = innerPx * 0.011f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = powerColor, radius = innerPx * 0.015f, center = pullEnd)
    }

    if (settings.guideDepth <= 0) return

    val locked = prediction.lockedPocketIndex != null
    val scratch = prediction.strikerScratchPocketIndex != null
    val primaryBeamColor = when {
        scratch -> FoulCoral
        locked -> LaserEmerald
        else -> Color(0xFF0E2A36)
    }
    val beamGlowColor = when {
        scratch -> FoulCoral
        locked -> LaserEmerald
        else -> LaserAmber
    }

    val dashMain = PathEffect.dashPathEffect(floatArrayOf(innerPx * 0.026f, innerPx * 0.015f), 0f)
    val dashThin = PathEffect.dashPathEffect(floatArrayOf(innerPx * 0.018f, innerPx * 0.014f), 0f)

    // 1. Striker main multi-bounce path
    if (prediction.strikerPath.size >= 2) {
        val path = Path().apply {
            val first = bPt(prediction.strikerPath.first())
            moveTo(first.x, first.y)
            for (i in 1 until prediction.strikerPath.size) {
                val pt = bPt(prediction.strikerPath[i])
                lineTo(pt.x, pt.y)
            }
        }
        // Soft contrast casing so laser reads cleanly over cream birchwood!
        drawPath(
            path = path,
            color = Color(0xB8140D09),
            style = Stroke(width = innerPx * 0.016f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = path,
            color = beamGlowColor.copy(alpha = 0.95f),
            style = Stroke(
                width = innerPx * 0.0085f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = dashMain,
            ),
        )

        // Bounce node dots on rails
        if (prediction.strikerPath.size > 2) {
            for (i in 1 until prediction.strikerPath.size - (if (prediction.ghostBall != null) 1 else 0)) {
                val node = bPt(prediction.strikerPath[i])
                drawCircle(Color(0xFF140D09), innerPx * 0.014f, node)
                drawCircle(beamGlowColor, innerPx * 0.009f, node)
            }
        }
    }

    // 2. Target coin path after collision
    if (prediction.targetCoinPath.size >= 2) {
        val tPath = Path().apply {
            val first = bPt(prediction.targetCoinPath.first())
            moveTo(first.x, first.y)
            for (i in 1 until prediction.targetCoinPath.size) {
                val pt = bPt(prediction.targetCoinPath[i])
                lineTo(pt.x, pt.y)
            }
        }
        val tColor = if (locked) LaserEmerald else Color(0xFFFF7A29)
        drawPath(
            path = tPath,
            color = Color(0xBF140D09),
            style = Stroke(width = innerPx * 0.015f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = tPath,
            color = tColor.copy(alpha = 0.95f),
            style = Stroke(width = innerPx * 0.008f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // End arrowhead on target path
        val last = bPt(prediction.targetCoinPath.last())
        drawCircle(Color(0xFF140D09), innerPx * 0.016f, last)
        drawCircle(tColor.copy(alpha = pulse), innerPx * 0.011f, last)
    }

    // 3. Striker deflection vector
    if (settings.showDeflection && prediction.strikerDeflectPath.size >= 2) {
        val dPath = Path().apply {
            val start = bPt(prediction.strikerDeflectPath.first())
            val end = bPt(prediction.strikerDeflectPath.last())
            moveTo(start.x, start.y)
            lineTo(end.x, end.y)
        }
        drawPath(
            path = dPath,
            color = Color(0x99140D09),
            style = Stroke(width = innerPx * 0.011f, cap = StrokeCap.Round),
        )
        drawPath(
            path = dPath,
            color = LaserSky.copy(alpha = 0.9f),
            style = Stroke(width = innerPx * 0.006f, cap = StrokeCap.Round, pathEffect = dashThin),
        )
    }

    // 4. Ghost ball impact circle
    if (settings.showGhostBall && prediction.ghostBall != null) {
        val gCenter = bPt(prediction.ghostBall)
        val gRadius = BoardGeometry.STRIKER_RADIUS * innerPx
        drawCircle(
            color = Color(0x28140D09),
            radius = gRadius,
            center = gCenter,
        )
        drawCircle(
            color = primaryBeamColor.copy(alpha = 0.72f),
            radius = gRadius,
            center = gCenter,
            style = Stroke(width = innerPx * 0.007f),
        )
        drawCircle(
            color = beamGlowColor.copy(alpha = 0.95f),
            radius = gRadius * 0.92f,
            center = gCenter,
            style = Stroke(
                width = innerPx * 0.0045f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(innerPx * 0.014f, innerPx * 0.01f), 0f),
            ),
        )
        drawCircle(beamGlowColor, innerPx * 0.007f, gCenter)
    }
}

private fun DrawScope.drawCarromPiece(
    piece: CarromPiece,
    center: Offset,
    radiusPx: Float,
    isPredictedTarget: Boolean,
    pulse: Float,
) {
    val scale = if (piece.pocketed) (1f - piece.sinkProgress * 0.78f).coerceAtLeast(0.15f) else 1f
    val alpha = if (piece.pocketed) (1f - piece.sinkProgress * 0.92f).coerceIn(0f, 1f) else 1f
    val r = radiusPx * scale

    // Drill target pulsing golden halo
    if (piece.isHighlightedTarget && !piece.pocketed) {
        drawCircle(
            color = LaserAmber.copy(alpha = 0.35f + 0.45f * pulse),
            radius = r * (1.28f + 0.14f * pulse),
            center = center,
            style = Stroke(width = r * 0.16f),
        )
    } else if (isPredictedTarget && !piece.pocketed) {
        drawCircle(
            color = LaserEmerald.copy(alpha = 0.5f + 0.3f * pulse),
            radius = r * 1.24f,
            center = center,
            style = Stroke(width = r * 0.15f),
        )
    }

    // Soft grounded drop shadow
    if (!piece.pocketed) {
        drawCircle(
            color = Color.Black.copy(alpha = 0.32f),
            radius = r * 1.04f,
            center = Offset(center.x + r * 0.11f, center.y + r * 0.16f),
        )
    }

    val (topCol, midCol, rimCol) = when (piece.type) {
        PieceType.WHITE -> Triple(CoinWhiteTop, CoinWhiteMid, CoinWhiteRim)
        PieceType.BLACK -> Triple(CoinBlackTop, CoinBlackMid, CoinBlackRim)
        PieceType.QUEEN -> Triple(CoinQueenTop, CoinQueenMid, CoinQueenRim)
        PieceType.STRIKER -> Triple(StrikerIvoryTop, StrikerIvoryMid, CoinWhiteRim)
    }

    // Outer bevel rim
    drawCircle(color = rimCol.copy(alpha = alpha), radius = r, center = center)
    // Main glossy disc body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(topCol.copy(alpha = alpha), midCol.copy(alpha = alpha)),
            center = Offset(center.x - r * 0.25f, center.y - r * 0.28f),
            radius = r * 1.25f,
        ),
        radius = r * 0.90f,
        center = center,
    )

    // Engraved concentric rings for authentic tactile look
    when (piece.type) {
        PieceType.WHITE -> {
            drawCircle(CoinWhiteRim.copy(alpha = alpha * 0.85f), r * 0.66f, center, style = Stroke(width = r * 0.08f))
            drawCircle(CoinWhiteRim.copy(alpha = alpha * 0.7f), r * 0.36f, center, style = Stroke(width = r * 0.07f))
        }
        PieceType.BLACK -> {
            drawCircle(Color.White.copy(alpha = alpha * 0.16f), r * 0.66f, center, style = Stroke(width = r * 0.07f))
            drawCircle(Color.White.copy(alpha = alpha * 0.12f), r * 0.34f, center, style = Stroke(width = r * 0.06f))
        }
        PieceType.QUEEN -> {
            drawCircle(FrameBrass.copy(alpha = alpha * 0.88f), r * 0.68f, center, style = Stroke(width = r * 0.08f))
            drawCircle(Color(0xFFFFD88A).copy(alpha = alpha * 0.68f), r * 0.34f, center, style = Stroke(width = r * 0.07f))
        }
        PieceType.STRIKER -> {
            drawCircle(StrikerRing.copy(alpha = alpha * 0.9f), r * 0.72f, center, style = Stroke(width = r * 0.10f))
            drawCircle(StrikerGoldAccent.copy(alpha = alpha * 0.9f), r * 0.48f, center, style = Stroke(width = r * 0.07f))
            drawCircle(StrikerRing.copy(alpha = alpha * 0.75f), r * 0.22f, center)
        }
    }

    // Specular highlight crescent
    drawCircle(
        color = Color.White.copy(alpha = if (piece.type == PieceType.BLACK) 0.18f * alpha else 0.36f * alpha),
        radius = r * 0.24f,
        center = Offset(center.x - r * 0.32f, center.y - r * 0.34f),
    )
}
