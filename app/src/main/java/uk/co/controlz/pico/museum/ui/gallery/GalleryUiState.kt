package uk.co.controlz.pico.museum.ui.gallery

import uk.co.controlz.pico.museum.domain.model.Exhibit

/** Everything the gallery page needs to draw itself. */
data class GalleryUiState(
    val exhibits: List<Exhibit> = emptyList(),
    val selectedExhibit: Exhibit? = null,
)

/** Things the visitor can do on the gallery page. */
sealed interface GalleryEvent {
    data class Select(val exhibitId: String) : GalleryEvent
}
