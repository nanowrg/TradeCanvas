package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Metadata extracted from a GitHub Release (`/releases/latest`).
 */
data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val changelog: String,
    val apkUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

/**
 * UI state for the in-app GitHub Release updater.
 */
sealed class AppUpdateState {
    data object Idle : AppUpdateState()
    data object Checking : AppUpdateState()
    data class UpToDate(val currentVersion: String) : AppUpdateState()
    data class UpdateAvailable(val release: AppReleaseInfo) : AppUpdateState()
    data class Downloading(
        val release: AppReleaseInfo,
        val progressPercent: Int?,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState()
    data class ReadyToInstall(val release: AppReleaseInfo, val apkFile: File) : AppUpdateState()
    data class NeedsInstallPermission(val release: AppReleaseInfo, val apkFile: File) : AppUpdateState()
    data class Error(val message: String, val release: AppReleaseInfo? = null) : AppUpdateState()
}

/**
 * Pure helper methods for parsing GitHub Releases and enforcing HTTPS/host safety.
 */
object AppUpdateParser {
    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    private val VERSION_REGEX = Regex("""(\d+(?:\.\d+)*)""")
    private val SAFE_FILE_REGEX = Regex("""[^A-Za-z0-9._-]""")

    fun parseVersionParts(raw: String): List<Int> {
        val match = VERSION_REGEX.find(raw.trim()) ?: return emptyList()
        return match.groupValues[1]
            .split('.')
            .mapNotNull { it.toIntOrNull() }
    }

    /**
     * Returns true strictly when [remoteVersion] is numerically greater than [currentVersion].
     * Examples: "v1.0.2" > "1.0.1", "v1.1.0" > "1.0", "1.0.0" == "1.0".
     */
    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remote = parseVersionParts(remoteVersion)
        val current = parseVersionParts(currentVersion)
        if (remote.isEmpty() || current.isEmpty()) return false
        val maxLen = maxOf(remote.size, current.size)
        for (i in 0 until maxLen) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    fun isAllowedHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val withoutScheme = trimmed.substringAfter("://")
        val host = withoutScheme.substringBefore('/').substringBefore('?').substringBefore(':').lowercase(Locale.ROOT)
        return host in ALLOWED_DOWNLOAD_HOSTS
    }

    fun sanitizeApkFileName(rawName: String, fallbackTag: String): String {
        val cleaned = rawName.trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(SAFE_FILE_REGEX, "_")
        val safeBase = if (cleaned.isNotBlank() && cleaned.lowercase(Locale.ROOT).endsWith(".apk")) {
            cleaned
        } else {
            val safeTag = fallbackTag.replace(SAFE_FILE_REGEX, "_").ifBlank { "latest" }
            "TradeCanvas-$safeTag.apk"
        }
        return safeBase.take(96)
    }

    fun parseReleaseJson(jsonText: String): AppReleaseInfo? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) return null

        val tagName = root.optString("tag_name").trim()
        if (tagName.isBlank()) return null

        val versionName = tagName.removePrefix("v").removePrefix("V").trim().ifBlank { tagName }
        val releaseName = root.optString("name").trim().ifBlank { "TradeCanvas $tagName" }
        val changelog = root.optString("body").trim()
        val htmlUrl = root.optString("html_url").trim()
            .takeIf { isAllowedHttpsUrl(it) }
            ?: "https://github.com/nanowrg/TradeCanvas/releases/latest"

        val assets = root.optJSONArray("assets") ?: return null
        var bestUrl = ""
        var bestName = ""
        var bestSize = 0L

        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").trim()
            val url = asset.optString("browser_download_url").trim()
            val size = asset.optLong("size", 0L).coerceAtLeast(0L)
            if (name.lowercase(Locale.ROOT).endsWith(".apk") && isAllowedHttpsUrl(url)) {
                bestUrl = url
                bestName = sanitizeApkFileName(name, tagName)
                bestSize = size
                if (name.contains("TradeCanvas", ignoreCase = true) && !name.contains("debug", ignoreCase = true)) {
                    break
                }
            }
        }

        if (bestUrl.isBlank()) return null

        return AppReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            releaseName = releaseName,
            changelog = changelog,
            apkUrl = bestUrl,
            apkFileName = bestName,
            apkSizeBytes = bestSize,
            htmlUrl = htmlUrl
        )
    }

    fun formatBytesMb(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}

