package com.father.upisoundbox.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.father.upisoundbox.data.PaymentRepository
import com.father.upisoundbox.parser.PaymentDeduplicator
import com.father.upisoundbox.parser.PaymentParser
import com.father.upisoundbox.voice.HindiVoiceAnnouncer

/**
 * Listens for incoming Google Pay (GPay) notifications and announces credited payments in Hindi.
 */
class PaymentNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Pre-initialize TTS engine so first payment speaks with zero delay
        HindiVoiceAnnouncer.getInstance(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName != PaymentParser.GPAY_PACKAGE_NAME) return

        val repo = PaymentRepository.getInstance(this)
        val state = repo.currentState()
        if (!state.isSoundboxEnabled) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()

        val parsed = PaymentParser.parseGpayNotification(title, text) ?: return
        if (!PaymentDeduplicator.shared.shouldAnnounce(parsed)) return

        repo.recordPayment(parsed)
        HindiVoiceAnnouncer.getInstance(this).announcePayment(
            amount = parsed.amount,
            sender = parsed.sender,
            boostVolume = state.isMaxVolumeEnabled
        )
    }
}
