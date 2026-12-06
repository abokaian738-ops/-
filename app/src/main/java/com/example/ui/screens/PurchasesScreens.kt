package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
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
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Screenshot 2: المشتريات (Purchases List Screen)
 */
@Composable
fun PurchasesListScreen(
    viewModel: AbotalalViewModel,
    onNavigate: (String) -> Unit,
    onNewPurchase: () -> Unit,
    onEditPurchase: (Long) -> Unit
) {
    val purchases by viewModel.purchases.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var selectedPurchaseId by remember { mutableStateOf<Long?>(null) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var sharePayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filteredPurchases = remember(purchases, searchQuery, statusFilter) {
        purchases.filter { inv ->
            val matchesSearch = searchQuery.isBlank() ||
                inv.invoiceNumber.contains(searchQuery, ignoreCase = true) ||
                inv.supplierName.contains(searchQuery, ignoreCase = true)
            val matchesStatus = statusFilter == "ALL" || inv.status == statusFilter
            matchesSearch && matchesStatus
        }
    }

    val totalPurchasesAmount = remember(filteredPurchases) {
        filteredPurchases.filter { it.status != "CANCELLED" }.sumOf { it.totalAmount }
    }

    val intFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "المشتريات",
            subtitle = "إدارة مشترياتك بكل سهولة",
            icon = Icons.Default.AddShoppingCart,
            showSubLogoTagline = true,
            onLogoClick = { onNavigate("dashboard") }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PurchaseSummaryCard(
                        value = intFmt.format(suppliers.size),
                        label = "عدد الموردين",
                        icon = Icons.Default.Groups,
                        valueColor = BrandBlueDark,
                        modifier = Modifier.weight(1f)
                    )
                    PurchaseSummaryCard(
                        value = AbotalalRepository.formatQty(totalPurchasesAmount),
                        label = "إجمالي المشتريات",
                        icon = Icons.Default.MonetizationOn,
                        valueColor = BrandBlueDark,
                        iconTint = GoldCoinDark,
                        modifier = Modifier.weight(1f)
                    )
                    PurchaseSummaryCard(
                        value = intFmt.format(purchases.size),
                        label = "عدد الفواتير",
                        icon = Icons.Default.Receipt,
                        valueColor = BrandRedPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AbotalalInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "البحث برقم الفاتورة أو اسم المورد ...",
                    leadingIcon = Icons.Default.Search,
                    modifier = Modifier.weight(1f)
                )
                GlossyActionButton(
                    text = "تصفية متقدمة",
                    icon = Icons.Default.FilterAlt,
                    onClick = { showFilterDialog = true },
                    verticalLayout = false,
                    compactHorizontal = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlossyActionButton(
                    text = "فاتورة جديدة",
                    icon = Icons.Default.Add,
                    isRed = true,
                    onClick = onNewPurchase,
                    modifier = Modifier.weight(1f).testTag("new_purchase_btn")
                )
                GlossyActionButton(
                    text = "طباعة",
                    icon = Icons.Default.Print,
                    onClick = {
                        val targetId = selectedPurchaseId ?: filteredPurchases.firstOrNull()?.id
                        if (targetId == null) {
                            viewModel.showMessage("لا توجد فاتورة للطباعة")
                        } else {
                            scope.launch {
                                val data = viewModel.getPurchaseWithItems(targetId)
                                if (data != null) {
                                    PrintHelper.printPurchaseInvoice(context, settings, data.first, data.second)
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(0.85f)
                )
                GlossyActionButton(
                    text = "إرسال",
                    icon = Icons.Default.Send,
                    onClick = {
                        val targetId = selectedPurchaseId ?: filteredPurchases.firstOrNull()?.id
                        if (targetId == null) {
                            viewModel.showMessage("يرجى تحديد فاتورة للإرسال")
                        } else {
                            scope.launch {
                                val data = viewModel.getPurchaseWithItems(targetId)
                                if (data != null) {
                                    val suppPhone = suppliers.firstOrNull { it.id == data.first.supplierId }?.phone.orEmpty()
                                    val msg = ShareHelper.formatPurchaseInvoiceMessage(settings, data.first, data.second)
                                    sharePayload = suppPhone to msg
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(0.85f)
                )
                GlossyActionButton(
                    text = "تعديل",
                    icon = Icons.Default.Edit,
                    onClick = {
                        val targetId = selectedPurchaseId ?: filteredPurchases.firstOrNull()?.id
                        if (targetId == null) {
                            viewModel.showMessage("يرجى تحديد فاتورة للتعديل")
                        } else {
                            onEditPurchase(targetId)
                        }
                    },
                    modifier = Modifier.weight(0.85f)
                )
                GlossyActionButton(
                    text = "حذف",
                    icon = Icons.Default.Delete,
                    isRed = true,
                    onClick = {
                        if (selectedPurchaseId == null) {
                            viewModel.showMessage("يرجى تحديد فاتورة لحذفها")
                        } else {
                            showDeleteConfirm = true
                        }
                    },
                    modifier = Modifier.weight(0.85f)
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (filteredPurchases.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, BrandBlueBorder)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = BrandBlueSky, modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("لا توجد فواتير مشتريات حالياً", color = BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("اضغط على زر \"فاتورة جديدة\" لإضافة أول فاتورة", color = BrandMutedText, fontSize = 12.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredPurchases, key = { it.id }) { invoice ->
                            val isSelected = selectedPurchaseId == invoice.id
                            PurchaseInvoiceRowCard(
                                invoice = invoice,
                                currency = settings.currency,
                                isSelected = isSelected,
                                onSelect = { selectedPurchaseId = if (isSelected) null else invoice.id },
                                onOpen = { onEditPurchase(invoice.id) }
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text("إجمالي المشتريات الكلي", color = BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(AbotalalRepository.formatMoney(totalPurchasesAmount), color = BrandRedPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(settings.currency, color = BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(38.dp))
                }
            }
        }

        AbotalalBottomNavBar(activeRoute = "purchases", onNavigate = onNavigate)
    }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            containerColor = Color.White,
            title = { Text("تصفية فواتير المشتريات", fontWeight = FontWeight.Bold, color = BrandNavyText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ALL" to "جميع الحالات",
                        "COMPLETED" to "مكتملة",
                        "PENDING" to "قيد المراجعة",
                        "CANCELLED" to "ملغاة"
                    ).forEach { (code, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { statusFilter = code; showFilterDialog = false }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = statusFilter == code, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(label, color = BrandNavyText, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFilterDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showDeleteConfirm && selectedPurchaseId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color.White,
            title = { Text("تأكيد الحذف", fontWeight = FontWeight.Bold, color = BrandRedPrimary) },
            text = { Text("هل أنت متأكد من حذف الفاتورة المحددة؟ سيتم عكس أثرها على المخزون والصندوق.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRedPrimary),
                    onClick = {
                        selectedPurchaseId?.let { viewModel.deletePurchaseInvoice(it) }
                        selectedPurchaseId = null
                        showDeleteConfirm = false
                    }
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") } }
        )
    }

    sharePayload?.let { (phone, msg) ->
        ShareMessageDialog(
            title = "إرسال فاتورة المشتريات",
            initialPhone = phone,
            initialMessage = msg,
            onDismiss = { sharePayload = null },
            onResultMessage = { viewModel.showMessage(it) }
        )
    }
}

@Composable
private fun PurchaseSummaryCard(
    value: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    valueColor: Color,
    modifier: Modifier = Modifier,
    iconTint: Color = BrandBluePrimary
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BrandBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(6.dp))
                Text(text = value, color = valueColor, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier.fillMaxWidth().background(BrandBlueCardTint).padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = label, color = BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PurchaseInvoiceRowCard(
    invoice: PurchaseInvoiceEntity,
    currency: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit
) {
    val (statusText, statusColor, statusIcon) = when (invoice.status) {
        "PENDING" -> Triple("قيد المراجعة", StatusPendingOrange, Icons.Default.Schedule)
        "CANCELLED" -> Triple("ملغاة", StatusCancelledGray, Icons.Default.Cancel)
        else -> Triple("مكتملة", StatusCompletedGreen, Icons.Default.CheckCircle)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFFEAF3FF) else Color.White),
        border = BorderStroke(width = if (isSelected) 2.dp else 1.dp, color = if (isSelected) BrandBluePrimary else BrandBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.Business, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1.1f)) {
                Text("المورد", color = BrandMutedText, fontSize = 10.sp)
                Text(invoice.supplierName, color = BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ShareHelper.paymentLabel(invoice.paymentMethod, invoice.walletName, ""), color = BrandBluePrimary, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Box(Modifier.width(1.dp).height(36.dp).background(BrandDivider))
            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(0.95f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("رقم الفاتورة", color = BrandRedPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(invoice.invoiceNumber, color = BrandRedPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, maxLines = 1)
            }

            Box(Modifier.width(1.dp).height(36.dp).background(BrandDivider))
            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1.05f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("إجمالي الفاتورة", color = BrandRedPrimary, fontSize = 10.sp)
                Text("${AbotalalRepository.formatMoney(invoice.totalAmount)} $currency", color = BrandBlueDark, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1)
            }

            Spacer(Modifier.width(5.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(statusColor).padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = statusText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Spacer(Modifier.width(3.dp))
                    Icon(statusIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(text = invoice.invoiceDate, color = BrandNavyText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            IconButton(onClick = onOpen, modifier = Modifier.size(30.dp)) {
                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "فتح الفاتورة", tint = BrandBlueDark)
            }
        }
    }
}

private data class PurchaseDraftRow(
    val productId: Long = 0,
    val productName: String = "",
    val qtyText: String = "1",
    val priceText: String = "0.00",
    val existingImageUri: String = "",
    val hasPreExistingImage: Boolean = false
) {
    val lineTotal: Double
        get() = AbotalalRepository.round2((qtyText.toDoubleOrNull() ?: 0.0) * (priceText.toDoubleOrNull() ?: 0.0))
}

/**
 * Screenshot 3: فاتورة مشتريات جديدة (New / Edit Purchase Invoice Screen)
 * Includes optional product image picker (detecting if image already exists) and Cash/Credit/E-Wallet payment.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewPurchaseInvoiceScreen(
    viewModel: AbotalalViewModel,
    editInvoiceId: Long?,
    onBack: () -> Unit
) {
    val suppliers by viewModel.suppliers.collectAsState()
    val products by viewModel.products.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var invoiceNumber by remember { mutableStateOf("") }
    var invoiceDate by remember { mutableStateOf(AbotalalRepository.todayFormatted()) }
    var selectedSupplierId by remember { mutableLongStateOf(0L) }
    var selectedSupplierName by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("COMPLETED") }
    var paymentMethod by remember { mutableStateOf("CASH") }
    var selectedWalletId by remember { mutableLongStateOf(0L) }
    var selectedWalletName by remember { mutableStateOf("") }
    var walletNoticeNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var discountPercentText by remember { mutableStateOf("0") }
    var rows by remember { mutableStateOf(listOf(PurchaseDraftRow())) }

    var pendingPhotoRowIndex by remember { mutableIntStateOf(-1) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddSupplierDialog by remember { mutableStateOf(false) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && pendingPhotoRowIndex in rows.indices) {
            val row = rows[pendingPhotoRowIndex]
            val uriStr = uri.toString()
            val updated = rows.toMutableList()
            updated[pendingPhotoRowIndex] = row.copy(existingImageUri = uriStr, hasPreExistingImage = true)
            rows = updated
            if (row.productId > 0L) {
                viewModel.attachProductImage(row.productId, uriStr)
            }
        }
        pendingPhotoRowIndex = -1
    }

    LaunchedEffect(editInvoiceId) {
        if (editInvoiceId != null && editInvoiceId > 0L) {
            val loaded = viewModel.getPurchaseWithItems(editInvoiceId)
            if (loaded != null) {
                val (inv, items) = loaded
                invoiceNumber = inv.invoiceNumber
                invoiceDate = inv.invoiceDate
                selectedSupplierId = inv.supplierId
                selectedSupplierName = inv.supplierName
                status = inv.status
                paymentMethod = inv.paymentMethod
                selectedWalletId = inv.walletId
                selectedWalletName = inv.walletName
                walletNoticeNumber = inv.walletNoticeNumber
                notes = inv.notes
                discountPercentText = AbotalalRepository.formatQty(inv.discountPercent)
                rows = items.map { item ->
                    val prod = products.firstOrNull { it.id == item.productId }
                    PurchaseDraftRow(
                        productId = item.productId,
                        productName = item.productName,
                        qtyText = AbotalalRepository.formatQty(item.quantity),
                        priceText = AbotalalRepository.formatMoney(item.purchasePrice).replace(",", ""),
                        existingImageUri = prod?.imageUri.orEmpty(),
                        hasPreExistingImage = !prod?.imageUri.isNullOrBlank()
                    )
                }.ifEmpty { listOf(PurchaseDraftRow()) }
            }
        } else {
            invoiceNumber = viewModel.nextPurchaseNumber()
        }
    }

    val itemsSubtotal = remember(rows) { AbotalalRepository.round2(rows.sumOf { it.lineTotal }) }
    val discountPercent = discountPercentText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
    val discountAmount = AbotalalRepository.round2(itemsSubtotal * discountPercent / 100.0)
    val grandTotal = AbotalalRepository.round2((itemsSubtotal - discountAmount).coerceAtLeast(0.0))

    fun buildInvoicePair(): Pair<PurchaseInvoiceEntity, List<PurchaseItemEntity>>? {
        val validRows = rows.filter { it.productName.isNotBlank() && (it.qtyText.toDoubleOrNull() ?: 0.0) > 0.0 }
        if (validRows.isEmpty()) {
            viewModel.showMessage("يرجى اختيار منتج واحد على الأقل بكمية صحيحة")
            return null
        }
        if (paymentMethod == "WALLET" && selectedWalletName.isBlank()) {
            viewModel.showMessage("يرجى اختيار المحفظة الإلكترونية")
            return null
        }
        val supplierLabel = selectedSupplierName.ifBlank { "مورد عام" }
        val inv = PurchaseInvoiceEntity(
            id = editInvoiceId ?: 0L,
            invoiceNumber = invoiceNumber.ifBlank { "P-00001" },
            supplierId = selectedSupplierId,
            supplierName = supplierLabel,
            invoiceDate = invoiceDate,
            status = status,
            paymentMethod = paymentMethod,
            walletId = selectedWalletId,
            walletName = selectedWalletName,
            walletNoticeNumber = walletNoticeNumber.trim(),
            subtotal = itemsSubtotal,
            discountPercent = discountPercent,
            discountAmount = discountAmount,
            totalAmount = grandTotal,
            notes = notes
        )
        val itemEntities = validRows.map {
            PurchaseItemEntity(
                purchaseInvoiceId = editInvoiceId ?: 0L,
                productId = it.productId,
                productName = it.productName,
                quantity = it.qtyText.toDoubleOrNull() ?: 1.0,
                purchasePrice = it.priceText.toDoubleOrNull() ?: 0.0,
                lineTotal = it.lineTotal
            )
        }
        return inv to itemEntities
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = if (editInvoiceId != null && editInvoiceId > 0L) "تعديل فاتورة مشتريات" else "فاتورة مشتريات جديدة",
            subtitle = "إدارة المشتريات بكل سهولة واحترافية",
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
            AbotalalTabCard(tabTitle = "المورد", tabIcon = Icons.Default.Groups) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbotalalDropdownSelector(
                        selectedLabel = selectedSupplierName,
                        placeholder = "اختر المورد ...",
                        options = suppliers.map { it.name },
                        onSelect = { idx, name ->
                            selectedSupplierId = suppliers[idx].id
                            selectedSupplierName = name
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BlueGradientBrush)
                            .clickable { showAddSupplierDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "إضافة مورد", tint = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AbotalalTabCard(tabTitle = "تاريخ الفاتورة", tabIcon = Icons.Default.CalendarMonth, modifier = Modifier.weight(1f)) {
                    AbotalalInputField(
                        value = invoiceDate,
                        onValueChange = {},
                        placeholder = "2026/12/05",
                        leadingIcon = Icons.Default.CalendarToday,
                        readOnly = true,
                        onClick = { showDatePicker = true }
                    )
                }
                AbotalalTabCard(tabTitle = "رقم الفاتورة", tabIcon = Icons.Default.Description, modifier = Modifier.weight(1f)) {
                    AbotalalInputField(
                        value = invoiceNumber,
                        onValueChange = { invoiceNumber = it },
                        placeholder = "P-00001",
                        leadingIcon = Icons.Default.Tag
                    )
                }
            }

            // Payment Method: Cash / Credit / Electronic Wallet + Notice Number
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

            AbotalalTabCard(tabTitle = "ملاحظات وحالة الفاتورة", tabIcon = Icons.Default.EditNote) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AbotalalInputField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = "أدخل ملاحظات الفاتورة ...",
                        leadingIcon = Icons.Default.Edit
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("COMPLETED" to "مكتملة", "PENDING" to "قيد المراجعة", "CANCELLED" to "ملغاة").forEach { (code, label) ->
                            FilterChip(
                                selected = status == code,
                                onClick = { status = code },
                                label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandBluePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // Card: المنتج (Line Items Table + Optional Product Photo check/add)
            AbotalalTabCard(tabTitle = "المنتج وصورة الصنف (اختياري)", tabIcon = Icons.Default.Inventory2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(BlueHorizontalBrush)
                        .padding(horizontal = 4.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("صورة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, modifier = Modifier.width(42.dp), textAlign = TextAlign.Center)
                    Text("المنتج", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1.5f), textAlign = TextAlign.Center)
                    Text("الكمية", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.75f), textAlign = TextAlign.Center)
                    Text("السعر", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.95f), textAlign = TextAlign.Center)
                    Text("الإجمالي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(34.dp))
                }

                Spacer(Modifier.height(6.dp))

                rows.forEachIndexed { index, row ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Optional product image thumbnail/picker with check if already added
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BrandSurfaceSoft)
                                    .border(
                                        1.5.dp,
                                        if (row.hasPreExistingImage) StatusCompletedGreen else BrandBlueBorder,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        if (row.productId <= 0L) {
                                            viewModel.showMessage("اختر المنتج أولاً لإضافة صورته أو التحقق منها")
                                        } else {
                                            if (row.hasPreExistingImage) {
                                                viewModel.showMessage("هذا المنتج لديه صورة مضافة مسبقاً في التطبيق — يمكنك استبدالها أو إبقائها")
                                            }
                                            pendingPhotoRowIndex = index
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (row.existingImageUri.isNotBlank()) {
                                    AsyncImage(
                                        model = Uri.parse(row.existingImageUri),
                                        contentDescription = row.productName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(StatusCompletedGreen),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AddAPhoto,
                                        contentDescription = "إضافة صورة",
                                        tint = BrandBluePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AbotalalDropdownSelector(
                                selectedLabel = row.productName,
                                placeholder = "اختر المنتج ...",
                                options = products.map { it.name },
                                onSelect = { pIdx, name ->
                                    val prod = products[pIdx]
                                    val hasImg = prod.imageUri.isNotBlank()
                                    if (hasImg) {
                                        viewModel.showMessage("تم تحميل صورة \"${prod.name}\" المضافة مسبقاً")
                                    }
                                    val updated = rows.toMutableList()
                                    updated[index] = row.copy(
                                        productId = prod.id,
                                        productName = name,
                                        priceText = AbotalalRepository.formatMoney(prod.purchasePrice).replace(",", ""),
                                        existingImageUri = prod.imageUri,
                                        hasPreExistingImage = hasImg
                                    )
                                    rows = updated
                                },
                                modifier = Modifier.weight(1.5f)
                            )
                            AbotalalInputField(
                                value = row.qtyText,
                                onValueChange = { txt ->
                                    val updated = rows.toMutableList()
                                    updated[index] = row.copy(qtyText = txt)
                                    rows = updated
                                },
                                placeholder = "1",
                                keyboardType = KeyboardType.Decimal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.75f)
                            )
                            AbotalalInputField(
                                value = row.priceText,
                                onValueChange = { txt ->
                                    val updated = rows.toMutableList()
                                    updated[index] = row.copy(priceText = txt)
                                    rows = updated
                                },
                                placeholder = "0.00",
                                keyboardType = KeyboardType.Decimal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.95f)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(0.9f)
                                    .defaultMinSize(minHeight = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BrandSurfaceSoft)
                                    .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(AbotalalRepository.formatMoney(row.lineTotal), color = BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RedGradientBrush)
                                    .clickable {
                                        rows = if (rows.size > 1) rows.filterIndexed { i, _ -> i != index } else listOf(PurchaseDraftRow())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف الصنف", tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                        }
                        if (row.hasPreExistingImage && row.productName.isNotBlank()) {
                            Text(
                                text = "✓ صورة \"${row.productName}\" مسجلة مسبقاً وتظهر في المبيعات",
                                color = StatusCompletedGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 46.dp, bottom = 2.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "✓ يمكنك تعديل سعر الشراء مباشرة لكل صنف وسيتزامن تلقائياً مع بطاقة المنتج عند الحفظ",
                    color = BrandBlueDark,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlossyActionButton(
                        text = "إضافة صنف",
                        icon = Icons.Default.Add,
                        onClick = { rows = rows + PurchaseDraftRow() },
                        verticalLayout = false
                    )
                    Spacer(Modifier.width(12.dp))
                    GlossyActionButton(
                        text = "تفريغ النموذج",
                        icon = Icons.Default.Refresh,
                        isRed = true,
                        onClick = {
                            rows = listOf(PurchaseDraftRow())
                            notes = ""
                            discountPercentText = "0"
                        },
                        verticalLayout = false
                    )
                }
            }

            AbotalalTabCard(tabTitle = "الإجماليات", tabIcon = Icons.Default.Calculate) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SummaryRowLine("إجمالي الأصناف", AbotalalRepository.formatMoney(itemsSubtotal))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("خصم عام (%)", color = BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            AbotalalInputField(
                                value = discountPercentText,
                                onValueChange = { discountPercentText = it },
                                placeholder = "0",
                                trailingText = "%",
                                keyboardType = KeyboardType.Decimal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(110.dp)
                            )
                        }
                        SummaryRowLine("مبلغ الخصم", AbotalalRepository.formatMoney(discountAmount))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BlueHorizontalBrush)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("المبلغ الإجمالي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(AbotalalRepository.formatMoney(grandTotal), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.75f)
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandBlueCardTint)
                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(64.dp))
                    }
                }
            }
        }

        // Bottom Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlossyActionButton(text = "رجوع", icon = Icons.AutoMirrored.Filled.Undo, onClick = onBack, modifier = Modifier.weight(0.85f))
            GlossyActionButton(
                text = "حفظ",
                icon = Icons.Default.Save,
                isRed = true,
                onClick = {
                    val pair = buildInvoicePair() ?: return@GlossyActionButton
                    viewModel.savePurchaseInvoice(pair.first, pair.second) { onBack() }
                },
                modifier = Modifier.weight(1f).testTag("save_purchase_btn")
            )
            GlossyActionButton(
                text = "معاينة",
                icon = Icons.Default.Description,
                onClick = { if (buildInvoicePair() != null) showPreviewDialog = true },
                modifier = Modifier.weight(0.9f)
            )
            GlossyActionButton(
                text = "إرسال",
                icon = Icons.Default.Send,
                onClick = { if (buildInvoicePair() != null) showShareDialog = true },
                modifier = Modifier.weight(0.9f)
            )
            GlossyActionButton(
                text = "طباعة",
                icon = Icons.Default.Print,
                onClick = {
                    val pair = buildInvoicePair() ?: return@GlossyActionButton
                    PrintHelper.printPurchaseInvoice(context, settings, pair.first, pair.second)
                },
                modifier = Modifier.weight(0.9f)
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        invoiceDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("تأكيد") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") } }
        ) { DatePicker(state = datePickerState) }
    }

    if (showAddSupplierDialog) {
        QuickAddPartyDialog(
            title = "إضافة مورد جديد",
            nameLabel = "اسم المورد *",
            onDismiss = { showAddSupplierDialog = false },
            onSave = { name, phone ->
                viewModel.addSupplier(name, phone) { id, cleanName ->
                    selectedSupplierId = id
                    selectedSupplierName = cleanName
                }
                showAddSupplierDialog = false
            }
        )
    }

    if (showPreviewDialog) {
        val pair = buildInvoicePair()
        if (pair != null) {
            Dialog(onDismissRequest = { showPreviewDialog = false }) {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("معاينة فاتورة المشتريات", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BrandBlueDark)
                        Text("رقم الفاتورة: ${pair.first.invoiceNumber}", fontSize = 13.sp)
                        Text("المورد: ${pair.first.supplierName}", fontSize = 13.sp)
                        Text("طريقة الدفع: ${ShareHelper.paymentLabel(pair.first.paymentMethod, pair.first.walletName, pair.first.walletNoticeNumber)}", fontSize = 13.sp)
                        HorizontalDivider()
                        pair.second.forEach { item ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${item.productName} × ${AbotalalRepository.formatQty(item.quantity)}", fontSize = 12.5.sp)
                                Text("${AbotalalRepository.formatMoney(item.lineTotal)} ${settings.currency}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المبلغ الإجمالي", fontWeight = FontWeight.Bold, color = BrandNavyText)
                            Text("${AbotalalRepository.formatMoney(pair.first.totalAmount)} ${settings.currency}", fontWeight = FontWeight.ExtraBold, color = BrandRedPrimary)
                        }
                        Button(onClick = { showPreviewDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("إغلاق") }
                    }
                }
            }
        }
    }

    if (showShareDialog) {
        val pair = buildInvoicePair()
        if (pair != null) {
            val suppPhone = suppliers.firstOrNull { it.id == selectedSupplierId }?.phone.orEmpty()
            ShareMessageDialog(
                title = "إرسال فاتورة المشتريات",
                initialPhone = suppPhone,
                initialMessage = ShareHelper.formatPurchaseInvoiceMessage(settings, pair.first, pair.second),
                onDismiss = { showShareDialog = false },
                onResultMessage = { viewModel.showMessage(it) }
            )
        }
    }
}

@Composable
fun SummaryRowLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(BrandSurfaceSoft)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = BrandNavyText, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        Text(value, color = BrandNavyText, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
    }
}

@Composable
fun QuickAddPartyDialog(
    title: String,
    nameLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(title, fontWeight = FontWeight.Bold, color = BrandBlueDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AbotalalInputField(value = name, onValueChange = { name = it }, placeholder = nameLabel, leadingIcon = Icons.Default.Person)
                AbotalalInputField(value = phone, onValueChange = { phone = it }, placeholder = "رقم الهاتف (اختياري)", leadingIcon = Icons.Default.Phone, keyboardType = KeyboardType.Phone)
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = BrandBluePrimary),
                onClick = { if (name.isNotBlank()) onSave(name, phone) }
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
