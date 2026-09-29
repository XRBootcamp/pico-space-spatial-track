package uk.co.controlz.pico.museum.ecs.gravity

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType
import com.pico.spatial.core.math.Vector3

/** Gravity in metres per second squared (negative = downward). The Moon's is used for "off". */
private const val PLANET_GRAVITY = -1.62f
private const val EARTH_GRAVITY = -9.81f

private const val LIFT_SPEED = 0.25f
private const val LINEAR_DAMPING = 0.05f
private const val ANGULAR_DAMPING = 0.05f
private const val PRESS_DEPTH = 0.15f
private const val PRESS_SECONDS = 0.25f

/**
 * The big "Don't Push" button in `Museum.usda`. Pressing it switches the museum between
 * Earth gravity and low gravity, where exhibits float up and can be pushed around.
 * [GravityButtonSystem] squashes the button briefly when pressed.
 */
@JsonType
class GravityButtonComponent(
    @JsonField var isEnabled: Boolean = true,
    @JsonField var planetGravity: Float = PLANET_GRAVITY,
    @JsonField var earthGravity: Float = EARTH_GRAVITY,
    @JsonField var liftSpeed: Float = LIFT_SPEED,
    @JsonField var linearDamping: Float = LINEAR_DAMPING,
    @JsonField var angularDamping: Float = ANGULAR_DAMPING,
    @JsonField var pressDepth: Float = PRESS_DEPTH,
    @JsonField var pressSeconds: Float = PRESS_SECONDS,
) : Component() {
    /** Seconds left of the press animation; 0 when not being pressed. */
    @JsonField(ignore = true) var pressSecondsLeft = 0f

    /** The button's normal scale, remembered the first time the system sees it. */
    @JsonField(ignore = true) var restScale: Vector3? = null

    override fun clone(): GravityButtonComponent {
        val copy = GravityButtonComponent(
            isEnabled = isEnabled,
            planetGravity = planetGravity,
            earthGravity = earthGravity,
            liftSpeed = liftSpeed,
            linearDamping = linearDamping,
            angularDamping = angularDamping,
            pressDepth = pressDepth,
            pressSeconds = pressSeconds,
        )
        copy.pressSecondsLeft = pressSecondsLeft
        copy.restScale = restScale
        return copy
    }
}
