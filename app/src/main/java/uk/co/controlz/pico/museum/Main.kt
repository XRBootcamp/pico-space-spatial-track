package uk.co.controlz.pico.museum

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import uk.co.controlz.pico.museum.ui.exhibition.addExhibition
import uk.co.controlz.pico.museum.ui.gallery.addExhibitVolume
import uk.co.controlz.pico.museum.ui.livingroom.addLivingRoom
import uk.co.controlz.pico.museum.ui.navigation.Navigator
import uk.co.controlz.pico.museum.ui.timetravel.addTimeTravel

/** The main window's id. It must match `pico.spatial.windowcontainer.id` in AndroidManifest.xml. */
const val WINDOW_CONTAINER_DEFAULT_ID = "SpatialMuseumWindowContainer"

private const val WINDOW_MIN_WIDTH = 1024
private const val WINDOW_MIN_HEIGHT = 640
private const val WINDOW_MAX_WIDTH = 1920
private const val WINDOW_MAX_HEIGHT = 1080

/**
 * Declares everything the app can show. The main window opens when the app starts; each
 * feature then adds its own windows and stages that the main window can open.
 */
fun mainApp(scope: SpatialAppScope) = with(scope) {
    addMainWindow()
    addExhibitVolume()
    addLivingRoom()
    addExhibition()
    addTimeTravel()
}

/** The flat window with the home page and the gallery. */
private fun SpatialAppScope.addMainWindow() {
    DefaultWindowContainer {
        PicoTheme {
            Navigator(
                modifier = Modifier.windowConstraints(
                    minWidth = WINDOW_MIN_WIDTH.dp,
                    minHeight = WINDOW_MIN_HEIGHT.dp,
                    maxWidth = WINDOW_MAX_WIDTH.dp,
                    maxHeight = WINDOW_MAX_HEIGHT.dp,
                )
            )
        }
    }
}
