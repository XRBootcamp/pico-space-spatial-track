package uk.co.controlz.pico.museum.ui.timetravel

import androidx.compose.ui.graphics.Color
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.AssetBundle
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.ecs.simulation.CollisionCastResult
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.sense.base.AnchorUpdate
import com.pico.spatial.sense.base.SemanticLabelType
import com.pico.spatial.sense.plane.PlaneAnchor
import com.pico.spatial.sense.plane.PlaneOrientation
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uk.co.controlz.pico.museum.ecs.loadEditorBundle
import uk.co.controlz.pico.museum.ui.timetravel.components.SURFACE_ACCENT
import uk.co.controlz.pico.museum.ui.timetravel.components.WAY_OUT_ACCENT

private val BLOCKED_COLOR = Color4(0.9f, 0.15f, 0.15f, 1f)
private val BORDER_COLOR = Color4(0.16f, 0.47f, 1f, 1f)
private val SURFACE_FILL_COLOR = SURFACE_ACCENT.toColor4(alpha = 0.3f)
private val WAY_OUT_FILL_COLOR = WAY_OUT_ACCENT.toColor4(alpha = 0.34f)

private const val BORDER_PREFIX = "border_"
private const val LABEL_OUT_METERS = 0.14f
private const val LABEL_UP_METERS = 0.12f
private const val OCCLUDER_MATERIAL = "TimeTravel/Root/Occluder"
private const val OCCLUDER_PREFIX = "occluder_"
private const val PANE_THICKNESS_METERS = 0.06f
private const val SMALLEST_PLANE_AREA = 0.05f
private const val SURFACE_PREFIX = "surface_"

/** The three resources built from one plane: what you see, its outline, and what you hit. */
internal class SurfaceMeshes(
    val faceMesh: MeshResource,
    val borderMesh: MeshResource,
    val collisionShape: ShapeResource
) {
    fun close() {
        if (faceMesh.valid) faceMesh.close()
        if (borderMesh.valid) borderMesh.close()
        if (collisionShape.valid) collisionShape.close()
    }
}

/**
 * One real-world surface (floor, wall, table, door...) found by the headset, recreated as
 * invisible entities so the app can point at it, place things on it and hide virtual
 * objects behind it. Only the door is drawn, so the visitor can find the way out.
 *
 * Each surface has:
 * - [entity]: the plane itself, with a collider for pointing and placing;
 * - an occluder child: invisible, but hides virtual objects behind real walls and furniture;
 * - (door only) a border child outlining it.
 */
internal class Surface(
    val entity: ModelEntity,
    private val semantics: SemanticLabelType,
    private val orientation: PlaneOrientation,
    private val borderEntity: ModelEntity?,
    private val occluderEntity: ModelEntity,
    private var meshes: SurfaceMeshes,
    var area: Float
) {
    /** The room's door is the way out of the stage. */
    val isWayOut: Boolean = semantics == SemanticLabelType.DOOR

    val isFloor: Boolean = semantics == SemanticLabelType.FLOOR

    val center: Vector3
        get() = entity.components[TransformComponent::class.java]?.position ?: Vector3.ZERO

    /** Horizontal surfaces (floor, tables) can have exhibits stood on them; the ceiling can't. */
    val isLevel: Boolean
        get() {
            val isHorizontal = orientation == PlaneOrientation.HORIZONTAL_UPWARD ||
                orientation == PlaneOrientation.HORIZONTAL_DOWNWARD
            val isCeiling = semantics == SemanticLabelType.CEILING
            return isHorizontal && !isCeiling
        }

    /** Swaps in new meshes when the headset refines the plane's shape. */
    fun reshape(replacement: SurfaceMeshes, newArea: Float) {
        val previous = meshes
        entity.components[ModelComponent::class.java]?.mesh = replacement.faceMesh
        borderEntity?.components?.get(ModelComponent::class.java)?.mesh = replacement.borderMesh
        occluderEntity.components[ModelComponent::class.java]?.mesh = replacement.faceMesh
        entity.components[CollisionComponent::class.java]?.collisionShape =
            listOf(replacement.collisionShape)
        meshes = replacement
        area = newArea
        previous.close()
    }

    fun isSmallerThan(other: Surface): Boolean = area < other.area

    /**
     * Where to float the "Exit" label: in front of the middle of the surface (on the side
     * the visitor is pointing from) and a little higher.
     */
    fun labelPosition(hit: CollisionCastResult, pointerDirection: Vector3): Vector3 {
        val isHitFromBehind = Vector3.dot(hit.normal, pointerDirection) > 0f
        val towardVisitor = if (isHitFromBehind) -hit.normal else hit.normal
        val middle = entity.components[TransformComponent::class.java]?.position ?: hit.position
        return middle + towardVisitor * LABEL_OUT_METERS + Vector3.UP * LABEL_UP_METERS
    }

    fun discard() {
        if (entity.valid) entity.destroy()
        meshes.close()
    }
}

