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

@Composable
fun FlowChart(graph: MoneyGraph, selected: MoneyNode?, onSelect: (MoneyNode) -> Unit) {
    val context = LocalContext.current
    val monoFace = remember { ResourcesCompat.getFont(context, R.font.plex_mono) }
    val accent = LocalAppTheme.current.accent
    val stages =
        (0..3).map { stage ->
            graph.nodes
                .filter { it.stage == stage }
                .sortedByDescending { node ->
                    abs(graph.paths.filter { node in it.nodes }.sumOf { it.amount })
                }
        }
    val height = (260 + stages.maxOfOrNull { it.size }.orEmptySize() * 16).coerceIn(320, 1000)
    Glass {
        Text("Person → Account → Category → Shop", fontSize = 11.sp, color = Color.LightGray)
        Canvas(
            Modifier.fillMaxWidth()
                .height(height.dp)
                .semantics { contentDescription = "Money flows from your transactions" }
                .pointerInput(graph, selected) {
                    detectTapGestures { point ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        stages.forEachIndexed { stage, nodes ->
                            nodes.forEachIndexed { i, node ->
                                val at =
                                    Offset(
                                        w * (.1f + stage * .8f / 3),
                                        h * (i + 1) / (nodes.size + 1),
                                    )
                                if ((at - point).getDistance() < 28.dp.toPx()) onSelect(node)
                            }
                        }
                    }
                }
        ) {
            fun position(node: MoneyNode): Offset {
                val nodes = stages[node.stage]
                return Offset(
                    size.width * (.1f + node.stage * .8f / 3),
                    size.height * (nodes.indexOf(node) + 1) / (nodes.size + 1),
                )
            }
            val relevant = graph.paths.filter { selected == null || selected in it.nodes }
            val relevantEdges = relevant.flatMap { it.nodes.zipWithNext() }.toSet()
            val total = graph.paths.sumOf { abs(it.amount) }.coerceAtLeast(1)
            graph.edges.forEach { edge ->
                val a = position(edge.from)
                val b = position(edge.to)
                val mid = (a.x + b.x) / 2
                val path =
                    Path().apply {
                        moveTo(a.x, a.y)
                        cubicTo(mid, a.y, mid, b.y, b.x, b.y)
                    }
                val on = selected == null || (edge.from to edge.to) in relevantEdges
                drawPath(
                    path,
                    if (on) accent.copy(alpha = .35f) else Color.White.copy(alpha = .04f),
                    style = Stroke((2 + abs(edge.amount).toFloat() / total * 35).dp.toPx()),
                )
            }
            val relevantNodes = relevant.flatMap { it.nodes }.toSet()
            stages.forEach { nodes ->
                nodes.forEach { node ->
                    val at = position(node)
                    val on = selected == null || node in relevantNodes
                    drawRoundRect(
                        if (node == selected) accent
                        else Color(0xFF333638).copy(alpha = if (on) 1f else .3f),
                        at - Offset(30.dp.toPx(), 12.dp.toPx()),
                        Size(60.dp.toPx(), 24.dp.toPx()),
                        androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                    )
                    val paint =
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            this.typeface = monoFace
                            color =
                                if (node == selected) android.graphics.Color.BLACK
                                else android.graphics.Color.WHITE
                            textAlign = Paint.Align.CENTER
                            textSize = 9.sp.toPx()
                            alpha = if (on) 255 else 65
                        }
                    drawContext.canvas.nativeCanvas.drawText(
                        node.name.take(11),
                        at.x,
                        at.y + 3.dp.toPx(),
                        paint,
                    )
                }
            }
        }
    }
}

private fun Int?.orEmptySize() = this ?: 0

private data class Body(
    val node: MoneyNode,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var sx: Float = 0f,
    var sy: Float = 0f,
    var depth: Float = 0f,
    var factor: Float = 1f,
)

private class ForceLayout(val graph: MoneyGraph) {
    val bodies =
        graph.nodes.mapIndexed { i, node ->
            val random = kotlin.random.Random(node.key.hashCode())
            Body(
                node,
                (random.nextFloat() - .5f) * 220,
                (random.nextFloat() - .5f) * 260,
                (random.nextFloat() - .5f) * 220,
            )
        }
    val byNode = bodies.associateBy { it.node }
    var alpha = 1f
    var yaw = .4f
    var pitch = -.25f

