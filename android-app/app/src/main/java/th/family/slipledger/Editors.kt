package th.family.slipledger

import th.family.slipledger.designsystem.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun EntryEditor(
    entry: Entry,
    state: LedgerState,
    busy: Boolean,
    model: LedgerModel,
    onDismiss: () -> Unit,
    onSave: (Entry, String?, Boolean) -> Unit,
    onDelete: () -> Unit,
    proposalAgent: String? = null,
) {
    var amount by
        remember(entry.id) {
            mutableStateOf(
                if (entry.amount > 0) BigDecimal.valueOf(entry.amount, 2).toPlainString() else ""
            )
        }
    var payee by remember(entry.id) { mutableStateOf(entry.payee) }
    var day by remember(entry.id) { mutableStateOf(entry.day) }
    var time by remember(entry.id) { mutableStateOf(entry.time) }
    var fee by
        remember(entry.id) { mutableStateOf(BigDecimal.valueOf(entry.fee, 2).toPlainString()) }
    var category by remember(entry.id) { mutableStateOf(entry.category) }
    var owner by remember(entry.id) { mutableStateOf(entry.owner) }
    var account by remember(entry.id) { mutableStateOf(entry.account) }
    var kind by remember(entry.id) { mutableStateOf(entry.kind) }
    var rememberCategory by remember(entry.id) { mutableStateOf(true) }
    var ownTail by remember(entry.id) { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    var showImage by remember { mutableStateOf(false) }
    val bitmap by
        produceState<android.graphics.Bitmap?>(null, entry.evidence) {
            value = runCatching { model.evidence(entry) }.getOrNull()
        }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (entry.confirmed) "Edit transaction" else "Review transaction") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap!!.asImageBitmap(),
                        "Original slip image",
                        modifier =
                            Modifier.fillMaxWidth().height(140.dp).clickable { showImage = true },
                    )
                    Text("Tap to enlarge", fontSize = 10.sp)
                }
                if (entry.ocr.isNotEmpty())
                    Text(
                        "OpenThai 2.0 · Check the amount, recipient and direction before confirming.",
                        fontSize = 12.sp,
                    )
                OutlinedTextField(
                    amount,
                    { amount = it },
                    label = { Text("Amount (THB)") },
                    singleLine = true,
                )
                OutlinedTextField(payee, { payee = it }, label = { Text("Recipient / shop") })
                OutlinedTextField(
                    day,
                    { day = it },
                    label = { Text("Date yyyy-MM-dd") },
                    singleLine = true,
                )
                OutlinedTextField(
                    time,
                    { time = it },
                    label = { Text("Time HH:mm (optional)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    fee,
                    { fee = it },
                    label = { Text("Fee (THB)") },
                    singleLine = true,
                )
                Choice("Type", listOf("Expense", "Income", "Transfer", "Refund"), kind) {
                    kind = it
                }
                Choice("Category", categories, category) { category = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(rememberCategory, { rememberCategory = it })
                    Text("Remember this recipient’s category", fontSize = 12.sp)
                }
                if (proposalAgent == null) Choice("Person", state.allOwners(), owner) { owner = it }
                else Text("Agent: $proposalAgent")
                Choice("Account", state.accounts, account) { account = it }
                if (entry.senderTail.isNotBlank() && entry.senderTail !in state.ownAccountTails)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            ownTail == entry.senderTail,
                            { ownTail = if (it) entry.senderTail else null },
                        )
                        Text(
                            "The sending account ending ${entry.senderTail} is mine",
                            fontSize = 12.sp,
                        )
                    }
                if (
                    entry.recipientTail.isNotBlank() &&
                        entry.recipientTail !in state.ownAccountTails
                )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            ownTail == entry.recipientTail,
                            { ownTail = if (it) entry.recipientTail else null },
                        )
                        Text(
                            "The receiving account ending ${entry.recipientTail} is mine",
                            fontSize = 12.sp,
                        )
                    }
                if (entry.reference.isNotEmpty())
                    Text("Reference ${entry.reference}", fontSize = 10.sp)
                if (entry.ocr.isNotEmpty()) {
                    var showText by remember { mutableStateOf(false) }
                    TextButton(onClick = { showText = !showText }) {
                        Text(if (showText) "Hide OCR text" else "Show OCR text")
                    }
                    if (showText) Text(entry.ocr, fontSize = 11.sp)
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                if (state.entries.any { it.id == entry.id })
                    TextButton(enabled = !busy, onClick = { deleting = true }) {
                        Text("Delete transaction")
                    }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    val values = runCatching {
                        require(amount.matches(Regex("[0-9]+(\\.[0-9]{1,2})?")))
                        val n = BigDecimal(amount).movePointRight(2).longValueExact()
                        require(n in 1..999999999999L)
                        val f = BigDecimal(fee).movePointRight(2).longValueExact()
                        require(f in 0..999999999999L)
                        LocalDate.parse(day)
                        if (time.isNotBlank()) LocalTime.parse(time)
                        require(payee.isNotBlank())
                        n to f
                    }
                        .getOrNull()
                    if (values == null) error = "Check the amount, recipient, date, time and fee."
                    else {
                        val changed =
                            entry.copy(
                                amount = values.first,
                                fee = values.second,
                                payee = payee.trim(),
                                day = day,
                                time = time,
                                category = category,
                                owner = owner,
                                account = account,
                                kind = kind,
                                confirmed = true,
                            )
                        val activeOwner = proposalAgent ?: changed.owner
                        val policy = state.agents.firstOrNull { it.name == activeOwner }
                        val reason =
                            if (
                                policy != null &&
                                    state.entries.none { it.id == entry.id && it.confirmed }
                            )
                                LocalAgent.violation(
                                    policy,
                                    changed.copy(owner = activeOwner),
                                    state,
                                )
                            else null
                        if (reason != null) error = reason
                        else onSave(changed, ownTail, rememberCategory)
                    }
                },
            ) {
                Text(
                    if (
                        proposalAgent != null &&
                            state.agents
                                .firstOrNull { it.name == proposalAgent }
                                ?.let {
                                    it.requiresApproval(
                                        amount.toBigDecimalOrNull()?.movePointRight(2)?.toLong()
                                            ?: 0L
                                    )
                                } == true
                    )
                        "Send for approval"
                    else "Confirm and save"
                )
            }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Close") } },
    )
    if (deleting)
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete this transaction?") },
            text = {
                Text(
                    "Totals and graphs will update. Automatic scans will continue to skip this image."
                )
            },
            confirmButton = { Button(enabled = !busy, onClick = onDelete) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } },
        )
    if (showImage && bitmap != null)
        Dialog(
            onDismissRequest = { showImage = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            var zoom by remember { mutableFloatStateOf(1f) }
            var x by remember { mutableFloatStateOf(0f) }
            var y by remember { mutableFloatStateOf(0f) }
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Image(
                    bitmap!!.asImageBitmap(),
                    "Enlarged original slip",
                    modifier =
                        Modifier.fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, scale, _ ->
                                    zoom = (zoom * scale).coerceIn(1f, 6f)
                                    x += pan.x
                                    y += pan.y
                                }
                            }
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = x
                                translationY = y
                            },
                )
                TextButton(
                    onClick = { showImage = false },
                    modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding(),
                ) {
                    Text("Close image")
                }
            }
        }
}

