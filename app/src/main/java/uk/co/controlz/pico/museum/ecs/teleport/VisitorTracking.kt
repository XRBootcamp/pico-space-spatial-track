package uk.co.controlz.pico.museum.ecs.teleport

import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.controller.ControllerActionData
import com.pico.spatial.tracking.controller.ControllerPose
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import com.pico.spatial.tracking.hmd.HMDTrackingProvider

/**
 * Reads where the visitor's head and controllers are, and the controller buttons.
 *
 * Tracking is started once and shared. Everything that needs it calls [acquire], and
 * [release] when finished; tracking stops when the last user releases it.
 */
class VisitorTracking private constructor() {
    private val controllers = ControllerTrackingProvider()
    private val headset = HMDTrackingProvider()

    /** The latest button/stick state. Written by the tracking thread, hence @Volatile. */
    @Volatile
    private var latestActions: ControllerActionData? = null

    private val actionListener =
        ControllerTrackingProvider.ControllerActionListener { actions -> latestActions = actions }

    val headPosition: Vector3
        get() = headset.latestData.hmdPose.position

    init {
        controllers.start()
        headset.start()
        controllers.addControllerActionListener(actionListener)
    }

    private fun shutdown() {
        controllers.removeControllerActionListener(actionListener)
        controllers.stop()
        headset.stop()
        latestActions = null
    }

    /** Where the chosen controller is and which way it points, or null if not tracked. */
    fun pose(usesRightHand: Boolean): ControllerPose? {
        val poses = controllers.latestData
        return if (usesRightHand) poses.right else poses.left
    }

    /** How far the chosen thumbstick is pushed left (-1) or right (+1). */
    fun stickX(usesRightHand: Boolean): Float {
        val actions = latestActions ?: return 0f
        val hand = if (usesRightHand) actions.right else actions.left
        return hand?.thumbstickValue?.x ?: 0f
    }

    companion object {
        private var shared: VisitorTracking? = null
        private var userCount = 0

        fun acquire(): VisitorTracking {
            userCount++
            val existing = shared
            if (existing != null) return existing
            val created = VisitorTracking()
            shared = created
            return created
        }

        fun release() {
            userCount--
            if (userCount > 0) return
            userCount = 0
            shared?.shutdown()
            shared = null
        }
    }
}