    fun reset() {
        val fresh = ForceLayout(graph)
        bodies.zip(fresh.bodies).forEach { (old, new) ->
            old.x = new.x
            old.y = new.y
            old.z = new.z
            old.vx = 0f
            old.vy = 0f
            old.vz = 0f
        }
        alpha = 1f
        yaw = .4f
        pitch = -.25f
    }

    fun step() {
        if (alpha > .021f) {
            for (i in bodies.indices) for (j in i + 1 until bodies.size) {
                val a = bodies[i]
                val b = bodies[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dz = b.z - a.z
                val d2 = (dx * dx + dy * dy + dz * dz).coerceAtLeast(1f)
                val d = sqrt(d2)
                val f = 1100f / d2 * alpha
                a.vx -= dx / d * f
                a.vy -= dy / d * f
                a.vz -= dz / d * f
                b.vx += dx / d * f
                b.vy += dy / d * f
                b.vz += dz / d * f
            }
            graph.edges.forEach { edge ->
                val a = byNode[edge.from] ?: return@forEach
                val b = byNode[edge.to] ?: return@forEach
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dz = b.z - a.z
                val d = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1f)
                val length = if (edge.to.stage == 3) 40 else 66
                val f = (d - length) * .03f * alpha
                a.vx += dx / d * f
                a.vy += dy / d * f
                a.vz += dz / d * f
                b.vx -= dx / d * f
                b.vy -= dy / d * f
                b.vz -= dz / d * f
            }
            bodies.forEach { b ->
                b.vx = (b.vx - b.x * .004f * alpha) * .82f
                b.vy = (b.vy - b.y * .004f * alpha) * .82f
                b.vz = (b.vz - b.z * .004f * alpha) * .82f
                b.x += b.vx
                b.y += b.vy
                b.z += b.vz
            }
            alpha = (alpha * .985f).coerceAtLeast(.02f)
        }
        val scale =
            min(
                1f,
                132f /
                    (bodies.maxOfOrNull { sqrt(it.x * it.x + it.y * it.y + it.z * it.z) } ?: 1f)
                        .coerceAtLeast(1f),
            )
        bodies.forEach { b ->
            val x = (b.x * cos(yaw) - b.z * sin(yaw)) * scale
            val z = (b.x * sin(yaw) + b.z * cos(yaw)) * scale
            val y = b.y * scale * cos(pitch) - z * sin(pitch)
            val depth = b.y * scale * sin(pitch) + z * cos(pitch)
            val f = 480 / (480 + depth)
            b.sx = 179 + x * f
            b.sy = 172 + y * f
            b.depth = depth
            b.factor = f
        }
    }
}

