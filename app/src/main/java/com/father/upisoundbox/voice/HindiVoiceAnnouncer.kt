package com.father.upisoundbox.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.father.upisoundbox.data.SoundboxUiState
import com.father.upisoundbox.data.VoiceLanguageMode
import java.util.Locale
import java.util.UUID

/**
 * Speaks incoming payment confirmations in Indian Hindi (via Google TTS when available),
 * Hinglish, or Indian English, preceded by an optional Cashbox Bell chime.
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

    private val pendingQueue = mutableListOf<PendingAnnouncement>()
    private var activeFocusRequest: AudioFocusRequest? = null

    private data class PendingAnnouncement(
        val text: String,
        val effectiveMode: VoiceLanguageMode,
        val state: SoundboxUiState
    )

    init {
        initTts(preferGoogleEngine = true)
    }

    @Synchronized
    private fun initTts(preferGoogleEngine: Boolean) {
        if (tts != null) return

        val listener = TextToSpeech.OnInitListener { status ->
            synchronized(this) {
                if (status != TextToSpeech.SUCCESS) {
                    if (preferGoogleEngine) {
                        // Retry with system default TTS engine if Google TTS isn't installed
                        tts = null
                        initTts(preferGoogleEngine = false)
                        return@synchronized
                    }
                    isReady = false
                    pendingQueue.clear()
                    return@synchronized
                }

                val engine = tts ?: return@synchronized
                val hindiLocale = Locale("hi", "IN")
                val hindiResult = engine.setLanguage(hindiLocale)
                isHindiAvailable = hindiResult != TextToSpeech.LANG_MISSING_DATA &&
                    hindiResult != TextToSpeech.LANG_NOT_SUPPORTED

                if (isHindiAvailable) {
                    // Prefer an offline hi-IN voice when available
                    val bestHindiVoice = engine.voices
                        ?.filter { it.locale.language == "hi" && it.locale.country == "IN" }
                        ?.sortedBy { it.isNetworkConnectionRequired }
                        ?.firstOrNull()
                    if (bestHindiVoice != null) {
                        engine.voice = bestHindiVoice
                    }
                } else {
                    engine.setLanguage(Locale("en", "IN"))
                }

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
                queued.forEach { speakNow(it.text, it.effectiveMode, it.state) }
            }
        }

        tts = if (preferGoogleEngine) {
            TextToSpeech(appContext, listener, GOOGLE_TTS_ENGINE)
        } else {
            TextToSpeech(appContext, listener)
        }
    }

    fun isHindiVoiceInstalled(): Boolean = isHindiAvailable

    @Synchronized
    fun announcePayment(amount: Double, sender: String?, state: SoundboxUiState) {
        val effectiveMode = resolveEffectiveMode(state.voiceMode, isHindiAvailable)
        val spokenSender = if (state.isSpeakNameEnabled) sender else null
        val text = buildAnnouncement(amount, spokenSender, effectiveMode)
        speakWithState(text, effectiveMode, state)
    }

    @Synchronized
    fun announceTodayTotal(totalAmount: Double, state: SoundboxUiState) {
        val effectiveMode = resolveEffectiveMode(state.voiceMode, isHindiAvailable)
        val amtStr = formatAmountForSpeech(totalAmount)
        val text = when (effectiveMode) {
            VoiceLanguageMode.HINDI, VoiceLanguageMode.AUTO -> "आज की कुल कमाई $amtStr रुपये है"
            VoiceLanguageMode.HINGLISH -> "Aaj ki kul kamai $amtStr rupay hai"
            VoiceLanguageMode.ENGLISH -> "Today's total collection is $amtStr rupees"
        }
        speakWithState(text, effectiveMode, state)
    }

    private fun speakWithState(
        text: String,
        effectiveMode: VoiceLanguageMode,
        state: SoundboxUiState
    ) {
        if (!isReady || tts == null) {
            pendingQueue.add(PendingAnnouncement(text, effectiveMode, state))
            if (tts == null) initTts(preferGoogleEngine = true)
            return
        }
        speakNow(text, effectiveMode, state)
    }

    private fun speakNow(
        text: String,
        effectiveMode: VoiceLanguageMode,
        state: SoundboxUiState
    ) {
        if (state.isMaxVolumeEnabled) {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (currentVol < maxVol) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, 0)
            }
        }

        requestFocus()

        val speakBlock = {
            synchronized(this) {
                val engine = tts
                if (engine != null && isReady) {
                    val targetLocale = if (effectiveMode == VoiceLanguageMode.HINGLISH ||
                        effectiveMode == VoiceLanguageMode.ENGLISH
                    ) {
                        Locale("en", "IN")
                    } else {
                        Locale("hi", "IN")
                    }
                    engine.setLanguage(targetLocale)
                    engine.setSpeechRate(state.voiceSpeed.rate)

                    val params = Bundle().apply {
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                    }
                    engine.speak(text, TextToSpeech.QUEUE_ADD, params, UUID.randomUUID().toString())
                }
            }
        }

        if (state.isBellChimeEnabled) {
            CashboxBellPlayer.playBellAndThen { speakBlock() }
        } else {
            speakBlock()
        }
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
        private const val GOOGLE_TTS_ENGINE = "com.google.android.tts"

        @Volatile
        private var instance: HindiVoiceAnnouncer? = null

        fun getInstance(context: Context): HindiVoiceAnnouncer {
            return instance ?: synchronized(this) {
                instance ?: HindiVoiceAnnouncer(context).also { instance = it }
            }
        }

        fun resolveEffectiveMode(requested: VoiceLanguageMode, hindiInstalled: Boolean): VoiceLanguageMode {
            return when (requested) {
                VoiceLanguageMode.AUTO -> if (hindiInstalled) VoiceLanguageMode.HINDI else VoiceLanguageMode.HINGLISH
                VoiceLanguageMode.HINDI -> if (hindiInstalled) VoiceLanguageMode.HINDI else VoiceLanguageMode.HINGLISH
                VoiceLanguageMode.HINGLISH -> VoiceLanguageMode.HINGLISH
                VoiceLanguageMode.ENGLISH -> VoiceLanguageMode.ENGLISH
            }
        }

        /**
         * Builds clear amount-first speech so numbers are never drowned out by sender names.
         */
        fun buildAnnouncement(
            amount: Double,
            sender: String?,
            mode: VoiceLanguageMode
        ): String {
            val amountStr = formatAmountForSpeech(amount)
            val cleanSender = sender?.trim()?.takeIf { it.isNotEmpty() }

            return when (mode) {
                VoiceLanguageMode.HINDI, VoiceLanguageMode.AUTO -> {
                    if (cleanSender != null) {
                        "$amountStr रुपये प्राप्त हुए, $cleanSender से"
                    } else {
                        "$amountStr रुपये प्राप्त हुए"
                    }
                }
                VoiceLanguageMode.HINGLISH -> {
                    if (cleanSender != null) {
                        "$amountStr rupay prapt huey, $cleanSender say"
                    } else {
                        "$amountStr rupay prapt huey"
                    }
                }
                VoiceLanguageMode.ENGLISH -> {
                    if (cleanSender != null) {
                        "$amountStr rupees received from $cleanSender"
                    } else {
                        "$amountStr rupees received"
                    }
                }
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
