package uk.co.controlz.pico.museum.ecs.placement

import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.OpacityControllerComponent
import com.pico.spatial.core.ecs.RigidBodyComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.simulation.CollisionDetectionMode
import com.pico.spatial.core.ecs.simulation.RigidBodyMode
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import uk.co.controlz.pico.museum.domain.model.Exhibit
import uk.co.controlz.pico.museum.ecs.ExhibitComponent
import uk.co.controlz.pico.museum.ecs.forEachDescendant
import uk.co.controlz.pico.museum.ecs.physics.impulse

// "Natures Garden Plinths" by Miner_Threat, licensed CC-BY-4.0
// https://sketchfab.com/3d-models/natures-garden-plinths-a95f460dcb264efdb3335187ef35f839
private const val PLINTH_MODEL_URI = "asset://models/plinth_marble.glb"

private const val EXHIBIT_DAMPING = 0.05f
private const val EXHIBIT_SIZE_METERS = 0.34f
private const val GHOST_OPACITY = 0.45f
private const val HITBOX_WIDTH_METERS = 0.5f
private const val PLINTH_HEIGHT_METERS = 0.95f
private const val PROBE_THICKNESS_METERS = 0.05f
private const val SMALLEST_FOOTPRINT_METERS = 0.1f

/**
 * One exhibit placed (or being placed) in the visitor's real room.
 *
 * It is two entities side by side:
 * - [plinth]: a marble plinth, used only when the exhibit stands on the floor;
 * - [rig]: the exhibit model itself.
 *
 * While carried it is shown as a see-through "ghost" that follows the pointer. Once placed
 * it [settle]s and gets a collider so other exhibits can't be placed inside it. Later the
 * astronaut may knock it off with [shoveAlong], and from then on it is [isLoose] and moved
 * by physics.
 */
internal class Placement(
    val exhibitId: String,
    val plinth: Entity,
    val rig: Entity,
    private val physicsMaterial: PhysicsMaterialResource
) {
    private val colliders = mutableListOf<ShapeResource>()
    private var probe: ShapeResource? = null
    private var probeWidth = 0f
    private val originalMaterials = mutableMapOf<Entity, List<Material>>()
    private var isShowingBlocked = false

    /** The floor or table point the placement stands on. */
    var standsOn: Vector3 = Vector3.ZERO
        private set

    var yaw: Float = 0f
        private set

    /** True on the floor (with a plinth); false on a table (no plinth). */
    var isOnPlinth: Boolean = true
        private set

    /** True once physics has taken over the exhibit. */
    var isLoose: Boolean = false
        private set

    /** Where the exhibit actually is now (it may have been knocked away). */
    val restingPlace: Vector3
        get() = rig.components[TransformComponent::class.java]?.position ?: standsOn

    /** How much free space is needed above [standsOn] for this placement. */
    val clearance: Float
        get() = standingHeight() + EXHIBIT_SIZE_METERS

    /**
     * A flat box the size of this placement's footprint, used to check that nothing is in
     * the way above the spot being pointed at. Rebuilt only when the footprint changes.
     */
    fun probeShape(): ShapeResource {
        val width = footprintWidth()
        val current = probe
        if (current != null && current.valid && probeWidth == width) return current

        if (current != null && current.valid) current.close()
        probeWidth = width
        val created = ShapeResource.createBox(Vector3(width, PROBE_THICKNESS_METERS, width))
        probe = created
        return created
    }

    private fun footprintWidth(): Float {
        if (isOnPlinth) return HITBOX_WIDTH_METERS
        if (!rig.valid) return HITBOX_WIDTH_METERS
        val bounds = rig.getVisualBounds(relativeTo = rig)
        val widest = maxOf(bounds.size.x, bounds.size.z)
        return widest.coerceAtLeast(SMALLEST_FOOTPRINT_METERS)
    }

    fun show(isShown: Boolean) {
        if (plinth.valid) plinth.enabled = isShown && isOnPlinth
        if (rig.valid) rig.enabled = isShown
    }

    /** Moves the placement to stand on [point], turned to [yawDegrees]. */
    fun standOn(point: Vector3, yawDegrees: Float) {
        if (!plinth.valid || isLoose) return
        standsOn = point
        yaw = yawDegrees
        val turn = EulerAngles(0f, yawDegrees, 0f)

        val plinthTransform = plinth.components[TransformComponent::class.java]
        plinthTransform?.setPosition(point)
        plinthTransform?.setEulerAngles(turn)

        val exhibitPosition = Vector3(point.x, point.y + standingHeight(), point.z)
        val rigTransform = rig.components[TransformComponent::class.java]
        rigTransform?.setPosition(exhibitPosition)
        rigTransform?.setEulerAngles(turn)
    }

    private fun standingHeight(): Float = if (isOnPlinth) PLINTH_HEIGHT_METERS else 0f

    /** Adds or removes the plinth (floor versus table). */
    fun putOnPlinth(onPlinth: Boolean) {
        if (onPlinth == isOnPlinth || isLoose) return
        isOnPlinth = onPlinth
        if (plinth.valid) plinth.enabled = onPlinth
        standOn(standsOn, yaw)
    }

    /** Tints the whole placement with [blockedMaterial] while it can't be placed here. */
    fun showBlocked(isBlocked: Boolean, blockedMaterial: Material) {
        if (isBlocked == isShowingBlocked) return
        isShowingBlocked = isBlocked
        for (branch in listOf(plinth, rig)) {
            if (!branch.valid) continue
            branch.forEachDescendant { part ->
                val model = part.components[ModelComponent::class.java]
                if (model != null) swapMaterials(part, model, isBlocked, blockedMaterial)
            }
        }
    }

    private fun swapMaterials(
        part: Entity,
        model: ModelComponent,
        isBlocked: Boolean,
        blockedMaterial: Material
    ) {
        // Remember the real materials the first time, so they can be put back.
        val originals = originalMaterials.getOrPut(part) {
            List(model.materials.size) { index ->
                val material = model.materials[index]
                material.toGlobal()
                material
            }
        }
        for (index in 0 until model.materials.size) {
            model.materials[index] = if (isBlocked) blockedMaterial else originals[index]
        }
    }

    /** See-through while [isCarried], solid otherwise. */
    fun showGhost(isCarried: Boolean) {
        val opacity = if (isCarried) GHOST_OPACITY else 1f
        plinth.setOpacity(opacity)
        rig.setOpacity(opacity)
    }

    /** Fixes the placement where it is and gives it a collider. */
    fun settle() {
        if (!plinth.valid) return
        showGhost(isCarried = false)
        val collider = createStandingBox(clearance)
        colliders += collider
        plinth.components.set(
            CollisionComponent(collisionShape = listOf(collider), physicsMaterial = physicsMaterial)
        )
    }

    /** Hands the exhibit over to physics, so it can be knocked around. */
    fun letLoose() {
        if (!rig.valid || isLoose) return
        isLoose = true

        val bounds = rig.getVisualBounds(relativeTo = rig)
        val shape = ShapeResource.createBox(bounds.size)
            .use { box -> box.offsetByTranslation(bounds.center) }
        colliders += shape
        rig.components.set(
            CollisionComponent(collisionShape = listOf(shape), physicsMaterial = physicsMaterial)
        )

        val body = RigidBodyComponent()
        rig.components.set(body)
        body.rigidBodyMode = RigidBodyMode.KINEMATIC
        body.isAffectedByGravity = false
        body.linearDamping = EXHIBIT_DAMPING
        body.angularDamping = EXHIBIT_DAMPING
        body.collisionDetectionMode = CollisionDetectionMode.CONTINUOUS_DYNAMIC
    }

    /** Knocks the exhibit off in [direction]. */
    fun shoveAlong(direction: Vector3, speed: Float, spin: Float) {
        if (!rig.valid) return
        letLoose()
        val length = direction.length()
        if (length <= 0f) return
        rig.impulse(direction / length, speed, spin)
    }

    /** Destroys the entities and frees the collision shapes. */
    fun discard() {
        if (plinth.valid) plinth.destroy()
        if (rig.valid) rig.destroy()
        colliders.forEach { shape -> if (shape.valid) shape.close() }
        colliders.clear()
        probe?.let { shape -> if (shape.valid) shape.close() }
        probe = null
    }

    /** A box [height] tall standing on the placement's origin. */
    private fun createStandingBox(height: Float): ShapeResource {
        val size = Vector3(HITBOX_WIDTH_METERS, height, HITBOX_WIDTH_METERS)
        val halfwayUp = Vector3(0f, height / 2f, 0f)
        return ShapeResource.createBox(size).use { box -> box.offsetByTranslation(halfwayUp) }
    }

    private fun Entity.setOpacity(opacity: Float) {
        if (!valid) return
        components[OpacityControllerComponent::class.java]?.opacity = opacity
    }
}

