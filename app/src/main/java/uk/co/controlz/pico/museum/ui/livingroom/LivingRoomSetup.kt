package uk.co.controlz.pico.museum.ui.livingroom

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.foundation.dsl.WorldScale
import com.pico.spatial.ui.foundation.dsl.registerComponent
import com.pico.spatial.ui.foundation.dsl.registerSystem
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import uk.co.controlz.pico.museum.ecs.ExhibitComponent
import uk.co.controlz.pico.museum.ecs.launch.LaunchComponent
import uk.co.controlz.pico.museum.ecs.launch.LaunchSystem
import uk.co.controlz.pico.museum.ecs.patrol.PatrolComponent
import uk.co.controlz.pico.museum.ecs.patrol.PatrolSystem
import uk.co.controlz.pico.museum.ecs.patrol.WaypointComponent
import uk.co.controlz.pico.museum.ecs.screen.ScreenComponent
import uk.co.controlz.pico.museum.ecs.spin.SpinComponent
import uk.co.controlz.pico.museum.ecs.spin.SpinSystem

const val WINDOW_CONTAINER_LIVING_ROOM_ID = "SpatialMuseumLivingRoomVolume"

/** The volume's starting size in dp. The room model is scaled to fit whatever size it has. */
const val ROOM_SIZE = 1400
private const val ROOM_MIN_SIZE = 700
private const val ROOM_MAX_SIZE = 2700

/**
 * Declares the Living Room volume, plus the custom components used in `LivingRoom.usda`
 * and the systems that drive them. Called from `mainApp`.
 *
 * Every component used in an editor scene must be registered here, or it is ignored when
 * the scene is loaded.
 */
fun SpatialAppScope.addLivingRoom() {
    registerComponent<ExhibitComponent>()
    registerComponent<LaunchComponent>()
    registerComponent<PatrolComponent>()
    registerComponent<ScreenComponent>()
    registerComponent<SpinComponent>()
    registerComponent<WaypointComponent>()
    registerSystem<LaunchSystem>()
    registerSystem<PatrolSystem>()
    registerSystem<SpinSystem>()

    WindowContainer(
        id = WINDOW_CONTAINER_LIVING_ROOM_ID,
        resizeType = ContainerResizeType.ContentSize,
        defaultSize = WindowContainerSize(
            width = ROOM_SIZE.dp,
            height = ROOM_SIZE.dp,
            depth = ROOM_SIZE.dp
        ),
        form = Form.Volumetric,
        worldScale = WorldScale.Fixed,
        enableMaterialBackground = false
    ) {
        PicoTheme {
            LivingRoomVolume(
                modifier = Modifier.windowConstraints(
                    minWidth = ROOM_MIN_SIZE.dp,
                    minHeight = ROOM_MIN_SIZE.dp,
                    minDepth = ROOM_MIN_SIZE.dp,
                    maxWidth = ROOM_MAX_SIZE.dp,
                    maxHeight = ROOM_MAX_SIZE.dp,
                    maxDepth = ROOM_MAX_SIZE.dp
                )
            )
        }
    }
}
