package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.FixedAssetEntity
import com.example.data.local.TreasuryVoucherEntity
import com.example.data.repository.AbotalalRepository
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.ExportImportHelper
import com.example.util.PrintHelper
import com.example.util.ShareHelper
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * شاشة سندات القبض والصرف المتكاملة
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VouchersScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val vouchers by viewModel.vouchers.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val activeUser by viewModel.activeUser.collectAsState()
    val context = LocalContext.current

    val canDelete = activeUser == null || activeUser?.isSuperAdmin == true || activeUser?.permDeleteRecords == true

    var filterType by remember { mutableStateOf("ALL") } // ALL, RECEIPT_ALL, PAYMENT
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var initialVoucherType by remember { mutableStateOf("RECEIPT") }

    val treasuryVouchers = remember(vouchers) {
        vouchers.filter { it.type == "RECEIPT" || it.type == "DEBT_PAYMENT" || it.type == "PAYMENT" }
    }
    val filtered = remember(treasuryVouchers, filterType, searchQuery) {
        treasuryVouchers.filter { v ->
            val matchType = when (filterType) {
                "RECEIPT_ALL" -> v.type == "RECEIPT" || v.type == "DEBT_PAYMENT"
                "PAYMENT" -> v.type == "PAYMENT"
                else -> true
            }
            val q = searchQuery.trim()
            val matchQ = q.isBlank() ||
                v.voucherNumber.contains(q, ignoreCase = true) ||
                v.partyName.contains(q, ignoreCase = true) ||
                v.category.contains(q, ignoreCase = true) ||
                v.notes.contains(q, ignoreCase = true)
            matchType && matchQ
        }
    }

    val totalReceipts = remember(treasuryVouchers) {
        AbotalalRepository.round2(
            treasuryVouchers.filter { it.type == "RECEIPT" || it.type == "DEBT_PAYMENT" }.sumOf { it.amount }
        )
    }
    val totalPayments = remember(treasuryVouchers) {
        AbotalalRepository.round2(treasuryVouchers.filter { it.type == "PAYMENT" }.sumOf { it.amount })
    }
    val netMovement = remember(totalReceipts, totalPayments) { AbotalalRepository.round2(totalReceipts - totalPayments) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "سندات القبض والصرف",
            subtitle = "إدارة المقبوضات والمدفوعات وربطها بالعملاء والموردين",
            icon = Icons.Default.Payments,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ModuleKpiTile("إجمالي القبض", "${AbotalalRepository.formatMoney(totalReceipts)} ${settings.currency}", StatusCompletedGreen, Modifier.weight(1f))
                ModuleKpiTile("إجمالي الصرف", "${AbotalalRepository.formatMoney(totalPayments)} ${settings.currency}", BrandRedPrimary, Modifier.weight(1f))
                ModuleKpiTile("صافي الحركة", "${AbotalalRepository.formatMoney(netMovement)} ${settings.currency}", if (netMovement >= 0) BrandBlueDark else BrandRedPrimary, Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlossyActionButton(
                    text = "+ سند قبض",
                    icon = Icons.Default.AddCircle,
                    onClick = {
                        initialVoucherType = "RECEIPT"
                        showAddDialog = true
                    },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f).testTag("add_receipt_voucher_btn")
                )
                GlossyActionButton(
                    text = "+ سند صرف",
                    icon = Icons.Default.RemoveCircle,
                    isRed = true,
                    onClick = {
                        initialVoucherType = "PAYMENT"
                        showAddDialog = true
                    },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f).testTag("add_payment_voucher_btn")
                )
                GlossyActionButton(
                    text = "طباعة السجل",
                    icon = Icons.Default.Print,
                    onClick = {
                        PrintHelper.printCustomReportTable(
                            context = context,
                            settings = settings,
                            title = "سجل سندات القبض والصرف",
                            subtitle = "تقرير حركة السندات المالية",
                            headers = listOf("رقم السند", "النوع", "التاريخ", "الجهة", "البيان", "الطريقة", "المبلغ"),
                            rows = filtered.map { v ->
                                listOf(
                                    v.voucherNumber,
                                    when (v.type) {
                                        "RECEIPT" -> "سند قبض"
                                        "DEBT_PAYMENT" -> "سداد ذمة"
                                        else -> "سند صرف"
                                    },
                                    v.voucherDate,
                                    v.partyName,
                                    v.category,
                                    ShareHelper.paymentLabel(v.paymentMethod, v.walletName, v.walletNoticeNumber),
                                    AbotalalRepository.formatMoney(v.amount)
                                )
                            },
                            summaryHtml = "<div>إجمالي القبض: <b>${AbotalalRepository.formatMoney(totalReceipts)}</b> | إجمالي الصرف: <b>${AbotalalRepository.formatMoney(totalPayments)}</b></div><div class='grand'>صافي الحركة: ${AbotalalRepository.formatMoney(netMovement)} ${settings.currency}</div>"
                        )
                    },
                    verticalLayout = false,
                    modifier = Modifier.weight(0.95f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "الكل", "RECEIPT_ALL" to "سندات القبض", "PAYMENT" to "سندات الصرف").forEach { (key, label) ->
                    val chosen = filterType == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (chosen) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                            .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(10.dp))
                            .clickable { filterType = key }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (chosen) Color.White else BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            AbotalalInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "ابحث برقم السند أو اسم العميل / المورد أو البيان ...",
                leadingIcon = Icons.Default.Search
            )

            AbotalalTabCard(
                tabTitle = "سجل سندات القبض والصرف (${NumberFormat.getIntegerInstance(Locale.US).format(filtered.size)})",
                tabIcon = Icons.Default.ReceiptLong,
                modifier = Modifier.weight(1f)
            ) {
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("لا توجد سندات قبض أو صرف مسجلة بعد", color = BrandMutedText, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { v ->
                            val isReceipt = v.type == "RECEIPT" || v.type == "DEBT_PAYMENT"
                            val typeLabel = when (v.type) {
                                "RECEIPT" -> "سند قبض"
                                "DEBT_PAYMENT" -> "سداد ذمة"
                                else -> "سند صرف"
                            }
                            val badgeColor = if (isReceipt) StatusCompletedGreen else BrandRedPrimary
                            val partyLabel = when (v.partyType) {
                                "CUSTOMER" -> "عميل"
                                "SUPPLIER" -> "مورد"
                                else -> "جهة"
                            }
                            Card(
                                shape = RoundedCornerShape(11.dp),
                                colors = CardDefaults.cardColors(containerColor = BrandSurfaceSoft),
                                border = BorderStroke(1.dp, BrandBlueBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(v.voucherNumber, fontWeight = FontWeight.ExtraBold, color = BrandBlueDark, fontSize = 13.5.sp)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(badgeColor.copy(alpha = 0.14f))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(typeLabel, color = badgeColor, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                                            }
                                        }
                                        Text(
                                            text = "${AbotalalRepository.formatMoney(v.amount)} ${settings.currency}",
                                            color = badgeColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    }

                                    Text(
                                        text = "$partyLabel: ${v.partyName.ifBlank { "نقدي / عام" }} • ${v.category.ifBlank { typeLabel }}",
                                        color = BrandNavyText,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${v.voucherDate} • ${ShareHelper.paymentLabel(v.paymentMethod, v.walletName, v.walletNoticeNumber)}",
                                            color = BrandMutedText,
                                            fontSize = 11.sp,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(onClick = { PrintHelper.printTreasuryVoucher(context, settings, v) }) {
                                                Icon(Icons.Default.Print, contentDescription = "طباعة", tint = BrandBluePrimary)
                                            }
                                            IconButton(onClick = {
                                                val msg = buildString {
                                                    appendLine("*${settings.companyName}*")
                                                    appendLine("$typeLabel رقم: ${v.voucherNumber}")
                                                    appendLine("التاريخ: ${v.voucherDate}")
                                                    appendLine("$partyLabel: ${v.partyName}")
                                                    if (v.category.isNotBlank()) appendLine("البيان: ${v.category}")
                                                    appendLine("طريقة الدفع: ${ShareHelper.paymentLabel(v.paymentMethod, v.walletName, v.walletNoticeNumber)}")
                                                    append("المبلغ: ${AbotalalRepository.formatMoney(v.amount)} ${settings.currency}")
                                                }
                                                ShareHelper.sendViaWhatsApp(context, "", msg)
                                            }) {
                                                Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = StatusCompletedGreen)
                                            }
                                            if (canDelete) {
                                                IconButton(onClick = { viewModel.deleteVoucher(v) }) {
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

    if (showAddDialog) {
        AddVoucherDialog(
            initialType = initialVoucherType,
            customers = customers,
            suppliers = suppliers,
            wallets = wallets,
            currency = settings.currency,
            onDismiss = { showAddDialog = false },
            onSave = { type, amount, date, partyType, partyId, partyName, category, payMethod, wName, wNotice, ref, notes ->
                viewModel.addVoucher(
                    type = type,
                    amount = amount,
                    date = date,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName,
                    category = category,
                    paymentMethod = payMethod,
                    walletName = wName,
                    walletNoticeNumber = wNotice,
                    referenceNumber = ref,
                    notes = notes
                )
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddVoucherDialog(
    initialType: String,
    customers: List<com.example.data.local.CustomerEntity>,
    suppliers: List<com.example.data.local.SupplierEntity>,
    wallets: List<com.example.data.local.ElectronicWalletEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (
        type: String,
        amount: Double,
        date: String,
        partyType: String,
        partyId: Long,
        partyName: String,
        category: String,
        paymentMethod: String,
        walletName: String,
        walletNoticeNumber: String,
        referenceNumber: String,
        notes: String
    ) -> Unit
) {
    var voucherType by remember { mutableStateOf(initialType) }
    var partyType by remember { mutableStateOf(if (initialType == "RECEIPT") "CUSTOMER" else "SUPPLIER") }
    var selectedCustomerId by remember { mutableLongStateOf(0L) }
    var selectedSupplierId by remember { mutableLongStateOf(0L) }
    var customPartyName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var categoryText by remember { mutableStateOf(if (initialType == "RECEIPT") "دفعة مستلمة" else "دفعة مسددة") }
    var voucherDate by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var paymentMethod by remember { mutableStateOf("CASH") }
    var selectedWalletName by remember { mutableStateOf("") }
    var walletNoticeNumber by remember { mutableStateOf("") }
    var referenceNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val enabledWallets = remember(wallets) { wallets.filter { it.isEnabled } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, BrandBlueBorder)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (voucherType == "PAYMENT") RedGradientBrush else BlueHorizontalBrush)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (voucherType == "RECEIPT") "إنشاء سند قبض مالي" else "إنشاء سند صرف مالي",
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("RECEIPT" to "سند قبض (وارد)", "PAYMENT" to "سند صرف (صادر)").forEach { (code, lbl) ->
                            val chosen = voucherType == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            chosen && code == "PAYMENT" -> RedGradientBrush
                                            chosen -> BlueHorizontalBrush
                                            else -> androidx.compose.ui.graphics.SolidColor(BrandSurfaceSoft)
                                        }
                                    )
                                    .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        voucherType = code
                                        partyType = if (code == "RECEIPT") "CUSTOMER" else "SUPPLIER"
                                        categoryText = if (code == "RECEIPT") "دفعة مستلمة" else "دفعة مسددة"
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (chosen) Color.White else BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    Text("ربط السند بجهة:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandBlueDark)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CUSTOMER" to "عميل", "SUPPLIER" to "مورد", "OTHER" to "أخرى / موظف").forEach { (code, lbl) ->
                            val chosen = partyType == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (chosen) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(BrandSurfaceSoft))
                                    .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(9.dp))
                                    .clickable { partyType = code }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (chosen) Color.White else BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    }

                    when (partyType) {
                        "CUSTOMER" -> {
                            val selectedCust = customers.firstOrNull { it.id == selectedCustomerId }
                            AbotalalDropdownSelector(
                                selectedLabel = selectedCust?.name ?: "",
                                placeholder = "اختر العميل (أو اكتب الاسم أدناه) ...",
                                options = customers.map { "${it.name}${if (it.roomNumber.isNotBlank()) " (غرفة ${it.roomNumber})" else ""}" },
                                onSelect = { idx, _ ->
                                    selectedCustomerId = customers[idx].id
                                    customPartyName = customers[idx].name
                                }
                            )
                            AbotalalInputField(
                                value = customPartyName,
                                onValueChange = {
                                    customPartyName = it
                                    if (customers.none { c -> c.id == selectedCustomerId && c.name == it }) {
                                        selectedCustomerId = 0L
                                    }
                                },
                                placeholder = "اسم العميل / الدافع",
                                leadingIcon = Icons.Default.Person
                            )
                        }
                        "SUPPLIER" -> {
                            val selectedSup = suppliers.firstOrNull { it.id == selectedSupplierId }
                            AbotalalDropdownSelector(
                                selectedLabel = selectedSup?.name ?: "",
                                placeholder = "اختر المورد (أو اكتب الاسم أدناه) ...",
                                options = suppliers.map { it.name },
                                onSelect = { idx, _ ->
                                    selectedSupplierId = suppliers[idx].id
                                    customPartyName = suppliers[idx].name
                                }
                            )
                            AbotalalInputField(
                                value = customPartyName,
                                onValueChange = {
                                    customPartyName = it
                                    if (suppliers.none { s -> s.id == selectedSupplierId && s.name == it }) {
                                        selectedSupplierId = 0L
                                    }
                                },
                                placeholder = "اسم المورد / المستلم",
                                leadingIcon = Icons.Default.LocalShipping
                            )
                        }
                        else -> {
                            AbotalalInputField(
                                value = customPartyName,
                                onValueChange = { customPartyName = it },
                                placeholder = "اسم الجهة أو الموظف",
                                leadingIcon = Icons.Default.Badge
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AbotalalInputField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            placeholder = "المبلغ ($currency) *",
                            keyboardType = KeyboardType.Decimal,
                            leadingIcon = Icons.Default.AttachMoney,
                            modifier = Modifier.weight(1f)
                        )
                        AbotalalInputField(
                            value = voucherDate,
                            onValueChange = {},
                            placeholder = "التاريخ",
                            leadingIcon = Icons.Default.CalendarMonth,
                            readOnly = true,
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AbotalalInputField(
                        value = categoryText,
                        onValueChange = { categoryText = it },
                        placeholder = "البيان / الغرض من السند",
                        leadingIcon = Icons.Default.Description
                    )

                    Text("طريقة الدفع:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandBlueDark)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("CASH" to "نقدي (الصندوق)", "WALLET" to "محفظة إلكترونية").forEach { (code, lbl) ->
                            val chosen = paymentMethod == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (chosen) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(BrandSurfaceSoft))
                                    .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(9.dp))
                                    .clickable { paymentMethod = code }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (chosen) Color.White else BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    }

                    if (paymentMethod == "WALLET") {
                        AbotalalDropdownSelector(
                            selectedLabel = selectedWalletName,
                            placeholder = "اختر المحفظة الإلكترونية ...",
                            options = enabledWallets.map { it.name },
                            onSelect = { idx, _ -> selectedWalletName = enabledWallets[idx].name }
                        )
                        AbotalalInputField(
                            value = walletNoticeNumber,
                            onValueChange = { walletNoticeNumber = it },
                            placeholder = "رقم إشعار الحوالة / المرجع",
                            leadingIcon = Icons.Default.ConfirmationNumber
                        )
                    }

                    AbotalalInputField(
                        value = referenceNumber,
                        onValueChange = { referenceNumber = it },
                        placeholder = "رقم مرجعي إضافي (اختياري)",
                        leadingIcon = Icons.Default.Tag
                    )
                    AbotalalInputField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = "ملاحظات السند",
                        leadingIcon = Icons.Default.EditNote
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlossyActionButton(
                        text = "حفظ وترحيل السند",
                        icon = Icons.Default.Save,
                        isRed = true,
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            val pId = when (partyType) {
                                "CUSTOMER" -> selectedCustomerId
                                "SUPPLIER" -> selectedSupplierId
                                else -> 0L
                            }
                            onSave(
                                voucherType,
                                amt,
                                voucherDate,
                                partyType,
                                pId,
                                customPartyName.ifBlank { "جهة عامة" },
                                categoryText.ifBlank { if (voucherType == "RECEIPT") "سند قبض" else "سند صرف" },
                                paymentMethod,
                                selectedWalletName,
                                walletNoticeNumber,
                                referenceNumber,
                                notes
                            )
                        },
                        verticalLayout = false,
                        modifier = Modifier.weight(1.3f).testTag("save_voucher_btn")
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

    if (showDatePicker) {
        val dateState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    if (millis != null) {
                        voucherDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
        ) { DatePicker(state = dateState) }
    }
}

/**
 * شاشة الأصول الثابتة المتكاملة (الأصول + الإهلاك + القيمة الدفترية + الطباعة والتصدير)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetsScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val assets by viewModel.fixedAssets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val activeUser by viewModel.activeUser.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val canDelete = activeUser == null || activeUser?.isSuperAdmin == true || activeUser?.permDeleteRecords == true

    var searchQuery by remember { mutableStateOf("") }
    var filterCategory by remember { mutableStateOf("ALL") }
    var editingAsset by remember { mutableStateOf<FixedAssetEntity?>(null) }
    var showAssetDialog by remember { mutableStateOf(false) }
    var depTargetAsset by remember { mutableStateOf<FixedAssetEntity?>(null) }

    val categories = listOf("ALL", "عقارات وأراضي", "أجهزة ومعدات", "سيارات ونقل", "أثاث وتجهيزات", "أنظمة وبرمجيات")
    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val filteredAssets = remember(assets, searchQuery, filterCategory) {
        assets.filter { a ->
            val matchCat = filterCategory == "ALL" || a.category == filterCategory
            val q = searchQuery.trim()
            val matchQ = q.isBlank() ||
                a.name.contains(q, ignoreCase = true) ||
                a.assetCode.contains(q, ignoreCase = true) ||
                a.location.contains(q, ignoreCase = true) ||
                a.custodianName.contains(q, ignoreCase = true)
            matchCat && matchQ
        }
    }

    val totalCost = remember(filteredAssets) { AbotalalRepository.round2(filteredAssets.sumOf { it.purchaseCost }) }
    val totalBook = remember(filteredAssets) { AbotalalRepository.round2(filteredAssets.sumOf { it.bookValue }) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = ExportImportHelper.reportTableToCsv(
                title = "${settings.companyName} - سجل الأصول الثابتة",
                headers = listOf("الرمز", "اسم الأصل", "الفئة", "تاريخ الشراء", "التكلفة", "مجمع الإهلاك", "القيمة الدفترية", "نسبة الإهلاك %", "الحالة", "الموقع", "المسؤول"),
                rows = filteredAssets.map { a ->
                    listOf(
                        a.assetCode, a.name, a.category, a.purchaseDate,
                        AbotalalRepository.formatMoney(a.purchaseCost),
                        AbotalalRepository.formatMoney(a.accumulatedDepreciation),
                        AbotalalRepository.formatMoney(a.bookValue),
                        AbotalalRepository.formatQty(a.annualDepreciationRate),
                        when (a.status) {
                            "MAINTENANCE" -> "تحت الصيانة"
                            "DISPOSED" -> "مستبعد"
                            else -> "نشط"
                        },
                        a.location, a.custodianName
                    )
                },
                totalsRow = listOf("الإجمالي", "", "", "", AbotalalRepository.formatMoney(totalCost), "", AbotalalRepository.formatMoney(totalBook), "", "", "", "")
            )
            ExportImportHelper.writeUriText(context, uri, csv)
                .onSuccess { viewModel.showMessage("تم تصدير سجل الأصول بصيغة CSV بنجاح") }
                .onFailure { viewModel.showMessage("تعذر تصدير سجل الأصول") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "الأصول الثابتة",
            subtitle = "إدارة الأصول والإهلاكات والقيمة الدفترية",
            icon = Icons.Default.BusinessCenter,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ModuleKpiTile("عدد الأصول", intFmt.format(filteredAssets.size), BrandBlueDark, Modifier.weight(0.75f))
                ModuleKpiTile("إجمالي التكلفة", "${AbotalalRepository.formatMoney(totalCost)} ${settings.currency}", BrandBluePrimary, Modifier.weight(1.1f))
                ModuleKpiTile("القيمة الدفترية", "${AbotalalRepository.formatMoney(totalBook)} ${settings.currency}", StatusCompletedGreen, Modifier.weight(1.15f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlossyActionButton(
                    text = "+ إضافة أصل",
                    icon = Icons.Default.AddBusiness,
                    isRed = true,
                    onClick = {
                        scope.launch {
                            val code = viewModel.nextAssetCode()
                            editingAsset = FixedAssetEntity(
                                assetCode = code,
                                name = "",
                                purchaseDate = AbotalalRepository.todayFormatted()
                            )
                            showAssetDialog = true
                        }
                    },
                    verticalLayout = false,
                    modifier = Modifier.weight(1.1f).testTag("add_asset_btn")
                )
                GlossyActionButton(
                    text = "طباعة PDF",
                    icon = Icons.Default.Print,
                    onClick = { PrintHelper.printAssetsReport(context, settings, filteredAssets) },
                    verticalLayout = false,
                    modifier = Modifier.weight(0.95f)
                )
                GlossyActionButton(
                    text = "تصدير CSV",
                    icon = Icons.Default.TableChart,
                    onClick = { csvLauncher.launch("Abotalal_Assets_${System.currentTimeMillis() % 10000}.csv") },
                    verticalLayout = false,
                    modifier = Modifier.weight(0.95f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    val chosen = filterCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (chosen) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                            .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(50))
                            .clickable { filterCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (cat == "ALL") "الكل" else cat,
                            color = if (chosen) Color.White else BrandNavyText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            AbotalalInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "ابحث باسم الأصل أو الرمز أو الموقع أو المسؤول ...",
                leadingIcon = Icons.Default.Search
            )

            AbotalalTabCard(
                tabTitle = "سجل الأصول الثابتة",
                tabIcon = Icons.Default.Domain,
                modifier = Modifier.weight(1f)
            ) {
                if (filteredAssets.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("لا توجد أصول ثابتة مسجلة بعد", color = BrandMutedText, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredAssets, key = { it.id }) { a ->
                            val statusLabel = when (a.status) {
                                "MAINTENANCE" -> "تحت الصيانة"
                                "DISPOSED" -> "مستبعد"
                                else -> "نشط"
                            }
                            val statusColor = when (a.status) {
                                "MAINTENANCE" -> StatusPendingOrange
                                "DISPOSED" -> BrandRedPrimary
                                else -> StatusCompletedGreen
                            }
                            Card(
                                shape = RoundedCornerShape(11.dp),
                                colors = CardDefaults.cardColors(containerColor = BrandSurfaceSoft),
                                border = BorderStroke(1.dp, BrandBlueBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${a.assetCode} • ${a.name}", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 13.5.sp)
                                            Text("${a.category} • شراء: ${a.purchaseDate}", color = BrandMutedText, fontSize = 11.sp)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(statusColor.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(statusLabel, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White)
                                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        AssetMetricColumn("التكلفة", AbotalalRepository.formatMoney(a.purchaseCost), BrandBlueDark)
                                        AssetMetricColumn("مجمع الإهلاك", AbotalalRepository.formatMoney(a.accumulatedDepreciation), BrandRedPrimary)
                                        AssetMetricColumn("القيمة الدفترية", AbotalalRepository.formatMoney(a.bookValue), StatusCompletedGreen)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val details = listOfNotNull(
                                            a.location.takeIf { it.isNotBlank() }?.let { "الموقع: $it" },
                                            a.custodianName.takeIf { it.isNotBlank() }?.let { "بعهدة: $it" },
                                            "إهلاك سنوي ${AbotalalRepository.formatQty(a.annualDepreciationRate)}%"
                                        ).joinToString(" • ")
                                        Text(
                                            text = details,
                                            color = BrandMutedText,
                                            fontSize = 10.5.sp,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(onClick = { depTargetAsset = a }) {
                                                Text("قسط إهلاك", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = BrandBluePrimary)
                                            }
                                            IconButton(onClick = {
                                                editingAsset = a
                                                showAssetDialog = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BrandBlueDark)
                                            }
                                            if (canDelete) {
                                                IconButton(onClick = { viewModel.deleteFixedAsset(a) }) {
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

    if (showAssetDialog && editingAsset != null) {
        AssetEditorDialog(
            initialAsset = editingAsset!!,
            currency = settings.currency,
            onDismiss = { showAssetDialog = false },
            onSave = { saved ->
                viewModel.saveFixedAsset(saved) {
                    showAssetDialog = false
                }
            }
        )
    }

    if (depTargetAsset != null) {
        AssetDepreciationDialog(
            asset = depTargetAsset!!,
            currency = settings.currency,
            onDismiss = { depTargetAsset = null },
            onConfirm = { amount, date, notes ->
                viewModel.recordAssetDepreciation(depTargetAsset!!, amount, date, notes)
                depTargetAsset = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetEditorDialog(
    initialAsset: FixedAssetEntity,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (FixedAssetEntity) -> Unit
) {
    var draft by remember(initialAsset) { mutableStateOf(initialAsset) }
    var costText by remember(initialAsset) {
        mutableStateOf(if (initialAsset.purchaseCost > 0.0) initialAsset.purchaseCost.toString() else "")
    }
    var rateText by remember(initialAsset) {
        mutableStateOf(initialAsset.annualDepreciationRate.toString())
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val categories = listOf("عقارات وأراضي", "أجهزة ومعدات", "سيارات ونقل", "أثاث وتجهيزات", "أنظمة وبرمجيات")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, BrandBlueBorder)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BlueHorizontalBrush)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialAsset.id == 0L) "إضافة أصل ثابت جديد" else "تعديل بيانات الأصل الثابت",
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AbotalalInputField(
                            value = draft.assetCode,
                            onValueChange = { draft = draft.copy(assetCode = it) },
                            placeholder = "رمز الأصل",
                            leadingIcon = Icons.Default.Tag,
                            modifier = Modifier.weight(0.85f)
                        )
                        AbotalalInputField(
                            value = draft.purchaseDate,
                            onValueChange = {},
                            placeholder = "تاريخ الشراء",
                            leadingIcon = Icons.Default.CalendarMonth,
                            readOnly = true,
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1.15f)
                        )
                    }

                    AbotalalInputField(
                        value = draft.name,
                        onValueChange = { draft = draft.copy(name = it) },
                        placeholder = "اسم الأصل الثابت (مثال: سيارة توصيل، جهاز كاشير) *",
                        leadingIcon = Icons.Default.BusinessCenter
                    )

                    AbotalalDropdownSelector(
                        selectedLabel = draft.category,
                        placeholder = "اختر فئة الأصل ...",
                        options = categories,
                        onSelect = { _, opt -> draft = draft.copy(category = opt) }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AbotalalInputField(
                            value = costText,
                            onValueChange = { costText = it },
                            placeholder = "التكلفة ($currency) *",
                            keyboardType = KeyboardType.Decimal,
                            leadingIcon = Icons.Default.AttachMoney,
                            modifier = Modifier.weight(1.15f)
                        )
                        AbotalalInputField(
                            value = rateText,
                            onValueChange = { rateText = it },
                            placeholder = "الإهلاك السنوي %",
                            keyboardType = KeyboardType.Decimal,
                            trailingText = "%",
                            modifier = Modifier.weight(0.85f)
                        )
                    }

                    if (initialAsset.id == 0L) {
                        Text("مصدر التمويل المحاسبي:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandBlueDark)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("CASH" to "الصندوق (1001)", "CAPITAL" to "رأس المال (3001)", "CREDIT" to "آجل / الموردين (2001)").forEach { (code, lbl) ->
                                val chosen = draft.fundingSource == code
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (chosen) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(BrandSurfaceSoft))
                                        .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(9.dp))
                                        .clickable { draft = draft.copy(fundingSource = code) }
                                        .padding(vertical = 7.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, color = if (chosen) Color.White else BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }

                    Text("حالة الأصل:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandBlueDark)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ACTIVE" to "نشط بالخدمة", "MAINTENANCE" to "تحت الصيانة", "DISPOSED" to "مستبعد").forEach { (code, lbl) ->
                            val chosen = draft.status == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (chosen) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(BrandSurfaceSoft))
                                    .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(9.dp))
                                    .clickable { draft = draft.copy(status = code) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (chosen) Color.White else BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AbotalalInputField(
                            value = draft.location,
                            onValueChange = { draft = draft.copy(location = it) },
                            placeholder = "الموقع / الفرع",
                            leadingIcon = Icons.Default.LocationOn,
                            modifier = Modifier.weight(1f)
                        )
                        AbotalalInputField(
                            value = draft.custodianName,
                            onValueChange = { draft = draft.copy(custodianName = it) },
                            placeholder = "المسؤول / العهدة",
                            leadingIcon = Icons.Default.Person,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AbotalalInputField(
                        value = draft.notes,
                        onValueChange = { draft = draft.copy(notes = it) },
                        placeholder = "ملاحظات أو مواصفات الأصل (اختياري)",
                        leadingIcon = Icons.Default.EditNote
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlossyActionButton(
                        text = "حفظ الأصل الثابت",
                        icon = Icons.Default.Save,
                        isRed = true,
                        onClick = {
                            val cost = costText.toDoubleOrNull() ?: 0.0
                            val rate = (rateText.toDoubleOrNull() ?: 10.0).coerceAtLeast(0.0)
                            onSave(draft.copy(purchaseCost = cost, annualDepreciationRate = rate))
                        },
                        verticalLayout = false,
                        modifier = Modifier.weight(1.3f).testTag("save_asset_btn")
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

    if (showDatePicker) {
        val dateState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    if (millis != null) {
                        draft = draft.copy(purchaseDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis)))
                    }
                    showDatePicker = false
                }) { Text("موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
        ) { DatePicker(state = dateState) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetDepreciationDialog(
    asset: FixedAssetEntity,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, String) -> Unit
) {
    val annualSuggested = remember(asset) {
        AbotalalRepository.round2(asset.purchaseCost * asset.annualDepreciationRate / 100.0)
            .coerceAtMost(asset.bookValue)
    }
    val monthlySuggested = remember(asset) {
        AbotalalRepository.round2((asset.purchaseCost * asset.annualDepreciationRate / 100.0) / 12.0)
            .coerceAtMost(asset.bookValue)
    }

    var amountText by remember(asset) { mutableStateOf(annualSuggested.toString()) }
    var dateText by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var notes by remember { mutableStateOf("قسط إهلاك دوري") }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text("احتساب قسط إهلاك: ${asset.name}", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 15.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "القيمة الدفترية المتاحة للإهلاك: ${AbotalalRepository.formatMoney(asset.bookValue)} $currency",
                    color = BrandNavyText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { amountText = monthlySuggested.toString() },
                        modifier = Modifier.weight(1f)
                    ) { Text("شهري (${AbotalalRepository.formatMoney(monthlySuggested)})", fontSize = 10.5.sp, maxLines = 1) }
                    OutlinedButton(
                        onClick = { amountText = annualSuggested.toString() },
                        modifier = Modifier.weight(1f)
                    ) { Text("سنوي (${AbotalalRepository.formatMoney(annualSuggested)})", fontSize = 10.5.sp, maxLines = 1) }
                }
                AbotalalInputField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    placeholder = "قيمة قسط الإهلاك ($currency)",
                    keyboardType = KeyboardType.Decimal,
                    leadingIcon = Icons.Default.TrendingDown
                )
                AbotalalInputField(
                    value = dateText,
                    onValueChange = {},
                    placeholder = "تاريخ القيد",
                    readOnly = true,
                    onClick = { showDatePicker = true },
                    leadingIcon = Icons.Default.CalendarMonth
                )
                AbotalalInputField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "البيان / الملاحظات",
                    leadingIcon = Icons.Default.EditNote
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                onConfirm(amt, dateText, notes)
            }) { Text("ترحيل القيد") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )

    if (showDatePicker) {
        val dateState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    if (millis != null) {
                        dateText = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
        ) { DatePicker(state = dateState) }
    }
}

@Composable
private fun ModuleKpiTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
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
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(label, color = BrandMutedText, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun AssetMetricColumn(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = BrandMutedText, fontSize = 10.sp)
        Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
    }
}
