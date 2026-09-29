package uk.co.controlz.pico.museum.ui.gallery

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import uk.co.controlz.pico.museum.data.repository.ExhibitRepository

/** Holds the gallery page state. The first exhibit is selected to begin with. */
class GalleryViewModel : ViewModel() {

    private val _state = MutableStateFlow(
        GalleryUiState(
            exhibits = ExhibitRepository.exhibits,
            selectedExhibit = ExhibitRepository.exhibits.firstOrNull(),
        )
    )
    val state: StateFlow<GalleryUiState> = _state.asStateFlow()

    fun onEvent(event: GalleryEvent) {
        when (event) {
            is GalleryEvent.Select -> selectExhibit(event.exhibitId)
        }
    }

    /** Selects the exhibit with [exhibitId]. An unknown id keeps the current selection. */
    private fun selectExhibit(exhibitId: String) {
        _state.update { current ->
            val chosen = current.exhibits.firstOrNull { exhibit -> exhibit.id == exhibitId }
            current.copy(selectedExhibit = chosen ?: current.selectedExhibit)
        }
    }
}
