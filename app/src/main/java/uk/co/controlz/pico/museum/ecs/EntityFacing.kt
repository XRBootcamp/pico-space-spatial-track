package uk.co.controlz.pico.museum.ecs

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.LookAtComponent
import com.pico.spatial.core.ecs.LookAtForwardDirection

/** Keeps this entity (usually a floating panel) turned toward the person wearing the headset. */
internal fun Entity.faceTheViewer() {
    val lookAt = LookAtComponent()
    components.set(lookAt)
    lookAt.alignLocalUpToWorldUp = true
    lookAt.lookAtForwardDirection = LookAtForwardDirection.POSITIVE_Z
    lookAt.setViewerAsTarget()
}
