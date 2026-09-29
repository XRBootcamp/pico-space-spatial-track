package uk.co.controlz.pico.museum.ui.gallery

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import uk.co.controlz.pico.museum.domain.model.Exhibit
import uk.co.controlz.pico.museum.ui.gallery.components.ExhibitCard
import uk.co.controlz.pico.museum.ui.gallery.components.ExhibitPlaque
import uk.co.controlz.pico.museum.ui.gallery.components.GalleryTitleBar
import uk.co.controlz.pico.museum.ui.livingroom.WINDOW_CONTAINER_LIVING_ROOM_ID

private const val CONTENT_MARGIN_HORIZONTAL = 32
private const val COLUMN_GAP = 30
private const val GAP_AFTER_TITLE_BAR = 8
private const val GRID_COLUMN_COUNT = 3
private const val GRID_GAP_HORIZONTAL = 16
private const val GRID_GAP_VERTICAL = 28

/**
 * The gallery page in the main window: a grid of exhibit cards on the left and the
 * selected exhibit's plaque on the right. From here the visitor can open the exhibit
 * volume or the Living Room volume. Both are closed again when leaving the gallery.
 */
@Composable
fun GalleryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GalleryViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val spatialNavigator = LocalSpatialNavigator.current

    DisposableEffect(spatialNavigator) {
        onDispose {
            spatialNavigator.closeWindowContainer(WINDOW_CONTAINER_EXHIBIT_VOLUME_ID)
            spatialNavigator.closeWindowContainer(WINDOW_CONTAINER_LIVING_ROOM_ID)
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        GalleryTitleBar(onBack = onBack, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(GAP_AFTER_TITLE_BAR.dp))
        GalleryContent(
            state = state,
            onEvent = viewModel::onEvent,
            onInspectModel = { exhibit ->
                // The exhibit id is used as the window's tag, so each exhibit gets its own volume.
                val arguments = Bundle()
                arguments.putString(CROSS_CONTAINER_BUNDLE_EXHIBIT_ID, exhibit.id)
                spatialNavigator.openWindowContainer(
                    WINDOW_CONTAINER_EXHIBIT_VOLUME_ID,
                    exhibit.id,
                    arguments
                )
            },
            onEnterRoom = {
                spatialNavigator.openWindowContainer(
                    WINDOW_CONTAINER_LIVING_ROOM_ID,
                    WINDOW_CONTAINER_LIVING_ROOM_ID
                )
            },
            modifier = Modifier.padding(horizontal = CONTENT_MARGIN_HORIZONTAL.dp),
        )
    }
}

@Composable
internal fun GalleryContent(
    state: GalleryUiState,
    onEvent: (GalleryEvent) -> Unit,
    onInspectModel: (Exhibit) -> Unit,
    onEnterRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(GRID_COLUMN_COUNT),
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(GRID_GAP_HORIZONTAL.dp),
                verticalArrangement = Arrangement.spacedBy(GRID_GAP_VERTICAL.dp)
            ) {
                items(state.exhibits, key = { exhibit -> exhibit.id }) { exhibit ->
                    ExhibitCard(
                        exhibit = exhibit,
                        isSelected = exhibit.id == state.selectedExhibit?.id,
                        onSelect = { chosen -> onEvent(GalleryEvent.Select(chosen.id)) },
                    )
                }
            }
        }

        val selected = state.selectedExhibit
        if (selected != null) {
            ExhibitPlaque(
                exhibit = selected,
                onInspectModel = { onInspectModel(selected) },
                onEnterRoom = onEnterRoom,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}
