package uk.co.controlz.pico.museum.platform

import android.app.Application
import android.content.Context
import com.pico.spatial.ui.foundation.dsl.launch
import uk.co.controlz.pico.museum.mainApp

/**
 * Android starts here. We keep the application [context] so ECS code, which has no
 * Compose context, can still open files in `assets/` (see `ActivateVideo.kt`).
 */
class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        context = this
        launch(::mainApp)
    }

    companion object {
        lateinit var context: Context
            private set
    }
}
