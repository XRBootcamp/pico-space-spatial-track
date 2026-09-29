package uk.co.controlz.pico.museum.ui.timetravel

import com.pico.spatial.core.math.Vector3
import java.util.UUID
import uk.co.controlz.pico.museum.ecs.patrol.DOORWAY_STANDOFF_METERS

/**
 * Where the visiting astronaut should appear: on the floor just inside the room's door,
 * a little way toward the middle of the floor. Returns null if no door has been found.
 */
internal fun findDoorwayStandingSpot(surfaces: Map<UUID, Surface>): Vector3? {
    val door = surfaces.values.firstOrNull { surface -> surface.isWayOut } ?: return null
    val ground = surfaces.ground()

    // The door's centre, lowered to floor height.
    val floorHeight = ground?.center?.y ?: door.center.y
    val doorOnFloor = Vector3(door.center.x, floorHeight, door.center.z)

    // Step in from the door toward the middle of the floor.
    val floorMiddle = ground?.center ?: return doorOnFloor
    val inwards = Vector3(floorMiddle.x - doorOnFloor.x, 0f, floorMiddle.z - doorOnFloor.z)
    val distance = inwards.length()
    if (distance <= 0f) return doorOnFloor
    return doorOnFloor + inwards / distance * DOORWAY_STANDOFF_METERS
}
