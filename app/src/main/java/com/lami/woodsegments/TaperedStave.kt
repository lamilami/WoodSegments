package com.lami.woodsegments

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

@Composable
fun TaperedStaveSection(
    n: Int,
    ring: SegmentResult,
    sideAngle: String,
    onSideAngle: (String) -> Unit,
    height: String,
    onHeight: (String) -> Unit,
    kerf: Double,
    units: Units,
    fmt: (Double) -> String,
) {
    val unitLabel = if (units == Units.MM) "mm" else "in"
    Text(
        stringResource(R.string.stave_title),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 8.dp)
    )
    Text(stringResource(R.string.stave_hint), style = MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(stringResource(R.string.side_angle), sideAngle, "°", Modifier.weight(1f)) { onSideAngle(it) }
        NumberField(stringResource(R.string.bowl_height), height, unitLabel, Modifier.weight(1f), units = units) { onHeight(it) }
    }

    val a = LengthFormat.parse(sideAngle)
    val h = LengthFormat.parse(height)
    if (a == null || h == null) {
        ErrorText(stringResource(R.string.err_input)); return
    }
    when (val res = StaveCalculator.calculate(n, ring, a, h, kerf)) {
        is StaveCalculator.Result.Error -> ErrorText(
            stringResource(
                when (res.error) {
                    StaveError.InvalidAngle -> R.string.err_side_angle
                    StaveError.InvalidHeight -> R.string.err_input
                    StaveError.ClosesTooMuch -> R.string.err_closes
                }
            )
        )

        is StaveCalculator.Result.Ok -> {
            val s = res.value
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.stave_results), style = MaterialTheme.typography.titleMedium)
                    ResultRow(stringResource(R.string.bevel_angle), deg(s.bevelAngle), bold = true)
                    ResultRow(stringResource(R.string.taper_angle), deg(s.taperAngle), bold = true)
                    ResultRow(stringResource(R.string.included_taper), deg(s.includedTaper))
                    ResultRow(stringResource(R.string.end_cut_angle), deg(s.endCutAngle))
                    HorizontalDivider()
                    ResultRow(stringResource(R.string.stave_length), fmt(s.staveLength), bold = true)
                    ResultRow(stringResource(R.string.stave_thickness), fmt(s.staveThickness), bold = true)
                    ResultRow(stringResource(R.string.outer_bottom_width), fmt(s.outerBottomWidth))
                    ResultRow(stringResource(R.string.outer_top_width), fmt(s.outerTopWidth))
                    ResultRow(stringResource(R.string.inner_bottom_width), fmt(s.innerBottomWidth))
                    ResultRow(stringResource(R.string.inner_top_width), fmt(s.innerTopWidth))
                    HorizontalDivider()
                    ResultRow(stringResource(R.string.stave_board_width), fmt(s.boardWidth))
                    ResultRow(stringResource(R.string.stave_total_width), fmt(s.totalBoardWidth))
                    ResultRow(stringResource(R.string.top_diameter), fmt(s.finishedTopDiameter))
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.stave_diagram), style = MaterialTheme.typography.titleMedium)
                    StaveDiagram(s, fmt)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.profile_diagram), style = MaterialTheme.typography.titleMedium)
                    ProfileDiagram(s, ring, fmt)
                }
            }
        }
    }
}

