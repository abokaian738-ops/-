package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AppUserEntity
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

private fun userRoleLabel(role: String): String = when (role) {
    "ADMIN" -> "مدير النظام"
    "ACCOUNTANT" -> "محاسب"
    "CASHIER" -> "كاشير / مبيعات"
    "STOREKEEPER" -> "أمين مخزن"
    else -> "موظف"
}

private fun countEnabledPermissions(u: AppUserEntity): Int {
    if (u.isSuperAdmin) return 17
    return listOf(
        u.permSales, u.permPurchases, u.permProducts, u.permWarehousesAndAudit,
        u.permLaundry, u.permNetworkCards, u.permReturns, u.permDebts,
        u.permVouchers, u.permExpensesAndAssets, u.permFinanceAndAccounting,
        u.permReports, u.permDailyClosing, u.permBackup,
        u.permSettingsAndUsers, u.permDeleteRecords, u.permEditPrices
    ).count { it }
}

private fun applyRolePreset(base: AppUserEntity, role: String): AppUserEntity = when (role) {
    "ADMIN" -> base.copy(
        role = "ADMIN", isSuperAdmin = true,
        permSales = true, permPurchases = true, permProducts = true, permWarehousesAndAudit = true,
        permLaundry = true, permNetworkCards = true, permReturns = true, permDebts = true,
        permVouchers = true, permExpensesAndAssets = true, permFinanceAndAccounting = true,
        permReports = true, permDailyClosing = true, permBackup = true,
        permSettingsAndUsers = true, permDeleteRecords = true, permEditPrices = true
    )
    "ACCOUNTANT" -> base.copy(
        role = "ACCOUNTANT", isSuperAdmin = false,
        permSales = true, permPurchases = true, permProducts = true, permWarehousesAndAudit = true,
        permLaundry = true, permNetworkCards = true, permReturns = true, permDebts = true,
        permVouchers = true, permExpensesAndAssets = true, permFinanceAndAccounting = true,
        permReports = true, permDailyClosing = true, permBackup = true,
        permSettingsAndUsers = false, permDeleteRecords = false, permEditPrices = true
    )
    "CASHIER" -> base.copy(
        role = "CASHIER", isSuperAdmin = false,
        permSales = true, permPurchases = false, permProducts = true, permWarehousesAndAudit = false,
        permLaundry = true, permNetworkCards = true, permReturns = true, permDebts = true,
        permVouchers = true, permExpensesAndAssets = false, permFinanceAndAccounting = false,
        permReports = false, permDailyClosing = true, permBackup = false,
        permSettingsAndUsers = false, permDeleteRecords = false, permEditPrices = false
    )
    "STOREKEEPER" -> base.copy(
        role = "STOREKEEPER", isSuperAdmin = false,
        permSales = false, permPurchases = true, permProducts = true, permWarehousesAndAudit = true,
        permLaundry = false, permNetworkCards = false, permReturns = true, permDebts = false,
        permVouchers = false, permExpensesAndAssets = false, permFinanceAndAccounting = false,
        permReports = true, permDailyClosing = false, permBackup = false,
        permSettingsAndUsers = false, permDeleteRecords = false, permEditPrices = false
    )
    else -> base.copy(
        role = "STAFF", isSuperAdmin = false,
        permSales = true, permPurchases = false, permProducts = true, permWarehousesAndAudit = false,
        permLaundry = true, permNetworkCards = true, permReturns = false, permDebts = true,
        permVouchers = false, permExpensesAndAssets = false, permFinanceAndAccounting = false,
        permReports = false, permDailyClosing = false, permBackup = false,
        permSettingsAndUsers = false, permDeleteRecords = false, permEditPrices = false
    )
}

