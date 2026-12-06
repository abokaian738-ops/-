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
import com.example.data.local.InventoryAuditEntity
import com.example.data.local.InventoryAuditItemEntity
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

/**
 * شاشة الجرد المخزني المتكاملة (أسبوعي / شهري / مخصص) - شاشة كاملة وليست نموذجاً
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryAuditScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val warehouses by viewModel.warehouses.collectAsState()
    val products by viewModel.products.collectAsState()
    val audits by viewModel.inventoryAudits.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0: جرد جديد, 1: سجل الجرد
    var auditNumber by remember { mutableStateOf("AUD-00001") }
    var periodType by remember { mutableStateOf("WEEKLY") } // WEEKLY, MONTHLY, CUSTOM
    var auditDate by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var selectedWarehouseId by remember { mutableLongStateOf(0L) } // 0 = كل المستودعات
    var applyToStock by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val actualQtyInputs = remember { mutableStateMapOf<Long, String>() }

    LaunchedEffect(Unit) {
        auditNumber = viewModel.nextAuditNumber()
    }

    val targetProducts = remember(products, selectedWarehouseId, searchQuery) {
        products.filter { p ->
            val matchWh = selectedWarehouseId == 0L || p.warehouseId == selectedWarehouseId
            val q = searchQuery.trim()
            val matchSearch = q.isBlank() || p.name.contains(q, ignoreCase = true) || p.barcode.contains(q, ignoreCase = true)
            matchWh && matchSearch
        }
    }

    val allWarehouseProducts = remember(products, selectedWarehouseId) {
        products.filter { selectedWarehouseId == 0L || it.warehouseId == selectedWarehouseId }
    }

    fun getActual(productId: Long, systemQty: Double): Double {
        val raw = actualQtyInputs[productId]
        return if (raw == null) systemQty else (raw.toDoubleOrNull() ?: 0.0)
    }

    val totalVarianceQty = allWarehouseProducts.sumOf { p ->
        AbotalalRepository.round2(getActual(p.id, p.currentQuantity) - p.currentQuantity)
    }
    val totalVarianceValue = allWarehouseProducts.sumOf { p ->
        val diff = getActual(p.id, p.currentQuantity) - p.currentQuantity
        AbotalalRepository.round2(diff * p.purchasePrice)
    }
    val mismatchCount = allWarehouseProducts.count { p ->
        kotlin.math.abs(getActual(p.id, p.currentQuantity) - p.currentQuantity) > 0.001
    }

    fun buildAuditPayload(): Pair<InventoryAuditEntity, List<InventoryAuditItemEntity>> {
        val whName = if (selectedWarehouseId == 0L) {
            "جميع المستودعات"
        } else {
            warehouses.firstOrNull { it.id == selectedWarehouseId }?.name ?: "المستودع الرئيسي"
        }
        val items = allWarehouseProducts.map { p ->
            val actual = getActual(p.id, p.currentQuantity)
            val variance = AbotalalRepository.round2(actual - p.currentQuantity)
            val varVal = AbotalalRepository.round2(variance * p.purchasePrice)
            InventoryAuditItemEntity(
                auditId = 0L,
                productId = p.id,
                productName = p.name,
                systemQty = p.currentQuantity,
                actualQty = actual,
                varianceQty = variance,
                unitCost = p.purchasePrice,
                varianceValue = varVal
            )
        }
        val audit = InventoryAuditEntity(
            auditNumber = auditNumber.ifBlank { "AUD-00001" },
            periodType = periodType,
            warehouseId = if (selectedWarehouseId == 0L) (warehouses.firstOrNull()?.id ?: 1L) else selectedWarehouseId,
            warehouseName = whName,
            auditDate = auditDate,
            totalVarianceQty = AbotalalRepository.round2(totalVarianceQty),
            totalVarianceValue = AbotalalRepository.round2(totalVarianceValue),
            appliedToStock = applyToStock,
            notes = notes.trim()
        )
        return audit to items
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "الجرد المخزني",
            subtitle = "جرد آخر الأسبوع وآخر الشهر ومطابقة الأرصدة",
            icon = Icons.Default.FactCheck,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlossyActionButton(
                    text = "إجراء جرد جديد",
                    icon = Icons.Default.PlaylistAddCheck,
                    isRed = activeTab == 0,
                    onClick = { activeTab = 0 },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "سجل الجرد (${NumberFormat.getIntegerInstance(Locale.US).format(audits.size)})",
                    icon = Icons.Default.History,
                    isRed = activeTab == 1,
                    onClick = { activeTab = 1 },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeTab == 0) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbotalalTabCard(
                        tabTitle = "إعدادات الجرد والفترة",
                        tabIcon = Icons.Default.Tune
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Period selector: آخر الأسبوع | آخر الشهر | مخصص
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "WEEKLY" to "آخر الأسبوع",
                                    "MONTHLY" to "آخر الشهر",
                                    "CUSTOM" to "جرد مخصص"
                                ).forEach { (code, lbl) ->
                                    val chosen = periodType == code
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (chosen) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(BrandSurfaceSoft))
                                            .border(1.dp, if (chosen) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(10.dp))
                                            .clickable { periodType = code }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = if (chosen) Color.White else BrandNavyText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AbotalalInputField(
                                    value = auditNumber,
                                    onValueChange = { auditNumber = it },
                                    placeholder = "رقم الجرد",
                                    leadingIcon = Icons.Default.Tag,
                                    modifier = Modifier.weight(1f)
                                )
                                AbotalalInputField(
                                    value = auditDate,
                                    onValueChange = {},
                                    placeholder = "التاريخ",
                                    leadingIcon = Icons.Default.CalendarMonth,
                                    readOnly = true,
                                    onClick = { showDatePicker = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val whOptions = listOf("جميع المستودعات") + warehouses.map { it.name }
                            val whLabel = if (selectedWarehouseId == 0L) "جميع المستودعات" else (warehouses.firstOrNull { it.id == selectedWarehouseId }?.name ?: "جميع المستودعات")
                            AbotalalDropdownSelector(
                                selectedLabel = whLabel,
                                placeholder = "اختر المستودع",
                                options = whOptions,
                                onSelect = { idx, _ ->
                                    selectedWarehouseId = if (idx == 0) 0L else warehouses[idx - 1].id
                                }
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BrandSurfaceSoft)
                                    .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                    .clickable { applyToStock = !applyToStock }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("اعتماد وتسوية الكميات الفعلية في المخزون", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandNavyText)
                                Switch(checked = applyToStock, onCheckedChange = { applyToStock = it })
                            }
                        }
                    }

                    // Search + Live Variance Summary
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LaundryKpiBox("أصناف الجرد", NumberFormat.getIntegerInstance(Locale.US).format(allWarehouseProducts.size), BrandBlueDark, Modifier.weight(1f))
                        LaundryKpiBox("فروقات", NumberFormat.getIntegerInstance(Locale.US).format(mismatchCount), BrandRedPrimary, Modifier.weight(0.9f))
                        LaundryKpiBox("قيمة الفرق", "${AbotalalRepository.formatMoney(totalVarianceValue)} ${settings.currency}", if (totalVarianceValue >= 0) StatusCompletedGreen else BrandRedPrimary, Modifier.weight(1.3f))
                    }

                    AbotalalInputField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "فلترة الأصناف أثناء الجرد ...",
                        leadingIcon = Icons.Default.Search
                    )

                    AbotalalTabCard(
                        tabTitle = "جدول المطابقة والعد الفعلي",
                        tabIcon = Icons.Default.Inventory
                    ) {
                        if (targetProducts.isEmpty()) {
                            Text("لا توجد منتجات في هذا المستودع لجردها.", color = BrandMutedText, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Table Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BlueHorizontalBrush)
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("الصنف", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, modifier = Modifier.weight(1.6f))
                                    Text("الدفتري", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
                                    Text("الفعلي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                    Text("الفرق", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
                                }

                                targetProducts.forEach { prod ->
                                    val actualVal = getActual(prod.id, prod.currentQuantity)
                                    val variance = AbotalalRepository.round2(actualVal - prod.currentQuantity)
                                    val displayInput = actualQtyInputs[prod.id] ?: AbotalalRepository.formatQty(prod.currentQuantity)
                                    val varColor = when {
                                        variance > 0 -> StatusCompletedGreen
                                        variance < 0 -> BrandRedPrimary
                                        else -> BrandBlueDark
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BrandSurfaceSoft)
                                            .border(1.dp, if (variance != 0.0) varColor.copy(alpha = 0.6f) else BrandBlueBorder, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1.6f)) {
                                            Text(prod.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(prod.unitName.ifBlank { "قطعة" }, color = BrandMutedText, fontSize = 10.sp)
                                        }
                                        Text(
                                            text = AbotalalRepository.formatQty(prod.currentQuantity),
                                            color = BrandNavyText,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                        AbotalalInputField(
                                            value = displayInput,
                                            onValueChange = { actualQtyInputs[prod.id] = it },
                                            placeholder = "0",
                                            keyboardType = KeyboardType.Decimal,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f).padding(horizontal = 3.dp)
                                        )
                                        Text(
                                            text = (if (variance > 0) "+" else "") + AbotalalRepository.formatQty(variance),
                                            color = varColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AbotalalInputField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = "ملاحظات لجنة الجرد ...",
                        leadingIcon = Icons.Default.EditNote
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlossyActionButton(
                            text = "حفظ واعتماد الجرد",
                            icon = Icons.Default.Save,
                            isRed = true,
                            onClick = {
                                if (allWarehouseProducts.isEmpty()) {
                                    viewModel.showMessage("لا توجد منتجات لحفظ الجرد")
                                    return@GlossyActionButton
                                }
                                val (audit, items) = buildAuditPayload()
                                viewModel.saveInventoryAudit(audit, items, applyToStock) {
                                    scope.launch {
                                        auditNumber = viewModel.nextAuditNumber()
                                        actualQtyInputs.clear()
                                        notes = ""
                                        activeTab = 1
                                    }
                                }
                            },
                            verticalLayout = false,
                            modifier = Modifier.weight(1.2f).testTag("save_audit_btn")
                        )
                        GlossyActionButton(
                            text = "طباعة PDF",
                            icon = Icons.Default.Print,
                            onClick = {
                                val (audit, items) = buildAuditPayload()
                                PrintHelper.printInventoryAudit(context, settings, audit, items)
                            },
                            verticalLayout = false,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            } else {
                // History Tab
                AbotalalTabCard(
                    tabTitle = "سجل عمليات الجرد المحفوظة",
                    tabIcon = Icons.Default.History,
                    modifier = Modifier.weight(1f)
                ) {
                    if (audits.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("لا توجد تقارير جرد محفوظة بعد", color = BrandMutedText, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(audits, key = { it.id }) { a ->
                                val periodLabel = when (a.periodType) {
                                    "WEEKLY" -> "جرد آخر الأسبوع"
                                    "MONTHLY" -> "جرد آخر الشهر"
                                    else -> "جرد مخصص"
                                }
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = BrandSurfaceSoft),
                                    border = BorderStroke(1.dp, BrandBlueBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${a.auditNumber} • $periodLabel", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 13.5.sp)
                                            Text("${a.warehouseName} • ${a.auditDate}", color = BrandMutedText, fontSize = 11.5.sp)
                                            Text(
                                                text = "صافي الفرق: ${AbotalalRepository.formatMoney(a.totalVarianceValue)} ${settings.currency} ${if (a.appliedToStock) "(معتمد)" else ""}",
                                                color = if (a.totalVarianceValue >= 0) StatusCompletedGreen else BrandRedPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        IconButton(onClick = {
                                            scope.launch {
                                                val data = viewModel.getAuditWithItems(a.id)
                                                if (data != null) PrintHelper.printInventoryAudit(context, settings, data.first, data.second)
                                            }
                                        }) {
                                            Icon(Icons.Default.Print, contentDescription = "طباعة", tint = BrandBluePrimary)
                                        }
                                        IconButton(onClick = { viewModel.deleteInventoryAudit(a.id) }) {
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

    if (showDatePicker) {
        val dateState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    if (millis != null) {
                        auditDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
        ) { DatePicker(state = dateState) }
    }
}

/**
 * شاشة المصروفات المتكاملة (تسجيل مفصل + فلترة + حفظ + طباعة PDF + تصدير CSV)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val vouchers by viewModel.vouchers.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    val allExpenses = remember(vouchers) { vouchers.filter { it.type == "EXPENSE" } }

    var activeSection by remember { mutableIntStateOf(0) } // 0: تسجيل مصروف, 1: السجل والتقارير
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("مصروفات عامة") }
    var recipientName by remember { mutableStateOf("") }
    var expenseDate by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var referenceNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("CASH") }
    var walletId by remember { mutableLongStateOf(0L) }
    var walletName by remember { mutableStateOf("") }
    var noticeNumber by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var filterCategory by remember { mutableStateOf("ALL") }

    val categoriesList = listOf("إيجار", "رواتب", "كهرباء ومياه", "صيانة", "نقل وشحن", "تسويق", "مستلزمات", "مصروفات عامة")

    val filteredExpenses = remember(allExpenses, searchQuery, filterCategory) {
        allExpenses.filter { ex ->
            val matchCat = filterCategory == "ALL" || ex.category == filterCategory
            val q = searchQuery.trim()
            val matchSearch = q.isBlank() ||
                ex.voucherNumber.contains(q, ignoreCase = true) ||
                ex.partyName.contains(q, ignoreCase = true) ||
                ex.category.contains(q, ignoreCase = true) ||
                ex.notes.contains(q, ignoreCase = true)
            matchCat && matchSearch
        }
    }

    val totalExpenses = remember(filteredExpenses) { AbotalalRepository.round2(filteredExpenses.sumOf { it.amount }) }
    val todayTotal = remember(allExpenses) {
        val today = AbotalalRepository.todayFormatted()
        AbotalalRepository.round2(allExpenses.filter { it.voucherDate == today }.sumOf { it.amount })
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val sb = StringBuilder()
                sb.append('\uFEFF') // UTF-8 BOM for Excel Arabic support
                sb.appendLine("رقم السند,التاريخ,البند,المستفيد,طريقة الدفع,رقم الإشعار/المرجع,المبلغ,ملاحظات")
                filteredExpenses.forEach { ex ->
                    val pay = ShareHelper.paymentLabel(ex.paymentMethod, ex.walletName, ex.walletNoticeNumber)
                    val ref = ex.walletNoticeNumber.ifBlank { ex.referenceNumber }
                    sb.appendLine(
                        listOf(
                            ex.voucherNumber,
                            ex.voucherDate,
                            ex.category,
                            ex.partyName,
                            pay,
                            ref,
                            AbotalalRepository.formatMoney(ex.amount),
                            ex.notes.replace(",", " ")
                        ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
                    )
                }
                context.contentResolver.openOutputStream(uri)?.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                viewModel.showMessage("تم تصدير سجل المصروفات بصيغة CSV بنجاح")
            }.onFailure {
                viewModel.showMessage("تعذر تصدير ملف المصروفات")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "المصروفات التشغيلية",
            subtitle = "تسجيل وتفصيل المصروفات والتصدير والطباعة",
            icon = Icons.Default.ReceiptLong,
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
                LaundryKpiBox("مصروفات اليوم", "${AbotalalRepository.formatMoney(todayTotal)} ${settings.currency}", BrandRedPrimary, Modifier.weight(1f))
                LaundryKpiBox("إجمالي المصفّى", "${AbotalalRepository.formatMoney(totalExpenses)} ${settings.currency}", BrandBlueDark, Modifier.weight(1.1f))
                LaundryKpiBox("عدد السندات", NumberFormat.getIntegerInstance(Locale.US).format(filteredExpenses.size), BrandBluePrimary, Modifier.weight(0.75f))
            }

            // Section Toggle Tabs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlossyActionButton(
                    text = "تسجيل مصروف",
                    icon = Icons.Default.AddCard,
                    isRed = activeSection == 0,
                    onClick = { activeSection = 0 },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "السجل والتقارير (${NumberFormat.getIntegerInstance(Locale.US).format(allExpenses.size)})",
                    icon = Icons.Default.ListAlt,
                    isRed = activeSection == 1,
                    onClick = { activeSection = 1 },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeSection == 0) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbotalalTabCard(
                        tabTitle = "تفاصيل سند المصروف",
                        tabIcon = Icons.Default.RequestQuote
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AbotalalInputField(
                                    value = amountText,
                                    onValueChange = { amountText = it },
                                    placeholder = "المبلغ (${settings.currency}) *",
                                    leadingIcon = Icons.Default.MonetizationOn,
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.weight(1f)
                                )
                                AbotalalInputField(
                                    value = expenseDate,
                                    onValueChange = {},
                                    placeholder = "التاريخ",
                                    leadingIcon = Icons.Default.CalendarMonth,
                                    readOnly = true,
                                    onClick = { showDatePicker = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text("تصنيف المصروف:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandNavyText)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                categoriesList.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }

                            AbotalalInputField(
                                value = category,
                                onValueChange = { category = it },
                                placeholder = "بند / تصنيف المصروف *",
                                leadingIcon = Icons.Default.Category
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AbotalalInputField(
                                    value = recipientName,
                                    onValueChange = { recipientName = it },
                                    placeholder = "المستفيد / الجهة",
                                    leadingIcon = Icons.Default.Person,
                                    modifier = Modifier.weight(1.2f)
                                )
                                AbotalalInputField(
                                    value = referenceNumber,
                                    onValueChange = { referenceNumber = it },
                                    placeholder = "رقم المرجع / الإيصال",
                                    leadingIcon = Icons.Default.Tag,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            AbotalalInputField(
                                value = notes,
                                onValueChange = { notes = it },
                                placeholder = "تفاصيل وملاحظات المصروف ...",
                                leadingIcon = Icons.Default.EditNote
                            )
                        }
                    }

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

                    GlossyActionButton(
                        text = "حفظ وترحيل المصروف",
                        icon = Icons.Default.Save,
                        isRed = true,
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt <= 0.0) {
                                viewModel.showMessage("يرجى إدخال مبلغ مصروف صحيح أكبر من صفر")
                                return@GlossyActionButton
                            }
                            if (paymentMethod == "WALLET" && noticeNumber.isBlank()) {
                                viewModel.showMessage("يرجى إدخال رقم إشعار المحفظة")
                                return@GlossyActionButton
                            }
                            viewModel.addVoucher(
                                type = "EXPENSE",
                                amount = amt,
                                date = expenseDate,
                                partyType = "OTHER",
                                partyId = 0L,
                                partyName = recipientName.ifBlank { category },
                                category = category.ifBlank { "مصروفات عامة" },
                                paymentMethod = paymentMethod,
                                walletName = if (paymentMethod == "WALLET") walletName else "",
                                walletNoticeNumber = if (paymentMethod == "WALLET") noticeNumber.trim() else "",
                                referenceNumber = referenceNumber.trim(),
                                notes = notes.trim()
                            )
                            amountText = ""
                            recipientName = ""
                            referenceNumber = ""
                            noticeNumber = ""
                            notes = ""
                            activeSection = 1
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth().testTag("save_expense_btn")
                    )
                }
            } else {
                // Detailed List + Print PDF + Export CSV
                AbotalalInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "بحث في المصروفات برقم السند أو البند أو المستفيد ...",
                    leadingIcon = Icons.Default.Search
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf("ALL" to "الكل") + categoriesList.map { it to it }).forEach { (code, lbl) ->
                        FilterChip(
                            selected = filterCategory == code,
                            onClick = { filterCategory = code },
                            label = { Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossyActionButton(
                        text = "طباعة تقرير PDF",
                        icon = Icons.Default.Print,
                        onClick = { PrintHelper.printExpensesReport(context, settings, filteredExpenses) },
                        verticalLayout = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlossyActionButton(
                        text = "تصدير CSV",
                        icon = Icons.Default.FileDownload,
                        isRed = true,
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            csvExportLauncher.launch("Expenses_$stamp.csv")
                        },
                        verticalLayout = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                AbotalalTabCard(
                    tabTitle = "سجل المصروفات التفصيلي",
                    tabIcon = Icons.Default.ReceiptLong,
                    modifier = Modifier.weight(1f)
                ) {
                    if (filteredExpenses.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("لا توجد مصروفات مطابقة", color = BrandMutedText, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(filteredExpenses, key = { it.id }) { ex ->
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = BrandSurfaceSoft),
                                    border = BorderStroke(1.dp, BrandBlueBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${ex.voucherNumber} • ${ex.category}", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 13.sp)
                                            Text("المستفيد: ${ex.partyName} • ${ex.voucherDate}", color = BrandNavyText, fontSize = 11.5.sp)
                                            Text(
                                                text = ShareHelper.paymentLabel(ex.paymentMethod, ex.walletName, ex.walletNoticeNumber),
                                                color = BrandMutedText,
                                                fontSize = 11.sp
                                            )
                                            if (ex.notes.isNotBlank()) {
                                                Text(ex.notes, color = BrandHintText, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "-${AbotalalRepository.formatMoney(ex.amount)} ${settings.currency}",
                                                color = BrandRedPrimary,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.5.sp
                                            )
                                            IconButton(
                                                onClick = { viewModel.deleteVoucher(ex) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary, modifier = Modifier.size(18.dp))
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

    if (showDatePicker) {
        val dateState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    if (millis != null) {
                        expenseDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("موافق") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
        ) { DatePicker(state = dateState) }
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
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, color = BrandMutedText, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
        }
    }
}
