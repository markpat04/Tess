package th.family.slipledger

import th.family.slipledger.designsystem.*
import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.core.content.res.ResourcesCompat
import kotlin.math.*

fun compactMoney(value: Long): String =
    java.text
        .DecimalFormat(
            if (value % 100L == 0L) "#,##0" else "#,##0.00",
            java.text.DecimalFormatSymbols(java.util.Locale.US),
        )
        .format(java.math.BigDecimal.valueOf(value, 2))

/** Explicit vector paths keep icons independent of platform emoji and symbol fonts. */
@Composable
fun ReferenceIcon(name: String, color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val unit = size.width / 24f
        fun path(block: Path.() -> Unit) =
            drawPath(
                Path().apply(block),
                color,
                style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        with(drawContext.canvas) {
            save()
            scale(unit, unit)
            when (name) {
                "home",
                "Home" ->
                    path {
                        moveTo(3f, 10f)
                        lineTo(12f, 3f)
                        lineTo(21f, 10f)
                        lineTo(21f, 21f)
                        lineTo(15f, 21f)
                        lineTo(15f, 14f)
                        lineTo(9f, 14f)
                        lineTo(9f, 21f)
                        lineTo(3f, 21f)
                        close()
                    }
                "Flow" ->
                    path {
                        moveTo(3f, 5f)
                        cubicTo(11f, 5f, 13f, 19f, 21f, 19f)
                        moveTo(3f, 19f)
                        cubicTo(11f, 19f, 13f, 5f, 21f, 5f)
                        moveTo(3f, 12f)
                        lineTo(21f, 12f)
                    }
                "Settings" -> {
                    drawCircle(color, 4f, Offset(12f, 12f), style = Stroke(1.7f))
                    for (i in 0..7) {
                        val a = i * PI / 4
                        drawLine(
                            color,
                            Offset(12 + 7 * cos(a).toFloat(), 12 + 7 * sin(a).toFloat()),
                            Offset(12 + 10 * cos(a).toFloat(), 12 + 10 * sin(a).toFloat()),
                            1.7f,
                            StrokeCap.Round,
                        )
                    }
                }
                "theme" -> {
                    drawCircle(color, 8f, Offset(12f, 12f), style = Stroke(1.7f))
                    drawArc(
                        color,
                        -90f,
                        180f,
                        true,
                        Offset(4f, 4f),
                        androidx.compose.ui.geometry.Size(16f, 16f),
                    )
                }
                "plus" -> {
                    drawLine(color, Offset(12f, 4f), Offset(12f, 20f), 2f, StrokeCap.Round)
                    drawLine(color, Offset(4f, 12f), Offset(20f, 12f), 2f, StrokeCap.Round)
                }
                "bell" -> {
                    path {
                        moveTo(6f, 17f)
                        lineTo(6f, 10f)
                        cubicTo(6f, 2f, 18f, 2f, 18f, 10f)
                        lineTo(18f, 17f)
                        lineTo(20f, 19f)
                        lineTo(4f, 19f)
                        close()
                    }
                    drawArc(
                        color,
                        10f,
                        160f,
                        false,
                        Offset(10f, 19f),
                        androidx.compose.ui.geometry.Size(4f, 3f),
                        style = Stroke(1.5f),
                    )
                }
                "Food" -> {
                    path {
                        moveTo(5f, 10f)
                        lineTo(7f, 20f)
                        lineTo(18f, 20f)
                        lineTo(20f, 10f)
                        close()
                        moveTo(13f, 10f)
                        lineTo(16f, 3f)
                    }
                }
                "Fashion" ->
                    path {
                        moveTo(7f, 5f)
                        lineTo(3f, 8f)
                        lineTo(5f, 12f)
                        lineTo(8f, 11f)
                        lineTo(8f, 21f)
                        lineTo(17f, 21f)
                        lineTo(17f, 11f)
                        lineTo(20f, 12f)
                        lineTo(22f, 8f)
                        lineTo(18f, 5f)
                        cubicTo(15f, 9f, 10f, 9f, 7f, 5f)
                        close()
                    }
                else -> repeat(3) { drawCircle(color, 1.5f, Offset(6f + 6f * it, 12f)) }
            }
            restore()
        }
    }
}

