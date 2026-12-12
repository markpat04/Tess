package th.family.slipledger

import th.family.slipledger.designsystem.*
import android.view.WindowManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

internal fun settingsAccent2(blue: Boolean) = if (blue) Color(0xFF6E5BE6) else Color(0xFF9DB83F)

internal fun settingsSecondary(blue: Boolean) = if (blue) Color(0xFFAEB9FF) else Color(0xFFFFDD61)

internal fun settingsWarning(blue: Boolean) = if (blue) Color(0xFFE08AD8) else Color(0xFFFF8A65)

private val fanEasing = CubicBezierEasing(.2f, .9f, .25f, 1.15f)
private val sheetEasing = CubicBezierEasing(.2f, .9f, .25f, 1.1f)
private val settingsWhite = Color(0xFFF4F4F4)

private fun wholeMoney(value: Long) = NumberFormat.getIntegerInstance(Locale.US).format(value / 100)

@Composable
internal fun SettingsText(
    text: String,
    size: Int = 13,
    color: Color = settingsWhite,
    code: Boolean = false,
    display: Boolean = false,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    weight: FontWeight = if (code) FontWeight.Medium else FontWeight.Normal,
) {
    Text(
        text,
        modifier,
        color = color,
        fontFamily = if (display) serif else if (code) mono else sans,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight =
            when {
                display -> (size + 4).sp
                code -> (size * 1.3f).sp
                else -> (size * 1.2f).sp
            },
        textAlign = if (centered) TextAlign.Center else null,
    )
}

@Composable
internal fun ReferencePanel(
    modifier: Modifier = Modifier,
    radius: Int = 22,
    padding: Int = 16,
    spacing: Int = 6,
    border: Color = Color(0xFF1F1F1F),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Color(0xB8141414), RoundedCornerShape(radius.dp))
            .border(1.dp, border, RoundedCornerShape(radius.dp))
            .padding(horizontal = padding.dp, vertical = if (spacing == 0) 6.dp else padding.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.dp),
        content = content,
    )
}

@Composable
internal fun SettingsSection(title: String, note: String = "") {
    val ink = LocalAppTheme.current.inkAt(470f)
    val sub = ink.copy(alpha = if (ink == Color.White) .75f else .68f)
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        SettingsText(title, 11, sub, code = true)
        SettingsText(note, 11, sub, code = true, modifier = Modifier.widthIn(max = 190.dp))
    }
}

@Composable
internal fun SettingsStepper(
    value: Long,
    valueWidth: Int,
    minusLabel: String,
    plusLabel: String,
    minus: () -> Unit,
    plus: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SettingsStepButton("−", minusLabel, minus)
        SettingsText(
            wholeMoney(value),
            13,
            code = true,
            centered = true,
            modifier = Modifier.width(valueWidth.dp),
        )
        SettingsStepButton("+", plusLabel, plus)
    }
}

@Composable
private fun SettingsStepButton(label: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp)
            .clip(CircleShape)
            .border(1.dp, Color(0xFF333333), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        SettingsText(label, 16)
    }
}

@Composable
internal fun SettingsProgress(ratio: Float, color: Color) {
    val width by animateFloatAsState(ratio.coerceIn(0f, 1f), tween(300), label = "Goal progress")
    Box(
        Modifier.fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF222222))
    ) {
        if (width > 0f) Box(Modifier.fillMaxWidth(width).fillMaxHeight().background(color))
    }
}

@Composable
internal fun SettingsChip(
    label: String,
    selected: Boolean,
    code: Boolean = false,
    onClick: () -> Unit,
) {
    val color = LocalAppTheme.current.accent
    Box(
        Modifier.height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) color.copy(alpha = .12f) else Color.Transparent)
            .border(1.dp, if (selected) color else Color(0xFF333333), RoundedCornerShape(16.dp))
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics { stateDescription = if (selected) "Selected" else "Not selected" }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        SettingsText(label, 12, if (selected) color else Color(0xFF8D8D8D), code = code)
    }
}

