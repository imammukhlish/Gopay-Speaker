package com.gopaysoundbox.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopaysoundbox.app.R
import com.gopaysoundbox.app.core.IndonesianTerbilang
import com.gopaysoundbox.app.core.SpeechTemplateFormatter
import com.gopaysoundbox.app.data.ChimeMode
import com.gopaysoundbox.app.data.HealthState
import com.gopaysoundbox.app.data.LogEntry
import com.gopaysoundbox.app.data.LogLevel
import com.gopaysoundbox.app.data.PaymentRecord
import com.gopaysoundbox.app.data.SoundboxSettings
import com.gopaysoundbox.app.data.VoiceGender
import com.gopaysoundbox.app.service.OemGuideInfo
import com.gopaysoundbox.app.ui.theme.BorderLight
import com.gopaysoundbox.app.ui.theme.CardBg
import com.gopaysoundbox.app.ui.theme.ErrorRed
import com.gopaysoundbox.app.ui.theme.ErrorRedBg
import com.gopaysoundbox.app.ui.theme.GopayBlue
import com.gopaysoundbox.app.ui.theme.GopayBlueDark
import com.gopaysoundbox.app.ui.theme.GopayBlueSoft
import com.gopaysoundbox.app.ui.theme.GopayGreen
import com.gopaysoundbox.app.ui.theme.MintSuccessBg
import com.gopaysoundbox.app.ui.theme.MintSuccessBorder
import com.gopaysoundbox.app.ui.theme.SurfaceBg
import com.gopaysoundbox.app.ui.theme.TextPrimary
import com.gopaysoundbox.app.ui.theme.TextSecondary
import com.gopaysoundbox.app.ui.theme.WarnAmber
import com.gopaysoundbox.app.ui.theme.WarnAmberBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class PermissionChecklistState(
    val hasNotificationListener: Boolean,
    val hasPostNotifications: Boolean,
    val isIgnoringBatteryOpt: Boolean
) {
    val allCriticalGranted: Boolean
        get() = hasNotificationListener && hasPostNotifications && isIgnoringBatteryOpt
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundboxScreen(
    health: HealthState,
    settings: SoundboxSettings,
    permissions: PermissionChecklistState,
    oemGuide: OemGuideInfo,
    records: List<PaymentRecord>,
    todayTotal: Long,
    todayCount: Int,
    onOpenListenerSettings: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onOpenMiuiAutostart: () -> Unit,
    onTestSound: () -> Unit,
    onPreviewTemplate: (String) -> Unit,
    onTestVoiceGender: (VoiceGender) -> Unit,
    onSimulatePayment: () -> Unit,
    onReconnect: () -> Unit,
    onUpdateSettings: ((SoundboxSettings) -> SoundboxSettings) -> Unit,
    onReplayRecord: (PaymentRecord) -> Unit,
    onClearRecords: () -> Unit,
    onClearLogs: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDiagnosticsSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = SurfaceBg,
        bottomBar = {
            NavigationBar(
                containerColor = CardBg,
                tonalElevation = 6.dp
            ) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = GopayBlue,
                    selectedTextColor = GopayBlue,
                    indicatorColor = GopayBlueSoft,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Beranda") },
                    label = { Text("Beranda", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Kustomisasi") },
                    label = { Text("Kustomisasi", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Pengaturan") },
                    label = { Text("Pengaturan", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    colors = itemColors
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeTab(
                    health = health,
                    settings = settings,
                    permissions = permissions,
                    records = records,
                    todayTotal = todayTotal,
                    todayCount = todayCount,
                    onToggleEnabled = { enabled ->
                        onUpdateSettings { it.copy(isEnabled = enabled) }
                    },
                    onOpenListenerSettings = onOpenListenerSettings,
                    onOpenDiagnostics = { showDiagnosticsSheet = true },
                    onTestSound = onTestSound,
                    onSimulatePayment = onSimulatePayment,
                    onReconnect = onReconnect,
                    onReplayRecord = onReplayRecord,
                    onClearRecords = onClearRecords
                )

                1 -> CustomizationTab(
                    settings = settings,
                    onBack = { selectedTab = 0 },
                    onUpdateSettings = onUpdateSettings,
                    onPreviewTemplate = onPreviewTemplate
                )

                2 -> SettingsTab(
                    settings = settings,
                    permissions = permissions,
                    oemGuide = oemGuide,
                    health = health,
                    onBack = { selectedTab = 0 },
                    onUpdateSettings = onUpdateSettings,
                    onTestVoiceGender = onTestVoiceGender,
                    onOpenListenerSettings = onOpenListenerSettings,
                    onRequestPostNotifications = onRequestPostNotifications,
                    onRequestBatteryOptimization = onRequestBatteryOptimization,
                    onOpenMiuiAutostart = onOpenMiuiAutostart,
                    onOpenDiagnostics = { showDiagnosticsSheet = true }
                )
            }
        }

        if (showDiagnosticsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showDiagnosticsSheet = false },
                containerColor = SurfaceBg
            ) {
                DiagnosticsSheetContent(
                    health = health,
                    permissions = permissions,
                    oemGuide = oemGuide,
                    onOpenListenerSettings = onOpenListenerSettings,
                    onRequestPostNotifications = onRequestPostNotifications,
                    onRequestBatteryOptimization = onRequestBatteryOptimization,
                    onOpenMiuiAutostart = onOpenMiuiAutostart,
                    onReconnect = onReconnect,
                    onClearLogs = onClearLogs
                )
            }
        }
    }
}

@Composable
private fun HomeTab(
    health: HealthState,
    settings: SoundboxSettings,
    permissions: PermissionChecklistState,
    records: List<PaymentRecord>,
    todayTotal: Long,
    todayCount: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onTestSound: () -> Unit,
    onSimulatePayment: () -> Unit,
    onReconnect: () -> Unit,
    onReplayRecord: (PaymentRecord) -> Unit,
    onClearRecords: () -> Unit
) {
    val isHealthy = permissions.hasNotificationListener &&
        health.isListenerConnected &&
        health.isForegroundRunning

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        color = GopayBlue,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "GoPay Soundbox Listener",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Aplikasi Pendengar Notifikasi",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
                Box {
                    IconButton(onClick = onOpenDiagnostics) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Status & Diagnostik",
                            tint = if (permissions.allCriticalGranted && isHealthy) GopayBlueDark else WarnAmber
                        )
                    }
                    if (!permissions.allCriticalGranted || !isHealthy) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ErrorRed)
                        )
                    }
                }
            }
        }

        item {
            val statusBg = if (permissions.hasNotificationListener) MintSuccessBg else WarnAmberBg
            val statusBorder = if (permissions.hasNotificationListener) MintSuccessBorder else Color(0xFFFCD34D)
            val statusAccent = if (permissions.hasNotificationListener) GopayGreen else WarnAmber

            Surface(
                color = statusBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, statusBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenListenerSettings() }
                    ) {
                        Icon(
                            imageVector = if (permissions.hasNotificationListener) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.Warning
                            },
                            contentDescription = null,
                            tint = statusAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (permissions.hasNotificationListener) {
                                "Izin Akses Notifikasi: Aktif"
                            } else {
                                "Izin Akses Notifikasi: Ketuk untuk Aktifkan"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusAccent
                        )
                    }
                    HorizontalDivider(color = statusBorder.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (settings.isEnabled) {
                                "Pendengar Notifikasi Aktif"
                            } else {
                                "Suara Soundbox Dijeda"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        )
                        Switch(
                            checked = settings.isEnabled,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = GopayBlue
                            )
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hero_soundbox),
                    contentDescription = "Ilustrasi GoPay Soundbox",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(185.dp)
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dotColor = when {
                        !permissions.hasNotificationListener -> ErrorRed
                        isHealthy -> GopayGreen
                        else -> WarnAmber
                    }
                    val statusLabel = when {
                        !permissions.hasNotificationListener -> "Izin Notifikasi Belum Aktif"
                        isHealthy -> "Speaker Terhubung"
                        else -> "Menyambungkan Ulang..."
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = statusLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = GopayBlueSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Hari ini: ${IndonesianTerbilang.formatCurrency(todayTotal)} • $todayCount transaksi",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GopayBlueDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onTestSound,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GopayBlue)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tes Suara Sekarang", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSimulatePayment,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp), tint = GopayBlueDark)
                        Spacer(Modifier.width(6.dp))
                        Text("Simulasi Masuk", fontSize = 12.sp, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onReconnect,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = GopayBlueDark)
                        Spacer(Modifier.width(6.dp))
                        Text("Rekoneksi (${health.rebindCount}x)", fontSize = 12.sp, color = TextPrimary)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log Notifikasi Terbaca",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                if (records.isNotEmpty()) {
                    TextButton(onClick = onClearRecords) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus", fontSize = 12.sp)
                    }
                }
            }
        }

        if (records.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg),
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Menunggu transaksi GoPay Merchant masuk...",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(records, key = { it.id }) { record ->
                TransactionLogRow(record = record, onReplay = { onReplayRecord(record) })
            }
        }
    }
}

