package com.father.upisoundbox.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.father.upisoundbox.data.PaymentRepository
import com.father.upisoundbox.data.PaymentSource
import com.father.upisoundbox.parser.PaymentDeduplicator
import com.father.upisoundbox.parser.PaymentParser
import com.father.upisoundbox.voice.HindiVoiceAnnouncer

/**
 * Listens for incoming Google Pay (and optionally PhonePe/Paytm/BHIM) notifications
 * and announces credited payments.
 */
class PaymentNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        HindiVoiceAnnouncer.getInstance(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val repo = PaymentRepository.getInstance(this)
        val state = repo.currentState()
        if (!state.isSoundboxEnabled) return

        val source = when {
            sbn.packageName == PaymentParser.GPAY_PACKAGE_NAME -> PaymentSource.GPAY
            state.isOtherUpiAppsEnabled && sbn.packageName in PaymentParser.OTHER_UPI_PACKAGES -> PaymentSource.OTHER_UPI
            else -> return
        }

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()

        val parsed = PaymentParser.parseGpayNotification(title, text, source) ?: return
        if (!PaymentDeduplicator.shared.shouldAnnounce(parsed)) return

        repo.recordPayment(parsed)
        HindiVoiceAnnouncer.getInstance(this).announcePayment(
            amount = parsed.amount,
            sender = parsed.sender,
            state = state
        )
    }
}
