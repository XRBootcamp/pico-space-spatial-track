package uk.co.controlz.pico.museum.ui.timetravel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.pico.spatial.core.ecs.Entity
import kotlinx.coroutines.CancellationException
import uk.co.controlz.pico.museum.ecs.patrol.Astronaut
import uk.co.controlz.pico.museum.ecs.patrol.VISIT_AFTER_PLACEMENTS
import uk.co.controlz.pico.museum.ecs.patrol.admitAstronaut
import uk.co.controlz.pico.museum.ecs.patrol.visit

/**
 * Once enough exhibits stand on plinths, the astronaut walks in through the door and
 * knocks them over. This happens once per visit to the stage.
 */
@Composable
internal fun AstronautVisitWhenReady(room: TimeTravelRoom) {
    val hasEnoughExhibits = room.placedOnPlinthCount >= VISIT_AFTER_PLACEMENTS
    LaunchedEffect(room.root, hasEnoughExhibits) {
        val parent = room.root ?: return@LaunchedEffect
        if (room.hasBeenVisited || !hasEnoughExhibits) return@LaunchedEffect
        room.hasBeenVisited = true

        val astronaut = try {
            parent.admitAstronaut()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            room.hasLoadFailed = true
            return@LaunchedEffect
        }
        room.astronaut = astronaut
        try {
            runVisit(astronaut, parent, room)
        } finally {
            astronaut.discard()
            room.astronaut = null
        }
    }
}

private suspend fun runVisit(astronaut: Astronaut, parent: Entity, room: TimeTravelRoom) {
    val exhibitsOnPlinths = room.placements.values.filter { placement -> placement.isOnPlinth }

    // Walls, tables and plinths are in the way; the floor isn't.
    val surfaceObstacles = room.surfaces.values
        .filterNot { surface -> surface.isFloor }
        .map { surface -> surface.entity }
    val plinthObstacles = room.placements.values.map { placement -> placement.plinth }

    astronaut.visit(
        room = parent,
        placements = exhibitsOnPlinths,
        doorway = findDoorwayStandingSpot(room.surfaces),
        obstacles = surfaceObstacles + plinthObstacles
    )
}
