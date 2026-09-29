package uk.co.controlz.pico.museum.ecs

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.ecs.Entity

/**
 * Small helpers for working with the entity tree.
 *
 * Scenes made in the Spatial Editor are trees of entities. A tap usually hits a small part
 * (for example one wheel of the scooter), so we often need to walk up to the entity that
 * carries our component, or walk down to reach every part of a model.
 */

/** Detaches the entity from its parent and frees it, if it has not been freed already. */
internal fun Entity.removeAndDestroy() {
    removeFromParent()
    if (valid) {
        destroy()
    }
}

/**
 * Starts at this entity and walks up through its parents. Returns the first entity that
 * has a component of type [componentType], or null if none of them do.
 */
internal fun <T : Component> Entity.findAncestorWithComponent(componentType: Class<T>): Entity? {
    var candidate: Entity? = this
    while (candidate != null) {
        if (candidate.components[componentType] != null) {
            return candidate
        }
        candidate = candidate.getParent()
    }
    return null
}

/** Kotlin-friendly version: `entity.findAncestorWithComponent<ExhibitComponent>()`. */
internal inline fun <reified T : Component> Entity.findAncestorWithComponent(): Entity? =
    findAncestorWithComponent(T::class.java)

/**
 * Like [findAncestorWithComponent], but returns the component itself:
 * `tappedPart.findComponentInAncestors<ExitComponent>()`.
 */
internal inline fun <reified T : Component> Entity.findComponentInAncestors(): T? =
    findAncestorWithComponent(T::class.java)?.components?.get(T::class.java)

/** True if this entity is [ancestor] itself, or anywhere below it in the tree. */
internal fun Entity.isDescendantOf(ancestor: Entity): Boolean {
    var candidate: Entity? = this
    while (candidate != null) {
        if (candidate == ancestor) return true
        candidate = candidate.getParent()
    }
    return false
}

/** Calls [action] for this entity, then for every child, grandchild and so on. */
internal fun Entity.forEachDescendant(action: (Entity) -> Unit) {
    action(this)
    getChildren().forEach { child -> child.forEachDescendant(action) }
}
