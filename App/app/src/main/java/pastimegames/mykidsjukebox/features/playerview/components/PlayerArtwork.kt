package pastimegames.mykidsjukebox.features.playerview.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pastimegames.mykidsjukebox.R
import pastimegames.mykidsjukebox.features.playerview.PlayerQueueItem
import pastimegames.mykidsjukebox.features.shared.components.ArtworkImage

@Composable
internal fun PlayerArtwork(
    item: PlayerQueueItem?,
    modifier: Modifier = Modifier
) {
    ArtworkImage(
        artworkUri = item?.artworkUri,
        audioUri = item?.audioUri,
        generalArtworkUri = item?.generalArtworkUri,
        contentDescription = stringResource(R.string.current_audio_artwork_description),
        modifier = modifier.aspectRatio(1f)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                color = MaterialTheme.colorScheme.tertiary,
                shape = RoundedCornerShape(18.dp)
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Audiotrack,
                contentDescription = stringResource(R.string.default_audio_artwork_description),
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(96.dp)
            )
        }
    }
}