@Composable
fun UsersScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val users by viewModel.appUsers.collectAsState()
    val activeUser by viewModel.activeUser.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var editingUser by remember { mutableStateOf<AppUserEntity?>(null) }
    var showUserEditor by remember { mutableStateOf(false) }
    var showSwitchDialog by remember { mutableStateOf(false) }
    var pendingSwitchTarget by remember { mutableStateOf<AppUserEntity?>(null) }
    var switchPinInput by remember { mutableStateOf("") }

    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val activeCount = remember(users) { users.count { it.isActive } }
    val adminCount = remember(users) { users.count { it.isSuperAdmin || it.role == "ADMIN" } }
    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) users else users.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                it.username.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true) ||
                userRoleLabel(it.role).contains(q, ignoreCase = true)
        }
    }

    val isCurrentAdmin = activeUser == null || activeUser?.isSuperAdmin == true || activeUser?.permSettingsAndUsers == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "المستخدمون والصلاحيات",
            subtitle = "إدارة الحسابات وتخصيص صلاحيات كل مستخدم",
            icon = Icons.Default.ManageAccounts,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // KPI Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UserKpiCard("إجمالي المستخدمين", intFmt.format(users.size), BrandBlueDark, Modifier.weight(1f))
                UserKpiCard("الحسابات المفعلة", intFmt.format(activeCount), StatusCompletedGreen, Modifier.weight(1f))
                UserKpiCard("المدراء", intFmt.format(adminCount), BrandRedPrimary, Modifier.weight(0.85f))
            }

            // Active User Session Banner
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.2.dp, BrandBluePrimary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BlueHorizontalBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "الحساب النشط حالياً: ${activeUser?.fullName ?: "مدير النظام"}",
                            fontWeight = FontWeight.Bold,
                            color = BrandNavyText,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = "@${activeUser?.username ?: "admin"} • ${userRoleLabel(activeUser?.role ?: "ADMIN")}",
                            color = BrandMutedText,
                            fontSize = 11.5.sp
                        )
                    }
                    GlossyActionButton(
                        text = "تبديل",
                        icon = Icons.Default.SwitchAccount,
                        onClick = { showSwitchDialog = true },
                        verticalLayout = false,
                        compactHorizontal = true,
                        modifier = Modifier.testTag("switch_user_btn")
                    )
                }
            }

            // Add User + Search
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isCurrentAdmin) {
                    GlossyActionButton(
                        text = "إضافة مستخدم جديد",
                        icon = Icons.Default.PersonAdd,
                        isRed = true,
                        onClick = {
                            editingUser = applyRolePreset(
                                AppUserEntity(fullName = "", username = ""),
                                "STAFF"
                            )
                            showUserEditor = true
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth().testTag("add_user_btn")
                    )
                }
            }

            AbotalalInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "ابحث بالاسم أو اسم المستخدم أو الدور ...",
                leadingIcon = Icons.Default.Search
            )

            AbotalalTabCard(
                tabTitle = "قائمة المستخدمين والصلاحيات",
                tabIcon = Icons.Default.AdminPanelSettings,
                modifier = Modifier.weight(1f)
            ) {
                if (filteredUsers.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("لا يوجد مستخدمون مطابقون للبحث", color = BrandMutedText, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredUsers, key = { it.id }) { u ->
                            val isActiveSession = activeUser?.id == u.id
                            val permCount = countEnabledPermissions(u)
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isActiveSession) Color(0xFFEFF6FF) else BrandSurfaceSoft
                                ),
                                border = BorderStroke(
                                    width = if (isActiveSession) 1.5.dp else 1.dp,
                                    color = if (isActiveSession) BrandBluePrimary else BrandBlueBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(if (u.isSuperAdmin) BrandRedPrimary else BrandBluePrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (u.isSuperAdmin) Icons.Default.Shield else Icons.Default.Badge,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = u.fullName,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandNavyText,
                                                    fontSize = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isActiveSession) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(50))
                                                            .background(BrandBluePrimary)
                                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                                    ) {
                                                        Text("نشط الآن", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "@${u.username} • ${userRoleLabel(u.role)}${if (u.phone.isNotBlank()) " • ${u.phone}" else ""}",
                                                color = BrandMutedText,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (u.isActive) StatusCompletedGreen.copy(alpha = 0.14f) else BrandRedPrimary.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = if (u.isActive) "مفعل" else "معطل",
                                                color = if (u.isActive) StatusCompletedGreen else BrandRedPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (u.isSuperAdmin) "صلاحيات كاملة (17 / 17)" else "الصلاحيات الممنوحة: $permCount / 17 • ${if (u.pinHash.isNotBlank()) "محمي بـ PIN" else "بدون PIN"}",
                                            color = BrandBlueDark,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (u.isActive && !isActiveSession) {
                                                TextButton(onClick = {
                                                    if (u.pinHash.isNotBlank()) {
                                                        pendingSwitchTarget = u
                                                        switchPinInput = ""
                                                    } else {
                                                        viewModel.switchActiveUser(u)
                                                    }
                                                }) {
                                                    Text("دخول", fontWeight = FontWeight.Bold, color = BrandBluePrimary, fontSize = 12.sp)
                                                }
                                            }
                                            if (isCurrentAdmin) {
                                                IconButton(onClick = {
                                                    editingUser = u
                                                    showUserEditor = true
                                                }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BrandBlueDark)
                                                }
                                                if (!(u.isSuperAdmin && adminCount <= 1)) {
                                                    IconButton(onClick = { viewModel.deleteAppUser(u) }) {
                                                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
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
            GlossyActionButton(
                text = "رجوع للرئيسية",
                icon = Icons.AutoMirrored.Filled.Undo,
                onClick = onBack,
                verticalLayout = false,
                modifier = Modifier.fillMaxWidth(0.55f)
            )
        }
    }

    if (showUserEditor && editingUser != null) {
        UserEditorDialog(
            initialUser = editingUser!!,
            onDismiss = { showUserEditor = false },
            onSave = { updatedUser, rawPin ->
                viewModel.saveAppUser(updatedUser, rawPin) {
                    showUserEditor = false
                }
            }
        )
    }

    if (showSwitchDialog) {
        Dialog(onDismissRequest = { showSwitchDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("اختيار المستخدم للدخول", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = BrandBlueDark)
                    users.filter { it.isActive }.forEach { u ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (activeUser?.id == u.id) Color(0xFFEFF6FF) else BrandSurfaceSoft)
                                .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    showSwitchDialog = false
                                    if (u.pinHash.isNotBlank()) {
                                        pendingSwitchTarget = u
                                        switchPinInput = ""
                                    } else {
                                        viewModel.switchActiveUser(u)
                                    }
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = BrandBluePrimary)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(u.fullName, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.5.sp)
                                Text("@${u.username} • ${userRoleLabel(u.role)}", color = BrandMutedText, fontSize = 11.sp)
                            }
                            if (u.pinHash.isNotBlank()) {
                                Icon(Icons.Default.Lock, contentDescription = "محمي برمز", tint = BrandRedPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    TextButton(onClick = { showSwitchDialog = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("إغلاق")
                    }
                }
            }
        }
    }

    if (pendingSwitchTarget != null) {
        val target = pendingSwitchTarget!!
        AlertDialog(
            onDismissRequest = { pendingSwitchTarget = null },
            containerColor = Color.White,
            title = { Text("تأكيد رمز الدخول لـ ${target.fullName}", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                AbotalalInputField(
                    value = switchPinInput,
                    onValueChange = { switchPinInput = it },
                    placeholder = "أدخل رمز PIN الخاص بالمستخدم",
                    keyboardType = KeyboardType.NumberPassword,
                    leadingIcon = Icons.Default.Lock
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (viewModel.switchActiveUser(target, switchPinInput)) {
                        pendingSwitchTarget = null
                    }
                }) { Text("دخول") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitchTarget = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun UserEditorDialog(
    initialUser: AppUserEntity,
    onDismiss: () -> Unit,
    onSave: (AppUserEntity, String) -> Unit
) {
    var draft by remember(initialUser) { mutableStateOf(initialUser) }
    var rawPin by remember(initialUser) { mutableStateOf("") }

    val roleOptions = listOf(
        "ADMIN" to "مدير النظام",
        "ACCOUNTANT" to "محاسب",
        "CASHIER" to "كاشير / مبيعات",
        "STOREKEEPER" to "أمين مخزن",
        "STAFF" to "موظف"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, BrandBlueBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BlueHorizontalBrush)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialUser.id == 0L) "إضافة مستخدم وصلاحيات" else "تعديل بيانات وصلاحيات المستخدم",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbotalalInputField(
                        value = draft.fullName,
                        onValueChange = { draft = draft.copy(fullName = it) },
                        placeholder = "الاسم الكامل للمستخدم *",
                        leadingIcon = Icons.Default.Person
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AbotalalInputField(
                            value = draft.username,
                            onValueChange = { draft = draft.copy(username = it.replace(" ", "")) },
                            placeholder = "اسم المستخدم *",
                            leadingIcon = Icons.Default.AlternateEmail,
                            modifier = Modifier.weight(1f)
                        )
                        AbotalalInputField(
                            value = draft.phone,
                            onValueChange = { draft = draft.copy(phone = it) },
                            placeholder = "رقم الهاتف",
                            keyboardType = KeyboardType.Phone,
                            leadingIcon = Icons.Default.Phone,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AbotalalInputField(
                        value = rawPin,
                        onValueChange = { rawPin = it },
                        placeholder = if (initialUser.id == 0L) "رمز PIN للدخول (اختياري)" else "رمز PIN جديد (اتركه فارغاً للإبقاء)",
                        keyboardType = KeyboardType.NumberPassword,
                        leadingIcon = Icons.Default.Lock
                    )

                    Text("الدور الوظيفي والقالب السريع للصلاحيات:", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = BrandBlueDark)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        roleOptions.forEach { (code, label) ->
                            val selected = draft.role == code
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(BrandSurfaceSoft))
                                    .border(1.dp, if (selected) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(10.dp))
                                    .clickable { draft = applyRolePreset(draft, code) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else BrandNavyText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandSurfaceSoft)
                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("حالة الحساب (مفعل للدخول)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = BrandNavyText)
                        Switch(checked = draft.isActive, onCheckedChange = { draft = draft.copy(isActive = it) })
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFF5F5))
                            .border(1.dp, BrandRedPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("مدير نظام كامل (يتجاوز قيود الصلاحيات)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = BrandRedPrimary)
                        Switch(
                            checked = draft.isSuperAdmin,
                            onCheckedChange = { isSup ->
                                draft = if (isSup) applyRolePreset(draft, "ADMIN") else draft.copy(isSuperAdmin = false)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("تخصيص صلاحيات الأقسام والعمليات:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BrandBlueDark)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = {
                                draft = draft.copy(
                                    permSales = true, permPurchases = true, permProducts = true, permWarehousesAndAudit = true,
                                    permLaundry = true, permNetworkCards = true, permReturns = true, permDebts = true,
                                    permVouchers = true, permExpensesAndAssets = true, permFinanceAndAccounting = true,
                                    permReports = true, permDailyClosing = true, permBackup = true,
                                    permSettingsAndUsers = true, permDeleteRecords = true, permEditPrices = true
                                )
                            }) { Text("تحديد الكل", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                            TextButton(onClick = {
                                draft = draft.copy(
                                    isSuperAdmin = false,
                                    permSales = false, permPurchases = false, permProducts = false, permWarehousesAndAudit = false,
                                    permLaundry = false, permNetworkCards = false, permReturns = false, permDebts = false,
                                    permVouchers = false, permExpensesAndAssets = false, permFinanceAndAccounting = false,
                                    permReports = false, permDailyClosing = false, permBackup = false,
                                    permSettingsAndUsers = false, permDeleteRecords = false, permEditPrices = false
                                )
                            }) { Text("إلغاء الكل", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandRedPrimary) }
                        }
                    }

                    PermissionSwitchRow("المبيعات والفواتير", draft.permSales) { draft = draft.copy(permSales = it) }
                    PermissionSwitchRow("المشتريات والموردون", draft.permPurchases) { draft = draft.copy(permPurchases = it) }
                    PermissionSwitchRow("المنتجات والأصناف", draft.permProducts) { draft = draft.copy(permProducts = it) }
                    PermissionSwitchRow("المستودعات والجرد المخزني", draft.permWarehousesAndAudit) { draft = draft.copy(permWarehousesAndAudit = it) }
                    PermissionSwitchRow("قسم المغسلة", draft.permLaundry) { draft = draft.copy(permLaundry = it) }
                    PermissionSwitchRow("قسم كروت الشبكات", draft.permNetworkCards) { draft = draft.copy(permNetworkCards = it) }
                    PermissionSwitchRow("قسم المرتجعات", draft.permReturns) { draft = draft.copy(permReturns = it) }
                    PermissionSwitchRow("العملاء والديون والذمم", draft.permDebts) { draft = draft.copy(permDebts = it) }
                    PermissionSwitchRow("سندات القبض والصرف", draft.permVouchers) { draft = draft.copy(permVouchers = it) }
                    PermissionSwitchRow("المصروفات والأصول الثابتة", draft.permExpensesAndAssets) { draft = draft.copy(permExpensesAndAssets = it) }
                    PermissionSwitchRow("المالية والمحاسبة العامة", draft.permFinanceAndAccounting) { draft = draft.copy(permFinanceAndAccounting = it) }
                    PermissionSwitchRow("مركز التقارير المالية", draft.permReports) { draft = draft.copy(permReports = it) }
                    PermissionSwitchRow("الإغلاق اليومي", draft.permDailyClosing) { draft = draft.copy(permDailyClosing = it) }
                    PermissionSwitchRow("النسخ الاحتياطي والاستعادة", draft.permBackup) { draft = draft.copy(permBackup = it) }
                    PermissionSwitchRow("الإعدادات وإدارة المستخدمين", draft.permSettingsAndUsers) { draft = draft.copy(permSettingsAndUsers = it) }
                    PermissionSwitchRow("صلاحية حذف السجلات والفواتير", draft.permDeleteRecords) { draft = draft.copy(permDeleteRecords = it) }
                    PermissionSwitchRow("صلاحية تعديل الأسعار", draft.permEditPrices) { draft = draft.copy(permEditPrices = it) }

                    AbotalalInputField(
                        value = draft.notes,
                        onValueChange = { draft = draft.copy(notes = it) },
                        placeholder = "ملاحظات إدارية (اختياري)",
                        leadingIcon = Icons.Default.Notes
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlossyActionButton(
                        text = "حفظ المستخدم والصلاحيات",
                        icon = Icons.Default.Save,
                        isRed = true,
                        onClick = { onSave(draft, rawPin) },
                        verticalLayout = false,
                        modifier = Modifier.weight(1.3f).testTag("save_user_btn")
                    )
                    GlossyActionButton(
                        text = "إلغاء",
                        icon = Icons.Default.Close,
                        onClick = onDismiss,
                        verticalLayout = false,
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(BrandSurfaceSoft)
            .border(1.dp, BrandBlueBorder, RoundedCornerShape(9.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BrandNavyText)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun UserKpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BrandBlueBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, textAlign = TextAlign.Center)
            Text(label, color = BrandMutedText, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}
