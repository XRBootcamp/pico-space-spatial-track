package uk.co.controlz.pico.museum.ui.gallery.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.CircularProgressIndicator
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.Model
import com.pico.spatial.ui.foundation.content.ModelLoadingState
import com.pico.spatial.ui.foundation.content.Resizability
import com.pico.spatial.ui.foundation.content.Source
import com.pico.spatial.ui.foundation.content.SpatialModelView
import com.pico.spatial.ui.foundation.effect3d.rotate3D
import com.pico.spatial.ui.foundation.geometry.Rotation3D
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.haptic.controllerHapticFeedback
import com.pico.spatial.ui.foundation.layout.requiredDepth
import com.pico.spatial.ui.foundation.vibrant.Vibrant
import com.pico.spatial.ui.foundation.vibrant.vibrantEffect
import com.pico.spatial.ui.foundation.vibrant.withVibrant
import com.pico.spatial.ui.geometry.Offset3D
import com.pico.spatial.ui.graphics.Vibrant
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import uk.co.controlz.pico.museum.R
import uk.co.controlz.pico.museum.domain.model.Exhibit
import uk.co.controlz.pico.museum.ui.toMeters

private const val IMAGE_HEIGHT = 320
private const val IMAGE_CORNER_RADIUS = 8
private const val GAP_AFTER_IMAGE = 20
private const val GAP_AFTER_LABEL = 4
private const val GAP_AFTER_QUOTE = 12
private const val GAP_AFTER_BUTTON = 24
private const val MODEL_DEPTH = 300
private const val QUOTE_OPEN = "“"
private const val QUOTE_CLOSE = "”"

/** Degrees of rotation for each metre the hand drags the model. */
private const val ROTATION_DEGREES_PER_METER = 45f

/**
 * The right-hand side of the gallery page: a small 3D model the visitor can drag to turn,
 * the exhibit's name, plaque and description, and buttons to open the volumes.
 */
@Composable
fun ExhibitPlaque(
    exhibit: Exhibit,
    onInspectModel: () -> Unit,
    onEnterRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = stringResource(exhibit.labelResourceId)
    val plaque = stringResource(exhibit.plaqueResourceId)

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IMAGE_HEIGHT.dp)
                .clip(RoundedCornerShape(IMAGE_CORNER_RADIUS.dp))
                .vibrantEffect(Vibrant.Neutral)
                .background(Color.Vibrant),
            contentAlignment = Alignment.Center
        ) {
            // Android Studio previews have no spatial engine, so the 3D model can't be shown.
            val isPreview = LocalInspectionMode.current
            if (!isPreview) {
                ExhibitModelView(exhibit = exhibit)
            }
        }
        Spacer(modifier = Modifier.height(GAP_AFTER_IMAGE.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = PicoTheme.typography.headlineLarge
            )
            Button(onClick = onInspectModel) {
                Text(text = stringResource(R.string.gallery_inspect_model))
            }
        }
        Spacer(modifier = Modifier.height(GAP_AFTER_LABEL.dp))
        Text(
            text = "$QUOTE_OPEN$plaque$QUOTE_CLOSE",
            style = PicoTheme.typography.titleMedium,
            color = PicoTheme.colorScheme.labelPrimary
        )
        Spacer(modifier = Modifier.height(GAP_AFTER_QUOTE.dp))
        Text(
            text = stringResource(exhibit.descriptionResourceId),
            style = PicoTheme.typography.bodySmall,
            color = PicoTheme.colorScheme.labelSecondary
        )
        Spacer(modifier = Modifier.weight(1f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Vibrant.withVibrant(Vibrant.Neutral),
                    contentColor = Color.Vibrant.withVibrant(Vibrant.Darkest)
                ),
                onClick = onEnterRoom,
            ) {
                Text(text = stringResource(R.string.gallery_enter_room))
            }
        }
        Spacer(modifier = Modifier.height(GAP_AFTER_BUTTON.dp))
    }
}

/** A 3D model shown inside the flat window. Dragging it with a hand or controller turns it. */
@Composable
private fun ExhibitModelView(exhibit: Exhibit) {
    val context = LocalContext.current
    val lengthConverter = LocalPhysicalLengthConverter.current
    val label = stringResource(exhibit.labelResourceId)
    val modelDescription = stringResource(R.string.exhibit_model_description, label)
    var rotation by remember(exhibit.id) {
        mutableStateOf(exhibit.modelOrientation.toViewRotation())
    }
    var isLoaded by remember(exhibit.id) { mutableStateOf(false) }

    val dragToRotate = Modifier.pointerInput(exhibit.id) {
        detectSpatialDragGesture(context = context) { drag ->
            if (drag.dragAmount == Offset3D.Zero) return@detectSpatialDragGesture
            val dragInMeters = lengthConverter.toMeters(drag.dragAmount)
            val extraRotation = dragInMeters.toRotation3D(ROTATION_DEGREES_PER_METER)
            rotation = rotation.rotateBy(extraRotation)
        }
    }

    SpatialModelView(
        source = Source.assets(exhibit.modelAssetPath),
        resizability = Resizability.FitInside,
        modifier = Modifier
            .size(MODEL_DEPTH.dp)
            .semantics { contentDescription = modelDescription }
            .requiredDepth(MODEL_DEPTH.dp)
            .controllerHapticFeedback()
            .then(dragToRotate)
            // Only apply the rotation once loaded, so the model doesn't jump while it appears.
            .rotate3D { if (isLoaded) rotation else Rotation3D.identity() }
    ) { state ->
        when (state) {
            is ModelLoadingState.Loading -> CircularProgressIndicator()
            is ModelLoadingState.Error -> {
                Text(text = stringResource(R.string.exhibit_model_unavailable))
            }
            is ModelLoadingState.Success -> {
                LaunchedEffect(Unit) { isLoaded = true }
                Model(state.model)
            }
        }
    }
}

/** Converts the model's scene orientation into the matching rotation for a model view. */
private fun EulerAngles.toViewRotation(): Rotation3D {
    val flipped = EulerAngles(-pitch, yaw, -roll)
    return Rotation3D.fromQuaternion(flipped.toQuat())
}
