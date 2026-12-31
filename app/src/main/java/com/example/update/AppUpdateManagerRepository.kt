package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.example.data.preferences.UserPreferencesRepository
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlin.coroutines.resume

data class AppReleaseEntry(
    val versionCode: Int,
    val versionName: String,
    val title: String,
    val highlights: List<String>
)

object AppReleaseChangelog {
    val entries: List<AppReleaseEntry> = listOf(
        AppReleaseEntry(
            versionCode = 4,
            versionName = "1.3",
            title = "تنبيه الصلاة على النبي بالخلفية وتنظيم الإعدادات",
            highlights = listOf(
                "تشغيل تذكير الصلاة على النبي ﷺ صوتياً في الخلفية حتى عند إغلاق التطبيق أو إعادة تشغيل الهاتف",
                "إضافة بطاقة حالة الأذونات في قسم الأذكار لضمان عمل التنبيهات الصوتية بدقة",
                "تنظيم شاشة الإعدادات في تبويب أقسام واضح وقوائم قابلة للطي",
                "تكبير بطاقات قائمة قصص الأنبياء ونص القراءة مع أزرار التحكم بحجم الخط"
            )
        ),
        AppReleaseEntry(
            versionCode = 3,
            versionName = "1.2",
            title = "التمرير المتصل للمصحف والساعات ومواقيت الصلاة",
            highlights = listOf(
                "إضافة وضع التمرير المتصل للمصحف الشريف (كمنشورات فيسبوك) بجانب تقليب الصفحات مع التبديل من الشريط العلوي",
                "إضافة ١٠ استيلات جديدة لساعة الشاشة الرئيسية و١٣ خطاً و٨ أشكال للويدجت",
                "تحديث دقة مواقيت الصلاة حسب المنطقة الزمنية مع زر تحديث فوري وضبط الدقائق"
            )
        ),
        AppReleaseEntry(
            versionCode = 2,
            versionName = "1.1",
            title = "المصحف المطوّر ونظام التحديثات",
            highlights = listOf(
                "إضافة نظام البحث عن التحديثات وعرض ما الجديد تلقائياً عند التحديث",
                "عرض كل صفحة من المصحف المصوّر منفردة بحجم أوضح وتطويل رأسي مريح للقراءة",
                "تطوير قسم قصص الأنبياء بواجهة أسماء مستقلة وفتح كل قصة بملء الشاشة",
                "إضافة صوت الصلاة على النبي وتعدّد أصوات الأذان و٤ أشكال للشاشة الرئيسية"
            )
        ),
        AppReleaseEntry(
            versionCode = 1,
            versionName = "1.0",
            title = "الإصدار الأول من ميقات",
            highlights = listOf(
                "مواقيت الصلاة الدقيقة والعد التنازلي والطقس والودجت القابل للتخصيص",
                "بوصلة القبلة التفاعلية ومصحف القراءة والتفسير والتلاوة الصوتية",
                "الأذكار والمسبحة والمنبّه الصوتي"
            )
        )
    )

    fun latestEntry(): AppReleaseEntry = entries.first()
}

data class RemoteReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState

    data class PlayUpdateAvailable(
        val availableVersionCode: Int,
        val stalenessDays: Int?,
        val appUpdateInfo: AppUpdateInfo,
        val allowFlexible: Boolean,
        val allowImmediate: Boolean
    ) : AppUpdateUiState

    data class PlayDownloading(
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : AppUpdateUiState

    data class PlayDownloadedReady(
        val availableVersionCode: Int?
    ) : AppUpdateUiState

    data class RemoteReleaseAvailable(
        val versionName: String,
        val versionCode: Int,
        val releaseNotes: String,
        val releaseUrl: String,
        val sourceLabel: String
    ) : AppUpdateUiState

    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val sourceLabel: String,
        val checkedAtMillis: Long
    ) : AppUpdateUiState

    data class SourceSetupNeeded(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val detailMessage: String
    ) : AppUpdateUiState

    data class Error(
        val message: String
    ) : AppUpdateUiState
}

