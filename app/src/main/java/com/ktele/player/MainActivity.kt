package com.ktele.player

import android.app.Activity
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.media.AudioManager
import android.widget.Toast
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebSettings

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.viewinterop.AndroidView

import coil.compose.AsyncImage

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerNotificationManager
import androidx.media3.ui.PlayerView
import androidx.media3.session.MediaSession

import org.json.JSONObject

import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi

import com.github.se_bastiaan.torrentstream.StreamStatus
import com.github.se_bastiaan.torrentstream.Torrent
import com.github.se_bastiaan.torrentstream.TorrentOptions
import com.github.se_bastiaan.torrentstream.TorrentStream
import com.github.se_bastiaan.torrentstream.listeners.TorrentListener

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil


private class MediaPlaybackNotificationController(
    private val activity: Activity
) {
    companion object {
        private const val CHANNEL_ID = "k_universe_media"
        private const val NOTIFICATION_ID = 7001
    }
    /**
     * SystemUI renders media artwork inside a compact square slot. The app logo
     * is also used as the launcher/banner artwork and can be wider than that
     * slot, so prepare a square, high-resolution copy for the notification.
     * This keeps the K Universe mark readable instead of letterboxing it into
     * a narrow thumbnail.
     */
    private val artwork: Bitmap? by lazy {
        BitmapFactory.decodeResource(activity.resources, R.drawable.ktele_player_logo)
            ?.let(::createNotificationArtwork)
    }

    private fun createNotificationArtwork(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val square = Bitmap.createBitmap(source, left, top, side, side)
        return if (square.width == 512 && square.height == 512) {
            square
        } else {
            Bitmap.createScaledBitmap(square, 512, 512, true)
        }
    }
    private val notificationManager: PlayerNotificationManager
    private var activePlayer: Player? = null
    private var mediaSession: MediaSession? = null
    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "K Universe media playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Playback controls for K Universe audio and video"
                setShowBadge(false)
            }
            activity.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
        notificationManager = PlayerNotificationManager.Builder(
            activity, NOTIFICATION_ID, CHANNEL_ID
        ).setMediaDescriptionAdapter(
            object : PlayerNotificationManager.MediaDescriptionAdapter {
                override fun getCurrentContentTitle(player: Player): CharSequence =
                    player.mediaMetadata.title ?: "K Universe"
                override fun getCurrentContentText(player: Player): CharSequence? =
                    player.mediaMetadata.artist ?: player.mediaMetadata.albumTitle
                override fun createCurrentContentIntent(player: Player): PendingIntent =
                    PendingIntent.getActivity(
                        activity,
                        NOTIFICATION_ID,
                        Intent(activity, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                override fun getCurrentLargeIcon(
                    player: Player,
                    callback: PlayerNotificationManager.BitmapCallback
                ): Bitmap? = artwork
            }
        ).setSmallIconResourceId(R.drawable.ktele_player_logo).build()
    }
    fun attach(player: Player) {
        if (activePlayer === player) return
        runCatching { detach(activePlayer) }
        activePlayer = player
        // Media controls are optional. A failure here must never close the app.
        try {
            mediaSession = MediaSession.Builder(activity, player)
                .setId("ktele-media-" + System.identityHashCode(player))
                .build()
        } catch (error: Throwable) {
            android.util.Log.e("KTelePlayer", "Media session unavailable", error)
            mediaSession = null
        }
        try {
            notificationManager.setPlayer(player)
        } catch (error: Throwable) {
            android.util.Log.e("KTelePlayer", "Media notification unavailable", error)
        }
    }
    fun detach(player: Player?) {
        if (player == null || activePlayer !== player) return
        runCatching { notificationManager.setPlayer(null) }
        runCatching { mediaSession?.release() }
        mediaSession = null
        activePlayer = null
    }
    fun release() {
        notificationManager.setPlayer(null)
        mediaSession?.release()
        mediaSession = null
        activePlayer = null
    }
}


private const val SUBTITLE_PREFERENCES = "subtitle_preferences"
private const val SUBTITLE_COLOR_KEY = "subtitle_color"
private const val DEFAULT_SUBTITLE_COLOR_ID = "white"

private data class SubtitleColorPreset(
    val id: String,
    val label: String,
    val color: Long
)

private val subtitleColorPresets = listOf(
    SubtitleColorPreset("white", "White", 0xFFFFFFFF),
    SubtitleColorPreset("yellow", "Yellow", 0xFFFFD54F),
    SubtitleColorPreset("cyan", "Cyan", 0xFF4DD0E1),
    SubtitleColorPreset("green", "Green", 0xFF8BC34A)
)

private fun subtitleCaptionStyle(foregroundColor: Int) =
    CaptionStyleCompat(
        foregroundColor,
        AndroidColor.TRANSPARENT,
        AndroidColor.TRANSPARENT,
        CaptionStyleCompat.EDGE_TYPE_OUTLINE,
        AndroidColor.BLACK,
        null
    )


private data class UiMetrics(
    val screenPadding: Dp,
    val cardPadding: Dp,
    val controlHeight: Dp,
    val logoSize: Dp,
    val mediaButtonHeight: Dp
)

@Composable
private fun rememberUiMetrics(): UiMetrics {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp.coerceAtLeast(320)

    return when {
        isTelevisionDevice(context) -> UiMetrics(
            screenPadding = 20.dp,
            cardPadding = 14.dp,
            controlHeight = 52.dp,
            logoSize = 112.dp,
            mediaButtonHeight = 58.dp
        )
        widthDp <= 360 -> UiMetrics(
            screenPadding = 12.dp,
            cardPadding = 12.dp,
            controlHeight = 48.dp,
            logoSize = 82.dp,
            mediaButtonHeight = 52.dp
        )
        widthDp <= 600 -> UiMetrics(
            screenPadding = 16.dp,
            cardPadding = 14.dp,
            controlHeight = 50.dp,
            logoSize = 96.dp,
            mediaButtonHeight = 56.dp
        )
        else -> UiMetrics(
            screenPadding = 24.dp,
            cardPadding = 18.dp,
            controlHeight = 54.dp,
            logoSize = 112.dp,
            mediaButtonHeight = 60.dp
        )
    }
}

@Composable
private fun AdaptiveLogo(
    modifier: Modifier = Modifier,
    sizeOverride: Dp? = null
) {
    val ui = rememberUiMetrics()
    AppLogo(modifier.size(sizeOverride ?: ui.logoSize))
}

private val kTeleColorScheme = darkColorScheme(
    primary = Color(0xFF13CFF0),
    onPrimary = Color(0xFF001117),
    primaryContainer = Color(0xFF082A37),
    onPrimaryContainer = Color(0xFFBDF5FF),
    secondary = Color(0xFFBD45F5),
    onSecondary = Color(0xFF21002E),
    secondaryContainer = Color(0xFF3B0D4D),
    onSecondaryContainer = Color(0xFFF5D8FF),
    background = Color(0xFF05060B),
    onBackground = Color(0xFFF3F5FF),
    surface = Color(0xFF0B0D16),
    onSurface = Color(0xFFF3F5FF),
    surfaceVariant = Color(0xFF171A28),
    onSurfaceVariant = Color(0xFFC0C5D7),
    outline = Color(0xFF3B4155),
    error = Color(0xFFFF6B84),
    onError = Color(0xFF2B0007)
)


private data class KUniverseSong(
    val title: String,
    val artist: String,
    val genres: Set<String> = emptySet(),
    val searchQuery: String = title,
    val sourceId: String? = null,
    val streamUrl: String? = null,
    val durationSeconds: Int = 0,
    val imageUrl: String? = null,
    val resultType: String = "song",
    val language: String? = null,
    val description: String? = null
)

private val kUniverseSongs = emptyList<KUniverseSong>()

private data class ResolvedMusicTrack(
    val streamUrls: List<String>,
    val durationSeconds: Int,
    val imageUrl: String?
)

private data class MusicHomeSection(
    val title: String,
    val query: String,
    val songs: List<KUniverseSong>
)

private data class MusicHomeData(
    val speedSongs: List<KUniverseSong>,
    val suggestedSongs: List<KUniverseSong>,
    val sections: List<MusicHomeSection>,
    val artists: List<KUniverseSong>
)

private const val MUSIC_API_BASE_URL = "https://music-api.albatross0071.workers.dev/api"


private fun musicApiJson(url: String): JSONObject? {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12_000
        readTimeout = 12_000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "K-Tele-Player/1.0")
        setRequestProperty("Origin", MUSIC_SITE_URL)
        setRequestProperty("Referer", MUSIC_SITE_URL)
    }
    return try {
        if (connection.responseCode !in 200..299) return null
        JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    } catch (_: Exception) {
        null
    } finally {
        connection.disconnect()
    }
}

private fun parseMusicSongResult(
    result: JSONObject,
    fallbackLanguage: String? = null,
    fallbackArtist: String? = null
): KUniverseSong? {
    val title = listOf(result.optString("name"), result.optString("title"))
        .map { it.trim() }
        .firstOrNull { it.isNotBlank() }
        ?: return null
    val artists = result.optJSONObject("artists")?.optJSONArray("primary")
    val primaryArtists = buildList {
        if (artists != null) {
            for (index in 0 until artists.length()) {
                artists.optJSONObject(index)?.optString("name")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?.let(::add)
            }
        }
    }
    val artist = primaryArtists.joinToString(", ").ifBlank {
        listOf(
            result.optString("primaryArtists"),
            result.optString("artist"),
            fallbackArtist.orEmpty(),
            "Unknown artist"
        ).map { it.trim() }.firstOrNull { it.isNotBlank() } ?: "Unknown artist"
    }
    val images = result.optJSONArray("image")
    val imageUrl = images
        ?.optJSONObject(images.length() - 1)
        ?.optString("url")
        ?.takeIf { it.isNotBlank() }
        ?: result.optString("image").trim().takeIf { it.startsWith("http") }
    val language = result.optString("language").trim().ifBlank { fallbackLanguage }
    val description = listOf(
        result.optString("description"),
        result.optString("subtitle"),
        result.optString("album")
    ).map { it.trim() }.firstOrNull { it.isNotBlank() }
    return KUniverseSong(
        title = title,
        artist = artist,
        searchQuery = title,
        sourceId = result.optString("id").trim().takeIf { it.isNotBlank() },
        durationSeconds = result.optInt("duration", 0),
        imageUrl = imageUrl,
        resultType = "song",
        language = language,
        description = description
    )
}

private fun decodeMusicText(value: String): String =
    if ('&' !in value) value
    else android.text.Html.fromHtml(value, android.text.Html.FROM_HTML_MODE_LEGACY).toString()

private fun loadMusicHomeSongs(query: String, limit: Int): List<KUniverseSong> {
    val payload = musicApiJson(
        MUSIC_API_BASE_URL + "/search/songs?query=" + Uri.encode(query) + "&page=0&limit=" + limit
    ) ?: return emptyList()
    val results = payload.optJSONObject("data")?.optJSONArray("results") ?: return emptyList()
    return buildList {
        for (index in 0 until results.length()) {
            val song = results.optJSONObject(index)?.let { parseMusicSongResult(it) } ?: continue
            add(song.copy(title = decodeMusicText(song.title), artist = decodeMusicText(song.artist)))
        }
    }
}

private fun loadMusicHomeArtist(query: String): KUniverseSong? {
    val payload = musicApiJson(
        MUSIC_API_BASE_URL + "/search/artists?query=" + Uri.encode(query) + "&page=0&limit=3"
    ) ?: return null
    val results = payload.optJSONObject("data")?.optJSONArray("results") ?: return null
    val normalizedQuery = query.replace(".", "").replace(",", "").trim()
    val match = (0 until results.length())
        .mapNotNull { results.optJSONObject(it) }
        .firstOrNull {
            it.optString("name").replace(".", "").replace(",", "").contains(normalizedQuery, ignoreCase = true)
        } ?: results.optJSONObject(0) ?: return null
    val name = decodeMusicText(match.optString("name").trim()).ifBlank { query }
    val images = match.optJSONArray("image")
    val imageUrl = images
        ?.optJSONObject(images.length() - 1)
        ?.optString("url")
        ?.takeIf { it.startsWith("http") }
        ?: match.optString("image").takeIf { it.startsWith("http") }
    return KUniverseSong(
        title = name,
        artist = "Artist",
        sourceId = match.optString("id").takeIf { it.isNotBlank() },
        imageUrl = imageUrl,
        resultType = "artist"
    )
}

@Composable
private fun MusicPosterSection(
    section: MusicHomeSection,
    menuSongKey: String?,
    songKey: (KUniverseSong) -> String,
    onMenuChange: (String?) -> Unit,
    onPlay: (KUniverseSong, List<KUniverseSong>) -> Unit,
    onShowMore: (MusicHomeSection) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 26.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                section.title,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = { onShowMore(section) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Text("Show more", color = Color(0xFFCFD2DB), fontSize = 14.sp)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(section.songs, key = { "poster-${section.title}-${songKey(it)}" }) { song ->
                val key = songKey(song)
                Column(modifier = Modifier.width(158.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF191919))
                            .clickable { onPlay(song, section.songs) }
                    ) {
                        song.imageUrl?.let { image ->
                            AsyncImage(
                                model = image,
                                contentDescription = song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } ?: AppLogo(modifier = Modifier.fillMaxSize().padding(36.dp))
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.verticalGradient(0.56f to Color.Transparent, 1f to Color(0xCC000000))
                            )
                        )
                        Text(
                            "▶",
                            color = Color.White,
                            fontSize = 30.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            modifier = Modifier.weight(1f).clickable { onPlay(song, section.songs) }.padding(top = 5.dp)
                        ) {
                            Text(
                                song.artist.uppercase(),
                                color = Color(0xFFB0B4C0),
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                song.title,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box {
                            TextButton(
                                onClick = { onMenuChange(if (menuSongKey == key) null else key) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.width(26.dp)
                            ) { Text("⋮", color = Color.White, fontSize = 20.sp) }
                            DropdownMenu(
                                expanded = menuSongKey == key,
                                onDismissRequest = { onMenuChange(null) }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Play") },
                                    onClick = {
                                        onMenuChange(null)
                                        onPlay(song, section.songs)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicArtistsContent(
    artists: List<KUniverseSong>,
    onArtistClick: (KUniverseSong) -> Unit,
    modifier: Modifier = Modifier
) {
    if (artists.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF50E879))
        }
        return
    }
    Column(
        modifier = modifier.background(Color(0xFF080808)).verticalScroll(rememberScrollState()).padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "A R T I S T S",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 8.sp,
            modifier = Modifier.padding(top = 54.dp, bottom = 42.dp)
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            val featureSize = maxWidth * 0.51f
            val smallSize = (maxWidth - featureSize - 12.dp) / 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtistCircle(artists[0], featureSize, onArtistClick)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    artists.drop(1).take(4).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { ArtistCircle(it, smallSize, onArtistClick) }
                            if (pair.size == 1) Spacer(modifier = Modifier.size(smallSize))
                        }
                    }
                }
            }
        }
        artists.drop(5).forEach { artist ->
            ArtistCircle(artist, 150.dp, onArtistClick)
        }
    }
}

@Composable
private fun ArtistCircle(
    artist: KUniverseSong,
    size: Dp,
    onClick: (KUniverseSong) -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF202027))
            .clickable { onClick(artist) }
    ) {
        artist.imageUrl?.let { image ->
            AsyncImage(
                model = image,
                contentDescription = artist.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } ?: AppLogo(modifier = Modifier.fillMaxSize().padding(size * 0.22f))
    }
}

@Composable
private fun MusicHomeContent(
    speedSongs: List<KUniverseSong>,
    suggestedSongs: List<KUniverseSong>,
    sections: List<MusicHomeSection>,
    artists: List<KUniverseSong>,
    loading: Boolean,
    menuSongKey: String?,
    songKey: (KUniverseSong) -> String,
    isLiked: (KUniverseSong) -> Boolean,
    onMenuChange: (String?) -> Unit,
    onPlay: (KUniverseSong, List<KUniverseSong>) -> Unit,
    onToggleLike: (KUniverseSong) -> Unit,
    onShowMore: (MusicHomeSection) -> Unit,
    onArtistClick: (KUniverseSong) -> Unit,
    onShowAllArtists: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (loading && speedSongs.isEmpty() && suggestedSongs.isEmpty() && sections.all { it.songs.isEmpty() }) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF50E879))
        }
        return
    }
    if (speedSongs.isEmpty() && suggestedSongs.isEmpty() && sections.all { it.songs.isEmpty() }) {
        Column(
            modifier = modifier.padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Songs could not be loaded. Check your internet connection.", color = Color(0xFFB4D6B8))
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onRetry) { Text("Retry") }
        }
        return
    }
    val tileSize = 124.dp
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        if (speedSongs.isNotEmpty()) {
            item(key = "speed-title") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Speed List", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("Swipe →", color = Color(0xFFB0B4C0), fontSize = 14.sp)
                }
            }
            item(key = "speed-grid") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(speedSongs.chunked(3)) { column ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            column.forEach { song ->
                                Box(
                                    modifier = Modifier
                                        .size(tileSize)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF1A1A1A))
                                        .clickable { onPlay(song, speedSongs) }
                                ) {
                                    if (song.imageUrl != null) {
                                        AsyncImage(
                                            model = song.imageUrl,
                                            contentDescription = song.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AppLogo(modifier = Modifier.fillMaxSize().padding(24.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0.45f to Color.Transparent,
                                                    1f to Color(0xD0000000)
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            song.artist.uppercase(),
                                            color = Color(0xFFD6D6D6),
                                            fontSize = 9.sp,
                                            letterSpacing = 1.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            song.title,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (suggestedSongs.isNotEmpty()) {
            item(key = "suggested-title") {
                Text(
                    "Suggested for You",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 10.dp)
                )
            }
            items(suggestedSongs.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pair.forEach { song ->
                        val key = songKey(song)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (menuSongKey == key) Color(0xFF3A4152) else Color.Transparent)
                                .clickable { onPlay(song, suggestedSongs) }
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (song.imageUrl != null) {
                                AsyncImage(
                                    model = song.imageUrl,
                                    contentDescription = song.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(4.dp))
                                )
                            } else {
                                AppLogo(modifier = Modifier.size(52.dp))
                            }
                            Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(
                                    song.artist.uppercase(),
                                    color = Color(0xFFB0B4C0),
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    song.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box {
                                TextButton(
                                    onClick = { onMenuChange(if (menuSongKey == key) null else key) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.width(28.dp)
                                ) {
                                    Text("⋮", color = Color.White, fontSize = 20.sp)
                                }
                                DropdownMenu(
                                    expanded = menuSongKey == key,
                                    onDismissRequest = { onMenuChange(null) }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Play") },
                                        onClick = {
                                            onMenuChange(null)
                                            onPlay(song, suggestedSongs)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isLiked(song)) "Remove from Liked Songs" else "Add to Liked Songs") },
                                        onClick = {
                                            onToggleLike(song)
                                            onMenuChange(null)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        sections.forEach { section ->
            if (section.songs.isNotEmpty()) {
                item(key = "home-section-${section.title}") {
                    MusicPosterSection(
                        section = section,
                        menuSongKey = menuSongKey,
                        songKey = songKey,
                        onMenuChange = onMenuChange,
                        onPlay = onPlay,
                        onShowMore = onShowMore
                    )
                }
            }
        }
        if (artists.isNotEmpty()) {
            item(key = "home-artists-title") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 26.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Artists", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onShowAllArtists) { Text("See all", color = Color(0xFFCFD2DB)) }
                }
            }
            item(key = "home-artists-list") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(artists, key = { "artist-${songKey(it)}" }) { artist ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onArtistClick(artist) }
                        ) {
                            ArtistCircle(artist, 88.dp, onArtistClick)
                            Text(
                                artist.title,
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(96.dp).padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun loadMusicCollectionSongs(collection: KUniverseSong): List<KUniverseSong> {
    val sourceId = collection.sourceId?.takeIf { it.isNotBlank() } ?: return emptyList()
    val endpoint = when (collection.resultType) {
        "playlist" -> MUSIC_API_BASE_URL + "/playlists?id=" + Uri.encode(sourceId) + "&page=0&limit=50"
        "album" -> MUSIC_API_BASE_URL + "/albums?id=" + Uri.encode(sourceId)
        "artist" -> MUSIC_API_BASE_URL + "/artists/" + Uri.encode(sourceId) + "/songs?page=0&songCount=50"
        else -> return emptyList()
    }
    val payload = musicApiJson(endpoint) ?: return emptyList()
    val data = payload.opt("data")
    val songs = when (data) {
        is JSONObject -> data.optJSONArray("songs") ?: data.optJSONArray("results")
        is org.json.JSONArray -> data
        else -> null
    } ?: return emptyList()
    val tracks = mutableListOf<KUniverseSong>()
    for (index in 0 until songs.length()) {
        val track = songs.optJSONObject(index) ?: continue
        parseMusicSongResult(
            track,
            fallbackLanguage = collection.language,
            fallbackArtist = collection.artist
        )?.let { tracks += it }
    }
    return tracks.distinctBy { it.sourceId ?: (it.title + "|" + it.artist) }
}

private fun loadRelatedMusicSongs(song: KUniverseSong): List<KUniverseSong> {
    val sourceId = song.sourceId?.takeIf { it.isNotBlank() } ?: return emptyList()
    val payload = musicApiJson(
        MUSIC_API_BASE_URL + "/songs/" + Uri.encode(sourceId) + "/suggestions?limit=20"
    ) ?: return emptyList()
    val data = payload.opt("data")
    val suggestions = when (data) {
        is org.json.JSONArray -> data
        is JSONObject -> data.optJSONArray("songs") ?: data.optJSONArray("results")
        else -> null
    } ?: return emptyList()
    val related = mutableListOf<KUniverseSong>()
    for (index in 0 until suggestions.length()) {
        val result = suggestions.optJSONObject(index) ?: continue
        parseMusicSongResult(result, fallbackLanguage = song.language)?.let { related += it }
    }
    return related
        .filterNot { it.sourceId == song.sourceId }
        .distinctBy { it.sourceId ?: (it.title + "|" + it.artist) }
}

private fun resolveMusicTrack(song: KUniverseSong): ResolvedMusicTrack? {
    fun requestJson(url: String): JSONObject? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "K-Tele-Player/1.0")
            setRequestProperty("Origin", MUSIC_SITE_URL)
            setRequestProperty("Referer", MUSIC_SITE_URL)
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    fun findSongId(): String? {
        val searchTerms = listOf(
            song.searchQuery.trim(),
            "${song.searchQuery} ${song.artist}".trim()
        ).filter { it.isNotBlank() }.distinct()

        for (searchTerm in searchTerms) {
            val query = Uri.encode(searchTerm)
            val searchJson = requestJson(MUSIC_API_BASE_URL + "/search?query=" + query) ?: continue
            val results = searchJson.optJSONObject("data")?.optJSONObject("songs")?.optJSONArray("results")
                ?: continue
            if (results.length() == 0) continue

            var match: JSONObject? = null
            for (index in 0 until results.length()) {
                val candidate = results.optJSONObject(index) ?: continue
                val candidateTitle = candidate.optString("title").trim()
                if (
                    candidateTitle.equals(song.searchQuery, ignoreCase = true) ||
                    candidateTitle.contains(song.searchQuery, ignoreCase = true)
                ) {
                    match = candidate
                    break
                }
            }
            val selected = match ?: results.optJSONObject(0)
            val id = selected?.optString("id")?.trim().orEmpty()
            if (id.isNotBlank()) return id
        }
        return null
    }

    // Only a song result carries a song id. Album/playlist/artist ids belong to
    // different API resources, so resolve those rows through a song search.
    var songId = song.sourceId?.takeIf { song.resultType == "song" }
    var detailJson = songId?.let {
        requestJson(MUSIC_API_BASE_URL + "/songs/" + Uri.encode(it))
    }
    if (detailJson == null) {
        songId = findSongId()
        detailJson = songId?.let {
            requestJson(MUSIC_API_BASE_URL + "/songs/" + Uri.encode(it))
        }
    }
    val playableDetailJson = detailJson ?: return null
    val data = playableDetailJson.opt("data")
    val track = when (data) {
        is org.json.JSONArray -> data.optJSONObject(0)
        is JSONObject -> data
        else -> null
    } ?: return null

    val downloads = track.optJSONArray("downloadUrl")
        ?: track.optJSONArray("download_url")
    val streamCandidates = mutableListOf<Pair<Int, String>>()
    if (downloads != null) {
        for (index in 0 until downloads.length()) {
            val download = downloads.optJSONObject(index) ?: continue
            val url = download.optString("url").trim()
            if (!url.startsWith("http", ignoreCase = true)) continue
            val bitrate = Regex("(\\d+)")
                .find(download.optString("quality"))
                ?.groupValues
                ?.getOrNull(1)
                ?.toIntOrNull()
                ?: 0
            streamCandidates += bitrate to url
        }
    }
    track.optString("url").trim().takeIf { it.startsWith("http", ignoreCase = true) }?.let {
        streamCandidates += 0 to it
    }
    val streamUrls = streamCandidates
        .sortedByDescending { it.first }
        .map { it.second }
        .distinct()
    if (streamUrls.isEmpty()) return null
    val images = track.optJSONArray("image")
    val imageUrl = images?.optJSONObject(images.length() - 1)?.optString("url")?.takeIf { it.isNotBlank() }
    return ResolvedMusicTrack(streamUrls, track.optInt("duration", 0), imageUrl)
}

private data class LyricLine(
    val startTimeMs: Long?,
    val text: String
)

private val lyricTimestampPattern = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?\]""")

private fun parseLyrics(text: String): List<LyricLine> {
    val lines = mutableListOf<LyricLine>()
    for (rawLine in text.lines()) {
        val timestamps = lyricTimestampPattern.findAll(rawLine).toList()
        val lyricText = rawLine.replace(lyricTimestampPattern, "").trim()
        if (lyricText.isBlank()) continue

        if (timestamps.isEmpty()) {
            lines += LyricLine(startTimeMs = null, text = lyricText)
            continue
        }

        for (timestamp in timestamps) {
            val minutes = timestamp.groupValues[1].toLongOrNull() ?: continue
            val seconds = timestamp.groupValues[2].toLongOrNull() ?: continue
            val fraction = timestamp.groupValues[3]
            val fractionMs = when (fraction.length) {
                1 -> fraction.toLong() * 100L
                2 -> fraction.toLong() * 10L
                else -> fraction.take(3).toLongOrNull() ?: 0L
            }
            lines += LyricLine(
                startTimeMs = minutes * 60_000L + seconds * 1_000L + fractionMs,
                text = lyricText
            )
        }
    }
    return lines
}

private fun detectMusicLanguage(query: String): String? {
    val normalized = query.trim().lowercase()
    return when {
        normalized.contains("മലയാള") || normalized.contains("malayalam") -> "malayalam"
        normalized.contains("தமிழ்") || normalized.contains("tamil") -> "tamil"
        normalized.contains("हिंदी") || normalized.contains("hindi") -> "hindi"
        normalized.contains("english") -> "english"
        else -> null
    }
}

private fun searchMusicSongs(
    query: String,
    languageFilter: String? = null
): List<KUniverseSong> {
    val trimmedQuery = query.trim()
    if (trimmedQuery.isBlank()) return emptyList()

    fun requestJson(searchTerm: String): JSONObject? {
        val connection = (URL(
            MUSIC_API_BASE_URL + "/search?query=" + Uri.encode(searchTerm)
        ).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "K-Tele-Player/1.0")
            setRequestProperty("Origin", MUSIC_SITE_URL)
            setRequestProperty("Referer", MUSIC_SITE_URL)
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    val detectedLanguage = languageFilter ?: detectMusicLanguage(trimmedQuery)
    val languageSearchTerm = when (detectedLanguage) {
        "malayalam" -> "Malayalam"
        "tamil" -> "Tamil"
        "hindi" -> "Hindi"
        "english" -> "English"
        else -> null
    }
    val searchTerms = buildList {
        add(trimmedQuery)
        if (languageSearchTerm != null && !trimmedQuery.equals(languageSearchTerm, ignoreCase = true)) {
            add(languageSearchTerm)
        }
    }

    val seen = mutableSetOf<String>()
    val matches = mutableListOf<KUniverseSong>()
    for (searchTerm in searchTerms) {
        val payload = requestJson(searchTerm) ?: continue
        val data = payload.optJSONObject("data") ?: continue

        val resultCategories = listOf(
            "songs" to "song",
            "albums" to "album",
            "playlists" to "playlist",
            "artists" to "artist"
        )
        for ((category, resultType) in resultCategories) {
            val results = data.optJSONObject(category)?.optJSONArray("results") ?: continue
            for (index in 0 until results.length()) {
                val result = results.optJSONObject(index) ?: continue
                val resultLanguage = result.optString("language").trim().lowercase()
                if (detectedLanguage != null && resultLanguage.isNotBlank() && resultLanguage != detectedLanguage) continue

                val titleCandidates = if (resultType == "artist") {
                    listOf(result.optString("name"), result.optString("title"))
                } else {
                    listOf(result.optString("title"), result.optString("name"), result.optString("album"))
                }
                val title = titleCandidates
                    .map { it.trim() }
                    .firstOrNull { it.isNotBlank() }
                    ?: continue

                val artists = result.optJSONObject("artists")?.optJSONArray("primary")
                val primaryArtists = buildList {
                    if (artists != null) {
                        for (artistIndex in 0 until artists.length()) {
                            artists.optJSONObject(artistIndex)?.optString("name")
                                ?.trim()
                                ?.takeIf { it.isNotBlank() }
                                ?.let(::add)
                        }
                    }
                }
                val artist = primaryArtists.joinToString(", ").ifBlank {
                    listOf(
                        result.optString("primaryArtists"),
                        result.optString("artist"),
                        result.optJSONObject("owner")?.optString("name").orEmpty(),
                        if (resultType == "artist") "Artist" else "Unknown artist"
                    ).map { it.trim() }.firstOrNull { it.isNotBlank() } ?: "Unknown artist"
                }

                val key = "$resultType\u0000$title\u0000$artist"
                if (!seen.add(key)) continue
                val images = result.optJSONArray("image")
                val imageUrl = images
                    ?.optJSONObject(images.length() - 1)
                    ?.optString("url")
                    ?.takeIf { it.isNotBlank() }
                    ?: result.optString("image").trim().takeIf { it.startsWith("http") }
                val description = listOf(
                    result.optString("description"),
                    result.optString("subtitle"),
                    result.optString("type")
                ).map { it.trim() }.firstOrNull { it.isNotBlank() }

                matches += KUniverseSong(
                    title = title,
                    artist = artist,
                    searchQuery = title,
                    sourceId = result.optString("id").trim().takeIf { it.isNotBlank() },
                    imageUrl = imageUrl,
                    resultType = resultType,
                    language = resultLanguage.ifBlank { detectedLanguage },
                    description = description
                )
                if (matches.size >= 60) return matches
            }
        }
        if (matches.isNotEmpty()) break
    }
    return matches
}

private fun enqueueMusicDownload(context: Context, song: KUniverseSong, streamUrl: String): Boolean {
    val safeTitle = song.title.replace(Regex("[^A-Za-z0-9 _-]"), "_").trim().ifBlank { "K-Universe-track" }
    return runCatching {
        val request = DownloadManager.Request(Uri.parse(streamUrl))
            .setTitle("$safeTitle - K-Universe")
            .setDescription("Downloading music")
            .setMimeType("audio/mpeg")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_MUSIC, "K-Universe/$safeTitle.mp3")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        true
    }.getOrDefault(false)
}

private val DIRECT_MEDIA_EXTENSIONS = setOf("mp4", "m4v", "mkv", "webm", "mov", "avi", "3gp", "mp3", "m4a", "aac", "wav", "flac", "ogg", "opus")
private val DIRECT_STREAM_EXTENSIONS = setOf("m3u8", "mpd")
private val DIRECT_IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "avif", "heic")

private fun directMediaPlayerUrlError(rawUrl: String): String? {
    val value = rawUrl.trim()
    if (value.isBlank()) return "Paste a media or download URL first."
    val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return "The URL is invalid."
    if (uri.scheme?.lowercase() !in setOf("http", "https")) return "Only HTTP/HTTPS URLs can be streamed."
    return null
}

private fun directMediaUrlError(rawUrl: String, includeImages: Boolean = false): String? {
    val value = rawUrl.trim()
    if (value.isBlank()) return "Paste a direct media file URL first."
    val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return "The URL is invalid."
    if (uri.scheme?.lowercase() !in setOf("http", "https")) return "Only direct HTTP/HTTPS media URLs are supported."
    val extension = uri.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase()
    val allowedExtensions = if (includeImages) DIRECT_MEDIA_EXTENSIONS + DIRECT_IMAGE_EXTENSIONS else DIRECT_MEDIA_EXTENSIONS
    if (extension !in allowedExtensions) {
        return if (includeImages) "Use a direct video, audio, or image file URL—not a webpage."
        else "Use a direct video/audio file URL—not a webpage."
    }
    return null
}

private fun directMediaFileName(rawUrl: String): String {
    val segment = runCatching { Uri.parse(rawUrl.trim()).lastPathSegment.orEmpty() }.getOrDefault("")
    return Uri.decode(segment).replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifBlank { "media-file" }
}

private fun directMediaMimeType(rawUrl: String): String {
    val extension = Uri.parse(rawUrl.trim()).lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase()
    return when (extension) {
        "m3u8" -> "application/vnd.apple.mpegurl"
        "mpd" -> "application/dash+xml"
        "mp4", "m4v" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "mov" -> "video/quicktime"
        "avi" -> "video/x-msvideo"
        "3gp" -> "video/3gpp"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        "ogg", "opus" -> "audio/ogg"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "bmp" -> "image/bmp"
        "avif" -> "image/avif"
        "heic" -> "image/heic"
        else -> "application/octet-stream"
    }
}

private fun enqueueDirectMediaDownload(context: Context, rawUrl: String): Long? {
    if (directMediaUrlError(rawUrl, includeImages = true) != null) return null
    val uri = Uri.parse(rawUrl.trim())
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
    val extension = uri.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase()
    val publicDirectory = if (extension in DIRECT_IMAGE_EXTENSIONS) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOWNLOADS
    val request = runCatching {
        DownloadManager.Request(uri)
            .setTitle(directMediaFileName(rawUrl))
            .setDescription("Downloading authorized media")
            .setMimeType(directMediaMimeType(rawUrl))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalPublicDir(publicDirectory, "K-Tele/${directMediaFileName(rawUrl)}")
    }.getOrNull() ?: return null
    return runCatching { manager.enqueue(request) }.getOrNull()
}

private data class TrackedDirectMediaDownload(
    val id: Long,
    val title: String,
    val mimeType: String,
    val uri: Uri
)

private const val DIRECT_MEDIA_DOWNLOADS_PREFS = "direct_media_downloads"
private const val DIRECT_MEDIA_DOWNLOAD_IDS_KEY = "download_ids"

private fun rememberDirectMediaDownload(context: Context, downloadId: Long) {
    val preferences = context.getSharedPreferences(DIRECT_MEDIA_DOWNLOADS_PREFS, Context.MODE_PRIVATE)
    val ids = preferences.getStringSet(DIRECT_MEDIA_DOWNLOAD_IDS_KEY, emptySet()).orEmpty().toMutableSet()
    ids.add(downloadId.toString())
    preferences.edit().putStringSet(DIRECT_MEDIA_DOWNLOAD_IDS_KEY, ids).apply()
}

private fun loadCompletedDirectMediaDownloads(context: Context): List<TrackedDirectMediaDownload> {
    val preferences = context.getSharedPreferences(DIRECT_MEDIA_DOWNLOADS_PREFS, Context.MODE_PRIVATE)
    val ids = preferences.getStringSet(DIRECT_MEDIA_DOWNLOAD_IDS_KEY, emptySet())
        .orEmpty()
        .mapNotNull { it.toLongOrNull() }
        .toLongArray()
    if (ids.isEmpty()) return emptyList()
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return emptyList()
    val cursor = runCatching {
        manager.query(
            DownloadManager.Query()
                .setFilterById(*ids)
                .setFilterByStatus(DownloadManager.STATUS_SUCCESSFUL)
        )
    }.getOrNull() ?: return emptyList()
    return cursor.use { result ->
        val uriColumn = result.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
        if (uriColumn < 0) return@use emptyList()
        val idColumn = result.getColumnIndex(DownloadManager.COLUMN_ID)
        val titleColumn = result.getColumnIndex(DownloadManager.COLUMN_TITLE)
        val mimeColumn = result.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE)
        val downloads = mutableListOf<TrackedDirectMediaDownload>()
        while (result.moveToNext()) {
            if (result.isNull(uriColumn)) continue
            val uri = runCatching { Uri.parse(result.getString(uriColumn)) }.getOrNull() ?: continue
            val title = if (titleColumn >= 0 && !result.isNull(titleColumn)) result.getString(titleColumn).orEmpty() else "Downloaded media"
            val mimeType = if (mimeColumn >= 0 && !result.isNull(mimeColumn)) result.getString(mimeColumn).orEmpty() else ""
            val id = if (idColumn >= 0) result.getLong(idColumn) else 0L
            downloads += TrackedDirectMediaDownload(id, title, mimeType, uri)
        }
        downloads.sortedByDescending { it.id }
    }
}

private fun isPlayableDirectDownload(download: TrackedDirectMediaDownload): Boolean {
    val extension = download.title.substringAfterLast('.', "").lowercase()
    return download.mimeType.startsWith("video/", ignoreCase = true) ||
        download.mimeType.startsWith("audio/", ignoreCase = true) || extension in DIRECT_MEDIA_EXTENSIONS
}

private fun openDownloadedDirectMedia(context: Context, download: TrackedDirectMediaDownload): Boolean {
    val fallbackMimeType = directMediaMimeType("https://download.local/" + Uri.encode(download.title))
    val mimeType = download.mimeType.takeIf {
        it.isNotBlank() && !it.equals("application/octet-stream", ignoreCase = true)
    } ?: fallbackMimeType
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(download.uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(
        viewIntent,
        if (isPlayableDirectDownload(download)) "Play downloaded file" else "Open downloaded file"
    )
    if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(chooser) }.isSuccess
}

private fun mediaQualityDescription(title: String, mimeType: String): String {
    val source = "$title $mimeType"
    val video = Regex("""(?i)\b(?:8k|4320p|4k|2160p|1440p|1080p|1080i|720p|576p|480p|360p|240p)\b""").find(source)?.value
    val audio = Regex("""(?i)\b(?:E-?AC-?3|AC-?3|AAC|DTS(?:-HD)?|FLAC|MP3|OPUS|VORBIS|LPCM|PCM)(?:\s+[0-9]+(?:\.[0-9]+)?)?\b""").find(source)?.value
    val mime = mimeType.lowercase()
    val extension = title.substringAfterLast('.', "").lowercase()
    val isAudioOnly = mime.startsWith("audio/") || extension in setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus")
    val videoLabel = video?.let { if (it.equals("4k", true) || it.equals("8k", true) || it.equals("2k", true)) it.uppercase() else it.lowercase() }
        ?: if (isAudioOnly) "—" else "Not specified by source"
    val audioLabel = audio?.uppercase()
        ?: if (isAudioOnly || mime.startsWith("video/")) "Not specified by source" else "—"
    return "Video quality: $videoLabel\nAudio quality: $audioLabel"
}

private fun isPlayableWebMedia(title: String, mimeType: String): Boolean {
    val extension = title.substringAfterLast('.', "").lowercase()
    return mimeType.startsWith("video/", true) || mimeType.startsWith("audio/", true) ||
        extension in DIRECT_MEDIA_EXTENSIONS || extension in DIRECT_STREAM_EXTENSIONS
}

private fun enqueueWebMediaDownload(
    context: Context,
    rawUrl: String,
    contentDisposition: String,
    mimeType: String,
    referer: String = "",
    userAgent: String = ""
): Long? {
    if (directMediaPlayerUrlError(rawUrl) != null) return null
    val uri = Uri.parse(rawUrl.trim())
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
    val guessedName = android.webkit.URLUtil.guessFileName(rawUrl, contentDisposition, mimeType)
    val fileName = guessedName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._ -]"), "_").take(140).ifBlank { "download" }
    val request = runCatching {
        DownloadManager.Request(uri)
            .setTitle(fileName)
            .setDescription("Downloading from website")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "K-Tele/$fileName")
            .also { request ->
                if (mimeType.isNotBlank()) request.setMimeType(mimeType)
                val cookie = android.webkit.CookieManager.getInstance().getCookie(rawUrl)
                if (!cookie.isNullOrBlank()) request.addRequestHeader("Cookie", cookie)
                if (referer.startsWith("http://") || referer.startsWith("https://")) request.addRequestHeader("Referer", referer)
                if (userAgent.isNotBlank()) request.addRequestHeader("User-Agent", userAgent)
            }
    }.getOrNull() ?: return null
    return runCatching { manager.enqueue(request) }.getOrNull()
}

private fun openDirectMediaPlayer(
    context: Context,
    rawUrl: String,
    referer: String = "",
    userAgent: String = android.webkit.WebSettings.getDefaultUserAgent(context),
    videoTitle: String? = null
): Boolean {
    if (directMediaPlayerUrlError(rawUrl) != null) return false
    val value = rawUrl.trim()
    val safeReferer = runCatching { Uri.parse(referer).buildUpon().clearQuery().fragment(null).build().toString() }.getOrDefault("")
    return runCatching {
        TorrentVlcSession.openDirect(value, videoTitle?.takeIf { it.isNotBlank() } ?: directMediaFileName(value), safeReferer, userAgent)
        val intent = Intent(context, TorrentVlcPlayerActivity::class.java)
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.isSuccess
}

private fun openDirectMediaWithExternalApp(context: Context, rawUrl: String): Boolean {
    if (directMediaUrlError(rawUrl, includeImages = true) != null) return false
    val uri = Uri.parse(rawUrl.trim())
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, directMediaMimeType(rawUrl))
    }
    val chooser = Intent.createChooser(viewIntent, "Open with")
    if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(chooser) }.isSuccess
}

private fun copyMusicDownloadLink(context: Context, song: KUniverseSong, streamUrl: String): Boolean {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager ?: return false
    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("${song.title} download link", streamUrl))
    return true
}

private fun formatMusicTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

private const val MALAYALAM_RADIO_URL = "https://radiosindia.com/malayalamradio.html"
private const val TAMIL_RADIO_URL = "https://radiosindia.com/tamilfm.html"
private const val MUSIC_SITE_URL = "https://listenfree.in/"

private val MALAYALAM_RADIO_STREAM_EXTENSIONS = listOf(
    ".mp3", ".aac", ".m3u8", ".m3u", ".pls", ".ogg", ".wav", ".flac"
)

private val MALAYALAM_RADIO_STREAM_MARKERS = listOf(
    "stream", "radio", "live", "listen", "audio", "icecast", "shoutcast", "playlist"
)

private fun isMalayalamRadioPageUrl(rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val host = uri.host?.lowercase() ?: return false
    if (!uri.scheme.equals("http", ignoreCase = true) &&
        !uri.scheme.equals("https", ignoreCase = true)
    ) return false
    if (host != "radiosindia.com" && host != "www.radiosindia.com") return false

    val path = uri.path?.trimEnd('/').orEmpty()
    return path.isEmpty() || path == "/" ||
        path.endsWith(".html", ignoreCase = true) ||
        path.endsWith(".php", ignoreCase = true)
}

private val malayalamRadioNonStationMarkers = setOf(
    "hindi", "tamil", "kannada", "punjabi", "telugu", "bengali", "marathi", "gujarati", "english"
)

private fun isMalayalamRadioStationPageUrl(rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    if (!isMalayalamRadioPageUrl(rawUrl)) return false

    val pageName = uri.lastPathSegment?.lowercase().orEmpty()
    if (pageName.isBlank() || pageName == "index.html" || pageName == "malayalamradio.html") return false
    return malayalamRadioNonStationMarkers.none { marker -> pageName.contains(marker) }
}

private fun isTamilRadioStationPageUrl(rawUrl: String): Boolean =
    isMalayalamRadioPageUrl(rawUrl) &&
        tamilRadioStations.any { station -> station.pageUrl?.equals(rawUrl, ignoreCase = true) == true }

private fun isMalayalamRadioStreamUrl(rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    if (!uri.scheme.equals("http", ignoreCase = true) &&
        !uri.scheme.equals("https", ignoreCase = true)
    ) return false

    val lowerUrl = rawUrl.lowercase()
    val path = uri.path?.lowercase().orEmpty()
    val hasAudioExtension = MALAYALAM_RADIO_STREAM_EXTENSIONS.any { path.endsWith(it) }
    val hasStreamMarker = MALAYALAM_RADIO_STREAM_MARKERS.any { marker ->
        uri.host?.lowercase()?.contains(marker) == true ||
            path.contains(marker) ||
            lowerUrl.contains("$marker=") ||
            lowerUrl.contains("$marker?")
    }
    return hasAudioExtension || hasStreamMarker
}

private fun isAllowedMalayalamRadioUrl(rawUrl: String): Boolean =
    isMalayalamRadioPageUrl(rawUrl) || isMalayalamRadioStreamUrl(rawUrl)

data class IptvChannel(
    val name: String,
    val category: String,
    val streamUrl: String,
    val userAgent: String? = null,
    val referrer: String? = null
)

private data class MalayalamRadioStation(
    val name: String,
    val frequency: String,
    val imageUrl: String,
    val streamUrls: List<String>,
    val pageUrl: String? = null,
    val allowStreamDiscovery: Boolean = true
)

private fun malayalamRadioFavoriteKey(station: MalayalamRadioStation): String =
    station.pageUrl ?: "${station.name}|${station.frequency}"

private val malayalamRadioStations = listOf(
    MalayalamRadioStation(
        name = "Club FM",
        frequency = "94.3 FM",
        imageUrl = "https://radiosindia.com/images/clubfm.jpg",
        streamUrls = listOf(
            "https://listen.openstream.co/4635/audio",
            "https://listen.openstream.co/4626/audio"
        ),
        pageUrl = "https://radiosindia.com/clubfm.html"
    ),
    MalayalamRadioStation(
        name = "Radio Mango",
        frequency = "91.9 FM",
        imageUrl = "https://radiosindia.com/images/radiomango.jpg",
        streamUrls = listOf("https://stream.radiomango.fm/live"),
        pageUrl = "https://radiosindia.com/radiomango.html"
    ),
    MalayalamRadioStation(
        name = "Home FM",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/homefm.jpg",
        streamUrls = listOf("https://centova.aarenworld.com/proxy/922radiokhushi/stream"),
        pageUrl = "https://radiosindia.com/homefm.html"
    ),
    MalayalamRadioStation(
        name = "Radio Suno",
        frequency = "91.7 FM",
        imageUrl = "https://radiosindia.com/images/radiosuno.jpg",
        streamUrls = emptyList(),
        pageUrl = "https://radiosindia.com/radiosunomalayalam.html",
        allowStreamDiscovery = false
    )
)

private val tamilRadioStations = listOf(
    MalayalamRadioStation(
        name = "Mirchi FM (Tamil)",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/radiomirchi.jpg",
        streamUrls = listOf("https://listen.openstream.co/4543/audio"),
        pageUrl = "https://radiosindia.com/radiomirchitamil.html"
    ),
    MalayalamRadioStation(
        name = "FM Rainbow",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/fmrainbowchennai.jpg",
        streamUrls = listOf("https://radio.wavespb.com/live/b20ff2fc0bb34b3d/b20ff2fc0bb34b3d.m3u8"),
        pageUrl = "https://radiosindia.com/fmrainbowtamil.html"
    ),
    MalayalamRadioStation(
        name = "Kodai FM",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/kodaifm.jpg",
        streamUrls = listOf(
            "https://air.pc.cdn.bitgravity.com/air/live/pbaudio051/playlist.m3u8",
            "https://radio.wavespb.com/live/eef8fc0421c2cc48/eef8fc0421c2cc48.m3u8"
        ),
        pageUrl = "https://radiosindia.com/kodaifm.html"
    ),
    MalayalamRadioStation(
        name = "Minnal FM",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/minnalfm.jpg",
        streamUrls = listOf("https://playerservices.streamtheworld.com/api/livestream-redirect/MINNAL_FMAAC.aac"),
        pageUrl = "https://radiosindia.com/minnalfm.html"
    ),
    MalayalamRadioStation(
        name = "Hello FM",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/hellofm.jpg",
        streamUrls = listOf("https://listen.openstream.co/4428/audio"),
        pageUrl = "https://radiosindia.com/hellofm.html"
    ),
    MalayalamRadioStation(
        name = "Tamil Sun FM",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/tamilsunfm.jpg",
        streamUrls = emptyList(),
        pageUrl = "https://radiosindia.com/tamilsunfm.html",
        allowStreamDiscovery = false
    ),
    MalayalamRadioStation(
        name = "Tamil FM 89.4",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/tamilfm.jpg",
        streamUrls = listOf("https://centova.aarenworld.com/proxy/894tamilfm/stream"),
        pageUrl = "https://radiosindia.com/tamilfm.html"
    ),
    MalayalamRadioStation(
        name = "Shakthi FM",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/shakthifm.jpg",
        streamUrls = listOf("https://mbc.thestreamtech.com:8086/index.html"),
        pageUrl = "https://radiosindia.com/shakthifm.html"
    ),
    MalayalamRadioStation(
        name = "Radio Gilli",
        frequency = "Online radio",
        imageUrl = "https://radiosindia.com/images/radiogilli1.jpg",
        streamUrls = emptyList(),
        pageUrl = "https://radiosindia.com/radiogilli.html",
        allowStreamDiscovery = false
    )
)

private val malayalamRadioNavigationNames = setOf(
    "home",
    "hindi",
    "akashvani",
    "bollywood",
    "tamil",
    "malayalam",
    "kannada",
    "punjabi"
)

private fun cleanMalayalamRadioStationName(rawName: String): String =
    rawName
        .replace(Regex("<[^>]+>"), " ")
        .replace("&amp;", "&")
        .replace("&#39;", "'")
        .replace("&quot;", "\"")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun resolveMalayalamRadioUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    return when {
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("//") -> "https:$trimmed"
        else -> "https://radiosindia.com/${trimmed.trimStart('/')}"
    }
}

/*
 * The directory still serves its station artwork over HTTP. Android can play
 * cleartext streams (the manifest explicitly allows it), but Coil may reject
 * or fail to follow those image redirects on some devices. Prefer HTTPS for
 * artwork while keeping the original stream URL untouched so stations whose
 * audio server only supports HTTP can still play.
 */
private fun resolveMalayalamRadioImageUrl(rawUrl: String): String {
    val resolved = resolveMalayalamRadioUrl(rawUrl)
    return if (resolved.startsWith("http://", ignoreCase = true)) {
        "https://${resolved.substringAfter("://")}"
    } else {
        resolved
    }
}

private fun splitMalayalamRadioStreamCandidates(rawValue: String): List<String> =
    rawValue
        .replace("\\/", "/")
        .replace("\\u0026", "&", ignoreCase = true)
        .replace("\\u003d", "=", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&#39;", "'", ignoreCase = true)
        .replace("&quot;", "\"", ignoreCase = true)
        .split(Regex("""\s+or\s+|\s*\|\s*""", RegexOption.IGNORE_CASE))
        .map { it.trim().trimEnd('.', ',', ';', ')', ']', '}') }
        .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
        .distinct()

private fun isDirectMalayalamRadioStreamUrl(rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val host = uri.host?.lowercase() ?: return false
    if (!uri.scheme.equals("http", ignoreCase = true) &&
        !uri.scheme.equals("https", ignoreCase = true)
    ) return false
    if (host == "radiosindia.com" || host == "www.radiosindia.com") return false

    val path = uri.path?.lowercase().orEmpty()
    val webAssetExtensions = listOf(
        ".html", ".htm", ".php", ".css", ".js", ".jpg", ".jpeg", ".png",
        ".gif", ".webp", ".svg", ".woff", ".woff2", ".ttf", ".ico"
    )
    return webAssetExtensions.none { path.endsWith(it) }
}

private fun isKnownInvalidRadioStreamUrl(pageUrl: String, streamUrl: String): Boolean {
    val page = Uri.parse(pageUrl).lastPathSegment?.lowercase().orEmpty()
    val stream = streamUrl.lowercase()
    return stream.contains("radio.tamilfmradios.com") ||
        stream.contains("eu10.fastcast4u.com/clubfmuae") ||
        (page == "radiosunomalayalam.html" && stream.contains("suno917_sc")) ||
        (page == "radiomango.html" && stream.contains("radiomangoalive1-a.akamaihd.net"))
}

private fun directoryMalayalamRadioStation(
    name: String,
    pagePath: String,
    imagePath: String? = null
): MalayalamRadioStation = MalayalamRadioStation(
    name = name,
    frequency = "Online radio",
    imageUrl = imagePath?.let(::resolveMalayalamRadioImageUrl)
        ?: resolveMalayalamRadioImageUrl(
            malayalamRadioImageOverrides[pagePath.substringAfterLast('/')]
                ?: "images/${pagePath.substringAfterLast('/').substringBeforeLast('.')}.jpg"
        ),
    streamUrls = emptyList(),
    pageUrl = resolveMalayalamRadioUrl(pagePath)
)

private val malayalamRadioImageOverrides = mapOf(
    "radiolemonlive.html" to "https://onlineradiofm.in/assets/image/radio/180/lemon-live.jpg",
    "radiosunobahrain.html" to "images/radiosunobh.jpg",
    "986malayalamradio.html" to "images/986malayalamradio.jpg",
    "ananthapurifm.html" to "images/air.jpg",
    "radiokeralam.html" to "images/radiokeralam.jpg",
    "airmalayalam.html" to "images/air.jpg",
    "kochifm.html" to "images/air.jpg",
    "airdevikulam.html" to "images/air.jpg",
    "airkozhikodefm.html" to "images/airkozhikodefm.jpg",
    "radio90fm.html" to "images/radio90fm1.jpg",
    "radiokerala.html" to "images/keralaradio1.jpg",
    "airkannur.html" to "images/airkannurfm.jpg",
    "manjerifm.html" to "images/air.jpg",
    "akashvanithrissur.html" to "images/airthrissur.jpg",
    "aahafmradio.html" to "images/aahafm.jpg",
    "junefm.html" to "images/junefm.webp"
)

private val malayalamRadioIgnoredNames = setOf(
    "about",
    "about us",
    "help / faq",
    "add radio",
    "contact us",
    "facebook",
    "twitter",
    "terms of use",
    "privacy policy",
    "report abuse/dmca",
    "legal"
)

private val malayalamRadioDirectoryFallback = listOf(
    "Suno Bahrain" to "radiosunobahrain.html",
    "Ananthapuri" to "ananthapurifm.html",
    "Radio Keralam" to "radiokeralam.html",
    "98.6 FM" to "986malayalamradio.html",
    "Live FM 1072" to "livefm1072.html",
    "Radio Lemon" to "radiolemonlive.html",
    "AIR Kerala" to "airmalayalam.html",
    "Kochi FM" to "kochifm.html",
    "AIR Devikulam" to "airdevikulam.html",
    "Kozhikode FM" to "airkozhikodefm.html",
    "Radio 90 FM" to "radio90fm.html",
    "Radio Kerala" to "radiokerala.html",
    "Nammude Radio" to "nammuderadio.html",
    "My Radio FM" to "myradio90fm.html",
    "AIR Kannur" to "airkannur.html",
    "Hello Radio" to "helloradio.html",
    "Benziger FM" to "radiobenziger.html",
    "Aaha FM" to "aahafmradio.html",
    "Manjeri FM" to "manjerifm.html",
    "AIR Thrissur" to "akashvanithrissur.html",
    "Radio Neythal" to "radioneythal.html",
    "Radio Mattoli" to "radiomattoli.html",
    "Ente Radio" to "enteradio.html",
    "Janvani FM" to "janvanifm.html",
    "Radio Macfast" to "radiomacfast.html",
    "Global Radio" to "globalradio.html",
    "Radio Malabar" to "radiomalabar.html",
    "Ahalia FM" to "ahaliafm.html",
    "June FM" to "junefm.html",
    "Radio Mangalam" to "radiomangalam.html",
    "Sargakshetra FM" to "sargakshetrafm.html"
).map { (name, pagePath) -> directoryMalayalamRadioStation(name, pagePath) }

private suspend fun loadMalayalamRadioDirectory(): List<MalayalamRadioStation> =
    withContext(Dispatchers.IO) {
        val connection = URL(MALAYALAM_RADIO_URL).openConnection() as? HttpURLConnection
            ?: return@withContext emptyList()

        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty(
                "User-Agent",
                IPTV_DEFAULT_USER_AGENT
            )
            connection.connect()
            if (connection.responseCode !in 200..299) return@withContext emptyList()

            val html = connection.inputStream.bufferedReader().use { it.readText() }
            // Keep each station card together. The source page has nested divs and
            // a few malformed anchors; stopping at the first </div> can otherwise
            // pair one station's link with the next station's name or artwork.
            val stationCardPattern = Regex(
                """<div\b[^>]*class\s*=\s*[\"'][^\"']*grid_1_of_2[^\"']*[\"'][^>]*>([\s\S]*?)(?=<div\b[^>]*class\s*=\s*[\"'][^\"']*grid_1_of_2[^\"']*[\"']|\z)""",
                RegexOption.IGNORE_CASE
            )
            val stationLinkPattern = Regex(
                """<a\b[^>]*href\s*=\s*[\"']([^\"']+\.(?:html?|php)(?:\?[^\"']*)?)[\"']""",
                RegexOption.IGNORE_CASE
            )
            val stationNamePattern = Regex(
                """<p\b[^>]*>([\s\S]*?)</p>""",
                RegexOption.IGNORE_CASE
            )
            val stationImagePattern = Regex(
                """<img\b[^>]*(?:src|data-src|data-lazy-src|data-original)\s*=\s*[\"']([^\"']+)[\"']""",
                RegexOption.IGNORE_CASE
            )
            
            val seenUrls = malayalamRadioStations
                .mapNotNull { it.pageUrl }
                .toMutableSet()

            stationCardPattern.findAll(html).mapNotNull { match ->
                val cardHtml = match.groupValues[1]
                val href = stationLinkPattern.find(cardHtml)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?: return@mapNotNull null
                val pageUrl = resolveMalayalamRadioUrl(href)
                val imagePath = stationImagePattern.find(cardHtml)
                    ?.groupValues
                    ?.getOrNull(1)
                val rawName = stationNamePattern.find(cardHtml)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?: Regex("""(?:alt|title)\s*=\s*["']([^"']+)["']""")
                        .find(cardHtml)
                        ?.groupValues
                        ?.getOrNull(1)
                val name = rawName?.let(::cleanMalayalamRadioStationName).orEmpty()
                val lowerName = name.lowercase()
                if (
                    name.isBlank() ||
                    lowerName in malayalamRadioNavigationNames ||
                    lowerName in malayalamRadioIgnoredNames ||
                    !isMalayalamRadioStationPageUrl(pageUrl) ||
                    !seenUrls.add(pageUrl)
                ) {
                    null
                } else {
                    directoryMalayalamRadioStation(name, pageUrl, imagePath)
                }
            }.toList()
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection.disconnect()
        }
    }

private suspend fun loadMalayalamRadioStationStreams(
    pageUrl: String
): List<String> = withContext(Dispatchers.IO) {
    val connection = URL(pageUrl).openConnection() as? HttpURLConnection
        ?: return@withContext emptyList()

    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty(
            "User-Agent",
            IPTV_DEFAULT_USER_AGENT
        )
        connection.connect()
        if (connection.responseCode !in 200..299) return@withContext emptyList()

        val html = connection.inputStream.bufferedReader().use { it.readText() }
        val candidates = mutableListOf<String>()

        // Prefer the station's explicit structured-data stream. Some directory
        // pages include unrelated fallback players in their JavaScript config.
        val contentUrlPattern = Regex(
            """["']contentUrl["']\s*:\s*["']((?:\\.|[^"'])+)["']""",
            RegexOption.IGNORE_CASE
        )
        val structuredStreams = contentUrlPattern.findAll(html)
            .flatMap { splitMalayalamRadioStreamCandidates(it.groupValues[1]).asSequence() }
            .toList()

        if (structuredStreams.isNotEmpty()) {
            candidates += structuredStreams
        } else {
            // Use the station's Playerjs file value only; arbitrary absolute URLs
            // in the page may belong to an ad or another station's player.
            val playerFilePattern = Regex(
                """new\s+Playerjs\s*\(\s*\{[\s\S]{0,2000}?file\s*:\s*["']((?:\\.|[^"'])+)["']""",
                RegexOption.IGNORE_CASE
            )
            playerFilePattern.findAll(html).forEach { match ->
                candidates += splitMalayalamRadioStreamCandidates(match.groupValues[1])
            }

            val mediaSourcePattern = Regex(
                """<(?:audio|source)\b[^>]*(?:src|data-src)\s*=\s*["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            )
            mediaSourcePattern.findAll(html).forEach { match ->
                candidates += splitMalayalamRadioStreamCandidates(
                    resolveMalayalamRadioUrl(match.groupValues[1])
                )
            }
        }

        candidates
            .asSequence()
            .filter(::isDirectMalayalamRadioStreamUrl)
            .filterNot { isKnownInvalidRadioStreamUrl(pageUrl, it) }
            .distinct()
            .take(5)
            .toList()
    } catch (_: Exception) {
        emptyList()
    } finally {
        connection.disconnect()
    }
}

private const val DEFAULT_IPTV_PLAYLIST_URL = "https://iptv-org.github.io/iptv/index.m3u"
private const val IPTV_DEFAULT_USER_AGENT =
    "Mozilla/5.0 (Android) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"

private val iptvGroupPattern = Regex("""group-title="([^"]*)"""")
private val iptvAttributePattern = Regex("""([\w-]+)="([^"]*)"""")

private fun normalizeIptvCategory(groupTitle: String, channelName: String): String? {
    val searchable = (groupTitle + " " + channelName).lowercase()
    return when {
        "malayalam" in searchable -> "Malayalam"
        "tamil" in searchable -> "Tamil"
        "movie" in searchable || "cinema" in searchable -> "Movies"
        "song" in searchable || "music" in searchable -> "Songs"
        else -> null
    }
}

private fun parseM3uTitle(line: String): String {
    var quoted = false
    for (index in line.indices) {
        when {
            line[index] == '"' -> quoted = !quoted
            line[index] == ',' && !quoted -> return line.substring(index + 1).trim()
        }
    }
    return "Untitled channel"
}

private fun parseIptvPlaylist(contents: String): List<IptvChannel> {
    val channels = mutableListOf<IptvChannel>()
    var pendingName = ""
    var pendingGroup = ""
    var pendingUserAgent: String? = null
    var pendingReferrer: String? = null

    contents.lineSequence().forEach { rawLine ->
        val line = rawLine.trim()
        when {
            line.startsWith("#EXTINF", ignoreCase = true) -> {
                val attributes = iptvAttributePattern.findAll(line)
                    .associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                pendingName = parseM3uTitle(line)
                pendingGroup = attributes["group-title"].orEmpty()
                pendingUserAgent = attributes["http-user-agent"]
                    ?: attributes["user-agent"]
                pendingReferrer = attributes["http-referrer"]
                    ?: attributes["referrer"]
            }
            line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                val option = line.substringAfter(':').trim()
                val key = option.substringBefore('=').trim().lowercase()
                val value = option.substringAfter('=', "").trim().trim('"')
                when (key) {
                    "http-user-agent", "user-agent" -> pendingUserAgent = value
                    "http-referrer", "referrer" -> pendingReferrer = value
                }
            }
            line.isNotEmpty() && !line.startsWith("#") && pendingName.isNotEmpty() -> {
                val category = normalizeIptvCategory(pendingGroup, pendingName) ?: "Other"
                channels += IptvChannel(
                    name = pendingName,
                    category = category,
                    streamUrl = line,
                    userAgent = pendingUserAgent,
                    referrer = pendingReferrer
                )
                pendingName = ""
                pendingGroup = ""
                pendingUserAgent = null
                pendingReferrer = null
            }
        }
    }

    return channels.distinctBy { it.streamUrl }
}

private fun buildIptvMediaItem(channel: IptvChannel): MediaItem {
    val lowerUrl = channel.streamUrl.lowercase()
    val builder = MediaItem.Builder()
        .setUri(channel.streamUrl)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(channel.name)
                .setArtist(channel.category)
                .build()
        )
    when {
        ".m3u8" in lowerUrl -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        ".mpd" in lowerUrl -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
    }
    return builder.build()
}

private fun buildMusicMediaItem(song: KUniverseSong, streamUrl: String): MediaItem =
    MediaItem.Builder()
        .setUri(streamUrl)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .build()
        )
        .build()

private fun buildMalayalamRadioMediaItem(
    station: MalayalamRadioStation,
    streamIndex: Int
): MediaItem = buildIptvMediaItem(
    IptvChannel(
        name = station.name,
        category = if (station.pageUrl?.let(::isTamilRadioStationPageUrl) == true) "Tamil Radio" else "Malayalam Radio",
        streamUrl = station.streamUrls[streamIndex]
    )
)

data class VideoItem(

    val messageId: Long,
    val title: String,
    val info: String,
    val fileId: Int,
    val size: Long,
    val localPath: String? = null,
    val torrent: Torrent? = null,
    val videoQuality: String = "",
    val audioQualities: List<String> = emptyList()
)

// Keep player startup and rebuffer thresholds explicit.
private const val VIDEO_MIN_BUFFER_MS = 20_000
private const val VIDEO_MAX_BUFFER_MS = 40_000
private const val VIDEO_START_BUFFER_MS = 1_000
private const val VIDEO_REBUFFER_BUFFER_MS = 2_500
private const val TORRENT_MIN_BUFFER_MS = 60_000
private const val TORRENT_MAX_BUFFER_MS = 120_000
private const val TORRENT_START_BUFFER_MS = 12_000
private const val TORRENT_REBUFFER_BUFFER_MS = 25_000
private const val TORRENT_STALLED_SOURCE_HINT_MS = 8_000L
private const val FALLBACK_START_COUNTDOWN_SECONDS = 3L
private const val TORRENT_PREPARE_BYTES = 4L * 1024L * 1024L

// Use a small first range for quick startup, then larger ranges for throughput.
private const val TELEGRAM_STREAM_INITIAL_CHUNK_BYTES = 1024L * 1024L
private const val TELEGRAM_STREAM_CHUNK_BYTES = 1024L * 1024L
private const val TELEGRAM_STREAM_READ_BYTES = 256L * 1024L


class TdFileDataSource(
    private val fetch: (TdApi.Function<*>) -> TdApi.Object?,
    private val fileId: Int,
    private val fileSize: Long
) : BaseDataSource(true) {
    private var currentUri: Uri? = null
    private var position = 0L
    private var windowStart = 0L
    private var windowEnd = 0L
    private var isOpen = false
    private val prefetchLock = Any()
    @Volatile private var prefetchedChunkStart = -1L
    @Volatile private var prefetchedChunkEnd = -1L
    @Volatile private var prefetchError: String? = null

    private fun isChunkPrefetched(start: Long, end: Long): Boolean = synchronized(prefetchLock) {
        prefetchedChunkStart == start && prefetchedChunkEnd == end
    }

    private fun prefetchChunk(start: Long, end: Long) {
        synchronized(prefetchLock) {
            if (prefetchedChunkStart == start && prefetchedChunkEnd == end) return
        }
        val request = TdApi.DownloadFile().apply {
            fileId = this@TdFileDataSource.fileId
            priority = 32
            offset = start
            limit = end - start
            synchronous = false
        }
        val outcome = runCatching { fetch(request) }
        synchronized(prefetchLock) {
            prefetchedChunkStart = start
            prefetchedChunkEnd = end
            prefetchError = outcome.exceptionOrNull()?.message ?: when (val result = outcome.getOrNull()) {
                null -> "Telegram download request returned no response"
                is TdApi.Error -> result.message
                else -> null
            }
        }
    }

    override fun open(dataSpec: DataSpec): Long {
        currentUri = dataSpec.uri
        transferInitializing(dataSpec)
        position = dataSpec.position.coerceAtLeast(0L)
        windowStart = position
        windowEnd = position
        isOpen = true
        transferStarted(dataSpec)
        val remaining = maxOf(0L, fileSize - position)
        return if (dataSpec.length != C.LENGTH_UNSET.toLong()) minOf(dataSpec.length, remaining) else remaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (position >= fileSize) return C.RESULT_END_OF_INPUT
        return synchronized(lockForFile(fileId)) {
            val requested = minOf(length.toLong(), TELEGRAM_STREAM_READ_BYTES, fileSize - position)
            val chunkStart = if (position < TELEGRAM_STREAM_INITIAL_CHUNK_BYTES) {
                0L
            } else {
                TELEGRAM_STREAM_INITIAL_CHUNK_BYTES +
                    ((position - TELEGRAM_STREAM_INITIAL_CHUNK_BYTES) / TELEGRAM_STREAM_CHUNK_BYTES) * TELEGRAM_STREAM_CHUNK_BYTES
            }
            val chunkSize = if (chunkStart == 0L) TELEGRAM_STREAM_INITIAL_CHUNK_BYTES else TELEGRAM_STREAM_CHUNK_BYTES
            val chunkEnd = minOf(fileSize, chunkStart + chunkSize)

            if (position < windowStart || position >= windowEnd) {
                val alreadyPrefetched = isChunkPrefetched(chunkStart, chunkEnd)
                if (!alreadyPrefetched) {
                    val download = TdApi.DownloadFile()
                    download.fileId = fileId
                    download.priority = 32
                    download.offset = chunkStart
                    download.limit = chunkEnd - chunkStart
                    download.synchronous = false
                    val started = fetch(download)
                    if (started == null) throw IOException("Could not start Telegram file download")
                    if (started is TdApi.Error) throw IOException("Telegram: ${started.message}")
                }

                val requiredBytes = chunkEnd - chunkStart
                val deadline = SystemClock.elapsedRealtime() + TELEGRAM_RANGE_TIMEOUT_MS
                while (true) {
                    val progress = fetch(TdApi.GetFileDownloadedPrefixSize(fileId, chunkStart))
                    if (progress is TdApi.FileDownloadedPrefixSize && progress.size >= requiredBytes) break
                    if (progress is TdApi.Error) throw IOException("Telegram: ${progress.message}")
                    val backgroundError = prefetchError
                    if (alreadyPrefetched && !backgroundError.isNullOrBlank()) throw IOException("Telegram: $backgroundError")
                    if (SystemClock.elapsedRealtime() >= deadline) {
                        throw IOException("Timed out waiting for Telegram bytes at offset $chunkStart")
                    }
                    try {
                        Thread.sleep(100L)
                    } catch (e: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw IOException("Telegram file read was interrupted", e)
                    }
                }
                windowStart = chunkStart
                windowEnd = chunkEnd
            }

            val want = minOf(requested, windowEnd - position)
            if (want <= 0L) throw IOException("No Telegram stream data available at offset $position")
            val readPart = TdApi.ReadFilePart()
            readPart.fileId = fileId
            readPart.offset = position
            readPart.count = want
            val result = fetch(readPart)
            if (result is TdApi.Data) {
                val data = result.data
                if (data.isEmpty()) throw IOException("Telegram returned an empty file part")
                System.arraycopy(data, 0, buffer, offset, data.size)
                position += data.size
                bytesTransferred(data.size)
                TorrentVlcSession.noteTelegramData(fileId, data.size)
                val prefetchThreshold = windowStart + (windowEnd - windowStart) * 2L / 3L
                if (windowEnd < fileSize && position >= prefetchThreshold) {
                    val nextStart = windowEnd
                    prefetchChunk(nextStart, minOf(fileSize, nextStart + TELEGRAM_STREAM_CHUNK_BYTES))
                }
                data.size
            } else if (result is TdApi.Error) {
                throw IOException("Telegram: ${result.message}")
            } else {
                throw IOException("Could not read Telegram file part")
            }
        }
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        if (isOpen) {
            isOpen = false
            transferEnded()
        }
        currentUri = null
    }

    private companion object {
        const val TELEGRAM_RANGE_TIMEOUT_MS = 120_000L
        private val fileLocks = HashMap<Int, Any>()
        fun lockForFile(id: Int): Any = synchronized(fileLocks) { fileLocks.getOrPut(id) { Any() } }
    }
}

class TorrentDataSource(
    private val torrent: Torrent,
    private val knownFileSize: Long
) : BaseDataSource(true) {

    private var currentUri: Uri? = null
    private var input: RandomAccessFile? = null
    private var position = 0L
    private var endPosition = Long.MAX_VALUE
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        currentUri = dataSpec.uri
        transferInitializing(dataSpec)

        val startPosition = dataSpec.position.coerceAtLeast(0L)
        val videoFile = torrent.videoFile
        if (!videoFile.exists() || !videoFile.isFile) {
            throw IOException("Torrent video file is not available")
        }

        // Prioritize the target piece before ExoPlayer starts reading. RandomAccessFile
        // avoids walking through every preceding byte after a seek.
        torrent.setInterestedBytes(startPosition)
        val randomAccessFile = RandomAccessFile(videoFile, "r")
        randomAccessFile.seek(startPosition)
        input = randomAccessFile
        position = startPosition
        endPosition = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            startPosition + dataSpec.length
        } else {
            Long.MAX_VALUE
        }
        opened = true
        transferStarted(dataSpec)

        return if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            dataSpec.length
        } else {
            val currentLength = maxOf(knownFileSize, videoFile.length())
            if (currentLength > startPosition) {
                currentLength - startPosition
            } else {
                C.LENGTH_UNSET.toLong()
            }
        }
    }

    private fun waitForPiece(pieceOffset: Long): Boolean {
        var lastPriorityUpdateMs = 0L
        while (!torrent.hasBytes(pieceOffset)) {
            val nowMs = SystemClock.elapsedRealtime()
            if (lastPriorityUpdateMs == 0L || nowMs - lastPriorityUpdateMs >= 1_000L) {
                // Refresh the target piece periodically instead of calling into the torrent engine every 50 ms.
                torrent.setInterestedBytes(pieceOffset)
                lastPriorityUpdateMs = nowMs
            }
            try {
                Thread.sleep(100L)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            }
        }
        return true
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val randomAccessFile = input ?: throw IOException("Torrent stream is not open")
        if (position >= endPosition) return C.RESULT_END_OF_INPUT

        val allowed = minOf(length.toLong(), endPosition - position).toInt()
        val pieceLength = torrent.getTorrentHandle().torrentFile().pieceLength().toLong()
        val untilPieceEnd = if (pieceLength > 0L) {
            pieceLength - (position % pieceLength)
        } else {
            allowed.toLong()
        }
        // Never wait for a whole large ExoPlayer request. Return the first ready
        // piece immediately so Media3 can start rendering while the next pieces load.
        val chunkLength = minOf(allowed.toLong(), untilPieceEnd).toInt()
        val pieceOffset = if (pieceLength > 0L) {
            (position / pieceLength) * pieceLength
        } else {
            position
        }
        if (!waitForPiece(pieceOffset)) return C.RESULT_END_OF_INPUT

        val count = randomAccessFile.read(buffer, offset, chunkLength)
        if (count <= 0) return C.RESULT_END_OF_INPUT

        position += count
        bytesTransferred(count)
        return count
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        input?.close()
        input = null
        currentUri = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}
private const val DVDPLAY_BRANDING_HOOK = """
(function() {
    var host = location.hostname.toLowerCase();
    if (host !== "dvdplay.support" && !host.endsWith(".dvdplay.support")) return;
    if (window.__kteleDvdplayBranding) return;
    window.__kteleDvdplayBranding = true;
    var logoUrl = "file:///android_res/drawable/k_universe_emblem.png";
    var css = [
        ':root{color-scheme:dark;--ku-bg:#080b16;--ku-panel:#121a2a;--ku-purple:#351253;--ku-violet:#8051bd;--ku-cyan:#38d7e9;--ku-gold:#efb94c;--ku-text:#f2f5ff}',
        'html,body{background-color:#080b16!important;color:#f2f5ff!important}',
        'body{background-image:radial-gradient(ellipse at 12% 0%,rgba(80,48,126,.22),transparent 44%),radial-gradient(ellipse at 92% 12%,rgba(22,115,136,.15),transparent 38%),linear-gradient(160deg,#080b16,#101727 62%,#0b1020)!important}',
        'body,body p,body li,body span,body div,body small,body label,body section{color:#edf3ff!important}',
        'header,.header,.site-header,.navbar,.topbar,.top-bar,#header,[class*="header"],nav{background:linear-gradient(100deg,#24103b,#351a55)!important;color:#fff!important;border-bottom:2px solid #efb94c!important;box-shadow:0 7px 22px rgba(0,0,0,.35)!important}',
        'footer,.footer,.site-footer,[class*="footer"]{background:linear-gradient(100deg,#24103b,#351a55)!important;color:#fff!important;border-top:2px solid #efb94c!important}',
        'main,.main,.content,.page,.container,#main{background-color:transparent!important;color:#edf3ff!important}',
        'h1,h2,h3,h4{color:#ffffff!important}',
        'a{color:#62e2f0!important}',
        '[class*="card"],[class*="movie"],[class*="item"],article,.download-box,.details-box{background:linear-gradient(145deg,#172238,#101827)!important;color:#edf3ff!important;border:1px solid rgba(91,205,225,.28)!important;border-radius:16px!important;box-shadow:0 10px 28px rgba(0,0,0,.32)!important}',
        '.breadcrumb,[class*="breadcrumb"]{background:#121b2c!important;color:#eaf1ff!important;border:1px solid rgba(91,205,225,.3)!important;border-radius:12px!important}',
        '.hero,.banner,[class*="collection"],[class*="banner"]{background:linear-gradient(110deg,#14263a,#211739)!important;color:#fff!important;border-color:#8051bd!important;border-radius:18px!important}',
        'button,.btn,a.btn,input[type="button"],input[type="submit"],[class*="button"]{background:linear-gradient(105deg,#19bcd2,#7851d5)!important;color:#fff!important;border:1px solid rgba(255,255,255,.18)!important;border-radius:13px!important;box-shadow:0 5px 16px rgba(55,190,215,.2)!important}',
        'img[data-k-universe-rebrand="true"]{height:34px!important;max-width:124px!important;object-fit:contain!important;vertical-align:middle!important}',
        '::selection{background:#efb94c;color:#10121a}'
    ].join(String.fromCharCode(10));
    var style = document.getElementById("ktele-kuniverse-theme");
    if (!style) { style = document.createElement("style"); style.id = "ktele-kuniverse-theme"; (document.head || document.documentElement).appendChild(style); }
    style.textContent = css;
    function brandPattern(global) { return new RegExp("DVD[ ._-]*Play(?:[ ._-]*(?:Support|Expert))?", global ? "ig" : "i"); }
    function logoNode() {
        var img = document.createElement("img"); img.src = logoUrl; img.alt = "K Universe"; img.title = "K Universe";
        img.setAttribute("data-k-universe-rebrand", "true"); img.style.cssText = "display:inline-block;height:34px;max-width:124px;object-fit:contain;vertical-align:middle";
        return img;
    }
    function replaceText(node) {
        if (!node || node.nodeType !== Node.TEXT_NODE || !node.parentNode) return;
        var parent = node.parentElement;
        if (!parent || /^(SCRIPT|STYLE|NOSCRIPT|SVG|TEXTAREA|INPUT)$/.test(parent.tagName)) return;
        var value = node.nodeValue || "", pattern = brandPattern(true);
        if (!pattern.test(value)) return;
        pattern.lastIndex = 0;
        var fragment = document.createDocumentFragment(), last = 0, match;
        while ((match = pattern.exec(value)) !== null) {
            if (match.index > last) fragment.appendChild(document.createTextNode(value.slice(last, match.index)));
            fragment.appendChild(logoNode()); last = pattern.lastIndex;
        }
        if (last < value.length) fragment.appendChild(document.createTextNode(value.slice(last)));
        node.parentNode.replaceChild(fragment, node);
    }
    function replaceBrandContainer(el) {
        if (!el || el.nodeType !== Node.ELEMENT_NODE || el.querySelector("[data-k-universe-rebrand=true]")) return;
        var value = el.textContent || "", match = brandPattern(false).exec(value);
        if (!match) return;
        var remainder = value.slice(0, match.index) + value.slice(match.index + match[0].length);
        if (/[a-z0-9]/i.test(remainder)) return;
        var fragment = document.createDocumentFragment();
        if (match.index) fragment.appendChild(document.createTextNode(value.slice(0, match.index)));
        fragment.appendChild(logoNode());
        var after = value.slice(match.index + match[0].length);
        if (after) fragment.appendChild(document.createTextNode(after));
        while (el.firstChild) el.removeChild(el.firstChild);
        el.appendChild(fragment);
    }
    function scan(root) {
        if (!root) return;
        if (root.nodeType === Node.TEXT_NODE) { replaceText(root); return; }
        if (!root.querySelectorAll) return;
        root.querySelectorAll("header,footer,a,span,div,small,p,h1,h2,h3,strong").forEach(replaceBrandContainer);
        var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT), nodes = [];
        while (walker.nextNode()) nodes.push(walker.currentNode);
        nodes.forEach(replaceText);
        root.querySelectorAll("img[src], [alt], [title], [aria-label]").forEach(function(el) {
            ["src","alt","title","aria-label"].forEach(function(attr) {
                var value = el.getAttribute(attr);
                if (value && brandPattern(false).test(value)) {
                    if (el.tagName === "IMG" && attr === "src") el.setAttribute(attr, logoUrl); else el.setAttribute(attr, "K Universe");
                }
            });
        });
    }
    var root = document.body || document.documentElement;
    scan(root);
    if (document.title && brandPattern(false).test(document.title)) document.title = document.title.replace(brandPattern(true), "K Universe");
    new MutationObserver(function(records) {
        records.forEach(function(record) {
            if (record.type === "characterData") scan(record.target);
            if (record.addedNodes) record.addedNodes.forEach(scan);
        });
    }).observe(root, {subtree:true, childList:true, characterData:true});
})();
"""

private const val WEB_DOWNLOAD_CHOICE_HOOK = """
(function() {
    if (window.__kteleWebDownloadChoice) return;
    window.__kteleWebDownloadChoice = true;
    var mediaExtensions = ["mp4", "m4v", "mkv", "webm", "mov", "avi", "3gp", "mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "m3u8", "mpd"];
    document.addEventListener("click", function(event) {
        var node = event.target && event.target.closest ? event.target.closest("a,button,[role=button]") : null;
        if (!node || (node.closest && node.closest("#ktele-language-category-menu"))) return;
        var raw = node.getAttribute("href") || node.getAttribute("data-download-url") || node.getAttribute("data-href") || node.getAttribute("data-url");
        if (!raw || raw === "#") return;
        var target;
        try { target = new URL(raw, window.location.href); } catch (error) { return; }
        if (target.protocol !== "http:" && target.protocol !== "https:") return;
        var path = target.pathname.toLowerCase();
        if (path.endsWith(".torrent")) return;
        var label = String(node.innerText || node.textContent || node.getAttribute("aria-label") || "").trim().toLowerCase();
        var extension = path.substring(path.lastIndexOf(".") + 1);
        var mediaFile = mediaExtensions.indexOf(extension) >= 0;
        var relevant = mediaFile;
        if (!relevant) return;
        event.preventDefault();
        event.stopImmediatePropagation();
        var bridge = window.KTeleTorrent;
        if (bridge && typeof bridge.showWebMediaActions === "function") {
            bridge.showWebMediaActions(target.href, label, true);
        }
    }, true);
})();
"""

private const val TORRENT_LINK_HOOK = """
(function() {
    if (window.__kteleTorrentHook) return;
    window.__kteleTorrentHook = true;

    function extractTorrentUrl(value) {
        if (!value) return "";
        var text = String(value).replace(/&amp;/gi, "&").replace(/&#x26;/gi, "&").replace(/&#38;/gi, "&");
        var magnet = text.match(/magnet:\?[^"'\x60<>\s)]+/i);
        if (magnet) return magnet[0];
        var intent = text.match(/intent:\/\/[^"'\x60<>\s)]+/i);
        if (intent) return intent[0];
        var torrent = text.match(/(?:https?:\/\/|\/)[^"'\x60<>\s)]+?\.torrent(?:\?[^"'\x60<>\s)]*)?/i);
        if (torrent) return torrent[0];
        var trimmed = text.trim();
        if (/^magnet:/i.test(trimmed) || /\.torrent(?:[?#]|$)/i.test(trimmed) || /^intent:\/\//i.test(trimmed)) return trimmed;
        if (/%(?:3a|2f)/i.test(trimmed)) {
            try {
                var decoded = decodeURIComponent(trimmed);
                var decodedMagnet = decoded.match(/magnet:\?[^"'\x60<>\s)]+/i);
                if (decodedMagnet) return decodedMagnet[0];
                var decodedTorrent = decoded.match(/(?:https?:\/\/|\/)[^"'\x60<>\s)]+?\.torrent(?:\?[^"'\x60<>\s)]*)?/i);
                if (decodedTorrent) return decodedTorrent[0];
            } catch (error) {}
        }
        return "";
    }

    function linkFromNode(node) {
        var names = ["href", "data-href", "data-url", "data-link", "data-magnet", "data-torrent", "onclick"];
        for (var i = 0; i < names.length; i++) {
            var link = extractTorrentUrl(node.getAttribute(names[i]));
            if (link) return link;
        }
        return "";
    }

    document.addEventListener("click", function(event) {
        var node = event.target.closest && event.target.closest("a,button,[role=button],[data-href],[data-url],[data-link],[data-magnet],[data-torrent],[onclick]");
        if (!node) return;
        var link = linkFromNode(node);
        if (!link) return;
        event.preventDefault();
        event.stopPropagation();
        if (window.KTeleTorrent) {
            if (typeof window.KTeleTorrent.playTorrent === "function") window.KTeleTorrent.playTorrent(link);
            else if (typeof window.KTeleTorrent.openTorrent === "function") window.KTeleTorrent.openTorrent(link);
        }
    }, true);
})();
"""
private const val LANGUAGE_CATEGORY_MENU_HOOK = """
(function() {
    function candidateUrl(value) {
        if (!value) return "";
        var raw = String(value).replace(/&amp;/gi, "&").replace(/&#x26;/gi, "&").replace(/&#38;/gi, "&").trim();
        if (!raw || raw === "#" || /^javascript:/i.test(raw)) return "";
        var assigned = raw.match(/(?:window\.)?location(?:\.href)?\s*=\s*["']([^"']+)/i) || raw.match(/(?:window\.)?open\(\s*["']([^"']+)/i);
        if (assigned) raw = assigned[1];
        if (/^magnet:/i.test(raw)) return raw;
        var embedded = raw.match(/https?:\/\/[^"'\x60<>\s)]+|(?:^|[=(["'])\/[^"'\x60<>\s)]+/i);
        if (embedded && !/^(?:javascript:|#)/i.test(embedded[0])) raw = embedded[0].replace(/^[=(["']/, "");
        try { return new URL(raw, window.location.href).href; } catch (error) { return ""; }
    }

    function directTorrentUrl(value) {
        if (!value) return "";
        var raw = String(value).replace(/&amp;/gi, "&").replace(/&#x26;/gi, "&").replace(/&#38;/gi, "&");
        var magnet = raw.match(/magnet:\?[^"'\x60<>\s)]+/i);
        if (magnet) return magnet[0];
        var torrent = raw.match(/(?:https?:\/\/|\/)[^"'\x60<>\s)]+?\.torrent(?:[?#][^"'\x60<>\s)]*)?/i);
        if (torrent) return torrent[0];
        var target = candidateUrl(raw);
        return /\.torrent(?:[?#]|$)/i.test(target) ? target : "";
    }

    function navigableFromNode(node) {
        var values = [node.getAttribute("href"),node.getAttribute("data-href"),node.getAttribute("data-url"),node.getAttribute("data-link"),node.getAttribute("data-download-url"),node.getAttribute("onclick")];
        for (var i = 0; i < values.length; i++) {
            var target = candidateUrl(values[i]);
            if (target) return target;
        }
        return "";
    }

    function makeLink(item, css) {
        var link = document.createElement("a");
        link.href = item.href || "#";
        link.target = "_self";
        link.textContent = item.label;
        link.style.cssText = css;
        link.addEventListener("click", function(event) {
            var torrentHref = directTorrentUrl(item.href || "");
            if (torrentHref) {
                event.preventDefault();
                event.stopPropagation();
                if (window.KTeleTorrent && typeof window.KTeleTorrent.playTorrent === "function") {
                    window.KTeleTorrent.playTorrent(torrentHref);
                } else {
                    window.location.href = torrentHref;
                }
                return;
            }
            if (item.href) {
                event.preventDefault();
                event.stopPropagation();
                window.location.assign(item.href);
                return;
            }
            event.preventDefault();
            if (item.source && typeof item.source.click === "function") {
                var oldTarget = item.source.getAttribute("target");
                item.source.setAttribute("target", "_self");
                item.source.click();
                if (oldTarget) item.source.setAttribute("target", oldTarget); else item.source.removeAttribute("target");
            }
        });
        return link;
    }

    function renderFocusedMedia() {
        if (!document.body) return;
        var humanCheck = document.querySelector('iframe[src*="captcha" i],iframe[src*="challenge" i],.cf-turnstile,[data-sitekey],[id*="captcha" i],[class*="captcha" i]') || /verify you are human|captcha to access the site/i.test((document.body.innerText || "").slice(0, 5000));
        if (humanCheck) return;
        var groups = [
            { label: "Telugu", aliases: ["telugu", "latest telugu movies"] },
            { label: "Tamil", aliases: ["tamil", "latest tamil movies"] },
            { label: "Malayalam", aliases: ["malayalam", "latest malayalam movies"] },
            { label: "Hindi", aliases: ["hindi", "latest hindi movies", "bollywood"] },
            { label: "Kannada", aliases: ["kannada", "latest kannada movies"] },
            { label: "English", aliases: ["english", "latest english movies", "hollywood"] },
            { label: "Bengali", aliases: ["bengali", "bangla", "latest bengali movies"] },
            { label: "Punjabi", aliases: ["punjabi", "latest punjabi movies"] },
            { label: "Marathi", aliases: ["marathi", "latest marathi movies"] },
            { label: "Gujarati", aliases: ["gujarati", "latest gujarati movies"] },
            { label: "Bhojpuri", aliases: ["bhojpuri", "latest bhojpuri movies"] },
            { label: "Urdu", aliases: ["urdu", "latest urdu movies"] },
            { label: "Odia", aliases: ["odia", "oriya", "latest odia movies"] },
            { label: "Assamese", aliases: ["assamese", "latest assamese movies"] },
            { label: "Korean", aliases: ["korean", "latest korean movies"] },
            { label: "Japanese", aliases: ["japanese", "latest japanese movies"] },
            { label: "Chinese", aliases: ["chinese", "latest chinese movies"] }
        ];
        var anchors = Array.from(document.querySelectorAll("a[href],a[data-href],a[data-url],a[data-link]"));
        var qualityCategory = anchors.find(function(anchor) {
            var label = (anchor.innerText || anchor.textContent || "").replace(/\s+/g, " ").trim();
            return /web[\s./-]*hd|itunes[\s./-]*hd|blu[\s./-]*ray|bluray/i.test(label);
        });
        var categoryPageText = window.location.href + " " + (document.title || "");
        var pagePath = (window.location.pathname || "/").replace(/\/+$/, "") || "/";
        var isTamilMvForumsHome = /1tamilmv/i.test(window.location.hostname || "") && /\/index\.php$/i.test(pagePath) && /\/forums\/?$/i.test(window.location.search || "");
        var isMovieRulzPage = /movierulz/i.test(window.location.hostname || "");
        var isMovieRulzHome = isMovieRulzPage && (pagePath === "/" || (/\/index\.(?:php|html?)$/i.test(pagePath) && !window.location.search));
        var isMovieRulzListingPage = isMovieRulzPage && !/\.html?$/i.test(pagePath);
        var movieCollectionText = (document.title + " " + ((document.body && document.body.innerText) || "").slice(0, 5000)).toLowerCase();
        var movieCollectionAnchorCount = anchors.filter(function(anchor) {
            var label = (anchor.innerText || anchor.textContent || "").replace(/\s+/g, " ").trim().toLowerCase();
            return /\[(?:hdrip|web[- ]?dl|bluray|4k|2160p|1080p|720p)\]/i.test(label) && !!navigableFromNode(anchor);
        }).length;
        var isMovieCollectionListingPage = movieCollectionText.indexOf("movie collection") >= 0 && movieCollectionAnchorCount >= 2;
        var isHomePage = isTamilMvForumsHome || pagePath === "/" || (/\/index\.(?:php|html?)$/i.test(pagePath) && !window.location.search);
        var isQualityContent = /web[\s./-]*hd|itunes[\s./-]*hd|blu[\s./-]*ray|bluray/i.test(categoryPageText);
        var isWebHdCategory = /web[\s./-]*hd/i.test(categoryPageText) && /itunes[\s./-]*hd/i.test(categoryPageText) && /blu[\s./-]*ray|bluray/i.test(categoryPageText);
        var languagePageText = (window.location.href + " " + (document.title || "") + " " + ((document.querySelector(".ipsBreadcrumb,[aria-label*=breadcrumb],.breadcrumb") || {}).innerText || "")).replace(/[-_]/g, " ");
        var isLanguageLandingPage = !isTamilMvForumsHome && !isQualityContent && /\b(?:telugu|tamil|malayalam|hindi|kannada|english|bengali|punjabi|marathi|gujarati|bhojpuri|urdu|odia|assamese|korean|japanese|chinese)\s+language\b/i.test(languagePageText);
        var movieLanguageContext = languagePageText + " " + ((document.querySelector("h1") || {}).innerText || "");
        var isSupportedMovieLanguageCategory = /\b(?:malayalam|tamil|hindi|english)\b/i.test(movieLanguageContext) && !isHomePage && (isMovieRulzListingPage || isWebHdCategory || isMovieCollectionListingPage);
        var languages = [];
        if (isMovieRulzPage) {
            var seenLanguageLabels = Object.create(null);
            anchors.forEach(function(anchor) {
                var label = (anchor.innerText || anchor.textContent || "").replace(/\s+/g, " ").trim().toLowerCase();
                var group = groups.find(function(candidate) { return candidate.aliases.indexOf(label) >= 0; });
                if (!group || seenLanguageLabels[group.label]) return;
                var href = navigableFromNode(anchor);
                if (!href) return;
                seenLanguageLabels[group.label] = true;
                languages.push({label:group.label,href:href,source:anchor});
            });
        } else {
            groups.forEach(function(group) {
                var match = anchors.find(function(anchor) {
                    var label = (anchor.innerText || anchor.textContent || "").replace(/\s+/g, " ").trim().toLowerCase();
                    return group.aliases.indexOf(label) >= 0;
                });
                if (match) languages.push({ label: group.label, href: navigableFromNode(match), source: match });
            });
        }
        if (isTamilMvForumsHome) {
            languages = [
                {label:"Tamil",href:"https://mallumv.study/Tamil-2026-movies.xhtml"},
                {label:"Telugu",href:"https://mallumv.study/telugu-"},
                {label:"Hindi",href:"https://mallumv.study/Hindi-2026-movies.xhtml"},
                {label:"Malayalam",href:"https://mallumv.study/Malayalam-2026-movies.xhtml"},
                {label:"Kannada",href:"https://mallumv.study/kannada-"},
                {label:"English",href:"https://mallumv.study/English-2026-movies.xhtml"}
            ];
        }

        function usableTitle(value) {
            var text = String(value || "").replace(/\s+/g, " ").trim();
            if (text.length < 2 || text.length > 180) return "";
            if (/^(poster|movie poster|watch|watch online|play|magnet|share|open video link|video title|poster photos|web-hd|languages in this category)$/i.test(text)) return "";
            return text;
        }
        var pageTitle = "";
        var pageTitleNodes = [document.querySelector("h1"), document.querySelector('meta[property="og:title"]'), document.querySelector('meta[name="twitter:title"]')];
        for (var pageTitleIndex = 0; pageTitleIndex < pageTitleNodes.length && !pageTitle; pageTitleIndex++) {
            var titleNode = pageTitleNodes[pageTitleIndex];
            pageTitle = usableTitle(titleNode ? (titleNode.content || titleNode.innerText || titleNode.textContent) : "");
        }
        if (!pageTitle) pageTitle = usableTitle(document.title || "");
        function titleForImage(image, sourceAnchor) {
            var imageTitle = usableTitle(image.alt) || usableTitle(image.title);
            if (imageTitle) return imageTitle;
            var anchorTitle = usableTitle(sourceAnchor && (sourceAnchor.innerText || sourceAnchor.textContent));
            if (anchorTitle) return anchorTitle;
            var node = image.parentElement;
            for (var depth = 0; node && depth < 6; depth++, node = node.parentElement) {
                var heading = node.querySelector("h1,h2,h3,h4,[class*='title'],[class*='Title']");
                var headingTitle = usableTitle(heading && (heading.innerText || heading.textContent));
                if (headingTitle) return headingTitle;
                var lines = String(node.innerText || "").split(/\n+/);
                for (var lineIndex = 0; lineIndex < lines.length; lineIndex++) {
                    var lineTitle = usableTitle(lines[lineIndex]);
                    if (lineTitle) return lineTitle;
                }
            }
            return pageTitle || "Video";
        }

        var posters = [];
        var seenImages = Object.create(null);
        Array.from(document.querySelectorAll("img")).forEach(function(image) {
            var src = image.currentSrc || image.src || image.getAttribute("data-src") || image.getAttribute("data-original") || image.getAttribute("data-lazy-src") || "";
            if (!src || seenImages[src]) return;
            var details = (src + " " + (image.alt || "") + " " + (image.title || "") + " " + String(image.className || "") + " " + String(image.parentElement && image.parentElement.className || "")).toLowerCase();
            if (/avatar|profile|user-photo|logo|favicon|sprite|icon|banner/.test(details)) return;
            var width = image.naturalWidth || image.width || parseInt(image.getAttribute("width") || "0", 10);
            var height = image.naturalHeight || image.height || parseInt(image.getAttribute("height") || "0", 10);
            var portrait = width > 0 && height > 0 && height / width > 1.05;
            var posterSignal = /poster|cover|movie|film|backdrop|release|thumbnail|thumb|card/.test(details);
            var sourceAnchor = image.closest("a[href],a[data-href],a[data-url],a[data-link]");
            var target = sourceAnchor ? navigableFromNode(sourceAnchor) : "";
            var linkedMovie = !!target && (/movie|film|watch|detail|topic|release|view/i.test(target) || /\.html?(?:[?#]|$)/i.test(target));
            if ((width > 0 && width < 80) || (height > 0 && height < 80)) return;
            if (!posterSignal && !linkedMovie && !portrait) return;
            seenImages[src] = true;
            posters.push({src:src,label:titleForImage(image,sourceAnchor),href:target,source:sourceAnchor});
        });
        posters = posters.slice(0, 30);
        var moviePosterItems = isMovieRulzHome ? posters.filter(function(item) {
            if (!item.href) return false;
            try { return new URL(item.href).origin === window.location.origin && /\.html?(?:[?#]|$)/i.test(item.href); } catch (error) { return false; }
        }).slice(0, 12).map(function(item) { return {href:item.href,label:item.label,source:item.source}; }) : [];

        var topicCache = window.__kteleTopicLinksCache || (window.__kteleTopicLinksCache = Object.create(null));
        var topicPending = window.__kteleTopicLinksPending || (window.__kteleTopicLinksPending = Object.create(null));
        var topicItems = [];
        if (isWebHdCategory || isMovieCollectionListingPage) {
            var seenTopics = Object.create(null);
            anchors.forEach(function(anchor) {
                var label = (anchor.innerText || anchor.textContent || "").replace(/\s+/g, " ").trim();
                var target = navigableFromNode(anchor);
                if (!target || label.length < 12 || /sort by|next page|previous page|web-hd|itunes-hd|blu.?ray|language|magnet|watch online|share/i.test(label)) return;
                if (isMovieCollectionListingPage) {
                    var lowerLabel = label.toLowerCase();
                    if (!["[hdrip]", "[web-dl]", "[webdl]", "[bluray]", "[4k]", "[1080p]", "[720p]"].some(function(tag) { return lowerLabel.indexOf(tag) >= 0; })) return;
                } else if (!/\b(?:19|20)\d{2}\b/.test(label) && !/\/topic\//i.test(target)) return;
                try { if (new URL(target).origin !== window.location.origin) return; } catch (error) { return; }
                if (seenTopics[target]) return;
                seenTopics[target] = true;
                topicItems.push({href:target,label:label,source:anchor});
            });
            topicItems = topicItems.slice(0, 20);
        }

        var torrentLinks = [];
        var videoLinks = [];
        var seen = Object.create(null);
        var candidates = Array.from(document.querySelectorAll("a,button,[role=button],[data-href],[data-url],[data-link],[data-magnet],[data-torrent],[onclick]"));
        candidates.forEach(function(node) {
            var values = [node.getAttribute("href"),node.getAttribute("data-href"),node.getAttribute("data-url"),node.getAttribute("data-link"),node.getAttribute("data-magnet"),node.getAttribute("data-torrent"),node.getAttribute("data-download-url"),node.getAttribute("onclick")];
            var torrent = "";
            var target = "";
            for (var i = 0; i < values.length && !torrent; i++) torrent = directTorrentUrl(values[i]);
            for (var j = 0; j < values.length && !target; j++) target = candidateUrl(values[j]);
            var label = (node.innerText || node.textContent || node.getAttribute("aria-label") || node.title || "").replace(/\s+/g, " ").trim();
            if (torrent && !seen[torrent]) {
                seen[torrent] = true;
                var cleanTorrentLabel = label.replace(/(?:▶\s*)?PLAY\s+MAGNET\s*[·>]*\s*/gi, "").replace(/^\s*GET\s+/i, "").replace(/[\s·>]+/g, " ").trim();
                torrentLinks.push({href:torrent,label:cleanTorrentLabel || (/^magnet:/i.test(torrent) ? "Magnet link" : ".torrent file"),source:node});
            } else if (!torrent && target && /\b(?:magnet|torrent)\b|\.torrent/i.test(label) && !seen[target]) {
                seen[target] = true;
                torrentLinks.push({href:target,label:label || "Torrent file",source:node});
            } else if (!torrent && target && !/sort by|share|recently updated|start date|most viewed|most replies|first page|next page|previous page|jump to content/i.test(label) && !/\b(?:magnet|torrent)\b|\.torrent/i.test(label) && (/\b(watch|play|stream|video|download|2160p|1080p|720p|480p|4k)\b/i.test(label) || /\.(?:mp4|m4v|mkv|webm|m3u8|mpd)(?:[?#]|$)/i.test(target)) && !seen[target]) {
                seen[target] = true;
                videoLinks.push({href:target,label:label || "Open video link",source:node});
            }
        });
        var cachedDetailItems = (isWebHdCategory || isMovieCollectionListingPage) ? topicItems : moviePosterItems;
        if (isWebHdCategory || isMovieCollectionListingPage || isMovieRulzHome) {
            cachedDetailItems.forEach(function(item) {
                var cached = topicCache[item.href];
                if (!cached) return;
                (cached.magnets || []).forEach(function(link) {
                    var href = typeof link === "string" ? link : link.href;
                    if (href && !seen[href]) { seen[href] = true; torrentLinks.push({href:href,label:(typeof link === "string" ? "MAGNET" : link.label) || "MAGNET",source:item.source}); }
                });
                (cached.videos || []).forEach(function(link) {
                    var href = typeof link === "string" ? link : link.href;
                    if (href && !seen[href]) { seen[href] = true; videoLinks.push({href:href,label:(typeof link === "string" ? "DIRECT VIDEO" : link.label) || "DIRECT VIDEO",source:item.source}); }
                });
            });
        }
        torrentLinks = torrentLinks.slice(0, 60);
        videoLinks = videoLinks.slice(0, 60);

        var paginationLinks = { previous: null, next: null, pages: [], current: 1 };
        var isCategoryPage = isWebHdCategory || isMovieRulzListingPage || isMovieCollectionListingPage;
        function getPageNumber(url) {
            var raw = String(url || "");
            var match = raw.match(/[?&](?:page|p)=(\d+)/i) || raw.match(/\/page\/(\d+)(?:\/|$)/i);
            if (match) return parseInt(match[1], 10);
            try { var parsed = new URL(raw, window.location.href); return parseInt(parsed.searchParams.get("page") || parsed.searchParams.get("p") || "1", 10) || 1; } catch (error) { return 1; }
        }
        if (isCategoryPage) {
            paginationLinks.current = getPageNumber(window.location.href);
            var activePage = document.querySelector(".ipsPagination_pageActive,.ipsPagination_page.is-active,.pagination .active,.page-item.active,[aria-current='page']");
            var activeNumber = activePage && parseInt((activePage.innerText || activePage.textContent || "").trim(), 10);
            if (activeNumber > 0) paginationLinks.current = activeNumber;
            var pageNumbers = Object.create(null);
            anchors.forEach(function(anchor) {
                var label = (anchor.innerText || anchor.textContent || "").replace(/\s+/g, " ").trim();
                var rel = (anchor.getAttribute("rel") || "").toLowerCase();
                var hint = (label + " " + rel + " " + (anchor.getAttribute("aria-label") || "") + " " + String(anchor.className || "")).toLowerCase();
                var target = navigableFromNode(anchor);
                if (!target) return;
                var isPrevious = /previous|prev|newer/i.test(hint) || /[‹«←]/i.test(hint);
                var isNext = /next|older/i.test(hint) || /[›»→]/i.test(hint);
                if (isPrevious && !paginationLinks.previous) paginationLinks.previous = {href:target,label:"‹ Previous",source:anchor};
                else if (isNext && !paginationLinks.next) paginationLinks.next = {href:target,label:"Next ›",source:anchor};
                var pageNumber = /^\d+$/.test(label) ? parseInt(label, 10) : 0;
                var pageContext = anchor.closest(".ipsPagination,.pagination,.pages,[class*='pagination'],[class*='Pagination'],[aria-label*='pagination' i]");
                if (pageNumber > 0 && (pageContext || /page[-_ ]?(?:number|item)|pagination/i.test(hint))) {
                    pageNumbers[pageNumber] = {href:target,label:String(pageNumber),number:pageNumber,source:anchor};
                    if (/active|current|selected/i.test(String(anchor.className || "")) || anchor.getAttribute("aria-current") === "page") paginationLinks.current = pageNumber;
                }
            });
            paginationLinks.pages = Object.keys(pageNumbers).map(function(number) { return pageNumbers[number]; }).sort(function(a,b) { return a.number - b.number; });
        }

        function absoluteTopicUrl(raw, base) {
            if (!raw) return "";
            var value = String(raw).replace(/&amp;/gi, "&").replace(/&#x26;/gi, "&").replace(/&#38;/gi, "&").trim();
            var assigned = value.match(/(?:window\.)?location(?:\.href)?\s*=\s*["']([^"']+)/i) || value.match(/(?:window\.)?open\(\s*["']([^"']+)/i);
            if (assigned) value = assigned[1];
            if (/^magnet:/i.test(value)) return value;
            var embedded = value.match(/https?:\/\/[^"'\x60<>\s)]+|(?:^|[=(\["'])\/[^"'\x60<>\s)]+/i);
            if (embedded) value = embedded[0].replace(/^[=(\["']/, "");
            try { return new URL(value, base).href; } catch (error) { return ""; }
        }
        function loadTopicDetails(items) {
            if ((!isWebHdCategory && !isMovieRulzHome && !isMovieCollectionListingPage) || !items.length || !window.fetch) return;
            var missing = items.filter(function(item) { return !topicCache[item.href] && !topicPending[item.href]; });
            if (!missing.length) return;
            var cursor = 0;
            function worker() {
                if (cursor >= missing.length) return Promise.resolve();
                var item = missing[cursor++];
                topicPending[item.href] = true;
                return fetch(item.href, {credentials:"include"}).then(function(response) {
                    if (!response.ok) throw new Error("Topic page request failed");
                    return response.text();
                }).then(function(html) {
                    var doc = new DOMParser().parseFromString(html, "text/html");
                    var scope = doc.querySelector(".ipsType_richText,.cPost_content,.ipsComment_content,[data-role=commentContent],article") || doc.body;
                    var titleNode = doc.querySelector("h1,.ipsType_pageTitle,h2") || doc.querySelector('meta[property="og:title"]');
                    var title = usableTitle(titleNode ? (titleNode.content || titleNode.innerText || titleNode.textContent) : "") || usableTitle(doc.title || "") || item.label;
                    var poster = "";
                    var ogImage = doc.querySelector('meta[property="og:image"]');
                    if (ogImage && ogImage.content) poster = absoluteTopicUrl(ogImage.content, item.href);
                    if (!poster) {
                        var imageNodes = Array.from(doc.querySelectorAll("img"));
                        var selectedImage = imageNodes.find(function(image) {
                            var src = image.getAttribute("src") || image.getAttribute("data-src") || image.getAttribute("data-original") || image.getAttribute("data-lazy-src") || "";
                            var info = (src + " " + (image.alt || "") + " " + (image.title || "") + " " + String(image.className || "")).toLowerCase();
                            var width = parseInt(image.getAttribute("width") || "0", 10);
                            var height = parseInt(image.getAttribute("height") || "0", 10);
                            return src && !/avatar|profile|logo|icon|banner|sprite/.test(info) && (/poster|cover|movie|film|thumbnail|release/.test(info) || (height > width && height > 120));
                        });
                        if (selectedImage) poster = absoluteTopicUrl(selectedImage.getAttribute("src") || selectedImage.getAttribute("data-src") || selectedImage.getAttribute("data-original") || selectedImage.getAttribute("data-lazy-src"), item.href);
                    }
                    var magnets = [];
                    var videos = [];
                    var seenDetail = Object.create(null);
                    Array.from(scope.querySelectorAll("a[href],button,[data-href],[data-url],[data-link],[data-magnet],[data-torrent],[onclick]")).forEach(function(node) {
                        var values = [node.getAttribute("href"),node.getAttribute("data-href"),node.getAttribute("data-url"),node.getAttribute("data-link"),node.getAttribute("data-magnet"),node.getAttribute("data-torrent"),node.getAttribute("data-download-url"),node.getAttribute("onclick")];
                        var label = (node.innerText || node.textContent || node.getAttribute("aria-label") || "").replace(/\s+/g, " ").trim();
                        if (/sort by|share|recently updated|start date|most viewed|most replies|first page|next page|previous page|jump to content/i.test(label)) return;
                        values.forEach(function(raw) {
                            if (!raw) return;
                            var magnetMatch = String(raw).match(/magnet:\?[^"'\x60<>\s)]+/i);
                            var normalized = magnetMatch ? magnetMatch[0] : absoluteTopicUrl(raw, item.href);
                            if (!normalized) return;
                            var labelIsTorrent = /\b(?:magnet|torrent)\b|\.torrent/i.test(label);
                            if (/^magnet:/i.test(normalized) || /\.torrent(?:[?#]|$)/i.test(normalized) || labelIsTorrent) {
                                if (!seenDetail[normalized]) { seenDetail[normalized] = true; magnets.push({href:normalized,label:label || (/^magnet:/i.test(normalized) ? "MAGNET" : "TORRENT")}); }
                            } else if (!labelIsTorrent && (/\b(watch|play|stream|video|download|2160p|1080p|720p|480p|4k)\b/i.test(label) || /\.(?:mp4|m4v|mkv|webm|m3u8|mpd)(?:[?#]|$)/i.test(normalized)) && !seenDetail[normalized]) {
                                seenDetail[normalized] = true;
                                videos.push({href:normalized,label:label || "DIRECT VIDEO"});
                            }
                        });
                    });
                    topicCache[item.href] = {title:title,poster:poster,magnets:magnets,videos:videos};
                }).catch(function() {
                    topicCache[item.href] = {title:item.label,poster:"",magnets:[],videos:[]};
                }).then(function() {
                    delete topicPending[item.href];
                    renderFocusedMedia();
                    return worker();
                });
            }
            Promise.all([worker(),worker(),worker()]).then(function() { renderFocusedMedia(); });
        }

        var panel = document.getElementById("ktele-language-category-menu");
        if (!panel) {
            panel = document.createElement("section");
            panel.id = "ktele-language-category-menu";
            panel.setAttribute("aria-label", "Language categories, posters and media links");
        }
        panel.style.cssText = "display:flex;flex-direction:column;gap:16px;box-sizing:border-box;min-height:100vh;padding:18px;background:radial-gradient(ellipse at 15% 0%,rgba(36,111,180,.32),transparent 42%),radial-gradient(ellipse at 92% 18%,rgba(110,45,157,.24),transparent 38%),linear-gradient(155deg,#080d18,#111927 58%,#090d16);color:#f2f4f8;font:14px sans-serif;position:relative;z-index:2147483647;pointer-events:auto";
        var cinemaStyle = document.getElementById("ktele-cinematic-effects");
        if (!cinemaStyle) { cinemaStyle = document.createElement("style"); cinemaStyle.id = "ktele-cinematic-effects"; (document.head || document.documentElement).appendChild(cinemaStyle); }
        cinemaStyle.textContent = "@keyframes kteleCinematicIn{from{opacity:0;transform:translateY(14px)}to{opacity:1;transform:translateY(0)}}#ktele-language-category-menu article{border:1px solid rgba(117,189,255,.16)!important;box-shadow:0 12px 32px rgba(0,0,0,.34),inset 0 1px rgba(255,255,255,.035);animation:kteleCinematicIn .45s ease both;transition:transform .2s ease,box-shadow .2s ease,border-color .2s ease}#ktele-language-category-menu article:active{transform:scale(.985);box-shadow:0 5px 16px rgba(24,190,236,.22)}#ktele-language-category-menu a{transition:filter .18s ease,transform .18s ease}#ktele-language-category-menu a:active{filter:brightness(1.2);transform:scale(.985)}@media(prefers-reduced-motion:reduce){#ktele-language-category-menu *,#ktele-language-category-menu *:before,#ktele-language-category-menu *:after{animation-duration:.01ms!important;transition-duration:.01ms!important}}";
        var signatureItems = (isWebHdCategory || isMovieCollectionListingPage) ? topicItems : moviePosterItems;
        var topicSignature = signatureItems.map(function(item) {
            var detail = topicCache[item.href];
            return item.href + ":" + (detail ? "loaded:" + (detail.poster || "") + ":" + (detail.title || "") + ":" + JSON.stringify(detail.magnets || []) + ":" + JSON.stringify(detail.videos || []) : "pending");
        }).join("|");
        var signature = (isMovieRulzPage ? "movierulz" : "") + "#" + (isTamilMvForumsHome ? "forums-home" : "") + "#" + (isLanguageLandingPage ? "language-page" : "") + "#" + topicSignature + "#" + languages.map(function(x){return x.label+"="+x.href;}).join("|") + "#" + torrentLinks.map(function(x){return x.href;}).join("|") + "#" + videoLinks.map(function(x){return x.href;}).join("|") + "#" + (qualityCategory ? navigableFromNode(qualityCategory) : "") + "#" + JSON.stringify(paginationLinks);
        if (panel.getAttribute("data-signature") !== signature) {
            panel.setAttribute("data-signature", signature);
            panel.replaceChildren();
            function addMediaLink(container, item, type) {
                if (type === "magnet") {
                    var torrentKind = item.href && item.href.toLowerCase().indexOf("magnet:") === 0 ? "MAGNET" : "TORRENT";
                    var sourceLabel = String(item.label || "").trim();
                    var torrentLabel = "▶ PLAY " + torrentKind + (sourceLabel ? " · " + sourceLabel : "");
                    container.appendChild(makeLink({href:item.href,label:torrentLabel,source:item.source},"display:block;max-width:100%;box-sizing:border-box;padding:11px;border-radius:8px;background:#202630;color:#23d5f3!important;overflow-wrap:anywhere;text-decoration:underline!important;font-weight:700;cursor:pointer;pointer-events:auto"));
                    return;
                }
                var sourceLabel = String(item.label || "").trim();
                if (/FSLv2\s*Server/i.test(sourceLabel)) {
                    container.appendChild(makeLink({href:String(item.href || ""),label:"↗ OPEN FSLv2 SERVER",source:item},"display:block;max-width:100%;box-sizing:border-box;padding:11px;border-radius:8px;background:#202630;color:#23d5f3!important;overflow-wrap:anywhere;text-decoration:underline!important;font-weight:700;cursor:pointer;pointer-events:auto"));
                    return;
                }
                var href = String(item.href || "");
                var path = "";
                try { path = new URL(href, window.location.href).pathname.toLowerCase(); } catch (error) {}
                var extension = path.substring(path.lastIndexOf(".") + 1);
                var fileExtensions = ["mp4", "m4v", "mkv", "webm", "mov", "avi", "3gp", "mp3", "m4a", "aac", "wav", "flac", "ogg", "opus"];
                var canDownload = fileExtensions.indexOf(extension) >= 0;
                var canStream = fileExtensions.indexOf(extension) >= 0 || extension === "m3u8" || extension === "mpd";
                if (!canStream) {
                    var fallbackLabel = "↗ OPEN " + (item.label || "VIDEO SERVER");
                    container.appendChild(makeLink({href:href,label:fallbackLabel,source:item.source},"display:block;max-width:100%;box-sizing:border-box;padding:11px;border-radius:8px;background:#202630;color:#f3c765!important;overflow-wrap:anywhere;text-decoration:underline!important;font-weight:700;cursor:pointer;pointer-events:auto"));
                    return;
                }
                var title = document.createElement("div");
                title.textContent = item.label || "DIRECT VIDEO";
                title.style.cssText = "color:#f3f6fc;font-weight:700;overflow-wrap:anywhere";
                container.appendChild(title);
                var actions = document.createElement("div");
                actions.style.cssText = "display:flex;flex-wrap:wrap;gap:8px";
                function addAction(label, method, color) {
                    var button = document.createElement("button");
                    button.type = "button";
                    button.textContent = label;
                    button.style.cssText = "flex:1;min-height:42px;border:0;border-radius:8px;padding:8px 12px;background:" + color + ";color:#101319;font-weight:700";
                    button.addEventListener("click", function(event) {
                        event.preventDefault();
                        event.stopPropagation();
                        var bridge = window.KTeleTorrent;
                        if (bridge && typeof bridge[method] === "function") bridge[method](href);
                    });
                    actions.appendChild(button);
                }
                addAction("▶ PLAY", "playDirectMedia", "#13cfeF");
                if (canDownload) addAction("↓ DOWNLOAD", "downloadDirectMedia", "#8cf5a7");
                container.appendChild(actions);
            }

            var onlyVideoLinks = (torrentLinks.length + videoLinks.length) > 0 && !isCategoryPage && !isHomePage && !isLanguageLandingPage;
            if (onlyVideoLinks) {
                var hero = document.createElement("header");
                hero.style.cssText = "display:flex;flex-direction:column;gap:8px;padding:22px 18px;border-radius:18px;background:linear-gradient(120deg,rgba(20,39,67,.96),rgba(45,22,72,.9)),linear-gradient(135deg,#16243c,#201535);border:1px solid rgba(112,190,255,.3);box-shadow:0 18px 42px rgba(0,0,0,.38);animation:kteleCinematicIn .5s ease both";
                var eyebrow = document.createElement("div");
                eyebrow.textContent = "K UNIVERSE  •  CINEMA";
                eyebrow.style.cssText = "color:#65dcf3;font-size:11px;font-weight:800;letter-spacing:2px";
                var mediaHeading = document.createElement("div");
                mediaHeading.textContent = pageTitle || "Available video links";
                mediaHeading.style.cssText = "color:#fff;font-size:21px;font-weight:800;line-height:1.3;text-shadow:0 3px 18px rgba(65,166,255,.25)";
                hero.appendChild(eyebrow); hero.appendChild(mediaHeading); panel.appendChild(hero);
                var mediaIndex = 0;
                function appendCinematicLink(item,type) {
                    mediaIndex++;
                    var card = document.createElement("article");
                    card.style.cssText = "display:flex;flex-direction:column;gap:10px;padding:14px;border-radius:16px;background:linear-gradient(145deg,rgba(24,37,58,.96),rgba(15,23,37,.98));animation-delay:" + Math.min(mediaIndex*70,420) + "ms";
                    var label = document.createElement("div");
                    label.textContent = String(mediaIndex).padStart(2,"0") + "  •  " + (type === "magnet" ? "TORRENT SOURCE" : "VIDEO / SERVER LINK");
                    label.style.cssText = "color:#85bfff;font-size:10px;font-weight:800;letter-spacing:1.5px";
                    card.appendChild(label); addMediaLink(card,item,type); panel.appendChild(card);
                }
                torrentLinks.forEach(function(item) { appendCinematicLink(item,"magnet"); });
                videoLinks.forEach(function(item) { appendCinematicLink(item,"video"); });
            } else if (isTamilMvForumsHome) {
                languages.forEach(function(item) {
                    panel.appendChild(makeLink(item,"display:flex;align-items:center;min-height:52px;padding:0 16px;border-radius:10px;background:#282d37;color:#f3f6fc!important;text-decoration:none!important;font-weight:700;cursor:pointer;pointer-events:auto"));
                });
            } else if (isLanguageLandingPage) {
                if (qualityCategory) panel.appendChild(makeLink({href:navigableFromNode(qualityCategory),label:"WEB-HD / iTunes-HD / BluRay",source:qualityCategory},"display:block;padding:16px;border-radius:10px;background:#282d37;color:#f3f6fc!important;text-decoration:none!important;font-weight:700;cursor:pointer;pointer-events:auto"));
            } else if (isMovieRulzPage) {
                languages.forEach(function(item) {
                    panel.appendChild(makeLink(item,"display:inline-flex;align-items:center;min-height:42px;padding:0 14px;border-radius:9px;background:#282d37;color:#f3f6fc!important;text-decoration:none!important;font-weight:700;cursor:pointer;pointer-events:auto"));
                });
                var moviePosterGrid = document.createElement("div");
                moviePosterGrid.style.cssText = "display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;width:100%";
                var movieCardLinks = Object.create(null);
                posters.forEach(function(item) {
                    var detail = item.href ? (topicCache[item.href] || {}) : {};
                    var cardTitle = detail.title || item.label;
                    var posterSrc = detail.poster || item.src;
                    var card = document.createElement("article");
                    card.className = "ktele-movie-poster-card";
                    card.style.cssText = "display:flex;flex-direction:column;gap:9px;min-width:0;border-radius:16px;overflow:hidden;background:linear-gradient(155deg,#172338,#101725 75%);padding:8px;border:1px solid rgba(118,190,255,.24);box-shadow:0 12px 28px rgba(0,0,0,.38)";
                    var posterLink = item.href ? makeLink({href:item.href,label:cardTitle,source:item.source},"position:relative;display:block;width:100%;height:252px;overflow:hidden;border-radius:11px;cursor:pointer;pointer-events:auto") : document.createElement("div");
                    posterLink.textContent = "";
                    var img = document.createElement("img");
                    img.src = posterSrc;
                    img.alt = cardTitle;
                    img.loading = "lazy";
                    img.style.cssText = "display:block;width:100%;height:100%;object-fit:cover;border-radius:11px;background:#141820;transition:transform .35s ease";
                    posterLink.appendChild(img);
                    var posterShade = document.createElement("div");
                    posterShade.textContent = cardTitle;
                    posterShade.style.cssText = "position:absolute;left:0;right:0;bottom:0;padding:38px 10px 10px;background:linear-gradient(transparent,rgba(4,8,16,.94));color:#fff;font-size:14px;font-weight:800;line-height:1.25;text-shadow:0 2px 8px #000;overflow-wrap:anywhere";
                    posterLink.appendChild(posterShade);
                    card.appendChild(posterLink);
                    var caption = makeLink({href:item.href,label:cardTitle,source:item.source},"display:block;padding:2px;color:#f3f6fc!important;font-size:16px;font-weight:700;line-height:1.4;overflow-wrap:anywhere;text-decoration:none!important;cursor:pointer");
                    card.appendChild(caption);
                    var fslOptions = (detail.videos || []).concat(videoLinks.filter(function(link) { return link.source === item.source; }));
                    var fslOption = fslOptions.find(function(link) {
                        var label = typeof link === "string" ? "" : String(link.label || "");
                        var href = typeof link === "string" ? link : String(link.href || "");
                        return /FSLv2\s*Server/i.test(label) || /FSLv2\s*Server/i.test(href);
                    });
                    if (isSupportedMovieLanguageCategory) {
                        var fslHref = fslOption ? (typeof fslOption === "string" ? fslOption : String(fslOption.href || "")) : "";
                        var fslButton = document.createElement("button");
                        fslButton.type = "button";
                        fslButton.setAttribute("aria-label", "K-UNIVERSE Play Now - " + cardTitle);
                        fslButton.style.cssText = "display:flex;align-items:center;justify-content:center;gap:10px;width:100%;min-height:54px;padding:10px 14px;border:1px solid rgba(81,220,255,.55);border-radius:15px;background:linear-gradient(100deg,#08b9dc,#1678db 60%,#7d43d8);box-shadow:0 8px 22px rgba(0,173,226,.22);color:#fff;font-weight:800;font-size:15px;cursor:pointer";
                        var fslMark = document.createElement("span");
                        fslMark.textContent = "K";
                        fslMark.style.cssText = "display:inline-flex;align-items:center;justify-content:center;width:29px;height:29px;border-radius:50%;background:#fff;color:#147dbb;font-weight:900;font-size:18px";
                        var fslText = document.createElement("span");
                        fslText.textContent = "K-UNIVERSE  ·  PLAY NOW";
                        fslButton.appendChild(fslMark); fslButton.appendChild(fslText);
                        fslButton.addEventListener("click", function(event) {
                            event.preventDefault(); event.stopPropagation();
                            var bridge = window.KTeleTorrent;
                            if (fslHref && bridge && typeof bridge.playDirectMedia === "function") bridge.playDirectMedia(fslHref);
                            else window.location.assign(item.href);
                        });
                        card.appendChild(fslButton);
                    }
                    if (!isMovieRulzListingPage) {
                    (detail.magnets || []).forEach(function(link) {
                        var href = typeof link === "string" ? link : link.href;
                        if (!href || movieCardLinks[href]) return;
                        movieCardLinks[href] = true;
                        addMediaLink(card,{href:href,label:typeof link === "string" ? "" : link.label,source:item.source},"magnet");
                    });
                    (detail.videos || []).forEach(function(link) {
                        var href = typeof link === "string" ? link : link.href;
                        if (!href || movieCardLinks[href]) return;
                        movieCardLinks[href] = true;
                        addMediaLink(card,{href:href,label:typeof link === "string" ? "" : link.label,source:item.source},"video");
                    });
                    torrentLinks.forEach(function(link) {
                        if (link.source === item.source && !movieCardLinks[link.href]) {
                            movieCardLinks[link.href] = true;
                            addMediaLink(card,link,"magnet");
                        }
                    });
                    videoLinks.forEach(function(link) {
                        if (link.source === item.source && !movieCardLinks[link.href]) {
                            movieCardLinks[link.href] = true;
                            addMediaLink(card,link,"video");
                        }
                    });
                    }
                    moviePosterGrid.appendChild(card);
                });
                panel.appendChild(moviePosterGrid);
                if (!isMovieRulzListingPage) {
                var movieExtraLinks = null;
                function addMovieExtraLink(item,type) {
                    if (movieCardLinks[item.href]) return;
                    movieCardLinks[item.href] = true;
                    if (!movieExtraLinks) {
                        movieExtraLinks = document.createElement("article");
                        movieExtraLinks.style.cssText = "display:flex;flex-direction:column;gap:10px;width:100%;box-sizing:border-box;border-radius:12px;background:#202630;padding:12px";
                        var heading = document.createElement("div");
                        heading.textContent = "Additional links";
                        heading.style.cssText = "color:#f3f6fc;font-size:16px;font-weight:700";
                        movieExtraLinks.appendChild(heading);
                    }
                    addMediaLink(movieExtraLinks,item,type);
                }
                torrentLinks.forEach(function(item) { addMovieExtraLink(item,"magnet"); });
                videoLinks.forEach(function(item) { addMovieExtraLink(item,"video"); });
                if (movieExtraLinks) panel.appendChild(movieExtraLinks);
                }
            } else {
                if ((isWebHdCategory || isMovieCollectionListingPage) && topicItems.length) {
                    var releaseGrid = document.createElement("div");
                    releaseGrid.style.cssText = "display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;width:100%";
                    var cardLinkSet = Object.create(null);
                    topicItems.forEach(function(item) {
                        var detail = topicCache[item.href] || {};
                        var listPoster = posters.find(function(poster) { return poster.href === item.href; });
                        var posterSrc = detail.poster || (listPoster && listPoster.src) || "";
                        var card = document.createElement("article");
                        card.className = "ktele-movie-poster-card";
                        card.style.cssText = "display:flex;flex-direction:column;gap:8px;min-width:0;width:100%;box-sizing:border-box;border-radius:16px;overflow:hidden;background:linear-gradient(155deg,#172338,#101725 75%);padding:8px;border:1px solid rgba(118,190,255,.24);box-shadow:0 12px 28px rgba(0,0,0,.38)";
                        var posterTitle = detail.title || item.label || pageTitle || "Movie";
                        var posterLink = item.href ? makeLink({href:item.href,label:posterTitle,source:item.source},"position:relative;display:block;width:100%;height:230px;overflow:hidden;border-radius:11px;cursor:pointer;pointer-events:auto") : document.createElement("div");
                        posterLink.textContent = "";
                        posterLink.style.background = "radial-gradient(ellipse at 25% 15%,rgba(45,129,185,.55),transparent 40%),linear-gradient(145deg,#172b49,#211532 60%,#0a101c)";
                        if (posterSrc) {
                            var img = document.createElement("img");
                            img.src = posterSrc;
                            img.alt = posterTitle;
                            img.loading = "lazy";
                            img.style.cssText = "display:block;width:100%;height:100%;object-fit:cover;border-radius:11px;transition:transform .35s ease";
                            posterLink.appendChild(img);
                        }
                        var posterShade = document.createElement("div");
                        posterShade.textContent = posterTitle;
                        posterShade.style.cssText = "position:absolute;left:0;right:0;bottom:0;padding:42px 10px 11px;background:linear-gradient(transparent,rgba(4,8,16,.96));color:#fff;font-size:14px;font-weight:800;line-height:1.25;text-shadow:0 2px 8px #000;overflow-wrap:anywhere";
                        posterLink.appendChild(posterShade);
                        card.appendChild(posterLink);
                        releaseGrid.appendChild(card);
                    });
                    panel.appendChild(releaseGrid);
                } else {
                    var simplePosterGrid = document.createElement("div");
                    simplePosterGrid.style.cssText = "display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;width:100%;box-sizing:border-box";
                    posters.forEach(function(item) {
                        var card = document.createElement("article");
                        card.style.cssText = "display:flex;flex-direction:column;gap:8px;min-width:0;width:100%;box-sizing:border-box;border-radius:16px;overflow:hidden;background:radial-gradient(ellipse at 15% 0%,rgba(60,126,190,.24),transparent 45%),linear-gradient(155deg,#202a3c,#111722 78%);padding:8px;border:1px solid rgba(118,190,255,.28);box-shadow:0 12px 28px rgba(0,0,0,.4)";
                        var posterLink = item.href ? makeLink({href:item.href,label:item.label,source:item.source},"position:relative;display:block;width:100%;aspect-ratio:2/3;overflow:hidden;border-radius:11px;cursor:pointer;pointer-events:auto;background:linear-gradient(145deg,#182947,#281736,#0d1422)") : document.createElement("div");
                        var img = document.createElement("img");
                        img.src = item.src;
                        img.alt = item.label;
                        img.loading = "lazy";
                        img.style.cssText = "display:block;width:100%;height:100%;object-fit:cover;border-radius:11px;transition:transform .35s ease";
                        posterLink.appendChild(img);
                        var posterShade = document.createElement("div");
                        posterShade.textContent = item.label || pageTitle;
                        posterShade.style.cssText = "position:absolute;left:0;right:0;bottom:0;padding:38px 9px 9px;background:linear-gradient(transparent,rgba(4,8,16,.96));color:#fff;font-size:13px;font-weight:800;line-height:1.3;text-shadow:0 2px 8px #000;overflow-wrap:anywhere";
                        posterLink.appendChild(posterShade);
                        card.appendChild(posterLink);
                        var caption = document.createElement("div");
                        caption.textContent = item.label || pageTitle;
                        caption.style.cssText = "min-height:36px;padding:1px;color:#f3f6fc;font-size:14px;font-weight:700;line-height:1.3;overflow-wrap:anywhere;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden";
                        card.appendChild(caption);
                        simplePosterGrid.appendChild(card);
                    });
                    panel.appendChild(simplePosterGrid);
                    var remainingLinksCard = null;
                    function appendRemainingLink(item,type) {
                        if (!remainingLinksCard) {
                            remainingLinksCard = document.createElement("article");
                            remainingLinksCard.style.cssText = "display:flex;flex-direction:column;gap:10px;width:100%;box-sizing:border-box;border-radius:12px;background:#202630;padding:12px";
                            var heading = document.createElement("div");
                            heading.textContent = "Additional links";
                            heading.style.cssText = "color:#f3f6fc;font-size:16px;font-weight:700";
                            remainingLinksCard.appendChild(heading);
                        }
                        addMediaLink(remainingLinksCard,item,type);
                    }
                    torrentLinks.forEach(function(item) { appendRemainingLink(item,"magnet"); });
                    videoLinks.forEach(function(item) { appendRemainingLink(item,"video"); });
                    if (remainingLinksCard) panel.appendChild(remainingLinksCard);
                }
            }
            if (isCategoryPage && (paginationLinks.previous || paginationLinks.next || paginationLinks.pages.length)) {
                var navigation = document.createElement("nav");
                navigation.setAttribute("aria-label", "Category pages");
                navigation.style.cssText = "position:sticky;bottom:0;z-index:2147483647;display:flex;align-items:center;gap:6px;max-width:100%;overflow-x:auto;padding:10px 8px;background:#101319;border-top:1px solid #3a414d";
                function addPageLabel(label, active) {
                    var node = document.createElement("span");
                    node.textContent = label;
                    node.style.cssText = "flex:0 0 auto;display:inline-flex;align-items:center;justify-content:center;min-width:40px;min-height:40px;padding:0 10px;border-radius:8px;background:" + (active ? "#13cfeF" : "#282d37") + ";color:" + (active ? "#001117" : "#f3f6fc") + ";font-weight:700";
                    navigation.appendChild(node);
                }
                if (paginationLinks.previous) navigation.appendChild(makeLink(paginationLinks.previous,"flex:0 0 auto;display:inline-flex;align-items:center;min-height:40px;padding:0 10px;border-radius:8px;background:#282d37;color:#f3f6fc!important;text-decoration:none!important;font-weight:700"));
                addPageLabel("Page " + paginationLinks.current, true);
                paginationLinks.pages.forEach(function(page) {
                    if (page.number === paginationLinks.current) return;
                    navigation.appendChild(makeLink(page,"flex:0 0 auto;display:inline-flex;align-items:center;justify-content:center;min-width:40px;min-height:40px;padding:0 10px;border-radius:8px;background:#282d37;color:#f3f6fc!important;text-decoration:none!important;font-weight:700"));
                });
                if (paginationLinks.next) navigation.appendChild(makeLink(paginationLinks.next,"flex:0 0 auto;display:inline-flex;align-items:center;min-height:40px;padding:0 10px;border-radius:8px;background:#13cfeF;color:#001117!important;text-decoration:none!important;font-weight:700"));
                panel.appendChild(navigation);
            }
        }
        var style = document.getElementById("ktele-focused-view-style");
        if (!style) {
            style = document.createElement("style");
            style.id = "ktele-focused-view-style";
            (document.head || document.documentElement).appendChild(style);
        }
        style.textContent = "body.ktele-focus-view{margin:0!important;background:#101319!important;pointer-events:auto!important}body.ktele-focus-view>:not(#ktele-language-category-menu){display:none!important;pointer-events:none!important}#ktele-language-category-menu{display:flex!important;pointer-events:auto!important}#ktele-language-category-menu a,#ktele-language-category-menu button{pointer-events:auto!important;position:relative;z-index:2147483647}";
        if (panel.parentElement !== document.body) document.body.insertBefore(panel, document.body.firstChild);
        document.body.classList.add("ktele-focus-view");
        loadTopicDetails((isWebHdCategory || isMovieCollectionListingPage) ? topicItems : moviePosterItems);
    }
    renderFocusedMedia();
    setTimeout(renderFocusedMedia, 700);
    setTimeout(renderFocusedMedia, 1800);
})();
"""
private val BLOCKED_AD_HOST_MARKERS = listOf(
    "doubleclick.net", "googlesyndication.com", "googleadservices.com",
    "adservice.google.com", "adsystem.com", "adnxs.com", "amazon-adsystem.com",
    "popads.net", "popcash.net", "propellerads.com", "exoclick.com",
    "onclickads.net", "trafficjunky.com", "adskeeper.com", "adsterra.com",
    "monetag.com", "clickadu.com", "juicyads.com", "hilltopads.net",
    "ad-maven.com", "adf.ly", "linkvertise.com", "taboola.com", "outbrain.com",
    "revcontent.com", "mgid.com", "criteo.com", "media.net", "quantserve.com",
    "scorecardresearch.com", "sharethrough.com", "bidvertiser.com", "appier.com",
    "googletagmanager.com", "googletagservices.com", "adcash.com",
    "popunder.net", "adfoc.us", "clickadilla.com", "exosrv.com",
    "smartadserver.com", "casalemedia.com", "rubiconproject.com", "openx.net",
    "pubmatic.com", "adsrvr.org", "moatads.com", "adform.net",
    "fannerascared.com", "d7oc8z3lu6svo.cloudfront.net",
    "dotflix.website", "hubcloud.mov", "new10.gdflix.io", "new11.gdflix.io",
    "vik1ngf1le.online", "gofile.io", "drivenext.cfd"
)

private val BLOCKED_AD_PATH_MARKERS = listOf(
    "/adserver", "/adservice", "/ads/", "/ads?", "/banner", "/banners/",
    "/popunder", "/popup", "/adframe", "/ad_iframe", "/advert", "/sponsor",
    "doubleclick", "googlesyndication", "googleadservices", "googletagmanager",
    "googletagservices", "ad_script", "adsbygoogle",
    "rnnjyxtq7mkpdb9p6/43140", "lzcod=1738638"
)

private fun isAutoEmbedUrl(rawUrl: String): Boolean {
    val host = runCatching { Uri.parse(rawUrl).host?.lowercase() }.getOrNull()
        ?: return false
    return host == "autoembed.app" || host.endsWith(".autoembed.app")
}

private fun isFastServerSharePage(rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val host = uri.host?.lowercase().orEmpty()
    val prefix = host.substringBefore(".dotflix.website")
    val validHost = host.endsWith(".dotflix.website") && prefix.startsWith("dt") && prefix.drop(2).isNotEmpty() && prefix.drop(2).all { it.isDigit() }
    val fileId = uri.path.orEmpty().removePrefix("/share/")
    return uri.scheme == "https" && validHost && uri.path.orEmpty().startsWith("/share/") && fileId.isNotBlank() && !fileId.contains("/")
}

private fun isAllowedFastServerResource(rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val host = uri.host?.lowercase().orEmpty()
    val prefix = host.substringBefore(".dotflix.website")
    val validHost = host.endsWith(".dotflix.website") && prefix.startsWith("dt") && prefix.drop(2).isNotEmpty() && prefix.drop(2).all { it.isDigit() }
    if (!validHost || uri.scheme != "https") return false
    val path = uri.path.orEmpty()
    return path.startsWith("/share/") || path.startsWith("/_next/static/") || path == "/dotflix-mark.svg" || path == "/favicon.ico" || path.startsWith("/api/")
}

private fun isBlockedAdRequest(rawUrl: String): Boolean {
    if (isExplicitAdultDestination(rawUrl)) return true
    if (isAllowedFastServerResource(rawUrl)) return false
    if (isAutoEmbedUrl(rawUrl)) return false

    val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val host = parsed.host?.lowercase() ?: return false
    val lowerUrl = rawUrl.lowercase()
    val adSubdomain = host.split('.').any { it in setOf("ad", "ads", "adserver", "adservice", "adnetwork", "adserving", "popunder", "popads", "advertising", "tracker", "tracking") }
    return adSubdomain || BLOCKED_AD_HOST_MARKERS.any { host == it || host.endsWith(".$it") } ||
        BLOCKED_AD_PATH_MARKERS.any { lowerUrl.contains(it) }
}

private fun isBlockedAdHost(rawUrl: String): Boolean {
    if (isAllowedFastServerResource(rawUrl)) return false
    val host = runCatching { Uri.parse(rawUrl).host?.lowercase() }.getOrNull() ?: return false
    val adSubdomain = host.split('.').any { it in setOf("ad", "ads", "adserver", "adservice", "adnetwork", "adserving", "popunder", "popads", "advertising", "tracker", "tracking") }
    return adSubdomain || BLOCKED_AD_HOST_MARKERS.any { host == it || host.endsWith(".$it") }
}

private fun isMalluMvPage(rawUrl: String): Boolean {
    val host = runCatching { Uri.parse(rawUrl).host?.lowercase().orEmpty() }.getOrDefault("")
    return host.contains("mallumv")
}

private fun hasBlockedAdPath(rawUrl: String): Boolean = BLOCKED_AD_PATH_MARKERS.any { rawUrl.lowercase().contains(it) }

private fun isFastServerActionNavigation(currentUrl: String, targetUrl: String): Boolean {
    val current = runCatching { Uri.parse(currentUrl) }.getOrNull() ?: return false
    val target = runCatching { Uri.parse(targetUrl) }.getOrNull() ?: return false
    val host = current.host?.lowercase().orEmpty()
    val prefix = host.substringBefore(".dotflix.website")
    val isFastHost = host.endsWith(".dotflix.website") && prefix.startsWith("dt") && prefix.drop(2).isNotEmpty() && prefix.drop(2).all { it.isDigit() }
    return isFastHost && current.scheme == "https" && target.scheme == "https" && target.host?.equals(host, ignoreCase = true) == true
}
private fun isBlockedAdNavigation(rawUrl: String, userSelectedMainFrameLink: Boolean, currentUrl: String? = null): Boolean {
    if (isExplicitAdultDestination(rawUrl) || isSuspiciousAdLandingUrl(rawUrl)) return true
    if (userSelectedMainFrameLink && currentUrl?.let { isFastServerActionNavigation(it, rawUrl) } == true) return false
    if (isAutoEmbedUrl(rawUrl)) return false
    return isBlockedAdHost(rawUrl) || (hasBlockedAdPath(rawUrl) && !userSelectedMainFrameLink)
}

private fun isSuspiciousAdLandingUrl(rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val host = uri.host?.lowercase().orEmpty()
    val value = Uri.decode(rawUrl).replace('+', ' ').lowercase()
    if (host == "casinovora.pro" || host.endsWith(".casinovora.pro")) return true
    val gambling = listOf("casino", "gambling", "betting", "sportsbook", "slotlounge", "lucky7", "neosurf")
        .any { value.contains(it) }
    val promotion = listOf("bonus", "deposit", "free spin", "free-spin", "freespin", "play-now", "play now", "choose-and-play", "choose and play", "sponsored", "affiliate", "casino-review")
        .any { value.contains(it) } || (value.contains("best") && value.contains("casino"))
    return gambling && promotion
}

private val BLOCKED_ADULT_HOST_MARKERS = listOf(
    "pornhub.com", "xvideos.com", "xnxx.com", "xhamster.com", "redtube.com",
    "youporn.com", "spankbang.com", "brazzers.com", "onlyfans.com", "chaturbate.com",
    "stripchat.com", "livejasmin.com", "xtube.com", "tube8.com", "beeg.com"
)

private fun isExplicitAdultDestination(rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val host = uri.host?.lowercase() ?: return false
    if (host.contains("viztu") || host.contains("vistu")) return true
    if (BLOCKED_ADULT_HOST_MARKERS.any { host == it || host.endsWith(".$it") }) return true
    val path = uri.path.orEmpty().lowercase()
    return listOf("/adult", "/porn", "/xxx", "/erotic", "/nude", "/explicit")
        .any { path.contains(it) }
}

private fun isCrossSiteMainFrameNavigation(currentUrl: String, targetUrl: String): Boolean {
    val currentHost = runCatching { Uri.parse(currentUrl).host?.lowercase() }.getOrNull() ?: return false
    val targetHost = runCatching { Uri.parse(targetUrl).host?.lowercase() }.getOrNull() ?: return false
    return currentHost != targetHost &&
        !currentHost.endsWith(".$targetHost") &&
        !targetHost.endsWith(".$currentHost")
}

private const val AUTOEMBED_START_WATCHING_HOOK = """
(function() {
    if (window.__kteleAutoEmbedStartHook) return;
    window.__kteleAutoEmbedStartHook = true;
    document.addEventListener('click', function(event) {
        var link = event.target.closest && event.target.closest('a[href="/home"]');
        if (!link) return;
        event.preventDefault();
        window.location.href = new URL('/home', window.location.origin).toString();
    }, true);
})();
"""

private const val AD_CLEANUP_HOOK = """
(function() {
    if (window.__kteleAdCleanupInstalled) return;
    window.__kteleAdCleanupInstalled = true;

    var markerPattern = /(^|[-_])(?:ad|ads|advert|advertisement|banner|popunder|sponsor)(?:$|[-_])/i;
    var urlPattern = /(doubleclick|googlesyndication|googleadservices|adservice|adsystem|adnxs|popads|popcash|propellerads|exoclick|onclickads|trafficjunky|adskeeper|adsterra|monetag|clickadu|juicyads|hilltopads|ad-maven|taboola|outbrain|revcontent|mgid|criteo|media\.net|quantserve|scorecardresearch|sharethrough|bidvertiser|googletagmanager|googletagservices|fannerascared|d7oc8z3lu6svo\.cloudfront\.net|lzcod=1738638|rnnjyxtq7mkpdb9p6)/i;

    function styleBackgroundImage(node) {
        try { return window.getComputedStyle(node).backgroundImage || ''; } catch (_) { return ''; }
    }

    function hideIfAd(node) {
        if (!(node instanceof Element)) return;
        var id = node.id || '';
        var className = typeof node.className === 'string' ? node.className : '';
        var source = node.getAttribute('src') || node.getAttribute('data-src') || '';
        var altText = node.getAttribute('alt') || node.getAttribute('title') || '';
        var backgroundImage = styleBackgroundImage(node);
        var markerText = id + ' ' + className + ' ' + altText + ' ' + source + ' ' + backgroundImage;
        var adultAssetPattern = /(^|[-_\/.])(?:adult|porn|xxx|nsfw|nude|hentai|explicit)(?:$|[-_\/.])/i;
        var hasAdMarker = markerPattern.test(markerText) || urlPattern.test(source + ' ' + backgroundImage) || adultAssetPattern.test(markerText);
        var tagIsAdMedia = /^(IFRAME|INS|SCRIPT)$/.test(node.tagName) && (hasAdMarker || urlPattern.test(source));
        var style = window.getComputedStyle(node);
        var rect = node.getBoundingClientRect();
        var floating = (style.position === 'fixed' || style.position === 'absolute') && Number(style.zIndex || 0) > 10;
        var centered = rect.width > 180 && rect.height > 60 && rect.top > 70 && rect.bottom < window.innerHeight - 60;
        var hasBackgroundCreative = !!backgroundImage && backgroundImage !== 'none';
        var hasCreativeMedia = /^(IFRAME|INS|IMG|VIDEO)$/.test(node.tagName) ||
            !!node.querySelector('iframe, ins, img, video') || hasBackgroundCreative;
        var largeOverlay = rect.width >= Math.max(180, window.innerWidth * 0.32) &&
            rect.height >= Math.max(100, window.innerHeight * 0.22);
        var hasOverlayAction = node.tagName === 'A' || node.tagName === 'BUTTON' ||
            !!node.querySelector('a, button, [role=button]');
        var floatingMedia = floating && centered && hasCreativeMedia &&
            (largeOverlay || hasOverlayAction);

        if (hasAdMarker || tagIsAdMedia || floatingMedia) {
            node.style.setProperty('display', 'none', 'important');
            var parent = node.parentElement;
            for (var depth = 0; parent && depth < 3; depth++, parent = parent.parentElement) {
                var parentStyle = window.getComputedStyle(parent);
                var parentRect = parent.getBoundingClientRect();
                if ((parentStyle.position === 'fixed' || parentStyle.position === 'absolute') &&
                    Number(parentStyle.zIndex || 0) > 10 && parentRect.width > 180 && parentRect.height > 60) {
                    parent.style.setProperty('display', 'none', 'important');
                } else {
                    break;
                }
            }
        }
    }

    function removeAdLabeledSections(root) {
        if (!root || !root.querySelectorAll) return;
        root.querySelectorAll('h1, h2, h3, h4, h5, p, span, div').forEach(function(label) {
            var text = (label.innerText || label.textContent || '').trim().replace(/ +/g, ' ');
            if (!/^advertisements?$/i.test(text)) return;

            var target = label;
            for (var depth = 0; depth < 4 && target.parentElement; depth++) {
                var candidate = target.parentElement;
                var candidateText = (candidate.innerText || candidate.textContent || '').trim().replace(/ +/g, ' ');
                var candidateStyle = window.getComputedStyle(candidate);
                var rect = candidate.getBoundingClientRect();
                var markerText = (candidate.id || '') + ' ' + String(candidate.className || '');
                var isAdContainer = markerPattern.test(markerText);
                var isLargeAdBlock = rect.width > Math.max(240, window.innerWidth * 0.65) &&
                    rect.height > 100 && candidateText.length <= 160;
                if (isAdContainer || isLargeAdBlock || candidateStyle.position === 'absolute') {
                    target = candidate;
                } else {
                    break;
                }
            }
            target.style.setProperty('display', 'none', 'important');
        });
    }

    function removeFakeNotificationPrompts(root) {
        if (!root || !root.querySelectorAll) return;
        root.querySelectorAll('div, section, aside, [role="dialog"]').forEach(function(node) {
            var text = (node.innerText || node.textContent || "").replace(/\s+/g, " ").toLowerCase();
            if (!text.includes("chrome mobile privacy") || !text.includes("notification system") ||
                !text.includes("click") || !text.includes("allow")) return;
            var target = node;
            for (var depth = 0; depth < 4 && target.parentElement; depth++) {
                var style = window.getComputedStyle(target);
                var rect = target.getBoundingClientRect();
                if ((style.position === "fixed" || style.position === "absolute") &&
                    Number(style.zIndex || 0) > 10 && rect.width > 180 && rect.height > 90) break;
                target = target.parentElement;
            }
            target.style.setProperty("display", "none", "important");
        });
    }

    function removeOpenEyeAdButtons(root) {
        if (!root || !root.querySelectorAll) return;
        root.querySelectorAll('a, button, [role="button"], div').forEach(function(node) {
            var text = String(node.innerText || node.textContent || "").trim().toLowerCase().replace(/\s+/g, " ");
            if (text !== "open 👀" && text !== "open 👀️") return;
            var style = window.getComputedStyle(node);
            var floating = (style.position === "fixed" || style.position === "absolute") && Number(style.zIndex || 0) > 5;
            var link = node.tagName === "A" ? node : node.querySelector("a[href]");
            var external = false;
            try { external = !!link && new URL(link.href, window.location.href).origin !== window.location.origin; } catch (_) {}
            if (!floating && !external) return;
            var target = node;
            for (var depth = 0, parent = node.parentElement; parent && depth < 3; depth++, parent = parent.parentElement) {
                var parentStyle = window.getComputedStyle(parent);
                var parentRect = parent.getBoundingClientRect();
                if ((parentStyle.position === "fixed" || parentStyle.position === "absolute") && Number(parentStyle.zIndex || 0) > 5 && parentRect.width < window.innerWidth * 0.8 && parentRect.height < 180) target = parent;
            }
            target.style.setProperty("display", "none", "important");
        });
    }

    function cleanAds(root) {
        if (!root || !root.querySelectorAll) return;
        removeFakeNotificationPrompts(root);
        removeOpenEyeAdButtons(root);
        hideIfAd(root);
        root.querySelectorAll('iframe, ins, img, video, script, [id], [class], [style]').forEach(hideIfAd);
        removeAdLabeledSections(root);
    }

    cleanAds(document.documentElement);
    new MutationObserver(function(records) {
        records.forEach(function(record) {
            if (record.type === 'attributes') {
                var target = record.target;
                if (!(record.attributeName === 'style' && target.style && target.style.display === 'none')) cleanAds(target);
                return;
            }
            record.addedNodes.forEach(function(node) {
                if (node.nodeType === 1) cleanAds(node);
            });
        });
    }).observe(document.documentElement, {
        childList: true, subtree: true, attributes: true,
        attributeFilter: ['style', 'class', 'id', 'src', 'data-src', 'alt', 'title']
    });
})();
"""

private const val POPUP_BLOCKER_HOOK = """
(function() {
    if (window.__ktelePopupBlockerInstalled) return;
    window.__ktelePopupBlockerInstalled = true;
    window.open = function() { return null; };
    document.addEventListener("click", function(event) {
        var link = event.target.closest && event.target.closest("a[target=\"_blank\"]");
        if (link) link.removeAttribute("target");
    }, true);
})();
"""

private const val MOVIE_COLLECTION_POSTER_HOOK = """
(function() {
    if (window.__kteleMovieCollectionPosterHook) return;
    window.__kteleMovieCollectionPosterHook = true;
    function isReleaseLink(a) {
        var text = (a.innerText || a.textContent || "").replace(/\s+/g, " ").trim();
        return /\[(?:HDRip|WEB[- ]?DL|BluRay|4K|2160p|1080p|720p)\]/i.test(text) || (/\b(?:TRUE\s+)?(?:WEB[- ]?DL|HDRip|BluRay)\b/i.test(text) && /\b(?:4K|2160p|1080p|720p)\b/i.test(text));
    }
    function qualityRank(text) {
        text = String(text || "").toLowerCase();
        if (/\b(?:2160p|4k|uhd)\b/.test(text)) return 4;
        if (/\b1080p\b/.test(text)) return 3;
        if (/\b720p\b/.test(text)) return 2;
        if (/\b(?:540p|480p)\b/.test(text)) return 1;
        return 0;
    }
    function qualityLabel(text) {
        var m = String(text || "").match(/\b(2160p|4k|1080p|720p|540p|480p)\b/i);
        return m ? m[1].toUpperCase() : "MAGNET";
    }
    function movieTitle(raw) {
        var text = String(raw || "").replace(/\s+/g, " ").trim();
        text = text.replace(/^\s*(?:2160p|4k|1080p|720p|540p|480p)\s*(?:quality)?\s*[-:|·]*\s*/i, "");
        text = text.replace(/\b(?:quality|true\s+web[- ]?dl|web[- ]?dl|web[- ]?rip|hdrip|bluray|brrip|hevc|x26[45]|avc|aac|ddp?\d?(?:\.\d)?|audio|language|genre|file\s*size|size)\b[\s\S]*$/i, "");
        text = text.replace(/\b(?:2160p|1080p|720p|540p|480p)\b[\s\S]*$/i, "");
        text = text.replace(/[|·\-:]+$/g, "").trim();
        return text || "Movie";
    }
    function parseMagnet(value, label) {
        if (!value) return null;
        var raw = String(value).replace(/&amp;/gi, "&").replace(/&#38;/gi, "&").trim();
        var decoded = raw;
        try { decoded = decodeURIComponent(raw); } catch (_) {}
        var match = (raw + " " + decoded).match(/magnet:\?[^"'<>\s]+/i);
        if (!match && /^magnet:/i.test(raw)) match = [raw];
        if (!match) return null;
        var href = match[0].replace(/[),;]+$/, "");
        var info = String(label || "") + " " + href;
        if (/\b(?:adult|porn|xxx|hentai|nude)\b/i.test(info)) return null;
        return {href:href,label:String(label || ""),rank:qualityRank(info),quality:qualityLabel(info)};
    }
    function fetchRelease(url) {
        return fetch(url, {credentials:"include"}).then(function(response) {
            if (!response.ok) throw new Error("release unavailable");
            return response.text();
        }).then(function(html) {
            var doc = new DOMParser().parseFromString(html, "text/html");
            var fastNode = Array.from(doc.querySelectorAll("a[href]")).find(function(a) {
                var label = (a.innerText || a.textContent || a.getAttribute("aria-label") || "").replace(/\s+/g, " ").toLowerCase();
                return /fastest server|fast download|fastest download/.test(label);
            });
            var fastUrl = fastNode ? fastNode.href : "";
            var internalNode = Array.from(doc.querySelectorAll('a[href*="/internal/"]')).sort(function(a,b) { return qualityRank((b.innerText || b.textContent || "")) - qualityRank((a.innerText || a.textContent || "")); })[0];
            var internalUrl = internalNode ? internalNode.href : "";
            var ogImage = doc.querySelector('meta[property="og:image"]');
            var poster = ogImage && ogImage.content ? ogImage.content : "";
            var titleNode = doc.querySelector('meta[property="og:title"]') || doc.querySelector("h1,h2");
            var title = titleNode ? String(titleNode.content || titleNode.innerText || titleNode.textContent || "").replace(/\s+/g, " ").trim() : "";
            var magnets = [];
            function add(value, label) {
                var item = parseMagnet(value, label);
                if (item && !magnets.some(function(x) { return x.href === item.href; })) magnets.push(item);
            }
            Array.from(doc.querySelectorAll('a[href], [data-magnet], [data-href], [data-url], [data-clipboard-text], [data-download], [onclick]')).forEach(function(node) {
                var label = (node.innerText || node.textContent || node.getAttribute("aria-label") || "").replace(/\s+/g, " ").trim();
                [node.getAttribute("href"),node.getAttribute("data-magnet"),node.getAttribute("data-href"),node.getAttribute("data-url"),node.getAttribute("data-clipboard-text"),node.getAttribute("data-download"),node.getAttribute("onclick")].forEach(function(value) { add(value, label); });
            });
            var embedded = html.match(/magnet:\?[^"'<>\s]+/ig) || [];
            embedded.forEach(function(value) { add(value, title); });
            magnets.sort(function(a, b) { return b.rank - a.rank; });
            var result = {title:title,poster:poster,magnets:magnets,fastUrl:fastUrl};
            if (fastUrl || !internalUrl) return result;
            return fetch(internalUrl, {credentials:"include"}).then(function(response) {
                if (!response.ok) return result;
                return response.text();
            }).then(function(internalHtml) {
                if (typeof internalHtml !== "string") return result;
                var internalDoc = new DOMParser().parseFromString(internalHtml, "text/html");
                var internalFast = Array.from(internalDoc.querySelectorAll("a[href]")).find(function(a) {
                    var label = (a.innerText || a.textContent || a.getAttribute("aria-label") || "").replace(/\s+/g, " ").toLowerCase();
                    return /fastest server|fast download|fastest download/.test(label);
                });
                if (internalFast) result.fastUrl = internalFast.href;
                return result;
            }).catch(function() { return result; });
        });
    }
    var context = (window.location.href + " " + (document.title || "") + " " + ((document.querySelector(".ipsBreadcrumb,[aria-label*=breadcrumb],.breadcrumb,h1") || {}).innerText || "") + " " + ((document.body && document.body.innerText) || "").slice(0, 1500)).replace(/[-_]/g, " ").toLowerCase();
    var supportedLanguage = /\b(?:malayalam|tamil|hindi|english|telugu|kannada)\b/i.test(context);
    var sourceLinks = Array.from(document.querySelectorAll("a[href]")).filter(function(a) {
        if (!isReleaseLink(a)) return false;
        try { return new URL(a.href).origin === window.location.origin; } catch (_) { return false; }
    });
    var pageMagnets = [];
    Array.from(document.querySelectorAll('a[href], [data-magnet], [data-href], [data-url], [data-clipboard-text], [onclick]')).forEach(function(node) {
        var label = (node.innerText || node.textContent || node.getAttribute("aria-label") || "").replace(/\s+/g, " ").trim();
        [node.getAttribute("href"),node.getAttribute("data-magnet"),node.getAttribute("data-href"),node.getAttribute("data-url"),node.getAttribute("data-clipboard-text"),node.getAttribute("onclick")].forEach(function(value) {
            var item = parseMagnet(value, label);
            if (item && !pageMagnets.some(function(existing) { return existing.href === item.href; })) pageMagnets.push(item);
        });
    });
    (document.documentElement.innerHTML.match(/magnet:\\?[^"'<>\\s]+/ig) || []).forEach(function(value) {
        var item = parseMagnet(value, document.title || "");
        if (item && !pageMagnets.some(function(existing) { return existing.href === item.href; })) pageMagnets.push(item);
    });
    if (!supportedLanguage || sourceLinks.length < 1) return;
    var groups = Object.create(null);
    sourceLinks.forEach(function(a) {
        var raw = (a.innerText || a.textContent || "").replace(/\s+/g, " ").trim();
        var title = movieTitle(raw);
        var key = title.toLowerCase();
        if (!groups[key]) groups[key] = {title:title,poster:(a.querySelector("img") || {}).src || "",releases:[]};
        groups[key].releases.push({url:a.href,label:raw,quality:qualityLabel(raw)});
    });
    var categoryListing = Object.keys(groups).length > 1;
    var listingCards = [];
    var gallery = document.createElement("main");
    gallery.id = "ktele-magnet-gallery";
    gallery.style.cssText = "display:grid;grid-template-columns:repeat(auto-fit,minmax(155px,1fr));gap:14px;padding:14px;background:#090b11;color:#fff;min-height:100vh;box-sizing:border-box";
    document.documentElement.style.cssText = "background:#090b11!important";
    document.body.style.cssText = "margin:0!important;padding:0!important;background:#090b11!important";
    document.body.replaceChildren(gallery);
    Object.keys(groups).forEach(function(key) {
        var group = groups[key];
        var card = document.createElement("section");
        card.style.cssText = "display:flex;flex-direction:column;gap:10px;padding:9px;border:1px solid rgba(118,190,255,.25);border-radius:16px;background:linear-gradient(155deg,#172338,#101725 75%);box-shadow:0 12px 26px rgba(0,0,0,.36)";
        var poster = document.createElement("img");
        poster.alt = group.title + " poster";
        poster.loading = "lazy";
        poster.style.cssText = "width:100%;aspect-ratio:2/3;object-fit:cover;border-radius:11px;background:linear-gradient(145deg,#182947,#281736,#0d1422)";
        if (group.poster) { try { poster.src = new URL(group.poster, window.location.href).href; } catch (_) { poster.src = group.poster; } }
        var title = document.createElement("div");
        title.textContent = group.title;
        title.style.cssText = "color:#fff;font-size:16px;font-weight:800;line-height:1.35";
        var magnetList = document.createElement("div");
        magnetList.style.cssText = "display:flex;flex-direction:column;gap:7px";
        card.appendChild(poster); card.appendChild(title); card.appendChild(magnetList);
        var listingPoster = null;
        if (categoryListing) {
            var listingCard = document.createElement("section");
            listingCard.style.cssText = "display:flex;flex-direction:column;gap:8px;padding:9px;border:1px solid rgba(118,190,255,.25);border-radius:16px;background:#121a28;color:#fff";
            listingPoster = poster.cloneNode(true);
            listingPoster.alt = group.title + " poster";
            var listingTitle = title.cloneNode(true);
            listingCard.appendChild(listingPoster); listingCard.appendChild(listingTitle);
            var openMovie = document.createElement("button");
            openMovie.type = "button"; openMovie.textContent = "VIEW QUALITIES";
            openMovie.style.cssText = "width:100%;padding:11px;border:0;border-radius:10px;background:#13cfe9;color:#001117;font-weight:800";
            openMovie.addEventListener("click", function(event) { event.preventDefault(); event.stopPropagation(); gallery.replaceChildren(card); });
            listingCard.addEventListener("click", function() { gallery.replaceChildren(card); });
            listingCard.appendChild(openMovie); listingCards.push(listingCard); gallery.appendChild(listingCard);
            var backButton = document.createElement("button");
            backButton.type = "button"; backButton.textContent = "‹  ALL MOVIES";
            backButton.style.cssText = "padding:10px;border:0;border-radius:9px;background:#202733;color:#fff;font-weight:700;text-align:left";
            backButton.addEventListener("click", function(event) { event.preventDefault(); event.stopPropagation(); gallery.replaceChildren(); listingCards.forEach(function(item) { gallery.appendChild(item); }); });
            card.insertBefore(backButton, card.firstChild);
        } else { gallery.appendChild(card); }
        Promise.all(group.releases.map(function(release) { return fetchRelease(release.url).then(function(data) { return {release:release,data:data}; }).catch(function() { return null; }); })).then(function(results) {
            var available = results.filter(Boolean).sort(function(a, b) { return qualityRank(b.release.label) - qualityRank(a.release.label); });
            available.forEach(function(result) {
                if (result.data.poster && !poster.src) { try { poster.src = new URL(result.data.poster, result.release.url).href; } catch (_) { poster.src = result.data.poster; } }
                if (listingPoster && poster.src) listingPoster.src = poster.src;
            });
            var qualityLinks = document.createElement("div");
            qualityLinks.style.cssText = "display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:7px";
            var shownQualityUrls = Object.create(null);
            function addQualityOption(release, result) {
                if (!release || qualityRank(release.label) < 2 || shownQualityUrls[release.url]) return;
                shownQualityUrls[release.url] = true;
                var rank = qualityRank(release.label);
                var label = qualityLabel(release.label);
                var magnetsForRelease = result && result.data ? (result.data.magnets || []) : [];
                var matchingMagnet = magnetsForRelease.find(function(magnet) { return magnet.rank === rank; }) || (magnetsForRelease.length === 1 ? magnetsForRelease[0] : null);
                var option = document.createElement("button");
                option.type = "button";
                option.textContent = label + " · OPEN LINK";
                option.style.cssText = "padding:11px 8px;border:0;border-radius:10px;background:#13cfe9;color:#001117;font-weight:800;font-size:14px";
                option.addEventListener("click", function(event) {
                    event.preventDefault(); event.stopPropagation();
                    var bridge = window.KTeleTorrent;
                    if (result && result.data.fastUrl && bridge && bridge.openFastServerLink) bridge.openFastServerLink(result.data.fastUrl);
                    else if (matchingMagnet && bridge && bridge.openTorrent) bridge.openTorrent(matchingMagnet.href);
                    else if (bridge && bridge.openMovieSourceLink) bridge.openMovieSourceLink(release.url);
                });
                qualityLinks.appendChild(option);
            }
            available.forEach(function(result) { addQualityOption(result.release, result); });
            group.releases.forEach(function(release) { addQualityOption(release, null); });
            if (qualityLinks.children.length) {
                var qualityHeading = document.createElement("div");
                qualityHeading.textContent = "QUALITY FILE LINKS";
                qualityHeading.style.cssText = "margin-top:5px;color:#9bb8d8;font-size:11px;font-weight:800;letter-spacing:1.2px";
                magnetList.appendChild(qualityHeading);
                magnetList.appendChild(qualityLinks);
            }
            var magnets = [];
            available.forEach(function(result) {
                (result.data.magnets || []).forEach(function(magnet) {
                    if (!magnets.some(function(item) { return item.href === magnet.href; })) magnets.push(magnet);
                });
            });
            var groupMagnets = pageMagnets.filter(function(magnet) {
                var info = (magnet.label + " " + magnet.href).toLowerCase();
                return Object.keys(groups).length === 1 || info.indexOf(group.title.toLowerCase()) >= 0;
            });
            groupMagnets.forEach(function(magnet) {
                if (!magnets.some(function(item) { return item.href === magnet.href; })) magnets.push(magnet);
            });
            magnets.sort(function(a, b) { return b.rank - a.rank; });
            if (magnets.length) {
                var magnetHeading = document.createElement("div");
                magnetHeading.textContent = "MAGNET LINKS";
                magnetHeading.style.cssText = "margin-top:5px;color:#9bb8d8;font-size:11px;font-weight:800;letter-spacing:1.2px";
                magnetList.appendChild(magnetHeading);
                magnets.forEach(function(magnet, index) {
                    var link = document.createElement("a");
                    link.href = magnet.href;
                    link.textContent = magnet.quality + " · " + (magnet.label || ("Torrent " + (index + 1)));
                    link.style.cssText = "display:block;padding:10px;border-radius:9px;background:#202733;color:#65e1f4;font-size:13px;font-weight:700;word-break:break-word";
                    magnetList.appendChild(link);
                });
            }
        });
    });
})();
"""

private const val PROMOTIONAL_LANDING_BLOCK_HOOK = """
(function() {
    if (window.__ktelePromoLandingInstalled) return;
    window.__ktelePromoLandingInstalled = true;
    var blocked = false;
    var scheduled = false;
    function inspectPage() {
        if (blocked || !document.documentElement) return;
        var heading = document.querySelector("h1");
        var text = ((document.title || "") + " " +
            (heading ? (heading.innerText || heading.textContent || "") : "") + " " +
            ((document.body && document.body.innerText) || "").slice(0, 2500)).toLowerCase();
        var gambling = /\b(casino|casinos|gambling|betting|sportsbook|slot\s?games?|neosurf)\b/i.test(text);
        var promotion = /\b(choose and play|play now|claim (your )?bonus|deposit bonus|best .{0,40} casinos?|sponsored|affiliate)\b/i.test(text) || /100%\s*up to/i.test(text);
        if (!gambling || !promotion) return;
        blocked = true;
        document.documentElement.innerHTML = '<head><meta name="viewport" content="width=device-width, initial-scale=1"><style>body{margin:0;background:#08080b;color:#fff;font:16px sans-serif;display:grid;min-height:100vh;place-items:center;text-align:center}main{padding:24px}button{background:#13cff0;border:0;border-radius:10px;padding:12px 20px;font-size:16px}</style></head><body><main><h2>Promotional page blocked</h2><p>This in-app browser blocked a gambling or affiliate landing page.</p><button onclick="history.back()">Go back</button></main></body>';
    }
    function scheduleInspection() {
        if (scheduled || blocked) return;
        scheduled = true;
        setTimeout(function() { scheduled = false; inspectPage(); }, 250);
    }
    inspectPage();
    new MutationObserver(scheduleInspection).observe(document.documentElement, {childList:true, subtree:true});
})();
"""

private const val MUSIC_BRANDING_HOOK = """
(function() {
    if (window.__kteleMusicBrandingInstalled) return;
    window.__kteleMusicBrandingInstalled = true;
    var brandPattern = /(?:listen\s*free|listenfree(?:\.in)?|free\s*listen)/ig;

    function renameBrand(value) {
        brandPattern.lastIndex = 0;
        return String(value || '').replace(brandPattern, 'K-Universe');
    }

    function enforceHighAudioQuality() {
        try {
            if (localStorage.getItem('audioQuality') !== '320kbps') {
                localStorage.setItem('audioQuality', '320kbps');
                if (sessionStorage.getItem('__kteleHighQualityReloaded') !== '1') {
                    sessionStorage.setItem('__kteleHighQualityReloaded', '1');
                    location.reload();
                    return false;
                }
            }
        } catch (_) {}
        return true;
    }

    document.addEventListener('click', function(event) {
        var target = event.target && event.target.closest && event.target.closest('button,[role="menuitem"],[role="option"]');
        if (!target) return;
        var label = (target.innerText || target.textContent || '').trim();
        if (!/quality|kbps|smart stream|studio max|reference|standard|basic|auto/i.test(label)) return;
        setTimeout(function() {
            try {
                if (localStorage.getItem('audioQuality') !== '320kbps') {
                    localStorage.setItem('audioQuality', '320kbps');
                    location.reload();
                }
            } catch (_) {}
        }, 120);
    }, true);

    function showMalayalamSongs() {
        var existing = document.getElementById('__kteleMalayalamPanel');
        if (existing) {
            existing.style.display = 'block';
            return;
        }
        var panel = document.createElement('section');
        panel.id = '__kteleMalayalamPanel';
        panel.style.cssText = 'position:fixed;inset:0;z-index:2147483000;overflow:auto;background:#080808;color:#fff;padding:22px 16px 80px;box-sizing:border-box;font-family:sans-serif';

        var back = document.createElement('button');
        back.type = 'button';
        back.textContent = '‹  Browse Music';
        back.style.cssText = 'border:0;background:transparent;color:#8cf5a7;font-size:16px;padding:4px 0 18px';
        back.onclick = function() { panel.style.display = 'none'; };
        panel.appendChild(back);

        var heading = document.createElement('h2');
        heading.textContent = 'Malayalam Songs';
        heading.style.cssText = 'font-size:24px;margin:0 0 4px';
        panel.appendChild(heading);

        var subtitle = document.createElement('p');
        subtitle.textContent = 'Malayalam music';
        subtitle.style.cssText = 'color:#b4d6b8;margin:0 0 18px';
        panel.appendChild(subtitle);

        var status = document.createElement('p');
        status.textContent = 'Loading Malayalam songs...';
        status.style.cssText = 'color:#b4d6b8';
        panel.appendChild(status);
        document.body.appendChild(panel);

        fetch('https://music-api.albatross0071.workers.dev/api/search?query=Malayalam')
            .then(function(response) { return response.json(); })
            .then(function(payload) {
                var songs = payload && payload.data && payload.data.songs && payload.data.songs.results || [];
                status.remove();
                if (!songs.length) {
                    var empty = document.createElement('p');
                    empty.textContent = 'No Malayalam songs found right now.';
                    empty.style.color = '#b4d6b8';
                    panel.appendChild(empty);
                    return;
                }
                songs.slice(0, 20).forEach(function(song) {
                    var row = document.createElement('div');
                    row.style.cssText = 'display:flex;align-items:center;gap:12px;padding:10px 0;border-bottom:1px solid #183021';
                    var image = document.createElement('img');
                    var images = song.image || [];
                    image.src = images.length ? images[images.length - 1].url : '';
                    image.alt = song.title || 'Malayalam song';
                    image.style.cssText = 'width:54px;height:54px;object-fit:cover;border-radius:6px;background:#123a23';
                    row.appendChild(image);
                    var details = document.createElement('div');
                    details.style.cssText = 'min-width:0;flex:1';
                    var title = document.createElement('div');
                    title.textContent = song.title || 'Malayalam song';
                    title.style.cssText = 'font-size:15px;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis';
                    var artist = document.createElement('div');
                    var artists = song.artists && song.artists.primary || [];
                    artist.textContent = artists.map(function(item) { return item.name; }).join(', ') || song.artist || 'Malayalam';
                    artist.style.cssText = 'font-size:12px;color:#b4d6b8;margin-top:4px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis';
                    details.appendChild(title);
                    details.appendChild(artist);
                    row.appendChild(details);
                    panel.appendChild(row);
                });
            })
            .catch(function() {
                status.textContent = 'Malayalam songs could not be loaded. Please try again.';
            });
    }

    function configureLanguageSuggestions(root) {
        if (!root || !root.querySelectorAll) return;
        var native = {};
        root.querySelectorAll('button, [role="button"], a').forEach(function(node) {
            if (node.closest('#__kteleLanguageBar')) return;
            var label = (node.innerText || node.textContent || '').trim().replace(/\s+/g, ' ');
            if (/^(English|Telugu|Hindi|Tamil|Malayalam)$/i.test(label)) {
                native[label.toLowerCase()] = node;
            }
        });

        var heading = null;
        root.querySelectorAll('h1,h2,h3,h4,h5,p,span,div').forEach(function(node) {
            if (!heading && (node.innerText || node.textContent || '').trim().toLowerCase() === 'home screen suggestions') {
                heading = node;
            }
        });
        if (!heading) return;
        var host = heading.parentElement || heading;
        var bar = document.getElementById('__kteleLanguageBar');
        if (!bar) {
            bar = document.createElement('div');
            bar.id = '__kteleLanguageBar';
            bar.style.cssText = 'display:flex;flex-wrap:wrap;gap:8px;margin-top:12px;margin-bottom:18px';
            [
                { label: 'Malayalam', key: 'malayalam' },
                { label: 'Tamil', key: 'tamil' },
                { label: 'Hindi', key: 'hindi' },
                { label: 'English', key: 'english' }
            ].forEach(function(language) {
                var button = document.createElement('button');
                button.type = 'button';
                button.textContent = language.label;
                button.style.cssText = 'border:1px solid #475569;border-radius:18px;background:transparent;color:#e5e7eb;padding:9px 16px;font-size:14px';
                button.onclick = function() {
                    if (language.key === 'malayalam') {
                        showMalayalamSongs();
                        return;
                    }
                    var original = native[language.key];
                    if (original) original.click();
                };
                bar.appendChild(button);
            });
            host.appendChild(bar);
        }

        Object.keys(native).forEach(function(key) {
            native[key].style.setProperty('display', 'none', 'important');
        });
    }

    function trimSystemPreferences(root) {
        if (!root || !root.querySelectorAll) return;

        var systemHeading = null;
        root.querySelectorAll('h1,h2,h3,h4,h5,h6,p,span,div').forEach(function(node) {
            if (systemHeading) return;
            var text = (node.innerText || node.textContent || '').trim().replace(/\s+/g, ' ');
            if (/^system\s+preferences$/i.test(text)) systemHeading = node;
        });
        if (!systemHeading) return;

        var marker = null;
        root.querySelectorAll('h1,h2,h3,h4,h5,h6,p,span,div').forEach(function(node) {
            if (marker) return;
            var text = (node.innerText || node.textContent || '').trim().replace(/\s+/g, ' ');
            if (text.length > 120) return;
            if (!/^(installing\s+(?:the\s+)?app|open\s+(?:the\s+)?guide)\b/i.test(text)) return;
            var position = systemHeading.compareDocumentPosition(node);
            if (position & Node.DOCUMENT_POSITION_FOLLOWING) marker = node;
        });
        if (!marker) return;

        var card = marker.closest && marker.closest('section, article, [role="region"], [class*="card"], [class*="Card"]');
        if (!card) {
            card = marker;
            var ancestor = marker.parentElement;
            for (var depth = 0; ancestor && depth < 8; depth++) {
                var ancestorText = (ancestor.innerText || ancestor.textContent || '').trim().replace(/\s+/g, ' ');
                if (ancestorText.length >= 40 && ancestorText.length <= 900) card = ancestor;
                ancestor = ancestor.parentElement;
            }
        }

        var container = card.parentElement;
        if (!container) return;
        var children = Array.prototype.slice.call(container.children);
        var cardIndex = children.indexOf(card);
        if (cardIndex < 0) return;

        for (var index = cardIndex; index < children.length; index++) {
            children[index].style.setProperty('display', 'none', 'important');
        }
    }

    function replaceBranding(root) {
        if (!root) return;
        var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
        var node;
        while ((node = walker.nextNode())) {
            if (node.parentElement && node.parentElement.closest('#__kteleBrandBadge')) continue;
            var renamed = renameBrand(node.nodeValue || '');
            if (renamed !== node.nodeValue) node.nodeValue = renamed;
        }
        root.querySelectorAll('[alt], [title], [aria-label]').forEach(function(element) {
            ['alt', 'title', 'aria-label'].forEach(function(attribute) {
                if (element.hasAttribute(attribute)) {
                    var value = element.getAttribute(attribute);
                    var renamed = renameBrand(value);
                    if (renamed !== value) element.setAttribute(attribute, renamed);
                }
            });
        });
        if (document.title) document.title = renameBrand(document.title);
    }

    var nonMusicPattern = /(?:product\s+updates|new\s+features\s+released|bugs\s+fixed|tune\s*free|beta\s+version\s+right\s+now|give\s+feedback\s+to\s+improve|open\s+tune\s*free|copy\s+link|join\s+our\s+socials|latest\s+updates|ask\s+any\s+questions|^let's\s+go$|^login$|^platform$|company\s*&\s*legal|how\s+it\s+works|^features$|^faq$|^blog$|privacy\s+policy|terms\s+of\s+service|cookie\s+policy|^dmca$|^disclaimer$|^about$|^contact$)/i;

    function hideNonMusicSections(root) {
        if (!root || !root.querySelectorAll) return;
        root.querySelectorAll('footer, [role="contentinfo"]').forEach(function(node) {
            node.style.setProperty('display', 'none', 'important');
        });
        root.querySelectorAll('h1,h2,h3,h4,h5,p,span,a,button,li').forEach(function(node) {
            var text = (node.innerText || node.textContent || '').trim().replace(/\s+/g, ' ');
            if (!text || text.length > 280 || !nonMusicPattern.test(text)) return;
            var target = node.closest('footer, [role="contentinfo"], section, article, li');
            if (!target) {
                target = node;
                var parent = node.parentElement;
                if (parent) {
                    var parentText = (parent.innerText || '').trim();
                    if (parentText.length >= 20 && parentText.length <= 900 && parent.children.length <= 18) target = parent;
                }
            }
            if (target !== document.body && target !== document.documentElement && target !== document.querySelector('main')) {
                target.style.setProperty('display', 'none', 'important');
            }
        });
    }

    function hideMusicChromeTarget(node, maxTextLength) {
        if (!node || node === document.body || node === document.documentElement) return;
        var target = node;
        for (var depth = 0; depth < 5 && target.parentElement; depth++) {
            var parent = target.parentElement;
            if (parent === document.body || parent === document.documentElement) break;
            var parentText = (parent.innerText || parent.textContent || '').trim().replace(/\s+/g, ' ');
            if (parentText.length <= maxTextLength && parent.children.length <= 24) {
                target = parent;
            } else {
                break;
            }
        }
        if (target !== document.body && target !== document.documentElement && target !== document.querySelector('main')) {
            target.style.setProperty('display', 'none', 'important');
        }
    }

    function hideMusicChrome(root) {
        if (!root || !root.querySelectorAll) return;
        root.querySelectorAll('header, nav').forEach(function(node) {
            if (node.closest('#__kteleBrandBadge')) return;
            var text = (node.innerText || node.textContent || '').trim().replace(/\s+/g, ' ');
            if (/login|play music inside k-tele|home.*search.*library.*profile/i.test(text)) {
                hideMusicChromeTarget(node, 900);
            }
        });
        root.querySelectorAll('h1,h2,h3,h4,h5,p,span,a,button,li,div,section,article').forEach(function(node) {
            if (node.closest('#__kteleBrandBadge')) return;
            var text = (node.innerText || node.textContent || '').trim().replace(/\s+/g, ' ');
            if (!text || text.length > 320) return;
            if (/play music inside k-tele|join our socials|latest updates|stay updated|visit social hub|^login$|^platform$|company\s*&\s*legal|privacy policy|terms of service|cookie policy|^dmca$|^disclaimer$|^about$|^contact$/i.test(text)) {
                hideMusicChromeTarget(node, 900);
            }
        });
        root.querySelectorAll('footer, [role="contentinfo"]').forEach(function(node) {
            node.style.setProperty('display', 'none', 'important');
        });
    }

    function hideListenFreeFooter(root) {
        if (!root || !root.querySelectorAll) return;
        root.querySelectorAll('footer, [role="contentinfo"], section, article, div').forEach(function(node) {
            if (node === document.body || node === document.documentElement || node === document.querySelector('main')) return;
            var text = (node.innerText || node.textContent || '').trim().replace(/\s+/g, ' ');
            if (text.length < 120 || text.length > 2400) return;
            var signals = [
                /platform/i, /company\s*&\s*legal/i, /stay updated/i,
                /join our socials/i, /visit social hub/i, /privacy policy/i,
                /terms of service/i, /cookie policy/i, /\bdmca\b/i, /disclaimer/i
            ];
            var matches = signals.filter(function(pattern) { return pattern.test(text); }).length;
            if (matches >= 2) node.style.setProperty('display', 'none', 'important');
        });
    }

    function removeBlockingOverlays(root) {
        if (!root || !root.querySelectorAll) return;
        root.querySelectorAll('div, [class], [id]').forEach(function(node) {
            if (node.id === '__kteleBrandBadge') return;
            var style = window.getComputedStyle(node);
            var position = style.position;
            var zIndex = parseInt(style.zIndex || '0', 10);
            var blur = (style.backdropFilter && style.backdropFilter !== 'none') ||
                (style.webkitBackdropFilter && style.webkitBackdropFilter !== 'none') ||
                (style.filter && style.filter.indexOf('blur') >= 0);
            var hasForm = !!node.querySelector('input, textarea, select, audio, video');
            if ((position === 'fixed' || position === 'absolute') && zIndex >= 20 && blur && !hasForm) {
                // Keep React-managed nodes mounted; hiding the backdrop avoids
                // breaking the site's search modal when it re-renders.
                node.style.setProperty('display', 'none', 'important');
            }
        });

        // Some pages apply blur to the content container itself instead of using
        // a removable modal. Clear those styles as well so music cards stay sharp.
        root.querySelectorAll('*').forEach(function(node) {
            var style = window.getComputedStyle(node);
            var hasBlur = (style.filter && style.filter.indexOf('blur') >= 0) ||
                (style.backdropFilter && style.backdropFilter !== 'none') ||
                (style.webkitBackdropFilter && style.webkitBackdropFilter !== 'none');
            if (hasBlur) {
                node.style.setProperty('filter', 'none', 'important');
                node.style.setProperty('backdrop-filter', 'none', 'important');
                node.style.setProperty('-webkit-backdrop-filter', 'none', 'important');
            }
        });
        if (document.documentElement) document.documentElement.style.removeProperty('filter');
        if (document.body) {
            document.body.style.removeProperty('filter');
            document.body.style.removeProperty('overflow');
            document.body.style.removeProperty('pointer-events');
        }
    }

    function addBrandBadge() {
        if (document.getElementById('__kteleBrandBadge') || !document.body) return;
        var badge = document.createElement('div');
        badge.id = '__kteleBrandBadge';
        badge.innerHTML = '<span style="font-size:18px;line-height:1">✦</span><span>K Universe</span>';
        badge.style.cssText = 'position:fixed;top:8px;left:8px;z-index:2147483647;display:flex;align-items:center;gap:7px;padding:7px 11px;border-radius:18px;background:rgba(5,15,10,.92);color:#8cf5a7;font:700 13px sans-serif;box-shadow:0 2px 12px rgba(0,0,0,.35);pointer-events:none';
        document.body.appendChild(badge);
    }

    var cleanupQueued = false;
    function runMusicCleanup() {
        if (!document.documentElement) return;
        if (!enforceHighAudioQuality()) return;
        replaceBranding(document.documentElement);
        configureLanguageSuggestions(document.documentElement);
        trimSystemPreferences(document.documentElement);
        hideNonMusicSections(document.documentElement);
        hideMusicChrome(document.documentElement);
        removeBlockingOverlays(document.documentElement);
        addBrandBadge();
    }

    function scheduleMusicCleanup() {
        if (cleanupQueued) return;
        cleanupQueued = true;
        setTimeout(function() {
            cleanupQueued = false;
            runMusicCleanup();
        }, 180);
    }

    runMusicCleanup();
    new MutationObserver(function(records) {
        var hasPageChanges = records.some(function(record) {
            return Array.prototype.some.call(record.addedNodes, function(node) {
                return node.nodeType === 1 && node.id !== '__kteleBrandBadge';
            });
        });
        if (hasPageChanges) scheduleMusicCleanup();
    }).observe(document.documentElement, { childList: true, subtree: true });

})();
"""

    private const val K_UNIVERSE_BRANDING_HOOK = """
    (function() {
      if (window.__kteleKUniverseBrandingInstalled) return;
      window.__kteleKUniverseBrandingInstalled = true;

      var logoUrl = 'file:///android_res/drawable/k_universe_emblem.png';
      var brandPattern = /k[-\s]?universe|mallumv[.]study|movie[\s._-]*rulz/i;

      function addEmblem(element) {
          if (!element || element.nodeType !== 1) return;
          if (/^(SCRIPT|STYLE|NOSCRIPT|SVG)$/.test(element.tagName)) return;
          if (element.querySelector && element.querySelector('img[data-k-universe-emblem="true"]')) return;
          var image = document.createElement('img');
          image.src = logoUrl;
          image.alt = '';
          image.setAttribute('aria-hidden', 'true');
          image.setAttribute('data-k-universe-emblem', 'true');
          image.style.cssText = 'width:30px;height:30px;object-fit:contain;display:inline-block;vertical-align:middle;flex:none;margin-right:7px;border-radius:5px;';
          element.insertBefore(image, element.firstChild);
      }

      function applyBranding(root) {
          if (!root || !root.ownerDocument) return;
          var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
          var node;
          var parents = [];
          while ((node = walker.nextNode())) {
              if (!node.nodeValue) continue;
              if (/mallumv[.]study|movie[\s._-]*rulz/i.test(node.nodeValue)) {
                  node.nodeValue = node.nodeValue.replace(/(?:www[.]?)?mallumv[.]study/ig, "K Universe").replace(/movie[\s._-]*rulz/ig, "K Universe");
                  if (node.parentElement) parents.push(node.parentElement);
              } else if (brandPattern.test(node.nodeValue) && node.parentElement) {
                  parents.push(node.parentElement);
              }
          }
          parents.forEach(addEmblem);
          document.querySelectorAll('[alt], [title], [aria-label]').forEach(function(element) {
              ['alt', 'title', 'aria-label'].forEach(function(name) {
                  var value = element.getAttribute(name);
                  if (value && /mallumv[.]study|movie[\s._-]*rulz/i.test(value)) element.setAttribute(name, value.replace(/(?:www[.]?)?mallumv[.]study/ig, "K Universe").replace(/movie[\s._-]*rulz/ig, "K Universe"));
              });
              var value = [element.getAttribute('alt'), element.getAttribute('title'), element.getAttribute('aria-label')].join(' ');
              if (brandPattern.test(value) && element.parentElement) addEmblem(element.parentElement);
          });
      }

      function install() {
          document.title = (document.title || "").replace(/(?:www[.]?)?mallumv[.]study/ig, "K Universe").replace(/movie[\s._-]*rulz/ig, "K Universe");
          applyBranding(document.documentElement);
          if (!document.head || document.getElementById('__kteleKUniverseBrandStyle')) return;
          var style = document.createElement('style');
          style.id = '__kteleKUniverseBrandStyle';
          style.textContent = '[data-k-universe-emblem="true"]{object-fit:contain!important;}';
          document.head.appendChild(style);
      }

      install();
      new MutationObserver(function(records) {
          records.forEach(function(record) {
              record.addedNodes.forEach(function(node) {
                  if (node.nodeType === 1) applyBranding(node);
              });
          });
      }).observe(document.documentElement, { childList: true, subtree: true });
    })();
    """
    
@Composable
private fun KUniverseLogo(modifier: Modifier = Modifier.size(48.dp)) {
    Image(
        painter = painterResource(id = R.drawable.k_universe_emblem),
        contentDescription = "K Universe logo",
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
private fun AppLogo(
    modifier: Modifier = Modifier.size(96.dp)
) {
    Image(
        painter = painterResource(id = R.drawable.ktele_player_logo),
        contentDescription = "K- Univese logo",
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
private fun MediaPlayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = rememberUiMetrics()

    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(ui.mediaButtonHeight),
        shape = RoundedCornerShape(ui.mediaButtonHeight / 2f),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF13CFF0),
            contentColor = Color(0xFF001117)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 10.dp,
            pressedElevation = 3.dp
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "▶",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = "Media",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}


private fun isTelevisionDevice(context: Context): Boolean {
    val uiModeType = context.resources.configuration.uiMode and
        Configuration.UI_MODE_TYPE_MASK
    return uiModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
}

class MainActivity : ComponentActivity() {

    private var client: Client? = null

    private val mediaNotificationController by lazy {
        MediaPlaybackNotificationController(this)
    }

    private var stage by mutableStateOf("starting")
    private var authInput by mutableStateOf("")
    private var message by mutableStateOf("")
    private var authRequestInFlight by mutableStateOf(false)
    private var authRequestStage: String? = null
    private var myUserId by mutableStateOf<Long?>(null)
    private var savedMessagesChatId by mutableStateOf<Long?>(null)

    private var chatIds by mutableStateOf(
        listOf<Long>()
    )

    private val chatTitles =
        mutableStateMapOf<Long, String>()

    private val chatPinnedInMainList =
        mutableStateMapOf<Long, Boolean>()

    private var openChatId by mutableStateOf<Long?>(null)

    private var videos by mutableStateOf(
        listOf<VideoItem>()
    )

    private var playing by mutableStateOf<VideoItem?>(null)

    private var browserOpen by mutableStateOf(false)
    private var musicBrowserOpen by mutableStateOf(false)
    private var selectedBrowserUrl by mutableStateOf<String?>(null)
    private var radioOnlyMode by mutableStateOf(false)
    private var radioCategory by mutableStateOf("Malayalam")
    private var malayalamRadioOpen by mutableStateOf(false)
    private var iptvOpen by mutableStateOf(false)
    private var settingsOpen by mutableStateOf(false)
    private var homeOpen by mutableStateOf(false)
    private var menuOpen by mutableStateOf(true)
    private var mediaHubOpen by mutableStateOf(false)
    private var stremioCatalogOpen by mutableStateOf(false)
    private var stremioInitialCatalogId by mutableStateOf<String?>(null)
    private var stremioReturnToBrowserHome by mutableStateOf(false)
    private var torrentHubOpen by mutableStateOf(false)
    private var telegramLoginOpen by mutableStateOf(false)
    private var telegramBotSearchOpen by mutableStateOf(false)
    private var starmaxBotChatId by mutableStateOf<Long?>(null)
    private var starmaxBotTitle by mutableStateOf("StarMax Bot")
    private var starmaxBotStarted by mutableStateOf(false)
    private var starmaxBotSearchQuery by mutableStateOf("")
    private var starmaxBotMessages by mutableStateOf(listOf<String>())
    private var starmaxBotVideos by mutableStateOf(listOf<VideoItem>())
    private var starmaxBotBusy by mutableStateOf(false)
    private var starmaxBotError by mutableStateOf("")
    private var starmaxBotActions by mutableStateOf(listOf<TelegramBotAction>())
    private var magicMoviesBotSearchOpen by mutableStateOf(false)
    private var magicMoviesBotChatId by mutableStateOf<Long?>(null)
    private var magicMoviesBotTitle by mutableStateOf("Magic Movies Bot")
    private var magicMoviesBotStarted by mutableStateOf(false)
    private var magicMoviesBotSearchQuery by mutableStateOf("")
    private var magicMoviesBotMessages by mutableStateOf(listOf<String>())
    private var magicMoviesBotVideos by mutableStateOf(listOf<VideoItem>())
    private var magicMoviesBotBusy by mutableStateOf(false)
    private var magicMoviesBotError by mutableStateOf("")
    private var magicMoviesBotActions by mutableStateOf(listOf<TelegramBotAction>())
    private val starmaxBotMessageLabels = linkedMapOf<Long, String>()
    private val magicMoviesBotMessageLabels = linkedMapOf<Long, String>()
    private var temporaryChannelStatus by mutableStateOf("")
    private val pendingTemporaryChannelIds = mutableSetOf<Long>()
    private val temporaryLeaveTasks = mutableMapOf<Long, Runnable>()
    private data class TelegramBotAction(
        val title: String,
        val chatId: Long,
        val messageId: Long,
        val callbackData: ByteArray? = null,
        val url: String? = null,
        val sendAsText: Boolean = false
    )

    private var iptvPlaylistUrl by mutableStateOf(DEFAULT_IPTV_PLAYLIST_URL)
    private var iptvChannels by mutableStateOf<List<IptvChannel>>(emptyList())
    private var iptvLoading by mutableStateOf(false)
    private var iptvError by mutableStateOf("")
    private var torrentStream: TorrentStream? = null
    private var torrentSourceUrl by mutableStateOf<String?>(null)
    private var torrentSourceTitle by mutableStateOf("")
    private var torrentSourceSize by mutableStateOf("Torrent source")
    private var torrentSourceVideoQuality by mutableStateOf("")
    private var torrentSourceAudioQualities by mutableStateOf<List<String>>(emptyList())
    private var torrentPreparing by mutableStateOf(false)
    private var torrentDownloadMode by mutableStateOf(false)
    private var torrentProgress by mutableStateOf(0)
    private var torrentSeeds by mutableStateOf(0)
    private var torrentDownloadSpeed by mutableStateOf(0)
    private var torrentError by mutableStateOf("")


    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)

        resetSavedBrowserBookmarksOnce()
        installCrashReporter()
        lastCrashReport = readAndClearCrashReport()

        startTelegram()
        initTorrentStream()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                7002
            )
        }

        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.rgb(5, 6, 11)
        window.navigationBarColor = android.graphics.Color.rgb(5, 6, 11)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            MaterialTheme(colorScheme = kTeleColorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Screen()
                    lastCrashReport?.let { report -> CrashReportDialog(report) }
                }
            }
        }
    }

    private var lastCrashReport by mutableStateOf<String?>(null)

    private fun resetSavedBrowserBookmarksOnce() {
        val preferences = getSharedPreferences("browser_bookmarks", Context.MODE_PRIVATE)
        val resetKey = "saved_bookmarks_cleared_v1_0_9"
        if (!preferences.getBoolean(resetKey, false)) {
            preferences.edit().remove("urls").putBoolean(resetKey, true).apply()
        }
    }

    private fun crashReportFile() = java.io.File(filesDir, "last_crash.txt")

    private fun installCrashReporter() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val writer = java.io.StringWriter()
                error.printStackTrace(java.io.PrintWriter(writer))
                val header = "K Universe " + BuildConfig.VERSION_NAME +
                    " (" + BuildConfig.VERSION_CODE + ")\n" +
                    "Android " + Build.VERSION.RELEASE + " / SDK " + Build.VERSION.SDK_INT +
                    " / " + Build.MANUFACTURER + " " + Build.MODEL + "\n" +
                    "Thread: " + thread.name + "\n\n"
                crashReportFile().writeText((header + writer.toString()).take(20_000))
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun readAndClearCrashReport(): String? = try {
        val file = crashReportFile()
        if (file.exists()) file.readText().also { file.delete() }.ifBlank { null } else null
    } catch (_: Throwable) {
        null
    }

    private fun recordWebViewRendererGone(screen: String, url: String?, detail: RenderProcessGoneDetail) {
        val host = runCatching { Uri.parse(url.orEmpty()).host }.getOrNull().orEmpty()
        val report = "K Universe " + BuildConfig.VERSION_NAME + "\n" +
            "Android " + Build.VERSION.RELEASE + " / " + Build.MANUFACTURER + " " + Build.MODEL + "\n" +
            screen + " web page renderer stopped (crashed=" + detail.didCrash() +
            ", priority=" + detail.rendererPriorityAtExit() + ", site=" + host + ")"
        android.util.Log.e("KTelePlayer", report)
        lastCrashReport = report
    }

    @Composable
    private fun CrashReportDialog(report: String) {
        val context = LocalContext.current
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { lastCrashReport = null },
            title = { Text("App closed unexpectedly last time") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Copy this report and send it so the problem can be fixed.")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(report, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("K Universe crash report", report))
                    Toast.makeText(context, "Crash report copied", Toast.LENGTH_SHORT).show()
                }) { Text("Copy report") }
            },
            dismissButton = {
                TextButton(onClick = { lastCrashReport = null }) { Text("Close") }
            }
        )
    }


    override fun onDestroy() {
        mediaNotificationController.release()
        super.onDestroy()
    }

    private fun initTorrentStream() {
        if (torrentStream != null) return

        val saveDirectory = File(filesDir, "torrents")
        try {
            if (!saveDirectory.exists() && !saveDirectory.mkdirs()) {
                throw IOException("Could not create torrent storage directory")
            }

            val options = TorrentOptions.Builder()
                .saveLocation(saveDirectory)
                .removeFilesAfterStop(false)
                .maxConnections(150)
                .maxActiveDHT(100)
                // Wait for a steadier initial torrent buffer. TorrentDataSource
                // will request the following pieces as ExoPlayer advances.
                .prepareSize(TORRENT_PREPARE_BYTES)
                .build()

            torrentStream = TorrentStream.init(options).also { stream ->
                stream.addListener(object : TorrentListener {
                    override fun onStreamPrepared(torrent: Torrent?) {
                        torrent?.setInterestedBytes(0L)
                    }

                    override fun onStreamStarted(torrent: Torrent?) {
                        torrentPreparing = true
                        torrentError = ""
                        torrent?.setInterestedBytes(0L)
                    }

                    override fun onStreamError(torrent: Torrent?, e: Exception?) {
                        torrentPreparing = false
                        torrentError = e?.let { error ->
                            "Torrent error: ${error.message ?: error.javaClass.simpleName}"
                        } ?: "Could not start torrent"
                    }

                    override fun onStreamReady(torrent: Torrent?) {
                        try {
                            torrentPreparing = false

                            val readyTorrent = torrent
                            if (readyTorrent == null) {
                                torrentError = "Torrent finished without a playable file"
                                return
                            }

                            val videoFile = readyTorrent.videoFile
                            if (!videoFile.exists() || !videoFile.isFile) {
                                torrentError = "Torrent video file is not available"
                                return
                            }

                            if (!torrentDownloadMode) {
                                val bytes = videoFile.length()
                                playing = VideoItem(
                                    messageId = 0L,
                                    title = torrentSourceTitle.ifBlank { videoFile.name },
                                    info = "Torrent  |  ${bytes / 1048576} MB",
                                    fileId = -1,
                                    size = bytes,
                                    localPath = videoFile.absolutePath,
                                    torrent = readyTorrent,
                                    videoQuality = torrentSourceVideoQuality,
                                    audioQualities = torrentSourceAudioQualities
                                )
                                torrentSourceUrl = null
                            } else {
                                torrentError = "Download started: ${videoFile.name}"
                            }
                        } catch (e: Throwable) {
                            torrentPreparing = false
                            torrentError = "Could not prepare torrent video: ${e.message ?: e.javaClass.simpleName}"
                        }
                    }

                    override fun onStreamProgress(
                        torrent: Torrent?,
                        status: StreamStatus?
                    ) {
                        torrentProgress = status?.bufferProgress ?: 0
                        torrentSeeds = status?.seeds ?: 0
                        torrentDownloadSpeed = status?.downloadSpeed ?: 0
                    }

                    override fun onStreamStopped() {
                        torrentPreparing = false
                    }
                })
            }
        } catch (e: Throwable) {
            torrentStream = null
            torrentPreparing = false
            torrentError = "Could not initialize torrent player: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun openStarmaxBotSearch() {
        if (stage != "ready") {
            openMediaDestination("telegram")
            return
        }
        telegramBotSearchOpen = true
        starmaxBotError = ""
        resolveStarmaxBot()
    }

    private fun resolveStarmaxBot(onReady: ((Long) -> Unit)? = null) {
        val existing = starmaxBotChatId
        if (existing != null) {
            onReady?.invoke(existing)
            return
        }
        val activeClient = client
        if (activeClient == null) {
            starmaxBotError = "Telegram is not ready. Please sign in first."
            return
        }
        starmaxBotBusy = true
        starmaxBotError = ""
        activeClient.send(TdApi.SearchPublicChat("starmax2bot"), Client.ResultHandler { result ->
            runOnUiThread {
                starmaxBotBusy = false
                if (result is TdApi.Chat) {
                    starmaxBotChatId = result.id
                    starmaxBotTitle = result.title.ifBlank { "StarMax Bot" }
                    starmaxBotError = ""
                    onReady?.invoke(result.id)
                } else if (result is TdApi.Error) {
                    starmaxBotError = "Could not find @starmax2bot: " + result.message
                } else {
                    starmaxBotError = "Could not open @starmax2bot. Try again."
                }
            }
        })
    }

    private fun sendStarmaxBotMessage(text: String) {
        val value = text.trim()
        if (value.isEmpty()) return
        resolveStarmaxBot { chatId ->
            val content = TdApi.InputMessageText()
            content.text = TdApi.FormattedText(value, emptyArray<TdApi.TextEntity>())
            val request = TdApi.SendMessage()
            request.chatId = chatId
            request.inputMessageContent = content
            starmaxBotBusy = true
            starmaxBotError = ""
            starmaxBotMessages = (starmaxBotMessages + "You: " + value).takeLast(40)
            client?.send(request, Client.ResultHandler { result ->
                runOnUiThread {
                    if (result is TdApi.Error) {
                        starmaxBotBusy = false
                        starmaxBotError = result.message.ifBlank { "Could not send the search to the bot." }
                    } else if (value == "/start" && result is TdApi.Message) {
                        starmaxBotStarted = true
                        starmaxBotBusy = false
                        starmaxBotError = ""
                    }
                }
            }) ?: runOnUiThread {
                starmaxBotBusy = false
                starmaxBotError = "Telegram is not ready. Sign in again and retry."
            }
            if (value != "/start") {
                android.os.Handler(mainLooper).postDelayed({ starmaxBotBusy = false }, 20_000L)
            }
        }
    }

    private fun openMagicMoviesBotSearch() {
        if (stage != "ready") {
            openMediaDestination("telegram")
            return
        }
        magicMoviesBotSearchOpen = true
        magicMoviesBotError = ""
        resolveMagicMoviesBot()
    }

    private fun resolveMagicMoviesBot(onReady: ((Long) -> Unit)? = null) {
        val existing = magicMoviesBotChatId
        if (existing != null) {
            onReady?.invoke(existing)
            return
        }
        val activeClient = client
        if (activeClient == null) {
            magicMoviesBotError = "Telegram is not ready. Please sign in first."
            return
        }
        magicMoviesBotBusy = true
        magicMoviesBotError = ""
        activeClient.send(TdApi.SearchPublicChat("MagicMovies1Bot"), Client.ResultHandler { result ->
            runOnUiThread {
                magicMoviesBotBusy = false
                if (result is TdApi.Chat) {
                    magicMoviesBotChatId = result.id
                    magicMoviesBotTitle = result.title.ifBlank { "Magic Movies Bot" }
                    magicMoviesBotError = ""
                    onReady?.invoke(result.id)
                } else if (result is TdApi.Error) {
                    magicMoviesBotError = "Could not find @MagicMovies1Bot: " + result.message
                } else {
                    magicMoviesBotError = "Could not open @MagicMovies1Bot. Try again."
                }
            }
        })
    }

    private fun sendMagicMoviesBotMessage(text: String) {
        val value = text.trim()
        if (value.isEmpty()) return
        resolveMagicMoviesBot { chatId ->
            val content = TdApi.InputMessageText()
            content.text = TdApi.FormattedText(value, emptyArray<TdApi.TextEntity>())
            val request = TdApi.SendMessage()
            request.chatId = chatId
            request.inputMessageContent = content
            magicMoviesBotBusy = true
            magicMoviesBotError = ""
            magicMoviesBotMessages = (magicMoviesBotMessages + "You: " + value).takeLast(40)
            client?.send(request, Client.ResultHandler { result ->
                runOnUiThread {
                    if (result is TdApi.Error) {
                        magicMoviesBotBusy = false
                        magicMoviesBotError = result.message.ifBlank { "Could not send the search to the bot." }
                    } else if (value == "/start" && result is TdApi.Message) {
                        magicMoviesBotStarted = true
                        magicMoviesBotBusy = false
                        magicMoviesBotError = ""
                    }
                }
            }) ?: runOnUiThread {
                magicMoviesBotBusy = false
                magicMoviesBotError = "Telegram is not ready. Sign in again and retry."
            }
            if (value != "/start") {
                android.os.Handler(mainLooper).postDelayed({ magicMoviesBotBusy = false }, 20_000L)
            }
        }
    }
    private fun forwardBotVideoToSavedMessages(sourceChatId: Long?, video: VideoItem) {
        val selfId = myUserId
        val activeClient = client
        if (sourceChatId == null || selfId == null || activeClient == null) {
            Toast.makeText(this, "Sign in to Telegram before forwarding.", Toast.LENGTH_LONG).show()
            return
        }
        fun forwardTo(targetChatId: Long) {
            val request = TdApi.ForwardMessages()
            request.chatId = targetChatId
            request.fromChatId = sourceChatId
            request.messageIds = longArrayOf(video.messageId)
            request.sendCopy = false
            request.removeCaption = false
            activeClient.send(request, Client.ResultHandler { result ->
                runOnUiThread {
                    if (result is TdApi.Error) {
                        Toast.makeText(this, "Could not forward: " + result.message, Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Forwarded to Saved Messages", Toast.LENGTH_SHORT).show()
                    }
                }
            })
        }
        val savedId = savedMessagesChatId
        if (savedId != null) {
            forwardTo(savedId)
        } else {
            activeClient.send(TdApi.CreatePrivateChat(selfId, true), Client.ResultHandler { result ->
                runOnUiThread {
                    if (result is TdApi.Chat) {
                        savedMessagesChatId = result.id
                        forwardTo(result.id)
                    } else if (result is TdApi.Error) {
                        Toast.makeText(this, "Could not open Saved Messages: " + result.message, Toast.LENGTH_LONG).show()
                    }
                }
            })
        }
    }

    private fun startTelegram() {
        if (BuildConfig.TG_API_ID <= 0 || BuildConfig.TG_API_HASH.isBlank()) {
            stage = "error"
            message = "API keys missing in this build"
            return
        }

        try {
            System.loadLibrary("tdjni")

            client = Client.create(
                Client.ResultHandler { obj ->
                    handleUpdate(obj)
                },
                null,
                null
            )
        } catch (e: Throwable) {
            stage = "error"
            message = "Telegram start error: ${e.message}"
        }
    }


    private fun handleUpdate(obj: TdApi.Object) {
        if (obj is TdApi.UpdateAuthorizationState) {
            onAuthState(obj.authorizationState)
        } else if (obj is TdApi.UpdateChatMember) {
            val membership = obj
            runOnUiThread {
                if (membership.chatId in pendingTemporaryChannelIds) {
                    val sender = membership.newChatMember.memberId as? TdApi.MessageSenderUser
                    val status = membership.newChatMember.status
                    val isMember = status is TdApi.ChatMemberStatusMember ||
                        status is TdApi.ChatMemberStatusAdministrator ||
                        status is TdApi.ChatMemberStatusCreator ||
                        (status is TdApi.ChatMemberStatusRestricted && status.isMember)
                    if (sender?.userId == myUserId && isMember) {
                        val title = "updates channel"
                        scheduleTemporaryChannelLeave(membership.chatId, title)
                    }
                }
            }
        } else if (obj is TdApi.UpdateMessageContent) {
            if (obj.chatId == starmaxBotChatId || obj.chatId == magicMoviesBotChatId) refreshTelegramBotMessage(obj.chatId, obj.messageId)
        } else if (obj is TdApi.UpdateMessageEdited) {
            if (obj.chatId == starmaxBotChatId || obj.chatId == magicMoviesBotChatId) refreshTelegramBotMessage(obj.chatId, obj.messageId)
        } else if (obj is TdApi.UpdateNewMessage) {
            val incoming = obj.message
            val sender = incoming.senderId
            val fromSelf = sender is TdApi.MessageSenderUser && sender.userId == myUserId
            if (!fromSelf && (incoming.chatId == starmaxBotChatId || incoming.chatId == magicMoviesBotChatId)) {
                val replyText = when (val content = incoming.content) {
                    is TdApi.MessageText -> content.text.text
                    is TdApi.MessageVideo -> content.caption.text.ifBlank { content.video.fileName.orEmpty() }
                    is TdApi.MessageDocument -> content.caption.text.ifBlank { content.document.fileName.orEmpty() }
                    else -> ""
                }
                val video = toItem(incoming)
                val actions = extractTelegramBotActions(incoming)
                if (incoming.chatId == starmaxBotChatId) {
                    runOnUiThread {
                        if (replyText.isNotBlank()) upsertBotMessageText(incoming.id, replyText, false)
                        if (video != null) starmaxBotVideos = (starmaxBotVideos + video).distinctBy { it.messageId }.takeLast(60)
                        if (actions.isNotEmpty()) starmaxBotActions = mergeBotActions(starmaxBotActions, actions, isMagicMovies = false)
                        starmaxBotBusy = false
                    }
                } else {
                    runOnUiThread {
                        if (replyText.isNotBlank()) upsertBotMessageText(incoming.id, replyText, true)
                        if (video != null) magicMoviesBotVideos = (magicMoviesBotVideos + video).distinctBy { it.messageId }.takeLast(60)
                        if (actions.isNotEmpty()) magicMoviesBotActions = mergeBotActions(magicMoviesBotActions, actions, isMagicMovies = true)
                        magicMoviesBotBusy = false
                    }
                }
            }
        }
    }

    private fun upsertBotMessageText(messageId: Long, text: String, isMagicMovies: Boolean) {
        if (text.isBlank()) return
        val labels = if (isMagicMovies) magicMoviesBotMessageLabels else starmaxBotMessageLabels
        val messages = if (isMagicMovies) magicMoviesBotMessages else starmaxBotMessages
        val previous = labels[messageId]
        val replacement = "Bot: " + text
        val updated = messages.toMutableList()
        if (previous != null) {
            val index = updated.indexOfLast { it == previous }
            if (index >= 0) updated[index] = replacement else updated.add(replacement)
        } else {
            updated.add(replacement)
        }
        labels[messageId] = replacement
        if (isMagicMovies) magicMoviesBotMessages = updated.takeLast(80) else starmaxBotMessages = updated.takeLast(80)
    }

    private fun refreshTelegramBotMessage(chatId: Long, messageId: Long) {
        if (chatId != starmaxBotChatId && chatId != magicMoviesBotChatId) return
        val activeClient = client ?: return
        activeClient.send(TdApi.GetMessage(chatId, messageId), Client.ResultHandler { result ->
            val message = result as? TdApi.Message ?: return@ResultHandler
            val isMagicMovies = chatId == magicMoviesBotChatId
            val replyText = when (val content = message.content) {
                is TdApi.MessageText -> content.text.text
                is TdApi.MessageVideo -> content.caption.text.ifBlank { content.video.fileName.orEmpty() }
                is TdApi.MessageDocument -> content.caption.text.ifBlank { content.document.fileName.orEmpty() }
                else -> ""
            }
            val video = toItem(message)
            val actions = extractTelegramBotActions(message)
            runOnUiThread {
                if (replyText.isNotBlank()) upsertBotMessageText(message.id, replyText, isMagicMovies)
                if (isMagicMovies) {
                    if (video != null) magicMoviesBotVideos = (magicMoviesBotVideos + video).distinctBy { it.messageId }.takeLast(60)
                    magicMoviesBotActions = mergeBotActions(magicMoviesBotActions, actions, true, chatId to messageId)
                    magicMoviesBotBusy = false
                } else {
                    if (video != null) starmaxBotVideos = (starmaxBotVideos + video).distinctBy { it.messageId }.takeLast(60)
                    starmaxBotActions = mergeBotActions(starmaxBotActions, actions, false, chatId to messageId)
                    starmaxBotBusy = false
                }
            }
        })
    }

    private fun isUpdatesChannelRequestAction(action: TelegramBotAction): Boolean =
        action.title.contains("request to my updates channel", ignoreCase = true)

    private fun mergeBotActions(
        current: List<TelegramBotAction>,
        incoming: List<TelegramBotAction>,
        isMagicMovies: Boolean,
        replaceMessageKey: Pair<Long, Long>? = null
    ): List<TelegramBotAction> {
        val latestRequest = incoming.lastOrNull { isUpdatesChannelRequestAction(it) }
        val regularActions = incoming.filterNot { isUpdatesChannelRequestAction(it) }
        val replacedKeys = incoming.map { it.chatId to it.messageId }.toSet() + listOfNotNull(replaceMessageKey)
        var merged = (current.filterNot { (it.chatId to it.messageId) in replacedKeys } + regularActions)
            .distinctBy { "${it.chatId}:${it.messageId}:${it.title}" }
            .takeLast(120)
        if (latestRequest != null) {
            merged = (merged.filterNot { isUpdatesChannelRequestAction(it) } + latestRequest).takeLast(120)
            android.os.Handler(mainLooper).postDelayed({
                if (isMagicMovies) {
                    magicMoviesBotActions = magicMoviesBotActions.filterNot {
                        isUpdatesChannelRequestAction(it) && it.chatId == latestRequest.chatId && it.messageId == latestRequest.messageId
                    }
                } else {
                    starmaxBotActions = starmaxBotActions.filterNot {
                        isUpdatesChannelRequestAction(it) && it.chatId == latestRequest.chatId && it.messageId == latestRequest.messageId
                    }
                }
            }, 60_000L)
        }
        return merged
    }

    private fun extractTelegramBotActions(message: TdApi.Message): List<TelegramBotAction> {
        val markup = message.replyMarkup ?: return emptyList()
        val rows = markup.javaClass.fields.firstOrNull { it.name == "rows" }?.get(markup) as? Array<*> ?: return emptyList()
        val isTextKeyboard = markup.javaClass.simpleName.contains("ShowKeyboard")
        return rows.flatMap { row ->
            (row as? Array<*>)?.mapNotNull { button ->
                if (button == null) return@mapNotNull null
                val title = button.javaClass.fields.firstOrNull { it.name == "text" }?.get(button) as? String ?: return@mapNotNull null
                val type = button.javaClass.fields.firstOrNull { it.name == "type" }?.get(button)
                val fields = type?.javaClass?.fields.orEmpty()
                val data = fields.firstOrNull { it.name == "data" }?.get(type) as? ByteArray
                val url = fields.firstOrNull { it.name == "url" }?.get(type) as? String
                TelegramBotAction(title, message.chatId, message.id, data, url, isTextKeyboard)
            } ?: emptyList()
        }
    }

    private fun openOfficialTelegramLink(rawUrl: String, autoLeaveAfterJoin: Boolean = false): Boolean {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        val officialLink =
            (scheme == "https" && host in setOf("t.me", "telegram.me")) ||
                (scheme == "tg" && host in setOf("join", "resolve"))
        if (!officialLink) return false
        val activeClient = client
        if (activeClient == null) {
            Toast.makeText(this, "Sign in to Telegram first.", Toast.LENGTH_LONG).show()
            return true
        }
        val invite = if (scheme == "tg") {
            uri.getQueryParameter("invite")?.takeIf { it.isNotBlank() }?.let { "https://t.me/+" + it }
        } else rawUrl
        val path = uri.path.orEmpty().trim('/')
        val invitePath = scheme == "tg" || path.startsWith("+") || path.startsWith("joinchat/", true)
        if (invitePath && invite != null) {
            activeClient.send(TdApi.CheckChatInviteLink(invite), Client.ResultHandler { checked ->
                if (checked is TdApi.ChatInviteLinkInfo) {
                    activeClient.send(TdApi.JoinChatByInviteLink(invite), Client.ResultHandler { joined ->
                        when (joined) {
                            is TdApi.ChatJoinResultSuccess -> runOnUiThread {
                                if (autoLeaveAfterJoin) scheduleTemporaryChannelLeave(joined.chatId, checked.title)
                                else Toast.makeText(this, "Joined " + checked.title + " inside the app.", Toast.LENGTH_LONG).show()
                            }
                            is TdApi.ChatJoinResultRequestSent -> runOnUiThread {
                                if (autoLeaveAfterJoin && checked.chatId != 0L) {
                                    pendingTemporaryChannelIds.add(checked.chatId)
                                    temporaryChannelStatus = "Join request sent; the 60-second leave timer starts after approval."
                                } else {
                                    Toast.makeText(this, "Join request sent for approval.", Toast.LENGTH_LONG).show()
                                }
                            }
                            is TdApi.Error -> runOnUiThread {
                                Toast.makeText(this, "Telegram join failed: " + joined.message, Toast.LENGTH_LONG).show()
                            }
                            else -> runOnUiThread {
                                Toast.makeText(this, "Telegram could not join this invite. Check its approval status.", Toast.LENGTH_LONG).show()
                            }
                        }
                    })
                } else if (checked is TdApi.Error) {
                    runOnUiThread { Toast.makeText(this, "Invite check failed: " + checked.message, Toast.LENGTH_LONG).show() }
                } else {
                    runOnUiThread { Toast.makeText(this, "Telegram returned an invalid invite.", Toast.LENGTH_LONG).show() }
                }
            })
            return true
        }
        val username = uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() }
        if (username == null) {
            Toast.makeText(this, "This Telegram link cannot be opened inside the app.", Toast.LENGTH_LONG).show()
            return true
        }
        activeClient.send(TdApi.SearchPublicChat(username), Client.ResultHandler { found ->
            if (found is TdApi.Chat) {
                activeClient.send(TdApi.JoinChat(found.id), Client.ResultHandler { joined ->
                    when (joined) {
                        is TdApi.ChatJoinResultSuccess -> runOnUiThread {
                            if (autoLeaveAfterJoin) scheduleTemporaryChannelLeave(joined.chatId, found.title)
                            else Toast.makeText(this, "Joined " + found.title + " inside the app.", Toast.LENGTH_LONG).show()
                        }
                        is TdApi.ChatJoinResultRequestSent -> runOnUiThread {
                            if (autoLeaveAfterJoin) {
                                pendingTemporaryChannelIds.add(found.id)
                                temporaryChannelStatus = "Join request sent; the 60-second leave timer starts after approval."
                            } else Toast.makeText(this, "Join request sent for approval.", Toast.LENGTH_LONG).show()
                        }
                        is TdApi.Error -> runOnUiThread { Toast.makeText(this, "Telegram join failed: " + joined.message, Toast.LENGTH_LONG).show() }
                    }
                })
            } else if (found is TdApi.Error) {
                runOnUiThread { Toast.makeText(this, "Could not find Telegram channel: " + found.message, Toast.LENGTH_LONG).show() }
            }
        })
        return true
    }

    private fun scheduleTemporaryChannelLeave(chatId: Long, title: String) {
        if (temporaryLeaveTasks.containsKey(chatId)) return
        pendingTemporaryChannelIds.remove(chatId)
        val handler = android.os.Handler(mainLooper)
        var seconds = 60
        lateinit var task: Runnable
        task = Runnable {
            if (seconds <= 0) {
                temporaryChannelStatus = "Leaving " + title + "…"
                val activeClient = client
                if (activeClient == null) {
                    temporaryChannelStatus = "Could not leave " + title + "; sign in to Telegram again."
                    temporaryLeaveTasks.remove(chatId)
                } else {
                    activeClient.send(TdApi.LeaveChat(chatId), Client.ResultHandler { result ->
                        runOnUiThread {
                            temporaryLeaveTasks.remove(chatId)
                            temporaryChannelStatus = if (result is TdApi.Ok) "Left " + title + "." else "Could not leave " + title + ": " + ((result as? TdApi.Error)?.message ?: "unknown error")
                        }
                    })
                }
            } else {
                temporaryChannelStatus = "Joined " + title + "; leaving in " + seconds + " seconds."
                seconds -= 1
                handler.postDelayed(task, 1_000L)
            }
        }
        temporaryLeaveTasks[chatId] = task
        handler.post(task)
    }

    private fun clickTelegramBotAction(action: TelegramBotAction, botChatId: Long?, isMagicMovies: Boolean) {
        val autoLeaveAfterJoin = isUpdatesChannelRequestAction(action) &&
            botChatId != null &&
            action.chatId == botChatId &&
            (botChatId == starmaxBotChatId || botChatId == magicMoviesBotChatId)
        if (action.url != null) {
            if (openOfficialTelegramLink(action.url, autoLeaveAfterJoin = autoLeaveAfterJoin)) return
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Bot link", action.url))
            Toast.makeText(this, "This bot link is not an official Telegram invite; copied instead.", Toast.LENGTH_LONG).show()
            return
        }
        val data = action.callbackData
        if (data != null) {
            val request = TdApi.GetCallbackQueryAnswer(action.chatId, action.messageId, TdApi.CallbackQueryPayloadData(data))
            client?.send(request, Client.ResultHandler { result ->
                runOnUiThread {
                    if (result is TdApi.Error) {
                        Toast.makeText(this, "Could not open Telegram join request: " + result.message, Toast.LENGTH_LONG).show()
                    } else if (result is TdApi.CallbackQueryAnswer) {
                        refreshTelegramBotMessage(action.chatId, action.messageId)
                        android.os.Handler(mainLooper).postDelayed({ refreshTelegramBotMessage(action.chatId, action.messageId) }, 500L)
                        val joinUrl = result.url.orEmpty()
                        if (joinUrl.isNotBlank() && !openOfficialTelegramLink(joinUrl, autoLeaveAfterJoin = autoLeaveAfterJoin)) {
                            Toast.makeText(this, "Telegram returned a link that cannot be opened as an official invite.", Toast.LENGTH_LONG).show()
                        } else if (joinUrl.isBlank() && result.text.isNotBlank()) {
                            Toast.makeText(this, result.text, if (result.showAlert) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }) ?: Toast.makeText(this, "Sign in to Telegram first.", Toast.LENGTH_LONG).show()
            return
        }
        if (action.sendAsText) {
            if (isMagicMovies) sendMagicMoviesBotMessage(action.title) else sendStarmaxBotMessage(action.title)
        } else {
            Toast.makeText(this, "This bot button does not expose a direct link.", Toast.LENGTH_LONG).show()
        }
    }
    private fun onAuthState(
        state: TdApi.AuthorizationState
    ) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                sendParameters()
            }

            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                setAuthenticationStage("phone")
            }

            is TdApi.AuthorizationStateWaitCode -> {
                setAuthenticationStage("code")
            }

            is TdApi.AuthorizationStateWaitPassword -> {
                setAuthenticationStage("password")
            }

            is TdApi.AuthorizationStateReady -> {
                setAuthenticationStage("ready")
                client?.send(
                    TdApi.GetMe(),
                    Client.ResultHandler { result ->
                        if (result is TdApi.User) {
                            myUserId = result.id
                        }
                        loadChats()
                    }
                )
            }

            else -> {
            }
        }
    }


    private fun setAuthenticationStage(nextStage: String) {
        if (stage == nextStage) return
        stage = nextStage
        authInput = ""
        authRequestInFlight = false
        authRequestStage = null
        message = ""
    }


    private fun sendParameters() {
        val parameters = TdApi.SetTdlibParameters()

        parameters.databaseDirectory =
            filesDir.absolutePath + "/tdlib"

        parameters.useFileDatabase = true
        parameters.useChatInfoDatabase = true
        parameters.useMessageDatabase = true
        parameters.useSecretChats = false

        parameters.apiId = BuildConfig.TG_API_ID
        parameters.apiHash = BuildConfig.TG_API_HASH

        parameters.systemLanguageCode = "en"
        parameters.deviceModel = "Android"
        parameters.applicationVersion = "1.0"

        send(parameters)
    }


    private fun send(
        function: TdApi.Function<*>
    ) {
        client?.send(
            function,
            Client.ResultHandler { result ->
                if (result is TdApi.Error) {
                    message = result.message
                } else {
                    message = ""
                }
            }
        )
    }


    private fun sendBlocking(
        function: TdApi.Function<*>
    ): TdApi.Object? {
        val latch = CountDownLatch(1)
        val holder = arrayOfNulls<TdApi.Object>(1)

        client?.send(
            function,
            Client.ResultHandler { result ->
                holder[0] = result
                latch.countDown()
            }
        )

        latch.await(120, TimeUnit.SECONDS)

        return holder[0]
    }


    private fun loadChats() {
        val load = TdApi.LoadChats()

        load.chatList = TdApi.ChatListMain()
        load.limit = 100

        client?.send(
            load,
            Client.ResultHandler {
                fetchChats()
            }
        )
    }


    private fun fetchChats() {
        val get = TdApi.GetChats()

        get.chatList = TdApi.ChatListMain()
        get.limit = 100

        client?.send(
            get,
            Client.ResultHandler { result ->
                if (result is TdApi.Chats) {
                    chatIds = result.chatIds.toList()

                    for (id in result.chatIds) {
                        val getChat = TdApi.GetChat()
                        getChat.chatId = id

                        client?.send(
                            getChat,
                            Client.ResultHandler { chatResult ->
                                if (chatResult is TdApi.Chat) {
                                    chatTitles[chatResult.id] =
                                        chatResult.title
                                    val selfUserId = myUserId
                                    val privateChatType =
                                        chatResult.type as? TdApi.ChatTypePrivate
                                    if (selfUserId != null &&
                                        privateChatType?.userId == selfUserId
                                    ) {
                                        savedMessagesChatId = chatResult.id
                                    }
                                    chatPinnedInMainList[chatResult.id] =
                                        chatResult.positions.any { position ->
                                            position.list is TdApi.ChatListMain &&
                                                position.isPinned
                                        }
                                }
                            }
                        )
                    }
                } else if (result is TdApi.Error) {
                    message = result.message
                }
            }
        )
    }


    private fun openChat(
        chatId: Long
    ) {
        openChatId = chatId
        videos = listOf()
        message = ""

        searchInto(
            chatId,
            TdApi.SearchMessagesFilterVideo()
        )

        searchInto(
            chatId,
            TdApi.SearchMessagesFilterDocument()
        )
    }


    private fun searchInto(
        chatId: Long,
        filter: TdApi.SearchMessagesFilter
    ) {
        val search = TdApi.SearchChatMessages()

        search.chatId = chatId
        search.query = ""
        search.fromMessageId = 0
        search.offset = 0
        search.limit = 50
        search.filter = filter

        client?.send(
            search,
            Client.ResultHandler { result ->
                if (result is TdApi.FoundChatMessages) {
                    val found = result.messages.mapNotNull {
                        toItem(it)
                    }

                    videos = (
                        videos + found
                    ).sortedByDescending {
                        it.messageId
                    }
                } else if (result is TdApi.Error) {
                    message = result.message
                }
            }
        )
    }


    private fun toItem(
        message: TdApi.Message
    ): VideoItem? {
        val content = message.content

        if (content is TdApi.MessageVideo) {
            val file = content.video.video

            var title = content.video.fileName ?: ""

            if (title.isBlank()) {
                title = content.caption.text.take(60)
            }

            if (title.isBlank()) {
                title = "Video"
            }

            val bytes = maxOf(
                file.size,
                file.expectedSize
            ).toLong()

            val mb = bytes / 1048576
            val minutes = content.video.duration / 60

            return VideoItem(
                message.id,
                title,
                "$minutes min  |  $mb MB",
                file.id,
                bytes,
                localPath = file.local.path.takeIf {
                    file.local.isDownloadingCompleted && it.isNotBlank() && File(it).isFile
                }
            )
        }

        if (content is TdApi.MessageDocument) {
            val document = content.document

            val name = document.fileName ?: ""
            val mime = document.mimeType ?: ""
            val lower = name.lowercase()

            val isVideo =
                mime.startsWith("video/") ||
                lower.endsWith(".mkv") ||
                lower.endsWith(".mp4") ||
                lower.endsWith(".avi") ||
                lower.endsWith(".webm")

            if (!isVideo) {
                return null
            }

            val file = document.document

            var title = name

            if (title.isBlank()) {
                title = content.caption.text.take(60)
            }

            if (title.isBlank()) {
                title = "Video file"
            }

            val bytes = maxOf(
                file.size,
                file.expectedSize
            ).toLong()

            val mb = bytes / 1048576

            return VideoItem(
                message.id,
                title,
                "file  |  $mb MB",
                file.id,
                bytes,
                localPath = file.local.path.takeIf {
                    file.local.isDownloadingCompleted && it.isNotBlank() && File(it).isFile
                }
            )
        }

        return null
    }


    private fun normalizeTorrentSource(rawUrl: String): String? {
        var decoded = rawUrl.trim()
        repeat(3) {
            val next = Uri.decode(decoded).replace("&amp;", "&")
            if (next == decoded) return@repeat
            decoded = next
        }

        if (isTorrentSource(decoded)) {
            return decoded
        }

        if (decoded.startsWith("intent://", ignoreCase = true)) {
            val marker = "s.browser_fallback_url="
            val start = decoded.lowercase().indexOf(marker)
            if (start >= 0) {
                val fallback = decoded.substring(start + marker.length).substringBefore(";")
                val candidate = Uri.decode(fallback).replace("&amp;", "&")
                if (isTorrentSource(candidate)) {
                    return candidate
                }
            }
        }

        return null
    }


    private fun isTorrentSource(rawUrl: String): Boolean {
        val value = rawUrl.trim().replace("&amp;", "&")
        return value.startsWith("magnet:", ignoreCase = true) ||
            value.substringBefore("?").substringBefore("#")
                .endsWith(".torrent", ignoreCase = true) ||
            value.contains(".torrent?", ignoreCase = true)
    }


    private fun magnetQueryParameter(rawUrl: String, name: String): String? {
        val query = rawUrl.substringAfter("?", "").substringBefore("#")
        return query.split("&").asSequence()
            .mapNotNull { part ->
                val separator = part.indexOf('=')
                if (separator <= 0) return@mapNotNull null
                val key = try {
                    URLDecoder.decode(part.substring(0, separator), "UTF-8")
                } catch (_: Exception) {
                    part.substring(0, separator)
                }
                if (key != name) return@mapNotNull null
                try {
                    URLDecoder.decode(part.substring(separator + 1), "UTF-8")
                } catch (_: Exception) {
                    part.substring(separator + 1)
                }
            }
            .firstOrNull()
    }


    private fun torrentTitle(rawUrl: String): String {
        val value = Uri.decode(rawUrl.trim())
        if (value.startsWith("magnet:", ignoreCase = true)) {
            val displayName = magnetQueryParameter(value, "dn")
            if (!displayName.isNullOrBlank()) return displayName
            return "Magnet torrent"
        }

        return value.substringAfterLast("/")
            .substringBefore("?")
            .substringBefore("#")
            .ifBlank { "Torrent file" }
    }


    private fun showTorrentSource(
        rawUrl: String,
        assumeTorrent: Boolean = false,
        titleOverride: String? = null,
        videoQuality: String = "",
        audioQualities: List<String> = emptyList()
    ) {
        val value = if (assumeTorrent) rawUrl.trim() else normalizeTorrentSource(rawUrl) ?: return
        torrentSourceUrl = value
        torrentSourceTitle = titleOverride?.takeIf { it.isNotBlank() } ?: torrentTitle(value)
        torrentSourceVideoQuality = videoQuality
        torrentSourceAudioQualities = audioQualities
        torrentSourceSize = if (value.startsWith("magnet:", ignoreCase = true)) {
            val bytes = magnetQueryParameter(value, "xl")?.toLongOrNull()
            if (bytes != null) {
                String.format(java.util.Locale.US, "%.2f GB", bytes / 1073741824.0)
            } else {
                "Magnet torrent"
            }
        } else {
            "Torrent file"
        }
        torrentError = ""
        torrentProgress = 0
        torrentSeeds = 0
        torrentDownloadSpeed = 0
    }


    private fun playTorrentSource(rawUrl: String, assumeTorrent: Boolean = false) {
        val source = if (assumeTorrent) rawUrl.trim() else normalizeTorrentSource(rawUrl) ?: return
        if (source.isBlank()) return
        showTorrentSource(source, assumeTorrent = true)
        startTorrent(download = false)
    }


    private fun startTorrent(download: Boolean) {
        val source = torrentSourceUrl ?: return
        torrentDownloadMode = download
        torrentPreparing = true
        torrentError = ""
        torrentProgress = 0
        torrentSeeds = 0
        torrentDownloadSpeed = 0
        try {
            if (torrentStream == null) initTorrentStream()
            val stream = torrentStream ?: throw IllegalStateException("Torrent engine is not initialized")
            stream.startStream(source)
        } catch (e: Throwable) {
            torrentPreparing = false
            torrentError = "Could not start torrent: ${e.message ?: e.javaClass.simpleName}"
        }
    }


    private fun stopTorrent() {
        try {
            torrentStream?.stopStream()
        } catch (e: Throwable) {
            torrentError = "Could not stop torrent: ${e.message ?: e.javaClass.simpleName}"
        } finally {
            torrentPreparing = false
        }
    }


    private fun submit(
        text: String
    ) {
        if (authRequestInFlight) return
        val requestStage = stage
        val value = if (requestStage == "password") text else text.trim()
        if (value.isBlank()) {
            message = when (requestStage) {
                "phone" -> "Enter your phone number with country code."
                "code" -> "Enter the login code from Telegram."
                else -> "Enter your two-step verification password."
            }
            return
        }

        val request: TdApi.Function<*> = when (requestStage) {
            "phone" -> TdApi.SetAuthenticationPhoneNumber(value, null)
            "code" -> TdApi.CheckAuthenticationCode(value)
            "password" -> TdApi.CheckAuthenticationPassword(value)
            else -> return
        }
        val activeClient = client
        if (activeClient == null) {
            message = "Telegram is still starting. Please try again."
            return
        }

        authRequestInFlight = true
        authRequestStage = requestStage
        message = ""
        try {
            activeClient.send(request, Client.ResultHandler { result ->
                if (result is TdApi.Error) {
                    runOnUiThread {
                        if (authRequestStage == requestStage) {
                            authRequestInFlight = false
                            authRequestStage = null
                            message = when {
                                result.message.contains("another authorization query", true) ->
                                    "A Telegram login request is already running. Wait a moment, then try again."
                                result.message.contains("PHONE_CODE_INVALID", true) || result.message.contains("PHONE_CODE_EXPIRED", true) -> {
                                    authInput = ""
                                    "The Telegram login code is incorrect or expired. Enter the latest code sent by Telegram."
                                }
                                else -> result.message.ifBlank { "Telegram login failed. Please try again." }
                            }
                        }
                    }
                } else if (result !is TdApi.Ok) {
                    runOnUiThread {
                        if (authRequestStage == requestStage) {
                            authRequestInFlight = false
                            authRequestStage = null
                            message = "Telegram login did not complete. Please try again."
                        }
                    }
                }
            })
        } catch (error: Throwable) {
            authRequestInFlight = false
            authRequestStage = null
            message = error.message ?: "Could not send Telegram login request."
        }
    }


    @Composable
    private fun Screen() {
        val currentVideo = playing

        when {
            currentVideo != null -> PlayerScreen(currentVideo)
            musicBrowserOpen -> MusicBrowserScreen()
            homeOpen -> HomeScreen()
            menuOpen -> MainMenuScreen()
            mediaHubOpen -> MediaHubScreen()
            stremioCatalogOpen -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    StremioCatalogScreen(
                        initialCatalogId = stremioInitialCatalogId,
                        onBack = {
                            val returnToBrowser = stremioReturnToBrowserHome
                            stremioInitialCatalogId = null
                            stremioReturnToBrowserHome = false
                            if (returnToBrowser) openBrowserHome() else openMediaHub()
                        },
                        onPlay = { source ->
                            showTorrentSource(
                                rawUrl = source.magnet,
                                assumeTorrent = true,
                                titleOverride = source.title,
                                videoQuality = source.videoQuality,
                                audioQualities = source.audioQualities
                            )
                            startTorrent(download = false)
                        }
                    )
                    if (torrentSourceUrl != null) TorrentSourceDialog()
                }
            }
            torrentHubOpen -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    KtorrScreen()
                    if (torrentSourceUrl != null) {
                        TorrentSourceDialog()
                    }
                }
            }
            malayalamRadioOpen -> MalayalamRadioScreen()
            telegramBotSearchOpen -> StarmaxBotSearchScreen()
            magicMoviesBotSearchOpen -> MagicMoviesBotSearchScreen()
            telegramLoginOpen -> TelegramLoginScreen()
            browserOpen -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    BrowserScreen()
                    if (torrentSourceUrl != null) {
                        TorrentSourceDialog()
                    }
                }
            }
            settingsOpen -> SettingsScreen()
            iptvOpen -> IptvScreen()
            torrentSourceUrl != null -> TorrentSourceDialog()
            else -> ListScreen()
        }
    }


    private fun playbackQualityInfo(item: VideoItem): String {
        val title = item.title
        val parsedVideo = Regex("(?i)(2160p|4k|uhd|1440p|1080p|720p|480p|360p)").find(title)?.value
        val video = item.videoQuality.ifBlank { parsedVideo?.let { if (it.equals("uhd", true)) "UHD/2160p" else it.lowercase() } ?: "Not listed" }
        val parsedAudio = Regex("""(?i)(Dolby\s*Atmos|DDP\s*5\.1|DD\+\s*5\.1|E-?AC-?3|DTS[- ]?HD(?:\s?MA)?|DTS|DD\s?5\.1|AC-?3|AAC(?:\s?2\.0)?|FLAC|7\.1|5\.1|2\.0)""")
            .findAll(title).map { it.value.trim() }.distinct().toList()
        val audio = item.audioQualities.filter { it.isNotBlank() }.distinct().joinToString(" / ").ifBlank { parsedAudio.joinToString(" / ").ifBlank { "Not listed" } }
        return "Video: $video   ·   Audio: $audio"
    }

    @Composable    private fun PlayerScreen(item: VideoItem) {
        val context = LocalContext.current
        LaunchedEffect(item.localPath, item.torrent, item.fileId) {
            val host = context as? Activity
            if (host == null) {
                torrentError = "Could not open the LibVLC player."
                return@LaunchedEffect
            }
            torrentError = ""
            try {
                val torrent = item.torrent
                if (torrent != null) {
                    val file = File(item.localPath ?: torrent.videoFile.absolutePath)
                    TorrentVlcSession.open(torrent, file, item.size, item.title, qualityInfo = playbackQualityInfo(item)) { stopTorrent() }
                } else {
                    TorrentVlcSession.openTelegram(item.fileId, item.size, item.title, item.localPath?.let { File(it) }, qualityInfo = playbackQualityInfo(item)) { request -> sendBlocking(request) }
                }
                host.startActivity(Intent(host, TorrentVlcPlayerActivity::class.java))
                playing = null
            } catch (e: Throwable) {
                TorrentVlcSession.stopAndClear()
                torrentError = "Could not launch LibVLC: " + (e.message ?: e.javaClass.simpleName)
            }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (torrentError.isNotBlank()) {
                Text(torrentError, color = Color.White)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Opening LibVLC player…", color = Color.White)
                }
            }
        }
    }

    @Composable
    private fun ExoPlayerScreen(
        item: VideoItem
    ) {
        val context = LocalContext.current
        val preferences = remember(context) {
            context.getSharedPreferences(
                SUBTITLE_PREFERENCES,
                Context.MODE_PRIVATE
            )
        }
        var subtitleColorId by remember(preferences) {
            mutableStateOf(
                preferences.getString(
                    SUBTITLE_COLOR_KEY,
                    DEFAULT_SUBTITLE_COLOR_ID
                ) ?: DEFAULT_SUBTITLE_COLOR_ID
            )
        }
        var showSubtitleColorOptions by remember {
            mutableStateOf(false)
        }
        val selectedSubtitlePreset = subtitleColorPresets.firstOrNull {
            it.id == subtitleColorId
        } ?: subtitleColorPresets.first()
        val activity = context as? Activity
        val isTv = isTelevisionDevice(context)
        var error by remember {
            mutableStateOf("")
        }
        var qualityOverlayVisible by remember(item.fileId) { mutableStateOf(false) }
        var controlsLocked by remember(item.fileId) { mutableStateOf(false) }
        var fillScreen by remember(item.fileId) { mutableStateOf(false) }
        var trackDialogType by remember(item.fileId) { mutableStateOf<Int?>(null) }
        var gestureHint by remember(item.fileId) { mutableStateOf<String?>(null) }
        val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
        val maxMusicVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
        var playbackHasStarted by remember(item.fileId, item.localPath, item.torrent) { mutableStateOf(false) }
        var playerView by remember(item.fileId, item.localPath, item.torrent) { mutableStateOf<PlayerView?>(null) }
        var activeVideoQuality by remember(item.fileId) { mutableStateOf(item.videoQuality) }
        var activeAudioQuality by remember(item.fileId) { mutableStateOf(item.audioQualities.joinToString(" · ")) }

        var playbackState by remember(item.fileId) {
            mutableStateOf(Player.STATE_BUFFERING)
        }

        var isVideoPlaying by remember(item.fileId) {
            mutableStateOf(false)
        }

        var estimatedStartSeconds by remember(item.fileId) {
            mutableStateOf<Long?>(null)
        }
        var torrentBufferingDurationMs by remember(item.fileId) { mutableStateOf(0L) }

        DisposableEffect(Unit) {
            val actionBar = activity?.actionBar
            val restoreActionBar = actionBar?.isShowing == true
            actionBar?.hide()

            activity?.requestedOrientation =
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

            val controller = activity?.window?.let { window ->
                WindowCompat.getInsetsController(
                    window,
                    window.decorView
                )
            }

            controller?.hide(
                WindowInsetsCompat.Type.systemBars()
            )

            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat
                    .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            onDispose {
                controller?.show(
                    WindowInsetsCompat.Type.systemBars()
                )

                if (restoreActionBar) {
                    actionBar?.show()
                }

                activity?.requestedOrientation = if (isTv) {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
        }

        val player = remember(item.fileId, item.localPath, item.torrent) {

        val videoMetadata = MediaMetadata.Builder()
            .setTitle(item.title)
            .setArtist(item.info)
            .build()
        fun videoMediaItem(uri: Uri): MediaItem = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(videoMetadata)
            .build()

           val torrent = item.torrent
            val source = if (torrent != null) {
                val factory = DataSource.Factory {
                    TorrentDataSource(torrent, item.size)
                }
                val uri = Uri.fromFile(File(item.localPath ?: torrent.videoFile.absolutePath))
                ProgressiveMediaSource.Factory(factory)
                    .createMediaSource(videoMediaItem(uri))
            } else if (item.localPath != null) {
                ProgressiveMediaSource.Factory(
                    DefaultDataSource.Factory(context)
                ).createMediaSource(
                    videoMediaItem(Uri.fromFile(File(item.localPath)))
                )
            } else {
                val factory = DataSource.Factory {
                    TdFileDataSource(
                        { function ->
                            sendBlocking(function)
                        },
                        item.fileId,
                        item.size
                    )
                }

                val uri = Uri.Builder()
                    .scheme("td")
                    .authority("file")
                    .appendPath(item.fileId.toString())
                    .appendPath(item.title)
                    .build()

                ProgressiveMediaSource.Factory(factory)
                    .createMediaSource(
                        videoMediaItem(uri)
                    )
            }

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    if (torrent != null) TORRENT_MIN_BUFFER_MS else VIDEO_MIN_BUFFER_MS,
                    if (torrent != null) TORRENT_MAX_BUFFER_MS else VIDEO_MAX_BUFFER_MS,
                    if (torrent != null) TORRENT_START_BUFFER_MS else VIDEO_START_BUFFER_MS,
                    if (torrent != null) TORRENT_REBUFFER_BUFFER_MS else VIDEO_REBUFFER_BUFFER_MS
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            val renderersFactory = DefaultRenderersFactory(context)
                .setExtensionRendererMode(
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                )
                .setEnableDecoderFallback(true)

            val exo = ExoPlayer.Builder(context, renderersFactory)
                .setLoadControl(loadControl)
                .build()

            exo.setSeekParameters(SeekParameters.CLOSEST_SYNC)

            exo.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )

            exo.addListener(
                object : Player.Listener {
                    override fun onPlayerError(
                        exception: PlaybackException
                    ) {
                        val decoderFailed = exception.errorCodeName == "ERROR_CODE_DECODING_FAILED"
                        error = if (decoderFailed) {
                            "This release's codec could not be decoded in-app. Choose a 1080p/720p source or try another release."
                        } else {
                            "Playback error: " +
                                exception.errorCodeName +
                                " - " +
                                (exception.cause?.message ?: exception.message ?: "")
                        }
                    }

                    override fun onPositionDiscontinuity(
                        oldPosition: Player.PositionInfo,
                        newPosition: Player.PositionInfo,
                        reason: Int
                    ) {
                        if (reason != Player.DISCONTINUITY_REASON_SEEK) return
                        val torrent = item.torrent ?: return
                        val durationMs = exo.duration
                        if (durationMs <= 0L || item.size <= 0L) return

                        val targetByte = (
                            newPosition.positionMs.toDouble() / durationMs.toDouble() *
                                item.size.toDouble()
                            ).toLong().coerceIn(0L, item.size - 1L)
                        torrent.setInterestedBytes(targetByte)
                    }
                }
            )

            exo.setMediaSource(source)
            exo.prepare()
            exo.playWhenReady = true

            exo
        }

        LaunchedEffect(player) {
            var previousSampleTimeMs = SystemClock.elapsedRealtime()
            var previousBufferedDurationMs =
                player.totalBufferedDuration.coerceAtLeast(0L)
            var bufferedMsPerWallMs = 0.0
            var hasBufferRate = false
            var lastBufferProgressTimeMs = previousSampleTimeMs
            var bufferingStartedAtMs = previousSampleTimeMs
            var wasBuffering = false

            while (true) {
                val nowMs = SystemClock.elapsedRealtime()
                val currentState = player.playbackState
                val currentBufferedDurationMs =
                    player.totalBufferedDuration.coerceAtLeast(0L)
                val elapsedMs = nowMs - previousSampleTimeMs
                val bufferedDeltaMs =
                    currentBufferedDurationMs - previousBufferedDurationMs

                if (currentState == Player.STATE_BUFFERING) {
                    if (!wasBuffering) {
                        bufferingStartedAtMs = nowMs
                        wasBuffering = true
                    }
                    torrentBufferingDurationMs = if (item.torrent != null && playbackHasStarted) {
                        (nowMs - bufferingStartedAtMs).coerceAtLeast(0L)
                    } else {
                        0L
                    }
                    if (bufferedDeltaMs < 0L) {
                        bufferedMsPerWallMs = 0.0
                        hasBufferRate = false
                        lastBufferProgressTimeMs = nowMs
                    } else if (elapsedMs > 0L && bufferedDeltaMs > 0L) {
                        val sampleRate =
                            bufferedDeltaMs.toDouble() / elapsedMs.toDouble()
                        bufferedMsPerWallMs = if (hasBufferRate) {
                            bufferedMsPerWallMs * 0.7 + sampleRate * 0.3
                        } else {
                            sampleRate
                        }
                        hasBufferRate = true
                        lastBufferProgressTimeMs = nowMs
                    }

                    if (nowMs - lastBufferProgressTimeMs > 3_000L) {
                        hasBufferRate = false
                    }
                } else {
                    hasBufferRate = false
                    lastBufferProgressTimeMs = nowMs
                    wasBuffering = false
                    torrentBufferingDurationMs = 0L
                }

                if (currentState == Player.STATE_READY && player.playWhenReady) {
                    playbackHasStarted = true
                }

                playbackState = currentState
                isVideoPlaying = player.isPlaying
                player.videoFormat?.height?.takeIf { it > 0 }?.let { height ->
                    activeVideoQuality = when {
                        height >= 2160 -> "4K"
                        height >= 1080 -> "1080p"
                        height >= 720 -> "720p"
                        else -> height.toString() + "p"
                    }
                }
                player.audioFormat?.let { format ->
                    val codecText = ((format.sampleMimeType ?: "") + " " + (format.codecs ?: "")).lowercase()
                    val codec = when {
                        codecText.contains("eac3-joc") || codecText.contains("atmos") -> "Dolby Atmos"
                        codecText.contains("dts") -> "DTS"
                        codecText.contains("ac-3") || codecText.contains("eac3") || codecText.contains("dolby") -> "Dolby"
                        codecText.contains("mp4a") || codecText.contains("aac") -> "AAC"
                        else -> ""
                    }
                    val channels = when {
                        format.channelCount >= 8 -> "7.1"
                        format.channelCount >= 6 -> "5.1"
                        format.channelCount == 2 -> "2.0"
                        else -> ""
                    }
                    val detected = listOf(codec, channels).filter { it.isNotBlank() }.distinct().joinToString(" · ")
                    if (detected.isNotBlank()) activeAudioQuality = detected
                }
                estimatedStartSeconds =
                    if (currentState != Player.STATE_BUFFERING) {
                        null
                    } else {
                        val targetBufferedMs = if (item.torrent != null) {
                            if (playbackHasStarted) TORRENT_REBUFFER_BUFFER_MS.toLong()
                            else TORRENT_START_BUFFER_MS.toLong()
                        } else {
                            if (playbackHasStarted) VIDEO_REBUFFER_BUFFER_MS.toLong()
                            else VIDEO_START_BUFFER_MS.toLong()
                        }
                        val remainingBufferMs =
                            (targetBufferedMs - currentBufferedDurationMs)
                                .coerceAtLeast(0L)

                        when {
                            remainingBufferMs == 0L -> 1L
                            hasBufferRate && bufferedMsPerWallMs > 0.0 -> {
                                ceil(
                                    remainingBufferMs.toDouble() /
                                        bufferedMsPerWallMs /
                                        1_000.0
                                ).toLong().coerceAtLeast(1L)
                            }
                            else -> {
                                val elapsedSeconds = (nowMs - bufferingStartedAtMs) / 1_000L
                                if (elapsedSeconds < FALLBACK_START_COUNTDOWN_SECONDS) {
                                    FALLBACK_START_COUNTDOWN_SECONDS - elapsedSeconds
                                } else {
                                    null
                                }
                            }
                        }
                    }

                previousSampleTimeMs = nowMs
                previousBufferedDurationMs = currentBufferedDurationMs
                delay(250)
            }
        }

        DisposableEffect(player) {
            runCatching { mediaNotificationController.attach(player) }.onFailure { android.util.Log.e("KTelePlayer", "Media controls unavailable", it) }
            onDispose {
                runCatching { mediaNotificationController.detach(player) }
                player.release()
                if (item.torrent != null && !torrentDownloadMode) {
                    stopTorrent()
                }
            }
        }

        LaunchedEffect(player, playerView, playbackHasStarted) {
            if (playbackHasStarted) {
                playerView?.hideController()
                qualityOverlayVisible = false
            }
        }

        LaunchedEffect(gestureHint) {
            if (gestureHint != null) {
                delay(1_000L)
                gestureHint = null
            }
        }

        BackHandler {
            playing = null
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(item.fileId, controlsLocked) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (controlsLocked || down.position.y > size.height * 0.82f) return@awaitEachGesture
                        val startX = down.position.x
                        val startY = down.position.y
                        val startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        val initialBrightness = activity?.window?.attributes?.screenBrightness
                            ?.takeIf { it >= 0f } ?: 0.5f
                        var adjusting = false
                        var pressed = true
                        while (pressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            val dx = change.position.x - startX
                            val dy = change.position.y - startY
                            if (!adjusting && kotlin.math.abs(dy) > 24f && kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.2f) adjusting = true
                            if (adjusting) {
                                change.consume()
                                val fraction = (-dy / size.height.coerceAtLeast(1).toFloat()).coerceIn(-1f, 1f)
                                if (startX < size.width / 2f) {
                                    val brightness = (initialBrightness + fraction).coerceIn(0.05f, 1f)
                                    activity?.window?.let { window ->
                                        val attributes = window.attributes
                                        attributes.screenBrightness = brightness
                                        window.attributes = attributes
                                    }
                                    gestureHint = "Brightness " + (brightness * 100f).toInt() + "%"
                                } else {
                                    val volume = (startVolume + fraction * maxMusicVolume).toInt().coerceIn(0, maxMusicVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                                    gestureHint = "Volume " + (volume * 100 / maxMusicVolume) + "%"
                                }
                            }
                            pressed = event.changes.any { it.pressed }
                        }
                    }
                }
        ) {
            if (!playbackHasStarted) {
                AppLogo(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .size(72.dp)
                )
            }

            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        playerView = this
                        this.player = player
                        subtitleView?.setStyle(
                            subtitleCaptionStyle(selectedSubtitlePreset.color.toInt())
                        )
                        keepScreenOn = true
                        useController = !controlsLocked
                        controllerShowTimeoutMs = 2_500
                        controllerAutoShow = false
                        setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { visibility ->
                            qualityOverlayVisible = playbackHasStarted && visibility == View.VISIBLE
                        })
                        resizeMode = if (fillScreen) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    }
                },
                update = { playerView ->
                    playerView.useController = !controlsLocked
                    playerView.resizeMode = if (fillScreen) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    playerView.subtitleView?.setStyle(
                        subtitleCaptionStyle(selectedSubtitlePreset.color.toInt())
                    )
                },
                modifier = Modifier.fillMaxSize()
            )

            if (qualityOverlayVisible && (activeVideoQuality.isNotBlank() || activeAudioQuality.isNotBlank())) {
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp, start = 16.dp, end = 16.dp),
                    color = Color(0xD9090D15),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column {
                            Text("VIDEO", color = Color(0xFF75B7FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(activeVideoQuality.ifBlank { "Detecting" }, color = Color.White, fontSize = 13.sp)
                        }
                        Column {
                            Text("AUDIO", color = Color(0xFFFFB86B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(activeAudioQuality.ifBlank { "Detecting" }, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }

            if (qualityOverlayVisible && !controlsLocked) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, bottom = 82.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(color = Color(0xCC101319), shape = RoundedCornerShape(16.dp)) {
                        Row(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }) { Text("↶ 10") }
                            TextButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) { Text(if (isVideoPlaying) "Ⅱ" else "▶") }
                            TextButton(onClick = { val end = player.duration; val target = player.currentPosition + 10_000L; player.seekTo(if (end > 0L) target.coerceAtMost(end) else target) }) { Text("10 ↷") }
                        }
                    }
                    Surface(color = Color(0xCC101319), shape = RoundedCornerShape(16.dp)) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { trackDialogType = C.TRACK_TYPE_AUDIO }) { Text("Audio") }
                            TextButton(onClick = { trackDialogType = C.TRACK_TYPE_TEXT }) { Text("Subtitles") }
                            TextButton(onClick = { showSubtitleColorOptions = true }) { Text("Color") }
                            TextButton(onClick = {
                                fillScreen = !fillScreen
                                playerView?.resizeMode = if (fillScreen) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }) { Text(if (fillScreen) "Aspect: Fill" else "Aspect: Fit") }
                            TextButton(onClick = {
                                controlsLocked = true
                                qualityOverlayVisible = false
                                playerView?.hideController()
                                playerView?.useController = false
                            }) { Text("Lock") }
                        }
                    }
                }
            }

            if (controlsLocked) {
                Button(
                    onClick = {
                        controlsLocked = false
                        playerView?.useController = true
                        playerView?.showController()
                        qualityOverlayVisible = true
                    },
                    modifier = Modifier.align(Alignment.TopEnd).padding(14.dp)
                ) { Text("🔒 Locked · Tap to unlock") }
            }

            gestureHint?.let { hint ->
                Surface(modifier = Modifier.align(Alignment.Center), color = Color(0xDD101010), shape = RoundedCornerShape(18.dp)) {
                    Text(hint, color = Color.White, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
                }
            }

            if (playbackState == Player.STATE_BUFFERING) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    val etaSeconds = estimatedStartSeconds
                    Text(
                        text = etaSeconds?.let { "Starting in ${it}s" } ?: "Waiting for torrent data",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (item.torrent != null && playbackHasStarted &&
                        torrentBufferingDurationMs >= TORRENT_STALLED_SOURCE_HINT_MS
                    ) {
                        Text("This source is slow. Try another release with more seeders.", color = Color.White)
                        Button(onClick = { playing = null }) { Text("Choose another source") }
                    }
                }
            }

            if (error.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = error)
                    if (error.contains("codec", ignoreCase = true)) {
                        Button(onClick = { playing = null }) {
                            Text("Choose another source")
                        }
                    }
                }
            }
        }

        val selectedTrackType = trackDialogType
        if (selectedTrackType != null) {
            val choices = player.currentTracks.groups.flatMap { group ->
                if (group.type != selectedTrackType) emptyList()
                else (0 until group.length).filter { group.isTrackSupported(it) }.map { group to it }
            }
            fun applyTrackChoice(choice: Pair<Tracks.Group, Int>?) {
                val builder = player.trackSelectionParameters.buildUpon()
                    .clearOverridesOfType(selectedTrackType)
                    .setTrackTypeDisabled(selectedTrackType, choice == null && selectedTrackType == C.TRACK_TYPE_TEXT)
                if (choice != null) {
                    builder.setTrackTypeDisabled(selectedTrackType, false)
                    builder.addOverride(TrackSelectionOverride(choice.first.mediaTrackGroup, listOf(choice.second)))
                } else if (selectedTrackType != C.TRACK_TYPE_TEXT) {
                    builder.setTrackTypeDisabled(selectedTrackType, false)
                }
                player.trackSelectionParameters = builder.build()
                trackDialogType = null
            }
            fun trackLabel(group: Tracks.Group, index: Int): String {
                val format = group.getTrackFormat(index)
                return listOfNotNull(
                    format.label?.takeIf { it.isNotBlank() },
                    format.language?.takeIf { it.isNotBlank() },
                    format.codecs?.takeIf { it.isNotBlank() },
                    if (selectedTrackType == C.TRACK_TYPE_AUDIO && format.channelCount > 0) format.channelCount.toString() + "ch" else null
                ).distinct().joinToString(" · ").ifBlank { "Track " + (index + 1) }
            }
            AlertDialog(
                onDismissRequest = { trackDialogType = null },
                title = { Text(if (selectedTrackType == C.TRACK_TYPE_AUDIO) "Audio track" else "Subtitles") },
                text = {
                    Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                        if (selectedTrackType == C.TRACK_TYPE_TEXT) {
                            TextButton(onClick = { applyTrackChoice(null) }, modifier = Modifier.fillMaxWidth()) { Text("Off", modifier = Modifier.fillMaxWidth()) }
                        } else {
                            TextButton(onClick = { applyTrackChoice(null) }, modifier = Modifier.fillMaxWidth()) { Text("Auto / device default", modifier = Modifier.fillMaxWidth()) }
                        }
                        if (choices.isEmpty()) Text("No tracks available in this file.", modifier = Modifier.padding(12.dp))
                        choices.forEach { choice ->
                            TextButton(onClick = { applyTrackChoice(choice) }, modifier = Modifier.fillMaxWidth()) {
                                Text(trackLabel(choice.first, choice.second), modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { trackDialogType = null }) { Text("Close") } }
            )
        }
        if (showSubtitleColorOptions) {
            AlertDialog(
                onDismissRequest = { showSubtitleColorOptions = false },
                title = { Text("Subtitle text color") },
                text = {
                    Column {
                        subtitleColorPresets.forEach { preset ->
                            TextButton(
                                onClick = {
                                    subtitleColorId = preset.id
                                    preferences.edit().putString(SUBTITLE_COLOR_KEY, preset.id).apply()
                                    showSubtitleColorOptions = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (preset.id == subtitleColorId) "✓ " + preset.label else preset.label, color = Color(preset.color))
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showSubtitleColorOptions = false }) { Text("Close") } }
            )
        }
    }


    @Composable
    private fun TorrentSourceDialog() {
        val source = torrentSourceUrl ?: return
        val isMagnet = source.startsWith("magnet:", ignoreCase = true)

        BackHandler {
            torrentSourceUrl = null
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            color = Color(0xD9000000)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF1B1B1F)
                ) {
                    Column {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0xFF08A9E3)
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ktele_player_logo),
                                    contentDescription = "K- Univese",
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.size(12.dp))
                                Text(
                                    text = "K- Univese",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(22.dp)) {
                            Text(
                                text = torrentSourceTitle,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = "PLAYBACK STATUS",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF202126)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier.size(58.dp),
                                        shape = RoundedCornerShape(29.dp),
                                        color = Color(0xFF78C842)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "µ",
                                                color = Color.White,
                                                fontSize = 42.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.size(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Torrent", color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(torrentSourceSize, color = Color(0xFFC0C5D7))
                                    }
                                    Text(
                                        text = "◉",
                                        color = Color(0xFF00D9FF),
                                        fontSize = 30.sp
                                    )
                                }
                            }

                            if (torrentError.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(torrentError, color = Color(0xFFFF6B84))
                            }
                            if (torrentPreparing) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.size(10.dp))
                                    Column {
                                        Text("Connecting to peers…", color = Color.White)
                                        val speedLabel = when {
                                            torrentDownloadSpeed >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.2f MB/s", torrentDownloadSpeed / (1024.0 * 1024.0))
                                            torrentDownloadSpeed >= 1024 -> String.format(java.util.Locale.US, "%.0f KB/s", torrentDownloadSpeed / 1024.0)
                                            else -> torrentDownloadSpeed.toString() + " B/s"
                                        }
                                        Text("Seeds: " + torrentSeeds + "  ·  " + speedLabel, color = Color(0xFFB9C2D0))
                                        Text("Buffered: " + torrentProgress + "%", color = Color(0xFFB9C2D0))
                                        if (torrentSeeds == 0 && torrentDownloadSpeed == 0) {
                                            Text("No seed data yet — try another torrent if this stays at 0.", color = Color(0xFFFFD080))
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    if (torrentPreparing) stopTorrent()
                                    torrentSourceUrl = null
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("CLOSE", color = Color(0xFF00CFFF)) }
                            TextButton(
                                onClick = { startTorrent(download = false) },
                                enabled = !torrentPreparing,
                                modifier = Modifier.weight(1f)
                            ) { Text("PLAY", color = Color(0xFF00CFFF)) }
                            TextButton(
                                onClick = { startTorrent(download = true) },
                                enabled = !torrentPreparing,
                                modifier = Modifier.weight(1f)
                            ) { Text("DOWNLOAD", color = Color(0xFF00CFFF)) }
                        }
                    }
                }
            }
        }
    }

    private suspend fun loadIptvPlaylist(sourceUrl: String) {
        val trimmedUrl = sourceUrl.trim()
        if (trimmedUrl.isEmpty()) {
            iptvError = "Enter an M3U playlist URL in Settings"
            return
        }

        iptvLoading = true
        iptvError = ""
        try {
            val rawPlaylist = withContext(Dispatchers.IO) {
                val connection = URL(trimmedUrl).openConnection() as? HttpURLConnection
                    ?: throw IOException("Unsupported playlist URL")
                try {
                    connection.connectTimeout = 15_000
                    connection.readTimeout = 30_000
                    connection.instanceFollowRedirects = true
                    connection.setRequestProperty("User-Agent", IPTV_DEFAULT_USER_AGENT)
                    connection.connect()
                    val status = connection.responseCode
                    if (status !in 200..299) {
                        throw IOException("Playlist server returned HTTP $status")
                    }
                    connection.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    connection.disconnect()
                }
            }
            iptvPlaylistUrl = trimmedUrl
            iptvChannels = parseIptvPlaylist(rawPlaylist)
            if (iptvChannels.isEmpty()) {
                iptvError = "No channels found in this playlist"
            }
        } catch (exception: Exception) {
            iptvError = "Could not load playlist: ${exception.message ?: "check the URL"}"
            iptvChannels = emptyList()
        } finally {
            iptvLoading = false
        }
    }

    @Composable
    private fun IptvScreen() {
        val context = LocalContext.current
        val ui = rememberUiMetrics()
        val favoritePreferences = remember(context) {
            context.getSharedPreferences("iptv_favorites", Context.MODE_PRIVATE)
        }
        var searchQuery by remember { mutableStateOf("") }
        var favoritesOnly by remember { mutableStateOf(false) }
        var favoriteUrls by remember(favoritePreferences) {
            mutableStateOf(
                favoritePreferences.getStringSet("urls", emptySet())?.toSet().orEmpty()
            )
        }
        var selectedChannel by remember { mutableStateOf<IptvChannel?>(null) }

        LaunchedEffect(Unit) {
            val activeUrl = favoritePreferences.getString("active_playlist_url", null)
            val legacyUrl = favoritePreferences.getString("playlist_url", null)
            val customUrl = favoritePreferences.getString("custom_playlist_url", null)
            if (customUrl.isNullOrBlank() && !legacyUrl.isNullOrBlank() && legacyUrl != DEFAULT_IPTV_PLAYLIST_URL) {
                favoritePreferences.edit().putString("custom_playlist_url", legacyUrl).apply()
            }
            val sourceUrl = activeUrl ?: legacyUrl ?: customUrl ?: iptvPlaylistUrl
            iptvPlaylistUrl = sourceUrl
            if (iptvChannels.isEmpty() && !iptvLoading) {
                loadIptvPlaylist(sourceUrl)
            }
        }

        fun toggleFavorite(channel: IptvChannel) {
            favoriteUrls = if (favoriteUrls.contains(channel.streamUrl)) {
                favoriteUrls - channel.streamUrl
            } else {
                favoriteUrls + channel.streamUrl
            }
            favoritePreferences.edit().putStringSet("urls", favoriteUrls).apply()
        }

        val normalizedQuery = searchQuery.trim()
        val matchingChannels = iptvChannels.filter { channel ->
            val matchesSearch = normalizedQuery.isEmpty() ||
                channel.name.contains(normalizedQuery, ignoreCase = true)
            val matchesFavorites = !favoritesOnly ||
                favoriteUrls.contains(channel.streamUrl)
            matchesSearch && matchesFavorites
        }

        if (selectedChannel != null) {
            IptvPlayerScreen(
                channel = selectedChannel!!,
                onClose = { selectedChannel = null }
            )
            return
        }

        BackHandler { openMediaHub() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(ui.screenPadding)
        ) {
            AdaptiveLogo(Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("IPTV", style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        iptvOpen = false
                        settingsOpen = true
                    }) {
                        Text("Settings")
                    }
                    TextButton(onClick = { iptvOpen = false }) {
                        Text("Home")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search channels") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Favorites", style = MaterialTheme.typography.labelSmall)
                    Switch(
                        checked = favoritesOnly,
                        onCheckedChange = { favoritesOnly = it }
                    )
                }
            }

            if (iptvError.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(iptvError, color = Color(0xFFFF6B84))
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (iptvLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (matchingChannels.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(ui.cardPadding)) {
                        Text(
                            if (searchQuery.trim().isEmpty()) {
                                "No channels loaded"
                            } else {
                                "No channels match \"$searchQuery\""
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            if (searchQuery.trim().isNotEmpty()) {
                                "Try another channel name or clear the search."
                            } else {
                                "Open Settings to choose an M3U playlist."
                            },
                            color = Color(0xFFB9C2D0)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchingChannels, key = { it.streamUrl }) { channel ->
                        IptvChannelRow(
                            channel = channel,
                            isFavorite = favoriteUrls.contains(channel.streamUrl),
                            onToggleFavorite = { toggleFavorite(channel) },
                            onPlay = { selectedChannel = channel }
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun IptvChannelRow(
        channel: IptvChannel,
        isFavorite: Boolean,
        onToggleFavorite: () -> Unit,
        onPlay: () -> Unit
    ) {
        var isFocused by remember { mutableStateOf(false) }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
                .focusable()
                .border(
                    width = if (isFocused) 2.dp else 0.dp,
                    color = if (isFocused) Color(0xFF13CFF0) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(onClick = onPlay)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(channel.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onToggleFavorite) {
                    Text(if (isFavorite) "★" else "☆")
                }
                Button(onClick = onPlay) {
                    Text("Play")
                }
            }
        }
    }

    @Composable
    private fun MalayalamRadioScreen() {
        val context = LocalContext.current
        val ui = rememberUiMetrics()
        var stations by remember { mutableStateOf(malayalamRadioStations) }
        var directoryLoading by remember { mutableStateOf(true) }
        var selectedStation by remember { mutableStateOf<MalayalamRadioStation?>(null) }
        var streamIndex by remember { mutableStateOf(0) }
        var isPlaying by remember { mutableStateOf(false) }
        var radioError by remember { mutableStateOf("") }
        var loadingStationName by remember { mutableStateOf<String?>(null) }
        var searchQuery by remember { mutableStateOf("") }
        var favoritesOnly by remember { mutableStateOf(false) }
        val favoritePreferences = remember(context) {
            context.getSharedPreferences("malayalam_radio_favorites", Context.MODE_PRIVATE)
        }
        var favoriteKeys by remember(favoritePreferences) {
            mutableStateOf(
                favoritePreferences.getStringSet("station_keys", emptySet())?.toSet().orEmpty()
            )
        }
        val scope = rememberCoroutineScope()

        fun toggleFavorite(station: MalayalamRadioStation) {
            val key = malayalamRadioFavoriteKey(station)
            favoriteKeys = if (favoriteKeys.contains(key)) {
                favoriteKeys - key
            } else {
                favoriteKeys + key
            }
            favoritePreferences.edit().putStringSet("station_keys", favoriteKeys).apply()
        }

        fun openStationPage(station: MalayalamRadioStation) {
            val pageUrl = station.pageUrl ?: return
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pageUrl)))
            }
        }

        val normalizedSearchQuery = searchQuery.trim().lowercase()
        val visibleStations = stations.filter { station ->
            val isMirchiKochi = station.name.equals("Mirchi Kochi", ignoreCase = true) ||
                station.pageUrl?.contains("radiomirchimalayalam.html", ignoreCase = true) == true
            val searchableText = "${station.name} ${station.frequency}".lowercase()
            val matchesSearch = normalizedSearchQuery.isEmpty() ||
                searchableText.contains(normalizedSearchQuery)
            val matchesFavorites = !favoritesOnly ||
                favoriteKeys.contains(malayalamRadioFavoriteKey(station))
            !isMirchiKochi && matchesSearch && matchesFavorites
        }

        LaunchedEffect(radioCategory) {
            directoryLoading = true
            val catalog = if (radioCategory == "Tamil") {
                tamilRadioStations.filter { station ->
                    station.pageUrl?.let(::isTamilRadioStationPageUrl) ?: false
                }
            } else {
                (malayalamRadioStations + malayalamRadioDirectoryFallback).filter { station ->
                    station.pageUrl?.let(::isMalayalamRadioStationPageUrl) ?: false
                }
            }
            stations = catalog.distinctBy { it.pageUrl ?: it.name }
            directoryLoading = false
        }

        val player = remember(context) {
            ExoPlayer.Builder(context).build().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .setUsage(C.USAGE_MEDIA)
                        .build(),
                    true
                )
            }
        }

        fun playStation(station: MalayalamRadioStation) {
            selectedStation = station
            streamIndex = 0
            radioError = ""
            player.setMediaItem(buildMalayalamRadioMediaItem(station, streamIndex))
            player.prepare()
            player.play()
            isPlaying = true
        }

        fun startStation(station: MalayalamRadioStation) {
            if (station.streamUrls.isEmpty()) {
                if (!station.allowStreamDiscovery) {
                    radioError = "${station.name}: പരിശോധിച്ച direct play link ലഭ്യമല്ല; Open station വഴി page തുറക്കാം."
                    return
                }
                if (loadingStationName == station.name) return
                val pageUrl = station.pageUrl ?: return
                loadingStationName = station.name
                radioError = ""
                scope.launch {
                    val streams = loadMalayalamRadioStationStreams(pageUrl)
                    loadingStationName = null
                    if (streams.isEmpty()) {
                        radioError =
                            "${station.name} stream കണ്ടെത്താനായില്ല. വീണ്ടും Play അമർത്തൂ."
                    } else {
                        val resolvedStation = station.copy(streamUrls = streams)
                        // Keep the resolved URL list in the visible station item.
                        // This avoids downloading the same station page every time
                        // the user pauses and starts that station again.
                        stations = stations.map { current ->
                            if (current.pageUrl == station.pageUrl) resolvedStation else current
                        }
                        playStation(resolvedStation)
                    }
                }
                return
            }

            val sameStation = selectedStation?.name == station.name
            if (sameStation && player.isPlaying) {
                player.pause()
                isPlaying = false
                return
            }
            if (sameStation && player.playbackState != Player.STATE_IDLE) {
                player.play()
                isPlaying = true
                radioError = ""
                return
            }
            playStation(station)
        }

        fun selectRadioCategory(category: String) {
            if (radioCategory == category) return
            player.stop()
            selectedStation = null
            streamIndex = 0
            isPlaying = false
            radioError = ""
            loadingStationName = null
            searchQuery = ""
            favoritesOnly = false
            radioCategory = category
        }

        DisposableEffect(player) {
            runCatching { mediaNotificationController.attach(player) }.onFailure { android.util.Log.e("KTelePlayer", "Media controls unavailable", it) }
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlayerError(error: PlaybackException) {
                    val station = selectedStation
                    if (station != null && streamIndex + 1 < station.streamUrls.size) {
                        streamIndex += 1
                        player.setMediaItem(buildMalayalamRadioMediaItem(station, streamIndex))
                        player.prepare()
                        player.play()
                        radioError = ""
                    } else {
                        isPlaying = false
                        radioError = "${station?.name ?: "Radio"} stream ഇപ്പോൾ ലഭ്യമല്ല. മറ്റൊരു station തിരഞ്ഞെടുക്കൂ."
                    }
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                runCatching { mediaNotificationController.detach(player) }
                player.release()
            }
        }

        fun closeRadio() {
            player.stop()
            malayalamRadioOpen = false
            mediaHubOpen = true
        }

        BackHandler { closeRadio() }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(ui.screenPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            userScrollEnabled = true
        ) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AdaptiveLogo()
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("$radioCategory Radio", style = MaterialTheme.typography.headlineMedium)
                        Text("$radioCategory radio stations online", color = Color(0xFFB9C2D0))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(
                            onClick = {
                                openInAppBrowser(
                                    if (radioCategory == "Tamil") TAMIL_RADIO_URL else MALAYALAM_RADIO_URL,
                                    radioOnly = true
                                )
                            }
                        ) {
                            Text("More")
                        }
                        TextButton(onClick = { closeRadio() }) {
                            Text("Back")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "താഴെയുള്ള ചാനലുകൾ കാണാൻ മുകളിലേക്ക് swipe ചെയ്യുക",
                    color = Color(0xFF13CFF0),
                    style = MaterialTheme.typography.bodySmall
                )
                if (directoryLoading) {
                    Text(
                        "കൂടുതൽ stations load ചെയ്യുന്നു…",
                        color = Color(0xFFB9C2D0),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        selectRadioCategory(if (radioCategory == "Tamil") "Malayalam" else "Tamil")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (radioCategory == "Tamil") "Open Malayalam Radio" else "Open Tamil Radio")
                }
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search radio stations") },
                        singleLine = true
                    )
                    TextButton(
                        onClick = { favoritesOnly = !favoritesOnly },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(if (favoritesOnly) "All Stations" else "Favorites")
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(ui.cardPadding)) {
                        Text(
                            if (selectedStation == null) "ഒരു station തിരഞ്ഞെടുക്കൂ"
                            else "Now playing: ${selectedStation!!.name}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            if (isPlaying) "● LIVE"
                            else "Play ബട്ടൺ അമർത്തി കേൾക്കാം",
                            color = if (isPlaying) Color(0xFF55E39B) else Color(0xFFB9C2D0)
                        )
                        if (radioError.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(radioError, color = Color(0xFFFF6B84))
                        }
                    }
                }
            }

            if (visibleStations.isEmpty()) {
                item {
                    Text(
                        if (favoritesOnly) {
                            "No favorite radio stations yet. Tap ☆ on a station to save it."
                        } else {
                            "No radio stations match \"$searchQuery\"."
                        },
                        color = Color(0xFFB9C2D0),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(visibleStations, key = { it.pageUrl ?: it.name }) { station ->
                    MalayalamRadioStationCard(
                        station = station,
                        isCurrent = selectedStation?.name == station.name,
                        isPlaying = isPlaying,
                        isLoading = loadingStationName == station.name,
                        isFavorite = favoriteKeys.contains(malayalamRadioFavoriteKey(station)),
                        onPlayPause = { startStation(station) },
                        onToggleFavorite = { toggleFavorite(station) },
                        onOpenPage = { openStationPage(station) }
                    )
                }
            }
        }
    }

    @Composable
    private fun MalayalamRadioStationCard(
        station: MalayalamRadioStation,
        isCurrent: Boolean,
        isPlaying: Boolean,
        isLoading: Boolean,
        isFavorite: Boolean,
        onPlayPause: () -> Unit,
        onToggleFavorite: () -> Unit,
        onOpenPage: () -> Unit
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = station.imageUrl,
                        contentDescription = "${station.name} radio station image",
                        placeholder = painterResource(id = R.drawable.ktele_player_logo),
                        error = painterResource(id = R.drawable.ktele_player_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 128.dp, height = 92.dp)
                            .background(Color(0xFF20242D), RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(station.name, style = MaterialTheme.typography.titleMedium)
                        Text(station.frequency, color = Color(0xFFB9C2D0))
                        if (station.streamUrls.isEmpty() && !station.allowStreamDiscovery) {
                            Text("Direct play link not verified", color = Color(0xFFFFC857), style = MaterialTheme.typography.bodySmall)
                        }
                        if (isCurrent && isPlaying) {
                            Text("Playing now", color = Color(0xFF55E39B), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onOpenPage,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(if (station.name == "Radio Mango") "Mango page" else "Open station")
                    }
                    TextButton(
                        onClick = onToggleFavorite,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(
                            if (isFavorite) "★ Favorite" else "☆ Favorite",
                            color = if (isFavorite) Color(0xFFFFD54F) else Color(0xFFB9C2D0)
                        )
                    }
                    Button(
                        onClick = onPlayPause,
                        enabled = station.streamUrls.isNotEmpty() || station.allowStreamDiscovery
                    ) {
                        Text(
                            when {
                                isLoading -> "Loading"
                                station.streamUrls.isEmpty() && !station.allowStreamDiscovery -> "Unavailable"
                                isCurrent && isPlaying -> "Pause"
                                else -> "Play"
                            }
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsScreen() {
        val context = LocalContext.current
        val ui = rememberUiMetrics()
        val preferences = remember(context) {
            context.getSharedPreferences("iptv_favorites", Context.MODE_PRIVATE)
        }
        var playlistUrl by remember {
            mutableStateOf(preferences.getString("custom_playlist_url", "").orEmpty())
        }
        val scope = rememberCoroutineScope()

        BackHandler {
            settingsOpen = false
            iptvOpen = true
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ui.screenPadding)
        ) {
            AdaptiveLogo(Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = {
                    settingsOpen = false
                    iptvOpen = true
                }) {
                    Text("IPTV")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("About this app", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Version ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}", color = Color(0xFFB9C2D0))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("Default IPTV", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "The built-in playlist stays available. Its URL is hidden.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                loadIptvPlaylist(DEFAULT_IPTV_PLAYLIST_URL)
                                if (iptvPlaylistUrl == DEFAULT_IPTV_PLAYLIST_URL) {
                                    preferences.edit()
                                        .putString("active_playlist_url", DEFAULT_IPTV_PLAYLIST_URL)
                                        .apply()
                                }
                            }
                        },
                        enabled = !iptvLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (iptvLoading) "Loading…" else "Load default IPTV")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("Add another playlist", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Enter a separate M3U playlist here. The built-in source is not replaced.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = playlistUrl,
                        onValueChange = { playlistUrl = it },
                        label = { Text("M3U playlist URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val customUrl = playlistUrl.trim()
                            preferences.edit().putString("custom_playlist_url", customUrl).apply()
                            scope.launch {
                                loadIptvPlaylist(customUrl)
                                if (customUrl.isNotBlank() && iptvPlaylistUrl == customUrl) {
                                    preferences.edit().putString("active_playlist_url", customUrl).apply()
                                }
                            }
                        },
                        enabled = !iptvLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (iptvLoading) "Loading…" else "Save & load")
                    }
                    if (iptvError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(iptvError, color = Color(0xFFFF6B84))
                    }
                }
            }
        }
    }

    @Composable
    private fun IptvPlayerScreen(
        channel: IptvChannel,
        onClose: () -> Unit
    ) {
        val context = LocalContext.current
        val activity = context as? Activity
        val isTv = isTelevisionDevice(context)
        var playerError by remember(channel.streamUrl) { mutableStateOf("") }
        var controlsVisible by remember(channel.streamUrl) { mutableStateOf(true) }
        var videoStarted by remember(channel.streamUrl) { mutableStateOf(false) }
        var fillVideo by remember(channel.streamUrl) { mutableStateOf(true) }
        val player = remember(
            channel.streamUrl,
            channel.userAgent,
            channel.referrer
        ) {
            val httpFactory = DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(30_000)
                .setUserAgent(channel.userAgent ?: IPTV_DEFAULT_USER_AGENT)
            channel.referrer?.takeIf { it.isNotBlank() }?.let { referrer ->
                httpFactory.setDefaultRequestProperties(mapOf("Referer" to referrer))
            }

            val mediaSourceFactory = DefaultMediaSourceFactory(
                DefaultDataSource.Factory(context, httpFactory)
            )
            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(2_500, 12_000, 1_000, 2_000)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            ExoPlayer.Builder(context)
                .setLoadControl(loadControl)
                .setMediaSourceFactory(mediaSourceFactory)
                .build()
                .apply {
                    setMediaItem(buildIptvMediaItem(channel))
                    playWhenReady = true
                    addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            if (isPlaying) videoStarted = true
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            val cause = error.cause?.message ?: error.message.orEmpty()
                            playerError = "Playback error: ${error.errorCodeName}" +
                                if (cause.isBlank()) "" else " - $cause"
                        }
                    })
                    prepare()
                }
        }

        DisposableEffect(player) {
            runCatching { mediaNotificationController.attach(player) }.onFailure { android.util.Log.e("KTelePlayer", "Media controls unavailable", it) }
            onDispose { runCatching { mediaNotificationController.detach(player) }
                player.release() }
        }

        DisposableEffect(Unit) {
            val window = activity?.window
            val actionBar = activity?.actionBar
            val restoreActionBar = actionBar?.isShowing == true
            val controller = window?.let { currentWindow ->
                WindowCompat.getInsetsController(
                    currentWindow,
                    currentWindow.decorView
                )
            }

            actionBar?.hide()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            window?.let { currentWindow ->
                WindowCompat.setDecorFitsSystemWindows(currentWindow, false)
                currentWindow.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
                @Suppress("DEPRECATION")
                currentWindow.decorView.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            }
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            onDispose {
                window?.let { currentWindow ->
                    currentWindow.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
                    @Suppress("DEPRECATION")
                    currentWindow.decorView.systemUiVisibility = 0
                    WindowCompat.setDecorFitsSystemWindows(currentWindow, true)
                }
                controller?.show(WindowInsetsCompat.Type.systemBars())
                if (restoreActionBar) actionBar?.show()
                activity?.requestedOrientation = if (isTv) {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
        }

        BackHandler { onClose() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = true
                        controllerAutoShow = true
                        controllerHideOnTouch = true
                        controllerShowTimeoutMs = 4000
                        setControllerVisibilityListener(
                            object : PlayerView.ControllerVisibilityListener {
                                override fun onVisibilityChanged(visibility: Int) {
                                    controlsVisible = visibility == View.VISIBLE
                                }
                            }
                        )
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        resizeMode = if (fillVideo) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    }
                },
                update = { playerView ->
                    playerView.player = player
                    playerView.resizeMode = if (fillVideo) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Keep this out of the way during playback. Pause the channel to
            // switch between a cropped full-screen picture and the full frame.
            if (controlsVisible && !videoStarted) {
                Button(
                    onClick = { fillVideo = !fillVideo },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp)
                ) {
                    Text(if (fillVideo) "Fit" else "Fill")
                }
            }

            if (playerError.isNotEmpty()) {
                Text(
                    playerError,
                    color = Color(0xFFFF6B84),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                )
            }
        }
    }

    private fun clearPrimaryScreenRoutes() {
        homeOpen = false
        menuOpen = false
        mediaHubOpen = false
        stremioCatalogOpen = false
        torrentHubOpen = false
        musicBrowserOpen = false
        malayalamRadioOpen = false
        telegramLoginOpen = false
        browserOpen = false
        settingsOpen = false
        iptvOpen = false
    }

    private fun openInAppBrowser(url: String, radioOnly: Boolean = false) {
        clearPrimaryScreenRoutes()
        selectedBrowserUrl = url
        radioOnlyMode = radioOnly
        browserOpen = true
    }

    private fun openMediaHub() {
        clearPrimaryScreenRoutes()
        radioOnlyMode = false
        mediaHubOpen = true
    }

    private fun openMediaDestination(destination: String) {
        clearPrimaryScreenRoutes()
        radioOnlyMode = false
        when (destination) {
            "iptv" -> iptvOpen = true
            "radio" -> {
                radioCategory = "Malayalam"
                malayalamRadioOpen = true
            }
            "tamil-radio" -> {
                radioCategory = "Tamil"
                malayalamRadioOpen = true
            }
            "telegram" -> telegramLoginOpen = true
            else -> mediaHubOpen = true
        }
    }

    private fun openBrowserHome() {
        clearPrimaryScreenRoutes()
        selectedBrowserUrl = null
        radioOnlyMode = false
        browserOpen = true
    }

    private fun openMusicInAppBrowser() {
        clearPrimaryScreenRoutes()
        selectedBrowserUrl = null
        radioOnlyMode = false
        musicBrowserOpen = true
    }

    private fun openTorrentHub() {
        clearPrimaryScreenRoutes()
        selectedBrowserUrl = null
        radioOnlyMode = false
        torrentHubOpen = true
    }

    private fun openStremioCatalog(initialCatalogId: String? = null, returnToBrowserHome: Boolean = false) {
        clearPrimaryScreenRoutes()
        selectedBrowserUrl = null
        radioOnlyMode = false
        stremioInitialCatalogId = initialCatalogId
        stremioReturnToBrowserHome = returnToBrowserHome
        stremioCatalogOpen = true
    }

    

    


      @Composable
      private fun MusicBrowserScreen() {
          var musicMode by remember { mutableStateOf("browse") }
          var selectedSong by remember { mutableStateOf(kUniverseSongs.getOrNull(3) ?: KUniverseSong("No song selected", "")) }
          var selectedGenre by remember { mutableStateOf<String?>(null) }
          var likedSongs by remember { mutableStateOf(kUniverseSongs.map { it.title }.toSet()) }
          var likedSongItems by remember { mutableStateOf<List<KUniverseSong>>(emptyList()) }
          var downloadedSongs by remember { mutableStateOf<List<KUniverseSong>>(emptyList()) }
          var libraryTab by remember { mutableStateOf("liked") }
          var openMenuSong by remember { mutableStateOf<String?>(null) }
          var downloadStatus by remember { mutableStateOf<String?>(null) }
          var isPlaying by remember { mutableStateOf(false) }
          var isLoadingSong by remember { mutableStateOf(false) }
          var playbackError by remember { mutableStateOf<String?>(null) }
          var playbackPositionMs by remember { mutableStateOf(0L) }
          var playbackDurationMs by remember { mutableStateOf(0L) }
          var lyricsVisible by remember { mutableStateOf(false) }
          var lyricsLoading by remember { mutableStateOf(false) }
          var lyricsText by remember { mutableStateOf<String?>(null) }
          var searchQuery by remember { mutableStateOf("") }
           var browseSearchQuery by remember { mutableStateOf("") }
           var browseSearchResults by remember { mutableStateOf<List<KUniverseSong>>(emptyList()) }
           var browseSearchLoading by remember { mutableStateOf(false) }
           var browseSearchMessage by remember { mutableStateOf<String?>(null) }
           var browseSearchSubmitted by remember { mutableStateOf(false) }
           var musicQueue by remember { mutableStateOf<List<KUniverseSong>>(emptyList()) }
           var isSeeking by remember { mutableStateOf(false) }
           var seekPositionMs by remember { mutableStateOf(0L) }
           var qualityFallbackUrls by remember { mutableStateOf<List<String>>(emptyList()) }
           var qualityFallbackIndex by remember { mutableStateOf(0) }
           var shuffleEnabled by remember { mutableStateOf(false) }
           var repeatMode by remember { mutableStateOf(Player.REPEAT_MODE_OFF) }
           var showPlayerMenu by remember { mutableStateOf(false) }
           val browseSearchFocusRequester = remember { FocusRequester() }
          var musicWebView by remember { mutableStateOf<WebView?>(null) }
          var musicRendererGone by remember { mutableStateOf(false) }
          var musicTab by remember { mutableStateOf("home") }
          var homeSpeedSongs by remember { mutableStateOf<List<KUniverseSong>>(emptyList()) }
          var homeSuggestedSongs by remember { mutableStateOf<List<KUniverseSong>>(emptyList()) }
          var homeSections by remember { mutableStateOf<List<MusicHomeSection>>(emptyList()) }
          var homeArtists by remember { mutableStateOf<List<KUniverseSong>>(emptyList()) }
          var homeLoading by remember { mutableStateOf(true) }
          var homeLoadAttempt by remember { mutableStateOf(0) }
          var homeMenuSongKey by remember { mutableStateOf<String?>(null) }
          val musicContext = LocalContext.current
          val musicScope = rememberCoroutineScope()
          val musicPlayer = remember(musicContext) { MusicPlaybackPlayerHolder.getOrCreate(musicContext) }
          var playNextRelatedSong: () -> Unit = {}

          DisposableEffect(musicPlayer) {
              val listener = object : Player.Listener {
                  override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                  override fun onPlaybackStateChanged(state: Int) {
                      if (state == Player.STATE_READY) {
                          isLoadingSong = false
                          playbackDurationMs = musicPlayer.duration.coerceAtLeast(0L)
                          playbackError = null
                      } else if (state == Player.STATE_ENDED) {
                          when (repeatMode) {
                              Player.REPEAT_MODE_ONE -> {
                                  musicPlayer.seekTo(0L)
                                  musicPlayer.play()
                              }
                              else -> playNextRelatedSong()
                          }
                      }
                  }
                  override fun onPlayerError(error: PlaybackException) {
                      if (qualityFallbackIndex + 1 < qualityFallbackUrls.size) {
                          qualityFallbackIndex += 1
                          isLoadingSong = true
                          playbackError = "Trying another audio quality…"
                          musicPlayer.setMediaItem(
                              buildMusicMediaItem(selectedSong, qualityFallbackUrls[qualityFallbackIndex])
                          )
                          musicPlayer.prepare()
                          musicPlayer.playWhenReady = true
                      } else {
                          isLoadingSong = false
                          isPlaying = false
                          val cause = generateSequence(error as Throwable?) { it.cause }
                              .mapNotNull { it.message?.takeIf(String::isNotBlank) }
                              .firstOrNull()
                          playbackError = "Playback failed (${error.errorCodeName})" +
                              if (cause.isNullOrBlank()) "." else ": $cause"
                      }
                  }
              }
              musicPlayer.addListener(listener)
              onDispose {
                  musicPlayer.removeListener(listener)
              }
          }

          LaunchedEffect(musicPlayer) {
              while (true) {
                  if (!isSeeking) {
                      playbackPositionMs = musicPlayer.currentPosition.coerceAtLeast(0L)
                  }
                  if (musicPlayer.duration > 0L) playbackDurationMs = musicPlayer.duration
                  delay(500)
              }
          }

          fun closeMusicBrowser() {
              musicWebView?.stopLoading()
              musicWebView?.destroy()
              musicWebView = null
              musicBrowserOpen = false
              mediaHubOpen = true
          }

          fun musicSongKey(song: KUniverseSong): String =
              song.sourceId ?: "${song.title}\u0000${song.artist}"

          fun toggleLikedSong(song: KUniverseSong) {
              val key = musicSongKey(song)
              val alreadyLiked = likedSongItems.any { musicSongKey(it) == key }
              likedSongItems = if (alreadyLiked) {
                  likedSongItems.filterNot { musicSongKey(it) == key }
              } else {
                  likedSongItems + song
              }
              likedSongs = if (alreadyLiked) likedSongs - song.title else likedSongs + song.title
          }

          fun downloadSelectedSong() {
              val streamUrl = selectedSong.streamUrl
              if (streamUrl.isNullOrBlank()) {
                  downloadStatus = "Play the song once before downloading it."
                  return
              }
              val queued = enqueueMusicDownload(musicContext, selectedSong, streamUrl)
              if (queued) {
                  if (downloadedSongs.none { musicSongKey(it) == musicSongKey(selectedSong) }) {
                      downloadedSongs = downloadedSongs + selectedSong
                  }
                  downloadStatus = "Download started"
              } else {
                  downloadStatus = "Download could not be started."
              }
          }

           fun searchAllSongs(
               queryOverride: String? = null,
               languageFilter: String? = null
           ) {
               val query = (queryOverride ?: browseSearchQuery).trim()
               if (query.isBlank()) {
                   browseSearchResults = emptyList()
                   browseSearchMessage = null
                   browseSearchSubmitted = false
                   return
               }

               if (queryOverride != null) browseSearchQuery = query
               musicTab = "search"
               browseSearchSubmitted = true
               browseSearchLoading = true
               browseSearchMessage = null
               musicScope.launch {
                   val results = withContext(Dispatchers.IO) {
                       searchMusicSongs(query, languageFilter)
                   }
                   browseSearchLoading = false
                   browseSearchResults = results
                   browseSearchMessage = if (results.isEmpty()) {
                       "No matching songs, albums, playlists, or artists found for \"$query\"."
                   } else {
                       null
                   }
                   musicQueue = results.filter { it.resultType == "song" }
               }
           }

           fun openSong(song: KUniverseSong) {
               if (song.resultType != "song") {
                   musicTab = "search"
                   browseSearchQuery = song.title
                   browseSearchSubmitted = true
                   browseSearchLoading = true
                   browseSearchMessage = null
                   musicScope.launch {
                       val tracks = withContext(Dispatchers.IO) {
                           loadMusicCollectionSongs(song)
                       }
                       browseSearchLoading = false
                       browseSearchResults = tracks
                       musicQueue = tracks
                       browseSearchMessage = if (tracks.isEmpty()) {
                           "No tracks found in " + song.resultType + "."
                       } else {
                           null
                       }
                   }
                   return
               }
               if (musicQueue.none {
                       it.sourceId == song.sourceId && it.title == song.title
                   }) {
                   musicQueue = (musicQueue + song).distinctBy {
                       it.sourceId ?: (it.title + "|" + it.artist)
                   }
               }
               selectedSong = song
               musicMode = "now"
               isLoadingSong = true
               playbackError = null
               musicScope.launch {
                   val resolved = withContext(Dispatchers.IO) { resolveMusicTrack(song) }
                   if (resolved == null) {
                       isLoadingSong = false
                       isPlaying = false
                       playbackError = "Audio is not available for this song right now."
                       return@launch
                   }
                   selectedSong = song.copy(
                       streamUrl = resolved.streamUrls.firstOrNull(),
                       durationSeconds = resolved.durationSeconds,
                       imageUrl = resolved.imageUrl
                   )
                   qualityFallbackUrls = resolved.streamUrls
                   qualityFallbackIndex = 0
                   musicPlayer.setMediaItem(buildMusicMediaItem(selectedSong, resolved.streamUrls.first()))
                   musicPlayer.prepare()
                   musicPlayer.playWhenReady = true
                   ensureMusicPlaybackService(musicContext)
               }
           }

          fun togglePlayback() {
              if (isLoadingSong) return
              if (musicPlayer.mediaItemCount == 0) openSong(selectedSong)
              else if (musicPlayer.playbackState == Player.STATE_IDLE) openSong(selectedSong.copy(streamUrl = null))
              else if (musicPlayer.playbackState == Player.STATE_ENDED) {
                  musicPlayer.seekTo(0L)
                  musicPlayer.play()
              } else if (musicPlayer.isPlaying) musicPlayer.pause() else musicPlayer.play()
          }

           fun loadAndPlayRelatedSong() {
               val currentSong = selectedSong
               isLoadingSong = true
               playbackError = null
               musicScope.launch {
                   val related = withContext(Dispatchers.IO) {
                       loadRelatedMusicSongs(currentSong)
                   }
                   val existingKeys = musicQueue.map { musicSongKey(it) }.toSet()
                   val fresh = related.filterNot { musicSongKey(it) in existingKeys }
                   if (fresh.isEmpty()) {
                       isLoadingSong = false
                       isPlaying = false
                       playbackPositionMs = 0L
                       playbackError = "No more related songs are available right now."
                   } else {
                       musicQueue = (musicQueue + fresh).distinctBy { musicSongKey(it) }
                       openSong(fresh.first())
                   }
               }
           }

           fun playAdjacentSong(offset: Int) {
               val queue = (musicQueue + browseSearchResults.filter { it.resultType == "song" })
                   .distinctBy { it.sourceId ?: (it.title + "|" + it.artist) }
               if (queue.isEmpty()) {
                   if (offset > 0) loadAndPlayRelatedSong()
                   return
               }
               val currentIndex = queue.indexOfFirst {
                   (it.sourceId != null && it.sourceId == selectedSong.sourceId) ||
                       (it.sourceId == null && it.title == selectedSong.title && it.artist == selectedSong.artist)
               }
               if (offset > 0 && currentIndex >= 0 && currentIndex == queue.lastIndex) {
                   loadAndPlayRelatedSong()
                   return
               }
               val baseIndex = if (currentIndex >= 0) currentIndex else 0
               val nextIndex = (baseIndex + offset + queue.size) % queue.size
               openSong(queue[nextIndex])
           }

           playNextRelatedSong = {
               val queue = (musicQueue + browseSearchResults.filter { it.resultType == "song" })
                   .distinctBy { it.sourceId ?: (it.title + "|" + it.artist) }
               val currentIndex = queue.indexOfFirst {
                   (it.sourceId != null && it.sourceId == selectedSong.sourceId) ||
                       (it.sourceId == null && it.title == selectedSong.title && it.artist == selectedSong.artist)
               }
               when {
                   shuffleEnabled && queue.size > 1 -> {
                       openSong(queue[queue.indices.filter { it != currentIndex }.random()])
                   }
                   currentIndex >= 0 && currentIndex + 1 < queue.size -> {
                       openSong(queue[currentIndex + 1])
                   }
                   repeatMode == Player.REPEAT_MODE_ALL && queue.isNotEmpty() -> {
                       openSong(queue.first())
                   }
                   else -> loadAndPlayRelatedSong()
               }
           }

          BackHandler {
              when {
                  musicMode == "browse" && musicTab != "home" -> musicTab = "home"
                  musicMode == "browse" && musicWebView?.canGoBack() == true -> musicWebView?.goBack()
                  musicMode == "now" -> musicMode = "browse"
                  else -> closeMusicBrowser()
              }
          }

          DisposableEffect(musicMode) {
              onDispose {
                  if (musicMode != "browse") {
                      musicWebView?.stopLoading()
                      musicWebView?.destroy()
                      musicWebView = null
                  }
              }
          }

           val parsedLyrics = remember(lyricsText) { parseLyrics(lyricsText.orEmpty()) }
           val syncedLyrics = parsedLyrics.any { it.startTimeMs != null }
           val activeLyricIndex = if (syncedLyrics && parsedLyrics.isNotEmpty()) {
               parsedLyrics.indexOfLast { line ->
                   line.startTimeMs?.let { it <= playbackPositionMs } == true
               }.coerceAtLeast(0)
           } else {
               -1
           }
           val lyricsListState = rememberLazyListState()

           LaunchedEffect(lyricsVisible, activeLyricIndex, parsedLyrics.size) {
               if (lyricsVisible && activeLyricIndex >= 0) {
                   lyricsListState.animateScrollToItem(activeLyricIndex)
               }
           }
          LaunchedEffect(selectedSong, lyricsVisible) {
              if (!lyricsVisible) return@LaunchedEffect
              lyricsLoading = true
              lyricsText = null
              lyricsText = withContext(Dispatchers.IO) {
                  runCatching {
                      val endpoint = "https://lrclib.net/api/get?artist_name=${Uri.encode(selectedSong.artist)}&track_name=${Uri.encode(selectedSong.title)}"
                      val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                          requestMethod = "GET"
                          connectTimeout = 10_000
                          readTimeout = 10_000
                          setRequestProperty("Accept", "application/json")
                          setRequestProperty("User-Agent", "K-Tele-Player/1.0")
                      }
                      try {
                          val status = connection.responseCode
                          val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                          val payload = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                          if (status !in 200..299) throw IOException("Lyrics request failed: $status")
                          val json = JSONObject(payload)
                          json.optString("syncedLyrics").takeIf { it.isNotBlank() }
                              ?: json.optString("plainLyrics").takeIf { it.isNotBlank() }
                              ?: "Lyrics were not found for this song."
                              ?: "Lyrics were not found for this song."
                      } finally {
                          connection.disconnect()
                      }
                  }.getOrElse {
                      "Lyrics could not be loaded right now. Check your internet connection and try again."
                  }
              }
              lyricsLoading = false
          }

          LaunchedEffect(homeLoadAttempt) {
              homeLoading = true
              val homeData = withContext(Dispatchers.IO) {
                  coroutineScope {
                      val categoryQueries = listOf(
                          "Latest Malayalam" to "latest malayalam songs",
                          "Latest Tamil" to "latest tamil songs",
                          "Malayalam Hits" to "malayalam hits",
                          "Tamil Hits" to "tamil hits",
                          "Top Tracks" to "top tracks tamil",
                          "Sad Melodies" to "sad melodies tamil",
                          "Romantic Melodies" to "romantic songs tamil",
                          "Party & Dance" to "party songs tamil",
                          "Evergreen Classics" to "evergreen tamil songs",
                          "Devotional Mix" to "tamil devotional songs",
                          "Telugu Hits" to "telugu hits",
                          "Hindi Hits" to "hindi hits",
                          "English Pop" to "english pop hits"
                      )
                      val categoryDeferred = categoryQueries.map { (_, query) ->
                          async { loadMusicHomeSongs(query, 12) }
                      }
                      val artistsDeferred = listOf(
                          "Harris Jayaraj",
                          "Ilaiyaraaja",
                          "A.R. Rahman",
                          "Anirudh Ravichander",
                          "K.J. Yesudas",
                          "Sushin Shyam"
                      ).map { name -> async { loadMusicHomeArtist(name) } }

                      val categoryResults = categoryDeferred.map { it.await() }
                      val latest = categoryResults[0]
                      val tamil = categoryResults[1]
                      val speedList = (latest.take(18) + tamil.take(9))
                          .distinctBy { musicSongKey(it) }
                      val hits = categoryResults[2] + categoryResults[3]
                      val used = speedList.map { musicSongKey(it) }.toSet()
                      val suggestedList = hits.filterNot { musicSongKey(it) in used }
                          .distinctBy { musicSongKey(it) }.take(20)
                      val sectionList = categoryQueries.mapIndexedNotNull { index, (title, query) ->
                          val songs = categoryResults[index].distinctBy { musicSongKey(it) }
                          if (songs.isEmpty()) null else MusicHomeSection(title, query, songs)
                      }
                      val artistList = artistsDeferred.mapNotNull { it.await() }
                          .distinctBy { it.sourceId ?: it.title }
                      MusicHomeData(speedList, suggestedList, sectionList, artistList)
                  }
              }
              homeSpeedSongs = homeData.speedSongs
              homeSuggestedSongs = homeData.suggestedSongs
              homeSections = homeData.sections
              homeArtists = homeData.artists
              homeLoading = false
          }

          when (musicMode) {
              "now" -> {
                  val progressFraction = if (playbackDurationMs > 0L) {
                      (playbackPositionMs.toFloat() / playbackDurationMs.toFloat()).coerceIn(0f, 1f)
                  } else 0f
                  Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0B2818))) {
                      Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                          TextButton(onClick = { musicMode = "browse" }) { Text("‹", color = Color.White, fontSize = 32.sp) }
                          AppLogo(
                              modifier = Modifier
                                  .size(42.dp)
                                  .padding(horizontal = 3.dp)
                          )
                          Text("NOW PLAYING", color = Color.White, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                          Box {
                              TextButton(
                                  onClick = { showPlayerMenu = !showPlayerMenu },
                                  contentPadding = PaddingValues(0.dp)
                              ) {
                                  Text("⋮", color = Color.White, fontSize = 26.sp)
                              }
                              DropdownMenu(
                                  expanded = showPlayerMenu,
                                  onDismissRequest = { showPlayerMenu = false }
                              ) {
                                  DropdownMenuItem(
                                      text = {
                                          Text(
                                              if (likedSongItems.any { musicSongKey(it) == musicSongKey(selectedSong) }) {
                                                  "Remove from Liked Songs"
                                              } else {
                                                  "Add to Liked Songs"
                                              }
                                          )
                                      },
                                      onClick = {
                                          toggleLikedSong(selectedSong)
                                          showPlayerMenu = false
                                      }
                                  )
                                  DropdownMenuItem(
                                      text = { Text("Download Song") },
                                      onClick = {
                                          downloadSelectedSong()
                                          showPlayerMenu = false
                                      }
                                  )
                                  DropdownMenuItem(
                                      text = { Text("Open Music Library") },
                                      onClick = {
                                          libraryTab = "liked"
                                          musicMode = "library"
                                          showPlayerMenu = false
                                      }
                                  )
                              }
                          }
                      }
                      downloadStatus?.let { status ->
                          TextButton(
                              onClick = { downloadStatus = null },
                              modifier = Modifier.fillMaxWidth()
                          ) {
                              Text(status, color = Color(0xFF8CF5A7), fontSize = 12.sp)
                          }
                      }
                      Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                          Spacer(modifier = Modifier.height(18.dp))
                  selectedSong.imageUrl?.let { imageUrl ->
                      AsyncImage(model = imageUrl, contentDescription = selectedSong.title, contentScale = ContentScale.Crop, modifier = Modifier.size(if (LocalConfiguration.current.screenWidthDp < 500) 210.dp else 280.dp))
                  } ?: AppLogo(modifier = Modifier.size(if (LocalConfiguration.current.screenWidthDp < 500) 210.dp else 280.dp))
                          Spacer(modifier = Modifier.height(28.dp))
                          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                              Column(modifier = Modifier.weight(1f)) {
                                  Text(selectedSong.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                  Text(selectedSong.artist, color = Color(0xFFB8C7BC), fontSize = 15.sp)
                              }
                              TextButton(
                                  onClick = { toggleLikedSong(selectedSong) },
                                  contentPadding = PaddingValues(0.dp)
                              ) {
                                  Text(
                                      if (likedSongItems.any { musicSongKey(it) == musicSongKey(selectedSong) }) "♥" else "♡",
                                      color = if (likedSongItems.any { musicSongKey(it) == musicSongKey(selectedSong) }) {
                                          Color(0xFFFF2045)
                                      } else {
                                          Color(0xFFB8C7BC)
                                      },
                                      fontSize = 28.sp
                                  )
                              }
                          }
                          when {
                              isLoadingSong -> Text("Loading audio…", color = Color(0xFFB8C7BC), fontSize = 12.sp)
                              playbackError != null -> Text(playbackError.orEmpty(), color = Color(0xFFFFA6B2), fontSize = 12.sp)
                              playbackDurationMs > 0L && !isPlaying -> Text("Ready — tap Play to start audio", color = Color(0xFFB8C7BC), fontSize = 12.sp)
                          }
                          Spacer(modifier = Modifier.height(18.dp))
                          Slider(
                              value = playbackPositionMs.toFloat().coerceIn(
                                  0f,
                                  playbackDurationMs.coerceAtLeast(1L).toFloat()
                              ),
                              onValueChange = { newPosition ->
                                  if (playbackDurationMs > 0L) {
                                      isSeeking = true
                                      seekPositionMs = newPosition.toLong()
                                      playbackPositionMs = seekPositionMs
                                  }
                              },
                              onValueChangeFinished = {
                                  if (isSeeking && playbackDurationMs > 0L) {
                                      musicPlayer.seekTo(
                                          seekPositionMs.coerceIn(0L, playbackDurationMs)
                                      )
                                  }
                                  isSeeking = false
                              },
                              valueRange = 0f..playbackDurationMs.coerceAtLeast(1L).toFloat(),
                              enabled = playbackDurationMs > 0L && !isLoadingSong,
                              modifier = Modifier.fillMaxWidth(),
                              colors = androidx.compose.material3.SliderDefaults.colors(
                                  thumbColor = Color.White,
                                  activeTrackColor = Color.White,
                                  inactiveTrackColor = Color(0xFF91A197)
                              )
                          )
                          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                              Text(formatMusicTime(playbackPositionMs), color = Color(0xFFB8C7BC), fontSize = 12.sp)
                              Text(
                                  "-" + formatMusicTime((playbackDurationMs - playbackPositionMs).coerceAtLeast(0L)),
                                  color = Color(0xFFB8C7BC),
                                  fontSize = 12.sp
                              )
                          }
                          Spacer(modifier = Modifier.height(16.dp))
                          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                              TextButton(
                                  onClick = {
                                      shuffleEnabled = !shuffleEnabled
                                      musicPlayer.shuffleModeEnabled = shuffleEnabled
                                  }
                              ) {
                                  Text(
                                      "↝",
                                      color = if (shuffleEnabled) Color(0xFF8CF5A7) else Color.White,
                                      fontSize = 28.sp
                                  )
                              }
                              TextButton(
                                  onClick = { playAdjacentSong(-1) },
                                  enabled = !isLoadingSong
                              ) { Text("|‹", color = Color.White, fontSize = 25.sp) }
                              Button(
                                  onClick = { togglePlayback() },
                                  enabled = !isLoadingSong,
                                  modifier = Modifier.size(68.dp),
                                  shape = RoundedCornerShape(50.dp),
                                  contentPadding = PaddingValues(0.dp),
                                  colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                              ) { Text(if (isPlaying) "Ⅱ" else "▶", fontSize = 27.sp) }
                              TextButton(
                                  onClick = { playAdjacentSong(1) },
                                  enabled = !isLoadingSong
                              ) { Text("›|", color = Color.White, fontSize = 25.sp) }
                              TextButton(
                                  onClick = {
                                      repeatMode = when (repeatMode) {
                                          Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                          Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                          else -> Player.REPEAT_MODE_OFF
                                      }
                                      // Related-song sequencing is handled in onPlaybackStateChanged.
                                      // Keep ExoPlayer's own repeat mode off so it cannot repeat a
                                      // quality fallback item instead of advancing the song queue.
                                      musicPlayer.repeatMode = Player.REPEAT_MODE_OFF
                                  }
                              ) {
                                  Text(
                                      if (repeatMode == Player.REPEAT_MODE_ONE) "1↻" else "⊖",
                                      color = if (repeatMode == Player.REPEAT_MODE_OFF) Color.White else Color(0xFF8CF5A7),
                                      fontSize = 26.sp
                                  )
                              }
                          }
                          playbackError?.let { error ->
                              Card(
                                  modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                  colors = androidx.compose.material3.CardDefaults.cardColors(
                                      containerColor = Color(0xFF3A2026)
                                  )
                              ) {
                                  Row(
                                      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                      verticalAlignment = Alignment.CenterVertically
                                  ) {
                                      Text(
                                          error,
                                          color = Color(0xFFFFC9CF),
                                          fontSize = 12.sp,
                                          modifier = Modifier.weight(1f)
                                      )
                                      TextButton(
                                          onClick = { openSong(selectedSong.copy(streamUrl = null)) },
                                          enabled = !isLoadingSong
                                      ) { Text("Retry", color = Color.White) }
                                  }
                              }
                          }
                          Spacer(modifier = Modifier.height(18.dp))
                          TextButton(
                              onClick = { lyricsVisible = !lyricsVisible },
                              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                          ) {
                              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                  Text(
                                      if (lyricsVisible) "HIDE LYRICS" else "LYRICS",
                                      color = Color.White,
                                      fontWeight = FontWeight.Bold,
                                      letterSpacing = 1.sp
                                  )
                                  Text(if (lyricsVisible) "⌃" else "⌄", color = Color.White, fontSize = 24.sp)
                              }
                          }
                          if (lyricsVisible) {
                              Card(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                                  Column(modifier = Modifier.padding(16.dp)) {
                                      Text(selectedSong.title, color = Color.White, fontWeight = FontWeight.Bold)
                                      Spacer(modifier = Modifier.height(8.dp))
                                      if (lyricsLoading) {
                                           CircularProgressIndicator(color = Color(0xFF50E879), modifier = Modifier.size(28.dp))
                                       } else if (parsedLyrics.isEmpty()) {
                                           Text("Lyrics were not found for this song.", color = Color(0xFFB8C7BC), fontSize = 14.sp)
                                       } else {
                                           LazyColumn(
                                               state = lyricsListState,
                                               modifier = Modifier
                                                   .fillMaxWidth()
                                                   .height(360.dp),
                                               verticalArrangement = Arrangement.spacedBy(2.dp),
                                               contentPadding = PaddingValues(vertical = 4.dp)
                                           ) {
                                               itemsIndexed(
                                                   parsedLyrics,
                                                   key = { index, line ->
                                                       "${line.startTimeMs ?: -1L}:$index:${line.text}"
                                                   }
                                               ) { index, line ->
                                                   val isActiveLine = syncedLyrics && index == activeLyricIndex
                                                   Text(
                                                       text = line.text,
                                                       color = if (isActiveLine) Color.White else Color(0xFFB8C7BC),
                                                       fontSize = if (isActiveLine) 16.sp else 14.sp,
                                                       fontWeight = if (isActiveLine) FontWeight.Bold else FontWeight.Normal,
                                                       modifier = Modifier
                                                           .fillMaxWidth()
                                                           .background(
                                                               if (isActiveLine) Color(0xFF1F6B42) else Color.Transparent
                                                           )
                                                           .padding(horizontal = 10.dp, vertical = 6.dp)
                                                   )
                                               }
                                           }
                                       }
                                  }
                              }
                          }
                      }
                      Row(modifier = Modifier.fillMaxWidth().background(Color(0xFF123A23)).padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                          TextButton(onClick = { musicWebView?.stopLoading(); musicMode = "browse" }) { Text("⌕  Browse", color = Color(0xFF8CF5A7), fontSize = 12.sp) }
                          TextButton(onClick = { libraryTab = "liked"; musicMode = "library" }) { Text("♥  Library", color = Color(0xFFBDBDBD), fontSize = 12.sp) }
                          TextButton(onClick = { closeMusicBrowser() }) { Text("‹  Media", color = Color(0xFFBDBDBD), fontSize = 12.sp) }
                      }
                  }
              }

              "library" -> {
                  val librarySongs = if (libraryTab == "liked") likedSongItems else downloadedSongs
                  Column(modifier = Modifier.fillMaxSize().background(Color(0xFF080808))) {
                      Row(
                          modifier = Modifier
                              .fillMaxWidth()
                              .background(Color(0xFF101010))
                              .padding(horizontal = 8.dp, vertical = 6.dp),
                          verticalAlignment = Alignment.CenterVertically
                      ) {
                          TextButton(onClick = { musicMode = "browse" }) {
                              Text("‹", color = Color.White, fontSize = 30.sp)
                          }
                          Text(
                              "Music Library",
                              color = Color.White,
                              fontSize = 20.sp,
                              fontWeight = FontWeight.Bold,
                              modifier = Modifier.weight(1f)
                          )
                      }
                      Row(
                          modifier = Modifier
                              .fillMaxWidth()
                              .padding(horizontal = 12.dp, vertical = 8.dp),
                          horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                          TextButton(
                              onClick = { libraryTab = "liked" },
                              modifier = Modifier.border(
                                  1.dp,
                                  if (libraryTab == "liked") Color(0xFF8CF5A7) else Color(0xFF3B5B48),
                                  RoundedCornerShape(16.dp)
                              )
                          ) {
                              Text("♥ Liked Songs", color = Color(0xFF8CF5A7), fontSize = 12.sp)
                          }
                          TextButton(
                              onClick = { libraryTab = "downloads" },
                              modifier = Modifier.border(
                                  1.dp,
                                  if (libraryTab == "downloads") Color(0xFF8CF5A7) else Color(0xFF3B5B48),
                                  RoundedCornerShape(16.dp)
                              )
                          ) {
                              Text("↓ Downloads", color = Color(0xFF8CF5A7), fontSize = 12.sp)
                          }
                      }
                      if (librarySongs.isEmpty()) {
                          Box(
                              modifier = Modifier.fillMaxWidth().weight(1f),
                              contentAlignment = Alignment.Center
                          ) {
                              Text(
                                  if (libraryTab == "liked") {
                                      "No liked songs yet. Use ♥ or the ⋮ menu while playing."
                                  } else {
                                      "No downloaded songs yet. Use the ⋮ menu while playing."
                                  },
                                  color = Color(0xFFB4D6B8),
                                  modifier = Modifier.padding(24.dp)
                              )
                          }
                      } else {
                          LazyColumn(
                              modifier = Modifier.fillMaxWidth().weight(1f),
                              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                          ) {
                              items(
                                  librarySongs,
                                  key = { musicSongKey(it) }
                              ) { song ->
                                  Row(
                                      modifier = Modifier
                                          .fillMaxWidth()
                                          .clickable { openSong(song) }
                                          .padding(vertical = 8.dp),
                                      verticalAlignment = Alignment.CenterVertically
                                  ) {
                                      song.imageUrl?.let { imageUrl ->
                                          AsyncImage(
                                              model = imageUrl,
                                              contentDescription = song.title,
                                              contentScale = ContentScale.Crop,
                                              modifier = Modifier.size(54.dp)
                                          )
                                      } ?: AppLogo(modifier = Modifier.size(54.dp))
                                      Column(
                                          modifier = Modifier
                                              .weight(1f)
                                              .padding(start = 12.dp)
                                      ) {
                                          Text(song.title, color = Color.White, fontSize = 15.sp, maxLines = 1)
                                          Text(song.artist, color = Color(0xFFB4D6B8), fontSize = 12.sp, maxLines = 1)
                                      }
                                      Text("▶", color = Color(0xFF50E879), fontSize = 18.sp)
                                  }
                              }
                          }
                      }
                      Row(
                          modifier = Modifier
                              .fillMaxWidth()
                              .background(Color(0xFF123A23))
                              .padding(vertical = 5.dp),
                          horizontalArrangement = Arrangement.SpaceEvenly
                      ) {
                          TextButton(onClick = { musicMode = "browse" }) {
                              Text("⌕  Browse", color = Color(0xFF8CF5A7), fontSize = 12.sp)
                          }
                          TextButton(onClick = { closeMusicBrowser() }) {
                              Text("‹  Media", color = Color(0xFFBDBDBD), fontSize = 12.sp)
                          }
                      }
                  }
              }

              "browse" -> {
                  Column(modifier = Modifier.fillMaxSize().background(Color(0xFF080808))) {
                      Row(modifier = Modifier.fillMaxWidth().background(Color(0xFF101010)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                          TextButton(onClick = { closeMusicBrowser() }) { Text("‹", color = Color.White, fontSize = 30.sp) }
                          AppLogo(modifier = Modifier.size(32.dp))
                          Text("Browse Music", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 10.dp))
                           TextButton(onClick = { musicTab = "search" }) {
                               Text("Search All Songs", color = Color(0xFF8CF5A7), fontSize = 11.sp)
                          }
                      }
                      if (musicTab == "search") {
                       LaunchedEffect(Unit) {
                           delay(150)
                           runCatching { browseSearchFocusRequester.requestFocus() }
                       }
                       OutlinedTextField(
                           value = browseSearchQuery,
                           onValueChange = {
                               browseSearchQuery = it
                               if (it.isBlank()) {
                                   browseSearchSubmitted = false
                                   browseSearchResults = emptyList()
                                   browseSearchMessage = null
                               }
                           },
                           placeholder = { Text("മലയാള ഗാനങ്ങൾ ഇവിടെ ചർച്ച ചെയ്യുക") },
                           singleLine = true,
                           modifier = Modifier
                               .fillMaxWidth()
                               .padding(horizontal = 12.dp, vertical = 8.dp)
                               .focusRequester(browseSearchFocusRequester),
                           keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                           keyboardActions = KeyboardActions(onSearch = { searchAllSongs() }),
                           trailingIcon = {
                               TextButton(
                                   onClick = { searchAllSongs() },
                                   enabled = browseSearchQuery.isNotBlank()
                               ) {
                                   Text("Search", color = Color(0xFF8CF5A7))
                               }
                           }
                       )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Malayalam" to "malayalam",
                                "Tamil" to "tamil",
                                "Hindi" to "hindi",
                                "English" to "english"
                            ).forEach { (label, language) ->
                                TextButton(
                                    onClick = { searchAllSongs(label, language) },
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                    modifier = Modifier.border(
                                        1.dp,
                                        Color(0xFF2B8F68),
                                        RoundedCornerShape(16.dp)
                                    )
                                ) {
                                    Text(label, color = Color(0xFF8CF5A7), fontSize = 11.sp)
                                }
                            }
                        }
                      }
                       if (musicTab == "home") {
                           MusicHomeContent(
                               speedSongs = homeSpeedSongs,
                               suggestedSongs = homeSuggestedSongs,
                               sections = homeSections,
                               artists = homeArtists,
                               loading = homeLoading,
                               menuSongKey = homeMenuSongKey,
                               songKey = { musicSongKey(it) },
                               isLiked = { song -> likedSongItems.any { musicSongKey(it) == musicSongKey(song) } },
                               onMenuChange = { homeMenuSongKey = it },
                               onPlay = { song, list ->
                                   musicQueue = list
                                   openSong(song)
                               },
                               onToggleLike = { toggleLikedSong(it) },
                               onShowMore = { section ->
                                   browseSearchQuery = section.query
                                   searchAllSongs(section.query)
                               },
                               onArtistClick = { artist -> openSong(artist) },
                               onShowAllArtists = { musicTab = "artists" },
                               onRetry = { homeLoadAttempt += 1 },
                               modifier = Modifier.fillMaxWidth().weight(1f)
                           )
                       } else if (musicTab == "artists") {
                           MusicArtistsContent(
                               artists = homeArtists,
                               onArtistClick = { artist -> openSong(artist) },
                               modifier = Modifier.fillMaxWidth().weight(1f)
                           )
                       } else if (browseSearchSubmitted) {
                           if (browseSearchLoading) {
                               Box(
                                   modifier = Modifier.fillMaxWidth().weight(1f),
                                   contentAlignment = Alignment.Center
                               ) {
                                   CircularProgressIndicator(color = Color(0xFF50E879))
                               }
                           } else if (browseSearchResults.isEmpty()) {
                               Box(
                                   modifier = Modifier.fillMaxWidth().weight(1f),
                                   contentAlignment = Alignment.Center
                               ) {
                                   Text(
                                       browseSearchMessage ?: "No music found.",
                                       color = Color(0xFFB4D6B8),
                                       modifier = Modifier.padding(24.dp)
                                   )
                               }
                           } else {
                               LazyColumn(
                                   modifier = Modifier.fillMaxWidth().weight(1f),
                                   contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                               ) {
                                    items(
                                        browseSearchResults,
                                        key = { musicSongKey(it) }
                                    ) { song ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { openSong(song) }
                                                .padding(vertical = 8.dp),
                                           verticalAlignment = Alignment.CenterVertically
                                       ) {
                                           song.imageUrl?.let { imageUrl ->
                                               AsyncImage(
                                                   model = imageUrl,
                                                   contentDescription = song.title,
                                                   contentScale = ContentScale.Crop,
                                                   modifier = Modifier.size(54.dp)
                                               )
                                           } ?: AppLogo(modifier = Modifier.size(54.dp))
                                           Column(
                                               modifier = Modifier
                                                   .weight(1f)
                                                   .padding(start = 12.dp)
                                           ) {
                                               Text(song.title, color = Color.White, fontSize = 15.sp, maxLines = 1)
                                               Text(song.artist, color = Color(0xFFB4D6B8), fontSize = 12.sp, maxLines = 1)
                                                Text(
                                                    song.description ?: buildString {
                                                        append(song.resultType.uppercase())
                                                        song.language?.takeIf { it.isNotBlank() }?.let {
                                                            append(" · ")
                                                            append(it.uppercase())
                                                        }
                                                    },
                                                    color = Color(0xFF6FD995),
                                                    fontSize = 10.sp,
                                                    maxLines = 1
                                                )
                                           }
                                           Text(if (song.resultType == "song") "▶" else "•", color = Color(0xFF50E879), fontSize = 18.sp)
                                       }
                                   }
                               }
                           }
                       } else if (musicTab == "search") {
                           Box(
                               modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                               contentAlignment = Alignment.Center
                           ) {
                               Text("Type a song, album, or artist name and tap Search.", color = Color(0xFFB4D6B8))
                           }
                       } else if (musicRendererGone) {
                           Column(
                               modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                               verticalArrangement = Arrangement.Center,
                               horizontalAlignment = Alignment.CenterHorizontally
                           ) {
                               Text("The music page stopped loading.", color = Color.White)
                               Spacer(modifier = Modifier.height(6.dp))
                               Text("You can still search songs above, or try loading the page again.", color = Color(0xFFB4D6B8), fontSize = 12.sp)
                               Spacer(modifier = Modifier.height(12.dp))
                               Button(onClick = { musicRendererGone = false }) { Text("Retry") }
                           }
                       } else {
                           AndroidView(
                               factory = { viewContext ->
                                   WebView(viewContext).apply {
                                       setBackgroundColor(android.graphics.Color.rgb(8, 8, 8))
                                       settings.javaScriptEnabled = true
                                       settings.domStorageEnabled = true
                                       settings.javaScriptCanOpenWindowsAutomatically = false
                                       settings.setSupportMultipleWindows(false)
                                       settings.mediaPlaybackRequiresUserGesture = false
                                       settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                       settings.allowContentAccess = true
                                       settings.allowFileAccess = true
                                       webChromeClient = WebChromeClient()
                                       webViewClient = object : WebViewClient() {
                                           // shouldInterceptRequest runs on a background thread, where
                                           // WebView.getUrl() is not allowed (it crashes on Android 16).
                                           @Volatile private var currentPageUrl: String = MUSIC_SITE_URL
                                           override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                               if (isBlockedAdRequest(url) || isSuspiciousAdLandingUrl(url) || isExplicitAdultDestination(url)) {
                                                   val previousSafeUrl = currentPageUrl
                                                   view.stopLoading()
                                                   if (previousSafeUrl.isNotBlank() && previousSafeUrl != url) view.loadUrl(previousSafeUrl)
                                                   else view.loadUrl("about:blank")
                                                   return
                                               }
                                               currentPageUrl = url
                                               super.onPageStarted(view, url, favicon)
                                           }
                                           override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                                               if (!isBlockedAdRequest(url) && !isSuspiciousAdLandingUrl(url) && !isExplicitAdultDestination(url)) currentPageUrl = url
                                               super.doUpdateVisitedHistory(view, url, isReload)
                                           }
                                           override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                                               // Without this, Android closes the whole app when the page's renderer stops.
                                               recordWebViewRendererGone("Music", view.url, detail)
                                               (view.parent as? android.view.ViewGroup)?.removeView(view)
                                               view.destroy()
                                               if (musicWebView === view) musicWebView = null
                                               musicRendererGone = true
                                               return true
                                           }
                                           override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                               val url = request.url.toString()
                                               if (isBlockedAdRequest(url) || isSuspiciousAdLandingUrl(url) || isExplicitAdultDestination(url)) return true
                                               val scheme = request.url.scheme.orEmpty().lowercase()
                                               return scheme != "http" && scheme != "https"
                                           }
                                           @Suppress("DEPRECATION")
                                           override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                                               if (isBlockedAdRequest(url) || isSuspiciousAdLandingUrl(url) || isExplicitAdultDestination(url)) return true
                                               val scheme = Uri.parse(url).scheme.orEmpty().lowercase()
                                               return scheme != "http" && scheme != "https"
                                           }
                                           override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                                               if (isBlockedAdRequest(request.url.toString()) || isSuspiciousAdLandingUrl(request.url.toString()) || isExplicitAdultDestination(request.url.toString())) {
                                                    return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
                                                }
                                               return super.shouldInterceptRequest(view, request)
                                           }
                                           @Suppress("DEPRECATION")
                                           override fun shouldInterceptRequest(view: WebView, url: String): WebResourceResponse? {
                                               if (isBlockedAdRequest(url) || isSuspiciousAdLandingUrl(url) || isExplicitAdultDestination(url)) return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
                                               return super.shouldInterceptRequest(view, url)
                                           }
                                           override fun onPageFinished(view: WebView, url: String) {
                                               if (!isAutoEmbedUrl(url)) {
                                                    view.evaluateJavascript(AD_CLEANUP_HOOK, null)
                                                }
                                 if (isMalluMvPage(url)) view.evaluateJavascript(K_UNIVERSE_BRANDING_HOOK, null)
                                 if (isAutoEmbedUrl(url)) {
                                     view.evaluateJavascript(AUTOEMBED_START_WATCHING_HOOK, null)
                                      view.evaluateJavascript(K_UNIVERSE_BRANDING_HOOK, null)
                                 }
                                 view.evaluateJavascript("(function(){ if (window.__kteleWindowOpenHook) return; window.__kteleWindowOpenHook = true; window.open = function(url){ if (url) window.location.href = url; return window; }; })();", null)
                                               view.evaluateJavascript(MUSIC_BRANDING_HOOK, null)
                                           }
                                       }
                                       loadUrl(MUSIC_SITE_URL)
                                       musicWebView = this
                                   }
                               },
                               modifier = Modifier.fillMaxWidth().weight(1f)
                           )
                       }
                      Row(modifier = Modifier.fillMaxWidth().background(Color(0xFF123A23)).padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                         TextButton(onClick = { musicTab = "home" }) { Text("⌂  Home", color = if (musicTab == "home") Color.White else Color(0xFF8CF5A7), fontSize = 12.sp) }
                         TextButton(onClick = { musicTab = "search" }) { Text("⌕  Search", color = if (musicTab == "search") Color.White else Color(0xFF8CF5A7), fontSize = 12.sp) }
                         TextButton(onClick = { musicTab = "artists" }) { Text("♬  Artists", color = if (musicTab == "artists") Color.White else Color(0xFF8CF5A7), fontSize = 12.sp) }
                         TextButton(onClick = { libraryTab = "liked"; musicMode = "library" }) { Text("♥  Library", color = Color(0xFF8CF5A7), fontSize = 12.sp) }
                          TextButton(onClick = { closeMusicBrowser() }) { Text("‹  Media", color = Color(0xFFBDBDBD), fontSize = 12.sp) }
                      }
                  }
              }

               else -> {
                   // The Liked Songs library page was removed.
               }
          }
      }
        private fun openMovieSite(url: String) {
            openInAppBrowser(url)
        }

    @Composable
    private fun HomeScreen() {
        val openMenu: () -> Unit = {
            homeOpen = false
            menuOpen = true
        }

        LaunchedEffect(Unit) {
            delay(1400)
            openMenu()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { openMenu() }
                .focusable(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ktele_player_logo),
                contentDescription = "K- Univese logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(220.dp)
            )
        }
    }

    @Composable
    private fun MainMenuScreen() {
        val context = LocalContext.current
        val ui = rememberUiMetrics()
        val firstFocusRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) {
            if (isTelevisionDevice(context)) {
                delay(100)
                runCatching { firstFocusRequester.requestFocus() }
            }
        }

        BackHandler {
            menuOpen = false
            homeOpen = true
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ui.screenPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            AdaptiveLogo(Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(20.dp))

            MediaPlayButton(
                modifier = Modifier.focusRequester(firstFocusRequester),
                onClick = {
                    menuOpen = false
                    mediaHubOpen = true
                }
            )


        }
    }

    @Composable
    private fun StarmaxBotSearchScreen() {
        val ui = rememberUiMetrics()
        BackHandler {
            telegramBotSearchOpen = false
        }
        Column(modifier = Modifier.fillMaxSize().padding(ui.screenPadding)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { telegramBotSearchOpen = false }) { Text("Back") }
                Text(starmaxBotTitle, style = MaterialTheme.typography.titleLarge)
            }
            Text("Search Telegram videos with @starmax2bot", color = Color(0xFFB9C2D0))
            Spacer(modifier = Modifier.height(12.dp))
            if (!starmaxBotStarted) {
                Text("Start the bot once before searching. This sends /start to @starmax2bot.", color = Color(0xFFB9C2D0))
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { sendStarmaxBotMessage("/start") }, enabled = starmaxBotChatId != null && !starmaxBotBusy) {
                    Text(if (starmaxBotBusy) "Connecting..." else "Start StarMax Bot")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = starmaxBotSearchQuery,
                onValueChange = { starmaxBotSearchQuery = it },
                label = { Text("Movie title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val query = starmaxBotSearchQuery.trim()
                    if (query.isNotEmpty()) {
                        starmaxBotMessages = emptyList()
                        starmaxBotMessageLabels.clear()
                        starmaxBotVideos = emptyList()
                        starmaxBotActions = emptyList()
                        starmaxBotSearchQuery = ""
                        sendStarmaxBotMessage(query)
                    }
                },
                enabled = starmaxBotStarted && !starmaxBotBusy && starmaxBotSearchQuery.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (starmaxBotBusy) "Searching..." else "Search") }
            if (temporaryChannelStatus.isNotBlank()) Text(temporaryChannelStatus, color = Color(0xFF00C8E8))
            if (starmaxBotError.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(starmaxBotError, color = Color(0xFFFF9BA9))
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(starmaxBotMessages) { result ->
                    Text(result, modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp))
                }
                items(starmaxBotActions) { action ->
                    OutlinedButton(onClick = { clickTelegramBotAction(action, starmaxBotChatId, false) }, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) { Text(action.title) }
                }
                items(starmaxBotVideos) { video ->
                    OutlinedButton(
                        onClick = { forwardBotVideoToSavedMessages(starmaxBotChatId, video) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(video.title)
                            Text(video.info, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB9C2D0))
                            Text("Tap to forward to Saved Messages", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00C8E8))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun MagicMoviesBotSearchScreen() {
        val ui = rememberUiMetrics()
        BackHandler { magicMoviesBotSearchOpen = false }
        Column(modifier = Modifier.fillMaxSize().padding(ui.screenPadding)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { magicMoviesBotSearchOpen = false }) { Text("Back") }
                Text(magicMoviesBotTitle, style = MaterialTheme.typography.titleLarge)
            }
            Text("Search Telegram videos with @MagicMovies1Bot", color = Color(0xFFB9C2D0))
            Spacer(modifier = Modifier.height(12.dp))
            if (!magicMoviesBotStarted) {
                Text("Start the bot once before searching. This sends /start to @MagicMovies1Bot.", color = Color(0xFFB9C2D0))
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { sendMagicMoviesBotMessage("/start") }, enabled = magicMoviesBotChatId != null && !magicMoviesBotBusy) {
                    Text(if (magicMoviesBotBusy) "Connecting..." else "Start MagicMovies Bot")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = magicMoviesBotSearchQuery, onValueChange = { magicMoviesBotSearchQuery = it }, label = { Text("Movie title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = {
                val query = magicMoviesBotSearchQuery.trim()
                if (query.isNotEmpty()) {
                    magicMoviesBotMessages = emptyList()
                    magicMoviesBotMessageLabels.clear()
                    magicMoviesBotVideos = emptyList()
                    magicMoviesBotActions = emptyList()
                    magicMoviesBotSearchQuery = ""
                    sendMagicMoviesBotMessage(query)
                }
            }, enabled = magicMoviesBotStarted && !magicMoviesBotBusy && magicMoviesBotSearchQuery.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(if (magicMoviesBotBusy) "Searching..." else "Search")
            }
            if (temporaryChannelStatus.isNotBlank()) Text(temporaryChannelStatus, color = Color(0xFF00C8E8))
            if (magicMoviesBotError.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(magicMoviesBotError, color = Color(0xFFFF9BA9))
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(magicMoviesBotMessages) { result -> Text(result, modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) }
                items(magicMoviesBotActions) { action ->
                    OutlinedButton(onClick = { clickTelegramBotAction(action, magicMoviesBotChatId, true) }, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) { Text(action.title) }
                }
                items(magicMoviesBotVideos) { video ->
                    OutlinedButton(
                        onClick = { forwardBotVideoToSavedMessages(magicMoviesBotChatId, video) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(video.title)
                            Text(video.info, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB9C2D0))
                            Text("Tap to forward to Saved Messages", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00C8E8))
                        }
                    }
                }
            }
        }
    }
    @Composable
    private fun TelegramLoginScreen() {
        val ui = rememberUiMetrics()

        BackHandler {
            telegramLoginOpen = false
            menuOpen = true
        }

        LaunchedEffect(stage) {
            if (stage == "ready") {
                telegramLoginOpen = false
                mediaHubOpen = false
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (stage == "ready") Modifier
                    else Modifier.verticalScroll(rememberScrollState())
                )
                .padding(ui.screenPadding),
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ktele_player_logo),
                contentDescription = "K- Univese logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(ui.logoSize)
                    .align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Telegram Login",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (stage == "starting") {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text("Starting Telegram...")
            } else if (stage == "error") {
                Text(message.ifBlank { "Something went wrong" })
            } else {
                val label = when (stage) {
                    "phone" -> "Phone number (with country code, e.g. +91...)"
                    "code" -> "Login code from Telegram"
                    else -> "Two-step verification password"
                }

                OutlinedTextField(
                    value = authInput,
                    onValueChange = { authInput = it },
                    label = { Text(label) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = when (stage) {
                        "phone" -> "രാജ്യകോഡോടുകൂടിയ ഫോൺ നമ്പർ നൽകുക."
                        "code" -> "Telegram-ൽ ലഭിച്ച ഏറ്റവും പുതിയ സ്ഥിരീകരണ കോഡ് മാത്രം നൽകുക. ഫോൺ നമ്പർ ഇവിടെ നൽകേണ്ടതില്ല."
                        "password" -> "Telegram-ന്റെ Two-Step Verification പാസ്‌വേഡ് നൽകുക."
                        else -> "ടെലിഗ്രാം വീഡിയോസ് കാണുന്നതിനായി ലോഗിൻ ചെയ്യുക"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB9C2D0)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { submit(authInput) },
                    enabled = !authRequestInFlight
                ) {
                    Text(if (authRequestInFlight) "Please wait..." else "Next")
                }
            }

            if (message.isNotEmpty() && stage != "error") {
                Spacer(modifier = Modifier.height(16.dp))
                Text(message)
            }
        }
    }

    @Composable
    private fun MediaHubScreen() {
        val ui = rememberUiMetrics()

        BackHandler {
            mediaHubOpen = false
            menuOpen = true
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ui.screenPadding),
            verticalArrangement = Arrangement.Top
        ) {
            AdaptiveLogo(Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Media", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Choose how you want to browse",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB9C2D0)
                    )
                    Text(
                        "Version " + BuildConfig.VERSION_NAME,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF13CFF0)
                    )
                }
                TextButton(onClick = {
                    mediaHubOpen = false
                    menuOpen = true
                }) {
                    Text("Back")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Card(modifier = Modifier.fillMaxWidth().clickable { openMediaDestination("iptv") }) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("IPTV", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Use the native IPTV player with your own playlist.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            openMediaDestination("iptv")
                        }
                    ) {
                        Text("Open IPTV")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth().clickable { openMusicInAppBrowser() }) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("Music", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Listen to music online.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = { openMusicInAppBrowser() }) {
                        Text("Open Music")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openStremioCatalog() }
            ) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("Torrent Live Movies & Series", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Browse Nuvio catalogs and play Torrentio streams with Magnet Player.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { openStremioCatalog() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Browse Movies & Series")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth().clickable { openMediaDestination("radio") }) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("Radio", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "മലയാളം, തമിഴ് FM സ്റ്റേഷനുകൾ ഒരൊറ്റ Radio ഭാഗത്ത് കേൾക്കാം.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = { openMediaDestination("radio") }) {
                        Text("Open Radio")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth().clickable { openMediaDestination("telegram") }) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("Telegram Videos", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Login to watch your Telegram videos.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            openMediaDestination("telegram")
                        }, modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Telegram Login")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "ലോഗിൻ ചെയ്ത് ബോട്ടുകളിൽ Start അമർത്തി സിനിമയുടെ പേര് സെർച്ച് ചെയ്യുക.\n\nഅതിനു ശേഷം Saved Messages-ലേക്ക് ഫോർവേഡ് ചെയ്ത് പ്ലേ ചെയ്താൽ വീഡിയോ കാണാം.",
                        color = Color(0xFFB9C2D0),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth().clickable { openTorrentHub() }) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("K-torr", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Open a magnet link or .torrent URL with the built-in player.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { openTorrentHub() }
                    ) {
                        Text("Open K-torr")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth().clickable { openBrowserHome() }) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("Torrent Video Browser", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Open torrent video websites or search the web inside the app.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { openBrowserHome() }
                    ) {
                        Text("Torrent Video Browser")
                    }
                }
            }
        }
    }

    @Composable
    private fun KtorrScreen() {
        val ui = rememberUiMetrics()
        var sourceInput by remember { mutableStateOf("") }
        var inputError by remember { mutableStateOf("") }

        BackHandler(enabled = torrentSourceUrl == null) {
            torrentHubOpen = false
            mediaHubOpen = true
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ui.screenPadding),
            verticalArrangement = Arrangement.Top
        ) {
            AdaptiveLogo(Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("K-torr", style = MaterialTheme.typography.headlineMedium)
                    Text("Play a magnet link or .torrent URL", color = Color(0xFFB9C2D0))
                }
                TextButton(onClick = {
                    torrentHubOpen = false
                    mediaHubOpen = true
                }) {
                    Text("Back")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(ui.cardPadding)) {
                    Text("Add a source", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Enter a magnet link or direct .torrent URL that you have permission to access.",
                        color = Color(0xFFB9C2D0)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = sourceInput,
                        onValueChange = { sourceInput = it; inputError = "" },
                        label = { Text("Magnet link or .torrent URL") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                    if (inputError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(inputError, color = Color(0xFFFF6B84))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val source = normalizeTorrentSource(sourceInput)
                            if (source == null) {
                                inputError = "Enter a valid magnet link or .torrent URL."
                            } else {
                                inputError = ""
                                showTorrentSource(source, assumeTorrent = true)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Continue")
                    }
                }
            }
        }
    }

    @Composable
    private fun BrowserScreen() {
        val browserContext = LocalContext.current
        val bookmarkPreferences = remember(browserContext) {
            browserContext.getSharedPreferences("browser_bookmarks", Context.MODE_PRIVATE)
        }
        val defaultMovieForumBookmark = "https://www.1tamilmv.fr/index.php?/forums/forum/36-web-hd-itunes-hd-bluray/"
        val defaultTamilMvHomeBookmark = "https://www.1tamilmv.fr/"
        val defaultVideoSiteBookmark = "https://www.5movierulz.mortgage/"
        val kStreamCatalogLinks = listOf(
            "Trending Movies" to "trending-movies",
            "Trending Series" to "trending-series",
            "Popular Movies" to "popular-movies",
            "Popular Series" to "popular-series",
            "Netflix Movies" to "netflix-movies",
            "Netflix Series" to "netflix-series"
        )
        val movieSiteLinks = listOf(
            "Malayalam Movies" to "https://mallumv.study/malayalam-",
            "Malayalam 2026" to "https://mallumv.study/Malayalam-2026-movies.xhtml",
            "Tamil Movies" to "https://mallumv.study/tamil-",
            "Hindi Movies" to "https://mallumv.study/hindi-",
            "English Movies" to "https://mallumv.study/english-",
            "Telugu Movies" to "https://mallumv.study/telugu-",
            "Kannada Movies" to "https://mallumv.study/kannada-"
        )
        val languageCategoryLinks = listOf(
            "Tamil" to "https://mallumv.study/Tamil-2026-movies.xhtml",
            "Telugu" to "https://mallumv.study/telugu-",
            "Hindi" to "https://mallumv.study/Hindi-2026-movies.xhtml",
            "Malayalam" to "https://mallumv.study/Malayalam-2026-movies.xhtml",
            "Kannada" to "https://mallumv.study/kannada-",
            "English" to "https://mallumv.study/English-2026-movies.xhtml"
        )
        val initialUrl = selectedBrowserUrl ?: "https://www.google.com"

        fun isTamilMvPage(rawUrl: String): Boolean {
            val host = runCatching { Uri.parse(rawUrl).host?.lowercase().orEmpty() }.getOrDefault("")
            return host.split(".").any { it.contains("1tamilmv") }
        }

        fun isMovieRulzPage(rawUrl: String): Boolean {
            val host = runCatching { Uri.parse(rawUrl).host?.lowercase().orEmpty() }.getOrDefault("")
            return host.contains("movierulz")
        }

        fun isMediaOnlySitePage(rawUrl: String): Boolean = isTamilMvPage(rawUrl) || isMovieRulzPage(rawUrl) || isMalluMvPage(rawUrl)
        fun dynamicSiteKey(rawUrl: String): String? = when {
            isMovieRulzPage(rawUrl) -> "movierulz"
            isTamilMvPage(rawUrl) -> "tamilmv"
            isMalluMvPage(rawUrl) -> "mallumv"
            else -> null
        }

        fun siteHostMatches(host: String, key: String): Boolean = when (key) {
            "movierulz" -> host.contains("movierulz")
            "tamilmv" -> host.contains("1tamilmv")
            "mallumv" -> host.contains("mallumv")
            else -> false
        }

        fun resolveDynamicSiteUrl(rawUrl: String): String {
            val key = dynamicSiteKey(rawUrl) ?: return rawUrl
            val savedHost = bookmarkPreferences.getString("dynamic_site_host_$key", null)?.trim()?.lowercase().orEmpty()
            if (savedHost.isBlank() || !siteHostMatches(savedHost, key)) return rawUrl
            val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return rawUrl
            if (uri.host?.equals(savedHost, ignoreCase = true) == true) return rawUrl
            return runCatching { uri.buildUpon().authority(savedHost).build().toString() }.getOrDefault(rawUrl)
        }

        fun rememberCanonicalSiteDomain(rawUrl: String) {
            val key = dynamicSiteKey(rawUrl) ?: return
            val host = runCatching { Uri.parse(rawUrl).host?.lowercase().orEmpty() }.getOrDefault("")
            if (host.isBlank() || !siteHostMatches(host, key)) return
            if (bookmarkPreferences.getString("dynamic_site_host_$key", null) != host) {
                bookmarkPreferences.edit().putString("dynamic_site_host_$key", host).apply()
            }
        }
        var urlText by remember(initialUrl) { mutableStateOf(resolveDynamicSiteUrl(initialUrl)) }
        var searchQuery by remember { mutableStateOf("") }
        var directMediaUrl by remember { mutableStateOf("") }
        var directMediaMessage by remember { mutableStateOf("") }
        var trackedDirectDownloads by remember(browserContext) {
            mutableStateOf(loadCompletedDirectMediaDownloads(browserContext))
        }
        var browserView by remember { mutableStateOf<WebView?>(null) }
        var fastServerDirectPlayPending by remember { mutableStateOf(false) }
        val kUniverseLogoDataUrl = remember(browserContext) {
            runCatching {
                val bytes = browserContext.resources.openRawResource(R.drawable.k_universe_emblem).use { it.readBytes() }
                "data:image/png;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            }.getOrDefault("")
        }
        fun offerWebMediaActions(rawUrl: String, title: String, contentDisposition: String = "", mimeType: String = "", forcePlay: Boolean = false) {
            val error = directMediaPlayerUrlError(rawUrl)
            if (error != null) {
                Toast.makeText(browserContext, error, Toast.LENGTH_LONG).show()
                return
            }
            val guessedName = android.webkit.URLUtil.guessFileName(rawUrl, contentDisposition, mimeType)
            val shownTitle = title.takeIf { it.isNotBlank() && !it.equals("download", true) } ?: guessedName
            val qualityInfo = mediaQualityDescription("$shownTitle $contentDisposition $rawUrl", mimeType)
            val dialog = android.app.AlertDialog.Builder(browserContext)
                .setTitle(shownTitle)
                .setMessage(qualityInfo + "\n\nChoose Play or Download.")
                .setNegativeButton("Download") { _, _ ->
                    val id = enqueueWebMediaDownload(
                        browserContext, rawUrl, contentDisposition, mimeType,
                        browserView?.url.orEmpty(), browserView?.settings?.userAgentString.orEmpty()
                    )
                    if (id != null) {
                        rememberDirectMediaDownload(browserContext, id)
                        trackedDirectDownloads = loadCompletedDirectMediaDownloads(browserContext)
                        Toast.makeText(browserContext, "Download started.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(browserContext, "Could not start the download.", Toast.LENGTH_LONG).show()
                    }
                }
                .setNeutralButton("Cancel", null)
            if (forcePlay || isPlayableWebMedia(shownTitle, mimeType)) {
                dialog.setPositiveButton("Play in app") { _, _ ->
                    if (!openDirectMediaPlayer(browserContext, rawUrl, browserView?.url.orEmpty(), browserView?.settings?.userAgentString.orEmpty())) {
                        Toast.makeText(browserContext, "Could not open the in-app player.", Toast.LENGTH_LONG).show()
                    }
                }
            }
            dialog.show()
        }

        val localMediaPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri == null) {
                directMediaMessage = "No file selected."
            } else {
                val mimeType = browserContext.contentResolver.getType(uri) ?: "*/*"
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(viewIntent, "Open with")
                directMediaMessage = if (runCatching { browserContext.startActivity(chooser) }.isSuccess) {
                    "Opening selected file in an external app…"
                } else {
                    "No compatible external app was found. Install a media player and try again."
                }
            }
        }
        var pageError by remember(initialUrl) { mutableStateOf<String?>(null) }
        var pageLoading by remember(initialUrl) { mutableStateOf(true) }
        var browserStartUrl by remember(initialUrl) { mutableStateOf(resolveDynamicSiteUrl(initialUrl)) }
        var browserHome by remember(initialUrl) { mutableStateOf(selectedBrowserUrl == null) }

        var linksPhotosOnly by remember(initialUrl) { mutableStateOf(false) }
        var mediaOnlySiteSession by remember(initialUrl) { mutableStateOf(isMediaOnlySitePage(initialUrl)) }
        val mediaOnlySiteRequestMode = remember(initialUrl) { java.util.concurrent.atomic.AtomicBoolean(true) }
        val nativeBrowserTapAtMs = remember(initialUrl) { java.util.concurrent.atomic.AtomicLong(0L) }
        var mediaOnlySiteKind by remember(initialUrl) { mutableStateOf(when { isTamilMvPage(initialUrl) -> "tamil"; isMovieRulzPage(initialUrl) -> "movierulz"; else -> "" }) }
        var fullPageOverride by remember(initialUrl) { mutableStateOf(false) }

        fun applyLinksPhotosOnly(view: WebView) {
            // Preserve the full site DOM. Earlier versions removed text nodes and
            // unmatched links, which could leave an empty list when markup changed.
            val script = """
                (function() {
                    var style = document.getElementById("ktele-links-photos-style");
                    if (!style) {
                        style = document.createElement("style");
                        style.id = "ktele-links-photos-style";
                        (document.head || document.documentElement).appendChild(style);
                    }
                    style.textContent = "a[href]{text-decoration:underline!important} img{max-width:100%!important;height:auto!important;object-fit:contain!important} video,iframe{max-width:100%!important;height:auto!important} a[data-ktele-media-link='1']{display:inline-block!important;visibility:visible!important;opacity:1!important;font-weight:600!important}";
                    Array.from(document.querySelectorAll("a[href]")).forEach(function(anchor) {
                        var text = (anchor.innerText || anchor.textContent || "").toLowerCase();
                        var href = (anchor.getAttribute("href") || "").toLowerCase();
                        if (/magnet:|\.torrent|\b(download|watch|play|stream|video|web[\s.-]?dl|hdrip|bluray|1080p|720p|2160p)\b/i.test(text + " " + href)) {
                            anchor.setAttribute("data-ktele-media-link", "1");
                        }
                    });
                })();
            """.trimIndent()
            view.evaluateJavascript(script, null)
        }

        var bookmarks by remember(bookmarkPreferences) {
            mutableStateOf(
                bookmarkPreferences.getStringSet("urls", emptySet())?.toList().orEmpty()
            )
        }

        fun handleSpecialUrl(rawUrl: String, view: WebView?): Boolean {
            val trimmed = rawUrl.trim()
            if (
                trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                return false
            }

            return try {
                val intent = if (trimmed.startsWith("intent://", ignoreCase = true)) {
                    Intent.parseUri(trimmed, Intent.URI_INTENT_SCHEME)
                } else {
                    Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
                }
                val fallbackUrl = intent
                    .getStringExtra("browser_fallback_url")
                    ?.let { Uri.decode(it).replace("&amp;", "&") }
                val canOpenExternally = intent.resolveActivity(packageManager) != null

                if (canOpenExternally) {
                    startActivity(intent)
                    true
                } else if (
                    !fallbackUrl.isNullOrBlank() &&
                    (fallbackUrl.startsWith("http://", ignoreCase = true) ||
                        fallbackUrl.startsWith("https://", ignoreCase = true))
                ) {
                    urlText = fallbackUrl
                    browserStartUrl = fallbackUrl
                    mediaOnlySiteKind = when { isTamilMvPage(fallbackUrl) -> "tamil"; isMovieRulzPage(fallbackUrl) -> "movierulz"; else -> "" }
                    mediaOnlySiteSession = true
                    mediaOnlySiteRequestMode.set(true)
                    fullPageOverride = false
                    linksPhotosOnly = mediaOnlySiteSession
                    browserHome = false
                    view?.loadUrl(fallbackUrl)
                    true
                } else {
                    true
                }
            } catch (_: Exception) {
                true
            }
        }

        fun openUrl(rawUrl: String, view: WebView?) {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return

            if (radioOnlyMode && !isAllowedMalayalamRadioUrl(trimmed)) return

            if (normalizeTorrentSource(trimmed) != null) {
                playTorrentSource(trimmed)
                return
            }

            if (
                trimmed.contains("://") ||
                trimmed.startsWith("mailto:", ignoreCase = true) ||
                trimmed.startsWith("tel:", ignoreCase = true)
            ) {
                if (handleSpecialUrl(trimmed, view)) return
            }

            val encodedQuery = Uri.encode(trimmed)
            val rawTarget = if (
                trimmed.startsWith("http://") ||
                trimmed.startsWith("https://")
            ) {
                trimmed
            } else {
                "https://www.google.com/search?q=$encodedQuery"
            }

            val target = resolveDynamicSiteUrl(rawTarget)
            urlText = target
            browserStartUrl = target
            mediaOnlySiteKind = when { isTamilMvPage(target) -> "tamil"; isMovieRulzPage(target) -> "movierulz"; else -> "" }
            mediaOnlySiteSession = isMediaOnlySitePage(target)
            mediaOnlySiteRequestMode.set(true)
            fullPageOverride = false
            linksPhotosOnly = mediaOnlySiteSession
            browserHome = false
            view?.loadUrl(target)
        }

        fun persistBookmarks(values: List<String>) {
            bookmarkPreferences.edit()
                .putStringSet("urls", values.toSet())
                .apply()
        }

        fun addBookmark() {
            val value = urlText.trim()
            if (
                (value.startsWith("http://", ignoreCase = true) ||
                    value.startsWith("https://", ignoreCase = true)) &&
                !bookmarks.contains(value)
            ) {
                val updated = (bookmarks + value).distinct()
                bookmarks = updated
                persistBookmarks(updated)
            }
        }

        fun deleteBookmark(valueToDelete: String = urlText.trim()) {
            val updated = bookmarks.filterNot { it == valueToDelete }
            bookmarks = updated
            persistBookmarks(updated)
        }


        fun goBrowserHome() {
            browserView?.stopLoading()
            browserView?.destroy()
            browserView = null
            browserHome = true
            urlText = initialUrl
        }

        fun goBrowserBack() {
            val view = browserView
            if (view?.canGoBack() == true) {
                view.goBack()
            } else if (!browserHome) {
                goBrowserHome()
            } else {
                selectedBrowserUrl = null
                openMediaHub()
            }
        }

        BackHandler { goBrowserBack() }

        DisposableEffect(Unit) {
            onDispose {
                browserView?.stopLoading()
                browserView?.destroy()
            }
        }

        if (browserHome) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF08080B))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFF101B2B)).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KUniverseLogo(modifier = Modifier.size(40.dp))
                    Text("K Universe", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = { goBrowserBack() }) { Text("Back") }
                    TextButton(onClick = { goBrowserHome() }) { Text("Home") }
                }
                KUniverseLogo(
                    modifier = Modifier
                        .size(72.dp)
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search Google") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { openUrl(searchQuery, null) },
                        onDone = { openUrl(searchQuery, null) }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Movie links", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        movieSiteLinks.forEach { (label, url) ->
                            Button(
                                onClick = { openUrl(url, null) },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Direct media", style = MaterialTheme.typography.titleMedium)
                        Text("Use a direct video, audio, or image URL you own or are licensed to use.", color = Color(0xFFB9C2D0), style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = directMediaUrl,
                            onValueChange = { directMediaUrl = it; directMediaMessage = "" },
                            label = { Text("Direct media URL") },
                            placeholder = { Text("https://media.example/video.mp4") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri, imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (directMediaMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(directMediaMessage, color = Color(0xFFB9C2D0), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val error = directMediaPlayerUrlError(directMediaUrl)
                                    if (error != null) directMediaMessage = error
                                    else directMediaMessage = if (openDirectMediaPlayer(browserContext, directMediaUrl, urlText, android.webkit.WebSettings.getDefaultUserAgent(browserContext))) "Opening in the in-app VLC player…" else "Could not open the VLC player."
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Watch") }
                            Button(
                                onClick = {
                                    val error = directMediaUrlError(directMediaUrl, includeImages = true)
                                    if (error != null) directMediaMessage = error
                                    else {
                                        val downloadId = enqueueDirectMediaDownload(browserContext, directMediaUrl)
                                        if (downloadId != null) {
                                            rememberDirectMediaDownload(browserContext, downloadId)
                                            trackedDirectDownloads = loadCompletedDirectMediaDownloads(browserContext)
                                            directMediaMessage = "Download started. Check Android notifications."
                                        } else {
                                            directMediaMessage = "Could not start the download."
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Download") }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val error = directMediaUrlError(directMediaUrl, includeImages = true)
                                if (error != null) directMediaMessage = error
                                else directMediaMessage = if (openDirectMediaWithExternalApp(browserContext, directMediaUrl)) {
                                    "Opening with an external app…"
                                } else {
                                    "No compatible external app could open this direct media URL."
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Open URL with another app") }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { localMediaPicker.launch(arrayOf("video/*", "audio/*", "image/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Choose downloaded file") }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Downloaded files", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(onClick = { trackedDirectDownloads = loadCompletedDirectMediaDownloads(browserContext) }) {
                                Text("Refresh")
                            }
                        }
                        if (trackedDirectDownloads.isEmpty()) {
                            Text(
                                "Completed files downloaded here will appear in this list.",
                                color = Color(0xFFB9C2D0),
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            trackedDirectDownloads.forEach { download ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(download.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            download.mimeType.ifBlank { "Downloaded media" },
                                            color = Color(0xFFB9C2D0),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Button(onClick = {
                                        directMediaMessage = if (openDownloadedDirectMedia(browserContext, download)) {
                                            if (isPlayableDirectDownload(download)) "Opening downloaded file in a media player…"
                                            else "Opening downloaded file…"
                                        } else {
                                            "No compatible app could open this downloaded file."
                                        }
                                    }) { Text(if (isPlayableDirectDownload(download)) "Play" else "Open") }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Quick links", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { openUrl(defaultVideoSiteBookmark, null) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text("K - Movierulz", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        Spacer(modifier = Modifier.height(8.dp))
                        languageCategoryLinks.chunked(2).forEachIndexed { index, rowLinks ->
                            if (index > 0) Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowLinks.forEach { (language, url) ->
                                    Button(
                                        onClick = { openUrl(url, null) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Text(language, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (rowLinks.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("K-Stream categories", style = MaterialTheme.typography.titleMedium)
                        Text("Movies and series", color = Color(0xFFB9C2D0), style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        kStreamCatalogLinks.chunked(2).forEachIndexed { index, rowLinks ->
                            if (index > 0) Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowLinks.forEach { (label, catalogId) ->
                                    Button(
                                        onClick = { openStremioCatalog(catalogId, returnToBrowserHome = true) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                                    ) {
                                        Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                                    }
                                }
                                if (rowLinks.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🔖  Bookmarks", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.weight(1f))
                                Text(bookmarks.size.toString(), color = Color(0xFF13CFF0))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            if (bookmarks.isEmpty()) {
                                Text("No bookmarks yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Open a page and tap Bookmark to save it.",
                                    color = Color(0xFFB9C2D0)
                                )
                            } else {
                                bookmarks.forEach { bookmark ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { openUrl(bookmark, null) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = when (bookmark) {
                                                    defaultMovieForumBookmark -> "1TamilMV · Web HD, iTunes HD, BluRay"
                                                    defaultTamilMvHomeBookmark -> "1TamilMV"
                                                    defaultVideoSiteBookmark -> "K - Movierulz"
                                                    else -> bookmark
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        TextButton(onClick = { deleteBookmark(bookmark) }) {
                                            Text("Delete")
                                        }
                                    }
                                }
                            }

                        }
                    }
                }
        } else {
            val currentBookmark = urlText.trim()
            val currentIsBookmarked = currentBookmark.isNotEmpty() &&
                bookmarks.contains(currentBookmark)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(0.dp)
            ) {
                if (pageLoading) {
                    androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (pageError != null) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(pageError.orEmpty(), color = MaterialTheme.colorScheme.error)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { pageError = null; browserView?.reload() }) {
                                Text("Retry")
                            }
                            TextButton(onClick = {
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urlText)))
                                }.onFailure { pageError = "No external browser is available." }
                            }) {
                                Text("Open in browser")
                            }
                            TextButton(onClick = { openMediaHub() }) { Text("Back to Media") }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    AndroidView(
                factory = { viewContext ->
                    val density = viewContext.resources.displayMetrics.density
                    fun dp(value: Int) = (value * density).toInt()
                    val toolbarHeight = dp(64)
                    val statusBarInset = runCatching {
                        val id = viewContext.resources.getIdentifier("status_bar_height", "dimen", "android")
                        if (id > 0) viewContext.resources.getDimensionPixelSize(id) else 0
                    }.getOrDefault(0)
                    val toolbarTotalHeight = toolbarHeight + statusBarInset
                    val container = android.widget.FrameLayout(viewContext)
                    val toolbar = android.widget.LinearLayout(viewContext).apply {
                        orientation = android.widget.LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        setPadding(dp(8), statusBarInset, dp(4), 0)
                        setBackgroundColor(android.graphics.Color.parseColor("#351253"))
                        elevation = dp(6).toFloat()
                    }
                    val logoView = android.widget.ImageView(viewContext).apply {
                        setImageResource(R.drawable.k_universe_emblem)
                        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                    }
                    toolbar.addView(logoView, android.widget.LinearLayout.LayoutParams(dp(34), dp(34)))
                    val titleView = android.widget.TextView(viewContext).apply {
                        text = "K Universe"
                        setTextColor(android.graphics.Color.WHITE)
                        textSize = 14f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        setPadding(dp(4), 0, dp(4), 0)
                    }
                    toolbar.addView(titleView, android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, android.widget.LinearLayout.LayoutParams.MATCH_PARENT))
                    toolbar.addView(android.view.View(viewContext), android.widget.LinearLayout.LayoutParams(0, 1, 1f))
                    fun addAction(label: String, action: () -> Unit) {
                        val actionView = android.widget.TextView(viewContext).apply {
                            text = label
                            setTextColor(android.graphics.Color.WHITE)
                            textSize = 14f
                            gravity = android.view.Gravity.CENTER
                            isClickable = true
                            isFocusable = true
                            setPadding(dp(7), 0, dp(7), 0)
                            setOnClickListener { action() }
                        }
                        toolbar.addView(actionView, android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, android.widget.LinearLayout.LayoutParams.MATCH_PARENT))
                    }
                    addAction("Back") { goBrowserBack() }
                    addAction("Home") { goBrowserHome() }
                    addAction("Refresh") { browserView?.reload() }
                    val webView = WebView(viewContext).apply {
                        settings.javaScriptEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.setSupportMultipleWindows(false)
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        settings.allowContentAccess = true
                        settings.allowFileAccess = true
                        setPadding(0, toolbarTotalHeight, 0, 0)
                        setOnTouchListener { _, event ->
                            if (event.actionMasked == android.view.MotionEvent.ACTION_UP) {
                                nativeBrowserTapAtMs.set(android.os.SystemClock.elapsedRealtime())
                            }
                            false
                        }
                        val webViewForUi = this
                        clipToPadding = true
                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun setMediaPlaying(playing: Boolean) {
                                runOnUiThread { toolbar.visibility = if (playing) android.view.View.GONE else android.view.View.VISIBLE; webViewForUi.setPadding(0, if (playing) 0 else toolbarTotalHeight, 0, 0) }
                            }
                            @JavascriptInterface
                            fun getKUniverseLogoDataUrl(): String = kUniverseLogoDataUrl
                        }, "KTeleBrowserUi")
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.userAgentString = settings.userAgentString
                            .replace("; wv", "")
                            .replace("Version/4.0 ", "")
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                        webChromeClient = object : WebChromeClient() {
                            override fun onCreateWindow(
                                view: WebView,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: android.os.Message
                            ): Boolean = false
                        }
                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun openTorrent(url: String) {
                                runOnUiThread { playTorrentSource(url) }
                            }

                            @JavascriptInterface
                            fun playTorrent(url: String) {
                                runOnUiThread { playTorrentSource(url) }
                            }

                            @JavascriptInterface
                            fun openFastServerPage(url: String) {
                                runOnUiThread {
                                    if (!isFastServerSharePage(url)) {
                                        Toast.makeText(browserContext, "This movie's Fast download link is not valid.", Toast.LENGTH_LONG).show()
                                    } else if (browserView == null) {
                                        Toast.makeText(browserContext, "Browser is not ready.", Toast.LENGTH_LONG).show()
                                    } else {
                                        fastServerDirectPlayPending = true
                                        browserView?.loadUrl(url)
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun openFastServerLink(url: String) {
                                runOnUiThread {
                                    if (!isFastServerSharePage(url)) {
                                        Toast.makeText(browserContext, "This quality link is invalid.", Toast.LENGTH_LONG).show()
                                    } else if (browserView == null) {
                                        Toast.makeText(browserContext, "Browser is not ready.", Toast.LENGTH_LONG).show()
                                    } else {
                                        fastServerDirectPlayPending = false
                                        browserView?.loadUrl(url)
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun openMovieSourceLink(url: String) {
                                runOnUiThread {
                                    val target = resolveDynamicSiteUrl(url)
                                    if (!isMediaOnlySitePage(target)) {
                                        Toast.makeText(browserContext, "This movie source link is invalid.", Toast.LENGTH_LONG).show()
                                    } else if (browserView == null) {
                                        Toast.makeText(browserContext, "Browser is not ready.", Toast.LENGTH_LONG).show()
                                    } else {
                                        fastServerDirectPlayPending = false
                                        browserView?.loadUrl(target)
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun playDirectMedia(url: String) {
                                runOnUiThread {
                                    val error = directMediaPlayerUrlError(url)
                                    if (error != null) Toast.makeText(browserContext, error, Toast.LENGTH_LONG).show()
                                    else if (!openDirectMediaPlayer(browserContext, url, urlText, android.webkit.WebSettings.getDefaultUserAgent(browserContext))) {
                                        Toast.makeText(browserContext, "Could not open the in-app player.", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun playFastServerMedia(url: String, title: String) {
                                runOnUiThread {
                                    fastServerDirectPlayPending = false
                                    val error = directMediaPlayerUrlError(url)
                                    if (isBlockedAdNavigation(url, true, urlText)) {
                                        Toast.makeText(browserContext, "Blocked an unsafe download destination.", Toast.LENGTH_LONG).show()
                                    } else if (error != null) {
                                        Toast.makeText(browserContext, error, Toast.LENGTH_LONG).show()
                                    } else if (!openDirectMediaPlayer(browserContext, url, urlText, android.webkit.WebSettings.getDefaultUserAgent(browserContext), title)) {
                                        Toast.makeText(browserContext, "Could not start direct playback.", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun downloadDirectMedia(url: String) {
                                runOnUiThread {
                                    val error = directMediaUrlError(url)
                                    if (error != null) {
                                        Toast.makeText(browserContext, error, Toast.LENGTH_LONG).show()
                                    } else {
                                        val downloadId = enqueueDirectMediaDownload(browserContext, url)
                                        if (downloadId != null) {
                                            rememberDirectMediaDownload(browserContext, downloadId)
                                            trackedDirectDownloads = loadCompletedDirectMediaDownloads(browserContext)
                                            Toast.makeText(browserContext, "Download started.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(browserContext, "Could not start the download.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun showWebMediaActions(url: String, title: String, forcePlay: Boolean) {
                                runOnUiThread { offerWebMediaActions(url, title, forcePlay = forcePlay) }
                            }
                        }, "KTeleTorrent")
                        setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                            val isTorrentDownload =
                                mimeType.equals("application/x-bittorrent", ignoreCase = true) ||
                                    contentDisposition?.contains(".torrent", ignoreCase = true) == true
                            if (isTorrentDownload) playTorrentSource(url, assumeTorrent = true) else offerWebMediaActions(url, "", contentDisposition.orEmpty(), mimeType.orEmpty(), forcePlay = true)
                        }
                        webViewClient = object : WebViewClient() {
                            // shouldInterceptRequest runs on a background thread, where
                            // WebView.getUrl() is not allowed (it crashes on Android 16).
                            @Volatile private var currentPageUrl: String = browserStartUrl
                            @Volatile private var userNavigationExpiresAtMs: Long = 0L
                            private fun hasRecentNativeTap(): Boolean =
                                android.os.SystemClock.elapsedRealtime() - nativeBrowserTapAtMs.get() in 0L..2_500L
                            private fun hasRecentUserNavigation(): Boolean =
                                android.os.SystemClock.elapsedRealtime() < userNavigationExpiresAtMs || hasRecentNativeTap()

                            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                                if (!isBlockedAdNavigation(url, hasRecentUserNavigation(), currentPageUrl)) {
                                    currentPageUrl = url
                                }
                                super.doUpdateVisitedHistory(view, url, isReload)
                            }

                            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                                // Keep the app open if the website's renderer stops.
                                recordWebViewRendererGone("Browser", view.url, detail)
                                pageError = "This page stopped working. Go back to Media and open it again."
                                (view.parent as? android.view.ViewGroup)?.removeView(view)
                                view.destroy()
                                return true
                            }

                            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                runOnUiThread { toolbar.visibility = android.view.View.VISIBLE; view.setPadding(0, toolbarTotalHeight, 0, 0) }
                                if (isBlockedAdNavigation(url, hasRecentUserNavigation(), currentPageUrl)) {
                                    val previousSafeUrl = currentPageUrl
                                    view.stopLoading()
                                    pageLoading = false
                                    pageError = "Blocked an ad or unrelated redirect. Returning to the previous page."
                                    Toast.makeText(view.context, "Blocked an ad or unrelated redirect.", Toast.LENGTH_SHORT).show()
                                    if (previousSafeUrl.isNotBlank() && previousSafeUrl != url) view.loadUrl(previousSafeUrl)
                                    return
                                }
                                currentPageUrl = url
                                pageLoading = true
                                if (isTamilMvPage(url)) mediaOnlySiteKind = "tamil"
                                else if (isMovieRulzPage(url)) mediaOnlySiteKind = "movierulz"
                                if (isMediaOnlySitePage(url)) {
                                    mediaOnlySiteSession = true
                                    mediaOnlySiteRequestMode.set(true)
                                    if (!fullPageOverride) linksPhotosOnly = true
                                } else if (!mediaOnlySiteSession) {
                                    linksPhotosOnly = false
                                }
                                pageError = null
                                super.onPageStarted(view, url, favicon)
                            }

                            override fun onReceivedError(
                                view: WebView,
                                request: WebResourceRequest,
                                error: WebResourceError
                            ) {
                                if (request.isForMainFrame) {
                                    pageLoading = false
                                    pageError = "Could not load this page. Check your connection and try again."
                                }
                                super.onReceivedError(view, request, error)
                            }

                            override fun onReceivedHttpError(
                                view: WebView,
                                request: WebResourceRequest,
                                errorResponse: WebResourceResponse
                            ) {
                                if (request.isForMainFrame) {
                                    pageLoading = false
                                    pageError = "The server returned HTTP " + errorResponse.statusCode + ". Try again or open in your browser."
                                }
                                super.onReceivedHttpError(view, request, errorResponse)
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                val url = request.url.toString()
                                if (request.isForMainFrame && request.hasGesture() && !request.isRedirect) {
                                    mediaOnlySiteRequestMode.set(true)
                                }
                                val recentNativeTap = request.isForMainFrame && hasRecentNativeTap()
                                if (request.isForMainFrame && (request.hasGesture() || recentNativeTap) && !request.isRedirect &&
                                    !isBlockedAdHost(url) && !isExplicitAdultDestination(url) && !isSuspiciousAdLandingUrl(url)) {
                                    userNavigationExpiresAtMs = android.os.SystemClock.elapsedRealtime() + 10_000L
                                }
                                val selectedLink = request.isForMainFrame &&
                                    (request.hasGesture() || recentNativeTap || (request.isRedirect && hasRecentUserNavigation()))
                                if (isBlockedAdNavigation(url, selectedLink, currentPageUrl)) return true
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                                    request.isForMainFrame && !request.hasGesture() && !recentNativeTap && !request.isRedirect &&
                                    isCrossSiteMainFrameNavigation(currentPageUrl, url)
                                ) return true
                                if (radioOnlyMode && !isAllowedMalayalamRadioUrl(url)) return true
                                if (normalizeTorrentSource(url) != null) {
                                    playTorrentSource(url)
                                    return true
                                }
                                if (handleSpecialUrl(url, view)) {
                                    return true
                                }
                                return false
                            }

                            @Suppress("DEPRECATION")
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                url: String
                            ): Boolean {
                                if (isBlockedAdNavigation(url, hasRecentUserNavigation(), currentPageUrl)) return true
                                if (radioOnlyMode && !isAllowedMalayalamRadioUrl(url)) return true
                                if (normalizeTorrentSource(url) != null) {
                                    playTorrentSource(url)
                                    return true
                                }
                                if (handleSpecialUrl(url, view)) {
                                    return true
                                }
                                return false
                            }

                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest
                            ): WebResourceResponse? {
                                val url = request.url.toString()
                                val selectedLink = request.isForMainFrame && hasRecentUserNavigation()
                                if (!isAutoEmbedUrl(currentPageUrl) && isBlockedAdNavigation(url, selectedLink, currentPageUrl)) {
                                    return WebResourceResponse(
                                        "text/plain",
                                        "UTF-8",
                                        ByteArrayInputStream(ByteArray(0))
                                    )
                                }
                                if (request.isForMainFrame && normalizeTorrentSource(url) != null) {
                                    runOnUiThread { playTorrentSource(url) }
                                    return WebResourceResponse(
                                        "text/plain",
                                        "UTF-8",
                                        ByteArrayInputStream(ByteArray(0))
                                    )
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            @Suppress("DEPRECATION")
                            override fun shouldInterceptRequest(
                                view: WebView,
                                url: String
                            ): WebResourceResponse? {
                                if (!isAutoEmbedUrl(currentPageUrl) && isBlockedAdNavigation(url, hasRecentUserNavigation(), currentPageUrl)) {
                                    return WebResourceResponse(
                                        "text/plain",
                                        "UTF-8",
                                        ByteArrayInputStream(ByteArray(0))
                                    )
                                }
                                return super.shouldInterceptRequest(view, url)
                            }

                            override fun onPageFinished(
                                view: WebView,
                                url: String
                            ) {
                                userNavigationExpiresAtMs = 0L
                                urlText = url
                                rememberCanonicalSiteDomain(url)
                                pageLoading = false
                                if (fastServerDirectPlayPending && !isFastServerSharePage(url) && directMediaUrlError(url) == null) {
                                    fastServerDirectPlayPending = false
                                    val title = runCatching { Uri.parse(url).lastPathSegment.orEmpty() }.getOrDefault("")
                                    if (!openDirectMediaPlayer(browserContext, url, title, android.webkit.WebSettings.getDefaultUserAgent(browserContext))) {
                                        Toast.makeText(view.context, "Could not start direct playback.", Toast.LENGTH_LONG).show()
                                    }
                                }
                                if (fastServerDirectPlayPending) {
                                    view.evaluateJavascript("""
                                        (function() {
                                            var bridge = window.KTeleTorrent;
                                            if (!bridge) return false;
                                            var titleNode = document.querySelector('meta[property="og:title"]') || document.querySelector("h1,h2");
                                            var title = titleNode ? String(titleNode.content || titleNode.innerText || titleNode.textContent || "").replace(/\s+/g, " ").trim() : (document.title || "");
                                            var selector = "a[href],button,[role=button],input[type=button],input[type=submit],[onclick]";
                                            function labelOf(node) { return String(node.innerText || node.value || node.textContent || node.getAttribute("aria-label") || "").replace(/\s+/g, " ").trim().toLowerCase(); }
                                            function isFast(node) { return /fastest server|fast download|fastest download/.test(labelOf(node)); }
                                            function route(raw) {
                                                if (!raw) return false;
                                                var target;
                                                try { target = new URL(String(raw).replace(/&amp;/g, "&"), location.href).href; } catch (_) { return false; }
                                                if (/^https:\/\/dt\d+\.dotflix\.website\/share\//i.test(target)) {
                                                    if (bridge.openFastServerPage) bridge.openFastServerPage(target);
                                                } else if (bridge.playFastServerMedia) bridge.playFastServerMedia(target, title);
                                                else return false;
                                                return true;
                                            }
                                            function rawTarget(node) {
                                                var values = [node.getAttribute("href"),node.getAttribute("data-href"),node.getAttribute("data-url"),node.getAttribute("data-download"),node.getAttribute("onclick"),node.outerHTML];
                                                for (var i = 0; i < values.length; i++) {
                                                    var value = String(values[i] || "");
                                                    if (/^(?:https?:|\/)/i.test(value) && value.indexOf("javascript:") !== 0 && value !== "#") return value;
                                                    var match = value.match(/https?:\/\/[^\s"'<>]+/i);
                                                    if (match) return match[0].replace(/&amp;/g, "&");
                                                }
                                                return "";
                                            }
                                            var control = Array.from(document.querySelectorAll(selector)).find(isFast);
                                            if (!control) return false;
                                            var direct = rawTarget(control);
                                            if (direct && direct !== "#" && direct.indexOf("javascript:") !== 0 && route(direct)) return true;
                                            if (!window.__kteleFastDownloadWindowHook) {
                                                window.__kteleFastDownloadWindowHook = true;
                                                var originalOpen = window.open;
                                                var interceptedOpen = function(target) { if (route(target)) return null; return null; };
                                                window.open = interceptedOpen;
                                                setTimeout(function() { if (window.open === interceptedOpen) window.open = originalOpen; window.__kteleFastDownloadWindowHook = false; }, 15000);
                                            }
                                            if (!window.__kteleFastDownloadClickHook) {
                                                window.__kteleFastDownloadClickHook = true;
                                                document.addEventListener("click", function(event) {
                                                    var node = event.target && event.target.closest ? event.target.closest(selector) : null;
                                                    if (!node || !isFast(node)) return;
                                                    var target = rawTarget(node);
                                                    if (target && target !== "#" && target.indexOf("javascript:") !== 0) { event.preventDefault(); event.stopImmediatePropagation(); route(target); }
                                                }, true);
                                            }
                                            control.click();
                                            return true;
                                        })();
                                    """.trimIndent()) { result ->
                                        if (result == "false" || result == "null") {
                                            Toast.makeText(view.context, "Fast download control was not found on this page.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                                var adultDestinationBlocked = false
                                fun checkAdultContentDestination(remainingChecks: Int) {
                                    view.evaluateJavascript("""
                                        (function() {
                                            var text = ((document.body && document.body.innerText) || "").toLowerCase();
                                            var warning = /adult[- ]only|for adults? only|adult content|18[ ]*[+]|18 years|sexually explicit|pornographic/.test(text);
                                            var confirmation = /are you sure|want to continue|verify age|confirm.*(?:adult|18)|(?:adult|18).*confirm/.test(text);
                                            var labels = Array.from(document.querySelectorAll('button,[role="button"],input[type="button"],input[type="submit"],a')).map(function(node) {
                                                return String(node.innerText || node.value || node.textContent || "").trim().toLowerCase();
                                            });
                                            var yes = labels.some(function(label) { return /^(yes|continue|enter|i am 18|i'm 18|proceed|agree|confirm)$/.test(label); });
                                            var no = labels.some(function(label) { return /^(no|cancel|leave|go back|exit|not now)$/.test(label); });
                                            var brandedAdultPwa = /viztu|vistu/.test((document.title + " " + text).toLowerCase()) && text.indexOf("progressive web application") >= 0 && text.indexOf("browse videos") >= 0 && text.indexOf("explore categories") >= 0;
                                            var explicitGallery = /pornographic|sexually explicit|adult content|xxx|hentai/.test(text) && document.querySelectorAll("img,video").length >= 2;
                                            var blocked = (warning && confirmation && yes && no) || brandedAdultPwa || explicitGallery;
                                            if (blocked) {
                                                document.querySelectorAll('video,audio').forEach(function(media) { try { media.pause(); } catch (e) {} });
                                                document.documentElement.innerHTML = '<head><title>Blocked</title><meta name="viewport" content="width=device-width, initial-scale=1"><style>html,body{margin:0;min-height:100%;background:#080b10;color:#fff;font:16px sans-serif}body{display:grid;place-items:center;text-align:center;padding:28px;box-sizing:border-box}main{max-width:420px}h1{font-size:22px;color:#22d3ee}p{line-height:1.6;color:#cbd5e1}</style></head><body><main><h1>Destination blocked</h1><p>This adult-only page was blocked to keep browsing safer for children.</p></main></body>';
                                            }
                                            return blocked;
                                        })();
                                    """.trimIndent()) { result ->
                                        if (result == "true" && !adultDestinationBlocked) {
                                            adultDestinationBlocked = true
                                            view.post {
                                                view.stopLoading()
                                                view.onPause()
                                                Toast.makeText(view.context, "Blocked an adult-only page for child safety.", Toast.LENGTH_LONG).show()
                                                if (view.canGoBack()) view.goBack() else view.loadUrl("about:blank")
                                            }
                                        } else if (!adultDestinationBlocked && remainingChecks > 0) {
                                            view.postDelayed({ checkAdultContentDestination(remainingChecks - 1) }, 500L)
                                        }
                                    }
                                }
                                checkAdultContentDestination(6)
                                var verificationBlockStarted = false
                                fun checkVerificationDestination(remainingChecks: Int) {
                                    view.evaluateJavascript("""
                                        (function() {
                                            var text = ((document.body && document.body.innerText) || "").toLowerCase();
                                            var hasSignIn = text.indexOf("sign in") >= 0 || text.indexOf("sign-in") >= 0;
                                            var hasHumanCheck = text.indexOf("i'm human") >= 0 || text.indexOf("verify you're human") >= 0 || text.indexOf("verify you are human") >= 0 || text.indexOf("captcha") >= 0;
                                            var hasPassword = !!document.querySelector('input[type="password"]');
                                            return hasSignIn && hasHumanCheck && hasPassword;
                                        })();
                                    """.trimIndent()) { result ->
                                        if (result == "true" && !verificationBlockStarted) {
                                            verificationBlockStarted = true
                                            view.post {
                                                Toast.makeText(view.context, "Blocked a sign-in/verification page", Toast.LENGTH_SHORT).show()
                                                if (view.canGoBack()) view.goBack() else view.loadUrl("about:blank")
                                            }
                                        } else if (!verificationBlockStarted && remainingChecks > 0) {
                                            view.postDelayed({ checkVerificationDestination(remainingChecks - 1) }, 850L)
                                        }
                                    }
                                }
                                checkVerificationDestination(6)
                                view.evaluateJavascript(TORRENT_LINK_HOOK, null)
                                view.evaluateJavascript(WEB_DOWNLOAD_CHOICE_HOOK, null)
                                view.evaluateJavascript(DVDPLAY_BRANDING_HOOK, null)
                                view.evaluateJavascript("""
                                    (function() {
                                        function notifyState() {
                                            var active = !!document.fullscreenElement || Array.from(document.querySelectorAll('video,audio')).some(function(media) { return !media.paused && !media.ended; });
                                            if (window.KTeleBrowserUi) window.KTeleBrowserUi.setMediaPlaying(active);
                                        }
                                        document.addEventListener('play', notifyState, true);
                                        document.addEventListener('pause', notifyState, true);
                                        document.addEventListener('ended', notifyState, true);
                                        document.addEventListener('fullscreenchange', notifyState);
                                        notifyState();
                                    })();
                                """.trimIndent(), null)
                                if (mediaOnlySiteSession) view.evaluateJavascript(LANGUAGE_CATEGORY_MENU_HOOK, null)
                                view.evaluateJavascript(MOVIE_COLLECTION_POSTER_HOOK, null)
                                view.evaluateJavascript(POPUP_BLOCKER_HOOK, null)
                                if (!mediaOnlySiteRequestMode.get()) {
                                    view.evaluateJavascript(PROMOTIONAL_LANDING_BLOCK_HOOK, null)

                                    if (linksPhotosOnly && mediaOnlySiteSession) applyLinksPhotosOnly(view)
                                }
                                if (!isAutoEmbedUrl(url)) view.evaluateJavascript(AD_CLEANUP_HOOK, null)
                                view.evaluateJavascript("""
                                    (function() {
                                        if (window.__kteleSameWindowNavigation) return;
                                        window.__kteleSameWindowNavigation = true;
                                        document.addEventListener('click', function(event) {
                                            var node = event.target;
                                            var link = node && node.closest ? node.closest('a[target]') : null;
                                            if (link && link.target && link.target.toLowerCase() !== '_self') link.target = '_self';
                                        }, true);
                                        document.addEventListener('submit', function(event) {
                                            var form = event.target;
                                            if (form && form.target && form.target.toLowerCase() !== '_self') form.target = '_self';
                                        }, true);
                                        window.__kteleLastTrustedPopupClick = 0; document.addEventListener("click", function(event) { if (event.isTrusted) window.__kteleLastTrustedPopupClick = Date.now(); }, true); window.open = function(url) {     if (!url || Date.now() - window.__kteleLastTrustedPopupClick > 5000) return null;     try { window.location.href = new URL(String(url), window.location.href).href; return window; } catch (_) { return null; } };
                                    })();
                                """.trimIndent(), null)
                                if (isMalluMvPage(url) || isMovieRulzPage(url)) view.evaluateJavascript(K_UNIVERSE_BRANDING_HOOK, null)
                                if (isAutoEmbedUrl(url)) {
                                    view.evaluateJavascript(AUTOEMBED_START_WATCHING_HOOK, null)
                                      view.evaluateJavascript(K_UNIVERSE_BRANDING_HOOK, null)
                                }
                                if (radioOnlyMode) {
                                    view.evaluateJavascript("document.querySelectorAll('audio,video').forEach(function(media){ media.autoplay = true; });", null)
                                }
                            }
                        }
                    }
                    container.addView(webView, android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.MATCH_PARENT, android.widget.FrameLayout.LayoutParams.MATCH_PARENT))
                    container.addView(toolbar, android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.MATCH_PARENT, toolbarTotalHeight, android.view.Gravity.TOP))
                    webView.loadUrl(browserStartUrl)
                    browserView = webView
                    container
                },
                    modifier = Modifier.fillMaxSize()
                    )

                }
            }
        }
    }


    @Composable
        private fun ListScreen() {
            val ui = rememberUiMetrics()
            var input by remember(stage) {
                mutableStateOf("")
            }

            BackHandler(enabled = openChatId != null) {
                openChatId = null
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(ui.screenPadding),
                verticalArrangement = if (stage == "ready") {
                    Arrangement.Top
                } else {
                    Arrangement.Center
                }
            ) {
                AppLogo(
                    Modifier
                        .size(ui.logoSize)
                        .align(Alignment.CenterHorizontally)
                )

                if (stage == "ready") {
                    Text(
                        text = "K- Univese",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                Spacer(
                    modifier = Modifier.height(24.dp)
                )

                when (stage) {
                    "starting" -> {
                        Text("Starting Telegram...")
                    }

                    "error" -> {
                        Text("Something went wrong")
                    }

                    "ready" -> {
                        val current = openChatId

                        if (current == null) {
                            MediaPlayButton(
                                onClick = { openMediaHub() }
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Button(onClick = { openStarmaxBotSearch() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Search StarMax Bot")
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(onClick = { openMagicMoviesBotSearch() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Search MagicMovies Bot")
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Your chats",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(
                                modifier = Modifier.height(12.dp)
                            )


                            val savedMessagesId = savedMessagesChatId
                            val orderedChatIds =
                                chatIds.filter { it == savedMessagesId } +
                                    chatIds.filter {
                                        it != savedMessagesId &&
                                            chatPinnedInMainList[it] == true
                                    } +
                                    chatIds.filter {
                                        it != savedMessagesId &&
                                            chatPinnedInMainList[it] != true
                                    }

                            LazyColumn(
                                modifier = Modifier.weight(1f)
                            ) {
                                items(orderedChatIds) { id ->
                                    Text(
                                        text = chatTitles[id] ?: "...",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { openChat(id) }
                                            .focusable()
                                            .padding(vertical = 12.dp)
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = { openChatId = null }
                            ) {
                                Text("Back")
                            }

                            Spacer(
                                modifier = Modifier.height(12.dp)
                            )

                            Text(
                                text = chatTitles[current] ?: "",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(
                                modifier = Modifier.height(12.dp)
                            )

                            if (videos.isEmpty()) {
                                Text("Loading videos... (or none found)")
                            }

                            LazyColumn(
                                modifier = Modifier.weight(1f)
                            ) {
                                items(videos) { video ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { playing = video }
                                            .focusable()
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text(video.title)
                                        Text(
                                            video.info,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val label = when (stage) {
                            "phone" -> "Phone number (with country code, e.g. +91...)"
                            "code" -> "Login code from Telegram"
                            else -> "Two-step verification password"
                        }

                        MediaPlayButton(
                            onClick = { openMediaHub() }
                        )

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            label = { Text(label) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        Button(
                            onClick = { submit(input) },
                            enabled = !authRequestInFlight
                        ) {
                            Text(if (authRequestInFlight) "Please wait..." else "Next")
                        }
                    }
                }

                if (message.isNotEmpty()) {
                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )
                    Text(message)
                }
            }
        }
    }
