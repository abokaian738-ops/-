package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.*
import com.example.data.repository.AbotalalRepository
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.BarcodeGenerator
import com.example.util.ExportImportHelper
import com.example.util.PrintHelper
import com.example.util.ShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NetworkCardsScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val categories by viewModel.networkCardCategories.collectAsState()
    val cards by viewModel.networkCards.collectAsState()
    val cardSales by viewModel.networkCardSales.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    var showAddCardsScreen by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) } // 0: الكروت, 1: المبيعات, 2: الإحصائيات
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryIdFilter by remember { mutableLongStateOf(0L) }
    var statusFilter by remember { mutableStateOf("AVAILABLE") } // ALL, AVAILABLE, SOLD

    var inspectedCard by remember { mutableStateOf<NetworkCardEntity?>(null) }
    var showSellDialog by remember { mutableStateOf(false) }
    var prefillSellCard by remember { mutableStateOf<NetworkCardEntity?>(null) }
    var sharePayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    if (showAddCardsScreen) {
        AddNetworkCardsSubScreen(
            viewModel = viewModel,
            categories = categories,
            currency = settings.currency,
            onBack = { showAddCardsScreen = false }
        )
        return
    }

    val filteredCards = remember(cards, searchQuery, selectedCategoryIdFilter, statusFilter) {
        cards.filter { c ->
            val matchCat = selectedCategoryIdFilter == 0L || c.categoryId == selectedCategoryIdFilter
            val matchStatus = statusFilter == "ALL" || c.status == statusFilter
            val matchSearch = searchQuery.isBlank() ||
                c.cardNumber.contains(searchQuery, ignoreCase = true) ||
                c.categoryName.contains(searchQuery, ignoreCase = true) ||
                c.customerName.contains(searchQuery, ignoreCase = true)
            matchCat && matchStatus && matchSearch
        }
    }

    val availableCount = remember(cards) { cards.count { it.status == "AVAILABLE" } }
    val totalSalesAmount = remember(cardSales) { cardSales.sumOf { it.salePrice } }
    val totalProfitAmount = remember(cardSales) { cardSales.sumOf { it.profit } }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val headers = listOf("م", "رقم الفاتورة", "الفئة", "رقم الكرت", "العميل", "التاريخ", "الدفع", "الشراء", "البيع", "الربح")
            val rows = cardSales.mapIndexed { idx, s ->
                listOf(
                    (idx + 1).toString(),
                    s.invoiceNumber,
                    s.categoryName,
                    s.cardNumber,
                    s.customerName,
                    s.saleDate,
                    ShareHelper.paymentLabel(s.paymentMethod, s.walletName, ""),
                    AbotalalRepository.round2(s.purchasePrice).toString(),
                    AbotalalRepository.round2(s.salePrice).toString(),
                    AbotalalRepository.round2(s.profit).toString()
                )
            }
            val csv = ExportImportHelper.reportTableToCsv("تقرير مبيعات كروت الشبكات", headers, rows)
            ExportImportHelper.writeUriText(context, uri, csv)
                .onSuccess { viewModel.showMessage("تم تصدير تقرير كروت الشبكات إلى Excel (CSV)") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "كروت الشبكات",
            subtitle = "إدارة ومبيعات وتقارير كروت الشبكات المستقلة",
            icon = Icons.Default.Wifi,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Independent KPIs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NetKpiBox("المتاح", "$availableCount كرت", BrandBluePrimary, Modifier.weight(1f))
                NetKpiBox("المبيعات", "${AbotalalRepository.formatMoney(totalSalesAmount)} ${settings.currency}", BrandRedPrimary, Modifier.weight(1.1f))
                NetKpiBox("الأرباح", "${AbotalalRepository.formatMoney(totalProfitAmount)} ${settings.currency}", StatusCompletedGreen, Modifier.weight(1.1f))
            }

            // Primary Action Buttons: إضافة كروت | بيع كرت | فئات الكروت
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlossyActionButton(
                    text = "إضافة كروت",
                    icon = Icons.Default.AddCard,
                    onClick = { showAddCardsScreen = true },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "مبيعات / بيع",
                    icon = Icons.Default.PointOfSale,
                    isRed = true,
                    onClick = {
                        prefillSellCard = null
                        showSellDialog = true
                    },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "الفئات",
                    icon = Icons.Default.Category,
                    onClick = { showCategoryDialog = true },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Sub-Tabs
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("المخزون (${cards.size})", "المبيعات (${cardSales.size})", "التقارير").forEachIndexed { idx, label ->
                        val active = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                                .clickable { activeTab = idx }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else BrandBlueDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    AbotalalInputField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "ابحث برقم الكرت أو الفئة ...",
                        leadingIcon = Icons.Default.Search
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("AVAILABLE" to "متاح", "SOLD" to "مباع", "ALL" to "الكل").forEach { (st, lbl) ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        AbotalalDropdownSelector(
                            selectedLabel = categories.firstOrNull { it.id == selectedCategoryIdFilter }?.name ?: "كل الفئات",
                            placeholder = "كل الفئات",
                            options = listOf("كل الفئات") + categories.map { it.name },
                            onSelect = { idx, _ ->
                                selectedCategoryIdFilter = if (idx == 0) 0L else categories[idx - 1].id
                            },
                            modifier = Modifier.width(135.dp)
                        )
                    }

                    if (filteredCards.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, BrandBlueBorder)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = BrandBlueSky, modifier = Modifier.size(56.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("لا توجد كروت مطابقة", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 16.sp)
                                Text("اضغط \"إضافة كروت\" لإدخال الكروت يدوياً أو استيرادها من Excel أو PDF أو TXT", color = BrandMutedText, fontSize = 12.sp, textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(filteredCards, key = { it.id }) { card ->
                                val isAvailable = card.status == "AVAILABLE"
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { inspectedCard = card },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.dp, if (isAvailable) BrandBlueBorder else StatusCancelledGray.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCode2,
                                            contentDescription = null,
                                            tint = if (isAvailable) BrandBluePrimary else BrandMutedText,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(card.cardNumber, fontWeight = FontWeight.ExtraBold, color = BrandNavyText, fontSize = 14.5.sp)
                                            Text("${card.categoryName} • بيع: ${AbotalalRepository.formatMoney(card.salePrice)} ${settings.currency}", color = BrandMutedText, fontSize = 11.5.sp)
                                            if (!isAvailable && card.customerName.isNotBlank()) {
                                                Text("مباع إلى: ${card.customerName}", color = BrandRedPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (isAvailable) StatusCompletedGreen else StatusCancelledGray)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(if (isAvailable) "متاح" else "مباع", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                        }
                                        IconButton(onClick = {
                                            clipboardManager.setText(AnnotatedString(card.cardNumber))
                                            viewModel.showMessage("تم نسخ رقم الكرت: ${card.cardNumber}")
                                        }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", tint = BrandBluePrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (cardSales.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, BrandBlueBorder)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.PointOfSale, contentDescription = null, tint = BrandBlueSky, modifier = Modifier.size(54.dp))
                                Spacer(Modifier.height(6.dp))
                                Text("لا توجد مبيعات كروت بعد", fontWeight = FontWeight.Bold, color = BrandBlueDark)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(cardSales, key = { it.id }) { sale ->
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.dp, BrandBlueBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(sale.invoiceNumber, color = BrandRedPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                                Text("• ${sale.categoryName}", color = BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                            Text("الكرت: ${sale.cardNumber}", fontWeight = FontWeight.ExtraBold, color = BrandNavyText, fontSize = 13.5.sp)
                                            Text("${sale.customerName} | ${sale.saleDate} | ${ShareHelper.paymentLabel(sale.paymentMethod, sale.walletName, "")}", color = BrandMutedText, fontSize = 11.sp)
                                            Text(
                                                "البيع: ${AbotalalRepository.formatMoney(sale.salePrice)} ${settings.currency} | الربح: ${AbotalalRepository.formatMoney(sale.profit)}",
                                                color = StatusCompletedGreen,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        IconButton(onClick = { PrintHelper.printNetworkCardSaleReceipt(context, settings, sale) }) {
                                            Icon(Icons.Default.Print, contentDescription = "طباعة", tint = BrandBluePrimary)
                                        }
                                        IconButton(onClick = {
                                            val msg = "فاتورة كرت شبكة ${sale.invoiceNumber}\nالفئة: ${sale.categoryName}\nرقم الكرت: ${sale.cardNumber}\nالسعر: ${AbotalalRepository.formatMoney(sale.salePrice)} ${settings.currency}"
                                            sharePayload = sale.customerPhone to msg
                                        }) {
                                            Icon(Icons.Default.Send, contentDescription = "إرسال", tint = StatusCompletedGreen)
                                        }
                                        IconButton(onClick = { viewModel.deleteNetworkCardSale(sale) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "إلغاء", tint = BrandRedPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AbotalalTabCard(tabTitle = "ملخص حسابات كروت الشبكات المستقل", tabIcon = Icons.Default.Assessment) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SummaryRowLine("إجمالي الكروت المتوفرة حالياً", "$availableCount كرت")
                                SummaryRowLine("إجمالي الكروت المباعة", "${cardSales.size} كرت")
                                SummaryRowLine("إجمالي إيرادات الكروت", "${AbotalalRepository.formatMoney(totalSalesAmount)} ${settings.currency}")
                                SummaryRowLine("إجمالي تكلفة الكروت المباعة", "${AbotalalRepository.formatMoney(cardSales.sumOf { it.purchasePrice })} ${settings.currency}")
                                SummaryRowLine("صافي ربح قسم كروت الشبكات", "${AbotalalRepository.formatMoney(totalProfitAmount)} ${settings.currency}")
                            }
                        }

                        AbotalalTabCard(tabTitle = "تقرير حسب الفئات", tabIcon = Icons.Default.Category) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                categories.forEach { cat ->
                                    val avail = cards.count { it.categoryId == cat.id && it.status == "AVAILABLE" }
                                    val soldList = cardSales.filter { it.categoryId == cat.id }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BrandSurfaceSoft)
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(cat.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.sp)
                                            Text("متاح: $avail | مباع: ${soldList.size}", color = BrandMutedText, fontSize = 11.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${AbotalalRepository.formatMoney(soldList.sumOf { it.salePrice })} ${settings.currency}", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 12.5.sp)
                                            Text("ربح: ${AbotalalRepository.formatMoney(soldList.sumOf { it.profit })}", color = StatusCompletedGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlossyActionButton(
                                text = "طباعة التقرير PDF",
                                icon = Icons.Default.Print,
                                isRed = true,
                                onClick = { PrintHelper.printNetworkCardsReport(context, settings, cardSales, availableCount) },
                                verticalLayout = false,
                                modifier = Modifier.weight(1f)
                            )
                            GlossyActionButton(
                                text = "تصدير Excel CSV",
                                icon = Icons.Default.TableChart,
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    exportCsvLauncher.launch("Abotalal_NetworkCards_$stamp.csv")
                                },
                                verticalLayout = false,
                                modifier = Modifier.weight(1f)
                            )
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

    // Card Inspection Dialog with Scannable Barcode (Code-128 & QR) + Copy
    inspectedCard?.let { card ->
        val code128 = remember(card.cardNumber) { BarcodeGenerator.generateCode128ImageBitmap(card.cardNumber) }
        val qrBmp = remember(card.cardNumber) { BarcodeGenerator.generateQrImageBitmap(card.cardNumber) }

        Dialog(onDismissRequest = { inspectedCard = null }) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("تفاصيل وباركود الكرت", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BrandBlueDark)
                    Text(card.categoryName, color = BrandMutedText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandSurfaceSoft)
                            .border(1.5.dp, BrandBluePrimary, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(card.cardNumber, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = BrandNavyText)
                    }

                    if (code128 != null) {
                        Text("باركود الكرت (للمسح بالكاميرا):", fontSize = 11.5.sp, color = BrandMutedText, fontWeight = FontWeight.SemiBold)
                        Image(
                            bitmap = code128,
                            contentDescription = "باركود ${card.cardNumber}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .background(Color.White)
                                .padding(4.dp)
                        )
                    }
                    if (qrBmp != null) {
                        Image(
                            bitmap = qrBmp,
                            contentDescription = "QR ${card.cardNumber}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(135.dp)
                        )
                    }

                    Text(
                        "شراء: ${AbotalalRepository.formatMoney(card.purchasePrice)} | بيع: ${AbotalalRepository.formatMoney(card.salePrice)} ${settings.currency}",
                        fontWeight = FontWeight.Bold,
                        color = BrandBlueDark,
                        fontSize = 12.5.sp
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlossyActionButton(
                            text = "نسخ الرقم",
                            icon = Icons.Default.ContentCopy,
                            onClick = {
                                clipboardManager.setText(AnnotatedString(card.cardNumber))
                                viewModel.showMessage("تم نسخ رقم الكرت")
                            },
                            verticalLayout = false,
                            modifier = Modifier.weight(1f)
                        )
                        if (card.status == "AVAILABLE") {
                            GlossyActionButton(
                                text = "بيع هذا الكرت",
                                icon = Icons.Default.PointOfSale,
                                isRed = true,
                                onClick = {
                                    prefillSellCard = card
                                    inspectedCard = null
                                    showSellDialog = true
                                },
                                verticalLayout = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = {
                            viewModel.deleteNetworkCard(card)
                            inspectedCard = null
                        }) { Text("حذف الكرت", color = BrandRedPrimary, fontWeight = FontWeight.Bold) }
                        TextButton(onClick = { inspectedCard = null }) { Text("إغلاق") }
                    }
                }
            }
        }
    }

    if (showSellDialog) {
        SellNetworkCardDialog(
            categories = categories,
            cards = cards,
            customers = customers,
            wallets = wallets,
            currency = settings.currency,
            prefillCard = prefillSellCard,
            onDismiss = { showSellDialog = false },
            onSell = { catId, cardId, custId, custName, custPhone, payMethod, walletName, notice, printAfter ->
                viewModel.sellNetworkCard(
                    categoryId = catId,
                    specificCardId = cardId,
                    customerId = custId,
                    customerName = custName,
                    customerPhone = custPhone,
                    paymentMethod = payMethod,
                    walletName = walletName,
                    walletNoticeNumber = notice
                ) { sale ->
                    if (printAfter) {
                        PrintHelper.printNetworkCardSaleReceipt(context, settings, sale)
                    }
                }
                showSellDialog = false
            }
        )
    }

    if (showCategoryDialog) {
        NetworkCategoriesManageDialog(
            categories = categories,
            currency = settings.currency,
            onDismiss = { showCategoryDialog = false },
            onSave = { viewModel.saveNetworkCardCategory(it) },
            onDelete = { viewModel.deleteNetworkCardCategory(it) }
        )
    }

    sharePayload?.let { (phone, msg) ->
        ShareMessageDialog(
            title = "إرسال كرت الشبكة",
            initialPhone = phone,
            initialMessage = msg,
            onDismiss = { sharePayload = null },
            onResultMessage = { viewModel.showMessage(it) }
        )
    }
}

@Composable
private fun AddNetworkCardsSubScreen(
    viewModel: AbotalalViewModel,
    categories: List<NetworkCardCategoryEntity>,
    currency: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var selectedCategoryId by remember { mutableLongStateOf(categories.firstOrNull()?.id ?: 0L) }
    var categoryNameInput by remember { mutableStateOf(categories.firstOrNull()?.name ?: "") }
    var purchasePriceText by remember {
        mutableStateOf(
            categories.firstOrNull()?.let { AbotalalRepository.formatMoney(it.purchasePrice).replace(",", "") } ?: "0.00"
        )
    }
    var salePriceText by remember {
        mutableStateOf(
            categories.firstOrNull()?.let { AbotalalRepository.formatMoney(it.salePrice).replace(",", "") } ?: "0.00"
        )
    }

    var manualInput by remember { mutableStateOf("") }
    var stagingCards by remember { mutableStateOf<List<String>>(emptyList()) }
    var editingIdx by remember { mutableIntStateOf(-1) }
    var editingVal by remember { mutableStateOf("") }
    var showNewCatDialog by remember { mutableStateOf(false) }

    val importExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching { ExportImportHelper.importCardNumbersFromUri(context, uri, "CSV") }
                .onSuccess { imported ->
                    if (imported.isEmpty()) viewModel.showMessage("لم يتم العثور على أرقام كروت في الملف")
                    else {
                        stagingCards = (stagingCards + imported).distinct()
                        viewModel.showMessage("تم استيراد ${imported.size} كرت للمعاينة والموافقة")
                    }
                }
                .onFailure { viewModel.showMessage("تعذر قراءة ملف الإكسل: ${it.localizedMessage}") }
        }
    }

    val importPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching { ExportImportHelper.importCardNumbersFromUri(context, uri, "PDF") }
                .onSuccess { imported ->
                    if (imported.isEmpty()) viewModel.showMessage("لم يتم العثور على نصوص كروت داخل PDF")
                    else {
                        stagingCards = (stagingCards + imported).distinct()
                        viewModel.showMessage("تم استخراج ${imported.size} كرت من ملف PDF للمراجعة")
                    }
                }
                .onFailure { viewModel.showMessage("تعذر قراءة ملف PDF") }
        }
    }

    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching { ExportImportHelper.importCardNumbersFromUri(context, uri, "TXT") }
                .onSuccess { imported ->
                    if (imported.isEmpty()) viewModel.showMessage("الملف النصي لا يحتوي على أرقام كروت صالحة")
                    else {
                        stagingCards = (stagingCards + imported).distinct()
                        viewModel.showMessage("تم استيراد ${imported.size} كرت من الملف النصي")
                    }
                }
                .onFailure { viewModel.showMessage("تعذر قراءة الملف النصي") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "إضافة واستيراد كروت الشبكات",
            subtitle = "إدخال يدوي أو استيراد من Excel / PDF / TXT",
            icon = Icons.Default.AddCard,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AbotalalTabCard(tabTitle = "1. فئة الكرت والأسعار ($currency)", tabIcon = Icons.Default.Category) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AbotalalDropdownSelector(
                            selectedLabel = categoryNameInput,
                            placeholder = "اختر فئة الكرت (مثلاً: كرت 100 ريال) ...",
                            options = categories.map { it.name },
                            onSelect = { idx, name ->
                                val cat = categories[idx]
                                selectedCategoryId = cat.id
                                categoryNameInput = name
                                purchasePriceText = AbotalalRepository.formatMoney(cat.purchasePrice).replace(",", "")
                                salePriceText = AbotalalRepository.formatMoney(cat.salePrice).replace(",", "")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BlueGradientBrush)
                                .clickable { showNewCatDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "فئة جديدة", tint = Color.White)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("سعر الشراء:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandNavyText)
                            AbotalalInputField(
                                value = purchasePriceText,
                                onValueChange = { purchasePriceText = it },
                                placeholder = "0.00",
                                keyboardType = KeyboardType.Decimal,
                                textAlign = TextAlign.Center
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("سعر البيع:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandNavyText)
                            AbotalalInputField(
                                value = salePriceText,
                                onValueChange = { salePriceText = it },
                                placeholder = "0.00",
                                keyboardType = KeyboardType.Decimal,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            AbotalalTabCard(tabTitle = "2. إضافة أرقام الكروت (يدوي أو استيراد)", tabIcon = Icons.Default.UploadFile) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الاستيراد التلقائي الدقيق من الملفات:", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlossyActionButton(
                            text = "استيراد إكسل\nXLSX / CSV",
                            icon = Icons.Default.TableChart,
                            onClick = { importExcelLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-excel", "*/*")) },
                            modifier = Modifier.weight(1f)
                        )
                        GlossyActionButton(
                            text = "استيراد\nPDF",
                            icon = Icons.Default.PictureAsPdf,
                            isRed = true,
                            onClick = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f)
                        )
                        GlossyActionButton(
                            text = "استيراد\nملف نصي",
                            icon = Icons.Default.Description,
                            onClick = { importTxtLauncher.launch(arrayOf("text/plain", "*/*")) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = BrandDivider)
                    Text("أو أدخل أرقام الكروت يدوياً (كل كرت في سطر):", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.sp)
                    OutlinedTextField(
                        value = manualInput,
                        onValueChange = { manualInput = it },
                        placeholder = { Text("الصق أو اكتب أرقام الكروت هنا...") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 95.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                    GlossyActionButton(
                        text = "إدراج الأرقام اليدوية للمراجعة أدناه",
                        icon = Icons.Default.PlaylistAdd,
                        onClick = {
                            val parsed = ExportImportHelper.parseCardTokensFromText(manualInput)
                            if (parsed.isEmpty()) {
                                viewModel.showMessage("يرجى إدخال رقم كرت واحد على الأقل")
                            } else {
                                stagingCards = (stagingCards + parsed).distinct()
                                manualInput = ""
                                viewModel.showMessage("تمت إضافة ${parsed.size} كرت لقائمة المراجعة")
                            }
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Staging Preview & Approval List
            AbotalalTabCard(tabTitle = "3. مراجعة وتعديل الكروت قبل الاعتماد (${stagingCards.size})", tabIcon = Icons.Default.FactCheck) {
                if (stagingCards.isEmpty()) {
                    Text(
                        text = "ستظهر هنا الكروت المستوردة أو المدخلة لتتمكن من تعديلها أو حذف المكرر ثم الموافقة عليها.",
                        color = BrandMutedText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        stagingCards.forEachIndexed { idx, token ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BrandSurfaceSoft)
                                    .border(1.dp, BrandBlueBorder, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}.", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 12.sp)
                                Spacer(Modifier.width(8.dp))
                                Text(token, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        editingIdx = idx
                                        editingVal = token
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BrandBluePrimary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { stagingCards = stagingCards.filterIndexed { i, _ -> i != idx } },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlossyActionButton(
                                text = "موافقة وإضافة (${stagingCards.size}) للنظام",
                                icon = Icons.Default.CheckCircle,
                                isRed = true,
                                onClick = {
                                    val pPrice = purchasePriceText.toDoubleOrNull() ?: 0.0
                                    val sPrice = salePriceText.toDoubleOrNull() ?: 0.0
                                    if (categoryNameInput.isBlank()) {
                                        viewModel.showMessage("يرجى اختيار أو إنشاء فئة للكرت أولاً")
                                        return@GlossyActionButton
                                    }
                                    if (selectedCategoryId == 0L) {
                                        viewModel.saveNetworkCardCategory(
                                            NetworkCardCategoryEntity(name = categoryNameInput, purchasePrice = pPrice, salePrice = sPrice)
                                        ) { newCatId ->
                                            viewModel.addNetworkCardsBatch(newCatId, categoryNameInput, pPrice, sPrice, stagingCards) {
                                                onBack()
                                            }
                                        }
                                    } else {
                                        viewModel.addNetworkCardsBatch(selectedCategoryId, categoryNameInput, pPrice, sPrice, stagingCards) {
                                            onBack()
                                        }
                                    }
                                },
                                verticalLayout = false,
                                modifier = Modifier.weight(1.4f)
                            )
                            GlossyActionButton(
                                text = "مسح القائمة",
                                icon = Icons.Default.ClearAll,
                                onClick = { stagingCards = emptyList() },
                                verticalLayout = false,
                                modifier = Modifier.weight(0.7f)
                            )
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
            GlossyActionButton("رجوع", Icons.AutoMirrored.Filled.Undo, onClick = onBack, verticalLayout = false, modifier = Modifier.fillMaxWidth(0.45f))
        }
    }

    if (editingIdx in stagingCards.indices) {
        AlertDialog(
            onDismissRequest = { editingIdx = -1 },
            containerColor = Color.White,
            title = { Text("تعديل رقم الكرت", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = { AbotalalInputField(editingVal, { editingVal = it }, "رقم الكرت *") },
            confirmButton = {
                Button(onClick = {
                    if (editingVal.isNotBlank()) {
                        val copy = stagingCards.toMutableList()
                        copy[editingIdx] = editingVal.trim()
                        stagingCards = copy
                    }
                    editingIdx = -1
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingIdx = -1 }) { Text("إلغاء") } }
        )
    }

    if (showNewCatDialog) {
        var newName by remember { mutableStateOf("") }
        var newBuy by remember { mutableStateOf("") }
        var newSell by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCatDialog = false },
            containerColor = Color.White,
            title = { Text("إضافة فئة كروت جديدة", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(newName, { newName = it }, "اسم الفئة (مثلاً: كرت 200) *")
                    AbotalalInputField(newBuy, { newBuy = it }, "سعر الشراء", keyboardType = KeyboardType.Decimal)
                    AbotalalInputField(newSell, { newSell = it }, "سعر البيع", keyboardType = KeyboardType.Decimal)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        val b = newBuy.toDoubleOrNull() ?: 0.0
                        val s = newSell.toDoubleOrNull() ?: 0.0
                        viewModel.saveNetworkCardCategory(NetworkCardCategoryEntity(name = newName, purchasePrice = b, salePrice = s)) { newId ->
                            selectedCategoryId = newId
                            categoryNameInput = newName.trim()
                            purchasePriceText = b.toString()
                            salePriceText = s.toString()
                        }
                        showNewCatDialog = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showNewCatDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun SellNetworkCardDialog(
    categories: List<NetworkCardCategoryEntity>,
    cards: List<NetworkCardEntity>,
    customers: List<CustomerEntity>,
    wallets: List<ElectronicWalletEntity>,
    currency: String,
    prefillCard: NetworkCardEntity?,
    onDismiss: () -> Unit,
    onSell: (Long, Long?, Long, String, String, String, String, String, Boolean) -> Unit
) {
    var selectedCatId by remember { mutableLongStateOf(prefillCard?.categoryId ?: categories.firstOrNull()?.id ?: 0L) }
    var selectedCustId by remember { mutableLongStateOf(0L) }
    var custName by remember { mutableStateOf("") }
    var custPhone by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("CASH") }
    var selectedWalletId by remember { mutableLongStateOf(0L) }
    var selectedWalletName by remember { mutableStateOf("") }
    var noticeNum by remember { mutableStateOf("") }

    val availableInCat = remember(cards, selectedCatId) {
        cards.count { it.categoryId == selectedCatId && it.status == "AVAILABLE" }
    }
    val catObj = categories.firstOrNull { it.id == selectedCatId }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("بيع كرت شبكة", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BrandBlueDark)
                if (prefillCard != null) {
                    Text("الكرت المحدد: ${prefillCard.cardNumber} (${prefillCard.categoryName})", fontWeight = FontWeight.Bold, color = BrandRedPrimary, fontSize = 12.5.sp)
                } else {
                    AbotalalDropdownSelector(
                        selectedLabel = catObj?.name ?: "",
                        placeholder = "اختر فئة الكرت ...",
                        options = categories.map { "${it.name} (${AbotalalRepository.formatMoney(it.salePrice)} $currency)" },
                        onSelect = { idx, _ -> selectedCatId = categories[idx].id }
                    )
                    Text(
                        text = "المتاح في الفئة: $availableInCat كرت",
                        color = if (availableInCat > 0) StatusCompletedGreen else BrandRedPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                AbotalalDropdownSelector(
                    selectedLabel = custName.ifBlank { "عميل نقدي" },
                    placeholder = "اختر العميل (اختياري)",
                    options = listOf("عميل نقدي") + customers.map { it.name },
                    onSelect = { idx, name ->
                        if (idx == 0) {
                            selectedCustId = 0L; custName = ""; custPhone = ""
                        } else {
                            val c = customers[idx - 1]
                            selectedCustId = c.id; custName = name; custPhone = c.phone
                        }
                    }
                )
                AbotalalInputField(custName, { custName = it }, "أو اكتب اسم العميل (عند الآجل)", leadingIcon = Icons.Default.Person)

                PaymentMethodCard(
                    paymentMethod = paymentMethod,
                    onPaymentMethodChange = { paymentMethod = it },
                    wallets = wallets,
                    selectedWalletId = selectedWalletId,
                    selectedWalletName = selectedWalletName,
                    onSelectWallet = { w -> selectedWalletId = w.id; selectedWalletName = w.name },
                    noticeNumber = noticeNum,
                    onNoticeNumberChange = { noticeNum = it }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossyActionButton(
                        text = "حفظ البيع",
                        icon = Icons.Default.Check,
                        onClick = {
                            onSell(
                                selectedCatId,
                                prefillCard?.id,
                                selectedCustId,
                                custName.ifBlank { "عميل نقدي" },
                                custPhone,
                                paymentMethod,
                                selectedWalletName,
                                noticeNum,
                                false
                            )
                        },
                        verticalLayout = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlossyActionButton(
                        text = "حفظ وطباعة",
                        icon = Icons.Default.Print,
                        isRed = true,
                        onClick = {
                            onSell(
                                selectedCatId,
                                prefillCard?.id,
                                selectedCustId,
                                custName.ifBlank { "عميل نقدي" },
                                custPhone,
                                paymentMethod,
                                selectedWalletName,
                                noticeNum,
                                true
                            )
                        },
                        verticalLayout = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("إلغاء") }
            }
        }
    }
}

@Composable
private fun NetworkCategoriesManageDialog(
    categories: List<NetworkCardCategoryEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (NetworkCardCategoryEntity) -> Unit,
    onDelete: (NetworkCardCategoryEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var buy by remember { mutableStateOf("") }
    var sell by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(14.dp).heightIn(max = 460.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("فئات كروت الشبكات", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 16.sp)
                AbotalalInputField(name, { name = it }, "اسم الفئة (مثلاً: كرت 100)")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AbotalalInputField(buy, { buy = it }, "الشراء", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    AbotalalInputField(sell, { sell = it }, "البيع", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                }
                GlossyActionButton(
                    text = "إضافة الفئة",
                    icon = Icons.Default.Add,
                    onClick = {
                        if (name.isNotBlank()) {
                            onSave(NetworkCardCategoryEntity(name = name, purchasePrice = buy.toDoubleOrNull() ?: 0.0, salePrice = sell.toDoubleOrNull() ?: 0.0))
                            name = ""; buy = ""; sell = ""
                        }
                    },
                    verticalLayout = false,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(categories, key = { it.id }) { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(BrandSurfaceSoft).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.Bold, color = BrandNavyText)
                                Text("شراء: ${AbotalalRepository.formatMoney(c.purchasePrice)} | بيع: ${AbotalalRepository.formatMoney(c.salePrice)} $currency", fontSize = 11.sp, color = BrandMutedText)
                            }
                            IconButton(onClick = { onDelete(c) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary)
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("إغلاق") }
            }
        }
    }
}

@Composable
private fun NetKpiBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BrandBlueBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = BrandMutedText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
