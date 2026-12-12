package th.family.slipledger

import th.family.slipledger.designsystem.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun Glass(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xF31A1B1D),
        contentColor = Color.White,
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun Choice(label: String, items: List<String>, value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) { Text("$label · $value ▾") }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item) },
                    onClick = {
                        onChange(item)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
fun Search(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value,
        onChange,
        label = { Text("Search people, accounts, categories or shops") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}

@Composable
fun FamilySlip(
    model: LedgerModel,
    onImport: () -> Unit,
    onGallery: () -> Unit,
    onAlbums: () -> Unit,
    onFolder: () -> Unit,
    onScan: () -> Unit,
    galleryStatus: String,
    onDisableGallery: () -> Unit,
    onBackup: (String, Boolean) -> Unit,
) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val writing by model.isSaving.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val haptics = rememberMotionHaptics()
    var wasWriting by remember { mutableStateOf(false) }
    LaunchedEffect(writing) {
        if (wasWriting && !writing) {
            val failed = model.message.value.let {
                it.startsWith("Could not") || it.startsWith("Agent rule") || it.startsWith("Unable")
            }
            if (failed) haptics.error() else haptics.saved()
        }
        wasWriting = writing
    }
    var page by rememberSaveable { mutableStateOf(0) }
    var month by rememberSaveable { mutableStateOf(YearMonth.now(AppClock.clock).toString()) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var creatingAgent by remember { mutableStateOf<String?>(null) }
    var themeOpen by remember { mutableStateOf(false) }
    var ledgerOpen by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<MoneyNode?>(null) }
    var aiOnly by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    val entries = state.entries.filter { it.confirmed && it.day.startsWith(month) }
    val graph = remember(entries) { MoneyGraph.from(entries) }
    val displayGraph = remember(graph, page) { if (page == 1) flowDisplayGraph(graph) else graph }
    val answer =
        remember(submitted, entries, state.agents, state.cards, state.budgets) {
            if (submitted.isBlank()) null else LocalAgent.answer(submitted, entries, state)
        }
    val theme = appThemes[state.theme.coerceIn(appThemes.indices)]
    val pager = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    fun select(node: MoneyNode) {
        selected = if (selected == node) null else node
        submitted = ""
    }
    val scheme =
        darkColorScheme(
            primary = theme.accent,
            onPrimary = Color(0xFF141414),
            surface = Color(0xFF222222),
            onSurface = Color.White,
        )
    MaterialTheme(colorScheme = scheme, typography = prototypeTypography) {
        CompositionLocalProvider(LocalAppTheme provides theme) {
            androidx.activity.compose.BackHandler(enabled = themeOpen || ledgerOpen || page != 0) {
                when {
                    themeOpen -> themeOpen = false
                    ledgerOpen -> ledgerOpen = false
                    else -> {
                        page = 0
                        selected = null
                        submitted = ""
                        query = ""
                    }
                }
            }
            BoxWithConstraints(
                Modifier.fillMaxSize().background(theme.brush).safeDrawingPadding(),
                contentAlignment = Alignment.Center,
            ) {
                val originalDensity = androidx.compose.ui.platform.LocalDensity.current
                val scale = minOf(maxWidth.value / 390f, maxHeight.value / 844f)
                CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit.Density(
                            originalDensity.density * scale,
                            originalDensity.fontScale,
                        )
                ) {
                    Box(
                        Modifier.size(390.dp, 844.dp).background(theme.brush).semantics {
                            contentDescription = "TESS reference scene"
                        }
                    ) {
                        when (page) {
                            0 -> {
                                if (originalDensity.fontScale > 1.15f) {
                                    Column(
                                        Modifier.fillMaxWidth()
                                            .height(742.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(top = 32.dp, bottom = 20.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            "Day ${LocalDate.now(AppClock.clock).dayOfMonth}",
                                            Modifier.padding(horizontal = 24.dp),
                                            fontFamily = serif,
                                            fontSize = 36.sp,
                                            color = theme.inkAt(85f),
                                        )
                                        Row(
                                            Modifier.padding(horizontal = 24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            ReferenceCircle(
                                                "theme",
                                                "Background colour",
                                                theme.inkAt(85f),
                                            ) {
                                                themeOpen = !themeOpen
                                            }
                                            ReferenceCircle(
                                                "plus",
                                                "Edit cards, limits and rules",
                                                theme.inkAt(85f),
                                            ) {
                                                page = 4
                                                selected = null
                                                submitted = ""
                                                query = ""
                                            }
                                            ReferenceCircle(
                                                "bell",
                                                "View alerts",
                                                theme.inkAt(85f),
                                                badge = budgetAlerts(entries, state).isNotEmpty(),
                                            ) {
                                                scope.launch { pager.animateScrollToPage(1) }
                                            }
                                        }
                                        val currentDensity =
                                            androidx.compose.ui.platform.LocalDensity.current
                                        CompositionLocalProvider(
                                            androidx.compose.ui.platform.LocalDensity provides
                                                androidx.compose.ui.unit.Density(
                                                    currentDensity.density,
                                                    1f,
                                                )
                                        ) {
                                            ReferenceWheel(
                                                graph,
                                                state,
                                                selected,
                                                aiOnly,
                                                {
                                                    select(it)
                                                    scope.launch { pager.animateScrollToPage(0) }
                                                },
                                                {
                                                    if (selected != null) selected = null
                                                    else aiOnly = !aiOnly
                                                    scope.launch { pager.animateScrollToPage(0) }
                                                },
                                            )
                                        }
                                        HorizontalPager(
                                            pager,
                                            Modifier.fillMaxWidth().height(330.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            pageSpacing = 5.dp,
                                        ) { index ->
                                            HomeSummary(
                                                index,
                                                MoneyGraph(
                                                    graph.paths.filter {
                                                        selected == null || selected in it.nodes
                                                    }
                                                ),
                                                selected,
                                                state,
                                                entries,
                                                onGallery,
                                                onImport,
                                                { ledgerOpen = true },
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        "Day ${LocalDate.now(AppClock.clock).dayOfMonth}",
                                        Modifier.offset(24.dp, 65.dp),
                                        fontFamily = serif,
                                        fontSize = 36.sp,
                                        lineHeight = 40.sp,
                                        color = theme.inkAt(85f),
                                    )
                                    Row(
                                        Modifier.offset(24.dp, 112.dp).height(22.dp).clickable {
                                            scope.launch { pager.animateScrollToPage(1) }
                                        },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        Box(
                                            Modifier.size(6.dp)
                                                .background(Color(0xFFFF735F), CircleShape)
                                        )
                                        Text(
                                            "${budgetAlerts(entries,state).size} ALERTS · TAP TO VIEW",
                                            fontFamily = mono,
                                            fontSize = 11.sp,
                                            letterSpacing = .88.sp,
                                            color = theme.inkAt(123f).copy(.62f),
                                        )
                                    }
                                    Box(Modifier.offset(y = 150.dp)) {
                                        ReferenceWheel(
                                            graph,
                                            state,
                                            selected,
                                            aiOnly,
                                            {
                                                select(it)
                                                scope.launch { pager.animateScrollToPage(0) }
                                            },
                                            {
                                                if (selected != null) selected = null
                                                else aiOnly = !aiOnly
                                                scope.launch { pager.animateScrollToPage(0) }
                                            },
                                        )
                                    }
                                    val paths =
                                        graph.paths.filter {
                                            selected == null || selected in it.nodes
                                        }
                                    HorizontalPager(
                                        pager,
                                        Modifier.offset(y = 490.dp).width(390.dp).height(218.dp),
                                        contentPadding = PaddingValues(horizontal = 15.5.dp),
                                        pageSpacing = 5.dp,
                                        beyondViewportPageCount = 1,
                                    ) { index ->
                                        val distance =
                                            kotlin.math
                                                .abs(
                                                    (pager.currentPage - index) +
                                                        pager.currentPageOffsetFraction
                                                )
                                                .coerceIn(0f, 1f)
                                        val cardScale by
                                            androidx.compose.animation.core.animateFloatAsState(
                                                if (distance < .5f) 1f else .88f,
                                                androidx.compose.animation.core.tween(
                                                    450,
                                                    easing = ReferenceMotion.card,
                                                ),
                                                label = "cardSlide",
                                            )
                                        Box(
                                            Modifier.fillMaxSize().graphicsLayer {
                                                scaleX = cardScale
                                                scaleY = cardScale
                                                alpha = 1f - .3f * distance
                                            }
                                        ) {
                                            HomeSummary(
                                                index,
                                                MoneyGraph(paths),
                                                selected,
                                                state,
                                                entries,
                                                onGallery,
                                                onImport,
                                                { ledgerOpen = true },
                                            )
                                        }
                                    }
                                    Row(
                                        Modifier.offset(y = 716.dp).fillMaxWidth(),
                                        horizontalArrangement =
                                            Arrangement.spacedBy(
                                                6.dp,
                                                Alignment.CenterHorizontally,
                                            ),
                                    ) {
                                        repeat(3) { i ->
                                            val width by
                                                androidx.compose.animation.core.animateDpAsState(
                                                    if (pager.currentPage == i) 14.dp else 5.dp,
                                                    androidx.compose.animation.core.tween(200),
                                                    label = "dots",
                                                )
                                            Box(
                                                Modifier.size(width, 5.dp)
                                                    .background(
                                                        theme
                                                            .inkAt(720f)
                                                            .copy(
                                                                if (pager.currentPage == i) 1f
                                                                else .35f
                                                            ),
                                                        CircleShape,
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            1,
                            2 -> {
                                Column(
                                    Modifier.fillMaxWidth()
                                        .height(742.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp)
                                        .padding(top = 58.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "${if(page==1)"FLOW" else "GRAPH"} · ${YearMonth.parse(month).month.name}",
                                                fontFamily = mono,
                                                fontSize = 11.sp,
                                                letterSpacing = 1.sp,
                                                color = theme.inkAt(68f).copy(.66f),
                                            )
                                            Text(
                                                "THB ${compactMoney(graph.total)}",
                                                fontFamily = serif,
                                                fontSize = 36.sp,
                                                lineHeight = 40.sp,
                                                color = theme.inkAt(100f),
                                            )
                                        }
                                        ReferenceCircle(
                                            "theme",
                                            "Background colour",
                                            theme.inkAt(85f),
                                        ) {
                                            themeOpen = !themeOpen
                                        }
                                    }
                                    Row(
                                        Modifier.width(144.dp)
                                            .height(36.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(.2f))
                                            .padding(3.dp)
                                    ) {
                                        listOf("Flow", "Graph").forEachIndexed { i, label ->
                                            Box(
                                                Modifier.weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (page == i + 1) Color(0xFF141414)
                                                        else Color.Transparent
                                                    )
                                                    .clickable {
                                                        page = i + 1
                                                        selected = null
                                                        submitted = ""
                                                        query = ""
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    label,
                                                    fontFamily = sans,
                                                    fontSize = 12.sp,
                                                    color =
                                                        if (page == i + 1) Color.White
                                                        else theme.inkAt(142f),
                                                )
                                            }
                                        }
                                    }
                                    if (page == 1) FlowChart(displayGraph, selected, ::select)
                                    else
                                        Column(
                                            Modifier.fillMaxWidth()
                                                .height(416.dp)
                                                .clip(RoundedCornerShape(26.dp))
                                                .background(Color(0xFF0B0B0B))
                                                .border(
                                                    1.dp,
                                                    Color.White.copy(.08f),
                                                    RoundedCornerShape(26.dp),
                                                )
                                        ) {
                                            ForceGraph(
                                                graph,
                                                selected,
                                                answer?.matches,
                                                onSelect = ::select,
                                                onReset = {
                                                    selected = null
                                                    submitted = ""
                                                    query = ""
                                                },
                                                agentNames = state.agentNames(),
                                            )
                                            Row(
                                                Modifier.fillMaxWidth()
                                                    .height(56.dp)
                                                    .padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                androidx.compose.foundation.text.BasicTextField(
                                                    query,
                                                    { query = it },
                                                    Modifier.weight(1f),
                                                    singleLine = true,
                                                    textStyle =
                                                        androidx.compose.ui.text.TextStyle(
                                                            fontFamily = sans,
                                                            fontSize = 12.sp,
                                                            color = Color.White,
                                                        ),
                                                    decorationBox = { inner ->
                                                        if (query.isEmpty())
                                                            Text(
                                                                "Ask Muse · where did my money go?",
                                                                fontFamily = sans,
                                                                fontSize = 12.sp,
                                                                color = Color.Gray,
                                                            )
                                                        inner()
                                                    },
                                                )
                                                TextButton(
                                                    onClick = {
                                                        if (query.isNotBlank()) {
                                                            submitted = query
                                                            selected = null
                                                        }
                                                    }
                                                ) {
                                                    Text(
                                                        "Ask",
                                                        fontFamily = sans,
                                                        fontSize = 12.sp,
                                                        color = theme.accent,
                                                    )
                                                }
                                            }
                                        }
                                    Column(
                                        Modifier.fillMaxWidth()
                                            .height(144.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color(0xFF252525))
                                            .padding(14.dp, 12.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                selected?.name
                                                    ?: if (answer != null) "Muse answer"
                                                    else "All spending",
                                                fontFamily = serif,
                                                fontSize = 22.sp,
                                                color = Color.White,
                                            )
                                            Text(
                                                compactMoney(
                                                    (answer?.graph
                                                            ?: MoneyGraph(
                                                                displayGraph.paths.filter {
                                                                    selected == null ||
                                                                        selected in it.nodes
                                                                }
                                                            ))
                                                        .total
                                                ),
                                                fontFamily = serif,
                                                fontSize = 20.sp,
                                                color = theme.accent,
                                            )
                                        }
                                        if (selected != null)
                                            TextButton(
                                                onClick = {
                                                    selected = null
                                                    submitted = ""
                                                }
                                            ) {
                                                Text(
                                                    "Show all",
                                                    fontFamily = sans,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                        if (answer != null) {
                                            Text(
                                                answer.text,
                                                fontFamily = sans,
                                                fontSize = 12.sp,
                                                color = Color.White,
                                            )
                                            TextButton(
                                                onClick = {
                                                    submitted = ""
                                                    query = ""
                                                }
                                            ) {
                                                Text("Clear question")
                                            }
                                        } else {
                                            Text(
                                                when (selected?.stage) {
                                                    0 -> "Categories · where the money went"
                                                    2 -> "Shops · where the money went"
                                                    else -> "Who paid · tap to follow the money"
                                                },
                                                fontFamily = mono,
                                                fontSize = 10.5.sp,
                                                color = Color.White.copy(.6f),
                                            )
                                            displayGraph.paths
                                                .filter { selected == null || selected in it.nodes }
                                                .groupBy {
                                                    it.nodes[
                                                            when (selected?.stage) {
                                                                0 -> 2
                                                                2 -> 3
                                                                else -> 0
                                                            }]
                                                }
                                                .forEach { (node, paths) ->
                                                    Row(
                                                        Modifier.fillMaxWidth()
                                                            .clickable { select(node) }
                                                            .padding(vertical = 5.dp),
                                                        horizontalArrangement =
                                                            Arrangement.SpaceBetween,
                                                    ) {
                                                        Text(
                                                            node.name,
                                                            fontFamily = sans,
                                                            fontSize = 13.sp,
                                                            color = Color.White,
                                                        )
                                                        Text(
                                                            compactMoney(paths.sumOf { it.amount }),
                                                            fontFamily = mono,
                                                            fontSize = 12.sp,
                                                            color = Color.White,
                                                        )
                                                    }
                                                }
                                        }
                                    }
                                }
                            }
                            4 ->
                                Column(
                                    Modifier.fillMaxWidth()
                                        .height(742.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp)
                                        .padding(top = 62.dp, bottom = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "SETTINGS",
                                                fontFamily = mono,
                                                fontSize = 11.sp,
                                                letterSpacing = 1.sp,
                                                color = theme.inkAt(68f).copy(.66f),
                                            )
                                            Text(
                                                "Cards & AI rules",
                                                fontFamily = serif,
                                                fontSize = 36.sp,
                                                lineHeight = 40.sp,
                                                color = theme.inkAt(100f),
                                            )
                                        }
                                        ReferenceCircle(
                                            "theme",
                                            "Background colour",
                                            theme.inkAt(85f),
                                        ) {
                                            themeOpen = !themeOpen
                                        }
                                    }
                                    SettingsScreen(
                                        state,
                                        entries,
                                        model,
                                        galleryStatus,
                                        onGallery,
                                        onAlbums,
                                        onFolder,
                                        onScan,
                                        onDisableGallery,
                                        onBackup,
                                        onAgentProposal = { name ->
                                            creatingAgent = name
                                            editing =
                                                Entry(
                                                    day = LocalDate.now(AppClock.clock).toString(),
                                                    owner = name,
                                                    account =
                                                        state.agents
                                                            .first { it.name == name }
                                                            .accounts
                                                            .firstOrNull() ?: "MAKE",
                                                )
                                        },
                                    )
                                    Glass {
                                        Text("Ledger & slips", fontFamily = serif, fontSize = 24.sp)
                                        Text(
                                            "${state.entries.count{!it.confirmed}} slips awaiting review",
                                            fontFamily = sans,
                                            fontSize = 13.sp,
                                        )
                                        Row {
                                            TextButton(onClick = { ledgerOpen = true }) {
                                                Text("Transactions")
                                            }
                                            TextButton(onClick = onImport, enabled = !busy) {
                                                Text("Choose a slip")
                                            }
                                        }
                                        TextButton(
                                            onClick = {
                                                creatingAgent = null
                                                editing = Entry(day = LocalDate.now(AppClock.clock).toString())
                                            }
                                        ) {
                                            Text("Add manually")
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = {
                                                    month =
                                                        YearMonth.parse(month)
                                                            .minusMonths(1)
                                                            .toString()
                                                    selected = null
                                                    submitted = ""
                                                }
                                            ) {
                                                Text("Previous month")
                                            }
                                            Text(month, fontFamily = mono, fontSize = 12.sp)
                                            TextButton(
                                                onClick = {
                                                    month =
                                                        YearMonth.parse(month)
                                                            .plusMonths(1)
                                                            .toString()
                                                    selected = null
                                                    submitted = ""
                                                }
                                            ) {
                                                Text("Next month")
                                            }
                                        }
                                        Text(
                                            "TESS · Blue Phoenix · Offline on your phone",
                                            fontFamily = mono,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                        }
                        if (page == 0 && originalDensity.fontScale <= 1.15f) {
                            Box(Modifier.offset(259.dp, 68.dp)) {
                                ReferenceCircle("theme", "Background colour", theme.inkAt(85f)) {
                                    themeOpen = !themeOpen
                                }
                            }
                            Box(Modifier.offset(301.dp, 68.dp)) {
                                ReferenceCircle(
                                    "plus",
                                    "Edit cards, limits and rules",
                                    theme.inkAt(85f),
                                ) {
                                    page = 4
                                    selected = null
                                    submitted = ""
                                    query = ""
                                }
                            }
                            Box(Modifier.offset(343.dp, 68.dp)) {
                                ReferenceCircle(
                                    "bell",
                                    "View alerts",
                                    theme.inkAt(85f),
                                    badge = budgetAlerts(entries, state).isNotEmpty(),
                                ) {
                                    scope.launch { pager.animateScrollToPage(1) }
                                }
                            }
                        }
                        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp)) {
                            ReferenceNav(page) {
                                page = it
                                selected = null
                                submitted = ""
                                query = ""
                                themeOpen = false
                            }
                        }
                        if ((busy && !writing) || message.isNotBlank()) {
                            Surface(
                                modifier =
                                    Modifier.align(Alignment.TopCenter)
                                        .padding(top = 6.dp)
                                        .widthIn(max = 358.dp)
                                        .scanShimmer(busy && !writing, 12.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xEE222222),
                                onClick = {
                                    if (model.canUndo) model.undoDelete()
                                    else model.message.value = ""
                                },
                            ) {
                                Text(
                                    if (busy && !writing) "Reading slips on your phone…"
                                    else message,
                                    Modifier.padding(8.dp),
                                    fontFamily = sans,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    maxLines = 2,
                                )
                            }
                        }
                        if (themeOpen)
                            ReferenceThemePanel(state.theme, { themeOpen = false }) { index ->
                                model.update { it.copy(theme = index) }
                            }
                    }
                }
            }
            if (ledgerOpen)
                androidx.compose.ui.window.Dialog(onDismissRequest = { ledgerOpen = false }) {
                    Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF222222)) {
                        Column(
                            Modifier.fillMaxWidth()
                                .heightIn(max = 620.dp)
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Transactions", fontFamily = serif, fontSize = 26.sp)
                                TextButton(onClick = { ledgerOpen = false }) { Text("Close") }
                            }
                            EntryList(
                                state.entries.filter { it.day.startsWith(month) || !it.confirmed }
                            ) {
                                creatingAgent = null
                                editing = it
                            }
                        }
                    }
                }
            editing?.let { entry ->
                EntryEditor(
                    entry,
                    state,
                    writing,
                    model,
                    onDismiss = {
                        editing = null
                        creatingAgent = null
                    },
                    onSave = { changed, tail, rememberCategory ->
                        val close = {
                            editing = null
                            creatingAgent = null
                            Unit
                        }
                        if (creatingAgent != null)
                            model.submitAgent(creatingAgent!!, changed, close)
                        else
                            model.save(
                                changed,
                                identityTail = tail,
                                rememberCategory = rememberCategory,
                            ) {
                                close()
                            }
                    },
                    onDelete = {
                        model.delete(entry.id) {
                            editing = null
                            creatingAgent = null
                        }
                    },
                    proposalAgent = creatingAgent,
                )
            }
        }
    }
}

@Composable
fun EntryList(entries: List<Entry>, onClick: (Entry) -> Unit) {
    if (entries.isEmpty())
        Text(
            "No transactions in this period.",
            fontSize = 13.sp,
            modifier = Modifier.padding(12.dp),
        )
    entries
        .sortedWith(compareByDescending<Entry> { it.day }.thenByDescending { it.time })
        .forEach { e ->
            Glass(onClick = { onClick(e) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        e.payee.ifBlank { "Review recipient" },
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        if (e.amount > 0) money(e.amount) else "Review amount",
                        color = LocalAppTheme.current.accent,
                        fontFamily = mono,
                        fontSize = 13.sp,
                    )
                }
                Text(
                    "${e.day.ifBlank{"Review date"}} ${e.time} · ${e.category} · ${e.kind}",
                    fontSize = 11.sp,
                )
                Text(
                    "${e.owner} → ${e.account}" + (if (e.fee > 0) " · Fee ${money(e.fee)}" else ""),
                    fontSize = 11.sp,
                )
            }
        }
}

fun budgetAlerts(entries: List<Entry>, state: LedgerState): List<String> = buildList {
    state.budgets.forEach { (category, limit) ->
        val spent = entries.filter { it.category == category }.sumOf(::expense)
        if (limit > 0 && spent > limit) add("$category · ${money(spent)} / ${money(limit)}")
    }
    state.cards.forEach { card ->
        val spent = entries.filter { it.account == card.name }.sumOf(::expense)
        if (card.monthlyCap > 0 && spent > card.monthlyCap)
            add("${card.name} · ${money(spent)} / ${money(card.monthlyCap)}")
    }
    state.agents.forEach { agent ->
        val spent = entries.filter { it.owner == agent.name }.sumOf(::expense)
        if (agent.monthlyLimit > 0 && spent > agent.monthlyLimit)
            add("${agent.name} · ${money(spent)} / ${money(agent.monthlyLimit)}")
    }
}
