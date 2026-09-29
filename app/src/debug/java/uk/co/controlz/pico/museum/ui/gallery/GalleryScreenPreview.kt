package uk.co.controlz.pico.museum.ui.gallery

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.pico.spatial.ui.design.PicoTheme
import uk.co.controlz.pico.museum.data.repository.ExhibitRepository

/**
 * Previews [GalleryContent] rather than [GalleryScreen]: the screen reads
 * LocalSpatialNavigator, which only exists inside a real spatial window.
 */
@Preview(widthDp = 1280, heightDp = 704)
@Composable
private fun GalleryScreenPreview() {
    val state = GalleryUiState(
        exhibits = ExhibitRepository.exhibits,
        selectedExhibit = ExhibitRepository.exhibits.first()
    )
    PicoTheme {
        GalleryContent(
            state = state,
            onEvent = {},
            onInspectModel = {},
            onEnterRoom = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
