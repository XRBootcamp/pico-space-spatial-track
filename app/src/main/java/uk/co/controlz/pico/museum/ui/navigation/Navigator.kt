package uk.co.controlz.pico.museum.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.OpenStageResult
import com.pico.spatial.ui.platform.containers.SpatialNavigator
import com.pico.spatial.ui.platform.containers.StageStyle
import kotlinx.coroutines.launch
import uk.co.controlz.pico.museum.content.HomePage
import uk.co.controlz.pico.museum.ui.exhibition.STAGE_EXHIBITION_ID
import uk.co.controlz.pico.museum.ui.gallery.GalleryScreen
import uk.co.controlz.pico.museum.ui.gallery.WINDOW_CONTAINER_EXHIBIT_VOLUME_ID
import uk.co.controlz.pico.museum.ui.livingroom.WINDOW_CONTAINER_LIVING_ROOM_ID
import uk.co.controlz.pico.museum.ui.timetravel.STAGE_TIME_TRAVEL_ID
import kotlin.system.exitProcess

private const val NAV_ROUTE_HOME = "homepage"
private const val NAV_ROUTE_GALLERY = "gallery"

/**
 * The content of the main window. It switches between the home page and the gallery page.
 *
 * Two kinds of navigation are used:
 * - `navController` changes the page shown inside this window (normal Jetpack Navigation).
 * - `spatialNavigator` opens and closes other windows, volumes and stages.
 */
@Composable
fun Navigator(modifier: Modifier = Modifier) {
    val spatialNavigator = LocalSpatialNavigator.current
    val navController = rememberNavController()
    val openStage = rememberOpenStageAction()

    NavHost(
        navController = navController,
        startDestination = NAV_ROUTE_HOME,
        modifier = modifier
    ) {
        composable(NAV_ROUTE_HOME) {
            HomePage(
                onNavToGallery = {
                    navController.navigate(NAV_ROUTE_GALLERY) { launchSingleTop = true }
                },
                onNavToExhibition = { openStage(STAGE_EXHIBITION_ID, StageStyle.Full) },
                onNavToTimeTravel = { openStage(STAGE_TIME_TRAVEL_ID, StageStyle.Mixed) },
                onExit = {
                    closeGalleryVolumes(spatialNavigator)
                    spatialNavigator.closeWindowContainer()
                    exitProcess(0)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        composable(NAV_ROUTE_GALLERY) {
            GalleryScreen(
                onBack = { navController.popBackStack() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Returns an action that opens a stage with the given id and style. If the system allows
 * the stage to open, the gallery volumes are closed. Taps while a stage is already
 * opening are ignored.
 */
@Composable
private fun rememberOpenStageAction(): (stageId: String, style: StageStyle) -> Unit {
    val spatialNavigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    var isOpeningStage by remember { mutableStateOf(false) }

    return { stageId, style ->
        if (!isOpeningStage) {
            isOpeningStage = true
            scope.launch {
                try {
                    val result = spatialNavigator.openStage(id = stageId, style = style)
                    if (result is OpenStageResult.Allowed) {
                        closeGalleryVolumes(spatialNavigator)
                    }
                } finally {
                    isOpeningStage = false
                }
            }
        }
    }
}

/** Closes the exhibit volume and the Living Room volume, if they are open. */
private fun closeGalleryVolumes(spatialNavigator: SpatialNavigator) {
    spatialNavigator.closeWindowContainer(WINDOW_CONTAINER_EXHIBIT_VOLUME_ID)
    spatialNavigator.closeWindowContainer(WINDOW_CONTAINER_LIVING_ROOM_ID)
}
