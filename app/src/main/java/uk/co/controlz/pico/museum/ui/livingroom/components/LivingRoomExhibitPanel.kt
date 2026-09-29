package uk.co.controlz.pico.museum.ui.livingroom.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.foundation.vibrant.Vibrant
import com.pico.spatial.ui.foundation.vibrant.vibrantEffect
import com.pico.spatial.ui.foundation.vibrant.withVibrant
import com.pico.spatial.ui.graphics.Vibrant
import com.pico.spatial.ui.platform.Material
import kotlinx.coroutines.CancellationException
import uk.co.controlz.pico.museum.R
import uk.co.controlz.pico.museum.domain.model.Exhibit
import uk.co.controlz.pico.museum.ecs.activation.ExhibitActivation
import uk.co.controlz.pico.museum.ecs.activation.activationFor

private const val ACTION_BUTTON_MIN_WIDTH = 132
private const val FRAME_CORNER_RADIUS = 12
private const val FRAME_PADDING = 8
private const val GAP_AFTER_LABEL = 8
private const val GAP_AFTER_QUOTE = 12
private const val GAP_BEFORE_ACTIONS = 16
private const val GAP_BEFORE_CLOSE = 8
private const val GAP_BEFORE_IMAGE = 16
private const val PHOTO_CORNER_RADIUS = 8
private const val PANEL_CORNER_RADIUS = 8
private const val PANEL_PADDING = 20
private const val QUOTE_OPEN = "“"
private const val QUOTE_CLOSE = "”"

/**
 * The panel that floats above a tapped exhibit in the Living Room. It shows the exhibit's
 * plaque and photo, an Activate/Deactivate button (if the exhibit does something) and Close.
 *
 * [entity] is the exhibit's entity in the room, which the activation acts on.
 */
@Composable
fun LivingRoomExhibitPanel(
    exhibit: Exhibit,
    entity: Entity?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activation = remember(exhibit.id) { activationFor(exhibit.id) }
    var isActive by remember(exhibit.id) { mutableStateOf(false) }
    val canActivate = activation != null && entity != null

    // While active, run the activation. When it ends by itself, flip the button back.
    // Deactivating (or closing the panel) cancels the running activation.
    if (isActive && activation != null && entity != null) {
        LaunchedEffect(entity, activation) {
            runSafely(activation, entity)
            isActive = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(PANEL_CORNER_RADIUS.dp))
            .backgroundMaterial(enable = true, style = Material.Thick)
            .padding(PANEL_PADDING.dp)
    ) {
        PlaqueText(exhibit)
        Spacer(modifier = Modifier.height(GAP_BEFORE_IMAGE.dp))
        ExhibitPhoto(
            exhibit = exhibit,
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(GAP_BEFORE_ACTIONS.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (canActivate) {
                ActivateButton(isActive = isActive, onClick = { isActive = !isActive })
                Spacer(modifier = Modifier.width(GAP_BEFORE_CLOSE.dp))
            }
            CloseButton(onClose)
        }
    }
}

/** Runs [activation], ignoring failures (a missing sound file should not crash the app). */
private suspend fun runSafely(activation: ExhibitActivation, entity: Entity) {
    try {
        activation.run(entity)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        // Nothing else to do: the button simply returns to "Activate".
    }
}

@Composable
private fun PlaqueText(exhibit: Exhibit) {
    val plaque = stringResource(exhibit.plaqueResourceId)
    Text(
        text = stringResource(exhibit.labelResourceId),
        style = PicoTheme.typography.headlineLarge
    )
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
}

/** The exhibit's photo inside a rounded frame. */
@Composable
private fun ExhibitPhoto(exhibit: Exhibit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val imageRequest = remember(exhibit.imageResourceId) {
        ImageRequest.Builder(context).data(exhibit.imageResourceId).crossfade(true).build()
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(FRAME_CORNER_RADIUS.dp))
            .background(PicoTheme.colorScheme.fillTertiary)
            .padding(FRAME_PADDING.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(PHOTO_CORNER_RADIUS.dp))
                .vibrantEffect(Vibrant.Neutral)
                .background(Color.Vibrant)
        ) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(PicoTheme.colorScheme.fillLight),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ActivateButton(isActive: Boolean, onClick: () -> Unit) {
    val labelId = if (isActive) R.string.living_room_deactivate else R.string.living_room_activate
    Button(
        modifier = Modifier.widthIn(min = ACTION_BUTTON_MIN_WIDTH.dp),
        onClick = onClick
    ) {
        Text(text = stringResource(labelId))
    }
}

@Composable
private fun CloseButton(onClose: () -> Unit) {
    Button(
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Vibrant.withVibrant(Vibrant.Light),
            contentColor = Color.Vibrant.withVibrant(Vibrant.Darkest)
        ),
        onClick = onClose,
    ) {
        Text(text = stringResource(R.string.living_room_close))
    }
}
