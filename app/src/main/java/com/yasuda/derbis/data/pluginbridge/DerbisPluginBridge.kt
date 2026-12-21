package com.yasuda.derbis.data.pluginbridge

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.yasuda.derbis.data.PlaybackSourceIdentity
import com.yasuda.derbis.domain.AlternativeAudioSource
import com.yasuda.derbis.domain.AlternativeMatchVerdict
import com.yasuda.derbis.domain.PlaybackDeliveryMethod
import com.yasuda.derbis.domain.PlaybackStreamDescriptor
import com.yasuda.derbis.domain.PlaybackStreamKind
import com.yasuda.derbis.domain.PlaybackStreamProvenance
import com.yasuda.derbis.domain.ResolvedPlaybackManifest
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.player.audio.DerbisDolbyAtmos
import com.yasuda.derbis.player.audio.DerbisLosslessOutput
import com.yasuda.derbis.player.audio.isDolbyAtmosStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.io.IOException
import java.net.InetAddress
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class PluginBridgeKind {
    DERBIS_HTTP_ADDON,
    INTERNET_ARCHIVE_LOSSLESS,
    AUDIUS_OPEN,
    ARCHIVE_NETLABELS_FLAC
}

@Immutable
data class PluginBridgeQualityOption(
    val value: String,
    val label: String
)

@Immutable
data class PluginBridgeSource(
    val id: String,
    val name: String,
    val description: String = "",
    val baseUrl: String = "",
    val kind: PluginBridgeKind = PluginBridgeKind.DERBIS_HTTP_ADDON,
    val enabled: Boolean = false,
    val builtIn: Boolean = false,
    val supportsLossless: Boolean = true,
    val supportsAtmos: Boolean = false,
    val checkValidLossless: Boolean = false,
    val preferredQuality: String = "LOSSLESS",
    val qualityOptions: List<PluginBridgeQualityOption> = emptyList()
) {
    val isReady: Boolean
        get() = kind == PluginBridgeKind.INTERNET_ARCHIVE_LOSSLESS ||
            kind == PluginBridgeKind.AUDIUS_OPEN ||
            kind == PluginBridgeKind.ARCHIVE_NETLABELS_FLAC ||
            baseUrl.isNotBlank()
}

@Immutable
data class PluginBridgeState(
    val enabled: Boolean = false,
    val plugins: List<PluginBridgeSource> = defaultPluginBridgeLibrary()
)

@Immutable
data class PluginBridgeTestResult(
    val ok: Boolean,
    val message: String,
    val manifestName: String? = null,
    val qualityOptions: List<PluginBridgeQualityOption> = emptyList(),
    val checkValidLossless: Boolean = false,
    val supportsAtmos: Boolean = false
)

internal data class PluginBridgeResolvedStream(
    val pluginId: String,
    val pluginName: String,
    val providerTrackId: String,
    val url: String,
    val mimeType: String,
    val codec: String,
    val container: String,
    val bitrateKbps: Int,
    val qualityLabel: String,
    val isLossless: Boolean,
    val isAtmos: Boolean,
    val durationMs: Long
)

