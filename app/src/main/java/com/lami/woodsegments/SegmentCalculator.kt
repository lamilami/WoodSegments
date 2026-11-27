package com.lami.woodsegments

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.tan

/**
 * Inputs for one segmented ring. All lengths are in the same unit (mm or inch).
 *
 * @param segments       number of segments in the ring (>= 3)
 * @param outerDiameter  finished (turned) outside diameter of the ring
 * @param ringThickness  finished radial wall thickness of the ring
 * @param marginInner    extra stock left on the inside for turning
 * @param marginOuter    extra stock left on the outside for turning
 * @param gap            width of a parallel-sided gap (spacer / veneer) between segments, 0 = none
 * @param kerf           saw kerf, only used for the strip length
 */
data class SegmentInput(
    val segments: Int,
    val outerDiameter: Double,
    val ringThickness: Double,
    val marginInner: Double,
    val marginOuter: Double,
    val gap: Double = 0.0,
    val kerf: Double = 0.0,
)

data class SegmentResult(
    /** Angle each segment occupies at the centre (360 / n). */
    val segmentAngle: Double,
    /** Saw / mitre angle on each end, measured from square (180 / n). */
    val mitreAngle: Double,
    /** Angle for a mitre gauge / sled measured from the blade (90 - 180 / n). */
    val gaugeAngle: Double,
    /** Length of the long (outside) face of one segment. */
    val outerLength: Double,
    /** Length of the short (inside) face of one segment. */
    val innerLength: Double,
    /** Length of the angled end (glue face) of one segment. */
    val sideLength: Double,
    /** Board width needed (outer apothem - inner apothem). */
    val boardWidth: Double,
    /** Radius to the flat outside face of the segments (incl. margin). */
    val outerApothem: Double,
    /** Radius to the flat inside face of the segments (incl. margin). */
    val innerApothem: Double,
    /** Radius of the finished outside circle. */
    val finishedOuterRadius: Double,
    /** Radius of the finished inside circle. */
    val finishedInnerRadius: Double,
    /** Total strip length when segments are cut alternately (flipping the strip). */
    val stripLength: Double,
)

sealed class CalcError {
    data object TooFewSegments : CalcError()
    data object InvalidDimensions : CalcError()
    data object ThicknessTooLarge : CalcError()
    data object GapTooLarge : CalcError()
}

object SegmentCalculator {

    fun calculate(input: SegmentInput): Result {
        with(input) {
            if (segments < 3) return Result.Error(CalcError.TooFewSegments)
            if (outerDiameter <= 0 || ringThickness <= 0 || marginInner < 0 ||
                marginOuter < 0 || gap < 0 || kerf < 0
            ) return Result.Error(CalcError.InvalidDimensions)

            val finishedOuterR = outerDiameter / 2
            val finishedInnerR = finishedOuterR - ringThickness
            if (finishedInnerR < 0) return Result.Error(CalcError.ThicknessTooLarge)

            val half = PI / segments                // half of the segment angle (rad)
            // The flat outside face must lie outside the finished circle + margin,
            // so the circle (radius R) is inscribed in the polygon: apothem = R.
            val outerApothem = finishedOuterR + marginOuter
            val innerApothem = (finishedInnerR - marginInner).coerceAtLeast(0.0)

            // A parallel gap of width g moves each glue face g/2 towards the
            // segment centre line, shortening each face by g / cos(half).
            val gapLoss = gap / cos(half)
            val outerLength = 2 * outerApothem * tan(half) - gapLoss
            val innerLength = (2 * innerApothem * tan(half) - gapLoss).coerceAtLeast(0.0)
            if (outerLength <= 0) return Result.Error(CalcError.GapTooLarge)

            val boardWidth = outerApothem - innerApothem
            val sideLength = boardWidth / cos(half)
            // Alternate cuts: each segment uses the average of its two faces + one kerf.
            val strip = segments * ((outerLength + innerLength) / 2 + kerf)

            val segAngleDeg = 360.0 / segments
            return Result.Ok(
                SegmentResult(
                    segmentAngle = segAngleDeg,
                    mitreAngle = segAngleDeg / 2,
                    gaugeAngle = 90.0 - segAngleDeg / 2,
                    outerLength = outerLength,
                    innerLength = innerLength,
                    sideLength = sideLength,
                    boardWidth = boardWidth,
                    outerApothem = outerApothem,
                    innerApothem = innerApothem,
                    finishedOuterRadius = finishedOuterR,
                    finishedInnerRadius = finishedInnerR,
                    stripLength = strip,
                )
            )
        }
    }

    sealed class Result {
        data class Ok(val value: SegmentResult) : Result()
        data class Error(val error: CalcError) : Result()
    }
}

enum class Units { MM, INCH }

/** 0 = decimal, otherwise the fraction denominator (8, 16, 32, 64). */
object LengthFormat {

    fun format(value: Double, units: Units, fraction: Int): String = when (units) {
        Units.MM -> String.format(java.util.Locale.US, "%.1f mm", value)
        Units.INCH -> if (fraction == 0) {
            String.format(java.util.Locale.US, "%.3f\"", value)
        } else {
            toFraction(value, fraction) + "\""
        }
    }

    fun toFraction(value: Double, denominator: Int): String {
        val negative = value < 0
        var units = (abs(value) * denominator).roundToLong()
        val whole = units / denominator
        units %= denominator
        var num = units
        var den = denominator.toLong()
        while (num != 0L && num % 2 == 0L) {
            num /= 2; den /= 2
        }
        val sign = if (negative) "-" else ""
        return when {
            num == 0L -> "$sign$whole"
            whole == 0L -> "$sign$num/$den"
            else -> "$sign$whole $num/$den"
        }
    }

    /**
     * Parses "12.5", "12,5", "3/4", "5 3/4" or "5-3/4". Returns null if invalid.
     */
    fun parse(text: String): Double? {
        val t = text.trim().replace(',', '.').replace("\"", "")
        if (t.isEmpty()) return null
        t.toDoubleOrNull()?.let { return it }
        val parts = t.split(' ', '-').filter { it.isNotBlank() }
        fun frac(s: String): Double? {
            val p = s.split('/')
            if (p.size != 2) return null
            val n = p[0].toDoubleOrNull() ?: return null
            val d = p[1].toDoubleOrNull() ?: return null
            return if (d == 0.0) null else n / d
        }
        return when (parts.size) {
            1 -> frac(parts[0])
            2 -> {
                val w = parts[0].toDoubleOrNull() ?: return null
                val f = frac(parts[1]) ?: return null
                w + f
            }
            else -> null
        }
    }
}
