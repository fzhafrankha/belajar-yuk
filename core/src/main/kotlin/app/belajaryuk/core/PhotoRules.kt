package app.belajaryuk.core

data class PhotoSize(val width: Int, val height: Int)

/** Scales a photo down so its longest side is at most [maxEdge], keeping the ratio; never scales up. */
fun fitWithin(width: Int, height: Int, maxEdge: Int): PhotoSize {
    if (width <= 0 || height <= 0) return PhotoSize(0, 0)
    val longest = maxOf(width, height)
    if (longest <= maxEdge) return PhotoSize(width, height)
    val ratio = maxEdge.toDouble() / longest
    return PhotoSize(
        Math.round(width * ratio).toInt().coerceAtLeast(1),
        Math.round(height * ratio).toInt().coerceAtLeast(1),
    )
}

/** File name for a photo waiting to be sent: the capture time in millis, with -1, -2... added when [taken]. */
fun pendingPhotoName(takenAtMillis: Long, taken: Set<String>): String {
    val first = "$takenAtMillis.jpg"
    if (first !in taken) return first
    var n = 1
    while ("$takenAtMillis-$n.jpg" in taken) n++
    return "$takenAtMillis-$n.jpg"
}

/** The power-of-two decode sample that brings the longest side to at most [maxEdge], so a huge picture never fills memory. */
fun sampleSizeFor(width: Int, height: Int, maxEdge: Int): Int {
    val longest = maxOf(width, height)
    var sample = 1
    while (longest / sample > maxEdge) sample *= 2
    return sample
}
