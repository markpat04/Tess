package th.family.slipledger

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

object ReferenceMotion {
    val ease = CubicBezierEasing(.25f, .1f, .25f, 1f)
    val card = CubicBezierEasing(.34f, 1.7f, .5f, 1f)
    val panel = CubicBezierEasing(.34f, 1.5f, .5f, 1f)
    val fan = CubicBezierEasing(.2f, .9f, .25f, 1.15f)
    val sheet = CubicBezierEasing(.2f, .9f, .25f, 1.1f)
}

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
fun ReferenceCircle(name: String, description: String, ink: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp)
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
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        ReferenceIcon(name, ink, Modifier.size(16.dp))
    }
}

@Composable
fun ReferenceNav(page: Int, onPage: (Int) -> Unit) {
    val theme = LocalAppTheme.current
    Row(
        Modifier.width(354.dp)
            .height(62.dp)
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
                        Text(label, fontFamily = sans, fontSize = 15.sp, color = ink)
                    }
                else
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        ReferenceIcon(label, ink, Modifier.size(22.dp))
                        Text(label, fontFamily = sans, fontSize = 11.sp, color = ink)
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
    val face = remember { ResourcesCompat.getFont(context, R.font.blinker_semibold) }
    val digit = remember { ResourcesCompat.getFont(context, R.font.bitcount_single) }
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
    val visuals = allGroups.map { items ->
        items.associate { (node, _) ->
            val active =
                selected == node ||
                    (selected == null && node.stage == 0 && node.name in state.agentNames())
            val color by
                animateColorAsState(
                    if (active) theme.accent else Color(0xFFCACACA),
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
    var pulse by remember { mutableStateOf<Offset?>(null) }
    val pulseProgress = remember { Animatable(1f) }
    LaunchedEffect(pulse) {
        if (pulse != null) {
            pulseProgress.snapTo(0f)
            pulseProgress.animateTo(1f, tween(500, easing = LinearOutSlowInEasing))
            pulse = null
        }
    }
    Box(Modifier.size(390.dp, 344.dp)) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics { contentDescription = "Spending wheel. Total ${money(graph.total)}" }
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
                drawCircle(Color.Black.copy(.14f), r, c + Offset(0f, 6 * scale), style = Stroke(w))
                drawCircle(
                    Brush.linearGradient(listOf(Color(0xFFC4C4C4), Color(0xFF959595))),
                    r,
                    c,
                    style = Stroke(w),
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
                        color.copy(alpha = alpha),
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
        Column(
            Modifier.offset(135.dp, 146.dp).width(120.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (showAi) "AI PAID" else "TOTAL",
                fontFamily = mono,
                fontSize = 9.sp,
                lineHeight = 12.sp,
                color = theme.inkAt(310f).copy(.66f),
            )
            Text(
                compactMoney(display),
                fontFamily = serif,
                fontSize = if (compactMoney(display).length > 9) 24.sp else 30.sp,
                lineHeight = 28.sp,
                color = theme.inkAt(322f),
                maxLines = 1,
            )
            Text(
                if (showAi) "of ${compactMoney(graph.total)} total"
                else "AI paid ${if(graph.total>0)(ai*100.0/graph.total).roundToInt()else 0}%",
                fontFamily = mono,
                fontSize = 8.5.sp,
                lineHeight = 11.sp,
                color = theme.inkAt(340f).copy(.66f),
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
    onSelect: (MoneyNode) -> Unit,
) {
    val theme = LocalAppTheme.current
    Column(
        Modifier.fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2E2E2E), Color(0xFF242424))))
            .border(.7.dp, theme.accent.copy(.18f), RoundedCornerShape(20.dp))
            .padding(16.dp, 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                when (index) {
                    0 -> selected?.name ?: "All categories"
                    1 -> "Alerts & limits"
                    else -> "Category goals"
                },
                fontFamily = serif,
                fontSize = 24.sp,
                color = Color.White,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Text(
                if (index == 0) "THB ${compactMoney(graph.total)}"
                else if (index == 1) "${budgetAlerts(entries,state).size} alerts" else "Monthly",
                fontFamily = serif,
                fontSize = 22.sp,
                color = theme.accent,
                maxLines = 1,
            )
        }
        Text(
            when (index) {
                0 ->
                    if (selected == null)
                        "Tap a slice for who paid · tap the inner ring for a payer"
                    else "Who paid · tap a row to explore"
                1 -> "Your cards and categories, close to or over their limits"
                else -> "Your spending compared with the goals you set"
            },
            fontFamily = sans,
            fontSize = 12.sp,
            color = Color.White.copy(.65f),
            lineHeight = 16.sp,
        )
        when (index) {
            0 -> {
                val stage =
                    when (selected?.stage) {
                        0 -> 2
                        1 -> 0
                        2 -> 0
                        3 -> 0
                        else -> 2
                    }
                val grouped =
                    graph.paths
                        .groupBy { it.nodes[stage] }
                        .map { (n, p) -> n to p.sumOf { it.amount } }
                        .sortedByDescending { abs(it.second) }
                val max = grouped.maxOfOrNull { abs(it.second) }?.coerceAtLeast(1) ?: 1
                if (grouped.isEmpty())
                    Text(
                        "No confirmed spending yet. Add a slip in Settings.",
                        fontFamily = sans,
                        fontSize = 13.sp,
                        color = Color.White.copy(.7f),
                    )
                grouped.forEach { (node, value) ->
                    ReferenceBar(node.name, value, max) { onSelect(node) }
                }
            }
            1 -> {
                val alerts = budgetAlerts(entries, state)
                if (alerts.isEmpty())
                    Text(
                        "You're within your limits.",
                        fontFamily = sans,
                        fontSize = 13.sp,
                        color = Color.White,
                    )
                alerts.forEach {
                    Text(it, fontFamily = sans, fontSize = 12.sp, color = theme.accent)
                }
            }
            else ->
                categories.forEach { cat ->
                    val value = entries.filter { it.category == cat }.sumOf(::expense)
                    val limit = state.budgets[cat] ?: 0L
                    ReferenceBar(cat, value, limit.coerceAtLeast(1)) { onSelect(MoneyNode(2, cat)) }
                }
        }
    }
}

@Composable
fun ReferenceBar(label: String, value: Long, max: Long, onClick: () -> Unit) {
    val progress by
        animateFloatAsState(
            (abs(value).toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f),
            tween(300, easing = ReferenceMotion.ease),
            label = "amountBar",
        )
    Row(
        Modifier.fillMaxWidth().height(21.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            fontFamily = sans,
            fontSize = 13.sp,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Box(
            Modifier.width(90.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(.18f))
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
            color = Color.White,
            modifier = Modifier.widthIn(min = 48.dp).padding(start = 8.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun BoxScope.ReferenceThemePanel(current: Int, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    val theme = LocalAppTheme.current
    val dark = theme.inkAt(180f) == Color.White
    val panelInk = if (dark) Color.White else Color(0xFF1C1C1C)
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
