package com.mkvextractor.app

data class Track(
    val index: Int,          // ffmpeg stream index (0-based)
    val type: String,        // "video" | "audio" | "subtitle"
    val codec: String,
    val language: String,
    val title: String,
    var selected: Boolean = false
)
