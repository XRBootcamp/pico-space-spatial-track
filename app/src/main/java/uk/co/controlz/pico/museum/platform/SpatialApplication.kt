package uk.co.controlz.pico.museum.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import uk.co.controlz.pico.museum.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
