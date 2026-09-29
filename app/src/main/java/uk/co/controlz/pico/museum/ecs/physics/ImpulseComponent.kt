package uk.co.controlz.pico.museum.ecs.physics

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.RigidBodyComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.simulation.RigidBodyMode
import com.pico.spatial.core.math.Vector3

/**
 * Tiny lift applied with every push, so an exhibit resting on the floor is moved clear of
 * it and the physics engine wakes it up.
 */
private const val WAKE_NUDGE_METERS = 0.03f

/**
 * A push waiting to be applied. [impulse] adds one; [ImpulseSystem] turns it into
 * velocity on the next frame and then removes it.
 */
class ImpulseComponent(
    var linear: Vector3 = Vector3.ZERO,
    var angular: Vector3 = Vector3.ZERO,
) : Component() {
    override fun clone(): ImpulseComponent = ImpulseComponent(linear, angular)
}

/**
 * Pushes this entity in [direction] at [speed] metres per second, with an optional
 * [spin]. Pushes in the same frame add together.
 */
internal fun Entity.impulse(direction: Vector3, speed: Float, spin: Float = 0f) {
    // Kinematic for one frame so we can move it by hand; ImpulseSystem makes it dynamic again.
    components[RigidBodyComponent::class.java]?.rigidBodyMode = RigidBodyMode.KINEMATIC

    val transform = components[TransformComponent::class.java]
    if (transform != null) {
        val nudge = (direction + Vector3.UP) * WAKE_NUDGE_METERS
        transform.position = transform.position + nudge
    }

    var pending = components[ImpulseComponent::class.java]
    if (pending == null) {
        pending = ImpulseComponent()
        components.set(pending)
    }
    pending.linear += direction * speed
    pending.angular += Vector3.cross(direction, Vector3.UP) * spin
}
