package uk.co.controlz.pico.museum.ui.timetravel

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.simulation.CollisionCastHitMode
import com.pico.spatial.core.ecs.simulation.CollisionCastResult
import com.pico.spatial.core.ecs.simulation.CollisionGroup
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import java.util.UUID
import uk.co.controlz.pico.museum.ecs.headingOf
import uk.co.controlz.pico.museum.ecs.placement.Placement
import uk.co.controlz.pico.museum.ecs.pointer.Pointer

/** Hits closer together than this count as the same spot (e.g. a table on the floor). */
private const val SAME_SPOT_METERS = 0.05f

/** Hits this close to the surface being stood on are the surface itself, not a blocker. */
private const val SAME_SURFACE_METERS = 0.08f

private const val CLEARANCE_SKIN_METERS = 0.02f
private const val POINTER_REACH_METERS = 50f

/** The surface the visitor is pointing at, the exact point hit, and where to put a label. */
internal class PointedSurface(val surface: Surface, val labelAt: Vector3, val hitPoint: Vector3)

/** A pointer ray converted into the room's space, plus everything it passed through. */
internal class AimRay(val direction: Vector3, val hits: List<CollisionCastResult>) {
    /** Turn a placed exhibit to face back along the ray, toward the visitor. */
    fun yawFacingVisitor(): Float = headingOf(-direction)
}

/** Casts the [pointer] ray through the room (this entity) and records every hit. */
internal fun Entity.aimRayFromPointer(pointer: Pointer): AimRay? {
    val scene = scene ?: return null
    val origin = convertPositionFrom(pointer.origin, null)
    val roomRotation = convertRotationFrom(Quat.identity(), null)
    val direction = roomRotation.rotateVector(pointer.direction)
    val hits = scene.rayCast(
        origin = origin,
        direction = direction,
        length = POINTER_REACH_METERS,
        hitMode = CollisionCastHitMode.ALL,
        group = CollisionGroup(CollisionGroup.COLLISION_GROUP_ALL),
        referenceEntity = this
    ).results
    return AimRay(direction, hits)
}

/**
 * Checks for anything in the way above [spot]: sweeps [shape] straight up by [height] and
 * looks for other surfaces (a shelf above a table) or other placements.
 */
internal fun Entity.isBlockedAbove(
    spot: Vector3,
    shape: ShapeResource,
    height: Float,
    standingOn: Surface,
    surfaces: Map<UUID, Surface>,
    placements: Collection<Placement>
): Boolean {
    val scene = scene ?: return false
    val hits = scene.convexCast(
        shape = shape,
        origin = spot + Vector3.UP * CLEARANCE_SKIN_METERS,
        orientation = Quat.identity(),
        direction = Vector3.UP,
        length = height,
        hitMode = CollisionCastHitMode.ALL,
        group = CollisionGroup(CollisionGroup.COLLISION_GROUP_ALL),
        referenceEntity = this
    ).results

    for (hit in hits) {
        if (hit.distance <= SAME_SURFACE_METERS) continue
        val isOtherSurface = surfaces.values.any { surface ->
            surface.entity == hit.entity && surface !== standingOn
        }
        val isPlacement = placements.any { placement ->
            placement.plinth == hit.entity || placement.rig == hit.entity
        }
        if (isOtherSurface || isPlacement) return true
    }
    return false
}

/** The floor: the biggest surface labelled as floor. */
internal fun Map<UUID, Surface>.ground(): Surface? =
    values.filter { surface -> surface.isFloor }.maxByOrNull { surface -> surface.area }

/**
 * Which surface the ray is pointing at. If several are hit at almost the same distance
 * (a table top lying on the floor plane, say), the smaller one wins.
 */
internal fun AimRay.surfaceUnderPointer(surfaces: Map<UUID, Surface>): PointedSurface? {
    val surfaceHits = mutableListOf<Pair<Surface, CollisionCastResult>>()
    for (hit in hits) {
        val surface = surfaces.values.firstOrNull { it.entity == hit.entity } ?: continue
        surfaceHits += surface to hit
    }
    if (surfaceHits.isEmpty()) return null

    val nearestDistance = surfaceHits.minOf { (_, hit) -> hit.distance }
    var best: Pair<Surface, CollisionCastResult>? = null
    for (candidate in surfaceHits) {
        val (surface, hit) = candidate
        val isAtNearestSpot = hit.distance <= nearestDistance + SAME_SPOT_METERS
        if (!isAtNearestSpot) continue
        val current = best
        if (current == null || surface.isSmallerThan(current.first)) {
            best = candidate
        }
    }

    val (surface, hit) = best ?: return null
    return PointedSurface(surface, surface.labelPosition(hit, direction), hit.position)
}
