package com.father.upisoundbox.ui

import com.father.upisoundbox.data.UiLanguage
import com.father.upisoundbox.data.VoiceSpeed

/**
 * Provides clean English and Hindi UI copy for the app.
 */
data class AppStrings(
    val appTitle: String,
    val appSubtitle: String,
    val settings: String,
    val close: String,
    val settingsTitle: String,
    val uiLanguageLabel: String,
    val bellTitle: String,
    val bellSubtitle: String,
    val speakNameTitle: String,
    val speakNameSubtitle: String,
    val smsBackupTitle: String,
    val smsBackupSubtitle: String,
    val otherUpiTitle: String,
    val otherUpiSubtitle: String,
    val maxVolumeTitle: String,
    val maxVolumeSubtitle: String,
    val voiceLanguageLabel: String,
    val voiceSpeedLabel: String,
    val downloadHindiVoice: String,
    val soundboxActive: String,
    val soundboxPaused: String,
    val activeSubtitle: String,
    val pausedSubtitle: String,
    val lastPayment: String,
    val replay: String,
    val todayTotal: String,
    val speakTotal: String,
    val paymentsCountSuffix: String,
    val todayTransactions: String,
    val recentPayments: String,
    val emptyPayments: String,
    val upiPaymentFallback: String,
    val notifTitle: String,
    val notifDesc: String,
    val notifBtn: String,
    val smsTitle: String,
    val smsDesc: String,
    val smsBtn: String,
    val batteryTitle: String,
    val batteryDesc: String,
    val batteryBtn: String,
    val speedSlow: String,
    val speedNormal: String,
    val speedFast: String
) {
    fun speedLabel(speed: VoiceSpeed): String = when (speed) {
        VoiceSpeed.SLOW -> speedSlow
        VoiceSpeed.NORMAL -> speedNormal
        VoiceSpeed.FAST -> speedFast
    }

    companion object {
        fun forLanguage(language: UiLanguage): AppStrings = when (language) {
            UiLanguage.ENGLISH -> ENGLISH
            UiLanguage.HINDI -> HINDI
        }

        private val ENGLISH = AppStrings(
            appTitle = "CashAlert",
            appSubtitle = "UPI Soundbox • GPay + Bank SMS",
            settings = "Settings",
            close = "Close",
            settingsTitle = "App & Voice Settings",
            uiLanguageLabel = "App Text Language",
            bellTitle = "Bell Chime (Ding-Dong)",
            bellSubtitle = "Play a bell sound before speaking",
            speakNameTitle = "Speak Customer Name",
            speakNameSubtitle = "Turn off to announce only the amount",
            smsBackupTitle = "Bank SMS Backup",
            smsBackupSubtitle = "Also detect credit SMS from banks",
            otherUpiTitle = "PhonePe / Paytm / BHIM",
            otherUpiSubtitle = "Also announce payments from other UPI apps",
            maxVolumeTitle = "Auto Max Volume",
            maxVolumeSubtitle = "Boost speaker volume on every payment",
            voiceLanguageLabel = "Voice Language",
            voiceSpeedLabel = "Voice Speed",
            downloadHindiVoice = "Tap to download Google Hindi voice",
            soundboxActive = "Soundbox Active",
            soundboxPaused = "Soundbox Paused",
            activeSubtitle = "GPay & SMS payments will be announced",
            pausedSubtitle = "Voice alerts paused — switch ON to resume",
            lastPayment = "Last Payment",
            replay = "Replay",
            todayTotal = "Today's Total",
            speakTotal = "Speak",
            paymentsCountSuffix = "payments",
            todayTransactions = "Today's collections",
            recentPayments = "Recent Payments",
            emptyPayments = "No payments yet today. Incoming GPay & Bank SMS alerts will appear here.",
            upiPaymentFallback = "UPI Payment",
            notifTitle = "1. GPay Notification Access Needed",
            notifDesc = "Allow CashAlert to read GPay notifications so payments can be announced.",
            notifBtn = "Open Notification Settings",
            smsTitle = "2. Bank SMS Backup Permission",
            smsDesc = "Allow SMS access so bank credit alerts work if GPay notification is delayed.",
            smsBtn = "Allow SMS",
            batteryTitle = "3. Keep Running in Background",
            batteryDesc = "Disable battery optimization so voice alerts work even when screen is locked.",
            batteryBtn = "Battery Settings",
            speedSlow = "Slow",
            speedNormal = "Normal",
            speedFast = "Fast"
        )

        private val HINDI = AppStrings(
            appTitle = "कैश अलर्ट",
            appSubtitle = "साउंडबॉक्स • GPay + बैंक SMS",
            settings = "सेटिंग्स",
            close = "बंद करें",
            settingsTitle = "आवाज़ और साउंडबॉक्स सेटिंग्स",
            uiLanguageLabel = "ऐप की भाषा (App Text)",
            bellTitle = "शुरुआती घंटी (Bell Chime)",
            bellSubtitle = "आवाज़ से पहले साउंडबॉक्स की घंटी बजे",
            speakNameTitle = "ग्राहक का नाम बोलें",
            speakNameSubtitle = "बंद रखने पर सिर्फ रुपये की आवाज़ बोलेगी",
            smsBackupTitle = "बैंक SMS बैकअप",
            smsBackupSubtitle = "बैंक के क्रेडिट SMS से भी आवाज़ बोले",
            otherUpiTitle = "PhonePe / Paytm / BHIM",
            otherUpiSubtitle = "दूसरे UPI ऐप से पेमेंट आने पर भी आवाज़ बोले",
            maxVolumeTitle = "पूरी तेज़ आवाज़ (Max Volume)",
            maxVolumeSubtitle = "पेमेंट आने पर आवाज़ अपने आप तेज़ हो",
            voiceLanguageLabel = "आवाज़ की भाषा (Voice)",
            voiceSpeedLabel = "आवाज़ की गति (Speed)",
            downloadHindiVoice = "Google हिंदी आवाज़ डाउनलोड करने के लिए यहाँ दबाएं",
            soundboxActive = "साउंडबॉक्स चालू है",
            soundboxPaused = "साउंडबॉक्स बंद है",
            activeSubtitle = "पेमेंट आने पर तुरंत आवाज़ बोलेगी",
            pausedSubtitle = "आवाज़ बंद है - चालू करने के लिए दबाएं",
            lastPayment = "आखिरी पेमेंट",
            replay = "फिर सुनें",
            todayTotal = "आज की कुल कमाई",
            speakTotal = "सुनें",
            paymentsCountSuffix = "पेमेंट",
            todayTransactions = "आज के लेन-देन",
            recentPayments = "हाल के पेमेंट",
            emptyPayments = "अभी तक कोई पेमेंट नहीं आया है। पेमेंट आने पर यहाँ दिखेगा और आवाज़ बोलेगी।",
            upiPaymentFallback = "UPI पेमेंट",
            notifTitle = "1. GPay नोटिफिकेशन अनुमति जरूरी है",
            notifDesc = "पेमेंट की आवाज़ सुनने के लिए 'CashAlert' को नोटिफिकेशन पढ़ने की अनुमति दें।",
            notifBtn = "अनुमति दें (Settings)",
            smsTitle = "2. बैंक SMS बैकअप अनुमति",
            smsDesc = "अगर GPay नोटिफिकेशन देर से आए, तो बैंक SMS से तुरंत आवाज़ बोलेगी।",
            smsBtn = "SMS अनुमति दें",
            batteryTitle = "3. बैकग्राउंड में चालू रखने के लिए",
            batteryDesc = "फ़ोन लॉक होने पर भी आवाज़ आती रहे, इसके लिए बैटरी बचत बंद करें।",
            batteryBtn = "बैटरी सेटिंग खोलें",
            speedSlow = "धीमी",
            speedNormal = "सामान्य",
            speedFast = "तेज़"
        )
    }
}
