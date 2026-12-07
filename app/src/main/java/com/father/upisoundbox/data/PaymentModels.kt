package com.father.upisoundbox.data

/**
 * Source from which an incoming payment was detected.
 */
enum class PaymentSource(val labelHindi: String) {
    GPAY("GPay"),
    BANK_SMS("बैंक SMS")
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
    val isMaxVolumeEnabled: Boolean = true,
    val todayTotal: Double = 0.0,
    val recentPayments: List<PaymentRecord> = emptyList()
)
