package uk.co.controlz.pico.museum.ecs.patrol

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.CoroutineScope

/** Real-world height of the astronaut, and the model's height in its own units. */
internal const val ASTRONAUT_HEIGHT_METERS = 1.8f
internal const val ASTRONAUT_MODEL_HEIGHT = 5.3953f
internal const val ASTRONAUT_MODEL_URI = "asset://models/astronaut.glb"

/** Must match the `pathId` of the WaypointComponents in `Museum.usda`. */
private const val MUSEUM_PATH_ID = "2"

private const val ARRIVAL_DISTANCE = 0.05f
private const val FACES_WAYPOINT = true
private const val MOVE_SPEED = 1.11f
private const val PAUSE_SECONDS = 3f
private const val SPAWN_POSITION_X = 9.5f
private const val TURN_SPEED = 160f

/** Lifted slightly when knocked over, so the fall animation doesn't sink into the floor. */
private const val FALL_LIFT_METERS = 0.2f

/**
 * Creates the astronaut tour guide who walks the museum's waypoints, stopping at each
 * exhibit to play its narration. Returns the "walker" entity that carries the patrol.
 */
suspend fun spawnAstronaut(parent: Entity, scope: CoroutineScope): Entity {
    val model = Entity.loadSuspend(ASTRONAUT_MODEL_URI)
    val scale = ASTRONAUT_HEIGHT_METERS / ASTRONAUT_MODEL_HEIGHT

    val patrol = PatrolComponent(
        isEnabled = true,
        pathId = MUSEUM_PATH_ID,
        arrivalDistance = ARRIVAL_DISTANCE,
        bumpCount = 0,
        facesWaypoint = FACES_WAYPOINT,
        moveSpeed = MOVE_SPEED,
        pauseSeconds = PAUSE_SECONDS,
        turnSpeed = TURN_SPEED
    )
    patrol.animator = PatrolAnimator.of(model)
    patrol.narrator = PatrolNarrator(scope)

    val walker = Entity()
    val startPosition = Vector3(SPAWN_POSITION_X, 0f, 0f)
    walker.components.set(TransformComponent(startPosition, Quat.identity(), Vector3(scale)))
    walker.components.set(patrol)
    walker.addChild(model)
    parent.addChild(walker)
    return walker
}

/** Knocks the astronaut over (when gravity is switched off). It stays down afterwards. */
fun Entity.knockDown() {
    val patrol = components[PatrolComponent::class.java] ?: return
    if (patrol.isKnockedDown) return
    patrol.isKnockedDown = true

    val transform = components[TransformComponent::class.java]
    if (transform != null) {
        val position = transform.position
        transform.position = Vector3(position.x, position.y + FALL_LIFT_METERS, position.z)
    }
    patrol.animator?.play(PatrolClip.FALL)
}

/** Frees the astronaut's animations and narration sounds. Call before destroying it. */
fun Entity.closeAnimatorAndNarrator() {
    val patrol = components[PatrolComponent::class.java] ?: return
    patrol.animator?.close()
    patrol.narrator?.close()
    patrol.animator = null
    patrol.narrator = null
}
