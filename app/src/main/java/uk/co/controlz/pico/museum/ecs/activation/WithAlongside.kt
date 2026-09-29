package uk.co.controlz.pico.museum.ecs.activation

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Runs [other] at the same time as this activation, starting [afterSeconds] later.
 * The whole thing ends when this activation ends; [other] is stopped if still running.
 */
internal fun ExhibitActivation.alongside(
    other: ExhibitActivation,
    afterSeconds: Float = 0f
): ExhibitActivation {
    val main = this
    return ExhibitActivation { exhibit ->
        coroutineScope {
            val sideJob = launch {
                delay(secondsToMillis(afterSeconds))
                other.run(exhibit)
            }
            try {
                main.run(exhibit)
            } finally {
                sideJob.cancel()
            }
        }
    }
}