@Composable
fun ForceGraph(
    graph: MoneyGraph,
    selected: MoneyNode?,
    matchedIds: Set<String>?,
    onSelect: (MoneyNode) -> Unit,
) {
    val context = LocalContext.current
    val monoFace = remember { ResourcesCompat.getFont(context, R.font.plex_mono) }
    val accent = LocalAppTheme.current.accent
    // Group long tails into one node so the force calculation stays bounded on a phone.
    val merchants =
        graph.paths
            .groupBy { it.nodes[3] }
            .entries
            .sortedByDescending { abs(it.value.sumOf { p -> p.amount }) }
    val visible = merchants.take(60).map { it.key }.toSet()
    val renderGraph =
        remember(graph) {
            if (merchants.size <= 60) graph
            else
                MoneyGraph(
                    graph.paths.map { p ->
                        if (p.nodes[3] in visible) p
                        else
                            p.copy(
                                nodes =
                                    p.nodes.take(3) +
                                        MoneyNode(3, "${merchants.size-60} other shops")
                            )
                    }
                )
        }
    val layout = remember(renderGraph) { ForceLayout(renderGraph) }
    var spinning by rememberSaveable { mutableStateOf(true) }
    var frame by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(layout, lifecycle, spinning) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                withFrameNanos {
                    if (spinning && !dragging) layout.yaw += .004f
                    layout.step()
                    frame++
                }
            }
        }
    }
    Glass {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            FilterChip(
                selected = spinning,
                onClick = { spinning = !spinning },
                label = { Text(if (spinning) "Spinning" else "Paused") },
            )
            TextButton(onClick = { layout.reset() }) { Text("Reset") }
        }
        Canvas(
            Modifier.fillMaxWidth()
                .aspectRatio(1f)
                .semantics {
                    contentDescription =
                        "3D force graph. Drag to rotate and tap a node to follow its paths."
                }
                .pointerInput(layout) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, drag ->
                        change.consume()
                        layout.yaw += drag.x / size.width * 4
                        layout.pitch =
                            (layout.pitch + drag.y / size.height * 4).coerceIn(-1.4f, 1.4f)
                    }
                }
                .pointerInput(layout, selected) {
                    detectTapGestures { point ->
                        val x = point.x / size.width * 358
                        val y = point.y / size.height * 360
                        layout.bodies
                            .minByOrNull { hypot(it.sx - x, it.sy - y) }
                            ?.takeIf { hypot(it.sx - x, it.sy - y) < 24 }
                            ?.let { onSelect(it.node) }
                    }
                }
        ) {
            val redraw = frame
            val scale = size.width / 358
            val relevant =
                if (matchedIds != null)
                    renderGraph.paths.filter { it.entryIds.any { id -> id in matchedIds } }
                else renderGraph.paths.filter { selected == null || selected in it.nodes }
            val keys = relevant.flatMap { it.nodes.zipWithNext() }.toSet()
            val nodes = relevant.flatMap { it.nodes }.toSet()
            val highlighting = selected != null || matchedIds != null
            renderGraph.edges.forEach { edge ->
                val a = layout.byNode[edge.from] ?: return@forEach
                val b = layout.byNode[edge.to] ?: return@forEach
                val on = !highlighting || (edge.from to edge.to) in keys
                drawLine(
                    if (on && highlighting) accent.copy(alpha = .8f)
                    else Color.White.copy(alpha = if (on) .2f else .04f),
                    Offset(a.sx * scale, a.sy * scale),
                    Offset(b.sx * scale, b.sy * scale),
                    if (on && highlighting) 1.5.dp.toPx() else .8.dp.toPx(),
                )
                if (highlighting && on) {
                    val x = (a.sx + b.sx) / 2 * scale
                    val y = (a.sy + b.sy) / 2 * scale
                    drawContext.canvas.nativeCanvas.drawText(
                        money(edge.amount),
                        x,
                        y,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            this.typeface = monoFace
                            color = accent.toArgb()
                            textAlign = Paint.Align.CENTER
                            textSize = 8.sp.toPx()
                        },
                    )
                }
            }
            layout.bodies
                .sortedByDescending { it.depth }
                .forEach { body ->
                    val on = !highlighting || body.node in nodes
                    val amount =
                        renderGraph.paths.filter { body.node in it.nodes }.sumOf { it.amount }
                    val radius =
                        ((if (body.node.stage == 3) 3 else 5) +
                                sqrt(abs(amount) / 100.0).toFloat() /
                                    if (body.node.stage == 3) 14 else 9)
                            .coerceIn(4f, 18f) * body.factor * scale
                    val pos = Offset(body.sx * scale, body.sy * scale)
                    val color =
                        when (body.node.stage) {
                            0 -> if (body.node.name == "You") Color.White else accent
                            1 -> Color(0xFF161616)
                            2 -> Color(0xFF999999)
                            else -> Color(0xFF5E5E5E)
                        }
                    if (body.node.stage == 1) {
                        drawRect(
                            color.copy(alpha = if (on) 1f else .2f),
                            pos - Offset(radius, radius * .7f),
                            Size(radius * 2, radius * 1.4f),
                        )
                        drawRect(
                            Color.LightGray.copy(alpha = if (on) 1f else .2f),
                            pos - Offset(radius, radius * .7f),
                            Size(radius * 2, radius * 1.4f),
                            style = Stroke(1.dp.toPx()),
                        )
                    } else drawCircle(color.copy(alpha = if (on) 1f else .2f), radius, pos)
                    if (selected == body.node)
                        drawCircle(accent, radius + 5 * scale, pos, style = Stroke(1.dp.toPx()))
                    if (body.node.stage != 3 || (highlighting && on))
                        drawContext.canvas.nativeCanvas.drawText(
                            body.node.name.take(16),
                            pos.x,
                            pos.y + radius + 12 * scale,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                this.typeface = monoFace
                                this.color = android.graphics.Color.WHITE
                                textAlign = Paint.Align.CENTER
                                textSize = 10.sp.toPx()
                                alpha = if (on) 255 else 45
                            },
                        )
                }
        }
        Text(
            "● AI agent   ● You   □ Account   ● Category   ● Shop",
            fontSize = 9.sp,
            color = Color.Gray,
        )
        if (merchants.size > 60)
            Text(
                "Smaller shops are grouped. Search a shop name to inspect its transactions.",
                fontSize = 10.sp,
            )
    }
}
