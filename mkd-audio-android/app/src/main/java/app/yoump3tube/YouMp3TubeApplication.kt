package app.yoump3tube

import android.app.Application
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL

class YouMp3TubeApplication : Application() {
    @Volatile
    private var initialized = false

    val authProvider by lazy { YoutubeDLAuthProvider(this) }

    @Synchronized
    fun ensureConverterInitialized() {
        if (initialized) return

        YoutubeDL.getInstance().init(this)
        FFmpeg.getInstance().init(this)
        initialized = true
        authProvider.warmUp()
        Log.i("YouMp3Tube", "Conversor inicializado")
    }
}
