package th.family.slipledger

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
    var page by rememberSaveable { mutableStateOf(0) }
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var creatingAgent by remember { mutableStateOf<String?>(null) }
    var themeDialog by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf<MoneyNode?>(null) }
    var aiOnly by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var submittedQuery by rememberSaveable { mutableStateOf("") }
    val entries = state.entries.filter { it.confirmed && it.day.startsWith(month) }
    val baseGraph = remember(entries) { MoneyGraph.from(entries) }
    val answer =
        remember(submittedQuery, entries, state.agents, state.cards, state.budgets) {
            if (submittedQuery.isBlank()) null
            else LocalAgent.answer(submittedQuery, entries, state)
        }
    val theme = appThemes[state.theme.coerceIn(appThemes.indices)]
    val accent = theme.accent
    val scheme =
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF101610),
            surface = Color(0xFF1B1C1E),
            background = Color(0xFF121314),
            onSurface = Color.White,
        )
    MaterialTheme(colorScheme = scheme, typography = prototypeTypography) {
        CompositionLocalProvider(LocalAppTheme provides theme) {
            Scaffold(
                modifier = Modifier.background(theme.brush),
                containerColor = Color.Transparent,
                contentColor = theme.ink,
                topBar = {
                    Row(
                        Modifier.fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (page == 0) "MAKE · OFFLINE"
                                else listOf("", "FLOW", "GRAPH", "Transactions", "SETTINGS")[page],
                                fontFamily = mono,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                when (page) {
                                    0 -> "Day ${LocalDate.now().dayOfMonth}"
                                    1,
                                    2 -> money(baseGraph.total)
                                    3 -> "Transactions"
                                    else -> "Cards & AI rules"
                                },
                                fontFamily = serif,
                                fontSize = 30.sp,
                            )
                        }
                        IconPill("◐", "Background colour") { themeDialog = true }
                        IconPill("+", "Add manually") {
                            editing = Entry(day = LocalDate.now().toString())
                            creatingAgent = null
                        }
                        TextButton(onClick = { page = 3 }) {
                            Text(
                                "Transactions" +
                                    (state.entries
                                        .count { !it.confirmed }
                                        .takeIf { it > 0 }
                                        ?.let { " ($it)" } ?: ""),
                                color = theme.ink,
                                fontSize = 11.sp,
                            )
                        }
                    }
                },
                bottomBar = {
                    Box(
                        Modifier.fillMaxWidth()
                            .background(Color.Transparent)
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(40.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xBBDADADA), Color(0x99777777))
                                    )
                                )
                                .border(1.dp, Color(0xBBFFFFFF), RoundedCornerShape(40.dp))
                                .padding(7.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            listOf(0 to "Home", 1 to "Flow", 4 to "Settings").forEach {
                                (index, label) ->
                                val active =
                                    if (index == 1) page == 1 || page == 2 else page == index
                                TextButton(
                                    onClick = {
                                        page = index
                                        selected = null
                                        submittedQuery = ""
                                    },
                                    modifier =
                                        Modifier.weight(1f)
                                            .clip(RoundedCornerShape(32.dp))
                                            .background(
                                                if (active) Color(0xFF111213) else Color.Transparent
                                            ),
                                ) {
                                    Text(
                                        listOf("⌂", "≋", "☼")[if (index == 4) 2 else index] +
                                            "  " +
                                            label,
                                        color = if (active) accent else Color(0xFF333333),
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                },
            ) { padding ->
                Column(
                    Modifier.fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (page != 4) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                onClick = {
                                    month = YearMonth.parse(month).minusMonths(1).toString()
                                    selected = null
                                    submittedQuery = ""
                                }
                            ) {
                                Text("‹", color = theme.ink)
                            }
                            Text(month, fontFamily = mono, fontSize = 12.sp)
                            TextButton(
                                onClick = {
                                    month = YearMonth.parse(month).plusMonths(1).toString()
                                    selected = null
                                    submittedQuery = ""
                                }
                            ) {
                                Text("›", color = theme.ink)
                            }
                        }
                    }
                    if (busy) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text("Processing on your phone…", fontSize = 12.sp)
                    }
                    if (message.isNotBlank())
                        Row(
                            Modifier.fillMaxWidth()
                                .background(Color(0xDD1A1B1D), RoundedCornerShape(16.dp))
                                .padding(start = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                message,
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 2,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { model.message.value = "" }) { Text("×") }
                        }
                    when (page) {
                        0 -> {
                            if (state.entries.isEmpty())
                                Glass {
                                    Text(
                                        "Start with a MAKE slip",
                                        fontFamily = serif,
                                        fontSize = 24.sp,
                                    )
                                    Text(
                                        "Allow Gallery access and choose your MAKE album to read the last 30 days, or select a slip.",
                                        fontSize = 13.sp,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = onGallery) { Text("Allow Gallery") }
                                        TextButton(onClick = onImport) { Text("Choose a slip") }
                                    }
                                }
                            val alerts = budgetAlerts(entries, state)
                            if (alerts.isNotEmpty())
                                TextButton(onClick = { page = 4 }) {
                                    Text(
                                        "● ${alerts.size} ALERTS · TAP TO VIEW",
                                        color = theme.ink,
                                        fontFamily = mono,
                                        fontSize = 10.sp,
                                    )
                                }
                            WheelDashboard(
                                baseGraph,
                                state,
                                selected,
                                aiOnly,
                                onSelect = { selected = if (it == selected) null else it },
                                onCenter = {
                                    if (selected != null) selected = null else aiOnly = !aiOnly
                                },
                            )
                            val relevant =
                                baseGraph.paths.filter { p ->
                                    (selected == null || selected in p.nodes) &&
                                        (!aiOnly || p.nodes[0].name in state.agentNames())
                                }
                            val pager = rememberPagerState(pageCount = { 3 })
                            HorizontalPager(
                                pager,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 215.dp),
                                pageSpacing = 8.dp,
                                beyondViewportPageCount = 1,
                            ) { card ->
                                when (card) {
                                    0 ->
                                        MoneyDetails(
                                            MoneyGraph(relevant),
                                            selected,
                                            onSelect = {
                                                selected = if (it == selected) null else it
                                            },
                                        )
                                    1 ->
                                        Glass {
                                            Text(
                                                "Card limits",
                                                fontFamily = serif,
                                                fontSize = 24.sp,
                                            )
                                            state.accounts.forEach { account ->
                                                val cardInfo =
                                                    state.cards.firstOrNull { it.name == account }
                                                val spent =
                                                    entries
                                                        .filter { it.account == account }
                                                        .sumOf(::expense)
                                                Text("$account · ${money(spent)}", fontSize = 12.sp)
                                                val cap = cardInfo?.monthlyCap ?: 0
                                                if (cap > 0) {
                                                    LinearProgressIndicator(
                                                        progress = {
                                                            (spent.toFloat() / cap).coerceIn(0f, 1f)
                                                        },
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                    Text(
                                                        "Monthly cap ${money(cap)}",
                                                        fontSize = 11.sp,
                                                    )
                                                }
                                            }
                                        }
                                    else ->
                                        Glass {
                                            Text(
                                                "Category goals",
                                                fontFamily = serif,
                                                fontSize = 24.sp,
                                            )
                                            categories.forEach { cat ->
                                                val spent =
                                                    entries
                                                        .filter { it.category == cat }
                                                        .sumOf(::expense)
                                                val budget = state.budgets[cat] ?: 0
                                                Text(
                                                    "$cat · ${money(spent)}" +
                                                        (if (budget > 0) " / ${money(budget)}"
                                                        else ""),
                                                    fontSize = 12.sp,
                                                )
                                                if (budget > 0)
                                                    LinearProgressIndicator(
                                                        progress = {
                                                            (spent.toFloat() / budget).coerceIn(
                                                                0f,
                                                                1f,
                                                            )
                                                        },
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                            }
                                        }
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                repeat(3) { i ->
                                    Box(
                                        Modifier.padding(3.dp)
                                            .size(if (pager.currentPage == i) 14.dp else 5.dp, 5.dp)
                                            .background(
                                                if (pager.currentPage == i) theme.ink
                                                else theme.ink.copy(alpha = .3f),
                                                CircleShape,
                                            )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(enabled = !busy, onClick = onImport) {
                                    Text("Read MAKE slip")
                                }
                                OutlinedButton(
                                    enabled = !busy,
                                    onClick = { editing = Entry(day = LocalDate.now().toString()) },
                                ) {
                                    Text("Add manually")
                                }
                            }
                        }
                        1,
                        2 -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = page == 1,
                                    onClick = { page = 1 },
                                    label = { Text("≋ Flow") },
                                )
                                FilterChip(
                                    selected = page == 2,
                                    onClick = { page = 2 },
                                    label = { Text("⌘ Graph") },
                                )
                            }
                            val highlighted =
                                answer?.graph
                                    ?: baseGraph.let { g ->
                                        MoneyGraph(
                                            g.paths.filter { p ->
                                                selected == null || selected in p.nodes
                                            }
                                        )
                                    }
                            if (page == 1)
                                FlowChart(
                                    baseGraph,
                                    selected,
                                    onSelect = {
                                        selected = if (selected == it) null else it
                                        submittedQuery = ""
                                    },
                                )
                            else
                                ForceGraph(
                                    baseGraph,
                                    selected,
                                    answer?.matches,
                                    onSelect = {
                                        selected = if (selected == it) null else it
                                        submittedQuery = ""
                                    },
                                )
                            Glass {
                                OutlinedTextField(
                                    query,
                                    { query = it },
                                    label = { Text("Ask AI · Which account paid for Food?") },
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingIcon = {
                                        TextButton(
                                            onClick = {
                                                submittedQuery = query
                                                selected = null
                                            }
                                        ) {
                                            Text("↑")
                                        }
                                    },
                                )
                                if (answer != null) {
                                    Text(answer.text, fontSize = 13.sp)
                                    TextButton(
                                        onClick = {
                                            submittedQuery = ""
                                            query = ""
                                        }
                                    ) {
                                        Text("Clear question")
                                    }
                                }
                                Text(
                                    "Answers use your saved transactions and local rules.",
                                    fontSize = 10.sp,
                                    color = Color.LightGray,
                                )
                            }
                            MoneyDetails(
                                highlighted,
                                selected,
                                onSelect = {
                                    selected = if (selected == it) null else it
                                    submittedQuery = ""
                                },
                            )
                            val shownIds = highlighted.paths.flatMap { it.entryIds }.toSet()
                            EntryList(entries.filter { it.id in shownIds }) {
                                editing = it
                                creatingAgent = null
                            }
                        }
                        3 -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(enabled = !busy, onClick = onImport) { Text("Read slip") }
                                OutlinedButton(
                                    enabled = !busy,
                                    onClick = { editing = Entry(day = LocalDate.now().toString()) },
                                ) {
                                    Text("Add transaction")
                                }
                            }
                            Search(filter) { filter = it }
                            val pending = state.entries.filter { !it.confirmed }
                            if (pending.isNotEmpty()) {
                                Text("Review inbox (${pending.size})", fontSize = 20.sp)
                                EntryList(pending) {
                                    editing = it
                                    creatingAgent = null
                                }
                            }
                            Glass {
                                Text("Net spending ${money(entries.sumOf(::expense))}")
                                Text(
                                    "Income ${money(entries.filter{it.kind=="Income"}.sumOf{it.amount})}",
                                    fontSize = 12.sp,
                                )
                            }
                            EntryList(
                                entries.filter { e ->
                                    filter.isBlank() ||
                                        listOf(e.owner, e.account, e.category, e.payee).any {
                                            it.contains(filter, true)
                                        }
                                }
                            ) {
                                editing = it
                                creatingAgent = null
                            }
                        }
                        4 ->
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
                                            day = LocalDate.now().toString(),
                                            owner = name,
                                            account =
                                                state.agents
                                                    .first { it.name == name }
                                                    .accounts
                                                    .firstOrNull() ?: "MAKE",
                                        )
                                },
                            )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            if (themeDialog)
                ThemeDialog(
                    state.theme,
                    onDismiss = { themeDialog = false },
                    onSelect = { index ->
                        model.update { it.copy(theme = index) }
                        themeDialog = false
                    },
                )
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
                    onSave = { changed, ownTail, rememberCategory ->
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
                                identityTail = ownTail,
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
fun IconPill(text: String, description: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0x55FFFFFF),
        border = BorderStroke(1.dp, Color(0xAAFFFFFF)),
        modifier = Modifier.padding(horizontal = 3.dp).size(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text,
                color = LocalAppTheme.current.ink,
                fontSize = 20.sp,
                modifier = Modifier.semantics { contentDescription = description },
            )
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
        if (limit > 0 && spent >= limit * .8) add("$category · ${money(spent)} / ${money(limit)}")
    }
    state.cards.forEach { card ->
        val spent = entries.filter { it.account == card.name }.sumOf(::expense)
        if (card.monthlyCap > 0 && spent >= card.monthlyCap * .8)
            add("${card.name} · ${money(spent)} / ${money(card.monthlyCap)}")
    }
    state.agents.forEach { agent ->
        val spent = entries.filter { it.owner == agent.name }.sumOf(::expense)
        if (agent.monthlyLimit > 0 && spent >= agent.monthlyLimit * .8)
            add("${agent.name} · ${money(spent)} / ${money(agent.monthlyLimit)}")
    }
}

