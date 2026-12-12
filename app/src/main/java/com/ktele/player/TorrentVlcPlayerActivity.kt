package com.ktele.player

import android.app.Activity
import android.app.AlertDialog
import android.media.AudioManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import androidx.media3.datasource.DataSpec
import org.drinkless.tdlib.TdApi
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import com.github.se_bastiaan.torrentstream.Torrent
import fi.iki.elonen.NanoHTTPD
import kotlin.math.abs
import kotlin.math.roundToInt

class TorrentVlcPlayerActivity : Activity() {
    private var libVlc: LibVLC? = null
    private var player: MediaPlayer? = null
    private var exoFallbackPlayer: ExoPlayer? = null
    private var streamServer: NanoHTTPD? = null
    private val ui = Handler(Looper.getMainLooper())
    private var dragging = false
    private var passthrough = false
    private var streamUrl: String? = null
    private var qualityInfoBadge: TextView? = null
    private var timingBadge: TextView? = null
    private var controlsPanel: View? = null
    private var playerOpenedAtMs = 0L
    private var vlcStartedAtMs = 0L
    private var seekStartedAtMs = 0L
    private var seekStartedFromMs = 0L
    private var seekTargetMs = 0L
    private var seekBytesAtStart = 0L
    private var seekPending = false
    private var isRemoteTelegramStream = false
    private var playbackRequestedByUser = false
    private var telegramRetryAttempts = 0

    private fun nowMs(): Long = System.nanoTime() / 1_000_000L

    private fun elapsedLabel(ms: Long): String {
        val tenths = ms.coerceAtLeast(0L) / 100L
        return (tenths / 10L).toString() + "." + (tenths % 10L).toString() + "s"
    }

