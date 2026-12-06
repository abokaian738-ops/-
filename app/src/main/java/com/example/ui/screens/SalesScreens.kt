package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.data.repository.AbotalalRepository
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.PrintHelper
import com.example.util.ShareHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Screenshot 4: المبيعات (Sales List & Management Screen)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesListScreen(
    viewModel: AbotalalViewModel,
    onNavigate: (String) -> Unit,
    onNewSale: () -> Unit,
    onEditSale: (Long) -> Unit
) {
    val sales by viewModel.sales.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val salesReps by viewModel.salesReps.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedRepName by remember { mutableStateOf("") }
    var invoiceDateFilter by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var fromDateFilter by remember { mutableStateOf("") }
    var useDateFilter by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSaleId by remember { mutableStateOf<Long?>(null) }

    var showAddRepDialog by remember { mutableStateOf(false) }
    var showDatePickerFor by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var sharePayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filteredSales = remember(sales, selectedRepName, searchQuery, useDateFilter, invoiceDateFilter, fromDateFilter) {
        sales.filter { inv ->
            val matchRep = selectedRepName.isBlank() || inv.salesRepName == selectedRepName
            val matchSearch = searchQuery.isBlank() ||
                inv.invoiceNumber.contains(searchQuery, ignoreCase = true) ||
                inv.customerName.contains(searchQuery, ignoreCase = true)
            val matchFrom = fromDateFilter.isBlank() || inv.invoiceDate >= fromDateFilter
            val matchExact = !useDateFilter || inv.invoiceDate == invoiceDateFilter
            matchRep && matchSearch && matchFrom && matchExact
        }
    }

    val totalSalesAmount = remember(filteredSales) {
        filteredSales.filter { it.status == "COMPLETED" }.sumOf { it.totalAmount }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "المبيعات",
            subtitle = "إدارة مبيعاتك بكل سهولة واحترافية",
            icon = Icons.Default.ShoppingBasket,
            onLogoClick = { onNavigate("dashboard") }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AbotalalTabCard(tabTitle = "المندوب", tabIcon = Icons.Default.Groups) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbotalalDropdownSelector(
                        selectedLabel = selectedRepName,
                        placeholder = "اختر المندوب ...",
                        options = listOf("الكل") + salesReps.map { it.name },
                        onSelect = { idx, name -> selectedRepName = if (idx == 0) "" else name },
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BlueGradientBrush)
                            .clickable { showAddRepDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "إضافة مندوب", tint = Color.White)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AbotalalTabCard(tabTitle = "تاريخ الفاتورة", tabIcon = Icons.Default.CalendarMonth, modifier = Modifier.weight(1f)) {
                    AbotalalInputField(
                        value = invoiceDateFilter,
                        onValueChange = {},
                        placeholder = "2026/12/05",
                        leadingIcon = Icons.Default.CalendarToday,
                        readOnly = true,
                        onClick = { showDatePickerFor = "invoice" }
                    )
                }
                AbotalalTabCard(tabTitle = "من تاريخ", tabIcon = Icons.Default.CalendarMonth, modifier = Modifier.weight(1f)) {
                    AbotalalInputField(
                        value = fromDateFilter,
                        onValueChange = {},
                        placeholder = "الكل ...",
                        leadingIcon = Icons.Default.DateRange,
                        readOnly = true,
                        onClick = { showDatePickerFor = "from" }
                    )
                }
            }

            AbotalalInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "البحث برقم الفاتورة أو اسم العميل ...",
                leadingIcon = Icons.Default.Search,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlossyActionButton(
                    text = "فاتورة جديدة",
                    icon = Icons.Default.Add,
                    onClick = onNewSale,
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(1.1f).testTag("new_sale_btn")
                )
                GlossyActionButton(
                    text = "طباعة",
                    icon = Icons.Default.Print,
                    onClick = {
                        val targetId = selectedSaleId ?: filteredSales.firstOrNull()?.id
                        if (targetId == null) viewModel.showMessage("لا توجد فاتورة للطباعة")
                        else scope.launch {
                            viewModel.getSaleWithItems(targetId)?.let {
                                PrintHelper.printSaleInvoice(context, settings, it.first, it.second)
                            }
                        }
                    },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(0.9f)
                )
                GlossyActionButton(
                    text = "إرسال",
                    icon = Icons.Default.Send,
                    onClick = {
                        val targetId = selectedSaleId ?: filteredSales.firstOrNull()?.id
                        if (targetId == null) viewModel.showMessage("يرجى تحديد فاتورة للإرسال")
                        else scope.launch {
                            viewModel.getSaleWithItems(targetId)?.let { (inv, items) ->
                                val phone = customers.firstOrNull { it.id == inv.customerId }?.phone.orEmpty()
                                val msg = ShareHelper.formatSaleInvoiceMessage(settings, inv, items)
                                sharePayload = phone to msg
                            }
                        }
                    },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(0.9f)
                )
                GlossyActionButton(
                    text = "حذف",
                    icon = Icons.Default.Delete,
                    isRed = true,
                    onClick = {
                        if (selectedSaleId == null) viewModel.showMessage("يرجى تحديد فاتورة لحذفها")
                        else showDeleteConfirm = true
                    },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(0.85f)
                )
            }

            AbotalalTabCard(
                tabTitle = "قائمة المبيعات",
                tabIcon = Icons.AutoMirrored.Filled.ListAlt,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(BlueHorizontalBrush)
                        .padding(horizontal = 6.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("م", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.35f), textAlign = TextAlign.Center)
                    Text("رقم الفاتورة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text("التاريخ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text("العميل", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
                    Text("المبلغ الإجمالي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.0f), textAlign = TextAlign.Center)
                    Text("العمليات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                }

                if (filteredSales.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Default.AddShoppingCart, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(54.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("لا توجد مبيعات حالياً", color = BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(filteredSales, key = { _, item -> item.id }) { idx, sale ->
                            val isSelected = selectedSaleId == sale.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFFE3EEFF) else BrandSurfaceSoft)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) BrandBluePrimary else BrandDivider,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedSaleId = if (isSelected) null else sale.id }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandNavyText, modifier = Modifier.weight(0.35f), textAlign = TextAlign.Center)
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(sale.invoiceNumber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandRedPrimary, textAlign = TextAlign.Center)
                                    Text(ShareHelper.paymentLabel(sale.paymentMethod, sale.walletName, ""), fontSize = 9.sp, color = BrandBluePrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(sale.invoiceDate, fontSize = 10.5.sp, color = BrandMutedText, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                Text(sale.customerName, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = BrandNavyText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
                                Text(AbotalalRepository.formatMoney(sale.totalAmount), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = BrandBlueDark, modifier = Modifier.weight(1.0f), textAlign = TextAlign.Center)
                                Row(modifier = Modifier.weight(0.9f), horizontalArrangement = Arrangement.Center) {
                                    IconButton(onClick = { onEditSale(sale.id) }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BrandBluePrimary, modifier = Modifier.size(15.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                viewModel.getSaleWithItems(sale.id)?.let { (inv, items) ->
                                                    val phone = customers.firstOrNull { it.id == inv.customerId }?.phone.orEmpty()
                                                    sharePayload = phone to ShareHelper.formatSaleInvoiceMessage(settings, inv, items)
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(Icons.Default.Send, contentDescription = "إرسال", tint = StatusCompletedGreen, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AbotalalTabCard(tabTitle = "إجمالي المبيعات", tabIcon = Icons.Default.MonetizationOn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandSurfaceSoft)
                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(AbotalalRepository.formatMoney(totalSalesAmount), color = BrandRedPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(settings.currency, color = BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Savings, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldCoinDark, modifier = Modifier.align(Alignment.BottomEnd).size(22.dp))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlossyActionButton(text = "رجوع", icon = Icons.AutoMirrored.Filled.Undo, onClick = { onNavigate("dashboard") }, modifier = Modifier.weight(1f))
            GlossyActionButton(text = "الرئيسية", icon = Icons.Default.Home, isRed = true, onClick = { onNavigate("dashboard") }, modifier = Modifier.weight(1f))
            GlossyActionButton(text = "المنتجات", icon = Icons.Default.Inventory2, onClick = { onNavigate("products") }, modifier = Modifier.weight(1f))
            GlossyActionButton(text = "التقارير", icon = Icons.AutoMirrored.Filled.TrendingUp, onClick = { onNavigate("reports") }, modifier = Modifier.weight(1f))
        }
    }

    if (showDatePickerFor != null) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePickerFor = null },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val formatted = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                        if (showDatePickerFor == "invoice") {
                            invoiceDateFilter = formatted
                            useDateFilter = true
                        } else {
                            fromDateFilter = formatted
                        }
                    }
                    showDatePickerFor = null
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (showDatePickerFor == "invoice") useDateFilter = false else fromDateFilter = ""
                    showDatePickerFor = null
                }) { Text("مسح الفلتر") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showAddRepDialog) {
        QuickAddPartyDialog(
            title = "إضافة مندوب مبيعات",
            nameLabel = "اسم المندوب *",
            onDismiss = { showAddRepDialog = false },
            onSave = { name, phone ->
                viewModel.addSalesRep(name, phone) { _, cleanName -> selectedRepName = cleanName }
                showAddRepDialog = false
            }
        )
    }

    if (showDeleteConfirm && selectedSaleId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color.White,
            title = { Text("تأكيد حذف الفاتورة", fontWeight = FontWeight.Bold, color = BrandRedPrimary) },
            text = { Text("سيتم حذف فاتورة المبيعات وإرجاع الكميات للمخزون وعكس القيد المحاسبي.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRedPrimary),
                    onClick = {
                        selectedSaleId?.let { viewModel.deleteSaleInvoice(it) }
                        selectedSaleId = null
                        showDeleteConfirm = false
                    }
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") } }
        )
    }

    sharePayload?.let { (phone, msg) ->
        ShareMessageDialog(
            title = "إرسال فاتورة المبيعات",
            initialPhone = phone,
            initialMessage = msg,
            onDismiss = { sharePayload = null },
            onResultMessage = { viewModel.showMessage(it) }
        )
    }
}

private data class SaleDraftRow(
    val productId: Long = 0,
    val productName: String = "",
    val imageUri: String = "",
    val qtyText: String = "1",
    val priceText: String = "0.00"
) {
    val lineTotal: Double
        get() = AbotalalRepository.round2((qtyText.toDoubleOrNull() ?: 0.0) * (priceText.toDoubleOrNull() ?: 0.0))
}

/**
 * Screenshot 7: فاتورة مبيعات جديدة (POS & New Sales Invoice Screen)
 * Shows product photos, supports Cash/Credit/Electronic Wallets + Notice Number, and WhatsApp/SMS sharing.
 */
@Composable
fun NewSaleInvoiceScreen(
    viewModel: AbotalalViewModel,
    editInvoiceId: Long?,
    onBack: () -> Unit
) {
    val products by viewModel.products.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var invoiceNumber by remember { mutableStateOf("") }
    var invoiceDate by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var productSearch by remember { mutableStateOf("") }
    var selectedCustomerId by remember { mutableLongStateOf(0L) }
    var selectedCustomerName by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("CASH") }
    var selectedWalletId by remember { mutableLongStateOf(0L) }
    var selectedWalletName by remember { mutableStateOf("") }
    var walletNoticeNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var discountPercentText by remember { mutableStateOf("0.00") }
    var taxPercentText by remember { mutableStateOf(AbotalalRepository.formatMoney(settings.defaultTaxPercent).replace(",", "")) }
    var cartRows by remember { mutableStateOf<List<SaleDraftRow>>(emptyList()) }

    var showScanner by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    var showManualItemDialog by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var isWholesaleMode by remember { mutableStateOf(false) }
    var syncEditedPrices by remember { mutableStateOf(false) }

    LaunchedEffect(editInvoiceId) {
        if (editInvoiceId != null && editInvoiceId > 0L) {
            val loaded = viewModel.getSaleWithItems(editInvoiceId)
            if (loaded != null) {
                val (inv, items) = loaded
                invoiceNumber = inv.invoiceNumber
                invoiceDate = inv.invoiceDate
                selectedCustomerId = inv.customerId
                selectedCustomerName = inv.customerName
                paymentMethod = inv.paymentMethod
                selectedWalletId = inv.walletId
                selectedWalletName = inv.walletName
                walletNoticeNumber = inv.walletNoticeNumber
                notes = inv.notes
                discountPercentText = AbotalalRepository.formatMoney(inv.discountPercent).replace(",", "")
                taxPercentText = AbotalalRepository.formatMoney(inv.taxPercent).replace(",", "")
                cartRows = items.map { item ->
                    val img = products.firstOrNull { it.id == item.productId }?.imageUri.orEmpty()
                    SaleDraftRow(
                        productId = item.productId,
                        productName = item.productName,
                        imageUri = img,
                        qtyText = AbotalalRepository.formatQty(item.quantity),
                        priceText = AbotalalRepository.formatMoney(item.unitPrice).replace(",", "")
                    )
                }
            }
        } else {
            invoiceNumber = viewModel.nextSaleNumber()
        }
    }

    fun addProductToCart(product: ProductEntity) {
        val existingIdx = cartRows.indexOfFirst { it.productId == product.id && product.id > 0L }
        if (existingIdx >= 0) {
            val updated = cartRows.toMutableList()
            val cur = updated[existingIdx]
            val newQty = (cur.qtyText.toDoubleOrNull() ?: 1.0) + 1.0
            updated[existingIdx] = cur.copy(qtyText = AbotalalRepository.formatQty(newQty))
            cartRows = updated
        } else {
            val chosenPrice = if (isWholesaleMode && product.wholesalePrice > 0.0) product.wholesalePrice else product.salePrice
            cartRows = cartRows + SaleDraftRow(
                productId = product.id,
                productName = product.name,
                imageUri = product.imageUri,
                qtyText = "1",
                priceText = AbotalalRepository.formatMoney(chosenPrice).replace(",", "")
            )
        }
    }

    val subtotal = remember(cartRows) { AbotalalRepository.round2(cartRows.sumOf { it.lineTotal }) }
    val discountPercent = discountPercentText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
    val discountAmount = AbotalalRepository.round2(subtotal * discountPercent / 100.0)
    val afterDiscount = (subtotal - discountAmount).coerceAtLeast(0.0)
    val taxPercent = taxPercentText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
    val taxAmount = AbotalalRepository.round2(afterDiscount * taxPercent / 100.0)
    val grandTotal = AbotalalRepository.round2(afterDiscount + taxAmount)

    fun buildSalePair(): Pair<SaleInvoiceEntity, List<SaleItemEntity>>? {
        if (cartRows.isEmpty()) {
            viewModel.showMessage("يرجى إضافة صنف واحد على الأقل للفاتورة")
            return null
        }
        if (paymentMethod == "WALLET" && selectedWalletName.isBlank()) {
            viewModel.showMessage("يرجى اختيار المحفظة الإلكترونية")
            return null
        }
        val inv = SaleInvoiceEntity(
            id = editInvoiceId ?: 0L,
            invoiceNumber = invoiceNumber.ifBlank { "S-00001" },
            customerId = selectedCustomerId,
            customerName = selectedCustomerName.ifBlank { "عميل نقدي" },
            invoiceDate = invoiceDate,
            status = "COMPLETED",
            paymentMethod = paymentMethod,
            walletId = selectedWalletId,
            walletName = selectedWalletName,
            walletNoticeNumber = walletNoticeNumber.trim(),
            subtotal = subtotal,
            discountPercent = discountPercent,
            discountAmount = discountAmount,
            taxPercent = taxPercent,
            taxAmount = taxAmount,
            totalAmount = grandTotal,
            notes = notes
        )
        val items = cartRows.map {
            SaleItemEntity(
                saleInvoiceId = editInvoiceId ?: 0L,
                productId = it.productId,
                productName = it.productName,
                quantity = it.qtyText.toDoubleOrNull() ?: 1.0,
                unitPrice = it.priceText.toDoubleOrNull() ?: 0.0,
                lineTotal = it.lineTotal
            )
        }
        return inv to items
    }

    val matchingSearchProducts = remember(products, productSearch) {
        if (productSearch.isBlank()) emptyList()
        else products.filter {
            it.name.contains(productSearch, ignoreCase = true) ||
                it.barcode.contains(productSearch, ignoreCase = true)
        }.take(6)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = if (editInvoiceId != null && editInvoiceId > 0L) "تعديل فاتورة مبيعات" else "فاتورة مبيعات جديدة",
            subtitle = "إدارة مبيعاتك بكل سهولة واحترافية",
            icon = Icons.Default.AddShoppingCart
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AbotalalInputField(
                    value = productSearch,
                    onValueChange = { productSearch = it },
                    placeholder = "ابحث عن منتج ...",
                    leadingIcon = Icons.Default.Search,
                    modifier = Modifier.weight(1.3f)
                )
                GlossyActionButton(
                    text = "ماسح الباركود",
                    icon = Icons.Default.QrCodeScanner,
                    onClick = { showScanner = true },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(0.95f)
                )
                GlossyActionButton(
                    text = "رجوع",
                    icon = Icons.AutoMirrored.Filled.Undo,
                    onClick = onBack,
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(0.65f)
                )
            }

            if (matchingSearchProducts.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(6.dp)) {
                        matchingSearchProducts.forEach { prod ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        addProductToCart(prod)
                                        productSearch = ""
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProductThumbnailBox(imageUri = prod.imageUri, name = prod.name, size = 36)
                                Spacer(Modifier.width(8.dp))
                                Text(prod.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text(
                                    "${AbotalalRepository.formatMoney(prod.salePrice)} ${settings.currency} | متاح: ${AbotalalRepository.formatQty(prod.currentQuantity)}",
                                    color = BrandBluePrimary,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    modifier = Modifier
                        .weight(1.55f)
                        .height(106.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showProductPicker = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Default.ShoppingBag, contentDescription = null, tint = BrandBlueSky.copy(alpha = 0.7f), modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("اختر منتجاً أو امسح الباركود", color = BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
                    }
                }

                Card(
                    modifier = Modifier.weight(0.95f).height(106.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp)) {
                                val widths = listOf(4f, 2f, 6f, 3f, 5f, 2f, 6f, 4f, 3f, 5f)
                                var x = 8f
                                val step = (size.width - 16f) / widths.size
                                widths.forEach { bw ->
                                    drawRect(color = BrandNavyText, topLeft = Offset(x, 4f), size = Size(bw, size.height - 8f))
                                    x += step
                                }
                                drawLine(color = BrandRedPrimary, start = Offset(0f, size.height / 2f), end = Offset(size.width, size.height / 2f), strokeWidth = 3.5f)
                            }
                        }
                        GlossyActionButton(
                            text = "مسح الآن",
                            icon = Icons.Default.QrCodeScanner,
                            isRed = true,
                            onClick = { showScanner = true },
                            verticalLayout = false,
                            compactHorizontal = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Price Mode & Sync Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = !isWholesaleMode,
                    onClick = { isWholesaleMode = false },
                    label = { Text("سعر التجزئة", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                FilterChip(
                    selected = isWholesaleMode,
                    onClick = { isWholesaleMode = true },
                    label = { Text("سعر الجملة", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = syncEditedPrices,
                    onClick = { syncEditedPrices = !syncEditedPrices },
                    leadingIcon = { Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("مزامنة الأسعار", fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                )
            }

            // Invoice Items Table Card (displays product images!)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(BlueHorizontalBrush).padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("م", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.35f), textAlign = TextAlign.Center)
                        Text("الصنف", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, modifier = Modifier.weight(1.5f), textAlign = TextAlign.Center)
                        Text("الكمية", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, modifier = Modifier.weight(0.75f), textAlign = TextAlign.Center)
                        Text("سعر الوحدة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.95f), textAlign = TextAlign.Center)
                        Text("الإجمالي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, modifier = Modifier.weight(0.95f), textAlign = TextAlign.Center)
                        Text("حذف", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.55f), textAlign = TextAlign.Center)
                    }

                    if (cartRows.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = null, tint = BrandBlueBorder, modifier = Modifier.size(54.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("لا توجد أصناف في الفاتورة", color = BrandMutedText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    } else {
                        cartRows.forEachIndexed { idx, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("${idx + 1}", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 11.5.sp, modifier = Modifier.weight(0.35f), textAlign = TextAlign.Center)
                                Row(
                                    modifier = Modifier.weight(1.5f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (row.imageUri.isNotBlank()) {
                                        ProductThumbnailBox(imageUri = row.imageUri, name = row.productName, size = 28)
                                    }
                                    Text(
                                        row.productName,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandNavyText,
                                        fontSize = 11.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                AbotalalInputField(
                                    value = row.qtyText,
                                    onValueChange = { txt ->
                                        val updated = cartRows.toMutableList()
                                        updated[idx] = row.copy(qtyText = txt)
                                        cartRows = updated
                                    },
                                    placeholder = "1",
                                    keyboardType = KeyboardType.Decimal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.75f)
                                )
                                AbotalalInputField(
                                    value = row.priceText,
                                    onValueChange = { txt ->
                                        val updated = cartRows.toMutableList()
                                        updated[idx] = row.copy(priceText = txt)
                                        cartRows = updated
                                    },
                                    placeholder = "0.00",
                                    keyboardType = KeyboardType.Decimal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.95f)
                                )
                                Text(
                                    text = AbotalalRepository.formatMoney(row.lineTotal),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandBlueDark,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(0.95f),
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RedGradientBrush)
                                        .clickable { cartRows = cartRows.filterIndexed { i, _ -> i != idx } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color.White, modifier = Modifier.size(17.dp))
                                }
                            }
                            HorizontalDivider(color = BrandDivider)
                        }
                    }
                }
            }

            // Payment Method: Cash / Credit / Electronic Wallets + Notice Number
            PaymentMethodCard(
                paymentMethod = paymentMethod,
                onPaymentMethodChange = { paymentMethod = it },
                wallets = wallets,
                selectedWalletId = selectedWalletId,
                selectedWalletName = selectedWalletName,
                onSelectWallet = { w ->
                    selectedWalletId = w.id
                    selectedWalletName = w.name
                },
                noticeNumber = walletNoticeNumber,
                onNoticeNumberChange = { walletNoticeNumber = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalTabCard(tabTitle = "العميل", tabIcon = Icons.Default.Person) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AbotalalDropdownSelector(
                                selectedLabel = selectedCustomerName,
                                placeholder = "اختر العميل ...",
                                options = listOf("عميل نقدي") + customers.map { it.name },
                                onSelect = { idx, name ->
                                    if (idx == 0) {
                                        selectedCustomerId = 0L
                                        selectedCustomerName = "عميل نقدي"
                                    } else {
                                        selectedCustomerId = customers[idx - 1].id
                                        selectedCustomerName = name
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BlueGradientBrush)
                                    .clickable { showAddCustomerDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = "إضافة عميل", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    AbotalalTabCard(tabTitle = "ملاحظات الفاتورة", tabIcon = Icons.Default.EditNote) {
                        AbotalalInputField(value = notes, onValueChange = { notes = it }, placeholder = "أدخل ملاحظات الفاتورة ...")
                    }
                }

                Card(
                    modifier = Modifier.weight(0.95f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المجموع الفرعي", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.sp)
                            Text(AbotalalRepository.formatMoney(subtotal), fontWeight = FontWeight.ExtraBold, color = BrandBlueDark, fontSize = 13.sp)
                        }
                        HorizontalDivider(color = BrandDivider)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("الخصم (%)", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.sp)
                            AbotalalInputField(
                                value = discountPercentText,
                                onValueChange = { discountPercentText = it },
                                placeholder = "0.00",
                                keyboardType = KeyboardType.Decimal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(74.dp)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("الضريبة (%)", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 12.sp)
                            AbotalalInputField(
                                value = taxPercentText,
                                onValueChange = { taxPercentText = it },
                                placeholder = "0.00",
                                keyboardType = KeyboardType.Decimal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(74.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BlueHorizontalBrush)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الإجمالي الكلي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text(AbotalalRepository.formatMoney(grandTotal), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        // Bottom Action Buttons (including WhatsApp/SMS Send)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            GlossyActionButton(
                text = "إضافة\nيدوي",
                icon = Icons.Default.Add,
                onClick = { showManualItemDialog = true },
                compactHorizontal = true,
                modifier = Modifier.weight(0.9f)
            )
            GlossyActionButton(
                text = "إلغاء\nالفاتورة",
                icon = Icons.Default.Delete,
                isRed = true,
                onClick = {
                    cartRows = emptyList()
                    notes = ""
                    onBack()
                },
                compactHorizontal = true,
                modifier = Modifier.weight(0.95f)
            )
            GlossyActionButton(
                text = "حفظ\nالفاتورة",
                icon = Icons.Default.Description,
                onClick = {
                    val pair = buildSalePair() ?: return@GlossyActionButton
                    if (syncEditedPrices) {
                        cartRows.forEach { row ->
                            if (row.productId > 0L) {
                                val p = products.firstOrNull { it.id == row.productId }
                                val editedPrice = row.priceText.toDoubleOrNull() ?: 0.0
                                if (p != null && editedPrice > 0.0) {
                                    viewModel.updateProductPrices(
                                        productId = p.id,
                                        purchasePrice = p.purchasePrice,
                                        salePrice = if (!isWholesaleMode) editedPrice else p.salePrice,
                                        wholesalePrice = if (isWholesaleMode) editedPrice else p.wholesalePrice,
                                        silent = true
                                    )
                                }
                            }
                        }
                    }
                    viewModel.saveSaleInvoice(pair.first, pair.second) { onBack() }
                },
                compactHorizontal = true,
                modifier = Modifier.weight(1f).testTag("save_sale_btn")
            )
            GlossyActionButton(
                text = "إرسال\nواتساب/SMS",
                icon = Icons.Default.Send,
                onClick = { if (buildSalePair() != null) showShareDialog = true },
                compactHorizontal = true,
                modifier = Modifier.weight(1f)
            )
            GlossyActionButton(
                text = "طباعة\nالفاتورة",
                icon = Icons.Default.Print,
                onClick = {
                    val pair = buildSalePair() ?: return@GlossyActionButton
                    PrintHelper.printSaleInvoice(context, settings, pair.first, pair.second)
                },
                compactHorizontal = true,
                modifier = Modifier.weight(0.95f)
            )
        }

        AbotalalWaveFooter(text = "ABOTALAL SOFT .. الحل الأمثل لإدارة أعمالك")
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { code ->
                showScanner = false
                scope.launch {
                    val found = viewModel.findProductByBarcode(code)
                    if (found != null) {
                        addProductToCart(found)
                        viewModel.showMessage("تمت إضافة: ${found.name}")
                    } else {
                        viewModel.showMessage("لم يتم العثور على منتج بالباركود: $code")
                    }
                }
            },
            onDismiss = { showScanner = false }
        )
    }

    if (showProductPicker) {
        Dialog(onDismissRequest = { showProductPicker = false }) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp).heightIn(max = 430.dp)) {
                    Text("اختر منتجاً للإضافة", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    if (products.isEmpty()) {
                        Text("لا توجد منتجات مسجلة. أضف منتجات أولاً من قسم المنتجات أو استخدم الإضافة اليدوية.", color = BrandMutedText, fontSize = 13.sp)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(products) { _, prod ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BrandSurfaceSoft)
                                        .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            addProductToCart(prod)
                                            showProductPicker = false
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductThumbnailBox(imageUri = prod.imageUri, name = prod.name, size = 44)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(prod.name, fontWeight = FontWeight.Bold, color = BrandNavyText)
                                        Text("المتوفر: ${AbotalalRepository.formatQty(prod.currentQuantity)} ${prod.unitName}", fontSize = 11.5.sp, color = BrandMutedText)
                                    }
                                    Text("${AbotalalRepository.formatMoney(prod.salePrice)} ${settings.currency}", fontWeight = FontWeight.ExtraBold, color = BrandBluePrimary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showProductPicker = false }, modifier = Modifier.align(Alignment.End)) { Text("إغلاق") }
                }
            }
        }
    }

    if (showManualItemDialog) {
        var itemName by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("1") }
        var price by remember { mutableStateOf("0.00") }
        AlertDialog(
            onDismissRequest = { showManualItemDialog = false },
            containerColor = Color.White,
            title = { Text("إضافة صنف يدوي", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbotalalInputField(value = itemName, onValueChange = { itemName = it }, placeholder = "اسم الصنف *")
                    AbotalalInputField(value = qty, onValueChange = { qty = it }, placeholder = "الكمية", keyboardType = KeyboardType.Decimal)
                    AbotalalInputField(value = price, onValueChange = { price = it }, placeholder = "سعر الوحدة", keyboardType = KeyboardType.Decimal)
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBluePrimary),
                    onClick = {
                        if (itemName.isNotBlank()) {
                            cartRows = cartRows + SaleDraftRow(0L, itemName.trim(), "", qty, price)
                            showManualItemDialog = false
                        }
                    }
                ) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showManualItemDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showAddCustomerDialog) {
        QuickAddPartyDialog(
            title = "إضافة عميل جديد",
            nameLabel = "اسم العميل *",
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone ->
                viewModel.addCustomer(name, phone) { id, cleanName ->
                    selectedCustomerId = id
                    selectedCustomerName = cleanName
                }
                showAddCustomerDialog = false
            }
        )
    }

    if (showShareDialog) {
        val pair = buildSalePair()
        if (pair != null) {
            val custPhone = customers.firstOrNull { it.id == selectedCustomerId }?.phone.orEmpty()
            ShareMessageDialog(
                title = "إرسال فاتورة المبيعات",
                initialPhone = custPhone,
                initialMessage = ShareHelper.formatSaleInvoiceMessage(settings, pair.first, pair.second),
                onDismiss = { showShareDialog = false },
                onResultMessage = { viewModel.showMessage(it) }
            )
        }
    }
}

@Composable
private fun ProductThumbnailBox(imageUri: String, name: String, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(BrandBlueCardTint)
            .border(1.dp, BrandBlueBorder, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (imageUri.isNotBlank()) {
            AsyncImage(
                model = Uri.parse(imageUri),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Default.Inventory2, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size((size * 0.55f).dp))
        }
    }
}
