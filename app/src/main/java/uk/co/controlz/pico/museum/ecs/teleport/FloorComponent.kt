package uk.co.controlz.pico.museum.ecs.teleport

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType
import uk.co.controlz.pico.museum.ecs.findComponentInAncestors

/** Marks the museum floor in `Museum.usda`. Only the floor can be teleported onto. */
@JsonType
class FloorComponent(
    @JsonField var isEnabled: Boolean = true
) : Component() {
    override fun clone(): FloorComponent = FloorComponent(isEnabled = isEnabled)
}

/** True if this entity is (part of) an enabled floor. */
internal fun Entity.isFloor(): Boolean =
    findComponentInAncestors<FloorComponent>()?.isEnabled == true
