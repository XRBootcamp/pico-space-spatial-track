package uk.co.controlz.pico.museum.ecs.physics

import com.pico.spatial.core.ecs.EntityQueryCondition
import com.pico.spatial.core.ecs.PhysicsVelocityComponent
import com.pico.spatial.core.ecs.RigidBodyComponent
import com.pico.spatial.core.ecs.SceneUpdateContext
import com.pico.spatial.core.ecs.System
import com.pico.spatial.core.ecs.simulation.RigidBodyMode
import com.pico.spatial.core.math.Vector3

/**
 * Applies pending [ImpulseComponent]s: hands the body back to the physics engine and
 * adds the push to whatever velocity it already had.
 */
class ImpulseSystem : System() {
    private val pushedEntities = EntityQueryCondition.hasComponent(ImpulseComponent::class.java)

    override fun update(context: SceneUpdateContext) {
        context.scene.queryEntity(pushedEntities).forEach { entity ->
            val impulse = entity.components[ImpulseComponent::class.java] ?: return@forEach

            val body = entity.components[RigidBodyComponent::class.java]
            if (body != null) {
                body.rigidBodyMode = RigidBodyMode.DYNAMIC
                body.isAffectedByGravity = true
            }

            val current = entity.components[PhysicsVelocityComponent::class.java]
            val linear = (current?.linearVelocity ?: Vector3.ZERO) + impulse.linear
            val angular = (current?.angularVelocity ?: Vector3.ZERO) + impulse.angular
            entity.components.set(PhysicsVelocityComponent(linear, angular))

            entity.components.remove(ImpulseComponent::class.java)
        }
    }
}
