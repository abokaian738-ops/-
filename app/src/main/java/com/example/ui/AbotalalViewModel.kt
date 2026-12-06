package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.prefs.AppSettings
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.AbotalalRepository
import com.example.security.CryptoManager
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DashboardMetrics(
    val currentBalance: Double = 0.0,
    val totalSales: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val todaySalesCount: Int = 0,
    val todaySalesAmount: Double = 0.0,
    val todayPurchasesCount: Int = 0,
    val todayPurchasesAmount: Double = 0.0,
    val lowStockCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val expiredCount: Int = 0
)

class AbotalalViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepo = SettingsRepository(application)
    private var repository: AbotalalRepository? = null

    private val _isDbReady = MutableStateFlow(false)
    val isDbReady: StateFlow<Boolean> = _isDbReady.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _warehouses = MutableStateFlow<List<WarehouseEntity>>(emptyList())
    val warehouses: StateFlow<List<WarehouseEntity>> = _warehouses.asStateFlow()

    private val _categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
    val categories: StateFlow<List<CategoryEntity>> = _categories.asStateFlow()

    private val _units = MutableStateFlow<List<UnitEntity>>(emptyList())
    val units: StateFlow<List<UnitEntity>> = _units.asStateFlow()

    private val _suppliers = MutableStateFlow<List<SupplierEntity>>(emptyList())
    val suppliers: StateFlow<List<SupplierEntity>> = _suppliers.asStateFlow()

    private val _customers = MutableStateFlow<List<CustomerEntity>>(emptyList())
    val customers: StateFlow<List<CustomerEntity>> = _customers.asStateFlow()

    private val _salesReps = MutableStateFlow<List<SalesRepEntity>>(emptyList())
    val salesReps: StateFlow<List<SalesRepEntity>> = _salesReps.asStateFlow()

    private val _wallets = MutableStateFlow<List<ElectronicWalletEntity>>(emptyList())
    val wallets: StateFlow<List<ElectronicWalletEntity>> = _wallets.asStateFlow()

    private val _products = MutableStateFlow<List<ProductEntity>>(emptyList())
    val products: StateFlow<List<ProductEntity>> = _products.asStateFlow()

    private val _purchases = MutableStateFlow<List<PurchaseInvoiceEntity>>(emptyList())
    val purchases: StateFlow<List<PurchaseInvoiceEntity>> = _purchases.asStateFlow()

    private val _sales = MutableStateFlow<List<SaleInvoiceEntity>>(emptyList())
    val sales: StateFlow<List<SaleInvoiceEntity>> = _sales.asStateFlow()

    private val _laundryInvoices = MutableStateFlow<List<LaundryInvoiceEntity>>(emptyList())
    val laundryInvoices: StateFlow<List<LaundryInvoiceEntity>> = _laundryInvoices.asStateFlow()

    private val _inventoryAudits = MutableStateFlow<List<InventoryAuditEntity>>(emptyList())
    val inventoryAudits: StateFlow<List<InventoryAuditEntity>> = _inventoryAudits.asStateFlow()

    private val _vouchers = MutableStateFlow<List<TreasuryVoucherEntity>>(emptyList())
    val vouchers: StateFlow<List<TreasuryVoucherEntity>> = _vouchers.asStateFlow()

    private val _stockMovements = MutableStateFlow<List<StockMovementEntity>>(emptyList())
    val stockMovements: StateFlow<List<StockMovementEntity>> = _stockMovements.asStateFlow()

    private val _accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val accounts: StateFlow<List<AccountEntity>> = _accounts.asStateFlow()

    private val _journalEntries = MutableStateFlow<List<JournalEntryEntity>>(emptyList())
    val journalEntries: StateFlow<List<JournalEntryEntity>> = _journalEntries.asStateFlow()

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        _accounts,
        _sales,
        _purchases,
        _products,
        settings
    ) { accounts, sales, purchases, products, appSettings ->
        val today = AbotalalRepository.todayFormatted()
        val cashBalance = accounts.firstOrNull { it.code == "1001" }?.balance ?: 0.0
        val completedSales = sales.filter { it.status == "COMPLETED" }
        val completedPurchases = purchases.filter { it.status == "COMPLETED" }
        val todaySales = completedSales.filter { it.invoiceDate == today }
        val todayPurchases = completedPurchases.filter { it.invoiceDate == today }
        val threshold = appSettings.expiryAlertDaysBefore.toLong()

        val expired = products.count {
            val d = AbotalalRepository.daysUntilExpiry(it.expiryDate)
            d != null && d < 0
        }
        val expiringSoon = products.count {
            val d = AbotalalRepository.daysUntilExpiry(it.expiryDate)
            d != null && d in 0..threshold
        }

        DashboardMetrics(
            currentBalance = AbotalalRepository.round2(cashBalance),
            totalSales = AbotalalRepository.round2(completedSales.sumOf { it.totalAmount }),
            totalPurchases = AbotalalRepository.round2(completedPurchases.sumOf { it.totalAmount }),
            todaySalesCount = todaySales.size,
            todaySalesAmount = AbotalalRepository.round2(todaySales.sumOf { it.totalAmount }),
            todayPurchasesCount = todayPurchases.size,
            todayPurchasesAmount = AbotalalRepository.round2(todayPurchases.sumOf { it.totalAmount }),
            lowStockCount = products.count { it.minStock > 0.0 && it.currentQuantity <= it.minStock },
            expiringSoonCount = expiringSoon,
            expiredCount = expired
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    init {
        initializeEncryptedDatabase()
    }

    private fun initializeEncryptedDatabase() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val currentSettings = settingsRepo.settingsFlow.first()
            _isUnlocked.value = !currentSettings.isPinEnabled

            val repo = withContext(Dispatchers.IO) {
                val passphrase = CryptoManager.getOrCreateDatabasePassphrase(ctx)
                val db = AbotalalDatabase.getInstance(ctx, passphrase)
                AbotalalRepository(db).also { it.ensureSystemSeeded() }
            }
            repository = repo
            _isDbReady.value = true

            NotificationHelper.ensureChannels(ctx)
            NotificationHelper.scheduleBackgroundMonitoring(
                ctx,
                currentSettings.notificationsEnabled && currentSettings.backgroundMonitoringEnabled
            )

            launch { repo.warehouses.collect { _warehouses.value = it } }
            launch { repo.categories.collect { _categories.value = it } }
            launch { repo.units.collect { _units.value = it } }
            launch { repo.suppliers.collect { _suppliers.value = it } }
            launch { repo.customers.collect { _customers.value = it } }
            launch { repo.salesReps.collect { _salesReps.value = it } }
            launch { repo.wallets.collect { _wallets.value = it } }
            launch {
                repo.products.collect { list ->
                    _products.value = list
                }
            }
            launch { repo.purchases.collect { _purchases.value = it } }
            launch { repo.sales.collect { _sales.value = it } }
            launch { repo.laundryInvoices.collect { _laundryInvoices.value = it } }
            launch { repo.inventoryAudits.collect { _inventoryAudits.value = it } }
            launch { repo.vouchers.collect { _vouchers.value = it } }
            launch { repo.stockMovements.collect { _stockMovements.value = it } }
            launch { repo.accounts.collect { _accounts.value = it } }
            launch { repo.journalEntries.collect { _journalEntries.value = it } }

            // Run initial expiry & low stock check on launch
            withContext(Dispatchers.IO) {
                val prods = repo.getProductsSync()
                NotificationHelper.evaluateAndNotify(
                    context = ctx,
                    products = prods,
                    notificationsEnabled = currentSettings.notificationsEnabled,
                    expiryAlertsEnabled = currentSettings.expiryAlertsEnabled,
                    lowStockAlertsEnabled = currentSettings.lowStockAlertsEnabled,
                    daysThreshold = currentSettings.expiryAlertDaysBefore
                )
            }
        }
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun verifyPin(pin: String): Boolean {
        val current = settings.value
        val valid = current.pinHash == CryptoManager.hashPin(pin)
        if (valid) _isUnlocked.value = true
        return valid
    }

    fun runAlertsCheckNow() {
        val ctx = getApplication<Application>()
        val s = settings.value
        NotificationHelper.evaluateAndNotify(
            context = ctx,
            products = _products.value,
            notificationsEnabled = s.notificationsEnabled,
            expiryAlertsEnabled = s.expiryAlertsEnabled,
            lowStockAlertsEnabled = s.lowStockAlertsEnabled,
            daysThreshold = s.expiryAlertDaysBefore
        )
    }

    fun markPermissionsPrompted() {
        viewModelScope.launch { settingsRepo.markPermissionsPrompted() }
    }

    // --- Catalog Actions ---
    fun addWarehouse(name: String, code: String, location: String, notes: String) {
        val repo = repository ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.addWarehouse(name, code, location, notes)
            showMessage("تمت إضافة المستودع بنجاح")
        }
    }

    fun deleteWarehouse(warehouse: WarehouseEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteWarehouse(warehouse)
            showMessage("تم حذف المستودع")
        }
    }

    fun addCategory(name: String) {
        val repo = repository ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.addCategory(name)
            showMessage("تمت إضافة التصنيف: $name")
        }
    }

    fun addUnit(name: String) {
        val repo = repository ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.addUnit(name)
            showMessage("تمت إضافة الوحدة: $name")
        }
    }

    fun saveWallet(wallet: ElectronicWalletEntity) {
        val repo = repository ?: return
        if (wallet.name.isBlank()) {
            showMessage("يرجى إدخال اسم المحفظة")
            return
        }
        viewModelScope.launch {
            repo.saveWallet(wallet)
            showMessage("تم حفظ بيانات المحفظة الإلكترونية")
        }
    }

    fun deleteWallet(wallet: ElectronicWalletEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteWallet(wallet)
            showMessage("تم حذف المحفظة")
        }
    }

    fun saveSupplier(supplier: SupplierEntity, onAdded: (Long, String) -> Unit = { _, _ -> }) {
        val repo = repository ?: return
        if (supplier.name.isBlank()) {
            showMessage("يرجى إدخال اسم المورد")
            return
        }
        viewModelScope.launch {
            val id = repo.saveSupplier(supplier)
            showMessage("تم حفظ بيانات المورد بنجاح")
            onAdded(id, supplier.name.trim())
        }
    }

    fun addSupplier(name: String, phone: String = "", taxNumber: String = "", address: String = "", onAdded: (Long, String) -> Unit = { _, _ -> }) {
        saveSupplier(SupplierEntity(name = name, phone = phone, taxNumber = taxNumber, address = address), onAdded)
    }

    fun deleteSupplier(supplier: SupplierEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteSupplier(supplier)
            showMessage("تم حذف المورد")
        }
    }

    fun saveCustomer(customer: CustomerEntity, onAdded: (Long, String) -> Unit = { _, _ -> }) {
        val repo = repository ?: return
        if (customer.name.isBlank()) {
            showMessage("يرجى إدخال اسم العميل")
            return
        }
        viewModelScope.launch {
            val id = repo.saveCustomer(customer)
            showMessage("تم حفظ بيانات العميل بنجاح")
            onAdded(id, customer.name.trim())
        }
    }

    fun addCustomer(
        name: String,
        phone: String = "",
        roomNumber: String = "",
        taxNumber: String = "",
        address: String = "",
        onAdded: (Long, String) -> Unit = { _, _ -> }
    ) {
        saveCustomer(
            CustomerEntity(name = name, phone = phone, roomNumber = roomNumber, taxNumber = taxNumber, address = address),
            onAdded
        )
    }

    fun deleteCustomer(customer: CustomerEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteCustomer(customer)
            showMessage("تم حذف العميل")
        }
    }

    fun addSalesRep(name: String, phone: String = "", commission: Double = 0.0, onAdded: (Long, String) -> Unit = { _, _ -> }) {
        val repo = repository ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repo.addSalesRep(name, phone, commission)
            showMessage("تمت إضافة المندوب بنجاح")
            onAdded(id, name.trim())
        }
    }

    // --- Product Actions ---
    fun getProductById(id: Long): ProductEntity? = _products.value.firstOrNull { p -> p.id == id }

    suspend fun findProductByBarcode(barcode: String): ProductEntity? = repository?.findProductByBarcode(barcode)

    fun saveProduct(product: ProductEntity, onSaved: () -> Unit) {
        val repo = repository ?: return
        if (product.name.isBlank()) {
            showMessage("يرجى إدخال اسم المنتج")
            return
        }
        viewModelScope.launch {
            repo.saveProduct(product)
            showMessage("تم حفظ المنتج بنجاح")
            runAlertsCheckNow()
            onSaved()
        }
    }

    fun attachProductImage(productId: Long, imageUri: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.updateProductImage(productId, imageUri)
            showMessage("تم حفظ صورة المنتج وربطها بالمبيعات والمخزون")
        }
    }

    fun toggleProductFavorite(product: ProductEntity) {
        val repo = repository ?: return
        viewModelScope.launch { repo.toggleProductFavorite(product.id, !product.isFavorite) }
    }

    fun deleteProduct(product: ProductEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteProduct(product)
            showMessage("تم حذف المنتج")
        }
    }

    fun adjustStock(product: ProductEntity, warehouseId: Long, isAddition: Boolean, qty: Double, notes: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.adjustStock(product, warehouseId, isAddition, qty, notes)
            showMessage("تم تحديث الرصيد المخزني بنجاح")
            runAlertsCheckNow()
        }
    }

    // --- Purchase Actions ---
    suspend fun nextPurchaseNumber(): String =
        repository?.nextPurchaseNumber(settings.value.purchasePrefix) ?: "${settings.value.purchasePrefix}00001"

    suspend fun getPurchaseWithItems(id: Long) = repository?.getPurchaseWithItems(id)

    fun savePurchaseInvoice(
        invoice: PurchaseInvoiceEntity,
        items: List<PurchaseItemEntity>,
        onSaved: (Long) -> Unit
    ) {
        val repo = repository ?: return
        viewModelScope.launch {
            val savedId = repo.savePurchaseInvoice(invoice, items)
            showMessage("تم حفظ فاتورة المشتريات بنجاح")
            onSaved(savedId)
        }
    }

    fun deletePurchaseInvoice(invoiceId: Long) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deletePurchaseInvoice(invoiceId)
            showMessage("تم حذف فاتورة المشتريات")
        }
    }

    // --- Sale Actions ---
    suspend fun nextSaleNumber(): String =
        repository?.nextSaleNumber(settings.value.salePrefix) ?: "${settings.value.salePrefix}00001"

    suspend fun getSaleWithItems(id: Long) = repository?.getSaleWithItems(id)

    fun saveSaleInvoice(
        invoice: SaleInvoiceEntity,
        items: List<SaleItemEntity>,
        onSaved: (Long) -> Unit
    ) {
        val repo = repository ?: return
        viewModelScope.launch {
            val savedId = repo.saveSaleInvoice(invoice, items)
            showMessage("تم حفظ فاتورة المبيعات بنجاح")
            runAlertsCheckNow()
            onSaved(savedId)
        }
    }

    fun deleteSaleInvoice(invoiceId: Long) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteSaleInvoice(invoiceId)
            showMessage("تم حذف فاتورة المبيعات")
        }
    }

    // --- Laundry Actions ---
    suspend fun nextLaundryNumber(): String =
        repository?.nextLaundryNumber(settings.value.laundryPrefix) ?: "${settings.value.laundryPrefix}00001"

    suspend fun getLaundryWithItems(id: Long) = repository?.getLaundryWithItems(id)

    fun saveLaundryInvoice(
        invoice: LaundryInvoiceEntity,
        items: List<LaundryItemEntity>,
        onSaved: (Long) -> Unit
    ) {
        val repo = repository ?: return
        viewModelScope.launch {
            val savedId = repo.saveLaundryInvoice(invoice, items)
            showMessage("تم حفظ فاتورة المغسلة وحفظ العميل تلقائياً")
            onSaved(savedId)
        }
    }

    fun updateLaundryStatus(id: Long, status: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.updateLaundryStatus(id, status)
            showMessage("تم تحديث حالة فاتورة الغسيل")
        }
    }

    fun deleteLaundryInvoice(id: Long) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteLaundryInvoice(id)
            showMessage("تم حذف فاتورة المغسلة")
        }
    }

    // --- Inventory Audit Actions ---
    suspend fun nextAuditNumber(): String = repository?.nextAuditNumber() ?: "AUD-00001"

    suspend fun getAuditWithItems(id: Long) = repository?.getAuditWithItems(id)

    fun saveInventoryAudit(
        audit: InventoryAuditEntity,
        items: List<InventoryAuditItemEntity>,
        applyToStock: Boolean,
        onSaved: (Long) -> Unit
    ) {
        val repo = repository ?: return
        viewModelScope.launch {
            val savedId = repo.saveInventoryAudit(audit, items, applyToStock)
            showMessage(if (applyToStock) "تم حفظ الجرد واعتماد التسوية على المخزون" else "تم حفظ تقرير الجرد بنجاح")
            onSaved(savedId)
        }
    }

    fun deleteInventoryAudit(id: Long) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteInventoryAudit(id)
            showMessage("تم حذف سجل الجرد")
        }
    }

    // --- Treasury & Expenses ---
    fun addVoucher(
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
    ) {
        val repo = repository ?: return
        if (amount <= 0.0) {
            showMessage("يرجى إدخال مبلغ صحيح أكبر من صفر")
            return
        }
        viewModelScope.launch {
            repo.addVoucher(
                type, amount, date, partyType, partyId, partyName,
                category, paymentMethod, walletName, walletNoticeNumber, referenceNumber, notes
            )
            showMessage("تم حفظ وترحيل السند بنجاح")
        }
    }

    fun deleteVoucher(voucher: TreasuryVoucherEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteVoucher(voucher)
            showMessage("تم حذف السند وعكس القيد")
        }
    }

    fun addManualJournalEntry(
        date: String,
        description: String,
        debit: AccountEntity,
        credit: AccountEntity,
        amount: Double
    ) {
        val repo = repository ?: return
        if (amount <= 0.0 || description.isBlank()) {
            showMessage("يرجى إدخال البيان والمبلغ")
            return
        }
        viewModelScope.launch {
            repo.addManualJournalEntry(date, description, debit, credit, amount)
            showMessage("تم قيد العملية المحاسبية بنجاح")
        }
    }

    // --- Settings & Security ---
    fun updateSettings(updated: AppSettings) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            settingsRepo.updateSettings(updated)
            NotificationHelper.scheduleBackgroundMonitoring(
                ctx,
                updated.notificationsEnabled && updated.backgroundMonitoringEnabled
            )
            showMessage("تم حفظ الإعدادات بنجاح")
        }
    }

    fun enablePin(pin: String) {
        if (pin.length < 4) {
            showMessage("الرمز السري يجب أن يكون 4 أرقام على الأقل")
            return
        }
        viewModelScope.launch {
            settingsRepo.setPin(pin)
            showMessage("تم تفعيل قفل الأمان المشفر")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            settingsRepo.disablePin()
            showMessage("تم إيقاف قفل الرمز السري")
        }
    }

    // --- Encrypted Backup & Restore ---
    fun exportEncryptedBackup(context: Context, uri: Uri, password: String) {
        val repo = repository ?: return
        if (password.length < 4) {
            showMessage("يرجى إدخال كلمة مرور للنسخة الاحتياطية (4 أحرف على الأقل)")
            return
        }
        viewModelScope.launch {
            runCatching {
                val encrypted = withContext(Dispatchers.IO) { repo.exportEncryptedBackup(password) }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(encrypted) }
                        ?: error("تعذر فتح مسار الحفظ")
                }
            }.onSuccess {
                showMessage("تم تصدير النسخة الاحتياطية المشفرة (AES-256) بنجاح")
            }.onFailure { err ->
                showMessage("فشل التصدير: ${err.localizedMessage ?: "خطأ غير متوقع"}")
            }
        }
    }

    fun restoreEncryptedBackup(context: Context, uri: Uri, password: String) {
        val repo = repository ?: return
        if (password.isBlank()) {
            showMessage("يرجى إدخال كلمة مرور فك التشفير")
            return
        }
        viewModelScope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("تعذر قراءة الملف")
                }
                withContext(Dispatchers.IO) { repo.restoreEncryptedBackup(bytes, password) }
            }.onSuccess {
                showMessage("تمت استعادة البيانات المشفرة بنجاح")
            }.onFailure {
                showMessage("فشل الاستعادة: تأكد من كلمة المرور وصلاحية الملف")
            }
        }
    }
}