/**
 * Process-scoped controller that checks GitHub Releases, downloads the APK into
 * `cacheDir/updates/`, and launches Android's native package installer via `FileProvider`.
 */
object AppUpdateController {
    const val GITHUB_OWNER = "nanowrg"
    const val GITHUB_REPO = "TradeCanvas"
    const val RELEASES_API_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    private const val CHECK_COOLDOWN_MS = 30 * 60 * 1000L // 30 min between auto-checks

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    private val _bannerDismissedTag = MutableStateFlow<String?>(null)
    val bannerDismissedTag: StateFlow<String?> = _bannerDismissedTag.asStateFlow()

    private val _showDialog = MutableStateFlow(false)
    val showDialog: StateFlow<Boolean> = _showDialog.asStateFlow()

    private var lastAutoCheckMs: Long = 0L
    private var activeCheckJob: Job? = null
    private var activeDownloadJob: Job? = null

    fun openDialog() {
        _showDialog.value = true
    }

    fun closeDialog() {
        _showDialog.value = false
    }

    fun dismissBannerForCurrentRelease() {
        val tag = currentRelease()?.tagName ?: return
        _bannerDismissedTag.value = tag
        _showDialog.value = false
    }

    fun currentRelease(): AppReleaseInfo? = when (val s = _state.value) {
        is AppUpdateState.UpdateAvailable -> s.release
        is AppUpdateState.Downloading -> s.release
        is AppUpdateState.ReadyToInstall -> s.release
        is AppUpdateState.NeedsInstallPermission -> s.release
        is AppUpdateState.Error -> s.release
        else -> null
    }

    fun checkForUpdates(
        context: Context,
        manual: Boolean = false,
        onUpToDate: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        if (!manual) {
            if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
            val now = System.currentTimeMillis()
            if (now - lastAutoCheckMs < CHECK_COOLDOWN_MS && _state.value !is AppUpdateState.Idle) return
            if (_state.value is AppUpdateState.Downloading ||
                _state.value is AppUpdateState.ReadyToInstall ||
                _state.value is AppUpdateState.NeedsInstallPermission
            ) {
                return
            }
            lastAutoCheckMs = now
        }

        activeCheckJob?.cancel()
        activeCheckJob = scope.launch {
            if (manual) {
                _state.value = AppUpdateState.Checking
            }
            val result = withContext(Dispatchers.IO) {
                fetchLatestRelease()
            }
            result.fold(
                onSuccess = { release ->
                    if (release == null) {
                        val msg = "No se encontró un APK en la última release."
                        if (manual) {
                            _state.value = AppUpdateState.Error(msg)
                            onError?.invoke(msg)
                        }
                        return@fold
                    }
                    val currentVersion = BuildConfig.VERSION_NAME
                    if (AppUpdateParser.isNewerVersion(release.versionName, currentVersion)) {
                        val existingApk = findCachedApk(context, release)
                        if (existingApk != null) {
                            _state.value = if (canRequestPackageInstalls(context)) {
                                AppUpdateState.ReadyToInstall(release, existingApk)
                            } else {
                                AppUpdateState.NeedsInstallPermission(release, existingApk)
                            }
                        } else {
                            _state.value = AppUpdateState.UpdateAvailable(release)
                        }
                        if (manual) {
                            _bannerDismissedTag.value = null
                            _showDialog.value = true
                        }
                    } else {
                        _state.value = AppUpdateState.UpToDate(currentVersion)
                        if (manual) onUpToDate?.invoke()
                    }
                },
                onFailure = { err ->
                    val msg = err.message?.takeIf { it.isNotBlank() } ?: "Error de red al comprobar actualizaciones."
                    if (manual) {
                        _state.value = AppUpdateState.Error(msg)
                        onError?.invoke(msg)
                    }
                }
            )
        }
    }