fun defaultPluginBridgeLibrary(): List<PluginBridgeSource> = listOf(
    PluginBridgeSource(
        id = "builtin_derbis_hires",
        name = "Derbis Hi-Res FLAC",
        description = "24-bit/192 kHz Hi-Res FLAC, CD Lossless & Dolby Atmos via public no-account bridge.",
        baseUrl = "https://bitchord.confih.tech",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = true,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = true,
        checkValidLossless = false,
        preferredQuality = "HI_RES_LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Hi-Res 24-bit FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless 16-bit FLAC"),
            PluginBridgeQualityOption("DOLBY_ATMOS", "Dolby Atmos"),
            PluginBridgeQualityOption("HIGH", "High Quality")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_atmos",
        name = "Derbis Dolby Atmos Spatial",
        description = "Dedicated E-AC-3 JOC Dolby Atmos spatial audio bridge (auto-gated by device decoder).",
        baseUrl = "https://bitchord.confih.tech",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = false,
        supportsAtmos = true,
        checkValidLossless = false,
        preferredQuality = "DOLBY_ATMOS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("DOLBY_ATMOS", "Dolby Atmos (E-AC-3 JOC)"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless Stereo Fallback")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_cd_lossless",
        name = "Derbis CD Lossless 16-bit",
        description = "Bit-exact 16-bit/44.1 kHz CD-quality FLAC bridge for faster buffering on mobile data.",
        baseUrl = "https://bitchord.confih.tech",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("LOSSLESS", "CD Lossless 16-bit"),
            PluginBridgeQualityOption("HIGH", "High 320 kbps")
        )
    ),
    PluginBridgeSource(
        id = "builtin_rezen_hires",
        name = "ReZenOnance Hi-Res FLAC",
        description = "Public Lossless FLAC bridge with automatic fallback when unavailable.",
        baseUrl = "https://rezen-lossless.vercel.app/p/qobuz",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "HI_RES_LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Hi-Res 24-bit FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless 16-bit FLAC")
        )
    ),
    PluginBridgeSource(
        id = "builtin_rezen_tidal",
        name = "ReZenOnance Tidal / Atmos",
        description = "Public Tidal & Dolby Atmos pool bridge via ReZenOnance.",
        baseUrl = "https://rezen-lossless.vercel.app/p/tidal",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = true,
        checkValidLossless = false,
        preferredQuality = "LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Hi-Res FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC"),
            PluginBridgeQualityOption("DOLBY_ATMOS", "Dolby Atmos")
        )
    ),
    PluginBridgeSource(
        id = "builtin_internet_archive_lossless",
        name = "Internet Archive Lossless",
        description = "Open-access FLAC & WAV recordings from archive.org — ready out of the box.",
        baseUrl = "https://archive.org",
        kind = PluginBridgeKind.INTERNET_ARCHIVE_LOSSLESS,
        enabled = true,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "FLAC",
        qualityOptions = listOf(
            PluginBridgeQualityOption("FLAC", "Lossless FLAC"),
            PluginBridgeQualityOption("WAV", "Uncompressed WAV")
        )
    ),
    PluginBridgeSource(
        id = "builtin_archive_netlabels",
        name = "Netlabels & Live Music FLAC",
        description = "Open-access lossless live concerts & independent netlabel FLAC archives on archive.org.",
        baseUrl = "https://archive.org",
        kind = PluginBridgeKind.ARCHIVE_NETLABELS_FLAC,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "FLAC",
        qualityOptions = listOf(
            PluginBridgeQualityOption("FLAC", "24-bit / 16-bit FLAC"),
            PluginBridgeQualityOption("WAV", "Uncompressed WAV")
        )
    ),
    PluginBridgeSource(
        id = "builtin_audius_open",
        name = "Audius Open Catalog",
        description = "Decentralized open-access 320 kbps artist catalog — no login required.",
        baseUrl = "https://discoveryprovider.audius.co",
        kind = PluginBridgeKind.AUDIUS_OPEN,
        enabled = false,
        builtIn = true,
        supportsLossless = false,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "HIGH",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HIGH", "320 kbps Stream")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_qobuz_bridge",
        name = "Derbis Qobuz + Archive Bridge",
        description = "Verified 24-bit/192 kHz FLAC bridge slot (compatible with hires-addon servers).",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "HI_RES_LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "24-bit/192 kHz FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "16-bit/44.1 kHz FLAC")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_multisource",
        name = "Derbis Multi-Source Lossless Gateway",
        description = "Multi-provider Hi-Res FLAC gateway that races multiple backends for fastest start.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = true,
        checkValidLossless = false,
        preferredQuality = "HI_RES_LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Hi-Res FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC"),
            PluginBridgeQualityOption("DOLBY_ATMOS", "Dolby Atmos")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_credential_free",
        name = "Derbis Credential-Free FLAC",
        description = "True FLAC bridge slot for credential-free open catalogue servers.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC"),
            PluginBridgeQualityOption("HIGH", "High Quality")
        )
    ),
    PluginBridgeSource(
        id = "builtin_selfhosted_hires",
        name = "Self-Hosted (Plex / Jellyfin / Navidrome)",
        description = "Connect your own LAN or remote personal lossless library bridge.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = true,
        checkValidLossless = false,
        preferredQuality = "LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Original / Hi-Res"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC"),
            PluginBridgeQualityOption("HIGH", "320 kbps")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_navidrome",
        name = "Derbis Navidrome / Subsonic Bridge",
        description = "Dedicated slot for self-hosted Navidrome & OpenSubsonic FLAC bridge servers.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Original Bit-Exact"),
            PluginBridgeQualityOption("LOSSLESS", "FLAC Lossless")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_jellyfin",
        name = "Derbis Jellyfin / Emby Hi-Res",
        description = "Dedicated slot for self-hosted Jellyfin & Emby lossless FLAC/ALAC servers.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = true,
        checkValidLossless = false,
        preferredQuality = "HI_RES_LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Original Hi-Res"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC")
        )
    ),
    PluginBridgeSource(
        id = "builtin_telegram_flac",
        name = "Telegram Personal FLAC Bridge",
        description = "Stream your personal Telegram Hi-Res/FLAC channel via self-hosted Telegram bridge.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Original FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless")
        )
    ),
    PluginBridgeSource(
        id = "builtin_cf_worker_lossless",
        name = "Cloudflare Worker Lossless",
        description = "Self-hosted Cloudflare Worker / Node.js multi-provider lossless bridge.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "HI_RES_LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Hi-Res FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC")
        )
    ),
    PluginBridgeSource(
        id = "builtin_monochrome_flac",
        name = "Monochrome FLAC Gateway",
        description = "Compatible with Monochrome & community FLAC lossless gateway servers.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Hi-Res FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC")
        )
    ),
    PluginBridgeSource(
        id = "builtin_octave_derbis",
        name = "Octave Derbis Source",
        description = "Compatible with Octave HTTP addon music source servers.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = false,
        checkValidLossless = false,
        preferredQuality = "LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("LOSSLESS", "Lossless"),
            PluginBridgeQualityOption("HIGH", "High Quality")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_vercel_bridge",
        name = "Derbis Serverless Edge Bridge",
        description = "Preset for Vercel / Deno Deploy / Fly.io edge lossless HTTP addon deployments.",
        baseUrl = "",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = true,
        checkValidLossless = false,
        preferredQuality = "HI_RES_LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Hi-Res FLAC"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC"),
            PluginBridgeQualityOption("DOLBY_ATMOS", "Dolby Atmos")
        )
    ),
    PluginBridgeSource(
        id = "builtin_derbis_lan_local",
        name = "Derbis Local LAN Bridge",
        description = "Quick-connect slot for a local PC/NAS bridge on your Wi-Fi (e.g. http://192.168.1.x:8787).",
        baseUrl = "http://127.0.0.1:8787",
        kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
        enabled = false,
        builtIn = true,
        supportsLossless = true,
        supportsAtmos = true,
        checkValidLossless = false,
        preferredQuality = "HI_RES_LOSSLESS",
        qualityOptions = listOf(
            PluginBridgeQualityOption("HI_RES_LOSSLESS", "Original Lossless"),
            PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC")
        )
    )
)

