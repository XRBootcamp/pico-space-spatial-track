package uk.co.controlz.pico.museum.ecs.spin

import com.pico.spatial.core.ecs.EntityQueryCondition
import com.pico.spatial.core.ecs.SceneUpdateContext
import com.pico.spatial.core.ecs.System
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles

/** Every frame, spins each entity that has an enabled [SpinComponent]. */
class SpinSystem : System() {
    private val spinningEntities = EntityQueryCondition.hasComponent(SpinComponent::class.java)

    override fun update(context: SceneUpdateContext) {
        context.scene.queryEntity(spinningEntities).forEach { entity ->
            val spin = entity.components[SpinComponent::class.java] ?: return@forEach
            if (!spin.isEnabled) return@forEach
            val transform = entity.components[TransformComponent::class.java] ?: return@forEach

            val degreesThisFrame = spin.degreesPerSecond * context.deltaTime
            transform.quaternion *= EulerAngles(degreesThisFrame, 0f, 0f).toQuat()
        }
    }
}
