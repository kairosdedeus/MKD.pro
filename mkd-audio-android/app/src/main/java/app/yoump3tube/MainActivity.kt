package app.yoump3tube

import android.app.Activity
import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val downloadPercent = Regex("""\[download]\s+(\d+(?:\.\d+)?)%""")
    private val storagePermissionRequest = 1

    private lateinit var urlInput: EditText
    private lateinit var convertButton: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var playlistInput: EditText
    private lateinit var playlistButton: Button
    private lateinit var playlistStatus: TextView
    private var pendingConversionUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(createContentView())
        applyIncomingUrl(intent?.data)
    }

    override fun onNewIntent(intent: android.content.Intent?) {
        super.onNewIntent(intent)
        applyIncomingUrl(intent?.data)
    }

    @Deprecated("Required for Android 9 and earlier storage access")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != storagePermissionRequest) return

        val url = pendingConversionUrl ?: return
        pendingConversionUrl = null
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            convertVideo(url)
        } else {
            showStatus(getString(R.string.conversion_error), isError = true)
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun createContentView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(42), dp(24), dp(24))
            setBackgroundColor(getColor(R.color.navy_950))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }

        root.addView(text(getString(R.string.app_subtitle), 11f, R.color.gold_500, true))
        root.addView(text(getString(R.string.app_name), 30f, R.color.slate_100, true).apply {
            setPadding(0, dp(4), 0, dp(30))
        })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(getColor(R.color.navy_900))
        }

        card.addView(text("●  Ferramenta ativa neste dispositivo", 12f, R.color.green_300, true))
        card.addView(text(getString(R.string.converter_title), 24f, R.color.slate_100, true).apply {
            setPadding(0, dp(24), 0, dp(8))
        })
        card.addView(text(getString(R.string.converter_description), 14f, R.color.slate_400))
        card.addView(text(getString(R.string.link_label), 13f, R.color.slate_100, true).apply {
            setPadding(0, dp(24), 0, dp(8))
        })

        urlInput = EditText(this).apply {
            hint = getString(R.string.link_hint)
            setTextColor(getColor(R.color.slate_100))
            setHintTextColor(getColor(R.color.slate_400))
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(11, 19, 36))
        }
        card.addView(urlInput, matchWidth())

        convertButton = Button(this).apply {
            text = getString(R.string.convert_action)
            isAllCaps = false
            setTextColor(getColor(R.color.navy_950))
            setBackgroundColor(getColor(R.color.gold_500))
            setOnClickListener { startConversion() }
        }
        card.addView(convertButton, matchWidth(topMargin = dp(14)))

        progressBar = ProgressBar(this).apply {
            visibility = View.GONE
            isIndeterminate = true
        }
        card.addView(progressBar, wrapContent(topMargin = dp(18), gravity = Gravity.CENTER))

        statusText = text("", 13f, R.color.slate_400).apply {
            visibility = View.GONE
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        }
        card.addView(statusText, matchWidth())
        root.addView(card, matchWidth())
        root.addView(createPlaylistCard(), matchWidth(dp(16)))
        root.addView(text(getString(R.string.legal_notice), 12f, R.color.slate_400).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(22), dp(12), 0)
        })

        return scroll
    }

    private fun createPlaylistCard(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(getColor(R.color.navy_900))
        }
        card.addView(text(getString(R.string.playlist_title), 24f, R.color.slate_100, true))
        card.addView(text(getString(R.string.playlist_description), 14f, R.color.slate_400).apply {
            setPadding(0, dp(8), 0, 0)
        })
        card.addView(text(getString(R.string.playlist_link_label), 13f, R.color.slate_100, true).apply {
            setPadding(0, dp(24), 0, dp(8))
        })

        playlistInput = EditText(this).apply {
            hint = getString(R.string.playlist_link_hint)
            setTextColor(getColor(R.color.slate_100))
            setHintTextColor(getColor(R.color.slate_400))
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(11, 19, 36))
        }
        card.addView(playlistInput, matchWidth())

        playlistButton = Button(this).apply {
            text = getString(R.string.load_playlist)
            isAllCaps = false
            setTextColor(getColor(R.color.navy_950))
            setBackgroundColor(getColor(R.color.gold_500))
            setOnClickListener { loadPlaylist() }
        }
        card.addView(playlistButton, matchWidth(dp(14)))

        playlistStatus = text("", 13f, R.color.slate_400).apply {
            visibility = View.GONE
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        }
        card.addView(playlistStatus, matchWidth())
        return card
    }

    private fun startConversion() {
        val url = urlInput.text.toString().trim()
        if (!isSupportedYoutubeUrl(url)) {
            showStatus(getString(R.string.invalid_link), isError = true)
            return
        }

        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingConversionUrl = url
            requestPermissions(
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                storagePermissionRequest,
            )
            return
        }

        convertVideo(url)
    }

    private fun convertVideo(url: String) {
        setConverting(true)
        executor.execute {
            try {
                (application as YouMp3TubeApplication).ensureConverterInitialized()
                val outputPath = convertToMp3(url)
                runOnUiThread {
                    setConverting(false)
                    showStatus(getString(R.string.ready, outputPath), isError = false)
                }
            } catch (error: Throwable) {
                android.util.Log.e("YouMp3Tube", "Conversion failed", error)
                runOnUiThread {
                    setConverting(false)
                    showStatus(getString(R.string.conversion_error), isError = true)
                }
            }
        }
    }

    private fun loadPlaylist() {
        val url = playlistInput.text.toString().trim()
        if (!isPlaylistUrl(url)) {
            showPlaylistStatus(getString(R.string.invalid_playlist), isError = true)
            return
        }

        setPlaylistLoading(true)
        executor.execute {
            try {
                (application as YouMp3TubeApplication).ensureConverterInitialized()
                val tracks = fetchPlaylistTracks(url)
                runOnUiThread {
                    setPlaylistLoading(false)
                    if (tracks.isEmpty()) {
                        showPlaylistStatus(getString(R.string.empty_playlist), isError = true)
                    } else {
                        playlistStatus.visibility = View.GONE
                        PlaylistDialog(this, tracks, ::downloadTracks).show()
                    }
                }
            } catch (error: Throwable) {
                android.util.Log.e("YouMp3Tube", "Playlist load failed", error)
                runOnUiThread {
                    setPlaylistLoading(false)
                    showPlaylistStatus(getString(R.string.playlist_error), isError = true)
                }
            }
        }
    }

    private fun downloadTracks(tracks: List<PlaylistTrack>, dialog: PlaylistDialog) {
        setBusy(true)
        executor.execute {
            var saved = 0
            var failed = 0
            tracks.forEach { track ->
                runOnUiThread { dialog.onTrackStarted(track.videoId) }
                try {
                    convertToMp3(
                        watchUrl(track.videoId),
                        fileName = "%(title).80s [%(id)s].%(ext)s",
                    ) { percent, detail ->
                        runOnUiThread { dialog.onTrackProgress(track.videoId, percent, detail) }
                    }
                    saved += 1
                    runOnUiThread { dialog.onTrackFinished(track.videoId) }
                } catch (error: Throwable) {
                    android.util.Log.e("YouMp3Tube", "Track failed: ${track.videoId}", error)
                    failed += 1
                    runOnUiThread { dialog.onTrackFailed(track.videoId) }
                }
            }
            val savedCount = saved
            val failedCount = failed
            runOnUiThread {
                dialog.onAllFinished(savedCount, failedCount)
                setBusy(false)
            }
        }
    }

    private fun fetchPlaylistTracks(url: String): List<PlaylistTrack> {
        val request = YoutubeDLRequest(url).apply {
            addOption("--flat-playlist")
            addOption("--dump-json")
            addOption("--ignore-errors")
            addOption("--no-warnings")
            addOption("--no-color")
        }
        val response = YoutubeDL.getInstance().execute(request)
        val tracks = mutableListOf<PlaylistTrack>()
        response.out.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (!trimmed.startsWith("{")) return@forEach
            collectTracks(JSONObject(trimmed), tracks)
        }
        return tracks.distinctBy { it.videoId }
    }

    private fun collectTracks(node: JSONObject, tracks: MutableList<PlaylistTrack>) {
        val entries = node.optJSONArray("entries")
        if (entries != null) {
            collectEntries(entries, tracks)
            return
        }
        if (node.isNull("id")) return
        val videoId = node.optString("id")
        if (!videoId.matches(Regex("^[A-Za-z0-9_-]{11}$"))) return
        val title = node.optString("title").ifBlank { getString(R.string.untitled_track) }
        tracks += PlaylistTrack(videoId, title)
    }

    private fun collectEntries(entries: JSONArray, tracks: MutableList<PlaylistTrack>) {
        for (index in 0 until entries.length()) {
            val entry = entries.optJSONObject(index) ?: continue
            collectTracks(entry, tracks)
        }
    }

    private fun convertToMp3(
        url: String,
        fileName: String = "%(title).100s.%(ext)s",
        onProgress: ((percent: Int, detail: String) -> Unit)? = null,
    ): String {
        val outputDirectory = outputDirectory()
        val request = YoutubeDLRequest(url).apply {
            addOption("--no-playlist")
            addOption("--newline")
            addOption("--concurrent-fragments", "8")
            addOption("--extract-audio")
            addOption("--audio-format", "mp3")
            addOption("--audio-quality", "0")
            addOption("--embed-metadata")
            addOption("--print", "after_move:filepath")
            addOption("--output", "${outputDirectory.absolutePath}/$fileName")
        }

        val response = if (onProgress == null) {
            YoutubeDL.getInstance().execute(request)
        } else {
            YoutubeDL.getInstance().execute(request) { progress, _, line ->
                val matched = downloadPercent.find(line)?.groupValues?.get(1)?.toFloatOrNull()
                val percent = (matched ?: progress).roundToInt().coerceIn(0, 100)
                val converting = line.contains("[ExtractAudio]") ||
                    line.contains("[ffmpeg]") ||
                    line.contains("Deleting original")
                onProgress(
                    if (converting) 100 else percent,
                    getString(
                        if (converting) R.string.track_converting else R.string.track_downloading,
                        percent,
                    ),
                )
            }
        }

        val downloadedPath = response.out
            .lineSequence()
            .map(String::trim)
            .lastOrNull(String::isNotEmpty)
            ?: throw IOException("O yt-dlp não retornou o caminho do MP3 gerado.")

        return publishToDownloads(File(downloadedPath))
    }

    private fun outputDirectory(): File {
        val directory = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "YouMp3Tube",
            )
        } else {
            File(
                getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: cacheDir,
                "YouMp3Tube",
            )
        }
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Não foi possível criar a pasta temporária do download.")
        }
        return directory
    }

    private fun publishToDownloads(source: File): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return source.absolutePath
        if (!source.isFile) throw IOException("O MP3 convertido não foi encontrado.")

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, source.name)
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/mpeg")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/YouMp3Tube",
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val destination = contentResolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            values,
        ) ?: throw IOException("O Android não criou o arquivo em Downloads.")

        try {
            val output = contentResolver.openOutputStream(destination, "w")
                ?: throw IOException("O Android não abriu o arquivo em Downloads.")
            source.inputStream().use { input -> output.use(input::copyTo) }
            val publishedValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            if (contentResolver.update(destination, publishedValues, null, null) == 0) {
                throw IOException("O Android não concluiu a gravação em Downloads.")
            }
        } catch (error: Throwable) {
            contentResolver.delete(destination, null, null)
            throw error
        }

        source.delete()
        return "${Environment.DIRECTORY_DOWNLOADS}/YouMp3Tube/${source.name}"
    }

    private fun watchUrl(videoId: String) = "https://www.youtube.com/watch?v=$videoId"

    private fun applyIncomingUrl(uri: Uri?) {
        val mediaUrl = uri?.getQueryParameter("url") ?: return
        urlInput.setText(mediaUrl)
    }

    private fun setConverting(converting: Boolean) {
        setBusy(converting)
        convertButton.text =
            getString(if (converting) R.string.converting else R.string.convert_action)
        progressBar.visibility = if (converting) View.VISIBLE else View.GONE
        if (converting) statusText.visibility = View.GONE
    }

    private fun setPlaylistLoading(loading: Boolean) {
        setBusy(loading)
        playlistButton.text =
            getString(if (loading) R.string.loading_playlist else R.string.load_playlist)
        if (loading) playlistStatus.visibility = View.GONE
    }

    private fun setBusy(busy: Boolean) {
        convertButton.isEnabled = !busy
        playlistButton.isEnabled = !busy
        urlInput.isEnabled = !busy
        playlistInput.isEnabled = !busy
    }

    private fun showPlaylistStatus(message: String, isError: Boolean) {
        playlistStatus.text = message
        playlistStatus.setTextColor(
            getColor(if (isError) R.color.red_200 else R.color.green_300),
        )
        playlistStatus.visibility = View.VISIBLE
    }

    private fun showStatus(message: String, isError: Boolean) {
        statusText.text = message
        statusText.setTextColor(
            getColor(if (isError) R.color.red_200 else R.color.green_300),
        )
        statusText.visibility = View.VISIBLE
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(getColor(color))
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun matchWidth(topMargin: Int = 0) =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { this.topMargin = topMargin }

    private fun wrapContent(topMargin: Int = 0, gravity: Int = Gravity.NO_GRAVITY) =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            this.topMargin = topMargin
            this.gravity = gravity
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun isSupportedYoutubeUrl(value: String): Boolean = try {
        val host = Uri.parse(value).host?.removePrefix("www.")?.lowercase()
        host in setOf("youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be")
    } catch (_: Throwable) {
        false
    }

    private fun isPlaylistUrl(value: String): Boolean {
        if (!isSupportedYoutubeUrl(value)) return false
        val uri = Uri.parse(value)
        val listId = uri.getQueryParameter("list")
        return !listId.isNullOrBlank() || uri.path?.contains("playlist") == true
    }
}
