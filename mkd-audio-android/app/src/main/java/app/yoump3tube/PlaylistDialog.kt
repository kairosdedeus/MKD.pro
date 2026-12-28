package app.yoump3tube

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView

data class PlaylistTrack(val videoId: String, val title: String)

class PlaylistDialog(
    private val activity: Activity,
    private val tracks: List<PlaylistTrack>,
    private val onDownload: (List<PlaylistTrack>, PlaylistDialog) -> Unit,
) {
    private data class Row(
        val track: PlaylistTrack,
        val root: View,
        val check: CheckBox,
        val bar: ProgressBar,
        val status: TextView,
    )

    private val rows = mutableListOf<Row>()
    private var syncingChecks = false
    private var downloading = false
    private lateinit var dialog: Dialog
    private lateinit var selectAll: CheckBox
    private lateinit var downloadButton: Button
    private lateinit var summary: TextView

    fun show() {
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(16))
            setBackgroundColor(activity.getColor(R.color.navy_950))
        }

        content.addView(label(activity.getString(R.string.playlist_dialog_title), 22f, R.color.slate_100, true))
        content.addView(label("${tracks.size} músicas", 13f, R.color.slate_400).apply {
            setPadding(0, dp(4), 0, dp(12))
        })

        selectAll = CheckBox(activity).apply {
            text = activity.getString(R.string.select_all)
            isChecked = true
            setTextColor(activity.getColor(R.color.slate_100))
            buttonTintList = ColorStateList.valueOf(activity.getColor(R.color.gold_500))
            setOnCheckedChangeListener { _, checked ->
                if (syncingChecks || downloading) return@setOnCheckedChangeListener
                syncingChecks = true
                rows.forEach { it.check.isChecked = checked }
                syncingChecks = false
                refreshDownloadButton()
            }
        }
        content.addView(selectAll)

        val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        tracks.forEach { track -> list.addView(createRow(track)) }
        val scroll = ScrollView(activity).apply { addView(list) }
        val listHeight = (activity.resources.displayMetrics.heightPixels * 0.52f).toInt()
        content.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            listHeight,
        ))

        summary = label("", 13f, R.color.slate_400).apply {
            visibility = View.GONE
            setPadding(0, dp(12), 0, 0)
        }
        content.addView(summary)

        downloadButton = Button(activity).apply {
            isAllCaps = false
            setTextColor(activity.getColor(R.color.navy_950))
            setBackgroundColor(activity.getColor(R.color.gold_500))
            setOnClickListener { startDownload() }
        }
        content.addView(downloadButton, matchWidth(dp(12)))

        val closeButton = Button(activity).apply {
            text = activity.getString(R.string.close)
            isAllCaps = false
            setTextColor(activity.getColor(R.color.slate_100))
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { if (!downloading) dialog.dismiss() }
        }
        content.addView(closeButton, matchWidth(dp(4)))
        refreshDownloadButton()

        dialog = Dialog(activity).apply {
            setContentView(content)
            setCancelable(true)
            setOnShowListener {
                window?.setLayout(
                    (activity.resources.displayMetrics.widthPixels * 0.94f).toInt(),
                    (activity.resources.displayMetrics.heightPixels * 0.88f).toInt(),
                )
                window?.setBackgroundDrawable(ColorDrawable(activity.getColor(R.color.navy_950)))
            }
        }
        content.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        dialog.show()
    }

    fun onTrackStarted(videoId: String) {
        val row = rowFor(videoId) ?: return
        row.bar.visibility = View.VISIBLE
        row.bar.progress = 0
        row.status.visibility = View.VISIBLE
        row.status.setTextColor(activity.getColor(R.color.slate_400))
        row.status.text = activity.getString(R.string.track_downloading, 0)
        row.check.isEnabled = false
        row.root.requestRectangleOnScreen(
            android.graphics.Rect(0, 0, row.root.width, row.root.height),
            false,
        )
    }

    fun onTrackProgress(videoId: String, percent: Int, detail: String) {
        val row = rowFor(videoId) ?: return
        row.bar.progress = percent.coerceIn(0, 100)
        row.status.text = detail
    }

    fun onTrackFinished(videoId: String) {
        val row = rowFor(videoId) ?: return
        row.bar.progress = 100
        row.status.setTextColor(activity.getColor(R.color.green_300))
        row.status.text = activity.getString(R.string.track_saved)
    }

    fun onTrackFailed(videoId: String) {
        val row = rowFor(videoId) ?: return
        row.status.visibility = View.VISIBLE
        row.status.setTextColor(activity.getColor(R.color.red_200))
        row.status.text = activity.getString(R.string.track_failed)
    }

    fun onAllFinished(saved: Int, failed: Int) {
        downloading = false
        dialog.setCancelable(true)
        selectAll.isEnabled = false
        downloadButton.isEnabled = false
        summary.visibility = View.VISIBLE
        summary.setTextColor(
            activity.getColor(if (failed == 0) R.color.green_300 else R.color.slate_100),
        )
        summary.text = activity.getString(R.string.playlist_summary, saved, failed)
        downloadButton.text = activity.getString(R.string.playlist_done)
    }

    private fun startDownload() {
        val selected = rows.filter { it.check.isChecked }.map { it.track }
        if (selected.isEmpty()) {
            summary.visibility = View.VISIBLE
            summary.setTextColor(activity.getColor(R.color.red_200))
            summary.text = activity.getString(R.string.select_one)
            return
        }

        downloading = true
        dialog.setCancelable(false)
        selectAll.isEnabled = false
        rows.forEach { it.check.isEnabled = false }
        summary.visibility = View.GONE
        refreshDownloadButton()
        onDownload(selected, this)
    }

    private fun refreshDownloadButton() {
        val count = rows.count { it.check.isChecked }
        downloadButton.isEnabled = !downloading && count > 0
        downloadButton.text = activity.getString(
            if (downloading) R.string.downloading_playlist else R.string.download_selected,
            count,
        )
    }

    private fun createRow(track: PlaylistTrack): View {
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val check = CheckBox(activity).apply {
            text = track.title
            isChecked = true
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(activity.getColor(R.color.slate_100))
            buttonTintList = ColorStateList.valueOf(activity.getColor(R.color.gold_500))
            setOnCheckedChangeListener { _, _ ->
                if (syncingChecks || downloading) return@setOnCheckedChangeListener
                syncingChecks = true
                selectAll.isChecked = rows.all { it.check.isChecked }
                syncingChecks = false
                refreshDownloadButton()
            }
        }
        val bar = ProgressBar(
            activity,
            null,
            android.R.attr.progressBarStyleHorizontal,
        ).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            minimumHeight = dp(8)
            progressTintList = ColorStateList.valueOf(activity.getColor(R.color.gold_500))
            progressBackgroundTintList = ColorStateList.valueOf(Color.rgb(30, 41, 59))
        }
        val status = label("", 12f, R.color.slate_400).apply {
            visibility = View.GONE
            setPadding(dp(8), dp(4), 0, 0)
        }
        root.addView(check, matchWidth())
        root.addView(bar, matchWidth(dp(6)))
        root.addView(status, matchWidth())
        rows += Row(track, root, check, bar, status)
        return root
    }

    private fun rowFor(videoId: String): Row? =
        rows.firstOrNull { it.track.videoId == videoId && it.status.text != activity.getString(R.string.track_saved) }
            ?: rows.firstOrNull { it.track.videoId == videoId }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(activity.getColor(color))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun matchWidth(topMargin: Int = 0) =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { this.topMargin = topMargin }

    private fun dp(value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()
}
