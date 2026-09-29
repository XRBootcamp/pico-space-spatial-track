package uk.co.controlz.pico.museum.ecs.pointer

import com.pico.spatial.tracking.hand.HandJoint
import com.pico.spatial.tracking.hand.HandPose
import com.pico.spatial.tracking.hand.HandTrackingData

/** Gap between thumb tip and index tip, in metres. */
private const val PINCH_METERS = 0.025f // closer than this: pinched
private const val UNPINCH_METERS = 0.04f // further than this: open again
private const val CLOSING_METERS = 0.045f // starting to close

/**
 * Detects a pinch (thumb and index finger touching) on the right hand, to place an exhibit
 * without a controller. Call [update] every frame and [consume] to find out if a new pinch
 * happened. The hand must open again between pinches, so one pinch can't fire twice.
 */
internal class Pinch {
    private var hasOpenedSinceLastPinch = false
    private var hasPinched = false

    /** True while the fingers are closing; used to hold the exhibit still during a pinch. */
    var isClosing = false
        private set

    fun update(hands: HandTrackingData) {
        val gap = hands.right?.pinchGap()
        if (gap == null) {
            isClosing = false
            return
        }
        isClosing = gap < CLOSING_METERS
        if (gap > UNPINCH_METERS) {
            hasOpenedSinceLastPinch = true
        } else if (gap < PINCH_METERS && hasOpenedSinceLastPinch) {
            hasOpenedSinceLastPinch = false
            hasPinched = true
        }
    }

    /** Forget any earlier pinch. Call when the visitor starts carrying an exhibit. */
    fun arm() {
        hasOpenedSinceLastPinch = false
        hasPinched = false
        isClosing = false
    }

    /** True once for each new pinch. */
    fun consume(): Boolean {
        val pinched = hasPinched
        hasPinched = false
        return pinched
    }
}

private fun HandPose.pinchGap(): Float? {
    val thumbTip = findJoint(HandJoint.Index.THUMB_TIP) ?: return null
    val indexTip = findJoint(HandJoint.Index.INDEX_TIP) ?: return null
    return (thumbTip.position - indexTip.position).length()
}
