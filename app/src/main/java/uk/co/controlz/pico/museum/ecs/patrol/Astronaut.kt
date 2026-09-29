package uk.co.controlz.pico.museum.ecs.patrol

import androidx.compose.runtime.withFrameNanos
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.simulation.CollisionCastHitMode
import com.pico.spatial.core.ecs.simulation.CollisionGroup
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import uk.co.controlz.pico.museum.ecs.headingOf
import uk.co.controlz.pico.museum.ecs.turnToward

/** If the way ahead is blocked, try these turns (in degrees) until one is clear. */
private val AVOIDANCE_TURNS = listOf(30f, -30f, 60f, -60f, 90f, -90f)

private const val ARRIVAL_METERS = 0.08f
private const val CHEST_HEIGHT_METERS = 0.9f
private const val LOOK_AHEAD_METERS = 1.0f
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val GIVE_UP_AFTER_SECONDS = 10f
private const val RUN_SPEED = 2.4f
private const val TURN_DEGREES_PER_SECOND = 320f

/**
 * The astronaut who visits the visitor's room. Unlike the museum guide (which follows
 * waypoints with a [PatrolComponent]), this one is moved directly by [runTo], because its
 * route depends on where the visitor put the exhibits.
 */
internal class Astronaut(
    private val walker: Entity,
    private val animator: PatrolAnimator?
) {
    /** Entities to steer around while running (walls, tables, plinths). */
    var obstacles: List<Entity> = emptyList()

    val isValid: Boolean get() = walker.valid

    val position: Vector3
        get() = walker.components[TransformComponent::class.java]?.position ?: Vector3.ZERO

    /** Puts the astronaut at [point], looking toward [facing]. */
    fun placeAt(point: Vector3, facing: Vector3) {
        val transform = walker.components[TransformComponent::class.java] ?: return
        transform.setPosition(point)
        transform.setEulerAngles(EulerAngles(0f, headingOf(facing - point), 0f))
    }

    fun idle() {
        animator?.play(PatrolClip.IDLE)
    }

    fun push() {
        animator?.play(PatrolClip.PUSH)
    }

    /** Turns on the spot to look at [point]. */
    fun face(point: Vector3) {
        val transform = walker.components[TransformComponent::class.java] ?: return
        val here = transform.position
        val toward = Vector3(point.x - here.x, 0f, point.z - here.z)
        transform.setEulerAngles(EulerAngles(0f, headingOf(toward), 0f))
    }

    /**
     * Runs to [destination], steering around [obstacles], one frame at a time.
     * Returns true on arrival, or false if the astronaut was removed or took too long.
     */
    suspend fun runTo(destination: Vector3): Boolean {
        animator?.play(PatrolClip.RUN)
        var hasArrived = false
        var secondsRunning = 0f
        val frameTimer = FrameTimer()

        while (walker.valid && secondsRunning < GIVE_UP_AFTER_SECONDS) {
            val deltaTime = frameTimer.awaitNextFrame()
            secondsRunning += deltaTime
            if (deltaTime <= 0f) continue

            val transform = walker.components[TransformComponent::class.java] ?: break
            val stepResult = stepToward(transform, destination, deltaTime)
            if (stepResult == Step.ARRIVED) {
                hasArrived = true
                break
            }
        }
        animator?.play(PatrolClip.IDLE)
        return hasArrived
    }

    private enum class Step { MOVED, ARRIVED }

    /** Turns toward [destination] and runs one frame's distance. */
    private fun stepToward(
        transform: TransformComponent,
        destination: Vector3,
        deltaTime: Float
    ): Step {
        val here = transform.position
        val toward = Vector3(destination.x - here.x, 0f, destination.z - here.z)
        val distanceLeft = toward.length()
        if (distanceLeft <= ARRIVAL_METERS) return Step.ARRIVED

        val direction = steerAroundObstacles(here, toward / distanceLeft, distanceLeft)

        val currentHeading = transform.eulerAngles.yaw
        val maxTurn = TURN_DEGREES_PER_SECOND * deltaTime
        val newHeading = turnToward(currentHeading, headingOf(direction), maxTurn)
        transform.setEulerAngles(EulerAngles(0f, newHeading, 0f))

        val stepLength = minOf(RUN_SPEED * deltaTime, distanceLeft)
        transform.setPosition(here + direction * stepLength)
        return Step.MOVED
    }

    /** Removes the astronaut and frees its animations. */
    fun discard() {
        animator?.close()
        if (walker.valid) walker.destroy()
    }

    /** Returns [direction] if the way ahead is clear, otherwise the first clear detour. */
    private fun steerAroundObstacles(
        here: Vector3,
        direction: Vector3,
        distanceLeft: Float
    ): Vector3 {
        val lookAhead = minOf(LOOK_AHEAD_METERS, distanceLeft)
        if (isClear(here, direction, lookAhead)) return direction

        for (turnDegrees in AVOIDANCE_TURNS) {
            val detour = EulerAngles(0f, turnDegrees, 0f).toQuat().rotateVector(direction)
            if (isClear(here, detour, lookAhead)) return detour
        }
        return direction // boxed in: keep going and hope
    }

    /** Casts a ray at chest height; the way is clear if it hits none of the [obstacles]. */
    private fun isClear(here: Vector3, direction: Vector3, distance: Float): Boolean {
        if (obstacles.isEmpty()) return true
        val scene = walker.scene ?: return true
        val hits = scene.rayCast(
            origin = here + Vector3.UP * CHEST_HEIGHT_METERS,
            direction = direction,
            length = distance,
            hitMode = CollisionCastHitMode.ALL,
            group = CollisionGroup(CollisionGroup.COLLISION_GROUP_ALL),
            referenceEntity = walker.getParent()
        ).results
        return hits.none { hit -> hit.entity in obstacles }
    }
}

/** Measures the time between frames, in seconds. The first frame reports 0. */
private class FrameTimer {
    private var lastFrameNanos = 0L

    suspend fun awaitNextFrame(): Float {
        val now = withFrameNanos { frameNanos -> frameNanos }
        val deltaTime = if (lastFrameNanos == 0L) 0f else (now - lastFrameNanos) / NANOS_PER_SECOND
        lastFrameNanos = now
        return deltaTime
    }
}

/** Creates the astronaut, life-size, as a child of this entity (the room). */
internal suspend fun Entity.admitAstronaut(): Astronaut {
    val model = Entity.loadSuspend(ASTRONAUT_MODEL_URI)
    val scale = ASTRONAUT_HEIGHT_METERS / ASTRONAUT_MODEL_HEIGHT
    val walker = Entity()
    walker.setName("astronaut")
    walker.components.set(TransformComponent(Vector3.ZERO, Quat.identity(), Vector3(scale)))
    addChild(walker)
    walker.addChild(model)
    return Astronaut(walker, PatrolAnimator.of(model))
}
