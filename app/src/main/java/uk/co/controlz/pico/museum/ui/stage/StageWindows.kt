package uk.co.controlz.pico.museum.ui.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uk.co.controlz.pico.museum.WINDOW_CONTAINER_DEFAULT_ID

/**
 * Helpers shared by the stages. A "stage" is a full-surroundings experience; while one is
 * open, the main window is minimised, and it comes back when the stage closes.
 */

private const val MINIMIZE_ATTEMPTS = 20
private const val MINIMIZE_RETRY_MILLIS = 100L

/**
 * Minimises the main window when the stage opens. Just after a stage opens the window may
 * not be ready to minimise, so this tries again a few times.
 */
@Composable
fun MinimizeMainWindowOnEnter() {
    val spatialNavigator = LocalSpatialNavigator.current
    LaunchedEffect(Unit) {
        repeat(MINIMIZE_ATTEMPTS) {
            val isMinimized = spatialNavigator.minimizeWindowContainer(WINDOW_CONTAINER_DEFAULT_ID)
            if (isMinimized) return@LaunchedEffect
            delay(MINIMIZE_RETRY_MILLIS)
        }
    }
}

/**
 * Returns an action that brings the main window back and closes the stage.
 * Calling it more than once (for example a double click on the exit) does nothing extra.
 */
@Composable
fun rememberLeaveStageAction(): () -> Unit {
    val spatialNavigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    var isLeaving by remember { mutableStateOf(false) }
    return {
        if (!isLeaving) {
            isLeaving = true
            scope.launch {
                spatialNavigator.restoreWindowContainer(WINDOW_CONTAINER_DEFAULT_ID)
                spatialNavigator.closeStage()
            }
        }
    }
}
