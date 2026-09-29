package uk.co.controlz.pico.museum.ecs.patrol

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.EntityQueryCondition
import com.pico.spatial.core.ecs.Scene
import com.pico.spatial.core.ecs.SceneUpdateContext
import com.pico.spatial.core.ecs.System
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import uk.co.controlz.pico.museum.ecs.angleBetween
import uk.co.controlz.pico.museum.ecs.headingOf
import uk.co.controlz.pico.museum.ecs.turnToward
import kotlin.math.abs

/**
 * Moves every enabled [PatrolComponent] along its path of waypoints.
 * Each frame, the entity does a little of whatever its current [PatrolPhase] says.
 */
class PatrolSystem : System() {
    private val patrollingEntities = EntityQueryCondition.hasComponent(PatrolComponent::class.java)
    private val waypointMarkers = EntityQueryCondition.hasComponent(WaypointComponent::class.java)

    override fun update(context: SceneUpdateContext) {
        context.scene.queryEntity(patrollingEntities).forEach { entity ->
            updatePatrol(entity, context)
        }
    }

    private fun updatePatrol(entity: Entity, context: SceneUpdateContext) {
        val patrol = entity.components[PatrolComponent::class.java] ?: return
        if (!patrol.isEnabled) return
        if (patrol.isKnockedDown) {
            patrol.animator?.holdFinalPose()
            return
        }
        val transform = entity.components[TransformComponent::class.java] ?: return

        // The first frame only works out the path; movement starts on the next frame.
        if (!patrol.isPathResolved) {
            patrol.resolvePath(context.scene, entity, transform.position.y)
            patrol.animator?.play(PatrolClip.WALK)
            return
        }

        val target = patrol.path.getOrNull(patrol.waypointIndex) ?: return
        val deltaTime = context.deltaTime
        when (patrol.phase) {
            PatrolPhase.TURNING -> patrol.turnToFace(transform, target, deltaTime)
            PatrolPhase.MOVING -> patrol.moveTo(transform, target, deltaTime)
            PatrolPhase.BACK_OFF -> patrol.backOff(transform, deltaTime)
            PatrolPhase.BUMP -> patrol.bumpInto(transform, target, deltaTime)
            PatrolPhase.FACING -> patrol.faceWaypoint(transform, target, deltaTime)
            PatrolPhase.PAUSING -> patrol.waitAtWaypoint(deltaTime)
        }
    }

    // ---- Building the path ----

    private fun PatrolComponent.resolvePath(scene: Scene, entity: Entity, height: Float) {
        isPathResolved = true
        val parent = entity.getParent() ?: return
        val markers = findMarkersOnPath(scene)
        if (markers.size < 2) return

        // Go out along the markers and come back: A, B, C, D, then C, B (then A again).
        val middleMarkersBackwards = markers.subList(1, markers.size - 1).reversed()
        val roundTrip = markers + middleMarkersBackwards
        path = roundTrip.map { marker -> toWaypoint(marker, parent, height) }
    }

    private fun PatrolComponent.findMarkersOnPath(scene: Scene): List<Entity> {
        val markersOnThisPath = scene.queryEntity(waypointMarkers).filter { marker ->
            marker.components[WaypointComponent::class.java]?.pathId == pathId
        }
        return markersOnThisPath.sortedBy { marker ->
            marker.components[WaypointComponent::class.java]?.order ?: 0
        }
    }

    /** Converts a marker into a [Waypoint], using positions relative to [parent]. */
    private fun PatrolComponent.toWaypoint(marker: Entity, parent: Entity, height: Float): Waypoint {
        val settings = marker.components[WaypointComponent::class.java]
        val markerPosition = parent.convertPositionFrom(Vector3.ZERO, marker)
        val markerForward = parent.convertPositionFrom(Vector3.FORWARD, marker) - markerPosition

        val markerPause = settings?.pauseSeconds ?: USE_PATROL_PAUSE
        val pause = if (markerPause >= 0f) markerPause else pauseSeconds

        return Waypoint(
            marker = marker,
            position = Vector3(markerPosition.x, height, markerPosition.z),
            heading = headingOf(markerForward),
            audio = settings?.audio.orEmpty(),
            pauseSeconds = pause
        )
    }

    // ---- One step of each phase ----