object DerbisPluginBridge {
    private const val PREFS_NAME = "derbis_plugin_bridge"
    private const val KEY_ENABLED = "bridge_enabled"
    private const val KEY_PLUGINS = "bridge_plugins_v1"
    private const val MAX_RESPONSE_BYTES = 262_144L
    private const val BRIDGE_TOTAL_TIMEOUT_MS = 4_500L
    private const val PER_PLUGIN_TIMEOUT_MS = 3_200L
    private const val STREAM_TTL_MS = 30 * 60 * 1_000L

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .writeTimeout(3, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    @Volatile
    private var initialized = false
    private val _state = MutableStateFlow(PluginBridgeState())
    val state: StateFlow<PluginBridgeState> = _state.asStateFlow()

    fun ensureLoaded(context: Context): PluginBridgeState {
        if (initialized) return _state.value
        synchronized(this) {
            if (initialized) return _state.value
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean(KEY_ENABLED, false)
            val storedJson = prefs.getString(KEY_PLUGINS, null)
            val plugins = if (storedJson.isNullOrBlank()) {
                defaultPluginBridgeLibrary()
            } else {
                parsePluginsJson(storedJson).ifEmpty { defaultPluginBridgeLibrary() }
            }
            val loaded = PluginBridgeState(enabled = enabled, plugins = mergeBuiltIns(plugins))
            _state.value = loaded
            initialized = true
            return loaded
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val current = ensureLoaded(context)
        val updated = current.copy(enabled = enabled)
        persist(context, updated)
    }

    fun togglePlugin(context: Context, pluginId: String, enabled: Boolean) {
        val current = ensureLoaded(context)
        val updated = current.copy(
            plugins = current.plugins.map { if (it.id == pluginId) it.copy(enabled = enabled) else it }
        )
        persist(context, updated)
    }

    fun updatePluginUrl(context: Context, pluginId: String, rawUrl: String) {
        val normalized = normalizeAddonBaseUrl(rawUrl)
        val current = ensureLoaded(context)
        val updated = current.copy(
            plugins = current.plugins.map { plugin ->
                if (plugin.id == pluginId) {
                    plugin.copy(baseUrl = normalized, enabled = if (normalized.isNotBlank()) true else plugin.enabled)
                } else {
                    plugin
                }
            }
        )
        persist(context, updated)
    }

    fun updatePluginQuality(context: Context, pluginId: String, quality: String) {
        val current = ensureLoaded(context)
        val updated = current.copy(
            plugins = current.plugins.map { if (it.id == pluginId) it.copy(preferredQuality = quality) else it }
        )
        persist(context, updated)
    }

    fun addCustomPlugin(
        context: Context,
        name: String,
        rawUrl: String,
        supportsAtmos: Boolean = false,
        supportsLossless: Boolean = true,
        qualityOptions: List<PluginBridgeQualityOption> = emptyList(),
        checkValidLossless: Boolean = false
    ): PluginBridgeSource {
        val normalized = normalizeAddonBaseUrl(rawUrl)
        val fallbackName = runCatching { Uri.parse(normalized).host }.getOrNull().orEmpty().ifBlank { "Custom Addon" }
        val plugin = PluginBridgeSource(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { fallbackName },
            description = "Custom Derbis HTTP addon",
            baseUrl = normalized,
            kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
            enabled = true,
            builtIn = false,
            supportsLossless = supportsLossless,
            supportsAtmos = supportsAtmos,
            checkValidLossless = checkValidLossless,
            preferredQuality = qualityOptions.firstOrNull()?.value ?: "LOSSLESS",
            qualityOptions = qualityOptions.ifEmpty {
                listOf(
                    PluginBridgeQualityOption("HI_RES_LOSSLESS", "Hi-Res FLAC"),
                    PluginBridgeQualityOption("LOSSLESS", "Lossless FLAC"),
                    PluginBridgeQualityOption("DOLBY_ATMOS", "Dolby Atmos"),
                    PluginBridgeQualityOption("HIGH", "High")
                )
            }
        )
        val current = ensureLoaded(context)
        persist(context, current.copy(plugins = current.plugins + plugin))
        return plugin
    }

    fun removePlugin(context: Context, pluginId: String) {
        val current = ensureLoaded(context)
        val updated = current.copy(
            plugins = current.plugins.filterNot { it.id == pluginId && !it.builtIn }
        )
        persist(context, updated)
    }

    fun movePlugin(context: Context, pluginId: String, delta: Int) {
        val current = ensureLoaded(context)
        val list = current.plugins.toMutableList()
        val index = list.indexOfFirst { it.id == pluginId }
        if (index < 0) return
        val target = (index + delta).coerceIn(0, list.lastIndex)
        if (target == index) return
        val item = list.removeAt(index)
        list.add(target, item)
        persist(context, current.copy(plugins = list))
    }

    suspend fun testPlugin(context: Context, plugin: PluginBridgeSource): PluginBridgeTestResult = withContext(Dispatchers.IO) {
        if (plugin.kind == PluginBridgeKind.INTERNET_ARCHIVE_LOSSLESS || plugin.kind == PluginBridgeKind.ARCHIVE_NETLABELS_FLAC) {
            val probe = runCatching { fetchBoundedText("https://archive.org/advancedsearch.php?q=mediatype:audio&rows=1&output=json") }
            return@withContext if (probe.isSuccess) {
                PluginBridgeTestResult(ok = true, message = "Connected to ${plugin.name} (FLAC/WAV ready)")
            } else {
                PluginBridgeTestResult(ok = false, message = "Cannot reach archive.org right now")
            }
        }
        if (plugin.kind == PluginBridgeKind.AUDIUS_OPEN) {
            val probe = runCatching { fetchBoundedText("https://discoveryprovider.audius.co/v1/tracks/trending?limit=1&app_name=Derbis") }
            return@withContext if (probe.isSuccess) {
                PluginBridgeTestResult(ok = true, message = "Connected to Audius Open Catalog (320 kbps ready)")
            } else {
                PluginBridgeTestResult(ok = false, message = "Cannot reach Audius discovery node right now")
            }
        }
        val base = normalizeAddonBaseUrl(plugin.baseUrl)
        if (base.isBlank()) {
            return@withContext PluginBridgeTestResult(ok = false, message = "Enter an addon URL first")
        }
        if (!isAllowedAddonUrl(base)) {
            return@withContext PluginBridgeTestResult(ok = false, message = "HTTPS required for remote addons (HTTP allowed on LAN/localhost)")
        }
        val manifestResult = runCatching { fetchManifest(base) }
        manifestResult.fold(
            onSuccess = { manifest ->
                val current = ensureLoaded(context)
                val updated = current.copy(
                    plugins = current.plugins.map { existing ->
                        if (existing.id == plugin.id) {
                            existing.copy(
                                name = if (existing.builtIn) existing.name else manifest.manifestName ?: existing.name,
                                qualityOptions = manifest.qualityOptions.ifEmpty { existing.qualityOptions },
                                checkValidLossless = manifest.checkValidLossless,
                                supportsAtmos = existing.supportsAtmos || manifest.supportsAtmos
                            )
                        } else existing
                    }
                )
                persist(context, updated)
                manifest
            },
            onFailure = { error ->
                PluginBridgeTestResult(ok = false, message = error.message ?: "Addon did not respond")
            }
        )
    }

    suspend fun importCatalogUrl(context: Context, rawCatalogUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        val url = rawCatalogUrl.trim()
        if (!isAllowedAddonUrl(url)) {
            return@withContext Result.failure(IllegalArgumentException("HTTPS required for remote plugin catalog URLs"))
        }
        runCatching {
            val body = fetchBoundedText(url)
            val entries = parseCatalogEntries(body)
            if (entries.isEmpty()) error("No valid plugin entries found in catalog")
            val current = ensureLoaded(context)
            val existingUrls = current.plugins.mapTo(mutableSetOf()) { it.baseUrl.lowercase(Locale.ROOT) }
            val fresh = entries.filter { it.baseUrl.isNotBlank() && isAllowedAddonUrl(it.baseUrl) && existingUrls.add(it.baseUrl.lowercase(Locale.ROOT)) }
            if (fresh.isNotEmpty()) {
                persist(context, current.copy(plugins = current.plugins + fresh))
            }
            fresh.size
        }
    }

    suspend fun resolveForTrack(
        context: Context,
        track: Track,
        allowAtmos: Boolean
    ): Track? = withContext(Dispatchers.IO) {
        val current = ensureLoaded(context)
        if (!current.enabled) return@withContext null
        val activePlugins = current.plugins.filter { it.enabled && it.isReady }
        if (activePlugins.isEmpty()) return@withContext null

        val losslessRouteReady = runCatching { DerbisLosslessOutput.state(context).capable }.getOrDefault(false)
        val atmosAllowed = allowAtmos && DerbisDolbyAtmos.decoderAvailable

        withTimeoutOrNull(BRIDGE_TOTAL_TIMEOUT_MS) {
            for (plugin in activePlugins) {
                if (plugin.checkValidLossless && !losslessRouteReady) continue
                if (plugin.supportsAtmos && !plugin.supportsLossless && !atmosAllowed) continue
                val resolved = withTimeoutOrNull(PER_PLUGIN_TIMEOUT_MS) {
                    runCatching {
                        when (plugin.kind) {
                            PluginBridgeKind.INTERNET_ARCHIVE_LOSSLESS,
                            PluginBridgeKind.ARCHIVE_NETLABELS_FLAC -> resolveInternetArchive(plugin, track)
                            PluginBridgeKind.AUDIUS_OPEN -> resolveAudiusOpen(plugin, track)
                            PluginBridgeKind.DERBIS_HTTP_ADDON -> resolveDerbisAddon(plugin, track, atmosAllowed)
                        }
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        Timber.d("PluginBridge miss plugin=%s reason=%s", plugin.id, err.message)
                    }.getOrNull()
                } ?: continue

                if (resolved.isAtmos && !atmosAllowed) continue
                return@withTimeoutOrNull buildResolvedTrack(track, resolved)
            }
            null
        }
    }

    private fun resolveAudiusOpen(
        plugin: PluginBridgeSource,
        track: Track
    ): PluginBridgeResolvedStream? {
        val query = listOf(track.title, track.artist).filter(String::isNotBlank).joinToString(" ").trim()
        if (query.isBlank()) return null
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val root = JSONObject(fetchBoundedText("https://discoveryprovider.audius.co/v1/tracks/search?query=$encoded&limit=8&app_name=Derbis"))
        val data = root.optJSONArray("data") ?: return null
        val candidates = buildList {
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id").trim()
                val title = item.optString("title").trim()
                val artist = item.optJSONObject("user")?.optString("name").orEmpty().trim()
                val durSec = item.optLong("duration", 0L)
                if (id.isNotBlank() && title.isNotBlank()) {
                    add(AddonCandidate(id, title, artist, durSec * 1_000L, ""))
                }
            }
        }
        val matched = selectBestCandidate(candidates, track) ?: return null
        val streamUrl = "https://discoveryprovider.audius.co/v1/tracks/${Uri.encode(matched.id)}/stream?app_name=Derbis"
        return PluginBridgeResolvedStream(
            pluginId = plugin.id,
            pluginName = plugin.name,
            providerTrackId = matched.id,
            url = streamUrl,
            mimeType = "audio/mpeg",
            codec = "mp3",
            container = "mp3",
            bitrateKbps = 320,
            qualityLabel = "Audius 320 kbps",
            isLossless = false,
            isAtmos = false,
            durationMs = matched.durationMs.takeIf { it > 0L } ?: track.durationMs
        )
    }

    private fun resolveDerbisAddon(
        plugin: PluginBridgeSource,
        track: Track,
        allowAtmos: Boolean
    ): PluginBridgeResolvedStream? {
        val base = normalizeAddonBaseUrl(plugin.baseUrl)
        if (!isAllowedAddonUrl(base)) return null
        val query = listOf(track.title, track.artist).filter(String::isNotBlank).joinToString(" ").trim()
        if (query.isBlank()) return null

        val encodedQ = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val searchBody = fetchBoundedText("$base/search?q=$encodedQ")
        val candidates = parseAddonSearchTracks(searchBody)
        val matched = selectBestCandidate(candidates, track) ?: return null

        val qualityParam = when {
            plugin.preferredQuality.equals("DOLBY_ATMOS", ignoreCase = true) && !allowAtmos -> "LOSSLESS"
            else -> plugin.preferredQuality.ifBlank { "LOSSLESS" }
        }
        val encodedId = URLEncoder.encode(matched.id, StandardCharsets.UTF_8.name())
        val encodedQuality = URLEncoder.encode(qualityParam, StandardCharsets.UTF_8.name())
        val streamInfo = runCatching {
            val streamBody = fetchBoundedText("$base/stream/$encodedId?quality=$encodedQuality")
            parseAddonStream(streamBody)
        }.getOrNull()

        val streamUrl = streamInfo?.url?.takeIf { it.isNotBlank() && isAllowedAddonUrl(it) }
            ?: matched.streamUrl.takeIf { it.isNotBlank() && isAllowedAddonUrl(it) }
            ?: return null

        val format = detectFormat(
            mimeHint = streamInfo?.mimeType.orEmpty(),
            codecHint = streamInfo?.codec.orEmpty(),
            url = streamUrl,
            qualityHint = streamInfo?.qualityLabel.orEmpty().ifBlank { qualityParam }
        )
        return PluginBridgeResolvedStream(
            pluginId = plugin.id,
            pluginName = plugin.name,
            providerTrackId = matched.id,
            url = streamUrl,
            mimeType = format.mimeType,
            codec = format.codec,
            container = format.container,
            bitrateKbps = streamInfo?.bitrateKbps?.takeIf { it > 0 } ?: format.defaultKbps,
            qualityLabel = streamInfo?.qualityLabel?.takeIf { it.isNotBlank() } ?: format.label,
            isLossless = format.isLossless,
            isAtmos = format.isAtmos,
            durationMs = matched.durationMs.takeIf { it > 0L } ?: track.durationMs
        )
    }

    private fun resolveInternetArchive(
        plugin: PluginBridgeSource,
        track: Track
    ): PluginBridgeResolvedStream? {
        val cleanTitle = track.title.replace("\"", "").trim()
        val cleanArtist = track.artist.replace("\"", "").trim()
        if (cleanTitle.isBlank()) return null
        val q = buildString {
            append("mediatype:audio AND format:(Flac OR \"24bit Flac\" OR WAVE) AND title:(")
            append(cleanTitle)
            append(")")
            if (cleanArtist.isNotBlank()) {
                append(" AND creator:(")
                append(cleanArtist)
                append(")")
            }
        }
        val searchUrl = "https://archive.org/advancedsearch.php?q=${URLEncoder.encode(q, StandardCharsets.UTF_8.name())}&fl[]=identifier,title,creator&rows=5&output=json"
        val root = JSONObject(fetchBoundedText(searchUrl))
        val docs = root.optJSONObject("response")?.optJSONArray("docs") ?: return null
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val identifier = doc.optString("identifier").trim()
            if (identifier.isBlank()) continue
            val meta = JSONObject(fetchBoundedText("https://archive.org/metadata/$identifier"))
            val files = meta.optJSONArray("files") ?: continue
            val preferredExt = if (plugin.preferredQuality.equals("WAV", ignoreCase = true)) ".wav" else ".flac"
            var bestFile: JSONObject? = null
            var bestScore = -1
            for (j in 0 until files.length()) {
                val file = files.optJSONObject(j) ?: continue
                val fileName = file.optString("name")
                val lower = fileName.lowercase(Locale.ROOT)
                if (!lower.endsWith(".flac") && !lower.endsWith(".wav")) continue
                val fileTitle = file.optString("title").ifBlank { fileName.substringBeforeLast('.') }
                val score = titleSimilarityScore(fileTitle, track.title) + if (lower.endsWith(preferredExt)) 10 else 0
                val fileDurationMs = (file.optString("length").toDoubleOrNull()?.times(1000.0))?.toLong() ?: 0L
                if (track.durationMs > 0L && fileDurationMs > 0L && abs(fileDurationMs - track.durationMs) > 12_000L) continue
                if (score > bestScore && score >= 60) {
                    bestScore = score
                    bestFile = file
                }
            }
            if (bestFile != null) {
                val fileName = bestFile.optString("name")
                val encodedFile = Uri.encode(fileName, "/")
                val url = "https://archive.org/download/$identifier/$encodedFile"
                val isWav = fileName.lowercase(Locale.ROOT).endsWith(".wav")
                val durationMs = (bestFile.optString("length").toDoubleOrNull()?.times(1000.0))?.toLong()
                    ?.takeIf { it > 0L } ?: track.durationMs
                return PluginBridgeResolvedStream(
                    pluginId = plugin.id,
                    pluginName = plugin.name,
                    providerTrackId = "$identifier/$fileName",
                    url = url,
                    mimeType = if (isWav) "audio/wav" else "audio/flac",
                    codec = if (isWav) "pcm" else "flac",
                    container = if (isWav) "wav" else "flac",
                    bitrateKbps = if (isWav) 1411 else 960,
                    qualityLabel = if (isWav) "WAV Lossless" else "FLAC Lossless",
                    isLossless = true,
                    isAtmos = false,
                    durationMs = durationMs
                )
            }
        }
        return null
    }

