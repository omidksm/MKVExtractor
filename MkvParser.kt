package com.mkvextractor.app

import com.arthenica.ffmpegkit.FFprobeKit
import org.json.JSONObject

object MkvParser {

    /**
     * Runs ffprobe directly with JSON output and parses the streams.
     * Returns only audio / subtitle / video tracks that can be extracted.
     */
    fun probe(path: String): List<Track> {
        val session = FFprobeKit.executeWithArguments(
            arrayOf("-v", "quiet", "-print_format", "json", "-show_streams", path)
        )
        val out: String = session.output ?: return emptyList()

        return try {
            val json = JSONObject(out)
            val streams = json.optJSONArray("streams") ?: return emptyList()
            val result = mutableListOf<Track>()

            for (i in 0 until streams.length()) {
                val s = streams.optJSONObject(i) ?: continue
                val index = s.optInt("index", i)
                val codec = s.optString("codec_name", "unknown")
                val type = s.optString("codec_type", "")
                if (type != "video" && type != "audio" && type != "subtitle") continue

                // Tags may live at stream level or inside disposition
                var lang = ""
                var title = ""
                val tags = s.optJSONObject("tags")
                if (tags != null) {
                    lang = tags.optString("language", "")
                    title = tags.optString("title", "")
                }
                if (lang.isBlank()) {
                    val disp = s.optJSONObject("disposition")
                    if (disp != null) lang = disp.optString("language", "")
                }

                result.add(
                    Track(
                        index = index,
                        type = type,
                        codec = codec,
                        language = lang,
                        title = title
                    )
                )
            }
            result
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Returns the output file extension for a given track. */
    fun outputExtension(track: Track): String = when (track.type) {
        "audio"    -> "mka"
        "subtitle" -> when (track.codec) {
            "subrip"                              -> "srt"
            "ass", "ssa"                          -> "ass"
            "hdmv_pgs_subtitle", "pgssub"         -> "sup"
            "dvd_subtitle"                        -> "sub"
            else                                  -> "srt"
        }
        else       -> "mkv"
    }

    /**
     * Builds the full ffmpeg argument list for extracting one track.
     *  - audio    : stream copy, no re-encode
     *  - video    : stream copy into a video-only mkv
     *  - subtitle : stream copy when possible (srt/ass/sup), otherwise re-encode to srt
     */
    fun buildExtractArgs(path: String, track: Track, outputPath: String): Array<String> {
        val args = mutableListOf("-y", "-i", path, "-map", "0:${track.index}")

        when (track.type) {
            "audio", "video" -> {
                // stream copy, drop everything else
                args.add("-c")
                args.add("copy")
            }
            "subtitle" -> {
                val ext = outputExtension(track)
                if (ext == "srt" && track.codec != "subrip") {
                    // non-text subtitle that can't be copied to srt: re-encode as text
                    args.add("-c:s")
                    args.add("srt")
                } else {
                    args.add("-c:s")
                    args.add("copy")
                }
            }
        }

        args.add(outputPath)
        return args.toTypedArray()
    }
}
