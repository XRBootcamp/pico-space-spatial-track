package uk.co.controlz.pico.museum.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import uk.co.controlz.pico.museum.content.HomePage
import uk.co.controlz.pico.museum.ui.gallery.GalleryScreen
import uk.co.controlz.pico.museum.ui.gallery.WINDOW_CONTAINER_EXHIBIT_VOLUME_ID
import uk.co.controlz.pico.museum.ui.livingroom.WINDOW_CONTAINER_LIVING_ROOM_ID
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
                onExit = {
                    spatialNavigator.closeWindowContainer(WINDOW_CONTAINER_EXHIBIT_VOLUME_ID)
                    spatialNavigator.closeWindowContainer(WINDOW_CONTAINER_LIVING_ROOM_ID)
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