    private fun updateTimingBadgeVisibility() {
        val show = seekPending || (vlcStartedAtMs > 0L && controlsPanel?.visibility == View.VISIBLE)
        timingBadge?.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun setControlsVisible(visible: Boolean) {
        controlsPanel?.visibility = if (visible) View.VISIBLE else View.GONE
        updateTimingBadgeVisibility()
    }

    private fun dataSizeLabel(bytes: Long): String {
        val mb = 1024L * 1024L
        return if (bytes >= mb) {
            (bytes / mb).toString() + "." + ((bytes % mb) * 10L / mb).toString() + " MB"
        } else {
            (bytes / 1024L).toString() + " KB"
        }
    }

    private fun updateSeekTimingBadge() {
        if (seekStartedAtMs <= 0L) return
        val start = if (vlcStartedAtMs > 0L) "VLC start: " + elapsedLabel(vlcStartedAtMs - playerOpenedAtMs) else "VLC start: waiting"
        val seekTime = if (seekPending) "Seeking ${fmt(seekTargetMs)}" else "Seek ${fmt(seekTargetMs)}"
        val data = if (isRemoteTelegramStream) {
            "+" + dataSizeLabel((TorrentVlcSession.telegramBytesSentToVlc - seekBytesAtStart).coerceAtLeast(0L))
        } else {
            "data n/a"
        }
        timingBadge?.text = "$start\n$seekTime · ${elapsedLabel(nowMs() - seekStartedAtMs)} · $data"
        updateTimingBadgeVisibility()
    }

    private fun beginSeek(mp: MediaPlayer, targetMs: Long) {
        val length = mp.length
        if (length <= 0L) return
        seekStartedAtMs = nowMs()
        seekStartedFromMs = mp.time.coerceAtLeast(0L)
        seekTargetMs = targetMs.coerceIn(0L, length)
        seekBytesAtStart = TorrentVlcSession.telegramBytesSentToVlc
        seekPending = true
        updateSeekTimingBadge()
        mp.time = seekTargetMs
        ui.removeCallbacks(seekMetricsTicker)
        ui.post(seekMetricsTicker)
    }

    private val seekMetricsTicker = object : Runnable {
        override fun run() {
            if (!seekPending) return
            updateSeekTimingBadge()
            ui.postDelayed(this, 250L)
        }
    }

    private val loadingTicker = object : Runnable {
        override fun run() {
            val status = statusView ?: return
            if (status.visibility != View.VISIBLE) return
            val elapsed = nowMs() - playerOpenedAtMs
            if (isRemoteTelegramStream && elapsed >= 30_000L) {
                if (telegramRetryAttempts < 1) {
                    telegramRetryAttempts++
                    status.text = "VLC is still waiting for Telegram data. Restarting stream…"
                    ui.postDelayed({
                        if (player?.isPlaying != true) streamUrl?.let { retryTelegramStream(it) }
                    }, 500L)
                } else {
                    status.text = "VLC is stalled. Switching to compatible player…"
                    startTelegramExoFallback()
                }
                return
            }
            status.text = if (isRemoteTelegramStream) {
                val firstDataAt = TorrentVlcSession.firstTelegramDataAtMs
                val firstData = if (firstDataAt > 0L) "First data: " + elapsedLabel(firstDataAt - playerOpenedAtMs) else "Waiting for Telegram data: " + elapsedLabel(elapsed)
                "Waiting for VLC: " + elapsedLabel(elapsed) + "\n" + firstData + " · Sent to VLC: " + dataSizeLabel(TorrentVlcSession.telegramBytesSentToVlc)
            } else {
                "Starting VLC: " + elapsedLabel(elapsed)
            }
            ui.postDelayed(this, 500L)
        }
    }
    private var statusView: TextView? = null
    private var videoLayout: VLCVideoLayout? = null
    private var selectedSubtitleTrack = -1
    private var selectedSubtitleName: String? = null
    private var fillScreen = false
    private var subtitleColorName = "White"
    private val subtitleColorValues = linkedMapOf(
        "White" to "16777215",
        "Yellow" to "16776960",
        "Cyan" to "65535",
        "Green" to "65280"
    )
    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun pill(text: String, textSize: Float = 15f): TextView =
        TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            this.textSize = textSize
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                setColor(0xCC202124.toInt())
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), 0x66888888)
            }
            isClickable = true
            isFocusable = true
        }

    @Suppress("DEPRECATION")
    private fun enterImmersiveMode() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
    }

    private fun makeMedia(vlc: LibVLC, url: String): Media =
        Media(vlc, Uri.parse(url)).apply {
            addOption(":freetype-color=${subtitleColorValues[subtitleColorName] ?: "16777215"}")
            addOption(":freetype-outline-color=0")
            addOption(":freetype-outline-thickness=3")
            if (url.substringBefore('?').endsWith(".mkv", ignoreCase = true)) addOption(":demux=mkv")
            val referer = TorrentVlcSession.directReferer
            val userAgent = TorrentVlcSession.directUserAgent
            if (referer.isNotBlank()) addOption(":http-referrer=${referer}")
            if (userAgent.isNotBlank()) addOption(":http-user-agent=${userAgent}")
            if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                addOption(":network-caching=5000")
            }
        }

    private fun applyVideoAspect(mp: MediaPlayer) {
        if (!fillScreen) {
            mp.setAspectRatio(null)
            return
        }
        val width = videoLayout?.width?.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        val height = videoLayout?.height?.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
        val divisor = gcd(width, height).coerceAtLeast(1)
        mp.setAspectRatio("${width / divisor}:${height / divisor}")
    }

    private fun createVideoPlayer(
        url: String,
        resumeAtMs: Long = 0L,
        resumePlaying: Boolean = true,
        subtitleTrack: Int = selectedSubtitleTrack,
        autoPlay: Boolean = true
    ) {
        val video = videoLayout ?: return
        player?.let { old ->
            runCatching { old.stop() }
            runCatching { old.detachViews() }
            runCatching { old.release() }
        }
        runCatching { libVlc?.release() }

        val vlc = LibVLC(this, arrayListOf(
            "--network-caching=1000",
            "--file-caching=1000",
            "--avcodec-hw=any",
            "--freetype-color=${subtitleColorValues[subtitleColorName] ?: "16777215"}",
            "--freetype-outline-color=0",
            "--freetype-outline-thickness=3"
        ))
        libVlc = vlc
        val mp = MediaPlayer(vlc)
        player = mp
        mp.attachViews(video, null, false, false)
        mp.setEventListener { event ->
            if (event.type == MediaPlayer.Event.Playing) {
                ui.post {
                    if (player !== mp) return@post
                    if (vlcStartedAtMs == 0L) vlcStartedAtMs = nowMs()
                    telegramRetryAttempts = 0
                    statusView?.setOnClickListener(null)
                    val firstDataAt = TorrentVlcSession.firstTelegramDataAtMs
                    if (seekPending) {
                        updateSeekTimingBadge()
                    } else {
                        timingBadge?.text = if (isRemoteTelegramStream) {
                            val dataLabel = if (firstDataAt > 0L) "First data: " + elapsedLabel(firstDataAt - playerOpenedAtMs) else "First data: n/a"
                            dataLabel + "  ·  VLC start: " + elapsedLabel(vlcStartedAtMs - playerOpenedAtMs)
                        } else {
                            "VLC start: " + elapsedLabel(vlcStartedAtMs - playerOpenedAtMs)
                        }
                    }
                    updateTimingBadgeVisibility()
                    ui.removeCallbacks(loadingTicker)
                    statusView?.visibility = View.GONE
                    qualityInfoBadge?.takeIf { it.visibility == View.VISIBLE }?.let { badge ->
                        badge.animate().cancel()
                        badge.animate().alpha(0f).setDuration(350).withEndAction { badge.visibility = View.GONE }.start()
                    }
                    runCatching { applyVideoAspect(mp) }
                    if (resumeAtMs > 0L) runCatching { mp.time = resumeAtMs }
                    val trackId = selectedSubtitleName
                        ?.let { name -> mp.spuTracks?.firstOrNull { it.name == name }?.id }
                        ?: subtitleTrack
                    if (trackId >= 0) {
                        runCatching { mp.setSpuTrack(trackId) }
                        selectedSubtitleTrack = trackId
                    }
                    if (!playbackRequestedByUser || !resumePlaying) {
                        playbackRequestedByUser = false
                        runCatching { mp.pause() }
                    }
                }
            } else if (event.type == MediaPlayer.Event.TimeChanged) {
                ui.post {
                    if (player !== mp || !seekPending) return@post
                    val reachedTarget = if (seekTargetMs >= seekStartedFromMs) {
                        mp.time >= (seekTargetMs - 2_000L).coerceAtLeast(0L)
                    } else {
                        mp.time <= seekTargetMs + 2_000L
                    }
                    if (reachedTarget) {
                        seekPending = false
                        ui.removeCallbacks(seekMetricsTicker)
                        updateSeekTimingBadge()
                    }
                }
            } else if (event.type == MediaPlayer.Event.EncounteredError) {
                ui.post {
                    if (player !== mp) return@post
                    ui.removeCallbacks(loadingTicker)
                    val status = statusView ?: return@post
                    if (isRemoteTelegramStream && telegramRetryAttempts < 1) {
                        telegramRetryAttempts++
                        status.text = "Telegram stream failed to start. Retrying…"
                        status.visibility = View.VISIBLE
                        ui.postDelayed({ if (player === mp) retryTelegramStream(url) }, 800L)
                    } else {
                        status.text = "VLC could not start this Telegram stream. Switching players…"
                        status.visibility = View.VISIBLE
                        startTelegramExoFallback()
                    }
                }
            }
        }
        val media = makeMedia(vlc, url)
        mp.media = media
        media.release()
        playbackRequestedByUser = autoPlay && resumePlaying
        if (autoPlay) {
            mp.play()
        } else {
            ui.removeCallbacks(loadingTicker)
            statusView?.apply {
                text = "Ready — press Play to start"
                visibility = View.VISIBLE
            }
        }
    }

    private fun startTelegramExoFallback() {
        if (exoFallbackPlayer != null) return
        val fileId = TorrentVlcSession.telegramFileId
        val fetch = TorrentVlcSession.telegramFetch
        val fileSize = TorrentVlcSession.size
        if (fileId == null || fetch == null || fileSize <= 0L) {
            statusView?.apply { text = "Telegram file data is unavailable for fallback playback."; visibility = View.VISIBLE }
            return
        }
        ui.removeCallbacks(loadingTicker)
        runCatching {
            player?.let { old -> runCatching { old.stop() }; runCatching { old.detachViews() }; runCatching { old.release() } }
            player = null
            runCatching { libVlc?.release() }
            libVlc = null
            runCatching { streamServer?.stop() }
            streamServer = null
            val sourceFactory = DataSource.Factory {
                TdFileDataSource({ request -> fetch(request) }, fileId, fileSize)
            }
            val uri = Uri.Builder()
                .scheme("td")
                .authority("file")
                .appendPath(fileId.toString())
                .appendPath(TorrentVlcSession.title)
                .build()
            val mediaItem = MediaItem.Builder()
                .setUri(uri)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(TorrentVlcSession.title).build())
                .build()
            val exo = ExoPlayer.Builder(this).build()
            exoFallbackPlayer = exo
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    Toast.makeText(this@TorrentVlcPlayerActivity, "Telegram playback failed: " + error.errorCodeName, Toast.LENGTH_LONG).show()
                }
            })
            val view = PlayerView(this).apply {
                player = exo
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
            }
            exo.setMediaSource(ProgressiveMediaSource.Factory(sourceFactory).createMediaSource(mediaItem))
            exo.prepare()
            exo.playWhenReady = true
            setContentView(view)
            Toast.makeText(this, "VLC stalled; trying compatible playback.", Toast.LENGTH_LONG).show()
        }.onFailure { error ->
            statusView?.apply { text = "Compatible playback failed: " + (error.message ?: error.javaClass.simpleName); visibility = View.VISIBLE }
        }
    }

    private fun retryTelegramStream(url: String) {
        playerOpenedAtMs = nowMs()
        vlcStartedAtMs = 0L
        statusView?.apply { text = "Retrying Telegram stream…"; visibility = View.VISIBLE; isClickable = false; setOnClickListener(null) }
        runCatching {
            createVideoPlayer(url)
            ui.removeCallbacks(loadingTicker)
            ui.postDelayed(loadingTicker, 100L)
        }.onFailure { error -> statusView?.apply { text = "Retry failed: " + (error.message ?: error.javaClass.simpleName); visibility = View.VISIBLE } }
    }

    private fun changeSubtitleColor(name: String) {
        subtitleColorName = name
        getSharedPreferences("player_settings", MODE_PRIVATE)
            .edit().putString("subtitle_color", name).apply()
        val mp = player ?: return
        val url = streamUrl ?: return
        val position = mp.time.coerceAtLeast(0L)
        val wasPlaying = mp.isPlaying
        val activeTrack = mp.spuTrack
        mp.spuTracks?.firstOrNull { it.id == activeTrack }?.let {
            selectedSubtitleTrack = it.id
            selectedSubtitleName = it.name
        }
        try {
            createVideoPlayer(url, position, wasPlaying, selectedSubtitleTrack, autoPlay = wasPlaying || position > 0L)
        } catch (e: Throwable) {
            Toast.makeText(this, "Subtitle color could not be changed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun fmt(ms: Long): String {
        val s = ms / 1000
        val h = s / 3600; val m = (s % 3600) / 60; val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
    }

    private fun pick(title: String, tracks: Array<MediaPlayer.TrackDescription>?, set: (Int) -> Unit) {
        if (tracks == null || tracks.isEmpty()) {
            Toast.makeText(this, "Tracks ഇല്ല", Toast.LENGTH_SHORT).show(); return
        }
        AlertDialog.Builder(this@TorrentVlcPlayerActivity).setTitle(title)
            .setItems(tracks.map { it.name ?: "Track ${it.id}" }.toTypedArray()) { _, i -> set(tracks[i].id) }
            .show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playerOpenedAtMs = TorrentVlcSession.playbackRequestedAtMs.takeIf { it > 0L } ?: nowMs()
        subtitleColorName = getSharedPreferences("player_settings", MODE_PRIVATE)
            .getString("subtitle_color", "White")
            ?.takeIf { it in subtitleColorValues }
            ?: "White"
        enterImmersiveMode()
        window.decorView.setOnSystemUiVisibilityChangeListener { enterImmersiveMode() }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val video = VLCVideoLayout(this)
        videoLayout = video
        val status = TextView(this).apply {
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            textSize = 16f
            text = "Connecting to video…"
            visibility = View.VISIBLE
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setBackgroundColor(0xAA000000.toInt())
        }
        statusView = status
        val seek = SeekBar(this).apply { max = 1000 }
        val time = TextView(this).apply {
            setTextColor(Color.WHITE)
            text = "--:-- / --:--"
            textSize = 12f
            gravity = Gravity.CENTER_VERTICAL
        }
        val bBack = pill("‹")
        val title = TextView(this).apply {
            text = TorrentVlcSession.title.ifBlank { "Now Playing" }
            setTextColor(Color.WHITE)
            textSize = 16f
            maxLines = 1
            setPadding(dp(14), 0, dp(8), 0)
        }
        val bPlay = pill("Ⅱ", 22f)
        val bBack10 = pill("↶ 10")
        val bForward10 = pill("10 ↷")
        val bAudio = pill("Audio")
        val bTracks = pill("Tracks")
        val bSubs = pill("Subtitles")
        val bColor = pill("Color")
        val bFit = pill("Aspect: Fit")
        val bLock = pill("Lock")
        val unlock = pill("🔒 Locked · Tap to unlock").apply { visibility = View.GONE }
        val gestureHint = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(12), dp(18), dp(12))
            background = GradientDrawable().apply {
                setColor(0xDD101010.toInt())
                cornerRadius = dp(18).toFloat()
            }
            visibility = View.GONE
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setBackgroundColor(0xCC101010.toInt())
            addView(bBack, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
            addView(title, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(bBack10, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(28) })
            addView(bPlay, LinearLayout.LayoutParams(dp(72), dp(72)))
            addView(bForward10, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = dp(28) })
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            listOf(bAudio, bTracks, bSubs, bColor).forEach {
                addView(it, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                })
            }
        }
        val actions2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(bFit, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
            addView(bLock, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(6) })
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xDD101010.toInt())
            setPadding(dp(22), dp(8), dp(22), dp(12))
            addView(seek, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(time, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(actions, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
            addView(actions2, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(6) })
        }
        val controls = FrameLayout(this).apply {
            addView(header, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP))
            addView(center, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
            addView(bottom, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        }
        controlsPanel = controls
        val qualityBadge = TextView(this).apply {
            text = TorrentVlcSession.qualityInfo
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(14), dp(9), dp(14), dp(9))
            background = GradientDrawable().apply {
                setColor(0xCC202124.toInt())
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0x66888888)
            }
            visibility = if (text.toString().isBlank()) View.GONE else View.VISIBLE
        }
        qualityInfoBadge = qualityBadge
        val timing = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(12), dp(7), dp(12), dp(7))
            background = GradientDrawable().apply {
                setColor(0xCC202124.toInt())
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0x66888888)
            }
            visibility = View.GONE
        }
        timingBadge = timing
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(video, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(controls, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(qualityBadge, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
                topMargin = dp(64)
                marginStart = dp(12)
                marginEnd = dp(12)
            })
            addView(timing, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
                topMargin = dp(112)
                marginStart = dp(12)
                marginEnd = dp(12)
            })
            addView(gestureHint, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
            addView(unlock, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
                topMargin = dp(14)
                marginEnd = dp(16)
            })
            addView(status, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
        setContentView(root)
        var controlsLocked = false
        fun toggleControls() {
            if (!controlsLocked) {
                setControlsVisible(controls.visibility != View.VISIBLE)
            }
        }
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        var downX = 0f
        var downY = 0f
        var startBrightness = 0.5f
        var startVolume = 0
        var adjusting = false
        video.setOnTouchListener { view, event ->
            if (controlsLocked) return@setOnTouchListener true
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    adjusting = false
                    startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val windowBrightness = window.attributes.screenBrightness
                    startBrightness = if (windowBrightness >= 0f) {
                        windowBrightness
                    } else {
                        runCatching {
                            Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
                        }.getOrDefault(0.5f)
                    }
                    true
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (!adjusting && abs(dy) > dp(20) && abs(dy) > abs(dx)) adjusting = true
                    if (adjusting) {
                        val fraction = (-dy / view.height.coerceAtLeast(1)).coerceIn(-1f, 1f)
                        if (downX < view.width / 2f) {
                            val value = (startBrightness + fraction).coerceIn(0.05f, 1f)
                            val params = window.attributes
                            params.screenBrightness = value
                            window.attributes = params
                            gestureHint.text = "Brightness ${(value * 100).roundToInt()}%"
                        } else {
                            val volume = (startVolume + fraction * maxVolume).roundToInt().coerceIn(0, maxVolume)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                            gestureHint.text = "Volume ${(volume * 100f / maxVolume).roundToInt()}%"
                        }
                        gestureHint.visibility = View.VISIBLE
                    }
                    true
                }
                android.view.MotionEvent.ACTION_UP -> {
                    if (adjusting) {
                        ui.postDelayed({ gestureHint.visibility = View.GONE }, 1_000)
                    } else {
                        toggleControls()
                    }
                    true
                }
                android.view.MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }
        unlock.setOnClickListener {
            controlsLocked = false
            unlock.visibility = View.GONE
            setControlsVisible(true)
        }

        try {
            val currentTorrent = TorrentVlcSession.torrent
            val videoFile = TorrentVlcSession.videoFile
            val localTelegramFile = TorrentVlcSession.localFile
            val telegramFileId = TorrentVlcSession.telegramFileId
            val telegramFetch = TorrentVlcSession.telegramFetch
            val currentSize = TorrentVlcSession.size
            val directMediaUrl = TorrentVlcSession.directUrl
            val url = when {
                !directMediaUrl.isNullOrBlank() -> directMediaUrl
                currentTorrent != null && videoFile?.isFile == true -> {
                    val size = currentSize.takeIf { it > 0L } ?: videoFile.length()
                    val server = TorrentVlcStreamServer(currentTorrent, videoFile, size)
                    server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
                    streamServer = server
                    "http://127.0.0.1:${server.listeningPort}" + videoStreamPath(videoFile.name)
                }
                localTelegramFile?.isFile == true -> Uri.fromFile(localTelegramFile).toString()
                telegramFileId != null && telegramFetch != null && currentSize > 0L -> {
                    isRemoteTelegramStream = true
                    val server = TelegramVlcStreamServer(telegramFetch, telegramFileId, currentSize, TorrentVlcSession.title)
                    server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
                    streamServer = server
                    "http://127.0.0.1:${server.listeningPort}" + videoStreamPath(TorrentVlcSession.title)
                }
                else -> {
                    status.visibility = View.VISIBLE
                    status.text = "Telegram video data is unavailable. Reopen the video and try again."
                    return
                }
            }
            status.text = "Waiting for video data…"
            status.visibility = View.VISIBLE
            streamUrl = url
            createVideoPlayer(url, autoPlay = false)
                val hideControls = object : Runnable {
                    override fun run() {
                        if (player?.isPlaying == true && !dragging) setControlsVisible(false)
                    }
                }
                fun scheduleControlsHide() {
                    ui.removeCallbacks(hideControls)
                    if (player?.isPlaying == true) ui.postDelayed(hideControls, 4_000)
                }
                fun updatePlayButton() {
                    bPlay.text = if (player?.isPlaying == true) "Ⅱ" else "▶"
                }
                bBack.setOnClickListener { finish() }
                bFit.setOnClickListener {
                    fillScreen = !fillScreen
                    player?.let { applyVideoAspect(it) }
                    bFit.text = if (fillScreen) "Aspect: Fill" else "Aspect: Fit"
                }
                bLock.setOnClickListener {
                    controlsLocked = true
                    setControlsVisible(false)
                    unlock.visibility = View.VISIBLE
                }
                bPlay.setOnClickListener {
                    val activePlayer = player
                    if (activePlayer != null && playbackRequestedByUser) {
                        playbackRequestedByUser = false
                        activePlayer.pause()
                        bPlay.text = "▶"
                        statusView?.visibility = View.GONE
                        ui.removeCallbacks(loadingTicker)
                    } else if (activePlayer != null) {
                        playbackRequestedByUser = true
                        playerOpenedAtMs = nowMs()
                        vlcStartedAtMs = 0L
                        statusView?.apply { text = "Starting VLC…"; visibility = View.VISIBLE }
                        ui.removeCallbacks(loadingTicker)
                        activePlayer.play()
                        bPlay.text = "Ⅱ"
                        ui.postDelayed(loadingTicker, 100L)
                    }
                    setControlsVisible(true)
                    scheduleControlsHide()
                }
                fun seekBy(deltaMs: Long) {
                    val mp = player ?: return
                    val length = mp.length
                    if (length <= 0L) return
                    val target = (mp.time + deltaMs).coerceIn(0L, length)
                    time.text = "Seeking…"
                    beginSeek(mp, target)
                    setControlsVisible(true)
                    scheduleControlsHide()
                }
                bBack10.setOnClickListener { seekBy(-10_000L) }
                bForward10.setOnClickListener { seekBy(10_000L) }
                // Stereo: VLC ശബ്ദം ഡീകോഡ് ചെയ്ത് ഫോൺ/ഹെഡ്‌ഫോണിൽ. Dolby: HDMI/receiver-ലേക്ക് E-AC-3 passthrough
                bAudio.setOnClickListener {
                    passthrough = !passthrough
                    player?.setAudioDigitalOutputEnabled(passthrough)
                    bAudio.text = if (passthrough) "Dolby" else "Stereo"
                }
                bTracks.setOnClickListener {
                    pick("Audio track", player?.audioTracks) { id -> player?.setAudioTrack(id) }
                }
                bSubs.setOnClickListener {
                    val tracks = player?.spuTracks
                    pick("Subtitles", tracks) { id ->
                        selectedSubtitleTrack = id
                        selectedSubtitleName = tracks?.firstOrNull { it.id == id }?.name
                        player?.setSpuTrack(id)
                    }
                }
                bColor.setOnClickListener {
                    val colors = subtitleColorValues.keys.toTypedArray()
                    AlertDialog.Builder(this@TorrentVlcPlayerActivity)
                        .setTitle("Subtitle text color")
                        .setSingleChoiceItems(colors, colors.indexOf(subtitleColorName)) { dialog, which ->
                            val selected = colors[which]
                            changeSubtitleColor(selected)
                            Toast.makeText(this@TorrentVlcPlayerActivity, "Subtitle color: $selected", Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
                seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {}
                    override fun onStartTrackingTouch(s: SeekBar?) { dragging = true }
                    override fun onStopTrackingTouch(s: SeekBar?) {
                        dragging = false
                        time.text = "Seeking…"
                        player?.let { mp -> beginSeek(mp, (s?.progress ?: 0) * mp.length / 1000L) }
                        scheduleControlsHide()
                    }
                })
                updatePlayButton()
                ui.post(object : Runnable {
                    override fun run() {
                        val mp = player
                        val len = mp?.length ?: 0L
                        if (mp != null && len > 0 && !dragging) {
                            seek.progress = (mp.time * 1000 / len).toInt()
                            time.text = fmt(mp.time) + " / " + fmt(len)
                        }
                        ui.postDelayed(this, 500)
                    }
                })
                scheduleControlsHide()
            } catch (e: Exception) {
            status.visibility = View.VISIBLE
            status.text = "Error: " + (e.message ?: e.javaClass.simpleName)
        }
    }

    override fun onDestroy() {
        ui.removeCallbacksAndMessages(null)
        player?.let { mp ->
            runCatching { mp.stop() }
            runCatching { mp.detachViews() }
            runCatching { mp.release() }
        }
        player = null
        runCatching { exoFallbackPlayer?.release() }
        exoFallbackPlayer = null
        runCatching { libVlc?.release() }
        libVlc = null
        runCatching { streamServer?.stop() }
        streamServer = null
        if (isFinishing && !isChangingConfigurations) TorrentVlcSession.stopAndClear()
        super.onDestroy()
    }
}

