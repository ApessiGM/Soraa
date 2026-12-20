package com.example.data.remote

import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

data class ImportedTrackStub(
    val title: String,
    val artist: String,
    val durationMs: Int = 0,
    val artworkUrl: String = "",
)

data class SpotifyLinkMetadata(
    val type: String,
    val id: String,
    val name: String,
    val description: String,
    val coverUrl: String,
    val tracks: List<ImportedTrackStub>,
)

data class SpotifyMatchResult(
    val playlistName: String,
    val description: String,
    val coverUrl: String,
    val totalInLink: Int,
    val matchedTracks: List<Track>,
    val unmatchedCount: Int,
)

internal object CatalogTrackMatcher {
    fun score(targetTitle: String, targetArtist: String, candidate: Track): Int? {
        val title = normalize(targetTitle)
        val candidateTitle = normalize(candidate.title)
        if (title.isBlank() || candidateTitle.isBlank()) return null

        val titleScore = when {
            candidateTitle == title -> 10
            title.length >= 3 && candidateTitle.contains(title) -> 8
            else -> (tokenOverlap(title, candidateTitle) * 6).toInt()
        }
        if (titleScore < 4) return null

        val artist = normalize(targetArtist)
        val candidateArtist = normalize(candidate.artist)
        val artistScore = when {
            artist.isBlank() || candidateArtist.isBlank() -> 0
            candidateArtist == artist -> 5
            candidateArtist.contains(artist) || artist.contains(candidateArtist) -> 4
            tokenOverlap(artist, candidateArtist) >= 0.5 -> 3
            else -> -5
        }
        val score = titleScore + artistScore
        val minimumScore = if (artist.isBlank()) 5 else 8
        return score.takeIf { it >= minimumScore }
    }

    private fun tokenOverlap(first: String, second: String): Double {
        val firstTokens = first.split(" ").filter { it.length >= 2 }.toSet()
        val secondTokens = second.split(" ").filter { it.length >= 2 }.toSet()
        if (firstTokens.isEmpty()) return 0.0
        return firstTokens.intersect(secondTokens).size.toDouble() / firstTokens.size
    }

    private fun normalize(text: String): String = text
        .lowercase(Locale.ROOT)
        .replace("\u00A0", " ")
        .replace(Regex("""\([^)]*\)|\[[^\]]*]"""), " ")
        .replace(Regex("""[^a-z0-9\p{L}\s]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
}

class SpotifyLinkImporter(
    private val okHttpClient: OkHttpClient,
    private val catalogRepository: MusicCatalogRepository,
) {
    private val linkRegex = Regex(
        """(?:https?://)?open\.spotify\.com/(?:intl-[a-z]{2}/)?(playlist|album|track)/([a-zA-Z0-9]+)"""
    )
    private val uriRegex = Regex("""spotify:(playlist|album|track):([a-zA-Z0-9]+)""")
    private val nextDataRegex = Regex(
        """<script[^>]*id="__NEXT_DATA__"[^>]*>(.*?)</script>""",
        setOf(RegexOption.DOT_MATCHES_ALL),
    )

    suspend fun fetchMetadataFromLink(rawInput: String): Result<SpotifyLinkMetadata> =
        withContext(Dispatchers.IO) {
            val cleaned = rawInput.trim()
            if (cleaned.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Wklej link do playlisty lub utworu."))
            }

            val resolved = extractEntity(cleaned) ?: resolveShortLink(cleaned)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Nie rozpoznano linku Spotify. Wklej publiczny link typu open.spotify.com/playlist/...")
                )

            val (entityType, entityId) = resolved
            val embedUrl = "https://open.spotify.com/embed/$entityType/$entityId"

            val html = runCatching {
                val req = Request.Builder()
                    .url(embedUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("Accept-Language", "pl-PL,pl;q=0.9,en-US;q=0.8,en;q=0.7")
                    .build()
                okHttpClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Spotify zwrócił błąd HTTP ${response.code}. Upewnij się, że playlista jest publiczna.")
                    }
                    response.body?.string().orEmpty()
                }
            }.getOrElse { return@withContext Result.failure(it) }

            val parsed = parseEmbedHtml(html, entityType, entityId)
            if (parsed != null && parsed.tracks.isNotEmpty()) {
                return@withContext Result.success(parsed)
            }

            // Fallback to oEmbed for single tracks or edge cases
            if (entityType == "track") {
                val oembed = fetchOEmbed("https://open.spotify.com/track/$entityId")
                if (oembed != null) {
                    val (title, thumb) = oembed
                    val stub = ImportedTrackStub(title = title, artist = "", artworkUrl = thumb)
                    return@withContext Result.success(
                        SpotifyLinkMetadata(
                            type = entityType,
                            id = entityId,
                            name = title,
                            description = "Zaimportowano z linku Spotify",
                            coverUrl = thumb,
                            tracks = listOf(stub),
                        )
                    )
                }
            }

            Result.failure(
                IllegalStateException(
                    "Nie udało się odczytać utworów. Sprawdź, czy playlista jest publiczna i link jest poprawny."
                )
            )
        }

