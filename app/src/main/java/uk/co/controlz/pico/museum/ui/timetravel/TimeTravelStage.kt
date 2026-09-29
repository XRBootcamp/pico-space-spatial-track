package uk.co.controlz.pico.museum.ui.timetravel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialPointerEvent
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.drop
import uk.co.controlz.pico.museum.R
import uk.co.controlz.pico.museum.ecs.faceTheViewer
import uk.co.controlz.pico.museum.ecs.isDescendantOf
import uk.co.controlz.pico.museum.ecs.placement.loadPlinthTemplate
import uk.co.controlz.pico.museum.ui.stage.MinimizeMainWindowOnEnter
import uk.co.controlz.pico.museum.ui.stage.rememberLeaveStageAction
import uk.co.controlz.pico.museum.ui.timetravel.components.SurfaceLabel

private const val EXIT_LABEL_PANEL_ID = "surface_label"
private const val ROOM_ROOT_NAME = "surfaces"

/**
 * The mixed reality stage. The visitor stays in their own room (passthrough) while the
 * headset scans it for floor, walls, tables and the door. From the picker window they
 * choose exhibits and place them in the room: on a marble plinth on the floor, or straight
 * onto a table. Once three stand on plinths, an astronaut arrives through the door and
 * knocks them over. Clicking the door (or "Leave the Room") ends the stage.
 *
 * The work is split into effects, each in its own file:
 * - [ScanRoomPlanes]: plane tracking, in `PlaneScanning.kt`
 * - [FollowPointerEveryFrame]: carrying and placing, in `CarriedExhibitController.kt`
 * - [AstronautVisitWhenReady]: the astronaut, in `AstronautVisitEffect.kt`
 */
@Composable
fun TimeTravelStage() {
    val context = LocalContext.current
    val spatialNavigator = LocalSpatialNavigator.current
    val leaveTimeTravel = rememberLeaveStageAction()
    val room = remember { TimeTravelRoom() }
    val exitLabelSize = panelSize(Float.NaN, Float.NaN) // sized by its content

    MinimizeMainWindowOnEnter()

    // Open the picker window when the stage starts.
    LaunchedEffect(Unit) {
        TimeTravelSelection.reset()
        spatialNavigator.openWindowContainer(WINDOW_CONTAINER_PICKER_ID)
    }

    // Tuck the picker away while an exhibit is carried or loading, so it's not in the way.
    LaunchedEffect(Unit) {
        val isPickerInTheWay = snapshotFlow { room.carried != null || room.isLoadingPick }
        isPickerInTheWay.drop(1).collect { shouldHide ->
            if (shouldHide) {
                spatialNavigator.minimizeWindowContainer(WINDOW_CONTAINER_PICKER_ID)
            } else {
                spatialNavigator.restoreWindowContainer(WINDOW_CONTAINER_PICKER_ID)
            }
        }
    }

    // Exhibits picked in the picker window.
    LaunchedEffect(room.root, room.materials, room.plinthTemplate) {
        val parent = room.root ?: return@LaunchedEffect
        val materials = room.materials ?: return@LaunchedEffect
        val plinth = room.plinthTemplate ?: return@LaunchedEffect
        TimeTravelSelection.picked.collect { exhibitId ->
            room.pickUp(exhibitId, parent, materials, plinth)
        }
    }

    // Buttons in the picker window.
    LaunchedEffect(Unit) {
        TimeTravelSelection.requests.collect { request ->
            when (request) {
                TimeTravelSelection.Request.CANCEL -> room.cancelCarrying()
                TimeTravelSelection.Request.LEAVE -> leaveTimeTravel()
            }
        }
    }

    ScanRoomPlanes(room)
    FollowPointerEveryFrame(room)
    AstronautVisitWhenReady(room)

    DisposableEffect(Unit) {
        onDispose {
            spatialNavigator.closeWindowContainer(WINDOW_CONTAINER_PICKER_ID)
            TimeTravelSelection.reset()
            room.discardAll()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SpatialView(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(room.root) {
                    val roomTarget = room.root?.let { root -> TargetEntity.hit(root) }
                    detectSpatialPointerEvent(context, roomTarget) { pointers ->
                        val lastPointer = pointers.lastOrNull()
                        val clicked = lastPointer?.takeIf { it.isUpEvent() }?.targetedEntity
                        if (clicked != null && room.isDoor(clicked)) {
                            leaveTimeTravel()
                        }
                        false // don't consume the event
                    }
                },
            attachments = {
                val isPointingAtDoor = room.pointedAt?.isWayOut == true
                if (isPointingAtDoor) {
                    AttachmentPanel(id = EXIT_LABEL_PANEL_ID, size = exitLabelSize) {
                        PicoTheme { SurfaceLabel() }
                    }
                }
            },
            update = { content, attachments ->
                content.entities.filterNot { it.valid }.forEach(content::removeEntity)
                val label = attachments.entity(EXIT_LABEL_PANEL_ID)
                if (label != null && label !in content.entities) {
                    content.addEntity(label)
                    label.faceTheViewer()
                }
                room.exitLabel = label
            },
            initial = { content, _ ->
                try {
                    room.materials = loadSurfaceMaterials()
                    val root = Entity()
                    root.setName(ROOM_ROOT_NAME)
                    content.addEntity(root)
                    room.root = root
                    room.plinthTemplate = loadPlinthTemplate()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (failure: Exception) {
                    room.hasLoadFailed = true
                }
            }
        )
        if (room.hasLoadFailed) {
            Text(
                text = stringResource(R.string.time_travel_unavailable),
                modifier = Modifier.align(Alignment.Center),
                style = PicoTheme.typography.titleMedium,
                color = PicoTheme.colorScheme.labelSecondary
            )
        }
    }
}

/** True if [clicked] is (part of) the room's door. */
private fun TimeTravelRoom.isDoor(clicked: Entity): Boolean =
    surfaces.values.any { surface -> surface.isWayOut && clicked.isDescendantOf(surface.entity) }
