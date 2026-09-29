package uk.co.controlz.pico.museum.content

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.pico.spatial.ui.design.PicoTheme

@Preview(widthDp = 1280, heightDp = 704)
@Composable
private fun HomePagePreview() {
    PicoTheme {
        HomePage(
            onNavToGallery = {},
            onNavToExhibition = {},
            onNavToTimeTravel = {},
            onExit = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
