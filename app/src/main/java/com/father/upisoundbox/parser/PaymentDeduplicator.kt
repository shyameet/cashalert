package com.father.upisoundbox.parser

import com.father.upisoundbox.data.ParsedPayment
import kotlin.math.abs

/**
 * Prevents announcing the same payment twice when both a GPay notification
 * and a backup Bank Credit SMS arrive within a short time window.
 */
class PaymentDeduplicator(
    private val windowMillis: Long = DEFAULT_WINDOW_MILLIS
) {
    private data class RecentEntry(
        val amount: Double,
        val timestampMillis: Long
    )

    private val recentEntries = mutableListOf<RecentEntry>()

    @Synchronized
    fun shouldAnnounce(payment: ParsedPayment, nowMillis: Long = System.currentTimeMillis()): Boolean {
        // Evict expired entries
        recentEntries.removeAll { nowMillis - it.timestampMillis > windowMillis }

        val isDuplicate = recentEntries.any {
            abs(it.amount - payment.amount) < 0.01
        }
        if (isDuplicate) {
            return false
        }

        recentEntries.add(RecentEntry(payment.amount, nowMillis))
        return true
    }

    companion object {
        const val DEFAULT_WINDOW_MILLIS = 45_000L
        val shared = PaymentDeduplicator()
    }
}
