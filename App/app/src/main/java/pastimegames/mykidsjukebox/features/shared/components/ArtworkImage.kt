package pastimegames.mykidsjukebox.features.shared.components

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.ImageRequest
import okio.Buffer
import pastimegames.mykidsjukebox.data.library.artworkCandidates
import java.io.IOException

@Composable
internal fun ArtworkImage(
    artworkUri: Uri?,
    audioUri: Uri?,
    generalArtworkUri: Uri?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    placeholder: @Composable (loading: Boolean) -> Unit
) {
    val context = LocalContext.current
    key(artworkUri, audioUri, generalArtworkUri) {
        val requests = remember(context) {
            artworkRequests(context, artworkUri, audioUri, generalArtworkUri)
        }
        var index by remember { mutableIntStateOf(0) }
        var loaded by remember { mutableStateOf(false) }
        val request = requests.getOrNull(index)

        Box(modifier) {
            if (!loaded) placeholder(request != null)
            if (request != null) {
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize(),
                    onSuccess = { loaded = true },
                    onError = { index++ }
                )
            }
        }
    }
}

// Building a request does no I/O. Only submit the next one if the previous source failed.
internal fun artworkRequests(
    context: Context,
    artworkUri: Uri?,
    audioUri: Uri?,
    generalArtworkUri: Uri?
): List<ImageRequest> = artworkCandidates(
    trackUri = artworkUri,
    embedded = audioUri?.let { embeddedArtworkRequest(context, it) },
    generalUri = generalArtworkUri.takeIf { audioUri != null }
) { uri ->
    ImageRequest.Builder(context).data(uri).crossfade(300).build()
}

private fun embeddedArtworkRequest(context: Context, audioUri: Uri): ImageRequest {
    // Coil runs the fetcher off the main thread and downsamples the picture to the view size.
    return ImageRequest.Builder(context)
        .data(EmbeddedArtwork(audioUri))
        .crossfade(300)
        .memoryCacheKey("embedded-artwork:$audioUri")
        .fetcherFactory<EmbeddedArtwork> { data, options, _ ->
            Fetcher {
                val retriever = MediaMetadataRetriever()
                val picture = try {
                    retriever.setDataSource(options.context, data.audioUri)
                    retriever.embeddedPicture ?: throw IOException("No embedded artwork")
                } finally {
                    retriever.release()
                }
                SourceResult(
                    source = ImageSource(Buffer().write(picture), options.context),
                    mimeType = null,
                    dataSource = DataSource.DISK
                )
            }
        }
        .build()
}

private data class EmbeddedArtwork(val audioUri: Uri)
