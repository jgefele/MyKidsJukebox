package pastimegames.mykidsjukebox.features.playerview

import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import pastimegames.mykidsjukebox.data.library.artworkCandidates

private const val GENERAL_ARTWORK = "general_artwork"

internal fun PlayerQueueItem.sessionMetadata(): MediaMetadata = MediaMetadata.Builder()
    .setTitle(title)
    .setArtworkUri(artworkUri ?: generalArtworkUri)
    .setExtras(Bundle().apply {
        if (generalArtworkUri != artworkUri) putString(GENERAL_ARTWORK, generalArtworkUri?.toString())
    })
    .build()

// Media3 supplies the playing MP3's embedded bytes and normally prefers them to any URI.
@OptIn(UnstableApi::class)
internal class SessionArtworkLoader(private val delegate: BitmapLoader) : BitmapLoader by delegate {
    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        val general = metadata.extras?.getString(GENERAL_ARTWORK)?.let(Uri::parse)
        val requests = artworkCandidates<() -> ListenableFuture<Bitmap>>(
            trackUri = metadata.artworkUri?.takeUnless { it == general },
            embedded = metadata.artworkData?.let { data -> { delegate.decodeBitmap(data) } },
            generalUri = general
        ) { uri -> { delegate.loadBitmap(uri) } }

        val first = requests.firstOrNull() ?: return null
        return requests.drop(1).fold(first()) { previous, next ->
            Futures.catchingAsync(previous, Exception::class.java, { next() }, MoreExecutors.directExecutor())
        }
    }
}
