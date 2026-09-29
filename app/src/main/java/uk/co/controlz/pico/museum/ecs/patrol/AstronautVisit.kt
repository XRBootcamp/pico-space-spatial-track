package uk.co.controlz.pico.museum.ecs.patrol

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.resource.AudioResource
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import uk.co.controlz.pico.museum.ecs.gravity.GravityButtonComponent
import uk.co.controlz.pico.museum.ecs.gravity.installPhysicsWorld
import uk.co.controlz.pico.museum.ecs.gravity.isFloating
import uk.co.controlz.pico.museum.ecs.gravity.toggleGravity
import uk.co.controlz.pico.museum.ecs.placement.Placement

/** The astronaut arrives once this many exhibits are standing on plinths. */
internal const val VISIT_AFTER_PLACEMENTS = 3

/** How far into the room from the door (or from the exhibits) the astronaut appears. */
internal const val DOORWAY_STANDOFF_METERS = 0.8f

private const val AUDIO_FOLDER = "asset://audio/"
private const val SHOVE_SOUND = "push.wav"
private const val SHOVE_SOUND_MILLIS = 1500L

private const val PAUSE_AT_DOOR_MILLIS = 1500L
private const val PAUSE_AFTER_SHOVE_MILLIS = 900L
private const val SHOVE_LANDS_AFTER_MILLIS = 950L // when the hands meet the exhibit in the Push animation
private const val REACH_METERS = 0.7f
private const val SHOVE_SPEED = 1.9f
private const val SHOVE_SPIN = 0.9f

/**
 * The astronaut's visit: appear at the door, switch gravity off, run to each exhibit in
 * turn (nearest first) and shove it off its plinth, then run back out.
 *
 * [doorway] is where the room's door is, if one was found; otherwise the astronaut
 * appears beside the outermost exhibit.
 */
internal suspend fun Astronaut.visit(
    room: Entity,
    placements: Collection<Placement>,
    doorway: Vector3?,
    obstacles: List<Entity>
) {
    if (placements.isEmpty()) return
    this.obstacles = obstacles

    val entrance = doorway ?: placements.entranceBesideOutermostExhibit()
    val firstStop = placements.minByOrNull { distanceOnFloor(entrance, it.standsOn) } ?: return

    placeAt(entrance, facing = firstStop.standsOn)
    idle()
    delay(PAUSE_AT_DOOR_MILLIS)

    room.installPhysicsWorld()
    if (!isFloating(room)) {
        GravityButtonComponent().toggleGravity(room)
    }

    val stillToVisit = placements.toMutableList()
    while (stillToVisit.isNotEmpty() && isValid) {
        val next = stillToVisit.minByOrNull { distanceOnFloor(position, it.standsOn) } ?: break
        stillToVisit.remove(next)

        val hasArrived = runTo(next.spotToStandBeside(from = position))
        if (!hasArrived || !isValid) return
        shoveOff(next)
    }

    if (!isValid) return
    runTo(entrance)
}

/** Plays the push animation and knocks the exhibit away from the astronaut. */
private suspend fun Astronaut.shoveOff(placement: Placement) {
    face(placement.restingPlace)
    push()
    delay(SHOVE_LANDS_AFTER_MILLIS)

    val target = placement.restingPlace
    val away = Vector3(target.x - position.x, 0f, target.z - position.z)
    val length = away.length()
    val direction = if (length > 0f) away / length else Vector3.FORWARD
    placement.shoveAlong(direction + Vector3.UP, SHOVE_SPEED, SHOVE_SPIN)
    placement.rig.playShoveSound()

    idle()
    delay(PAUSE_AFTER_SHOVE_MILLIS)
}

/** Plays the "push" sound from this entity and waits for it to finish. */
private suspend fun Entity.playShoveSound() {
    val sound = loadShoveSound() ?: return
    if (!valid || !sound.valid) {
        sound.close()
        return
    }
    val player = playAudio(sound)
    if (!player.valid) {
        player.close()
        sound.close()
        return
    }
    try {
        delay(SHOVE_SOUND_MILLIS)
    } finally {
        player.stop()
        player.close()
        sound.close()
    }
}

private suspend fun loadShoveSound(): AudioResource? = withContext(Dispatchers.IO) {
    try {
        AudioResource.load(name = SHOVE_SOUND, path = "$AUDIO_FOLDER$SHOVE_SOUND")
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        null
    }
}

/** A spot [REACH_METERS] from the exhibit, on the side facing [from]. */
private fun Placement.spotToStandBeside(from: Vector3): Vector3 {
    val toward = Vector3(from.x - standsOn.x, 0f, from.z - standsOn.z)
    val length = toward.length()
    val outward = if (length > 0f) toward / length else Vector3.FORWARD
    return standsOn + outward * REACH_METERS
}

private fun distanceOnFloor(from: Vector3, to: Vector3): Float =
    Vector3(to.x - from.x, 0f, to.z - from.z).length()

/**
 * Where to appear when the room has no door: a little beyond the exhibit that is
 * furthest from the middle of the group.
 */
private fun Collection<Placement>.entranceBesideOutermostExhibit(): Vector3 {
    var total = Vector3.ZERO
    for (placement in this) total += placement.standsOn
    val middle = total / size.toFloat()

    val outermost = maxByOrNull { distanceOnFloor(middle, it.standsOn) } ?: return middle
    val away = Vector3(outermost.standsOn.x - middle.x, 0f, outermost.standsOn.z - middle.z)
    val length = away.length()
    val outward = if (length > 0f) away / length else Vector3.FORWARD
    return outermost.standsOn + outward * DOORWAY_STANDOFF_METERS
}
