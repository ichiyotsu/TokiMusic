package com.tokimusic.desktop.player

import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.data.Artist
import com.tokimusic.desktop.data.MusicSource
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.data.api.QqSongUrlResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

internal object TrackDownloads {
    private val extensions = setOf("mp3", "flac", "m4a", "aac", "ogg", "wav", "opus")
    private val network = OkHttpClient.Builder().followSslRedirects(false)
        .readTimeout(15, TimeUnit.SECONDS).callTimeout(90, TimeUnit.SECONDS).build()
    private fun directory(folder: File, song: Song): File {
        val id = if (song.source == MusicSource.QQ) song.sourceId else song.id.toString()
        val key = MessageDigest.getInstance("SHA-256").digest(id.toByteArray())
            .take(16).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return File(folder, "TokiMusic/${song.source.name}/$key")
    }

    fun localFile(folder: File, song: Song): File? =
        directory(folder, song).listFiles()?.firstOrNull {
            Files.isRegularFile(it.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS) &&
                it.extension.lowercase() in extensions && it.length() > 0
        }

    private val changed = MutableStateFlow(0L)
    val revision = changed.asStateFlow()

    fun list(folder: File): List<Song> = listOf(MusicSource.NETEASE, MusicSource.QQ).flatMap { source ->
        File(folder, "TokiMusic/${source.name}").listFiles().orEmpty().mapNotNull { dir ->
            readMetadata(File(dir, "track.json"), source)?.takeIf {
                directory(folder, it) == dir && localFile(folder, it) != null
            }
        }
    }.sortedBy { it.name.lowercase() }

    internal fun writeMetadata(file: File, song: Song) {
        val artistRows = JSONArray()
        song.artists.forEach { artist ->
            artistRows.put(JSONObject().put("id", artist.id).put("name", artist.name).put("mid", artist.mid))
        }
        val metadata = JSONObject()
            .put("id", song.id).put("name", song.name).put("album", song.albumName)
            .put("duration", song.durationMs).put("sourceId", song.sourceId).put("artists", artistRows)
        val part = Files.createTempFile(file.parentFile.toPath(), "track-", ".part")
        try {
            Files.writeString(part, metadata.toString())
            Files.move(part, file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(part)
        }
    }

    private fun readMetadata(file: File, source: MusicSource): Song? = runCatching {
        if (!Files.isRegularFile(file.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS) ||
            file.length() !in 1L..262_144L) return null
        val row = JSONObject(file.readText())
        val artists = row.getJSONArray("artists")
        Song(
            id = row.getLong("id"),
            name = row.getString("name"),
            artists = List(artists.length()) {
                val artist = artists.getJSONObject(it)
                Artist(artist.getLong("id"), artist.getString("name"), mid = artist.optString("mid"))
            },
            albumName = row.optString("album"),
            durationMs = row.optLong("duration"),
            source = source,
            sourceId = row.optString("sourceId"),
        )
    }.getOrNull()

    suspend fun download(state: AppState, folder: File, song: Song): Boolean {
        if (song.source == MusicSource.LOCAL) return false
        if (withContext(Dispatchers.IO) { localFile(folder, song) != null }) {
            withContext(Dispatchers.IO) {
                writeMetadata(File(directory(folder, song), "track.json"), song)
                changed.update { it + 1L }
            }
            return false
        }
        val url = when (song.source) {
            MusicSource.NETEASE -> {
                if (!state.neteaseEnabled || state.demoMode) throw IOException("请先启用网易云音乐并登录")
                state.client.songUrl(song.id).takeUnless { it.isTrial }?.url
            }
            MusicSource.QQ -> {
                if (!state.qqEnabled) throw IOException("请先启用 QQ 音乐")
                when (val result = state.qqClient.songUrl(song.sourceId, state.settings.audioQuality, song.mediaMid)) {
                    is QqSongUrlResult.Url -> result.url
                    QqSongUrlResult.NotLoggedIn, QqSongUrlResult.CredentialExpired -> throw IOException("请重新登录 QQ 音乐")
                    else -> null
                }
            }
            MusicSource.LOCAL -> null
        } ?: throw IOException("来源未提供完整可下载音频")
        val target = url.toHttpUrlOrNull()?.takeIf { it.username.isEmpty() && it.password.isEmpty() }
            ?: throw IOException("来源返回的音频地址无效")
        return withContext(Dispatchers.IO) {
            val dir = directory(folder, song)
            Files.createDirectories(dir.toPath())
            network.newCall(Request.Builder().url(target).header("User-Agent", "Mozilla/5.0").build())
                .execute().use { response ->
                    val body = response.body ?: throw IOException("未收到音频数据")
                    val type = body.contentType()?.toString()?.substringBefore(';')
                    if (response.code != 200 || !(type?.startsWith("audio/") == true || type == "application/octet-stream")) {
                        throw IOException("未收到完整的音频文件")
                    }
                    val extension = response.request.url.pathSegments.lastOrNull()?.substringAfterLast('.', "")?.lowercase()
                    val ext = extension?.takeIf { it in extensions } ?: when (type) {
                        "audio/mpeg" -> "mp3"
                        "audio/flac", "audio/x-flac" -> "flac"
                        "audio/mp4", "audio/x-m4a" -> "m4a"
                        else -> throw IOException("不支持的音频格式")
                    }
                    body.byteStream().use { input ->
                        persistAudio(folder, song, ext, body.contentLength(), input)
                    }
                }
            true
        }
    }
    internal suspend fun persistAudio(
        folder: File,
        song: Song,
        extension: String,
        declaredBytes: Long,
        input: InputStream,
    ) {
        require(extension in extensions)
        val dir = directory(folder, song)
        Files.createDirectories(dir.toPath())
        val safeTitle = song.name.replace(Regex("[^\\p{L}\\p{N} _-]"), "_")
            .trim().take(72).ifEmpty { "Track" }
        val destination = File(dir, "Track - $safeTitle.$extension").toPath()
        val staging = Files.createTempFile(dir.toPath(), "download-", ".part")
        try {
            var bytes = 0L
            Files.newOutputStream(staging).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    bytes += read
                }
            }
            if (bytes <= 0 || (declaredBytes >= 0 && declaredBytes != bytes)) throw IOException("音频下载不完整")
            currentCoroutineContext().ensureActive()
            writeMetadata(File(dir, "track.json"), song)
            Files.move(staging, destination)
            changed.update { it + 1L }
        } finally {
            Files.deleteIfExists(staging)
        }
    }

}