/**
 * The materials used for surfaces and placements, created once when the stage opens.
 * The occluder comes from `TimeTravel.usda` in the Spatial Editor project; if that fails,
 * a transparent material that still writes depth is used instead.
 */
internal class SurfaceMaterials(
    val occluder: Material,
    private val bundle: AssetBundle?,
    val surfaceFill: UnlitMaterial = transparentColor(SURFACE_FILL_COLOR),
    val doorFill: UnlitMaterial = transparentColor(WAY_OUT_FILL_COLOR),
    val border: UnlitMaterial = solidColor(BORDER_COLOR),
    val blocked: UnlitMaterial = solidColor(BLOCKED_COLOR),
    val physics: PhysicsMaterialResource = PhysicsMaterialResource()
) {
    fun fillFor(isWayOut: Boolean): UnlitMaterial = if (isWayOut) doorFill else surfaceFill

    fun close() {
        for (material in listOf(surfaceFill, doorFill, border, blocked, occluder)) {
            if (material.valid) material.close()
        }
        if (physics.valid) physics.close()
        if (bundle != null && bundle.valid) bundle.close()
    }

    companion object {
        fun solidColor(color: Color4): UnlitMaterial {
            val material = UnlitMaterial.create()
            material.setBaseColor(color)
            material.setCullingMode(MaterialCullingMode.NONE)
            material.toGlobal()
            return material
        }

        fun transparentColor(color: Color4): UnlitMaterial {
            val material = UnlitMaterial.create(BlendingMode.TRANSPARENT)
            material.setBaseColor(color)
            material.setCullingMode(MaterialCullingMode.NONE)
            material.setDepthWrite(false)
            material.toGlobal()
            return material
        }

        /** Invisible, but writes depth, so it hides whatever is behind it. */
        fun fallbackOccluder(): UnlitMaterial {
            val material = UnlitMaterial.create(BlendingMode.TRANSPARENT)
            material.setBaseColor(Color4(0f, 0f, 0f, 0f))
            material.setCullingMode(MaterialCullingMode.NONE)
            material.setDepthWrite(true)
            material.setDepthTest(true)
            material.toGlobal()
            return material
        }
    }
}

internal suspend fun loadSurfaceMaterials(): SurfaceMaterials {
    val bundle = loadEditorBundle()
    val occluder = withContext(Dispatchers.IO) {
        if (bundle.valid) bundle.loadMaterial(OCCLUDER_MATERIAL) else null
    }
    if (occluder == null || !occluder.valid) {
        if (bundle.valid) bundle.close()
        return SurfaceMaterials(occluder = SurfaceMaterials.fallbackOccluder(), bundle = null)
    }
    return SurfaceMaterials(occluder = occluder, bundle = bundle)
}

/**
 * Handles one update from plane tracking: creates, reshapes or removes the matching
 * [Surface] under this entity.
 */
internal suspend fun Entity.onSurfaceUpdate(
    update: AnchorUpdate<PlaneAnchor>,
    surfaces: MutableMap<UUID, Surface>,
    materials: SurfaceMaterials
) {
    val anchor = update.anchor
    val id = anchor.anchorUUID
    when (update.event) {
        AnchorUpdate.Event.ADDED,
        AnchorUpdate.Event.LOADED,
        AnchorUpdate.Event.UPDATED -> addOrUpdateSurface(anchor, surfaces, materials)
        AnchorUpdate.Event.REMOVED -> surfaces.remove(id)?.discard()
        AnchorUpdate.Event.UNKNOWN -> Unit
    }
}

