package com.ktele.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

internal object MusicPlaybackPlayerHolder {
    @Volatile private var sharedPlayer: ExoPlayer? = null

    @Synchronized
    fun getOrCreate(context: Context): ExoPlayer {
        sharedPlayer?.let { return it }
        val appContext = context.applicationContext
        val httpDataSource = DefaultHttpDataSource.Factory()
            .setUserAgent("K-Tele-Player/1.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
        val player = ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(appContext, httpDataSource)))
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true
                )
                setHandleAudioBecomingNoisy(true)
            }
        sharedPlayer = player
        return player
    }

    @Synchronized
    fun release(player: ExoPlayer) {
        if (sharedPlayer === player) sharedPlayer = null
        runCatching { player.release() }
    }
}

internal fun ensureMusicPlaybackService(context: Context) {
    val intent = Intent(context, MusicPlaybackService::class.java)
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
        else context.startService(intent)
    }.onFailure { android.util.Log.e("KTelePlayer", "Could not start music playback service", it) }
}

class MusicPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var sessionPlayer: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()
        val player = MusicPlaybackPlayerHolder.getOrCreate(this)
        sessionPlayer = player
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        sessionPlayer?.let(MusicPlaybackPlayerHolder::release)
        sessionPlayer = null
        super.onDestroy()
    }
}
