package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.data.repository.AbotalalRepository
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.PrintHelper

/**
 * المستودعات (Warehouses & Stock Control Screen)
 */
@Composable
fun WarehousesScreen(
    viewModel: AbotalalViewModel,
    onNavigate: (String) -> Unit
) {
    val warehouses by viewModel.warehouses.collectAsState()
    val products by viewModel.products.collectAsState()
    val movements by viewModel.stockMovements.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) } // 0: المخزون, 1: المستودعات, 2: حركات المخزون
    var showAddWarehouse by remember { mutableStateOf(false) }
    var adjustProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val totalCostValue = remember(products) { products.sumOf { it.currentQuantity * it.purchasePrice } }
    val lowStockProducts = remember(products) { products.filter { it.minStock > 0 && it.currentQuantity <= it.minStock } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "المستودعات",
            subtitle = "إدارة المخازن والجرد وحركة الأصناف",
            icon = Icons.Default.Warehouse,
            onLogoClick = { onNavigate("dashboard") }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // KPI Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniMetricBox("قيمة المخزون", "${AbotalalRepository.formatMoney(totalCostValue)} ${settings.currency}", BrandBlueDark, Modifier.weight(1f))
                MiniMetricBox("الأصناف المتوفرة", AbotalalRepository.formatQty(products.size.toDouble()), BrandBluePrimary, Modifier.weight(1f))
                MiniMetricBox("تنبيهات النقص", AbotalalRepository.formatQty(lowStockProducts.size.toDouble()), BrandRedPrimary, Modifier.weight(1f))
            }

            // Segmented Tabs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("أرصدة الأصناف", "المستودعات", "حركة المخزون").forEachIndexed { idx, title ->
                    GlossyActionButton(
                        text = title,
                        icon = when (idx) {
                            0 -> Icons.Default.Inventory2
                            1 -> Icons.Default.Warehouse
                            else -> Icons.Default.SwapHoriz
                        },
                        isRed = activeTab == idx,
                        onClick = { activeTab = idx },
                        verticalLayout = false,
                        compactHorizontal = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                when (activeTab) {
                    0 -> {
                        if (products.isEmpty()) {
                            EmptyModuleBox(Icons.Default.Inventory2, "لا توجد أصناف في المستودع", "أضف منتجات أو فواتير مشتريات لتتبع الكميات")
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                items(products, key = { it.id }) { prod ->
                                    val isLow = prod.minStock > 0 && prod.currentQuantity <= prod.minStock
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(BrandSurfaceSoft)
                                            .border(1.dp, if (isLow) BrandRedPrimary else BrandBlueBorder, RoundedCornerShape(10.dp))
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(prod.name, fontWeight = FontWeight.Bold, color = BrandNavyText)
                                            Text("التكلفة: ${AbotalalRepository.formatMoney(prod.purchasePrice)} | الحد الأدنى: ${AbotalalRepository.formatQty(prod.minStock)}", fontSize = 11.sp, color = BrandMutedText)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${AbotalalRepository.formatQty(prod.currentQuantity)} ${prod.unitName}",
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isLow) BrandRedPrimary else StatusCompletedGreen
                                            )
                                            TextButton(
                                                onClick = { adjustProduct = prod },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                            ) {
                                                Text("جرد / تسوية", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                GlossyActionButton(
                                    text = "إضافة مستودع",
                                    icon = Icons.Default.AddBusiness,
                                    isRed = true,
                                    onClick = { showAddWarehouse = true },
                                    verticalLayout = false
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(warehouses, key = { it.id }) { wh ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(BrandSurfaceSoft)
                                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Warehouse, contentDescription = null, tint = BrandBluePrimary)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("${wh.name} (${wh.code})", fontWeight = FontWeight.Bold, color = BrandNavyText)
                                            if (wh.location.isNotBlank()) Text(wh.location, fontSize = 12.sp, color = BrandMutedText)
                                        }
                                        if (!wh.isDefault) {
                                            IconButton(onClick = { viewModel.deleteWarehouse(wh) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary)
                                            }
                                        } else {
                                            Text("رئيسي", color = StatusCompletedGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (movements.isEmpty()) {
                            EmptyModuleBox(Icons.Default.SwapHoriz, "لا توجد حركات مخزنية مسجلة", "تسجل الحركات تلقائياً مع المشتريات والمبيعات والتسويات")
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(movements, key = { it.id }) { mv ->
                                    val isIn = mv.quantityDelta >= 0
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
                                            Text(mv.productName, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.sp)
                                            Text("${mv.referenceNumber} • ${mv.notes}", fontSize = 11.sp, color = BrandMutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = (if (isIn) "+" else "") + AbotalalRepository.formatQty(mv.quantityDelta),
                                                color = if (isIn) StatusCompletedGreen else BrandRedPrimary,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp
                                            )
                                            Text("الرصيد: ${AbotalalRepository.formatQty(mv.balanceAfter)}", fontSize = 10.5.sp, color = BrandMutedText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AbotalalBottomNavBar(activeRoute = "warehouses", onNavigate = onNavigate)
    }

    if (showAddWarehouse) {
        var whName by remember { mutableStateOf("") }
        var whCode by remember { mutableStateOf("WH-02") }
        var whLoc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddWarehouse = false },
            containerColor = Color.White,
            title = { Text("إضافة مستودع جديد", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(value = whName, onValueChange = { whName = it }, placeholder = "اسم المستودع *")
                    AbotalalInputField(value = whCode, onValueChange = { whCode = it }, placeholder = "رمز المستودع")
                    AbotalalInputField(value = whLoc, onValueChange = { whLoc = it }, placeholder = "الموقع / العنوان")
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (whName.isNotBlank()) {
                        viewModel.addWarehouse(whName, whCode, whLoc, "")
                        showAddWarehouse = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddWarehouse = false }) { Text("إلغاء") } }
        )
    }

    if (adjustProduct != null) {
        val target = adjustProduct!!
        var isAddition by remember { mutableStateOf(true) }
        var qtyText by remember { mutableStateOf("1") }
        var notesText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adjustProduct = null },
            containerColor = Color.White,
            title = { Text("تسوية مخزنية: ${target.name}", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isAddition, onClick = { isAddition = true }, label = { Text("إضافة (+)") })
                        FilterChip(selected = !isAddition, onClick = { isAddition = false }, label = { Text("سحب / تالف (-)") })
                    }
                    AbotalalInputField(value = qtyText, onValueChange = { qtyText = it }, placeholder = "الكمية", keyboardType = KeyboardType.Decimal)
                    AbotalalInputField(value = notesText, onValueChange = { notesText = it }, placeholder = "سبب التسوية ...")
                }
            },
            confirmButton = {
                Button(onClick = {
                    val q = qtyText.toDoubleOrNull() ?: 0.0
                    if (q > 0.0) {
                        viewModel.adjustStock(target, target.warehouseId, isAddition, q, notesText)
                        adjustProduct = null
                    }
                }) { Text("تطبيق") }
            },
            dismissButton = { TextButton(onClick = { adjustProduct = null }) { Text("إلغاء") } }
        )
    }
}

/**
 * المالية (Finance, Cashbox, Receipts, Payments, Expenses)
 */
@Composable
fun FinanceScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val vouchers by viewModel.vouchers.collectAsState()
    val metrics by viewModel.dashboardMetrics.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var showNewVoucherType by remember { mutableStateOf<String?>(null) }

    val totalReceipts = remember(vouchers) { vouchers.filter { it.type == "RECEIPT" }.sumOf { it.amount } }
    val totalPayments = remember(vouchers) { vouchers.filter { it.type != "RECEIPT" }.sumOf { it.amount } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "المالية والخزينة",
            subtitle = "إدارة الصندوق وسندات القبض والصرف والمصروفات",
            icon = Icons.Default.AccountBalanceWallet,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Cashbox Hero Balance Card
            AbotalalTabCard(tabTitle = "رصيد الصندوق الحالي", tabIcon = Icons.Default.Savings) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("السيولة النقدية المتوفرة", color = BrandMutedText, fontSize = 12.sp)
                        Text(
                            text = "${AbotalalRepository.formatMoney(metrics.currentBalance)} ${settings.currency}",
                            color = BrandBlueDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("مقبوضات: ${AbotalalRepository.formatMoney(totalReceipts)}", color = StatusCompletedGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("مدفوعات ومصروفات: ${AbotalalRepository.formatMoney(totalPayments)}", color = BrandRedPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Action Buttons: سند قبض | سند صرف | مصروف تشغيلي
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlossyActionButton("سند قبض", Icons.Default.ArrowDownward, onClick = { showNewVoucherType = "RECEIPT" }, modifier = Modifier.weight(1f))
                GlossyActionButton("سند صرف", Icons.Default.ArrowUpward, isRed = true, onClick = { showNewVoucherType = "PAYMENT" }, modifier = Modifier.weight(1f))
                GlossyActionButton("مصروفات", Icons.Default.Receipt, onClick = { showNewVoucherType = "EXPENSE" }, modifier = Modifier.weight(1f))
            }

            AbotalalTabCard(
                tabTitle = "سجل السندات والحركات المالية",
                tabIcon = Icons.AutoMirrored.Filled.ReceiptLong,
                modifier = Modifier.weight(1f)
            ) {
                if (vouchers.isEmpty()) {
                    EmptyModuleBox(Icons.Default.AccountBalanceWallet, "لا توجد سندات مالية مسجلة", "أضف سند قبض أو صرف أو مصروف من الأزرار أعلاه")
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(vouchers, key = { it.id }) { v ->
                            val isReceipt = v.type == "RECEIPT"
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
                                    Text(
                                        text = "${v.voucherNumber} • ${if (isReceipt) "سند قبض" else if (v.type == "PAYMENT") "سند صرف" else "مصروف"}",
                                        fontWeight = FontWeight.Bold,
                                        color = BrandNavyText,
                                        fontSize = 13.sp
                                    )
                                    Text("${v.partyName} ${if (v.notes.isNotBlank()) "- ${v.notes}" else ""}", fontSize = 11.5.sp, color = BrandMutedText)
                                    Text(v.voucherDate, fontSize = 10.5.sp, color = BrandHintText)
                                }
                                Text(
                                    text = "${if (isReceipt) "+" else "-"}${AbotalalRepository.formatMoney(v.amount)}",
                                    color = if (isReceipt) StatusCompletedGreen else BrandRedPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                                IconButton(onClick = { viewModel.deleteVoucher(v) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            GlossyActionButton("رجوع للرئيسية", Icons.AutoMirrored.Filled.Undo, onClick = onBack, verticalLayout = false, modifier = Modifier.fillMaxWidth(0.55f))
        }
        AbotalalWaveFooter("ABOTALAL SOFT .. إدارة أعمالك بكل سهولة واحترافية")
    }

    if (showNewVoucherType != null) {
        val vType = showNewVoucherType!!
        var amountText by remember { mutableStateOf("") }
        var partyName by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        val title = when (vType) {
            "RECEIPT" -> "سند قبض جديد"
            "PAYMENT" -> "سند صرف جديد"
            else -> "تسجيل مصروف تشغيلي"
        }
        AlertDialog(
            onDismissRequest = { showNewVoucherType = null },
            containerColor = Color.White,
            title = { Text(title, fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(value = amountText, onValueChange = { amountText = it }, placeholder = "المبلغ *", keyboardType = KeyboardType.Decimal)
                    AbotalalInputField(value = partyName, onValueChange = { partyName = it }, placeholder = "الجهة / المستفيد")
                    AbotalalInputField(value = category, onValueChange = { category = it }, placeholder = "البند (إيجار، رواتب، إيداع...)")
                    AbotalalInputField(value = notes, onValueChange = { notes = it }, placeholder = "ملاحظات")
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        viewModel.addVoucher(
                            type = vType,
                            amount = amt,
                            date = AbotalalRepository.todayFormatted(),
                            partyType = "OTHER",
                            partyId = 0L,
                            partyName = partyName,
                            category = category,
                            notes = notes
                        )
                        showNewVoucherType = null
                    }
                }) { Text("ترحيل السند") }
            },
            dismissButton = { TextButton(onClick = { showNewVoucherType = null }) { Text("إلغاء") } }
        )
    }
}

/**
 * المحاسبة (Chart of Accounts, Journal Entries, Customers & Suppliers Directory)
 */
@Composable
fun AccountingScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val journalEntries by viewModel.journalEntries.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) } // 0: شجرة الحسابات, 1: القيود اليومية, 2: العملاء والموردون
    var showNewEntryDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "المحاسبة العامة",
            subtitle = "شجرة الحسابات والقيود اليومية والذمم",
            icon = Icons.Default.Calculate,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("شجرة الحسابات", "القيود اليومية", "العملاء والموردون").forEachIndexed { idx, label ->
                    GlossyActionButton(
                        text = label,
                        icon = when (idx) {
                            0 -> Icons.Default.AccountTree
                            1 -> Icons.AutoMirrored.Filled.ReceiptLong
                            else -> Icons.Default.Groups
                        },
                        isRed = activeTab == idx,
                        onClick = { activeTab = idx },
                        verticalLayout = false,
                        compactHorizontal = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                when (activeTab) {
                    0 -> {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(accounts, key = { it.id }) { acc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BrandSurfaceSoft)
                                        .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BlueHorizontalBrush)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(acc.code, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(acc.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.5.sp)
                                        Text(acc.type, color = BrandMutedText, fontSize = 11.sp)
                                    }
                                    Text(
                                        text = "${AbotalalRepository.formatMoney(acc.balance)} ${settings.currency}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (acc.balance >= 0) BrandBlueDark else BrandRedPrimary,
                                        fontSize = 13.5.sp
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                GlossyActionButton("قيد يدوي", Icons.Default.Add, isRed = true, onClick = { showNewEntryDialog = true }, verticalLayout = false)
                            }
                            Spacer(Modifier.height(8.dp))
                            if (journalEntries.isEmpty()) {
                                EmptyModuleBox(Icons.AutoMirrored.Filled.ReceiptLong, "لا توجد قيود يومية بعد", "تُنشأ القيود تلقائياً عند تسجيل أي فاتورة أو سند")
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(journalEntries, key = { it.id }) { je ->
                                        Card(
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(containerColor = BrandSurfaceSoft),
                                            border = BorderStroke(1.dp, BrandBlueBorder)
                                        ) {
                                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("${je.entryNumber} • ${je.entryDate}", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 12.sp)
                                                    Text("${AbotalalRepository.formatMoney(je.amount)} ${settings.currency}", fontWeight = FontWeight.ExtraBold, color = BrandRedPrimary, fontSize = 13.5.sp)
                                                }
                                                Text(je.description, color = BrandNavyText, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                                Text("من حـ/ ${je.debitAccountName} -> إلى حـ/ ${je.creditAccountName}", color = BrandMutedText, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        var showAddCust by remember { mutableStateOf(false) }
                        var showAddSupp by remember { mutableStateOf(false) }
                        Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlossyActionButton("إضافة عميل", Icons.Default.PersonAdd, onClick = { showAddCust = true }, verticalLayout = false, modifier = Modifier.weight(1f))
                                GlossyActionButton("إضافة مورد", Icons.Default.GroupAdd, isRed = true, onClick = { showAddSupp = true }, verticalLayout = false, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(customers, key = { "c_${it.id}" }) { c ->
                                    PartyRow("عميل", c.name, c.phone, onDelete = { viewModel.deleteCustomer(c) })
                                }
                                items(suppliers, key = { "s_${it.id}" }) { s ->
                                    PartyRow("مورد", s.name, s.phone, onDelete = { viewModel.deleteSupplier(s) })
                                }
                            }
                        }
                        if (showAddCust) {
                            QuickAddPartyDialog("إضافة عميل جديد", "اسم العميل *", { showAddCust = false }) { n, p ->
                                viewModel.addCustomer(n, p)
                                showAddCust = false
                            }
                        }
                        if (showAddSupp) {
                            QuickAddPartyDialog("إضافة مورد جديد", "اسم المورد *", { showAddSupp = false }) { n, p ->
                                viewModel.addSupplier(n, p)
                                showAddSupp = false
                            }
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
            GlossyActionButton("رجوع للرئيسية", Icons.AutoMirrored.Filled.Undo, onClick = onBack, verticalLayout = false, modifier = Modifier.fillMaxWidth(0.55f))
        }
        AbotalalWaveFooter("ABOTALAL SOFT .. نظام محاسبي متكامل")
    }

    if (showNewEntryDialog && accounts.size >= 2) {
        var desc by remember { mutableStateOf("") }
        var amtText by remember { mutableStateOf("") }
        var debitIdx by remember { mutableIntStateOf(0) }
        var creditIdx by remember { mutableIntStateOf(1) }
        AlertDialog(
            onDismissRequest = { showNewEntryDialog = false },
            containerColor = Color.White,
            title = { Text("قيد محاسبي يدوي", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(value = desc, onValueChange = { desc = it }, placeholder = "البيان / وصف القيد *")
                    AbotalalInputField(value = amtText, onValueChange = { amtText = it }, placeholder = "المبلغ *", keyboardType = KeyboardType.Decimal)
                    Text("الحساب المدين:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    AbotalalDropdownSelector(accounts[debitIdx].name, "اختر الحساب المدين", accounts.map { "${it.code} - ${it.name}" }, { idx, _ -> debitIdx = idx })
                    Text("الحساب الدائن:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    AbotalalDropdownSelector(accounts[creditIdx].name, "اختر الحساب الدائن", accounts.map { "${it.code} - ${it.name}" }, { idx, _ -> creditIdx = idx })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amtText.toDoubleOrNull() ?: 0.0
                    if (desc.isNotBlank() && amt > 0.0) {
                        viewModel.addManualJournalEntry(AbotalalRepository.todayFormatted(), desc, accounts[debitIdx], accounts[creditIdx], amt)
                        showNewEntryDialog = false
                    }
                }) { Text("ترحيل") }
            },
            dismissButton = { TextButton(onClick = { showNewEntryDialog = false }) { Text("إلغاء") } }
        )
    }
}

/**
 * مركز التقارير (Reports Center with live Compose Canvas Bar Chart & Print PDF)
 */
@Composable
fun ReportsScreen(
    viewModel: AbotalalViewModel,
    onNavigate: (String) -> Unit
) {
    val metrics by viewModel.dashboardMetrics.collectAsState()
    val products by viewModel.products.collectAsState()
    val vouchers by viewModel.vouchers.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    val stockValue = remember(products) { products.sumOf { it.currentQuantity * it.purchasePrice } }
    val expensesTotal = remember(vouchers) { vouchers.filter { it.type != "RECEIPT" }.sumOf { it.amount } }
    val netProfit = AbotalalRepository.round2(metrics.totalSales - metrics.totalPurchases - expensesTotal)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "مركز التقارير",
            subtitle = "تحليل الأرباح والخسائر وحركة النشاط",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            onLogoClick = { onNavigate("dashboard") }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Financial Chart Card
            AbotalalTabCard(tabTitle = "المقارنة المالية المباشرة", tabIcon = Icons.Default.BarChart) {
                val values = listOf(
                    Triple("المبيعات", metrics.totalSales, BrandBluePrimary),
                    Triple("المشتريات", metrics.totalPurchases, BrandRedPrimary),
                    Triple("المخزون", stockValue, StatusCompletedGreen),
                    Triple("المصروفات", expensesTotal, StatusPendingOrange)
                )
                val maxVal = (values.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    val slotW = size.width / values.size
                    val barW = slotW * 0.45f
                    values.forEachIndexed { idx, (_, v, color) ->
                        val ratio = (v / maxVal).toFloat().coerceIn(0.05f, 1f)
                        val barH = size.height * ratio
                        val x = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    values.forEach { (label, v, color) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BrandNavyText)
                            Text(AbotalalRepository.formatQty(v), fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, color = color)
                        }
                    }
                }
            }

            // Profit & Loss Statement Card
            AbotalalTabCard(tabTitle = "ملخص الأرباح والخسائر", tabIcon = Icons.Default.Assessment) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SummaryRowLine("إجمالي المبيعات المكتملة", "${AbotalalRepository.formatMoney(metrics.totalSales)} ${settings.currency}")
                    SummaryRowLine("إجمالي المشتريات المكتملة", "${AbotalalRepository.formatMoney(metrics.totalPurchases)} ${settings.currency}")
                    SummaryRowLine("المصروفات والسندات الصادرة", "${AbotalalRepository.formatMoney(expensesTotal)} ${settings.currency}")
                    SummaryRowLine("قيمة المخزون الحالي", "${AbotalalRepository.formatMoney(stockValue)} ${settings.currency}")
                    SummaryRowLine("الرصيد النقدي المتاح", "${AbotalalRepository.formatMoney(metrics.currentBalance)} ${settings.currency}")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (netProfit >= 0) BlueHorizontalBrush else RedGradientBrush)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("صافي التدفق التقديري", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text("${AbotalalRepository.formatMoney(netProfit)} ${settings.currency}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlossyActionButton(
                    text = "طباعة التقرير المالي",
                    icon = Icons.Default.Print,
                    isRed = true,
                    onClick = {
                        PrintHelper.printFinancialSummary(
                            context, settings, metrics.totalSales, metrics.totalPurchases,
                            expensesTotal, metrics.currentBalance, stockValue
                        )
                    },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "تقرير المخزون",
                    icon = Icons.Default.Inventory2,
                    onClick = { PrintHelper.printProductsList(context, settings, products) },
                    verticalLayout = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AbotalalBottomNavBar(activeRoute = "reports", onNavigate = onNavigate)
    }
}

@Composable
private fun MiniMetricBox(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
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
            Text(value, color = valueColor, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, color = BrandMutedText, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, maxLines = 1)
        }
    }
}

@Composable
private fun EmptyModuleBox(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = BrandBlueSky, modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 15.sp, textAlign = TextAlign.Center)
        Text(subtitle, color = BrandMutedText, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PartyRow(kind: String, name: String, phone: String, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BrandSurfaceSoft)
            .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (kind == "عميل") BlueHorizontalBrush else RedGradientBrush)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(kind, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.Bold, color = BrandNavyText)
            if (phone.isNotBlank()) Text(phone, fontSize = 11.5.sp, color = BrandMutedText)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary, modifier = Modifier.size(18.dp))
        }
    }
}
