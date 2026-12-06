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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ProductEntity
import com.example.data.repository.AbotalalRepository
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.ExportImportHelper
import com.example.util.PrintHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Screenshot 6: المنتجات (Products Catalog Screen)
 */
@Composable
fun ProductsListScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit,
    onAddProduct: () -> Unit,
    onEditProduct: (Long) -> Unit
) {
    val products by viewModel.products.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val units by viewModel.units.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) } // 0: All, 1: Favorites, 2: Low Stock, 3: Best Selling
    var showScanner by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    val filteredProducts = remember(products, searchQuery, selectedUnit, selectedCategory, activeTab) {
        val base = products.filter { p ->
            val matchSearch = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.barcode.contains(searchQuery, ignoreCase = true)
            val matchUnit = selectedUnit.isBlank() || p.unitName == selectedUnit
            val matchCategory = selectedCategory.isBlank() || p.categoryName == selectedCategory
            matchSearch && matchUnit && matchCategory
        }
        when (activeTab) {
            1 -> base.filter { it.isFavorite }
            2 -> base.filter { it.currentQuantity <= it.minStock }.sortedBy { it.currentQuantity }
            3 -> base.filter { it.totalSoldQty > 0.0 }.sortedByDescending { it.totalSoldQty }
            else -> base
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "المنتجات",
            subtitle = "إدارة المنتجات والمخزون",
            icon = Icons.Default.Inventory2,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Search Bar
            AbotalalInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "ابحث عن منتج ...",
                leadingIcon = Icons.Default.Search,
                modifier = Modifier.fillMaxWidth()
            )

            // Filter Bar (matching Screenshot 6)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlossyActionButton(
                    text = "ماسح\nالباركود",
                    icon = Icons.Default.QrCodeScanner,
                    onClick = { showScanner = true },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(1.05f)
                )
                AbotalalDropdownSelector(
                    selectedLabel = selectedUnit,
                    placeholder = "جميع الوحدات",
                    options = listOf("جميع الوحدات") + units.map { it.name },
                    onSelect = { idx, label -> selectedUnit = if (idx == 0) "" else label },
                    modifier = Modifier.weight(1.1f)
                )
                AbotalalDropdownSelector(
                    selectedLabel = selectedCategory,
                    placeholder = "جميع الفئات",
                    options = listOf("جميع الفئات") + categories.map { it.name },
                    onSelect = { idx, label -> selectedCategory = if (idx == 0) "" else label },
                    modifier = Modifier.weight(1.05f)
                )
                GlossyActionButton(
                    text = "تصفية",
                    icon = Icons.Default.FilterAlt,
                    onClick = {
                        searchQuery = ""
                        selectedUnit = ""
                        selectedCategory = ""
                    },
                    verticalLayout = false,
                    compactHorizontal = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            // 4 Sub-Tabs Bar (matching Screenshot 6)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        Triple("جميع المنتجات", Icons.Default.Inventory2, 0),
                        Triple("المفضلة", Icons.Default.Star, 1),
                        Triple("أقل كمية", Icons.Default.Inventory, 2),
                        Triple("الأكثر مبيعاً", Icons.AutoMirrored.Filled.TrendingUp, 3)
                    )
                    tabs.forEach { (label, icon, idx) ->
                        val active = activeTab == idx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                                .clickable { activeTab = idx }
                                .padding(vertical = 8.dp, horizontal = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (active) Color.White else BrandBluePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = label,
                                    color = if (active) Color.White else BrandBlueDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Main Products Area
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                if (filteredProducts.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ProductsEmptyIllustration(
                            modifier = Modifier
                                .width(220.dp)
                                .height(145.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "لا توجد منتجات في القائمة",
                            color = BrandBlueDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "يمكنك إضافة المنتجات من زر الإضافة أدناه",
                            color = BrandNavyText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(0.7f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.weight(1f).height(1.5.dp).background(BrandBlueSky))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = BrandRedPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp).size(18.dp)
                            )
                            Box(Modifier.weight(1f).height(1.5.dp).background(BrandBlueSky))
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredProducts, key = { it.id }) { prod ->
                            ProductListItemCard(
                                product = prod,
                                currency = settings.currency,
                                onToggleFavorite = { viewModel.toggleProductFavorite(prod) },
                                onEdit = { onEditProduct(prod.id) },
                                onDelete = { viewModel.deleteProduct(prod) }
                            )
                        }
                    }
                }
            }
        }

        // Bottom 4 Action Buttons (matching Screenshot 6)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            GlossyActionButton(
                text = "رجوع",
                icon = Icons.AutoMirrored.Filled.Undo,
                onClick = onBack,
                modifier = Modifier.weight(1f)
            )
            GlossyActionButton(
                text = "إضافة\nمنتج جديد",
                icon = Icons.Default.Add,
                isRed = true,
                onClick = onAddProduct,
                modifier = Modifier
                    .weight(1f)
                    .testTag("add_product_btn")
            )
            GlossyActionButton(
                text = "تصدير وحفظ\nالمنتجات",
                icon = Icons.Default.Assessment,
                onClick = { showExportDialog = true },
                modifier = Modifier.weight(1f)
            )
            GlossyActionButton(
                text = "طباعة\nPDF",
                icon = Icons.Default.Print,
                onClick = { PrintHelper.printProductsList(context, settings, filteredProducts) },
                modifier = Modifier.weight(1f)
            )
        }

        AbotalalWaveFooter(text = "ABOTALAL SOFT .. إدارة أعمالك بكل سهولة واحترافية")
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = ExportImportHelper.productsToCsv(filteredProducts, settings.currency)
            ExportImportHelper.writeUriText(context, uri, csv)
                .onSuccess { viewModel.showMessage("تم تصدير كشف المنتجات إلى إكسل (CSV) بنجاح") }
                .onFailure { viewModel.showMessage("فشل تصدير الملف") }
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val txt = ExportImportHelper.productsToFormattedText(filteredProducts, settings.companyName, settings.currency)
            ExportImportHelper.writeUriText(context, uri, txt)
                .onSuccess { viewModel.showMessage("تم تصدير كشف المنتجات النصي الفخم بنجاح") }
                .onFailure { viewModel.showMessage("فشل تصدير الملف") }
        }
    }

    if (showExportDialog) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = Color.White,
            title = {
                Text("حفظ وتصدير كشف المنتجات", fontWeight = FontWeight.Bold, color = BrandBlueDark)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "يشمل اسم المنتج، التصنيف، الوحدة، الكمية، الأسعار، تاريخ الإضافة، وتاريخ الصلاحية (${filteredProducts.size} صنف):",
                        color = BrandMutedText,
                        fontSize = 12.sp
                    )
                    GlossyActionButton(
                        text = "تصدير / طباعة كـ PDF احترافي",
                        icon = Icons.Default.PictureAsPdf,
                        isRed = true,
                        onClick = {
                            showExportDialog = false
                            PrintHelper.printProductsList(context, settings, filteredProducts)
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlossyActionButton(
                        text = "تصدير إلى ملف إكسل (CSV)",
                        icon = Icons.Default.TableChart,
                        onClick = {
                            showExportDialog = false
                            exportCsvLauncher.launch("Abotalal_Products_$stamp.csv")
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlossyActionButton(
                        text = "تصدير إلى ملف نصي فخم (TXT)",
                        icon = Icons.Default.Description,
                        onClick = {
                            showExportDialog = false
                            exportTxtLauncher.launch("Abotalal_Products_$stamp.txt")
                        },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { code ->
                showScanner = false
                searchQuery = code
            },
            onDismiss = { showScanner = false }
        )
    }
}

@Composable
private fun ProductListItemCard(
    product: ProductEntity,
    currency: String,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isLow = product.minStock > 0.0 && product.currentQuantity <= product.minStock
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BrandSurfaceSoft),
        border = BorderStroke(1.dp, if (isLow) BrandRedPrimary.copy(alpha = 0.5f) else BrandBlueBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .border(1.dp, BrandBlueBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (product.imageUri.isNotBlank()) {
                    AsyncImage(
                        model = Uri.parse(product.imageUri),
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(30.dp))
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = listOfNotNull(
                        product.categoryName.takeIf { it.isNotBlank() },
                        product.barcode.takeIf { it.isNotBlank() }?.let { "#$it" }
                    ).joinToString(" | ").ifBlank { "بدون تصنيف" },
                    color = BrandMutedText,
                    fontSize = 11.5.sp
                )
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "الكمية: ${AbotalalRepository.formatQty(product.currentQuantity)} ${product.unitName}",
                        color = if (isLow) BrandRedPrimary else StatusCompletedGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = "بيع: ${AbotalalRepository.formatMoney(product.salePrice)} $currency",
                        color = BrandBlueDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp
                    )
                }
                val expDays = AbotalalRepository.daysUntilExpiry(product.expiryDate)
                if (expDays != null) {
                    val (expText, expColor) = when {
                        expDays < 0 -> "منتهي الصلاحية (${product.expiryDate})" to BrandRedPrimary
                        expDays <= 30 -> "ينتهي خلال $expDays يوم (${product.expiryDate})" to StatusPendingOrange
                        else -> "صالح حتى: ${product.expiryDate}" to StatusCompletedGreen
                    }
                    Text(
                        text = expText,
                        color = expColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    )
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (product.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "مفضلة",
                    tint = if (product.isFavorite) GoldCoinDark else BrandHintText
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary)
            }
        }
    }
}

