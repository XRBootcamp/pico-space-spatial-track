package uk.co.controlz.pico.museum.ecs.launch

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType

/** The stages of a rocket launch, in order. */
enum class LaunchPhase {
    IGNITING,
    CLIMBING,
    DEPARTED
}

private const val IGNITION_SECONDS = 2.0f
private const val ACCELERATION = 0.06f
private const val DEPARTURE_HEIGHT = 1.0f

/**
 * Put on the model rocket in the Living Room scene. While enabled, [LaunchSystem] waits
 * [ignitionSeconds], then speeds the rocket upward until it has climbed [departureHeight]
 * metres, then hides it.
 *
 * Fields marked `@JsonField` are edited in the Spatial Editor; the others are runtime state.
 */
@JsonType
class LaunchComponent(
    @JsonField var isEnabled: Boolean = false,
    @JsonField var ignitionSeconds: Float = IGNITION_SECONDS,
    @JsonField var acceleration: Float = ACCELERATION,
    @JsonField var departureHeight: Float = DEPARTURE_HEIGHT,
) : Component() {
    @JsonField(ignore = true) var phase = LaunchPhase.IGNITING
    @JsonField(ignore = true) var elapsedSeconds = 0f
    @JsonField(ignore = true) var upwardSpeed = 0f
    @JsonField(ignore = true) var launchPadHeight = 0f

    override fun clone(): LaunchComponent {
        val copy = LaunchComponent(isEnabled, ignitionSeconds, acceleration, departureHeight)
        copy.phase = phase
        copy.elapsedSeconds = elapsedSeconds
        copy.upwardSpeed = upwardSpeed
        copy.launchPadHeight = launchPadHeight
        return copy
    }
}
