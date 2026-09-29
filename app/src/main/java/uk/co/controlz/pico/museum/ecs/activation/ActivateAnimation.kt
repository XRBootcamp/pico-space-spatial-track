package uk.co.controlz.pico.museum.ecs.activation

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.resource.AnimationResource
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import uk.co.controlz.pico.museum.ecs.forEachDescendant

/** Short wait so the final animation frame is drawn before the players are stopped. */
private const val SHOW_LAST_FRAME_MILLIS = 100L

/** Plays every animation baked into the exhibit's model once, then leaves it on its last frame. */
internal fun activateAnimation() = ExhibitActivation { exhibit ->
    val playOnceClips = exhibit.findAnimationClips().map { (part, clip) -> part to clip.repeat(1) }
    val players = playOnceClips.map { (part, clip) -> part.playAnimation(clip) }
    try {
        val longestSeconds = players.maxOfOrNull { player -> player.getDuration() } ?: 0f
        delay(secondsToMillis(longestSeconds))
    } finally {
        // Jump to the end even if we were cancelled part way through.
        players.forEach { player -> player.setTime(player.getDuration()) }
        withContext(NonCancellable) { delay(SHOW_LAST_FRAME_MILLIS) }
        players.forEach { player ->
            player.stop()
            player.close()
        }
        playOnceClips.forEach { (_, clip) -> clip.close() }
    }
}

/** Every (part, animation) pair found anywhere in the exhibit's model. */
private fun Entity.findAnimationClips(): List<Pair<Entity, AnimationResource>> {
    val found = mutableListOf<Pair<Entity, AnimationResource>>()
    forEachDescendant { part ->
        part.getAnimationResources().forEach { clip -> found += part to clip }
    }
    return found
}
