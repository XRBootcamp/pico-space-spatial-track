package uk.co.controlz.pico.museum.ui.exhibition

import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.Stage
import com.pico.spatial.ui.foundation.dsl.registerComponent
import com.pico.spatial.ui.foundation.dsl.registerSystem
import uk.co.controlz.pico.museum.ecs.exit.ExitComponent
import uk.co.controlz.pico.museum.ecs.gravity.GravityButtonComponent
import uk.co.controlz.pico.museum.ecs.gravity.GravityButtonSystem
import uk.co.controlz.pico.museum.ecs.physics.ImpulseSystem
import uk.co.controlz.pico.museum.ecs.push.PushComponent
import uk.co.controlz.pico.museum.ecs.teleport.FloorComponent
import uk.co.controlz.pico.museum.ecs.teleport.TeleportComponent
import uk.co.controlz.pico.museum.ecs.teleport.TeleportSystem

const val STAGE_EXHIBITION_ID = "SpatialMuseumExhibitionStage"

/**
 * Declares the VR exhibition stage, plus the custom components used in `Museum.usda` and
 * the systems that drive them. Called from `mainApp`.
 *
 * The museum also uses ExhibitComponent, PatrolComponent and WaypointComponent, which
 * `addLivingRoom()` has already registered.
 */
fun SpatialAppScope.addExhibition() {
    registerComponent<ExitComponent>()
    registerComponent<FloorComponent>()
    registerComponent<GravityButtonComponent>()
    registerComponent<PushComponent>()
    registerComponent<TeleportComponent>()
    registerSystem<GravityButtonSystem>()
    registerSystem<ImpulseSystem>()
    registerSystem<TeleportSystem>()

    Stage(id = STAGE_EXHIBITION_ID) {
        PicoTheme { ExhibitionStage() }
    }
}
