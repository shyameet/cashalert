package com.father.upisoundbox.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.father.upisoundbox.R
import com.father.upisoundbox.data.PaymentRecord
import com.father.upisoundbox.data.PaymentRepository
import com.father.upisoundbox.data.PaymentSource
import com.father.upisoundbox.data.UiLanguage
import com.father.upisoundbox.data.VoiceLanguageMode
import com.father.upisoundbox.data.VoiceSpeed
import com.father.upisoundbox.service.PaymentNotificationListenerService
import com.father.upisoundbox.voice.HindiVoiceAnnouncer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HindiVoiceAnnouncer.getInstance(this)

        setContent {
            MaterialTheme {
                SoundboxHomeScreen()
            }
        }
    }
}

@Composable
fun SoundboxHomeScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val repository = remember { PaymentRepository.getInstance(context) }
    val announcer = remember { HindiVoiceAnnouncer.getInstance(context) }
    val state by repository.uiState.collectAsState()
    val strings = remember(state.uiLanguage) { AppStrings.forLanguage(state.uiLanguage) }

    var showSettings by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var hasNotificationAccess by remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    var hasSmsPermission by remember { mutableStateOf(hasSmsPermissions(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = isNotificationListenerEnabled(context)
                hasSmsPermission = hasSmsPermissions(context)
                isBatteryUnrestricted = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasSmsPermission = hasSmsPermissions(context)
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(strings.clearConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.clearConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        repository.clearHistory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text(strings.confirmClear)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFFF3F5F8)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar: Logo + App Name + Settings Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF166534)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = strings.appTitle,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.appTitle,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A237E)
                            )
                            Text(
                                text = strings.appSubtitle,
                                fontSize = 12.sp,
                                color = Color(0xFF5C6BC0)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showSettings = !showSettings },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = strings.settings,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showSettings) strings.close else strings.settings,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Missing Permissions Warning Cards (only shown when needed)
            if (!hasNotificationAccess) {
                item {
                    SetupWarningCard(
                        title = strings.notifTitle,
                        description = strings.notifDesc,
                        buttonLabel = strings.notifBtn,
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    )
                }
            }

            if (!hasSmsPermission) {
                item {
                    SetupWarningCard(
                        title = strings.smsTitle,
                        description = strings.smsDesc,
                        buttonLabel = strings.smsBtn,
                        onClick = {
                            smsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_SMS
                                )
                            )
                        }
                    )
                }
            }

            if (!isBatteryUnrestricted) {
                item {
                    SetupWarningCard(
                        title = strings.batteryTitle,
                        description = strings.batteryDesc,
                        buttonLabel = strings.batteryBtn,
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }
                    )
                }
            }

            // Collapsible Settings Panel
            item {
                AnimatedVisibility(visible = showSettings) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.settingsTitle,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A237E)
                            )

                            // App UI Text Language Switch (English / Hindi)
                            Text(
                                text = strings.uiLanguageLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF333333)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UiLanguage.entries.forEach { lang ->
                                    val selected = state.uiLanguage == lang
                                    Button(
                                        onClick = { repository.setUiLanguage(lang) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (selected) Color(0xFF1A237E) else Color(0xFFE8ECF2),
                                            contentColor = if (selected) Color.White else Color(0xFF222222)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = lang.label,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            HorizontalDivider()

                            SettingToggleRow(
                                title = strings.bellTitle,
                                subtitle = strings.bellSubtitle,
                                checked = state.isBellChimeEnabled,
                                onCheckedChange = { repository.setBellChimeEnabled(it) }
                            )

                            SettingToggleRow(
                                title = strings.speakNameTitle,
                                subtitle = strings.speakNameSubtitle,
                                checked = state.isSpeakNameEnabled,
                                onCheckedChange = { repository.setSpeakNameEnabled(it) }
                            )

                            SettingToggleRow(
                                title = strings.smsBackupTitle,
                                subtitle = strings.smsBackupSubtitle,
                                checked = state.isSmsBackupEnabled,
                                onCheckedChange = { repository.setSmsBackupEnabled(it) }
                            )

                            SettingToggleRow(
                                title = strings.maxVolumeTitle,
                                subtitle = strings.maxVolumeSubtitle,
                                checked = state.isMaxVolumeEnabled,
                                onCheckedChange = { repository.setMaxVolumeEnabled(it) }
                            )

                            HorizontalDivider()

                            // Voice Language Switch (Hindi / Hinglish / English)
                            Text(
                                text = strings.voiceLanguageLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF333333)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    VoiceLanguageMode.AUTO,
                                    VoiceLanguageMode.HINGLISH,
                                    VoiceLanguageMode.ENGLISH
                                ).forEach { mode ->
                                    val selected = state.voiceMode == mode
                                    Button(
                                        onClick = { repository.setVoiceMode(mode) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (selected) Color(0xFF1B8E3E) else Color(0xFFE8ECF2),
                                            contentColor = if (selected) Color.White else Color(0xFF222222)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = mode.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Speed Switch
                            Text(
                                text = strings.voiceSpeedLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF333333)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VoiceSpeed.entries.forEach { speed ->
                                    val selected = state.voiceSpeed == speed
                                    Button(
                                        onClick = { repository.setVoiceSpeed(speed) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (selected) Color(0xFF1565C0) else Color(0xFFE8ECF2),
                                            contentColor = if (selected) Color.White else Color(0xFF222222)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = strings.speedLabel(speed),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            if (!announcer.isHindiVoiceInstalled()) {
                                TextButton(
                                    onClick = {
                                        context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                                    }
                                ) {
                                    Text(
                                        text = strings.downloadHindiVoice,
                                        fontSize = 13.sp,
                                        color = Color(0xFF1565C0)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hero Soundbox Card (ON/OFF + Last Payment + Replay)
            item {
                val activeBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF166534), Color(0xFF15803D))
                )
                val inactiveBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF4B5563), Color(0xFF374151))
                )
                val lastPayment = state.recentPayments.firstOrNull()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (state.isSoundboxEnabled) activeBrush else inactiveBrush)
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (state.isSoundboxEnabled) Color(0xFF6EE7B7) else Color(0xFF9CA3AF)
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (state.isSoundboxEnabled) strings.soundboxActive else strings.soundboxPaused,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (state.isSoundboxEnabled) strings.activeSubtitle else strings.pausedSubtitle,
                                        fontSize = 13.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Switch(
                                checked = state.isSoundboxEnabled,
                                onCheckedChange = { repository.setSoundboxEnabled(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF166534),
                                    checkedTrackColor = Color.White
                                )
                            )
                        }

                        if (lastPayment != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.25f))
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.lastPayment,
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatRupees(lastPayment.amount),
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = lastPayment.sender ?: sourceLabel(lastPayment.source, state.uiLanguage),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.95f)
                                    )
                                }
                                Button(
                                    onClick = {
                                        announcer.announcePayment(
                                            amount = lastPayment.amount,
                                            sender = lastPayment.sender,
                                            state = state
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White.copy(alpha = 0.22f),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.replay, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Today's Summary Card (with Speak Total button)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.todayTotal,
                                fontSize = 15.sp,
                                color = Color(0xFF555555)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatRupees(state.todayTotal),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF111111)
                            )
                            Text(
                                text = "${state.todayCount} ${strings.paymentsCountSuffix} • ${strings.todayTransactions}",
                                fontSize = 12.sp,
                                color = Color(0xFF1B8E3E),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        OutlinedButton(
                            onClick = { announcer.announceTodayTotal(state.todayTotal, state) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = strings.speakTotal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.speakTotal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Recent Payments Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentPayments,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF222222)
                    )
                    if (state.recentPayments.isNotEmpty()) {
                        TextButton(onClick = { showClearConfirm = true }) {
                            Text(strings.clear, color = Color(0xFFD32F2F))
                        }
                    }
                }
            }

            if (state.recentPayments.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (hasNotificationAccess) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.NotificationsActive
                                },
                                contentDescription = null,
                                tint = Color(0xFF1B8E3E)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = strings.emptyPayments,
                                fontSize = 15.sp,
                                color = Color(0xFF555555)
                            )
                        }
                    }
                }
            } else {
                items(state.recentPayments, key = { it.id }) { payment ->
                    PaymentHistoryItem(payment, state.uiLanguage, strings)
                }
            }
        }
    }
}