internal object TorrentVlcSession {
    @Volatile var playbackRequestedAtMs: Long = 0L
    @Volatile var firstTelegramDataAtMs: Long = 0L
    @Volatile var telegramBytesSentToVlc: Long = 0L
    @Volatile var torrent: Torrent? = null
    @Volatile var videoFile: File? = null
    @Volatile var localFile: File? = null
    @Volatile var telegramFileId: Int? = null
    @Volatile var telegramFetch: ((TdApi.Function<*>) -> TdApi.Object?)? = null
    @Volatile var size: Long = 0L
    @Volatile var directUrl: String? = null
    @Volatile var directReferer: String = ""
    @Volatile var directUserAgent: String = ""
    @Volatile var title: String = ""
    @Volatile var qualityInfo: String = ""
    @Volatile var stopTorrent: (() -> Unit)? = null

    fun openDirect(url: String, videoTitle: String, referer: String = "", userAgent: String = "") {
        clearFields()
        directUrl = url
        directReferer = referer
        directUserAgent = userAgent
        title = videoTitle
    }

    fun open(source: Torrent, file: File, fileSize: Long, videoTitle: String, qualityInfo: String = "", onStop: () -> Unit) {
        clearFields()
        torrent = source
        videoFile = file
        size = fileSize
        title = videoTitle
        this.qualityInfo = qualityInfo
        stopTorrent = onStop
    }