    suspend fun matchWithCatalog(
        metadata: SpotifyLinkMetadata,
        maxTracks: Int = 100,
        onProgress: (current: Int, total: Int, matched: Int, currentTitle: String) -> Unit,
    ): SpotifyMatchResult {
        val limited = metadata.tracks.take(maxTracks)
        val matched = mutableListOf<Track>()
        val seenIds = mutableSetOf<String>()

        limited.forEachIndexed { index, stub ->
            onProgress(index + 1, limited.size, matched.size, stub.title)

            val primaryArtist = stub.artist
                .split(",", "&", "feat.", "ft.", "·")
                .firstOrNull()
                ?.trim()
                .orEmpty()

            val hit = findBestMatch(stub.title, primaryArtist)
            if (hit != null && seenIds.add(hit.trackId)) {
                matched.add(hit)
            }

            // Gentle spacing between catalog queries to avoid rate limiting
            if (index < limited.lastIndex) {
                delay(120L)
            }
        }

        onProgress(limited.size, limited.size, matched.size, "")

        return SpotifyMatchResult(
            playlistName = metadata.name.take(80).ifBlank { "Playlista Spotify" },
            description = metadata.description.take(300),
            coverUrl = metadata.coverUrl.take(500),
            totalInLink = metadata.tracks.size,
            matchedTracks = matched,
            unmatchedCount = (metadata.tracks.size - matched.size).coerceAtLeast(0),
        )
    }

    private suspend fun findBestMatch(title: String, artist: String): Track? {
        val queries = listOf(
            listOf(title, artist).filter { it.isNotBlank() }.joinToString(" "),
            title,
        ).distinct()
        queries.forEach { query ->
            val candidates = catalogRepository.search(query, limit = 25).getOrNull().orEmpty()
            val bestMatch = candidates
                .distinctBy { it.trackId }
                .mapNotNull { candidate ->
                    CatalogTrackMatcher.score(title, artist, candidate)?.let { candidate to it }
                }
                .maxByOrNull { it.second }
                ?.first
            if (bestMatch != null) return bestMatch
        }
        return null
    }

    private fun extractEntity(input: String): Pair<String, String>? {
        val m1 = linkRegex.find(input)
        if (m1 != null) return m1.groupValues[1] to m1.groupValues[2]
        val m2 = uriRegex.find(input)
        if (m2 != null) return m2.groupValues[1] to m2.groupValues[2]
        return null
    }

