package uk.co.controlz.pico.museum.ecs.activation

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.audio.AudioPlayerController
import com.pico.spatial.core.ecs.event.AudioEvents
import com.pico.spatial.core.ecs.resource.AudioResource
import com.pico.spatial.core.lifecycle.Cancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

private const val AUDIO_FOLDER = "asset://audio/"

/**
 * Plays `assets/audio/effects_<name>.wav` from the exhibit's position, so it sounds like it
 * comes from the object. With [loop] it keeps playing until the activation is cancelled.
 */
internal fun activateSpatialAudio(name: String, loop: Boolean = false) =
    ExhibitActivation { exhibit ->
        val path = "${AUDIO_FOLDER}effects_$name.wav"
        val sound = withContext(Dispatchers.IO) { AudioResource.load(name = name, path = path) }
        if (!sound.valid) {
            sound.close()
            return@ExhibitActivation
        }

        val player = exhibit.playAudio(sound)
        if (!player.valid) {
            player.close()
            sound.close()
            return@ExhibitActivation
        }

        player.setLoop(loop)
        try {
            if (loop) {
                awaitCancellation()
            } else {
                awaitPlaybackEnd(player, exhibit)
            }
        } finally {
            player.stop()
            player.close()
            sound.close()
        }
    }

/** Suspends until [player] finishes (or fails). The scene reports this through events. */
private suspend fun awaitPlaybackEnd(player: AudioPlayerController, exhibit: Entity) {
    val scene = exhibit.scene ?: awaitCancellation()
    val subscriptions = mutableListOf<Cancellable>()
    try {
        suspendCancellableCoroutine { continuation ->
            fun finish() {
                if (continuation.isActive) continuation.resume(Unit)
            }

            val completed = AudioEvents.PlaybackCompleted::class.java
            subscriptions += scene.subscribe(completed, on = exhibit) { event ->
                if (event.playbackController === player) finish()
            }

            val failed = AudioEvents.PlaybackUnknown::class.java
            subscriptions += scene.subscribe(failed, on = exhibit) { event ->
                if (event.playbackController === player) finish()
            }

            // The sound may already have ended before we subscribed.
            if (!player.valid || player.isCompleted()) finish()
        }
    } finally {
        subscriptions.forEach { subscription -> subscription.cancel() }
    }
}
