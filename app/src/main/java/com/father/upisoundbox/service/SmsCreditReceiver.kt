package com.father.upisoundbox.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.father.upisoundbox.data.PaymentRepository
import com.father.upisoundbox.parser.PaymentDeduplicator
import com.father.upisoundbox.parser.PaymentParser
import com.father.upisoundbox.voice.HindiVoiceAnnouncer

/**
 * Backup receiver that detects incoming Indian bank credit SMS messages
 * when GPay notification is delayed or missed.
 */
class SmsCreditReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val repo = PaymentRepository.getInstance(context)
        val state = repo.currentState()
        if (!state.isSoundboxEnabled || !state.isSmsBackupEnabled) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // Concatenate multi-part SMS into a single body
        val fullBody = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val parsed = PaymentParser.parseBankCreditSms(fullBody) ?: return

        if (!PaymentDeduplicator.shared.shouldAnnounce(parsed)) return

        repo.recordPayment(parsed)
        HindiVoiceAnnouncer.getInstance(context).announcePayment(
            amount = parsed.amount,
            sender = parsed.sender,
            boostVolume = state.isMaxVolumeEnabled
        )
    }
}
