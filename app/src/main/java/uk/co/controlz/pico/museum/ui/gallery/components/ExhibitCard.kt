package uk.co.controlz.pico.museum.ui.gallery.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.haptic.controllerHapticFeedback
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.vibrant.Vibrant
import com.pico.spatial.ui.foundation.vibrant.vibrantEffect
import com.pico.spatial.ui.graphics.Vibrant
import uk.co.controlz.pico.museum.domain.model.Exhibit

private const val CARD_CORNER_RADIUS = 12
private const val CARD_PADDING = 8
private const val CARD_GAP = 8
private const val IMAGE_CORNER_RADIUS = 8
private const val LABEL_MAX_LINES = 2
private const val UNSELECTED_ALPHA = 0.55f

/**
 * One tile in an exhibit grid: the exhibit's photo with its name underneath.
 * [role] tells accessibility services whether it picks one exhibit (radio button, the
 * gallery) or ticks several (checkbox, the time travel picker).
 */
@Composable
fun ExhibitCard(
    exhibit: Exhibit,
    isSelected: Boolean,
    onSelect: (exhibit: Exhibit) -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val label = stringResource(exhibit.labelResourceId)
    val imageRequest = remember(exhibit.imageResourceId) {
        ImageRequest.Builder(context).data(exhibit.imageResourceId).crossfade(true).build()
    }

    val cardColor = if (isSelected) {
        PicoTheme.colorScheme.fillPrimary
    } else {
        PicoTheme.colorScheme.fillTertiary
    }
    val labelColor = if (isSelected) {
        PicoTheme.colorScheme.labelPrimaryLight
    } else {
        PicoTheme.colorScheme.labelSecondary
    }
    val imageAlpha = if (isSelected) 1f else UNSELECTED_ALPHA

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(CARD_CORNER_RADIUS.dp))
            .spatialHoverEffect()
            .selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = role,
                onClick = { onSelect(exhibit) },
            )
            .controllerHapticFeedback(interactionSource = interactionSource)
            .background(cardColor)
            .padding(CARD_PADDING.dp),
        verticalArrangement = Arrangement.spacedBy(CARD_GAP.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(IMAGE_CORNER_RADIUS.dp))
                .vibrantEffect(Vibrant.Neutral)
                .background(Color.Vibrant)
                .alpha(imageAlpha)
        ) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(PicoTheme.colorScheme.fillLight),
                modifier = Modifier.fillMaxSize()
            )
        }
        Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = PicoTheme.typography.labelMedium,
            maxLines = LABEL_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            color = labelColor
        )
    }
}
