package com.lami.woodsegments

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lami.woodsegments.ui.theme.WoodSegmentsTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WoodSegmentsTheme {
                SegmentCalculatorScreen()
            }
        }
    }
}

private val FRACTIONS = listOf(0, 8, 16, 32, 64)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentCalculatorScreen() {
    var units by rememberSaveable { mutableStateOf(Units.MM) }
    var fraction by rememberSaveable { mutableIntStateOf(16) }
    var segments by rememberSaveable { mutableStateOf("12") }
    var diameter by rememberSaveable { mutableStateOf("200") }
    var thickness by rememberSaveable { mutableStateOf("25") }
    var marginIn by rememberSaveable { mutableStateOf("3") }
    var marginOut by rememberSaveable { mutableStateOf("3") }
    var gap by rememberSaveable { mutableStateOf("0") }
    var kerf by rememberSaveable { mutableStateOf("0") }
    var radiusLines by rememberSaveable { mutableStateOf(true) }
    var sideAngle by rememberSaveable { mutableStateOf("70") }
    var bowlHeight by rememberSaveable { mutableStateOf("100") }

    fun switchUnits(newUnits: Units) {
        if (newUnits == units) return
        fun conv(s: String): String {
            val v = LengthFormat.parse(s) ?: return s
            return if (newUnits == Units.INCH) {
                String.format(Locale.US, "%.3f", v / 25.4).trimEnd('0').trimEnd('.')
            } else {
                String.format(Locale.US, "%.1f", v * 25.4).trimEnd('0').trimEnd('.')
            }
        }
        diameter = conv(diameter); thickness = conv(thickness)
        marginIn = conv(marginIn); marginOut = conv(marginOut)
        gap = conv(gap); kerf = conv(kerf); bowlHeight = conv(bowlHeight)
        units = newUnits
    }

    val n = segments.trim().toIntOrNull()
    val d = LengthFormat.parse(diameter)
    val t = LengthFormat.parse(thickness)
    val mi = LengthFormat.parse(marginIn)
    val mo = LengthFormat.parse(marginOut)
    val g = LengthFormat.parse(gap.ifBlank { "0" })
    val k = LengthFormat.parse(kerf.ifBlank { "0" })

    val result: SegmentCalculator.Result? =
        if (n == null || d == null || t == null || mi == null || mo == null || g == null || k == null) null
        else SegmentCalculator.calculate(SegmentInput(n, d, t, mi, mo, g, k))

    val fmt: (Double) -> String = { LengthFormat.format(it, units, fraction) }
    val unitLabel = if (units == Units.MM) "mm" else "in"

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_title)) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Units ----
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = units == Units.MM,
                    onClick = { switchUnits(Units.MM) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(stringResource(R.string.metric)) }
                SegmentedButton(
                    selected = units == Units.INCH,
                    onClick = { switchUnits(Units.INCH) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(stringResource(R.string.imperial)) }
            }
            if (units == Units.INCH) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FRACTIONS.forEach { f ->
                        FilterChip(
                            selected = fraction == f,
                            onClick = { fraction = f },
                            label = { Text(if (f == 0) stringResource(R.string.decimal) else "1/$f") }
                        )
                    }
                }
            }

            // ---- Inputs ----
            NumberField(stringResource(R.string.segments), segments, null, integer = true) { segments = it }
            NumberField(stringResource(R.string.outer_diameter), diameter, unitLabel, units = units) { diameter = it }
            NumberField(stringResource(R.string.ring_thickness), thickness, unitLabel, units = units) { thickness = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.margin_inner), marginIn, unitLabel, Modifier.weight(1f), units = units) { marginIn = it }
                NumberField(stringResource(R.string.margin_outer), marginOut, unitLabel, Modifier.weight(1f), units = units) { marginOut = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.gap), gap, unitLabel, Modifier.weight(1f), units = units) { gap = it }
                NumberField(stringResource(R.string.kerf), kerf, unitLabel, Modifier.weight(1f), units = units) { kerf = it }
            }

            // ---- Results ----
            when (result) {
                null -> ErrorText(stringResource(R.string.err_input))
                is SegmentCalculator.Result.Error -> ErrorText(
                    stringResource(
                        when (result.error) {
                            CalcError.TooFewSegments -> R.string.err_segments
                            CalcError.InvalidDimensions -> R.string.err_input
                            CalcError.ThicknessTooLarge -> R.string.err_thickness
                            CalcError.GapTooLarge -> R.string.err_gap
                        }
                    )
                )

                is SegmentCalculator.Result.Ok -> {
                    val r = result.value
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.results), style = MaterialTheme.typography.titleMedium)
                            ResultRow(stringResource(R.string.mitre_angle), deg(r.mitreAngle), bold = true)
                            ResultRow(stringResource(R.string.gauge_angle), deg(r.gaugeAngle))
                            ResultRow(stringResource(R.string.segment_angle), deg(r.segmentAngle))
                            HorizontalDivider()
                            ResultRow(stringResource(R.string.outer_length), fmt(r.outerLength), bold = true)
                            ResultRow(stringResource(R.string.inner_length), fmt(r.innerLength), bold = true)
                            ResultRow(stringResource(R.string.board_width), fmt(r.boardWidth), bold = true)
                            ResultRow(stringResource(R.string.side_length), fmt(r.sideLength))
                            HorizontalDivider()
                            ResultRow(stringResource(R.string.strip_length), fmt(r.stripLength))
                            ResultRow(stringResource(R.string.blank_diameter), fmt(2 * r.outerApothem / cos(PI / n!!)))
                            ResultRow(stringResource(R.string.finished_inner_diameter), fmt(2 * r.finishedInnerRadius))
                        }
                    }

                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    stringResource(R.string.ring_diagram),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(stringResource(R.string.radius_lines), style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.padding(4.dp))
                                Switch(checked = radiusLines, onCheckedChange = { radiusLines = it })
                            }
                            RingDiagram(n!!, r, radiusLines)
                        }
                    }

                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.segment_diagram), style = MaterialTheme.typography.titleMedium)
                            SegmentDiagram(r, fmt)
                        }
                    }

                    TaperedStaveSection(
                        n = n!!, ring = r,
                        sideAngle = sideAngle, onSideAngle = { sideAngle = it },
                        height = bowlHeight, onHeight = { bowlHeight = it },
                        kerf = k!!, units = units, fmt = fmt,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

internal fun deg(v: Double) = String.format(Locale.US, "%.2f°", v)

@Composable
internal fun ErrorText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun NumberField(
    label: String,
    value: String,
    suffix: String?,
    modifier: Modifier = Modifier.fillMaxWidth(),
    integer: Boolean = false,
    units: Units = Units.MM,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = suffix?.let { { Text(it) } },
        singleLine = true,
        isError = if (integer) value.trim().toIntOrNull() == null else LengthFormat.parse(value) == null,
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                integer -> KeyboardType.Number
                units == Units.INCH -> KeyboardType.Ascii   // allow "5 3/4"
                else -> KeyboardType.Decimal
            }
        ),
        modifier = modifier
    )
}

