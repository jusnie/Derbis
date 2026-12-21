package com.yasuda.derbis.data

import android.content.Context
import android.net.ConnectivityManager
import com.yasuda.derbis.domain.DerbisAudioQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DerbisStreamingQualityState(
    val wifiQuality: String = DerbisAudioQuality.LOSSLESS,
    val cellularQuality: String = DerbisAudioQuality.HIGH
)

object DerbisStreamingQualityPrefs {
    private const val PREFS_NAME = "derbis_streaming_quality"
    private const val KEY_WIFI = "wifi_quality"
    private const val KEY_CELLULAR = "cellular_quality"

    @Volatile
    private var loaded = false
    private val _state = MutableStateFlow(DerbisStreamingQualityState())
    val state: StateFlow<DerbisStreamingQualityState> = _state.asStateFlow()

    fun ensureLoaded(context: Context, fallbackQuality: String = DerbisAudioQuality.LOSSLESS): DerbisStreamingQualityState {
        if (loaded) return _state.value
        synchronized(this) {
            if (loaded) return _state.value
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val fallback = DerbisAudioQuality.normalize(fallbackQuality)
            val wifi = DerbisAudioQuality.normalize(prefs.getString(KEY_WIFI, fallback) ?: fallback)
            val cellular = DerbisAudioQuality.normalize(prefs.getString(KEY_CELLULAR, fallback) ?: fallback)
            val resolved = DerbisStreamingQualityState(wifiQuality = wifi, cellularQuality = cellular)
            _state.value = resolved
            loaded = true
            return resolved
        }
    }

    fun setWifiQuality(context: Context, quality: String) {
        val current = ensureLoaded(context)
        val normalized = DerbisAudioQuality.normalize(quality)
        val updated = current.copy(wifiQuality = normalized)
        _state.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WIFI, normalized)
            .apply()
    }

    fun setCellularQuality(context: Context, quality: String) {
        val current = ensureLoaded(context)
        val normalized = DerbisAudioQuality.normalize(quality)
        val updated = current.copy(cellularQuality = normalized)
        _state.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CELLULAR, normalized)
            .apply()
    }

    fun isMeteredConnection(context: Context): Boolean {
        val cm = context.applicationContext.getSystemService(ConnectivityManager::class.java) ?: return false
        return runCatching { cm.isActiveNetworkMetered }.getOrDefault(false)
    }

    fun effectiveQuality(context: Context, fallbackQuality: String): String {
        val current = ensureLoaded(context, fallbackQuality)
        return if (isMeteredConnection(context)) current.cellularQuality else current.wifiQuality
    }

    fun qualityLabel(quality: String): String = when (DerbisAudioQuality.normalize(quality)) {
        DerbisAudioQuality.LOSSLESS -> "Lossless"
        DerbisAudioQuality.HIGH -> "High"
        DerbisAudioQuality.MEDIUM -> "Medium"
        else -> "Low"
    }

    fun qualityDetail(quality: String): String = when (DerbisAudioQuality.normalize(quality)) {
        DerbisAudioQuality.LOSSLESS -> "Uncapped 16/44.1 CD to 24/192 Hi-Res FLAC/PCM"
        DerbisAudioQuality.HIGH -> "Up to 320 kbps where available, YouTube fallback"
        DerbisAudioQuality.MEDIUM -> "Balanced Opus · ~128–171 kbps"
        else -> "Data saver · ~48–64 kbps"
    }

    fun qualityHourlyUsage(quality: String): String = when (DerbisAudioQuality.normalize(quality)) {
        DerbisAudioQuality.LOSSLESS -> "~300–1,000+ MB/hr"
        DerbisAudioQuality.HIGH -> "~144 MB/hr"
        DerbisAudioQuality.MEDIUM -> "~77 MB/hr"
        else -> "~29 MB/hr"
    }
}