    fun openTelegram(fileId: Int, fileSize: Long, videoTitle: String, downloadedFile: File?, qualityInfo: String = "", fetch: (TdApi.Function<*>) -> TdApi.Object?) {
        clearFields()
        telegramFileId = fileId
        localFile = downloadedFile
        size = fileSize
        title = videoTitle
        this.qualityInfo = qualityInfo
        telegramFetch = fetch
    }

    @Synchronized
    fun noteTelegramData(fileId: Int, byteCount: Int) {
        if (telegramFileId != fileId || byteCount <= 0) return
        if (firstTelegramDataAtMs == 0L) firstTelegramDataAtMs = System.nanoTime() / 1_000_000L
        telegramBytesSentToVlc += byteCount.toLong()
    }

    private fun clearFields() {
        playbackRequestedAtMs = System.nanoTime() / 1_000_000L
        firstTelegramDataAtMs = 0L
        telegramBytesSentToVlc = 0L
        torrent = null
        videoFile = null
        localFile = null
        telegramFileId = null
        telegramFetch = null
        size = 0L
        directUrl = null
        directReferer = ""
        directUserAgent = ""
        title = ""
        qualityInfo = ""
        stopTorrent = null
    }

    fun stopAndClear() {
        val callback = stopTorrent
        clearFields()
        runCatching { callback?.invoke() }
    }
}

