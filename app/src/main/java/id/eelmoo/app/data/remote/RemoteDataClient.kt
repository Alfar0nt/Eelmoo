package id.eelmoo.app.data.remote

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class RemoteDataClient(
    private val http: OkHttpClient,
    private val json: Json = RemoteJsonParser.json,
    baseUrl: String = RemoteConfig.BASE_URL,
) : RemoteDataSource {
    private val base = baseUrl.trimEnd('/')

    override suspend fun fetchUpdates(): UpdatesDto = fetch("/updates.json", RemoteJsonParser::parseUpdates)

    override suspend fun fetchAnnouncements(): AnnouncementsDto =
        fetch("/announcements.json", RemoteJsonParser::parseAnnouncements)

    override suspend fun fetchRoadmap(): RoadmapDto = fetch("/academic_roadmap.json", RemoteJsonParser::parseRoadmap)

    private suspend fun <T> fetch(path: String, parse: (String) -> T): T = withContext(Dispatchers.IO) {
        val url = (base + path).toHttpUrlOrNull()
            ?: throw IOException("URL remote tidak valid")
        if (!url.isHttps) throw IOException("URL remote harus HTTPS")
        val request = Request.Builder()
            .url(url)
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            if (response.isRedirect) throw IOException("Redirect remote ditolak")
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body?.string() ?: throw IOException("Respons kosong")
            if (body.toByteArray(Charsets.UTF_8).size > MAX_BODY_BYTES) {
                throw IOException("Respons remote melebihi batas ukuran")
            }
            parse(body)
        }
    }

    private companion object {
        const val MAX_BODY_BYTES = 256 * 1024
    }
}