class AppUpdateManagerRepository(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val appContext = context.applicationContext
    private val playUpdateManager: AppUpdateManager by lazy {
        AppUpdateManagerFactory.create(appContext)
    }

    private val _state = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    private var listenerRegistered = false
    private val installStateListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                _state.value = AppUpdateUiState.PlayDownloading(
                    bytesDownloaded = installState.bytesDownloaded(),
                    totalBytes = installState.totalBytesToDownload().coerceAtLeast(1L)
                )
            }
            InstallStatus.DOWNLOADED -> {
                _state.value = AppUpdateUiState.PlayDownloadedReady(availableVersionCode = null)
            }
            InstallStatus.FAILED -> {
                _state.value = AppUpdateUiState.Error("تعذر إكمال تنزيل التحديث من متجر Google Play")
            }
            InstallStatus.INSTALLED -> {
                _state.value = AppUpdateUiState.UpToDate(
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    sourceLabel = "Google Play",
                    checkedAtMillis = System.currentTimeMillis()
                )
            }
            else -> Unit
        }
    }

    fun registerListener() {
        if (!listenerRegistered) {
            runCatching {
                playUpdateManager.registerListener(installStateListener)
                listenerRegistered = true
            }
        }
    }

    fun unregisterListener() {
        if (listenerRegistered) {
            runCatching {
                playUpdateManager.unregisterListener(installStateListener)
            }
            listenerRegistered = false
        }
    }

    suspend fun checkForUpdates(
        manual: Boolean,
        offlineOnlyMode: Boolean,
        customFeedUrl: String
    ) {
        if (offlineOnlyMode) {
            if (manual) {
                _state.value = AppUpdateUiState.Error(
                    "الوضع المحلي (بدون إنترنت) مفعّل حالياً. أوقف الوضع المحلي من الإعدادات للبحث عن التحديثات."
                )
            }
            return
        }

        if (manual || _state.value == AppUpdateUiState.Idle) {
            _state.value = AppUpdateUiState.Checking
        }

        val now = System.currentTimeMillis()
        // 1. Check Google Play Store In-App Updates first
        val playOutcome = queryPlayAppUpdateInfo()
        if (playOutcome != null) {
            if (playOutcome.installStatus() == InstallStatus.DOWNLOADED) {
                preferencesRepository.saveLastUpdateCheckTime(now)
                _state.value = AppUpdateUiState.PlayDownloadedReady(playOutcome.availableVersionCode())
                return
            }

            if (playOutcome.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                val allowFlexible = playOutcome.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                val allowImmediate = playOutcome.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                if (allowFlexible || allowImmediate) {
                    preferencesRepository.saveLastUpdateCheckTime(now)
                    _state.value = AppUpdateUiState.PlayUpdateAvailable(
                        availableVersionCode = playOutcome.availableVersionCode(),
                        stalenessDays = playOutcome.clientVersionStalenessDays(),
                        appUpdateInfo = playOutcome,
                        allowFlexible = allowFlexible,
                        allowImmediate = allowImmediate
                    )
                    return
                }
            } else if (playOutcome.updateAvailability() == UpdateAvailability.UPDATE_NOT_AVAILABLE) {
                // Play Store confirms we're on the latest version (only if no custom feed overrides)
                val normalizedFeed = normalizeUpdateFeedUrl(
                    customFeedUrl.ifBlank { BuildConfig.APP_UPDATE_FEED_URL }
                )
                if (normalizedFeed.isBlank()) {
                    preferencesRepository.saveLastUpdateCheckTime(now)
                    _state.value = AppUpdateUiState.UpToDate(
                        currentVersionName = BuildConfig.VERSION_NAME,
                        currentVersionCode = BuildConfig.VERSION_CODE,
                        sourceLabel = "Google Play",
                        checkedAtMillis = now
                    )
                    return
                }
            }
        }

        // 2. Check configured remote release feed (GitHub Releases or JSON version manifest)
        val rawFeed = customFeedUrl.ifBlank { BuildConfig.APP_UPDATE_FEED_URL }
        val normalizedFeedUrl = normalizeUpdateFeedUrl(rawFeed)
        if (normalizedFeedUrl.isNotBlank()) {
            val remoteResult = fetchRemoteRelease(normalizedFeedUrl)
            remoteResult.fold(
                onSuccess = { release ->
                    preferencesRepository.saveLastUpdateCheckTime(now)
                    if (release != null && isNewerRelease(release)) {
                        _state.value = AppUpdateUiState.RemoteReleaseAvailable(
                            versionName = release.versionName,
                            versionCode = release.versionCode,
                            releaseNotes = release.releaseNotes,
                            releaseUrl = release.downloadUrl,
                            sourceLabel = if (normalizedFeedUrl.contains("api.github.com")) "GitHub Releases" else "مصدر التحديثات"
                        )
                    } else {
                        _state.value = AppUpdateUiState.UpToDate(
                            currentVersionName = BuildConfig.VERSION_NAME,
                            currentVersionCode = BuildConfig.VERSION_CODE,
                            sourceLabel = if (normalizedFeedUrl.contains("api.github.com")) "GitHub Releases" else "مصدر التحديثات",
                            checkedAtMillis = now
                        )
                    }
                },
                onFailure = { error ->
                    if (manual) {
                        _state.value = AppUpdateUiState.Error(
                            error.localizedMessage ?: "تعذّر الوصول إلى رابط التحديثات، تأكد من الاتصال أو صحة الرابط"
                        )
                    }
                }
            )
            return
        }

        // 3. Neither Google Play ownership nor custom GitHub/JSON feed is linked yet
        if (manual) {
            _state.value = AppUpdateUiState.SourceSetupNeeded(
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE,
                detailMessage = "الإصدار الحالي v${BuildConfig.VERSION_NAME} (بناء ${BuildConfig.VERSION_CODE}). لاستقبال التحديثات تلقائياً عند نشر تعديلات جديدة، انشر التطبيق على Google Play أو أضف رابط GitHub / JSON بالأسفل."
            )
        } else {
            _state.value = AppUpdateUiState.Idle
        }
    }

    fun resumeInProgressPlayUpdateIfNeeded(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        playUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                _state.value = AppUpdateUiState.PlayDownloadedReady(info.availableVersionCode())
            } else if (
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
                info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {
                runCatching {
                    playUpdateManager.startUpdateFlowForResult(
                        info,
                        launcher,
                        AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                    )
                }
            }
        }
    }

    fun startPlayUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        info: AppUpdateInfo,
        preferImmediate: Boolean
    ): Boolean {
        val type = when {
            preferImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            else -> return false
        }
        registerListener()
        return runCatching {
            playUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(type).build()
            )
            true
        }.getOrElse { err ->
            Log.w(TAG, "Failed to start Play update flow", err)
            false
        }
    }

    fun completePlayUpdate() {
        runCatching {
            playUpdateManager.completeUpdate()
        }.onFailure { err ->
            _state.value = AppUpdateUiState.Error(err.localizedMessage ?: "تعذّر إتمام تثبيت التحديث")
        }
    }

    fun openReleaseUrl(url: String): Boolean {
        val safeUrl = url.trim()
        if (!safeUrl.startsWith("https://") && !safeUrl.startsWith("http://")) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private suspend fun queryPlayAppUpdateInfo(): AppUpdateInfo? =
        suspendCancellableCoroutine { cont ->
            runCatching {
                playUpdateManager.appUpdateInfo
                    .addOnSuccessListener { info ->
                        if (cont.isActive) cont.resume(info)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }

    private suspend fun fetchRemoteRelease(url: String): Result<RemoteReleaseInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json, application/json")
                    .header("User-Agent", "MiqatAndroidApp/${BuildConfig.VERSION_NAME}")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("خطأ في خادم التحديثات (${response.code})")
                    }
                    val body = response.body?.string().orEmpty()
                    parseRemoteReleaseJson(body, url)
                }
            }
        }

    companion object {
        private const val TAG = "AppUpdateManagerRepo"

        fun normalizeUpdateFeedUrl(rawInput: String): String {
            val trimmed = rawInput.trim().trimEnd('/')
            if (trimmed.isEmpty()) return ""

            // Match short "owner/repo" format
            val shortRepoRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
            if (shortRepoRegex.matches(trimmed)) {
                return "https://api.github.com/repos/$trimmed/releases/latest"
            }

            // Match "https://github.com/owner/repo"
            val githubWebRegex = Regex("^https?://(?:www\\.)?github\\.com/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+)(?:/releases.*)?$")
            githubWebRegex.find(trimmed)?.let { match ->
                return "https://api.github.com/repos/${match.groupValues[1]}/releases/latest"
            }

            if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
                return trimmed
            }
            return ""
        }

        fun parseRemoteReleaseJson(jsonBody: String, fallbackUrl: String): RemoteReleaseInfo? {
            if (jsonBody.isBlank()) return null
            val obj = JSONObject(jsonBody)

            // Format A: GitHub Releases API JSON
            if (obj.has("tag_name")) {
                val rawTag = obj.optString("tag_name", "").trim()
                val versionName = rawTag.removePrefix("v").removePrefix("V").trim()
                val releaseName = obj.optString("name", "").ifBlank { "الإصدار $versionName" }
                val body = obj.optString("body", "").trim().ifBlank { releaseName }
                val htmlUrl = obj.optString("html_url", "").trim().ifBlank { fallbackUrl }
                var apkUrl = htmlUrl
                val assets = obj.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val assetUrl = asset.optString("browser_download_url", "")
                        if (assetUrl.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = assetUrl
                            break
                        }
                    }
                }
                val parsedCode = obj.optInt("versionCode", 0).takeIf { it > 0 }
                    ?: parseVersionCodeFromString(versionName)
                return RemoteReleaseInfo(
                    versionCode = parsedCode,
                    versionName = versionName.ifBlank { parsedCode.toString() },
                    releaseNotes = body,
                    downloadUrl = apkUrl
                )
            }

            // Format B: Custom manifest JSON { versionCode, versionName, notes/changelog, downloadUrl/url }
            val versionCode = obj.optInt("versionCode", 0)
            val versionName = obj.optString("versionName", "").trim()
            if (versionCode <= 0 && versionName.isBlank()) return null
            val notes = obj.optString("notes", "")
                .ifBlank { obj.optString("changelog", "") }
                .ifBlank { "يتوفر إصدار أحدث من التطبيق" }
            val downloadUrl = obj.optString("downloadUrl", "")
                .ifBlank { obj.optString("url", "") }
                .ifBlank { fallbackUrl }

            return RemoteReleaseInfo(
                versionCode = if (versionCode > 0) versionCode else parseVersionCodeFromString(versionName),
                versionName = versionName.ifBlank { versionCode.toString() },
                releaseNotes = notes,
                downloadUrl = downloadUrl
            )
        }

        fun isNewerRelease(
            release: RemoteReleaseInfo,
            currentVersionCode: Int = BuildConfig.VERSION_CODE,
            currentVersionName: String = BuildConfig.VERSION_NAME
        ): Boolean {
            if (release.versionCode > 0 && release.versionCode > currentVersionCode) {
                return true
            }
            return compareSemanticVersions(release.versionName, currentVersionName) > 0
        }

        fun compareSemanticVersions(candidate: String, current: String): Int {
            val cleanA = candidate.trim().removePrefix("v").removePrefix("V")
                .substringBefore('-').substringBefore('+')
            val cleanB = current.trim().removePrefix("v").removePrefix("V")
                .substringBefore('-').substringBefore('+')
            val partsA = cleanA.split('.').mapNotNull { it.toIntOrNull() }
            val partsB = cleanB.split('.').mapNotNull { it.toIntOrNull() }
            if (partsA.isEmpty() || partsB.isEmpty()) return 0
            val maxLen = maxOf(partsA.size, partsB.size)
            for (i in 0 until maxLen) {
                val a = partsA.getOrElse(i) { 0 }
                val b = partsB.getOrElse(i) { 0 }
                if (a != b) return a.compareTo(b)
            }
            return 0
        }

        private fun parseVersionCodeFromString(versionName: String): Int {
            val parts = versionName.split('.').mapNotNull { it.toIntOrNull() }
            if (parts.isEmpty()) return 0
            val major = parts.getOrElse(0) { 0 }
            val minor = parts.getOrElse(1) { 0 }
            val patch = parts.getOrElse(2) { 0 }
            return major * 10000 + minor * 100 + patch
        }
    }
}
