package uk.co.controlz.pico.museum.ui.timetravel

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * How the exhibit picker window and the time travel stage talk to each other. They are
 * separate containers with separate compositions, so they share this object instead of
 * passing state directly.
 *
 * - Picker to stage: [pick] an exhibit, or [ask] to cancel or leave.
 * - Stage to picker: which exhibits are [placed], whether one [isCarrying], and whether
 *   the floor has been found yet ([isScanned]).
 */
internal object TimeTravelSelection {

    enum class Request { CANCEL, LEAVE }

    private val _picked = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val picked: SharedFlow<String> = _picked.asSharedFlow()

    private val _requests = MutableSharedFlow<Request>(extraBufferCapacity = 2)
    val requests: SharedFlow<Request> = _requests.asSharedFlow()

    private val _placed = MutableStateFlow(emptySet<String>())
    val placed: StateFlow<Set<String>> = _placed.asStateFlow()

    private val _isCarrying = MutableStateFlow(false)
    val isCarrying: StateFlow<Boolean> = _isCarrying.asStateFlow()

    private val _isScanned = MutableStateFlow(false)
    val isScanned: StateFlow<Boolean> = _isScanned.asStateFlow()

    fun pick(exhibitId: String) {
        _picked.tryEmit(exhibitId)
    }

    fun ask(request: Request) {
        _requests.tryEmit(request)
    }

    fun onPlacedChanged(exhibitIds: Set<String>) {
        _placed.value = exhibitIds
    }

    fun onCarryingChanged(isCarrying: Boolean) {
        _isCarrying.value = isCarrying
    }

    fun onScannedChanged(isScanned: Boolean) {
        _isScanned.value = isScanned
    }

    fun reset() {
        _placed.value = emptySet()
        _isCarrying.value = false
        _isScanned.value = false
    }
}
