package th.family.slipledger

import android.graphics.Paint
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.*

private fun chartAmount(value: Long): String =
    String.format(Locale.US, if (value % 100L == 0L) "%,.0f" else "%,.2f", BigDecimal.valueOf(value, 2))

private data class FlowPill(val node: MoneyNode, val x: Float, val width: Float, val y: Float)

private fun referenceNodeOrder(graph: MoneyGraph): List<MoneyNode> {
    val names = listOf("You", "Muse", "AI Agent", "Food", "Home", "Fashion", "Other")
    return graph.nodes.sortedWith(compareBy<MoneyNode> { it.stage }.thenBy {
        if (it.stage == 0 || it.stage == 2) names.indexOf(it.name).takeIf { rank -> rank >= 0 } ?: 99 else 0
    })
}

/** The reference's four horizontal bands, kept native and derived from the real ledger. */
@Composable
fun FlowChart(graph: MoneyGraph, selected: MoneyNode?, onSelect: (MoneyNode) -> Unit) {
    val context = LocalContext.current
    val monoFace = remember { ResourcesCompat.getFont(context, R.font.plex_mono) }
    val sansFace = remember { ResourcesCompat.getFont(context, R.font.plex_sans_regular) }
    val theme = LocalAppTheme.current
    val focus by animateFloatAsState(
        if (selected == null) 0f else 1f,
        tween(350, easing = CubicBezierEasing(.25f, .1f, .25f, 1f)),
        label = "Flow focus",
    )
    val pills = remember(graph) {
        (0..3).flatMap { stage ->
            val nodes = referenceNodeOrder(graph).filter { it.stage == stage }
            val sum = nodes.sumOf { n -> abs(graph.paths.filter { n in it.nodes }.sumOf { it.amount }) }.coerceAtLeast(1L)
            val gap = minOf(if (stage == 3) 6f else 5f, 64f / nodes.size.coerceAtLeast(1))
            val room = 328f - gap * (nodes.size - 1).coerceAtLeast(0)
            var x = 17f
            nodes.map { node ->
                val amount = abs(graph.paths.filter { node in it.nodes }.sumOf { it.amount })
                // A small minimum preserves a touchable/readable label even for tiny real amounts.
                val fraction = amount.toFloat() / sum
                val minimum = minOf(38f, room / nodes.size.coerceAtLeast(1))
                val available = (room - minimum * nodes.size).coerceAtLeast(0f)
                val width = minimum + available * fraction
                FlowPill(node, x, width, listOf(16f, 161f, 312f, 370f)[stage]).also { x += width + gap }
            }
        }
    }
    val relevant = remember(graph, selected) { graph.paths.filter { selected == null || selected in it.nodes } }
    val relevantNodes = relevant.flatMap { it.nodes }.toSet()
    val relevantEdges = relevant.flatMap { it.nodes.zipWithNext() }.toSet()
    val amounts = remember(graph) { graph.nodes.associateWith { n -> graph.paths.filter { n in it.nodes }.sumOf { it.amount } } }
    Canvas(
        Modifier.fillMaxWidth().height(416.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color.Black)
            .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(26.dp))
            .semantics {
                contentDescription = "Spending flow: people, cards, categories and shops. Total ${money(graph.total)}"
                customActions = pills.map { pill ->
                    CustomAccessibilityAction(
                        "Focus ${pill.node.name}, ${money(amounts[pill.node] ?: 0)}",
                    ) { onSelect(pill.node); true }
                }
            }
            .pointerInput(pills, selected) {
                detectTapGestures { point ->
                    val unit = size.width / 358f
                    pills.lastOrNull { p ->
                        point.x / unit in p.x..(p.x + p.width) &&
                            point.y / unit in (p.y - 9)..(p.y + 31)
                    }?.let { onSelect(it.node) }
                }
            }
    ) {
        val unit = size.width / 358f
        val byNode = pills.associateBy { it.node }
        val native = drawContext.canvas.nativeCanvas
        native.save()
        native.scale(unit, unit)
        val total = graph.paths.sumOf { abs(it.amount) }.coerceAtLeast(1)
        graph.edges.forEach { edge ->
            val from = byNode[edge.from] ?: return@forEach
            val to = byNode[edge.to] ?: return@forEach
            val on = (edge.from to edge.to) in relevantEdges
            val alpha = if (on) 1f else 1f - .9f * focus
            val x1 = from.x + from.width / 2
            val x2 = to.x + to.width / 2
            val y1 = from.y + 12
            val y2 = to.y
            val stroke = (abs(edge.amount).toFloat() / total * 125f).coerceIn(1.2f, minOf(from.width, to.width))
            val path = android.graphics.Path().apply {
                moveTo(x1, y1)
                cubicTo(x1, y1 + (y2 - y1) * .47f, x2, y2 - (y2 - y1) * .47f, x2, y2)
            }
            if (focus > 0f && on) {
                native.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (if (theme.blue) theme.accent else Color.White).toArgb()
                    this.alpha = (focus * 26).toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = stroke + 16
                })
            }
            native.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = (if (on && selected != null) (if (theme.blue) theme.accent else Color.White) else Color(0xFFBBBBBB)).toArgb()
                this.alpha = (alpha * 150).toInt()
                style = Paint.Style.STROKE
                strokeWidth = stroke
            })
            native.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.White.toArgb()
                this.alpha = (alpha * 140).toInt()
                style = Paint.Style.STROKE
                strokeWidth = .55f
            })
        }
        pills.forEach { p ->
            val on = p.node in relevantNodes
            val opacity = if (on) 1f else 1f - focus * .7f
            val focused = selected != null && on
            val fill = if (focused) {
                if (theme.blue) theme.accent else Color(0xC7F2F2F2)
            } else when (p.node.stage) {
                0 -> if (p.node.name == "You") Color(0xFFB6B6B6) else Color(0xFFDEDEDE)
                1 -> Color(0xFF999999)
                2 -> Color(0xFFBCBCBC)
                else -> Color(0xFFB0B0B0)
            }
            val rect = android.graphics.RectF(p.x, p.y, p.x + p.width, p.y + 12)
            native.drawRoundRect(rect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fill.toArgb()
                alpha = (255 * opacity).toInt()
            })
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansFace
                color = Color(0xFF141414).toArgb()
                alpha = (255 * opacity).toInt()
                textSize = if (p.node.stage == 3) 7.5f else 8.5f
                textAlign = Paint.Align.CENTER
            }
            var label = p.node.name
            while (label.length > 1 && paint.measureText(label) > p.width - 5) label = label.dropLast(1)
            if (label != p.node.name && label.length > 1) label = label.dropLast(1) + "…"
            native.drawText(label, p.x + p.width / 2, p.y + 9, paint)
            paint.typeface = monoFace
            paint.color = Color(0xFFB0B0B0).toArgb()
            paint.textSize = 7.5f
            native.drawText(chartAmount(amounts[p.node] ?: 0L), p.x + p.width / 2, p.y + 25, paint)
        }
        if (graph.paths.isEmpty()) {
            native.drawText("No confirmed spending this month", 179f, 208f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansFace; color = Color(0xFFA8A8A8).toArgb(); textSize = 13f; textAlign = Paint.Align.CENTER
            })
        }
        native.restore()
    }
}

