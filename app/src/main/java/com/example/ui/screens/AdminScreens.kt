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
import com.example.data.prefs.AppSettings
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
    val context = LocalContext.current
    var backupPassword by remember { mutableStateOf("") }
    var restorePassword by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.exportEncryptedBackup(context, uri, backupPassword)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreEncryptedBackup(context, uri, restorePassword)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "النسخ الاحتياطي",
            subtitle = "تأمين البيانات بتشفير AES-256-GCM",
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
                        Text("قاعدة البيانات مشفرة بالكامل (SQLCipher AES-256)", fontWeight = FontWeight.Bold, color = StatusCompletedGreen, fontSize = 13.5.sp)
                        Text("مفتاح التشفير محفوظ داخل Android Keystore المحمي على الجهاز ويعمل 100% بدون إنترنت.", color = BrandNavyText, fontSize = 11.5.sp)
                    }
                }
            }

            AbotalalTabCard(tabTitle = "تصدير نسخة احتياطية مشفرة", tabIcon = Icons.Default.Backup) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أدخل كلمة مرور لتشفير ملف النسخة الاحتياطية (تُستخدم عند الاستعادة):",
                        color = BrandNavyText,
                        fontSize = 12.5.sp
                    )
                    AbotalalInputField(
                        value = backupPassword,
                        onValueChange = { backupPassword = it },
                        placeholder = "كلمة مرور التشفير (4 أحرف فأكثر) *",
                        leadingIcon = Icons.Default.Lock
                    )
                    GlossyActionButton(
                        text = "حفظ النسخة المشفرة (.abotalal)",
                        icon = Icons.Default.UploadFile,
                        onClick = {
                            if (backupPassword.length < 4) {
                                viewModel.showMessage("يرجى إدخال كلمة مرور من 4 أحرف على الأقل")
                            } else {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportLauncher.launch("AbotalalSoft_Backup_$stamp.abotalal")
                            }
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            AbotalalTabCard(tabTitle = "استعادة نسخة احتياطية مشفرة", tabIcon = Icons.Default.Restore) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أدخل كلمة مرور فك التشفير ثم اختر ملف النسخة الاحتياطية:",
                        color = BrandNavyText,
                        fontSize = 12.5.sp
                    )
                    AbotalalInputField(
                        value = restorePassword,
                        onValueChange = { restorePassword = it },
                        placeholder = "كلمة مرور فك التشفير *",
                        leadingIcon = Icons.Default.Key
                    )
                    GlossyActionButton(
                        text = "اختيار ملف واستعادة البيانات",
                        icon = Icons.Default.DownloadForOffline,
                        isRed = true,
                        onClick = {
                            if (restorePassword.isBlank()) {
                                viewModel.showMessage("يرجى إدخال كلمة مرور فك التشفير أولاً")
                            } else {
                                importLauncher.launch(arrayOf("*/*"))
                            }
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth()
                    )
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
    val context = LocalContext.current

    var activeTab by remember { mutableIntStateOf(0) } // 0: المنشأة, 1: الأقسام, 2: المحافظ, 3: الإشعارات والصلاحيات, 4: الأمان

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

    // Tab 1 module toggles
    var draftSettings by remember(settings) { mutableStateOf(settings) }

    // Tab 2 Wallets dialog
    var editingWallet by remember { mutableStateOf<ElectronicWalletEntity?>(null) }
    var showWalletDialog by remember { mutableStateOf(false) }
    var wName by remember { mutableStateOf("") }
    var wAccount by remember { mutableStateOf("") }
    var wImageUri by remember { mutableStateOf("") }

    // Tab 3 permission status refresh counter
    var permRefreshKey by remember { mutableIntStateOf(0) }

    // Tab 4 PIN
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
            subtitle = "التحكم بالأقسام والمحافظ والإشعارات والصلاحيات",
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
                Triple(0, "المنشأة والفواتير", Icons.Default.Store),
                Triple(1, "التحكم بالأقسام", Icons.Default.Widgets),
                Triple(2, "المحافظ الإلكترونية", Icons.Default.AccountBalanceWallet),
                Triple(3, "الإشعارات والصلاحيات", Icons.Default.NotificationsActive),
                Triple(4, "الأمان و PIN", Icons.Default.Security)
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
                            GlossyActionButton(
                                text = "حفظ إعدادات المنشأة والفواتير",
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
                            ModuleToggleRow("قسم المغسلة", draftSettings.showLaundry) { draftSettings = draftSettings.copy(showLaundry = it) }
                            ModuleToggleRow("الجرد المخزني", draftSettings.showAudit) { draftSettings = draftSettings.copy(showAudit = it) }
                            ModuleToggleRow("المصروفات التشغيلية", draftSettings.showExpenses) { draftSettings = draftSettings.copy(showExpenses = it) }
                            ModuleToggleRow("قسم العملاء", draftSettings.showCustomers) { draftSettings = draftSettings.copy(showCustomers = it) }
                            ModuleToggleRow("قسم الموردين", draftSettings.showSuppliers) { draftSettings = draftSettings.copy(showSuppliers = it) }
                            ModuleToggleRow("المالية والخزينة", draftSettings.showFinance) { draftSettings = draftSettings.copy(showFinance = it) }
                            ModuleToggleRow("المحاسبة العامة", draftSettings.showAccounting) { draftSettings = draftSettings.copy(showAccounting = it) }
                            ModuleToggleRow("مركز التقارير", draftSettings.showReports) { draftSettings = draftSettings.copy(showReports = it) }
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

                2 -> {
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

                3 -> {
                    AbotalalTabCard(tabTitle = "تخصيص الإشعارات والعمل بالخلفية", tabIcon = Icons.Default.NotificationsActive) {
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
