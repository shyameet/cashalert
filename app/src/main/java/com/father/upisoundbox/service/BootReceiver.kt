package com.father.upisoundbox.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.father.upisoundbox.voice.HindiVoiceAnnouncer

/**
 * Warms up the Hindi TTS engine after phone restart.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            HindiVoiceAnnouncer.getInstance(context)
        }
    }
}
