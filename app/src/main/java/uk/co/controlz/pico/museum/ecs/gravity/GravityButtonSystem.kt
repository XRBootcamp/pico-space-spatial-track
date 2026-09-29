package uk.co.controlz.pico.museum.ecs.gravity

import com.pico.spatial.core.ecs.EntityQueryCondition
import com.pico.spatial.core.ecs.SceneUpdateContext
import com.pico.spatial.core.ecs.System
import com.pico.spatial.core.ecs.TransformComponent
import kotlin.math.PI
import kotlin.math.sin

/** Animates the gravity button: it squashes down and springs back up after each press. */
class GravityButtonSystem : System() {
    private val buttons = EntityQueryCondition.hasComponent(GravityButtonComponent::class.java)

    override fun update(context: SceneUpdateContext) {
        context.scene.queryEntity(buttons).forEach { entity ->
            val button = entity.components[GravityButtonComponent::class.java] ?: return@forEach
            val transform = entity.components[TransformComponent::class.java] ?: return@forEach
            val restScale = button.restScale ?: transform.scaleVector
            button.restScale = restScale
            if (button.pressSecondsLeft <= 0f) return@forEach

            button.pressSecondsLeft =
                (button.pressSecondsLeft - context.deltaTime).coerceAtLeast(0f)

            // progress goes 0 -> 1 over the press. sin(0..PI) goes 0 -> 1 -> 0,
            // so the button squashes down and then comes back up.
            val progress = 1f - button.pressSecondsLeft / button.pressSeconds
            val squash = sin(progress * PI.toFloat()) * button.pressDepth
            transform.scaleVector = restScale * (1f - squash)
        }
    }
}
