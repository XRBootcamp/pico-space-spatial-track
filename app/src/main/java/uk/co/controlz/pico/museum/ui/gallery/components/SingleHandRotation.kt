package uk.co.controlz.pico.museum.ui.gallery.components

import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.geometry.NormalizedPoint3D
import com.pico.spatial.ui.foundation.geometry.Rotation3D
import com.pico.spatial.ui.foundation.geometry.RotationAxis3D
import com.pico.spatial.ui.geometry.Offset3D

/**
 * Turns a hand drag (in metres) into a rotation, like rolling a ball under your palm:
 * the model turns around the axis at right angles to the drag, by an amount that grows
 * with how far the hand moved.
 */
internal fun Offset3D.toRotation3D(degreesPerMeter: Float): Rotation3D {
    val drag = Vector3(x, y, z)
    val dragDirection = drag.normalize()
    val axisAtRightAngles = RotationAxis3D(-dragDirection.y, dragDirection.x, dragDirection.z)

    return Rotation3D(
        degree = drag.length() * degreesPerMeter,
        axis = axisAtRightAngles,
        pivot = NormalizedPoint3D.Center,
    )
}
