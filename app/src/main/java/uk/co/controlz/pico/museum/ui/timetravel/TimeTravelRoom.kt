package uk.co.controlz.pico.museum.ui.timetravel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pico.spatial.core.ecs.Entity
import java.util.UUID
import kotlinx.coroutines.CancellationException
import uk.co.controlz.pico.museum.data.repository.ExhibitRepository
import uk.co.controlz.pico.museum.ecs.patrol.Astronaut
import uk.co.controlz.pico.museum.ecs.placement.Placement
import uk.co.controlz.pico.museum.ecs.placement.addPlacement
import uk.co.controlz.pico.museum.ecs.pointer.Pinch
import uk.co.controlz.pico.museum.ecs.pointer.Trigger
import uk.co.controlz.pico.museum.ecs.removeAndDestroy

/**
 * Everything the time travel stage knows about the visitor's room, in one place.
 * The stage's effects (plane scanning, carrying, the astronaut visit) all share it.
 *
 * Fields that the UI reacts to are Compose state (`by mutableStateOf`); the rest are
 * plain fields that are only read from code.
 */
internal class TimeTravelRoom {
    /** Real surfaces found by plane tracking, by plane id. */
    val surfaces = mutableMapOf<UUID, Surface>()

    /** Exhibits already placed in the room, by exhibit id. */
    val placements = mutableMapOf<String, Placement>()

    val trigger = Trigger()
    val pinch = Pinch()

    /** Parent entity for everything the stage creates. */
    var root by mutableStateOf<Entity?>(null)
    var materials by mutableStateOf<SurfaceMaterials?>(null)
    var plinthTemplate by mutableStateOf<Entity?>(null)

    /** The exhibit following the pointer, waiting to be placed. */
    var carried by mutableStateOf<Placement?>(null)

    /** True while a picked exhibit's model is loading. */
    var isLoadingPick by mutableStateOf(false)

    /** The surface under the pointer; the "Exit" label shows while this is the door. */
    var pointedAt by mutableStateOf<Surface?>(null)

    /** The "Exit" label panel entity, once the SpatialView has created it. */
    var exitLabel: Entity? = null

    var placedOnPlinthCount by mutableIntStateOf(0)
    var hasLoadFailed by mutableStateOf(false)

    var astronaut: Astronaut? = null
    var hasBeenVisited = false

    /**
     * The visitor chose [exhibitId] in the picker: start carrying it. An exhibit that is
     * already placed is picked up again. Ignored while already carrying something, or if
     * the exhibit has been knocked loose by the astronaut.
     */
    suspend fun pickUp(exhibitId: String, parent: Entity, materials: SurfaceMaterials, plinth: Entity) {
        val exhibit = ExhibitRepository.findById(exhibitId) ?: return
        if (carried != null) return
        if (placements[exhibit.id]?.isLoose == true) return

        val alreadyPlaced = placements.remove(exhibit.id)
        TimeTravelSelection.onPlacedChanged(placements.keys.toSet())

        isLoadingPick = true
        val placement = try {
            alreadyPlaced ?: parent.addPlacement(exhibit, materials.physics, plinth)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            hasLoadFailed = true
            return
        } finally {
            isLoadingPick = false
        }

        placement.showGhost(isCarried = true)
        trigger.arm()
        pinch.arm()
        carried = placement
        TimeTravelSelection.onCarryingChanged(true)
    }

    /** Drops the carried exhibit without placing it. */
    fun cancelCarrying() {
        carried?.discard()
        carried = null
        TimeTravelSelection.onCarryingChanged(false)
    }

    /** Fixes the carried exhibit where it is and adds it to [placements]. */
    fun placeCarried(placement: Placement) {
        placement.settle()
        placements[placement.exhibitId] = placement
        placedOnPlinthCount = placements.values.count { it.isOnPlinth }
        TimeTravelSelection.onPlacedChanged(placements.keys.toSet())
        carried = null
        TimeTravelSelection.onCarryingChanged(false)
    }

    /** Removes everything from the room and frees all resources. Call when the stage closes. */
    fun discardAll() {
        astronaut?.discard()
        astronaut = null
        carried?.discard()
        carried = null
        placements.values.forEach { placement -> placement.discard() }
        placements.clear()
        surfaces.values.forEach { surface -> surface.discard() }
        surfaces.clear()
        pointedAt = null
        exitLabel = null
        root?.removeAndDestroy()
        root = null
        plinthTemplate?.let { template -> if (template.valid) template.destroy() }
        plinthTemplate = null
        materials?.close()
        materials = null
    }
}
