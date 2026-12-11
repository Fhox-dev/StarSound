package com.metrolist.innertube.models.response

import com.metrolist.innertube.models.MediaInfo
import com.metrolist.innertube.models.ReturnYouTubeDislikeResponse

internal fun NextResponse.toMediaInfo(
    videoId: String,
    dislikeResponse: ReturnYouTubeDislikeResponse,
): MediaInfo {
    val baseForInfo =
        contents?.twoColumnWatchNextResults
            ?.results
            ?.results
            ?.content
            ?.find { it?.videoSecondaryInfoRenderer != null }
            ?.videoSecondaryInfoRenderer

    val baseForTitle =
        contents?.twoColumnWatchNextResults
            ?.results
            ?.results
            ?.content
            ?.find { it?.videoPrimaryInfoRenderer != null }
            ?.videoPrimaryInfoRenderer

    return MediaInfo(
        videoId = videoId,
        title = baseForTitle?.title?.runs?.firstOrNull()?.text,
        author = baseForInfo
            ?.owner
            ?.videoOwnerRenderer
            ?.title
            ?.runs
            ?.firstOrNull()
            ?.text,
        authorId = baseForInfo
            ?.owner
            ?.videoOwnerRenderer
            ?.navigationEndpoint
            ?.browseEndpoint
            ?.browseId,
        authorThumbnail = baseForInfo
            ?.owner
            ?.videoOwnerRenderer
            ?.thumbnail
            ?.thumbnails
            ?.find { it.height == 48 }
            ?.url
            ?.replace("s48", "s960"),
        description = baseForInfo?.attributedDescription?.content,
        subscribers = baseForInfo
            ?.owner
            ?.videoOwnerRenderer
            ?.subscriberCountText
            ?.simpleText
            ?.split(" ")
            ?.firstOrNull(),
        uploadDate = baseForTitle?.dateText?.simpleText,
        viewCount = dislikeResponse.viewCount,
        like = dislikeResponse.likes,
        dislike = dislikeResponse.dislikes,
    )
}
