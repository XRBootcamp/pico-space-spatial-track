package uk.co.controlz.pico.museum.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.pico.spatial.core.math.EulerAngles

private const val ASSET_URI_PREFIX = "asset://"
private const val MODEL_ASSET_DIR = "models"

data class Exhibit(
    val id: String,
    @StringRes val labelResourceId: Int,
    @StringRes val plaqueResourceId: Int,
    @StringRes val descriptionResourceId: Int,
    @DrawableRes val imageResourceId: Int,
    val modelOrientation: EulerAngles = EulerAngles(0f, 0f, 0f),
) {
    val modelAssetPath: String get() = "$MODEL_ASSET_DIR/exhibit_$id.glb"
    val modelAssetUri: String get() = "$ASSET_URI_PREFIX$modelAssetPath"
}
