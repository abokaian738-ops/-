package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import com.example.security.CryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DebtLedgerLine(
    val date: String,
    val timestamp: Long,
    val refNumber: String,
    val description: String,
    val debit: Double, // increases debt
    val credit: Double // decreases debt (payment or credit return)
)

data class CustomerDebtSummary(
    val customerId: Long,
    val customerName: String,
    val phone: String,
    val roomNumber: String,
    val totalDebit: Double,
    val totalPaid: Double,
    val remainingDebt: Double,
    val lines: List<DebtLedgerLine>
)

class AbotalalRepository(private val db: AbotalalDatabase) {
    private val catalogDao = db.catalogDao()
    private val invoiceDao = db.invoiceDao()
    private val accountingDao = db.accountingDao()
    private val networkCardsDao = db.networkCardsDao()
    private val returnsClosingDao = db.returnsAndClosingDao()
    private val usersAndAssetsDao = db.usersAndAssetsDao()

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    val warehouses: Flow<List<WarehouseEntity>> = catalogDao.observeWarehouses()
    val categories: Flow<List<CategoryEntity>> = catalogDao.observeCategories()
    val units: Flow<List<UnitEntity>> = catalogDao.observeUnits()
    val suppliers: Flow<List<SupplierEntity>> = catalogDao.observeSuppliers()
    val customers: Flow<List<CustomerEntity>> = catalogDao.observeCustomers()
    val salesReps: Flow<List<SalesRepEntity>> = catalogDao.observeSalesReps()
    val wallets: Flow<List<ElectronicWalletEntity>> = catalogDao.observeWallets()
    val products: Flow<List<ProductEntity>> = catalogDao.observeProducts()
    val purchases: Flow<List<PurchaseInvoiceEntity>> = invoiceDao.observePurchases()
    val sales: Flow<List<SaleInvoiceEntity>> = invoiceDao.observeSales()
    val allSaleItems: Flow<List<SaleItemEntity>> = invoiceDao.observeAllSaleItems()
    val laundryInvoices: Flow<List<LaundryInvoiceEntity>> = invoiceDao.observeLaundryInvoices()
    val inventoryAudits: Flow<List<InventoryAuditEntity>> = accountingDao.observeInventoryAudits()
    val vouchers: Flow<List<TreasuryVoucherEntity>> = accountingDao.observeVouchers()
    val stockMovements: Flow<List<StockMovementEntity>> = accountingDao.observeStockMovements()
    val accounts: Flow<List<AccountEntity>> = accountingDao.observeAccounts()
    val journalEntries: Flow<List<JournalEntryEntity>> = accountingDao.observeJournalEntries()
    val networkCardCategories: Flow<List<NetworkCardCategoryEntity>> = networkCardsDao.observeCategories()
    val networkCards: Flow<List<NetworkCardEntity>> = networkCardsDao.observeCards()
    val networkCardSales: Flow<List<NetworkCardSaleEntity>> = networkCardsDao.observeSales()
    val returnInvoices: Flow<List<ReturnInvoiceEntity>> = returnsClosingDao.observeReturns()
    val dailyClosings: Flow<List<DailyClosingEntity>> = returnsClosingDao.observeDailyClosings()
    val appUsers: Flow<List<AppUserEntity>> = usersAndAssetsDao.observeUsers()
    val fixedAssets: Flow<List<FixedAssetEntity>> = usersAndAssetsDao.observeAssets()

    suspend fun ensureSystemSeeded() {
        db.withTransaction {
            if (catalogDao.getWarehousesSync().isEmpty()) {
                catalogDao.insertWarehouse(
                    WarehouseEntity(
                        name = "المستودع الرئيسي",
                        code = "WH-01",
                        location = "المقر الرئيسي",
                        isDefault = true
                    )
                )
            }
            if (catalogDao.getUnitsSync().isEmpty()) {
                listOf("حبة", "كرتون", "علبة", "كيلو", "لتر", "متر").forEach { unitName ->
                    catalogDao.insertUnit(UnitEntity(name = unitName))
                }
            }
            if (catalogDao.getWalletsSync().isEmpty()) {
                listOf(
                    "محفظة جيب",
                    "محفظة جوالي",
                    "محفظة فلوسك",
                    "محفظة ون كاش"
                ).forEach { wName ->
                    catalogDao.insertWallet(ElectronicWalletEntity(name = wName, isEnabled = true))
                }
            }
            if (accountingDao.getAccountsSync().isEmpty()) {
                accountingDao.insertAccounts(
                    listOf(
                        AccountEntity(code = "1001", name = "الصندوق الرئيسي (النقدية)", type = "ASSET", balance = 0.0),
                        AccountEntity(code = "1002", name = "ذمم العملاء (المدينون)", type = "ASSET", balance = 0.0),
                        AccountEntity(code = "1003", name = "المخزون السلعي", type = "ASSET", balance = 0.0),
                        AccountEntity(code = "1004", name = "الأصول الثابتة", type = "ASSET", balance = 0.0),
                        AccountEntity(code = "2001", name = "ذمم الموردين (الدائنون)", type = "LIABILITY", balance = 0.0),
                        AccountEntity(code = "3001", name = "رأس المال", type = "EQUITY", balance = 0.0),
                        AccountEntity(code = "4001", name = "إيرادات المبيعات والخدمات", type = "REVENUE", balance = 0.0),
                        AccountEntity(code = "5001", name = "تكلفة المبيعات والمشتريات", type = "EXPENSE", balance = 0.0),
                        AccountEntity(code = "5002", name = "المصروفات التشغيلية", type = "EXPENSE", balance = 0.0),
                        AccountEntity(code = "5003", name = "مصروف إهلاك الأصول", type = "EXPENSE", balance = 0.0)
                    )
                )
            } else {
                if (accountingDao.getAccountByCode("1004") == null) {
                    accountingDao.insertAccount(AccountEntity(code = "1004", name = "الأصول الثابتة", type = "ASSET", balance = 0.0))
                }
                if (accountingDao.getAccountByCode("5003") == null) {
                    accountingDao.insertAccount(AccountEntity(code = "5003", name = "مصروف إهلاك الأصول", type = "EXPENSE", balance = 0.0))
                }
            }
            if (usersAndAssetsDao.getUsersSync().isEmpty()) {
                usersAndAssetsDao.insertUser(
                    AppUserEntity(
                        fullName = "مدير النظام (الأدمن)",
                        username = "admin",
                        role = "ADMIN",
                        isActive = true,
                        isSuperAdmin = true,
                        permSales = true,
                        permPurchases = true,
                        permProducts = true,
                        permWarehousesAndAudit = true,
                        permLaundry = true,
                        permNetworkCards = true,
                        permReturns = true,
                        permDebts = true,
                        permVouchers = true,
                        permExpensesAndAssets = true,
                        permFinanceAndAccounting = true,
                        permReports = true,
                        permDailyClosing = true,
                        permBackup = true,
                        permSettingsAndUsers = true,
                        permDeleteRecords = true,
                        permEditPrices = true,
                        notes = "الحساب الرئيسي للنظام بصلاحيات كاملة"
                    )
                )
            }
        }
    }

    // --- Catalog CRUD ---
    suspend fun addWarehouse(name: String, code: String, location: String, notes: String): Long =
        catalogDao.insertWarehouse(
            WarehouseEntity(name = name.trim(), code = code.trim().ifBlank { "WH" }, location = location.trim(), notes = notes.trim())
        )

    suspend fun deleteWarehouse(warehouse: WarehouseEntity) {
        if (!warehouse.isDefault) catalogDao.deleteWarehouse(warehouse)
    }

    suspend fun addCategory(name: String): Long {
        val clean = name.trim()
        val existing = catalogDao.getCategoriesSync().firstOrNull { it.name.equals(clean, ignoreCase = true) }
        return existing?.id ?: catalogDao.insertCategory(CategoryEntity(name = clean))
    }

    suspend fun addUnit(name: String): Long {
        val clean = name.trim()
        val existing = catalogDao.getUnitsSync().firstOrNull { it.name.equals(clean, ignoreCase = true) }
        return existing?.id ?: catalogDao.insertUnit(UnitEntity(name = clean))
    }

    suspend fun saveWallet(wallet: ElectronicWalletEntity): Long = catalogDao.insertWallet(wallet.copy(name = wallet.name.trim()))

    suspend fun deleteWallet(wallet: ElectronicWalletEntity) = catalogDao.deleteWallet(wallet)

    suspend fun saveSupplier(supplier: SupplierEntity): Long =
        catalogDao.insertSupplier(supplier.copy(name = supplier.name.trim(), phone = supplier.phone.trim()))

    suspend fun addSupplier(name: String, phone: String = "", taxNumber: String = "", address: String = ""): Long =
        saveSupplier(SupplierEntity(name = name, phone = phone, taxNumber = taxNumber, address = address))

    suspend fun deleteSupplier(supplier: SupplierEntity) = catalogDao.deleteSupplier(supplier)

    suspend fun saveCustomer(customer: CustomerEntity): Long =
        catalogDao.insertCustomer(
            customer.copy(
                name = customer.name.trim(),
                phone = customer.phone.trim(),
                roomNumber = customer.roomNumber.trim(),
                address = customer.address.trim()
            )
        )