@Composable
fun MoneyDetails(graph: MoneyGraph, selected: MoneyNode?, onSelect: (MoneyNode) -> Unit) {
    val stage =
        when (selected?.stage) {
            0 -> 2
            1 -> 0
            2 -> 3
            3 -> 0
            else -> 0
        }
    val grouped =
        graph.paths
            .groupBy { it.nodes[stage] }
            .map { (node, paths) -> node to paths.sumOf { it.amount } }
            .sortedByDescending { abs(it.second) }
    Glass {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                selected?.name ?: "All spending",
                fontFamily = serif,
                fontSize = 24.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                money(graph.total),
                color = LocalAppTheme.current.accent,
                fontFamily = serif,
                fontSize = 22.sp,
            )
        }
        Text("Tap a row to follow the money.", fontSize = 10.sp, color = Color.Gray)
        if (grouped.isEmpty()) Text("No confirmed spending yet.", fontSize = 12.sp)
        val max = grouped.maxOfOrNull { abs(it.second) }?.coerceAtLeast(1) ?: 1
        grouped.forEach { (node, amount) ->
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(node) }.padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(node.name, modifier = Modifier.weight(1f), fontSize = 12.sp, maxLines = 2)
                Box(Modifier.width(65.dp).height(4.dp).background(Color.DarkGray, CircleShape)) {
                    Box(
                        Modifier.fillMaxHeight()
                            .fillMaxWidth((abs(amount).toFloat() / max).coerceIn(0f, 1f))
                            .background(LocalAppTheme.current.accent, CircleShape)
                    )
                }
                Text(
                    money(amount),
                    fontFamily = mono,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
    }
}
