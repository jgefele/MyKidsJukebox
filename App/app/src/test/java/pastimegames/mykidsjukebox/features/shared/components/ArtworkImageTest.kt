package pastimegames.mykidsjukebox.features.shared.components

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import coil.ImageLoader
import coil.request.ErrorResult
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ArtworkRetriever::class])
class ArtworkImageTest {
    private val context = RuntimeEnvironment.getApplication()
    private val audio = Uri.parse("content://library/track.mp3")
    private val file = Uri.parse("content://library/track.png")
    private val general = Uri.parse("content://library/cover.jpg")

    @Test
    fun only_audio_requests_include_embedded_and_general_artwork() {
        val track = artworkRequests(context, file, audio, general)
        assertEquals(3, track.size)
        assertEquals(file, track.first().data)
        assertEquals("embedded-artwork:$audio", track[1].memoryCacheKey?.key)
        assertEquals(general, track.last().data)
        assertEquals(2, artworkRequests(context, general, audio, general).size)
        assertEquals(general, artworkRequests(context, general, null, null).single().data)
        assertTrue(artworkRequests(context, null, null, general).isEmpty())
    }

    @Test
    fun coil_reads_the_picture_on_demand_and_releases_the_retriever_even_without_a_cover() = runBlocking {
        val loader = ImageLoader.Builder(context).dispatcher(Dispatchers.Unconfined).build()
        try {
            val requests = artworkRequests(context, null, audio, general)
            assertNull(ArtworkRetriever.opened)
            val result = loader.execute(requests.first())
            assertTrue(result.toString(), result is SuccessResult)
            assertEquals(audio, ArtworkRetriever.opened)
            assertEquals(1, ArtworkRetriever.released)

            val missing = Uri.parse("content://library/empty.mp3")
            val empty = artworkRequests(context, null, missing, general)
            assertTrue(loader.execute(empty.first()) is ErrorResult)
            assertEquals(general, empty.last().data)
            assertEquals(2, ArtworkRetriever.released)
        } finally {
            loader.shutdown()
        }
    }
}

@Implements(MediaMetadataRetriever::class)
class ArtworkRetriever {
    companion object {
        var opened: Uri? = null
        var released = 0
    }

    @Implementation
    fun setDataSource(context: Context, uri: Uri) {
        opened = uri
    }

    @Implementation
    fun getEmbeddedPicture(): ByteArray? {
        if (opened?.lastPathSegment != "track.mp3") return null
        // Single-pixel PNG.
        return Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
        )
    }

    @Implementation
    fun release() {
        released++
    }
}
