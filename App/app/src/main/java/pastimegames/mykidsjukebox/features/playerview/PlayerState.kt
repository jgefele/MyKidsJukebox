package pastimegames.mykidsjukebox.features.playerview

data class PlayerState(
    val currentItem: PlayerQueueItem?,
    val upcomingItems: List<PlayerQueueItem>,
    val isPlaying: Boolean,
    val durationMs: Long,
    val positionMs: Long
) {
    val remainingMs: Long
        get() = (durationMs - positionMs).coerceAtLeast(0L)

    val progress: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}
