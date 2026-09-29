package uk.co.controlz.pico.museum.ecs.activation

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import uk.co.controlz.pico.museum.ecs.launch.LaunchComponent
import uk.co.controlz.pico.museum.ecs.launch.LaunchPhase

/** Launches the rocket while this activation runs, and puts it back on the pad afterwards. */
internal fun ExhibitActivation.withLaunch(): ExhibitActivation {
    val main = this
    return ExhibitActivation { exhibit ->
        val launch = exhibit.components[LaunchComponent::class.java]
        launch?.startCountdown(exhibit)
        try {
            main.run(exhibit)
        } finally {
            launch?.returnToPad(exhibit)
        }
    }
}

private fun LaunchComponent.startCountdown(rocket: Entity) {
    launchPadHeight = rocket.components[TransformComponent::class.java]?.position?.y ?: 0f
    resetFlight()
    isEnabled = true
}

private fun LaunchComponent.returnToPad(rocket: Entity) {
    isEnabled = false
    resetFlight()
    if (!rocket.valid) return

    val transform = rocket.components[TransformComponent::class.java]
    if (transform != null) {
        val position = transform.position
        transform.position = Vector3(position.x, launchPadHeight, position.z)
    }
    rocket.enabled = true
}

private fun LaunchComponent.resetFlight() {
    phase = LaunchPhase.IGNITING
    elapsedSeconds = 0f
    upwardSpeed = 0f
}
