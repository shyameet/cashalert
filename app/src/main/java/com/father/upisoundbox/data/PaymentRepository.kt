package com.father.upisoundbox.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persists soundbox preferences, today's total, and recent payment history in SharedPreferences.
 */
class PaymentRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(loadState())
    val uiState: StateFlow<SoundboxUiState> = _uiState.asStateFlow()

    @Synchronized
    fun setSoundboxEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUNDBOX_ENABLED, enabled).apply()
        refresh()
    }

    @Synchronized
    fun setSmsBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SMS_BACKUP_ENABLED, enabled).apply()
        refresh()
    }

    @Synchronized
    fun setOtherUpiAppsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OTHER_UPI_ENABLED, enabled).apply()
        refresh()
    }

    @Synchronized
    fun setMaxVolumeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MAX_VOLUME_ENABLED, enabled).apply()
        refresh()
    }

    @Synchronized
    fun setBellChimeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BELL_CHIME_ENABLED, enabled).apply()
        refresh()
    }

    @Synchronized
    fun setSpeakNameEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SPEAK_NAME_ENABLED, enabled).apply()
        refresh()
    }

    @Synchronized
    fun setVoiceMode(mode: VoiceLanguageMode) {
        prefs.edit().putString(KEY_VOICE_MODE, mode.name).apply()
        refresh()
    }

    @Synchronized
    fun setVoiceSpeed(speed: VoiceSpeed) {
        prefs.edit().putString(KEY_VOICE_SPEED, speed.name).apply()
        refresh()
    }

    @Synchronized
    fun setUiLanguage(language: UiLanguage) {
        prefs.edit().putString(KEY_UI_LANGUAGE, language.name).apply()
        refresh()
    }

    @Synchronized
    fun recordPayment(payment: ParsedPayment, nowMillis: Long = System.currentTimeMillis()) {
        val todayKey = currentDateKey(nowMillis)
        val savedDate = prefs.getString(KEY_TOTAL_DATE, null)
        val currentTotal = if (savedDate == todayKey) {
            prefs.getFloat(KEY_TODAY_TOTAL, 0f).toDouble()
        } else {
            0.0
        }
        val currentCount = if (savedDate == todayKey) {
            prefs.getInt(KEY_TODAY_COUNT, 0)
        } else {
            0
        }

        val updatedTotal = currentTotal + payment.amount
        val updatedCount = currentCount + 1
        val history = loadHistory().toMutableList()
        history.add(
            0,
            PaymentRecord(
                id = nowMillis,
                amount = payment.amount,
                sender = payment.sender,
                source = payment.source,
                timestampMillis = nowMillis
            )
        )
        val trimmedHistory = history.take(MAX_HISTORY_ITEMS)

        prefs.edit()
            .putString(KEY_TOTAL_DATE, todayKey)
            .putFloat(KEY_TODAY_TOTAL, updatedTotal.toFloat())
            .putInt(KEY_TODAY_COUNT, updatedCount)
            .putString(KEY_HISTORY_JSON, serializeHistory(trimmedHistory))
            .apply()

        refresh()
    }

    @Synchronized
    fun clearHistory() {
        prefs.edit()
            .putString(KEY_TOTAL_DATE, currentDateKey(System.currentTimeMillis()))
            .putFloat(KEY_TODAY_TOTAL, 0f)
            .putInt(KEY_TODAY_COUNT, 0)
            .putString(KEY_HISTORY_JSON, "[]")
            .apply()
        refresh()
    }

    fun currentState(): SoundboxUiState = _uiState.value

    private fun refresh() {
        _uiState.value = loadState()
    }

    private fun loadState(): SoundboxUiState {
        val todayKey = currentDateKey(System.currentTimeMillis())
        val savedDate = prefs.getString(KEY_TOTAL_DATE, null)
        val todayTotal = if (savedDate == todayKey) {
            prefs.getFloat(KEY_TODAY_TOTAL, 0f).toDouble()
        } else {
            0.0
        }
        val todayCount = if (savedDate == todayKey) {
            prefs.getInt(KEY_TODAY_COUNT, 0)
        } else {
            0
        }

        val voiceModeName = prefs.getString(KEY_VOICE_MODE, VoiceLanguageMode.AUTO.name)
        val voiceMode = runCatching { VoiceLanguageMode.valueOf(voiceModeName ?: "") }
            .getOrDefault(VoiceLanguageMode.AUTO)

        val voiceSpeedName = prefs.getString(KEY_VOICE_SPEED, VoiceSpeed.NORMAL.name)
        val voiceSpeed = runCatching { VoiceSpeed.valueOf(voiceSpeedName ?: "") }
            .getOrDefault(VoiceSpeed.NORMAL)

        val uiLangName = prefs.getString(KEY_UI_LANGUAGE, UiLanguage.ENGLISH.name)
        val uiLanguage = runCatching { UiLanguage.valueOf(uiLangName ?: "") }
            .getOrDefault(UiLanguage.ENGLISH)

        return SoundboxUiState(
            isSoundboxEnabled = prefs.getBoolean(KEY_SOUNDBOX_ENABLED, true),
            isSmsBackupEnabled = prefs.getBoolean(KEY_SMS_BACKUP_ENABLED, true),
            isOtherUpiAppsEnabled = prefs.getBoolean(KEY_OTHER_UPI_ENABLED, false),
            isMaxVolumeEnabled = prefs.getBoolean(KEY_MAX_VOLUME_ENABLED, true),
            isBellChimeEnabled = prefs.getBoolean(KEY_BELL_CHIME_ENABLED, true),
            isSpeakNameEnabled = prefs.getBoolean(KEY_SPEAK_NAME_ENABLED, true),
            uiLanguage = uiLanguage,
            voiceMode = voiceMode,
            voiceSpeed = voiceSpeed,
            todayTotal = todayTotal,
            todayCount = todayCount,
            recentPayments = loadHistory()
        )
    }

    private fun loadHistory(): List<PaymentRecord> {
        val raw = prefs.getString(KEY_HISTORY_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val sourceName = obj.optString("source", PaymentSource.GPAY.name)
                    val source = runCatching { PaymentSource.valueOf(sourceName) }
                        .getOrDefault(PaymentSource.GPAY)
                    add(
                        PaymentRecord(
                            id = obj.optLong("id"),
                            amount = obj.optDouble("amount"),
                            sender = obj.optString("sender").takeIf { it.isNotBlank() },
                            source = source,
                            timestampMillis = obj.optLong("timestampMillis")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeHistory(records: List<PaymentRecord>): String {
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put("id", record.id)
                    put("amount", record.amount)
                    put("sender", record.sender ?: "")
                    put("source", record.source.name)
                    put("timestampMillis", record.timestampMillis)
                }
            )
        }
        return array.toString()
    }

    private fun currentDateKey(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    companion object {
        private const val PREFS_NAME = "upi_soundbox_prefs"
        private const val KEY_SOUNDBOX_ENABLED = "soundbox_enabled"
        private const val KEY_SMS_BACKUP_ENABLED = "sms_backup_enabled"
        private const val KEY_OTHER_UPI_ENABLED = "other_upi_enabled"
        private const val KEY_MAX_VOLUME_ENABLED = "max_volume_enabled"
        private const val KEY_BELL_CHIME_ENABLED = "bell_chime_enabled"
        private const val KEY_SPEAK_NAME_ENABLED = "speak_name_enabled"
        private const val KEY_VOICE_MODE = "voice_mode"
        private const val KEY_VOICE_SPEED = "voice_speed"
        private const val KEY_UI_LANGUAGE = "ui_language"
        private const val KEY_TOTAL_DATE = "today_total_date"
        private const val KEY_TODAY_TOTAL = "today_total"
        private const val KEY_TODAY_COUNT = "today_count"
        private const val KEY_HISTORY_JSON = "payment_history_json"
        private const val MAX_HISTORY_ITEMS = 50

        @Volatile
        private var instance: PaymentRepository? = null

        fun getInstance(context: Context): PaymentRepository {
            return instance ?: synchronized(this) {
                instance ?: PaymentRepository(context).also { instance = it }
            }
        }
    }
}
