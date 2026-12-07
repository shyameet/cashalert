package com.father.upisoundbox.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

/**
 * Speaks incoming payment confirmations in Indian Hindi (hi-IN) using Android's TextToSpeech.
 * Thread-safe singleton that queues announcements while TTS is initializing.
 */
class HindiVoiceAnnouncer private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isReady = false

    @Volatile
    private var isHindiAvailable = false

    private val pendingQueue = mutableListOf<PendingUtterance>()
    private var activeFocusRequest: AudioFocusRequest? = null

    private data class PendingUtterance(
        val text: String,
        val boostVolume: Boolean
    )

    init {
        initTts()
    }

    @Synchronized
    private fun initTts() {
        if (tts != null) return

        tts = TextToSpeech(appContext) { status ->
            synchronized(this) {
                if (status != TextToSpeech.SUCCESS) {
                    isReady = false
                    pendingQueue.clear()
                    return@synchronized
                }

                val engine = tts ?: return@synchronized
                val hindiLocale = Locale("hi", "IN")
                val hindiResult = engine.setLanguage(hindiLocale)
                isHindiAvailable = hindiResult != TextToSpeech.LANG_MISSING_DATA &&
                    hindiResult != TextToSpeech.LANG_NOT_SUPPORTED

                if (!isHindiAvailable) {
                    // Fallback to Indian English if Hindi voice data is not downloaded yet
                    engine.setLanguage(Locale("en", "IN"))
                }

                engine.setSpeechRate(0.95f)
                engine.setPitch(1.0f)
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        abandonFocus()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        abandonFocus()
                    }
                })

                isReady = true
                val queued = pendingQueue.toList()
                pendingQueue.clear()
                queued.forEach { speakInternal(it.text, it.boostVolume) }
            }
        }
    }

    fun isHindiVoiceInstalled(): Boolean = isHindiAvailable

    fun announcePayment(amount: Double, sender: String?, boostVolume: Boolean) {
        val text = buildHindiAnnouncement(amount, sender)
        speak(text, boostVolume)
    }

    fun speakTest(boostVolume: Boolean) {
        speak("500 रुपये प्राप्त हुए", boostVolume)
    }

    @Synchronized
    fun speak(text: String, boostVolume: Boolean) {
        if (!isReady || tts == null) {
            pendingQueue.add(PendingUtterance(text, boostVolume))
            if (tts == null) initTts()
            return
        }
        speakInternal(text, boostVolume)
    }

    private fun speakInternal(text: String, boostVolume: Boolean) {
        if (boostVolume) {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (currentVol < maxVol) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, 0)
            }
        }

        requestFocus()
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        tts?.speak(text, TextToSpeech.QUEUE_ADD, params, UUID.randomUUID().toString())
    }

    private fun requestFocus() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .build()
        activeFocusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun abandonFocus() {
        activeFocusRequest?.let {
            audioManager.abandonAudioFocusRequest(it)
            activeFocusRequest = null
        }
    }

    companion object {
        @Volatile
        private var instance: HindiVoiceAnnouncer? = null

        fun getInstance(context: Context): HindiVoiceAnnouncer {
            return instance ?: synchronized(this) {
                instance ?: HindiVoiceAnnouncer(context).also { instance = it }
            }
        }

        /**
         * Formats amount and optional sender into natural Indian Hindi speech.
         */
        fun buildHindiAnnouncement(amount: Double, sender: String?): String {
            val amountStr = formatAmountForSpeech(amount)
            val cleanSender = sender?.trim()?.takeIf { it.isNotEmpty() }
            return if (cleanSender != null) {
                "$cleanSender से $amountStr रुपये प्राप्त हुए"
            } else {
                "$amountStr रुपये प्राप्त हुए"
            }
        }

        fun formatAmountForSpeech(amount: Double): String {
            val whole = amount.toLong()
            return if (amount == whole.toDouble()) {
                whole.toString()
            } else {
                String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
            }
        }
    }
}
