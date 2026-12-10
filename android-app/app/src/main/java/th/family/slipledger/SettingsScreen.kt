package th.family.slipledger

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal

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
    var walletOpen by remember { mutableStateOf(false) }
    var selectedCard by remember { mutableStateOf<String?>(null) }
    var cardEditor by remember { mutableStateOf<CardProfile?>(null) }
    var addingCard by remember { mutableStateOf(false) }
    var backup by remember { mutableStateOf<Boolean?>(null) }
    var owner by remember { mutableStateOf("") }
    var ownTail by remember { mutableStateOf("") }
    var resetSources by remember { mutableStateOf(false) }
    val accent = LocalAppTheme.current.accent
    val context = LocalContext.current
    Box(
        Modifier.fillMaxWidth().height(if (walletOpen) 340.dp else 285.dp).clickable {
            walletOpen = !walletOpen
        },
        contentAlignment = Alignment.BottomCenter,
    ) {
        state.cards.take(3).reversed().forEachIndexed { index, card ->
            val y by
                animateDpAsState(if (walletOpen) (-100 - index * 62).dp else (-90 - index * 16).dp)
            val rotation by animateFloatAsState(if (walletOpen) (index - 1) * 5f else 0f)
            Box(
                Modifier.fillMaxWidth(.84f)
                    .height(150.dp)
                    .offset(y = y)
                    .graphicsLayer { rotationZ = rotation }
                    .background(
                        if (card.type == "Virtual")
                            Brush.linearGradient(listOf(accent, Color(0xFF8AA536)))
                        else Brush.linearGradient(listOf(Color(0xFF303030), Color(0xFF080808))),
                        RoundedCornerShape(18.dp),
                    )
                    .border(1.dp, Color.Gray, RoundedCornerShape(18.dp))
                    .clickable {
                        walletOpen = true
                        selectedCard = if (selectedCard == card.name) null else card.name
                    }
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        card.name,
                        fontFamily = serif,
                        fontSize = 25.sp,
                        color = if (card.type == "Virtual") Color.Black else Color.White,
                    )
                    Text(
                        if (card.last4.isBlank()) card.type else "•• ${card.last4} · ${card.type}",
                        fontFamily = mono,
                        fontSize = 11.sp,
                        color = if (card.type == "Virtual") Color.Black else Color.White,
                    )
                }
            }
        }
        Box(
            Modifier.fillMaxWidth()
                .height(152.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFFF3EBA8), Color(0xFFFFF4C7))),
                    RoundedCornerShape(18.dp),
                )
                .padding(22.dp)
        ) {
            Column(Modifier.align(Alignment.BottomStart)) {
                Text("Your cards", color = Color(0xFF554B24), fontSize = 18.sp)
                Text(
                    "${state.accounts.size} accounts · tap to open",
                    color = Color(0xFF554B24),
                    fontFamily = mono,
                    fontSize = 10.sp,
                )
            }
            FilledTonalIconButton(
                onClick = {
                    addingCard = true
                    cardEditor = null
                },
                modifier = Modifier.align(Alignment.BottomEnd),
            ) {
                Text("+", fontSize = 26.sp)
            }
        }
    }
    if (walletOpen) {
        state.accounts.forEach { name ->
            val card = state.cards.firstOrNull { it.name == name } ?: CardProfile(name)
            val spent = entries.filter { it.account == name }.sumOf(::expense)
            Glass(onClick = { selectedCard = if (selectedCard == name) null else name }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, fontFamily = serif, fontSize = 23.sp)
                    Text(money(spent), color = accent)
                }
                if (selectedCard == name) {
                    Text("Used by ${card.users.joinToString(" · ")}", fontSize = 11.sp)
                    Text(
                        "Monthly cap ${money(card.monthlyCap)} · Credit limit ${money(card.creditLimit)}",
                        fontSize = 11.sp,
                    )
                    TextButton(
                        onClick = {
                            cardEditor = card
                            addingCard = true
                        }
                    ) {
                        Text("Edit account and limits")
                    }
                }
            }
        }
    }
    Text("CATEGORY GOALS", fontFamily = mono, fontSize = 10.sp)
    Glass {
        categories.forEach { category ->
            val limit = state.budgets[category] ?: 0
            val spent = entries.filter { it.category == category }.sumOf(::expense)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(category, fontFamily = serif, fontSize = 22.sp)
                    Text("Spent ${money(spent)}", fontSize = 10.sp, color = Color.Gray)
                }
                TextButton(
                    onClick = {
                        model.update {
                            it.copy(
                                budgets =
                                    it.budgets + (category to (limit - 50000).coerceAtLeast(0))
                            )
                        }
                    }
                ) {
                    Text("−")
                }
                Text(money(limit), fontFamily = mono, fontSize = 11.sp)
                TextButton(
                    onClick = {
                        model.update {
                            it.copy(
                                budgets =
                                    it.budgets +
                                        (category to (limit + 50000).coerceAtMost(999999999999L))
                            )
                        }
                    }
                ) {
                    Text("+")
                }
            }
            if (limit > 0) {
                val ratio = spent.toFloat() / limit
                LinearProgressIndicator(
                    progress = { ratio.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color =
                        if (ratio > 1) Color(0xFFFF8A65)
                        else if (ratio >= .8f) Color(0xFFFFDD61) else accent,
                )
                Text(
                    if (spent > limit) "Over goal by ${money(spent-limit)}"
                    else "${money(limit-spent)} left",
                    fontSize = 10.sp,
                )
            } else Text("No goal set", fontSize = 10.sp, color = Color.Gray)
            HorizontalDivider(color = Color(0xFF303030))
        }
    }
    Text("AI AGENT RULES", fontFamily = mono, fontSize = 10.sp)
    state.agents.forEach { policy ->
        val spent = entries.filter { it.owner == policy.name }.sumOf(::expense)
        fun change(transform: (AgentPolicy) -> AgentPolicy) {
            model.update { s ->
                s.copy(agents = s.agents.map { if (it.name == policy.name) transform(it) else it })
            }
        }
        Glass {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(policy.name, fontFamily = serif, fontSize = 25.sp)
                    Text(
                        if (policy.enabled) "${money(spent)} spent this month" else "Paused",
                        fontSize = 11.sp,
                    )
                }
                Switch(policy.enabled, { enabled -> change { it.copy(enabled = enabled) } })
            }
            Text(
                "Rules apply to transactions the agent records in this ledger.",
                fontSize = 10.sp,
                color = Color.Gray,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Monthly limit", modifier = Modifier.weight(1f), fontSize = 12.sp)
                TextButton(
                    onClick = {
                        change {
                            it.copy(monthlyLimit = (it.monthlyLimit - 50000).coerceAtLeast(0))
                        }
                    }
                ) {
                    Text("−")
                }
                Text(money(policy.monthlyLimit), fontFamily = mono, fontSize = 11.sp)
                TextButton(
                    onClick = {
                        change {
                            it.copy(
                                monthlyLimit = (it.monthlyLimit + 50000).coerceAtMost(999999999999L)
                            )
                        }
                    }
                ) {
                    Text("+")
                }
            }
            if (policy.monthlyLimit > 0)
                LinearProgressIndicator(
                    progress = { (spent.toFloat() / policy.monthlyLimit).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            Text("${money(policy.monthlyLimit-spent)} left · alert at 80%", fontSize = 11.sp)
            Text("Allowed accounts", fontSize = 12.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.accounts.forEach { account ->
                    FilterChip(
                        account in policy.accounts,
                        onClick = {
                            change {
                                it.copy(
                                    accounts =
                                        if (account in it.accounts) it.accounts - account
                                        else it.accounts + account
                                )
                            }
                        },
                        label = { Text(account, fontSize = 10.sp) },
                    )
                }
            }
            Text("Allowed categories", fontSize = 12.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { category ->
                    FilterChip(
                        category in policy.categories,
                        onClick = {
                            change {
                                it.copy(
                                    categories =
                                        if (category in it.categories) it.categories - category
                                        else it.categories + category
                                )
                            }
                        },
                        label = { Text(category, fontSize = 10.sp) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(policy.askBeforeSave, { ask -> change { it.copy(askBeforeSave = ask) } })
                Text("Ask me before the agent saves", fontSize = 12.sp)
            }
            Button(
                enabled =
                    policy.enabled &&
                        policy.accounts.isNotEmpty() &&
                        policy.categories.isNotEmpty(),
                onClick = { onAgentProposal(policy.name) },
            ) {
                Text("Let ${policy.name} record a transaction")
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
                model.update(onSuccess = { addingCard = false }) { s ->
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

@Composable
fun CardEditor(
    existing: CardProfile?,
    state: LedgerState,
    onDismiss: () -> Unit,
    onSave: (CardProfile) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var last4 by remember { mutableStateOf(existing?.last4 ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: "Physical") }
    var limit by remember {
        mutableStateOf(BigDecimal.valueOf(existing?.creditLimit ?: 3000000, 2).toPlainString())
    }
    var cap by remember {
        mutableStateOf(BigDecimal.valueOf(existing?.monthlyCap ?: 0, 2).toPlainString())
    }
    var users by remember { mutableStateOf(existing?.users ?: setOf("You")) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add account / card" else "Account / card details") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth()
                        .height(140.dp)
                        .background(
                            if (type == "Virtual")
                                Brush.linearGradient(
                                    listOf(LocalAppTheme.current.accent, Color(0xFF758B39))
                                )
                            else Brush.linearGradient(listOf(Color(0xFF333333), Color.Black)),
                            RoundedCornerShape(18.dp),
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Text(
                            name.ifBlank { "Your bank" },
                            fontFamily = serif,
                            fontSize = 24.sp,
                            color = if (type == "Virtual") Color.Black else Color.White,
                        )
                        Text(
                            "•• ${last4.ifBlank{"····"}}",
                            fontFamily = mono,
                            color = if (type == "Virtual") Color.Black else Color.White,
                        )
                        Text(type, color = if (type == "Virtual") Color.Black else Color.White)
                    }
                }
                OutlinedTextField(
                    name,
                    { name = it },
                    enabled = existing == null,
                    label = { Text("Account / card name") },
                )
                OutlinedTextField(
                    last4,
                    { last4 = it.filter(Char::isDigit).take(4) },
                    label = { Text("Last 4 digits (optional for an account)") },
                    singleLine = true,
                )
                Choice("Card type", listOf("Physical", "Virtual"), type) { type = it }
                OutlinedTextField(limit, { limit = it }, label = { Text("Credit limit (THB)") })
                OutlinedTextField(cap, { cap = it }, label = { Text("Monthly spending cap (THB)") })
                Text("Who can use this account", fontSize = 12.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.allOwners().forEach { person ->
                        FilterChip(
                            person in users,
                            onClick = {
                                users = if (person in users) users - person else users + person
                            },
                            label = { Text(person) },
                        )
                    }
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result =
                        runCatching {
                                val label = name.trim()
                                require(
                                    label.isNotEmpty() &&
                                        (existing != null || label !in state.accounts)
                                )
                                require(last4.isEmpty() || last4.matches(Regex("[0-9]{4}")))
                                val credit = BigDecimal(limit).movePointRight(2).longValueExact()
                                val monthly = BigDecimal(cap).movePointRight(2).longValueExact()
                                require(credit in 0..999999999999L && monthly in 0..999999999999L)
                                CardProfile(label, last4, type, credit, monthly, users)
                            }
                            .getOrNull()
                    if (result == null) error = "Check the unique name, last 4 digits and limits."
                    else onSave(result)
                }
            ) {
                Text("Save account")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
