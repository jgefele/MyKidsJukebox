package pastimegames.mykidsjukebox.features.playerview

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@OptIn(UnstableApi::class)
class SessionArtworkLoaderTest {
    private val file = Uri.parse("content://library/track.webp")
    private val general = Uri.parse("content://library/cover.png")
    private val item = PlayerQueueItem("Track", Uri.parse("content://library/track.mp3"), file, general)
    private val calls = mutableListOf<String>()
    private val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private val loader = SessionArtworkLoader(object : BitmapLoader {
        override fun supportsMimeType(mimeType: String) = true

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            calls.add(uri.toString())
            if (uri.lastPathSegment == "bad.jpg") return Futures.immediateFailedFuture(IOException())
            return Futures.immediateFuture(bitmap)
        }

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
            calls.add("embedded")
            return Futures.immediateFuture(bitmap)
        }
    })

    private fun withPicture(track: PlayerQueueItem) = track.sessionMetadata().buildUpon()
        .setArtworkData(byteArrayOf(1), MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        .build()

    @Test
    fun queue_command_preserves_track_and_general_images() {
        val next = PlayerQueueItem("Next", Uri.parse("content://library/next.mp3"), null, general)
        val payload = QueueCommandPayload(listOf(item, next), 0, 5)
        assertEquals(payload, payload.toBundle().toQueueCommandPayloadOrNull())
    }

    @Test
    fun separate_file_prevents_decoding_embedded_bytes() {
        loader.loadBitmapFromMetadata(withPicture(item))!!.get()
        assertEquals(listOf(file.toString()), calls)
    }

    @Test
    fun unreadable_file_falls_back_to_embedded_before_general() {
        val broken = Uri.parse("content://library/bad.jpg")
        loader.loadBitmapFromMetadata(withPicture(item.copy(artworkUri = broken)))!!.get()
        assertEquals(listOf(broken.toString(), "embedded"), calls)
    }

    @Test
    fun general_image_is_only_used_without_track_art() {
        val track = item.copy(artworkUri = null)
        loader.loadBitmapFromMetadata(withPicture(track))!!.get()
        loader.loadBitmapFromMetadata(track.sessionMetadata())!!.get()
        assertNull(loader.loadBitmapFromMetadata(track.copy(generalArtworkUri = null).sessionMetadata()))
        assertEquals(listOf("embedded", general.toString()), calls)
    }
}
