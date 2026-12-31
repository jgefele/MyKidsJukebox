package pastimegames.mykidsjukebox.data.library

import android.net.Uri

// Build lazy requests for the UI and Media3 in the same order. No image is read here.
internal fun <T : Any> artworkCandidates(
    trackUri: Uri?,
    embedded: T?,
    generalUri: Uri?,
    file: (Uri) -> T
): List<T> = buildList {
    trackUri?.let { add(file(it)) }
    embedded?.let { add(it) }
    if (generalUri != null && generalUri != trackUri) add(file(generalUri))
}
