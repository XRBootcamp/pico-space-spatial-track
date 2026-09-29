package uk.co.controlz.pico.museum.ecs.activation

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import uk.co.controlz.pico.museum.ecs.forEachDescendant
import uk.co.controlz.pico.museum.ecs.spin.SpinComponent

/** Spins every part of the exhibit that has a [SpinComponent] while this activation runs. */
internal fun ExhibitActivation.withSpin(): ExhibitActivation {
    val main = this
    return ExhibitActivation { exhibit ->
        val spinningParts = exhibit.findSpinningParts()
        spinningParts.forEach { part -> part.startSpinning() }
        try {
            main.run(exhibit)
        } finally {
            spinningParts.forEach { part -> part.stopSpinning() }
        }
    }
}

private fun Entity.findSpinningParts(): List<Entity> {
    val found = mutableListOf<Entity>()
    forEachDescendant { part ->
        if (part.components[SpinComponent::class.java] != null) found += part
    }
    return found
}

private fun Entity.startSpinning() {
    val spin = components[SpinComponent::class.java] ?: return
    val transform = components[TransformComponent::class.java]
    spin.restingOrientation = transform?.quaternion ?: Quat.identity()
    spin.isEnabled = true
}

private fun Entity.stopSpinning() {
    val spin = components[SpinComponent::class.java] ?: return
    spin.isEnabled = false
    if (valid) {
        components[TransformComponent::class.java]?.quaternion = spin.restingOrientation
    }
}