    private fun buildResolvedTrack(requested: Track, stream: PluginBridgeResolvedStream): Track {
        val now = System.currentTimeMillis()
        val expiresAt = now + STREAM_TTL_MS
        val durationMs = requested.durationMs.takeIf { it > 0L } ?: stream.durationMs
        val providerLabel = "Plugin Bridge · ${stream.pluginName}"
        val descriptor = PlaybackStreamDescriptor(
            url = stream.url,
            kind = PlaybackStreamKind.AUDIO,
            deliveryMethod = PlaybackDeliveryMethod.PROGRESSIVE,
            container = stream.container,
            mimeType = stream.mimeType,
            codec = stream.codec,
            bitrate = stream.bitrateKbps * 1_000,
            averageBitrate = stream.bitrateKbps * 1_000,
            qualityLabel = stream.qualityLabel,
            expiresAtMs = expiresAt,
            selected = true
        )
        val manifest = ResolvedPlaybackManifest(
            sourceVideoId = PlaybackSourceIdentity.sourceVideoId(requested),
            provider = providerLabel,
            resolvedAtMs = now,
            expiresAtMs = expiresAt,
            durationMs = durationMs,
            selectedAudioUrl = stream.url,
            selectedVideoUrl = "",
            streams = listOf(descriptor),
            provenance = PlaybackStreamProvenance(
                clientName = stream.pluginId,
                resolvedAtMs = now,
                expiresAtMs = expiresAt
            ),
            alternativeSource = AlternativeAudioSource(
                providerId = stream.pluginId,
                providerTrackId = stream.providerTrackId,
                bitrateKbps = stream.bitrateKbps,
                verdict = AlternativeMatchVerdict.HIGH,
                confidence = 92
            )
        )
        return requested.copy(
            durationMs = durationMs,
            streamUrl = stream.url,
            videoStreamUrl = "",
            videoSubtitleTracks = emptyList(),
            source = "${stream.pluginName} · ${stream.qualityLabel}",
            youtubeLoudnessDb = null,
            youtubePerceptualLoudnessDb = null,
            playbackManifest = manifest
        )
    }

