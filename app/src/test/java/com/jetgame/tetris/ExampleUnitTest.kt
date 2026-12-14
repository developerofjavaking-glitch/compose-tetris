package com.jetgame.tetris

import androidx.compose.ui.geometry.Offset
import com.jetgame.tetris.logic.Brick
import com.jetgame.tetris.logic.Spirit
import com.jetgame.tetris.logic.SpiritType
import com.jetgame.tetris.logic.calculateScore
import com.jetgame.tetris.logic.isValidInMatrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun oTetromino_doesNotShiftOnRotation() {
        val oShape = SpiritType[4]
        val oSpirit = Spirit(oShape, Offset(5f, 3f))
        val rotated = oSpirit.rotate()
        assertEquals(oSpirit.location.toSet(), rotated.location.toSet())
    }

    @Test
    fun iTetromino_rotatesAndAdjustsWithinMatrix() {
        val matrix = 12 to 24
        val iSpirit = Spirit(SpiritType[2], Offset(11f, 0f)).adjustOffset(matrix)
        val rotated = iSpirit.rotate().adjustOffset(matrix)
        assertTrue(rotated.isValidInMatrix(emptyList(), matrix))
        assertTrue(rotated.location.all { it.x in 0f..(matrix.first - 1).toFloat() })
    }

    @Test
    fun emptySpirit_rotationIsSafeNoOp() {
        assertEquals(Spirit.Empty, Spirit.Empty.rotate())
    }

    @Test
    fun collisionDetection_detectsBricksAndWalls() {
        val matrix = 12 to 24
        val spirit = Spirit(SpiritType[3], Offset(5f, 5f))
        val obstacle = listOf(Brick(Offset(5f, 5f)))
        assertFalse(spirit.isValidInMatrix(obstacle, matrix))
        assertFalse(spirit.moveBy(-6 to 0).isValidInMatrix(emptyList(), matrix))
        assertFalse(spirit.moveBy(0 to 20).isValidInMatrix(emptyList(), matrix))
    }

    @Test
    fun scoreCalculation_matchesTetrisLineRules() {
        assertEquals(0, calculateScore(0))
        assertEquals(100, calculateScore(1))
        assertEquals(300, calculateScore(2))
        assertEquals(700, calculateScore(3))
        assertEquals(1500, calculateScore(4))
    }
}