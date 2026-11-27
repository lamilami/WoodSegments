package com.lami.woodsegments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StaveCalculatorTest {

    private val ring =
        (SegmentCalculator.calculate(SegmentInput(12, 200.0, 25.0, 3.0, 3.0)) as SegmentCalculator.Result.Ok).value

    private fun ok(angle: Double, h: Double = 100.0) =
        (StaveCalculator.calculate(12, ring, angle, h) as StaveCalculator.Result.Ok).value

    @Test
    fun verticalWallsAreClassicStaves() {
        val s = ok(90.0)
        assertEquals(15.0, s.bevelAngle, 1e-9)       // 180 / n
        assertEquals(0.0, s.taperAngle, 1e-9)
        assertEquals(100.0, s.staveLength, 1e-9)
        assertEquals(s.outerBottomWidth, s.outerTopWidth, 1e-9)
        assertEquals(ring.outerLength, s.outerBottomWidth, 1e-9)
        assertEquals(ring.boardWidth, s.staveThickness, 1e-9)
    }

    @Test
    fun seventyDegrees() {
        val s = ok(70.0)
        // bevel = asin(sin 15° · sin 70°), taper = atan(tan 15° · cos 70°)
        assertEquals(14.0761, s.bevelAngle, 1e-3)
        assertEquals(5.2362, s.taperAngle, 1e-3)
        assertEquals(20.0, s.endCutAngle, 1e-9)
        assertEquals(100.0 / Math.sin(Math.toRadians(70.0)), s.staveLength, 1e-9)
        // edge taper must match the width change along the stave
        val tanTaper = (s.outerTopWidth - s.outerBottomWidth) / 2 / s.staveLength
        assertEquals(Math.tan(Math.toRadians(s.taperAngle)), tanTaper, 1e-9)
    }

    @Test
    fun errors() {
        assertTrue(StaveCalculator.calculate(12, ring, 0.0, 100.0) is StaveCalculator.Result.Error)
        assertTrue(StaveCalculator.calculate(12, ring, 70.0, 0.0) is StaveCalculator.Result.Error)
        // closes in past the axis
        assertTrue(StaveCalculator.calculate(12, ring, 120.0, 500.0) is StaveCalculator.Result.Error)
    }
}