    private fun fetchManifest(baseUrl: String): PluginBridgeTestResult {
        val text = fetchBoundedText("$baseUrl/manifest.json")
        val json = JSONObject(text)
        val id = json.optString("id").trim()
        if (id.isBlank()) throw IOException("Response is not a valid Derbis plugin manifest.json")
        val name = json.optString("name").trim().ifBlank { id }
        val checkValidLossless = parseFlexibleFlag(json.opt("checkValidLossless"))
        val qualityOptions = mutableListOf<PluginBridgeQualityOption>()
        var supportsAtmos = false
        val settingsArr = json.optJSONArray("settings")
        if (settingsArr != null) {
            for (i in 0 until settingsArr.length()) {
                val setting = settingsArr.optJSONObject(i) ?: continue
                if (!setting.optString("key").equals("quality", ignoreCase = true)) continue
                val opts = setting.optJSONArray("options") ?: continue
                for (j in 0 until opts.length()) {
                    val opt = opts.opt(j)
                    val value = when (opt) {
                        is JSONObject -> opt.optString("value").ifBlank { opt.optString("id") }
                        else -> opt?.toString().orEmpty()
                    }.trim()
                    val label = when (opt) {
                        is JSONObject -> opt.optString("label").ifBlank { value }
                        else -> value
                    }.trim()
                    if (value.isNotBlank()) {
                        qualityOptions += PluginBridgeQualityOption(value, label)
                        if (value.contains("atmos", ignoreCase = true) || label.contains("atmos", ignoreCase = true)) {
                            supportsAtmos = true
                        }
                    }
                }
            }
        }
        val badges = buildList {
            if (qualityOptions.isNotEmpty()) add("${qualityOptions.size} quality tiers")
            if (supportsAtmos) add("Dolby Atmos")
            if (checkValidLossless) add("Lossless output gated")
        }.joinToString(" · ")
        val summary = if (badges.isNotBlank()) "Connected to $name ($badges)" else "Connected to $name"
        return PluginBridgeTestResult(
            ok = true,
            message = summary,
            manifestName = name,
            qualityOptions = qualityOptions.distinctBy { it.value },
            checkValidLossless = checkValidLossless,
            supportsAtmos = supportsAtmos
        )
    }

