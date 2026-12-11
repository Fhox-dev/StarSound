package com.metrolist.innertube.models.response

import com.metrolist.innertube.models.BrowseEndpoint
import com.metrolist.innertube.models.MediaInfo
import com.metrolist.innertube.models.NavigationEndpoint
import com.metrolist.innertube.models.ReturnYouTubeDislikeResponse
import com.metrolist.innertube.models.Thumbnail
import com.metrolist.innertube.models.YouTubeDataPage
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content as VideoContent
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoPrimaryInfoRenderer as PrimaryInfo
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoPrimaryInfoRenderer.DateText as UploadDateText
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoPrimaryInfoRenderer.Title as TrackTitle
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoPrimaryInfoRenderer.Title.Run as TrackTitleRun
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoSecondaryInfoRenderer as SecondaryInfo
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoSecondaryInfoRenderer.AttributedDescription
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoSecondaryInfoRenderer.Owner as VideoOwnerContainer
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoSecondaryInfoRenderer.Owner.VideoOwnerRenderer as VideoOwner
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoSecondaryInfoRenderer.Owner.VideoOwnerRenderer.SubscriberCountText
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoSecondaryInfoRenderer.Owner.VideoOwnerRenderer.Thumbnail as VideoOwnerThumbnail
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoSecondaryInfoRenderer.Owner.VideoOwnerRenderer.Title as ChannelTitle
import com.metrolist.innertube.models.YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results.Content.VideoSecondaryInfoRenderer.Owner.VideoOwnerRenderer.Title.Run as ChannelTitleRun
import kotlin.test.Test
import kotlin.test.assertEquals

class MediaInfoMapperTest {
    @Test
    fun mapsVideoAndChannelMetadataWithReturnYouTubeDislikeCounts() {
        val videoContent = VideoContent(
            videoPrimaryInfoRenderer = PrimaryInfo(
                title = TrackTitle(runs = listOf(TrackTitleRun("Track title"))),
                dateText = UploadDateText("2 years ago"),
            ),
            videoSecondaryInfoRenderer = SecondaryInfo(
                owner = VideoOwnerContainer(
                    videoOwnerRenderer = VideoOwner(
                        thumbnail = VideoOwnerThumbnail(
                            thumbnails = listOf(Thumbnail("https://example.com/avatar=s48", 48, 48)),
                        ),
                        subscriberCountText = SubscriberCountText("1.2M subscribers"),
                        title = ChannelTitle(runs = listOf(ChannelTitleRun("Channel name"))),
                        navigationEndpoint = NavigationEndpoint(
                            browseEndpoint = BrowseEndpoint(browseId = "UCchannel"),
                        ),
                    ),
                ),
                attributedDescription = AttributedDescription("Video description"),
            ),
        )
        val results = YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results.Results(
            content = listOf(videoContent),
        )
        val twoColumnResults = YouTubeDataPage.Contents.TwoColumnWatchNextResults.Results(
            results = results,
        )
        val nextResponse = NextResponse(
            contents = NextResponse.Contents(
                singleColumnMusicWatchNextResultsRenderer = null,
                twoColumnWatchNextResults = YouTubeDataPage.Contents.TwoColumnWatchNextResults(
                    results = twoColumnResults,
                ),
            ),
        )

        val actual = nextResponse.toMediaInfo(
            videoId = "video-id",
            dislikeResponse = ReturnYouTubeDislikeResponse(
                likes = 90,
                dislikes = 10,
                viewCount = 1_234L,
            ),
        )

        assertEquals(
            MediaInfo(
                videoId = "video-id",
                title = "Track title",
                author = "Channel name",
                authorId = "UCchannel",
                authorThumbnail = "https://example.com/avatar=s960",
                description = "Video description",
                uploadDate = "2 years ago",
                subscribers = "1.2M",
                viewCount = 1_234L,
                like = 90,
                dislike = 10,
            ),
            actual,
        )
    }

    @Test
    fun returnsSparseMediaInfoWhenVideoRenderersAreMissing() {
        assertEquals(
            MediaInfo(videoId = "video-id", viewCount = 42L, like = 3, dislike = 1),
            NextResponse().toMediaInfo(
                videoId = "video-id",
                dislikeResponse = ReturnYouTubeDislikeResponse(
                    viewCount = 42L,
                    likes = 3,
                    dislikes = 1,
                ),
            ),
        )
    }
}