@Composable
internal fun ResultRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

internal val WOOD_LIGHT = Color(0xFFE2B77A)
internal val WOOD_DARK = Color(0xFFC4925A)
internal val LINE = Color(0xFF5D3A1A)

/** Corners of one segment in its local frame (x = radial, y = tangential). */
private fun segmentCorners(r: SegmentResult): List<Offset> {
    val ro = r.outerApothem.toFloat()
    val ri = r.innerApothem.toFloat()
    val lo = (r.outerLength / 2).toFloat()
    val li = (r.innerLength / 2).toFloat()
    return listOf(Offset(ri, -li), Offset(ro, -lo), Offset(ro, lo), Offset(ri, li))
}

@Composable
private fun RingDiagram(n: Int, r: SegmentResult, radiusLines: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(top = 8.dp)
    ) {
        val c = center
        val half = PI / n
        val extent = (r.outerApothem / cos(half)).toFloat()
        val scale = min(size.width, size.height) / 2f * 0.95f / extent
        val local = segmentCorners(r)

        for (i in 0 until n) {
            val a = (2 * PI * i / n - PI / 2).toFloat()
            val ca = cos(a); val sa = sin(a)
            val path = Path()
            local.forEachIndexed { idx, p ->
                val x = c.x + (p.x * ca - p.y * sa) * scale
                val y = c.y + (p.x * sa + p.y * ca) * scale
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, if (i % 2 == 0) WOOD_LIGHT else WOOD_DARK)
            drawPath(path, LINE, style = Stroke(width = 1.5f))
        }

        if (radiusLines) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            for (i in 0 until n) {
                // joint centre lines
                val a = (2 * PI * i / n - PI / 2 + half)
                val end = Offset(
                    c.x + (cos(a) * extent * scale).toFloat(),
                    c.y + (sin(a) * extent * scale).toFloat()
                )
                drawLine(LINE.copy(alpha = 0.4f), c, end, strokeWidth = 1f, pathEffect = dash)
            }
        }
        // finished circles
        val ringStroke = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f)))
        drawCircle(accent, (r.finishedOuterRadius * scale).toFloat(), c, style = ringStroke)
        if (r.finishedInnerRadius > 0) {
            drawCircle(accent, (r.finishedInnerRadius * scale).toFloat(), c, style = ringStroke)
        }
    }
}

