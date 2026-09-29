package uk.co.controlz.pico.museum.ui.timetravel

import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.sense.plane.PlaneAnchor

/**
 * Geometry helpers for the planes (floor, walls, tables, door) that the headset finds in
 * the real room. Each [PlaneAnchor] gives a polygon as vertices plus triangle indices.
 */

private const val BORDER_LIFT_METERS = 0.002f
private const val BORDER_WIDTH_METERS = 0.016f

/** An axis-aligned box around a plane: its centre, size and which axis it faces along. */
internal class Footprint(
    val center: Vector3,
    private val size: Vector3,
    private val normal: Vector3
) {
    /** The same box, but [thickness] deep in the direction the plane faces. */
    fun slab(thickness: Float): Vector3 = Vector3(
        if (normal.x != 0f) thickness else size.x,
        if (normal.y != 0f) thickness else size.y,
        if (normal.z != 0f) thickness else size.z
    )

    /** A thin box collision shape covering the plane. */
    fun toCollisionBox(thickness: Float): ShapeResource =
        ShapeResource.createBox(slab(thickness)).use { box -> box.offsetByTranslation(center) }
}

internal fun PlaneAnchor.area(): Float = boundingBoxSize.x * boundingBoxSize.y

internal fun PlaneAnchor.footprint(): Footprint? {
    if (vertices.size < 3) return null
    val low = Vector3(vertices.minOf { it.x }, vertices.minOf { it.y }, vertices.minOf { it.z })
    val high = Vector3(vertices.maxOf { it.x }, vertices.maxOf { it.y }, vertices.maxOf { it.z })
    val size = high - low

    // A flat plane is thinnest along the axis it faces.
    val thinnestSide = minOf(size.x, size.y, size.z)
    val normal = when (thinnestSide) {
        size.x -> Vector3(1f, 0f, 0f)
        size.y -> Vector3(0f, 1f, 0f)
        else -> Vector3(0f, 0f, 1f)
    }
    return Footprint(center = (low + high) / 2f, size = size, normal = normal)
}

/**
 * A mesh outlining the plane's edge with a thin strip, used to highlight the door.
 * Returns null if the plane has no usable triangles.
 */
internal fun PlaneAnchor.borderModel(): MeshModel? {
    val normal = faceNormal() ?: return null
    val halfWidth = BORDER_WIDTH_METERS / 2f
    val lift = normal * BORDER_LIFT_METERS
    val positions = mutableListOf<Vector3>()
    val triangles = mutableListOf<Int>()

    for ((from, to) in outlineEdges()) {
        val along = to - from
        val length = along.length()
        if (length <= 0f) continue
        val direction = along / length

        val across = Vector3.cross(normal, direction)
        val acrossLength = across.length()
        if (acrossLength <= 0f) continue
        val side = across / acrossLength * halfWidth

        // A thin rectangle (two triangles) along the edge, slightly lifted off the plane.
        val start = from - direction * halfWidth + lift
        val end = to + direction * halfWidth + lift
        val first = positions.size
        positions += listOf(start + side, start - side, end - side, end + side)
        triangles += listOf(first, first + 1, first + 2, first, first + 2, first + 3)
    }
    return if (triangles.isEmpty()) null else MeshModel(positions, triangles)
}

/**
 * The edges on the outside of the plane's polygon. An edge shared by two triangles is
 * inside the shape; an edge used by only one triangle is on the outline.
 */
private fun PlaneAnchor.outlineEdges(): List<Pair<Vector3, Vector3>> {
    val useCount = mutableMapOf<Pair<Int, Int>, Int>()
    val firstSeen = mutableMapOf<Pair<Int, Int>, Pair<Vector3, Vector3>>()

    forEachTriangle { a, b, c ->
        for ((from, to) in listOf(a to b, b to c, c to a)) {
            val key = minOf(from, to) to maxOf(from, to) // same key whichever way round
            useCount[key] = (useCount[key] ?: 0) + 1
            firstSeen.getOrPut(key) { vertices[from] to vertices[to] }
        }
    }
    val outlineKeys = useCount.filter { (_, count) -> count % 2 == 1 }.keys
    return outlineKeys.map { key -> firstSeen.getValue(key) }
}

/** The direction the plane faces, from the first triangle that isn't degenerate. */
private fun PlaneAnchor.faceNormal(): Vector3? {
    forEachTriangle { a, b, c ->
        val normal = Vector3.cross(vertices[b] - vertices[a], vertices[c] - vertices[a])
        if (normal.length() > 0f) return normal.normalize()
    }
    return null
}

/** Calls [action] with the three vertex indices of each valid triangle. */
private inline fun PlaneAnchor.forEachTriangle(action: (a: Int, b: Int, c: Int) -> Unit) {
    for (corner in indices.indices step 3) {
        if (corner + 2 >= indices.size) break
        val a = indices[corner]
        val b = indices[corner + 1]
        val c = indices[corner + 2]
        val isValid = a in vertices.indices && b in vertices.indices && c in vertices.indices
        if (isValid) action(a, b, c)
    }
}
