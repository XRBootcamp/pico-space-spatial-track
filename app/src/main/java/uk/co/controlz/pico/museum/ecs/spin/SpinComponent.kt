package uk.co.controlz.pico.museum.ecs.spin

import com.pico.spatial.core.ecs.Component
import com.pico.spatial.core.json.annotations.JsonField
import com.pico.spatial.core.json.annotations.JsonType
import com.pico.spatial.core.math.Quat

private const val DEGREES_PER_SECOND = 720.0f

/**
 * Put on the part of a model that should spin (the fidget spinner's rotor). While enabled,
 * [SpinSystem] spins it around its local X axis. [restingOrientation] remembers how it was
 * turned before spinning, so it can be put back afterwards.
 */
@JsonType
class SpinComponent(
    @JsonField var isEnabled: Boolean = false,
    @JsonField var degreesPerSecond: Float = DEGREES_PER_SECOND,
) : Component() {
    @JsonField(ignore = true) var restingOrientation = Quat.identity()

    override fun clone(): SpinComponent {
        val copy = SpinComponent(isEnabled, degreesPerSecond)
        copy.restingOrientation = restingOrientation
        return copy
    }
}
