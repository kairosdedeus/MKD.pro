package app.yoump3tube

import android.app.Application
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL

class YouMp3TubeApplication : Application() {
    @Volatile
    private var initialized = false

    @Synchronized
    fun ensureConverterInitialized() {
        if (initialized) return

        YoutubeDL.getInstance().init(this)
        FFmpeg.getInstance().init(this)
        val updateStatus = YoutubeDL.getInstance().updateYoutubeDL(
            this,
            YoutubeDL.UpdateChannel.STABLE,
        )
        android.util.Log.i(
            "YouMp3Tube",
            "yt-dlp ${YoutubeDL.getInstance().version(this)}: $updateStatus",
        )
        initialized = true
    }
}
