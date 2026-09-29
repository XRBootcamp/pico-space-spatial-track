package uk.co.controlz.pico.museum.ecs.launch

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.EntityQueryCondition
import com.pico.spatial.core.ecs.SceneUpdateContext
import com.pico.spatial.core.ecs.System
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3

/** Moves every enabled [LaunchComponent] through its phases, one frame at a time. */
class LaunchSystem : System() {
    private val rockets = EntityQueryCondition.hasComponent(LaunchComponent::class.java)

    override fun update(context: SceneUpdateContext) {
        context.scene.queryEntity(rockets).forEach { rocket ->
            val launch = rocket.components[LaunchComponent::class.java] ?: return@forEach
            if (!launch.isEnabled) return@forEach
            val transform = rocket.components[TransformComponent::class.java] ?: return@forEach

            when (launch.phase) {
                LaunchPhase.IGNITING -> launch.waitForIgnition(context.deltaTime)
                LaunchPhase.CLIMBING -> launch.climb(rocket, transform, context.deltaTime)
                LaunchPhase.DEPARTED -> Unit
            }
        }
    }

    private fun LaunchComponent.waitForIgnition(deltaTime: Float) {
        elapsedSeconds += deltaTime
        if (elapsedSeconds < ignitionSeconds) return

        elapsedSeconds = 0f
        phase = LaunchPhase.CLIMBING
    }

    private fun LaunchComponent.climb(
        rocket: Entity,
        transform: TransformComponent,
        deltaTime: Float
    ) {
        upwardSpeed += acceleration * deltaTime
        val position = transform.position
        val newHeight = position.y + upwardSpeed * deltaTime
        transform.position = Vector3(position.x, newHeight, position.z)

        val hasLeftTheRoom = newHeight >= launchPadHeight + departureHeight
        if (!hasLeftTheRoom) return

        rocket.enabled = false
        phase = LaunchPhase.DEPARTED
    }
}
