package com.tvlibre.app

import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class TvChannel(
    val id: String = "",
    val title: String,
    val category: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val badge: String = "HD",
    val isLive: Boolean = true,
    val isCustomList: Boolean = false,
    val rawGroup: String = "",
    val userAgent: String = "",
    val referer: String = ""
)

data class VodItem(
    val id: String = "",
    val title: String,
    val category: String,
    val streamUrl: String,
    val posterUrl: String = "",
    val plot: String = "",
    val rating: String = "HD",
    val year: String = "2026",
    val isSeries: Boolean = false,
    val seriesId: String = "",
    val xtreamBase: String = "",
    val xtreamUser: String = "",
    val xtreamPass: String = "",
    val isCustomList: Boolean = false
)

data class MatchEvent(
    val homeTeam: String,
    val awayTeam: String,
    val competition: String,
    val timeText: String,
    val channel: TvChannel,
    val streamUrl: String = channel.streamUrl
)

data class LoadedCatalog(
    val channels: List<TvChannel>,
    val vodItems: List<VodItem>,
    val detectedSourceName: String = "",
    val movies: List<VodItem> = vodItems.filter { !it.isSeries },
    val series: List<VodItem> = vodItems.filter { it.isSeries },
    val todayMatches: List<MatchEvent> = channels.mapNotNull { parseMatchFromChannel(it) }
)

private val NATIONAL_PRIORITY_RULES = listOf(
    listOf("america television", "america tv", "america hd", "america peru"),
    listOf("america internacional"),
    listOf("atv peru", "atv hd", "atv +", "atv+"),
    listOf("atv sur"),
    listOf("latina noticias"),
    listOf("latina clasico", "latina"),
    listOf("panamericana"),
    listOf("tv peru", "tvperu"),
    listOf("willax"),
    listOf("canal n"),
    listOf("rpp"),
    listOf("exitosa"),
    listOf("global tv", "global television", "red global"),
    listOf("wayra")
)

private val REGIONAL_KEYWORDS = listOf(
    "tacna", "arequipa", "moquegua", "cusco", "cuzco", "puno", "juliaca",
    "ilo", "trujillo", "chiclayo", "piura", "iquitos", "huancayo", "ayacucho",
    "cajamarca", "chimbote", "huanuco", "ucayali", "pucallpa", "tumbes", "loreto",
    "unap", "unsa", "tv sur", "sol tv", "onda digital", "uranio", "nativa"
)

fun normalizeChannelText(input: String): String {
    val noAccents = Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    return noAccents.replace(Regex("[^a-z0-9+ ]"), " ").replace(Regex("\\s+"), " ").trim()
}

fun getNationalPriorityIndex(title: String): Int {
    val norm = normalizeChannelText(title)
    if (norm.contains("argentina") || norm.contains("colombia") || norm.contains("mexico") || norm.contains("chile")) {
        return 999
    }
    NATIONAL_PRIORITY_RULES.forEachIndexed { idx, aliases ->
        if (aliases.any { alias -> norm == alias || norm.startsWith("$alias ") || norm.contains(" $alias") }) {
            return idx
        }
    }
    if (REGIONAL_KEYWORDS.any { kw -> norm.contains(kw) }) {
        return 100
    }
    if (norm.contains("peru") || norm.contains("congreso") || norm.contains("justicia tv") || norm.contains("ipe")) {
        return 150
    }
    return 999
}

fun classifyTvCategory(title: String, rawGroup: String, isPeruBase: Boolean): String {
    val normTitle = normalizeChannelText(title)
    val normGroup = normalizeChannelText(rawGroup)
    val prio = getNationalPriorityIndex(title)

    if (prio in 0..99) return "Nacionales"
    if (prio in 100..149) return "Regionales"
    if (isPeruBase && prio == 150) return "Nacionales"

    return when {
        normTitle.contains("disney") || normTitle.contains("nick") || normTitle.contains("cartoon") ||
            normTitle.contains("discovery kids") || normTitle.contains("infantil") || normTitle.contains("ipe") ||
            normGroup.contains("kids") || normGroup.contains("infantil") || normGroup.contains("ninos") -> "Niños"

        normTitle.contains("espn") || normTitle.contains("dsports") || normTitle.contains("fox sports") ||
            normTitle.contains("gol") || normTitle.contains("deporte") || normTitle.contains("ovacion") ||
            normTitle.contains("tyc") || normTitle.contains("directv sports") ||
            normGroup.contains("sport") || normGroup.contains("deporte") -> "Deportes"

        normTitle.contains("axn") || normTitle.contains("space") || normTitle.contains("tnt") ||
            normTitle.contains("warner") || normTitle.contains("cine") || normTitle.contains("movie") ||
            normTitle.contains("universal") || normTitle.contains("paramount") || normTitle.contains("sony") ||
            normTitle.contains("fx") || normTitle.contains("amc") || normTitle.contains("star channel") ||
            normGroup.contains("cine") || normGroup.contains("movie") || normGroup.contains("pelicula") -> "Cine y Series"

        normTitle.contains("discovery") || normTitle.contains("history") || normTitle.contains("nat geo") ||
            normTitle.contains("national geographic") || normTitle.contains("animal planet") ||
            normTitle.contains("cultura") || normTitle.contains("dw") || normTitle.contains("educa") ||
            normGroup.contains("documental") || normGroup.contains("cultura") -> "Cultura"

        normTitle.contains("noticia") || normTitle.contains("cnn") || normTitle.contains("france 24") ||
            normTitle.contains("rt ") || normTitle.contains("telesur") || normTitle.contains("24 horas") ||
            normGroup.contains("news") || normGroup.contains("noticia") -> "Noticias"

        normTitle.contains("music") || normTitle.contains("mtv") || normTitle.contains("htv") ||
            normTitle.contains("telehit") || normGroup.contains("music") -> "Música"

        else -> "Internacional"
    }
}
    val sortedChannels = channels
        .distinctBy { it.streamUrl }
        .sortedWith(
            compareBy<TvChannel>(
                { getNationalPriorityIndex(it.title) },
                { normalizeChannelText(it.title) }
            )
        )

    return LoadedCatalog(
        channels = sortedChannels,
        vodItems = vods.distinctBy { it.streamUrl },
        detectedSourceName = if (isCustomSource) "Mi Lista M3U" else "TV Abierta"
    )
}
