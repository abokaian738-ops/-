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

class AbotalalRepository(private val db: AbotalalDatabase) {
    private val catalogDao = db.catalogDao()
    private val invoiceDao = db.invoiceDao()
    private val accountingDao = db.accountingDao()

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
                        AccountEntity(code = "2001", name = "ذمم الموردين (الدائنون)", type = "LIABILITY", balance = 0.0),
                        AccountEntity(code = "3001", name = "رأس المال", type = "EQUITY", balance = 0.0),
                        AccountEntity(code = "4001", name = "إيرادات المبيعات والخدمات", type = "REVENUE", balance = 0.0),
                        AccountEntity(code = "5001", name = "تكلفة المبيعات والمشتريات", type = "EXPENSE", balance = 0.0),
                        AccountEntity(code = "5002", name = "المصروفات التشغيلية", type = "EXPENSE", balance = 0.0)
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
                "PAYMENT" -> "PV-"
                else -> "EX-"
            }
            val num = (existing.count { it.type == type } + 1)
            val voucherNum = String.format(Locale.US, "%s%05d", prefix, num)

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
                    accountingDao.adjustAccountBalance("3001", cleanAmt)
                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = date,
                            description = "سند قبض رقم $voucherNum - ${partyName.ifBlank { category }}",
                            referenceType = "VOUCHER",
                            referenceNumber = voucherNum,
                            debitAccountCode = "1001",
                            debitAccountName = "الصندوق الرئيسي (النقدية)",
                            creditAccountCode = "3001",
                            creditAccountName = "رأس المال / مقبوضات",
                            amount = cleanAmt
                        )
                    )
                }
                "PAYMENT", "EXPENSE" -> {
                    val creditCode = if (paymentMethod == "CREDIT") "2001" else "1001"
                    val creditName = if (paymentMethod == "CREDIT") "ذمم الموردين (الدائنون)" else "الصندوق الرئيسي (النقدية)"
                    accountingDao.adjustAccountBalance(creditCode, if (paymentMethod == "CREDIT") cleanAmt else -cleanAmt)
                    accountingDao.adjustAccountBalance("5002", cleanAmt)
                    accountingDao.insertJournalEntry(
                        JournalEntryEntity(
                            entryNumber = nextJournalNumber(),
                            entryDate = date,
                            description = "${if (type == "EXPENSE") "مصروف ($category)" else "سند صرف"} رقم $voucherNum - ${partyName.ifBlank { category }}",
                            referenceType = "VOUCHER",
                            referenceNumber = voucherNum,
                            debitAccountCode = "5002",
                            debitAccountName = "المصروفات التشغيلية",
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
                    accountingDao.adjustAccountBalance("3001", -voucher.amount)
                }
                "PAYMENT", "EXPENSE" -> {
                    if (voucher.paymentMethod == "CREDIT") {
                        accountingDao.adjustAccountBalance("2001", -voucher.amount)
                    } else {
                        accountingDao.adjustAccountBalance("1001", voucher.amount)
                    }
                    accountingDao.adjustAccountBalance("5002", -voucher.amount)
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

    // --- Encrypted Backup & Restore ---
    suspend fun exportEncryptedBackup(password: String): ByteArray {
        val payload = BackupPayload(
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
            journalEntries = accountingDao.getJournalEntriesSync()
        )
        val plainBytes = json.encodeToString(BackupPayload.serializer(), payload).toByteArray(Charsets.UTF_8)
        return CryptoManager.encryptBackup(plainBytes, password)
    }

    suspend fun restoreEncryptedBackup(encryptedBytes: ByteArray, password: String) {
        val plainBytes = CryptoManager.decryptBackup(encryptedBytes, password)
        val payload = json.decodeFromString(BackupPayload.serializer(), plainBytes.toString(Charsets.UTF_8))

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
        }
        ensureSystemSeeded()
    }

    companion object {
        fun round2(value: Double): Double =
            BigDecimal.valueOf(if (value.isNaN() || value.isInfinite()) 0.0 else value)
                .setScale(2, RoundingMode.HALF_UP)
                .toDouble()

        fun todayFormatted(): String = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())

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
