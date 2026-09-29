package uk.co.controlz.pico.museum.ui.gallery

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.foundation.dsl.WorldScale
import com.pico.spatial.ui.foundation.dsl.registerSystem
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import uk.co.controlz.pico.museum.ecs.RotationSystem

const val WINDOW_CONTAINER_EXHIBIT_VOLUME_ID = "SpatialMuseumExhibitVolume"

/** Key used to pass the exhibit id to the exhibit volume when it is opened. */
const val CROSS_CONTAINER_BUNDLE_EXHIBIT_ID = "exhibit_id"

/** Width, height and depth of the exhibit volume, in dp. */
private const val VOLUME_SIZE = 1200

/** Declares the exhibit volume and the ECS system it needs. Called from `mainApp`. */
fun SpatialAppScope.addExhibitVolume() {
    registerSystem<RotationSystem>()

    WindowContainer(
        id = WINDOW_CONTAINER_EXHIBIT_VOLUME_ID,
        resizeType = ContainerResizeType.ContentSize,
        defaultSize = WindowContainerSize(
            width = VOLUME_SIZE.dp,
            height = VOLUME_SIZE.dp,
            depth = VOLUME_SIZE.dp
        ),
        form = Form.Volumetric,
        worldScale = WorldScale.Fixed,
        enableMaterialBackground = false
    ) {
        PicoTheme {
            ExhibitVolume(
                modifier = Modifier.windowConstraints(
                    width = VOLUME_SIZE.dp,
                    height = VOLUME_SIZE.dp,
                    depth = VOLUME_SIZE.dp
                )
            )
        }
    }
}
