package pastimegames.mykidsjukebox.data.library

import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.fakes.RoboCursor
import pastimegames.mykidsjukebox.storage.isHiddenDirectory

@RunWith(RobolectricTestRunner::class)
class LibraryScannerTest {
    @Test
    fun only_directories_with_a_leading_dot_are_hidden() {
        val directory = DocumentsContract.Document.MIME_TYPE_DIR
        assertTrue(isHiddenDirectory(".cache", directory))
        assertTrue(isHiddenDirectory("..backup", directory))
        assertFalse(isHiddenDirectory("Album.1", directory))
        assertFalse(isHiddenDirectory(null, directory))
        assertFalse(isHiddenDirectory(".track.mp3", "audio/mpeg"))
    }

    @Test
    fun audio_shell_items_are_enriched_with_matching_jpg() {
        val shells = listOf(
            FolderGridItem(
                name = "StoryA",
                targetUri = Uri.parse("content://audio/storyA"),
                artworkUri = null,
                artworkIsLoading = true,
                kind = LibraryItemKind.Audio
            ),
            FolderGridItem(
                name = "StoryB",
                targetUri = Uri.parse("content://audio/storyB"),
                artworkUri = null,
                artworkIsLoading = true,
                kind = LibraryItemKind.Audio
            )
        )

        val updates = buildAudioArtworkUpdates(
            audioShellItems = shells,
            siblingImagesByLowerName = mapOf(
                "storya.jpg" to Uri.parse("content://art/storyA")
            )
        )

        assertEquals(Uri.parse("content://art/storyA"), updates[0].artworkUri)
        assertFalse(updates[0].artworkIsLoading)
        assertNull(updates[1].artworkUri)
        assertFalse(updates[1].artworkIsLoading)
    }

    @Test
    fun track_images_are_case_insensitive_and_have_stable_priority() {
        val shell = FolderGridItem("Story.01", Uri.parse("content://audio/1"), null, true, LibraryItemKind.Audio)
        val images = listOf("WEBP", "Png", "JPEG", "JPG").map { "Story.01.$it" }
        val siblings = mutableMapOf<String, Uri>()
        for (name in images) {
            assertTrue(name.hasTrackImageExtension())
            val uri = Uri.parse("content://images/$name")
            siblings[name.lowercase()] = uri
            val track = buildAudioArtworkUpdates(listOf(shell), siblings).single()
            assertEquals(uri, track.artworkUri)
        }
        assertFalse("track.mp3".hasTrackImageExtension())
        assertFalse("track.jpg.bak".hasTrackImageExtension())
    }

    @Test
    fun general_images_are_kept_separate_from_track_images() {
        val shell = FolderGridItem("Story", Uri.parse("content://audio/1"), null, true, LibraryItemKind.Audio)
        val cover = Uri.parse("content://images/cover")
        val artwork = Uri.parse("content://images/artwork")
        val siblings = mutableMapOf("artwork.jpg" to artwork)
        assertEquals(artwork, buildAudioArtworkUpdates(listOf(shell), siblings).single().generalArtworkUri)
        siblings["cover.webp"] = cover
        val track = buildAudioArtworkUpdates(listOf(shell), siblings).single()
        assertNull(track.artworkUri)
        assertEquals(cover, track.generalArtworkUri)
        assertEquals(shell.targetUri, track.embeddedArtworkAudioUri)
    }

    @Test
    fun folders_and_incomplete_audio_items_never_request_embedded_artwork() {
        val folder = FolderGridItem("Folder", Uri.parse("content://folder/1"), null, false, LibraryItemKind.Folder)
        assertNull(folder.embeddedArtworkAudioUri)
        assertNull(folder.copy(artworkUri = Uri.parse("content://images/cover")).embeddedArtworkAudioUri)
        assertNull(folder.copy(kind = LibraryItemKind.Audio, artworkIsLoading = true).embeddedArtworkAudioUri)
    }

    @Test
    fun scan_pairs_late_images_with_the_grid_and_queue_and_keeps_folders_file_only() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val tree = Uri.parse("content://library/tree/root")
        fun document(id: String) = DocumentsContract.buildDocumentUriUsingTree(tree, id)
        fun children(id: String, vararg rows: Array<String>) {
            val cursor = RoboCursor().apply {
                setColumnNames(listOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE))
                setResults(rows)
            }
            shadowOf(context.contentResolver).setCursor(
                DocumentsContract.buildChildDocumentsUriUsingTree(tree, id),
                cursor
            )
        }

        children(
            "root",
            arrayOf("mp3", "Story.mp3", "audio/mpeg"),
            arrayOf("folder", "Album", Document.MIME_TYPE_DIR),
            arrayOf("image", "STORY.pNg", "image/png"),
            arrayOf("general", "Artwork.WEBP", "image/webp")
        )
        children(
            "folder",
            arrayOf("child", "Child.mp3", "audio/mpeg"),
            arrayOf("other", "cover.png", "image/png")
        )

        val scanner = LibraryScanner()
        val root = DocumentFile.fromSingleUri(context, document("root"))!!
        val events = scanner.scanFolderItemsIncremental(context, root, batchSize = 1).toList()
        val complete = events.last() as LibraryScanner.ScanEvent.Complete
        val card = events.filterIsInstance<LibraryScanner.ScanEvent.ItemsUpdated>().single().items.single()
        assertEquals(document("image"), card.artworkUri)
        assertEquals(document("general"), card.generalArtworkUri)
        assertEquals(card, complete.sortedAudioItems.single())

        val folder = events.filterIsInstance<LibraryScanner.ScanEvent.Batch>().flatMap { it.items }
            .single { it.kind == LibraryItemKind.Folder }
        val resolved = scanner.resolveFolderItem(context, folder, complete.quickScanResult)
        assertEquals(1, resolved.audioFileCount)
        assertNull(resolved.artworkUri)
        assertNull(resolved.embeddedArtworkAudioUri)
    }
}