/** Outer face of one stave, bottom end down. */
@Composable
private fun StaveDiagram(s: StaveResult, fmt: (Double) -> String) {
    val tm = rememberTextMeasurer()
    val textColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(top = 8.dp)
    ) {
        val style = TextStyle(fontSize = 13.sp, color = textColor)
        val pad = 34.dp.toPx()
        val w = max(s.outerBottomWidth, s.outerTopWidth).toFloat()
        val l = s.staveLength.toFloat()
        val scale = min((size.width - 2 * pad) / w, (size.height - 2 * pad) / l)
        val cx = size.width / 2
        val top = (size.height - l * scale) / 2
        val bottom = top + l * scale
        val tw = s.outerTopWidth.toFloat() * scale / 2
        val bw = s.outerBottomWidth.toFloat() * scale / 2
        val iw = s.innerTopWidth.toFloat() * scale / 2
        val ibw = s.innerBottomWidth.toFloat() * scale / 2

        val p = Path().apply {
            moveTo(cx - tw, top); lineTo(cx + tw, top)
            lineTo(cx + bw, bottom); lineTo(cx - bw, bottom); close()
        }
        drawPath(p, WOOD_LIGHT)
        drawPath(p, LINE, style = Stroke(width = 2f))
        // inner face outline (seen through), dashed
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        val ip = Path().apply {
            moveTo(cx - iw, top); lineTo(cx + iw, top)
            lineTo(cx + ibw, bottom); lineTo(cx - ibw, bottom); close()
        }
        drawPath(ip, LINE.copy(alpha = 0.6f), style = Stroke(width = 1.5f, pathEffect = dash))
        drawLine(accent.copy(alpha = 0.5f), Offset(cx, top), Offset(cx, bottom), 1f, pathEffect = dash)

        centeredText(tm, fmt(s.outerTopWidth), Offset(cx, top - pad / 2), style)
        centeredText(tm, fmt(s.outerBottomWidth), Offset(cx, bottom + pad / 2), style)
        rotatedWidthLabel(tm, fmt(s.staveLength), Offset(cx + max(tw, bw) + pad / 2, (top + bottom) / 2), style)
        centeredText(
            tm, deg(s.bevelAngle) + " / " + deg(s.taperAngle),
            Offset(cx, (top + bottom) / 2), style.copy(fontWeight = FontWeight.Bold)
        )
    }
}

/** Vertical cross-section of the bowl wall. */
@Composable
private fun ProfileDiagram(s: StaveResult, ring: SegmentResult, fmt: (Double) -> String) {
    val tm = rememberTextMeasurer()
    val textColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1.4f)
            .padding(top = 8.dp)
    ) {
        val style = TextStyle(fontSize = 13.sp, color = textColor)
        val pad = 30.dp.toPx()
        val ob = ring.outerApothem.toFloat()
        val ot = (ring.outerApothem + s.spread).toFloat()
        val ib = ring.innerApothem.toFloat()
        val itop = (ring.innerApothem + s.spread).toFloat()
        val half = max(ob, ot)
        val h = s.height.toFloat()
        val scale = min((size.width - 2 * pad) / (2 * half), (size.height - 2 * pad) / h)
        val cx = size.width / 2
        val base = size.height - (size.height - h * scale) / 2
        fun pt(x: Float, y: Float) = Offset(cx + x * scale, base - y * scale)

        for (sign in listOf(-1f, 1f)) {
            val p = Path().apply {
                val a = pt(sign * ib, 0f); moveTo(a.x, a.y)
                pt(sign * ob, 0f).let { lineTo(it.x, it.y) }
                pt(sign * ot, h).let { lineTo(it.x, it.y) }
                pt(sign * itop, h).let { lineTo(it.x, it.y) }
                close()
            }
            drawPath(p, WOOD_DARK)
            drawPath(p, LINE, style = Stroke(width = 2f))
        }
        // finished outside line
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
        val fo = ring.finishedOuterRadius.toFloat()
        drawLine(accent, pt(fo, 0f), pt(fo + s.spread.toFloat(), h), 2f, pathEffect = dash)
        drawLine(accent, pt(-fo, 0f), pt(-fo - s.spread.toFloat(), h), 2f, pathEffect = dash)
        drawLine(LINE.copy(alpha = 0.4f), pt(0f, 0f), pt(0f, h), 1f, pathEffect = dash)

        centeredText(tm, "Ø " + fmt(s.finishedTopDiameter), Offset(cx, base - h * scale - pad / 2), style)
        centeredText(tm, "Ø " + fmt(s.finishedBottomDiameter), Offset(cx, base + pad / 2), style)
        centeredText(tm, fmt(s.height), Offset(cx, base - h * scale / 2), style)
        centeredText(
            tm, deg(s.sideAngle),
            pt(ib, h * 0.12f) + Offset(-pad * 1.5f, 0f),
            style.copy(fontWeight = FontWeight.Bold)
        )
    }
}
