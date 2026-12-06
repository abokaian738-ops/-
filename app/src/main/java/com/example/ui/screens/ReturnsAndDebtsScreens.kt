package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.*
import com.example.data.repository.AbotalalRepository
import com.example.data.repository.CustomerDebtSummary
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.PrintHelper
import kotlinx.coroutines.launch

private data class ReturnDraftRow(
    val productId: Long = 0,
    val productName: String = "",
    val qtyText: String = "1",
    val priceText: String = "0.00"
) {
    val lineTotal: Double
        get() = AbotalalRepository.round2((qtyText.toDoubleOrNull() ?: 0.0) * (priceText.toDoubleOrNull() ?: 0.0))
}

@Composable
fun ReturnsScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val products by viewModel.products.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val returns by viewModel.returnInvoices.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0: مرتجع جديد, 1: سجل المرتجعات
    var returnType by remember { mutableStateOf("SALE_RETURN") } // SALE_RETURN, PURCHASE_RETURN
    var returnNumber by remember { mutableStateOf("SR-00001") }
    var returnDate by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var partyId by remember { mutableLongStateOf(0L) }
    var partyName by remember { mutableStateOf("") }
    var originalInvoiceId by remember { mutableLongStateOf(0L) }
    var originalInvoiceNumber by remember { mutableStateOf("") }
    var refundMethod by remember { mutableStateOf("CASH") } // CASH, CREDIT_ADJUST, WALLET
    var selectedWalletName by remember { mutableStateOf("") }
    var noticeNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf(listOf(ReturnDraftRow())) }

    LaunchedEffect(returnType) {
        returnNumber = viewModel.nextReturnNumber(returnType)
    }

    val totalAmount = remember(rows) { AbotalalRepository.round2(rows.sumOf { it.lineTotal }) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "قسم المرتجعات",
            subtitle = "مرتجع المبيعات والمشتريات المتزامن مع المخزون والحسابات",
            icon = Icons.AutoMirrored.Filled.AssignmentReturn,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("مرتجع جديد", "سجل المرتجعات (${returns.size})").forEachIndexed { idx, label ->
                        val active = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                                .clickable { activeTab = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (active) Color.White else BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            if (activeTab == 0) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbotalalTabCard(tabTitle = "نوع المرتجع والمرجع", tabIcon = Icons.Default.SwapHoriz) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                FilterChip(
                                    selected = returnType == "SALE_RETURN",
                                    onClick = {
                                        returnType = "SALE_RETURN"
                                        partyId = 0L; partyName = ""; originalInvoiceId = 0L; originalInvoiceNumber = ""
                                    },
                                    label = { Text("مرتجع مبيعات (إرجاع للمخزون)", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = returnType == "PURCHASE_RETURN",
                                    onClick = {
                                        returnType = "PURCHASE_RETURN"
                                        partyId = 0L; partyName = ""; originalInvoiceId = 0L; originalInvoiceNumber = ""
                                    },
                                    label = { Text("مرتجع مشتريات (إرجاع للمورد)", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AbotalalInputField(returnNumber, { returnNumber = it }, "رقم المرتجع", modifier = Modifier.weight(1f))
                                AbotalalInputField(returnDate, { returnDate = it }, "التاريخ", modifier = Modifier.weight(1f))
                            }

                            if (returnType == "SALE_RETURN") {
                                AbotalalDropdownSelector(
                                    selectedLabel = originalInvoiceNumber,
                                    placeholder = "تحميل من فاتورة مبيعات (اختياري) ...",
                                    options = sales.map { "${it.invoiceNumber} - ${it.customerName} (${AbotalalRepository.formatMoney(it.totalAmount)})" },
                                    onSelect = { idx, _ ->
                                        val s = sales[idx]
                                        originalInvoiceId = s.id
                                        originalInvoiceNumber = s.invoiceNumber
                                        partyId = s.customerId
                                        partyName = s.customerName
                                        scope.launch {
                                            viewModel.getSaleWithItems(s.id)?.second?.let { items ->
                                                rows = items.map {
                                                    ReturnDraftRow(it.productId, it.productName, AbotalalRepository.formatQty(it.quantity), AbotalalRepository.formatMoney(it.unitPrice).replace(",", ""))
                                                }.ifEmpty { listOf(ReturnDraftRow()) }
                                            }
                                        }
                                    }
                                )
                                AbotalalDropdownSelector(
                                    selectedLabel = partyName,
                                    placeholder = "اختر العميل ...",
                                    options = listOf("عميل نقدي") + customers.map { it.name },
                                    onSelect = { idx, name ->
                                        if (idx == 0) { partyId = 0L; partyName = "عميل نقدي" }
                                        else { partyId = customers[idx - 1].id; partyName = name }
                                    }
                                )
                            } else {
                                AbotalalDropdownSelector(
                                    selectedLabel = originalInvoiceNumber,
                                    placeholder = "تحميل من فاتورة مشتريات (اختياري) ...",
                                    options = purchases.map { "${it.invoiceNumber} - ${it.supplierName} (${AbotalalRepository.formatMoney(it.totalAmount)})" },
                                    onSelect = { idx, _ ->
                                        val p = purchases[idx]
                                        originalInvoiceId = p.id
                                        originalInvoiceNumber = p.invoiceNumber
                                        partyId = p.supplierId
                                        partyName = p.supplierName
                                        scope.launch {
                                            viewModel.getPurchaseWithItems(p.id)?.second?.let { items ->
                                                rows = items.map {
                                                    ReturnDraftRow(it.productId, it.productName, AbotalalRepository.formatQty(it.quantity), AbotalalRepository.formatMoney(it.purchasePrice).replace(",", ""))
                                                }.ifEmpty { listOf(ReturnDraftRow()) }
                                            }
                                        }
                                    }
                                )
                                AbotalalDropdownSelector(
                                    selectedLabel = partyName,
                                    placeholder = "اختر المورد ...",
                                    options = suppliers.map { it.name },
                                    onSelect = { idx, name ->
                                        partyId = suppliers[idx].id
                                        partyName = name
                                    }
                                )
                            }
                        }
                    }

                    AbotalalTabCard(tabTitle = "طريقة تسوية قيمة المرتجع", tabIcon = Icons.Default.Payments) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    "CASH" to "صرف/قبض نقدي",
                                    "CREDIT_ADJUST" to "خصم من الحساب الآجل",
                                    "WALLET" to "محفظة إلكترونية"
                                ).forEach { (code, lbl) ->
                                    FilterChip(
                                        selected = refundMethod == code,
                                        onClick = { refundMethod = code },
                                        label = { Text(lbl, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (refundMethod == "WALLET") {
                                AbotalalDropdownSelector(
                                    selectedLabel = selectedWalletName,
                                    placeholder = "اختر المحفظة ...",
                                    options = wallets.filter { it.isEnabled }.map { it.name },
                                    onSelect = { _, name -> selectedWalletName = name }
                                )
                                AbotalalInputField(noticeNumber, { noticeNumber = it }, "رقم إشعار المحفظة (اختياري)")
                            }
                        }
                    }

                    AbotalalTabCard(tabTitle = "الأصناف المرتجعة", tabIcon = Icons.Default.Inventory2) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEachIndexed { idx, row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AbotalalDropdownSelector(
                                        selectedLabel = row.productName,
                                        placeholder = "الصنف ...",
                                        options = products.map { it.name },
                                        onSelect = { pIdx, name ->
                                            val prod = products[pIdx]
                                            val copy = rows.toMutableList()
                                            val defaultPrice = if (returnType == "SALE_RETURN") prod.salePrice else prod.purchasePrice
                                            copy[idx] = row.copy(productId = prod.id, productName = name, priceText = AbotalalRepository.formatMoney(defaultPrice).replace(",", ""))
                                            rows = copy
                                        },
                                        modifier = Modifier.weight(1.5f)
                                    )
                                    AbotalalInputField(
                                        value = row.qtyText,
                                        onValueChange = { txt ->
                                            val copy = rows.toMutableList()
                                            copy[idx] = row.copy(qtyText = txt)
                                            rows = copy
                                        },
                                        placeholder = "الكمية",
                                        keyboardType = KeyboardType.Decimal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.65f)
                                    )
                                    AbotalalInputField(
                                        value = row.priceText,
                                        onValueChange = { txt ->
                                            val copy = rows.toMutableList()
                                            copy[idx] = row.copy(priceText = txt)
                                            rows = copy
                                        },
                                        placeholder = "السعر",
                                        keyboardType = KeyboardType.Decimal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.85f)
                                    )
                                    IconButton(
                                        onClick = {
                                            rows = if (rows.size > 1) rows.filterIndexed { i, _ -> i != idx } else listOf(ReturnDraftRow())
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlossyActionButton("إضافة صنف", Icons.Default.Add, onClick = { rows = rows + ReturnDraftRow() }, verticalLayout = false, modifier = Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BlueHorizontalBrush)
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("الإجمالي: ${AbotalalRepository.formatMoney(totalAmount)} ${settings.currency}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                            }
                            AbotalalInputField(notes, { notes = it }, "ملاحظات سبب الإرجاع ...")
                        }
                    }

                    GlossyActionButton(
                        text = "حفظ واعتماد المرتجع وتحديث المخزون والحسابات",
                        icon = Icons.Default.CheckCircle,
                        isRed = true,
                        onClick = {
                            val valid = rows.filter { it.productName.isNotBlank() && (it.qtyText.toDoubleOrNull() ?: 0.0) > 0.0 }
                            if (valid.isEmpty()) {
                                viewModel.showMessage("يرجى اختيار صنف واحد على الأقل")
                                return@GlossyActionButton
                            }
                            val inv = ReturnInvoiceEntity(
                                returnNumber = returnNumber,
                                returnType = returnType,
                                originalInvoiceId = originalInvoiceId,
                                originalInvoiceNumber = originalInvoiceNumber,
                                partyId = partyId,
                                partyName = partyName.ifBlank { if (returnType == "SALE_RETURN") "عميل نقدي" else "مورد عام" },
                                returnDate = returnDate,
                                refundMethod = refundMethod,
                                walletName = selectedWalletName,
                                walletNoticeNumber = noticeNumber,
                                totalAmount = totalAmount,
                                notes = notes
                            )
                            val items = valid.map {
                                ReturnItemEntity(
                                    returnInvoiceId = 0L,
                                    productId = it.productId,
                                    productName = it.productName,
                                    quantity = it.qtyText.toDoubleOrNull() ?: 1.0,
                                    unitPrice = it.priceText.toDoubleOrNull() ?: 0.0,
                                    lineTotal = it.lineTotal
                                )
                            }
                            viewModel.saveReturnInvoice(inv, items) {
                                rows = listOf(ReturnDraftRow())
                                notes = ""
                                scope.launch { returnNumber = viewModel.nextReturnNumber(returnType) }
                                activeTab = 1
                            }
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(returns, key = { it.id }) { ret ->
                        val isSaleRet = ret.returnType == "SALE_RETURN"
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, BrandBlueBorder)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(ret.returnNumber, color = BrandRedPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                        Text(if (isSaleRet) "مرتجع مبيعات" else "مرتجع مشتريات", color = BrandBluePrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                    }
                                    Text("${ret.partyName} • ${ret.returnDate}", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.5.sp)
                                    Text("${AbotalalRepository.formatMoney(ret.totalAmount)} ${settings.currency}", fontWeight = FontWeight.ExtraBold, color = StatusCompletedGreen, fontSize = 13.5.sp)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        viewModel.getReturnWithItems(ret.id)?.let { (inv, items) ->
                                            PrintHelper.printReturnInvoice(context, settings, inv, items)
                                        }
                                    }
                                }) {
                                    Icon(Icons.Default.Print, contentDescription = "طباعة", tint = BrandBluePrimary)
                                }
                                IconButton(onClick = { viewModel.deleteReturnInvoice(ret.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary)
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
            GlossyActionButton("رجوع للرئيسية", Icons.AutoMirrored.Filled.Undo, onClick = onBack, verticalLayout = false, modifier = Modifier.fillMaxWidth(0.55f))
        }
    }
}

@Composable
fun DebtsScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val debts by viewModel.customerDebts.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var onlyOutstanding by remember { mutableStateOf(true) }
    var collectTarget by remember { mutableStateOf<CustomerDebtSummary?>(null) }
    var ledgerTarget by remember { mutableStateOf<CustomerDebtSummary?>(null) }
    var sharePayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filtered = remember(debts, searchQuery, onlyOutstanding) {
        debts.filter { d ->
            val matchOut = !onlyOutstanding || d.remainingDebt > 0.01
            val matchSearch = searchQuery.isBlank() ||
                d.customerName.contains(searchQuery, ignoreCase = true) ||
                d.phone.contains(searchQuery, ignoreCase = true) ||
                d.roomNumber.contains(searchQuery, ignoreCase = true)
            matchOut && matchSearch
        }
    }

    val totalRemaining = remember(debts) { debts.sumOf { it.remainingDebt } }
    val totalCollected = remember(debts) { debts.sumOf { it.totalPaid } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "الديون وذمم العملاء",
            subtitle = "متابعة الفواتير الآجلة والتحصيل وكشوفات الحساب",
            icon = Icons.Default.CreditScore,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("إجمالي الديون المتبقية", fontSize = 11.sp, color = BrandMutedText, fontWeight = FontWeight.Bold)
                        Text("${AbotalalRepository.formatMoney(totalRemaining)} ${settings.currency}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = BrandRedPrimary)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("إجمالي المحصل والمسدد", fontSize = 11.sp, color = BrandMutedText, fontWeight = FontWeight.Bold)
                        Text("${AbotalalRepository.formatMoney(totalCollected)} ${settings.currency}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = StatusCompletedGreen)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AbotalalInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "ابحث باسم العميل أو الهاتف أو الغرفة ...",
                    leadingIcon = Icons.Default.Search,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = onlyOutstanding,
                    onClick = { onlyOutstanding = !onlyOutstanding },
                    label = { Text(if (onlyOutstanding) "عليهم دين" else "الكل", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
            }

            if (filtered.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = StatusCompletedGreen, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("لا توجد ديون معلقة على العملاء", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 16.sp)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.customerName }) { debt ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, if (debt.remainingDebt > 0) BrandRedPrimary.copy(alpha = 0.5f) else StatusCompletedGreen)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(debt.customerName, fontWeight = FontWeight.ExtraBold, color = BrandNavyText, fontSize = 14.5.sp)
                                        Text(
                                            listOfNotNull(
                                                debt.phone.takeIf { it.isNotBlank() },
                                                debt.roomNumber.takeIf { it.isNotBlank() }?.let { "غرفة $it" }
                                            ).joinToString(" | ").ifBlank { "${debt.lines.size} حركة آجل" },
                                            color = BrandMutedText,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("المتبقي", fontSize = 10.sp, color = BrandMutedText)
                                        Text(
                                            "${AbotalalRepository.formatMoney(debt.remainingDebt)} ${settings.currency}",
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (debt.remainingDebt > 0) BrandRedPrimary else StatusCompletedGreen,
                                            fontSize = 15.sp
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (debt.remainingDebt > 0.0) {
                                        GlossyActionButton(
                                            text = "تحصيل / سداد",
                                            icon = Icons.Default.Payments,
                                            isRed = true,
                                            onClick = { collectTarget = debt },
                                            verticalLayout = false,
                                            compactHorizontal = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    GlossyActionButton(
                                        text = "كشف الحساب",
                                        icon = Icons.Default.ListAlt,
                                        onClick = { ledgerTarget = debt },
                                        verticalLayout = false,
                                        compactHorizontal = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { PrintHelper.printCustomerDebtStatement(context, settings, debt) }) {
                                        Icon(Icons.Default.Print, contentDescription = "طباعة", tint = BrandBluePrimary)
                                    }
                                    IconButton(onClick = {
                                        val msg = "مرحباً ${debt.customerName}، إشعار من ${settings.companyName}: إجمالي المبلغ المتبقي في حسابكم هو ${AbotalalRepository.formatMoney(debt.remainingDebt)} ${settings.currency}."
                                        sharePayload = debt.phone to msg
                                    }) {
                                        Icon(Icons.Default.Send, contentDescription = "تذكير", tint = StatusCompletedGreen)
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
            GlossyActionButton("رجوع للرئيسية", Icons.AutoMirrored.Filled.Undo, onClick = onBack, verticalLayout = false, modifier = Modifier.fillMaxWidth(0.55f))
        }
    }

    collectTarget?.let { target ->
        var amountText by remember { mutableStateOf(AbotalalRepository.formatMoney(target.remainingDebt).replace(",", "")) }
        var paymentMethod by remember { mutableStateOf("CASH") }
        var walletName by remember { mutableStateOf("") }
        var noticeNum by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { collectTarget = null },
            containerColor = Color.White,
            title = { Text("تحصيل دين: ${target.customerName}", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الرصيد المتبقي الحالي: ${AbotalalRepository.formatMoney(target.remainingDebt)} ${settings.currency}", fontWeight = FontWeight.Bold, color = BrandRedPrimary)
                    AbotalalInputField(amountText, { amountText = it }, "المبلغ المدفوع *", keyboardType = KeyboardType.Decimal)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = paymentMethod == "CASH", onClick = { paymentMethod = "CASH" }, label = { Text("نقدي") })
                        FilterChip(selected = paymentMethod == "WALLET", onClick = { paymentMethod = "WALLET" }, label = { Text("محفظة إلكترونية") })
                    }
                    if (paymentMethod == "WALLET") {
                        AbotalalDropdownSelector(
                            selectedLabel = walletName,
                            placeholder = "اختر المحفظة ...",
                            options = wallets.filter { it.isEnabled }.map { it.name },
                            onSelect = { _, name -> walletName = name }
                        )
                        AbotalalInputField(noticeNum, { noticeNum = it }, "رقم إشعار المحفظة")
                    }
                    AbotalalInputField(notes, { notes = it }, "ملاحظات السداد (اختياري)")
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCompletedGreen),
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        viewModel.collectCustomerDebt(
                            customerId = target.customerId,
                            customerName = target.customerName,
                            amount = amt,
                            date = AbotalalRepository.todayFormatted(),
                            paymentMethod = paymentMethod,
                            walletName = walletName,
                            walletNoticeNumber = noticeNum,
                            notes = notes
                        )
                        collectTarget = null
                    }
                ) { Text("تأكيد السداد") }
            },
            dismissButton = { TextButton(onClick = { collectTarget = null }) { Text("إلغاء") } }
        )
    }

    ledgerTarget?.let { debt ->
        Dialog(onDismissRequest = { ledgerTarget = null }) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp).heightIn(max = 500.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("كشف ذمة: ${debt.customerName}", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 16.sp)
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(debt.lines) { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(BrandSurfaceSoft).padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${line.refNumber} • ${line.description}", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.sp)
                                    Text(line.date, color = BrandMutedText, fontSize = 10.5.sp)
                                }
                                if (line.debit > 0) {
                                    Text("+${AbotalalRepository.formatMoney(line.debit)}", color = BrandRedPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                } else {
                                    Text("-${AbotalalRepository.formatMoney(line.credit)}", color = StatusCompletedGreen, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlossyActionButton("طباعة PDF", Icons.Default.Print, onClick = { PrintHelper.printCustomerDebtStatement(context, settings, debt) }, verticalLayout = false, modifier = Modifier.weight(1f))
                        TextButton(onClick = { ledgerTarget = null }) { Text("إغلاق") }
                    }
                }
            }
        }
    }

    sharePayload?.let { (phone, msg) ->
        ShareMessageDialog(
            title = "إرسال تذكير بالمديونية",
            initialPhone = phone,
            initialMessage = msg,
            onDismiss = { sharePayload = null },
            onResultMessage = { viewModel.showMessage(it) }
        )
    }
}
