package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.LaundryInvoiceEntity
import com.example.data.local.LaundryItemEntity
import com.example.data.repository.AbotalalRepository
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.PrintHelper
import com.example.util.ShareHelper
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LaundryDraftRow(
    val uid: Long,
    val garmentName: String = "",
    val serviceType: String = "WASH_AND_IRON", // WASH, IRON, WASH_AND_IRON
    val quantity: String = "1",
    val unitPrice: String = "0"
) {
    val lineTotal: Double
        get() = AbotalalRepository.round2(
            (quantity.toDoubleOrNull() ?: 0.0) * (unitPrice.toDoubleOrNull() ?: 0.0)
        )
}

@Composable
fun LaundryListScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit,
    onNewLaundry: () -> Unit,
    onEditLaundry: (Long) -> Unit
) {
    val invoices by viewModel.laundryInvoices.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, IN_PROGRESS, READY, DELIVERED
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var shareTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filtered = remember(invoices, searchQuery, statusFilter) {
        invoices.filter { inv ->
            val matchStatus = statusFilter == "ALL" || inv.status == statusFilter
            val q = searchQuery.trim()
            val matchSearch = q.isBlank() ||
                inv.invoiceNumber.contains(q, ignoreCase = true) ||
                inv.customerName.contains(q, ignoreCase = true) ||
                inv.customerPhone.contains(q, ignoreCase = true) ||
                inv.roomNumber.contains(q, ignoreCase = true)
            matchStatus && matchSearch
        }
    }

    val inProgressCount = remember(invoices) { invoices.count { it.status == "IN_PROGRESS" } }
    val readyCount = remember(invoices) { invoices.count { it.status == "READY" } }
    val totalAmount = remember(filtered) { filtered.sumOf { it.totalAmount } }
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "قسم المغسلة",
            subtitle = "فواتير الغسيل والكوي وتسليم الملابس",
            icon = Icons.Default.LocalLaundryService,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // KPI Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LaundryKpiBox("قيد الغسيل", intFmt.format(inProgressCount), StatusPendingOrange, Modifier.weight(1f))
                LaundryKpiBox("جاهز للتسليم", intFmt.format(readyCount), StatusCompletedGreen, Modifier.weight(1f))
                LaundryKpiBox("إجمالي المغسلة", AbotalalRepository.formatMoney(totalAmount), BrandBlueDark, Modifier.weight(1.2f))
            }

            // Search + New Invoice Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AbotalalInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "بحث برقم الفاتورة، العميل، الغرفة ...",
                    leadingIcon = Icons.Default.Search,
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "فاتورة جديدة",
                    icon = Icons.Default.Add,
                    isRed = true,
                    onClick = onNewLaundry,
                    verticalLayout = false,
                    modifier = Modifier.testTag("new_laundry_btn")
                )
            }

            // Sub-section Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ALL" to "الكل (${intFmt.format(invoices.size)})",
                    "IN_PROGRESS" to "قيد الغسيل",
                    "READY" to "جاهز للتسليم",
                    "DELIVERED" to "تم التسليم"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = statusFilter == code,
                        onClick = { statusFilter = code },
                        label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            // Action Strip for Selected Invoice
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlossyActionButton(
                    text = "طباعة",
                    icon = Icons.Default.Print,
                    onClick = {
                        val inv = invoices.firstOrNull { it.id == selectedId } ?: filtered.firstOrNull()
                        if (inv == null) {
                            viewModel.showMessage("يرجى اختيار فاتورة غسيل أولاً")
                        } else {
                            scope.launch {
                                val data = viewModel.getLaundryWithItems(inv.id)
                                if (data != null) PrintHelper.printLaundryInvoice(context, settings, data.first, data.second)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "واتساب / SMS",
                    icon = Icons.Default.Share,
                    onClick = {
                        val inv = invoices.firstOrNull { it.id == selectedId } ?: filtered.firstOrNull()
                        if (inv == null) {
                            viewModel.showMessage("يرجى اختيار فاتورة غسيل أولاً")
                        } else {
                            scope.launch {
                                val data = viewModel.getLaundryWithItems(inv.id)
                                if (data != null) {
                                    val msg = ShareHelper.formatLaundryInvoiceMessage(settings, data.first, data.second)
                                    shareTarget = inv.customerPhone to msg
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "تعديل",
                    icon = Icons.Default.Edit,
                    onClick = {
                        val id = selectedId ?: filtered.firstOrNull()?.id
                        if (id == null) viewModel.showMessage("اختر فاتورة لتعديلها")
                        else onEditLaundry(id)
                    },
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "حذف",
                    icon = Icons.Default.Delete,
                    isRed = true,
                    onClick = {
                        val id = selectedId
                        if (id == null) viewModel.showMessage("اختر فاتورة لحذفها")
                        else {
                            viewModel.deleteLaundryInvoice(id)
                            selectedId = null
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Invoices List
            AbotalalTabCard(
                tabTitle = "فواتير المغسلة",
                tabIcon = Icons.Default.DryCleaning,
                modifier = Modifier.weight(1f)
            ) {
                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.LocalLaundryService, contentDescription = null, tint = BrandBlueSky, modifier = Modifier.size(54.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("لا توجد فواتير غسيل مسجلة", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 15.sp)
                        Text("اضغط على (فاتورة جديدة) لإضافة فاتورة ملابس للعميل", color = BrandMutedText, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(filtered, key = { it.id }) { inv ->
                            val isSelected = inv.id == selectedId
                            val (statusText, statusColor) = when (inv.status) {
                                "READY" -> "جاهز للتسليم" to StatusCompletedGreen
                                "DELIVERED" -> "تم التسليم" to BrandBluePrimary
                                else -> "قيد الغسيل" to StatusPendingOrange
                            }
                            val nextStatus = when (inv.status) {
                                "IN_PROGRESS" -> "READY"
                                "READY" -> "DELIVERED"
                                else -> "IN_PROGRESS"
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedId = if (isSelected) null else inv.id },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) Color(0xFFE5F0FF) else BrandSurfaceSoft
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) BrandBluePrimary else BrandBlueBorder
                                )
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = "${inv.customerName} ${if (inv.roomNumber.isNotBlank()) "(غرفة ${inv.roomNumber})" else ""}",
                                                fontWeight = FontWeight.Bold,
                                                color = BrandNavyText,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${inv.invoiceNumber} • ${inv.invoiceDate} ${if (inv.customerPhone.isNotBlank()) "• ${inv.customerPhone}" else ""}",
                                                color = BrandMutedText,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Text(
                                            text = "${AbotalalRepository.formatMoney(inv.totalAmount)} ${settings.currency}",
                                            color = BrandRedPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = ShareHelper.paymentLabel(inv.paymentMethod, inv.walletName, inv.walletNoticeNumber),
                                            color = BrandBlueDark,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(statusColor)
                                                .clickable { viewModel.updateLaundryStatus(inv.id, nextStatus) }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "$statusText ↻",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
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

    if (shareTarget != null) {
        ShareMessageDialog(
            title = "إرسال فاتورة المغسلة للعميل",
            initialPhone = shareTarget!!.first,
            initialMessage = shareTarget!!.second,
            onDismiss = { shareTarget = null },
            onResultMessage = { viewModel.showMessage(it) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewLaundryInvoiceScreen(
    viewModel: AbotalalViewModel,
    editInvoiceId: Long?,
    onBack: () -> Unit
) {
    val customers by viewModel.customers.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var invoiceNumber by remember { mutableStateOf("") }
    var invoiceDate by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var selectedCustomerId by remember { mutableLongStateOf(0L) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var roomNumber by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("IN_PROGRESS") }
    var discountText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    var paymentMethod by remember { mutableStateOf("CASH") }
    var walletId by remember { mutableLongStateOf(0L) }
    var walletName by remember { mutableStateOf("") }
    var noticeNumber by remember { mutableStateOf("") }

    var rows by remember {
        mutableStateOf(listOf(LaundryDraftRow(uid = 1L)))
    }
    var nextUid by remember { mutableLongStateOf(2L) }
    var showDatePicker by remember { mutableStateOf(false) }
    var shareTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            val pair = ShareHelper.readContactFromUri(context, uri)
            if (pair != null) {
                if (pair.first.isNotBlank()) customerName = pair.first
                if (pair.second.isNotBlank()) customerPhone = pair.second
                viewModel.showMessage("تم استيراد بيانات العميل من جهات الاتصال")
            }
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) contactPickerLauncher.launch(null)
        else viewModel.showMessage("يرجى منح صلاحية جهات الاتصال للاستيراد التلقائي")
    }

    LaunchedEffect(editInvoiceId) {
        if (editInvoiceId != null) {
            val existing = viewModel.getLaundryWithItems(editInvoiceId)
            if (existing != null) {
                val (inv, items) = existing
                invoiceNumber = inv.invoiceNumber
                invoiceDate = inv.invoiceDate
                selectedCustomerId = inv.customerId
                customerName = inv.customerName
                customerPhone = inv.customerPhone
                roomNumber = inv.roomNumber
                address = inv.address
                status = inv.status
                discountText = AbotalalRepository.formatQty(inv.discountAmount)
                notes = inv.notes
                paymentMethod = inv.paymentMethod
                walletName = inv.walletName
                noticeNumber = inv.walletNoticeNumber
                if (items.isNotEmpty()) {
                    rows = items.mapIndexed { idx, it ->
                        LaundryDraftRow(
                            uid = (idx + 1).toLong(),
                            garmentName = it.garmentName,
                            serviceType = it.serviceType,
                            quantity = AbotalalRepository.formatQty(it.quantity),
                            unitPrice = AbotalalRepository.formatQty(it.unitPrice)
                        )
                    }
                    nextUid = (items.size + 2).toLong()
                }
            }
        } else {
            invoiceNumber = viewModel.nextLaundryNumber()
        }
    }

    val subtotal = remember(rows) { AbotalalRepository.round2(rows.sumOf { it.lineTotal }) }
    val discountAmt = remember(discountText) { AbotalalRepository.round2(discountText.toDoubleOrNull() ?: 0.0) }
    val grandTotal = remember(subtotal, discountAmt) { AbotalalRepository.round2((subtotal - discountAmt).coerceAtLeast(0.0)) }

    fun buildInvoicePair(): Pair<LaundryInvoiceEntity, List<LaundryItemEntity>>? {
        if (customerName.isBlank()) {
            viewModel.showMessage("يرجى إدخال اسم العميل")
            return null
        }
        val validItems = rows.filter { it.garmentName.isNotBlank() && (it.quantity.toDoubleOrNull() ?: 0.0) > 0.0 }
        if (validItems.isEmpty()) {
            viewModel.showMessage("يرجى إدخال صنف ملابس واحد على الأقل")
            return null
        }
        if (paymentMethod == "WALLET" && noticeNumber.isBlank()) {
            viewModel.showMessage("يرجى إدخال رقم إشعار الدفع بالمحفظة")
            return null
        }
        val inv = LaundryInvoiceEntity(
            id = editInvoiceId ?: 0L,
            invoiceNumber = invoiceNumber.ifBlank { "L-00001" },
            customerId = selectedCustomerId,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            roomNumber = roomNumber.trim(),
            address = address.trim(),
            invoiceDate = invoiceDate,
            status = status,
            paymentMethod = paymentMethod,
            walletName = if (paymentMethod == "WALLET") walletName else "",
            walletNoticeNumber = if (paymentMethod == "WALLET") noticeNumber.trim() else "",
            subtotal = subtotal,
            discountAmount = discountAmt,
            totalAmount = grandTotal,
            notes = notes.trim()
        )
        val items = validItems.map { r ->
            LaundryItemEntity(
                laundryInvoiceId = editInvoiceId ?: 0L,
                garmentName = r.garmentName.trim(),
                serviceType = r.serviceType,
                quantity = r.quantity.toDoubleOrNull() ?: 1.0,
                unitPrice = r.unitPrice.toDoubleOrNull() ?: 0.0,
                lineTotal = r.lineTotal
            )
        }
        return inv to items
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = if (editInvoiceId == null) "فاتورة غسيل جديدة" else "تعديل فاتورة غسيل",
            subtitle = "إدارة الملابس والغسيل والكوي والحفظ التلقائي للعميل",
            icon = Icons.Default.LocalLaundryService,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Invoice Number & Date
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AbotalalTabCard(
                    tabTitle = "رقم الفاتورة",
                    tabIcon = Icons.Default.ConfirmationNumber,
                    modifier = Modifier.weight(1f)
                ) {
                    AbotalalInputField(
                        value = invoiceNumber,
                        onValueChange = { invoiceNumber = it },
                        placeholder = "L-00001",
                        leadingIcon = Icons.Default.Tag
                    )
                }
                AbotalalTabCard(
                    tabTitle = "التاريخ",
                    tabIcon = Icons.Default.CalendarMonth,
                    modifier = Modifier.weight(1f)
                ) {
                    AbotalalInputField(
                        value = invoiceDate,
                        onValueChange = {},
                        placeholder = "2026/12/05",
                        leadingIcon = Icons.Default.DateRange,
                        readOnly = true,
                        onClick = { showDatePicker = true }
                    )
                }
            }

            // Customer Card (Name, Phone, Room Number, Address, Pick from saved or Contacts)
            AbotalalTabCard(
                tabTitle = "بيانات العميل (تُحفظ تلقائياً في العملاء)",
                tabIcon = Icons.Default.Person
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        AbotalalDropdownSelector(
                            selectedLabel = customers.firstOrNull { it.id == selectedCustomerId }?.name ?: "",
                            placeholder = "اختيار سريع من العملاء المسجلين ...",
                            options = customers.map { c ->
                                if (c.roomNumber.isNotBlank()) "${c.name} - غرفة ${c.roomNumber}" else c.name
                            },
                            onSelect = { idx, _ ->
                                val c = customers[idx]
                                selectedCustomerId = c.id
                                customerName = c.name
                                customerPhone = c.phone
                                roomNumber = c.roomNumber
                                address = c.address
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                                    contactPickerLauncher.launch(null)
                                } else {
                                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BlueGradientBrush)
                        ) {
                            Icon(Icons.Default.Contacts, contentDescription = "جهات الاتصال", tint = Color.White)
                        }
                    }

                    AbotalalInputField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        placeholder = "اسم العميل *",
                        leadingIcon = Icons.Default.Badge
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AbotalalInputField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            placeholder = "رقم الهاتف",
                            leadingIcon = Icons.Default.Phone,
                            keyboardType = KeyboardType.Phone,
                            modifier = Modifier.weight(1.2f)
                        )
                        AbotalalInputField(
                            value = roomNumber,
                            onValueChange = { roomNumber = it },
                            placeholder = "رقم الغرفة (اختياري)",
                            leadingIcon = Icons.Default.MeetingRoom,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AbotalalInputField(
                        value = address,
                        onValueChange = { address = it },
                        placeholder = "العنوان (اختياري)",
                        leadingIcon = Icons.Default.LocationOn
                    )
                }
            }

            // Garments Rows Card
            AbotalalTabCard(
                tabTitle = "خانات إدخال الملابس والخدمة",
                tabIcon = Icons.Default.Checkroom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Quick garment suggestion chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ثوب" to 5.0, "قميص" to 3.0, "بنطلون" to 4.0, "بدلة" to 12.0, "عباية" to 8.0, "بطانية" to 15.0, "مفرش" to 10.0).forEach { (item, price) ->
                            AssistChip(
                                onClick = {
                                    val emptyIdx = rows.indexOfFirst { it.garmentName.isBlank() }
                                    if (emptyIdx >= 0) {
                                        rows = rows.mapIndexed { idx, r ->
                                            if (idx == emptyIdx) r.copy(garmentName = item, unitPrice = AbotalalRepository.formatQty(price)) else r
                                        }
                                    } else {
                                        rows = rows + LaundryDraftRow(uid = nextUid++, garmentName = item, unitPrice = AbotalalRepository.formatQty(price))
                                    }
                                },
                                label = { Text("+ $item", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    rows.forEachIndexed { index, row ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BrandSurfaceSoft)
                                .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    color = BrandBlueDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                                AbotalalInputField(
                                    value = row.garmentName,
                                    onValueChange = { v -> rows = rows.map { if (it.uid == row.uid) it.copy(garmentName = v) else it } },
                                    placeholder = "اسم القطعة / الملابس ...",
                                    modifier = Modifier.weight(1f)
                                )
                                if (rows.size > 1) {
                                    IconButton(
                                        onClick = { rows = rows.filterNot { it.uid == row.uid } },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف الخانة", tint = BrandRedPrimary)
                                    }
                                }
                            }

                            // Per-row Service Type Selection: غسيل | كوي | غسيل وكوي
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "WASH" to "غسيل",
                                    "IRON" to "كوي",
                                    "WASH_AND_IRON" to "غسيل وكوي"
                                ).forEach { (svcCode, svcLabel) ->
                                    val chosen = row.serviceType == svcCode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (chosen) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                                            .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(8.dp))
                                            .clickable {
                                                rows = rows.map { if (it.uid == row.uid) it.copy(serviceType = svcCode) else it }
                                            }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = svcLabel,
                                            color = if (chosen) Color.White else BrandNavyText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Qty, Price, Line Total
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AbotalalInputField(
                                    value = row.quantity,
                                    onValueChange = { v -> rows = rows.map { if (it.uid == row.uid) it.copy(quantity = v) else it } },
                                    placeholder = "الكمية",
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.weight(0.9f)
                                )
                                AbotalalInputField(
                                    value = row.unitPrice,
                                    onValueChange = { v -> rows = rows.map { if (it.uid == row.uid) it.copy(unitPrice = v) else it } },
                                    placeholder = "السعر",
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.weight(1.1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFE7F0FD))
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = AbotalalRepository.formatMoney(row.lineTotal),
                                        color = BrandBlueDark,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlossyActionButton(
                            text = "إضافة خانة جديدة",
                            icon = Icons.Default.AddCircleOutline,
                            onClick = { rows = rows + LaundryDraftRow(uid = nextUid++) },
                            verticalLayout = false,
                            modifier = Modifier.weight(1f).testTag("add_laundry_row_btn")
                        )
                        GlossyActionButton(
                            text = "تفريغ",
                            icon = Icons.Default.Refresh,
                            isRed = true,
                            onClick = {
                                rows = listOf(LaundryDraftRow(uid = nextUid++))
                                discountText = "0"
                            },
                            verticalLayout = false,
                            modifier = Modifier.weight(0.65f)
                        )
                    }
                }
            }

            // Payment Method Card
            PaymentMethodCard(
                paymentMethod = paymentMethod,
                onPaymentMethodChange = { paymentMethod = it },
                wallets = wallets,
                selectedWalletId = walletId,
                selectedWalletName = walletName,
                onSelectWallet = {
                    walletId = it.id
                    walletName = it.name
                },
                noticeNumber = noticeNumber,
                onNoticeNumberChange = { noticeNumber = it }
            )

            // Status, Totals & Notes Card
            AbotalalTabCard(
                tabTitle = "الحالة والإجمالي والملاحظات",
                tabIcon = Icons.Default.Calculate
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("IN_PROGRESS" to "قيد الغسيل", "READY" to "جاهز للتسليم", "DELIVERED" to "تم التسليم").forEach { (code, lbl) ->
                            FilterChip(
                                selected = status == code,
                                onClick = { status = code },
                                label = { Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AbotalalInputField(
                            value = discountText,
                            onValueChange = { discountText = it },
                            placeholder = "الخصم (${settings.currency})",
                            leadingIcon = Icons.Default.Discount,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BlueHorizontalBrush)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("الإجمالي المستحق", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
                            Text(
                                text = "${AbotalalRepository.formatMoney(grandTotal)} ${settings.currency}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            )
                        }
                    }

                    AbotalalInputField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = "ملاحظات إضافية على الملابس أو التسليم ...",
                        leadingIcon = Icons.Default.EditNote
                    )
                }
            }
        }

        // Fixed Bottom Action Bar (Always visible, never clipped)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.95f))
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlossyActionButton(
                    text = "واتساب/SMS",
                    icon = Icons.Default.Share,
                    onClick = {
                        val pair = buildInvoicePair() ?: return@GlossyActionButton
                        val msg = ShareHelper.formatLaundryInvoiceMessage(settings, pair.first, pair.second)
                        shareTarget = customerPhone to msg
                    },
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "طباعة",
                    icon = Icons.Default.Print,
                    onClick = {
                        val pair = buildInvoicePair() ?: return@GlossyActionButton
                        PrintHelper.printLaundryInvoice(context, settings, pair.first, pair.second)
                    },
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "حفظ الفاتورة",
                    icon = Icons.Default.Save,
                    isRed = true,
                    onClick = {
                        val pair = buildInvoicePair() ?: return@GlossyActionButton
                        viewModel.saveLaundryInvoice(pair.first, pair.second) { onBack() }
                    },
                    modifier = Modifier.weight(1.1f).testTag("save_laundry_btn")
                )
                GlossyActionButton(
                    text = "رجوع",
                    icon = Icons.AutoMirrored.Filled.Undo,
                    onClick = onBack,
                    modifier = Modifier.weight(0.85f)
                )
            }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    if (millis != null) {
                        invoiceDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
        ) { DatePicker(state = dateState) }
    }

    if (shareTarget != null) {
        ShareMessageDialog(
            title = "إرسال فاتورة المغسلة للعميل",
            initialPhone = shareTarget!!.first,
            initialMessage = shareTarget!!.second,
            onDismiss = { shareTarget = null },
            onResultMessage = { viewModel.showMessage(it) }
        )
    }
}

@Composable
private fun LaundryKpiBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BrandBlueBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, color = BrandMutedText, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, maxLines = 1)
        }
    }
}
