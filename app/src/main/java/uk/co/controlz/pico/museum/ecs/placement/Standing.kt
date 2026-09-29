package uk.co.controlz.pico.museum.ecs.placement

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import uk.co.controlz.pico.museum.ecs.orientAndScale

/**
 * Like `orientAndFit`, but instead of centring the model it stands it up: the bottom of the
 * model sits on its parent's origin, so the parent can be placed on a floor or table.
 */
internal fun Entity.orientAndStand(
    orientation: EulerAngles,
    extentMeters: Float,
    relativeTo: Entity? = null
) {
    val scaled = orientAndScale(orientation, extentMeters, relativeTo) ?: return
    val bounds = scaled.boundsBeforeScaling
    val scale = scaled.scale
    scaled.transform.setPosition(
        Vector3(-bounds.center.x * scale, -bounds.min.y * scale, -bounds.center.z * scale)
    )
}

/** Scales the model so it is [heightMeters] tall, and stands its bottom on the parent's origin. */
internal fun Entity.standAtHeight(heightMeters: Float, relativeTo: Entity? = null) {
    val transform = components[TransformComponent::class.java] ?: return
    val bounds = getVisualBounds(relativeTo = relativeTo)
    if (bounds.size.y <= 0f) return

    val scale = heightMeters / bounds.size.y
    transform.setScaleVector(Vector3(scale))
    transform.setPosition(
        Vector3(-bounds.center.x * scale, -bounds.min.y * scale, -bounds.center.z * scale)
    )
}
