package th.family.slipledger

import th.family.slipledger.designsystem.*
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    state: LedgerState,
    entries: List<Entry>,
    model: LedgerModel,
    galleryStatus: String,
    onGallery: () -> Unit,
    onAlbums: () -> Unit,
    onFolder: () -> Unit,
    onScan: () -> Unit,
    onDisableGallery: () -> Unit,
    onBackup: (String, Boolean) -> Unit,
    onAgentProposal: (String) -> Unit,
) {

    var walletOpen by rememberSaveable { mutableStateOf(false) }

    var selectedCard by rememberSaveable { mutableStateOf<String?>(null) }

    var cardEditor by remember { mutableStateOf<CardProfile?>(null) }

    var addingCard by remember { mutableStateOf(false) }

    var backup by remember { mutableStateOf<Boolean?>(null) }

    var owner by remember { mutableStateOf("") }

    var ownTail by remember { mutableStateOf("") }

    var resetSources by remember { mutableStateOf(false) }

    var toast by remember { mutableStateOf("") }

    val theme = LocalAppTheme.current

    val accent = theme.accent

    val context = LocalContext.current

    LaunchedEffect(toast) {
        if (toast.isNotEmpty()) {
            delay(2600)
            toast = ""
        }
    }

    val cards =
        state.accounts.map { name ->
            state.cards.firstOrNull { it.name == name } ?: CardProfile(name)
        }

    ReferenceCardFolder(
        cards,
        state.agentNames(),
        walletOpen,
        selectedCard,
        onToggle = {
            walletOpen = !walletOpen
            if (!walletOpen) selectedCard = null
        },
        onPick = { name ->
            if (!walletOpen) walletOpen = true
            else selectedCard = if (selectedCard == name) null else name
        },
        onAdd = {
            cardEditor = null
            addingCard = true
        },
    )

    val selected = cards.firstOrNull { it.name == selectedCard }

    if (selected != null) {

        val spent = entries.filter { it.account == selected.name }.sumOf(::expense)

        val ai =
            entries
                .filter { it.account == selected.name && it.owner in state.agentNames() }
                .sumOf(::expense)

        ReferencePanel(radius = 18, padding = 16) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SettingsText(selected.name, size = 22, display = true)

                SettingsText(money(spent), size = 20, display = true, color = accent)
            }

            SettingsText(
                "${selected.users.joinToString(" + ")} · AI ${money(ai)}",
                12,
                Color(0xFFA8A8A8),
            )
            TextButton(
                onClick = {
                    cardEditor = selected
                    addingCard = true
                }
            ) {
                SettingsText("Edit account and limits", 13, accent)
            }

            Row(
                Modifier.padding(top = 4.dp)
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (ai > 0 && spent > 0)
                    Box(
                        Modifier.weight((ai.toFloat() / spent).coerceIn(.001f, 1f))
                            .fillMaxHeight()
                            .background(accent)
                    )

                if (spent > ai)
                    Box(
                        Modifier.weight(
                                ((spent - ai).toFloat() / spent.coerceAtLeast(1)).coerceAtLeast(
                                    .001f
                                )
                            )
                            .fillMaxHeight()
                            .background(Color(0xFFF4F4F4))
                    )

                if (spent <= 0) Box(Modifier.fillMaxSize().background(Color(0xFF333333)))
            }
        }
    } else {

        SettingsText(
            if (walletOpen) "Tap a card to see who uses it" else "Tap the folder to see your cards",
            11,
            theme.inkAt(470f).let { it.copy(alpha = if (it == Color.White) .75f else .68f) },
            code = true,
            modifier = Modifier.fillMaxWidth(),
            centered = true,
        )

        if (toast.isNotEmpty())
            SettingsText(
                "✓ $toast",
                12,
                code = true,
                modifier =
                    Modifier.background(Color(0xD1141414), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
            )
    }

    val over = categories.count { c ->
        (state.budgets[c] ?: 0) > 0 &&
            entries.filter { it.category == c }.sumOf(::expense) > (state.budgets[c] ?: 0)
    }

    SettingsSection("CATEGORY GOALS", if (over > 0) "$over over goal" else "all on track")

    ReferencePanel(padding = 16, spacing = 0) {
        categories.forEachIndexed { index, category ->
            if (index > 0) HorizontalDivider(color = Color(0xFF1F1F1F))

            val limit = state.budgets[category] ?: 0L

            val spent = entries.filter { it.category == category }.sumOf(::expense)

            val ratio = if (limit > 0) spent.toFloat() / limit else 0f

            val shade =
                if (ratio > 1) settingsWarning(theme.blue)
                else if (ratio >= .8f) settingsSecondary(theme.blue) else accent

            Column(
                Modifier.padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SettingsText(category, 20, display = true)

                        SettingsText("${money(spent)} spent", 11, Color(0xFF8D8D8D), code = true)
                    }

                    SettingsStepper(
                        limit,
                        64,
                        "Lower $category goal",
                        "Raise $category goal",
                        minus = {
                            model.update { s ->
                                s.copy(
                                    budgets =
                                        s.budgets +
                                            (category to (limit - 50000).coerceIn(50000L, 2000000L))
                                )
                            }
                        },
                        plus = {
                            model.update { s ->
                                s.copy(
                                    budgets =
                                        s.budgets +
                                            (category to (limit + 50000).coerceIn(50000L, 2000000L))
                                )
                            }
                        },
                    )
                }

                SettingsProgress(ratio, shade)

                SettingsText(
                    if (limit <= 0) "No goal set"
                    else if (spent > limit) "Over goal by ${money(spent-limit)}"
                    else "${money(limit-spent)} left · ${(ratio*100).roundToInt()}% used",
                    12,
                    if (ratio >= .8f) shade else Color(0xFF8D8D8D),
                )
            }
        }
    }

    SettingsSection(
        "AI RULES",
        selected?.let {
            "Showing agents on ${it.last4.takeIf(String::isNotBlank)?.let { tail -> "••$tail" } ?: it.name}"
        } ?: "${state.agents.size} agents",
    )

    state.agents.forEachIndexed { index, policy ->
        val spent = entries.filter { it.owner == policy.name }.sumOf(::expense)

        val uses = selectedCard == null || selectedCard in policy.accounts

        val fade by
            animateFloatAsState(
                if (!uses) .3f else if (policy.enabled) 1f else .55f,
                tween(300),
                label = "Agent relevance",
            )

        val ratio = if (policy.monthlyLimit > 0) spent.toFloat() / policy.monthlyLimit else 0f

        val shade =
            if (ratio >= .9f) settingsWarning(theme.blue)
            else if (ratio >= .8f) settingsSecondary(theme.blue) else accent

        fun change(transform: (AgentPolicy) -> AgentPolicy) {
            model.update { s ->
                s.copy(agents = s.agents.map { if (it.name == policy.name) transform(it) else it })
            }
        }

        ReferencePanel(
            modifier = Modifier.alpha(fade),
            border = if (selectedCard != null && uses) accent else Color(0xFF1F1F1F),
            spacing = 14,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier.size(36.dp)
                        .background(
                            if (!policy.enabled) Color(0xFF333333)
                            else if (index == 0) accent else settingsAccent2(theme.blue),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SettingsText(policy.name.take(1), 13, Color.Black, weight = FontWeight.Medium)
                }

                Column(Modifier.weight(1f)) {
                    SettingsText(policy.name, 22, display = true)

                    SettingsText(
                        if (policy.enabled) "${money(spent)} spent this month"
                        else "Paused · can’t record entries",
                        12,
                        Color(0xFF8D8D8D),
                    )
                }

                SettingsSwitch(policy.enabled, "Let ${policy.name} record entries") { enabled ->
                    change { it.copy(enabled = enabled) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SettingsText(
                        "Monthly limit",
                        13,
                        Color(0xFFC6C6C6),
                        modifier = Modifier.weight(1f),
                    )

                    SettingsStepper(
                        policy.monthlyLimit,
                        74,
                        "Lower ${policy.name} limit",
                        "Raise ${policy.name} limit",
                        minus = {
                            change {
                                it.copy(
                                    monthlyLimit =
                                        (it.monthlyLimit - 50000).coerceIn(100000L, 2000000L)
                                )
                            }
                        },
                        plus = {
                            change {
                                it.copy(
                                    monthlyLimit =
                                        (it.monthlyLimit + 50000).coerceIn(100000L, 2000000L)
                                )
                            }
                        },
                    )
                }

                SettingsProgress(ratio, shade)

                SettingsText(
                    if (spent <= policy.monthlyLimit)
                        "${money(policy.monthlyLimit-spent)} left · alert at 80%"
                    else "Over limit by ${money(spent-policy.monthlyLimit)}",
                    12,
                    if (ratio >= .8f) settingsSecondary(theme.blue) else Color(0xFF8D8D8D),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsText("Cards it can use", 13, Color(0xFFC6C6C6))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    cards.forEach { card ->
                        SettingsChip(
                            if (card.last4.isBlank()) card.name else "••${card.last4}",
                            card.name in policy.accounts,
                            code = true,
                        ) {
                            change {
                                it.copy(
                                    accounts =
                                        if (card.name in it.accounts) it.accounts - card.name
                                        else it.accounts + card.name
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsText("Can buy", 13, Color(0xFFC6C6C6))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { category ->
                        SettingsChip(category, category in policy.categories) {
                            change {
                                it.copy(
                                    categories =
                                        if (category in it.categories) it.categories - category
                                        else it.categories + category
                                )
                            }
                        }
                    }
                }
            }

            val approvalLabel =
                when (policy.approvalThreshold) {
                    0L -> "Ask me before saving any amount"
                    100000L -> "Ask me before buying over THB 1,000"
                    else -> "Ask me before saving over ${money(policy.approvalThreshold)}"
                }

            Row(
                Modifier.fillMaxWidth()
                    .clickable {
                        change {
                            it.copy(askBeforeSave = !it.askBeforeSave, approvalThreshold = 100000)
                        }
                    }
                    .semantics {
                        role = Role.Switch
                        stateDescription = if (policy.askBeforeSave) "On" else "Off"
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsText(approvalLabel, 13, Color(0xFFC6C6C6), modifier = Modifier.weight(1f))

                Box(
                    Modifier.size(22.dp)
                        .background(
                            if (policy.askBeforeSave) accent else Color.Transparent,
                            RoundedCornerShape(6.dp),
                        )
                        .border(
                            1.5.dp,
                            if (policy.askBeforeSave) accent else Color(0xFF555555),
                            RoundedCornerShape(6.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (policy.askBeforeSave) SettingsText("✓", 14, Color.Black)
                }
            }
        }
    }

    SettingsSection("LEDGER TOOLS", "On-device only")

    ReferencePanel {
        SettingsText(
            "Agent rules apply only to this ledger. No bank account is connected and no payment can be made.",
            12,
            Color(0xFFA8A8A8),
        )

        state.agents.forEach { policy ->
            TextButton(
                enabled =
                    policy.enabled &&
                        policy.accounts.isNotEmpty() &&
                        policy.categories.isNotEmpty(),
                onClick = { onAgentProposal(policy.name) },
            ) {
                SettingsText("Let ${policy.name} record a transaction", 13, accent)
            }
        }

        cards.forEach { card ->
            TextButton(
                onClick = {
                    cardEditor = card
                    addingCard = true
                }
            ) {
                SettingsText("Edit ${card.name}", 13, accent)
            }
        }
    }

    Text("GALLERY & OFFLINE OCR", fontFamily = mono, fontSize = 10.sp)

    Glass {
        Text(galleryStatus, fontSize = 13.sp)

        Text(
            "Scan selected albums when the app opens and periodically in the background when Android permits.",
            fontSize = 12.sp,
        )

        Button(onClick = onGallery) { Text("Allow access / select more photos") }

        TextButton(onClick = onAlbums) { Text("Choose MAKE album") }

        TextButton(onClick = onScan) { Text("Scan now") }

        TextButton(onClick = onFolder) { Text("Connect a folder with the system picker") }

        TextButton(onClick = onDisableGallery) { Text("Pause automatic Gallery scans") }

        TextButton(
            onClick = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}"),
                    )
                )
            }
        ) {
            Text("Manage app permissions")
        }

        TextButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    )
                }
            }
        ) {
            Text("Background battery settings")
        }

        var appLock by remember { mutableStateOf(AppLock.enabled(context)) }
        val lockAvailable = remember { AppLock.available(context) }

        TextButton(
            enabled = appLock || lockAvailable,
            onClick = {
                appLock = !appLock
                AppLock.setEnabled(context, appLock)
            },
        ) {
            Text(if (appLock) "App lock on · tap to turn off" else "Lock app with fingerprint or face")
        }

        Text("My accounts · identify incoming and outgoing transfers", fontSize = 13.sp)

        Text(
            state.ownAccountTails
                .joinToString(" · ") { "••$it" }
                .ifBlank { "No account endings added" },
            fontFamily = mono,
            fontSize = 11.sp,
        )

        OutlinedTextField(
            ownTail,
            { ownTail = it.filter(Char::isDigit).take(4) },
            label = { Text("My account’s last 4 digits") },
            singleLine = true,
        )

        TextButton(
            enabled = ownTail.length == 4,
            onClick = {
                val value = ownTail

                model.update { it.copy(ownAccountTails = it.ownAccountTails + value) }

                ownTail = ""
            },
        ) {
            Text("Add my account")
        }

        FlowRow {
            state.ownAccountTails.forEach { tail ->
                InputChip(
                    selected = true,
                    onClick = {
                        model.update { it.copy(ownAccountTails = it.ownAccountTails - tail) }
                    },
                    label = { Text("••$tail ×") },
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                state.autoConfirm,
                { enabled -> model.update { it.copy(autoConfirm = enabled) } },
            )

            Text("Automatically confirm complete slips matching my accounts", fontSize = 12.sp)
        }

        Text(
            "Unclear amounts, dates, recipients or directions always go to the review inbox.",
            fontSize = 10.sp,
            color = Color.Gray,
        )

        TextButton(onClick = { resetSources = true }) {
            Text("Read previously skipped images again")
        }
    }

    Text("BACKUP & FAMILY", fontFamily = mono, fontSize = 10.sp)

    Glass {
        TextButton(onClick = { backup = false }) { Text("Create encrypted backup") }

        TextButton(onClick = { backup = true }) { Text("Restore and replace current ledger") }

        Text("Members ${state.owners.joinToString(" · ")}", fontSize = 12.sp)

        OutlinedTextField(owner, { owner = it }, label = { Text("New member name") })

        TextButton(
            onClick = {
                val value = owner.trim()

                if (value.isNotEmpty() && value !in state.allOwners()) {

                    model.update { it.copy(owners = (it.owners + value).distinct()) }

                    owner = ""
                }
            }
        ) {
            Text("Add member")
        }

        Text(
            "OpenThai 2.0 runs on your phone’s CPU. Your ledger and slip images are encrypted on this device.",
            fontSize = 11.sp,
            color = Color.Gray,
        )
    }

    if (addingCard)
        CardEditor(
            cardEditor,
            state,
            onDismiss = { addingCard = false },
            onSave = { card ->
                model.update(
                    onSuccess = {
                        addingCard = false
                        toast = "Card ••${card.last4} ${if(cardEditor==null)"added"else "updated"}"
                    }
                ) { s ->
                    val agents =
                        s.agents.map { a ->
                            a.copy(
                                accounts =
                                    if (a.name in card.users) a.accounts + card.name
                                    else a.accounts - card.name
                            )
                        }

                    s.copy(
                        accounts = (s.accounts + card.name).distinct(),
                        cards = s.cards.filterNot { it.name == card.name } + card,
                        agents = agents,
                    )
                }
            },
        )

    backup?.let { restore ->
        BackupDialog(
            restore,
            onDismiss = { backup = null },
            onContinue = { password ->
                onBackup(password, restore)

                backup = null
            },
        )
    }

    if (resetSources)
        AlertDialog(
            onDismissRequest = { resetSources = false },
            title = { Text("Rescan all album images?") },
            text = {
                Text(
                    "Previously skipped or deleted slips may be read again. Existing transactions are checked for duplicates."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        resetSources = false

                        model.update(onSuccess = { onScan() }) {
                            it.copy(
                                scannedFiles = emptyMap(),
                                seenDigests =
                                    it.entries
                                        .map { e -> e.digest }
                                        .filter { d -> d.isNotEmpty() }
                                        .toSet(),
                            )
                        }
                    }
                ) {
                    Text("Rescan")
                }
            },
            dismissButton = { TextButton(onClick = { resetSources = false }) { Text("Cancel") } },
        )
}
