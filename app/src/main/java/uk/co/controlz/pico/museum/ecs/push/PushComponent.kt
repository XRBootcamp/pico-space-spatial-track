package uk.co.controlz.pico.museum.ecs.push

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.RigidBodyComponent
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType
import com.pico.spatial.core.math.Vector3
import uk.co.controlz.pico.museum.ecs.findAncestorWithComponent
import uk.co.controlz.pico.museum.ecs.physics.impulse
import uk.co.controlz.pico.museum.ecs.teleport.VisitorTracking

/** A controller points along its local -Z axis. */
private val CONTROLLER_FORWARD = Vector3(0f, 0f, -1f)

private const val COOLDOWN_SECONDS = 0.25f
private const val PUSH_SPEED = 0.8f
private const val SPIN_SPEED = 0.6f
private const val SCENE_ROOT = "Root"

/**
 * Settings for pushing floating exhibits, put on the museum's `Root` entity.
 * While gravity is off, clicking an exhibit shoves it away in the direction the
 * controller is pointing (see [pushAwayFrom]).
 */
@JsonType
class PushComponent(
    @JsonField var isEnabled: Boolean = true,
    @JsonField var usesRightHand: Boolean = true,
    @JsonField var pushSpeed: Float = PUSH_SPEED,
    @JsonField var spinSpeed: Float = SPIN_SPEED,
    @JsonField var cooldownSeconds: Float = COOLDOWN_SECONDS,
) : Component() {
    @JsonField(ignore = true) var lastPushMillis = 0L
    @JsonField(ignore = true) var tracking: VisitorTracking? = null

    /** Gives back this component's share of the headset/controller tracking. */
    fun stopTracking() {
        if (tracking == null) return
        tracking = null
        VisitorTracking.release()
    }

    override fun clone(): PushComponent {
        val copy = PushComponent(
            isEnabled = isEnabled,
            usesRightHand = usesRightHand,
            pushSpeed = pushSpeed,
            spinSpeed = spinSpeed,
            cooldownSeconds = cooldownSeconds,
        )
        copy.lastPushMillis = lastPushMillis
        return copy
    }
}

/** Call on the museum when the stage closes. */
internal fun Entity.stopPushTracking() {
    components[PushComponent::class.java]?.stopTracking()
}

/**
 * Pushes the exhibit that this clicked entity belongs to (the nearest parent with a
 * rigid body). Returns true if something was pushed.
 */
internal fun Entity.pushAwayFrom(
    visitor: VisitorTracking,
    museum: Entity,
    atMillis: Long
): Boolean {
    val settings = museum.findPushSettings()
    if (!settings.isEnabled) return false

    val cooldownMillis = (settings.cooldownSeconds * 1000f).toLong()
    val isCoolingDown = atMillis - settings.lastPushMillis < cooldownMillis
    if (isCoolingDown) return false

    val exhibit = findAncestorWithComponent<RigidBodyComponent>() ?: return false
    val direction = pushDirection(visitor, settings, exhibit)
    if (direction.length() <= 0f) return false

    exhibit.impulse(direction.normalize(), settings.pushSpeed, settings.spinSpeed)
    settings.lastPushMillis = atMillis
    return true
}

/** The way the controller points; if it isn't tracked, straight out from the visitor's head. */
private fun pushDirection(
    visitor: VisitorTracking,
    settings: PushComponent,
    exhibit: Entity
): Vector3 {
    val controllerRotation = visitor.pose(settings.usesRightHand)?.rotation
    if (controllerRotation != null) {
        return controllerRotation.rotateVector(CONTROLLER_FORWARD)
    }
    val exhibitCenter = exhibit.getVisualBounds(relativeTo = null).center
    return exhibitCenter - visitor.headPosition
}

/** The [PushComponent] on the museum (or its `Root` child), or default settings if none. */
private fun Entity.findPushSettings(): PushComponent {
    val own = components[PushComponent::class.java]
    if (own != null) return own
    val onRoot = findEntity(SCENE_ROOT)?.components?.get(PushComponent::class.java)
    return onRoot ?: PushComponent()
}
