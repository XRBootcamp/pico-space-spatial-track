package uk.co.controlz.pico.museum.ecs.patrol

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3

/**
 * What a patrolling entity is doing right now. [PatrolSystem] moves between these:
 *
 * TURNING -> MOVING -> (BACK_OFF <-> BUMP, [bumpCount] times) -> FACING -> PAUSING -> TURNING ...
 *
 * BACK_OFF/BUMP make the robot vacuum reverse and nudge into each stop, like a real one.
 * FACING only happens when [PatrolComponent.facesWaypoint] is on.
 */
enum class PatrolPhase {
    TURNING,
    MOVING,
    BACK_OFF,
    BUMP,
    FACING,
    PAUSING
}

private const val AIMED_DEGREES = 2f
private const val ARRIVAL_DISTANCE = 0.02f
private const val BUMP_COUNT = 2
private const val BUMP_DISTANCE = 0.12f
private const val BUMP_SPEED = 0.35f
private const val FACES_WAYPOINT = false
private const val FORWARD_YAW_OFFSET = 0f
private const val MOVE_SPEED = 0.6f
private const val PAUSE_SECONDS = 0f
private const val TURN_SPEED = 120f

/**
 * Makes an entity walk (or roll) around a path of [WaypointComponent] markers that share
 * the same [pathId]. It goes out along the markers in order and comes back the same way.
 *
 * Fields marked `@JsonField` are edited in the Spatial Editor; the others are runtime state.
 */
@JsonType
class PatrolComponent(
    @JsonField var isEnabled: Boolean = false,
    @JsonField var pathId: String = "",
    @JsonField var aimedDegrees: Float = AIMED_DEGREES,
    @JsonField var arrivalDistance: Float = ARRIVAL_DISTANCE,
    @JsonField var bumpCount: Int = BUMP_COUNT,
    @JsonField var bumpDistance: Float = BUMP_DISTANCE,
    @JsonField var bumpSpeed: Float = BUMP_SPEED,
    @JsonField var facesWaypoint: Boolean = FACES_WAYPOINT,
    @JsonField var moveSpeed: Float = MOVE_SPEED,
    @JsonField var forwardYawOffset: Float = FORWARD_YAW_OFFSET,
    @JsonField var pauseSeconds: Float = PAUSE_SECONDS,
    @JsonField var turnSpeed: Float = TURN_SPEED
) : Component() {
    /** Where to reverse to before bumping into the current waypoint. */
    @JsonField(ignore = true) var backOffTo = Vector3.ZERO

    /** How the entity was turned before patrolling started; headings are added to this. */
    @JsonField(ignore = true) var baseOrientation = Quat.identity()

    @JsonField(ignore = true) var bumpsLeft = 0

    /** The direction the entity is currently facing, in degrees. */
    @JsonField(ignore = true) var heading = 0f

    /** True once [path] has been built from the waypoint markers in the scene. */
    @JsonField(ignore = true) var isPathResolved = false

    @JsonField(ignore = true) var path = listOf<Waypoint>()
    @JsonField(ignore = true) var pauseSecondsLeft = 0f
    @JsonField(ignore = true) var phase = PatrolPhase.TURNING
    @JsonField(ignore = true) var waypointIndex = 0

    /** Plays walk/idle/fall animations on a rigged model. Null for models that don't animate. */
    @JsonField(ignore = true) var animator: PatrolAnimator? = null

    /** Plays each waypoint's audio on arrival. Null when the patrol has no narration. */
    @JsonField(ignore = true) var narrator: PatrolNarrator? = null

    /** Set when the astronaut is knocked over; the patrol freezes on the fall animation. */
    @JsonField(ignore = true) var isKnockedDown = false

    override fun clone(): PatrolComponent {
        val copy = PatrolComponent(
            isEnabled = isEnabled,
            pathId = pathId,
            aimedDegrees = aimedDegrees,
            arrivalDistance = arrivalDistance,
            bumpCount = bumpCount,
            bumpDistance = bumpDistance,
            bumpSpeed = bumpSpeed,
            facesWaypoint = facesWaypoint,
            moveSpeed = moveSpeed,
            forwardYawOffset = forwardYawOffset,
            pauseSeconds = pauseSeconds,
            turnSpeed = turnSpeed,
        )
        copy.baseOrientation = baseOrientation
        copy.backOffTo = backOffTo
        copy.bumpsLeft = bumpsLeft
        copy.heading = heading
        copy.isKnockedDown = isKnockedDown
        copy.pauseSecondsLeft = pauseSecondsLeft
        copy.phase = phase
        copy.waypointIndex = waypointIndex
        return copy
    }
}
