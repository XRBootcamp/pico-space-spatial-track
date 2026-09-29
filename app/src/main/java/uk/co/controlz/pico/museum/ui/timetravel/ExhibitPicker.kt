package uk.co.controlz.pico.museum.ui.timetravel

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.CircularProgressIndicator
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.vibrant.Vibrant
import com.pico.spatial.ui.foundation.vibrant.withVibrant
import com.pico.spatial.ui.graphics.Vibrant
import uk.co.controlz.pico.museum.R
import uk.co.controlz.pico.museum.data.repository.ExhibitRepository
import uk.co.controlz.pico.museum.ui.gallery.components.ExhibitCard
import uk.co.controlz.pico.museum.ui.timetravel.components.SURFACE_ACCENT

/** Exhibits left out of the time travel picker. */
private val NOT_TIME_TRAVELLED = setOf("scooter", "coffeepod", "smartwatch")

private const val CARD_MIN_WIDTH = 132
private const val CONTENT_PADDING = 24
private const val GAP_AFTER_HEADER = 16
private const val GAP_BEFORE_FOOTER = 16
private const val GRID_GAP_HORIZONTAL = 16
private const val GRID_GAP_VERTICAL = 20
private const val SCANNING_BORDER = 2
private const val SCANNING_BORDER_ALPHA = 0.45f
private const val SCANNING_CORNER_RADIUS = 12
private const val SCANNING_GAP = 8
private const val SCANNING_PADDING_HORIZONTAL = 12
private const val SCANNING_PADDING_VERTICAL = 6
private const val SCANNING_SPINNER_SIZE = 16

/**
 * The flat window shown during time travel. The visitor picks exhibits to place in their
 * room; placed exhibits are ticked. It talks to the stage through [TimeTravelSelection].
 */
@Composable
fun ExhibitPicker(modifier: Modifier = Modifier) {
    val placedIds by TimeTravelSelection.placed.collectAsStateWithLifecycle()
    val isCarrying by TimeTravelSelection.isCarrying.collectAsStateWithLifecycle()
    val isScanned by TimeTravelSelection.isScanned.collectAsStateWithLifecycle()
    val offeredExhibits = remember {
        ExhibitRepository.exhibits.filterNot { exhibit -> exhibit.id in NOT_TIME_TRAVELLED }
    }

    Column(modifier = modifier.fillMaxSize().padding(CONTENT_PADDING.dp)) {
        PickerHeader(isScanned = isScanned, isCarrying = isCarrying)
        Spacer(modifier = Modifier.height(GAP_AFTER_HEADER.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CARD_MIN_WIDTH.dp),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(GRID_GAP_HORIZONTAL.dp),
            verticalArrangement = Arrangement.spacedBy(GRID_GAP_VERTICAL.dp)
        ) {
            items(offeredExhibits, key = { exhibit -> exhibit.id }) { exhibit ->
                ExhibitCard(
                    exhibit = exhibit,
                    isSelected = exhibit.id in placedIds,
                    onSelect = { chosen ->
                        // Nothing can be placed until the floor has been found.
                        if (isScanned) TimeTravelSelection.pick(chosen.id)
                    },
                    role = Role.Checkbox
                )
            }
        }
        Spacer(modifier = Modifier.height(GAP_BEFORE_FOOTER.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = { TimeTravelSelection.ask(TimeTravelSelection.Request.LEAVE) }) {
                Text(text = stringResource(R.string.time_travel_picker_leave))
            }
        }
    }
}

/** Title, a hint (or "scanning" while the floor isn't found yet), and Cancel while carrying. */
@Composable
private fun PickerHeader(isScanned: Boolean, isCarrying: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.time_travel_picker_title),
                style = PicoTheme.typography.headlineLarge
            )
            if (isScanned) {
                val hintId = if (isCarrying) {
                    R.string.time_travel_picker_placing
                } else {
                    R.string.time_travel_picker_subtitle
                }
                Text(
                    text = stringResource(hintId),
                    style = PicoTheme.typography.bodySmall,
                    color = PicoTheme.colorScheme.labelSecondary
                )
            } else {
                ScanningChip()
            }
        }
        if (isCarrying) {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Vibrant.withVibrant(Vibrant.Light),
                    contentColor = Color.Vibrant.withVibrant(Vibrant.Darkest)
                ),
                onClick = { TimeTravelSelection.ask(TimeTravelSelection.Request.CANCEL) }
            ) {
                Text(text = stringResource(R.string.time_travel_picker_cancel))
            }
        }
    }
}

/** A small outlined "Scanning your room..." message with a spinner. */
@Composable
private fun ScanningChip() {
    val outline = RoundedCornerShape(SCANNING_CORNER_RADIUS.dp)
    Row(
        modifier = Modifier
            .padding(top = SCANNING_GAP.dp)
            .border(
                width = SCANNING_BORDER.dp,
                color = SURFACE_ACCENT.copy(alpha = SCANNING_BORDER_ALPHA),
                shape = outline
            )
            .padding(
                horizontal = SCANNING_PADDING_HORIZONTAL.dp,
                vertical = SCANNING_PADDING_VERTICAL.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SCANNING_GAP.dp)
    ) {
        CircularProgressIndicator(modifier = Modifier.size(SCANNING_SPINNER_SIZE.dp))
        Text(
            text = stringResource(R.string.time_travel_picker_scanning),
            style = PicoTheme.typography.bodySmall,
            color = PicoTheme.colorScheme.labelSecondary
        )
    }
}
