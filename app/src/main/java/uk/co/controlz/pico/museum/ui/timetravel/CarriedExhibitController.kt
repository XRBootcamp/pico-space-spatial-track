package uk.co.controlz.pico.museum.ui.timetravel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import com.pico.spatial.tracking.hand.HandTrackingProvider
import com.pico.spatial.tracking.hmd.HMDTrackingProvider
import uk.co.controlz.pico.museum.ecs.placement.Placement
import uk.co.controlz.pico.museum.ecs.pointer.Pointer
import uk.co.controlz.pico.museum.ecs.pointer.pointerFrom

/** How much of the way to the new aim point the carried exhibit moves each frame (0-1). */
private const val PLACEMENT_SMOOTHING = 0.15f

/** Frames the "can place here" answer must stay the same before the colour changes. */
private const val STEADY_FRAMES = 3

/**
 * Every frame, reads the visitor's controllers, hands and head, works out what they are
 * pointing at, and (via [CarriedExhibitController]) moves the carried exhibit there.
 */
@Composable
internal fun FollowPointerEveryFrame(room: TimeTravelRoom) {
    LaunchedEffect(room.root) {
        val parent = room.root ?: return@LaunchedEffect
        val controllers = ControllerTrackingProvider()
        controllers.addControllerActionListener(room.trigger)
        controllers.start()
        val hands = HandTrackingProvider()
        hands.start()
        val headset = HMDTrackingProvider()
        headset.start()
        val controller = CarriedExhibitController(room, parent)
        try {
            while (true) {
                withFrameNanos { }
                val handData = hands.latestData
                room.pinch.update(handData)
                val head = headset.latestData.hmdPose
                val pointer = pointerFrom(
                    controllers = controllers.latestData,
                    hands = handData,
                    headPosition = head.position,
                    headRotation = head.rotation
                )
                if (pointer != null) {
                    controller.onFrame(pointer)
                }
            }
        } finally {
            controllers.removeControllerActionListener(room.trigger)
            controllers.stop()
            hands.stop()
            headset.stop()
        }
    }
}

/**
 * Moves the carried exhibit to follow the pointer and decides whether it can be placed.
 *
 * - The exhibit only shows while the pointer is on a level surface (floor or table).
 * - On the floor it stands on a plinth; on a table it stands on its own.
 * - It glides toward the aim point instead of jumping, and holds still while the visitor
 *   pinches, so the pinch itself doesn't nudge it.
 * - It turns red where something is in the way. That answer must stay the same for a few
 *   frames before it changes, so the colour doesn't flicker.
 * - Trigger or pinch places it; B/Y cancels.
 */
internal class CarriedExhibitController(
    private val room: TimeTravelRoom,
    private val parent: Entity
) {
    private var exitLabelPosition: Vector3? = null
    private var smoothedLanding: Vector3? = null
    private var smoothedLandingSurface: Surface? = null
    private var isPlacementAllowed = false
    private var framesSinceAnswerChanged = 0

    fun onFrame(pointer: Pointer) {
        val aimRay = parent.aimRayFromPointer(pointer) ?: return
        val pointedSurface = aimRay.surfaceUnderPointer(room.surfaces)
        updateExitLabel(pointedSurface)

        val carried = room.carried
        if (carried == null) {
            // Nothing to place: throw away any presses so they don't fire later.
            room.trigger.consumePress()
            room.pinch.consume()
            return
        }
        updateAimFromPointer(carried, aimRay, pointedSurface)
    }

    /** Remembers which surface is pointed at, and keeps the "Exit" label beside it. */
    private fun updateExitLabel(pointedSurface: PointedSurface?) {
        if (pointedSurface?.surface !== room.pointedAt) {
            room.pointedAt = pointedSurface?.surface
            exitLabelPosition = pointedSurface?.labelAt
        }
        val position = exitLabelPosition ?: return
        val label = room.exitLabel ?: return
        if (label.valid) {
            label.components[TransformComponent::class.java]?.setPosition(position)
        }
    }

    private fun updateAimFromPointer(
        carried: Placement,
        aimRay: AimRay,
        pointedSurface: PointedSurface?
    ) {
        val landing = smoothLandingPosition(pointedSurface)
        val levelSurface = pointedSurface?.takeIf { it.surface.isLevel }
        val isOnFloor = levelSurface != null && levelSurface.surface === room.surfaces.ground()

        val canPlaceHere = levelSurface != null &&
            landing != null &&
            !isBlocked(carried, landing, levelSurface.surface)
        updatePlacementAllowed(canPlaceHere)

        carried.putOnPlinth(isOnFloor)
        carried.show(levelSurface != null)
        if (levelSurface != null && landing != null) {
            carried.standOn(landing, aimRay.yawFacingVisitor())
            val materials = room.materials
            if (materials != null) carried.showBlocked(!isPlacementAllowed, materials.blocked)
        }

        if (room.trigger.consumeCancel()) {
            room.cancelCarrying()
            return
        }
        val isPlacePressed = room.trigger.consumePress() || room.pinch.consume()
        val levelSurfaceToPlaceOn = levelSurface?.takeIf { isPlacementAllowed }
        if (isPlacePressed && levelSurfaceToPlaceOn != null) {
            placeOnSurface(carried)
        }
    }

    /**
     * Where the exhibit should stand this frame. It jumps straight to a new surface, holds
     * still during a pinch, and otherwise glides part of the way to the aim point.
     */
    private fun smoothLandingPosition(pointedSurface: PointedSurface?): Vector3? {
        val aimedAt = pointedSurface?.hitPoint
        val previous = smoothedLanding
        val isSameSurface = pointedSurface?.surface === smoothedLandingSurface

        val landing = when {
            aimedAt == null -> null
            previous == null || !isSameSurface -> aimedAt
            room.pinch.isClosing -> previous
            else -> previous + (aimedAt - previous) * PLACEMENT_SMOOTHING
        }
        smoothedLanding = landing
        smoothedLandingSurface = pointedSurface?.surface
        return landing
    }

    private fun isBlocked(carried: Placement, landing: Vector3, standingOn: Surface): Boolean =
        parent.isBlockedAbove(
            spot = landing,
            shape = carried.probeShape(),
            height = carried.clearance,
            standingOn = standingOn,
            surfaces = room.surfaces,
            placements = room.placements.values
        )

    /** Only changes [isPlacementAllowed] once [canPlaceHere] has been steady for a few frames. */
    private fun updatePlacementAllowed(canPlaceHere: Boolean) {
        if (canPlaceHere == isPlacementAllowed) {
            framesSinceAnswerChanged = 0
            return
        }
        framesSinceAnswerChanged++
        if (framesSinceAnswerChanged >= STEADY_FRAMES) {
            isPlacementAllowed = canPlaceHere
            framesSinceAnswerChanged = 0
        }
    }

    private fun placeOnSurface(carried: Placement) {
        room.placeCarried(carried)
    }
}