@Composable
fun ReferenceCircle(
    name: String,
    description: String,
    ink: Color,
    badge: Boolean = false,
    onClick: () -> Unit,
) {
    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier.pressMotion(press)
            .size(34.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(if (ink == Color.White) .16f else .62f),
                        Color.White.copy(if (ink == Color.White) .05f else .22f),
                    )
                )
            )
            .border(1.dp, Color.White.copy(if (ink == Color.White) .32f else .75f), CircleShape)
            .clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        ReferenceIcon(name, ink, Modifier.size(16.dp))
        if (badge)
            Box(
                Modifier.align(Alignment.TopEnd)
                    .offset((-5).dp, 6.dp)
                    .size(7.dp)
                    .background(Color(0xFFFF735F), CircleShape)
                    .border(1.2.dp, Color(0xFFEBEBEB), CircleShape)
            )
    }
}

@Composable
fun ReferenceNav(page: Int, onPage: (Int) -> Unit) {
    val theme = LocalAppTheme.current
    val barHeight =
        maxOf(62f, 39f + 12f * androidx.compose.ui.platform.LocalDensity.current.fontScale).dp
    Row(
        Modifier.width(354.dp)
            .height(barHeight)
            .clip(RoundedCornerShape(31.dp))
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(.22f), Color.White.copy(.06f)))
            )
            .border(1.dp, Color.White.copy(.35f), RoundedCornerShape(31.dp))
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("Home", "Flow", "Settings").forEachIndexed { i, label ->
            val target = listOf(0, 1, 4)[i]
            val active = page == target || (i == 1 && page == 2)
            val ink = if (active) Color.White else theme.inkAt(790f)
            Box(
                Modifier.weight(if (active) 1.6f else 1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (active) Color(0xFF141414) else Color.Transparent)
                    .clickable { onPage(target) }
                    .semantics { contentDescription = "$label tab" },
                contentAlignment = Alignment.Center,
            ) {
                if (active)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        ReferenceIcon(label, theme.accent, Modifier.size(22.dp))
                        Text(
                            label,
                            fontFamily = sans,
                            fontSize = 15.sp,
                            lineHeight = 18.sp,
                            color = ink,
                        )
                    }
                else
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        ReferenceIcon(label, ink, Modifier.size(22.dp))
                        Text(
                            label,
                            fontFamily = sans,
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            color = ink,
                        )
                    }
            }
        }
    }
}

/**
 * Native, data-driven reconstruction of the exported source wheel, never an image of demo balances.
 */
