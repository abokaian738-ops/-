package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.ElectronicWalletEntity
import com.example.data.local.ProductEntity
import com.example.data.prefs.AppSettings
import com.example.data.repository.AbotalalRepository
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * النسخ الاحتياطي المشفر (Encrypted Backup & Restore Screen)
 */
@Composable
fun BackupScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val localBackups by viewModel.localBackups.collectAsState()
    val context = LocalContext.current

    var backupFormat by remember { mutableStateOf("ENCRYPTED") } // ENCRYPTED, TEXT
    var backupPassword by remember { mutableStateOf("") }
    var restorePassword by remember { mutableStateOf("") }

    var autoEnabled by remember(settings) { mutableStateOf(settings.autoBackupEnabled) }
    var autoFreq by remember(settings) { mutableStateOf(settings.autoBackupFrequency) }
    var autoHour by remember(settings) { mutableIntStateOf(settings.autoBackupHour) }
    var autoMinute by remember(settings) { mutableIntStateOf(settings.autoBackupMinute) }
    var autoFormat by remember(settings) { mutableStateOf(settings.autoBackupFormat) }
    var reminderEnabled by remember(settings) { mutableStateOf(settings.backupReminderEnabled) }
    var reminderDays by remember(settings) { mutableIntStateOf(settings.backupReminderDays) }

    LaunchedEffect(Unit) {
        viewModel.refreshLocalBackups()
    }

    val exportEncryptedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.exportEncryptedBackup(context, uri, backupPassword)
        }
    }

    val exportTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportTextBackup(context, uri)
        }
    }

    val importEncryptedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreEncryptedBackup(context, uri, restorePassword)
        }
    }

    val importTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreTextBackup(context, uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "النسخ الاحتياطي",
            subtitle = "النسخ التلقائي والتشفير المحاسبي الشامل",
            icon = Icons.Default.CloudDone,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF7EF)),
                border = BorderStroke(1.dp, StatusCompletedGreen)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = StatusCompletedGreen, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("نسخ احتياطي محاسبي شامل (كافة الأقسام والقيود)", fontWeight = FontWeight.Bold, color = StatusCompletedGreen, fontSize = 13.sp)
                        val lastStr = if (settings.lastBackupTimestamp > 0L) {
                            SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(settings.lastBackupTimestamp))
                        } else "لم يتم أخذ نسخة بعد"
                        Text("آخر نسخة احتياطية: $lastStr", color = BrandNavyText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Export Manual Backup (Two Formats)
            AbotalalTabCard(tabTitle = "إنشاء نسخة احتياطية فخمة وشاملة", tabIcon = Icons.Default.Backup) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر صيغة ملف النسخة الاحتياطية:", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = backupFormat == "ENCRYPTED",
                            onClick = { backupFormat = "ENCRYPTED" },
                            label = { Text("محاسبية مشفرة (.abotalal)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = backupFormat == "TEXT",
                            onClick = { backupFormat = "TEXT" },
                            label = { Text("نصية شاملة (.json)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (backupFormat == "ENCRYPTED") {
                        AbotalalInputField(
                            value = backupPassword,
                            onValueChange = { backupPassword = it },
                            placeholder = "كلمة مرور التشفير AES-256 (4 أحرف فأكثر) *",
                            leadingIcon = Icons.Default.Lock
                        )
                        GlossyActionButton(
                            text = "حفظ وتصدير النسخة المشفرة (.abotalal)",
                            icon = Icons.Default.UploadFile,
                            onClick = {
                                if (backupPassword.length < 4) {
                                    viewModel.showMessage("يرجى إدخال كلمة مرور من 4 أحرف على الأقل")
                                } else {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    exportEncryptedLauncher.launch("AbotalalSoft_Backup_$stamp.abotalal")
                                }
                            },
                            verticalLayout = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "الصيغة النصية الشاملة (JSON) تحفظ كامل البيانات والقيود والفواتير وكروت الشبكات في ملف مقروء قياسي.",
                            color = BrandMutedText,
                            fontSize = 11.5.sp
                        )
                        GlossyActionButton(
                            text = "حفظ وتصدير النسخة النصية الشاملة (.json)",
                            icon = Icons.Default.Description,
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportTextLauncher.launch("AbotalalSoft_FullBackup_$stamp.json")
                            },
                            verticalLayout = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Auto Backup & Reminder Settings
            AbotalalTabCard(tabTitle = "النسخ الاحتياطي المحلي التلقائي والتذكير", tabIcon = Icons.Default.Schedule) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModuleToggleRow("تفعيل النسخ الاحتياطي التلقائي المحلي", autoEnabled) { autoEnabled = it }

                    if (autoEnabled) {
                        Text("التكرار التلقائي:", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = autoFreq == "DAILY",
                                onClick = { autoFreq = "DAILY" },
                                label = { Text("يومياً", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = autoFreq == "WEEKLY",
                                onClick = { autoFreq = "WEEKLY" },
                                label = { Text("أسبوعياً", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = "توقيت النسخ التلقائي: ${String.format(Locale.US, "%02d:%02d", autoHour, autoMinute)}",
                            fontWeight = FontWeight.Bold,
                            color = BrandBlueDark,
                            fontSize = 12.5.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(9 to "09:00", 14 to "14:00", 21 to "21:00", 23 to "23:00").forEach { (h, label) ->
                                FilterChip(
                                    selected = autoHour == h && autoMinute == 0,
                                    onClick = { autoHour = h; autoMinute = 0 },
                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text("صيغة النسخ التلقائي:", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = autoFormat == "ENCRYPTED",
                                onClick = { autoFormat = "ENCRYPTED" },
                                label = { Text("مشفرة .abotalal", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = autoFormat == "TEXT",
                                onClick = { autoFormat = "TEXT" },
                                label = { Text("نصية .json", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = BrandDivider)
                    ModuleToggleRow("التذكير بالنسخ الاحتياطي عبر الإشعارات", reminderEnabled) { reminderEnabled = it }
                    if (reminderEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(1, 3, 7, 14).forEach { days ->
                                FilterChip(
                                    selected = reminderDays == days,
                                    onClick = { reminderDays = days },
                                    label = { Text("كل $days يوم", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlossyActionButton(
                            text = "حفظ الجدولة",
                            icon = Icons.Default.Save,
                            isRed = true,
                            onClick = {
                                viewModel.updateSettings(
                                    settings.copy(
                                        autoBackupEnabled = autoEnabled,
                                        autoBackupFrequency = autoFreq,
                                        autoBackupHour = autoHour,
                                        autoBackupMinute = autoMinute,
                                        autoBackupFormat = autoFormat,
                                        backupReminderEnabled = reminderEnabled,
                                        backupReminderDays = reminderDays
                                    )
                                )
                            },
                            verticalLayout = false,
                            modifier = Modifier.weight(1f)
                        )
                        GlossyActionButton(
                            text = "نسخة محلية الآن",
                            icon = Icons.Default.SaveAlt,
                            onClick = { viewModel.createLocalAutoBackupNow(autoFormat) },
                            verticalLayout = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Local Auto-Backups Archive
            if (localBackups.isNotEmpty()) {
                AbotalalTabCard(tabTitle = "أرشيف النسخ المحلية التلقائية (${localBackups.size})", tabIcon = Icons.Default.FolderCopy) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val sdf = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US) }
                        localBackups.forEach { file ->
                            val sizeKb = (file.length() / 1024L).coerceAtLeast(1L)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BrandSurfaceSoft)
                                    .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (file.name.endsWith(".json")) Icons.Default.Description else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = BrandBluePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(file.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 11.5.sp)
                                    Text("${sdf.format(Date(file.lastModified()))} • $sizeKb KB", color = BrandMutedText, fontSize = 10.5.sp)
                                }
                                TextButton(onClick = { viewModel.restoreLocalBackupFile(file) }) {
                                    Text("استعادة", color = StatusCompletedGreen, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                }
                                IconButton(onClick = { viewModel.deleteLocalBackupFile(file) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Restore from External File
            AbotalalTabCard(tabTitle = "استعادة نسخة من ملف خارجي", tabIcon = Icons.Default.Restore) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(
                        value = restorePassword,
                        onValueChange = { restorePassword = it },
                        placeholder = "كلمة المرور (للملفات المشفرة .abotalal فقط)",
                        leadingIcon = Icons.Default.Key
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlossyActionButton(
                            text = "استعادة مشفرة",
                            icon = Icons.Default.DownloadForOffline,
                            isRed = true,
                            onClick = {
                                if (restorePassword.isBlank()) {
                                    viewModel.showMessage("يرجى إدخال كلمة مرور فك التشفير أولاً")
                                } else {
                                    importEncryptedLauncher.launch(arrayOf("*/*"))
                                }
                            },
                            verticalLayout = false,
                            modifier = Modifier.weight(1f)
                        )
                        GlossyActionButton(
                            text = "استعادة نصية JSON",
                            icon = Icons.Default.FileOpen,
                            onClick = { importTextLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            verticalLayout = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            GlossyActionButton("رجوع للرئيسية", Icons.AutoMirrored.Filled.Undo, onClick = onBack, verticalLayout = false, modifier = Modifier.fillMaxWidth(0.55f))
        }
        AbotalalWaveFooter("ABOTALAL SOFT .. حماية وتشفير متكامل")
    }
}

/**
 * الإعدادات الشاملة: المنشأة، التحكم بالأقسام، المحافظ الإلكترونية، الإشعارات والصلاحيات، الأمان
 */
@Composable
fun SettingsScreen(
    viewModel: AbotalalViewModel,
    onNavigate: (String) -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val products by viewModel.products.collectAsState()
    val context = LocalContext.current

    var activeTab by remember { mutableIntStateOf(0) } // 0: المنشأة والإغلاق, 1: تعديل الأسعار, 2: الأقسام, 3: المحافظ, 4: الإشعارات والتذكير, 5: الأمان

    // Tab 0 fields
    var companyName by remember(settings) { mutableStateOf(settings.companyName) }
    var taxNumber by remember(settings) { mutableStateOf(settings.taxNumber) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var currency by remember(settings) { mutableStateOf(settings.currency) }
    var defaultTax by remember(settings) { mutableStateOf(settings.defaultTaxPercent.toString()) }
    var salePrefix by remember(settings) { mutableStateOf(settings.salePrefix) }
    var purchasePrefix by remember(settings) { mutableStateOf(settings.purchasePrefix) }
    var laundryPrefix by remember(settings) { mutableStateOf(settings.laundryPrefix) }

    // Tab 1 Price Manager
    var priceSearchQuery by remember { mutableStateOf("") }
    var editingPriceProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var editPurchasePrice by remember { mutableStateOf("") }
    var editSalePrice by remember { mutableStateOf("") }
    var editWholesalePrice by remember { mutableStateOf("") }

    // Tab 2 module toggles & shared draft
    var draftSettings by remember(settings) { mutableStateOf(settings) }

    // Tab 3 Wallets dialog
    var editingWallet by remember { mutableStateOf<ElectronicWalletEntity?>(null) }
    var showWalletDialog by remember { mutableStateOf(false) }
    var wName by remember { mutableStateOf("") }
    var wAccount by remember { mutableStateOf("") }
    var wImageUri by remember { mutableStateOf("") }

    // Tab 4 permission status refresh counter
    var permRefreshKey by remember { mutableIntStateOf(0) }

    // Tab 5 PIN
    var newPin by remember { mutableStateOf("") }

    val walletPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            wImageUri = uri.toString()
        }
    }

    val multiPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permRefreshKey++
        viewModel.showMessage("تم تحديث حالة الصلاحيات")
    }

    val singlePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permRefreshKey++
    }

    fun buildUpdatedSettings(): AppSettings = draftSettings.copy(
        companyName = companyName.ifBlank { "ABOTALAL SOFT" },
        taxNumber = taxNumber,
        phone = phone,
        address = address,
        currency = currency.ifBlank { "ريال" },
        defaultTaxPercent = defaultTax.toDoubleOrNull() ?: 0.0,
        salePrefix = salePrefix.ifBlank { "S-" },
        purchasePrefix = purchasePrefix.ifBlank { "P-" },
        laundryPrefix = laundryPrefix.ifBlank { "L-" },
        isPinEnabled = settings.isPinEnabled,
        pinHash = settings.pinHash
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "الإعدادات المتقدمة",
            subtitle = "الأسعار والأقسام والإغلاق والتنبيهات والصلاحيات",
            icon = Icons.Default.Settings,
            onLogoClick = { onNavigate("dashboard") }
        )

        // Category Tabs Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple(0, "المنشأة والإغلاق", Icons.Default.Store),
                Triple(1, "تعديل الأسعار", Icons.Default.PriceChange),
                Triple(2, "التحكم بالأقسام", Icons.Default.Widgets),
                Triple(3, "المحافظ الإلكترونية", Icons.Default.AccountBalanceWallet),
                Triple(4, "الإشعارات والتذكير", Icons.Default.NotificationsActive),
                Triple(5, "الأمان و PIN", Icons.Default.Security)
            ).forEach { (idx, title, icon) ->
                GlossyActionButton(
                    text = title,
                    icon = icon,
                    isRed = activeTab == idx,
                    onClick = { activeTab = idx },
                    verticalLayout = false,
                    compactHorizontal = true
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (activeTab) {
                0 -> {
                    AbotalalTabCard(tabTitle = "بيانات المنشأة والطباعة", tabIcon = Icons.Default.Store) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            AbotalalInputField(companyName, { companyName = it }, "اسم المنشأة / المتجر", leadingIcon = Icons.Default.Business)
                            AbotalalInputField(taxNumber, { taxNumber = it }, "الرقم الضريبي", leadingIcon = Icons.Default.Badge)
                            AbotalalInputField(phone, { phone = it }, "رقم الهاتف", leadingIcon = Icons.Default.Phone, keyboardType = KeyboardType.Phone)
                            AbotalalInputField(address, { address = it }, "العنوان", leadingIcon = Icons.Default.LocationOn)
                        }
                    }

                    AbotalalTabCard(tabTitle = "إعدادات الفواتير والعملة", tabIcon = Icons.Default.ReceiptLong) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AbotalalInputField(currency, { currency = it }, "العملة (ريال)", modifier = Modifier.weight(1f))
                                AbotalalInputField(defaultTax, { defaultTax = it }, "الضريبة الافتراضية %", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AbotalalInputField(salePrefix, { salePrefix = it }, "المبيعات (S-)", modifier = Modifier.weight(1f))
                                AbotalalInputField(purchasePrefix, { purchasePrefix = it }, "المشتريات (P-)", modifier = Modifier.weight(1f))
                                AbotalalInputField(laundryPrefix, { laundryPrefix = it }, "المغسلة (L-)", modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    AbotalalTabCard(tabTitle = "التحكم بالإغلاق اليومي", tabIcon = Icons.Default.LockClock) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            ModuleToggleRow("تفعيل نظام الإغلاق اليومي", draftSettings.dailyClosingEnabled) {
                                draftSettings = draftSettings.copy(dailyClosingEnabled = it)
                            }
                            ModuleToggleRow("تصفير عداد المبيعات والمشتريات عند كل إغلاق", draftSettings.dailyClosingResetCounters) {
                                draftSettings = draftSettings.copy(dailyClosingResetCounters = it)
                            }
                            Text(
                                text = "عند تفعيل التصفير، تبدأ إحصائيات اليوم الجديد من الصفر مباشرة بعد حفظ الإغلاق اليومي.",
                                color = BrandMutedText,
                                fontSize = 11.5.sp
                            )
                            GlossyActionButton(
                                text = "حفظ إعدادات المنشأة والإغلاق",
                                icon = Icons.Default.Save,
                                isRed = true,
                                onClick = { viewModel.updateSettings(buildUpdatedSettings()) },
                                verticalLayout = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                1 -> {
                    AbotalalTabCard(tabTitle = "إدارة وتعديل أسعار المنتجات (متزامن)", tabIcon = Icons.Default.PriceChange) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AbotalalInputField(
                                value = priceSearchQuery,
                                onValueChange = { priceSearchQuery = it },
                                placeholder = "ابحث باسم المنتج أو الباركود لتعديل سعره ...",
                                leadingIcon = Icons.Default.Search
                            )
                            val filtered = remember(products, priceSearchQuery) {
                                if (priceSearchQuery.isBlank()) products
                                else products.filter {
                                    it.name.contains(priceSearchQuery, ignoreCase = true) ||
                                        it.barcode.contains(priceSearchQuery, ignoreCase = true)
                                }
                            }
                            if (filtered.isEmpty()) {
                                Text("لا توجد منتجات مطابقة", color = BrandMutedText, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                            } else {
                                filtered.forEach { prod ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(BrandSurfaceSoft)
                                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(prod.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.5.sp)
                                            Text(
                                                "شراء: ${AbotalalRepository.formatMoney(prod.purchasePrice)} | بيع: ${AbotalalRepository.formatMoney(prod.salePrice)} | جملة: ${AbotalalRepository.formatMoney(prod.wholesalePrice)} ${settings.currency}",
                                                fontSize = 11.5.sp,
                                                color = BrandBlueDark,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        GlossyActionButton(
                                            text = "تعديل",
                                            icon = Icons.Default.Edit,
                                            isRed = true,
                                            onClick = {
                                                editingPriceProduct = prod
                                                editPurchasePrice = prod.purchasePrice.toString()
                                                editSalePrice = prod.salePrice.toString()
                                                editWholesalePrice = prod.wholesalePrice.toString()
                                            },
                                            verticalLayout = false,
                                            compactHorizontal = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    AbotalalTabCard(tabTitle = "إظهار وإخفاء أقسام التطبيق", tabIcon = Icons.Default.DashboardCustomize) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "فعّل أو عطّل أي قسم ليظهر أو يختفي في الشاشة الرئيسية:",
                                color = BrandMutedText,
                                fontSize = 12.sp
                            )
                            ModuleToggleRow("المبيعات", draftSettings.showSales) { draftSettings = draftSettings.copy(showSales = it) }
                            ModuleToggleRow("المشتريات", draftSettings.showPurchases) { draftSettings = draftSettings.copy(showPurchases = it) }
                            ModuleToggleRow("المستودعات", draftSettings.showWarehouses) { draftSettings = draftSettings.copy(showWarehouses = it) }
                            ModuleToggleRow("المنتجات", draftSettings.showProducts) { draftSettings = draftSettings.copy(showProducts = it) }
                            ModuleToggleRow("قسم كروت الشبكات", draftSettings.showNetworkCards) { draftSettings = draftSettings.copy(showNetworkCards = it) }
                            ModuleToggleRow("قسم المرتجعات", draftSettings.showReturns) { draftSettings = draftSettings.copy(showReturns = it) }
                            ModuleToggleRow("الديون وذمم العملاء", draftSettings.showDebts) { draftSettings = draftSettings.copy(showDebts = it) }
                            ModuleToggleRow("قسم المغسلة", draftSettings.showLaundry) { draftSettings = draftSettings.copy(showLaundry = it) }
                            ModuleToggleRow("الجرد المخزني", draftSettings.showAudit) { draftSettings = draftSettings.copy(showAudit = it) }
                            ModuleToggleRow("سندات القبض والصرف", draftSettings.showVouchers) { draftSettings = draftSettings.copy(showVouchers = it) }
                            ModuleToggleRow("المصروفات التشغيلية", draftSettings.showExpenses) { draftSettings = draftSettings.copy(showExpenses = it) }
                            ModuleToggleRow("الأصول الثابتة", draftSettings.showAssets) { draftSettings = draftSettings.copy(showAssets = it) }
                            ModuleToggleRow("قسم العملاء", draftSettings.showCustomers) { draftSettings = draftSettings.copy(showCustomers = it) }
                            ModuleToggleRow("قسم الموردين", draftSettings.showSuppliers) { draftSettings = draftSettings.copy(showSuppliers = it) }
                            ModuleToggleRow("المالية والخزينة", draftSettings.showFinance) { draftSettings = draftSettings.copy(showFinance = it) }
                            ModuleToggleRow("المحاسبة العامة", draftSettings.showAccounting) { draftSettings = draftSettings.copy(showAccounting = it) }
                            ModuleToggleRow("الإغلاق اليومي", draftSettings.showDailyClosing) { draftSettings = draftSettings.copy(showDailyClosing = it) }
                            ModuleToggleRow("مركز التقارير", draftSettings.showReports) { draftSettings = draftSettings.copy(showReports = it) }
                            ModuleToggleRow("المستخدمون والصلاحيات", draftSettings.showUsers) { draftSettings = draftSettings.copy(showUsers = it) }
                            ModuleToggleRow("النسخ الاحتياطي", draftSettings.showBackup) { draftSettings = draftSettings.copy(showBackup = it) }

                            Spacer(Modifier.height(4.dp))
                            GlossyActionButton(
                                text = "حفظ تخصيص الأقسام",
                                icon = Icons.Default.CheckCircle,
                                isRed = true,
                                onClick = { viewModel.updateSettings(buildUpdatedSettings()) },
                                verticalLayout = false,
                                modifier = Modifier.fillMaxWidth().testTag("save_modules_btn")
                            )
                        }
                    }
                }

                3 -> {
                    AbotalalTabCard(tabTitle = "إدارة المحافظ الإلكترونية", tabIcon = Icons.Default.AccountBalanceWallet) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlossyActionButton(
                                text = "إضافة محفظة إلكترونية جديدة",
                                icon = Icons.Default.AddCard,
                                isRed = true,
                                onClick = {
                                    editingWallet = null
                                    wName = ""
                                    wAccount = ""
                                    wImageUri = ""
                                    showWalletDialog = true
                                },
                                verticalLayout = false,
                                modifier = Modifier.fillMaxWidth()
                            )

                            wallets.forEach { w ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BrandSurfaceSoft)
                                        .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BrandBlueCardTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (w.imageUri.isNotBlank()) {
                                            AsyncImage(
                                                model = Uri.parse(w.imageUri),
                                                contentDescription = w.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = BrandBluePrimary)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(w.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.5.sp)
                                        if (w.accountNumber.isNotBlank()) {
                                            Text("رقم الحساب: ${w.accountNumber}", color = BrandMutedText, fontSize = 11.sp)
                                        }
                                    }
                                    Switch(
                                        checked = w.isEnabled,
                                        onCheckedChange = { enabled ->
                                            viewModel.saveWallet(w.copy(isEnabled = enabled))
                                        }
                                    )
                                    IconButton(onClick = {
                                        editingWallet = w
                                        wName = w.name
                                        wAccount = w.accountNumber
                                        wImageUri = w.imageUri
                                        showWalletDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BrandBlueDark)
                                    }
                                    IconButton(onClick = { viewModel.deleteWallet(w) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    AbotalalTabCard(tabTitle = "تخصيص الإشعارات والتذكير والعمل بالخلفية", tabIcon = Icons.Default.NotificationsActive) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            ModuleToggleRow("تشغيل نظام الإشعارات بالكامل", draftSettings.notificationsEnabled) {
                                draftSettings = draftSettings.copy(notificationsEnabled = it)
                            }
                            ModuleToggleRow("تنبيهات انتهاء صلاحية المنتجات", draftSettings.expiryAlertsEnabled) {
                                draftSettings = draftSettings.copy(expiryAlertsEnabled = it)
                            }
                            ModuleToggleRow("تنبيهات انخفاض المخزون", draftSettings.lowStockAlertsEnabled) {
                                draftSettings = draftSettings.copy(lowStockAlertsEnabled = it)
                            }
                            ModuleToggleRow("التذكير بأخذ نسخة احتياطية دورية", draftSettings.backupReminderEnabled) {
                                draftSettings = draftSettings.copy(backupReminderEnabled = it)
                            }
                            if (draftSettings.backupReminderEnabled) {
                                Text("التذكير بالنسخ الاحتياطي كل:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandNavyText)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(3, 7, 14, 30).forEach { days ->
                                        FilterChip(
                                            selected = draftSettings.backupReminderDays == days,
                                            onClick = { draftSettings = draftSettings.copy(backupReminderDays = days) },
                                            label = { Text("$days يوم", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            ModuleToggleRow("الفحص التلقائي بالخلفية (WorkManager)", draftSettings.backgroundMonitoringEnabled) {
                                draftSettings = draftSettings.copy(backgroundMonitoringEnabled = it)
                            }

                            Text("التنبيه قبل انتهاء الصلاحية بـ:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandNavyText)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(7, 15, 30, 60).forEach { days ->
                                    FilterChip(
                                        selected = draftSettings.expiryAlertDaysBefore == days,
                                        onClick = { draftSettings = draftSettings.copy(expiryAlertDaysBefore = days) },
                                        label = { Text("$days يوم", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlossyActionButton(
                                    text = "حفظ الإشعارات",
                                    icon = Icons.Default.Save,
                                    isRed = true,
                                    onClick = { viewModel.updateSettings(buildUpdatedSettings()) },
                                    verticalLayout = false,
                                    modifier = Modifier.weight(1f)
                                )
                                GlossyActionButton(
                                    text = "فحص وتنبيه الآن",
                                    icon = Icons.Default.Notifications,
                                    onClick = {
                                        viewModel.updateSettings(buildUpdatedSettings())
                                        viewModel.runAlertsCheckNow()
                                        viewModel.showMessage("تم فحص الصلاحية والمخزون وإرسال التنبيهات النشطة")
                                    },
                                    verticalLayout = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Permissions Verifier & Requester
                    AbotalalTabCard(tabTitle = "فحص وطلب صلاحيات النظام الكاملة", tabIcon = Icons.Default.VerifiedUser) {
                        key(permRefreshKey) {
                            val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                            } else true
                            val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            val contactsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                            val smsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
                            val overlayGranted = Settings.canDrawOverlays(context)
                            val pm = context.getSystemService(PowerManager::class.java)
                            val batteryIgnored = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true

                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                GlossyActionButton(
                                    text = "طلب جميع الصلاحيات الأساسية دفعة واحدة",
                                    icon = Icons.Default.SecurityUpdateGood,
                                    isRed = true,
                                    onClick = {
                                        val list = mutableListOf(
                                            Manifest.permission.CAMERA,
                                            Manifest.permission.READ_CONTACTS,
                                            Manifest.permission.SEND_SMS
                                        )
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            list.add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        multiPermLauncher.launch(list.toTypedArray())
                                    },
                                    verticalLayout = false,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                PermissionStatusRow("الإشعارات والتنبيهات", notifGranted) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        singlePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                PermissionStatusRow("الظهور فوق التطبيقات", overlayGranted) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                                PermissionStatusRow("العمل بالخلفية دون قيود بطارية", batteryIgnored) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                                PermissionStatusRow("الكاميرا (ماسح الباركود)", cameraGranted) {
                                    singlePermLauncher.launch(Manifest.permission.CAMERA)
                                }
                                PermissionStatusRow("جهات الاتصال", contactsGranted) {
                                    singlePermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                                PermissionStatusRow("الرسائل النصية (SMS)", smsGranted) {
                                    singlePermLauncher.launch(Manifest.permission.SEND_SMS)
                                }
                                PermissionStatusRow("الوسائط والصور (Photo Picker آمن)", true) {}
                            }
                        }
                    }
                }

                else -> {
                    AbotalalTabCard(tabTitle = "أمان التطبيق وقفل الرمز السري", tabIcon = Icons.Default.Security) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(
                                text = if (settings.isPinEnabled) "الحالة: القفل بالرمز السري مُفعل ومشفر" else "الحالة: القفل غير مُفعل",
                                color = if (settings.isPinEnabled) StatusCompletedGreen else BrandMutedText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            AbotalalInputField(
                                value = newPin,
                                onValueChange = { if (it.length <= 8) newPin = it },
                                placeholder = "أدخل رمز PIN جديد (4 أرقام فأكثر)",
                                leadingIcon = Icons.Default.Lock,
                                keyboardType = KeyboardType.NumberPassword
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlossyActionButton(
                                    text = if (settings.isPinEnabled) "تحديث الرمز" else "تفعيل القفل",
                                    icon = Icons.Default.Lock,
                                    onClick = {
                                        viewModel.enablePin(newPin)
                                        newPin = ""
                                    },
                                    verticalLayout = false,
                                    modifier = Modifier.weight(1f)
                                )
                                if (settings.isPinEnabled) {
                                    GlossyActionButton(
                                        text = "إيقاف القفل",
                                        icon = Icons.Default.LockOpen,
                                        isRed = true,
                                        onClick = { viewModel.disablePin() },
                                        verticalLayout = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AbotalalBottomNavBar(activeRoute = "settings", onNavigate = onNavigate)
    }

    if (showWalletDialog) {
        AlertDialog(
            onDismissRequest = { showWalletDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    if (editingWallet == null) "إضافة محفظة إلكترونية" else "تعديل المحفظة",
                    fontWeight = FontWeight.Bold,
                    color = BrandBlueDark
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(wName, { wName = it }, "اسم المحفظة (مثلاً: جيب، جوالي، ون كاش) *", leadingIcon = Icons.Default.AccountBalanceWallet)
                    AbotalalInputField(wAccount, { wAccount = it }, "رقم الحساب / المحفظة (اختياري)", leadingIcon = Icons.Default.Tag)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandSurfaceSoft)
                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                walletPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (wImageUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(wImageUri),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("تم إرفاق صورة شعار المحفظة (اضغط للتغيير)", fontSize = 12.sp, color = StatusCompletedGreen, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = BrandBluePrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("إضافة صورة / شعار المحفظة (اختياري)", fontSize = 12.sp, color = BrandBlueDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (wName.isBlank()) {
                        viewModel.showMessage("يرجى إدخال اسم المحفظة")
                        return@Button
                    }
                    val base = editingWallet ?: ElectronicWalletEntity(name = wName.trim())
                    viewModel.saveWallet(
                        base.copy(
                            name = wName.trim(),
                            accountNumber = wAccount.trim(),
                            imageUri = wImageUri
                        )
                    )
                    showWalletDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showWalletDialog = false }) { Text("إلغاء") } }
        )
    }

    if (editingPriceProduct != null) {
        val prod = editingPriceProduct!!
        val buyP = editPurchasePrice.toDoubleOrNull() ?: 0.0
        val sellP = editSalePrice.toDoubleOrNull() ?: 0.0
        val margin = AbotalalRepository.round2(sellP - buyP)
        AlertDialog(
            onDismissRequest = { editingPriceProduct = null },
            containerColor = Color.White,
            title = { Text("تعديل سعر: ${prod.name}", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(
                        value = editPurchasePrice,
                        onValueChange = { editPurchasePrice = it },
                        placeholder = "سعر الشراء",
                        leadingIcon = Icons.Default.ShoppingCart,
                        keyboardType = KeyboardType.Decimal
                    )
                    AbotalalInputField(
                        value = editSalePrice,
                        onValueChange = { editSalePrice = it },
                        placeholder = "سعر البيع (التجزئة)",
                        leadingIcon = Icons.Default.Sell,
                        keyboardType = KeyboardType.Decimal
                    )
                    AbotalalInputField(
                        value = editWholesalePrice,
                        onValueChange = { editWholesalePrice = it },
                        placeholder = "سعر الجملة",
                        leadingIcon = Icons.Default.Groups,
                        keyboardType = KeyboardType.Decimal
                    )
                    Text(
                        text = "هامش الربح المتوقع: ${AbotalalRepository.formatMoney(margin)} ${settings.currency}",
                        color = if (margin >= 0) StatusCompletedGreen else BrandRedPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val b = editPurchasePrice.toDoubleOrNull() ?: prod.purchasePrice
                    val s = editSalePrice.toDoubleOrNull() ?: prod.salePrice
                    val w = editWholesalePrice.toDoubleOrNull() ?: prod.wholesalePrice
                    viewModel.updateProductPrices(prod.id, b, s, w)
                    editingPriceProduct = null
                }) { Text("حفظ ومزامنة") }
            },
            dismissButton = { TextButton(onClick = { editingPriceProduct = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun ModuleToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BrandSurfaceSoft)
            .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionStatusRow(title: String, granted: Boolean, onRequest: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (granted) Color(0xFFEAF7EF) else Color(0xFFFFF3F4))
            .border(1.dp, if (granted) StatusCompletedGreen else BrandRedPrimary, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (granted) StatusCompletedGreen else BrandRedPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(title, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.5.sp)
        }
        if (granted) {
            Text("مُفعلة", color = StatusCompletedGreen, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        } else {
            TextButton(onClick = onRequest, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                Text("تفعيل", color = BrandRedPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
            }
        }
    }
}

/**
 * شاشة القفل الأمني عند تفعيل PIN
 */
@Composable
fun PinLockScreen(
    onVerify: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AbotalalWordmark(compact = false)
        Spacer(Modifier.height(24.dp))
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, BrandBlueBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                Text("النظام محمي برمز أمان", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BrandNavyText)
                AbotalalInputField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        errorMsg = ""
                    },
                    placeholder = "أدخل الرمز السري ...",
                    keyboardType = KeyboardType.NumberPassword,
                    textAlign = TextAlign.Center
                )
                if (errorMsg.isNotBlank()) {
                    Text(errorMsg, color = BrandRedPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
                GlossyActionButton(
                    text = "فتح النظام",
                    icon = Icons.Default.LockOpen,
                    isRed = true,
                    onClick = {
                        if (!onVerify(pin)) {
                            errorMsg = "الرمز السري غير صحيح"
                        }
                    },
                    verticalLayout = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
