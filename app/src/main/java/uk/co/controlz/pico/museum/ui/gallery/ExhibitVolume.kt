package uk.co.controlz.pico.museum.ui.gallery

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.ToggleIconButton
import com.pico.spatial.ui.design.windows.Toolbar
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.platform.containers.WindowContainerScope
import kotlinx.coroutines.CancellationException
import uk.co.controlz.pico.museum.R
import uk.co.controlz.pico.museum.data.repository.ExhibitRepository
import uk.co.controlz.pico.museum.ecs.RotationComponent
import uk.co.controlz.pico.museum.ecs.orientAndFit
import uk.co.controlz.pico.museum.ecs.removeAndDestroy

/** Largest side of the model inside the volume, in metres. */
private const val MODEL_SIZE_METERS = 0.5f
private const val TOOLBAR_CORNER_SIZE = 55
private const val ICON_SIZE = 24

/**
 * The volume that shows one exhibit's 3D model, opened by "Inspect Model" in the gallery.
 * The exhibit id is passed in the window's `bundle` under [CROSS_CONTAINER_BUNDLE_EXHIBIT_ID].
 * A toolbar button switches slow automatic rotation on and off.
 */
@Composable
fun WindowContainerScope.ExhibitVolume(modifier: Modifier = Modifier) {
    val exhibitId = remember { bundle?.getString(CROSS_CONTAINER_BUNDLE_EXHIBIT_ID) }
    val exhibit = remember(exhibitId) { ExhibitRepository.findById(exhibitId) } ?: return

    var hasLoadFailed by remember { mutableStateOf(false) }
    var turntable by remember { mutableStateOf<Entity?>(null) }
    var isRotateEnabled by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { turntable?.removeAndDestroy() }
    }

    Box(modifier = modifier) {
        SpatialView(
            initial = { content, _ ->
                try {
                    // The model sits on an empty "turntable" entity. Rotating the turntable
                    // spins the model around its centre.
                    val model = Entity.loadSuspend(exhibit.modelAssetUri)
                    val pivot = Entity()
                    pivot.addChild(model)
                    content.addEntity(pivot)
                    model.orientAndFit(exhibit.modelOrientation, MODEL_SIZE_METERS)
                    pivot.components.set(RotationComponent(isEnabled = isRotateEnabled))
                    turntable = pivot
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (failure: Exception) {
                    hasLoadFailed = true
                }
            }
        )
        if (hasLoadFailed) {
            Text(
                text = stringResource(R.string.exhibit_model_unavailable),
                modifier = Modifier.align(Alignment.Center),
                style = PicoTheme.typography.titleMedium,
                color = PicoTheme.colorScheme.labelSecondary
            )
        } else {
            Toolbar(cornerSize = TOOLBAR_CORNER_SIZE.dp) {
                ToggleIconButton(
                    checked = isRotateEnabled,
                    onCheckedChange = { isChecked ->
                        isRotateEnabled = isChecked
                        val rotation = turntable?.components?.get(RotationComponent::class.java)
                        rotation?.isEnabled = isChecked
                    },
                ) {
                    Icon(
                        modifier = Modifier.size(ICON_SIZE.dp),
                        painter = painterResource(id = R.drawable.icon_rotate),
                        contentDescription = stringResource(R.string.exhibit_volume_rotate),
                    )
                }
            }
        }
    }
}
