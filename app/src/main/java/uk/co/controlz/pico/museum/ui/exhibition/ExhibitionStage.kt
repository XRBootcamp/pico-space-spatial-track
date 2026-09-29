package uk.co.controlz.pico.museum.ui.exhibition

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ImageBasedLightSource
import com.pico.spatial.core.ecs.LoadType
import com.pico.spatial.core.ecs.StageEnvironmentLightingComponent
import com.pico.spatial.core.ecs.resource.AssetBundle
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.SpatialPointerInfo
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialPointerEvent
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.spatial.ui.platform.PhysicalLengthConverter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uk.co.controlz.pico.museum.R
import uk.co.controlz.pico.museum.ecs.exit.ExitComponent
import uk.co.controlz.pico.museum.ecs.findComponentInAncestors
import uk.co.controlz.pico.museum.ecs.gravity.GravityButtonComponent
import uk.co.controlz.pico.museum.ecs.gravity.installPhysicsWorld
import uk.co.controlz.pico.museum.ecs.gravity.isFloating
import uk.co.controlz.pico.museum.ecs.gravity.toggleGravity
import uk.co.controlz.pico.museum.ecs.loadEditorBundle
import uk.co.controlz.pico.museum.ecs.loadScene
import uk.co.controlz.pico.museum.ecs.patrol.closeAnimatorAndNarrator
import uk.co.controlz.pico.museum.ecs.patrol.knockDown
import uk.co.controlz.pico.museum.ecs.patrol.spawnAstronaut
import uk.co.controlz.pico.museum.ecs.push.pushAwayFrom
import uk.co.controlz.pico.museum.ecs.push.stopPushTracking
import uk.co.controlz.pico.museum.ecs.removeAndDestroy
import uk.co.controlz.pico.museum.ecs.teleport.VisitorTracking
import uk.co.controlz.pico.museum.ecs.teleport.requestTeleport
import uk.co.controlz.pico.museum.ecs.teleport.stopTeleportTracking
import uk.co.controlz.pico.museum.ui.stage.MinimizeMainWindowOnEnter
import uk.co.controlz.pico.museum.ui.stage.rememberLeaveStageAction
import uk.co.controlz.pico.museum.ui.toMeters

private const val SCENE_MUSEUM = "Museum"
private const val SCENE_ROOT = "Root"

/** Image-based lighting: a panorama used to light the museum realistically. */
private const val IBL_PATH = "ibl.ktx"
private const val ENVIRONMENT_EXPOSURE = 8f

/**
 * The full VR museum (`Museum.usda`). The visitor can:
 * - click the floor to teleport, and flick the thumbstick to turn;
 * - press the gravity button to make the exhibits float, then click exhibits to push them;
 * - follow the astronaut tour guide, who narrates each exhibit;
 * - click the exit door to leave.
 */
