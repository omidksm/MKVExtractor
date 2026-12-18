package com.mkvextractor.app

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.ReturnCode
import com.google.android.material.button.MaterialButton
import com.google.android.material.textview.MaterialTextView
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var txtFileName: MaterialTextView
    private lateinit var txtTracksTitle: MaterialTextView
    private lateinit var recyclerTracks: RecyclerView
    private lateinit var txtStatus: MaterialTextView
    private lateinit var btnPick: MaterialButton
    private lateinit var btnExtract: MaterialButton
    private lateinit var btnCancel: MaterialButton

    private lateinit var adapter: TrackAdapter
    private val tracks = mutableListOf<Track>()
    private var pickedName: String = ""
    private var cachedFile: File? = null
    private var currentSession: FFmpegSession? = null
    @Volatile private var cancelled = false
    private var busy = false
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger()
        setContentView(R.layout.activity_main)

        txtFileName    = findViewById(R.id.txtFileName)
        txtTracksTitle = findViewById(R.id.txtTracksTitle)
        recyclerTracks = findViewById(R.id.recyclerTracks)
        txtStatus      = findViewById(R.id.txtStatus)
        btnPick        = findViewById(R.id.btnPick)
        btnExtract     = findViewById(R.id.btnExtract)
        btnCancel      = findViewById(R.id.btnCancel)

        adapter = TrackAdapter(tracks) { updateExtractButton() }
        recyclerTracks.layoutManager = LinearLayoutManager(this)
        recyclerTracks.adapter = adapter

        btnPick.setOnClickListener { pickMkv() }
        btnExtract.setOnClickListener { extractSelected() }
        btnCancel.setOnClickListener { cancelExtraction() }

        showLastCrashIfAny()
    }

    // ---------- crash logging ----------

    private fun crashLogFile(): File = File(getExternalFilesDir(null), "crash_log.txt")

    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                crashLogFile().writeText(sw.toString())
            } catch (_: Throwable) { }
            previous?.uncaughtException(t, e)
        }
    }

    /** If the app crashed last time, show the saved stack trace so the user can report it. */
    private fun showLastCrashIfAny() {
        try {
            val f = crashLogFile()
            if (f.exists() && f.length() > 0) {
                val text = f.readText().take(1200)
                txtStatus.visibility = View.VISIBLE
                txtStatus.text = "LAST CRASH:\n$text"
                txtFileName.text = txtFileName.text
            }
        } catch (_: Throwable) { }
    }

    // ---------- file picking ----------

    private fun pickMkv() {
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT)
            intent.addCategory(android.content.Intent.CATEGORY_OPENABLE)
            intent.type = "*/*"
            intent.putExtra(android.content.Intent.EXTRA_MIME_TYPES,
                arrayOf("video/x-matroska", "video/*"))
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_PICK)
        } catch (e: Throwable) {
            txtStatus.visibility = View.VISIBLE
            txtStatus.text = "PICK ERROR:\n${e.stackTraceToString().take(800)}"
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        try {
            if (requestCode == REQ_PICK && resultCode == RESULT_OK && data?.data != null) {
                pickedName = queryDisplayName(data.data!!)
                txtFileName.text = pickedName
                copyToCache(data.data!!)
            }
        } catch (e: Throwable) {
            txtStatus.visibility = View.VISIBLE
            txtStatus.text = "RESULT ERROR:\n${e.stackTraceToString().take(800)}"
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        var name = uri.lastPathSegment ?: "file.mkv"
        try {
            contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) name = c.getString(idx)
            }
        } catch (_: Exception) { }
        return name.replace(Regex("[/\\\\:*?\"<>|]"), "_")
    }

    /**
     * ffmpeg needs a real filesystem path; content:// URIs are copied
     * into the app cache first (only once per picked file).
     */
    private fun copyToCache(uri: Uri) {
        txtStatus.visibility = View.VISIBLE
        txtStatus.text = getString(R.string.copying)
        btnPick.isEnabled = false

        executor.execute {
            try {
                // use external app storage: internal cache is often too small for big MKVs
                val dst = File(getExternalFilesDir(null), "input_" + System.currentTimeMillis() + "_" + pickedName)
                if (!dst.exists() || dst.length() == 0L) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        dst.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                if (dst.length() == 0L) throw IllegalStateException("cached copy is empty: $dst")
                cachedFile = dst
                runOnUiThread {
                    txtStatus.visibility = View.GONE
                    btnPick.isEnabled = true
                    loadTracks()
                }
            } catch (e: Throwable) {
                runOnUiThread {
                    txtStatus.visibility = View.GONE
                    btnPick.isEnabled = true
                    txtStatus.visibility = View.VISIBLE
                    txtStatus.text = "CACHE ERROR:\n${e.stackTraceToString().take(800)}"
                }
            }
        }
    }

    // ---------- probing ----------

    private fun loadTracks() {
        val file = cachedFile ?: return
        executor.execute {
            val list: List<Track> = try {
                MkvParser.probe(file.absolutePath)
            } catch (e: Throwable) {
                runOnUiThread {
                    txtStatus.visibility = View.VISIBLE
                    txtStatus.text = "PROBE ERROR:\n${e.stackTraceToString().take(800)}"
                }
                emptyList()
            }
            runOnUiThread {
                tracks.clear()
                tracks.addAll(list)
                adapter.notifyDataSetChanged()
                val nAud = list.count { it.type == "audio" }
                val nSub = list.count { it.type == "subtitle" }
                val nVid = list.count { it.type == "video" }
                txtTracksTitle.text = getString(R.string.summary_format, nAud, nSub, nVid)
                txtTracksTitle.visibility = if (tracks.isNotEmpty()) View.VISIBLE else View.GONE
                recyclerTracks.visibility = if (tracks.isNotEmpty()) View.VISIBLE else View.GONE
                if (tracks.isEmpty()) {
                    Toast.makeText(this, R.string.error, Toast.LENGTH_SHORT).show()
                }
                updateExtractButton()
            }
        }
    }

    // ---------- extraction ----------

    private fun updateExtractButton() {
        btnExtract.isEnabled = cachedFile != null && tracks.any { it.selected }
    }

    private fun extractSelected() {
        if (busy) return
        val file = cachedFile ?: return
        val selAudio = tracks.filter { it.selected && it.type == "audio" }
        val selSubs = tracks.filter { it.selected && it.type == "subtitle" }
        val selVideo = tracks.filter { it.selected && it.type == "video" }
        if (selAudio.isEmpty() && selSubs.isEmpty() && selVideo.isEmpty()) {
            Toast.makeText(this, R.string.select_at_least_one, Toast.LENGTH_SHORT).show()
            return
        }
        val baseName = pickedName.substringBeforeLast('.')

        val tmpDir = File(getExternalFilesDir(null), "out")
        if (!tmpDir.exists()) tmpDir.mkdirs()

        setBusy(true)
        cancelled = false

        Thread {
            var ok = 0
            var fail = 0
            var lastError = ""
            try {
                // ---- CASE 1: only audio(s) and/or subtitle(s) ticked, no video ----
                // each selected stream is saved as its own file
                if (selVideo.isEmpty()) {
                    for (t in selAudio + selSubs) {
                        if (cancelled) break
                        val safeTitle = (t.title.ifBlank { t.language.ifBlank { "${t.type}_${t.index}" } })
                            .replace(Regex("[^A-Za-z0-9_\\-\\u0600-\\u06FF]"), "_")
                        val out = File(tmpDir, "${baseName}_${safeTitle}.${MkvParser.outputExtension(t)}")
                        if (out.exists()) out.delete()
                        val args = MkvParser.buildExtractArgs(file.absolutePath, t, out.absolutePath)
                        val session = FFmpegKit.executeWithArguments(args)
                        currentSession = session
                        if (ReturnCode.isSuccess(session.returnCode) && out.exists() && out.length() > 0) {
                            try { saveToDownloads(out); ok++ } catch (e: Exception) { fail++; lastError = e.message ?: "save failed" }
                        } else {
                            fail++
                            lastError = session.output?.takeLast(160) ?: ("code " + session.returnCode)
                        }
                        currentSession = null
                    }
                }
                // ---- CASE 2: video ticked (optionally with audio/subtitles) ----
                // build ONE mkv containing the video + the ticked audio/subtitle streams
                else {
                    val wanted = selVideo.map { it.index } +
                                 selAudio.map { it.index } +
                                 selSubs.map { it.index }
                    val mapArgs = mutableListOf<String>()
                    for (idx in wanted) { mapArgs.add("-map"); mapArgs.add("0:$idx") }

                    val out = File(tmpDir, "${baseName}_extracted.mkv")
                    if (out.exists()) out.delete()

                    val args = mutableListOf("-y", "-i", file.absolutePath)
                    args.addAll(mapArgs)
                    args.add("-c"); args.add("copy")
                    args.add(out.absolutePath)

                    val session = FFmpegKit.executeWithArguments(args.toTypedArray())
                    currentSession = session
                    if (ReturnCode.isSuccess(session.returnCode) && out.exists() && out.length() > 0) {
                        try { saveToDownloads(out); ok++ } catch (e: Exception) { fail++; lastError = e.message ?: "save failed" }
                    } else {
                        fail++
                        lastError = session.output?.takeLast(160) ?: ("code " + session.returnCode)
                    }
                    currentSession = null
                }
            } catch (e: Throwable) {
                fail++
                lastError = e.stackTraceToString().take(200)
            }
            val finalOk = ok; val finalFail = fail; val finalErr = lastError
            runOnUiThread {
                setBusy(false)
                txtStatus.visibility = View.VISIBLE
                txtStatus.text = when {
                    cancelled && finalOk > 0 -> getString(R.string.cancelled_partial) + " ($finalOk)"
                    cancelled -> getString(R.string.cancel)
                    finalFail == 0 -> getString(R.string.done) + " ($finalOk)"
                    finalOk > 0 -> getString(R.string.partial_done) + " ($finalOk/${finalOk + finalFail})"
                    else -> getString(R.string.error)
                }
                if (finalOk == 0 && !cancelled && finalErr.isNotBlank()) {
                    txtStatus.text = txtStatus.text.toString() + "\n" + finalErr
                }
                Toast.makeText(this, txtStatus.text, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    /** Copies a finished file into the public Downloads folder via MediaStore (API 29+) or direct path. */
    private fun saveToDownloads(src: File) {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, src.name)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, mimeFor(src.name))
            }
            val uri = contentResolver.insert(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            contentResolver.openOutputStream(uri)?.use { os ->
                src.inputStream().use { it.copyTo(os) }
            }
            src.delete()
        } else {
            @Suppress("DEPRECATION")
            val downloads = android.os.Environment
                .getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val outDir = File(downloads, "MKVExtractor")
            if (!outDir.exists()) outDir.mkdirs()
            src.copyTo(File(outDir, src.name), overwrite = true)
            src.delete()
        }
    }

    private fun mimeFor(name: String): String = when {
        name.endsWith(".srt") -> "application/x-subrip"
        name.endsWith(".ass") -> "text/x-ssa"
        name.endsWith(".sup") -> "application/octet-stream"
        name.endsWith(".mka") -> "audio/x-matroska"
        else -> "video/x-matroska"
    }

    private fun cancelExtraction() {
        cancelled = true
        currentSession?.let { FFmpegKit.cancel(it.sessionId) }
    }

    private fun setBusy(b: Boolean) {
        busy = b
        btnExtract.isEnabled = !b && tracks.any { it.selected }
        btnCancel.isEnabled = b
        btnPick.isEnabled = !b
        txtStatus.visibility = if (b) View.VISIBLE else View.GONE
        if (b) txtStatus.text = getString(R.string.extracting)
    }

    companion object {
        private const val REQ_PICK = 1001
    }
}
