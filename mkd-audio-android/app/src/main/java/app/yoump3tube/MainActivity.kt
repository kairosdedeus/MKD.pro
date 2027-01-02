package app.yoump3tube

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.YoutubeDLResponse
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import kotlin.math.roundToInt

data class PlaylistTrack(val videoId: String, val title: String)

class MainActivity : Activity() {
    private data class TrackRow(
        val track: PlaylistTrack,
        val root: View,
        val check: CheckBox,
        val bar: ProgressBar,
        val status: TextView,
    )

    private val executor = Executors.newSingleThreadExecutor()
    private val downloadPercent = Regex("""\[download]\s+(\d+(?:\.\d+)?)%""")
    private val storagePermissionRequest = 1
    private val folderPickerRequest = 2
    private val accountsPermissionRequest = 3
    private val accountPickerRequest = 4
    private val preferences by lazy { getSharedPreferences("yoump3tube", MODE_PRIVATE) }
    private val folderPreferenceKey = "destination_tree_uri"
    private val accountPickerDoneKey = "google_account_picker_done"

    private lateinit var urlInput: EditText
    private lateinit var convertButton: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var openFolderButton: Button
    private lateinit var singleTabButton: Button
    private lateinit var playlistTabButton: Button
    private lateinit var descriptionText: TextView
    private lateinit var linkLabel: TextView
    private lateinit var playlistStatus: TextView
    private lateinit var tracksSection: LinearLayout
    private lateinit var tracksList: LinearLayout
    private lateinit var trackCountText: TextView
    private lateinit var toggleAllButton: Button
    private lateinit var folderPathText: TextView
    private lateinit var chooseFolderButton: Button
    private lateinit var downloadSelectedButton: Button
    private lateinit var playlistSummary: TextView

    private val rows = mutableListOf<TrackRow>()
    private val authProvider by lazy { (application as YouMp3TubeApplication).authProvider }
    private var syncingChecks = false
    private var playlistMode = false
    private var downloadingPlaylist = false
    private var pendingConversionUrl: String? = null
    private var lastSavedUri: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(createContentView())
        refreshFolderLabel()
        applyIncomingUrl(intent?.data)
        authProvider.attach(this)
        requestAccountsPermissionIfNeeded()
        executor.execute {
            try {
                (application as YouMp3TubeApplication).ensureConverterInitialized()
            } catch (error: Exception) {
                android.util.Log.e("YouMp3Tube", "Converter initialization failed", error)
            }
            requestAccountSelectionIfNeeded()
        }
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
        if (requestCode == accountsPermissionRequest) {
            android.util.Log.i(
                "YouMp3Tube",
                "GET_ACCOUNTS concedido: ${grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED}",
            )
            return
        }
        if (requestCode != storagePermissionRequest) return

