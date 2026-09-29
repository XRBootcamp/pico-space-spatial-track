package uk.co.controlz.pico.museum.ecs.teleport

import com.pico.spatial.core.ecs.EntityQueryCondition
import com.pico.spatial.core.ecs.SceneUpdateContext
import com.pico.spatial.core.ecs.System
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.abs
import kotlin.math.sign

/** How far the thumbstick must be pushed sideways (0 to 1) to count as a flick. */
private const val STICK_DEADZONE = 0.6f

/**
 * Handles teleporting and snap-turning. In a full VR stage the visitor's real position
 * can't be changed, so instead the whole museum is moved and turned around them.
 */
class TeleportSystem : System() {
    private val teleporters = EntityQueryCondition.hasComponent(TeleportComponent::class.java)

    override fun update(context: SceneUpdateContext) {
        context.scene.queryEntity(teleporters).forEach { museum ->
            val teleport = museum.components[TeleportComponent::class.java] ?: return@forEach
            val transform = museum.components[TransformComponent::class.java] ?: return@forEach
            if (!teleport.isEnabled) {
                teleport.stopTracking()
                return@forEach
            }
            val visitor = teleport.startTrackingIfNeeded()

            teleport.cooldownLeft = (teleport.cooldownLeft - context.deltaTime).coerceAtLeast(0f)
            snapTurn(visitor, teleport, transform)
            teleportIfRequested(visitor, teleport, transform)
        }
    }

    private fun TeleportComponent.startTrackingIfNeeded(): VisitorTracking {
        val existing = tracking
        if (existing != null) return existing
        val started = VisitorTracking.acquire()
        tracking = started
        return started
    }

    /** Turns the museum around the visitor's head when the thumbstick is flicked sideways. */
    private fun snapTurn(
        visitor: VisitorTracking,
        teleport: TeleportComponent,
        transform: TransformComponent
    ) {
        val stickX = visitor.stickX(teleport.usesRightHand)
        val isDeflected = abs(stickX) > STICK_DEADZONE
        val wasDeflected = teleport.wasStickDeflected
        teleport.wasStickDeflected = isDeflected
        val isNewFlick = isDeflected && !wasDeflected
        if (!isNewFlick) return

        val turn = EulerAngles(yaw = teleport.snapDegrees * sign(stickX)).toQuat()
        val head = visitor.headPosition
        val pivot = Vector3(head.x, 0f, head.z)
        val offsetFromPivot = transform.position - pivot
        transform.position = pivot + turn.rotateVector(offsetFromPivot)
        transform.quaternion = turn * transform.quaternion
    }

    /**
     * Moves the museum so the requested spot ends up under the visitor's head.
     * Only moves on the floor plane (x and z), never up or down.
     */
    private fun teleportIfRequested(
        visitor: VisitorTracking,
        teleport: TeleportComponent,
        transform: TransformComponent
    ) {
        val destination = teleport.requestedDestination ?: return
        teleport.requestedDestination = null
        if (teleport.cooldownLeft > 0f) return

        val head = visitor.headPosition
        val shift = Vector3(head.x - destination.x, 0f, head.z - destination.z)
        transform.position = transform.position + shift
        teleport.cooldownLeft = teleport.cooldownSeconds
    }
}
