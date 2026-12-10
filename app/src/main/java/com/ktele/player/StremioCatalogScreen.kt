package com.ktele.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private const val NUVIO_MANIFEST_URL = "https://catalog.nuvio.tv/manifest.json"
private const val TORRENTIO_MANIFEST_URL = "https://torrentio.strem.fun/manifest.json"
private const val NUVIO_BASE_URL = "https://catalog.nuvio.tv"
private const val TORRENTIO_BASE_URL = "https://torrentio.strem.fun"

private data class AddonCatalogChoice(val id: String, val type: String, val name: String, val supportsSearch: Boolean)
private data class AddonTitleItem(val id: String, val type: String, val name: String, val poster: String?, val releaseInfo: String?)
private data class AddonEpisodeItem(val id: String, val season: Int, val episode: Int, val name: String)

data class StremioPlaybackSource(
    val id: String,
    val title: String,
    val magnet: String,
    val provider: String,
    val size: String?,
    val seeders: Int?,
    val videoQuality: String,
    val audioQualities: List<String>
)

private suspend fun fetchAddonJson(url: String): JSONObject = withContext(Dispatchers.IO) {
    val connection = URL(url).openConnection() as? HttpURLConnection ?: throw IOException("Unsupported add-on URL")
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 25_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "K-Universe/1.0 Android")
        connection.connect()
        val status = connection.responseCode
        if (status !in 200..299) throw IOException("Add-on returned HTTP $status")
        JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
}

private fun parseCatalogs(manifest: JSONObject): List<AddonCatalogChoice> {
    val array = manifest.optJSONArray("catalogs") ?: JSONArray()
    return buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id").trim()
            val type = item.optString("type").trim().lowercase()
            val name = item.optString("name").trim().ifBlank { id }
            val extras = item.optJSONArray("extra") ?: JSONArray()
            val supportsSearch = (0 until extras.length()).any { extras.optJSONObject(it)?.optString("name") == "search" }
            if (id.isNotBlank() && type in setOf("movie", "series") && id !in setOf("new-and-upcoming-movies", "new-and-returning-series")) {
                add(AddonCatalogChoice(id, type, name, supportsSearch))
            }
        }
    }
}

private suspend fun loadCatalogItems(catalog: AddonCatalogChoice, search: String, genre: String? = null): List<AddonTitleItem> {
    val extras = buildList {
        if (search.isNotBlank()) add("search=${Uri.encode(search.trim())}")
        if (!genre.isNullOrBlank()) add("genre=${Uri.encode(genre.trim())}")
    }
    val extraPath = extras.joinToString(separator = "", prefix = "") { "/$it" }
    val url = "${NUVIO_BASE_URL}/catalog/${Uri.encode(catalog.type)}/${Uri.encode(catalog.id)}${extraPath}.json"
    val response = fetchAddonJson(url)
    val metas = response.optJSONArray("metas") ?: JSONArray()
    return buildList {
        for (index in 0 until metas.length()) {
            val meta = metas.optJSONObject(index) ?: continue
            val id = meta.optString("id").trim()
            val type = meta.optString("type", catalog.type).trim().lowercase()
            val name = meta.optString("name").trim()
            if (id.isNotBlank() && name.isNotBlank() && type in setOf("movie", "series")) {
                add(AddonTitleItem(id, type, name, meta.optString("poster").takeIf { it.startsWith("http") }, meta.optString("releaseInfo").takeIf { it.isNotBlank() }))
            }
        }
    }
}

private suspend fun loadGlobalSearch(catalogs: List<AddonCatalogChoice>, query: String): List<AddonTitleItem> = coroutineScope {
    val searchable = catalogs.filter { it.supportsSearch && it.type in setOf("movie", "series") }
    if (searchable.isEmpty()) throw IOException("Nuvio did not advertise searchable movie or series catalogs")
    val responses = searchable.map { catalog ->
        async { runCatching { loadCatalogItems(catalog, query) } }
    }.awaitAll()
    val successful = responses.filter { it.isSuccess }.flatMap { it.getOrThrow() }
    if (successful.isEmpty() && responses.all { it.isFailure }) throw IOException("Nuvio search endpoints are unavailable")
    successful.distinctBy { it.type + ":" + it.id }
}