internal suspend fun loadPlinthTemplate(): Entity = Entity.loadSuspend(PLINTH_MODEL_URI)

/**
 * Creates a new [Placement] for [exhibit] under this entity. Both parts start hidden and
 * see-through; the caller shows them once the visitor is pointing at a surface.
 */
internal suspend fun Entity.addPlacement(
    exhibit: Exhibit,
    physicsMaterial: PhysicsMaterialResource,
    plinthTemplate: Entity
): Placement {
    val plinth = addPlinth(exhibit.id, plinthTemplate)
    val rig = addExhibitRig(exhibit)
    return Placement(exhibit.id, plinth, rig, physicsMaterial)
}

/** Adds a hidden plinth under this entity, cloned from [plinthTemplate]. */
private fun Entity.addPlinth(exhibitId: String, plinthTemplate: Entity): Entity {
    val cloneOptions = Entity.CloneOptions(recursive = true, shouldShareMaterialInstance = true)
    val marble = checkNotNull(plinthTemplate.clone(cloneOptions)) {
        "Plinth template could not be cloned"
    }
    val plinth = Entity()
    plinth.setName("plinth_$exhibitId")
    addChild(plinth)
    plinth.enabled = false
    plinth.components.set(OpacityControllerComponent(GHOST_OPACITY))
    plinth.addChild(marble)
    marble.standAtHeight(PLINTH_HEIGHT_METERS, relativeTo = plinth)
    return plinth
}

/** Adds a hidden entity under this one holding the exhibit's model, standing on its origin. */
private suspend fun Entity.addExhibitRig(exhibit: Exhibit): Entity {
    val rig = Entity()
    rig.setName("rig_${exhibit.id}")
    addChild(rig)
    rig.enabled = false
    rig.components.set(OpacityControllerComponent(GHOST_OPACITY))
    rig.components.set(ExhibitComponent(exhibit.id))

    val model = Entity.loadSuspend(exhibit.modelAssetUri)
    rig.addChild(model)
    model.orientAndStand(exhibit.modelOrientation, EXHIBIT_SIZE_METERS, relativeTo = rig)
    return rig
}
