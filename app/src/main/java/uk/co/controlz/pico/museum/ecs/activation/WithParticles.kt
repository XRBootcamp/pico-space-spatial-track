package uk.co.controlz.pico.museum.ecs.activation

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ParticleComponent
import uk.co.controlz.pico.museum.ecs.forEachDescendant

/** Turns on every particle emitter in the exhibit while this activation runs. */
internal fun ExhibitActivation.withParticles(): ExhibitActivation {
    val main = this
    return ExhibitActivation { exhibit ->
        val emitters = exhibit.findParticleEmitters()
        emitters.forEach { emitter -> emitter.isEmitting = true }
        try {
            main.run(exhibit)
        } finally {
            emitters.forEach { emitter -> emitter.isEmitting = false }
        }
    }
}

private fun Entity.findParticleEmitters(): List<ParticleComponent> {
    val found = mutableListOf<ParticleComponent>()
    forEachDescendant { part ->
        val emitter = part.components[ParticleComponent::class.java]
        if (emitter != null) found += emitter
    }
    return found
}
