package uk.co.controlz.pico.museum.ui.timetravel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.pico.spatial.sense.base.AnchorUpdate
import com.pico.spatial.sense.plane.PlaneAnchor
import com.pico.spatial.sense.plane.PlaneTrackingManager
import kotlinx.coroutines.channels.Channel

/**
 * Runs plane tracking while the stage is open. The headset reports each real surface it
 * finds (and later refinements), and each report updates [TimeTravelRoom.surfaces].
 * Once a floor is known, the picker lets the visitor choose exhibits.
 */
@Composable
internal fun ScanRoomPlanes(room: TimeTravelRoom) {
    LaunchedEffect(room.root, room.materials) {
        val parent = room.root ?: return@LaunchedEffect
        val materials = room.materials ?: return@LaunchedEffect

        // Updates arrive on a tracking thread; a channel hands them to this coroutine.
        val updates = Channel<AnchorUpdate<PlaneAnchor>>(Channel.UNLIMITED)
        val subscription = PlaneTrackingManager.subscribeAnchorUpdate { update ->
            updates.trySend(update)
        }
        PlaneTrackingManager.start()
        try {
            for (update in updates) {
                parent.onSurfaceUpdate(update, room.surfaces, materials)
                val hasFoundFloor = room.surfaces.ground() != null
                TimeTravelSelection.onScannedChanged(hasFoundFloor)
            }
        } finally {
            subscription.cancel()
            updates.close()
            PlaneTrackingManager.stop()
        }
    }
}