    fun startDownload(context: Context, release: AppReleaseInfo) {
        if (activeDownloadJob?.isActive == true) return
        val appContext = context.applicationContext
        _bannerDismissedTag.value = null
        activeDownloadJob = scope.launch {
            _state.value = AppUpdateState.Downloading(
                release = release,
                progressPercent = if (release.apkSizeBytes > 0L) 0 else null,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )
            val result = withContext(Dispatchers.IO) {
                downloadApkToCache(appContext, release) { downloaded, total ->
                    val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else null
                    _state.value = AppUpdateState.Downloading(
                        release = release,
                        progressPercent = pct,
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                }
            }
            result.fold(
                onSuccess = { apkFile ->
                    if (canRequestPackageInstalls(appContext)) {
                        _state.value = AppUpdateState.ReadyToInstall(release, apkFile)
                        launchInstaller(appContext, apkFile)
                    } else {
                        _state.value = AppUpdateState.NeedsInstallPermission(release, apkFile)
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) {
                        _state.value = AppUpdateState.UpdateAvailable(release)
                    } else {
                        val msg = err.message?.takeIf { it.isNotBlank() } ?: "No se pudo descargar el APK."
                        _state.value = AppUpdateState.Error(msg, release)
                    }
                }
            )
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        val release = currentRelease()
        _state.value = if (release != null) AppUpdateState.UpdateAvailable(release) else AppUpdateState.Idle
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun refreshInstallPermissionState(context: Context) {
        val current = _state.value
        if (current is AppUpdateState.NeedsInstallPermission && canRequestPackageInstalls(context)) {
            _state.value = AppUpdateState.ReadyToInstall(current.release, current.apkFile)
        }
    }

    fun openInstallUnknownAppsSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun installApk(context: Context, release: AppReleaseInfo, apkFile: File): Boolean {
        if (!apkFile.exists() || apkFile.length() == 0L) {
            _state.value = AppUpdateState.UpdateAvailable(release)
            return false
        }
        if (!canRequestPackageInstalls(context)) {
            _state.value = AppUpdateState.NeedsInstallPermission(release, apkFile)
            return false
        }
        return launchInstaller(context, apkFile)
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        val safeUrl = url.takeIf { AppUpdateParser.isAllowedHttpsUrl(it) } ?: RELEASES_PAGE_URL
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun launchInstaller(context: Context, apkFile: File): Boolean {
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse { err ->
            val rel = currentRelease()
            _state.value = AppUpdateState.Error(
                err.message ?: "No se pudo abrir el instalador de Android.",
                rel
            )
            false
        }
    }

    private fun fetchLatestRelease(): Result<AppReleaseInfo?> = runCatching {
        val request = Request.Builder()
            .url(RELEASES_API_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "TradeCanvas-Android/${BuildConfig.VERSION_NAME}")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("GitHub HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            AppUpdateParser.parseReleaseJson(body)
        }
    }

    private fun findCachedApk(context: Context, release: AppReleaseInfo): File? {
        val file = File(File(context.cacheDir, "updates"), release.apkFileName)
        if (!file.exists() || file.length() <= 0L) return null
        if (release.apkSizeBytes > 0L && file.length() != release.apkSizeBytes) return null
        return file
    }

    private fun downloadApkToCache(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): Result<File> = runCatching {
        require(AppUpdateParser.isAllowedHttpsUrl(release.apkUrl)) {
            "URL de descarga no permitida."
        }
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Remove previous APK files to keep cache clean.
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name != release.apkFileName) {
                runCatching { old.delete() }
            }
        }
        val tempFile = File(updatesDir, "${release.apkFileName}.part")
        val targetFile = File(updatesDir, release.apkFileName)
        if (tempFile.exists()) tempFile.delete()

        val request = Request.Builder()
            .url(release.apkUrl)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "TradeCanvas-Android/${BuildConfig.VERSION_NAME}")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Error de descarga (HTTP ${response.code})")
            }
            val finalUrl = response.request.url.toString()
            require(AppUpdateParser.isAllowedHttpsUrl(finalUrl)) {
                "Redirección de descarga no segura."
            }
            val body = response.body ?: throw IllegalStateException("Respuesta vacía al descargar APK.")
            val total = if (body.contentLength() > 0L) body.contentLength() else release.apkSizeBytes
            var downloaded = 0L
            var lastEmitBytes = 0L
            val buffer = ByteArray(16 * 1024)

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastEmitBytes >= 64 * 1024L || (total > 0L && downloaded >= total)) {
                            lastEmitBytes = downloaded
                            onProgress(downloaded, total)
                        }
                    }
                    output.flush()
                }
            }
            if (downloaded <= 0L) {
                tempFile.delete()
                throw IllegalStateException("El archivo descargado está vacío.")
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        }
    }
}