@Composable
internal fun SettingsSwitch(enabled: Boolean, label: String, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (enabled) 23.dp else 3.dp, tween(200), label = "Switch knob")
    Box(
        Modifier.size(50.dp, 30.dp)
            .clip(CircleShape)
            .background(if (enabled) LocalAppTheme.current.accent else Color(0xFF333333))
            .clickable(role = Role.Switch) { onChange(!enabled) }
            .semantics {
                contentDescription = label
                stateDescription = if (enabled) "On" else "Off"
            }
    ) {
        Box(Modifier.offset(x, 3.dp).size(24.dp).background(Color.Black, CircleShape))
    }
}

private class FolderShape(private val back: Boolean) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        if (back) {
            path.moveTo(0f, 50f)
            path.quadraticTo(0f, 36f, 14f, 36f)
            path.lineTo(196f, 36f)
            path.quadraticTo(208f, 36f, 216f, 26f)
            path.lineTo(226f, 12f)
            path.quadraticTo(234f, 0f, 248f, 0f)
            path.lineTo(316f, 0f)
            path.quadraticTo(330f, 0f, 330f, 14f)
            path.lineTo(330f, 236f)
            path.quadraticTo(330f, 250f, 316f, 250f)
            path.lineTo(14f, 250f)
            path.quadraticTo(0f, 250f, 0f, 236f)
        } else {
            path.moveTo(0f, 36f)
            path.quadraticTo(0f, 22f, 14f, 22f)
            path.lineTo(88f, 22f)
            path.quadraticTo(100f, 22f, 108f, 32f)
            path.lineTo(118f, 46f)
            path.quadraticTo(124f, 54f, 136f, 54f)
            path.lineTo(316f, 54f)
            path.quadraticTo(330f, 54f, 330f, 68f)
            path.lineTo(330f, 176f)
            path.quadraticTo(330f, 190f, 316f, 190f)
            path.lineTo(14f, 190f)
            path.quadraticTo(0f, 190f, 0f, 176f)
        }
        path.close()
        val matrix = Matrix()
        matrix.scale(size.width / 330f, size.height / if (back) 250f else 190f)
        path.transform(matrix)
        return Outline.Generic(path)
    }
}

