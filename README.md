# MKV Extractor (Android)

[⬇️ Download latest APK](https://github.com/omidksm/MKVExtractor/releases/latest/download/app-debug.apk)

A free, open-source Android app that extracts audio, subtitle and video streams from MKV files — the mobile equivalent of MKVToolNix.

## Features

- 📂 Pick any MKV file from device storage
- 🔍 Automatically scans and lists all streams (video / audio / subtitle) with codec, language and title
- 📊 Shows a summary line: *N audio · N subtitle · N video streams*
- ✅ Tick any combination of streams and extract exactly what you need:
  - **Audio only** (one or more) → each saved as a separate `.mka` file
  - **Subtitle only** → `.srt` / `.ass` / `.sup` depending on the codec
  - **Video ticked** (with optional audio/subtitles) → one combined `.mkv` containing only the ticked streams
- 💾 Output saved to `Downloads/MKVExtractor`
- ⚡ Zero quality loss — everything is stream-copied, never re-encoded
- 🛑 Cancel button that stops the job mid-way
- 🧯 Built-in crash logger: if anything goes wrong, the exact error is shown at the top of the screen on the next launch
- 🌙 Dark-mode friendly UI (theme-aware colors)

## Supported codecs

Works with virtually every codec inside an MKV container:

| Category | Codecs |
|---|---|
| Video | H.264/AVC, **H.265/HEVC (x265)**, VP9, AV1, MPEG-2/4, VP8 — **including 10-bit (Hi10P) profiles** |
| Audio | AAC, MP3, AC3/E-AC3, DTS, FLAC, Opus, Vorbis, TrueHD |
| Subtitles | SRT (SubRip), ASS/SSA, PGS (sup), VobSub |

> 10-bit HEVC/H.264 and all audio codecs are handled by **stream copy** — the bitstream is never touched, so 10-bit depth is preserved exactly.

## Tech notes

- Built with **FFmpegKit** (maintained fork `dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.7`) + `smart-exception-java` / `smart-exception-common`
- Files are copied to app storage first (ffmpeg needs a real path), then extracted, then saved to public Downloads via MediaStore
- Minimum Android 8.0 (API 26); targets Android 15 (API 35)

## Build it yourself

This repo contains a GitHub Actions workflow (`.github/workflows/build.yml`) that builds a debug APK automatically on every push.

1. Push / upload the files
2. Open the **Actions** tab → wait for **Build APK** to finish
3. Download `MKVExtractor-APK` from **Artifacts**
4. Install `app-debug.apk` on your phone (allow "install unknown apps")

## Project structure

```
app/src/main/java/com/mkvextractor/app/
├── MainActivity.kt   → UI, file picking, extraction logic
├── MkvParser.kt      → ffprobe stream scanning + ffmpeg command builder
├── Track.kt          → data model for one stream
└── TrackAdapter.kt   → RecyclerView adapter for the stream list
```

## 💖 Donate

If this app helped you, donations are appreciated:

- **Gram (TON):** `UQDhL4CpJILbzD3_3IA9Ssvohqr2sR-GHcSJNV8VfE_Q9moX`

⚠️ Send only TON / Gram network tokens to this address (TON, Gram, USDT-TON, ...).

## License

Free to use and modify for any purpose (LGPL — see ffmpeg-kit license).