private fun videoStreamPath(fileName: String): String {
    val extension = File(fileName).extension.lowercase()
    return if (extension.matches(Regex("[a-z0-9]{1,8}"))) "/video." + extension else "/video"
}

private fun videoStreamMimeType(fileName: String): String = when (File(fileName).extension.lowercase()) {
    "mkv" -> "video/x-matroska"
    "mp4", "m4v" -> "video/mp4"
    "webm" -> "video/webm"
    "mov" -> "video/quicktime"
    "avi" -> "video/x-msvideo"
    "ts", "m2ts" -> "video/mp2t"
    "mpg", "mpeg" -> "video/mpeg"
    "3gp" -> "video/3gpp"
    else -> "application/octet-stream"
}

private class TorrentVlcStreamServer(
    private val torrent: Torrent,
    private val videoFile: File,
    fileSize: Long
) : NanoHTTPD("127.0.0.1", 0) {
    private val contentSize = maxOf(fileSize, videoFile.length())

    override fun serve(session: IHTTPSession): Response {
        if (contentSize <= 0L) {
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Torrent file size is not ready")
        }
        val rangeHeader = session.headers["range"]
        var start = 0L
        var end = contentSize - 1L
        if (!rangeHeader.isNullOrBlank()) {
            if (!rangeHeader.startsWith("bytes=")) {
                return newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, "text/plain", "")
            }
            val parts = rangeHeader.removePrefix("bytes=").split("-", limit = 2)
            val left = parts.getOrNull(0).orEmpty().trim()
            val right = parts.getOrNull(1).orEmpty().trim()
            if (left.isBlank()) {
                val suffix = right.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                start = (contentSize - suffix).coerceAtLeast(0L)
            } else {
                start = left.toLongOrNull() ?: 0L
                end = right.toLongOrNull() ?: end
            }
        }
        if (start >= contentSize || end < start) {
            val response = newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, "text/plain", "")
            response.addHeader("Content-Range", "bytes */" + contentSize)
            return response
        }
        end = end.coerceAtMost(contentSize - 1L)
        val length = end - start + 1L
        val responseStatus = if (rangeHeader.isNullOrBlank()) Response.Status.OK else Response.Status.PARTIAL_CONTENT
        val response = newFixedLengthResponse(
            responseStatus,
            videoStreamMimeType(videoFile.name),
            TorrentPieceInputStream(torrent, videoFile, start, length),
            length
        )
        response.addHeader("Accept-Ranges", "bytes")
        if (!rangeHeader.isNullOrBlank()) response.addHeader("Content-Range", "bytes " + start + "-" + end + "/" + contentSize)
        return response
    }
}