@Composable
fun AlbumDialog(
    albums: List<GalleryAlbum>,
    selected: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit,
) {
    var checked by remember(albums) { mutableStateOf(selected) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose your MAKE album") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Choose the album where MAKE saves slips. The first scan covers 30 days, then follows new images in this album.",
                    fontSize = 12.sp,
                )
                if (albums.isEmpty())
                    Text("No accessible albums. Allow more photos or select a slip manually.")
                albums.forEach { album ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            checked =
                                if (album.id in checked) checked - album.id else checked + album.id
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            album.id in checked,
                            { checked = if (it) checked + album.id else checked - album.id },
                        )
                        Text("${album.name} (${album.count})", fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(checked) }) { Text("Save and scan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ThemeDialog(selected: Int, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Background colour") },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                appThemes.forEachIndexed { index, theme ->
                    Column(
                        Modifier.width(72.dp).clickable { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(42.dp)
                                .background(theme.brush, RoundedCornerShape(24.dp))
                                .border(
                                    if (index == selected) 3.dp else 1.dp,
                                    if (index == selected) theme.accent else Color.Gray,
                                    RoundedCornerShape(24.dp),
                                )
                        )
                        Text(theme.name, fontSize = 9.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun BackupDialog(restore: Boolean, onDismiss: () -> Unit, onContinue: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (restore) "Restore and replace current ledger" else "Encrypted backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (restore)
                        "Enter the backup password. Your current ledger is replaced only after a successful restore."
                    else
                        "Use at least 10 characters and keep the password separate. Backups contain transactions and settings. Slip images stay on this phone.",
                    fontSize = 12.sp,
                )
                OutlinedTextField(
                    password,
                    { password = it },
                    label = { Text("Backup password") },
                    visualTransformation = PasswordVisualTransformation(),
                )
                if (!restore)
                    OutlinedTextField(
                        repeat,
                        { repeat = it },
                        label = { Text("Repeat password") },
                        visualTransformation = PasswordVisualTransformation(),
                    )
            }
        },
        confirmButton = {
            Button(
                enabled = password.length >= 10 && (restore || password == repeat),
                onClick = { onContinue(password) },
            ) {
                Text("Choose file")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
