package com.father.upisoundbox.parser

import com.father.upisoundbox.data.PaymentSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentParserTest {

    @Test
    fun parsesGpayPaidYouNotification() {
        val result = PaymentParser.parseGpayNotification(
            title = "Rahul Sharma paid you ₹500",
            text = "Money deposited in your bank account"
        )
        assertNotNull(result)
        assertEquals(500.0, result!!.amount, 0.01)
        assertEquals("Rahul Sharma", result.sender)
        assertEquals(PaymentSource.GPAY, result.source)
    }

    @Test
    fun parsesGpayReceivedFromNotificationWithCommas() {
        val result = PaymentParser.parseGpayNotification(
            title = "Google Pay",
            text = "You received ₹1,250.50 from Amit Kumar"
        )
        assertNotNull(result)
        assertEquals(1250.50, result!!.amount, 0.01)
        assertEquals("Amit Kumar", result.sender)
    }

    @Test
    fun ignoresGpayOutgoingPayment() {
        val result = PaymentParser.parseGpayNotification(
            title = "You paid ₹300 to Suresh",
            text = "Paid via UPI"
        )
        assertNull(result)
    }

    @Test
    fun parsesIndianBankCreditSms() {
        val sms = "Dear UPI user A/C X1234 credited by Rs 750.00 on 07Dec26 trf from RAHUL SHARMA Refno 123456"
        val result = PaymentParser.parseBankCreditSms(sms)
        assertNotNull(result)
        assertEquals(750.0, result!!.amount, 0.01)
        assertEquals("RAHUL", result.sender)
        assertEquals(PaymentSource.BANK_SMS, result.source)
    }

    @Test
    fun ignoresBankDebitSmsAndOtp() {
        val debit = "Your A/C X1234 is debited by Rs. 500.00 on 07-12-26."
        val otp = "Your OTP is 456123 for Rs. 500 transaction. Do not share."
        assertNull(PaymentParser.parseBankCreditSms(debit))
        assertNull(PaymentParser.parseBankCreditSms(otp))
    }
}
