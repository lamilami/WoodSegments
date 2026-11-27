package com.lami.woodsegments

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan

/**
 * Tapered staves: the segment ring is used as the base (bottom) of a bowl whose
 * walls are made of [segments] staves leaning at [sideAngle] degrees from horizontal
 * (90 = straight cylinder, < 90 opens outwards, > 90 closes inwards).
 *
 * The horizontal wall thickness of the staves equals the ring's board width, so a
 * horizontal section through the staves at the bottom is exactly the segment ring.
 */
data class StaveResult(
    /** Blade tilt for the long (glue) edges, from vertical. */
    val bevelAngle: Double,
    /** Angle of each long edge relative to the stave centre line (taper per side). */
    val taperAngle: Double,
    /** Total included taper angle of the stave (2 × taperAngle). */
    val includedTaper: Double,
    /** Cut for the stave ends so they sit level, measured from square. */
    val endCutAngle: Double,
    /** Outer face width at the bottom. */
    val outerBottomWidth: Double,
    /** Outer face width at the top. */
    val outerTopWidth: Double,
    /** Inner face width at the bottom. */
    val innerBottomWidth: Double,
    /** Inner face width at the top. */
    val innerTopWidth: Double,
    /** Length of the stave measured along its face. */
    val staveLength: Double,
    /** Board thickness, measured square to the stave face. */
    val staveThickness: Double,
    /** Width of a board for one stave (widest face). */
    val boardWidth: Double,
    /** Total board width when staves are cut alternately (flipped) from a board of length [staveLength]. */
    val totalBoardWidth: Double,
    /** Finished outside diameter at the top of the bowl. */
    val finishedTopDiameter: Double,
    /** Finished outside diameter at the bottom (= ring outer diameter). */
    val finishedBottomDiameter: Double,
    /** Horizontal outward spread of the wall from bottom to top (negative = inwards). */
    val spread: Double,
    val height: Double,
    val sideAngle: Double,
    /** Horizontal wall thickness (from the segment ring). */
    val horizontalWall: Double,
)

sealed class StaveError {
    data object InvalidAngle : StaveError()
    data object InvalidHeight : StaveError()
    data object ClosesTooMuch : StaveError()
}

object StaveCalculator {

    sealed class Result {
        data class Ok(val value: StaveResult) : Result()
        data class Error(val error: StaveError) : Result()
    }

    fun calculate(
        segments: Int,
        ring: SegmentResult,
        sideAngleDeg: Double,
        height: Double,
        kerf: Double = 0.0,
    ): Result {
        if (sideAngleDeg <= 0.0 || sideAngleDeg >= 180.0) return Result.Error(StaveError.InvalidAngle)
        if (height <= 0.0) return Result.Error(StaveError.InvalidHeight)

        val phi = PI / segments                       // half segment angle
        val a = Math.toRadians(sideAngleDeg)          // wall angle from horizontal
        val spread = height / tan(a)                  // horizontal movement of the wall over its height
        val t = tan(phi)

        val outerBottom = ring.outerApothem
        val outerTop = ring.outerApothem + spread
        val innerBottom = ring.innerApothem
        val innerTop = ring.innerApothem + spread
        if (innerTop < 0 || outerTop <= 0) return Result.Error(StaveError.ClosesTooMuch)

        val wall = ring.outerApothem - ring.innerApothem
        val obw = 2 * outerBottom * t
        val otw = 2 * outerTop * t
        val ibw = 2 * innerBottom * t
        val itw = 2 * innerTop * t
        val length = height / sin(a)

        // Joint plane (vertical, through the bowl axis at angle phi) expressed in the
        // stave's own axes: across, along, face normal.
        val bevel = Math.toDegrees(asin(sin(phi) * sin(a)))
        val taper = Math.toDegrees(atan(t * abs(cos(a))))

        val boardWidth = max(obw, otw)
        return Result.Ok(
            StaveResult(
                bevelAngle = bevel,
                taperAngle = taper,
                includedTaper = 2 * taper,
                endCutAngle = abs(90.0 - sideAngleDeg),
                outerBottomWidth = obw,
                outerTopWidth = otw,
                innerBottomWidth = ibw,
                innerTopWidth = itw,
                staveLength = length,
                staveThickness = wall * sin(a),
                boardWidth = boardWidth,
                totalBoardWidth = segments * ((obw + otw) / 2 + kerf),
                finishedTopDiameter = 2 * (ring.finishedOuterRadius + spread),
                finishedBottomDiameter = 2 * ring.finishedOuterRadius,
                spread = spread,
                height = height,
                sideAngle = sideAngleDeg,
                horizontalWall = wall,
            )
        )
    }
}