@Composable
private fun SetupWarningCard(
    title: String,
    description: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFE65100)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFBF360C)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                fontSize = 14.sp,
                color = Color(0xFF4E342E)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(buttonLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF222222)
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF666666)
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PaymentHistoryItem(
    record: PaymentRecord,
    uiLanguage: UiLanguage,
    strings: AppStrings
) {
    val timeText = remember(record.timestampMillis) {
        SimpleDateFormat("hh:mm a", Locale("en", "IN")).format(Date(record.timestampMillis))
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.sender ?: strings.upiPaymentFallback,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF111111)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (record.source == PaymentSource.GPAY) {
                                    Color(0xFFE3F2FD)
                                } else {
                                    Color(0xFFE8F5E9)
                                },
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = sourceLabel(record.source, uiLanguage),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF1A237E)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        fontSize = 13.sp,
                        color = Color(0xFF666666)
                    )
                }
            }
            Text(
                text = "+ ${formatRupees(record.amount)}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B8E3E)
            )
        }
    }
}

private fun sourceLabel(source: PaymentSource, uiLanguage: UiLanguage): String {
    return when (source) {
        PaymentSource.GPAY -> "GPay"
        PaymentSource.BANK_SMS -> if (uiLanguage == UiLanguage.HINDI) "बैंक SMS" else "Bank SMS"
    }
}

private fun formatRupees(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    return "₹${formatter.format(amount)}"
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val componentName = ComponentName(context, PaymentNotificationListenerService::class.java)
    val enabledListeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false
    return enabledListeners.contains(componentName.flattenToString())
}

private fun hasSmsPermissions(context: Context): Boolean {
    val receiveGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECEIVE_SMS
    ) == PackageManager.PERMISSION_GRANTED
    val readGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED
    return receiveGranted && readGranted
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}
