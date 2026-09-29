package uk.co.controlz.pico.museum.ecs.patrol

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.audio.AudioPlayerController
import com.pico.spatial.core.ecs.resource.AudioResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val AUDIO_FOLDER = "asset://audio/"

/**
 * Plays the narration for each waypoint (its `audio` file) from the waypoint's position.
 * Sound files are loaded the first time they are needed and then kept for reuse.
 * Only one narration plays at a time.
 */
class PatrolNarrator(private val scope: CoroutineScope) {
    private val loadedSounds = mutableMapOf<String, AudioResource>()
    private var player: AudioPlayerController? = null

    fun play(waypoint: Waypoint) {
        val fileName = waypoint.audio
        if (fileName.isEmpty()) return

        val alreadyLoaded = loadedSounds[fileName]
        if (alreadyLoaded != null) {
            startPlaying(waypoint.marker, alreadyLoaded)
            return
        }

        // Load on a background thread, then play.
        scope.launch {
            val sound = loadSound(fileName) ?: return@launch
            loadedSounds[fileName] = sound
            startPlaying(waypoint.marker, sound)
        }
    }

    fun stop() {
        player?.stop()
        player?.close()
        player = null
    }

    /** Stops playback and frees all loaded sounds. */
    fun close() {
        stop()
        loadedSounds.values.forEach { sound -> sound.close() }
        loadedSounds.clear()
    }

    private fun startPlaying(marker: Entity, sound: AudioResource) {
        stop()
        if (!marker.valid) return
        player = marker.playAudio(sound)
    }

    /** Loads a sound file, or returns null if it is missing or broken. */
    private suspend fun loadSound(fileName: String): AudioResource? =
        withContext(Dispatchers.IO) {
            val sound = try {
                AudioResource.load(name = fileName, path = "$AUDIO_FOLDER$fileName")
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                null
            }
            if (sound == null) return@withContext null

            // Throw the sound away if it is broken, or if the stage closed while loading.
            if (!isActive || !sound.valid) {
                sound.close()
                return@withContext null
            }
            sound
        }
}
