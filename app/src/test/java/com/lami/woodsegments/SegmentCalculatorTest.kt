package com.lami.woodsegments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentCalculatorTest {

    private fun ok(i: SegmentInput) =
        (SegmentCalculator.calculate(i) as SegmentCalculator.Result.Ok).value

    @Test
    fun twelveSegments() {
        val r = ok(SegmentInput(12, 200.0, 25.0, 3.0, 3.0))
        assertEquals(15.0, r.mitreAngle, 1e-9)
        assertEquals(75.0, r.gaugeAngle, 1e-9)
        // R = 103, r = 72, tan(15°) = 0.267949
        assertEquals(2 * 103 * 0.2679492, r.outerLength, 1e-4)
        assertEquals(2 * 72 * 0.2679492, r.innerLength, 1e-4)
        assertEquals(31.0, r.boardWidth, 1e-9)
    }

    @Test
    fun gapShortensFaces() {
        val a = ok(SegmentInput(8, 150.0, 20.0, 2.0, 2.0))
        val b = ok(SegmentInput(8, 150.0, 20.0, 2.0, 2.0, gap = 3.0))
        assertTrue(b.outerLength < a.outerLength)
        assertEquals(a.outerLength - b.outerLength, a.innerLength - b.innerLength, 1e-9)
    }

    @Test
    fun errors() {
        assertTrue(SegmentCalculator.calculate(SegmentInput(2, 100.0, 10.0, 0.0, 0.0)) is SegmentCalculator.Result.Error)
        assertTrue(SegmentCalculator.calculate(SegmentInput(8, 100.0, 60.0, 0.0, 0.0)) is SegmentCalculator.Result.Error)
    }

    @Test
    fun fractions() {
        assertEquals("5 3/4", LengthFormat.toFraction(5.75, 16))
        assertEquals("1/2", LengthFormat.toFraction(0.5, 64))
        assertEquals(5.75, LengthFormat.parse("5 3/4")!!, 1e-9)
        assertEquals(0.75, LengthFormat.parse("3/4")!!, 1e-9)
        assertEquals(12.5, LengthFormat.parse("12,5")!!, 1e-9)
    }
}
