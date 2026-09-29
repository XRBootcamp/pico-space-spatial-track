package uk.co.controlz.pico.museum.ecs.activation

import com.pico.spatial.core.ecs.Entity

/**
 * What happens when the visitor presses "Activate" on an exhibit in the Living Room.
 *
 * [run] suspends for as long as the activation lasts. Cancelling the coroutine (the visitor
 * presses "Deactivate" or closes the panel) stops it and puts the exhibit back as it was.
 *
 * Activations are built from small pieces:
 * - `activateSpatialAudio`, `activateAnimation` and `activateVideo` do the main work.
 * - `withLaunch`, `withParticles`, `withPatrol` and `withSpin` switch on an ECS component
 *   while the main work runs.
 * - `alongside` runs a second activation at the same time.
 */
fun interface ExhibitActivation {
    suspend fun run(exhibit: Entity)
}

/** Returns the activation for [exhibitId], or null if that exhibit has none. */
fun activationFor(exhibitId: String): ExhibitActivation? = activationsByExhibitId[exhibitId]

private val activationsByExhibitId: Map<String, ExhibitActivation> = mapOf(
    // Sound only.
    "smartspeaker" to activateSpatialAudio("smartspeaker"),

    // Sound plus an ECS component that moves the model.
    "vacuum" to activateSpatialAudio("vacuum", loop = true).withPatrol(),
    "rocket" to activateSpatialAudio("rocket").withLaunch().withParticles(),
    "router" to activateSpatialAudio("router").withParticles(),
    "fidget" to activateSpatialAudio("fidget").withSpin(),

    // The model's own animation, with sound at the same time.
    "prime" to activateAnimation().alongside(activateSpatialAudio("prime"), afterSeconds = 8f),
    "smartwatch" to activateSpatialAudio("smartwatch").alongside(activateAnimation()),
    "quencher" to activateSpatialAudio("quencher").alongside(activateAnimation()),
    "scooter" to activateSpatialAudio("scooter").alongside(activateAnimation()),

    // A video on the TV.
    "remote" to activateVideo("video/astronaut.mp4"),
)

internal fun secondsToMillis(seconds: Float): Long = (seconds * 1000).toLong()