    private fun PatrolComponent.turnToFace(
        transform: TransformComponent,
        target: Waypoint,
        deltaTime: Float
    ) {
        val bearing = headingOf(target.position - transform.position) + forwardYawOffset
        turnTowardHeading(transform, bearing, deltaTime)
        if (!isAimedAt(bearing)) return

        backOffTo = pointShortOf(target.position, transform.position, bumpDistance)
        phase = PatrolPhase.MOVING
    }

    private fun PatrolComponent.moveTo(
        transform: TransformComponent,
        target: Waypoint,
        deltaTime: Float
    ) {
        val hasArrived = stepToward(transform, target.position, moveSpeed * deltaTime)
        if (!hasArrived) return

        if (bumpCount <= 0) {
            arriveAt(target)
            return
        }
        bumpsLeft = bumpCount
        phase = PatrolPhase.BACK_OFF
    }

    private fun PatrolComponent.backOff(transform: TransformComponent, deltaTime: Float) {
        val hasArrived = stepToward(transform, backOffTo, bumpSpeed * deltaTime)
        if (!hasArrived) return

        phase = PatrolPhase.BUMP
    }

    private fun PatrolComponent.bumpInto(
        transform: TransformComponent,
        target: Waypoint,
        deltaTime: Float
    ) {
        val hasArrived = stepToward(transform, target.position, bumpSpeed * deltaTime)
        if (!hasArrived) return

        bumpsLeft--
        if (bumpsLeft > 0) {
            phase = PatrolPhase.BACK_OFF
            return
        }
        arriveAt(target)
    }

    private fun PatrolComponent.faceWaypoint(
        transform: TransformComponent,
        target: Waypoint,
        deltaTime: Float
    ) {
        val bearing = target.heading + forwardYawOffset
        turnTowardHeading(transform, bearing, deltaTime)
        if (!isAimedAt(bearing)) return

        pauseAt(target)
    }

    private fun PatrolComponent.waitAtWaypoint(deltaTime: Float) {
        pauseSecondsLeft -= deltaTime
        if (pauseSecondsLeft > 0f) return

        moveToNextWaypoint()
    }

    // ---- Moving between phases ----

    private fun PatrolComponent.arriveAt(target: Waypoint) {
        if (facesWaypoint) {
            phase = PatrolPhase.FACING
            return
        }
        pauseAt(target)
    }

    private fun PatrolComponent.pauseAt(target: Waypoint) {
        narrator?.play(target)
        if (target.pauseSeconds <= 0f) {
            moveToNextWaypoint()
            return
        }
        pauseSecondsLeft = target.pauseSeconds
        phase = PatrolPhase.PAUSING
        animator?.play(PatrolClip.IDLE)
    }

    private fun PatrolComponent.moveToNextWaypoint() {
        waypointIndex = (waypointIndex + 1) % path.size
        phase = PatrolPhase.TURNING
        animator?.play(PatrolClip.WALK)
    }

    // ---- Small helpers ----

    private fun PatrolComponent.turnTowardHeading(
        transform: TransformComponent,
        bearing: Float,
        deltaTime: Float
    ) {
        heading = turnToward(heading, bearing, turnSpeed * deltaTime)
        transform.quaternion = EulerAngles(0f, heading, 0f).toQuat() * baseOrientation
    }

    private fun PatrolComponent.isAimedAt(bearing: Float): Boolean =
        abs(angleBetween(heading, bearing)) <= aimedDegrees

    /** Moves up to [maxDistance] toward [destination]. Returns true once it is close enough. */
    private fun PatrolComponent.stepToward(
        transform: TransformComponent,
        destination: Vector3,
        maxDistance: Float
    ): Boolean {
        transform.position = Vector3.moveTowards(transform.position, destination, maxDistance)
        return Vector3.distance(transform.position, destination) <= arrivalDistance
    }

    /** The point [distance] metres before [target], on the straight line from [from]. */
    private fun pointShortOf(target: Vector3, from: Vector3, distance: Float): Vector3 {
        val span = Vector3.distance(from, target)
        if (span <= 0f) return target

        val direction = target - from
        val fraction = distance / span
        return Vector3(
            target.x - direction.x * fraction,
            target.y - direction.y * fraction,
            target.z - direction.z * fraction,
        )
    }
}
