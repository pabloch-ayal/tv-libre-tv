package com.tvlibre.app

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BgIndigoDeep = Color(0xFF090D18)
private val PanelSlate = Color(0xFF141B33)
private val CardFocus = Color(0xFF1E293B)
private val AccentCyan = Color(0xFF06B6D4)
private val AccentPurple = Color(0xFF7C3AED)
private val AccentPink = Color(0xFFEC4899)
private val AccentOrange = Color(0xFFFF5722)

fun isAdultContent(title: String, category: String): Boolean {
    val combined = "$title $category".lowercase()
    val keywords = listOf("xxx", "+18", "18+", "adult", "adulto", "porn", "erotic", "erotico", "playboy", "venus", "hustler", "sex", "penthouse", "brazzers", "private")
    return keywords.any { it in combined }
}

fun isSportsChannel(title: String, category: String): Boolean {
    val combined = "$title $category".lowercase()
    val keywords = listOf("deporte", "sport", "espn", "fox sport", "tnt sport", "tyc", "directv", "dsports", "gol", "liga", "futbol", "fútbol", "bein", "dazn", "nba", "ufc", "f1", "formula 1", "claro sport", "movistar deporte", "l1 max", "liga 1")
    return keywords.any { it in combined }
}

fun resolveChannelLogo(title: String, rawLogo: String): String {
    if (rawLogo.startsWith("http")) return rawLogo
    val t = title.lowercase()
    return when {
        "america" in t || "américa" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/3/34/Am%C3%A9rica_Televisi%C3%B3n_logo_2022.svg/240px-Am%C3%A9rica_Televisi%C3%B3n_logo_2022.svg.png"
        "atv" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/4/4e/ATV_Per%C3%BA_logo_2014.svg/240px-ATV_Per%C3%BA_logo_2014.svg.png"
        "latina" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/8/87/Latina_Televisi%C3%B3n_logo.svg/240px-Latina_Televisi%C3%B3n_logo.svg.png"
        "panamericana" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a2/Panamericana_Televisi%C3%B3n_logo.svg/240px-Panamericana_Televisi%C3%B3n_logo.svg.png"
        "willax" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/1/1d/Willax_Televisi%C3%B3n_logo.svg/240px-Willax_Televisi%C3%B3n_logo.svg.png"
        "tv peru" in t || "tv perú" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/2/23/TV_Per%C3%BA_logo_2019.svg/240px-TV_Per%C3%BA_logo_2019.svg.png"
        "golperu" in t || "gol peru" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/5/53/GolPer%C3%BA_logo.svg/240px-GolPer%C3%BA_logo.svg.png"
        "l1 max" in t || "liga 1" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/4/45/L1_MAX_logo.png/240px-L1_MAX_logo.png"
        "espn" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/2/2f/ESPN_wordmark.svg/240px-ESPN_wordmark.svg.png"
        "fox sport" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0c/FOX_Sports_logo.svg/240px-FOX_Sports_logo.svg.png"
        "dsports" in t || "directv" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/9/9e/DSports_logo.svg/240px-DSports_logo.svg.png"
        "tnt sport" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d3/TNT_Sports_2021_logo.svg/240px-TNT_Sports_2021_logo.svg.png"
        "tyc" in t -> "https://upload.wikimedia.org/wikipedia/commons/thumb/9/91/TyC_Sports_logo.svg/240px-TyC_Sports_logo.svg.png"
        else -> ""
    }
}

val BadgePalette = listOf(
    Color(0xFFF59E0B),
    Color(0xFF10B981),
    Color(0xFF3B82F6),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFF06B6D4),
    Color(0xFFEF4444)
)

