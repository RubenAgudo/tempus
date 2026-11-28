package com.eddyizm.tempus.upnp

import android.os.Bundle
import com.eddyizm.tempus.util.MusicUtil

/**
 * The type declared for the stream in a DIDL-Lite res.
 *
 * Some renderers refuse the wildcard with UPnP error 714 (Sonos) or drop the item's metadata
 * (Yamaha), so a known type is preferred. Null when nothing is known.
 */
internal object UpnpMimeType {

    /** [format] is the stream URL's format parameter, null when the URL has none and the server picks. */
    fun forStream(format: String?, extras: Bundle?): String? {
        if (!format.isNullOrEmpty() && !format.equals("raw", ignoreCase = true)) {
            // An unknown transcode is still not the original file.
            return forSuffix(format)
        }

        if (format == null) {
            // The server picks a transcode, so its own fields describe what is sent.
            forSuffix(extras?.getString("transcodedSuffix"))?.let { return it }
            audioType(extras?.getString("transcodedContentType"))?.let { return it }
        }

        // A transcoded download rewrites suffix and content type; the path still names the server file.
        forSuffix(MusicUtil.sourceSuffix(extras))?.let { return it }
        return audioType(extras?.getString("contentType"))
    }

    fun forSuffix(suffix: String?): String? {
        if (suffix.isNullOrEmpty()) return null
        // Opus is streamed in Ogg.
        if (suffix.equals("opus", ignoreCase = true)) return "audio/ogg"
        return MusicUtil.audioMimeTypeForFormat(suffix) ?: when (suffix.lowercase()) {
            "m4a", "m4b", "mp4" -> "audio/mp4"
            "ogg", "oga" -> "audio/ogg"
            "wav" -> "audio/wav"
            "webm" -> "audio/webm"
            else -> null
        }
    }

    private fun audioType(contentType: String?): String? {
        val type = contentType?.substringBefore(';')?.trim()
            ?.takeIf { it.startsWith("audio/", ignoreCase = true) } ?: return null
        // Servers write audio/x-flac and audio/mp3; renderers match the short list.
        return when (type.lowercase()) {
            "audio/x-flac" -> "audio/flac"
            "audio/mp3", "audio/x-mp3", "audio/x-mpeg" -> "audio/mpeg"
            "audio/x-m4a" -> "audio/mp4"
            "audio/x-ogg" -> "audio/ogg"
            "audio/x-wav" -> "audio/wav"
            else -> type
        }
    }
}
