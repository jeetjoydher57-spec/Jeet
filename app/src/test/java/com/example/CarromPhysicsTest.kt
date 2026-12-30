package com.example

import androidx.compose.ui.geometry.Offset
import com.example.carrom.BoardGeometry
import com.example.carrom.CarromPhysics
import com.example.carrom.CarromPiece
import com.example.carrom.PieceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarromPhysicsTest {

    @Test
    fun `direct straight shot predicts ghost ball and pocket lock`() {
        val striker = CarromPiece(99, PieceType.STRIKER, Offset(0.5f, 0.8f))
        val target = CarromPiece(1, PieceType.WHITE, Offset(0.22f, 0.22f))
        val pieces = listOf(striker, target)

        // Aim from striker toward ghost ball behind target aligned to top-left pocket
        val pocket = BoardGeometry.pockets[0]
        val dx = target.pos.x - pocket.x
        val dy = target.pos.y - pocket.y
        val len = kotlin.math.hypot(dx, dy)
        val ghost = Offset(
            target.pos.x + (dx / len) * (striker.radius + target.radius),
            target.pos.y + (dy / len) * (striker.radius + target.radius),
        )
        val aim = Offset(ghost.x - striker.pos.x, ghost.y - striker.pos.y)

        val pred = CarromPhysics.predictTrajectory(pieces, aim, maxBounces = 2)
        assertNotNull("Expected ghost ball impact", pred.ghostBall)
        assertEquals(target.id, pred.targetCoinId)
        assertEquals("Expected pocket lock onto top-left corner", 0, pred.lockedPocketIndex)
    }

    @Test
    fun `bank shot computes wall bounce segments`() {
        val striker = CarromPiece(99, PieceType.STRIKER, Offset(0.5f, BoardGeometry.BASELINE_Y))
        val pred = CarromPhysics.predictTrajectory(listOf(striker), Offset(1f, -1f), maxBounces = 3)
        assertTrue("Expected at least 1 bank bounce", pred.bounceCount >= 1)
        assertTrue("Expected multiple waypoints", pred.strikerPath.size >= 3)
    }

    @Test
    fun `physics simulation pockets coin moving toward corner`() {
        val coin = CarromPiece(
            id = 1,
            type = PieceType.WHITE,
            pos = Offset(0.11f, 0.11f),
            vel = Offset(-1.2f, -1.2f),
        )
        var state = listOf(coin)
        var pocketed = false
        for (i in 0 until 20) {
            val res = CarromPhysics.step(state, 0.016f, frictionPerSecond = 1.0f)
            state = res.pieces
            if (res.newlyPocketed.contains(PieceType.WHITE)) {
                pocketed = true
                break
            }
        }
        assertTrue("Coin heading straight at corner pocket should be pocketed", pocketed)
    }

    @Test
    fun `striker baseline overlap resolves to safe coordinate`() {
        val blocker = CarromPiece(1, PieceType.BLACK, Offset(0.5f, BoardGeometry.BASELINE_Y))
        val striker = CarromPiece(99, PieceType.STRIKER, Offset(0.2f, BoardGeometry.BASELINE_Y))
        val resolved = CarromPhysics.resolveStrikerOverlap(listOf(blocker, striker), 0.5f)
        val dist = BoardGeometry.distance(Offset(resolved, BoardGeometry.BASELINE_Y), blocker.pos)
        assertTrue("Striker should not overlap blocker coin", dist >= striker.radius + blocker.radius)
    }
}
