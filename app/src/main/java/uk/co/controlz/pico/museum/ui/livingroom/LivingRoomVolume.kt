package uk.co.controlz.pico.museum.ui.livingroom

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.AssetBundle
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.toMeters
import kotlinx.coroutines.CancellationException
import uk.co.controlz.pico.museum.R
import uk.co.controlz.pico.museum.data.repository.ExhibitRepository
import uk.co.controlz.pico.museum.domain.model.Exhibit
import uk.co.controlz.pico.museum.ecs.ExhibitComponent
import uk.co.controlz.pico.museum.ecs.faceTheViewer
import uk.co.controlz.pico.museum.ecs.findAncestorWithComponent
import uk.co.controlz.pico.museum.ecs.loadEditorBundle
import uk.co.controlz.pico.museum.ecs.loadScene
import uk.co.controlz.pico.museum.ecs.removeAndDestroy
import uk.co.controlz.pico.museum.ui.livingroom.components.LivingRoomExhibitPanel

private const val SCENE_LIVING_ROOM = "LivingRoom"
private const val DETAILS_PANEL_ID = "exhibit_details"
private const val PANEL_WIDTH_METERS = 0.34f
private const val PANEL_HEIGHT_METERS = 0.32f

/** Gap between the top of the exhibit and the bottom of its panel. */
private const val PANEL_LIFT_METERS = 0.1f

/** How far the panel must stay inside the room's walls. */
private const val PANEL_MARGIN_METERS = 0.06f

/**
 * A volume containing a small furnished living room built in the Spatial Editor
 * (`LivingRoom.usda`). Tapping an exhibit opens a details panel floating above it,
 * where the visitor can activate the exhibit.
 *
 * The volume can be resized, so the room model is scaled to match the volume's width.
 */
@Composable
fun LivingRoomVolume(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val detailsPanelSize = panelSize(PANEL_WIDTH_METERS, PANEL_HEIGHT_METERS)

    var bundle by remember { mutableStateOf<AssetBundle?>(null) }
    var hasLoadFailed by remember { mutableStateOf(false) }
    var livingRoom by remember { mutableStateOf<Entity?>(null) }
    var roomCenter by remember { mutableStateOf(Vector3.ZERO) }
    var selectedExhibit by remember { mutableStateOf<Exhibit?>(null) }
    var selectedEntity by remember { mutableStateOf<Entity?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            livingRoom?.removeAndDestroy()
            bundle?.takeIf { it.valid }?.close()
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val roomScale = maxWidth / ROOM_SIZE.dp
        val volumeSizeMeters = maxWidth.toMeters

        SpatialView(
            modifier = Modifier.pointerInput(livingRoom) {
                val roomTarget = livingRoom?.let { room -> TargetEntity.hit(room) }
                detectSpatialTapGesture(context = context, targetedToEntity = roomTarget) { tap ->
                    // The tap hits one part of a model; walk up to the exhibit it belongs to.
                    val exhibitEntity = tap.targetEntity?.findAncestorWithComponent<ExhibitComponent>()
                    selectedEntity = exhibitEntity
                    selectedExhibit = exhibitEntity?.toExhibit()
                }
            },
            attachments = {
                val exhibit = selectedExhibit
                if (exhibit != null) {
                    AttachmentPanel(id = DETAILS_PANEL_ID, size = detailsPanelSize) {
                        PicoTheme {
                            LivingRoomExhibitPanel(
                                exhibit = exhibit,
                                entity = selectedEntity,
                                onClose = {
                                    selectedExhibit = null
                                    selectedEntity = null
                                }
                            )
                        }
                    }
                }
            },
            update = { content, attachments ->
                content.entities.filterNot { it.valid }.forEach(content::removeEntity)

                val room = livingRoom?.takeIf { it.valid }
                val roomBounds = room?.scaleAround(roomCenter, roomScale)

                // The panel entity only exists while an exhibit is selected.
                val panel = attachments.entity(DETAILS_PANEL_ID)
                if (panel != null) {
                    if (panel !in content.entities) {
                        content.addEntity(panel)
                        panel.faceTheViewer()
                    }
                    panel.floatAbove(selectedEntity, roomBounds, volumeSizeMeters)
                }
            },
            initial = { content, _ ->
                try {
                    val loadedBundle = loadEditorBundle()
                    bundle = loadedBundle
                    val room = loadedBundle.loadScene(SCENE_LIVING_ROOM)
                    content.addEntity(room)
                    livingRoom = room
                    roomCenter = room.getVisualBounds(relativeTo = null).center
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (failure: Exception) {
                    hasLoadFailed = true
                }
            }
        )
        if (hasLoadFailed) {
            Text(
                text = stringResource(R.string.living_room_unavailable),
                modifier = Modifier.align(Alignment.Center),
                style = PicoTheme.typography.titleMedium,
                color = PicoTheme.colorScheme.labelSecondary
            )
        }
    }
}

/**
 * Scales the room by [scale] while keeping [center] in the same place, so the room grows
 * and shrinks from its middle. Returns the room's new bounds, or null if it has none.
 */
private fun Entity.scaleAround(center: Vector3, scale: Float): BoundingBox? {
    val transform = components[TransformComponent::class.java] ?: return null
    transform.setScaleVector(Vector3(scale))

    // Scaling pulls every point toward the origin; move back by the amount the centre moved.
    val shift = 1f - scale
    transform.setPosition(Vector3(center.x * shift, center.y * shift, center.z * shift))

    val bounds = getVisualBounds(relativeTo = null)
    return if (bounds.isEmpty()) null else bounds
}

/**
 * Places this panel just above [exhibit], but keeps it inside the room's walls and
 * below the top of the volume.
 */
private fun Entity.floatAbove(exhibit: Entity?, room: BoundingBox?, volumeSizeMeters: Float) {
    if (room == null) return
    val liveExhibit = exhibit?.takeIf { it.valid } ?: return
    val exhibitBounds = liveExhibit.getVisualBounds(relativeTo = null)

    val halfWidth = PANEL_WIDTH_METERS / 2f
    val halfHeight = PANEL_HEIGHT_METERS / 2f

    // Left/right: above the exhibit, but not through a side wall.
    val minX = room.min.x + halfWidth + PANEL_MARGIN_METERS
    val maxX = room.max.x - halfWidth - PANEL_MARGIN_METERS
    val x = exhibitBounds.center.x.coerceIn(minX, maxX)

    // Up/down: just above the exhibit, but not out of the top of the volume.
    val wantedY = exhibitBounds.max.y + PANEL_LIFT_METERS + halfHeight
    val highestY = volumeSizeMeters / 2f - halfHeight
    val y = wantedY.coerceAtMost(highestY)

    // Front/back: in line with the exhibit, but not through the back wall.
    val minZ = room.min.z + PANEL_MARGIN_METERS
    val maxZ = room.max.z - PANEL_MARGIN_METERS
    val z = exhibitBounds.center.z.coerceIn(minZ, maxZ)

    components[TransformComponent::class.java]?.setPosition(Vector3(x, y, z))
}

/** Looks up the [Exhibit] for an entity tagged with an [ExhibitComponent]. */
private fun Entity.toExhibit(): Exhibit? {
    val exhibitId = components[ExhibitComponent::class.java]?.exhibitId ?: return null
    return ExhibitRepository.findById(exhibitId)
}
