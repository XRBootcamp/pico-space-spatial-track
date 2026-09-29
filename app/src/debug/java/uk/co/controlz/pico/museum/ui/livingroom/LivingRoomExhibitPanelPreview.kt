package uk.co.controlz.pico.museum.ui.livingroom

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.pico.spatial.ui.design.PicoTheme
import uk.co.controlz.pico.museum.data.repository.ExhibitRepository
import uk.co.controlz.pico.museum.ui.livingroom.components.LivingRoomExhibitPanel

@Preview(widthDp = 1280, heightDp = 704)
@Composable
private fun LivingRoomExhibitPanelPreview() {
    PicoTheme {
        LivingRoomExhibitPanel(
            exhibit = ExhibitRepository.exhibits.first(),
            entity = null,
            onClose = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
