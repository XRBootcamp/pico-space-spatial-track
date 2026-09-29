package uk.co.controlz.pico.museum.ecs

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType

/**
 * Marks an entity in a Spatial Editor scene as one of the museum's exhibits.
 * [exhibitId] matches an id in `ExhibitRepository` (for example "rocket").
 *
 * The class name, package and field names must not change: the editor scenes refer to them.
 */
@JsonType
class ExhibitComponent(
    @JsonField var exhibitId: String = ""
) : Component() {
    override fun clone(): ExhibitComponent = ExhibitComponent(exhibitId)
}
