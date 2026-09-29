package uk.co.controlz.pico.museum.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import uk.co.controlz.pico.museum.R

private const val BUTTON_SPACING = 16
private const val CONTENT_MAX_WIDTH = 900
private const val EXIT_BUTTON_PADDING = 24

/** The first page in the main window: a title, a short description and one button per experience. */
@Composable
fun HomePage(
    onNavToGallery: () -> Unit,
    onNavToExhibition: () -> Unit,
    onNavToTimeTravel: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = CONTENT_MAX_WIDTH.dp)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.homepage_title),
                style = PicoTheme.typography.displayLarge
            )
            Spacer(modifier = Modifier.size(12.dp))
            Text(
                text = stringResource(R.string.homepage_description),
                style = PicoTheme.typography.bodyMedium,
                color = PicoTheme.colorScheme.labelSecondary
            )
            Spacer(modifier = Modifier.size(40.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(BUTTON_SPACING.dp)) {
                Button(onClick = onNavToGallery) {
                    Text(text = stringResource(R.string.homepage_button_enter_gallery))
                }
                Button(onClick = onNavToExhibition) {
                    Text(text = stringResource(R.string.homepage_button_enter_exhibition))
                }
                Button(onClick = onNavToTimeTravel) {
                    Text(text = stringResource(R.string.homepage_button_time_travel))
                }
            }
        }
        Button(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(EXIT_BUTTON_PADDING.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PicoTheme.colorScheme.error,
                contentColor = PicoTheme.colorScheme.labelPrimaryLight
            ),
            onClick = onExit
        ) {
            Text(text = stringResource(R.string.homepage_button_exit))
        }
    }
}
