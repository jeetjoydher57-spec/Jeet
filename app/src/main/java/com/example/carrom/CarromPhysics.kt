package com.example.carrom

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object CarromPhysics {

    /**
     * Advances simulation by [dtSeconds] using fixed sub-steps to eliminate tunneling.
     */
    fun step(
        currentPieces: List<CarromPiece>,
        dtSeconds: Float,
        frictionPerSecond: Float,
    ): PhysicsStepResult {
        val safeDt = dtSeconds.coerceIn(0f, 0.033f)
        if (safeDt <= 0f) {
            return PhysicsStepResult(currentPieces, emptyList(), 0, 0, 0f)
        }

        val working = currentPieces.toMutableList()
        val newlyPocketed = mutableListOf<PieceType>()
        var coinCollisions = 0
        var wallBounces = 0
        var maxImpact = 0f

        val subSteps = 6
        val subDt = safeDt / subSteps
        val dragFactor = max(0f, 1f - frictionPerSecond * subDt)

        for (stepIdx in 0 until subSteps) {
            // 1. Integrate active positions & apply table friction
            for (i in working.indices) {
                val p = working[i]
                if (p.pocketed) {
                    if (stepIdx == 0 && p.sinkProgress < 1f) {
                        val nextProgress = (p.sinkProgress + safeDt * 4.6f).coerceAtMost(1f)
                        val target = p.pocketTarget ?: p.pos
                        val lerped = Offset(
                            p.pos.x + (target.x - p.pos.x) * (safeDt * 10f).coerceAtMost(1f),
                            p.pos.y + (target.y - p.pos.y) * (safeDt * 10f).coerceAtMost(1f),
                        )
                        working[i] = p.copy(pos = lerped, sinkProgress = nextProgress)
                    }
                    continue
                }

                var nx = p.pos.x + p.vel.x * subDt
                var ny = p.pos.y + p.vel.y * subDt
                var vx = p.vel.x * dragFactor
                var vy = p.vel.y * dragFactor

                if (hypot(vx, vy) < BoardGeometry.STOP_SPEED_THRESHOLD) {
                    vx = 0f
                    vy = 0f
                }

                // 2. Wall reflections
                val minX = p.radius
                val maxX = 1f - p.radius
                val minY = p.radius
                val maxY = 1f - p.radius

                if (nx < minX) {
                    nx = minX
                    if (vx < 0f) {
                        maxImpact = max(maxImpact, abs(vx))
                        vx = -vx * BoardGeometry.RESTITUTION_WALL
                        wallBounces++
                    }
                } else if (nx > maxX) {
                    nx = maxX
                    if (vx > 0f) {
                        maxImpact = max(maxImpact, abs(vx))
                        vx = -vx * BoardGeometry.RESTITUTION_WALL
                        wallBounces++
                    }
                }

                if (ny < minY) {
                    ny = minY
                    if (vy < 0f) {
                        maxImpact = max(maxImpact, abs(vy))
                        vy = -vy * BoardGeometry.RESTITUTION_WALL
                        wallBounces++
                    }
                } else if (ny > maxY) {
                    ny = maxY
                    if (vy > 0f) {
                        maxImpact = max(maxImpact, abs(vy))
                        vy = -vy * BoardGeometry.RESTITUTION_WALL
                        wallBounces++
                    }
                }

                // 3. Check corner pockets
                var capturedPocket: Offset? = null
                for (pocket in BoardGeometry.pockets) {
                    val d = hypot(nx - pocket.x, ny - pocket.y)
                    val captureDist = BoardGeometry.POCKET_RADIUS * 0.94f
                    if (d < captureDist) {
                        capturedPocket = pocket
                        break
                    }
                }

                working[i] = if (capturedPocket != null) {
                    newlyPocketed.add(p.type)
                    maxImpact = max(maxImpact, 0.85f)
                    p.copy(
                        pos = Offset(nx, ny),
                        vel = Offset.Zero,
                        pocketed = true,
                        pocketTarget = capturedPocket,
                        sinkProgress = 0.08f,
                    )
                } else {
                    p.copy(pos = Offset(nx, ny), vel = Offset(vx, vy))
                }
            }

            // 4. Pairwise elastic circle collisions
            for (i in 0 until working.size) {
                val a = working[i]
                if (a.pocketed) continue
                for (j in i + 1 until working.size) {
                    val b = working[j]
                    if (b.pocketed) continue

                    val dx = b.pos.x - a.pos.x
                    val dy = b.pos.y - a.pos.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius

                    if (dist < minDist && dist > 1e-6f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = minDist - dist

                        val invMassA = 1f / a.mass
                        val invMassB = 1f / b.mass
                        val totalInvMass = invMassA + invMassB

                        // Positional correction to prevent sticking
                        val aNewPos = Offset(
                            a.pos.x - nx * overlap * (invMassA / totalInvMass),
                            a.pos.y - ny * overlap * (invMassA / totalInvMass),
                        )
                        val bNewPos = Offset(
                            b.pos.x + nx * overlap * (invMassB / totalInvMass),
                            b.pos.y + ny * overlap * (invMassB / totalInvMass),
                        )

                        val rvx = b.vel.x - a.vel.x
                        val rvy = b.vel.y - a.vel.y
                        val velAlongNormal = rvx * nx + rvy * ny

                        if (velAlongNormal < 0f) {
                            val jImpulse =
                                -(1f + BoardGeometry.RESTITUTION_COIN) * velAlongNormal / totalInvMass
                            val impulseX = jImpulse * nx
                            val impulseY = jImpulse * ny

                            val aNewVel = Offset(
                                a.vel.x - impulseX * invMassA,
                                a.vel.y - impulseY * invMassA,
                            )
                            val bNewVel = Offset(
                                b.vel.x + impulseX * invMassB,
                                b.vel.y + impulseY * invMassB,
                            )

                            working[i] = a.copy(pos = aNewPos, vel = aNewVel)
                            working[j] = b.copy(pos = bNewPos, vel = bNewVel)
                            coinCollisions++
                            maxImpact = max(maxImpact, abs(velAlongNormal))
                        } else {
                            working[i] = a.copy(pos = aNewPos)
                            working[j] = b.copy(pos = bNewPos)
                        }
                    }
                }
            }
        }

        return PhysicsStepResult(
            pieces = working,
            newlyPocketed = newlyPocketed,
            coinCollisions = coinCollisions,
            wallBounces = wallBounces,
            maxImpactStrength = (maxImpact / BoardGeometry.MAX_STRIKER_SPEED).coerceIn(0f, 1f),
        )
    }

    fun isAnyMoving(pieces: List<CarromPiece>): Boolean {
        return pieces.any { p ->
            (!p.pocketed && hypot(p.vel.x, p.vel.y) > BoardGeometry.STOP_SPEED_THRESHOLD) ||
                (p.pocketed && p.sinkProgress < 1f)
        }
    }

    fun resolveStrikerOverlap(pieces: List<CarromPiece>, desiredX: Float): Float {
        val clamped = desiredX.coerceIn(BoardGeometry.BASELINE_MIN_X, BoardGeometry.BASELINE_MAX_X)
        val striker = pieces.firstOrNull { it.type == PieceType.STRIKER } ?: return clamped
        val activeCoins = pieces.filter { !it.pocketed && it.type != PieceType.STRIKER }

        if (activeCoins.none { hypot(clamped - it.pos.x, BoardGeometry.BASELINE_Y - it.pos.y) < striker.radius + it.radius + 0.002f }) {
            return clamped
        }

        // Find nearest clear spot along baseline
        var bestX = clamped
        var bestDiff = Float.MAX_VALUE
        var probe = BoardGeometry.BASELINE_MIN_X
        while (probe <= BoardGeometry.BASELINE_MAX_X) {
            val clear = activeCoins.none {
                hypot(probe - it.pos.x, BoardGeometry.BASELINE_Y - it.pos.y) < striker.radius + it.radius + 0.003f
            }
            if (clear) {
                val diff = abs(probe - clamped)
                if (diff < bestDiff) {
                    bestDiff = diff
                    bestX = probe
                }
            }
            probe += 0.01f
        }
        return bestX
    }

    /**
     * Exact geometric multi-bounce ray predictor for the aim laser guide.
     */
    fun predictTrajectory(
        pieces: List<CarromPiece>,
        aimDir: Offset,
        maxBounces: Int,
    ): TrajectoryPrediction {
        if (maxBounces <= 0) return TrajectoryPrediction()
        val len = hypot(aimDir.x, aimDir.y)
        if (len < 1e-4f) return TrajectoryPrediction()

        val striker = pieces.firstOrNull { it.type == PieceType.STRIKER && !it.pocketed }
            ?: return TrajectoryPrediction()
        val activeCoins = pieces.filter { !it.pocketed && it.type != PieceType.STRIKER }

        var origin = striker.pos
        var dir = Offset(aimDir.x / len, aimDir.y / len)
        val angleDeg = (((atan2(-dir.y.toDouble(), dir.x.toDouble()) * 180.0 / PI) + 360.0) % 360.0).toFloat()

        val strikerPath = mutableListOf(origin)
        var bouncesUsed = 0
        var ghostBall: Offset? = null
        var hitCoin: CarromPiece? = null
        var hitDirAtImpact = dir
        var strikerScratchPocket: Int? = null

        val maxSegments = maxBounces.coerceIn(1, 3)

        for (seg in 0 until maxSegments) {
            val wallHit = raycastWall(origin, dir, striker.radius)
            val pocketHit = raycastPocket(origin, dir, BoardGeometry.POCKET_RADIUS * 0.90f)
            val coinHit = raycastCoins(origin, dir, striker.radius, activeCoins)

            val bestWallT = wallHit?.t ?: Float.POSITIVE_INFINITY
            val bestPocketT = pocketHit?.t ?: Float.POSITIVE_INFINITY
            val bestCoinT = coinHit?.t ?: Float.POSITIVE_INFINITY

            when {
                bestCoinT < bestWallT && bestCoinT < bestPocketT && coinHit != null -> {
                    val impactPoint = Offset(
                        origin.x + dir.x * coinHit.t,
                        origin.y + dir.y * coinHit.t,
                    )
                    strikerPath.add(impactPoint)
                    ghostBall = impactPoint
                    hitCoin = coinHit.coin
                    hitDirAtImpact = dir
                    break
                }

                bestPocketT <= bestWallT && pocketHit != null -> {
                    val pCenter = BoardGeometry.pockets[pocketHit.pocketIndex]
                    strikerPath.add(pCenter)
                    strikerScratchPocket = pocketHit.pocketIndex
                    break
                }

                wallHit != null -> {
                    val bouncePoint = Offset(
                        origin.x + dir.x * wallHit.t,
                        origin.y + dir.y * wallHit.t,
                    )
                    strikerPath.add(bouncePoint)
                    if (seg == maxSegments - 1) {
                        break
                    }
                    origin = Offset(
                        bouncePoint.x + wallHit.normal.x * 0.0005f,
                        bouncePoint.y + wallHit.normal.y * 0.0005f,
                    )
                    dir = reflect(dir, wallHit.normal)
                    bouncesUsed++
                }

                else -> break
            }
        }

        val targetPath = mutableListOf<Offset>()
        val deflectPath = mutableListOf<Offset>()
        var lockedPocket: Int? = null

        if (ghostBall != null && hitCoin != null) {
            val dx = hitCoin.pos.x - ghostBall.x
            val dy = hitCoin.pos.y - ghostBall.y
            val dist = hypot(dx, dy).coerceAtLeast(1e-5f)
            val normal = Offset(dx / dist, dy / dist)

            // Predict struck coin path (with remaining bounces!)
            val coinBouncesAllowed = max(1, maxSegments - bouncesUsed)
            var cOrigin = hitCoin.pos
            var cDir = normal
            targetPath.add(cOrigin)

            for (cSeg in 0 until coinBouncesAllowed) {
                val cWall = raycastWall(cOrigin, cDir, hitCoin.radius)
                val cPocket = raycastPocket(cOrigin, cDir, BoardGeometry.POCKET_RADIUS * 0.96f)
                val otherCoins = activeCoins.filter { it.id != hitCoin.id }
                val cOther = raycastCoins(cOrigin, cDir, hitCoin.radius, otherCoins)

                val wt = cWall?.t ?: Float.POSITIVE_INFINITY
                val pt = cPocket?.t ?: Float.POSITIVE_INFINITY
                val ct = cOther?.t ?: Float.POSITIVE_INFINITY

                when {
                    pt <= wt && pt <= ct && cPocket != null -> {
                        targetPath.add(BoardGeometry.pockets[cPocket.pocketIndex])
                        lockedPocket = cPocket.pocketIndex
                        break
                    }

                    ct < wt && cOther != null -> {
                        val hitPt = Offset(cOrigin.x + cDir.x * cOther.t, cOrigin.y + cDir.y * cOther.t)
                        targetPath.add(hitPt)
                        // Show brief continuation cue for combo cannon
                        val cdx = cOther.coin.pos.x - hitPt.x
                        val cdy = cOther.coin.pos.y - hitPt.y
                        val cLen = hypot(cdx, cdy).coerceAtLeast(1e-5f)
                        val comboDir = Offset(cdx / cLen, cdy / cLen)
                        val comboPocket = raycastPocket(cOther.coin.pos, comboDir, BoardGeometry.POCKET_RADIUS * 0.96f)
                        if (comboPocket != null) {
                            targetPath.add(BoardGeometry.pockets[comboPocket.pocketIndex])
                            lockedPocket = comboPocket.pocketIndex
                        } else {
                            targetPath.add(
                                Offset(
                                    (cOther.coin.pos.x + comboDir.x * 0.16f).coerceIn(0.03f, 0.97f),
                                    (cOther.coin.pos.y + comboDir.y * 0.16f).coerceIn(0.03f, 0.97f),
                                )
                            )
                        }
                        break
                    }

                    cWall != null -> {
                        val bp = Offset(cOrigin.x + cDir.x * cWall.t, cOrigin.y + cDir.y * cWall.t)
                        targetPath.add(bp)
                        if (cSeg == coinBouncesAllowed - 1) break
                        cOrigin = Offset(
                            bp.x + cWall.normal.x * 0.0005f,
                            bp.y + cWall.normal.y * 0.0005f,
                        )
                        cDir = reflect(cDir, cWall.normal)
                    }

                    else -> break
                }
            }

            // Predict striker post-impact deflection using exact elastic momentum formula
            val dot = hitDirAtImpact.x * normal.x + hitDirAtImpact.y * normal.y
            val massFactor = (1f + BoardGeometry.RESTITUTION_COIN) *
                (hitCoin.mass / (striker.mass + hitCoin.mass))
            val deflectX = hitDirAtImpact.x - massFactor * dot * normal.x
            val deflectY = hitDirAtImpact.y - massFactor * dot * normal.y
            val dLen = hypot(deflectX, deflectY)
            if (dLen > 0.04f) {
                val dDir = Offset(deflectX / dLen, deflectY / dLen)
                deflectPath.add(ghostBall)
                val endLen = min(0.24f, raycastWall(ghostBall, dDir, striker.radius)?.t ?: 0.24f)
                deflectPath.add(Offset(ghostBall.x + dDir.x * endLen, ghostBall.y + dDir.y * endLen))
            }
        }

        return TrajectoryPrediction(
            strikerPath = strikerPath,
            ghostBall = ghostBall,
            targetCoinId = hitCoin?.id,
            targetCoinPath = targetPath,
            strikerDeflectPath = deflectPath,
            lockedPocketIndex = lockedPocket,
            strikerScratchPocketIndex = strikerScratchPocket,
            angleDegrees = angleDeg,
            bounceCount = bouncesUsed,
        )
    }

    private data class WallHit(val t: Float, val normal: Offset)
    private data class PocketHit(val t: Float, val pocketIndex: Int)
    private data class CoinHit(val t: Float, val coin: CarromPiece)

    private fun reflect(dir: Offset, normal: Offset): Offset {
        val dot = dir.x * normal.x + dir.y * normal.y
        return Offset(dir.x - 2f * dot * normal.x, dir.y - 2f * dot * normal.y)
    }

    private fun raycastWall(origin: Offset, dir: Offset, radius: Float): WallHit? {
        var bestT = Float.POSITIVE_INFINITY
        var bestNormal = Offset.Zero

        if (dir.x < -1e-6f) {
            val t = (radius - origin.x) / dir.x
            if (t >= 0f && t < bestT) {
                bestT = t
                bestNormal = Offset(1f, 0f)
            }
        } else if (dir.x > 1e-6f) {
            val t = (1f - radius - origin.x) / dir.x
            if (t >= 0f && t < bestT) {
                bestT = t
                bestNormal = Offset(-1f, 0f)
            }
        }

        if (dir.y < -1e-6f) {
            val t = (radius - origin.y) / dir.y
            if (t >= 0f && t < bestT) {
                bestT = t
                bestNormal = Offset(0f, 1f)
            }
        } else if (dir.y > 1e-6f) {
            val t = (1f - radius - origin.y) / dir.y
            if (t >= 0f && t < bestT) {
                bestT = t
                bestNormal = Offset(0f, -1f)
            }
        }

        return if (bestT.isFinite()) WallHit(bestT, bestNormal) else null
    }

    private fun raycastPocket(origin: Offset, dir: Offset, pocketRadius: Float): PocketHit? {
        var bestT = Float.POSITIVE_INFINITY
        var bestIdx = -1
        for (i in BoardGeometry.pockets.indices) {
            val p = BoardGeometry.pockets[i]
            val t = intersectRayCircle(origin, dir, p, pocketRadius)
            if (t != null && t < bestT) {
                bestT = t
                bestIdx = i
            }
        }
        return if (bestIdx >= 0) PocketHit(bestT, bestIdx) else null
    }

    private fun raycastCoins(
        origin: Offset,
        dir: Offset,
        moverRadius: Float,
        coins: List<CarromPiece>,
    ): CoinHit? {
        var bestT = Float.POSITIVE_INFINITY
        var bestCoin: CarromPiece? = null
        for (coin in coins) {
            val combinedR = moverRadius + coin.radius
            val t = intersectRayCircle(origin, dir, coin.pos, combinedR)
            if (t != null && t < bestT) {
                bestT = t
                bestCoin = coin
            }
        }
        return if (bestCoin != null) CoinHit(bestT, bestCoin) else null
    }

    private fun intersectRayCircle(
        origin: Offset,
        dir: Offset,
        center: Offset,
        radius: Float,
    ): Float? {
        val ocX = origin.x - center.x
        val ocY = origin.y - center.y
        val b = ocX * dir.x + ocY * dir.y
        val c = ocX * ocX + ocY * ocY - radius * radius
        val disc = b * b - c
        if (disc < 0f) return null
        val t = -b - sqrt(disc)
        return if (t >= 0.0001f) t else null
    }
}