    private fun resolveShortLink(rawUrl: String): Pair<String, String>? {
        if (!rawUrl.contains("spotify.link") && !rawUrl.contains("spoti.fi")) return null
        val url = if (rawUrl.startsWith("http")) rawUrl else "https://$rawUrl"
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                extractEntity(resp.request.url.toString())
            }
        }.getOrNull()
    }

    private fun parseEmbedHtml(
        html: String,
        entityType: String,
        entityId: String,
    ): SpotifyLinkMetadata? {
        val match = nextDataRegex.find(html) ?: return null
        val jsonText = match.groupValues[1]
        return runCatching {
            val root = JSONObject(jsonText)
            val entity = root
                .optJSONObject("props")
                ?.optJSONObject("pageProps")
                ?.optJSONObject("state")
                ?.optJSONObject("data")
                ?.optJSONObject("entity")
                ?: return null

            val title = entity.optString("title")
                .ifBlank { entity.optString("name") }
                .replace("\u00A0", " ")
                .trim()
                .ifBlank { "Playlista Spotify" }

            val subtitle = entity.optString("subtitle")
                .replace("\u00A0", " ")
                .trim()

            val coverUrl = extractCoverUrl(entity)
            val tracks = mutableListOf<ImportedTrackStub>()

            if (entityType == "track") {
                val artistsText = extractArtistsString(entity).ifBlank { subtitle }
                tracks.add(
                    ImportedTrackStub(
                        title = title,
                        artist = artistsText,
                        durationMs = entity.optInt("duration", 0),
                        artworkUrl = coverUrl,
                    )
                )
            } else {
                val trackList: JSONArray? = entity.optJSONArray("trackList")
                if (trackList != null) {
                    for (i in 0 until trackList.length()) {
                        val item = trackList.optJSONObject(i) ?: continue
                        val tTitle = item.optString("title")
                            .ifBlank { item.optString("name") }
                            .replace("\u00A0", " ")
                            .trim()
                        val tArtist = item.optString("subtitle")
                            .ifBlank { extractArtistsString(item) }
                            .replace("\u00A0", " ")
                            .trim()
                        if (tTitle.isNotBlank()) {
                            tracks.add(
                                ImportedTrackStub(
                                    title = tTitle,
                                    artist = tArtist,
                                    durationMs = item.optInt("duration", 0),
                                    artworkUrl = extractCoverUrl(item).ifBlank { coverUrl },
                                )
                            )
                        }
                    }
                }
            }

            val description = if (entityType == "playlist") {
                if (subtitle.isNotBlank()) "Zimportowano ze Spotify • $subtitle"
                else "Zimportowano z linku Spotify"
            } else {
                "Zimportowano z linku Spotify"
            }

            SpotifyLinkMetadata(
                type = entityType,
                id = entityId,
                name = title,
                description = description,
                coverUrl = coverUrl,
                tracks = tracks,
            )
        }.getOrNull()
    }

    private fun extractCoverUrl(obj: JSONObject): String {
        val visual = obj.optJSONObject("visualIdentity")
            ?.optJSONArray("image")
            ?.optJSONObject(0)
            ?.optString("url")
            .orEmpty()
        if (visual.startsWith("https://")) return visual

        val coverArt = obj.optJSONObject("coverArt")
            ?.optJSONArray("sources")
            ?.optJSONObject(0)
            ?.optString("url")
            .orEmpty()
        if (coverArt.startsWith("https://")) return coverArt

        val images = obj.optJSONArray("images")
            ?.optJSONObject(0)
            ?.optString("url")
            .orEmpty()
        if (images.startsWith("https://")) return images

        return ""
    }

    private fun extractArtistsString(obj: JSONObject): String {
        val artists = obj.optJSONArray("artists") ?: return ""
        val names = mutableListOf<String>()
        for (i in 0 until artists.length()) {
            val name = artists.optJSONObject(i)?.optString("name")?.trim().orEmpty()
            if (name.isNotBlank()) names.add(name)
        }
        return names.joinToString(", ")
    }

    private fun fetchOEmbed(spotifyUrl: String): Pair<String, String>? {
        return runCatching {
            val encoded = URLEncoder.encode(spotifyUrl, "UTF-8")
            val req = Request.Builder()
                .url("https://open.spotify.com/oembed?url=$encoded")
                .header("User-Agent", "Mozilla/5.0")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val title = json.optString("title").trim()
                val thumb = json.optString("thumbnail_url").trim()
                if (title.isBlank()) null else title to thumb
            }
        }.getOrNull()
    }
}
