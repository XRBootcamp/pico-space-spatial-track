package uk.co.controlz.pico.museum.ecs.activation

import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.EntityQueryCondition
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.VideoPlayerComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.VideoMaterial
import com.pico.spatial.core.ecs.video.CypressMediaPlayer
import com.pico.spatial.core.ecs.video.CypressMediaPlayerCallback
import com.pico.spatial.core.ecs.video.CypressMediaPlayerErrorCode
import com.pico.spatial.core.ecs.video.VideoDimensionMode
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.suspendCancellableCoroutine
import uk.co.controlz.pico.museum.ecs.removeAndDestroy
import uk.co.controlz.pico.museum.ecs.screen.ScreenComponent
import uk.co.controlz.pico.museum.platform.SpatialApplication
import kotlin.coroutines.resume

private const val PANEL_CORNER_RADIUS = 0f
private const val VIDEO_VOLUME = 0.4f

/**
 * Plays the video at [assetPath] on the TV screen in the room (the entity with a
 * [ScreenComponent]). A flat video panel the size of the screen is placed on top of it.
 */
internal fun activateVideo(assetPath: String) = ExhibitActivation { exhibit ->
    val screen = exhibit.findScreenInScene() ?: return@ExhibitActivation
    val screenBounds = screen.getVisualBounds(relativeTo = screen)
    val facing = screenBounds.size.thinnestAxis()

    val panelWidth = screenBounds.size.widthWhenFacing(facing)
    val panelHeight = screenBounds.size.heightWhenFacing(facing)
    val mesh = MeshResource.createVideoPanel(panelWidth, panelHeight, PANEL_CORNER_RADIUS)
    if (!mesh.valid) {
        mesh.close()
        return@ExhibitActivation
    }

    val player = CypressMediaPlayer()
    val panel = createVideoPanel(screen, screenBounds, facing, player, mesh)
    try {
        playUntilFinished(player, assetPath)
    } finally {
        player.stop()
        player.unregisterCypressMediaPlayerCallback()
        player.close()
        panel.removeAndDestroy()
        mesh.close()
    }
}

/** Creates a child of [screen] that shows [player]'s video on [mesh], lined up with the screen. */
private fun createVideoPanel(
    screen: Entity,
    screenBounds: BoundingBox,
    facing: Axis,
    player: CypressMediaPlayer,
    mesh: MeshResource
): Entity {
    val panel = Entity()
    screen.addChild(panel)

    val center = screenBounds.center
    val panelTransform = panel.components[TransformComponent::class.java]
    panelTransform?.setPosition(Vector3(center.x, center.y, center.z))
    panelTransform?.setEulerAngles(facing.panelOrientation())

    val material = VideoMaterial(
        BlendingMode.OPAQUE,
        VideoDimensionMode.MONO,
        MaterialCullingMode.BACK
    )
    panel.components.set(VideoPlayerComponent(player, mesh, material))
    return panel
}

/** The three directions a flat screen could be facing. */
private enum class Axis { X, Y, Z }

/** A screen is thinnest in the direction it faces. */
private fun Vector3.thinnestAxis(): Axis = when (minOf(x, y, z)) {
    x -> Axis.X
    y -> Axis.Y
    else -> Axis.Z
}

private fun Vector3.widthWhenFacing(facing: Axis): Float = if (facing == Axis.X) z else x

private fun Vector3.heightWhenFacing(facing: Axis): Float = if (facing == Axis.Y) z else y

/** How to turn a video panel (which faces +Z) so it faces along this axis. */
private fun Axis.panelOrientation(): EulerAngles = when (this) {
    Axis.X -> EulerAngles(0f, 90f, 0f)
    Axis.Y -> EulerAngles(-90f, 180f, 0f)
    Axis.Z -> EulerAngles(0f, 0f, 0f)
}

private fun Entity.findScreenInScene(): Entity? {
    val screens = EntityQueryCondition.hasComponent(ScreenComponent::class.java)
    val allScreens = scene?.queryEntity(screens) ?: return null
    return allScreens.firstOrNull { screen ->
        screen.components[ScreenComponent::class.java]?.isEnabled == true
    }
}

/** Starts the video and suspends until it finishes or fails. */
private suspend fun playUntilFinished(player: CypressMediaPlayer, assetPath: String) {
    suspendCancellableCoroutine<Unit> { continuation ->
        val onFinished: () -> Unit = {
            if (continuation.isActive) continuation.resume(Unit)
        }
        player.registerCypressMediaPlayerCallback(PlayWhenReadyCallback(player, onFinished))

        val file = SpatialApplication.context.assets.openFd(assetPath)
        player.setDataSource(file)
        file.close()

        val isPreparing = player.prepareAsync()
        if (!isPreparing) onFinished()
    }
}

/** Starts playback as soon as the video is ready, and reports when it ends or fails. */
private class PlayWhenReadyCallback(
    private val player: CypressMediaPlayer,
    private val onFinished: () -> Unit
) : CypressMediaPlayerCallback {
    override fun onPrepared() {
        player.setVolume(VIDEO_VOLUME)
        player.play()
    }

    override fun onCompleted() = onFinished()
    override fun onError(error: CypressMediaPlayerErrorCode) = onFinished()

    // Events we don't need.
    override fun onStarted() = Unit
    override fun onSeekToCompleted() = Unit
    override fun onPaused() = Unit
    override fun onStopped() = Unit
    override fun onVideoSizeChanged(width: Int, height: Int) = Unit
}