@Composable
private fun TransactionLogRow(
    record: PaymentRecord,
    onReplay: () -> Unit
) {
    val timeText = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(record.timestampMs))
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = GopayBlueSoft,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = GopayBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = IndonesianTerbilang.formatCurrency(record.amount),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )
                Text(
                    text = record.outlet?.let { "Dari: $it" } ?: record.title,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (record.spoken) GopayGreen else WarnAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (record.spoken) "Dibacakan • $timeText WIB" else "Tercatat • $timeText WIB",
                        fontSize = 11.sp,
                        color = if (record.spoken) GopayGreen else WarnAmber,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            IconButton(onClick = onReplay) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Putar ulang",
                    tint = GopayBlueDark
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomizationTab(
    settings: SoundboxSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((SoundboxSettings) -> SoundboxSettings) -> Unit,
    onPreviewTemplate: (String) -> Unit
) {
    val variables = listOf("{nominal}", "{pengirim}", "{waktu}", "{aplikasi}", "{pesan}")
    val previewText = SpeechTemplateFormatter.render(
        template = settings.speechTemplate,
        amount = 50_000L,
        senderOrOutlet = "Toko Kalonta, Kb. Jeruk",
        timeText = "09:41",
        appName = "GoPay Merchant",
        rawBody = "Rp 50.000 di Toko Kalonta, Kb. Jeruk."
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TabHeader(
                title = "Kustomisasi Ucapan",
                subtitle = "Atur kalimat yang diucapkan saat notifikasi masuk",
                onBack = onBack
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Format Kalimat TTS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                OutlinedTextField(
                    value = settings.speechTemplate,
                    onValueChange = { text ->
                        onUpdateSettings { it.copy(speechTemplate = text) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    placeholder = { Text(SpeechTemplateFormatter.DEFAULT_TEMPLATE) },
                    trailingIcon = {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = TextSecondary)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GopayBlue,
                        unfocusedBorderColor = GopayBlue.copy(alpha = 0.6f),
                        focusedContainerColor = CardBg,
                        unfocusedContainerColor = CardBg
                    )
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Variabel Dinamis",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    variables.forEach { variable ->
                        Surface(
                            color = GopayBlueSoft,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, GopayBlue.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable {
                                val current = settings.speechTemplate
                                val next = if (current.isBlank()) {
                                    variable
                                } else if (current.endsWith(" ")) {
                                    "$current$variable"
                                } else {
                                    "$current $variable"
                                }
                                onUpdateSettings { it.copy(speechTemplate = next) }
                            }
                        ) {
                            Text(
                                text = "+ $variable",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GopayBlueDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Ketuk variabel di atas untuk menyisipkan ke dalam teks",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pratinjau Ucapan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Surface(
                    color = GopayBlueSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GopayBlue.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "\"$previewText\"",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        OutlinedButton(
                            onClick = { onPreviewTemplate(previewText) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = CardBg)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("Dengarkan Pratinjau", fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Filter Kata Kunci",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hanya Baca Notifikasi Tertentu",
                            fontSize = 13.sp,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.strictKeywordFilter,
                            onCheckedChange = { strict ->
                                onUpdateSettings { it.copy(strictKeywordFilter = strict) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = GopayBlue
                            )
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KeywordBadge("Pembayaran diterima", positive = true)
                        KeywordBadge("Pembayaran QRIS", positive = true)
                        KeywordBadge("Pencairan dana", positive = false)
                        KeywordBadge("Promo & Diskon", positive = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun KeywordBadge(label: String, positive: Boolean) {
    Surface(
        color = if (positive) GopayBlueSoft else ErrorRedBg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (positive) Icons.Default.Check else Icons.Default.Close,
                contentDescription = null,
                tint = if (positive) GopayBlueDark else ErrorRed,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = if (positive) TextPrimary else ErrorRed,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SettingsTab(
    settings: SoundboxSettings,
    permissions: PermissionChecklistState,
    oemGuide: OemGuideInfo,
    health: HealthState,
    onBack: () -> Unit,
    onUpdateSettings: ((SoundboxSettings) -> SoundboxSettings) -> Unit,
    onTestVoiceGender: (VoiceGender) -> Unit,
    onOpenListenerSettings: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onOpenMiuiAutostart: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            TabHeader(
                title = "Pengaturan Suara",
                subtitle = "Konfigurasi suara dan performa TTS",
                onBack = onBack
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Karakter Suara (TTS)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                VoiceGender.entries.forEach { gender ->
                    val selected = settings.voiceGender == gender
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBg),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) GopayBlue else BorderLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateSettings { it.copy(voiceGender = gender) } }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gender.label,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = gender.subtitle,
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings { it.copy(voiceGender = gender) }
                                    onTestVoiceGender(gender)
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = GopayBlueDark
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Uji Suara", fontSize = 12.sp, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Nada Pembuka (Chime)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    ChimeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings { it.copy(chimeMode = mode) } }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.chimeMode == mode,
                                onClick = { onUpdateSettings { it.copy(chimeMode = mode) } },
                                colors = RadioButtonDefaults.colors(selectedColor = GopayBlue)
                            )
                            Text(text = mode.label, fontSize = 13.sp, color = TextPrimary)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Volume & Kecepatan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )

                    SliderSettingRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = "Volume Suara",
                        valueLabel = "${settings.minVolumePercent}%",
                        value = settings.minVolumePercent.toFloat(),
                        valueRange = 30f..100f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(minVolumePercent = v.roundToInt()) }
                        }
                    )

                    SliderSettingRow(
                        icon = Icons.Default.Speed,
                        label = "Kecepatan Bicara",
                        valueLabel = String.format(Locale.US, "%.2fx", settings.speechRate),
                        value = settings.speechRate,
                        valueRange = 0.75f..1.50f,
                        onValueChange = { r ->
                            val rounded = (r * 20f).roundToInt() / 20f
                            onUpdateSettings { it.copy(speechRate = rounded) }
                        }
                    )

                    val pitchLabel = when {
                        settings.speechPitch < 0.92f -> "Rendah"
                        settings.speechPitch > 1.08f -> "Tinggi"
                        else -> "Normal"
                    }
                    SliderSettingRow(
                        icon = Icons.Default.GraphicEq,
                        label = "Nada Suara (Pitch)",
                        valueLabel = pitchLabel,
                        value = settings.speechPitch,
                        valueRange = 0.75f..1.35f,
                        onValueChange = { p ->
                            val rounded = (p * 20f).roundToInt() / 20f
                            onUpdateSettings { it.copy(speechPitch = rounded) }
                        }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Kontrol Tambahan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    ExtraToggleRow(
                        icon = Icons.AutoMirrored.Filled.VolumeOff,
                        title = "Paksa Suara Saat Mode Senyap",
                        subtitle = "Tetap bersuara meski HP disenyapkan",
                        checked = settings.forceVolumeOnSilent,
                        onCheckedChange = { force ->
                            onUpdateSettings { it.copy(forceVolumeOnSilent = force) }
                        }
                    )
                    HorizontalDivider(color = BorderLight)
                    ExtraToggleRow(
                        icon = Icons.Default.Repeat,
                        title = "Ulangi Jika Bising",
                        subtitle = "Ucapkan 2x jika sekitar ramai",
                        checked = settings.repeatTwice,
                        onCheckedChange = { rep ->
                            onUpdateSettings { it.copy(repeatTwice = rep) }
                        }
                    )
                }
            }
        }

        item {
            AntiKillCard(
                permissions = permissions,
                oemGuide = oemGuide,
                health = health,
                onOpenListenerSettings = onOpenListenerSettings,
                onRequestPostNotifications = onRequestPostNotifications,
                onRequestBatteryOptimization = onRequestBatteryOptimization,
                onOpenMiuiAutostart = onOpenMiuiAutostart,
                onOpenDiagnostics = onOpenDiagnostics
            )
        }
    }
}

@Composable
private fun TabHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali",
                tint = TextPrimary
            )
        }
        Column {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SliderSettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = label, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
            }
            Text(text = valueLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GopayBlueDark)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = GopayBlue,
                activeTrackColor = GopayBlue,
                inactiveTrackColor = GopayBlueSoft
            )
        )
    }
}