@Composable
private fun SegmentDiagram(r: SegmentResult, fmt: (Double) -> String) {
    val tm = rememberTextMeasurer()
    val textColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1.6f)
            .padding(top = 8.dp)
    ) {
        val style = TextStyle(fontSize = 13.sp, color = textColor)
        val labelSpace = 34.dp.toPx()
        val w = r.outerLength.toFloat()
        val h = r.boardWidth.toFloat()
        val scale = min(
            (size.width - 2 * labelSpace) / w,
            (size.height - 2 * labelSpace) / h
        )
        val sw = w * scale
        val sh = h * scale
        val left = (size.width - sw) / 2
        val top = (size.height - sh) / 2
        val inset = ((r.outerLength - r.innerLength) / 2).toFloat() * scale

        // long face on top, short face at bottom
        val p = Path().apply {
            moveTo(left, top)
            lineTo(left + sw, top)
            lineTo(left + sw - inset, top + sh)
            lineTo(left + inset, top + sh)
            close()
        }
        drawPath(p, WOOD_LIGHT)
        drawPath(p, LINE, style = Stroke(width = 2f))

        // board edges (the strip) for reference
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        drawLine(accent, Offset(left, top + sh), Offset(left + sw, top + sh), 1.5f, pathEffect = dash)

        centeredText(tm, fmt(r.outerLength), Offset(left + sw / 2, top - labelSpace / 2), style)
        centeredText(tm, fmt(r.innerLength), Offset(left + sw / 2, top + sh + labelSpace / 2), style)
        // board width on the right
        val wx = left + sw + labelSpace / 2
        drawLine(accent, Offset(left + sw + 6f, top), Offset(left + sw + 6f, top + sh), 1.5f)
        rotatedWidthLabel(tm, fmt(r.boardWidth), Offset(wx, top + sh / 2), style)
        // mitre angle at the left end
        centeredText(
            tm, deg(r.mitreAngle),
            Offset(left + inset + 40.dp.toPx(), top + sh / 2),
            style.copy(fontWeight = FontWeight.Bold)
        )
    }
}

internal fun DrawScope.centeredText(tm: TextMeasurer, text: String, at: Offset, style: TextStyle) {
    val layout = tm.measure(text, style)
    drawText(layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f))
}

internal fun DrawScope.rotatedWidthLabel(tm: TextMeasurer, text: String, at: Offset, style: TextStyle) {
    val layout = tm.measure(text, style)
    drawContext.canvas.save()
    drawContext.transform.rotate(90f, at)
    drawText(layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f))
    drawContext.canvas.restore()
}

@Preview(showBackground = true)
@Composable
fun SegmentCalculatorPreview() {
    WoodSegmentsTheme {
        SegmentCalculatorScreen()
    }
}
