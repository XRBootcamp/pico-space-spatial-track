package uk.co.controlz.pico.museum.ecs.teleport

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType
import com.pico.spatial.core.math.Vector3

private const val COOLDOWN_SECONDS = 0.35f
private const val SNAP_DEGREES = 30.0f

/**
 * Put on the museum's root entity. Lets the visitor move around a room bigger than their
 * real one: clicking the floor "teleports" them there, and flicking the thumbstick turns
 * them by [snapDegrees]. [TeleportSystem] does this by moving the whole museum.
 */
@JsonType
class TeleportComponent(
    @JsonField var isEnabled: Boolean = true,
    @JsonField var usesRightHand: Boolean = true,
    @JsonField var cooldownSeconds: Float = COOLDOWN_SECONDS,
    @JsonField var snapDegrees: Float = SNAP_DEGREES
) : Component() {
    @JsonField(ignore = true) var cooldownLeft = 0f

    /** Where the visitor asked to go; handled (and cleared) on the next frame. */
    @JsonField(ignore = true) var requestedDestination: Vector3? = null

    /** Used to turn only once per thumbstick flick, not every frame it is held. */
    @JsonField(ignore = true) var wasStickDeflected = false

    @JsonField(ignore = true) var tracking: VisitorTracking? = null

    /** Gives back this component's share of the headset/controller tracking. */
    fun stopTracking() {
        if (tracking == null) return
        tracking = null
        VisitorTracking.release()
    }

    override fun clone(): TeleportComponent {
        val copy = TeleportComponent(
            isEnabled = isEnabled,
            usesRightHand = usesRightHand,
            cooldownSeconds = cooldownSeconds,
            snapDegrees = snapDegrees,
        )
        copy.cooldownLeft = cooldownLeft
        copy.requestedDestination = requestedDestination
        copy.wasStickDeflected = wasStickDeflected
        return copy
    }
}

/** Call on the museum root when the stage closes. */
internal fun Entity.stopTeleportTracking() {
    components[TeleportComponent::class.java]?.stopTracking()
}

/**
 * Asks to move the visitor to [destination] (in metres). Ignored unless [clicked] is the
 * floor, so clicking a wall or an exhibit doesn't teleport.
 */
internal fun Entity.requestTeleport(clicked: Entity, destination: Vector3) {
    if (!clicked.isFloor()) return
    val teleport = findTeleportComponent() ?: return
    teleport.requestedDestination = destination
}

/** Searches this entity and everything below it for the [TeleportComponent]. */
private fun Entity.findTeleportComponent(): TeleportComponent? {
    val own = components[TeleportComponent::class.java]
    if (own != null) return own
    return getChildren().firstNotNullOfOrNull { child -> child.findTeleportComponent() }
}
