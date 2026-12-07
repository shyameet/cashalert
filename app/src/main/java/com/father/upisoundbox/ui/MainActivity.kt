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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.father.upisoundbox.data.PaymentRecord
import com.father.upisoundbox.data.PaymentRepository
import com.father.upisoundbox.data.PaymentSource
import com.father.upisoundbox.service.PaymentNotificationListenerService
import com.father.upisoundbox.voice.HindiVoiceAnnouncer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Warm up Hindi TTS immediately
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

    var hasNotificationAccess by remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    var hasSmsPermission by remember { mutableStateOf(hasSmsPermissions(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }

    // Re-check permissions whenever user returns from Android Settings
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

    Scaffold(
        containerColor = Color(0xFFF4F6F9)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // App Header
            item {
                Text(
                    text = "कैश अलर्ट (साउंडबॉक्स)",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A237E)
                )
            }

            // Big ON / OFF Card
            item {
                val activeGreen = Color(0xFF1B8E3E)
                val inactiveGrey = Color(0xFF616161)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.isSoundboxEnabled) activeGreen else inactiveGrey
                    ),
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
                                text = if (state.isSoundboxEnabled) "साउंडबॉक्स चालू है" else "साउंडबॉक्स बंद है",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (state.isSoundboxEnabled) {
                                    "GPay पेमेंट आने पर आवाज़ बोलेगी"
                                } else {
                                    "आवाज़ बंद है - चालू करने के लिए बटन दबाएं"
                                },
                                fontSize = 14.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Switch(
                            checked = state.isSoundboxEnabled,
                            onCheckedChange = { repository.setSoundboxEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = activeGreen,
                                checkedTrackColor = Color.White
                            )
                        )
                    }
                }
            }

            // Today's Total + Test Sound
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "आज की कुल कमाई",
                            fontSize = 16.sp,
                            color = Color(0xFF555555)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatRupees(state.todayTotal),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF111111)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { announcer.speakTest(state.isMaxVolumeEnabled) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1565C0)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "आवाज़ जांचें (Test Sound)",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Missing Permissions Setup Cards (only shown when needed)
            if (!hasNotificationAccess) {
                item {
                    SetupWarningCard(
                        title = "1. GPay नोटिफिकेशन अनुमति जरूरी है",
                        description = "पेमेंट की आवाज़ सुनने के लिए 'कैश अलर्ट' को नोटिफिकेशन पढ़ने की अनुमति दें।",
                        buttonLabel = "अनुमति दें (Settings)",
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    )
                }
            }

            if (!hasSmsPermission) {
                item {
                    SetupWarningCard(
                        title = "2. बैंक SMS बैकअप अनुमति",
                        description = "अगर GPay नोटिफिकेशन देर से आए, तो बैंक SMS से तुरंत आवाज़ बोलेगी।",
                        buttonLabel = "SMS अनुमति दें",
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
                        title = "3. बैकग्राउंड में चालू रखने के लिए",
                        description = "फ़ोन लॉक होने पर भी आवाज़ आती रहे, इसके लिए बैटरी बचत बंद करें।",
                        buttonLabel = "बैटरी सेटिंग खोलें",
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }
                    )
                }
            }

            // Simple Toggles Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        SettingToggleRow(
                            title = "बैंक SMS बैकअप",
                            subtitle = "बैंक के क्रेडिट SMS से भी आवाज़ बोले",
                            checked = state.isSmsBackupEnabled,
                            onCheckedChange = { repository.setSmsBackupEnabled(it) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingToggleRow(
                            title = "पूरी तेज़ आवाज़ (Max Volume)",
                            subtitle = "पेमेंट आने पर आवाज़ अपने आप तेज़ हो",
                            checked = state.isMaxVolumeEnabled,
                            onCheckedChange = { repository.setMaxVolumeEnabled(it) }
                        )
                        if (!announcer.isHindiVoiceInstalled()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                                }
                            ) {
                                Text(
                                    text = "हिंदी आवाज़ डाउनलोड करने के लिए यहाँ दबाएं",
                                    fontSize = 14.sp,
                                    color = Color(0xFF1565C0)
                                )
                            }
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
                        text = "हाल के पेमेंट",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF222222)
                    )
                    if (state.recentPayments.isNotEmpty()) {
                        TextButton(onClick = { repository.clearHistory() }) {
                            Text("साफ़ करें", color = Color(0xFFD32F2F))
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
                                text = "अभी तक कोई पेमेंट नहीं आया है। पेमेंट आने पर यहाँ दिखेगा और आवाज़ बोलेगी।",
                                fontSize = 15.sp,
                                color = Color(0xFF555555)
                            )
                        }
                    }
                }
            } else {
                items(state.recentPayments, key = { it.id }) { payment ->
                    PaymentHistoryItem(payment)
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
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF222222)
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = Color(0xFF666666)
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PaymentHistoryItem(record: PaymentRecord) {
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
                    text = record.sender ?: "UPI पेमेंट",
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
                            text = record.source.labelHindi,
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
