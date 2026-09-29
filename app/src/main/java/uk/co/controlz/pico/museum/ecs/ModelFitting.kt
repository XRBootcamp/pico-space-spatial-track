package uk.co.controlz.pico.museum.ecs

import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3

/**
 * The exhibit models come in all sizes and orientations. These helpers turn a model the
 * right way up and scale it so its largest side is a chosen length.
 */

/** The result of [orientAndScale]: what was changed, and the model's size before scaling. */
internal class ScaledModel(
    val transform: TransformComponent,
    val boundsBeforeScaling: BoundingBox,
    val scale: Float
)

/**
 * Rotates the model by [orientation], then scales it so its largest side is
 * [extentMeters] long. Returns null if the model has no transform or no size.
 */
internal fun Entity.orientAndScale(
    orientation: EulerAngles,
    extentMeters: Float,
    relativeTo: Entity?
): ScaledModel? {
    val transform = components[TransformComponent::class.java] ?: return null
    transform.setQuaternion(orientation.toQuat() * transform.quaternion)

    val bounds = getVisualBounds(relativeTo = relativeTo)
    val largestSide = maxOf(bounds.size.x, bounds.size.y, bounds.size.z)
    if (largestSide <= 0f) return null

    val scale = extentMeters / largestSide
    transform.setScaleVector(Vector3(scale))
    return ScaledModel(transform, bounds, scale)
}

/**
 * Rotates and scales the model (see [orientAndScale]) and then moves it so the centre of
 * the model sits exactly on its parent's origin.
 */
internal fun Entity.orientAndFit(
    orientation: EulerAngles,
    extentMeters: Float,
    relativeTo: Entity? = null
) {
    val scaled = orientAndScale(orientation, extentMeters, relativeTo) ?: return
    val center = scaled.boundsBeforeScaling.center
    val scale = scaled.scale
    scaled.transform.setPosition(Vector3(-center.x * scale, -center.y * scale, -center.z * scale))
}