private class TelegramVlcStreamServer(private val fetch: (TdApi.Function<*>) -> TdApi.Object?, private val fileId: Int, fileSize: Long, private val fileName: String) : NanoHTTPD("127.0.0.1", 0) {
    private val contentSize = fileSize
    override fun serve(session: IHTTPSession): Response {
        if (contentSize <= 0L) return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Telegram file size is not ready")
        val rangeHeader = session.headers["range"]
        var start = 0L
        var end = contentSize - 1L
        if (!rangeHeader.isNullOrBlank()) {
            if (!rangeHeader.startsWith("bytes=")) return newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, "text/plain", "")
            val parts = rangeHeader.removePrefix("bytes=").split("-", limit = 2)
            val left = parts.getOrNull(0).orEmpty().trim()
            val right = parts.getOrNull(1).orEmpty().trim()
            if (left.isBlank()) start = (contentSize - (right.toLongOrNull()?.coerceAtLeast(0L) ?: 0L)).coerceAtLeast(0L)
            else { start = left.toLongOrNull() ?: 0L; end = right.toLongOrNull() ?: end }
        }
        if (start >= contentSize || end < start) {
            val response = newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, "text/plain", "")
            response.addHeader("Content-Range", "bytes */" + contentSize)
            return response
        }
        end = end.coerceAtMost(contentSize - 1L)
        val length = end - start + 1L
        val status = if (rangeHeader.isNullOrBlank()) Response.Status.OK else Response.Status.PARTIAL_CONTENT
        val response = newFixedLengthResponse(status, videoStreamMimeType(fileName), TelegramVlcInputStream(fetch, fileId, contentSize, start, length), length)
        response.addHeader("Accept-Ranges", "bytes")
        if (!rangeHeader.isNullOrBlank()) response.addHeader("Content-Range", "bytes " + start + "-" + end + "/" + contentSize)
        return response
    }
}

