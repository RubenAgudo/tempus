package com.eddyizm.tempus.upnp

import android.os.Bundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock

class UpnpMimeTypeTest {

    private fun extras(
        suffix: String? = null,
        contentType: String? = null,
        path: String? = null,
        transcodedSuffix: String? = null,
        transcodedContentType: String? = null,
    ): Bundle = mock {
        on { getString("suffix") } doReturn suffix
        on { getString("contentType") } doReturn contentType
        on { getString("path") } doReturn path
        on { getString("transcodedSuffix") } doReturn transcodedSuffix
        on { getString("transcodedContentType") } doReturn transcodedContentType
    }

    @Test
    fun aTranscodeAskedForInTheUrlWins() {
        val flac = extras(suffix = "flac", path = "Artist/Album/01 track.flac", transcodedSuffix = "mp3")
        assertEquals("audio/mpeg", UpnpMimeType.forStream("mp3", flac))
        assertEquals("audio/ogg", UpnpMimeType.forStream("opus", flac))
        assertEquals("audio/aac", UpnpMimeType.forStream("aac", flac))
    }

    // An unknown transcode target is still not the original file.
    @Test
    fun anUnknownTranscodeLeavesTheTypeUnset() {
        assertNull(UpnpMimeType.forStream("wma", extras(suffix = "flac")))
    }

    // With format=raw the server's transcode fields describe a stream that is not sent.
    @Test
    fun rawStreamsTheOriginalFileEvenWhenTheServerFillsTranscodeFields() {
        val flac = extras(
            suffix = "flac",
            contentType = "audio/flac",
            path = "Artist/Album/01 track.flac",
            transcodedSuffix = "mp3",
            transcodedContentType = "audio/mpeg",
        )
        assertEquals("audio/flac", UpnpMimeType.forStream("raw", flac))
    }

    // An opus download of a FLAC file has its suffix rewritten, the path keeps flac.
    @Test
    fun aTranscodedDownloadStreamsAsTheServerFile() {
        val download = extras(suffix = "opus", contentType = "audio/opus", path = "Artist/Album/01 track.flac")
        assertEquals("audio/flac", UpnpMimeType.forStream("raw", download))
    }

    @Test
    fun withoutAFormatTheServerPicksAndItsTranscodeFieldsApply() {
        val flac = extras(suffix = "flac", path = "a/b.flac", transcodedSuffix = "mp3")
        assertEquals("audio/mpeg", UpnpMimeType.forStream(null, flac))
        assertEquals("audio/flac", UpnpMimeType.forStream(null, extras(suffix = "flac", path = "a/b.flac")))
    }

    // Some servers report audio/x-flac or audio/mp3 instead of the short list renderers match.
    @Test
    fun theSuffixBeatsTheServersContentType() {
        assertEquals("audio/flac", UpnpMimeType.forStream("raw", extras(suffix = "flac", contentType = "audio/x-flac")))
        assertEquals("audio/mpeg", UpnpMimeType.forStream("raw", extras(suffix = "mp3", contentType = "audio/ogg")))
    }

    @Test
    fun nothingKnownLeavesTheWildcardToTheCaller() {
        assertNull(UpnpMimeType.forStream("raw", null))
        assertNull(UpnpMimeType.forStream("raw", extras()))
    }

    @Test
    fun theTypeFallsBackToTheServersContentType() {
        assertEquals("audio/mpeg", UpnpMimeType.forStream("raw", extras(contentType = "audio/mpeg")))
    }

    @Test
    fun theServersTypeAliasesAndParametersAreNormalized() {
        assertEquals("audio/flac", UpnpMimeType.forStream("raw", extras(contentType = "audio/x-flac")))
        assertEquals("audio/mpeg", UpnpMimeType.forStream("raw", extras(contentType = "audio/mp3; charset=binary")))
    }

    @Test
    fun containerSuffixesAreNamed() {
        assertEquals("audio/mp4", UpnpMimeType.forSuffix("m4a"))
        assertEquals("audio/ogg", UpnpMimeType.forSuffix("ogg"))
        assertEquals("audio/wav", UpnpMimeType.forSuffix("wav"))
        assertEquals("audio/webm", UpnpMimeType.forSuffix("webm"))
        assertNull(UpnpMimeType.forSuffix(null))
        assertNull(UpnpMimeType.forSuffix(""))
    }
}
