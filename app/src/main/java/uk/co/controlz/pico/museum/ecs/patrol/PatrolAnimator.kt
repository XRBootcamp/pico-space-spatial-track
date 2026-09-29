package uk.co.controlz.pico.museum.ecs.patrol

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.animation.AnimationPlayConfig
import com.pico.spatial.core.ecs.animation.AnimationPlaybackController
import com.pico.spatial.core.ecs.animation.AnimationTransitionMode
import com.pico.spatial.core.ecs.resource.AnimationResource

/** Animation names inside `astronaut.glb`. */
private const val CLIP_DEATH = "Death"
private const val CLIP_IDLE = "Idle"
private const val CLIP_PUSH = "Push"
private const val CLIP_RUN = "Run"
private const val CLIP_WALK = "Walk"

/** Stop this far before the end of the fall, so the last pose stays on screen. */
private const val HOLD_MARGIN_SECONDS = 0.05f

/** Time taken to blend from one animation into the next. */
private const val TRANSITION_SECONDS = 0.3f

/** The animations a patrolling character can play. */
enum class PatrolClip { FALL, IDLE, PUSH, RUN, WALK }

/** What to play instead if a model doesn't have this clip. */
private fun PatrolClip.fallback(): PatrolClip = when (this) {
    PatrolClip.RUN -> PatrolClip.WALK
    PatrolClip.PUSH -> PatrolClip.IDLE
    else -> this
}

/**
 * Plays [PatrolClip]s on a rigged model. A model can contain several skinned meshes
 * ("rigs"); each one gets the same clip so they stay in step.
 *
 * Create one with [PatrolAnimator.of], which returns null if the model has no walk and idle
 * animations.
 */
class PatrolAnimator private constructor(
    private val rigs: List<Pair<Entity, Map<PatrolClip, AnimationResource>>>
) {
    private var controllers = listOf<AnimationPlaybackController>()
    private var playingClip: PatrolClip? = null

    /** Cross-fades into [clip]. Does nothing if it is already playing. */
    fun play(clip: PatrolClip) {
        if (clip == playingClip) return
        val config = AnimationPlayConfig(
            transitionDuration = TRANSITION_SECONDS,
            transitionMode = AnimationTransitionMode.CROSSFADE
        )
        val started = rigs.mapNotNull { (rig, clipsForRig) ->
            val resource = clipsForRig[clip] ?: clipsForRig[clip.fallback()]
            if (resource != null && rig.valid) rig.playAnimation(resource, config) else null
        }
        controllers.forEach { controller -> controller.close() }
        controllers = started
        playingClip = clip
    }

    /** Call every frame after a one-off clip (the fall): freezes it just before its end. */
    fun holdFinalPose() {
        controllers.forEach { controller -> controller.pauseNearEnd() }
    }

    fun stop() {
        rigs.forEach { (rig, _) -> if (rig.valid) rig.stopAllAnimations() }
        controllers.forEach { controller -> controller.close() }
        controllers = emptyList()
        playingClip = null
    }

    /** Stops playback and frees the animation resources. */
    fun close() {
        stop()
        rigs.forEach { (_, clipsForRig) -> clipsForRig.values.forEach { it.close() } }
    }

    private fun AnimationPlaybackController.pauseNearEnd() {
        if (!valid || isPaused()) return
        val duration = getDuration()
        if (duration <= 0f) {
            if (isComplete()) pause()
            return
        }
        val holdAt = duration - HOLD_MARGIN_SECONDS
        if (getTime() < holdAt) return
        setTime(holdAt)
        pause()
    }

    companion object {
        /** Finds the rigs in [model] and their clips. Rigs without walk and idle are skipped. */
        fun of(model: Entity): PatrolAnimator? {
            val rigs = model.findSkinnedMeshEntity().mapNotNull { rig ->
                val clips = findClips(rig) ?: return@mapNotNull null
                rig to clips
            }
            return if (rigs.isEmpty()) null else PatrolAnimator(rigs)
        }

        private fun findClips(rig: Entity): Map<PatrolClip, AnimationResource>? {
            val byName = rig.getAnimationResources().associateBy { clip -> clip.getName() }
            val idle = byName[CLIP_IDLE] ?: return null
            val walk = byName[CLIP_WALK] ?: return null

            val clips = mutableMapOf(PatrolClip.IDLE to idle, PatrolClip.WALK to walk)
            val fall = byName[CLIP_DEATH]
            if (fall != null) clips[PatrolClip.FALL] = fall
            val run = byName[CLIP_RUN]
            if (run != null) clips[PatrolClip.RUN] = run
            val push = byName[CLIP_PUSH]
            if (push != null) clips[PatrolClip.PUSH] = push
            return clips
        }
    }
}
