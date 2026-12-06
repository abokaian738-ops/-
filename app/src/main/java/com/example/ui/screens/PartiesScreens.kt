package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.CustomerEntity
import com.example.data.local.SupplierEntity
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.ShareHelper
import java.text.NumberFormat
import java.util.Locale

/**
 * قسم العملاء المتكامل (الاسم، الهاتف، رقم الغرفة الاختياري، العنوان، الاستيراد من جهات الاتصال، إرسال إشعار/رسالة)
 */
@Composable
fun CustomersScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val customers by viewModel.customers.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var shareTarget by remember { mutableStateOf<CustomerEntity?>(null) }

    val filtered = remember(customers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) customers else customers.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true) ||
                it.roomNumber.contains(q, ignoreCase = true) ||
                it.address.contains(q, ignoreCase = true)
        }
    }

    var draftName by remember { mutableStateOf("") }
    var draftPhone by remember { mutableStateOf("") }
    var draftRoom by remember { mutableStateOf("") }
    var draftAddress by remember { mutableStateOf("") }
    var draftTax by remember { mutableStateOf("") }
    var draftNotes by remember { mutableStateOf("") }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) {
            val res = ShareHelper.readContactFromUri(context, uri)
            if (res != null) {
                if (res.first.isNotBlank()) draftName = res.first
                if (res.second.isNotBlank()) draftPhone = res.second
                editingCustomer = null
                showFormDialog = true
            }
        }
    }

    val contactPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) contactPicker.launch(null)
        else viewModel.showMessage("يرجى السماح بصلاحية جهات الاتصال لاستيراد العملاء")
    }

    fun openNewCustomer() {
        editingCustomer = null
        draftName = ""
        draftPhone = ""
        draftRoom = ""
        draftAddress = ""
        draftTax = ""
        draftNotes = ""
        showFormDialog = true
    }

    fun openEditCustomer(c: CustomerEntity) {
        editingCustomer = c
        draftName = c.name
        draftPhone = c.phone
        draftRoom = c.roomNumber
        draftAddress = c.address
        draftTax = c.taxNumber
        draftNotes = c.notes
        showFormDialog = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "قسم العملاء",
            subtitle = "إدارة بيانات العملاء والتواصل وإرسال الإشعارات",
            icon = Icons.Default.People,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AbotalalInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "بحث بالاسم، الهاتف، رقم الغرفة، العنوان ...",
                    leadingIcon = Icons.Default.Search,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlossyActionButton(
                    text = "إضافة عميل جديد",
                    icon = Icons.Default.PersonAdd,
                    isRed = true,
                    onClick = { openNewCustomer() },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f).testTag("add_customer_btn")
                )
                GlossyActionButton(
                    text = "استيراد من جهات الاتصال",
                    icon = Icons.Default.Contacts,
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                            contactPicker.launch(null)
                        } else {
                            contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f)
                )
            }

            AbotalalTabCard(
                tabTitle = "دليل العملاء (${NumberFormat.getIntegerInstance(Locale.US).format(filtered.size)})",
                tabIcon = Icons.Default.Groups,
                modifier = Modifier.weight(1f)
            ) {
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("لا يوجد عملاء مطابقون", color = BrandMutedText, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(filtered, key = { it.id }) { c ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = BrandSurfaceSoft),
                                border = BorderStroke(1.dp, BrandBlueBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = c.name + if (c.roomNumber.isNotBlank()) " • غرفة ${c.roomNumber}" else "",
                                                fontWeight = FontWeight.Bold,
                                                color = BrandNavyText,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (c.phone.isNotBlank()) {
                                                Text("الهاتف: ${c.phone}", color = BrandBlueDark, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            if (c.address.isNotBlank()) {
                                                Text("العنوان: ${c.address}", color = BrandMutedText, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Row {
                                            if (c.phone.isNotBlank()) {
                                                IconButton(onClick = { ShareHelper.dialPhone(context, c.phone) }, modifier = Modifier.size(36.dp)) {
                                                    Icon(Icons.Default.Call, contentDescription = "اتصال", tint = StatusCompletedGreen, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                            IconButton(onClick = { shareTarget = c }, modifier = Modifier.size(36.dp)) {
                                                Icon(Icons.Default.NotificationsActive, contentDescription = "إرسال إشعار / رسالة", tint = BrandBluePrimary, modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(onClick = { openEditCustomer(c) }, modifier = Modifier.size(36.dp)) {
                                                Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BrandBlueDark, modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(onClick = { viewModel.deleteCustomer(c) }, modifier = Modifier.size(36.dp)) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary, modifier = Modifier.size(20.dp))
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

    if (showFormDialog) {
        AlertDialog(
            onDismissRequest = { showFormDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    if (editingCustomer == null) "إضافة عميل جديد" else "تعديل بيانات العميل",
                    fontWeight = FontWeight.Bold,
                    color = BrandBlueDark
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(draftName, { draftName = it }, "اسم العميل *", leadingIcon = Icons.Default.Person)
                    AbotalalInputField(draftPhone, { draftPhone = it }, "رقم الهاتف", leadingIcon = Icons.Default.Phone, keyboardType = KeyboardType.Phone)
                    AbotalalInputField(draftRoom, { draftRoom = it }, "رقم الغرفة (اختياري)", leadingIcon = Icons.Default.MeetingRoom)
                    AbotalalInputField(draftAddress, { draftAddress = it }, "العنوان", leadingIcon = Icons.Default.LocationOn)
                    AbotalalInputField(draftTax, { draftTax = it }, "الرقم الضريبي (اختياري)", leadingIcon = Icons.Default.Badge)
                    AbotalalInputField(draftNotes, { draftNotes = it }, "ملاحظات", leadingIcon = Icons.Default.EditNote)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (draftName.isBlank()) {
                        viewModel.showMessage("يرجى إدخال اسم العميل")
                        return@Button
                    }
                    val base = editingCustomer ?: CustomerEntity(name = draftName.trim())
                    viewModel.saveCustomer(
                        base.copy(
                            name = draftName.trim(),
                            phone = draftPhone.trim(),
                            roomNumber = draftRoom.trim(),
                            address = draftAddress.trim(),
                            taxNumber = draftTax.trim(),
                            notes = draftNotes.trim()
                        )
                    ) { _, _ -> showFormDialog = false }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showFormDialog = false }) { Text("إلغاء") } }
        )
    }

    if (shareTarget != null) {
        val c = shareTarget!!
        ShareMessageDialog(
            title = "إرسال إشعار / رسالة للعميل",
            initialPhone = c.phone,
            initialMessage = "مرحباً ${c.name}،\nإشعار من ${settings.companyName}: ",
            onDismiss = { shareTarget = null },
            onResultMessage = { viewModel.showMessage(it) }
        )
    }
}

/**
 * قسم الموردين المتكامل
 */
@Composable
fun SuppliersScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val suppliers by viewModel.suppliers.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var editingSupplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var shareTarget by remember { mutableStateOf<SupplierEntity?>(null) }

    val filtered = remember(suppliers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) suppliers else suppliers.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true) ||
                it.address.contains(q, ignoreCase = true)
        }
    }

    var draftName by remember { mutableStateOf("") }
    var draftPhone by remember { mutableStateOf("") }
    var draftAddress by remember { mutableStateOf("") }
    var draftTax by remember { mutableStateOf("") }
    var draftNotes by remember { mutableStateOf("") }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) {
            val res = ShareHelper.readContactFromUri(context, uri)
            if (res != null) {
                if (res.first.isNotBlank()) draftName = res.first
                if (res.second.isNotBlank()) draftPhone = res.second
                editingSupplier = null
                showFormDialog = true
            }
        }
    }

    val contactPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) contactPicker.launch(null)
        else viewModel.showMessage("يرجى السماح بصلاحية جهات الاتصال لاستيراد الموردين")
    }

    fun openNewSupplier() {
        editingSupplier = null
        draftName = ""
        draftPhone = ""
        draftAddress = ""
        draftTax = ""
        draftNotes = ""
        showFormDialog = true
    }

    fun openEditSupplier(s: SupplierEntity) {
        editingSupplier = s
        draftName = s.name
        draftPhone = s.phone
        draftAddress = s.address
        draftTax = s.taxNumber
        draftNotes = s.notes
        showFormDialog = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "قسم الموردين",
            subtitle = "إدارة بيانات الموردين والتواصل المباشر",
            icon = Icons.Default.LocalShipping,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AbotalalInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "بحث باسم المورد أو رقم الهاتف أو العنوان ...",
                leadingIcon = Icons.Default.Search
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlossyActionButton(
                    text = "إضافة مورد جديد",
                    icon = Icons.Default.GroupAdd,
                    isRed = true,
                    onClick = { openNewSupplier() },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f).testTag("add_supplier_btn")
                )
                GlossyActionButton(
                    text = "استيراد من جهات الاتصال",
                    icon = Icons.Default.Contacts,
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                            contactPicker.launch(null)
                        } else {
                            contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f)
                )
            }

            AbotalalTabCard(
                tabTitle = "دليل الموردين (${NumberFormat.getIntegerInstance(Locale.US).format(filtered.size)})",
                tabIcon = Icons.Default.Business,
                modifier = Modifier.weight(1f)
            ) {
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("لا يوجد موردون مطابقون", color = BrandMutedText, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(filtered, key = { it.id }) { s ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = BrandSurfaceSoft),
                                border = BorderStroke(1.dp, BrandBlueBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(s.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (s.phone.isNotBlank()) {
                                            Text("الهاتف: ${s.phone}", color = BrandBlueDark, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        if (s.address.isNotBlank()) {
                                            Text("العنوان: ${s.address}", color = BrandMutedText, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Row {
                                        if (s.phone.isNotBlank()) {
                                            IconButton(onClick = { ShareHelper.dialPhone(context, s.phone) }, modifier = Modifier.size(36.dp)) {
                                                Icon(Icons.Default.Call, contentDescription = "اتصال", tint = StatusCompletedGreen, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        IconButton(onClick = { shareTarget = s }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Default.Chat, contentDescription = "مراسلة", tint = BrandBluePrimary, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { openEditSupplier(s) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BrandBlueDark, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { viewModel.deleteSupplier(s) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary, modifier = Modifier.size(20.dp))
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

    if (showFormDialog) {
        AlertDialog(
            onDismissRequest = { showFormDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    if (editingSupplier == null) "إضافة مورد جديد" else "تعديل بيانات المورد",
                    fontWeight = FontWeight.Bold,
                    color = BrandBlueDark
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(draftName, { draftName = it }, "اسم المورد *", leadingIcon = Icons.Default.Business)
                    AbotalalInputField(draftPhone, { draftPhone = it }, "رقم الهاتف", leadingIcon = Icons.Default.Phone, keyboardType = KeyboardType.Phone)
                    AbotalalInputField(draftAddress, { draftAddress = it }, "العنوان", leadingIcon = Icons.Default.LocationOn)
                    AbotalalInputField(draftTax, { draftTax = it }, "الرقم الضريبي", leadingIcon = Icons.Default.Badge)
                    AbotalalInputField(draftNotes, { draftNotes = it }, "ملاحظات", leadingIcon = Icons.Default.EditNote)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (draftName.isBlank()) {
                        viewModel.showMessage("يرجى إدخال اسم المورد")
                        return@Button
                    }
                    val base = editingSupplier ?: SupplierEntity(name = draftName.trim())
                    viewModel.saveSupplier(
                        base.copy(
                            name = draftName.trim(),
                            phone = draftPhone.trim(),
                            address = draftAddress.trim(),
                            taxNumber = draftTax.trim(),
                            notes = draftNotes.trim()
                        )
                    ) { _, _ -> showFormDialog = false }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showFormDialog = false }) { Text("إلغاء") } }
        )
    }

    if (shareTarget != null) {
        val s = shareTarget!!
        ShareMessageDialog(
            title = "مراسلة المورد",
            initialPhone = s.phone,
            initialMessage = "السلام عليكم ${s.name}،\nتحية طيبة من ${settings.companyName}: ",
            onDismiss = { shareTarget = null },
            onResultMessage = { viewModel.showMessage(it) }
        )
    }
}