@Composable
private fun ExtraToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text(text = subtitle, fontSize = 11.sp, color = TextSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GopayBlue
            )
        )
    }
}

@Composable
private fun AntiKillCard(
    permissions: PermissionChecklistState,
    oemGuide: OemGuideInfo,
    health: HealthState,
    onOpenListenerSettings: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onOpenMiuiAutostart: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = GopayBlueDark, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(oemGuide.sectionTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                TextButton(onClick = onOpenDiagnostics) {
                    Text("Log (${health.logs.size})", fontSize = 12.sp)
                }
            }

            ChecklistItemRow(
                title = "Akses Notifikasi",
                subtitle = if (permissions.hasNotificationListener) "Aktif — membaca GoPay Merchant" else "Wajib diaktifkan",
                checked = permissions.hasNotificationListener,
                actionLabel = if (permissions.hasNotificationListener) "Atur" else "Aktifkan",
                onAction = onOpenListenerSettings
            )
            ChecklistItemRow(
                title = "Izin Notifikasi Layanan",
                subtitle = if (permissions.hasPostNotifications) "Aktif — foreground terjaga" else "Diperlukan Android 13+",
                checked = permissions.hasPostNotifications,
                actionLabel = if (permissions.hasPostNotifications) "OK" else "Izinkan",
                onAction = onRequestPostNotifications
            )
            ChecklistItemRow(
                title = "Bebas Optimasi Baterai",
                subtitle = if (permissions.isIgnoringBatteryOpt) "Aktif — aman saat layar mati" else "Wajib agar tidak dimatikan sistem",
                checked = permissions.isIgnoringBatteryOpt,
                actionLabel = if (permissions.isIgnoringBatteryOpt) "OK" else "Bebaskan",
                onAction = onRequestBatteryOptimization
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = WarnAmber, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(oemGuide.actionTitle, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        Text(
                            oemGuide.actionSubtitle,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenMiuiAutostart,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Buka", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ChecklistItemRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (checked) GopayGreen else ErrorRed,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = TextPrimary)
                Text(text = subtitle, fontSize = 11.sp, color = TextSecondary)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (checked) {
            TextButton(onClick = onAction) { Text(actionLabel, fontSize = 12.sp) }
        } else {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = GopayBlue),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(actionLabel, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DiagnosticsSheetContent(
    health: HealthState,
    permissions: PermissionChecklistState,
    oemGuide: OemGuideInfo,
    onOpenListenerSettings: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onOpenMiuiAutostart: () -> Unit,
    onReconnect: () -> Unit,
    onClearLogs: () -> Unit
) {
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Diagnostik & Pemulihan", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "Listener: ${if (health.isListenerConnected) "Aktif" else "Putus"} • " +
                            "Service: ${if (health.isForegroundRunning) "Aktif" else "Mati"} • " +
                            "TTS: ${health.ttsState.label}",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                TextButton(onClick = onReconnect) { Text("Rekoneksi") }
            }
        }

        item {
            AntiKillCard(
                permissions = permissions,
                oemGuide = oemGuide,
                health = health,
                onOpenListenerSettings = onOpenListenerSettings,
                onRequestPostNotifications = onRequestPostNotifications,
                onRequestBatteryOptimization = onRequestBatteryOptimization,
                onOpenMiuiAutostart = onOpenMiuiAutostart,
                onOpenDiagnostics = {}
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Log Sistem (${health.logs.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (health.logs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) { Text("Bersihkan") }
                }
            }
        }

        items(health.logs, key = { it.id }) { entry ->
            LogEntryRow(entry = entry, timeFormat = timeFormat)
        }
    }
}

@Composable
private fun LogEntryRow(entry: LogEntry, timeFormat: SimpleDateFormat) {
    val levelColor = when (entry.level) {
        LogLevel.ERROR -> ErrorRed
        LogLevel.WARN -> WarnAmber
        LogLevel.PAYMENT -> GopayGreen
        LogLevel.INFO -> TextSecondary
    }
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "[${entry.level.name}] ${entry.tag}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = levelColor
                )
                Text(
                    text = timeFormat.format(Date(entry.timestampMs)),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(text = entry.message, fontSize = 12.sp, color = TextPrimary)
        }
    }
}
