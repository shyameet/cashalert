package com.father.upisoundbox.parser

import com.father.upisoundbox.data.ParsedPayment
import com.father.upisoundbox.data.PaymentSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentDeduplicatorTest {

    @Test
    fun suppressesDuplicateWithinWindow() {
        val deduplicator = PaymentDeduplicator(windowMillis = 45_000L)
        val gpay = ParsedPayment(500.0, "Rahul", PaymentSource.GPAY, "Rahul paid you ₹500")
        val sms = ParsedPayment(500.0, null, PaymentSource.BANK_SMS, "A/c credited Rs 500")

        assertTrue(deduplicator.shouldAnnounce(gpay, nowMillis = 1_000L))
        assertFalse(deduplicator.shouldAnnounce(sms, nowMillis = 10_000L))
    }

    @Test
    fun allowsSameAmountAfterWindowExpires() {
        val deduplicator = PaymentDeduplicator(windowMillis = 45_000L)
        val first = ParsedPayment(100.0, "Amit", PaymentSource.GPAY, "Amit paid you ₹100")
        val second = ParsedPayment(100.0, "Amit", PaymentSource.GPAY, "Amit paid you ₹100")

        assertTrue(deduplicator.shouldAnnounce(first, nowMillis = 1_000L))
        assertTrue(deduplicator.shouldAnnounce(second, nowMillis = 50_000L))
    }
}
