package uk.co.controlz.pico.museum.ecs

import com.pico.spatial.core.ecs.EntityQueryCondition
import com.pico.spatial.core.ecs.SceneUpdateContext
import com.pico.spatial.core.ecs.System
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles

/** Every frame, turns each entity that has an enabled [RotationComponent]. */
class RotationSystem : System() {
    private val rotatingEntities = EntityQueryCondition.hasComponent(RotationComponent::class.java)

    override fun update(context: SceneUpdateContext) {
        context.scene.queryEntity(rotatingEntities).forEach { entity ->
            val rotation = entity.components[RotationComponent::class.java] ?: return@forEach
            if (!rotation.isEnabled) return@forEach
            val transform = entity.components[TransformComponent::class.java] ?: return@forEach

            val degreesThisFrame = rotation.degreesPerSecond * context.deltaTime
            transform.quaternion *= EulerAngles(0f, degreesThisFrame, 0f).toQuat()
        }
    }
}
