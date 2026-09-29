package uk.co.controlz.pico.museum.ui.timetravel

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.Stage
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.platform.resize.ContainerResizeType

const val STAGE_TIME_TRAVEL_ID = "SpatialMuseumTimeTravelStage"
const val WINDOW_CONTAINER_PICKER_ID = "SpatialMuseumExhibitPicker"

private const val PICKER_WIDTH = 900
private const val PICKER_HEIGHT = 640
private const val PICKER_MAX_WIDTH = 1920
private const val PICKER_MAX_HEIGHT = 1080

/**
 * Declares the time travel stage and the exhibit picker window that opens with it.
 * Called from `mainApp`. The physics system it relies on is registered by `addExhibition()`.
 */
fun SpatialAppScope.addTimeTravel() {
    WindowContainer(
        id = WINDOW_CONTAINER_PICKER_ID,
        resizeType = ContainerResizeType.ContentSize,
        defaultSize = WindowContainerSize(width = PICKER_WIDTH.dp, height = PICKER_HEIGHT.dp),
        form = Form.Planar
    ) {
        PicoTheme {
            ExhibitPicker(
                modifier = Modifier.windowConstraints(
                    minWidth = PICKER_WIDTH.dp,
                    minHeight = PICKER_HEIGHT.dp,
                    maxWidth = PICKER_MAX_WIDTH.dp,
                    maxHeight = PICKER_MAX_HEIGHT.dp,
                )
            )
        }
    }

    Stage(id = STAGE_TIME_TRAVEL_ID) {
        PicoTheme { TimeTravelStage() }
    }
}
