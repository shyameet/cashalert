package com.father.upisoundbox.data

/**
 * Source from which an incoming payment was detected.
 */
enum class PaymentSource(val labelHindi: String) {
    GPAY("GPay"),
    OTHER_UPI("PhonePe / Paytm"),
    BANK_SMS("बैंक SMS")
}

/**
 * UI display language (English or Hindi).
 */
enum class UiLanguage(val label: String) {
    ENGLISH("English"),
    HINDI("हिंदी")
}

/**
 * Voice announcement language mode.
 */
enum class VoiceLanguageMode(val label: String) {
    AUTO("Hindi (Auto)"),
    HINDI("Hindi"),
    HINGLISH("Hinglish"),
    ENGLISH("English (IN)")
}

/**
 * Voice speaking speed presets.
 */
enum class VoiceSpeed(val label: String, val rate: Float) {
    SLOW("धीमी", 0.78f),
    NORMAL("सामान्य", 0.88f),
    FAST("तेज़", 1.0f)
}

/**
 * Result of parsing a notification or bank SMS.
 */
data class ParsedPayment(
    val amount: Double,
    val sender: String?,
    val source: PaymentSource,
    val rawText: String
)

/**
 * Stored payment entry shown on the home screen.
 */
data class PaymentRecord(
    val id: Long,
    val amount: Double,
    val sender: String?,
    val source: PaymentSource,
    val timestampMillis: Long
)

/**
 * Snapshot of app settings and today's collection state.
 */
data class SoundboxUiState(
    val isSoundboxEnabled: Boolean = true,
    val isSmsBackupEnabled: Boolean = true,
    val isOtherUpiAppsEnabled: Boolean = false,
    val isMaxVolumeEnabled: Boolean = true,
    val isBellChimeEnabled: Boolean = true,
    val isSpeakNameEnabled: Boolean = true,
    val uiLanguage: UiLanguage = UiLanguage.ENGLISH,
    val voiceMode: VoiceLanguageMode = VoiceLanguageMode.AUTO,
    val voiceSpeed: VoiceSpeed = VoiceSpeed.NORMAL,
    val todayTotal: Double = 0.0,
    val todayCount: Int = 0,
    val recentPayments: List<PaymentRecord> = emptyList()
)
