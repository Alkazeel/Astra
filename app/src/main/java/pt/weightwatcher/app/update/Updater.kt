package pt.weightwatcher.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pt.weightwatcher.app.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Uma versão publicada no GitHub. */
data class UpdateInfo(val version: String, val notes: String, val apkUrl: String, val sizeBytes: Long)

/**
 * Atualizações sem loja. Num repositório GitHub público, a app lê primeiro o ficheiro
 * `latest.json` do ramo `updates` (publicado junto com o APK) e, se não existir, a última release
 * (https://github.com/<repo>/releases). Compara a versão e descarrega o APK.
 * O Android pede sempre confirmação antes de instalar; como a chave de assinatura é a mesma,
 * instala por cima e os dados ficam.
 */
object Updater {
    /** Repositório onde as versões são publicadas ("utilizador/repositório"). Vazio = ainda não configurado. */
    const val DEFAULT_REPO = "alkazeel/astra"

    val currentVersion: String get() = BuildConfig.VERSION_NAME

    /** Compara versões "1.10.2" > "1.9" (ignora o "v" inicial e sufixos). */
    fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V").split('.', '-', ' ')
            .map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(remote); val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun parseRelease(json: String): UpdateInfo? {
        val o = JSONObject(json)
        if (o.optBoolean("draft") || o.optBoolean("prerelease")) return null
        val assets = o.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                return UpdateInfo(
                    version = o.optString("tag_name").removePrefix("v"),
                    notes = o.optString("body").trim(),
                    apkUrl = a.getString("browser_download_url"),
                    sizeBytes = a.optLong("size"),
                )
            }
        }
        return null
    }

    /** Formato de latest.json: {"version":"1.5.1","notes":"...","apk":"Astra-1.5.1.apk","size":123}. O apk pode ser relativo. */
    fun parseManifest(json: String, baseUrl: String): UpdateInfo? {
        val o = JSONObject(json)
        val v = o.optString("version").takeIf { it.isNotBlank() } ?: return null
        val apk = o.optString("apk").takeIf { it.isNotBlank() } ?: return null
        return UpdateInfo(v.removePrefix("v"), o.optString("notes").trim(), if (apk.startsWith("http")) apk else "$baseUrl/$apk", o.optLong("size"))
    }

    sealed interface Check {
        data class Available(val info: UpdateInfo) : Check
        data object UpToDate : Check
        data object NotConfigured : Check
        data class Failed(val reason: String) : Check
    }

    suspend fun check(repo: String, base: String = "https://api.github.com", raw: String = "https://raw.githubusercontent.com"): Check = withContext(Dispatchers.IO) {
        if (repo.isBlank() || !repo.contains('/')) return@withContext Check.NotConfigured
        try {
            val dir = "$raw/${repo.trim()}/updates"
            val m = (URL("$dir/latest.json").openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "Astra-Android")
                useCaches = false
                connectTimeout = 10_000; readTimeout = 15_000
            }
            if (m.responseCode == 200) {
                val info = parseManifest(m.inputStream.bufferedReader().use { it.readText() }, dir)
                if (info != null) return@withContext if (isNewer(info.version, currentVersion)) Check.Available(info) else Check.UpToDate
            }
            m.disconnect()
            val c = (URL("$base/repos/${repo.trim()}/releases/latest").openConnection() as HttpURLConnection).apply {
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Astra-Android")
                connectTimeout = 10_000; readTimeout = 15_000
            }
            when (val code = c.responseCode) {
                200 -> {
                    val info = parseRelease(c.inputStream.bufferedReader().use { it.readText() })
                    if (info != null && isNewer(info.version, currentVersion)) Check.Available(info) else Check.UpToDate
                }
                404 -> Check.Failed("Não encontrei versões em $repo (o repositório tem de ser público).")
                else -> Check.Failed("O GitHub respondeu com o erro $code.")
            }
        } catch (e: IOException) {
            Check.Failed("Não consegui ligar ao GitHub. Verifica a internet.")
        } catch (e: org.json.JSONException) {
            // ex.: redes Wi-Fi com página de entrada respondem HTML; antes isto fechava a app no arranque
            Check.Failed("O GitHub deu uma resposta inesperada. Tenta noutra rede.")
        }
    }

    /** Descarrega o APK para a cache. [progress] recebe 0..1. */
    suspend fun download(ctx: Context, info: UpdateInfo, progress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val out = File(dir, "Astra-${info.version}.apk")
        var url = URL(info.apkUrl)
        var conn: HttpURLConnection
        var hops = 0
        while (true) {
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Astra-Android")
                connectTimeout = 15_000; readTimeout = 30_000
            }
            val code = conn.responseCode
            if (code in 300..399 && hops++ < 5) { url = URL(url, conn.getHeaderField("Location")); conn.disconnect(); continue }
            if (code != 200) throw IOException("HTTP $code")
            break
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
        conn.inputStream.use { input ->
            out.outputStream().use { o ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    o.write(buf, 0, n); done += n
                    if (total > 0) progress((done.toFloat() / total).coerceIn(0f, 1f))
                }
            }
        }
        out
    }

    /** O Android 8+ exige autorizar "instalar apps desconhecidas" para a própria Astra. */
    fun canInstall(ctx: Context) = Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) ctx.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", apk)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