private data class GraphBody(
    val node: MoneyNode,
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var vx: Float = 0f, var vy: Float = 0f, var vz: Float = 0f,
    var sx: Float = 179f, var sy: Float = 172f, var depth: Float = 0f, var factor: Float = 1f,
)

/** Direct translation of repo/graph.html's seeded layout, step() and project(). */
private class ReferenceForceLayout(val graph: MoneyGraph) {
    val bodies = referenceNodeOrder(graph).map { GraphBody(it) }
    val byNode = bodies.associateBy { it.node }
    val edges = graph.edges
    val amounts = graph.nodes.associateWith { n -> graph.paths.filter { n in it.nodes }.sumOf { it.amount } }
    var seed = 3L
    var alpha = 1f
    var yaw = .4f
    var pitch = -.25f
    init { scatter(); project() }

    private fun random(): Float {
        seed = seed * 16807 % 2147483647
        return ((seed - 1).toDouble() / 2147483646).toFloat()
    }
    private fun scatter() {
        bodies.forEach { b ->
            b.x = (random() - .5f) * 220
            b.y = (random() - .5f) * 260
            b.z = (random() - .5f) * 220
            b.vx = 0f; b.vy = 0f; b.vz = 0f
        }
        alpha = 1f
    }
    fun reset() { scatter(); yaw = .4f; pitch = -.25f; project() }
    fun radius(body: GraphBody): Float {
        val amount = amounts[body.node] ?: 0L
        return ((if (body.node.stage == 3) 3f else 5f) +
            sqrt(abs(amount) / 100.0).toFloat() / (if (body.node.stage == 3) 14 else 9)) * body.factor
    }
    fun pick(point: Offset): GraphBody? = bodies.filter {
        hypot(it.sx - point.x, it.sy - point.y) < radius(it) + 10
    }.minByOrNull { hypot(it.sx - point.x, it.sy - point.y) - it.depth * .01f }
    fun step() {
        if (alpha > .021f) {
            for (i in bodies.indices) for (j in i + 1 until bodies.size) {
                val a = bodies[i]; val b = bodies[j]
                val dx = b.x - a.x; val dy = b.y - a.y; val dz = b.z - a.z
                val squared = (dx * dx + dy * dy + dz * dz).let { if (it == 0f) 1f else it }
                val distance = sqrt(squared)
                val force = 1100f / squared * alpha
                a.vx -= dx / distance * force; a.vy -= dy / distance * force; a.vz -= dz / distance * force
                b.vx += dx / distance * force; b.vy += dy / distance * force; b.vz += dz / distance * force
            }
            edges.forEach { e ->
                val a = byNode.getValue(e.from); val b = byNode.getValue(e.to)
                val dx = b.x - a.x; val dy = b.y - a.y; val dz = b.z - a.z
                val distance = sqrt(dx * dx + dy * dy + dz * dz).let { if (it == 0f) 1f else it }
                val rest = if (e.to.stage == 3) 40 else 66
                val force = (distance - rest) * .03f * alpha
                a.vx += dx / distance * force; a.vy += dy / distance * force; a.vz += dz / distance * force
                b.vx -= dx / distance * force; b.vy -= dy / distance * force; b.vz -= dz / distance * force
            }
            bodies.forEach { b ->
                b.vx = (b.vx - b.x * .004f * alpha) * .82f
                b.vy = (b.vy - b.y * .004f * alpha) * .82f
                b.vz = (b.vz - b.z * .004f * alpha) * .82f
                b.x += b.vx; b.y += b.vy; b.z += b.vz
            }
            alpha = max(.02f, alpha * .985f)
        }
    }
    fun project() {
        val scale = min(1f, 132f / (bodies.maxOfOrNull { sqrt(it.x * it.x + it.y * it.y + it.z * it.z) } ?: 1f).coerceAtLeast(1f))
        bodies.forEach { b ->
            val x = (b.x * cos(yaw) - b.z * sin(yaw)) * scale
            val z = (b.x * sin(yaw) + b.z * cos(yaw)) * scale
            val y = b.y * scale * cos(pitch) - z * sin(pitch)
            b.depth = b.y * scale * sin(pitch) + z * cos(pitch)
            b.factor = 480 / (480 + b.depth)
            b.sx = 179 + x * b.factor; b.sy = 172 + y * b.factor
        }
    }
}