        val url = pendingConversionUrl ?: return
        pendingConversionUrl = null
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            convertVideo(url)
        } else {
            showStatus(getString(R.string.conversion_error), isError = true)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == accountPickerRequest) {
            preferences.edit().putBoolean(accountPickerDoneKey, true).apply()
            val accountName = data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!accountName.isNullOrBlank()) {
                authProvider.adoptSelectedAccount(accountName)
                executor.execute { authProvider.getToken(allowUi = true) }
            }
            return
        }
        if (requestCode != folderPickerRequest || resultCode != RESULT_OK) return
        val treeUri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (error: SecurityException) {
            android.util.Log.e("YouMp3Tube", "Folder permission denied", error)
        }
        preferences.edit().putString(folderPreferenceKey, treeUri.toString()).apply()
        refreshFolderLabel()
    }

    override fun onDestroy() {
        authProvider.attach(null)
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun createContentView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(36), dp(24), dp(24))
            setBackgroundColor(getColor(R.color.navy_950))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }

        root.addView(createHeader())

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            background = rounded(getColor(R.color.navy_900), dp(20))
        }

        card.addView(text(getString(R.string.ready_indicator), 12f, R.color.green_300, true).apply {
            text = "●  ${getString(R.string.ready_indicator)}"
        })
        card.addView(
            text(getString(R.string.converter_title), 24f, R.color.slate_100, true).apply {
                setPadding(0, dp(10), 0, dp(16))
            },
        )

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        singleTabButton = tabButton(getString(R.string.tab_single)).apply {
            setOnClickListener { switchMode(playlistMode = false) }
        }
        playlistTabButton = tabButton(getString(R.string.tab_playlist)).apply {
            setOnClickListener { switchMode(playlistMode = true) }
        }
        tabs.addView(singleTabButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tabs.addView(
            playlistTabButton,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(10)
            },
        )
        card.addView(tabs, matchWidth(dp(2)))

        descriptionText = text(getString(R.string.converter_description), 14f, R.color.slate_400)
        card.addView(descriptionText, matchWidth(dp(16)))

        linkLabel = text(getString(R.string.link_label_music), 13f, R.color.slate_100, true)
        card.addView(linkLabel, matchWidth(dp(24)))

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        urlInput = EditText(this).apply {
            hint = getString(R.string.link_hint)
            setTextColor(getColor(R.color.slate_100))
            setHintTextColor(getColor(R.color.slate_400))
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(Color.rgb(11, 19, 36), dp(12))
        }
        inputRow.addView(urlInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        convertButton = actionButton(getString(R.string.convert_action), R.color.blue_500).apply {
            setOnClickListener { onPrimaryAction() }
        }
        inputRow.addView(
            convertButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { leftMargin = dp(10) },
        )
        card.addView(inputRow, matchWidth())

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

        openFolderButton = actionButton(getString(R.string.open_folder), R.color.navy_800).apply {
            visibility = View.GONE
            setOnClickListener { openDestinationFolder() }
        }
        card.addView(openFolderButton, wrapContent(topMargin = dp(14), gravity = Gravity.CENTER_HORIZONTAL))

        playlistStatus = text("", 13f, R.color.slate_100).apply {
            visibility = View.GONE
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rounded(getColor(R.color.green_900), dp(12))
        }
        card.addView(playlistStatus, matchWidth(dp(18)))

        tracksSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        val trackHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        trackCountText = text("", 15f, R.color.slate_100, true)
        trackHeader.addView(
            trackCountText,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        toggleAllButton = actionButton(getString(R.string.deselect_all), R.color.navy_800, textSize = 12f).apply {
            setOnClickListener { toggleAllTracks() }
        }
        trackHeader.addView(toggleAllButton)
        tracksSection.addView(trackHeader, matchWidth(dp(16)))

        tracksList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tracksSection.addView(tracksList, matchWidth())

        card.addView(tracksSection, matchWidth())

        card.addView(createFolderCard(), matchWidth(dp(16)))

        downloadSelectedButton = actionButton(
            getString(R.string.download_selected, 0),
            R.color.blue_500,
        ).apply {
            visibility = View.GONE
            setOnClickListener { downloadSelectedTracks() }
        }
        card.addView(downloadSelectedButton, matchWidth(dp(4)))

        playlistSummary = text("", 13f, R.color.slate_400).apply {
            visibility = View.GONE
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        }
        card.addView(playlistSummary, matchWidth())

        root.addView(card, matchWidth(dp(24)))
        root.addView(
            text(getString(R.string.legal_notice), 12f, R.color.slate_400).apply {
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(6), dp(12), 0)
            },
        )
        root.addView(
            text(getString(R.string.footer_version), 12f, R.color.slate_400).apply {
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(4), dp(12), 0)
            },
        )

        switchMode(playlistMode = false)
        return scroll
    }

    private fun createHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(24))
        }
        val icon = TextView(this).apply {
            text = "♪"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(getColor(R.color.slate_100))
            setTypeface(typeface, Typeface.BOLD)
            background = rounded(getColor(R.color.gold_500), dp(14))
        }
        header.addView(icon, LinearLayout.LayoutParams(dp(44), dp(44)))

        val titles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        titles.addView(text(getString(R.string.app_subtitle), 11f, R.color.gold_500, true))
        titles.addView(text(getString(R.string.app_name), 26f, R.color.slate_100, true))
        header.addView(titles)
        return header
    }

    private fun createFolderCard(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(getColor(R.color.navy_800), dp(16))
        }

        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(text(getString(R.string.folder_title), 14f, R.color.slate_100, true))
        folderPathText = text(defaultFolderLabel(), 12f, R.color.slate_400).apply {
            setPadding(0, dp(4), 0, 0)
        }
        labels.addView(folderPathText)
        card.addView(labels, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        chooseFolderButton = actionButton(
            getString(R.string.choose_folder),
            R.color.navy_950,
            textSize = 12f,
        ).apply {
            background = rounded(Color.rgb(11, 19, 36), dp(12))
            setOnClickListener { chooseDestinationFolder() }
        }
        card.addView(chooseFolderButton)
        return card
    }

    private fun tabButton(label: String): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            minHeight = 0
            minWidth = 0
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setTextColor(getColor(R.color.slate_100))
            setTypeface(typeface, Typeface.BOLD)
            textSize = 14f
            background = rounded(Color.TRANSPARENT, dp(12))
        }

    private fun actionButton(
        label: String,
        backgroundColor: Int,
        textSize: Float = 14f,
    ): Button = Button(this).apply {
        text = label
        isAllCaps = false
        minHeight = 0
        minWidth = 0
        setPadding(dp(18), dp(12), dp(18), dp(12))
        this.textSize = textSize
        setTextColor(getColor(R.color.slate_100))
        setTypeface(typeface, Typeface.BOLD)
        background = rounded(getColor(backgroundColor), dp(12))
    }

    private fun switchMode(playlistMode: Boolean) {
        if (downloadingPlaylist) return
        this.playlistMode = playlistMode
        singleTabButton.background =
            rounded(
                if (playlistMode) Color.TRANSPARENT else getColor(R.color.navy_800),
                dp(12),
            )
        playlistTabButton.background =
            rounded(
                if (playlistMode) getColor(R.color.navy_800) else Color.TRANSPARENT,
                dp(12),
            )
        linkLabel.text = getString(
            if (playlistMode) R.string.link_label_playlist else R.string.link_label_music,
        )
        urlInput.hint = getString(
            if (playlistMode) R.string.playlist_link_hint else R.string.link_hint,
        )
        descriptionText.text = getString(
            if (playlistMode) R.string.playlist_description else R.string.converter_description,
        )
        convertButton.text = getString(
            if (playlistMode) R.string.open_tracks_action else R.string.convert_action,
        )
        statusText.visibility = if (playlistMode) View.GONE else statusText.visibility
        progressBar.visibility = if (playlistMode) View.GONE else progressBar.visibility
        openFolderButton.visibility =
            if (playlistMode) View.GONE else openFolderButton.visibility
    }

    private fun onPrimaryAction() {
        if (playlistMode) loadPlaylist() else startConversion()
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

    private fun requestAccountsPermissionIfNeeded() {
        // GET_ACCOUNTS é perigosa apenas até o Android 9; em Android 10+
        // a listagem depende da visibilidade concedida pelo autenticador.
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) return
        if (checkSelfPermission(Manifest.permission.GET_ACCOUNTS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        requestPermissions(
            arrayOf(Manifest.permission.GET_ACCOUNTS),
            accountsPermissionRequest,
        )
    }

    /**
     * Quando o Play Services não expõe a conta Google ao app, o seletor de
     * contas do sistema concede visibilidade e entrega a conta escolhida.
     */
    private fun requestAccountSelectionIfNeeded() {
        if (authProvider.hasGoogleAccount()) return
        if (preferences.getBoolean(accountPickerDoneKey, false)) return
        runOnUiThread {
            val intent = AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                null,
                null,
                null,
                null,
            )
            try {
                startActivityForResult(intent, accountPickerRequest)
            } catch (error: ActivityNotFoundException) {
                android.util.Log.i("YouMp3Tube", "Seletor de contas indisponível", error)
                preferences.edit().putBoolean(accountPickerDoneKey, true).apply()
            }
        }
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
                    openFolderButton.visibility = View.VISIBLE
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
        val url = urlInput.text.toString().trim()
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
                        showTracks(tracks)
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

    private fun showTracks(tracks: List<PlaylistTrack>) {
        playlistStatus.visibility = View.GONE
        rows.clear()
        tracksList.removeAllViews()
        tracks.forEachIndexed { index, track ->
            tracksList.addView(createTrackRow(track, index + 1))
        }
        trackCountText.text = getString(R.string.tracks_count, tracks.size)
        tracksSection.visibility = View.VISIBLE
        downloadSelectedButton.visibility = View.VISIBLE
        refreshTrackControls()
        tracksSection.requestRectangleOnScreen(
            android.graphics.Rect(0, 0, tracksSection.width, tracksSection.height),
        )
    }

    private fun createTrackRow(track: PlaylistTrack, position: Int): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val check = CheckBox(this).apply {
            isChecked = true
            buttonTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.gold_500))
            setOnCheckedChangeListener { _, _ ->
                if (syncingChecks || downloadingPlaylist) return@setOnCheckedChangeListener
                refreshTrackControls()
            }
        }
        line.addView(check)
        line.addView(
            TextView(this).apply {
                text = "$position."
                textSize = 12f
                setTextColor(getColor(R.color.slate_400))
            },
        )
        line.addView(
            TextView(this).apply {
                text = track.title
                textSize = 14f
                setTextColor(getColor(R.color.slate_100))
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(6), 0, 0, 0)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        root.addView(line, matchWidth())

        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            minimumHeight = dp(8)
            progressTintList =
                android.content.res.ColorStateList.valueOf(getColor(R.color.gold_500))
            progressBackgroundTintList =
                android.content.res.ColorStateList.valueOf(Color.rgb(30, 41, 59))
        }
        root.addView(bar, matchWidth(dp(6)))

        val status = text("", 12f, R.color.slate_400).apply {
            visibility = View.GONE
            setPadding(dp(8), dp(4), 0, 0)
        }
        root.addView(status, matchWidth())

        rows += TrackRow(track, root, check, bar, status)
        return root
    }

    private fun toggleAllTracks() {
        if (downloadingPlaylist) return
        val markAll = rows.any { !it.check.isChecked }
        syncingChecks = true
        rows.forEach { it.check.isChecked = markAll }
        syncingChecks = false
        refreshTrackControls()
    }

    private fun refreshTrackControls() {
        val selected = rows.count { it.check.isChecked }
        toggleAllButton.text = getString(
            if (rows.all { it.check.isChecked }) R.string.deselect_all else R.string.select_all,
        )
        downloadSelectedButton.isEnabled = !downloadingPlaylist && selected > 0
        downloadSelectedButton.text = getString(
            if (downloadingPlaylist) R.string.downloading_playlist else R.string.download_selected,
            selected,
        )
    }

    private fun downloadSelectedTracks() {
        val selected = rows.filter { it.check.isChecked }.map { it.track }
        if (selected.isEmpty()) {
            playlistSummary.visibility = View.VISIBLE
            playlistSummary.setTextColor(getColor(R.color.red_200))
            playlistSummary.text = getString(R.string.select_one)
            return
        }

        downloadingPlaylist = true
        playlistSummary.visibility = View.GONE
        rows.forEach { it.check.isEnabled = false }
        toggleAllButton.isEnabled = false
        refreshTrackControls()
        setBusy(true)

        executor.execute {
            var saved = 0
            var failed = 0
            selected.forEach { track ->
                val row = rowFor(track.videoId)
                runOnUiThread {
                    row?.bar?.visibility = View.VISIBLE
                    row?.bar?.progress = 0
                    row?.status?.visibility = View.VISIBLE
                    row?.status?.setTextColor(getColor(R.color.slate_400))
                    row?.status?.text = getString(R.string.track_downloading, 0)
                }
                try {
                    convertToMp3(
                        watchUrl(track.videoId),
                        fileName = "%(title).80s [%(id)s].%(ext)s",
                    ) { percent, detail ->
                        runOnUiThread {
                            row?.bar?.progress = percent.coerceIn(0, 100)
                            row?.status?.text = detail
                        }
                    }
                    saved += 1
                    runOnUiThread {
                        row?.bar?.progress = 100
                        row?.status?.setTextColor(getColor(R.color.green_300))
                        row?.status?.text = getString(R.string.track_saved)
                    }
                } catch (error: Throwable) {
                    android.util.Log.e("YouMp3Tube", "Track failed: ${track.videoId}", error)
                    failed += 1
                    runOnUiThread {
                        row?.status?.visibility = View.VISIBLE
                        row?.status?.setTextColor(getColor(R.color.red_200))
                        row?.status?.text = getString(R.string.track_failed)
                    }
                }
            }
            val savedCount = saved
            val failedCount = failed
            val folderLabel = destinationFolderLabel()
            runOnUiThread {
                downloadingPlaylist = false
                rows.forEach { it.check.isEnabled = true }
                toggleAllButton.isEnabled = true
                refreshTrackControls()
                setBusy(false)
                playlistSummary.visibility = View.VISIBLE
                playlistSummary.setTextColor(
                    getColor(if (failedCount == 0) R.color.green_300 else R.color.slate_100),
                )
                playlistSummary.text =
                    getString(R.string.playlist_summary, savedCount, failedCount, folderLabel)
                openFolderButton.visibility = View.VISIBLE
            }
        }
    }

    private fun rowFor(videoId: String): TrackRow? =
        rows.firstOrNull { it.track.videoId == videoId }

    private fun chooseDestinationFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
            )
        }
        try {
            startActivityForResult(intent, folderPickerRequest)
        } catch (error: ActivityNotFoundException) {
            android.util.Log.e("YouMp3Tube", "Folder picker unavailable", error)
            Toast.makeText(this, getString(R.string.folder_open_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openDestinationFolder() {
        val candidates = mutableListOf<Intent>()
        destinationTreeUri()?.let { treeUri ->
            candidates += Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(treeUri, DocumentsContract.Document.MIME_TYPE_DIR)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            candidates += Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                )
            }
            candidates += Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "vnd.android.document/directory",
                )
            }
        }
        listOf("com.android.documentsui", "com.google.android.documentsui").forEach { pkg ->
            packageManager.getLaunchIntentForPackage(pkg)?.let { candidates += it }
        }
        lastSavedUri?.let { saved ->
            candidates += Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(saved), "audio/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        for (candidate in candidates) {
            try {
                startActivity(candidate)
                return
            } catch (error: ActivityNotFoundException) {
                android.util.Log.i("YouMp3Tube", "No handler for folder intent", error)
            }
        }
        Toast.makeText(this, getString(R.string.folder_open_failed), Toast.LENGTH_SHORT).show()
    }

    private fun destinationTreeUri(): Uri? {
        val stored = preferences.getString(folderPreferenceKey, null) ?: return null
        val uri = Uri.parse(stored)
        val persisted = contentResolver.persistedUriPermissions
            .any { it.uri == uri && it.isReadPermission && it.isWritePermission }
        if (!persisted) {
            preferences.edit().remove(folderPreferenceKey).apply()
            return null
        }
        return uri
    }

    private fun destinationFolderLabel(): String =
        destinationTreeUri()?.let(::treeLabel) ?: defaultFolderLabel()

    private fun defaultFolderLabel(): String =
        "${Environment.DIRECTORY_DOWNLOADS}/YouMp3Tube"

    private fun treeLabel(treeUri: Uri): String =
        DocumentsContract.getTreeDocumentId(treeUri).substringAfter(':')

    private fun refreshFolderLabel() {
        folderPathText.text = destinationFolderLabel()
    }

    private fun cookiesFile(): File? {
        val file = File(filesDir, "youtube-cookies.txt")
        return if (file.isFile && file.length() > 0) file else null
    }

    /** OAuth2 tem precedência; cookies manuais apenas como fallback. */
    private fun YoutubeDLRequest.addAuthOptions(token: String?) {
        if (token != null) {
            addOption("--add-header", "Authorization:Bearer $token")
        } else {
            val cookies = cookiesFile()
            if (cookies != null) {
                android.util.Log.i("YouMp3Tube", "OAuth2 ausente; usando cookies em ${cookies.absolutePath}")
                addOption("--cookies", cookies.absolutePath)
            } else {
                android.util.Log.i("YouMp3Tube", "OAuth2 e cookies ausentes; requisição anônima")
            }
        }
    }

    /**
     * Executa uma chamada yt-dlp com o token OAuth2 da conta Google. Se o yt-dlp
     * reclamar de autenticação (ou a aquisição do token falhou e a chamada caiu
     * no caminho anônimo), invalida o token, renova em silêncio e tenta uma
     * única vez mais.
     */
    private fun executeWithAuthRetry(
        buildRequest: (String?) -> YoutubeDLRequest,
        runRequest: (YoutubeDLRequest) -> YoutubeDLResponse,
    ): YoutubeDLResponse {
        val token = authProvider.getToken()
        return try {
            runRequest(buildRequest(token))
        } catch (error: Throwable) {
            if (!isAuthenticationFailure(error)) throw error
            android.util.Log.i("YouMp3Tube", "yt-dlp falhou por autenticação; renovando token")
            authProvider.invalidateToken()
            val refreshed = authProvider.getToken(allowUi = false)
            if (refreshed == null && token == null) throw error
            runRequest(buildRequest(refreshed))
        }
    }

    private fun isAuthenticationFailure(error: Throwable): Boolean {
        val message = error.message?.lowercase() ?: return false
        return message.contains("sign in") ||
            message.contains("not a bot") ||
            message.contains("401") ||
            message.contains("unauthorized") ||
            message.contains("login required")
    }

    private fun fetchPlaylistTracks(url: String): List<PlaylistTrack> {
        val response = executeWithAuthRetry(
            buildRequest = { token ->
                YoutubeDLRequest(playlistRequestUrl(url)).apply {
                    addAuthOptions(token)
                    addOption("--flat-playlist")
                    addOption("--dump-json")
                    addOption("--ignore-errors")
                    addOption("--no-warnings")
                    addOption("--no-color")
                }
            },
            runRequest = { request -> YoutubeDL.getInstance().execute(request) },
        )
        val tracks = mutableListOf<PlaylistTrack>()
        response.out.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (!trimmed.startsWith("{")) return@forEach
            collectTracks(JSONObject(trimmed), tracks)
        }
        return tracks.distinctBy { it.videoId }
    }

    private fun playlistRequestUrl(url: String): String {
        val listId = Uri.parse(url).getQueryParameter("list")
        return if (listId.isNullOrBlank()) url else "https://www.youtube.com/playlist?list=$listId"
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
        val response = executeWithAuthRetry(
            buildRequest = { token ->
                YoutubeDLRequest(url).apply {
                    addAuthOptions(token)
                    addOption("--no-playlist")
                    addOption("--newline")
                    addOption("--progress")
                    addOption("--concurrent-fragments", "8")
                    addOption("--extract-audio")
                    addOption("--audio-format", "mp3")
                    addOption("--audio-quality", "0")
                    addOption("--embed-metadata")
                    addOption("--print", "after_move:filepath")
                    addOption("--output", "${outputDirectory.absolutePath}/$fileName")
                }
            },
            runRequest = { request ->
                if (onProgress == null) {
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
            },
        )

        val downloadedPath = response.out
            .lineSequence()
            .map(String::trim)
            .lastOrNull(String::isNotEmpty)
            ?: throw IOException("O yt-dlp não retornou o caminho do MP3 gerado.")

        val source = File(downloadedPath)
        val treeUri = destinationTreeUri()
        return if (treeUri != null) publishToTree(source, treeUri) else publishToDownloads(source)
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
        lastSavedUri = destination.toString()
        return "${Environment.DIRECTORY_DOWNLOADS}/YouMp3Tube/${source.name}"
    }

    private fun publishToTree(source: File, treeUri: Uri): String {
        if (!source.isFile) throw IOException("O MP3 convertido não foi encontrado.")
        val parent = DocumentsContract.buildDocumentUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
        )
        val destination = DocumentsContract.createDocument(
            contentResolver,
            parent,
            "audio/mpeg",
            source.name,
        ) ?: throw IOException("O Android não criou o arquivo na pasta escolhida.")

        try {
            val output = contentResolver.openOutputStream(destination, "w")
                ?: throw IOException("O Android não abriu o arquivo na pasta escolhida.")
            source.inputStream().use { input -> output.use(input::copyTo) }
        } catch (error: Throwable) {
            contentResolver.delete(destination, null, null)
            throw error
        }

        source.delete()
        lastSavedUri = destination.toString()
        return "${treeLabel(treeUri)}/${source.name}"
    }

    private fun watchUrl(videoId: String) = "https://www.youtube.com/watch?v=$videoId"

    private fun applyIncomingUrl(uri: Uri?) {
        val mediaUrl = uri?.getQueryParameter("url") ?: return
        urlInput.setText(mediaUrl)
    }

    private fun setConverting(converting: Boolean) {
        setBusy(converting)
        convertButton.text = getString(
            when {
                converting -> R.string.converting
                playlistMode -> R.string.open_tracks_action
                else -> R.string.convert_action
            },
        )
        progressBar.visibility = if (converting) View.VISIBLE else View.GONE
        if (converting) {
            statusText.visibility = View.GONE
            openFolderButton.visibility = View.GONE
        }
    }

    private fun setPlaylistLoading(loading: Boolean) {
        setBusy(loading)
        convertButton.text = getString(
            when {
                loading -> R.string.loading_tracks
                playlistMode -> R.string.open_tracks_action
                else -> R.string.convert_action
            },
        )
        if (loading) {
            playlistStatus.setTextColor(getColor(R.color.slate_100))
            playlistStatus.text = getString(R.string.connecting_playlist)
            playlistStatus.visibility = View.VISIBLE
        } else {
            playlistStatus.visibility = View.GONE
        }
    }

    private fun setBusy(busy: Boolean) {
        convertButton.isEnabled = !busy
        urlInput.isEnabled = !busy
        singleTabButton.isEnabled = !busy
        playlistTabButton.isEnabled = !busy
        chooseFolderButton.isEnabled = !busy
        downloadSelectedButton.isEnabled = !busy && rows.any { it.check.isChecked }
        toggleAllButton.isEnabled = !busy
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

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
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