    suspend fun addCustomer(
        name: String,
        phone: String = "",
        roomNumber: String = "",
        taxNumber: String = "",
        address: String = ""
    ): Long = saveCustomer(
        CustomerEntity(name = name, phone = phone, roomNumber = roomNumber, taxNumber = taxNumber, address = address)
    )

    suspend fun deleteCustomer(customer: CustomerEntity) = catalogDao.deleteCustomer(customer)

    suspend fun addSalesRep(name: String, phone: String = "", commission: Double = 0.0): Long =
        catalogDao.insertSalesRep(SalesRepEntity(name = name.trim(), phone = phone.trim(), commissionPercent = round2(commission)))

    suspend fun saveProduct(product: ProductEntity): Long {
        return db.withTransaction {
            val clean = product.copy(
                name = product.name.trim(),
                barcode = product.barcode.trim(),
                categoryName = product.categoryName.trim(),
                unitName = product.unitName.trim(),
                expiryDate = product.expiryDate.trim(),
                purchasePrice = round2(product.purchasePrice),
                salePrice = round2(product.salePrice),
                wholesalePrice = round2(product.wholesalePrice),
                updatedAt = System.currentTimeMillis()
            )
            if (clean.categoryName.isNotBlank()) addCategory(clean.categoryName)
            if (clean.unitName.isNotBlank()) addUnit(clean.unitName)

            val isNew = clean.id == 0L
            val savedId = catalogDao.insertProduct(clean)
            if (isNew && clean.currentQuantity > 0.0) {
                val whName = catalogDao.getWarehousesSync().firstOrNull { it.id == clean.warehouseId }?.name ?: "المستودع الرئيسي"
                accountingDao.insertStockMovement(
                    StockMovementEntity(
                        productId = savedId,
                        productName = clean.name,
                        warehouseId = clean.warehouseId,
                        warehouseName = whName,
                        movementType = "ADJUST_IN",
                        quantityDelta = clean.currentQuantity,
                        balanceAfter = clean.currentQuantity,
                        referenceNumber = "OPENING",
                        notes = "رصيد افتتاحي عند إضافة المنتج"
                    )
                )
            }
            savedId
        }
    }

    suspend fun updateProductImage(productId: Long, imageUri: String) {
        if (productId > 0L && imageUri.isNotBlank()) {
            catalogDao.updateProductImage(productId, imageUri)
        }
    }

    suspend fun updateProductPrices(
        productId: Long,
        purchasePrice: Double,
        salePrice: Double,
        wholesalePrice: Double
    ) {
        if (productId <= 0L) return
        catalogDao.updateProductPrices(
            id = productId,
            purchasePrice = round2(purchasePrice.coerceAtLeast(0.0)),
            salePrice = round2(salePrice.coerceAtLeast(0.0)),
            wholesalePrice = round2(wholesalePrice.coerceAtLeast(0.0))
        )
    }

    suspend fun toggleProductFavorite(id: Long, isFavorite: Boolean) = catalogDao.updateProductFavorite(id, isFavorite)

    suspend fun deleteProduct(product: ProductEntity) = catalogDao.deleteProduct(product)

    suspend fun findProductByBarcode(barcode: String): ProductEntity? = catalogDao.getProductByBarcode(barcode.trim())

    suspend fun getProductsSync(): List<ProductEntity> = catalogDao.getProductsSync()

    suspend fun adjustStock(product: ProductEntity, warehouseId: Long, isAddition: Boolean, quantity: Double, notes: String) {
        if (quantity <= 0.0) return
        db.withTransaction {
            val delta = if (isAddition) quantity else -quantity
            val newQty = (product.currentQuantity + delta).coerceAtLeast(0.0)
            val actualDelta = newQty - product.currentQuantity
            catalogDao.adjustProductQuantity(product.id, actualDelta)
            val whName = catalogDao.getWarehousesSync().firstOrNull { it.id == warehouseId }?.name ?: "المستودع الرئيسي"
            accountingDao.insertStockMovement(
                StockMovementEntity(
                    productId = product.id,
                    productName = product.name,
                    warehouseId = warehouseId,
                    warehouseName = whName,
                    movementType = if (isAddition) "ADJUST_IN" else "ADJUST_OUT",
                    quantityDelta = actualDelta,
                    balanceAfter = newQty,
                    referenceNumber = "ADJ-${System.currentTimeMillis() % 100000}",
                    notes = notes.ifBlank { if (isAddition) "تسوية إضافة مخزنية" else "تسوية سحب مخزني" }
                )
            )
        }
    }

    // --- Purchase Invoices ---
    suspend fun getPurchaseWithItems(invoiceId: Long): Pair<PurchaseInvoiceEntity, List<PurchaseItemEntity>>? {
        val inv = invoiceDao.getPurchaseById(invoiceId) ?: return null
        val items = invoiceDao.getPurchaseItems(invoiceId)
        return inv to items
    }

    suspend fun nextPurchaseNumber(prefix: String): String {
        val existing = invoiceDao.getPurchasesSync()
        val maxNum = existing.mapNotNull { it.invoiceNumber.removePrefix(prefix).toIntOrNull() }.maxOrNull() ?: 0
        return String.format(Locale.US, "%s%05d", prefix, maxNum + 1)
    }

