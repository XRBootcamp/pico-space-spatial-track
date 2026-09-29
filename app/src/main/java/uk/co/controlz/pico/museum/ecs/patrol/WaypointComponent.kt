package uk.co.controlz.pico.museum.ecs.patrol

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType
import com.pico.spatial.core.math.Vector3

/** A negative pause means "use the patrol's own pauseSeconds". */
internal const val USE_PATROL_PAUSE = -1f

/** One stop on a patrol path, worked out from a [WaypointComponent] marker in the scene. */
data class Waypoint(
    val marker: Entity,
    val position: Vector3,
    val heading: Float,
    val audio: String,
    val pauseSeconds: Float
)

/**
 * Placed on empty marker entities in the Spatial Editor to lay out a patrol path.
 * Markers with the same [pathId] are visited in [order]. [audio] is an optional sound file
 * to play on arrival, and [pauseSeconds] overrides how long to wait there.
 */
@JsonType
class WaypointComponent(
    @JsonField var audio: String = "",
    @JsonField var order: Int = 0,
    @JsonField var pathId: String = "",
    @JsonField var pauseSeconds: Float = USE_PATROL_PAUSE,
) : Component() {
    override fun clone(): WaypointComponent =
        WaypointComponent(
            audio = audio,
            order = order,
            pathId = pathId,
            pauseSeconds = pauseSeconds
        )
}
