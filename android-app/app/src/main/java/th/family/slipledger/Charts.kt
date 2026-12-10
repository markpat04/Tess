package th.family.slipledger

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.*

@Composable
fun WheelDashboard(
    graph: MoneyGraph,
    state: LedgerState,
    selected: MoneyNode?,
    aiOnly: Boolean,
    onSelect: (MoneyNode) -> Unit,
    onCenter: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val monoFace = remember { ResourcesCompat.getFont(context, R.font.plex_mono) }
    val numberFace = remember { ResourcesCompat.getFont(context, R.font.instrument_serif) }
    val groups =
        listOf(2, 1, 0).map { stage ->
            graph.paths
                .groupBy { it.nodes[stage] }
                .map { (node, paths) -> node to paths.sumOf { it.amount } }
        }
    val related =
        graph.paths.filter { selected == null || selected in it.nodes }.flatMap { it.nodes }.toSet()
    val total = graph.total
    val ai = graph.paths.filter { it.nodes[0].name in state.agentNames() }.sumOf { it.amount }
    val selectedTotal =
        graph.paths.filter { selected == null || selected in it.nodes }.sumOf { it.amount }
    Canvas(
        Modifier.fillMaxWidth()
            .aspectRatio(1f)
            .semantics {
                contentDescription =
                    "Spending wheel: categories, accounts and people. Total ${money(total)}"
            }
            .pointerInput(groups, selected) {
                detectTapGestures { p ->
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val unit = min(size.width, size.height) / 390f
                    val d = (p - c).getDistance() / unit
                    if (d < 47) onCenter()
                    else {
                        val ring =
                            when {
                                d < 73 -> 2
                                d < 100 -> 1
                                d < 170 -> 0
                                else -> -1
                            }
                        if (ring >= 0) {
                            val angle =
                                ((atan2(p.y - c.y, p.x - c.x) * 180 / PI + 450) % 360).toFloat()
                            val weights = groups[ring]
                            val sum = weights.sumOf { abs(it.second) }
                            var end = 0f
                            for ((node, value) in weights) {
                                end += if (sum == 0L) 0f else abs(value).toFloat() / sum * 360
                                if (angle <= end) {
                                    onSelect(node)
                                    break
                                }
                            }
                        }
                    }
                }
            }
    ) {
        val scale = min(size.width, size.height) / 390f
        val radii = listOf(137f, 86f, 60f).map { it * scale }
        val widths = listOf(66f, 26f, 24f).map { it * scale }
        val center = Offset(size.width / 2, size.height / 2)
        val native = drawContext.canvas.nativeCanvas
        groups.forEachIndexed { ring, items ->
            val radius = radii[ring]
            drawCircle(
                Color.Black.copy(alpha = .14f),
                radius + widths[ring] / 2 + 2 * scale,
                center + Offset(0f, 5 * scale),
            )
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFCACACA), Color(0xFF8C8C8C))),
                radius + widths[ring] / 2,
                center,
            )
            drawArc(
                Brush.linearGradient(listOf(Color(0xFFD0D0D0), Color(0xFF9C9C9C))),
                -90f,
                360f,
                false,
                center - Offset(radius, radius),
                Size(radius * 2, radius * 2),
                style = Stroke(widths[ring]),
            )
            val sum = items.sumOf { abs(it.second) }
            var angle = -90f
            items.forEachIndexed { index, (node, amount) ->
                val sweep = if (sum == 0L) 0f else abs(amount).toFloat() / sum * 360
                val visible = selected == null || node in related
                val isAgent = node.stage == 0 && node.name in state.agentNames()
                val fill =
                    if (isAgent) theme.accent
                    else if (ring == 0) Color(0xFFB9B9B9) else Color(0xFFCECECE)
                drawArc(
                    fill.copy(alpha = if (visible) 1f else .15f),
                    angle + 1f,
                    (sweep - 2f).coerceAtLeast(0f),
                    false,
                    center - Offset(radius, radius),
                    Size(radius * 2, radius * 2),
                    style = Stroke(widths[ring] - 1 * scale),
                )
                if (sweep > 14) {
                    val a = (angle + sweep / 2) * PI / 180
                    val labelRadius = if (ring == 0) radius + 47 * scale else radius
                    val at =
                        center +
                            Offset(cos(a).toFloat() * labelRadius, sin(a).toFloat() * labelRadius)
                    val label =
                        when {
                            ring == 0 ->
                                node.name.take(9) +
                                    " " +
                                    (abs(amount).toDouble() / sum * 100).roundToInt() +
                                    "%"
                            ring == 1 ->
                                state.cards
                                    .firstOrNull { it.name == node.name }
                                    ?.last4
                                    ?.takeIf { it.isNotEmpty() }
                                    ?.let { "••$it" } ?: node.name.take(9)
                            else -> node.name.take(9)
                        }
                    val paint =
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            this.typeface = monoFace
                            color = android.graphics.Color.rgb(25, 25, 25)
                            textSize = (if (ring == 0) 10 else 8) * scale
                            textAlign = Paint.Align.CENTER
                            alpha = if (visible) 255 else 45
                        }
                    if (ring == 0) {
                        val width = paint.measureText(label) + 14 * scale
                        val rect =
                            android.graphics.RectF(
                                at.x - width / 2,
                                at.y - 10 * scale,
                                at.x + width / 2,
                                at.y + 6 * scale,
                            )
                        native.drawRoundRect(
                            rect,
                            8 * scale,
                            8 * scale,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                this.typeface = monoFace
                                color = android.graphics.Color.LTGRAY
                            },
                        )
                    }
                    native.drawText(label, at.x, at.y + 2 * scale, paint)
                }
                angle += sweep
            }
        }
        drawCircle(Color(0xFF8B8B8B), 45 * scale, center)
        drawCircle(Color.White.copy(alpha = .4f), 45 * scale, center, style = Stroke(scale))
        val label =
            if (selected != null) selected.name.take(14) else if (aiOnly) "AI PAID" else "TOTAL"
        native.drawText(
            label,
            center.x,
            center.y - 19 * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = monoFace
                color = android.graphics.Color.BLACK
                textAlign = Paint.Align.CENTER
                textSize = 9 * scale
            },
        )
        val shown = if (selected != null) selectedTotal else if (aiOnly) ai else total
        val numberText = "%,.2f".format(java.util.Locale.US, java.math.BigDecimal.valueOf(shown, 2))
        val numberPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = numberFace
                color = android.graphics.Color.BLACK
                textAlign = Paint.Align.CENTER
                textSize = 30 * scale
            }
        val naturalWidth = numberPaint.measureText(numberText).coerceAtLeast(1f)
        numberPaint.textSize *= minOf(1f, 84 * scale / naturalWidth)
        native.drawText(numberText, center.x, center.y + 8 * scale, numberPaint)
        val pct = if (total > 0) (ai.toDouble() / total * 100).roundToInt() else 0
        native.drawText(
            "AI paid $pct%",
            center.x,
            center.y + 23 * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = monoFace
                color = android.graphics.Color.BLACK
                textAlign = Paint.Align.CENTER
                textSize = 8 * scale
            },
        )
    }
}