/**
 * Screenshot 5: إضافة منتج جديد (Add / Edit Product Screen)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    viewModel: AbotalalViewModel,
    editProductId: Long?,
    onBack: () -> Unit
) {
    val categories by viewModel.categories.collectAsState()
    val units by viewModel.units.collectAsState()
    val warehouses by viewModel.warehouses.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) } // 0: بيانات المنتج, 1: معلومات إضافية
    var name by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var categoryName by remember { mutableStateOf("") }
    var unitName by remember { mutableStateOf(units.firstOrNull()?.name ?: "حبة") }
    var currentQtyText by remember { mutableStateOf("0") }
    var minStockText by remember { mutableStateOf("0") }
    var purchasePriceText by remember { mutableStateOf("0.00") }
    var salePriceText by remember { mutableStateOf("0.00") }
    var wholesalePriceText by remember { mutableStateOf("0.00") }
    var taxPercentText by remember { mutableStateOf(AbotalalRepository.formatMoney(settings.defaultTaxPercent).replace(",", "")) }
    var expiryDate by remember { mutableStateOf("") }
    var selectedWarehouseId by remember { mutableLongStateOf(warehouses.firstOrNull()?.id ?: 1L) }
    var isFavorite by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var totalSoldQty by remember { mutableDoubleStateOf(0.0) }

    var showScanner by remember { mutableStateOf(false) }
    var showExpiryPicker by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showAddUnitDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri.toString()
        }
    }

    LaunchedEffect(editProductId) {
        if (editProductId != null && editProductId > 0L) {
            viewModel.getProductById(editProductId)?.let { p ->
                name = p.name
                barcode = p.barcode
                categoryName = p.categoryName
                unitName = p.unitName
                currentQtyText = AbotalalRepository.formatQty(p.currentQuantity)
                minStockText = AbotalalRepository.formatQty(p.minStock)
                purchasePriceText = AbotalalRepository.formatMoney(p.purchasePrice).replace(",", "")
                salePriceText = AbotalalRepository.formatMoney(p.salePrice).replace(",", "")
                wholesalePriceText = AbotalalRepository.formatMoney(p.wholesalePrice).replace(",", "")
                taxPercentText = AbotalalRepository.formatMoney(p.taxPercent).replace(",", "")
                expiryDate = p.expiryDate
                selectedWarehouseId = p.warehouseId
                isFavorite = p.isFavorite
                imageUri = p.imageUri
                notes = p.notes
                totalSoldQty = p.totalSoldQty
            }
        }
    }

    fun resetFields() {
        name = ""
        barcode = ""
        categoryName = ""
        unitName = units.firstOrNull()?.name ?: "حبة"
        currentQtyText = "0"
        minStockText = "0"
        purchasePriceText = "0.00"
        salePriceText = "0.00"
        wholesalePriceText = "0.00"
        expiryDate = ""
        imageUri = ""
        notes = ""
    }

    fun buildEntity(): ProductEntity = ProductEntity(
        id = editProductId ?: 0L,
        name = name,
        barcode = barcode,
        categoryName = categoryName,
        unitName = unitName,
        warehouseId = selectedWarehouseId,
        currentQuantity = currentQtyText.toDoubleOrNull() ?: 0.0,
        minStock = minStockText.toDoubleOrNull() ?: 0.0,
        purchasePrice = purchasePriceText.toDoubleOrNull() ?: 0.0,
        salePrice = salePriceText.toDoubleOrNull() ?: 0.0,
        wholesalePrice = wholesalePriceText.toDoubleOrNull() ?: 0.0,
        taxPercent = taxPercentText.toDoubleOrNull() ?: 0.0,
        expiryDate = expiryDate,
        imageUri = imageUri,
        notes = notes,
        isFavorite = isFavorite,
        totalSoldQty = totalSoldQty
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = if (editProductId != null && editProductId > 0L) "تعديل بيانات المنتج" else "إضافة منتج جديد",
            subtitle = "إدارة المنتجات والمخزون",
            icon = Icons.Default.Inventory2
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Segmented Tabs: بيانات المنتج | معلومات إضافية (matching Screenshot 5)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple(0, "بيانات المنتج", Icons.Default.Inventory2),
                        Triple(1, "معلومات إضافية", Icons.Default.Settings)
                    ).forEach { (idx, label, icon) ->
                        val active = activeTab == idx
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                                .clickable { activeTab = idx }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) Color.White else BrandBluePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = label,
                                color = if (active) Color.White else BrandBlueDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }

            if (activeTab == 0) {
                // Two-column Hero Input Section: Image Picker + Core Fields (matching Screenshot 5)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Right Fields Column (appears first in RTL)
                    Column(
                        modifier = Modifier.weight(1.55f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        AbotalalTabCard(tabTitle = "اسم المنتج *", tabIcon = Icons.Default.Inventory) {
                            AbotalalInputField(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = "أدخل اسم المنتج ...",
                                leadingIcon = Icons.Default.GridOn,
                                modifier = Modifier.testTag("product_name_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            AbotalalTabCard(
                                tabTitle = "الباركود",
                                tabIcon = Icons.Default.QrCode2,
                                modifier = Modifier.weight(1.35f)
                            ) {
                                AbotalalInputField(
                                    value = barcode,
                                    onValueChange = { barcode = it },
                                    placeholder = "أدخل الباركود أو امسح الرمز ..."
                                )
                            }
                            GlossyActionButton(
                                text = "ماسح الباركود",
                                icon = Icons.Default.QrCodeScanner,
                                onClick = { showScanner = true },
                                modifier = Modifier.weight(0.85f).height(76.dp)
                            )
                        }

                        AbotalalTabCard(tabTitle = "التصنيف *", tabIcon = Icons.Default.Category) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AbotalalDropdownSelector(
                                    selectedLabel = categoryName,
                                    placeholder = "اختر التصنيف ...",
                                    options = categories.map { it.name },
                                    onSelect = { _, label -> categoryName = label },
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BlueGradientBrush)
                                        .clickable { showAddCategoryDialog = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "إضافة تصنيف", tint = Color.White)
                                }
                            }
                        }

                        AbotalalTabCard(tabTitle = "الوحدة *", tabIcon = Icons.Default.Inventory2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AbotalalDropdownSelector(
                                    selectedLabel = unitName,
                                    placeholder = "اختر الوحدة ...",
                                    options = units.map { it.name },
                                    onSelect = { _, label -> unitName = label },
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BlueGradientBrush)
                                        .clickable { showAddUnitDialog = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "إضافة وحدة", tint = Color.White)
                                }
                            }
                        }
                    }

                    // Left Column: صورة المنتج (Photo Picker)
                    Card(
                        modifier = Modifier
                            .weight(0.8f)
                            .height(235.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, BrandBlueBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "صورة المنتج",
                                color = BrandBlueDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            if (imageUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(imageUri),
                                    contentDescription = "صورة المنتج",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(BlueGradientBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = "اضغط لاختيار صورة",
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "اضغط لاختيار صورة",
                                color = BrandBlueDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // 2-Column Quantity Row: الكمية الحالية & الحد الأدنى للمخزون
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbotalalTabCard(
                        tabTitle = "الكمية الحالية",
                        tabIcon = Icons.Default.Layers,
                        tabIsFullWidth = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        AbotalalInputField(
                            value = currentQtyText,
                            onValueChange = { currentQtyText = it },
                            placeholder = "0",
                            keyboardType = KeyboardType.Decimal,
                            textAlign = TextAlign.Center
                        )
                    }
                    AbotalalTabCard(
                        tabTitle = "الحد الأدنى للمخزون",
                        tabIcon = Icons.Default.Warning,
                        tabIsFullWidth = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        AbotalalInputField(
                            value = minStockText,
                            onValueChange = { minStockText = it },
                            placeholder = "0",
                            keyboardType = KeyboardType.Decimal,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // 3-Column Price Row: سعر الشراء | سعر البيع | سعر الجملة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AbotalalTabCard(
                        tabTitle = "سعر الشراء",
                        tabIcon = Icons.Default.ShoppingCart,
                        tabIsFullWidth = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        AbotalalInputField(
                            value = purchasePriceText,
                            onValueChange = { purchasePriceText = it },
                            placeholder = "0.00",
                            keyboardType = KeyboardType.Decimal,
                            textAlign = TextAlign.Center
                        )
                    }
                    AbotalalTabCard(
                        tabTitle = "سعر البيع",
                        tabIcon = Icons.Default.Sell,
                        tabIsFullWidth = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        AbotalalInputField(
                            value = salePriceText,
                            onValueChange = { salePriceText = it },
                            placeholder = "0.00",
                            keyboardType = KeyboardType.Decimal,
                            textAlign = TextAlign.Center
                        )
                    }
                    AbotalalTabCard(
                        tabTitle = "سعر الجملة",
                        tabIcon = Icons.Default.Groups,
                        tabIsFullWidth = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        AbotalalInputField(
                            value = wholesalePriceText,
                            onValueChange = { wholesalePriceText = it },
                            placeholder = "0.00",
                            keyboardType = KeyboardType.Decimal,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // تاريخ انتهاء الصلاحية (اختياري)
                AbotalalTabCard(tabTitle = "تاريخ انتهاء الصلاحية (اختياري)", tabIcon = Icons.Default.Event) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AbotalalInputField(
                            value = expiryDate,
                            onValueChange = { expiryDate = it },
                            placeholder = "اختر تاريخ الانتهاء (YYYY/MM/DD) ...",
                            leadingIcon = Icons.Default.CalendarMonth,
                            readOnly = true,
                            onClick = { showExpiryPicker = true },
                            modifier = Modifier.weight(1f)
                        )
                        if (expiryDate.isNotBlank()) {
                            IconButton(onClick = { expiryDate = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "مسح التاريخ", tint = BrandRedPrimary)
                            }
                        }
                    }
                }

                // ملاحظات المنتج
                AbotalalTabCard(tabTitle = "ملاحظات المنتج", tabIcon = Icons.Default.EditNote) {
                    AbotalalInputField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = "أدخل ملاحظات على المنتج ...",
                        leadingIcon = Icons.Default.Edit
                    )
                }
            } else {
                // Extra Info Tab ("معلومات إضافية")
                AbotalalTabCard(tabTitle = "المستودع والضريبة", tabIcon = Icons.Default.Warehouse) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("المستودع المرتبط بالمنتج:", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.sp)
                        AbotalalDropdownSelector(
                            selectedLabel = warehouses.firstOrNull { it.id == selectedWarehouseId }?.name ?: "المستودع الرئيسي",
                            placeholder = "اختر المستودع ...",
                            options = warehouses.map { it.name },
                            onSelect = { idx, _ -> selectedWarehouseId = warehouses[idx].id }
                        )
                        Text("نسبة الضريبة المخصصة (%):", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.sp)
                        AbotalalInputField(
                            value = taxPercentText,
                            onValueChange = { taxPercentText = it },
                            placeholder = "0.00",
                            keyboardType = KeyboardType.Decimal
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("إضافة إلى قائمة المنتجات المفضلة", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 13.sp)
                            Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                        }
                    }
                }
            }
        }

        // Bottom 4 Action Buttons (matching Screenshot 5)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            GlossyActionButton(
                text = "رجوع",
                icon = Icons.AutoMirrored.Filled.Undo,
                onClick = onBack,
                modifier = Modifier.weight(1f)
            )
            GlossyActionButton(
                text = "حفظ المنتج",
                icon = Icons.Default.Check,
                isRed = true,
                onClick = {
                    viewModel.saveProduct(buildEntity()) { onBack() }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_product_btn")
            )
            GlossyActionButton(
                text = "حفظ وإضافة\nجديد",
                icon = Icons.Default.NoteAdd,
                onClick = {
                    viewModel.saveProduct(buildEntity()) { resetFields() }
                },
                modifier = Modifier.weight(1f)
            )
            GlossyActionButton(
                text = "إعادة تعيين",
                icon = Icons.Default.Refresh,
                onClick = { resetFields() },
                modifier = Modifier.weight(1f)
            )
        }

        AbotalalWaveFooter(text = "ABOTALAL SOFT .. إدارة أعمالك بكل سهولة واحترافية")
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { code ->
                barcode = code
                showScanner = false
            },
            onDismiss = { showScanner = false }
        )
    }

    if (showExpiryPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showExpiryPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        expiryDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
                    }
                    showExpiryPicker = false
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { showExpiryPicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showAddCategoryDialog) {
        var newCat by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            containerColor = Color.White,
            title = { Text("إضافة تصنيف جديد", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                AbotalalInputField(value = newCat, onValueChange = { newCat = it }, placeholder = "اسم التصنيف *")
            },
            confirmButton = {
                Button(onClick = {
                    if (newCat.isNotBlank()) {
                        viewModel.addCategory(newCat)
                        categoryName = newCat.trim()
                        showAddCategoryDialog = false
                    }
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddCategoryDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showAddUnitDialog) {
        var newUnit by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddUnitDialog = false },
            containerColor = Color.White,
            title = { Text("إضافة وحدة قياس", fontWeight = FontWeight.Bold, color = BrandBlueDark) },
            text = {
                AbotalalInputField(value = newUnit, onValueChange = { newUnit = it }, placeholder = "اسم الوحدة *")
            },
            confirmButton = {
                Button(onClick = {
                    if (newUnit.isNotBlank()) {
                        viewModel.addUnit(newUnit)
                        unitName = newUnit.trim()
                        showAddUnitDialog = false
                    }
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddUnitDialog = false }) { Text("إلغاء") } }
        )
    }
}