private suspend fun loadSeriesEpisodes(id: String): List<AddonEpisodeItem> {
    val response = fetchAddonJson("${NUVIO_BASE_URL}/meta/series/${Uri.encode(id)}.json")
    val meta = response.optJSONObject("meta") ?: response
    val videos = meta.optJSONArray("videos") ?: JSONArray()
    return buildList {
        for (index in 0 until videos.length()) {
            val video = videos.optJSONObject(index) ?: continue
            val episodeId = video.optString("id").trim()
            if (episodeId.isBlank()) continue
            val season = video.optInt("season", 0)
            val episode = video.optInt("episode", index + 1)
            add(AddonEpisodeItem(episodeId, season, episode, video.optString("title").ifBlank { "Episode $episode" }))
        }
    }.sortedWith(compareBy<AddonEpisodeItem> { it.season }.thenBy { it.episode })
}

private fun videoQuality(text: String): String {
    val value = text.lowercase()
    return when {
        value.contains("2160p") || value.contains("4k") || value.contains("uhd") -> "4K"
        value.contains("1080p") || value.contains("1080") || value.contains("fhd") -> "1080p"
        value.contains("720p") || value.contains("720") -> "720p"
        value.contains("576p") -> "576p"
        value.contains("480p") -> "480p"
        else -> "Unknown"
    }
}

private fun audioQualities(text: String): List<String> {
    val value = text.lowercase()
    return buildList {
        if (value.contains("atmos")) add("Dolby Atmos")
        if ((value.contains("dolby") || value.contains("ddp") || value.contains("dd+") || value.contains("ac3") || value.contains("eac3")) && !value.contains("atmos")) add("Dolby")
        if (value.contains("dts")) add("DTS")
        if (Regex("""\b5[.]1\b""").containsMatchIn(value)) add("5.1")
        if (Regex("""\b7[.]1\b""").containsMatchIn(value)) add("7.1")
        if (value.contains("aac")) add("AAC")
        if (value.contains("truehd")) add("TrueHD")
        if (value.contains("flac")) add("FLAC")
        if (value.contains("opus")) add("Opus")
        if (isEmpty()) add("Unknown")
    }.distinct()
}

private suspend fun loadTorrentioStreams(type: String, id: String): List<StremioPlaybackSource> {
    val response = fetchAddonJson("${TORRENTIO_BASE_URL}/stream/${Uri.encode(type)}/${Uri.encode(id)}.json")
    val streams = response.optJSONArray("streams") ?: JSONArray()
    val parsed = buildList {
        for (index in 0 until streams.length()) {
            val item = streams.optJSONObject(index) ?: continue
            val hash = item.optString("infoHash").trim()
            val directMagnet = item.optString("url").takeIf { it.startsWith("magnet:", true) }
            if (hash.isBlank() && directMagnet == null) continue
            val body = item.optString("title").ifBlank { item.optString("description") }
            val filename = item.optJSONObject("behaviorHints")?.optString("filename")?.takeIf { it.isNotBlank() }
            val name = item.optString("name")
            val release = body.lineSequence().firstOrNull { it.isNotBlank() && !it.contains("👤") && !it.contains("💾") }
                ?.trim()?.takeIf { it.isNotBlank() } ?: filename ?: "Torrent source ${index + 1}"
            val fileIdx = item.optInt("fileIdx", -1)
            val magnet = directMagnet ?: buildString {
                append("magnet:?xt=urn:btih:").append(hash)
                append("&dn=").append(Uri.encode(filename ?: release))
                if (fileIdx >= 0) append("&so=").append(fileIdx)
                val trackers = item.optJSONArray("sources") ?: JSONArray()
                for (trackerIndex in 0 until trackers.length()) {
                    val tracker = trackers.optString(trackerIndex)
                    if (tracker.startsWith("tracker:")) append("&tr=").append(Uri.encode(tracker.removePrefix("tracker:")))
                }
            }
            val allText = "$name $body ${filename.orEmpty()}"
            val statsLine = body.lineSequence().firstOrNull { it.contains("👤") || it.contains("💾") }.orEmpty()
            val seederMatch = Regex("""(?:👤|seeders?[: ]+)\s*(\d+)""", RegexOption.IGNORE_CASE).find(body)
            val sizeMatch = Regex("""(?:💾\s*)?(\d+(?:[.]\d+)?\s*[KMGT]B)""", RegexOption.IGNORE_CASE).find(body)
            val provider = Regex("""⚙️\s*(.+)""").find(statsLine)?.groupValues?.getOrNull(1)?.trim() ?: "Torrentio"
            add(
                StremioPlaybackSource(
                    id = "${hash.ifBlank { directMagnet.orEmpty() }}-${fileIdx.takeIf { it >= 0 } ?: index}",
                    title = release,
                    magnet = magnet,
                    provider = provider,
                    size = sizeMatch?.groupValues?.getOrNull(1),
                    seeders = seederMatch?.groupValues?.getOrNull(1)?.toIntOrNull(),
                    videoQuality = videoQuality(allText),
                    audioQualities = audioQualities(allText)
                )
            )
        }
    }
    return parsed.sortedWith(compareByDescending<StremioPlaybackSource> { it.seeders ?: -1 })
}