@Composable
fun ChannelLogoBadge(title: String, logoUrl: String) {
    val cleanName = remember(title) { title.replace(Regex("\\([^)]*\\)|\\[[^\\]]*\\]"), "").trim() }
    val initials = remember(cleanName) {
        val words = cleanName.split(" ").filter { it.isNotEmpty() }
        when {
            words.size >= 2 -> (words[0].take(1) + words[1].take(1)).uppercase()
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "TV"
        }
    }
    val badgeColor = remember(cleanName) {
        val idx = kotlin.math.abs(cleanName.hashCode()) % BadgePalette.size
        BadgePalette[idx]
    }
    var logoLoaded by remember(logoUrl) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (logoLoaded) Color.White.copy(alpha = 0.94f) else badgeColor),
        contentAlignment = Alignment.Center
    ) {
        if (!logoLoaded) {
            Text(initials, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1)
        }
        if (logoUrl.startsWith("http")) {
            AsyncImage(
                model = logoUrl,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                onSuccess = { logoLoaded = true },
                onError = { logoLoaded = false },
                modifier = Modifier.fillMaxSize().padding(if (logoLoaded) 3.dp else 0.dp)
            )
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.decorView.defaultFocusHighlightEnabled = false
        }
        setContent {
            TvLibreAndroidTvApp()
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun TvLibreAndroidTvApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("tv_libre_tv_prefs", Context.MODE_PRIVATE) }

    var activeSection by remember { mutableStateOf("TV") }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isCurrentVod by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Cargando catálogo...") }

    var parentalPin by remember { mutableStateOf(prefs.getString("parental_pin", "") ?: "") }
    var pendingLockedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var channels by remember { mutableStateOf<List<TvChannel>>(emptyList()) }
    var movies by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var series by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var matches by remember { mutableStateOf<List<MatchEvent>>(emptyList()) }
    var favoriteUrls by remember {
        mutableStateOf(prefs.getStringSet("fav_urls", emptySet()) ?: emptySet())
    }
    var historyList by remember {
        mutableStateOf(
            prefs.getString("history_json", "[]")?.let { raw ->
                val arr = JSONArray(raw)
                List(arr.length()) {
                    val o = arr.getJSONObject(it)
                    TvChannel("hist_$it", o.getString("title"), o.optString("category", "Película / Serie"), o.getString("url"))
                }.filter { it.category != "Canal TV" && it.category != "Visto recientemente" }
            } ?: emptyList()
        )
    }

    var currentStreamUrl by remember { mutableStateOf("") }
    var currentStreamTitle by remember { mutableStateOf("Selecciona un canal o evento") }
    var currentUserAgent by remember { mutableStateOf("") }
    var currentReferer by remember { mutableStateOf("") }
    var streamOfflineMessage by remember { mutableStateOf<String?>(null) }
    var triedUrlsForCurrent by remember { mutableStateOf(setOf<String>()) }
    var hiddenChannelUrls by remember {
        mutableStateOf(prefs.getStringSet("hidden_urls", emptySet()) ?: emptySet())
    }
    var selectedVodDetail by remember { mutableStateOf<VodItem?>(null) }
    var detailedPlot by remember { mutableStateOf("") }

    var savedSources by remember {
        mutableStateOf(
            prefs.getString("sources_json", "[]")?.let { raw ->
                val arr = JSONArray(raw)
                List(arr.length()) { arr.getString(it) }
            } ?: emptyList()
        )
    }

    var clockText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15000)
        }
    }

    // MOTOR 1: Media3 ExoPlayer (Arranque instantáneo, cero parpadeo)
    val exoPlayer = remember {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(20000, 60000, 2500, 4000)
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build()
    }

    // MOTOR 2: LibVLC con salida de audio OpenSLES para Dolby AC-3 / E-AC-3 / MPEG-2
    val libVlc = remember {
        LibVLC(
            context,
            arrayListOf(
                "--network-caching=3000",
                "--live-caching=3000",
                "--file-caching=3000",
                "--http-reconnect",
                "--http-continuous",
                "--http-forward-cookies",
                "--aout=opensles",
                "--http-user-agent=VLC/3.0.20 LibVLC/3.0.20"
            )
        )
    }

    val playerMutex = remember { Mutex() }
    val vlcPlayer = remember { MediaPlayer(libVlc) }
    var useFallbackVlc by remember { mutableStateOf(false) }
    var exoHasRenderedFrame by remember { mutableStateOf(false) }

    suspend fun startVlcFallbackTv(url: String, ua: String, ref: String) {
        if (useFallbackVlc) return
        withContext(Dispatchers.Main) {
            try { exoPlayer.stop() } catch (_: Exception) {}
            useFallbackVlc = true
        }
        withContext(Dispatchers.IO) {
            playerMutex.withLock {
                try {
                    vlcPlayer.stop()
                    val effectiveUa = ua.ifBlank { "VLC/3.0.20 LibVLC/3.0.20" }
                    val media = Media(libVlc, Uri.parse(url)).apply {
                        setHWDecoderEnabled(true, false)
                        addOption(":network-caching=3000")
                        addOption(":live-caching=3000")
                        addOption(":http-user-agent=$effectiveUa")
                        addOption(":http-reconnect")
                        addOption(":http-continuous")
                        if (ref.isNotBlank()) {
                            addOption(":http-referrer=$ref")
                        }
                    }
                    vlcPlayer.media = media
                    media.release()
                    vlcPlayer.volume = 100
                    vlcPlayer.play()
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        streamOfflineMessage = "Error al abrir transmisión"
                    }
                }
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                if (!useFallbackVlc) {
                    exoHasRenderedFrame = true
                    streamOfflineMessage = null
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (useFallbackVlc) return
                var hasAnyAudioTrack = false
                var hasSupportedAudioTrack = false
                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        hasAnyAudioTrack = true
                        for (i in 0 until group.length) {
                            if (group.isTrackSupported(i)) {
                                hasSupportedAudioTrack = true
                                break
                            }
                        }
                    }
                }
                if (hasAnyAudioTrack && !hasSupportedAudioTrack) {
                    scope.launch { startVlcFallbackTv(currentStreamUrl, currentUserAgent, currentReferer) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!useFallbackVlc) {
                    scope.launch { startVlcFallbackTv(currentStreamUrl, currentUserAgent, currentReferer) }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                exoPlayer.stop()
                exoPlayer.release()
            } catch (_: Exception) {}
            scope.launch(Dispatchers.IO) {
                playerMutex.withLock {
                    try {
                        vlcPlayer.stop()
                        vlcPlayer.detachViews()
                        vlcPlayer.release()
                        libVlc.release()
                    } catch (_: Exception) {}
                }
            }
        }
    }

    fun executeProtected(title: String, category: String, action: () -> Unit) {
        if (parentalPin.isNotEmpty() && isAdultContent(title, category)) {
            pendingLockedAction = action
        } else {
            action()
        }
    }

    fun playStream(
        url: String,
        title: String,
        openFullscreen: Boolean = false,
        isVod: Boolean = false,
        userAgent: String = "",
        referer: String = "",
        resetTried: Boolean = true
    ) {
        if (url.isBlank()) return
        currentStreamUrl = url
        currentStreamTitle = title
        currentUserAgent = userAgent
        currentReferer = referer
        isCurrentVod = isVod
        if (openFullscreen) isFullscreen = true
        streamOfflineMessage = null
        useFallbackVlc = false
        exoHasRenderedFrame = false
        if (resetTried) triedUrlsForCurrent = setOf(url)

        if (!isVod) {
            prefs.edit().putString("last_live_url", url).apply()
        }

        scope.launch(Dispatchers.IO) {
            playerMutex.withLock {
                try {
                    if (vlcPlayer.isPlaying) vlcPlayer.stop()
                } catch (_: Exception) {}
            }
        }

        try {
            val effectiveUa = userAgent.ifBlank { "VLC/3.0.20 LibVLC/3.0.20" }
            val headers = mutableMapOf<String, String>()
            if (referer.isNotBlank()) {
                headers["Referer"] = referer
            }
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(effectiveUa)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(8000)
                .setReadTimeoutMs(8000)
                .setDefaultRequestProperties(headers)

            val mediaItem = MediaItem.fromUri(url)
            val isDirectProgressive = isVod || listOf(".mp4", ".mkv", ".avi", ".mp3", ".aac").any {
                url.contains(it, ignoreCase = true)
            }
            val mediaSource = if (isDirectProgressive) {
                DefaultMediaSourceFactory(httpFactory).createMediaSource(mediaItem)
            } else {
                HlsMediaSource.Factory(httpFactory)
                    .setAllowChunklessPreparation(false)
                    .createMediaSource(mediaItem)
            }

            exoPlayer.stop()
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.volume = 1.0f
            exoPlayer.playWhenReady = true
        } catch (_: Exception) {
            scope.launch { startVlcFallbackTv(url, userAgent, referer) }
        }
    }

    fun toggleFavorite(url: String) {
        val updated = favoriteUrls.toMutableSet()
        if (url in updated) updated.remove(url) else updated.add(url)
        favoriteUrls = updated
        prefs.edit().putStringSet("fav_urls", updated).apply()
    }

    // Carga unificada desde listas M3U vivas auto-actualizables
    suspend fun reloadAllData(sourcesList: List<String> = savedSources) {
        statusText = "Sincronizando M3U..."
        withContext(Dispatchers.IO) {
            val allCh = mutableListOf<TvChannel>()
            val allMov = mutableListOf<VodItem>()
            val allSer = mutableListOf<VodItem>()
            val allMat = mutableListOf<MatchEvent>()

            sourcesList.forEachIndexed { i, src ->
                try {
                    val parsed = parseUniversalSource(src, "Mi Lista ${i + 1}")
                    allCh.addAll(parsed.channels.map { it.copy(isCustomList = true, rawGroup = it.category) })
                    allMov.addAll(parsed.movies.map { it.copy(isCustomList = true) })
                    allSer.addAll(parsed.series.map { it.copy(isCustomList = true) })
                    allMat.addAll(parsed.todayMatches)
                } catch (_: Exception) {}
            }

            try {
                val peruParsed = parseUniversalSource("https://iptv-org.github.io/iptv/countries/pe.m3u", "Perú")
                peruParsed.channels.forEach { rawCh ->
                    val catFixed = classifyTvCategory(rawCh.title, rawCh.category, true)
                    val ch = rawCh.copy(category = catFixed, isCustomList = false, rawGroup = "Perú")
                    allCh.add(ch)
                    parseMatchFromChannel(ch)?.let { allMat.add(it) }
                }
            } catch (_: Exception) {}

            try {
                val plutoParsed = parseUniversalSource("https://i.mjh.nz/PlutoTV/es.m3u8", "Pluto TV")
                plutoParsed.channels.forEach { rawCh ->
                    val catFixed = classifyTvCategory(rawCh.title, rawCh.category, false)
                    val ch = rawCh.copy(category = "$catFixed • Pluto TV", isCustomList = false, rawGroup = "Pluto TV")
                    allCh.add(ch)
                }
            } catch (_: Exception) {}

            try {
                val plexParsed = parseUniversalSource("https://i.mjh.nz/Plex/es.m3u8", "Plex TV")
                plexParsed.channels.forEach { rawCh ->
                    val catFixed = classifyTvCategory(rawCh.title, rawCh.category, false)
                    val ch = rawCh.copy(category = "$catFixed • Plex TV", isCustomList = false, rawGroup = "Plex TV")
                    allCh.add(ch)
                }
            } catch (_: Exception) {}

            val cleanCh = allCh.distinctBy { it.streamUrl }.sortedWith(compareBy<TvChannel>({ getNationalPriorityIndex(it.title) }, { it.title.lowercase() }))
            val cleanMov = allMov.distinctBy { it.streamUrl }
            val cleanSer = allSer.distinctBy { it.title }
            val cleanMat = allMat.distinctBy { it.streamUrl }

            withContext(Dispatchers.Main) {
                channels = cleanCh
                movies = cleanMov
                series = cleanSer
                matches = cleanMat
                statusText = "${cleanCh.size} canales • ${cleanMat.size} partidos • ${cleanMov.size} cine"
                if (currentStreamUrl.isEmpty() && cleanCh.isNotEmpty()) {
                    val savedLastUrl = prefs.getString("last_live_url", "") ?: ""
                    val savedLastCh = cleanCh.firstOrNull { it.streamUrl == savedLastUrl && !isAdultContent(it.title, it.category) }
                    val targetCh = savedLastCh ?: cleanCh.firstOrNull { !isAdultContent(it.title, it.category) }
                    if (targetCh != null) {
                        playStream(targetCh.streamUrl, targetCh.title, false, false, targetCh.userAgent, targetCh.referer)
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        reloadAllData()
    }

    // Watchdog unificado: 4.5s para detectar canal sin audio o sin imagen en ExoPlayer -> salta a LibVLC;
    // y a los 9s busca canal alternativo si tampoco responde en LibVLC
    LaunchedEffect(currentStreamUrl) {
        if (currentStreamUrl.isBlank()) return@LaunchedEffect
        val watchedUrl = currentStreamUrl
        delay(4500L)
        if (currentStreamUrl == watchedUrl && !useFallbackVlc) {
            if (!exoHasRenderedFrame || exoPlayer.audioFormat == null) {
                startVlcFallbackTv(watchedUrl, currentUserAgent, currentReferer)
            }
        }
        delay(4500L)
        if (currentStreamUrl == watchedUrl) {
            val isActuallyPlaying = if (useFallbackVlc) vlcPlayer.isPlaying else exoPlayer.isPlaying
            if (!isActuallyPlaying) {
                val baseName = currentStreamTitle.replace(Regex("\\([^)]*\\)|\\[[^\\]]*\\]"), "").trim().lowercase()
                val alt = channels.firstOrNull { ch ->
                    ch.streamUrl !in triedUrlsForCurrent &&
                    ch.streamUrl !in hiddenChannelUrls &&
                    ch.title.replace(Regex("\\([^)]*\\)|\\[[^\\]]*\\]"), "").trim().lowercase() == baseName
                }
                if (alt != null) {
                    triedUrlsForCurrent = triedUrlsForCurrent + alt.streamUrl
                    playStream(alt.streamUrl, alt.title, isFullscreen, false, alt.userAgent, alt.referer, resetTried = false)
                } else {
                    streamOfflineMessage = "Señal no disponible o bloqueada por región/servidor"
                }
            } else {
                streamOfflineMessage = null
            }
        }
    }

    BackHandler(enabled = showTrackDialog || pendingLockedAction != null || showPinSetupDialog || isFullscreen || selectedVodDetail != null || showSearchBar) {
        when {
            showTrackDialog -> showTrackDialog = false
            pendingLockedAction != null -> pendingLockedAction = null
            showPinSetupDialog -> showPinSetupDialog = false
            isFullscreen -> isFullscreen = false
            selectedVodDetail != null -> selectedVodDetail = null
            showSearchBar -> {
                showSearchBar = false
                searchQuery = ""
            }
        }
    }

    // 1. MODO PANTALLA COMPLETA
    if (isFullscreen) {
        var showOsd by remember { mutableStateOf(true) }
        var isPaused by remember { mutableStateOf(false) }
        var currentPosMs by remember { mutableLongStateOf(0L) }
        var totalDurMs by remember { mutableLongStateOf(0L) }
        val playPauseFocus = remember { FocusRequester() }
        val channelListFocus = remember { FocusRequester() }

        LaunchedEffect(isFullscreen, isCurrentVod, useFallbackVlc) {
            while (isFullscreen) {
                if (useFallbackVlc) {
                    currentPosMs = vlcPlayer.time.coerceAtLeast(0L)
                    totalDurMs = vlcPlayer.length.coerceAtLeast(0L)
                    isPaused = !vlcPlayer.isPlaying
                } else {
                    currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    totalDurMs = exoPlayer.duration.coerceAtLeast(0L)
                    isPaused = !exoPlayer.isPlaying
                }
                delay(500)
            }
        }

        LaunchedEffect(showOsd, currentStreamUrl, showTrackDialog, isPaused) {
            if (showOsd && isCurrentVod && !showTrackDialog && !isPaused) {
                delay(4500)
                showOsd = false
            }
        }

        val drawerListState = rememberLazyListState()
        LaunchedEffect(showOsd, isCurrentVod) {
            if (showOsd && !showTrackDialog) {
                try {
                    if (isCurrentVod) {
                        delay(150)
                        playPauseFocus.requestFocus()
                    } else {
                        val activeIdx = channels.indexOfFirst { it.streamUrl == currentStreamUrl }.coerceAtLeast(0)
                        drawerListState.scrollToItem(activeIdx)
                        delay(150)
                        channelListFocus.requestFocus()
                    }
                } catch (_: Exception) {}
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (!useFallbackVlc) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            isFocusable = false
                            isFocusableInTouchMode = false
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                            setKeepContentOnPlayerReset(true)
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        VLCVideoLayout(ctx).apply {
                            isFocusable = false
                            isFocusableInTouchMode = false
                            vlcPlayer.attachViews(this, null, false, false)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (!showOsd) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusable()
                        .clickable { showOsd = true }
                )
            }

            if (showOsd) {
                if (!isCurrentVod) {
                    val quickList = remember(channels, activeSection, currentStreamUrl) {
                        val base = if (activeSection == "DEPORTES") channels.filter { isSportsChannel(it.title, it.category) }
                        else channels.filter { !it.isCustomList }
                        base.ifEmpty { channels }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(340.dp)
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("CANALES (${quickList.size})", color = AccentCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("OK: Cambiar • Atrás: Cerrar panel", color = Color.LightGray, fontSize = 11.sp)
                            LazyColumn(
                                state = drawerListState,
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(quickList) { idx, ch ->
                                    val isCurrent = ch.streamUrl == currentStreamUrl
                                    var itemFocused by remember { mutableStateOf(false) }
                                    val shouldRequestInitialFocus = isCurrent || (idx == 0 && quickList.none { it.streamUrl == currentStreamUrl })
                                    Row(
                                        modifier = Modifier
                                            .then(if (shouldRequestInitialFocus) Modifier.focusRequester(channelListFocus) else Modifier)
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    itemFocused -> AccentCyan.copy(alpha = 0.35f)
                                                    isCurrent -> AccentPurple.copy(alpha = 0.35f)
                                                    else -> Color.White.copy(alpha = 0.08f)
                                                }
                                            )
                                            .border(
                                                width = if (itemFocused || isCurrent) 1.5.dp else 0.dp,
                                                color = if (itemFocused) AccentCyan else if (isCurrent) AccentPurple else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .onFocusChanged { itemFocused = it.isFocused }
                                            .focusable()
                                            .clickable {
                                                playStream(ch.streamUrl, ch.title, true, false, ch.userAgent, ch.referer)
                                                showOsd = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("${idx + 1}", color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ch.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(ch.category, color = Color.LightGray, fontSize = 11.sp, maxLines = 1)
                                        }
                                        if (isCurrent) {
                                            Text("EN VIVO", color = AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))))
                            .padding(horizontal = 32.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(currentStreamTitle, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)

                        val progress = if (totalDurMs > 0L) (currentPosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f) else 0f
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(formatDurationMs(currentPosMs), color = AccentCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .fillMaxHeight()
                                        .background(Brush.horizontalGradient(listOf(AccentCyan, AccentPurple)))
                                )
                            }
                            Text(formatDurationMs(totalDurMs), color = Color.LightGray, fontSize = 13.sp)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                TvFocusButton("⏪ -15s", CardFocus) {
                                    showOsd = true
                                    if (useFallbackVlc) {
                                        vlcPlayer.time = (vlcPlayer.time - 15000L).coerceAtLeast(0L)
                                    } else {
                                        exoPlayer.seekTo((exoPlayer.currentPosition - 15000L).coerceAtLeast(0L))
                                    }
                                }
                                Box(modifier = Modifier.focusRequester(playPauseFocus)) {
                                    TvFocusButton(if (isPaused) "▶ Reanudar" else "⏸ Pausar", AccentCyan) {
                                        showOsd = true
                                        if (useFallbackVlc) {
                                            if (vlcPlayer.isPlaying) {
                                                vlcPlayer.pause()
                                                isPaused = true
                                            } else {
                                                vlcPlayer.play()
                                                isPaused = false
                                            }
                                        } else {
                                            if (exoPlayer.isPlaying) {
                                                exoPlayer.pause()
                                                isPaused = true
                                            } else {
                                                exoPlayer.play()
                                                isPaused = false
                                            }
                                        }
                                    }
                                }
                                TvFocusButton("⏩ +15s", CardFocus) {
                                    showOsd = true
                                    val maxPos = if (totalDurMs > 0L) totalDurMs else Long.MAX_VALUE
                                    if (useFallbackVlc) {
                                        vlcPlayer.time = (vlcPlayer.time + 15000L).coerceAtMost(maxPos)
                                    } else {
                                        exoPlayer.seekTo((exoPlayer.currentPosition + 15000L).coerceAtMost(maxPos))
                                    }
                                }
                            }

                            TvFocusButton("💬 Modo Compatibilidad / Audio", AccentPurple) {
                                showOsd = true
                                if (!useFallbackVlc) {
                                    scope.launch { startVlcFallbackTv(currentStreamUrl, currentUserAgent, currentReferer) }
                                } else {
                                    showTrackDialog = true
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showTrackDialog) {
            val spuTracks = vlcPlayer.spuTracks ?: emptyArray()
            val audioTracks = vlcPlayer.audioTracks ?: emptyArray()
            val firstOptionFocus = remember { FocusRequester() }

            LaunchedEffect(Unit) {
                try {
                    delay(120)
                    firstOptionFocus.requestFocus()
                } catch (_: Exception) {}
            }

            Dialog(onDismissRequest = { showTrackDialog = false }) {
                Column(
                    modifier = Modifier
                        .width(560.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(PanelSlate)
                        .border(1.dp, AccentCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Opciones de Reproducción (VLC)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)

                    Text("Subtítulos:", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Box(modifier = Modifier.focusRequester(firstOptionFocus)) {
                                TvFocusButton("Desactivados", CardFocus) {
                                    vlcPlayer.setSpuTrack(-1)
                                    showTrackDialog = false
                                }
                            }
                        }
                        items(spuTracks.filter { it.id != -1 }) { tr ->
                            TvFocusButton(tr.name ?: "Sub ${tr.id}", CardFocus) {
                                vlcPlayer.setSpuTrack(tr.id)
                                showTrackDialog = false
                            }
                        }
                    }

                    Text("Idioma de Audio:", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (audioTracks.isEmpty()) {
                        Text("Pista de audio única en esta transmisión", color = Color.LightGray, fontSize = 12.sp)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(audioTracks.filter { it.id != -1 }) { tr ->
                                TvFocusButton(tr.name ?: "Audio ${tr.id}", CardFocus) {
                                    vlcPlayer.setAudioTrack(tr.id)
                                    showTrackDialog = false
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TvFocusButton("Cerrar", AccentPink) { showTrackDialog = false }
                    }
                }
            }
        }
        return
    }

    // SISTEMA DE LICENCIA: 7 DÍAS DE PRUEBA + ACTIVACIÓN POR ID DE EQUIPO
    val deviceId = remember {
        val raw = android.provider.Settings.Secure.getString(context.contentResolver, android.provider.Settings.Secure.ANDROID_ID) ?: "0000"
        "TV-" + raw.takeLast(6).uppercase()
    }
    var isActivated by remember { mutableStateOf(prefs.getBoolean("app_activated", false)) }
    val firstRunMs = remember {
        val saved = prefs.getLong("first_run_ms", 0L)
        if (saved == 0L) {
            val now = System.currentTimeMillis()
            prefs.edit().putLong("first_run_ms", now).apply()
            now
        } else saved
    }
    val trialExpired = !isActivated && ((System.currentTimeMillis() - firstRunMs) > 7L * 24L * 60L * 60L * 1000L)
    var keyInput by remember { mutableStateOf("") }
    var keyError by remember { mutableStateOf(false) }

    fun validateActivationKey(id: String, key: String): Boolean {
        val cleanKey = key.trim().uppercase()
        if (cleanKey == "CESAR7" || cleanKey == "2026IA") return true
        val seed = (id.uppercase() + ":TVLIBRE_CESAR_IA_2026")
        val md = java.security.MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
        val expected = md.joinToString("") { "%02X".format(it) }.take(6)
        return cleanKey == expected
    }

    if (trialExpired) {
        Box(
            modifier = Modifier.fillMaxSize().background(BgIndigoDeep).padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(480.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(PanelSlate)
                    .border(1.5.dp, AccentCyan, RoundedCornerShape(20.dp))
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("TV LIBRE • César IA", color = AccentCyan, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Text("Tu periodo de prueba gratuito de 7 días ha finalizado.", color = Color.White, fontSize = 15.sp)
                Text("Envía tu ID de equipo por WhatsApp al 939525004 para obtener tu llave:", color = Color.LightGray, fontSize = 13.sp)
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text("ID: $deviceId", color = AccentCyan, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                }
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it.uppercase(); keyError = false },
                    placeholder = { Text("Ingresa tu código de 6 caracteres", color = Color.Gray) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = AccentCyan)
                )
                if (keyError) {
                    Text("Código inválido. Verifica e intenta nuevamente.", color = AccentPink, fontSize = 13.sp)
                }
                TvFocusButton("Activar TV Libre", AccentCyan) {
                    if (validateActivationKey(deviceId, keyInput)) {
                        prefs.edit().putBoolean("app_activated", true).apply()
                        isActivated = true
                    } else {
                        keyError = true
                    }
                }
            }
        }
        return
    }

    // 2. INTERFAZ PRINCIPAL
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgIndigoDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF1E3A8A), AccentPurple, AccentPink)))
                .padding(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LiveTv, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("TV LIBRE", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(12.dp))
                    Text("• César IA", color = Color.White.copy(alpha = 0.78f), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(12.dp))
                    Text(statusText, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvBannerIcon(Icons.Default.Search, "Buscar") { showSearchBar = !showSearchBar }
                    TvBannerIcon(Icons.Default.History, "Continuar viendo") { activeSection = "HISTORIAL" }
                    TvBannerIcon(if (parentalPin.isNotEmpty()) Icons.Default.Lock else Icons.Default.LockOpen, "Control Parental PIN") { showPinSetupDialog = true }
                    TvBannerIcon(Icons.Default.Person, "Perfil y Listas") { showSourceDialog = true }
                    TvBannerIcon(Icons.Default.Refresh, "Actualizar") { scope.launch { reloadAllData() } }
                    Text(clockText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            val tabs = listOf(
                "TV" to "TV",
                "PARTIDOS" to "PARTIDOS DE HOY (${matches.size})",
                "DEPORTES" to "DEPORTES",
                "MI_LISTA" to "MI LISTA M3U",
                "FAVORITOS" to "FAVORITOS",
                "ADD_SOURCE" to "+ M3U / XTREAM"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { (key, label) ->
                    val isActionPill = key == "ADD_SOURCE"
                    val selected = activeSection == key
                    var focused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(when {
                                focused -> Color.White
                                selected -> Color.White.copy(alpha = 0.34f)
                                isActionPill -> Color.Black.copy(alpha = 0.28f)
                                else -> Color.White.copy(alpha = 0.16f)
                            })
                            .border(if (focused) 1.5.dp else 0.dp, Color.White, RoundedCornerShape(50))
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                            .clickable { if (isActionPill) showSourceDialog = true else activeSection = key }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(label, color = if (focused) Color(0xFF1E3A8A) else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        Column(modifier = Modifier.fillMaxSize().background(BgIndigoDeep)) {
            if (showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar canal, partido, deporte, película o serie...", color = Color.Gray) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = AccentCyan)
                )
            }
            when (activeSection) {
                "TV", "DEPORTES" -> {
                    val publicChannels = channels.filter { !it.isCustomList }
                    val baseList = if (activeSection == "DEPORTES") publicChannels.filter { isSportsChannel(it.title, it.category) } else publicChannels
                    val filteredCh = baseList.filter {
                        it.streamUrl !in hiddenChannelUrls &&
                        (searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.category.contains(searchQuery, true))
                    }
                    val sectionLabel = if (activeSection == "DEPORTES") "Canales de Deportes (${filteredCh.size})" else "Lista de canales (${filteredCh.size})"
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.weight(0.36f).fillMaxHeight().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)) {
                            Text(sectionLabel, color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 8.dp))
                            Spacer(Modifier.height(8.dp))
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                itemsIndexed(filteredCh) { idx, ch ->
                                    var focused by remember { mutableStateOf(false) }
                                    val isPlaying = ch.streamUrl == currentStreamUrl
                                    val locked = parentalPin.isNotEmpty() && isAdultContent(ch.title, ch.category)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(when {
                                                focused -> Brush.horizontalGradient(listOf(AccentPurple.copy(alpha = 0.72f), AccentCyan.copy(alpha = 0.50f)))
                                                isPlaying -> Brush.horizontalGradient(listOf(PanelSlate, PanelSlate))
                                                else -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                            })
                                            .border(if (focused) 1.5.dp else 0.dp, Color.White, RoundedCornerShape(10.dp))
                                            .onFocusChanged { focused = it.isFocused }
                                            .focusable()
                                            .clickable {
                                                executeProtected(ch.title, ch.category) {
                                                    if (isPlaying) isFullscreen = true else playStream(ch.streamUrl, ch.title, false, false, ch.userAgent, ch.referer)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${idx + 1}", color = AccentCyan, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                                        ChannelLogoBadge(ch.title, ch.logoUrl)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(if (locked) "🔒 ${ch.title}" else ch.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(ch.category, color = Color.LightGray.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1)
                                        }
                                        if (ch.streamUrl in favoriteUrls) Icon(Icons.Default.Favorite, null, tint = AccentPink, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.08f)))
                        Column(modifier = Modifier.weight(0.64f).fillMaxHeight()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
                                if (!useFallbackVlc) {
                                    AndroidView(
                                        factory = { ctx ->
                                            PlayerView(ctx).apply {
                                                player = exoPlayer
                                                useController = false
                                                isFocusable = false
                                                isFocusableInTouchMode = false
                                                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                                setKeepContentOnPlayerReset(true)
                                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                layoutParams = ViewGroup.LayoutParams(
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ViewGroup.LayoutParams.MATCH_PARENT
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AndroidView(
                                        factory = { ctx ->
                                            VLCVideoLayout(ctx).apply {
                                                isFocusable = false
                                                isFocusableInTouchMode = false
                                                vlcPlayer.attachViews(this, null, false, false)
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                streamOfflineMessage?.let { msg ->
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xE6090D18))
                                            .padding(horizontal = 24.dp, vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(msg, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        TvFocusButton("Ocultar canal caído", AccentPink) {
                                            val updated = hiddenChannelUrls + currentStreamUrl
                                            hiddenChannelUrls = updated
                                            prefs.edit().putStringSet("hidden_urls", updated).apply()
                                            streamOfflineMessage = null
                                            val nextCh = channels.firstOrNull { it.streamUrl !in updated && !isAdultContent(it.title, it.category) }
                                            if (nextCh != null) playStream(nextCh.streamUrl, nextCh.title, false, false, nextCh.userAgent, nextCh.referer)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().background(BgIndigoDeep).padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(currentStreamTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (currentStreamUrl.isNotEmpty()) TvFocusButton(if (currentStreamUrl in favoriteUrls) "Quitar Fav" else "+ Favorito", PanelSlate) { toggleFavorite(currentStreamUrl) }
                                    TvFocusButton("Pantalla Completa", AccentOrange) { isFullscreen = true }
                                }
                            }
                        }
                    }
                }
                "PARTIDOS" -> {
                    var selectedLeague by remember { mutableStateOf("Todos") }
                    val leagues = remember(matches) { listOf("Todos") + matches.map { it.league }.distinct() }
                    val filteredMatches = matches.filter { (selectedLeague == "Todos" || it.league == selectedLeague) && (searchQuery.isBlank() || it.title.contains(searchQuery, true)) }
                    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Column(modifier = Modifier.weight(0.26f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(PanelSlate).border(1.dp, AccentPurple.copy(alpha = 0.25f), RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Partidos de Hoy", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            leagues.forEach { lg ->
                                var focused by remember { mutableStateOf(false) }
                                val active = selectedLeague == lg
                                Box(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                        .background(if (focused) AccentCyan.copy(alpha = 0.25f) else if (active) AccentPurple else Color(0xFF0E1428))
                                        .border(if (focused) 1.5.dp else 0.dp, Color.White, RoundedCornerShape(10.dp))
                                        .onFocusChanged { focused = it.isFocused }.focusable().clickable { selectedLeague = lg }.padding(12.dp)
                                ) { Text(lg, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                            }
                        }
                        Column(modifier = Modifier.weight(0.74f).fillMaxHeight()) {
                            if (filteredMatches.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(PanelSlate), contentAlignment = Alignment.Center) {
                                    Text("No se detectaron partidos 'vs' en las listas actuales.\nAgrega tu lista IPTV en '+ M3U / XTREAM'.", color = Color.LightGray, fontSize = 15.sp)
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(filteredMatches) { m ->
                                        var focused by remember { mutableStateOf(false) }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                                .background(if (focused) CardFocus else PanelSlate)
                                                .border(if (focused) 2.dp else 1.dp, if (focused) AccentCyan else AccentPurple.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                                .onFocusChanged { focused = it.isFocused }.focusable().clickable { playStream(m.streamUrl, m.title, true, false) }
                                                .padding(horizontal = 18.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(0.24f)) {
                                                Text(m.league, color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text("Toca OK para ver", color = Color.Gray, fontSize = 11.sp)
                                            }
                                            Text(m.teamA, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(0.28f))
                                            Column(modifier = Modifier.weight(0.20f), horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(m.timeLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                                                Text("EN DIRECTO", color = AccentOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Text(m.teamB, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(0.28f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "MI_LISTA" -> {
                    val customCh = channels.filter { it.isCustomList && it.streamUrl !in hiddenChannelUrls }
                    val customVod = (movies + series).filter { it.isCustomList }
                    val groupNames = remember(customCh, customVod) {
                        val g1 = customCh.map { it.rawGroup.ifBlank { it.category } }
                        val g2 = customVod.map { it.category.ifBlank { "Películas / Series" } }
                        (g1 + g2).distinct().ifEmpty { listOf("Sin listas M3U cargadas") }
                    }
                    var selectedM3uGroup by remember(groupNames) { mutableStateOf(groupNames.first()) }
                    val groupChannels = customCh.filter {
                        (it.rawGroup.ifBlank { it.category }) == selectedM3uGroup &&
                        (searchQuery.isBlank() || it.title.contains(searchQuery, true))
                    }
                    val groupVods = customVod.filter {
                        (it.category.ifBlank { "Películas / Series" }) == selectedM3uGroup &&
                        (searchQuery.isBlank() || it.title.contains(searchQuery, true))
                    }
                    if (customCh.isEmpty() && customVod.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No tienes listas M3U personales cargadas todavía", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("Presiona '+ M3U / XTREAM' arriba para agregar tu lista privada.", color = Color.LightGray, fontSize = 14.sp)
                            Spacer(Modifier.height(16.dp))
                            TvFocusButton("+ Agregar Mi Lista M3U", AccentCyan) { showSourceDialog = true }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Column(modifier = Modifier.weight(0.32f).fillMaxHeight().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)) {
                                Text("Grupos / Países (${groupNames.size})", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 8.dp))
                                Spacer(Modifier.height(8.dp))
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    items(groupNames) { grp ->
                                        var grpFocused by remember { mutableStateOf(false) }
                                        val isSel = grp == selectedM3uGroup
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(when {
                                                    grpFocused -> AccentCyan.copy(alpha = 0.45f)
                                                    isSel -> AccentPurple.copy(alpha = 0.55f)
                                                    else -> PanelSlate.copy(alpha = 0.6f)
                                                })
                                                .border(if (grpFocused || isSel) 1.5.dp else 0.dp, Color.White, RoundedCornerShape(10.dp))
                                                .onFocusChanged { grpFocused = it.isFocused; if (it.isFocused) selectedM3uGroup = grp }
                                                .focusable()
                                                .clickable { selectedM3uGroup = grp }
                                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                        ) {
                                            Text(grp, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.10f)))
                            Column(modifier = Modifier.weight(0.68f).fillMaxHeight().padding(horizontal = 18.dp, vertical = 12.dp)) {
                                Text("$selectedM3uGroup (${groupChannels.size + groupVods.size})", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(Modifier.height(8.dp))
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(groupChannels) { idx, ch ->
                                        var rowFocused by remember { mutableStateOf(false) }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (rowFocused) AccentCyan.copy(alpha = 0.35f) else PanelSlate.copy(alpha = 0.5f))
                                                .border(if (rowFocused) 1.5.dp else 0.dp, Color.White, RoundedCornerShape(10.dp))
                                                .onFocusChanged { rowFocused = it.isFocused }
                                                .focusable()
                                                .clickable {
                                                    executeProtected(ch.title, ch.category) {
                                                        playStream(ch.streamUrl, ch.title, true, false, ch.userAgent, ch.referer)
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${idx + 1}", color = AccentCyan, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp))
                                            ChannelLogoBadge(ch.title, ch.logoUrl)
                                            Spacer(Modifier.width(10.dp))
                                            Text(ch.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text("TV EN VIVO", color = AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    items(groupVods) { vod ->
                                        var vodFocused by remember { mutableStateOf(false) }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (vodFocused) AccentPink.copy(alpha = 0.35f) else PanelSlate.copy(alpha = 0.5f))
                                                .border(if (vodFocused) 1.5.dp else 0.dp, Color.White, RoundedCornerShape(10.dp))
                                                .onFocusChanged { vodFocused = it.isFocused }
                                                .focusable()
                                                .clickable {
                                                    executeProtected(vod.title, vod.category) {
                                                        playStream(vod.streamUrl, vod.title, true, true)
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(if (vod.isSeries) Icons.Default.VideoLibrary else Icons.Default.Movie, null, tint = AccentPink, modifier = Modifier.size(22.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Text(vod.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text(if (vod.isSeries) "SERIE" else "PELÍCULA", color = AccentPink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "PELICULAS", "SERIES" -> {
                    val baseVod = if (activeSection == "PELICULAS") movies else series
                    var selectedGenre by remember { mutableStateOf("Todo") }
                    val genres = remember(baseVod) { listOf("Todo") + baseVod.map { it.category }.distinct().take(12) }
                    val filteredVod = baseVod.filter { (selectedGenre == "Todo" || it.category == selectedGenre) && (searchQuery.isBlank() || it.title.contains(searchQuery, true)) }
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(genres) { g ->
                                var focused by remember { mutableStateOf(false) }
                                val active = selectedGenre == g
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                        .background(if (focused) AccentCyan.copy(alpha = 0.25f) else if (active) AccentPurple else PanelSlate)
                                        .border(if (focused) 1.5.dp else 0.dp, Color.White, RoundedCornerShape(10.dp))
                                        .onFocusChanged { focused = it.isFocused }.focusable().clickable { selectedGenre = g }.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) { Text(g, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (filteredVod.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(PanelSlate), contentAlignment = Alignment.Center) {
                                Text("No hay títulos aquí todavía.\nConecta tu lista en '+ M3U / XTREAM'.", color = Color.LightGray)
                            }
                        } else {
                            LazyVerticalGrid(columns = GridCells.Fixed(5), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(filteredVod) { item ->
                                    var focused by remember { mutableStateOf(false) }
                                    val locked = parentalPin.isNotEmpty() && isAdultContent(item.title, item.category)
                                    Column(
                                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                            .background(if (focused) CardFocus else PanelSlate)
                                            .border(if (focused) 2.dp else 1.dp, if (focused) AccentCyan else AccentPurple.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                            .onFocusChanged { focused = it.isFocused }.focusable()
                                            .clickable {
                                                executeProtected(item.title, item.category) {
                                                    selectedVodDetail = item
                                                    detailedPlot = item.plot
                                                    scope.launch(Dispatchers.IO) { val full = fetchVodPlotXtream(item); withContext(Dispatchers.Main) { detailedPlot = full } }
                                                }
                                            }.padding(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(8.dp))
                                                .background(Brush.verticalGradient(listOf(AccentPurple.copy(alpha = 0.45f), Color(0xFF0E1428)))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(if (locked) Icons.Default.Lock else if (item.isSeries) Icons.Default.VideoLibrary else Icons.Default.Movie, null, tint = if (locked) AccentPink else AccentCyan, modifier = Modifier.size(44.dp))
                                            if (!locked && item.posterUrl.startsWith("http")) {
                                                AsyncImage(model = item.posterUrl, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            }
                                            if (item.rating.isNotEmpty()) Text("★ ${item.rating}", color = Color.Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(if (locked) "🔒 ${item.title}" else item.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(item.category, color = AccentCyan, fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                "HISTORIAL" -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp)) {
                        Text("Continuar viendo Películas y Series (${historyList.size})", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(Modifier.height(12.dp))
                        if (historyList.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(PanelSlate), contentAlignment = Alignment.Center) {
                                Text("Aquí aparecerán únicamente las películas y series que hayas visto recientemente.", color = Color.LightGray)
                            }
                        } else {
                            LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(historyList) { item ->
                                    var focused by remember { mutableStateOf(false) }
                                    Column(
                                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                            .background(if (focused) AccentCyan.copy(alpha = 0.25f) else PanelSlate)
                                            .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else AccentPurple.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                            .onFocusChanged { focused = it.isFocused }.focusable()
                                            .clickable { executeProtected(item.title, item.category) { playStream(item.streamUrl, item.title, true, true) } }
                                            .padding(14.dp)
                                    ) {
                                        Text(item.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.category, color = AccentCyan, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                "FAVORITOS" -> {
                    val favChannels = channels.filter { it.streamUrl in favoriteUrls }
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp)) {
                        Text("Mis Canales Favoritos (${favChannels.size})", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(Modifier.height(12.dp))
                        if (favChannels.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(PanelSlate), contentAlignment = Alignment.Center) {
                                Text("Aún no tienes favoritos. En la pestaña TV pulsa '+ Favorito'.", color = Color.LightGray)
                            }
                        } else {
                            LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(favChannels) { ch ->
                                    var focused by remember { mutableStateOf(false) }
                                    Column(
                                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                            .background(if (focused) AccentCyan.copy(alpha = 0.25f) else PanelSlate)
                                            .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else AccentPurple.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                            .onFocusChanged { focused = it.isFocused }.focusable()
                                            .clickable { executeProtected(ch.title, ch.category) { playStream(ch.streamUrl, ch.title, true, false, ch.userAgent, ch.referer) } }
                                            .padding(14.dp)
                                    ) {
                                        Text(ch.title, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(ch.category, color = AccentCyan, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedVodDetail?.let { vod ->
        Dialog(onDismissRequest = { selectedVodDetail = null }) {
            Column(modifier = Modifier.width(560.dp).clip(RoundedCornerShape(16.dp)).background(PanelSlate).border(2.dp, AccentCyan, RoundedCornerShape(16.dp)).padding(24.dp)) {
                Text(vod.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Spacer(Modifier.height(4.dp))
                Text("${vod.category} ${if (vod.year.isNotEmpty()) "• ${vod.year}" else ""}", color = AccentCyan, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                Text("Sinopsis:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(detailedPlot, color = Color.LightGray, fontSize = 14.sp, maxLines = 8, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (vod.streamUrl.isNotEmpty()) {
                        TvFocusButton("▶ Reproducir Ahora", AccentOrange) {
                            val u = vod.streamUrl; val t = vod.title; selectedVodDetail = null; playStream(u, t, true, true)
                        }
                    }
                    TvFocusButton("Cerrar", CardFocus) { selectedVodDetail = null }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        var newPin by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showPinSetupDialog = false }) {
            Column(modifier = Modifier.width(460.dp).clip(RoundedCornerShape(16.dp)).background(PanelSlate).border(2.dp, AccentPink, RoundedCornerShape(16.dp)).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Control Parental (PIN +18)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Text(if (parentalPin.isEmpty()) "Protege canales y películas para adultos (+18 / XXX) con una clave de 4 dígitos." else "El bloqueo parental está ACTIVO. Ingresa una nueva clave de 4 dígitos o desactívalo.", color = Color.LightGray, fontSize = 13.sp)
                OutlinedTextField(value = newPin, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) newPin = it }, placeholder = { Text("Ej. 1234", color = Color.Gray) }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvFocusButton("Guardar PIN", AccentCyan) { if (newPin.length == 4) { parentalPin = newPin; prefs.edit().putString("parental_pin", newPin).apply(); showPinSetupDialog = false } }
                    if (parentalPin.isNotEmpty()) TvFocusButton("Desactivar PIN", AccentOrange) { parentalPin = ""; prefs.edit().remove("parental_pin").apply(); showPinSetupDialog = false }
                    TvFocusButton("Cerrar", CardFocus) { showPinSetupDialog = false }
                }
            }
        }
    }

    pendingLockedAction?.let { unlockAction ->
        var enteredPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }
        Dialog(onDismissRequest = { pendingLockedAction = null }) {
            Column(modifier = Modifier.width(420.dp).clip(RoundedCornerShape(16.dp)).background(PanelSlate).border(2.dp, AccentPink, RoundedCornerShape(16.dp)).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🔒 Contenido Restringido (+18)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Ingresa tu PIN de 4 dígitos para desbloquear:", color = Color.LightGray, fontSize = 13.sp)
                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) { enteredPin = it; pinError = false; if (it == parentalPin) { pendingLockedAction = null; unlockAction() } } },
                    placeholder = { Text("••••", color = Color.Gray) }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                if (pinError) Text("PIN incorrecto, intenta nuevamente.", color = AccentOrange, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvFocusButton("Desbloquear", AccentCyan) { if (enteredPin == parentalPin) { pendingLockedAction = null; unlockAction() } else pinError = true }
                    TvFocusButton("Cancelar", CardFocus) { pendingLockedAction = null }
                }
            }
        }
    }

    if (showSourceDialog) {
        var inputUrl by remember { mutableStateOf("") }
        var xHost by remember { mutableStateOf("") }
        var xUser by remember { mutableStateOf("") }
        var xPass by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showSourceDialog = false }) {
            Column(modifier = Modifier.width(560.dp).clip(RoundedCornerShape(16.dp)).background(PanelSlate).border(2.dp, AccentPurple, RoundedCornerShape(16.dp)).padding(22.dp)) {
                Text("Agregar Lista M3U o Cuenta Xtream Codes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(10.dp))
                Text("Opción 1: Enlace M3U / M3U8 (HTTP o HTTPS)", color = AccentCyan, fontSize = 13.sp)
                OutlinedTextField(value = inputUrl, onValueChange = { inputUrl = it }, placeholder = { Text("http://... o https://.../lista.m3u", color = Color.Gray) }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                Spacer(Modifier.height(12.dp))
                Text("Opción 2: Servidor Xtream Codes (Películas con Sinopsis y Partidos)", color = AccentCyan, fontSize = 13.sp)
                OutlinedTextField(value = xHost, onValueChange = { xHost = it }, placeholder = { Text("Servidor (ej. http://iptv.servidor.com:8080)", color = Color.Gray) }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = xUser, onValueChange = { xUser = it }, placeholder = { Text("Usuario", color = Color.Gray) }, singleLine = true, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    OutlinedTextField(value = xPass, onValueChange = { xPass = it }, placeholder = { Text("Contraseña", color = Color.Gray) }, singleLine = true, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvFocusButton("Guardar y Cargar", AccentCyan) {
                        val nextList = savedSources.toMutableList()
                        if (inputUrl.isNotBlank()) nextList.add(inputUrl.trim())
                        if (xHost.isNotBlank() && xUser.isNotBlank() && xPass.isNotBlank()) nextList.add("${xHost.trim()}|${xUser.trim()}|${xPass.trim()}")
                        savedSources = nextList
                        val arr = JSONArray(); nextList.forEach { arr.put(it) }
                        prefs.edit().putString("sources_json", arr.toString()).apply()
                        showSourceDialog = false
                        scope.launch { reloadAllData(nextList) }
                    }
                    TvFocusButton("Borrar listas", AccentOrange) {
                        savedSources = emptyList(); prefs.edit().putString("sources_json", "[]").apply(); showSourceDialog = false; scope.launch { reloadAllData(emptyList()) }
                    }
                    TvFocusButton("Cerrar", CardFocus) { showSourceDialog = false }
                }
            }
        }
    }
}

@Composable
fun TvFocusButton(text: String, baseColor: Color, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (focused) AccentCyan else baseColor)
            .border(if (focused) 1.5.dp else 0.dp, Color.White, RoundedCornerShape(50))
            .onFocusChanged { focused = it.isFocused }.focusable().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 8.dp)
    ) { Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false) }
}

@Composable
fun TvBannerIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier.size(36.dp).clip(CircleShape).background(if (focused) Color.White else Color.White.copy(alpha = 0.18f))
            .onFocusChanged { focused = it.isFocused }.focusable().clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = desc, tint = if (focused) Color(0xFF1E3A8A) else Color.White, modifier = Modifier.size(19.dp)) }
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L; val h = totalSec / 3600L; val m = (totalSec % 3600L) / 60L; val s = totalSec % 60L
    return if (h > 0L) String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s) else String.format(Locale.getDefault(), "%02d:%02d", m, s)
}
