package uk.co.controlz.pico.museum.ecs.exit

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType

/** Marks the museum's exit door in `Museum.usda`. Clicking it leaves the exhibition. */
@JsonType
class ExitComponent(
    @JsonField var isEnabled: Boolean = true
) : Component() {
    override fun clone(): ExitComponent = ExitComponent(isEnabled = isEnabled)
}
