package uk.co.controlz.pico.museum.ecs.gravity

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.PhysicsWorldComponent
import com.pico.spatial.core.ecs.RigidBodyComponent
import com.pico.spatial.core.math.Vector3
import uk.co.controlz.pico.museum.ecs.forEachDescendant
import uk.co.controlz.pico.museum.ecs.physics.impulse

/** Any gravity weaker than this (closer to zero) counts as "floating". */
private const val FLOATING_ABOVE = -5f

/** True if the stage's gravity is currently switched to low gravity. */
internal fun isFloating(stage: Entity): Boolean {
    val world = stage.components[PhysicsWorldComponent::class.java] ?: return false
    val gravity = world.gravity ?: return false
    return gravity.y > FLOATING_ABOVE
}

/**
 * Makes sure the stage has a physics world (which holds the gravity setting),
 * creating one if needed, and returns it.
 */
internal fun Entity.installPhysicsWorld(): PhysicsWorldComponent {
    val existing = components[PhysicsWorldComponent::class.java]
    if (existing != null) return existing
    val world = PhysicsWorldComponent()
    components.set(world)
    return world
}

/**
 * Switches gravity on the [stage]. Going to low gravity also gives every exhibit a gentle
 * push upward so they start to float.
 */
internal fun GravityButtonComponent.toggleGravity(stage: Entity) {
    pressSecondsLeft = pressSeconds
    val world = stage.installPhysicsWorld()
    if (isFloating(stage)) {
        world.gravity = Vector3(0f, earthGravity, 0f)
        return
    }

    stage.forEachDescendant { part ->
        val body = part.components[RigidBodyComponent::class.java] ?: return@forEachDescendant
        body.linearDamping = linearDamping
        body.angularDamping = angularDamping
        part.impulse(Vector3.UP, liftSpeed)
    }
    world.gravity = Vector3(0f, planetGravity, 0f)
}