private class TelegramVlcInputStream(fetch: (TdApi.Function<*>) -> TdApi.Object?, fileId: Int, fileSize: Long, start: Long, length: Long) : InputStream() {
    private val source = TdFileDataSource(fetch, fileId, fileSize)
    private var remaining = length
    init {
        val spec = DataSpec.Builder().setUri(Uri.parse("https://telegram-vlc.local/video")).setPosition(start).setLength(length).build()
        remaining = minOf(remaining, source.open(spec))
    }
    override fun read(): Int { val one = ByteArray(1); return if (read(one, 0, 1) <= 0) -1 else one[0].toInt() and 0xFF }
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining <= 0L) return -1
        val count = source.read(buffer, offset, minOf(length.toLong(), remaining).toInt())
        if (count == C.RESULT_END_OF_INPUT) return -1
        if (count <= 0) throw IOException("Telegram returned no video bytes")
        remaining -= count.toLong()
        return count
    }
    override fun close() { source.close() }
}

private class TorrentPieceInputStream(
    private val torrent: Torrent,
    private val file: File,
    start: Long,
    private var remaining: Long
) : InputStream() {
    private var position = start
    private var randomAccessFile: RandomAccessFile? = null
    private val pieceLength = runCatching {
        torrent.getTorrentHandle().torrentFile().pieceLength().toLong()
    }.getOrDefault(0L)
    private var lastPriorityPiece = -1L
    private var lastPriorityUpdateMs = 0L

    override fun read(): Int {
        val one = ByteArray(1)
        return if (read(one, 0, 1) <= 0) -1 else one[0].toInt() and 0xFF
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining <= 0L) return -1
        val pieceOffset = if (pieceLength > 0L) (position / pieceLength) * pieceLength else position
        var waitedMs = 0L
        while (!torrent.hasBytes(pieceOffset)) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (pieceOffset != lastPriorityPiece || now - lastPriorityUpdateMs >= 1_000L) {
                torrent.setInterestedBytes(position)
                lastPriorityPiece = pieceOffset
                lastPriorityUpdateMs = now
            }
            try {
                Thread.sleep(75L)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("Torrent streaming was interrupted", e)
            }
            waitedMs += 75L
            if (waitedMs > 180_000L) throw IOException("Timed out waiting for torrent data")
        }
        val untilPieceEnd = if (pieceLength > 0L) pieceLength - (position % pieceLength) else length.toLong()
        val chunkLength = minOf(length.toLong(), remaining, untilPieceEnd).toInt()
        val fileReader = randomAccessFile ?: RandomAccessFile(file, "r").also { randomAccessFile = it }
        fileReader.seek(position)
        val count = fileReader.read(buffer, offset, chunkLength)
        if (count <= 0) throw IOException("Torrent piece is marked ready but its file bytes are unavailable")
        position += count.toLong()
        remaining -= count.toLong()
        return count
    }

    override fun close() {
        randomAccessFile?.close()
        randomAccessFile = null
    }
}
