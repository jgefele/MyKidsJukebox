package pastimegames.mykidsjukebox.data.library

import android.net.Uri

enum class LibraryItemKind {
    Folder,
    Audio
}

data class FolderGridItem(
    val name: String,
    val targetUri: Uri,
    val artworkUri: Uri?,
    val artworkIsLoading: Boolean = false,
    val kind: LibraryItemKind,
    val childFolderCount: Int? = null,
    val audioFileCount: Int? = null,
    val generalArtworkUri: Uri? = null
) {
    // Wait for the complete directory listing before looking inside any track.
    val embeddedArtworkAudioUri: Uri?
        get() = targetUri.takeIf { kind == LibraryItemKind.Audio && !artworkIsLoading }
}
