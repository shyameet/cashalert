package com.father.upisoundbox.parser

import com.father.upisoundbox.data.ParsedPayment
import com.father.upisoundbox.data.PaymentSource

/**
 * Extracts incoming credit payment amount and optional sender name from GPay notifications
 * and Indian bank credit SMS messages.
 */
object PaymentParser {

    const val GPAY_PACKAGE_NAME = "com.google.android.apps.nbu.paisa.user"

    val OTHER_UPI_PACKAGES = setOf(
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "in.amazon.mShop.android.shopping"
    )

    private val GPAY_IGNORE_KEYWORDS = listOf(
        "you paid",
        "paid to",
        "sent ",
        "requested",
        "request from",
        "declined",
        "failed",
        "pending",
        "expired",
        "autopay",
        "mandate",
        "आपने भुगतान किया",
        "अनुरोध"
    )

    private val GPAY_CREDIT_PATTERNS = listOf(
        // "Rahul Sharma paid you ₹500" or "Rahul paid you Rs. 500.00"
        Regex("""^(.+?)\s+paid\s+you\s+(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // "You received ₹500 from Rahul"
        Regex("""received\s+(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)\s+from\s+([a-zA-Z0-9 ._-]+)""", RegexOption.IGNORE_CASE),
        // "₹500 received from Rahul"
        Regex("""(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)\s+received\s+from\s+([a-zA-Z0-9 ._-]+)""", RegexOption.IGNORE_CASE),
        // Hindi: "राहुल ने आपको ₹500 भेजे"
        Regex("""^(.+?)\s+ने\s+आपको\s+(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        // Generic: "Received ₹500" / "₹500 received" / "प्राप्त हुए ₹500"
        Regex("""(?:received|credited|प्राप्त\s*हुए)\s*(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        Regex("""(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)\s*(?:received|credited|प्राप्त)""", RegexOption.IGNORE_CASE)
    )

    private val SMS_IGNORE_KEYWORDS = listOf(
        "debited",
        "withdrawn",
        "spent",
        "paid to",
        "otp",
        "one time password",
        "verification code",
        "declined",
        "failed",
        "requested",
        "due",
        "emi",
        "offer",
        "pre-approved",
        "win ",
        "loan"
    )

    private val SMS_CREDIT_KEYWORDS = listOf(
        "credited",
        "cr.",
        "received",
        "deposited"
    )

    private val SMS_AMOUNT_REGEX = Regex(
        """(?:rs\.?|inr|₹)\s*([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val SMS_SENDER_REGEX = Regex(
        """(?:trf\s+from|from|by\s+vpa|vpa)\s+([a-zA-Z0-9._@-]{2,40})""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Parses a Google Pay or other UPI app (PhonePe/Paytm/BHIM) notification.
     * Returns null if it is not an incoming credit.
     */
    fun parseGpayNotification(
        title: String?,
        text: String?,
        source: PaymentSource = PaymentSource.GPAY
    ): ParsedPayment? {
        val cleanTitle = title?.trim().orEmpty()
        val cleanText = text?.trim().orEmpty()
        val combined = listOf(cleanTitle, cleanText)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .trim()

        if (combined.isEmpty()) return null

        val lower = combined.lowercase()
        if (GPAY_IGNORE_KEYWORDS.any { lower.contains(it) }) {
            return null
        }

        // Try title first, then text, then combined to avoid prefixing "Google Pay" as sender name.
        val candidates = listOf(cleanTitle, cleanText, combined).filter { it.isNotEmpty() }
        for (candidate in candidates) {
            parseGpayCandidate(candidate, source)?.let { return it }
        }
        return null
    }

    private fun parseGpayCandidate(candidate: String, source: PaymentSource): ParsedPayment? {
        // Pattern 0 & 3: "<sender> paid you ₹<amount>" / "<sender> ने आपको ₹<amount>"
        for (idx in listOf(0, 3)) {
            val match = GPAY_CREDIT_PATTERNS[idx].find(candidate)
            if (match != null) {
                val sender = cleanSender(match.groupValues[1])
                val amount = parseAmount(match.groupValues[2]) ?: continue
                return ParsedPayment(amount, sender, source, candidate)
            }
        }

        // Pattern 1 & 2: "received ₹<amount> from <sender>"
        for (idx in listOf(1, 2)) {
            val match = GPAY_CREDIT_PATTERNS[idx].find(candidate)
            if (match != null) {
                val amount = parseAmount(match.groupValues[1]) ?: continue
                val sender = cleanSender(match.groupValues[2])
                return ParsedPayment(amount, sender, source, candidate)
            }
        }

        // Pattern 4 & 5: generic credit without sender
        for (idx in listOf(4, 5)) {
            val match = GPAY_CREDIT_PATTERNS[idx].find(candidate)
            if (match != null) {
                val amount = parseAmount(match.groupValues[1]) ?: continue
                return ParsedPayment(amount, null, source, candidate)
            }
        }

        return null
    }

    /**
     * Parses an Indian bank credit SMS message. Returns null for debits, OTPs, or promos.
     */
    fun parseBankCreditSms(body: String?): ParsedPayment? {
        val text = body?.trim().orEmpty()
        if (text.isEmpty()) return null

        val lower = text.lowercase()
        if (SMS_IGNORE_KEYWORDS.any { lower.contains(it) }) {
            return null
        }
        if (SMS_CREDIT_KEYWORDS.none { lower.contains(it) }) {
            return null
        }

        // Must look like a bank/UPI account message rather than random text
        val looksLikeAccountSms = lower.contains("a/c") ||
            lower.contains("acct") ||
            lower.contains("account") ||
            lower.contains("upi") ||
            lower.contains("imps") ||
            lower.contains("neft") ||
            lower.contains("vpa")
        if (!looksLikeAccountSms) return null

        val amountMatch = SMS_AMOUNT_REGEX.find(text) ?: return null
        val amount = parseAmount(amountMatch.groupValues[1]) ?: return null

        val sender = SMS_SENDER_REGEX.find(text)?.groupValues?.getOrNull(1)?.let(::cleanSender)

        return ParsedPayment(
            amount = amount,
            sender = sender,
            source = PaymentSource.BANK_SMS,
            rawText = text
        )
    }

    private fun parseAmount(raw: String): Double? {
        val normalized = raw.replace(",", "").trim()
        val value = normalized.toDoubleOrNull() ?: return null
        return if (value > 0.0 && value <= 1_000_000.0) value else null
    }

    private fun cleanSender(raw: String): String? {
        var cleaned = raw
            .replace(Regex("""^(google pay|gpay)\s*[-:]?\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleaned.contains("@")) {
            cleaned = cleaned.substringBefore("@")
        }
        cleaned = cleaned
            .replace(Regex("""[._-]+"""), " ")
            .trim()
            .trimEnd('.', ',', ':', '-')

        val ignoredNames = setOf("upi", "imps", "neft", "rtgs", "refno", "bank", "account")
        if (cleaned.length !in 2..40 || cleaned.lowercase() in ignoredNames) {
            return null
        }

        // Convert ALL CAPS (e.g., "RAHUL SHARMA") to Title Case so TTS doesn't spell letters
        return cleaned.split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { it.titlecase() }
            }
    }
}
