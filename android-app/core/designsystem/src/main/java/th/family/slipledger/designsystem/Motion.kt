package th.family.slipledger.designsystem

import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fintech motion kit (issue #15). Every effect is restrained (short, soft, no overshoot), is read
 * in the draw phase only, and draws its content untouched once it is at rest, so resting frames
 * stay pixel-identical (ADR 0002). Motion is off when the system animator scale is 0.
 */
object Motion {
    /** Soft decelerate used by every kit effect. No overshoot. */
    val soft = CubicBezierEasing(.2f, 0f, 0f, 1f)
    const val PRESS_SCALE = .97f
    const val ROLL_MS = 260
    const val REVEAL_MS = 520
    const val HIGHLIGHT_MS = 700
    const val SHIMMER_MS = 1200

    /** True when the user asked the system to remove animations (animator duration scale 0). */
    fun reduced(context: android.content.Context): Boolean =
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
}

/** Overrides the system reduce-motion setting; null means read it from the system. */
val LocalReduceMotion = staticCompositionLocalOf<Boolean?> { null }

@Composable
fun reduceMotion(): Boolean {
    val override = LocalReduceMotion.current
    val context = LocalContext.current
    // Read on every composition so a change of the system setting applies without a restart.
    return override ?: Motion.reduced(context)
}

/** Haptics for the kit. Uses View feedback so it follows the system haptic setting. */
class MotionHaptics(private val view: View) {
    fun tick() = view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    fun press() = view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    fun saved() = view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    fun error() = view.performHapticFeedback(HapticFeedbackConstants.REJECT)
}

@Composable fun rememberMotionHaptics(): MotionHaptics {
    val view = LocalView.current
    return remember(view) { MotionHaptics(view) }
}

/** Press-scale with a stiff, non-bouncy spring plus a light tick on press. */
@Composable
fun Modifier.pressMotion(source: InteractionSource, haptic: Boolean = true): Modifier {
    val reduced = reduceMotion()
    val haptics = rememberMotionHaptics()
    val pressScale = remember { Animatable(1f) }
    LaunchedEffect(source, reduced) {
        source.interactions.collect { interaction ->
            val pressed = interaction is PressInteraction.Press
            if (pressed && haptic) haptics.press()
            if (reduced) return@collect
            val target = if (pressed) Motion.PRESS_SCALE else 1f
            pressScale.animateTo(
                target,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }
    return drawWithContent {
        val s = pressScale.value
        if (s == 1f) drawContent() else scale(s) { this@drawWithContent.drawContent() }
    }
}

/**
 * Rolls content in vertically when [value] changes, like a digit counter. At rest the content is
 * drawn as is.
 */
@Composable
fun Modifier.rollingValue(value: Any?): Modifier {
    val reduced = reduceMotion()
    val progress = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(value) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (reduced) return@LaunchedEffect progress.snapTo(1f)
        progress.snapTo(0f)
        progress.animateTo(1f, tween(Motion.ROLL_MS, easing = Motion.soft))
    }
    return drawWithContent {
        val p = progress.value
        if (p == 1f) drawContent()
        else
            clipRect {
                translate(top = (1f - p) * size.height * .45f) {
                    this@drawWithContent.drawContent()
                }
            }
    }
}

/** Left-to-right reveal for chart paths on first show. */
@Composable
fun Modifier.pathReveal(key: Any? = Unit): Modifier {
    val reduced = reduceMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key, reduced) {
        if (reduced) progress.snapTo(1f)
        else progress.animateTo(1f, tween(Motion.REVEAL_MS, easing = Motion.soft))
    }
    return drawWithContent {
        val p = progress.value
        if (p >= 1f) drawContent()
        else clipRect(right = size.width * p) { this@drawWithContent.drawContent() }
    }
}

/** Brief soft highlight wash over an amount after it changes (e.g. after a scan fills it). */
@Composable
fun Modifier.amountHighlight(value: Any?, color: Color = Color.White): Modifier {
    val reduced = reduceMotion()
    val glow = remember { Animatable(0f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(value) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (reduced) return@LaunchedEffect
        glow.snapTo(.14f)
        glow.animateTo(0f, tween(Motion.HIGHLIGHT_MS, easing = Motion.soft))
    }
    return drawWithContent {
        drawContent()
        val g = glow.value
        if (g > 0f) drawRoundRect(color.copy(alpha = g), cornerRadius = CornerRadius(6.dp.toPx()))
    }
}

/** Shimmer band sweeping across content while a scan runs. Nothing is drawn when inactive. */
@Composable
fun Modifier.scanShimmer(active: Boolean, corner: Dp = 0.dp): Modifier {
    val reduced = reduceMotion()
    val phase = remember { Animatable(0f) }
    LaunchedEffect(active, reduced) {
        phase.snapTo(0f)
        if (!active || reduced) return@LaunchedEffect
        while (true) {
            phase.snapTo(0f)
            phase.animateTo(1f, tween(Motion.SHIMMER_MS, easing = Motion.soft))
        }
    }
    return drawWithContent {
        drawContent()
        val p = phase.value
        if (active && !reduced && p > 0f && p < 1f) {
            val band = size.width * .5f
            val x = -band + (size.width + band) * p
            drawRoundRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = .14f), Color.Transparent),
                    start = Offset(x, 0f),
                    end = Offset(x + band, 0f),
                ),
                cornerRadius = CornerRadius(corner.toPx()),
            )
        }
    }
}
