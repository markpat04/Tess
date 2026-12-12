package th.family.slipledger.designsystem

import androidx.compose.animation.core.CubicBezierEasing

/** Reference motion curves, copied value for value from the prototype. */
object ReferenceMotion {
    val ease = CubicBezierEasing(.25f, .1f, .25f, 1f)
    val card = CubicBezierEasing(.34f, 1.7f, .5f, 1f)
    val panel = CubicBezierEasing(.34f, 1.5f, .5f, 1f)
    val fan = CubicBezierEasing(.2f, .9f, .25f, 1.15f)
    val sheet = CubicBezierEasing(.2f, .9f, .25f, 1.1f)
}