@Composable
fun ExhibitionStage() {
    val context = LocalContext.current
    val lengthConverter = LocalPhysicalLengthConverter.current
    val scope = rememberCoroutineScope()
    val leaveExhibition = rememberLeaveStageAction()

    var bundle by remember { mutableStateOf<AssetBundle?>(null) }
    var museum by remember { mutableStateOf<Entity?>(null) }
    var astronaut by remember { mutableStateOf<Entity?>(null) }
    var lighting by remember { mutableStateOf<Entity?>(null) }
    var hasLoadFailed by remember { mutableStateOf(false) }
    val visitor = remember { VisitorTracking.acquire() }

    MinimizeMainWindowOnEnter()

    DisposableEffect(Unit) {
        onDispose {
            astronaut?.closeAnimatorAndNarrator()
            astronaut?.removeAndDestroy()
            lighting?.removeAndDestroy()
            museum?.stopTeleportTracking()
            museum?.stopPushTracking()
            museum?.removeAndDestroy()
            VisitorTracking.release()
            bundle?.takeIf { it.valid }?.close()
        }
    }

    /** Pointer pressed on part of the museum: while floating, push that exhibit. */
    fun handlePointerDown(clicked: Entity, loadedMuseum: Entity, pointer: SpatialPointerInfo) {
        if (isFloating(loadedMuseum)) {
            clicked.pushAwayFrom(visitor, loadedMuseum, pointer.uptimeMillis)
        }
    }

    /** Pointer released: teleport (if it was the floor), then check the button and the exit. */
    fun handlePointerUp(clicked: Entity, loadedMuseum: Entity, pointer: SpatialPointerInfo) {
        val landing = lengthConverter.positionInMeters(pointer)
        loadedMuseum.requestTeleport(clicked, landing)

        val gravityButton = clicked.findComponentInAncestors<GravityButtonComponent>()
        if (gravityButton != null) {
            pressGravityButton(gravityButton, loadedMuseum, astronaut)
            return
        }
        val exit = clicked.findComponentInAncestors<ExitComponent>()
        if (exit?.isEnabled == true) {
            leaveExhibition()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SpatialView(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(museum) {
                    val museumTarget = museum?.let { loaded -> TargetEntity.hit(loaded) }
                    detectSpatialPointerEvent(context, museumTarget) { pointers ->
                        val loadedMuseum = museum
                        if (loadedMuseum != null) {
                            for (pointer in pointers) {
                                val clicked = pointer.targetedEntity ?: continue
                                if (pointer.isDownEvent()) {
                                    handlePointerDown(clicked, loadedMuseum, pointer)
                                } else if (pointer.isUpEvent()) {
                                    handlePointerUp(clicked, loadedMuseum, pointer)
                                }
                            }
                        }
                        false // don't consume the event
                    }
                },
            initial = { content, _ ->
                try {
                    val light = createEnvironmentLighting()
                    content.addEntity(light)
                    lighting = light

                    val loadedBundle = loadEditorBundle()
                    bundle = loadedBundle
                    val loadedMuseum = loadedBundle.loadScene(SCENE_MUSEUM)
                    loadedMuseum.installPhysicsWorld()
                    museum = loadedMuseum
                    content.addEntity(loadedMuseum)

                    val root = loadedMuseum.findEntity(SCENE_ROOT) ?: loadedMuseum
                    astronaut = spawnAstronaut(root, scope)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (failure: Exception) {
                    hasLoadFailed = true
                }
            }
        )
        if (hasLoadFailed) {
            Text(
                text = stringResource(R.string.exhibition_unavailable),
                modifier = Modifier.align(Alignment.Center),
                style = PicoTheme.typography.titleMedium,
                color = PicoTheme.colorScheme.labelSecondary
            )
        }
    }
}

/** Toggles gravity. If the museum is now floating, the astronaut falls over. */
private fun pressGravityButton(
    button: GravityButtonComponent,
    museum: Entity,
    astronaut: Entity?
) {
    if (!button.isEnabled) return
    button.toggleGravity(museum)
    if (isFloating(museum)) {
        astronaut?.knockDown()
    }
}

/** Where the pointer hit, converted from dp to metres. */
private fun PhysicalLengthConverter.positionInMeters(pointer: SpatialPointerInfo): Vector3 {
    val meters = toMeters(pointer.position3D)
    return Vector3(meters.x, meters.y, meters.z)
}

/** An entity that lights the whole stage from the `ibl.ktx` panorama. */
private suspend fun createEnvironmentLighting(): Entity {
    val panorama = withContext(Dispatchers.IO) {
        TextureResource.load(path = IBL_PATH, loadType = LoadType.FROM_ASSETS)
    }
    val lighting = Entity()
    panorama.use { texture ->
        val lightSource = ImageBasedLightSource.Single(texture)
        lighting.components.set(StageEnvironmentLightingComponent(lightSource, ENVIRONMENT_EXPOSURE))
    }
    return lighting
}