    suspend fun savePurchaseInvoice(invoice: PurchaseInvoiceEntity, items: List<PurchaseItemEntity>): Long {
        return db.withTransaction {
            if (invoice.id > 0L) reversePurchaseImpact(invoice.id)

            val savedId = invoiceDao.insertPurchase(invoice)
            invoiceDao.deletePurchaseItemsByInvoice(savedId)
            val boundItems = items.map { it.copy(id = 0, purchaseInvoiceId = savedId, lineTotal = round2(it.quantity * it.purchasePrice)) }
            invoiceDao.insertPurchaseItems(boundItems)

            if (invoice.status == "COMPLETED") {
                val defaultWh = catalogDao.getWarehousesSync().firstOrNull()
                boundItems.forEach { item ->
                    if (item.productId > 0L) {
                        val prod = catalogDao.getProductById(item.productId)
                        if (prod != null) {
                            val newQty = prod.currentQuantity + item.quantity
                            catalogDao.adjustProductQuantity(prod.id, item.quantity)
                            if (item.purchasePrice > 0.0) catalogDao.updateProductPurchasePrice(prod.id, item.purchasePrice)
                            accountingDao.insertStockMovement(
                                StockMovementEntity(
                                    productId = prod.id,
                                    productName = prod.name,
                                    warehouseId = prod.warehouseId,
                                    warehouseName = defaultWh?.name ?: "المستودع الرئيسي",
                                    movementType = "PURCHASE",
                                    quantityDelta = item.quantity,
                                    balanceAfter = newQty,
                                    referenceNumber = invoice.invoiceNumber,
                                    notes = "فاتورة مشتريات - ${invoice.supplierName}"
                                )
                            )
                        }
                    }
                }

                if (invoice.totalAmount > 0.0) {
                    val isCredit = invoice.paymentMethod == "CREDIT"
                    val creditCode = if (isCredit) "2001" else "1001"
                    val creditName = if (isCredit) "ذمم الموردين (الدائنون)" else "الصندوق الرئيسي (النقدية)"
                    accountingDao.adjustAccountBalance("1003", invoice.totalAmount)
                    if (isCredit) {
                        accountingDao.adjustAccountBalance("2001", invoice.totalAmount)
                    } else {
                        accountingDao.adjustAccountBalance("1001", -invoice.totalAmount)
                    }
                    val payInfo = when (invoice.paymentMethod) {
                        "CREDIT" -> "آجل"
                        "WALLET" -> "${invoice.walletName} (${invoice.walletNoticeNumber})"
                        else -> "نقدي"
                    }
                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = invoice.invoiceDate,
                            description = "فاتورة مشتريات ${invoice.invoiceNumber} - ${invoice.supplierName} [$payInfo]",
                            referenceType = "PURCHASE",
                            referenceNumber = invoice.invoiceNumber,
                            debitAccountCode = "1003",
                            debitAccountName = "المخزون السلعي",
                            creditAccountCode = creditCode,
                            creditAccountName = creditName,
                            amount = invoice.totalAmount
                        )
                    )
                }
            }
            savedId
        }
    }

    suspend fun deletePurchaseInvoice(invoiceId: Long) {
        db.withTransaction {
            reversePurchaseImpact(invoiceId)
            invoiceDao.deletePurchaseItemsByInvoice(invoiceId)
            invoiceDao.deletePurchaseById(invoiceId)
        }
    }

    private suspend fun reversePurchaseImpact(invoiceId: Long) {
        val old = invoiceDao.getPurchaseById(invoiceId) ?: return
        if (old.status == "COMPLETED") {
            invoiceDao.getPurchaseItems(invoiceId).forEach { item ->
                if (item.productId > 0L) catalogDao.adjustProductQuantity(item.productId, -item.quantity)
            }
            if (old.totalAmount > 0.0) {
                accountingDao.adjustAccountBalance("1003", -old.totalAmount)
                if (old.paymentMethod == "CREDIT") {
                    accountingDao.adjustAccountBalance("2001", -old.totalAmount)
                } else {
                    accountingDao.adjustAccountBalance("1001", old.totalAmount)
                }
                accountingDao.deleteJournalByRef("PURCHASE", old.invoiceNumber)
            }
        }
    }

    // --- Sale Invoices ---
    suspend fun getSaleWithItems(invoiceId: Long): Pair<SaleInvoiceEntity, List<SaleItemEntity>>? {
        val inv = invoiceDao.getSaleById(invoiceId) ?: return null
        val items = invoiceDao.getSaleItems(invoiceId)
        return inv to items
    }

    suspend fun nextSaleNumber(prefix: String): String {
        val existing = invoiceDao.getSalesSync()
        val maxNum = existing.mapNotNull { it.invoiceNumber.removePrefix(prefix).toIntOrNull() }.maxOrNull() ?: 0
        return String.format(Locale.US, "%s%05d", prefix, maxNum + 1)
    }

    suspend fun saveSaleInvoice(invoice: SaleInvoiceEntity, items: List<SaleItemEntity>): Long {
        return db.withTransaction {
            if (invoice.id > 0L) reverseSaleImpact(invoice.id)

            val savedId = invoiceDao.insertSale(invoice)
            invoiceDao.deleteSaleItemsByInvoice(savedId)
            val boundItems = items.map { item ->
                val costAtSale = if (item.productId > 0L) {
                    catalogDao.getProductById(item.productId)?.purchasePrice ?: item.costPriceAtSale
                } else {
                    item.costPriceAtSale
                }
                item.copy(
                    id = 0,
                    saleInvoiceId = savedId,
                    costPriceAtSale = costAtSale,
                    lineTotal = round2(item.quantity * item.unitPrice)
                )
            }
            invoiceDao.insertSaleItems(boundItems)

            if (invoice.status == "COMPLETED") {
                val defaultWh = catalogDao.getWarehousesSync().firstOrNull()
                var totalCost = 0.0
                boundItems.forEach { item ->
                    totalCost += round2(item.quantity * item.costPriceAtSale)
                    if (item.productId > 0L) {
                        val prod = catalogDao.getProductById(item.productId)
                        if (prod != null) {
                            val newQty = prod.currentQuantity - item.quantity
                            catalogDao.adjustProductQuantity(prod.id, -item.quantity)
                            catalogDao.adjustProductSoldQty(prod.id, item.quantity)
                            accountingDao.insertStockMovement(
                                StockMovementEntity(
                                    productId = prod.id,
                                    productName = prod.name,
                                    warehouseId = prod.warehouseId,
                                    warehouseName = defaultWh?.name ?: "المستودع الرئيسي",
                                    movementType = "SALE",
                                    quantityDelta = -item.quantity,
                                    balanceAfter = newQty,
                                    referenceNumber = invoice.invoiceNumber,
                                    notes = "فاتورة مبيعات - ${invoice.customerName}"
                                )
                            )
                        }
                    }
                }

                if (invoice.totalAmount > 0.0) {
                    val isCredit = invoice.paymentMethod == "CREDIT"
                    val debitCode = if (isCredit) "1002" else "1001"
                    val debitName = if (isCredit) "ذمم العملاء (المدينون)" else "الصندوق الرئيسي (النقدية)"
                    accountingDao.adjustAccountBalance(debitCode, invoice.totalAmount)
                    accountingDao.adjustAccountBalance("4001", invoice.totalAmount)
                    val payInfo = when (invoice.paymentMethod) {
                        "CREDIT" -> "آجل"
                        "WALLET" -> "${invoice.walletName} (${invoice.walletNoticeNumber})"
                        else -> "نقدي"
                    }
                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = invoice.invoiceDate,
                            description = "فاتورة مبيعات ${invoice.invoiceNumber} - ${invoice.customerName} [$payInfo]",
                            referenceType = "SALE",
                            referenceNumber = invoice.invoiceNumber,
                            debitAccountCode = debitCode,
                            debitAccountName = debitName,
                            creditAccountCode = "4001",
                            creditAccountName = "إيرادات المبيعات والخدمات",
                            amount = invoice.totalAmount
                        )
                    )
                }
                if (totalCost > 0.0) {
                    accountingDao.adjustAccountBalance("5001", totalCost)
                    accountingDao.adjustAccountBalance("1003", -totalCost)
                }
            }
            savedId
        }
    }

    suspend fun deleteSaleInvoice(invoiceId: Long) {
        db.withTransaction {
            reverseSaleImpact(invoiceId)
            invoiceDao.deleteSaleItemsByInvoice(invoiceId)
            invoiceDao.deleteSaleById(invoiceId)
        }
    }

    private suspend fun reverseSaleImpact(invoiceId: Long) {
        val old = invoiceDao.getSaleById(invoiceId) ?: return
        if (old.status == "COMPLETED") {
            var totalCost = 0.0
            invoiceDao.getSaleItems(invoiceId).forEach { item ->
                totalCost += round2(item.quantity * item.costPriceAtSale)
                if (item.productId > 0L) {
                    catalogDao.adjustProductQuantity(item.productId, item.quantity)
                    catalogDao.adjustProductSoldQty(item.productId, -item.quantity)
                }
            }
            if (old.totalAmount > 0.0) {
                val debitCode = if (old.paymentMethod == "CREDIT") "1002" else "1001"
                accountingDao.adjustAccountBalance(debitCode, -old.totalAmount)
                accountingDao.adjustAccountBalance("4001", -old.totalAmount)
                accountingDao.deleteJournalByRef("SALE", old.invoiceNumber)
            }
            if (totalCost > 0.0) {
                accountingDao.adjustAccountBalance("5001", -totalCost)
                accountingDao.adjustAccountBalance("1003", totalCost)
            }
        }
    }

    // --- Laundry Invoices (قسم المغسلة المستقل) ---
    suspend fun nextLaundryNumber(prefix: String): String {
        val existing = invoiceDao.getLaundryInvoicesSync()
        val maxNum = existing.mapNotNull { it.invoiceNumber.removePrefix(prefix).toIntOrNull() }.maxOrNull() ?: 0
        return String.format(Locale.US, "%s%05d", prefix, maxNum + 1)
    }

    suspend fun getLaundryWithItems(invoiceId: Long): Pair<LaundryInvoiceEntity, List<LaundryItemEntity>>? {
        val inv = invoiceDao.getLaundryById(invoiceId) ?: return null
        val items = invoiceDao.getLaundryItems(invoiceId)
        return inv to items
    }

    suspend fun saveLaundryInvoice(invoice: LaundryInvoiceEntity, items: List<LaundryItemEntity>): Long {
        return db.withTransaction {
            if (invoice.id > 0L) {
                reverseLaundryAccounting(invoice.id)
            }

            // Auto-save customer into Customers table
            var customerId = invoice.customerId
            if (invoice.customerName.isNotBlank()) {
                val cleanPhone = invoice.customerPhone.trim()
                val existingCustomer = if (cleanPhone.isNotBlank()) {
                    catalogDao.findCustomerByPhone(cleanPhone)
                } else {
                    catalogDao.findCustomerByName(invoice.customerName.trim())
                }
                customerId = if (existingCustomer != null) {
                    val updated = existingCustomer.copy(
                        name = invoice.customerName.trim(),
                        phone = cleanPhone.ifBlank { existingCustomer.phone },
                        roomNumber = invoice.roomNumber.trim().ifBlank { existingCustomer.roomNumber },
                        address = invoice.address.trim().ifBlank { existingCustomer.address }
                    )
                    catalogDao.insertCustomer(updated)
                    existingCustomer.id
                } else {
                    catalogDao.insertCustomer(
                        CustomerEntity(
                            name = invoice.customerName.trim(),
                            phone = cleanPhone,
                            roomNumber = invoice.roomNumber.trim(),
                            address = invoice.address.trim()
                        )
                    )
                }
            }

            val savedId = invoiceDao.insertLaundryInvoice(invoice.copy(customerId = customerId))
            invoiceDao.deleteLaundryItemsByInvoice(savedId)
            val boundItems = items.map {
                it.copy(id = 0, laundryInvoiceId = savedId, lineTotal = round2(it.quantity * it.unitPrice))
            }
            invoiceDao.insertLaundryItems(boundItems)

            if (invoice.totalAmount > 0.0) {
                val isCredit = invoice.paymentMethod == "CREDIT"
                val debitCode = if (isCredit) "1002" else "1001"
                val debitName = if (isCredit) "ذمم العملاء (المدينون)" else "الصندوق الرئيسي (النقدية)"
                accountingDao.adjustAccountBalance(debitCode, invoice.totalAmount)
                accountingDao.adjustAccountBalance("4001", invoice.totalAmount)
                accountingDao.insertJournalEntry(
                    JournalEntryEntity(
                        entryNumber = nextJournalNumber(),
                        entryDate = invoice.invoiceDate,
                        description = "فاتورة مغسلة ${invoice.invoiceNumber} - ${invoice.customerName}",
                        referenceType = "LAUNDRY",
                        referenceNumber = invoice.invoiceNumber,
                        debitAccountCode = debitCode,
                        debitAccountName = debitName,
                        creditAccountCode = "4001",
                        creditAccountName = "إيرادات المبيعات والخدمات",
                        amount = invoice.totalAmount
                    )
                )
            }
            savedId
        }
    }

    suspend fun updateLaundryStatus(id: Long, status: String) = invoiceDao.updateLaundryStatus(id, status)

    suspend fun deleteLaundryInvoice(invoiceId: Long) {
        db.withTransaction {
            reverseLaundryAccounting(invoiceId)
            invoiceDao.deleteLaundryItemsByInvoice(invoiceId)
            invoiceDao.deleteLaundryById(invoiceId)
        }
    }

    private suspend fun reverseLaundryAccounting(invoiceId: Long) {
        val old = invoiceDao.getLaundryById(invoiceId) ?: return
        if (old.totalAmount > 0.0) {
            val debitCode = if (old.paymentMethod == "CREDIT") "1002" else "1001"
            accountingDao.adjustAccountBalance(debitCode, -old.totalAmount)
            accountingDao.adjustAccountBalance("4001", -old.totalAmount)
            accountingDao.deleteJournalByRef("LAUNDRY", old.invoiceNumber)
        }
    }

    // --- Inventory Audits (قسم الجرد المتكامل) ---
    suspend fun nextAuditNumber(): String {
        val count = accountingDao.getInventoryAuditsSync().size + 1
        return String.format(Locale.US, "AUD-%05d", count)
    }

    suspend fun getAuditWithItems(auditId: Long): Pair<InventoryAuditEntity, List<InventoryAuditItemEntity>>? {
        val audit = accountingDao.getInventoryAuditsSync().firstOrNull { it.id == auditId } ?: return null
        val items = accountingDao.getInventoryAuditItems(auditId)
        return audit to items
    }

    suspend fun saveInventoryAudit(
        audit: InventoryAuditEntity,
        items: List<InventoryAuditItemEntity>,
        applyToStock: Boolean
    ): Long {
        return db.withTransaction {
            val savedId = accountingDao.insertInventoryAudit(audit.copy(appliedToStock = applyToStock))
            accountingDao.deleteInventoryAuditItems(savedId)
            val boundItems = items.map { it.copy(id = 0, auditId = savedId) }
            accountingDao.insertInventoryAuditItems(boundItems)

            if (applyToStock) {
                boundItems.forEach { item ->
                    if (item.varianceQty != 0.0 && item.productId > 0L) {
                        val prod = catalogDao.getProductById(item.productId)
                        if (prod != null) {
                            val newQty = (prod.currentQuantity + item.varianceQty).coerceAtLeast(0.0)
                            val delta = newQty - prod.currentQuantity
                            catalogDao.adjustProductQuantity(prod.id, delta)
                            accountingDao.insertStockMovement(
                                StockMovementEntity(
                                    productId = prod.id,
                                    productName = prod.name,
                                    warehouseId = audit.warehouseId,
                                    warehouseName = audit.warehouseName,
                                    movementType = if (delta >= 0) "ADJUST_IN" else "ADJUST_OUT",
                                    quantityDelta = delta,
                                    balanceAfter = newQty,
                                    referenceNumber = audit.auditNumber,
                                    notes = "تسوية جرد (${if (audit.periodType == "WEEKLY") "أسبوعي" else if (audit.periodType == "MONTHLY") "شهري" else "مخصص"})"
                                )
                            )
                        }
                    }
                }
            }
            savedId
        }
    }

    suspend fun deleteInventoryAudit(auditId: Long) {
        db.withTransaction {
            accountingDao.deleteInventoryAuditItems(auditId)
            accountingDao.deleteInventoryAudit(auditId)
        }
    }

    // --- Treasury Vouchers & Expenses ---
    suspend fun addVoucher(
        type: String,
        amount: Double,
        date: String,
        partyType: String,
        partyId: Long,
        partyName: String,
        category: String,
        paymentMethod: String = "CASH",
        walletName: String = "",
        walletNoticeNumber: String = "",
        referenceNumber: String = "",
        notes: String = ""
    ): Long {
        return db.withTransaction {
            val existing = accountingDao.getVouchersSync()
            val prefix = when (type) {
                "RECEIPT" -> "RV-"
                "DEBT_PAYMENT" -> "DP-"
                "PAYMENT" -> "PV-"
                else -> "EX-"
            }
            val maxSuffix = existing
                .filter { it.type == type }
                .mapNotNull { it.voucherNumber.removePrefix(prefix).toIntOrNull() }
                .maxOrNull() ?: 0
            val voucherNum = String.format(Locale.US, "%s%05d", prefix, maxSuffix + 1)

            val savedId = accountingDao.insertVoucher(
                TreasuryVoucherEntity(
                    voucherNumber = voucherNum,
                    type = type,
                    amount = round2(amount),
                    voucherDate = date,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName.ifBlank { "نقدي" },
                    category = category.trim(),
                    paymentMethod = paymentMethod,
                    walletName = walletName,
                    walletNoticeNumber = walletNoticeNumber,
                    referenceNumber = referenceNumber,
                    notes = notes.trim()
                )
            )

            val cleanAmt = round2(amount)
            when (type) {
                "RECEIPT" -> {
                    accountingDao.adjustAccountBalance("1001", cleanAmt)
                    val isCustomer = partyType == "CUSTOMER"
                    val creditCode = if (isCustomer) "1002" else "3001"
                    val creditName = if (isCustomer) "ذمم العملاء (المدينون)" else "رأس المال / مقبوضات"
                    accountingDao.adjustAccountBalance(creditCode, if (isCustomer) -cleanAmt else cleanAmt)
                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = date,
                            description = "سند قبض رقم $voucherNum - ${partyName.ifBlank { category }}",
                            referenceType = "VOUCHER",
                            referenceNumber = voucherNum,
                            debitAccountCode = "1001",
                            debitAccountName = "الصندوق الرئيسي (النقدية)",
                            creditAccountCode = creditCode,
                            creditAccountName = creditName,
                            amount = cleanAmt
                        )
                    )
                }
                "DEBT_PAYMENT" -> {
                    accountingDao.adjustAccountBalance("1001", cleanAmt)
                    accountingDao.adjustAccountBalance("1002", -cleanAmt)
                    val payLabel = if (paymentMethod == "WALLET") "$walletName ($walletNoticeNumber)" else "نقدي"
                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = date,
                            description = "سداد دين عميل ($voucherNum) - $partyName [$payLabel]",
                            referenceType = "VOUCHER",
                            referenceNumber = voucherNum,
                            debitAccountCode = "1001",
                            debitAccountName = "الصندوق الرئيسي (النقدية)",
                            creditAccountCode = "1002",
                            creditAccountName = "ذمم العملاء (المدينون)",
                            amount = cleanAmt
                        )
                    )
                }
                "PAYMENT", "EXPENSE" -> {
                    val isSupplier = type == "PAYMENT" && partyType == "SUPPLIER"
                    val debitCode = if (isSupplier) "2001" else "5002"
                    val debitName = if (isSupplier) "ذمم الموردين (الدائنون)" else "المصروفات التشغيلية"
                    val creditCode = if (paymentMethod == "CREDIT") "2001" else "1001"
                    val creditName = if (paymentMethod == "CREDIT") "ذمم الموردين (الدائنون)" else "الصندوق الرئيسي (النقدية)"

                    if (isSupplier) {
                        accountingDao.adjustAccountBalance("2001", -cleanAmt)
                        accountingDao.adjustAccountBalance("1001", -cleanAmt)
                    } else {
                        accountingDao.adjustAccountBalance(creditCode, if (paymentMethod == "CREDIT") cleanAmt else -cleanAmt)
                        accountingDao.adjustAccountBalance(debitCode, cleanAmt)
                    }

                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = date,
                            description = "${if (type == "EXPENSE") "مصروف ($category)" else "سند صرف"} رقم $voucherNum - ${partyName.ifBlank { category }}",
                            referenceType = "VOUCHER",
                            referenceNumber = voucherNum,
                            debitAccountCode = debitCode,
                            debitAccountName = debitName,
                            creditAccountCode = creditCode,
                            creditAccountName = creditName,
                            amount = cleanAmt
                        )
                    )
                }
            }
            savedId
        }
    }

    suspend fun deleteVoucher(voucher: TreasuryVoucherEntity) {
        db.withTransaction {
            when (voucher.type) {
                "RECEIPT" -> {
                    accountingDao.adjustAccountBalance("1001", -voucher.amount)
                    if (voucher.partyType == "CUSTOMER") {
                        accountingDao.adjustAccountBalance("1002", voucher.amount)
                    } else {
                        accountingDao.adjustAccountBalance("3001", -voucher.amount)
                    }
                }
                "DEBT_PAYMENT" -> {
                    accountingDao.adjustAccountBalance("1001", -voucher.amount)
                    accountingDao.adjustAccountBalance("1002", voucher.amount)
                }
                "PAYMENT", "EXPENSE" -> {
                    if (voucher.type == "PAYMENT" && voucher.partyType == "SUPPLIER") {
                        accountingDao.adjustAccountBalance("2001", voucher.amount)
                        accountingDao.adjustAccountBalance("1001", voucher.amount)
                    } else {
                        if (voucher.paymentMethod == "CREDIT") {
                            accountingDao.adjustAccountBalance("2001", -voucher.amount)
                        } else {
                            accountingDao.adjustAccountBalance("1001", voucher.amount)
                        }
                        accountingDao.adjustAccountBalance("5002", -voucher.amount)
                    }
                }
            }
            accountingDao.deleteJournalByRef("VOUCHER", voucher.voucherNumber)
            accountingDao.deleteVoucher(voucher)
        }
    }

    suspend fun addManualJournalEntry(
        date: String,
        description: String,
        debitAccount: AccountEntity,
        creditAccount: AccountEntity,
        amount: Double
    ) {
        if (amount <= 0.0) return
        db.withTransaction {
            val cleanAmt = round2(amount)
            val entryNum = nextJournalNumber()
            accountingDao.adjustAccountBalance(debitAccount.code, cleanAmt)
            accountingDao.adjustAccountBalance(creditAccount.code, -cleanAmt)
            accountingDao.insertJournalEntry(
                JournalEntryEntity(
                    entryNumber = entryNum,
                    entryDate = date,
                    description = description.trim(),
                    referenceType = "MANUAL",
                    referenceNumber = entryNum,
                    debitAccountCode = debitAccount.code,
                    debitAccountName = debitAccount.name,
                    creditAccountCode = creditAccount.code,
                    creditAccountName = creditAccount.name,
                    amount = cleanAmt
                )
            )
        }
    }

    private suspend fun nextJournalNumber(): String {
        val count = accountingDao.getJournalEntriesSync().size + 1
        return String.format(Locale.US, "JE-%05d", count)
    }

    // --- Network Cards Module (قسم كروت الشبكات المستقل) ---
    suspend fun saveNetworkCardCategory(category: NetworkCardCategoryEntity): Long =
        networkCardsDao.insertCategory(
            category.copy(
                name = category.name.trim(),
                purchasePrice = round2(category.purchasePrice),
                salePrice = round2(category.salePrice),
                notes = category.notes.trim()
            )
        )

    suspend fun deleteNetworkCardCategory(category: NetworkCardCategoryEntity) =
        networkCardsDao.deleteCategory(category)

    suspend fun addNetworkCardsBatch(
        categoryId: Long,
        categoryName: String,
        purchasePrice: Double,
        salePrice: Double,
        cardNumbers: List<String>
    ): Int {
        val cleaned = cardNumbers.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleaned.isEmpty()) return 0
        return db.withTransaction {
            val existingSet = networkCardsDao.getCardsSync().map { it.cardNumber.trim() }.toHashSet()
            val toInsert = cleaned.filter { !existingSet.contains(it) }.map { num ->
                NetworkCardEntity(
                    categoryId = categoryId,
                    categoryName = categoryName.trim(),
                    cardNumber = num,
                    purchasePrice = round2(purchasePrice),
                    salePrice = round2(salePrice),
                    status = "AVAILABLE"
                )
            }
            if (toInsert.isNotEmpty()) {
                networkCardsDao.insertCards(toInsert)
            }
            toInsert.size
        }
    }

    suspend fun updateNetworkCard(card: NetworkCardEntity) = networkCardsDao.updateCard(card)

    suspend fun deleteNetworkCard(card: NetworkCardEntity) = networkCardsDao.deleteCard(card)

    suspend fun nextNetworkCardSaleNumber(): String {
        val existing = networkCardsDao.getSalesSync()
        val maxNum = existing.mapNotNull { it.invoiceNumber.removePrefix("NET-").toIntOrNull() }.maxOrNull() ?: 0
        return String.format(Locale.US, "NET-%05d", maxNum + 1)
    }

    suspend fun sellNetworkCard(
        categoryId: Long,
        specificCardId: Long? = null,
        customerId: Long = 0,
        customerName: String = "عميل نقدي",
        customerPhone: String = "",
        paymentMethod: String = "CASH",
        walletName: String = "",
        walletNoticeNumber: String = "",
        saleDate: String = todayFormatted(),
        notes: String = ""
    ): NetworkCardSaleEntity? {
        return db.withTransaction {
            val card = if (specificCardId != null && specificCardId > 0L) {
                networkCardsDao.getCardById(specificCardId)?.takeIf { it.status == "AVAILABLE" }
            } else {
                networkCardsDao.getFirstAvailableCardInCategory(categoryId)
            } ?: return@withTransaction null

            val cleanCustomer = customerName.trim().ifBlank { "عميل نقدي" }
            val resolvedCustomerId = if (customerId == 0L && cleanCustomer != "عميل نقدي") {
                val found = if (customerPhone.isNotBlank()) catalogDao.findCustomerByPhone(customerPhone.trim())
                else catalogDao.findCustomerByName(cleanCustomer)
                found?.id ?: catalogDao.insertCustomer(
                    CustomerEntity(name = cleanCustomer, phone = customerPhone.trim())
                )
            } else customerId

            val invNum = nextNetworkCardSaleNumber()
            val salePrice = round2(card.salePrice)
            val purchasePrice = round2(card.purchasePrice)
            val profit = round2(salePrice - purchasePrice)

            val sale = NetworkCardSaleEntity(
                invoiceNumber = invNum,
                categoryId = card.categoryId,
                categoryName = card.categoryName,
                cardId = card.id,
                cardNumber = card.cardNumber,
                customerId = resolvedCustomerId,
                customerName = cleanCustomer,
                customerPhone = customerPhone.trim(),
                paymentMethod = paymentMethod,
                walletName = walletName,
                walletNoticeNumber = walletNoticeNumber,
                saleDate = saleDate,
                purchasePrice = purchasePrice,
                salePrice = salePrice,
                profit = profit,
                notes = notes.trim()
            )
            val saleId = networkCardsDao.insertSale(sale)
            networkCardsDao.updateCard(
                card.copy(
                    status = "SOLD",
                    soldInvoiceId = saleId,
                    customerName = cleanCustomer,
                    soldAt = System.currentTimeMillis()
                )
            )

            if (salePrice > 0.0) {
                val isCredit = paymentMethod == "CREDIT"
                val debitCode = if (isCredit) "1002" else "1001"
                val debitName = if (isCredit) "ذمم العملاء (المدينون)" else "الصندوق الرئيسي (النقدية)"
                accountingDao.adjustAccountBalance(debitCode, salePrice)
                accountingDao.adjustAccountBalance("4001", salePrice)
                accountingDao.insertJournalEntry(
                    JournalEntryEntity(
                        entryNumber = nextJournalNumber(),
                        entryDate = saleDate,
                        description = "بيع كرت شبكة ($invNum) - ${card.categoryName} - $cleanCustomer",
                        referenceType = "NETWORK_CARD",
                        referenceNumber = invNum,
                        debitAccountCode = debitCode,
                        debitAccountName = debitName,
                        creditAccountCode = "4001",
                        creditAccountName = "إيرادات المبيعات والخدمات",
                        amount = salePrice
                    )
                )
            }
            sale.copy(id = saleId)
        }
    }

    suspend fun deleteNetworkCardSale(sale: NetworkCardSaleEntity) {
        db.withTransaction {
            val card = networkCardsDao.getCardById(sale.cardId)
            if (card != null) {
                networkCardsDao.updateCard(
                    card.copy(status = "AVAILABLE", soldInvoiceId = 0, customerName = "", soldAt = 0)
                )
            }
            if (sale.salePrice > 0.0) {
                val debitCode = if (sale.paymentMethod == "CREDIT") "1002" else "1001"
                accountingDao.adjustAccountBalance(debitCode, -sale.salePrice)
                accountingDao.adjustAccountBalance("4001", -sale.salePrice)
                accountingDao.deleteJournalByRef("NETWORK_CARD", sale.invoiceNumber)
            }
            networkCardsDao.deleteSale(sale)
        }
    }

    // --- Returns Module (قسم المرتجعات المتزامن) ---
    suspend fun nextReturnNumber(returnType: String): String {
        val prefix = if (returnType == "PURCHASE_RETURN") "PR-" else "SR-"
        val existing = returnsClosingDao.getReturnsSync()
        val maxNum = existing.filter { it.returnType == returnType }
            .mapNotNull { it.returnNumber.removePrefix(prefix).toIntOrNull() }
            .maxOrNull() ?: 0
        return String.format(Locale.US, "%s%05d", prefix, maxNum + 1)
    }

    suspend fun getReturnWithItems(returnId: Long): Pair<ReturnInvoiceEntity, List<ReturnItemEntity>>? {
        val inv = returnsClosingDao.getReturnById(returnId) ?: return null
        val items = returnsClosingDao.getReturnItems(returnId)
        return inv to items
    }

    suspend fun saveReturnInvoice(returnInv: ReturnInvoiceEntity, items: List<ReturnItemEntity>): Long {
        return db.withTransaction {
            if (returnInv.id > 0L) reverseReturnImpact(returnInv.id)

            val computedTotal = round2(items.sumOf { round2(it.quantity * it.unitPrice) })
            val savedId = returnsClosingDao.insertReturn(returnInv.copy(totalAmount = computedTotal))
            returnsClosingDao.deleteReturnItems(savedId)
            val boundItems = items.map {
                it.copy(id = 0, returnInvoiceId = savedId, lineTotal = round2(it.quantity * it.unitPrice))
            }
            returnsClosingDao.insertReturnItems(boundItems)

            val defaultWh = catalogDao.getWarehousesSync().firstOrNull()
            val isSaleReturn = returnInv.returnType == "SALE_RETURN"
            var totalCost = 0.0

            boundItems.forEach { item ->
                if (item.productId > 0L && item.quantity > 0.0) {
                    val prod = catalogDao.getProductById(item.productId)
                    if (prod != null) {
                        val delta = if (isSaleReturn) item.quantity else -item.quantity
                        val newQty = (prod.currentQuantity + delta).coerceAtLeast(0.0)
                        val actualDelta = newQty - prod.currentQuantity
                        catalogDao.adjustProductQuantity(prod.id, actualDelta)
                        if (isSaleReturn) {
                            catalogDao.adjustProductSoldQty(prod.id, -item.quantity)
                            totalCost += round2(item.quantity * prod.purchasePrice)
                        }
                        accountingDao.insertStockMovement(
                            StockMovementEntity(
                                productId = prod.id,
                                productName = prod.name,
                                warehouseId = prod.warehouseId,
                                warehouseName = defaultWh?.name ?: "المستودع الرئيسي",
                                movementType = if (isSaleReturn) "SALE_RETURN" else "PURCHASE_RETURN",
                                quantityDelta = actualDelta,
                                balanceAfter = newQty,
                                referenceNumber = returnInv.returnNumber,
                                notes = "${if (isSaleReturn) "مرتجع مبيعات" else "مرتجع مشتريات"} - ${returnInv.partyName}"
                            )
                        )
                    }
                }
            }

            if (computedTotal > 0.0) {
                if (isSaleReturn) {
                    val creditCode = if (returnInv.refundMethod == "CREDIT_ADJUST") "1002" else "1001"
                    val creditName = if (returnInv.refundMethod == "CREDIT_ADJUST") "ذمم العملاء (المدينون)" else "الصندوق الرئيسي (النقدية)"
                    accountingDao.adjustAccountBalance("4001", -computedTotal)
                    accountingDao.adjustAccountBalance(creditCode, -computedTotal)
                    if (totalCost > 0.0) {
                        accountingDao.adjustAccountBalance("1003", totalCost)
                        accountingDao.adjustAccountBalance("5001", -totalCost)
                    }
                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = returnInv.returnDate,
                            description = "مرتجع مبيعات ${returnInv.returnNumber} - ${returnInv.partyName}",
                            referenceType = "RETURN",
                            referenceNumber = returnInv.returnNumber,
                            debitAccountCode = "4001",
                            debitAccountName = "إيرادات المبيعات والخدمات",
                            creditAccountCode = creditCode,
                            creditAccountName = creditName,
                            amount = computedTotal
                        )
                    )
                } else {
                    val debitCode = if (returnInv.refundMethod == "CREDIT_ADJUST") "2001" else "1001"
                    val debitName = if (returnInv.refundMethod == "CREDIT_ADJUST") "ذمم الموردين (الدائنون)" else "الصندوق الرئيسي (النقدية)"
                    accountingDao.adjustAccountBalance("1003", -computedTotal)
                    accountingDao.adjustAccountBalance(debitCode, if (debitCode == "2001") -computedTotal else computedTotal)
                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = returnInv.returnDate,
                            description = "مرتجع مشتريات ${returnInv.returnNumber} - ${returnInv.partyName}",
                            referenceType = "RETURN",
                            referenceNumber = returnInv.returnNumber,
                            debitAccountCode = debitCode,
                            debitAccountName = debitName,
                            creditAccountCode = "1003",
                            creditAccountName = "المخزون السلعي",
                            amount = computedTotal
                        )
                    )
                }
            }
            savedId
        }
    }

    suspend fun deleteReturnInvoice(returnId: Long) {
        db.withTransaction {
            reverseReturnImpact(returnId)
            returnsClosingDao.deleteReturnItems(returnId)
            returnsClosingDao.deleteReturnById(returnId)
        }
    }

    private suspend fun reverseReturnImpact(returnId: Long) {
        val old = returnsClosingDao.getReturnById(returnId) ?: return
        val isSaleReturn = old.returnType == "SALE_RETURN"
        var totalCost = 0.0
        returnsClosingDao.getReturnItems(returnId).forEach { item ->
            if (item.productId > 0L) {
                val prod = catalogDao.getProductById(item.productId)
                val reverseDelta = if (isSaleReturn) -item.quantity else item.quantity
                catalogDao.adjustProductQuantity(item.productId, reverseDelta)
                if (isSaleReturn) {
                    catalogDao.adjustProductSoldQty(item.productId, item.quantity)
                    if (prod != null) totalCost += round2(item.quantity * prod.purchasePrice)
                }
            }
        }
        if (old.totalAmount > 0.0) {
            if (isSaleReturn) {
                val creditCode = if (old.refundMethod == "CREDIT_ADJUST") "1002" else "1001"
                accountingDao.adjustAccountBalance("4001", old.totalAmount)
                accountingDao.adjustAccountBalance(creditCode, old.totalAmount)
                if (totalCost > 0.0) {
                    accountingDao.adjustAccountBalance("1003", -totalCost)
                    accountingDao.adjustAccountBalance("5001", totalCost)
                }
            } else {
                val debitCode = if (old.refundMethod == "CREDIT_ADJUST") "2001" else "1001"
                accountingDao.adjustAccountBalance("1003", old.totalAmount)
                accountingDao.adjustAccountBalance(debitCode, if (debitCode == "2001") old.totalAmount else -old.totalAmount)
            }
            accountingDao.deleteJournalByRef("RETURN", old.returnNumber)
        }
    }

    // --- Customer Debts & Collection (الديون والذمم) ---
    suspend fun collectCustomerDebt(
        customerId: Long,
        customerName: String,
        amount: Double,
        date: String,
        paymentMethod: String = "CASH",
        walletName: String = "",
        walletNoticeNumber: String = "",
        notes: String = ""
    ): Long {
        return addVoucher(
            type = "DEBT_PAYMENT",
            amount = amount,
            date = date,
            partyType = "CUSTOMER",
            partyId = customerId,
            partyName = customerName,
            category = "سداد دين عميل",
            paymentMethod = paymentMethod,
            walletName = walletName,
            walletNoticeNumber = walletNoticeNumber,
            referenceNumber = "DEBT-$customerId",
            notes = notes
        )
    }

    // --- Daily Closing (الإغلاق اليومي المستقل) ---
    suspend fun nextClosingNumber(): String {
        val existing = returnsClosingDao.getDailyClosingsSync()
        val maxNum = existing.mapNotNull { it.closingNumber.removePrefix("CLOSE-").toIntOrNull() }.maxOrNull() ?: 0
        return String.format(Locale.US, "CLOSE-%05d", maxNum + 1)
    }

    suspend fun buildLiveDailyClosingDraft(
        sinceTimestamp: Long,
        closingDate: String,
        closingTime: String,
        resetCountersApplied: Boolean,
        notes: String = ""
    ): DailyClosingEntity {
        val now = System.currentTimeMillis()
        val salesList = invoiceDao.getSalesSync().filter {
            it.status == "COMPLETED" && it.invoiceTimestamp >= sinceTimestamp &&
                (sinceTimestamp > 0L || it.invoiceDate == closingDate)
        }
        val allSaleItems = invoiceDao.getAllSaleItemsSync()
        val saleIds = salesList.map { it.id }.toHashSet()
        val matchedSaleItems = allSaleItems.filter { saleIds.contains(it.saleInvoiceId) }
        val salesTotal = round2(salesList.sumOf { it.totalAmount })
        val salesCost = round2(matchedSaleItems.sumOf { round2(it.quantity * it.costPriceAtSale) })
        val salesProfit = round2(salesTotal - salesCost)

        val laundryList = invoiceDao.getLaundryInvoicesSync().filter {
            it.invoiceTimestamp >= sinceTimestamp && (sinceTimestamp > 0L || it.invoiceDate == closingDate)
        }
        val laundryTotal = round2(laundryList.sumOf { it.totalAmount })

        val cardSalesList = networkCardsDao.getSalesSync().filter {
            it.timestamp >= sinceTimestamp && (sinceTimestamp > 0L || it.saleDate == closingDate)
        }
        val cardsTotal = round2(cardSalesList.sumOf { it.salePrice })
        val cardsProfit = round2(cardSalesList.sumOf { it.profit })

        val returnsList = returnsClosingDao.getReturnsSync().filter {
            it.returnType == "SALE_RETURN" && it.timestamp >= sinceTimestamp && (sinceTimestamp > 0L || it.returnDate == closingDate)
        }
        val returnsTotal = round2(returnsList.sumOf { it.totalAmount })

        val expensesList = accountingDao.getVouchersSync().filter {
            (it.type == "EXPENSE" || it.type == "PAYMENT") && it.timestamp >= sinceTimestamp &&
                (sinceTimestamp > 0L || it.voucherDate == closingDate)
        }
        val expensesTotal = round2(expensesList.sumOf { it.amount })

        val cashInHand = round2(accountingDao.getAccountByCode("1001")?.balance ?: 0.0)
        val grandTotalRevenue = round2(salesTotal + laundryTotal + cardsTotal - returnsTotal)
        val netProfit = round2(salesProfit + laundryTotal + cardsProfit - expensesTotal - returnsTotal)

        return DailyClosingEntity(
            closingNumber = nextClosingNumber(),
            closingDate = closingDate,
            closingTime = closingTime,
            periodStartTimestamp = sinceTimestamp,
            periodEndTimestamp = now,
            salesCount = salesList.size,
            salesTotal = salesTotal,
            salesProfit = salesProfit,
            laundryCount = laundryList.size,
            laundryTotal = laundryTotal,
            cardsCount = cardSalesList.size,
            cardsTotal = cardsTotal,
            cardsProfit = cardsProfit,
            returnsTotal = returnsTotal,
            expensesTotal = expensesTotal,
            grandTotalRevenue = grandTotalRevenue,
            netProfit = netProfit,
            cashInHand = cashInHand,
            resetCountersApplied = resetCountersApplied,
            notes = notes
        )
    }

    suspend fun saveDailyClosing(closing: DailyClosingEntity): Long =
        returnsClosingDao.insertDailyClosing(closing)

    suspend fun deleteDailyClosing(closing: DailyClosingEntity) =
        returnsClosingDao.deleteDailyClosing(closing)

    // --- Users & Permissions Module (قسم المستخدمين وصلاحياتهم) ---
    suspend fun saveAppUser(user: AppUserEntity): Long {
        val cleanUser = user.copy(
            fullName = user.fullName.trim(),
            username = user.username.trim().lowercase(Locale.US),
            phone = user.phone.trim(),
            notes = user.notes.trim()
        )
        return usersAndAssetsDao.insertUser(cleanUser)
    }

    suspend fun deleteAppUser(user: AppUserEntity): Boolean {
        val all = usersAndAssetsDao.getUsersSync()
        if (user.isSuperAdmin && all.count { it.isSuperAdmin && it.isActive } <= 1) {
            return false
        }
        usersAndAssetsDao.deleteUser(user)
        return true
    }

    // --- Fixed Assets Module (قسم الأصول الثابتة) ---
    suspend fun nextAssetCode(): String {
        val existing = usersAndAssetsDao.getAssetsSync()
        val maxNum = existing.mapNotNull { it.assetCode.removePrefix("AST-").toIntOrNull() }.maxOrNull() ?: 0
        return String.format(Locale.US, "AST-%05d", maxNum + 1)
    }

    suspend fun saveFixedAsset(asset: FixedAssetEntity): Long {
        return db.withTransaction {
            val isNew = asset.id == 0L
            val code = asset.assetCode.ifBlank { nextAssetCode() }
            val clean = asset.copy(
                assetCode = code,
                name = asset.name.trim(),
                category = asset.category.ifBlank { "أجهزة ومعدات" },
                purchaseCost = round2(asset.purchaseCost),
                accumulatedDepreciation = round2(asset.accumulatedDepreciation),
                annualDepreciationRate = round2(asset.annualDepreciationRate),
                location = asset.location.trim(),
                custodianName = asset.custodianName.trim(),
                notes = asset.notes.trim()
            )
            val savedId = usersAndAssetsDao.insertAsset(clean)
            if (isNew && clean.purchaseCost > 0.0) {
                accountingDao.adjustAccountBalance("1004", clean.purchaseCost)
                val (creditCode, creditName) = when (clean.fundingSource) {
                    "CAPITAL" -> "3001" to "رأس المال / رصيد افتتاحي"
                    "CREDIT" -> "2001" to "ذمم الموردين (الدائنون)"
                    else -> "1001" to "الصندوق الرئيسي (النقدية)"
                }
                val creditDelta = if (clean.fundingSource == "CASH") -clean.purchaseCost else clean.purchaseCost
                accountingDao.adjustAccountBalance(creditCode, creditDelta)
                accountingDao.insertJournalEntry(
                    JournalEntryEntity(
                        entryNumber = nextJournalNumber(),
                        entryDate = clean.purchaseDate,
                        description = "إثبات أصل ثابت (${clean.assetCode}) - ${clean.name}",
                        referenceType = "ASSET",
                        referenceNumber = clean.assetCode,
                        debitAccountCode = "1004",
                        debitAccountName = "الأصول الثابتة",
                        creditAccountCode = creditCode,
                        creditAccountName = creditName,
                        amount = clean.purchaseCost
                    )
                )
            }
            savedId
        }
    }

    suspend fun recordAssetDepreciation(asset: FixedAssetEntity, amount: Double, date: String, notes: String) {
        val cleanAmt = round2(amount).coerceAtMost((asset.purchaseCost - asset.accumulatedDepreciation).coerceAtLeast(0.0))
        if (cleanAmt <= 0.0) return
        db.withTransaction {
            val newAcc = round2(asset.accumulatedDepreciation + cleanAmt)
            usersAndAssetsDao.updateAssetDepreciation(asset.id, newAcc)
            accountingDao.adjustAccountBalance("5003", cleanAmt)
            accountingDao.adjustAccountBalance("1004", -cleanAmt)
            accountingDao.insertJournalEntry(
                JournalEntryEntity(
                    entryNumber = nextJournalNumber(),
                    entryDate = date,
                    description = "إهلاك أصل (${asset.assetCode}) - ${asset.name}${if (notes.isNotBlank()) " ($notes)" else ""}",
                    referenceType = "ASSET_DEP",
                    referenceNumber = asset.assetCode,
                    debitAccountCode = "5003",
                    debitAccountName = "مصروف إهلاك الأصول",
                    creditAccountCode = "1004",
                    creditAccountName = "الأصول الثابتة",
                    amount = cleanAmt
                )
            )
        }
    }

    suspend fun deleteFixedAsset(asset: FixedAssetEntity) {
        db.withTransaction {
            val netBook = asset.bookValue
            if (netBook > 0.0) {
                accountingDao.adjustAccountBalance("1004", -netBook)
                when (asset.fundingSource) {
                    "CAPITAL" -> accountingDao.adjustAccountBalance("3001", -asset.purchaseCost)
                    "CREDIT" -> accountingDao.adjustAccountBalance("2001", -asset.purchaseCost)
                    else -> accountingDao.adjustAccountBalance("1001", asset.purchaseCost)
                }
                if (asset.accumulatedDepreciation > 0.0) {
                    accountingDao.adjustAccountBalance("5003", -asset.accumulatedDepreciation)
                }
            }
            accountingDao.deleteJournalByRef("ASSET", asset.assetCode)
            accountingDao.deleteJournalByRef("ASSET_DEP", asset.assetCode)
            usersAndAssetsDao.deleteAsset(asset)
        }
    }

    // --- Encrypted & Comprehensive Text Backup / Restore (v4) ---
    suspend fun buildBackupPayload(): BackupPayload {
        return BackupPayload(
            version = 4,
            exportedAt = System.currentTimeMillis(),
            warehouses = catalogDao.getWarehousesSync(),
            categories = catalogDao.getCategoriesSync(),
            units = catalogDao.getUnitsSync(),
            suppliers = catalogDao.getSuppliersSync(),
            customers = catalogDao.getCustomersSync(),
            salesReps = catalogDao.getSalesRepsSync(),
            products = catalogDao.getProductsSync(),
            electronicWallets = catalogDao.getWalletsSync(),
            purchaseInvoices = invoiceDao.getPurchasesSync(),
            purchaseItems = invoiceDao.getAllPurchaseItemsSync(),
            saleInvoices = invoiceDao.getSalesSync(),
            saleItems = invoiceDao.getAllSaleItemsSync(),
            laundryInvoices = invoiceDao.getLaundryInvoicesSync(),
            laundryItems = invoiceDao.getAllLaundryItemsSync(),
            inventoryAudits = accountingDao.getInventoryAuditsSync(),
            inventoryAuditItems = accountingDao.getAllInventoryAuditItemsSync(),
            treasuryVouchers = accountingDao.getVouchersSync(),
            stockMovements = accountingDao.getStockMovementsSync(),
            accounts = accountingDao.getAccountsSync(),
            journalEntries = accountingDao.getJournalEntriesSync(),
            networkCardCategories = networkCardsDao.getCategoriesSync(),
            networkCards = networkCardsDao.getCardsSync(),
            networkCardSales = networkCardsDao.getSalesSync(),
            returnInvoices = returnsClosingDao.getReturnsSync(),
            returnItems = returnsClosingDao.getAllReturnItemsSync(),
            dailyClosings = returnsClosingDao.getDailyClosingsSync(),
            appUsers = usersAndAssetsDao.getUsersSync(),
            fixedAssets = usersAndAssetsDao.getAssetsSync()
        )
    }

    suspend fun exportEncryptedBackup(password: String): ByteArray {
        val payload = buildBackupPayload()
        val plainBytes = json.encodeToString(BackupPayload.serializer(), payload).toByteArray(Charsets.UTF_8)
        return CryptoManager.encryptBackup(plainBytes, password)
    }

    suspend fun exportTextBackup(): String {
        val payload = buildBackupPayload()
        return json.encodeToString(BackupPayload.serializer(), payload)
    }

    suspend fun restoreEncryptedBackup(encryptedBytes: ByteArray, password: String) {
        val plainBytes = CryptoManager.decryptBackup(encryptedBytes, password)
        val payload = json.decodeFromString(BackupPayload.serializer(), plainBytes.toString(Charsets.UTF_8))
        applyBackupPayload(payload)
    }

    suspend fun restoreTextBackup(textContent: String) {
        val trimmed = textContent.trim()
        val payload = json.decodeFromString(BackupPayload.serializer(), trimmed)
        applyBackupPayload(payload)
    }

    private suspend fun applyBackupPayload(payload: BackupPayload) {
        db.withTransaction {
            db.clearAllTables()
            payload.warehouses.forEach { catalogDao.insertWarehouse(it) }
            payload.categories.forEach { catalogDao.insertCategory(it) }
            payload.units.forEach { catalogDao.insertUnit(it) }
            payload.suppliers.forEach { catalogDao.insertSupplier(it) }
            payload.customers.forEach { catalogDao.insertCustomer(it) }
            payload.salesReps.forEach { catalogDao.insertSalesRep(it) }
            payload.products.forEach { catalogDao.insertProduct(it) }
            payload.electronicWallets.forEach { catalogDao.insertWallet(it) }
            payload.purchaseInvoices.forEach { invoiceDao.insertPurchase(it) }
            invoiceDao.insertPurchaseItems(payload.purchaseItems)
            payload.saleInvoices.forEach { invoiceDao.insertSale(it) }
            invoiceDao.insertSaleItems(payload.saleItems)
            payload.laundryInvoices.forEach { invoiceDao.insertLaundryInvoice(it) }
            invoiceDao.insertLaundryItems(payload.laundryItems)
            payload.inventoryAudits.forEach { accountingDao.insertInventoryAudit(it) }
            accountingDao.insertInventoryAuditItems(payload.inventoryAuditItems)
            payload.treasuryVouchers.forEach { accountingDao.insertVoucher(it) }
            accountingDao.insertStockMovements(payload.stockMovements)
            accountingDao.insertAccounts(payload.accounts)
            accountingDao.insertJournalEntries(payload.journalEntries)
            payload.networkCardCategories.forEach { networkCardsDao.insertCategory(it) }
            networkCardsDao.insertCards(payload.networkCards)
            payload.networkCardSales.forEach { networkCardsDao.insertSale(it) }
            payload.returnInvoices.forEach { returnsClosingDao.insertReturn(it) }
            returnsClosingDao.insertReturnItems(payload.returnItems)
            payload.dailyClosings.forEach { returnsClosingDao.insertDailyClosing(it) }
            payload.appUsers.forEach { usersAndAssetsDao.insertUser(it) }
            payload.fixedAssets.forEach { usersAndAssetsDao.insertAsset(it) }
        }
        ensureSystemSeeded()
    }

    companion object {
        fun round2(value: Double): Double =
            BigDecimal.valueOf(if (value.isNaN() || value.isInfinite()) 0.0 else value)
                .setScale(2, RoundingMode.HALF_UP)
                .toDouble()

        fun todayFormatted(): String = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())

        fun nowTimeFormatted(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

        fun currentMonthPrefix(): String = SimpleDateFormat("yyyy/MM", Locale.US).format(Date())

        fun formatMoney(value: Double): String = String.format(Locale.US, "%,.2f", round2(value))

        fun formatQty(value: Double): String {
            val rounded = round2(value)
            return if (rounded % 1.0 == 0.0) {
                String.format(Locale.US, "%,d", rounded.toLong())
            } else {
                String.format(Locale.US, "%,.2f", rounded)
            }
        }

        fun computeCustomerDebts(
            customers: List<CustomerEntity>,
            sales: List<SaleInvoiceEntity>,
            laundryInvoices: List<LaundryInvoiceEntity>,
            cardSales: List<NetworkCardSaleEntity>,
            returns: List<ReturnInvoiceEntity>,
            vouchers: List<TreasuryVoucherEntity>
        ): List<CustomerDebtSummary> {
            val customerById = customers.associateBy { it.id }
            val namesSeen = linkedMapOf<String, MutableList<DebtLedgerLine>>()
            val resolvedCustomerMeta = linkedMapOf<String, CustomerEntity>()

            fun keyFor(cId: Long, cName: String): String {
                val c = if (cId > 0L) customerById[cId] else customers.firstOrNull { it.name.equals(cName.trim(), ignoreCase = true) }
                val cleanName = (c?.name ?: cName).trim().ifBlank { "عميل غير محدد" }
                if (c != null) resolvedCustomerMeta[cleanName] = c
                return cleanName
            }

            sales.filter { it.status == "COMPLETED" && it.paymentMethod == "CREDIT" && it.totalAmount > 0.0 }.forEach { s ->
                val k = keyFor(s.customerId, s.customerName)
                namesSeen.getOrPut(k) { mutableListOf() }.add(
                    DebtLedgerLine(
                        date = s.invoiceDate,
                        timestamp = s.invoiceTimestamp,
                        refNumber = s.invoiceNumber,
                        description = "فاتورة مبيعات آجلة",
                        debit = round2(s.totalAmount),
                        credit = 0.0
                    )
                )
            }
            laundryInvoices.filter { it.paymentMethod == "CREDIT" && it.totalAmount > 0.0 }.forEach { l ->
                val k = keyFor(l.customerId, l.customerName)
                namesSeen.getOrPut(k) { mutableListOf() }.add(
                    DebtLedgerLine(
                        date = l.invoiceDate,
                        timestamp = l.invoiceTimestamp,
                        refNumber = l.invoiceNumber,
                        description = "فاتورة مغسلة آجلة",
                        debit = round2(l.totalAmount),
                        credit = 0.0
                    )
                )
            }
            cardSales.filter { it.paymentMethod == "CREDIT" && it.salePrice > 0.0 }.forEach { nc ->
                val k = keyFor(nc.customerId, nc.customerName)
                namesSeen.getOrPut(k) { mutableListOf() }.add(
                    DebtLedgerLine(
                        date = nc.saleDate,
                        timestamp = nc.timestamp,
                        refNumber = nc.invoiceNumber,
                        description = "كرت شبكة آجل (${nc.categoryName})",
                        debit = round2(nc.salePrice),
                        credit = 0.0
                    )
                )
            }
            returns.filter { it.returnType == "SALE_RETURN" && it.refundMethod == "CREDIT_ADJUST" && it.totalAmount > 0.0 }.forEach { r ->
                val k = keyFor(r.partyId, r.partyName)
                namesSeen.getOrPut(k) { mutableListOf() }.add(
                    DebtLedgerLine(
                        date = r.returnDate,
                        timestamp = r.timestamp,
                        refNumber = r.returnNumber,
                        description = "مرتجع مبيعات خصم من الحساب",
                        debit = 0.0,
                        credit = round2(r.totalAmount)
                    )
                )
            }
            vouchers.filter { it.type == "DEBT_PAYMENT" || (it.type == "RECEIPT" && it.partyType == "CUSTOMER") }.forEach { v ->
                val k = keyFor(v.partyId, v.partyName)
                namesSeen.getOrPut(k) { mutableListOf() }.add(
                    DebtLedgerLine(
                        date = v.voucherDate,
                        timestamp = v.timestamp,
                        refNumber = v.voucherNumber,
                        description = "سداد دين (${if (v.paymentMethod == "WALLET") v.walletName else "نقدي"})",
                        debit = 0.0,
                        credit = round2(v.amount)
                    )
                )
            }

            return namesSeen.map { (name, lines) ->
                val meta = resolvedCustomerMeta[name]
                val debitSum = round2(lines.sumOf { it.debit })
                val creditSum = round2(lines.sumOf { it.credit })
                val remaining = round2((debitSum - creditSum).coerceAtLeast(0.0))
                CustomerDebtSummary(
                    customerId = meta?.id ?: 0L,
                    customerName = name,
                    phone = meta?.phone ?: "",
                    roomNumber = meta?.roomNumber ?: "",
                    totalDebit = debitSum,
                    totalPaid = creditSum,
                    remainingDebt = remaining,
                    lines = lines.sortedByDescending { it.timestamp }
                )
            }.sortedByDescending { it.remainingDebt }
        }

        /**
         * Returns days remaining until [expiryDate] (`yyyy/MM/dd`), or null if blank/invalid.
         * Negative means already expired.
         */
        fun daysUntilExpiry(expiryDate: String): Long? {
            val clean = expiryDate.trim()
            if (clean.isBlank()) return null
            return runCatching {
                val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.US).apply { isLenient = false }
                val exp = sdf.parse(clean) ?: return null
                val todayStr = sdf.format(Date())
                val today = sdf.parse(todayStr) ?: return null
                val diffMillis = exp.time - today.time
                TimeUnit.MILLISECONDS.toDays(diffMillis)
            }.getOrNull()
        }
    }
}