@Composable
internal fun ReferenceCardFolder(
    cards: List<CardProfile>,
    aiNames: Set<String>,
    open: Boolean,
    selected: String?,
    onToggle: () -> Unit,
    onPick: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val cream = if (theme.blue) Color(0xFFDCE2FF) else Color(0xFFF2E3A8)
    val ink = if (theme.blue) Color(0xFF22285E) else Color(0xFF5A4A10)
    val glass = if (theme.blue) Color(0xFFE2E7FF) else Color(0xFFFFF8D6)
    Box(
        Modifier.fillMaxWidth().height(400.dp).padding(bottom = 30.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(Modifier.size(330.dp, 300.dp)) {
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .size(330.dp, 250.dp)
                    .shadow(18.dp, FolderShape(true))
                    .background(settingsSecondary(theme.blue), FolderShape(true))
            )
            cards.take(3).forEachIndexed { index, card ->
                val targetY = listOf(-140f, -93f, -46f)[index]
                val targetRotation = listOf(-5f, 1f, 6f)[index]
                val y by
                    animateFloatAsState(
                        if (open) targetY else 0f,
                        tween(550, easing = fanEasing),
                        label = "Card fan position",
                    )
                val rotation by
                    animateFloatAsState(
                        if (open) targetRotation else 0f,
                        tween(550, easing = fanEasing),
                        label = "Card fan rotation",
                    )
                val scale by
                    animateFloatAsState(
                        if (selected == card.name) 1.04f else 1f,
                        tween(550, easing = fanEasing),
                        label = "Card focus",
                    )
                Box(
                    Modifier.offset(30.dp, (70 + index * 16).dp)
                        .size(270.dp, 170.dp)
                        .graphicsLayer {
                            translationY = y.dp.toPx()
                            rotationZ = rotation
                            scaleX = scale
                            scaleY = scale
                        }
                        .then(
                            if (selected == card.name)
                                Modifier.border(
                                    2.dp,
                                    if (index == 2) settingsWhite else theme.accent,
                                    RoundedCornerShape(16.dp),
                                )
                            else Modifier
                        )
                        .shadow(10.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPick(card.name) }
                        .semantics {
                            contentDescription =
                                "Card ${card.name}${card.last4.takeIf(String::isNotBlank)?.let { " ending $it" }.orEmpty()}"
                            stateDescription =
                                if (selected == card.name) "Selected" else "Not selected"
                        }
                ) {
                    ReferenceCardFace(card, index, preview = false)
                }
            }
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .size(330.dp, 190.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = .55f), glass.copy(alpha = .85f))
                        ),
                        FolderShape(false),
                    )
            )
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .size(330.dp, 136.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics {
                        contentDescription = "Open your cards"
                        stateDescription = if (open) "Open" else "Closed"
                    }
            ) {
                Column(
                    Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SettingsText("Your cards", 17, ink, weight = FontWeight.Medium)
                    SettingsText(
                        "${cards.size} cards · ${cards.count { card -> card.users.any { it in aiNames } }} used by AI",
                        11,
                        ink,
                        code = true,
                    )
                }
            }
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
                    .size(48.dp)
                    .shadow(6.dp, CircleShape)
                    .background(Brush.radialGradient(listOf(Color.White, cream)), CircleShape)
                    .clickable(role = Role.Button, onClick = onAdd)
                    .semantics { contentDescription = "Add a card" },
                contentAlignment = Alignment.Center,
            ) {
                ReferenceIcon("plus", ink, Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun ReferenceCardFace(card: CardProfile, index: Int = 0, preview: Boolean = false) {
    val theme = LocalAppTheme.current
    val virtual = card.type == "Virtual"
    val light = !virtual && index == 1
    val ink = if (virtual || light) Color(0xFF111111) else settingsWhite
    val gradient =
        when {
            virtual -> listOf(theme.accent, settingsAccent2(theme.blue))
            light -> listOf(Color(0xFFEFEFEC), Color(0xFFBDBDB8))
            preview -> listOf(Color(0xFF2A2A2A), Color(0xFF050505))
            else -> listOf(darkInk, Color.Black)
        }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.linearGradient(gradient))
            .border(
                1.dp,
                Color.White.copy(alpha = .18f),
                RoundedCornerShape(if (preview) 14.dp else 16.dp),
            )
    ) {
        Box(
            Modifier.offset(170.dp, (-140).dp)
                .size(260.dp)
                .background(Color.White.copy(alpha = if (light) .3f else .05f), CircleShape)
        )
        Row(
            Modifier.fillMaxWidth()
                .padding(horizontal = if (preview) 14.dp else 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            SettingsText(
                card.name.ifBlank { "Your bank" },
                if (preview) 18 else 19,
                ink,
                display = true,
                modifier = Modifier.weight(1f),
            )
            SettingsText(
                if (preview) "${card.type.uppercase()} · THB ${wholeMoney(card.creditLimit)}/MO"
                else if (virtual) "VIRTUAL" else if (light) "PLATINUM" else "EVERYDAY",
                if (preview) 8 else 9,
                ink.copy(alpha = .7f),
                code = true,
            )
        }
        if (!preview)
            SettingsText(
                "Used by ${card.users.joinToString(" + ")}",
                8,
                ink.copy(alpha = .55f),
                code = true,
                modifier = Modifier.offset(16.dp, 38.dp),
            )
        Box(
            Modifier.offset(if (preview) 14.dp else 16.dp, if (preview) 56.dp else 66.dp)
                .size(if (preview) 30.dp else 34.dp, if (preview) 22.dp else 26.dp)
                .background(
                    Brush.linearGradient(
                        if (theme.blue) listOf(Color(0xFFE3E7FA), Color(0xFF99A3CC))
                        else listOf(Color(0xFFE8D9A8), Color(0xFFB89B5E))
                    ),
                    RoundedCornerShape(6.dp),
                )
        )
        SettingsText(
            "•••• •••• •••• ${card.last4.ifBlank { "····" }}",
            if (preview) 14 else 15,
            ink,
            code = true,
            modifier =
                Modifier.offset(if (preview) 14.dp else 16.dp, if (preview) 92.dp else 106.dp),
        )
        SettingsText(
            if (preview) card.users.joinToString(" + ").uppercase().ifBlank { "NOBODY YET" }
            else card.users.firstOrNull().orEmpty().uppercase(),
            if (preview) 9 else 11,
            ink.copy(alpha = if (preview) .7f else 1f),
            code = preview,
            modifier =
                Modifier.align(Alignment.BottomStart)
                    .padding(
                        start = if (preview) 14.dp else 16.dp,
                        bottom = if (preview) 11.dp else 12.dp,
                    ),
        )
        if (!preview)
            Row(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 10.dp)) {
                Box(
                    Modifier.size(22.dp)
                        .background(
                            (if (light) Color.Black else theme.accent).copy(alpha = .85f),
                            CircleShape,
                        )
                )
                Box(
                    Modifier.offset(x = (-9).dp)
                        .size(22.dp)
                        .background(
                            (if (light) Color.Black else theme.accent).copy(alpha = .45f),
                            CircleShape,
                        )
                )
            }
    }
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
        mutableStateOf(existing?.creditLimit?.coerceIn(500000L, 50000000L) ?: 3000000L)
    }
    var users by remember { mutableStateOf(existing?.users ?: setOf("You")) }
    var monthlyCap by remember {
        mutableStateOf(BigDecimal.valueOf(existing?.monthlyCap ?: 0L, 2).toPlainString())
    }
    var error by remember { mutableStateOf("") }
    val enter = remember { Animatable(0f) }
    val scrim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(380, easing = sheetEasing)) }
    LaunchedEffect(Unit) { scrim.animateTo(.45f, tween(250)) }
    val accent = LocalAppTheme.current.accent
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.apply {
                setDimAmount(0f)
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }
        Box(Modifier.fillMaxSize().imePadding()) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = scrim.value))
                    .clickable(onClick = onDismiss)
            )
            Column(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { translationY = (1 - enter.value) * size.height }
                    .background(
                        Color(0xF0121212),
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    )
                    .border(
                        1.dp,
                        Color.White.copy(alpha = .08f),
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .size(38.dp, 4.dp)
                        .background(Color(0xFF3A3A3A), RoundedCornerShape(2.dp))
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        SettingsText(
                            if (existing == null) "NEW CARD" else "CARD DETAILS",
                            11,
                            Color(0xFF8D8D8D),
                            code = true,
                        )
                        SettingsText(
                            if (existing == null) "Add a card" else "Edit a card",
                            28,
                            display = true,
                        )
                    }
                    Box(
                        Modifier.size(34.dp)
                            .border(1.dp, Color(0xFF333333), CircleShape)
                            .clickable(onClick = onDismiss)
                            .semantics { contentDescription = "Close" },
                        contentAlignment = Alignment.Center,
                    ) {
                        ReferenceIcon(
                            "plus",
                            settingsWhite,
                            Modifier.size(14.dp).graphicsLayer { rotationZ = 45f },
                        )
                    }
                }
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .size(250.dp, 150.dp)
                        .shadow(10.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    ReferenceCardFace(
                        CardProfile(name, last4, type, limit, existing?.monthlyCap ?: 0, users),
                        preview = true,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsText("Bank / card name", 12, Color(0xFFC6C6C6))
                    SettingsInput(
                        name,
                        {
                            name = it
                            error = ""
                        },
                        "e.g. Lumen Bank",
                        enabled = existing == null,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingsText("Last 4 digits", 12, Color(0xFFC6C6C6))
                        SettingsInput(
                            last4,
                            {
                                last4 = it.filter(Char::isDigit).take(4)
                                error = ""
                            },
                            "0000",
                            numeric = true,
                            error = error.isNotEmpty(),
                        )
                    }
                    Column(
                        Modifier.weight(1.3f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SettingsText("Monthly credit line", 12, Color(0xFFC6C6C6))
                        Row(
                            Modifier.fillMaxWidth()
                                .height(40.dp)
                                .border(1.dp, Color(0xFF333333), RoundedCornerShape(12.dp))
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SettingsStepButton("−", "Lower credit line") {
                                limit = (limit - 500000L).coerceIn(500000L, 50000000L)
                            }
                            SettingsText(wholeMoney(limit), 13, code = true)
                            SettingsStepButton("+", "Raise credit line") {
                                limit = (limit + 500000L).coerceIn(500000L, 50000000L)
                            }
                        }
                    }
                }
                if (existing != null)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingsText("Monthly spending cap (THB)", 12, Color(0xFFC6C6C6))
                        SettingsInput(
                            monthlyCap,
                            {
                                monthlyCap = it
                                error = ""
                            },
                            "0.00",
                            decimal = true,
                        )
                        SettingsText("Zero means no monthly cap.", 11, Color(0xFF8D8D8D))
                    }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsText("Card type", 12, Color(0xFFC6C6C6))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Physical", "Virtual").forEach { value ->
                            SettingsChip(value, type == value) { type = value }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsText("Who can use it", 12, Color(0xFFC6C6C6))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.allOwners().forEach { user ->
                            SettingsChip(user, user in users) {
                                users = if (user in users) users - user else users + user
                            }
                        }
                    }
                }
                SettingsText(
                    error.ifBlank { "Only the last 4 digits are kept in the app." },
                    11,
                    if (error.isEmpty()) Color(0xFF6E6E6E)
                    else settingsWarning(LocalAppTheme.current.blue),
                    code = true,
                )
                Box(
                    Modifier.fillMaxWidth()
                        .height(48.dp)
                        .background(accent, RoundedCornerShape(24.dp))
                        .clickable(role = Role.Button) {
                            val label = name.trim().ifBlank { "Card ••$last4" }
                            val cap = runCatching {
                                BigDecimal(monthlyCap).movePointRight(2).longValueExact()
                            }
                                .getOrNull()
                            if (!last4.matches(Regex("[0-9]{4}")))
                                error = "Enter the last 4 digits of the card."
                            else if (existing == null && label in state.accounts)
                                error = "Choose a unique card name."
                            else if (cap == null || cap !in 0L..999999999999L)
                                error = "Enter a valid monthly cap with at most two decimals."
                            else onSave(CardProfile(label, last4, type, limit, cap, users))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    SettingsText(
                        if (existing == null) "Add card" else "Save card",
                        15,
                        Color(0xFF0A0A0A),
                        weight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsInput(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    numeric: Boolean = false,
    error: Boolean = false,
    enabled: Boolean = true,
    decimal: Boolean = false,
) {
    BasicTextField(
        value,
        onChange,
        Modifier.fillMaxWidth()
            .height(40.dp)
            .background(Color(0xFF0E0E0E), RoundedCornerShape(12.dp))
            .border(
                1.dp,
                if (error) settingsWarning(LocalAppTheme.current.blue) else Color(0xFF333333),
                RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp),
        enabled = enabled,
        singleLine = true,
        textStyle =
            TextStyle(
                color = settingsWhite,
                fontFamily = if (numeric || decimal) mono else sans,
                fontSize = if (numeric || decimal) 15.sp else 14.sp,
            ),
        keyboardOptions =
            KeyboardOptions(
                keyboardType =
                    if (decimal) KeyboardType.Decimal
                    else if (numeric) KeyboardType.Number else KeyboardType.Text
            ),
        cursorBrush = SolidColor(LocalAppTheme.current.accent),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty())
                    SettingsText(placeholder, 14, Color(0xFF666666), code = numeric)
                inner()
            }
        },
    )
}
