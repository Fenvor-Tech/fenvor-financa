package fenvor.financa.core.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Where .github/workflows/release.yml publishes every build of main. Public, so no token is needed. */
private const val Repository = "Fenvor-Tech/fenvor-financa"
private const val LatestReleaseUrl = "https://api.github.com/repos/$Repository/releases/latest"

/** Only APKs attached to this repository's releases are downloaded. */
private const val DownloadPrefix = "https://github.com/$Repository/releases/download/"

/** A published build: tag "v1.0.<versionCode>" with the APK attached. */
data class AppRelease(val versionCode: Long, val versionName: String, val apkUrl: String) {
    companion object {
        /** Reads GitHub's "latest release" answer; null when it isn't a build of this app. */
        fun parse(json: String): AppRelease? {
            val release = JSONObject(json)
            val name = release.optString("tag_name").removePrefix("v")
            val code = name.substringAfterLast('.').toLongOrNull() ?: return null
            val assets = release.optJSONArray("assets") ?: return null
            val apk = (0 until assets.length())
                .map { assets.getJSONObject(it).optString("browser_download_url") }
                .firstOrNull { it.startsWith(DownloadPrefix) && it.endsWith(".apk") }
                ?: return null
            return AppRelease(code, name, apk)
        }
    }
}

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: AppRelease) : UpdateState
    /** [percent] is null while the size is unknown. */
    data class Downloading(val release: AppRelease, val percent: Int?) : UpdateState
    /** Downloaded and handed to the installer, which opens again on the next tap. */
    data class Ready(val release: AppRelease, val apk: File) : UpdateState
    data object Failed : UpdateState
}

/**
 * Looks on GitHub for a newer build, downloads its APK and opens Android's installer. Android only
 * installs it over this app when both are signed with the same key. Runs in the app's scope, so a
 * download goes on after leaving Configurações.
 */
class AppUpdater(private val context: Context, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = mutableState.asStateFlow()

    private val installedVersion: Long by lazy {
        PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
    }

    /** What a tap on the update row does now: check, download or install. */
    fun advance() {
        when (val current = mutableState.value) {
            UpdateState.Idle, UpdateState.UpToDate, UpdateState.Failed -> check()
            is UpdateState.Available -> download(current.release)
            is UpdateState.Ready -> install(current.apk)
            UpdateState.Checking, is UpdateState.Downloading -> Unit
        }
    }

    private fun check() {
        mutableState.value = UpdateState.Checking
        launch {
            val latest = fetchLatest()
            mutableState.value =
                if (latest != null && latest.versionCode > installedVersion) UpdateState.Available(latest) else UpdateState.UpToDate
        }
    }

    private fun download(release: AppRelease) {
        mutableState.value = UpdateState.Downloading(release, null)
        launch {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val part = File(dir, "fenvor-financa.apk.part")
            val apk = File(dir, "fenvor-financa.apk")
            open(release.apkUrl).use { connection ->
                val total = connection.ok().contentLengthLong
                connection.inputStream.use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            if (total > 0) mutableState.value = UpdateState.Downloading(release, (done * 100 / total).toInt())
                        }
                    }
                }
            }
            apk.delete()
            if (!part.renameTo(apk)) throw IOException("Could not save the download")
            mutableState.value = UpdateState.Ready(release, apk)
            install(apk)
        }
    }

    private fun install(apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            mutableState.value = UpdateState.Failed
        }
    }

    /** The latest release, or null when nothing was published yet (GitHub answers 404). */
    private fun fetchLatest(): AppRelease? = open(LatestReleaseUrl).use { connection ->
        if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return@use null
        AppRelease.parse(connection.ok().inputStream.bufferedReader().use { it.readText() })
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "fenvor-financa")
        setRequestProperty("Accept", "application/vnd.github+json")
    }

    private fun HttpURLConnection.ok() = apply {
        if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("GitHub answered $responseCode")
    }

    private fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T =
        try {
            block(this)
        } finally {
            disconnect()
        }

    private fun launch(block: suspend () -> Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                block()
            } catch (_: IOException) {
                mutableState.value = UpdateState.Failed
            } catch (_: JSONException) {
                mutableState.value = UpdateState.Failed
            }
        }
    }
}
