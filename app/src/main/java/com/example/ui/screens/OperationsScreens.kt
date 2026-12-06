package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import com.example.util.ExportImportHelper
import com.example.util.PrintHelper
import com.example.util.ShareHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

private data class ReportTableData(
    val title: String,
    val subtitle: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val totalsRow: List<String>?,
    val summaryHtml: String
)

/**
 * مركز التقارير المتقدم (Advanced Reports Center: Date Range, Product Filter, Scrollable Table, PDF/Excel/TXT/Local Save)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: AbotalalViewModel,
    onNavigate: (String) -> Unit
) {
    val sales by viewModel.sales.collectAsState()
    val allSaleItems by viewModel.allSaleItems.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val laundryInvoices by viewModel.laundryInvoices.collectAsState()
    val networkCardSales by viewModel.networkCardSales.collectAsState()
    val returnInvoices by viewModel.returnInvoices.collectAsState()
    val vouchers by viewModel.vouchers.collectAsState()
    val products by viewModel.products.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val debts by viewModel.customerDebts.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    val todayStr = remember { AbotalalRepository.todayFormatted() }
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf(todayStr) }
    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }

    // 0: المالي الشامل, 1: مبيعات المنتجات, 2: الديون والعملاء, 3: المغسلة, 4: كروت الشبكات, 5: المرتجعات والمصروفات
    var selectedReportType by remember { mutableIntStateOf(0) }
    var selectedProductId by remember { mutableLongStateOf(-1L) }

    fun inDateRange(dateStr: String): Boolean {
        if (dateStr.isBlank()) return true
        val afterFrom = fromDate.isBlank() || dateStr >= fromDate
        val beforeTo = toDate.isBlank() || dateStr <= toDate
        return afterFrom && beforeTo
    }

    val filteredSales = remember(sales, fromDate, toDate) {
        sales.filter { it.status == "COMPLETED" && inDateRange(it.invoiceDate) }
    }
    val filteredPurchases = remember(purchases, fromDate, toDate) {
        purchases.filter { it.status == "COMPLETED" && inDateRange(it.invoiceDate) }
    }
    val filteredLaundry = remember(laundryInvoices, fromDate, toDate) {
        laundryInvoices.filter { inDateRange(it.invoiceDate) }
    }
    val filteredCardSales = remember(networkCardSales, fromDate, toDate) {
        networkCardSales.filter { inDateRange(it.saleDate) }
    }
    val filteredReturns = remember(returnInvoices, fromDate, toDate) {
        returnInvoices.filter { inDateRange(it.returnDate) }
    }
    val filteredVouchers = remember(vouchers, fromDate, toDate) {
        vouchers.filter { inDateRange(it.voucherDate) }
    }

    val salesTotal = remember(filteredSales) { filteredSales.sumOf { it.totalAmount } }
    val purchasesTotal = remember(filteredPurchases) { filteredPurchases.sumOf { it.totalAmount } }
    val laundryTotal = remember(filteredLaundry) { filteredLaundry.sumOf { it.totalAmount } }
    val cardsTotal = remember(filteredCardSales) { filteredCardSales.sumOf { it.salePrice } }
    val cardsProfit = remember(filteredCardSales) { filteredCardSales.sumOf { it.salePrice - it.purchasePrice } }
    val saleReturnsTotal = remember(filteredReturns) { filteredReturns.filter { it.returnType == "SALE_RETURN" }.sumOf { it.totalAmount } }
    val purchaseReturnsTotal = remember(filteredReturns) { filteredReturns.filter { it.returnType == "PURCHASE_RETURN" }.sumOf { it.totalAmount } }
    val expensesTotal = remember(filteredVouchers) { filteredVouchers.filter { it.type == "EXPENSE" || it.type == "PAYMENT" }.sumOf { it.amount } }
    val stockValue = remember(products) { products.sumOf { it.currentQuantity * it.purchasePrice } }
    val cashBalance = remember(accounts) { accounts.firstOrNull { it.code == "1001" }?.balance ?: 0.0 }
    val netEstimate = AbotalalRepository.round2((salesTotal + laundryTotal + cardsTotal - saleReturnsTotal) - (purchasesTotal - purchaseReturnsTotal) - expensesTotal)

    val periodLabel = remember(fromDate, toDate) {
        when {
            fromDate.isBlank() && toDate.isBlank() -> "جميع الفترات"
            fromDate.isBlank() -> "حتى $toDate"
            toDate.isBlank() -> "من $fromDate"
            else -> "من $fromDate إلى $toDate"
        }
    }

    val reportData = remember(
        selectedReportType, selectedProductId, filteredSales, allSaleItems, filteredPurchases,
        filteredLaundry, filteredCardSales, filteredReturns, filteredVouchers, debts, products, settings, periodLabel
    ) {
        val cur = settings.currency
        when (selectedReportType) {
            1 -> {
                val saleMap = filteredSales.associateBy { it.id }
                val matchingItems = allSaleItems.filter { item ->
                    val inv = saleMap[item.saleInvoiceId] ?: return@filter false
                    selectedProductId <= 0L || item.productId == selectedProductId ||
                        products.firstOrNull { it.id == selectedProductId }?.name == item.productName
                }
                val rows = matchingItems.map { item ->
                    val inv = saleMap[item.saleInvoiceId]!!
                    listOf(
                        inv.invoiceNumber,
                        inv.invoiceDate,
                        inv.customerName,
                        item.productName,
                        AbotalalRepository.formatQty(item.quantity),
                        AbotalalRepository.formatMoney(item.unitPrice),
                        AbotalalRepository.formatMoney(item.lineTotal)
                    )
                }
                val sumQty = matchingItems.sumOf { it.quantity }
                val sumAmt = matchingItems.sumOf { it.lineTotal }
                val prodTitle = if (selectedProductId > 0L) {
                    "تقرير مبيعات: ${products.firstOrNull { it.id == selectedProductId }?.name ?: "منتج محدد"}"
                } else {
                    "تقرير مبيعات المنتجات التفصيلي"
                }
                ReportTableData(
                    title = prodTitle,
                    subtitle = "الفترة: $periodLabel",
                    headers = listOf("الفاتورة", "التاريخ", "العميل", "المنتج", "الكمية", "السعر", "الإجمالي"),
                    rows = rows,
                    totalsRow = listOf("الإجمالي", "${rows.size} حركة", "-", "-", AbotalalRepository.formatQty(sumQty), "-", "${AbotalalRepository.formatMoney(sumAmt)} $cur"),
                    summaryHtml = "<div class='grand'>إجمالي المبيعات للفترة: ${AbotalalRepository.formatMoney(sumAmt)} $cur (الكمية: ${AbotalalRepository.formatQty(sumQty)})</div>"
                )
            }
            2 -> {
                val rows = debts.map { d ->
                    listOf(
                        d.customerName,
                        d.phone.ifBlank { "-" },
                        d.roomNumber.ifBlank { "-" },
                        AbotalalRepository.formatMoney(d.totalDebit),
                        AbotalalRepository.formatMoney(d.totalPaid),
                        AbotalalRepository.formatMoney(d.remainingDebt)
                    )
                }
                val totDebit = debts.sumOf { it.totalDebit }
                val totPaid = debts.sumOf { it.totalPaid }
                val totRem = debts.sumOf { it.remainingDebt }
                ReportTableData(
                    title = "كشف حسابات وديون العملاء",
                    subtitle = "إجمالي العملاء المدينين: ${debts.size}",
                    headers = listOf("العميل", "الهاتف", "الغرفة", "إجمالي الآجل", "المسدد/المرتجع", "الدين المتبقي"),
                    rows = rows,
                    totalsRow = listOf("الإجمالي", "${debts.size}", "-", AbotalalRepository.formatMoney(totDebit), AbotalalRepository.formatMoney(totPaid), "${AbotalalRepository.formatMoney(totRem)} $cur"),
                    summaryHtml = "<div class='grand'>إجمالي الديون المستحقة: ${AbotalalRepository.formatMoney(totRem)} $cur</div>"
                )
            }
            3 -> {
                val rows = filteredLaundry.map { l ->
                    val statusAr = when (l.status) {
                        "DELIVERED" -> "تم التسليم"
                        "READY" -> "جاهز"
                        else -> "قيد الغسيل"
                    }
                    listOf(
                        l.invoiceNumber,
                        l.invoiceDate,
                        l.customerName,
                        l.roomNumber.ifBlank { "-" },
                        statusAr,
                        ShareHelper.paymentLabel(l.paymentMethod, l.walletName, l.walletNoticeNumber),
                        AbotalalRepository.formatMoney(l.totalAmount)
                    )
                }
                ReportTableData(
                    title = "تقرير قسم المغسلة",
                    subtitle = "الفترة: $periodLabel",
                    headers = listOf("الفاتورة", "التاريخ", "العميل", "الغرفة", "الحالة", "الدفع", "الإجمالي"),
                    rows = rows,
                    totalsRow = listOf("الإجمالي", "${rows.size} فاتورة", "-", "-", "-", "-", "${AbotalalRepository.formatMoney(laundryTotal)} $cur"),
                    summaryHtml = "<div class='grand'>إجمالي إيرادات المغسلة: ${AbotalalRepository.formatMoney(laundryTotal)} $cur</div>"
                )
            }
            4 -> {
                val rows = filteredCardSales.map { s ->
                    listOf(
                        s.saleDate,
                        s.categoryName,
                        s.cardNumber,
                        s.customerName,
                        ShareHelper.paymentLabel(s.paymentMethod, s.walletName, s.walletNoticeNumber),
                        AbotalalRepository.formatMoney(s.salePrice),
                        AbotalalRepository.formatMoney(s.salePrice - s.purchasePrice)
                    )
                }
                ReportTableData(
                    title = "تقرير مبيعات كروت الشبكات",
                    subtitle = "الفترة: $periodLabel",
                    headers = listOf("التاريخ", "الفئة", "رقم الكرت", "العميل", "الدفع", "سعر البيع", "الربح"),
                    rows = rows,
                    totalsRow = listOf("الإجمالي", "${rows.size} كرت", "-", "-", "-", AbotalalRepository.formatMoney(cardsTotal), "${AbotalalRepository.formatMoney(cardsProfit)} $cur"),
                    summaryHtml = "<div>إجمالي مبيعات الكروت: <b>${AbotalalRepository.formatMoney(cardsTotal)} $cur</b></div><div class='grand'>صافي ربح الكروت: ${AbotalalRepository.formatMoney(cardsProfit)} $cur</div>"
                )
            }
            5 -> {
                val rows = mutableListOf<List<String>>()
                filteredReturns.forEach { r ->
                    rows.add(
                        listOf(
                            r.returnDate,
                            r.returnNumber,
                            if (r.returnType == "SALE_RETURN") "مرتجع مبيعات" else "مرتجع مشتريات",
                            r.partyName,
                            r.notes.ifBlank { "-" },
                            AbotalalRepository.formatMoney(r.totalAmount)
                        )
                    )
                }
                filteredVouchers.filter { it.type == "EXPENSE" || it.type == "PAYMENT" }.forEach { v ->
                    rows.add(
                        listOf(
                            v.voucherDate,
                            v.voucherNumber,
                            if (v.type == "EXPENSE") "مصروف تشغيلي" else "سند صرف",
                            v.partyName.ifBlank { v.category.ifBlank { "عام" } },
                            v.notes.ifBlank { v.category },
                            AbotalalRepository.formatMoney(v.amount)
                        )
                    )
                }
                ReportTableData(
                    title = "تقرير المرتجعات والمصروفات",
                    subtitle = "الفترة: $periodLabel",
                    headers = listOf("التاريخ", "المرجع", "النوع", "الجهة/البند", "البيان", "المبلغ"),
                    rows = rows,
                    totalsRow = listOf("الإجمالي", "${rows.size} حركة", "مرتجع بيع: ${AbotalalRepository.formatMoney(saleReturnsTotal)}", "مرتجع شراء: ${AbotalalRepository.formatMoney(purchaseReturnsTotal)}", "مصروفات:", "${AbotalalRepository.formatMoney(expensesTotal)} $cur"),
                    summaryHtml = "<div>مرتجعات المبيعات: <b>${AbotalalRepository.formatMoney(saleReturnsTotal)} $cur</b> | مرتجعات المشتريات: <b>${AbotalalRepository.formatMoney(purchaseReturnsTotal)} $cur</b></div><div class='grand'>إجمالي المصروفات والمدفوعات: ${AbotalalRepository.formatMoney(expensesTotal)} $cur</div>"
                )
            }
            else -> {
                val rows = listOf(
                    listOf("مبيعات المنتجات الرئيسية", "${filteredSales.size} فاتورة", AbotalalRepository.formatMoney(salesTotal)),
                    listOf("إيرادات قسم المغسلة", "${filteredLaundry.size} فاتورة", AbotalalRepository.formatMoney(laundryTotal)),
                    listOf("مبيعات كروت الشبكات", "${filteredCardSales.size} كرت (ربح ${AbotalalRepository.formatMoney(cardsProfit)})", AbotalalRepository.formatMoney(cardsTotal)),
                    listOf("مرتجعات المبيعات (-)", "${filteredReturns.count { it.returnType == "SALE_RETURN" }} مرتجع", "-${AbotalalRepository.formatMoney(saleReturnsTotal)}"),
                    listOf("مشتريات المخزون المكتملة", "${filteredPurchases.size} فاتورة", AbotalalRepository.formatMoney(purchasesTotal)),
                    listOf("مرتجعات المشتريات (+)", "${filteredReturns.count { it.returnType == "PURCHASE_RETURN" }} مرتجع", AbotalalRepository.formatMoney(purchaseReturnsTotal)),
                    listOf("المصروفات وسندات الصرف (-)", "${filteredVouchers.count { it.type != "RECEIPT" }} سند", AbotalalRepository.formatMoney(expensesTotal)),
                    listOf("قيمة المخزون الحالي بالتكلفة", "${products.size} صنف", AbotalalRepository.formatMoney(stockValue)),
                    listOf("الرصيد النقدي بالصندوق", "حساب 1001", AbotalalRepository.formatMoney(cashBalance))
                )
                ReportTableData(
                    title = "التقرير المالي الشامل",
                    subtitle = "الفترة: $periodLabel",
                    headers = listOf("البند المالي / القسم", "التفاصيل", "القيمة ($cur)"),
                    rows = rows,
                    totalsRow = listOf("صافي التدفق التقديري للفترة", periodLabel, "${AbotalalRepository.formatMoney(netEstimate)} $cur"),
                    summaryHtml = "<div class='grand'>صافي التدفق التقديري: ${AbotalalRepository.formatMoney(netEstimate)} $cur</div>"
                )
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = ExportImportHelper.reportTableToCsv(reportData.title, reportData.headers, reportData.rows, reportData.totalsRow)
            ExportImportHelper.writeUriText(context, uri, csv)
                .onSuccess { viewModel.showMessage("تم تصدير التقرير بصيغة إكسل CSV بنجاح") }
                .onFailure { viewModel.showMessage("تعذر تصدير ملف إكسل") }
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val txt = ExportImportHelper.reportTableToFormattedText(
                settings.companyName, reportData.title, reportData.subtitle,
                reportData.headers, reportData.rows, reportData.totalsRow
            )
            ExportImportHelper.writeUriText(context, uri, txt)
                .onSuccess { viewModel.showMessage("تم تصدير التقرير بصيغة نصية مرتبة بنجاح") }
                .onFailure { viewModel.showMessage("تعذر تصدير الملف النصي") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "مركز التقارير المتقدم",
            subtitle = "تقارير تفصيلية حسب التاريخ والأقسام والتصدير",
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
            // Date Range & Report Filter Card
            AbotalalTabCard(tabTitle = "فلترة التقرير والتاريخ", tabIcon = Icons.Default.FilterList) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AbotalalInputField(
                            value = fromDate,
                            onValueChange = { fromDate = it },
                            placeholder = "من تاريخ (اختياري)",
                            leadingIcon = Icons.Default.DateRange,
                            readOnly = true,
                            onClick = { showFromDatePicker = true },
                            modifier = Modifier.weight(1f)
                        )
                        AbotalalInputField(
                            value = toDate,
                            onValueChange = { toDate = it },
                            placeholder = "إلى تاريخ",
                            leadingIcon = Icons.Default.Event,
                            readOnly = true,
                            onClick = { showToDatePicker = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = fromDate == todayStr && toDate == todayStr,
                            onClick = { fromDate = todayStr; toDate = todayStr },
                            label = { Text("اليوم", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }
                                fromDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(cal.time)
                                toDate = todayStr
                            },
                            label = { Text("آخر 7 أيام", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
                                fromDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(cal.time)
                                toDate = todayStr
                            },
                            label = { Text("هذا الشهر", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = fromDate.isBlank() && toDate.isBlank(),
                            onClick = { fromDate = ""; toDate = "" },
                            label = { Text("كل الفترات", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                    }

                    val reportTypes = listOf(
                        0 to "المالي الشامل",
                        1 to "مبيعات المنتجات",
                        2 to "ديون العملاء",
                        3 to "المغسلة",
                        4 to "كروت الشبكات",
                        5 to "المرتجعات والمصروفات"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        reportTypes.forEach { (id, label) ->
                            GlossyActionButton(
                                text = label,
                                icon = Icons.Default.Assessment,
                                isRed = selectedReportType == id,
                                onClick = { selectedReportType = id },
                                verticalLayout = false,
                                compactHorizontal = true
                            )
                        }
                    }

                    if (selectedReportType == 1 && products.isNotEmpty()) {
                        val prodNames = listOf("جميع المنتجات") + products.map { it.name }
                        val selName = products.firstOrNull { it.id == selectedProductId }?.name ?: "جميع المنتجات"
                        AbotalalDropdownSelector(
                            selectedLabel = selName,
                            placeholder = "فلترة حسب منتج محدد",
                            options = prodNames,
                            onSelect = { idx, _ ->
                                selectedProductId = if (idx == 0) -1L else products[idx - 1].id
                            }
                        )
                    }
                }
            }

            // Visual Canvas Bar Chart Card for Selected Period
            AbotalalTabCard(tabTitle = "المقارنة المالية ($periodLabel)", tabIcon = Icons.Default.BarChart) {
                val values = listOf(
                    Triple("المبيعات", salesTotal + laundryTotal + cardsTotal, BrandBluePrimary),
                    Triple("المشتريات", purchasesTotal, BrandRedPrimary),
                    Triple("المخزون", stockValue, StatusCompletedGreen),
                    Triple("المصروفات", expensesTotal, StatusPendingOrange)
                )
                val maxVal = (values.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    val slotW = size.width / values.size
                    val barW = slotW * 0.45f
                    values.forEachIndexed { idx, (_, v, color) ->
                        val ratio = (v / maxVal).toFloat().coerceIn(0.06f, 1f)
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

            // Formatted Report Table Card
            AbotalalTabCard(tabTitle = reportData.title, tabIcon = Icons.Default.TableChart) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(reportData.subtitle, fontSize = 11.5.sp, color = BrandMutedText, fontWeight = FontWeight.SemiBold)

                    val hScroll = rememberScrollState()
                    val colWidth = if (reportData.headers.size <= 3) 115.dp else 96.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(hScroll)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                    ) {
                        // Table Header
                        Row(
                            modifier = Modifier.background(BlueHorizontalBrush).padding(vertical = 8.dp, horizontal = 6.dp)
                        ) {
                            reportData.headers.forEach { head ->
                                Text(
                                    text = head,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(colWidth).padding(horizontal = 3.dp)
                                )
                            }
                        }

                        if (reportData.rows.isEmpty()) {
                            Box(
                                modifier = Modifier.width(colWidth * reportData.headers.size).padding(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("لا توجد بيانات مطابقة للفترة أو الفلتر المحدد", color = BrandMutedText, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            reportData.rows.take(150).forEachIndexed { idx, row ->
                                Row(
                                    modifier = Modifier
                                        .background(if (idx % 2 == 0) Color.White else BrandSurfaceSoft)
                                        .padding(vertical = 7.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    row.forEach { cell ->
                                        Text(
                                            text = cell,
                                            color = BrandNavyText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.width(colWidth).padding(horizontal = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Totals Footer Row
                        reportData.totalsRow?.let { tot ->
                            Row(
                                modifier = Modifier.background(BrandBlueCardTint).padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                tot.forEach { cell ->
                                    Text(
                                        text = cell,
                                        color = BrandBlueDark,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(colWidth).padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Action Buttons Row (Print PDF / Export Excel CSV / Export TXT / Local Save)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlossyActionButton(
                            text = "طباعة PDF",
                            icon = Icons.Default.Print,
                            isRed = true,
                            onClick = {
                                PrintHelper.printCustomReportTable(
                                    context = context,
                                    settings = settings,
                                    title = reportData.title,
                                    subtitle = reportData.subtitle,
                                    headers = reportData.headers,
                                    rows = reportData.rows,
                                    summaryHtml = reportData.summaryHtml
                                )
                            },
                            verticalLayout = false,
                            compactHorizontal = true,
                            modifier = Modifier.weight(1f)
                        )
                        GlossyActionButton(
                            text = "إكسل CSV",
                            icon = Icons.Default.TableView,
                            onClick = {
                                exportCsvLauncher.launch("Report_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.csv")
                            },
                            verticalLayout = false,
                            compactHorizontal = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlossyActionButton(
                            text = "تصدير نصي",
                            icon = Icons.Default.Description,
                            onClick = {
                                exportTxtLauncher.launch("Report_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.txt")
                            },
                            verticalLayout = false,
                            compactHorizontal = true,
                            modifier = Modifier.weight(1f)
                        )
                        GlossyActionButton(
                            text = "حفظ محلي",
                            icon = Icons.Default.SaveAlt,
                            onClick = {
                                val txt = ExportImportHelper.reportTableToFormattedText(
                                    settings.companyName, reportData.title, reportData.subtitle,
                                    reportData.headers, reportData.rows, reportData.totalsRow
                                )
                                val saved = ExportImportHelper.saveReportLocally(
                                    context,
                                    "report_${System.currentTimeMillis() % 100000}.txt",
                                    txt
                                )
                                viewModel.showMessage("تم حفظ التقرير محلياً: ${saved.name}")
                            },
                            verticalLayout = false,
                            compactHorizontal = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        AbotalalBottomNavBar(activeRoute = "reports", onNavigate = onNavigate)
    }

    if (showFromDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showFromDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        fromDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showFromDatePicker = false
                }) { Text("اختيار") }
            },
            dismissButton = {
                TextButton(onClick = {
                    fromDate = ""
                    showFromDatePicker = false
                }) { Text("مسح") }
            }
        ) { DatePicker(state = dateState) }
    }
    if (showToDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showToDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        toDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showToDatePicker = false
                }) { Text("اختيار") }
            },
            dismissButton = {
                TextButton(onClick = {
                    toDate = ""
                    showToDatePicker = false
                }) { Text("مسح") }
            }
        ) { DatePicker(state = dateState) }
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
