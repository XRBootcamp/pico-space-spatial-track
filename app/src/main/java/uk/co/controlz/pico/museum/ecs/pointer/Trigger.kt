package uk.co.controlz.pico.museum.ecs.pointer

import com.pico.spatial.tracking.controller.ControllerActionData
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Listens to the controller buttons. A trigger pull places the carried exhibit; B (right)
 * or Y (left) cancels. Button events arrive on a tracking thread, so the flags are atomic.
 * The trigger must be released between pulls, so one pull can't fire twice.
 */
internal class Trigger : ControllerTrackingProvider.ControllerActionListener {
    private val hasReleasedSinceLastPull = AtomicBoolean(false)
    private val hasPulled = AtomicBoolean(false)
    private val hasCancelled = AtomicBoolean(false)

    override fun onControllerAction(action: ControllerActionData) {
        val isTriggerPulled = action.left.triggerPressed || action.right.triggerPressed
        if (!isTriggerPulled) {
            hasReleasedSinceLastPull.set(true)
        } else if (hasReleasedSinceLastPull.compareAndSet(true, false)) {
            hasPulled.set(true)
        }

        val isCancelPressed = action.left.yButtonPressed || action.right.bButtonPressed
        if (isCancelPressed) {
            hasCancelled.set(true)
        }
    }

    /** Forget any earlier presses. Call when the visitor starts carrying an exhibit. */
    fun arm() {
        hasReleasedSinceLastPull.set(false)
        hasPulled.set(false)
        hasCancelled.set(false)
    }

    /** True once for each new trigger pull. */
    fun consumePress(): Boolean = hasPulled.getAndSet(false)

    /** True once for each cancel button press. */
    fun consumeCancel(): Boolean = hasCancelled.getAndSet(false)
}
