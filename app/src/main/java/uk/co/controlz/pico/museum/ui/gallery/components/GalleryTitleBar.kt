package uk.co.controlz.pico.museum.ui.gallery.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TitleAlignment
import com.pico.spatial.ui.design.TitleBar
import uk.co.controlz.pico.museum.R

private const val BACK_BUTTON_SIZE = 48
private const val BACK_ICON_SIZE = 20

/** The gallery page's title bar, with a back button on the left. */
@Composable
fun GalleryTitleBar(onBack: () -> Unit, modifier: Modifier = Modifier) {
    TitleBar(
        modifier = modifier,
        title = { GalleryTitle() },
        leadingActions = { BackButton(onBack) },
        titleAlignment = TitleAlignment.CenterInBar
    )
}

@Composable
private fun GalleryTitle() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.gallery_title),
            style = PicoTheme.typography.headlineLarge
        )
        Text(
            text = stringResource(R.string.gallery_subtitle),
            style = PicoTheme.typography.bodySmall,
            color = PicoTheme.colorScheme.labelSecondary
        )
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    IconButton(
        modifier = Modifier.size(BACK_BUTTON_SIZE.dp),
        // dropUnlessResumed ignores a second tap while the page is already leaving.
        onClick = dropUnlessResumed { onBack() },
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.Transparent,
            contentColor = PicoTheme.colorScheme.labelPrimary
        )
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.icon_back),
            contentDescription = stringResource(R.string.gallery_back),
            modifier = Modifier.size(BACK_ICON_SIZE.dp)
        )
    }
}
