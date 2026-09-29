package uk.co.controlz.pico.museum.ecs.screen

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType

/**
 * Marks the TV screen in the Living Room scene. When the remote control is activated, a
 * video is played on the first enabled screen (see `ActivateVideo.kt`).
 */
@JsonType
class ScreenComponent(
    @JsonField var isEnabled: Boolean = true,
) : Component() {
    override fun clone(): ScreenComponent = ScreenComponent(isEnabled)
}