    private fun fetchBoundedText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Derbis-PluginBridge/1.0")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: throw IOException("Empty response body")
            val source = body.source()
            source.request(MAX_RESPONSE_BYTES + 1)
            val buffer = source.buffer
            val bytes = if (buffer.size > MAX_RESPONSE_BYTES) {
                buffer.readByteArray(MAX_RESPONSE_BYTES)
            } else {
                buffer.readByteArray()
            }
            return String(bytes, StandardCharsets.UTF_8)
        }
    }

    private data class AddonCandidate(
        val id: String,
        val title: String,
        val artist: String,
        val durationMs: Long,
        val streamUrl: String
    )

    private data class AddonStreamPayload(
        val url: String,
        val mimeType: String,
        val codec: String,
        val bitrateKbps: Int,
        val qualityLabel: String
    )

    private data class DetectedStreamFormat(
        val mimeType: String,
        val codec: String,
        val container: String,
        val defaultKbps: Int,
        val label: String,
        val isLossless: Boolean,
        val isAtmos: Boolean
    )

    private fun parseAddonSearchTracks(body: String): List<AddonCandidate> {
        val items: JSONArray = runCatching {
            val trimmed = body.trim()
            if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("tracks")
                    ?: obj.optJSONArray("results")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("data")
                    ?: JSONArray()
            }
        }.getOrDefault(JSONArray())
        val result = mutableListOf<AddonCandidate>()
        for (i in 0 until items.length()) {
            val row = items.optJSONObject(i) ?: continue
            val id = row.optString("id").trim()
            val title = row.optString("title").ifBlank { row.optString("name") }.trim()
            val artist = row.optString("artist").ifBlank {
                row.optJSONArray("artists")?.optString(0).orEmpty()
            }.trim()
            val rawDur = row.optLong("duration", 0L)
            val durationMs = when {
                rawDur <= 0L -> 0L
                rawDur < 10_000L -> rawDur * 1_000L
                else -> rawDur
            }
            val streamUrl = row.optString("streamURL").ifBlank { row.optString("streamUrl") }.trim()
            if (id.isNotBlank() && title.isNotBlank()) {
                result += AddonCandidate(id, title, artist, durationMs, streamUrl)
            }
        }
        return result
    }

    private fun parseAddonStream(body: String): AddonStreamPayload? {
        val obj = JSONObject(body)
        val url = obj.optString("url")
            .ifBlank { obj.optString("streamURL") }
            .ifBlank { obj.optString("streamUrl") }
            .trim()
        if (url.isBlank()) return null
        val mimeType = obj.optString("mimeType").ifBlank { obj.optString("mime") }.trim()
        val codec = obj.optString("codec").ifBlank { obj.optString("format") }.trim()
        val bitrate = obj.optInt("bitrate", 0).let { if (it > 10_000) it / 1_000 else it }
        val bitDepth = obj.optInt("bitDepth", 0)
        val sampleRate = obj.optInt("sampleRate", 0)
        val qualityLabel = obj.optString("quality").ifBlank {
            if (bitDepth > 0 && sampleRate > 0) "${bitDepth}-bit/${sampleRate / 1000} kHz" else ""
        }
        return AddonStreamPayload(url, mimeType, codec, bitrate, qualityLabel)
    }

    private fun selectBestCandidate(candidates: List<AddonCandidate>, target: Track): AddonCandidate? {
        var best: AddonCandidate? = null
        var bestScore = 0
        for (candidate in candidates) {
            if (target.durationMs > 0L && candidate.durationMs > 0L) {
                if (abs(candidate.durationMs - target.durationMs) > 8_000L) continue
            }
            val titleScore = titleSimilarityScore(candidate.title, target.title)
            val artistScore = if (target.artist.isBlank() || candidate.artist.isBlank()) {
                50
            } else {
                titleSimilarityScore(candidate.artist, target.artist)
            }
            val combined = (titleScore * 65 + artistScore * 35) / 100
            if (combined > bestScore && titleScore >= 60 && combined >= 65) {
                bestScore = combined
                best = candidate
            }
        }
        return best
    }

    private fun titleSimilarityScore(a: String, b: String): Int {
        val na = normalizeMatchText(a)
        val nb = normalizeMatchText(b)
        if (na.isBlank() || nb.isBlank()) return 0
        if (na == nb) return 100
        if (na.contains(nb) || nb.contains(na)) return 85
        val ta = na.split(' ').filter { it.length > 1 }.toSet()
        val tb = nb.split(' ').filter { it.length > 1 }.toSet()
        if (ta.isEmpty() || tb.isEmpty()) return 0
        val overlap = ta.intersect(tb).size
        return (overlap * 100) / maxOf(ta.size, tb.size)
    }

    private fun normalizeMatchText(raw: String): String =
        raw.lowercase(Locale.ROOT)
            .replace(Regex("\\([^)]*\\)|\\[[^]]*]"), " ")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun detectFormat(
        mimeHint: String,
        codecHint: String,
        url: String,
        qualityHint: String
    ): DetectedStreamFormat {
        val combined = "$mimeHint $codecHint $qualityHint $url".lowercase(Locale.ROOT)
        val atmos = isDolbyAtmosStream(mimeHint.ifBlank { null }, codecHint.ifBlank { null }) ||
            combined.contains("atmos") ||
            combined.contains("ec-3") ||
            combined.contains("eac3")
        if (atmos) {
            return DetectedStreamFormat("audio/eac3-joc", "ec-3", "mp4", 768, "Dolby Atmos", isLossless = false, isAtmos = true)
        }
        return when {
            combined.contains("flac") -> DetectedStreamFormat("audio/flac", "flac", "flac", 1000, "FLAC Lossless", isLossless = true, isAtmos = false)
            combined.contains("alac") -> DetectedStreamFormat("audio/alac", "alac", "m4a", 1000, "ALAC Lossless", isLossless = true, isAtmos = false)
            combined.contains("wav") || combined.contains("pcm") -> DetectedStreamFormat("audio/wav", "pcm", "wav", 1411, "WAV Lossless", isLossless = true, isAtmos = false)
            combined.contains("opus") -> DetectedStreamFormat("audio/opus", "opus", "webm", 256, "Opus High", isLossless = false, isAtmos = false)
            else -> DetectedStreamFormat("audio/mp4", "mp4a.40.2", "m4a", 320, "AAC High", isLossless = false, isAtmos = false)
        }
    }

    private fun parseFlexibleFlag(value: Any?): Boolean = when (value) {
        is Boolean -> value
        is Number -> value.toInt() != 0
        is String -> value.equals("true", ignoreCase = true) || value == "1"
        else -> false
    }

    internal fun normalizeAddonBaseUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return trimmed
            .removeSuffix("/manifest.json")
            .trimEnd('/')
    }

    internal fun isAllowedAddonUrl(rawUrl: String): Boolean {
        val parsed = rawUrl.toHttpUrlOrNull() ?: return false
        if (parsed.scheme.equals("https", ignoreCase = true)) return true
        if (!parsed.scheme.equals("http", ignoreCase = true)) return false
        val host = parsed.host.lowercase(Locale.ROOT)
        if (host == "localhost" || host == "127.0.0.1" || host.endsWith(".local")) return true
        val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return false
        return addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress
    }

    private fun parseCatalogEntries(body: String): List<PluginBridgeSource> {
        val trimmed = body.trim()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val obj = JSONObject(trimmed)
            obj.optJSONArray("plugins") ?: obj.optJSONArray("addons") ?: obj.optJSONArray("sources") ?: JSONArray()
        }
        val out = mutableListOf<PluginBridgeSource>()
        for (i in 0 until array.length()) {
            val row = array.optJSONObject(i) ?: continue
            val url = normalizeAddonBaseUrl(row.optString("url").ifBlank { row.optString("baseUrl") })
            if (url.isBlank()) continue
            val name = row.optString("name").ifBlank { runCatching { Uri.parse(url).host }.getOrNull().orEmpty() }.ifBlank { "Plugin" }
            out += PluginBridgeSource(
                id = "repo_${UUID.randomUUID().toString().take(8)}",
                name = name,
                description = row.optString("description").ifBlank { "Imported from plugin catalog" },
                baseUrl = url,
                kind = PluginBridgeKind.DERBIS_HTTP_ADDON,
                enabled = true,
                builtIn = false,
                supportsLossless = row.optBoolean("lossless", true),
                supportsAtmos = row.optBoolean("atmos", false),
                checkValidLossless = row.optBoolean("checkValidLossless", false),
                preferredQuality = row.optString("quality").ifBlank { "LOSSLESS" }
            )
        }
        return out
    }

    private fun mergeBuiltIns(stored: List<PluginBridgeSource>): List<PluginBridgeSource> {
        val existingIds = stored.mapTo(mutableSetOf()) { it.id }
        val missingBuiltIns = defaultPluginBridgeLibrary().filter { it.id !in existingIds }
        return stored + missingBuiltIns
    }

    private fun persist(context: Context, state: PluginBridgeState) {
        _state.value = state
        initialized = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLED, state.enabled)
            .putString(KEY_PLUGINS, serializePluginsJson(state.plugins))
            .apply()
    }

    private fun serializePluginsJson(plugins: List<PluginBridgeSource>): String {
        val arr = JSONArray()
        plugins.forEach { p ->
            val opts = JSONArray()
            p.qualityOptions.forEach { opt ->
                opts.put(JSONObject().put("value", opt.value).put("label", opt.label))
            }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("description", p.description)
                    .put("baseUrl", p.baseUrl)
                    .put("kind", p.kind.name)
                    .put("enabled", p.enabled)
                    .put("builtIn", p.builtIn)
                    .put("supportsLossless", p.supportsLossless)
                    .put("supportsAtmos", p.supportsAtmos)
                    .put("checkValidLossless", p.checkValidLossless)
                    .put("preferredQuality", p.preferredQuality)
                    .put("qualityOptions", opts)
            )
        }
        return arr.toString()
    }

    private fun parsePluginsJson(raw: String): List<PluginBridgeSource> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val optsArr = obj.optJSONArray("qualityOptions")
                val opts = buildList {
                    if (optsArr != null) {
                        for (j in 0 until optsArr.length()) {
                            val o = optsArr.optJSONObject(j) ?: continue
                            val v = o.optString("value").trim()
                            if (v.isNotBlank()) add(PluginBridgeQualityOption(v, o.optString("label").ifBlank { v }))
                        }
                    }
                }
                val kind = runCatching { PluginBridgeKind.valueOf(obj.optString("kind")) }
                    .getOrDefault(PluginBridgeKind.DERBIS_HTTP_ADDON)
                add(
                    PluginBridgeSource(
                        id = obj.optString("id").ifBlank { "custom_${UUID.randomUUID().toString().take(8)}" },
                        name = obj.optString("name").ifBlank { "Plugin" },
                        description = obj.optString("description"),
                        baseUrl = obj.optString("baseUrl"),
                        kind = kind,
                        enabled = obj.optBoolean("enabled", false),
                        builtIn = obj.optBoolean("builtIn", false),
                        supportsLossless = obj.optBoolean("supportsLossless", true),
                        supportsAtmos = obj.optBoolean("supportsAtmos", false),
                        checkValidLossless = obj.optBoolean("checkValidLossless", false),
                        preferredQuality = obj.optString("preferredQuality").ifBlank { "LOSSLESS" },
                        qualityOptions = opts
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
