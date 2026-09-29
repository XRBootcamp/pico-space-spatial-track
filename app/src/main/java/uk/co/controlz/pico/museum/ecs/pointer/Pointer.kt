package uk.co.controlz.pico.museum.ecs.pointer

import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.controller.ControllerPose
import com.pico.spatial.tracking.controller.ControllerTrackingData
import com.pico.spatial.tracking.hand.HandJoint
import com.pico.spatial.tracking.hand.HandPose
import com.pico.spatial.tracking.hand.HandTrackingData

/** Roughly where the right shoulder is, relative to the head. Used to aim with a bare hand. */
private const val SHOULDER_ACROSS_METERS = 0.18f
private const val SHOULDER_DROP_METERS = 0.2f

/** A ray the visitor is pointing with: where it starts and which way it goes (in world space). */
internal class Pointer(val origin: Vector3, val direction: Vector3)

/**
 * Works out what the visitor is pointing with this frame. A held controller wins (right,
 * then left). Without one, the right hand is used: the ray goes from the shoulder through
 * the knuckle of the index finger, which feels like pointing. Returns null if neither is tracked.
 */
internal fun pointerFrom(
    controllers: ControllerTrackingData,
    hands: HandTrackingData,
    headPosition: Vector3,
    headRotation: Quat?
): Pointer? {
    val controller = findTrackedController(controllers)
    if (controller != null) {
        // A controller points along its local "back" (-Z) axis.
        val direction = controller.rotation.rotateVector(Vector3.BACK).normalize()
        return Pointer(controller.position, direction)
    }
    val rightHand = hands.right ?: return null
    return rightHand.pointerFromShoulder(headPosition, headRotation)
}

/** A controller that is actually being tracked (an untracked one reports position zero). */
private fun findTrackedController(controllers: ControllerTrackingData): ControllerPose? {
    val right = controllers.right
    if (right != null && right.position != Vector3.ZERO) return right
    val left = controllers.left
    if (left != null && left.position != Vector3.ZERO) return left
    return null
}

private fun HandPose.pointerFromShoulder(headPosition: Vector3, headRotation: Quat?): Pointer? {
    val knuckle = findJoint(HandJoint.Index.INDEX_METACARPAL) ?: return null

    val shoulderOffset = Vector3(SHOULDER_ACROSS_METERS, -SHOULDER_DROP_METERS, 0f)
    val turnedOffset = headRotation?.rotateVector(shoulderOffset) ?: shoulderOffset
    val shoulder = headPosition + turnedOffset

    val shoulderToKnuckle = knuckle.position - shoulder
    val length = shoulderToKnuckle.length()
    if (length <= 0f) return null
    return Pointer(knuckle.position, shoulderToKnuckle / length)
}

internal fun HandPose.findJoint(index: HandJoint.Index): HandJoint? =
    handJoints.firstOrNull { joint -> joint.index == index }
