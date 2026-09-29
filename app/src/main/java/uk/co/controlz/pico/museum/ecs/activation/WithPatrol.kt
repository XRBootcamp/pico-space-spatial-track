package uk.co.controlz.pico.museum.ecs.activation

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import uk.co.controlz.pico.museum.ecs.patrol.PatrolComponent
import uk.co.controlz.pico.museum.ecs.patrol.PatrolPhase

/** Sends the exhibit (the robot vacuum) on its patrol while this activation runs. */
internal fun ExhibitActivation.withPatrol(): ExhibitActivation {
    val main = this
    return ExhibitActivation { exhibit ->
        val patrol = exhibit.components[PatrolComponent::class.java]
        patrol?.startPatrol(exhibit)
        try {
            main.run(exhibit)
        } finally {
            patrol?.stopPatrol(exhibit)
        }
    }
}

private fun PatrolComponent.startPatrol(exhibit: Entity) {
    val transform = exhibit.components[TransformComponent::class.java]
    baseOrientation = transform?.quaternion ?: Quat.identity()
    isEnabled = true
}

/** Stops patrolling and turns the exhibit back to how it started. It stays where it stopped. */
private fun PatrolComponent.stopPatrol(exhibit: Entity) {
    isEnabled = false
    waypointIndex = 0
    phase = PatrolPhase.TURNING
    bumpsLeft = 0
    heading = 0f
    if (exhibit.valid) {
        exhibit.components[TransformComponent::class.java]?.quaternion = baseOrientation
    }
}