@Composable
fun ReferenceWheel(
    graph: MoneyGraph,
    state: LedgerState,
    selected: MoneyNode?,
    aiOnly: Boolean,
    onSelect: (MoneyNode) -> Unit,
    onCenter: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val face = remember { ResourcesCompat.getFont(context, th.family.slipledger.designsystem.R.font.blinker_semibold) }
    val digit = remember { ResourcesCompat.getFont(context, th.family.slipledger.designsystem.R.font.bitcount_single) }
    val allGroups =
        listOf(2, 1, 0).map { stage ->
            graph.paths
                .groupBy { it.nodes[stage] }
                .map { (node, paths) -> node to paths.sumOf { it.amount } }
                .let { g ->
                    if (stage == 2)
                        g.sortedBy {
                            listOf("Home", "Fashion", "Food", "Other").indexOf(it.first.name)
                        }
                    else g
                }
        }
    val related =
        graph.paths.filter { selected == null || selected in it.nodes }.flatMap { it.nodes }.toSet()
    val visuals = allGroups.mapIndexed { ring, items ->
        items.associate { (node, _) ->
            val active =
                selected == node ||
                    (selected == null && node.stage == 0 && node.name in state.agentNames())
            val color by
                animateColorAsState(
                    if (active) theme.accent
                    else
                        when (ring) {
                            0 -> Color(0x238F8F8F)
                            1 -> Color(0x81EEEEEE)
                            else -> Color(0x64B4B4B4)
                        },
                    tween(280, easing = ReferenceMotion.ease),
                    label = "stateColor",
                )
            val alpha by
                animateFloatAsState(
                    if (selected != null && node !in related) .28f else 1f,
                    tween(280, easing = ReferenceMotion.ease),
                    label = "stateFade",
                )
            node to (color to alpha)
        }
    }
    val haptics = rememberMotionHaptics()
    var pulse by remember { mutableStateOf<Offset?>(null) }
    val pulseProgress = remember { Animatable(1f) }
    LaunchedEffect(pulse) {
        if (pulse != null) {
            pulseProgress.snapTo(0f)
            pulseProgress.animateTo(1f, tween(500, easing = CubicBezierEasing(0f, 0f, .58f, 1f)))
            pulse = null
        }
    }
    Box(Modifier.size(390.dp, 344.dp)) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Spending wheel. Total ${money(graph.total)}"
                    stateDescription =
                        "AI paid ${money(graph.paths.filter { it.nodes[0].name in state.agentNames() }.sumOf { it.amount })}"
                    customActions =
                        allGroups.flatten().map { (node, value) ->
                            CustomAccessibilityAction(
                                "Focus ${listOf("person","account","category")[node.stage]} ${node.name}, ${money(value)}"
                            ) {
                                onSelect(node)
                                true
                            }
                        } +
                            CustomAccessibilityAction("Clear focus or toggle total and AI paid") {
                                onCenter()
                                true
                            }
                }
                .pointerInput(allGroups) {
                    detectTapGestures { p ->
                        val u = size.width / 390f
                        pulse = Offset(p.x / u, p.y / u)
                        val d = (p - Offset(196.1f * u, 172.1f * u)).getDistance() / u
                        if (d < 48) onCenter()
                        else {
                            val ring =
                                when {
                                    d < 72 -> 2
                                    d < 94.5 -> 1
                                    d < 165 -> 0
                                    else -> -1
                                }
                            if (ring >= 0) {
                                val a =
                                    ((atan2(p.y / u - 172.1f, p.x / u - 196.1f) * 180 / PI +
                                            147.6 +
                                            360) % 360)
                                        .toFloat()
                                val items = allGroups[ring]
                                val total = items.sumOf { abs(it.second) }.coerceAtLeast(1)
                                var end = 0f
                                for ((node, amount) in items) {
                                    end += abs(amount).toFloat() / total * 360
                                    if (a <= end) {
                                        haptics.tick()
                                        onSelect(node)
                                        break
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            val scale = size.width / 390f
            val c = Offset(196.1f * scale, 172.1f * scale)
            val native = drawContext.canvas.nativeCanvas
            fun paint(color: Int, textSize: Float, font: android.graphics.Typeface?) =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    this.textSize = textSize * scale
                    typeface = font
                    textAlign = Paint.Align.CENTER
                }
            val radii = listOf(126f, 86f, 60f)
            val widths = listOf(52f, 26f, 24f)
            allGroups.forEachIndexed { ring, items ->
                val r = radii[ring] * scale
                val w = widths[ring] * scale
                drawCircle(
                    Color.Black.copy(.10f),
                    r + w / 2 + scale,
                    c + Offset(0f, 3 * scale),
                    style = Stroke(2 * scale),
                )
                val total = items.sumOf { abs(it.second) }.coerceAtLeast(1)
                var angle = -147.6f
                if (items.isEmpty()) drawCircle(Color.White.copy(.12f), r, c, style = Stroke(w))
                for ((node, amount) in items) {
                    val sweep = abs(amount).toFloat() / total * 360
                    val isAgent = node.stage == 0 && node.name in state.agentNames()
                    val active = selected == node || (selected == null && isAgent)
                    val color = visuals[ring].getValue(node).first
                    val alpha = visuals[ring].getValue(node).second
                    drawArc(
                        color.copy(alpha = color.alpha * alpha),
                        angle + (if (ring == 0) 0f else .5f),
                        (sweep - (if (ring == 0) 0f else 1f)).coerceAtLeast(0f),
                        false,
                        c - Offset(r, r),
                        androidx.compose.ui.geometry.Size(r * 2, r * 2),
                        style = Stroke(w),
                    )
                    drawArc(
                        Color.White.copy(.4f * alpha),
                        angle + .5f,
                        (sweep - 1).coerceAtLeast(0f),
                        false,
                        c - Offset(r + w / 2, r + w / 2),
                        androidx.compose.ui.geometry.Size((r + w / 2) * 2, (r + w / 2) * 2),
                        style = Stroke(.65f * scale),
                    )
                    val mid = angle + sweep / 2
                    val rad = mid * PI / 180
                    if (ring > 0) {
                        val p =
                            paint(
                                if (active) 0xFF263000.toInt() else 0xFF343434.toInt(),
                                if (ring == 1) 10f else 11f,
                                face,
                            )
                        p.alpha = (255 * alpha).toInt()
                        val available = (r * sweep * PI / 180).toFloat() - 6 * scale
                        if (p.measureText(node.name) > available && available > 0)
                            p.textSize *= available / p.measureText(node.name)
                        val x = c.x + r * cos(rad).toFloat()
                        val y = c.y + r * sin(rad).toFloat()
                        var rotation = (mid + 90f + 360f) % 360f
                        if (rotation > 90f && rotation < 270f) rotation += 180f
                        native.save()
                        native.rotate(rotation, x, y)
                        native.drawText(node.name, x, y + 3 * scale, p)
                        native.restore()
                    }
                    angle += sweep
                }
            }
            drawCircle(Color.White.copy(.18f), 47 * scale, c, style = Stroke(.8f * scale))
            pulse?.let { point ->
                drawCircle(
                    theme.accent.copy(alpha = .35f * (1 - pulseProgress.value)),
                    22 * scale * (.3f + 1.1f * pulseProgress.value),
                    point * scale,
                )
            }
        }
        val categoryTotal = allGroups[0].sumOf { abs(it.second) }.coerceAtLeast(1)
        allGroups[0].forEach { (node, value) ->
            val labelPosition =
                when (node.name) {
                    "Home" -> Offset(255f, 186f)
                    "Fashion" -> Offset(294f, 380f)
                    "Food" -> Offset(56f, 426f)
                    else -> Offset(34f, 226f)
                }
            val iconPosition =
                when (node.name) {
                    "Home" -> Offset(294f, 242f)
                    "Fashion" -> Offset(277f, 418f)
                    "Food" -> Offset(84f, 379f)
                    else -> Offset(78f, 277f)
                }
            val alpha = visuals[0].getValue(node).second
            Surface(
                Modifier.offset(labelPosition.x.dp, (labelPosition.y - 150).dp).graphicsLayer {
                    this.alpha = alpha
                },
                shape = CircleShape,
                color = if (selected == node) theme.accent else Color(0xFFE9E9E9),
                shadowElevation = 3.dp,
            ) {
                Text(
                    "${node.name} ${(abs(value)*100.0/categoryTotal).roundToInt()}%",
                    Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    fontFamily = blinker,
                    fontSize = 11.sp,
                    color = Color(0xFF252525),
                )
            }
            Box(
                Modifier.offset((iconPosition.x - 24).dp, (iconPosition.y - 174).dp)
                    .size(48.dp)
                    .graphicsLayer { this.alpha = alpha }
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(Color.White.copy(.30f), Color.White.copy(.08f)))
                    )
                    .border(.6.dp, Color.White.copy(.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(30.dp).border(.6.dp, Color.White.copy(.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    ReferenceIcon(node.name, Color(0xFF656565), Modifier.size(18.dp))
                }
            }
        }
        val showAi = aiOnly || selected != null
        val display =
            if (showAi)
                graph.paths.filter { it.nodes[0].name in state.agentNames() }.sumOf { it.amount }
            else graph.total
        val ai = graph.paths.filter { it.nodes[0].name in state.agentNames() }.sumOf { it.amount }
        val centreInk = theme.inkAt(322f)
        val centreSub = centreInk.copy(alpha = if (centreInk == Color.White) .72f else .66f)
        Column(
            Modifier.offset(135.dp, 146.dp).width(120.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (showAi) "AI PAID" else "TOTAL",
                fontFamily = mono,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                fontSize = 9.sp,
                lineHeight = 12.sp,
                color = centreSub,
            )
            Spacer(Modifier.height(if (showAi) 2.dp else 1.dp))
            Text(
                compactMoney(display),
                modifier = Modifier.amountHighlight(display, centreInk).rollingValue(display),
                fontFamily = serif,
                fontSize =
                    if (compactMoney(display).length > 9) 24.sp else if (showAi) 28.sp else 30.sp,
                lineHeight = if (showAi) 24.sp else 28.sp,
                color = centreInk,
                maxLines = 1,
            )
            if (showAi) Spacer(Modifier.height(2.dp))
            Text(
                if (showAi)
                    "${if(graph.total>0)(ai*100.0/graph.total).roundToInt()else 0}% of ${compactMoney(graph.total)}"
                else "AI paid ${if(graph.total>0)(ai*100.0/graph.total).roundToInt()else 0}%",
                modifier = if (showAi) Modifier else Modifier.offset(y = (-1).dp),
                fontFamily = mono,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                fontSize = if (showAi) 4.5.sp else 8.5.sp,
                lineHeight = 11.sp,
                color = centreSub,
            )
        }
    }
}

@Composable
fun HomeSummary(
    index: Int,
    graph: MoneyGraph,
    selected: MoneyNode?,
    state: LedgerState,
    entries: List<Entry>,
    onGallery: () -> Unit,
    onImport: () -> Unit,
    onReview: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val largeFont = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
    val warning = if (theme.blue) Color(0xFFE08AD8) else Color(0xFFFF735F)
    val caps =
        state.cards
            .map { card -> card to entries.filter { it.account == card.name }.sumOf(::expense) }
            .sortedByDescending { (card, spent) ->
                if (card.monthlyCap > 0) spent.toDouble() / card.monthlyCap else -1.0
            }
    val goals =
        categories
            .map { cat ->
                Triple(
                    cat,
                    entries.filter { it.category == cat }.sumOf(::expense),
                    state.budgets[cat] ?: 0L,
                )
            }
            .sortedByDescending { (_, spent, limit) ->
                if (limit > 0) spent.toDouble() / limit else -1.0
            }
    val overCaps = caps.count { (c, v) -> c.monthlyCap > 0 && v > c.monthlyCap }
    val overGoals = goals.count { (_, v, l) -> l > 0 && v > l }
    Column(
        Modifier.fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    if (index == 0) listOf(Color(0xFF2E2E2E), Color(0xFF242424))
                    else listOf(Color(0xFF171717), Color(0xFF111111))
                )
            )
            .border(.7.dp, Color(0xFF352A58), RoundedCornerShape(20.dp))
            .padding(16.dp, 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val title =
            when (index) {
                0 -> selected?.name ?: "All categories"
                1 -> "Card limits"
                else -> "Budgets"
            }
        val total =
            when (index) {
                0 -> "THB ${compactMoney(graph.total)}"
                1 -> "$overCaps over cap"
                else -> "$overGoals over"
            }
        val totalColor =
            if (index == 0) theme.accent
            else if ((if (index == 1) overCaps else overGoals) > 0) warning else Color.White
        if (largeFont) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    title,
                    fontFamily = serif,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    color = Color.White,
                )
                Text(
                    total,
                    fontFamily = serif,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    color = totalColor,
                )
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    fontFamily = serif,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Text(
                    total,
                    fontFamily = serif,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    color = totalColor,
                    maxLines = 1,
                )
            }
        }
        Text(
            when (index) {
                0 ->
                    if (selected == null)
                        "Tap a slice for who paid · tap the inner ring for a payer"
                    else if (selected.stage == 0) "By category · where ${selected.name} spent"
                    else "Who paid · spending breakdown"
                1 -> "Bar = bank credit limit · tick = your monthly cap"
                else -> "Your monthly goal for each category"
            },
            fontFamily = sans,
            fontSize = 12.sp,
            color = Color.White.copy(.65f),
            lineHeight = 16.sp,
        )
        when (index) {
            0 -> {
                val stage = if (selected?.stage == 0) 2 else if (selected == null) 2 else 0
                val values =
                    graph.paths
                        .groupBy { it.nodes[stage] }
                        .mapValues { (_, paths) -> paths.sumOf { it.amount } }
                val nodes =
                    if (graph.paths.isEmpty()) emptyList()
                    else if (stage == 2) categories.map { MoneyNode(2, it) }
                    else (state.allOwners().map { MoneyNode(0, it) } + values.keys).distinct()
                val grouped =
                    nodes.map { it to (values[it] ?: 0L) }.sortedByDescending { abs(it.second) }
                val max = grouped.maxOfOrNull { abs(it.second) }?.coerceAtLeast(1) ?: 1
                if (grouped.isEmpty()) {
                    val pending = state.entries.count { !it.confirmed }
                    Text(
                        if (pending == 1) "1 slip is ready for review."
                        else if (pending > 1) "$pending slips are ready for review."
                        else "Choose your MAKE album to start tracking.",
                        fontFamily = sans,
                        fontSize = 13.sp,
                        color = Color.White.copy(.7f),
                    )
                    Row {
                        if (pending > 0) TextButton(onClick = onReview) { Text("Review slips") }
                        else TextButton(onClick = onGallery) { Text("Allow Gallery") }
                        TextButton(onClick = onImport) { Text("Choose a slip") }
                    }
                }
                grouped.forEach { (node, value) -> ReferenceBar(node.name, value, max) }
            }
            1 ->
                caps.forEach { (card, spent) ->
                    val over = card.monthlyCap > 0 && spent > card.monthlyCap
                    val usage =
                        "${compactMoney(spent)} / ${if(card.creditLimit>0)compactMoney(card.creditLimit)else "Not set"}"
                    val status =
                        if (over) "+${compactMoney(spent-card.monthlyCap)} over cap"
                        else if (card.monthlyCap > 0)
                            "${(spent*100.0/card.monthlyCap).roundToInt()}% of cap"
                        else "No cap"
                    if (largeFont) {
                        Column(
                            Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                card.name,
                                fontFamily = sans,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                color = Color.White,
                            )
                            Text(
                                usage,
                                fontFamily = mono,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                color = Color.White.copy(.55f),
                            )
                            Text(
                                status,
                                fontFamily = mono,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                color = if (over) warning else Color.White.copy(.65f),
                            )
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                card.name,
                                fontFamily = sans,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                color = Color.White,
                                modifier = Modifier.widthIn(min = 65.dp),
                                maxLines = 1,
                            )
                            Text(
                                usage,
                                fontFamily = mono,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                color = Color.White.copy(.55f),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Text(
                                status,
                                fontFamily = mono,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                color = if (over) warning else Color.White.copy(.65f),
                                maxLines = 1,
                            )
                        }
                    }
                    CapProgress(
                        spent,
                        card.creditLimit,
                        card.monthlyCap,
                        if (over) warning else Color(0xFFBBBBBB),
                    )
                }
            else ->
                goals.forEach { (name, spent, limit) ->
                    val over = limit > 0 && spent > limit
                    if (largeFont) {
                        Column(
                            Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                name,
                                fontFamily = sans,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                color = Color.White,
                            )
                            Text(
                                "${compactMoney(spent)} / ${if(limit>0)compactMoney(limit)else "Not set"}",
                                fontFamily = mono,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                color = Color.White.copy(.55f),
                            )
                            Text(
                                if (over) "+${compactMoney(spent-limit)}"
                                else if (limit > 0) "${(spent*100.0/limit).roundToInt()}%" else "—",
                                fontFamily = mono,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                color = if (over) warning else Color.White,
                            )
                            Box(
                                Modifier.fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(.18f))
                            ) {
                                Box(
                                    Modifier.fillMaxHeight()
                                        .fillMaxWidth(
                                            if (limit > 0)
                                                (spent.toFloat() / limit).coerceIn(0f, 1f)
                                            else 0f
                                        )
                                        .background(
                                            if (over) warning else Color(0xFFBBBBBB),
                                            CircleShape,
                                        )
                                )
                            }
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                name,
                                fontFamily = sans,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Text(
                                "${compactMoney(spent)} / ${if(limit>0)compactMoney(limit)else "Not set"}",
                                fontFamily = mono,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                color = Color.White.copy(.55f),
                                modifier = Modifier.padding(end = 8.dp),
                                maxLines = 1,
                            )
                            Box(
                                Modifier.width(90.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(.18f))
                            ) {
                                Box(
                                    Modifier.fillMaxHeight()
                                        .fillMaxWidth(
                                            if (limit > 0)
                                                (spent.toFloat() / limit).coerceIn(0f, 1f)
                                            else 0f
                                        )
                                        .background(
                                            if (over) warning else Color(0xFFBBBBBB),
                                            CircleShape,
                                        )
                                )
                            }
                            Text(
                                if (over) "+${compactMoney(spent-limit)}"
                                else if (limit > 0) "${(spent*100.0/limit).roundToInt()}%" else "—",
                                fontFamily = mono,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                color = if (over) warning else Color.White,
                                modifier = Modifier.width(44.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                maxLines = 1,
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun CapProgress(spent: Long, credit: Long, cap: Long, color: Color) {
    val fraction by
        animateFloatAsState(
            if (credit > 0) (spent.toFloat() / credit).coerceIn(0f, 1f) else 0f,
            tween(300, easing = ReferenceMotion.ease),
            label = "creditProgress",
        )
    Canvas(Modifier.fillMaxWidth().height(11.dp)) {
        val h = 4.dp.toPx()
        val y = (size.height - h) / 2
        drawRoundRect(
            Color.White.copy(.18f),
            Offset(0f, y),
            androidx.compose.ui.geometry.Size(size.width, h),
            androidx.compose.ui.geometry.CornerRadius(h / 2),
        )
        if (fraction > 0)
            drawRoundRect(
                Color(0xFFBBBBBB),
                Offset(0f, y),
                androidx.compose.ui.geometry.Size(size.width * fraction, h),
                androidx.compose.ui.geometry.CornerRadius(h / 2),
            )
        if (credit > 0 && cap > 0 && spent > cap) {
            val x = (cap.toFloat() / credit).coerceIn(0f, 1f) * size.width
            val end = fraction * size.width
            if (end > x)
                drawRoundRect(
                    color,
                    Offset(x, y),
                    androidx.compose.ui.geometry.Size(end - x, h),
                    androidx.compose.ui.geometry.CornerRadius(h / 2),
                )
        }
        if (credit > 0 && cap > 0) {
            val x = (cap.toFloat() / credit).coerceIn(0f, 1f) * size.width
            drawLine(
                Color.White,
                Offset(x, 0f),
                Offset(x, size.height),
                1.5.dp.toPx(),
                StrokeCap.Round,
            )
        }
    }
}

@Composable
fun ReferenceBar(label: String, value: Long, max: Long, onClick: (() -> Unit)? = null) {
    val progress by
        animateFloatAsState(
            (abs(value).toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f),
            tween(300, easing = ReferenceMotion.ease),
            label = "amountBar",
        )
    if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f) {
        Column(
            Modifier.fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                label,
                fontFamily = sans,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = Color.White,
            )
            Text(
                compactMoney(value),
                fontFamily = mono,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = Color.White,
            )
            Box(
                Modifier.fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(.18f))
            ) {
                Box(
                    Modifier.fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(LocalAppTheme.current.accent, CircleShape)
                )
            }
        }
    } else {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 21.dp)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                fontFamily = sans,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = Color.White,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Box(
                Modifier.width(90.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(.18f))
            ) {
                Box(
                    Modifier.fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(LocalAppTheme.current.accent, CircleShape)
                )
            }
            Text(
                compactMoney(value),
                fontFamily = mono,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = Color.White,
                modifier = Modifier.widthIn(min = 48.dp).padding(start = 8.dp),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun BoxScope.ReferenceThemePanel(current: Int, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    val theme = LocalAppTheme.current
    val dark = theme.inkAt(180f) == Color.White
    val panelInk = if (dark) Color.White else darkInk
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(320, easing = ReferenceMotion.panel)) }
    Box(
        Modifier.fillMaxSize()
            .clickable(
                indication = null,
                interactionSource =
                    remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                onClick = onDismiss,
            )
    )
    Column(
        Modifier.offset(104.dp, 110.dp)
            .width(272.dp)
            .graphicsLayer {
                alpha = progress.value.coerceIn(0f, 1f)
                scaleX = .96f + .04f * progress.value
                scaleY = scaleX
                translationY = (-6 + 6 * progress.value) * density
            }
            .clip(RoundedCornerShape(20.dp))
            .background(if (dark) Color(0xF0202020) else Color(0xF4EEEEEE))
            .border(1.dp, Color.White.copy(.6f), RoundedCornerShape(20.dp))
            .clickable(
                indication = null,
                interactionSource =
                    remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            ) {}
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "BACKGROUND",
            fontFamily = mono,
            fontSize = 11.sp,
            letterSpacing = .88.sp,
            color = panelInk,
        )
        repeat(2) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(7) { col ->
                    val index = row * 7 + col
                    Box(
                        Modifier.size(30.dp)
                            .clip(CircleShape)
                            .background(appThemes[index].brush)
                            .border(
                                if (current == index) 2.dp else .5.dp,
                                if (current == index) theme.accent else Color.White,
                                CircleShape,
                            )
                            .clickable { onSelect(index) }
                            .semantics {
                                contentDescription = appThemes[index].name
                                selected = current == index
                            }
                    )
                }
            }
        }
        Text(
            "Gradients only. On a dark background the text and icons switch to white, so nothing sinks.",
            fontFamily = mono,
            fontSize = 10.sp,
            lineHeight = 14.5.sp,
            color = panelInk.copy(.66f),
        )
    }
}