@Composable
fun StremioCatalogScreen(initialCatalogId: String? = null, onBack: () -> Unit, onPlay: (StremioPlaybackSource) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var catalogs by remember { mutableStateOf<List<AddonCatalogChoice>>(emptyList()) }
    var selectedCatalog by remember { mutableStateOf<AddonCatalogChoice?>(null) }
    var titles by remember { mutableStateOf<List<AddonTitleItem>>(emptyList()) }
    var selectedTitle by remember { mutableStateOf<AddonTitleItem?>(null) }
    var episodes by remember { mutableStateOf<List<AddonEpisodeItem>>(emptyList()) }
    var selectedEpisode by remember { mutableStateOf<AddonEpisodeItem?>(null) }
    var sources by remember { mutableStateOf<List<StremioPlaybackSource>>(emptyList()) }
    var searchText by remember { mutableStateOf("") }
    var submittedSearch by remember { mutableStateOf("") }
    var videoFilter by remember { mutableStateOf("All") }
    var audioFilter by remember { mutableStateOf("All") }
    var languageFilter by remember { mutableStateOf<String?>(null) }
    var loadingManifest by remember { mutableStateOf(true) }
    var loadingCatalog by remember { mutableStateOf(false) }
    var loadingEpisodes by remember { mutableStateOf(false) }
    var loadingSources by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var torrentioReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        loadingManifest = true
        error = ""
        try {
            val loaded = withContext(Dispatchers.IO) {
                val nuvio = fetchAddonJson(NUVIO_MANIFEST_URL)
                val torrentio = fetchAddonJson(TORRENTIO_MANIFEST_URL)
                val resources = torrentio.optJSONArray("resources") ?: JSONArray()
                val hasStream = (0 until resources.length()).any { index ->
                    when (val resource = resources.opt(index)) {
                        is String -> resource == "stream"
                        is JSONObject -> resource.optString("name") == "stream" || resource.optString("id") == "stream"
                        else -> false
                    }
                }
                val options = parseCatalogs(nuvio)
                if (options.isEmpty()) throw IOException("Nuvio did not advertise movie or series catalogs")
                if (!hasStream) throw IOException("Torrentio manifest did not advertise stream support")
                options
            }
            catalogs = loaded
            torrentioReady = true
            selectedCatalog = loaded.firstOrNull { it.id == initialCatalogId } ?: loaded.firstOrNull { it.id == "trending-movies" } ?: loaded.firstOrNull { it.type == "movie" } ?: loaded.firstOrNull()
        } catch (exception: Exception) {
            error = "Could not connect to Nuvio/Torrentio: ${exception.message ?: "check your connection"}"
        } finally {
            loadingManifest = false
        }
    }

    LaunchedEffect(selectedCatalog?.id, selectedCatalog?.type, submittedSearch, catalogs, languageFilter) {
        if (catalogs.isEmpty() || (submittedSearch.isBlank() && selectedCatalog == null)) return@LaunchedEffect
        loadingCatalog = true
        error = ""
        selectedTitle = null
        episodes = emptyList()
        selectedEpisode = null
        sources = emptyList()
        try {
            val currentCatalog = selectedCatalog ?: throw IOException("Select a catalog")
            titles = when {
                languageFilter == "Malayalam" || languageFilter == "Tamil" -> {
                    val popularId = if (currentCatalog.type == "series") "popular-series" else "popular-movies"
                    val popular = catalogs.firstOrNull { it.id == popularId } ?: currentCatalog
                    val query = listOfNotNull(languageFilter, submittedSearch.takeIf { it.isNotBlank() }).joinToString(" ")
                    loadCatalogItems(popular, query)
                }
                languageFilter != null -> {
                    val languageId = if (currentCatalog.type == "series") "series-by-language" else "movies-by-language"
                    val languageCatalog = catalogs.firstOrNull { it.id == languageId } ?: currentCatalog
                    loadCatalogItems(languageCatalog, submittedSearch, genre = languageFilter)
                }
                submittedSearch.isNotBlank() -> loadGlobalSearch(catalogs, submittedSearch)
                else -> loadCatalogItems(currentCatalog, "")
            }
        } catch (exception: Exception) {
            titles = emptyList()
            error = if (submittedSearch.isNotBlank()) {
                "Could not search all movie and series catalogs: " + (exception.message ?: "try again")
            } else {
                "Could not load catalog: " + (exception.message ?: "try again")
            }
        } finally {
            loadingCatalog = false
        }
    }

    fun selectTitle(title: AddonTitleItem) {
        selectedTitle = title
        selectedEpisode = null
        episodes = emptyList()
        sources = emptyList()
        error = ""
        videoFilter = "All"
        audioFilter = "All"
        if (title.type == "series") {
            loadingEpisodes = true
            scope.launch {
                try {
                    episodes = loadSeriesEpisodes(title.id)
                    if (episodes.isEmpty()) error = "No episodes are listed for this series."
                } catch (exception: Exception) {
                    error = "Could not load episodes: ${exception.message ?: "try again"}"
                } finally {
                    loadingEpisodes = false
                }
            }
        } else {
            loadingSources = true
            scope.launch {
                try {
                    sources = loadTorrentioStreams("movie", title.id)
                    videoFilter = when {
                        sources.any { it.videoQuality == "1080p" } -> "1080p"
                        sources.any { it.videoQuality == "720p" } -> "720p"
                        else -> "All"
                    }
                    if (sources.isEmpty()) error = "Torrentio has no streams for this title."
                } catch (exception: Exception) {
                    error = "Could not load Torrentio streams: ${exception.message ?: "try again"}"
                } finally {
                    loadingSources = false
                }
            }
        }
    }

    fun selectEpisode(episode: AddonEpisodeItem) {
        selectedEpisode = episode
        sources = emptyList()
        error = ""
        videoFilter = "All"
        audioFilter = "All"
        loadingSources = true
        scope.launch {
            try {
                sources = loadTorrentioStreams("series", episode.id)
                videoFilter = when {
                    sources.any { it.videoQuality == "1080p" } -> "1080p"
                    sources.any { it.videoQuality == "720p" } -> "720p"
                    else -> "All"
                }
                if (sources.isEmpty()) error = "Torrentio has no streams for this episode."
            } catch (exception: Exception) {
                error = "Could not load Torrentio streams: ${exception.message ?: "try again"}"
            } finally {
                loadingSources = false
            }
        }
    }

    BackHandler {
        if (selectedTitle != null) {
            selectedTitle = null
            selectedEpisode = null
            episodes = emptyList()
            sources = emptyList()
            error = ""
        } else onBack()
    }

    val availableVideo = listOf("4K", "1080p", "720p", "576p", "480p").filter { quality -> sources.any { it.videoQuality == quality } }
    val availableAudio = listOf("5.1", "7.1", "AAC", "Dolby", "DTS", "Dolby Atmos", "TrueHD", "FLAC", "Opus")
        .filter { quality -> sources.any { quality in it.audioQualities } }
    val filteredSources = sources.filter { source ->
        (videoFilter == "All" || source.videoQuality == videoFilter) && (audioFilter == "All" || audioFilter in source.audioQualities)
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070A12), Color(0xFF111827), Color(0xFF080B13))))
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Torrent Live Movies & Series", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Nuvio catalog · Torrent streams · In-app player", color = Color(0xFFB9C2D0), fontSize = 12.sp)
            }
            TextButton(onClick = onBack) { Text("Back", color = Color(0xFF13CFF0)) }
        }

        if (selectedTitle == null) {
            if (loadingManifest) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Connecting to Nuvio and Torrentio…", color = Color(0xFFB9C2D0))
                }
            }
            if (catalogs.isNotEmpty() && submittedSearch.isBlank()) {
                Text("MOVIES & SERIES CATEGORIES", color = Color(0xFF13CFF0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    catalogs.forEach { catalog ->
                        FilterPill(catalog.name, selectedCatalog?.id == catalog.id && selectedCatalog?.type == catalog.type) {
                            selectedCatalog = catalog
                            languageFilter = null
                            searchText = ""
                            submittedSearch = ""
                        }
                    }
                }
            }
            Text("BROWSE BY LANGUAGE", color = Color(0xFF13CFF0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                FilterPill("All", languageFilter == null) { languageFilter = null }
                listOf("Malayalam", "Tamil", "English", "Hindi").forEach { language ->
                    FilterPill(language, languageFilter == language) { languageFilter = language }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    label = { Text("Search all movies and series") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submittedSearch = searchText.trim() })
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { submittedSearch = searchText.trim() }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) { Text("Search") }
            }
            if (submittedSearch.isNotBlank()) {
                TextButton(onClick = { searchText = ""; submittedSearch = ""; error = "" }) { Text("Clear search", color = Color(0xFF13CFF0)) }
                Text("GLOBAL RESULTS · MOVIES + SERIES · ${titles.size}", color = Color(0xFF13CFF0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            if (loadingCatalog) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Loading titles…", color = Color(0xFFB9C2D0))
                }
            }
            if (!loadingCatalog && titles.isEmpty() && error.isEmpty()) Text(if (submittedSearch.isNotBlank()) "No movies or series found for \"$submittedSearch\"." else "No titles in this category yet.", color = Color(0xFFB9C2D0))
            titles.take(80).chunked(2).forEach { rowTitles ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowTitles.forEach { title ->
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A28))
                        ) {
                            Column(modifier = Modifier.padding(9.dp)) {
                                if (!title.poster.isNullOrBlank()) {
                                    AsyncImage(
                                        model = title.poster,
                                        contentDescription = title.name + " poster",
                                        modifier = Modifier.fillMaxWidth().height(218.dp).clip(RoundedCornerShape(13.dp)).clickable { selectTitle(title) },
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().height(218.dp).clip(RoundedCornerShape(13.dp))
                                            .background(Brush.linearGradient(listOf(Color(0xFF18405B), Color(0xFF302043), Color(0xFF111827))))
                                            .clickable { selectTitle(title) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(title.name, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                                    }
                                }
                                Text(title.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().clickable { selectTitle(title) }.padding(top = 9.dp))
                                Text(listOfNotNull(if (title.type == "series") "Series" else "Movie", title.releaseInfo).joinToString(" · "), color = Color(0xFFB9C2D0), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp, bottom = 3.dp))
                            }
                        }
                    }
                    if (rowTitles.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            TextButton(onClick = {
                selectedTitle = null
                selectedEpisode = null
                episodes = emptyList()
                sources = emptyList()
                error = ""
            }) { Text("‹ Browse", color = Color(0xFF13CFF0)) }
            selectedTitle?.let { title ->
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF121827)), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().height(330.dp)) {
                        if (!title.poster.isNullOrBlank()) {
                            AsyncImage(model = title.poster, contentDescription = title.name + " poster", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF18405B), Color(0xFF302043), Color(0xFF111827)))))
                        }
                        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99070A12), Color(0xF5070A12)))))
                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(if (title.type == "series") "SERIES" else "MOVIE", color = Color(0xFF13CFF0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(title.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            title.releaseInfo?.let { Text(it, color = Color(0xFFD6DCE7), fontSize = 13.sp) }
                        }
                    }
                }
            }
            if (selectedTitle?.type == "series") {
                Text("EPISODES", color = Color(0xFF13CFF0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (loadingEpisodes) CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                episodes.take(100).forEach { episode ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { selectEpisode(episode) }, colors = CardDefaults.cardColors(containerColor = if (selectedEpisode?.id == episode.id) Color(0xFF263449) else Color(0xFF1B1B1F))) {
                        Text("S${episode.season} · E${episode.episode}  ${episode.name}", color = Color.White, modifier = Modifier.padding(12.dp))
                    }
                }
            }
            if (loadingSources) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Finding Torrentio streams…", color = Color(0xFFB9C2D0))
                }
            }
            if (sources.isNotEmpty()) {
                if (videoFilter != "All") Text("Recommended in-app quality: $videoFilter. Choose All to see every resolution.", color = Color(0xFFB9C2D0), fontSize = 12.sp)
                Text("VIDEO QUALITY", color = Color(0xFF75B7FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    FilterPill("All", videoFilter == "All") { videoFilter = "All" }
                    availableVideo.forEach { quality -> FilterPill(quality, videoFilter == quality) { videoFilter = quality } }
                }
                Text("AUDIO QUALITY", color = Color(0xFFFFB86B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    FilterPill("All", audioFilter == "All") { audioFilter = "All" }
                    availableAudio.forEach { quality -> FilterPill(quality, audioFilter == quality) { audioFilter = quality } }
                }
                Text("Sources · ${filteredSources.size}", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Higher seed counts usually buffer better; try another source if playback stalls.", color = Color(0xFFB9C2D0), fontSize = 12.sp)
                filteredSources.forEach { source ->
                    SourceCard(source, { onPlay(source) }, {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Magnet link", source.magnet))
                        Toast.makeText(context, "Magnet link copied", Toast.LENGTH_SHORT).show()
                    })
                }
                if (filteredSources.isEmpty()) Text("No sources match these quality filters.", color = Color(0xFFB9C2D0))
            }
        }

        if (error.isNotBlank()) Surface(color = Color(0xFF321E27), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(error, color = Color(0xFFFF8EA1), modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(modifier = Modifier.padding(end = 7.dp, bottom = 4.dp).clickable(onClick = onClick), shape = RoundedCornerShape(999.dp), color = if (selected) Color(0xFF13CFF0) else Color(0xFF20242D)) {
        Text(label, color = if (selected) Color(0xFF061118) else Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

@Composable
private fun SourceCard(source: StremioPlaybackSource, onPlay: () -> Unit, onCopy: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1B1F)), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(source.title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text(listOfNotNull(source.provider, source.seeders?.let { "$it seeders" }, source.size).joinToString(" · "), color = Color(0xFFB9C2D0), fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QualityBadge("VIDEO", source.videoQuality, Color(0xFF75B7FF))
                QualityBadge("AUDIO", source.audioQualities.joinToString(" · "), Color(0xFFFFB86B))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onPlay, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 7.dp, vertical = 8.dp)) { Text("▶ Play in app", fontSize = 12.sp) }
                TextButton(onClick = onCopy, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)) { Text("Copy", fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun QualityBadge(label: String, value: String, tint: Color) {
    Surface(color = Color(0xFF11151C), shape = RoundedCornerShape(10.dp)) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, color = tint, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
