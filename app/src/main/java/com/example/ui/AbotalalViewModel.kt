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
import com.example.data.repository.CustomerDebtSummary
import com.example.security.CryptoManager
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val expiredCount: Int = 0,
    val totalCustomerDebts: Double = 0.0,
    val availableNetworkCardsCount: Int = 0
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

    private val _allSaleItems = MutableStateFlow<List<SaleItemEntity>>(emptyList())
    val allSaleItems: StateFlow<List<SaleItemEntity>> = _allSaleItems.asStateFlow()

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

    private val _networkCardCategories = MutableStateFlow<List<NetworkCardCategoryEntity>>(emptyList())
    val networkCardCategories: StateFlow<List<NetworkCardCategoryEntity>> = _networkCardCategories.asStateFlow()

    private val _networkCards = MutableStateFlow<List<NetworkCardEntity>>(emptyList())
    val networkCards: StateFlow<List<NetworkCardEntity>> = _networkCards.asStateFlow()

    private val _networkCardSales = MutableStateFlow<List<NetworkCardSaleEntity>>(emptyList())
    val networkCardSales: StateFlow<List<NetworkCardSaleEntity>> = _networkCardSales.asStateFlow()

    private val _returnInvoices = MutableStateFlow<List<ReturnInvoiceEntity>>(emptyList())
    val returnInvoices: StateFlow<List<ReturnInvoiceEntity>> = _returnInvoices.asStateFlow()

    private val _dailyClosings = MutableStateFlow<List<DailyClosingEntity>>(emptyList())
    val dailyClosings: StateFlow<List<DailyClosingEntity>> = _dailyClosings.asStateFlow()

    private val _appUsers = MutableStateFlow<List<AppUserEntity>>(emptyList())
    val appUsers: StateFlow<List<AppUserEntity>> = _appUsers.asStateFlow()

    private val _fixedAssets = MutableStateFlow<List<FixedAssetEntity>>(emptyList())
    val fixedAssets: StateFlow<List<FixedAssetEntity>> = _fixedAssets.asStateFlow()

    val activeUser: StateFlow<AppUserEntity?> = combine(_appUsers, settings) { users, s ->
        users.firstOrNull { it.id == s.activeUserId && it.isActive }
            ?: users.firstOrNull { it.isSuperAdmin && it.isActive }
            ?: users.firstOrNull { it.isActive }
            ?: users.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _localBackups = MutableStateFlow<List<File>>(emptyList())
    val localBackups: StateFlow<List<File>> = _localBackups.asStateFlow()

    val customerDebts: StateFlow<List<CustomerDebtSummary>> = combine(
        combine(_customers, _sales, _laundryInvoices) { c, s, l -> Triple(c, s, l) },
        combine(_networkCardSales, _returnInvoices, _vouchers) { ncs, r, v -> Triple(ncs, r, v) }
    ) { (c, s, l), (ncs, r, v) ->
        AbotalalRepository.computeCustomerDebts(c, s, l, ncs, r, v)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        combine(_accounts, _sales, _purchases) { a, s, p -> Triple(a, s, p) },
        combine(_products, _networkCards, settings) { pr, nc, st -> Triple(pr, nc, st) },
        customerDebts
    ) { (accounts, sales, purchases), (products, networkCards, appSettings), debts ->
        val today = AbotalalRepository.todayFormatted()
        val cashBalance = accounts.firstOrNull { it.code == "1001" }?.balance ?: 0.0
        val completedSales = sales.filter { it.status == "COMPLETED" }
        val completedPurchases = purchases.filter { it.status == "COMPLETED" }

        val useClosingCutoff = appSettings.dailyClosingEnabled &&
            appSettings.dailyClosingResetCounters &&
            appSettings.lastDailyClosingTimestamp > 0L

        val todaySales = if (useClosingCutoff) {
            completedSales.filter { it.invoiceTimestamp > appSettings.lastDailyClosingTimestamp }
        } else {
            completedSales.filter { it.invoiceDate == today }
        }
        val todayPurchases = if (useClosingCutoff) {
            completedPurchases.filter { it.invoiceTimestamp > appSettings.lastDailyClosingTimestamp }
        } else {
            completedPurchases.filter { it.invoiceDate == today }
        }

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
            expiredCount = expired,
            totalCustomerDebts = AbotalalRepository.round2(debts.sumOf { it.remainingDebt }),
            availableNetworkCardsCount = networkCards.count { it.status == "AVAILABLE" }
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
            NotificationHelper.scheduleAutoBackup(ctx, currentSettings)
            _localBackups.value = NotificationHelper.listLocalBackups(ctx)

            launch { repo.warehouses.collect { _warehouses.value = it } }
            launch { repo.categories.collect { _categories.value = it } }
            launch { repo.units.collect { _units.value = it } }
            launch { repo.suppliers.collect { _suppliers.value = it } }
            launch { repo.customers.collect { _customers.value = it } }
            launch { repo.salesReps.collect { _salesReps.value = it } }
            launch { repo.wallets.collect { _wallets.value = it } }
            launch { repo.products.collect { _products.value = it } }
            launch { repo.purchases.collect { _purchases.value = it } }
            launch { repo.sales.collect { _sales.value = it } }
            launch { repo.allSaleItems.collect { _allSaleItems.value = it } }
            launch { repo.laundryInvoices.collect { _laundryInvoices.value = it } }
            launch { repo.inventoryAudits.collect { _inventoryAudits.value = it } }
            launch { repo.vouchers.collect { _vouchers.value = it } }
            launch { repo.stockMovements.collect { _stockMovements.value = it } }
            launch { repo.accounts.collect { _accounts.value = it } }
            launch { repo.journalEntries.collect { _journalEntries.value = it } }
            launch { repo.networkCardCategories.collect { _networkCardCategories.value = it } }
            launch { repo.networkCards.collect { _networkCards.value = it } }
            launch { repo.networkCardSales.collect { _networkCardSales.value = it } }
            launch { repo.returnInvoices.collect { _returnInvoices.value = it } }
            launch { repo.dailyClosings.collect { _dailyClosings.value = it } }
            launch { repo.appUsers.collect { _appUsers.value = it } }
            launch { repo.fixedAssets.collect { _fixedAssets.value = it } }

            // Run initial expiry, low stock & backup reminder check on launch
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
                NotificationHelper.checkBackupReminder(ctx, currentSettings)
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
        val active = activeUser.value
        val hash = CryptoManager.hashPin(pin)
        val valid = current.pinHash == hash || (active != null && active.pinHash.isNotBlank() && active.pinHash == hash)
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

    fun updateProductPrices(
        productId: Long,
        purchasePrice: Double,
        salePrice: Double,
        wholesalePrice: Double,
        silent: Boolean = false
    ) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.updateProductPrices(productId, purchasePrice, salePrice, wholesalePrice)
            if (!silent) showMessage("تم تحديث أسعار المنتج ومزامنتها في النظام")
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

    // --- Network Cards Module ---
    fun saveNetworkCardCategory(category: NetworkCardCategoryEntity, onSaved: (Long) -> Unit = {}) {
        val repo = repository ?: return
        if (category.name.isBlank()) {
            showMessage("يرجى إدخال اسم فئة الكرت")
            return
        }
        viewModelScope.launch {
            val id = repo.saveNetworkCardCategory(category)
            showMessage("تم حفظ فئة الكرت بنجاح")
            onSaved(id)
        }
    }

    fun deleteNetworkCardCategory(category: NetworkCardCategoryEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteNetworkCardCategory(category)
            showMessage("تم حذف فئة الكرت")
        }
    }

    fun addNetworkCardsBatch(
        categoryId: Long,
        categoryName: String,
        purchasePrice: Double,
        salePrice: Double,
        cardNumbers: List<String>,
        onDone: (Int) -> Unit = {}
    ) {
        val repo = repository ?: return
        if (cardNumbers.isEmpty()) {
            showMessage("لا توجد أرقام كروت صالحة للإضافة")
            return
        }
        viewModelScope.launch {
            val added = repo.addNetworkCardsBatch(categoryId, categoryName, purchasePrice, salePrice, cardNumbers)
            showMessage(if (added > 0) "تمت إضافة $added كرت بنجاح إلى المخزون" else "جميع الأرقام مكررة أو موجودة مسبقاً")
            onDone(added)
        }
    }

    fun updateNetworkCard(card: NetworkCardEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.updateNetworkCard(card)
            showMessage("تم تحديث بيانات الكرت")
        }
    }

    fun deleteNetworkCard(card: NetworkCardEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteNetworkCard(card)
            showMessage("تم حذف الكرت")
        }
    }

    fun sellNetworkCard(
        categoryId: Long,
        specificCardId: Long? = null,
        customerId: Long = 0,
        customerName: String = "عميل نقدي",
        customerPhone: String = "",
        paymentMethod: String = "CASH",
        walletName: String = "",
        walletNoticeNumber: String = "",
        saleDate: String = AbotalalRepository.todayFormatted(),
        notes: String = "",
        onSold: (NetworkCardSaleEntity) -> Unit = {}
    ) {
        val repo = repository ?: return
        viewModelScope.launch {
            val sale = repo.sellNetworkCard(
                categoryId = categoryId,
                specificCardId = specificCardId,
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                paymentMethod = paymentMethod,
                walletName = walletName,
                walletNoticeNumber = walletNoticeNumber,
                saleDate = saleDate,
                notes = notes
            )
            if (sale == null) {
                showMessage("لا توجد كروت متاحة للبيع في هذه الفئة حالياً")
            } else {
                showMessage("تم بيع الكرت (${sale.cardNumber}) بنجاح")
                onSold(sale)
            }
        }
    }

    fun deleteNetworkCardSale(sale: NetworkCardSaleEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteNetworkCardSale(sale)
            showMessage("تم إلغاء عملية البيع وإرجاع الكرت للمخزون")
        }
    }

    // --- Returns Module ---
    suspend fun nextReturnNumber(returnType: String): String =
        repository?.nextReturnNumber(returnType) ?: if (returnType == "PURCHASE_RETURN") "PR-00001" else "SR-00001"

    suspend fun getReturnWithItems(id: Long) = repository?.getReturnWithItems(id)

    fun saveReturnInvoice(
        returnInv: ReturnInvoiceEntity,
        items: List<ReturnItemEntity>,
        onSaved: (Long) -> Unit = {}
    ) {
        val repo = repository ?: return
        if (items.isEmpty()) {
            showMessage("يرجى إضافة صنف واحد على الأقل للمرتجع")
            return
        }
        viewModelScope.launch {
            val savedId = repo.saveReturnInvoice(returnInv, items)
            showMessage("تم حفظ المرتجع وتحديث المخزون والحسابات بنجاح")
            onSaved(savedId)
        }
    }

    fun deleteReturnInvoice(id: Long) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteReturnInvoice(id)
            showMessage("تم حذف فاتورة المرتجع وعكس أثرها")
        }
    }

    // --- Customer Debt Collection ---
    fun collectCustomerDebt(
        customerId: Long,
        customerName: String,
        amount: Double,
        date: String,
        paymentMethod: String = "CASH",
        walletName: String = "",
        walletNoticeNumber: String = "",
        notes: String = ""
    ) {
        val repo = repository ?: return
        if (amount <= 0.0) {
            showMessage("يرجى إدخال مبلغ سداد صحيح")
            return
        }
        viewModelScope.launch {
            repo.collectCustomerDebt(
                customerId = customerId,
                customerName = customerName,
                amount = amount,
                date = date,
                paymentMethod = paymentMethod,
                walletName = walletName,
                walletNoticeNumber = walletNoticeNumber,
                notes = notes
            )
            showMessage("تم تسجيل سداد الدين من $customerName بنجاح")
        }
    }

    // --- Daily Closing ---
    suspend fun buildLiveDailyClosingDraft(
        closingDate: String = AbotalalRepository.todayFormatted(),
        closingTime: String = AbotalalRepository.nowTimeFormatted(),
        notes: String = ""
    ): DailyClosingEntity? {
        val repo = repository ?: return null
        val s = settings.value
        val since = if (s.dailyClosingResetCounters) s.lastDailyClosingTimestamp else 0L
        return repo.buildLiveDailyClosingDraft(
            sinceTimestamp = since,
            closingDate = closingDate,
            closingTime = closingTime,
            resetCountersApplied = s.dailyClosingResetCounters,
            notes = notes
        )
    }

    fun saveDailyClosing(closing: DailyClosingEntity, applyResetTimestamp: Boolean, onSaved: () -> Unit = {}) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.saveDailyClosing(closing)
            if (applyResetTimestamp) {
                settingsRepo.updateLastDailyClosingTimestamp(closing.periodEndTimestamp)
            }
            showMessage(
                if (applyResetTimestamp) "تم حفظ الإغلاق اليومي (${closing.closingNumber}) وتصفير عداد اليوم"
                else "تم حفظ الإغلاق اليومي (${closing.closingNumber}) بنجاح"
            )
            onSaved()
        }
    }

    fun deleteDailyClosing(closing: DailyClosingEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteDailyClosing(closing)
            showMessage("تم حذف سجل الإغلاق")
        }
    }

    // --- Users & Permissions ---
    fun saveAppUser(user: AppUserEntity, rawPin: String = "", onSaved: () -> Unit = {}) {
        val repo = repository ?: return
        if (user.fullName.isBlank() || user.username.isBlank()) {
            showMessage("يرجى إدخال الاسم الكامل واسم المستخدم")
            return
        }
        val finalHash = if (rawPin.isNotBlank()) CryptoManager.hashPin(rawPin) else user.pinHash
        viewModelScope.launch {
            repo.saveAppUser(user.copy(pinHash = finalHash))
            showMessage("تم حفظ بيانات المستخدم وصلاحياته بنجاح")
            onSaved()
        }
    }

    fun deleteAppUser(user: AppUserEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            val ok = repo.deleteAppUser(user)
            if (ok) {
                if (activeUser.value?.id == user.id) {
                    val admin = _appUsers.value.firstOrNull { it.isSuperAdmin && it.id != user.id }
                    if (admin != null) settingsRepo.setActiveUserId(admin.id)
                }
                showMessage("تم حذف المستخدم")
            } else {
                showMessage("لا يمكن حذف مدير النظام الوحيد")
            }
        }
    }

    fun switchActiveUser(user: AppUserEntity, enteredPin: String = ""): Boolean {
        if (!user.isActive) {
            showMessage("هذا الحساب معطل حالياً")
            return false
        }
        if (user.pinHash.isNotBlank() && CryptoManager.hashPin(enteredPin) != user.pinHash) {
            showMessage("رمز PIN للمستخدم غير صحيح")
            return false
        }
        viewModelScope.launch {
            settingsRepo.setActiveUserId(user.id)
            showMessage("تم تسجيل الدخول باسم: ${user.fullName}")
        }
        return true
    }

    // --- Fixed Assets ---
    suspend fun nextAssetCode(): String = repository?.nextAssetCode() ?: "AST-00001"

    fun saveFixedAsset(asset: FixedAssetEntity, onSaved: () -> Unit = {}) {
        val repo = repository ?: return
        if (asset.name.isBlank() || asset.purchaseCost <= 0.0) {
            showMessage("يرجى إدخال اسم الأصل وتكلفة الشراء")
            return
        }
        viewModelScope.launch {
            repo.saveFixedAsset(asset)
            showMessage("تم حفظ الأصل الثابت وترحيله محاسبياً بنجاح")
            onSaved()
        }
    }

    fun recordAssetDepreciation(asset: FixedAssetEntity, amount: Double, date: String, notes: String) {
        val repo = repository ?: return
        if (amount <= 0.0) {
            showMessage("يرجى إدخال مبلغ إهلاك صحيح")
            return
        }
        viewModelScope.launch {
            repo.recordAssetDepreciation(asset, amount, date, notes)
            showMessage("تم احتساب قسط الإهلاك وترحيل القيد بنجاح")
        }
    }

    fun deleteFixedAsset(asset: FixedAssetEntity) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteFixedAsset(asset)
            showMessage("تم حذف الأصل وعكس قيده المحاسبي")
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
            NotificationHelper.scheduleAutoBackup(ctx, updated)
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

    // --- Backup & Restore (Encrypted + Text/JSON + Auto Local Backups) ---
    fun refreshLocalBackups() {
        _localBackups.value = NotificationHelper.listLocalBackups(getApplication())
    }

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
                settingsRepo.updateLastBackupTimestamp(System.currentTimeMillis())
            }.onSuccess {
                showMessage("تم تصدير النسخة الاحتياطية المشفرة (AES-256) بنجاح")
            }.onFailure { err ->
                showMessage("فشل التصدير: ${err.localizedMessage ?: "خطأ غير متوقع"}")
            }
        }
    }

    fun exportTextBackup(context: Context, uri: Uri) {
        val repo = repository ?: return
        viewModelScope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) { repo.exportTextBackup() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                        ?: error("تعذر فتح مسار الحفظ")
                }
                settingsRepo.updateLastBackupTimestamp(System.currentTimeMillis())
            }.onSuccess {
                showMessage("تم تصدير النسخة الاحتياطية النصية الشاملة بنجاح")
            }.onFailure { err ->
                showMessage("فشل التصدير: ${err.localizedMessage ?: "خطأ غير متوقع"}")
            }
        }
    }

    fun createLocalAutoBackupNow(format: String = settings.value.autoBackupFormat) {
        val repo = repository ?: return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val dir = NotificationHelper.localBackupDir(ctx)
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    if (format == "TEXT") {
                        val file = File(dir, "backup_${stamp}.json")
                        file.writeText(repo.exportTextBackup(), Charsets.UTF_8)
                    } else {
                        val pass = String(CryptoManager.getOrCreateDatabasePassphrase(ctx), Charsets.UTF_8)
                        val file = File(dir, "backup_${stamp}.abotalal")
                        file.writeBytes(repo.exportEncryptedBackup(pass))
                    }
                    settingsRepo.updateLastBackupTimestamp(System.currentTimeMillis())
                }
                refreshLocalBackups()
            }.onSuccess {
                showMessage("تم إنشاء نسخة احتياطية محلية فورية بنجاح")
            }.onFailure {
                showMessage("تعذر إنشاء النسخة المحلية: ${it.localizedMessage}")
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

    fun restoreTextBackup(context: Context, uri: Uri) {
        val repo = repository ?: return
        viewModelScope.launch {
            runCatching {
                val content = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("تعذر قراءة الملف")
                }
                withContext(Dispatchers.IO) { repo.restoreTextBackup(content) }
            }.onSuccess {
                showMessage("تمت استعادة النسخة النصية الشاملة بنجاح")
            }.onFailure {
                showMessage("فشل استعادة النسخة النصية: تأكد من سلامة الملف")
            }
        }
    }

    fun restoreLocalBackupFile(file: File, manualPassword: String = "") {
        val repo = repository ?: return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    if (file.name.endsWith(".json") || file.name.endsWith(".txt")) {
                        repo.restoreTextBackup(file.readText(Charsets.UTF_8))
                    } else {
                        val pass = manualPassword.ifBlank {
                            String(CryptoManager.getOrCreateDatabasePassphrase(ctx), Charsets.UTF_8)
                        }
                        repo.restoreEncryptedBackup(file.readBytes(), pass)
                    }
                }
            }.onSuccess {
                showMessage("تمت استعادة النسخة المحلية بنجاح")
            }.onFailure {
                showMessage("تعذر استعادة النسخة المحلية")
            }
        }
    }

    fun deleteLocalBackupFile(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { file.delete() }
            refreshLocalBackups()
        }
        showMessage("تم حذف ملف النسخة المحلية")
    }
}
