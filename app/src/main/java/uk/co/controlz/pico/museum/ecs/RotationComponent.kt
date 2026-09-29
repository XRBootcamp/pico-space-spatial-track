package uk.co.controlz.pico.museum.ecs

import com.pico.spatial.core.ecs.Component

private const val DEFAULT_DEGREES_PER_SECOND = 45f

/** Makes an entity turn slowly around its vertical axis. Driven by [RotationSystem]. */
class RotationComponent(
    var isEnabled: Boolean = false,
    val degreesPerSecond: Float = DEFAULT_DEGREES_PER_SECOND
) : Component() {
    override fun clone(): RotationComponent = RotationComponent(isEnabled, degreesPerSecond)
}
