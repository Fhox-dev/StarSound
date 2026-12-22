package com.metrolist.music.utils

/** Applies YouTube's existing size syntax to artwork URLs without platform APIs. */
fun String.resizeYouTubeArtworkUrl(
    width: Int? = null,
    height: Int? = null,
): String {
    if (width == null && height == null) return this
    "https://lh3\\.googleusercontent\\.com/.*=w(\\d+)-h(\\d+).*".toRegex()
        .matchEntire(this)?.groupValues?.let { group ->
            val (originalWidth, originalHeight) = group.drop(1).map { it.toInt() }
            var resizedWidth = width
            var resizedHeight = height
            if (resizedWidth != null && resizedHeight == null) {
                resizedHeight = (resizedWidth.toLong() * originalHeight / originalWidth.coerceAtLeast(1)).toInt().coerceAtLeast(1)
            }
            if (resizedWidth == null && resizedHeight != null) {
                resizedWidth = (resizedHeight.toLong() * originalWidth / originalHeight.coerceAtLeast(1)).toInt().coerceAtLeast(1)
            }
            return "${substringBefore("=w")}=w$resizedWidth-h$resizedHeight-p-l90-rj"
        }
    if (contains("lh3.googleusercontent.com") && !contains("=w")) {
        val resizedWidth = width ?: height!!
        val resizedHeight = height ?: width!!
        val base = if (contains("=s")) substringBefore("=s") else this
        return "$base=w$resizedWidth-h$resizedHeight-p-l90-rj"
    }
    if (contains("yt3.ggpht.com")) {
        val size = width ?: height ?: return this
        return if (contains("=s")) "${substringBefore("=s")}=s$size" else "$this=s$size"
    }
    // Videos do not always have maxresdefault artwork; preserve the URL supplied by YouTube.
    return this
}

private val sizedArtwork = Regex("""=w(\d+)-h(\d+)""")
private val squareArtwork = Regex("""=s(\d+)""")
private val appleArtwork = Regex("""/(\d+)x(\d+)(?=[a-z]*\.(?:png|webp|jpg))""")

/** Cap only resizable network thumbnails. Keep aspect ratios, URL suffixes and smaller originals. */
fun String.browsingThumbnail(maxSide: Int = 256): String {
    val google = startsWith("https://lh3.googleusercontent.com/") || startsWith("https://yt3.ggpht.com/")
    val apple = startsWith("https://") && substringAfter("https://").substringBefore('/').endsWith(".mzstatic.com")
    if (!google && !apple) return this
    val dimensions = (if (google) sizedArtwork else appleArtwork).find(this)
    if (dimensions == null) {
        if (!google) return this
        val size = squareArtwork.find(this) ?: return this
        if ((size.groupValues[1].toIntOrNull() ?: return this) <= maxSide) return this
        return replaceRange(size.range, "=s$maxSide")
    }
    val width = dimensions.groupValues[1].toIntOrNull() ?: return this
    val height = dimensions.groupValues[2].toIntOrNull() ?: return this
    val longest = maxOf(width, height)
    if (longest <= maxSide || minOf(width, height) <= 0) return this
    fun scaled(side: Int) = (side.toLong() * maxSide / longest).coerceAtLeast(1)
    val smaller = if (google) "=w${scaled(width)}-h${scaled(height)}" else "/${scaled(width)}x${scaled(height)}"
    return replaceRange(dimensions.range, smaller)
}
