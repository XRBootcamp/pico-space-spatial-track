package uk.co.controlz.pico.museum.ui.timetravel.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material
import uk.co.controlz.pico.museum.R

/** Cyan: surfaces in the room that exhibits can stand on. */
internal val SURFACE_ACCENT = Color(0xFF33E5FF)

/** Amber: the room's door, which is also the way out of the stage. */
internal val WAY_OUT_ACCENT = Color(0xFFFFB833)

private const val LABEL_CORNER_RADIUS = 18
private const val LABEL_TEXT_SIZE = 96
private const val LABEL_LINE_HEIGHT = 1.15f
private const val LABEL_PADDING = 28
private const val LABEL_STRIPE_WIDTH = 10

/** The big "Exit" sign that floats in front of the door while the visitor points at it. */
@Composable
fun SurfaceLabel(modifier: Modifier = Modifier) {
    val textStyle = PicoTheme.typography.displayMedium.copy(
        fontSize = LABEL_TEXT_SIZE.sp,
        lineHeight = (LABEL_TEXT_SIZE * LABEL_LINE_HEIGHT).sp
    )
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(LABEL_CORNER_RADIUS.dp))
            .backgroundMaterial(enable = true, style = Material.Thick)
    ) {
        // Coloured stripe down the left edge.
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(LABEL_STRIPE_WIDTH.dp)
                .background(WAY_OUT_ACCENT)
        )
        Column(
            modifier = Modifier.padding(LABEL_PADDING.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = stringResource(R.string.time_travel_exit), style = textStyle)
        }
    }
}