private suspend fun Entity.addOrUpdateSurface(
    anchor: PlaneAnchor,
    surfaces: MutableMap<UUID, Surface>,
    materials: SurfaceMaterials
) {
    val id = anchor.anchorUUID
    val isTooSmall = anchor.area() < SMALLEST_PLANE_AREA
    if (isTooSmall) {
        surfaces.remove(id)?.discard()
        return
    }

    val known = surfaces[id]
    if (known == null) {
        val meshes = anchor.buildSurfaceMeshes() ?: return
        surfaces[id] = addSurface(anchor, meshes, materials)
    } else {
        placeOnAnchor(known.entity, anchor)
        val meshes = anchor.buildSurfaceMeshes() ?: return
        known.reshape(meshes, anchor.area())
    }
}

private fun Entity.addSurface(
    anchor: PlaneAnchor,
    meshes: SurfaceMeshes,
    materials: SurfaceMaterials
): Surface {
    val isWayOut = anchor.semantics == SemanticLabelType.DOOR
    val name = anchor.anchorUUID.toEntityName()

    val surface = ModelEntity(meshes.faceMesh, materials.fillFor(isWayOut))
    surface.setName("$SURFACE_PREFIX$name")
    addChild(surface)
    surface.components[ModelComponent::class.java]?.isVisible = isWayOut // only the door is drawn
    placeOnAnchor(surface, anchor)
    surface.components.set(
        CollisionComponent(
            collisionShape = listOf(meshes.collisionShape),
            physicsMaterial = materials.physics
        )
    )

    var borderEntity: ModelEntity? = null
    if (isWayOut) {
        val border = ModelEntity(meshes.borderMesh, materials.border)
        border.setName("$BORDER_PREFIX$name")
        surface.addChild(border)
        borderEntity = border
    }

    val occluderEntity = ModelEntity(meshes.faceMesh, materials.occluder)
    occluderEntity.setName("$OCCLUDER_PREFIX$name")
    surface.addChild(occluderEntity)

    if (isWayOut) {
        // The door can be clicked (to leave) and highlights when pointed at.
        surface.components.set(InteractableComponent())
        surface.components.set(HoverEffectComponent())
    }
    return Surface(
        entity = surface,
        semantics = anchor.semantics,
        orientation = anchor.planeOrientation,
        borderEntity = borderEntity,
        occluderEntity = occluderEntity,
        meshes = meshes,
        area = anchor.area()
    )
}

/** Moves [surface] to where the plane is, converting from world space into this entity's space. */
private fun Entity.placeOnAnchor(surface: Entity, anchor: PlaneAnchor) {
    val transform = surface.components[TransformComponent::class.java] ?: return
    transform.setPosition(convertPositionFrom(anchor.transform.position, null))
    transform.setQuaternion(convertRotationFrom(anchor.transform.quaternion, null))
}

/** Builds the face, border and collision shape for this plane, or null if it can't. */
private suspend fun PlaneAnchor.buildSurfaceMeshes(): SurfaceMeshes? {
    val borderModel = borderModel() ?: return null
    val name = anchorUUID.toEntityName()
    val footprint = footprint()
    return withContext(Dispatchers.IO) {
        val faceMesh = loadFaceMesh() ?: return@withContext null
        val borderMesh = MeshResource.createWithMeshModel(borderModel, null, "$BORDER_PREFIX$name")
        // A simple thin box is cheaper to collide with than the exact outline.
        val collisionShape = if (footprint != null) {
            footprint.toCollisionBox(PANE_THICKNESS_METERS)
        } else {
            ShapeResource.createStaticMesh(faceMesh)
        }
        SurfaceMeshes(faceMesh, borderMesh, collisionShape)
    }
}

/** The system can build a mesh of the plane's exact outline. */
private fun PlaneAnchor.loadFaceMesh(): MeshResource? {
    val mesh = try {
        MeshResource.loadFromPlaneAnchor(anchorUUID)
    } catch (failure: Exception) {
        null
    }
    return if (mesh != null && mesh.valid) mesh else null
}

private fun UUID.toEntityName(): String = toString().replace("-", "")

private fun Color.toColor4(alpha: Float): Color4 = Color4(red, green, blue, alpha)