/** 360px canvas + overlay controls. The caller supplies the reference 56px Ask footer. */
@Composable
fun ForceGraph(
    graph: MoneyGraph,
    selected: MoneyNode?,
    matchedIds: Set<String>?,
    onSelect: (MoneyNode) -> Unit,
    onReset: () -> Unit = {},
    agentNames: Set<String> = setOf("Muse", "AI Agent"),
) {
    val context = LocalContext.current
    val monoFace = remember { ResourcesCompat.getFont(context, R.font.plex_mono) }
    val sansFace = remember { ResourcesCompat.getFont(context, R.font.plex_sans_regular) }
    val sansMediumFace = remember { ResourcesCompat.getFont(context, R.font.plex_sans_medium) }
    val accent = LocalAppTheme.current.accent
    val renderGraph = remember(graph) {
        val shops = graph.paths.groupBy { it.nodes[3] }.entries.sortedByDescending { abs(it.value.sumOf { p -> p.amount }) }
        if (shops.size <= 60) graph
        else {
            val visible = shops.take(60).map { it.key }.toSet()
            MoneyGraph(graph.paths.map { p ->
                if (p.nodes[3] in visible) p else p.copy(nodes = p.nodes.take(3) + MoneyNode(3, "+${shops.size - 60} shops"))
            })
        }
    }
    val layout = remember(renderGraph) { ReferenceForceLayout(renderGraph) }
    var spinning by rememberSaveable { mutableStateOf(true) }
    var dragging by remember { mutableStateOf(false) }
    var resetGeneration by remember { mutableIntStateOf(0) }
    var frame by remember { mutableIntStateOf(0) }
    val reducedMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(matchedIds) { if (matchedIds != null) spinning = false }
    LaunchedEffect(reducedMotion) { if (reducedMotion) spinning = false }
    LaunchedEffect(layout, lifecycle, spinning, reducedMotion, resetGeneration) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                withFrameNanos {
                    layout.step()
                    if (spinning && !dragging && !reducedMotion) layout.yaw += .004f
                    layout.project()
                    frame++
                }
                if ((!spinning || reducedMotion) && layout.alpha <= .021f && !dragging) break
            }
        }
    }
    val queryPaths = remember(renderGraph, matchedIds) {
        if (matchedIds == null) emptyList() else renderGraph.paths.filter { it.entryIds.any(matchedIds::contains) }
    }
    val answerEdges = queryPaths.flatMap { it.nodes.zipWithNext() }.toSet()
    val answerNodes = queryPaths.flatMap { it.nodes }.toSet()
    val adjacent = remember(renderGraph, selected) {
        if (selected == null) emptySet() else setOf(selected) + renderGraph.edges.flatMap {
            when (selected) { it.from -> listOf(it.to); it.to -> listOf(it.from); else -> emptyList() }
        }
    }
    Box(Modifier.fillMaxWidth().height(360.dp).background(Color(0xFF0B0B0B))) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "3D spending graph. Drag to rotate. ${if (spinning) "Spinning" else "Spin paused"}."
                    customActions = renderGraph.nodes.map { n ->
                        CustomAccessibilityAction("Focus ${n.name}, ${money(layout.amounts[n] ?: 0)}") { onSelect(n); true }
                    }
                }
                .pointerInput(layout) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val unit = size.width / 358f
                        val hit = layout.pick(down.position / unit)
                        var previous = down.position
                        var moved = false
                        dragging = true
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val delta = change.position - previous
                            if ((change.position - down.position).getDistance() / unit > 5f) moved = true
                            if (moved) {
                                layout.yaw += delta.x / unit * .012f
                                layout.pitch = (layout.pitch + delta.y / unit * .012f).coerceIn(-1.3f, 1.3f)
                                layout.project(); frame++
                                change.consume()
                            }
                            previous = change.position
                        } while (event.changes.any { it.id == down.id && it.pressed })
                        dragging = false
                        if (!moved) {
                            hit?.let { currentOnSelect(it.node) }
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_VARIABLE") val redraw = frame
            val unit = size.width / 358f
            val native = drawContext.canvas.nativeCanvas
            native.save(); native.scale(unit, unit)
            val highlighting = selected != null || matchedIds != null
            val near = if (matchedIds != null) answerNodes else adjacent
            fun depth(b: GraphBody) = (1.05f - b.depth / 380).coerceIn(.35f, 1f)
            fun edgeOn(e: MoneyEdge) = if (matchedIds != null) (e.from to e.to) in answerEdges else selected == e.from || selected == e.to
            layout.edges.forEach { e ->
                val a = layout.byNode.getValue(e.from); val b = layout.byNode.getValue(e.to)
                val on = highlighting && edgeOn(e)
                val fade = (depth(a) + depth(b)) / 2
                native.drawLine(a.sx, a.sy, b.sx, b.sy, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (if (on) accent else Color.White).toArgb()
                    alpha = ((if (on) .8f else if (highlighting) .06f else .18f) * fade * 255).toInt()
                    strokeWidth = if (on) 1.4f else .8f
                })
            }
            if (highlighting) layout.edges.filter(::edgeOn).forEach { e ->
                val a = layout.byNode.getValue(e.from); val b = layout.byNode.getValue(e.to)
                val x = (a.sx + b.sx) / 2; val y = (a.sy + b.sy) / 2
                val value = if (matchedIds == null) e.amount else queryPaths.filter {
                    (e.from to e.to) in it.nodes.zipWithNext()
                }.sumOf { it.amount }
                val text = chartAmount(value)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoFace; textSize = 9f; textAlign = Paint.Align.CENTER }
                val width = paint.measureText(text) + 10
                paint.color = accent.toArgb()
                native.drawRoundRect(x - width / 2, y - 7, x + width / 2, y + 7, 7f, 7f, paint)
                paint.color = Color.Black.toArgb(); native.drawText(text, x, y + 3, paint)
            }
            layout.bodies.sortedByDescending { it.depth }.forEach { b ->
                val on = !highlighting || b.node in near
                val isSelected = matchedIds == null && selected == b.node
                val amount = layout.amounts[b.node] ?: 0L
                val radius = layout.radius(b)
                val alpha = ((if (on) 1f else .18f) * depth(b) * 255).toInt()
                val isAgent = b.node.stage == 0 && b.node.name in agentNames
                val color = when {
                    isAgent -> accent
                    b.node.stage == 0 -> Color(0xFFF4F4F4)
                    b.node.stage == 1 -> Color(0xFF111111)
                    b.node.stage == 2 -> Color(0xFF8D8D8D)
                    else -> Color(0xFF5E5E5E)
                }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toArgb(); this.alpha = alpha }
                if (b.node.stage == 1) {
                    native.drawRect(b.sx - radius, b.sy - radius * .7f, b.sx + radius, b.sy + radius * .7f, paint)
                    paint.color = Color(0xFFA8A8A8).toArgb(); paint.alpha = alpha; paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f
                    native.drawRect(b.sx - radius, b.sy - radius * .7f, b.sx + radius, b.sy + radius * .7f, paint)
                } else native.drawCircle(b.sx, b.sy, radius, paint)
                if (isSelected) {
                    paint.color = accent.toArgb(); paint.alpha = alpha; paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.2f
                    native.drawCircle(b.sx, b.sy, radius + 5, paint)
                }
                if (b.node.stage != 3 || (highlighting && on) || isSelected) {
                    paint.style = Paint.Style.FILL
                    paint.typeface = if (b.node.stage == 3) sansFace else sansMediumFace
                    paint.textSize = if (b.node.stage == 3) 9f else 11f
                    paint.textAlign = Paint.Align.CENTER
                    paint.color = (if (!on) Color(0xFF555555) else if (b.node.stage == 3) Color(0xFFA8A8A8) else Color(0xFFE8E8E8)).toArgb()
                    paint.alpha = alpha
                    native.drawText(b.node.name, b.sx, b.sy + radius + 12, paint)
                    if (on) {
                        paint.typeface = monoFace; paint.textSize = 9f
                        paint.color = (if (isAgent) accent else Color(0xFF8D8D8D)).toArgb(); paint.alpha = alpha
                        native.drawText(chartAmount(amount), b.sx, b.sy + radius + 23, paint)
                    }
                }
            }
            if (graph.paths.isEmpty()) native.drawText("No confirmed spending this month", 179f, 172f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansFace; color = Color(0xFFA8A8A8).toArgb(); textSize = 13f; textAlign = Paint.Align.CENTER
            })
            native.restore()
        }
        Row(Modifier.align(Alignment.TopEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GraphControl(if (spinning) "Spinning" else "Spin", spinning) { spinning = !spinning }
            GraphControl("Reset", false) { layout.reset(); resetGeneration++; frame++; onReset() }
        }
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("AI agent", "You", "Card", "Category", "Shop").forEachIndexed { index, label ->
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(9.dp)) {
                        val color = listOf(accent, Color(0xFFF4F4F4), Color(0xFF8A8A8A), Color(0xFF8D8D8D), Color(0xFF5E5E5E))[index]
                        if (index == 2) drawRoundRect(color, cornerRadius = CornerRadius(2.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                        else drawCircle(color, if (index == 4) 3.dp.toPx() else size.width / 2)
                    }
                    Text(label, color = Color(0xFF8A8A8A), fontFamily = mono, fontSize = 9.5.sp, lineHeight = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun GraphControl(label: String, active: Boolean, action: () -> Unit) {
    val accent = LocalAppTheme.current.accent
    Box(
        Modifier.height(30.dp).clip(RoundedCornerShape(15.dp))
            .background(if (active) accent else if (label == "Reset") Color.White.copy(alpha = .06f) else Color(0xFF0F0F0F))
            .border(1.dp, if (active) accent else if (label == "Reset") Color.White.copy(alpha = .18f) else Color(0xFF333333), RoundedCornerShape(15.dp))
            .clickable(onClick = action).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontFamily = sans, fontSize = 11.sp, color = if (active) Color.Black else Color(0xFFF4F4F4)) }
}
