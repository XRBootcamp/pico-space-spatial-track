package uk.co.controlz.pico.museum.ecs

import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.atan2

/** Helpers for headings, measured in degrees around the vertical (Y) axis. */

internal const val DEGREES_PER_RADIAN = 180f / PI.toFloat()

/** The heading, in degrees, of a direction on the floor. 0 means facing +Z. */
internal fun headingOf(direction: Vector3): Float =
    atan2(direction.x, direction.z) * DEGREES_PER_RADIAN

/**
 * The shortest signed turn, in degrees, from [fromDegrees] to [toDegrees].
 * The answer is always between -180 and 180, so 350 -> 10 gives +20, not -340.
 */
internal fun angleBetween(fromDegrees: Float, toDegrees: Float): Float {
    val difference = (toDegrees - fromDegrees) % 360f // between -360 and 360
    val positive = (difference + 540f) % 360f // between 0 and 360, shifted by 180
    return positive - 180f
}

/** Turns [fromDegrees] toward [toDegrees], but by no more than [maxStepDegrees]. */
internal fun turnToward(fromDegrees: Float, toDegrees: Float, maxStepDegrees: Float): Float {
    val turn = angleBetween(fromDegrees, toDegrees)
    return fromDegrees + turn.coerceIn(-maxStepDegrees, maxStepDegrees)
}
