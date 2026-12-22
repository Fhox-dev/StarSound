package com.metrolist.music.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtistProfileEditorialTest {
    private fun parse(json: String) = artistProfileEditorial(Json.parseToJsonElement(json).jsonObject)

    @Test
    fun stillDoesNotRequirePlayableVideo() {
        val profile = parse("""{
            "editorialVideo": {
                "motionArtistSquare1x1": {"previewFrame":{"url":"https://is1.mzstatic.com/image/{w}x{h}{c}.{f}"}}
            }
        }""")
        assertEquals("https://is1.mzstatic.com/image/1200x1200bb.jpg", profile?.squarePreviewUrl)
        assertNull(profile?.logoUrl)
    }

    @Test
    fun preservesLogoAspectAndOverridesFixedJpegForTransparency() {
        val profile = parse("""{
            "editorialArtwork": {
                "musicContentColorLogoTrimmed": {
                    "url":"https://is2.mzstatic.com/logo/{w}x{h}bb.jpg", "width": 1600, "height": 500
                }
            }
        }""")
        assertEquals("https://is2.mzstatic.com/logo/900x281bb.webp", profile?.logoUrl)
        assertEquals(3.2f, requireNotNull(profile).logoAspect, 0.001f)
        assertNull(profile.squarePreviewUrl)
    }

    @Test
    fun usesWidePreviewWhenSquareIsMissing() {
        val profile = parse("""{
            "editorialVideo": {
                "motionArtistFullscreen16x9": {"previewFrame":{"url":"https://is1.mzstatic.com/wide/{w}x{h}bb.{f}"}}
            }
        }""")
        assertEquals("https://is1.mzstatic.com/wide/1200x1200bb.jpg", profile?.widePreviewUrl)
        assertNull(profile?.squarePreviewUrl)
    }

    @Test
    fun noUsableArtworkKeepsYoutubePhotoAndText() {
        assertNull(parse("{}"))
        assertNull(parse("""{"editorialArtwork":{"musicContentColorLogoTrimmed":{"url":"https://other.invalid/.mzstatic.com/logo.jpg"}}}"""))
    }
}
