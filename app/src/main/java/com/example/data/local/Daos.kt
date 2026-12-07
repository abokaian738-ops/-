package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    // Warehouses
    @Query("SELECT * FROM warehouses ORDER BY isDefault DESC, id ASC")
    fun observeWarehouses(): Flow<List<WarehouseEntity>>

    @Query("SELECT * FROM warehouses ORDER BY isDefault DESC, id ASC")
    suspend fun getWarehousesSync(): List<WarehouseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarehouse(warehouse: WarehouseEntity): Long

    @Delete
    suspend fun deleteWarehouse(warehouse: WarehouseEntity)

    // Categories
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getCategoriesSync(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    // Units
    @Query("SELECT * FROM units ORDER BY id ASC")
    fun observeUnits(): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units ORDER BY id ASC")
    suspend fun getUnitsSync(): List<UnitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnit(unit: UnitEntity): Long

    @Delete
    suspend fun deleteUnit(unit: UnitEntity)

    // Suppliers
    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    suspend fun getSuppliersSync(): List<SupplierEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Delete
    suspend fun deleteSupplier(supplier: SupplierEntity)

    // Customers
    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY name ASC")
    suspend fun getCustomersSync(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE phone = :phone LIMIT 1")
    suspend fun findCustomerByPhone(phone: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE name = :name LIMIT 1")
    suspend fun findCustomerByName(name: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    // Sales Reps
    @Query("SELECT * FROM sales_reps ORDER BY name ASC")
    fun observeSalesReps(): Flow<List<SalesRepEntity>>

    @Query("SELECT * FROM sales_reps ORDER BY name ASC")
    suspend fun getSalesRepsSync(): List<SalesRepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesRep(rep: SalesRepEntity): Long

    @Delete
    suspend fun deleteSalesRep(rep: SalesRepEntity)

    // Electronic Wallets
    @Query("SELECT * FROM electronic_wallets ORDER BY id ASC")
    fun observeWallets(): Flow<List<ElectronicWalletEntity>>

    @Query("SELECT * FROM electronic_wallets ORDER BY id ASC")
    suspend fun getWalletsSync(): List<ElectronicWalletEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: ElectronicWalletEntity): Long

    @Delete
    suspend fun deleteWallet(wallet: ElectronicWalletEntity)

    // Products
    @Query("SELECT * FROM products ORDER BY updatedAt DESC, id DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY updatedAt DESC, id DESC")
    suspend fun getProductsSync(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateProductFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE products SET imageUri = :imageUri, updatedAt = :now WHERE id = :id")
    suspend fun updateProductImage(id: Long, imageUri: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE products SET currentQuantity = currentQuantity + :delta, updatedAt = :now WHERE id = :id")
    suspend fun adjustProductQuantity(id: Long, delta: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE products SET purchasePrice = :purchasePrice, updatedAt = :now WHERE id = :id")
    suspend fun updateProductPurchasePrice(id: Long, purchasePrice: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE products SET purchasePrice = :purchasePrice, salePrice = :salePrice, wholesalePrice = :wholesalePrice, updatedAt = :now WHERE id = :id")
    suspend fun updateProductPrices(
        id: Long,
        purchasePrice: Double,
        salePrice: Double,
        wholesalePrice: Double,
        now: Long = System.currentTimeMillis()
    )

    @Query("UPDATE products SET totalSoldQty = totalSoldQty + :delta, updatedAt = :now WHERE id = :id")
    suspend fun adjustProductSoldQty(id: Long, delta: Double, now: Long = System.currentTimeMillis())
}

@Dao
interface InvoiceDao {
    // Purchases
    @Query("SELECT * FROM purchase_invoices ORDER BY invoiceTimestamp DESC, id DESC")
    fun observePurchases(): Flow<List<PurchaseInvoiceEntity>>

    @Query("SELECT * FROM purchase_invoices ORDER BY invoiceTimestamp DESC, id DESC")
    suspend fun getPurchasesSync(): List<PurchaseInvoiceEntity>

    @Query("SELECT * FROM purchase_invoices WHERE id = :id")
    suspend fun getPurchaseById(id: Long): PurchaseInvoiceEntity?

    @Query("SELECT * FROM purchase_items WHERE purchaseInvoiceId = :invoiceId ORDER BY id ASC")
    suspend fun getPurchaseItems(invoiceId: Long): List<PurchaseItemEntity>

    @Query("SELECT * FROM purchase_items")
    suspend fun getAllPurchaseItemsSync(): List<PurchaseItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(invoice: PurchaseInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseItems(items: List<PurchaseItemEntity>)

    @Query("DELETE FROM purchase_items WHERE purchaseInvoiceId = :invoiceId")
    suspend fun deletePurchaseItemsByInvoice(invoiceId: Long)

    @Query("DELETE FROM purchase_invoices WHERE id = :invoiceId")
    suspend fun deletePurchaseById(invoiceId: Long)

    // Sales
    @Query("SELECT * FROM sale_invoices ORDER BY invoiceTimestamp DESC, id DESC")
    fun observeSales(): Flow<List<SaleInvoiceEntity>>

    @Query("SELECT * FROM sale_invoices ORDER BY invoiceTimestamp DESC, id DESC")
    suspend fun getSalesSync(): List<SaleInvoiceEntity>

    @Query("SELECT * FROM sale_invoices WHERE id = :id")
    suspend fun getSaleById(id: Long): SaleInvoiceEntity?

    @Query("SELECT * FROM sale_items WHERE saleInvoiceId = :invoiceId ORDER BY id ASC")
    suspend fun getSaleItems(invoiceId: Long): List<SaleItemEntity>

    @Query("SELECT * FROM sale_items")
    fun observeAllSaleItems(): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items")
    suspend fun getAllSaleItemsSync(): List<SaleItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(invoice: SaleInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Query("DELETE FROM sale_items WHERE saleInvoiceId = :invoiceId")
    suspend fun deleteSaleItemsByInvoice(invoiceId: Long)

    @Query("DELETE FROM sale_invoices WHERE id = :invoiceId")
    suspend fun deleteSaleById(invoiceId: Long)

    // Laundry Invoices
    @Query("SELECT * FROM laundry_invoices ORDER BY invoiceTimestamp DESC, id DESC")
    fun observeLaundryInvoices(): Flow<List<LaundryInvoiceEntity>>

    @Query("SELECT * FROM laundry_invoices ORDER BY invoiceTimestamp DESC, id DESC")
    suspend fun getLaundryInvoicesSync(): List<LaundryInvoiceEntity>

    @Query("SELECT * FROM laundry_invoices WHERE id = :id")
    suspend fun getLaundryById(id: Long): LaundryInvoiceEntity?

    @Query("SELECT * FROM laundry_items WHERE laundryInvoiceId = :invoiceId ORDER BY id ASC")
    suspend fun getLaundryItems(invoiceId: Long): List<LaundryItemEntity>

    @Query("SELECT * FROM laundry_items")
    suspend fun getAllLaundryItemsSync(): List<LaundryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaundryInvoice(invoice: LaundryInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaundryItems(items: List<LaundryItemEntity>)

    @Query("UPDATE laundry_invoices SET status = :status WHERE id = :id")
    suspend fun updateLaundryStatus(id: Long, status: String)

    @Query("DELETE FROM laundry_items WHERE laundryInvoiceId = :invoiceId")
    suspend fun deleteLaundryItemsByInvoice(invoiceId: Long)

    @Query("DELETE FROM laundry_invoices WHERE id = :invoiceId")
    suspend fun deleteLaundryById(invoiceId: Long)
}

@Dao
interface AccountingDao {
    // Stock Movements
    @Query("SELECT * FROM stock_movements ORDER BY timestamp DESC, id DESC")
    fun observeStockMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY timestamp DESC, id DESC")
    suspend fun getStockMovementsSync(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovements(movements: List<StockMovementEntity>)

    // Inventory Audits
    @Query("SELECT * FROM inventory_audits ORDER BY timestamp DESC, id DESC")
    fun observeInventoryAudits(): Flow<List<InventoryAuditEntity>>

    @Query("SELECT * FROM inventory_audits ORDER BY timestamp DESC, id DESC")
    suspend fun getInventoryAuditsSync(): List<InventoryAuditEntity>

    @Query("SELECT * FROM inventory_audit_items WHERE auditId = :auditId ORDER BY id ASC")
    suspend fun getInventoryAuditItems(auditId: Long): List<InventoryAuditItemEntity>

    @Query("SELECT * FROM inventory_audit_items")
    suspend fun getAllInventoryAuditItemsSync(): List<InventoryAuditItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryAudit(audit: InventoryAuditEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryAuditItems(items: List<InventoryAuditItemEntity>)

    @Query("DELETE FROM inventory_audit_items WHERE auditId = :auditId")
    suspend fun deleteInventoryAuditItems(auditId: Long)

    @Query("DELETE FROM inventory_audits WHERE id = :auditId")
    suspend fun deleteInventoryAudit(auditId: Long)

    // Treasury Vouchers
    @Query("SELECT * FROM treasury_vouchers ORDER BY timestamp DESC, id DESC")
    fun observeVouchers(): Flow<List<TreasuryVoucherEntity>>

    @Query("SELECT * FROM treasury_vouchers ORDER BY timestamp DESC, id DESC")
    suspend fun getVouchersSync(): List<TreasuryVoucherEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoucher(voucher: TreasuryVoucherEntity): Long

    @Delete
    suspend fun deleteVoucher(voucher: TreasuryVoucherEntity)

    // Chart of Accounts
    @Query("SELECT * FROM accounts ORDER BY code ASC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY code ASC")
    suspend fun getAccountsSync(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE code = :code LIMIT 1")
    suspend fun getAccountByCode(code: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Query("UPDATE accounts SET balance = balance + :delta WHERE code = :code")
    suspend fun adjustAccountBalance(code: String, delta: Double)

    // Journal Entries
    @Query("SELECT * FROM journal_entries ORDER BY timestamp DESC, id DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY timestamp DESC, id DESC")
    suspend fun getJournalEntriesSync(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntry(entry: JournalEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(entries: List<JournalEntryEntity>)

    @Query("DELETE FROM journal_entries WHERE referenceType = :refType AND referenceNumber = :refNumber")
    suspend fun deleteJournalByRef(refType: String, refNumber: String)
}

@Dao
interface NetworkCardsDao {
    @Query("SELECT * FROM network_card_categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<NetworkCardCategoryEntity>>

    @Query("SELECT * FROM network_card_categories ORDER BY name ASC")
    suspend fun getCategoriesSync(): List<NetworkCardCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: NetworkCardCategoryEntity): Long

    @Delete
    suspend fun deleteCategory(category: NetworkCardCategoryEntity)

    @Query("SELECT * FROM network_cards ORDER BY status ASC, id DESC")
    fun observeCards(): Flow<List<NetworkCardEntity>>

    @Query("SELECT * FROM network_cards ORDER BY id DESC")
    suspend fun getCardsSync(): List<NetworkCardEntity>

    @Query("SELECT * FROM network_cards WHERE categoryId = :categoryId AND status = 'AVAILABLE' ORDER BY id ASC LIMIT 1")
    suspend fun getFirstAvailableCardInCategory(categoryId: Long): NetworkCardEntity?

    @Query("SELECT * FROM network_cards WHERE id = :id")
    suspend fun getCardById(id: Long): NetworkCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: NetworkCardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<NetworkCardEntity>)

    @Update
    suspend fun updateCard(card: NetworkCardEntity)

    @Delete
    suspend fun deleteCard(card: NetworkCardEntity)

    @Query("SELECT * FROM network_card_sales ORDER BY timestamp DESC, id DESC")
    fun observeSales(): Flow<List<NetworkCardSaleEntity>>

    @Query("SELECT * FROM network_card_sales ORDER BY timestamp DESC, id DESC")
    suspend fun getSalesSync(): List<NetworkCardSaleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: NetworkCardSaleEntity): Long

    @Delete
    suspend fun deleteSale(sale: NetworkCardSaleEntity)
}

@Dao
interface ReturnsAndClosingDao {
    @Query("SELECT * FROM return_invoices ORDER BY timestamp DESC, id DESC")
    fun observeReturns(): Flow<List<ReturnInvoiceEntity>>

    @Query("SELECT * FROM return_invoices ORDER BY timestamp DESC, id DESC")
    suspend fun getReturnsSync(): List<ReturnInvoiceEntity>

    @Query("SELECT * FROM return_invoices WHERE id = :id")
    suspend fun getReturnById(id: Long): ReturnInvoiceEntity?

    @Query("SELECT * FROM return_items WHERE returnInvoiceId = :returnId ORDER BY id ASC")
    suspend fun getReturnItems(returnId: Long): List<ReturnItemEntity>

    @Query("SELECT * FROM return_items")
    suspend fun getAllReturnItemsSync(): List<ReturnItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturn(invoice: ReturnInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturnItems(items: List<ReturnItemEntity>)

    @Query("DELETE FROM return_items WHERE returnInvoiceId = :returnId")
    suspend fun deleteReturnItems(returnId: Long)

    @Query("DELETE FROM return_invoices WHERE id = :returnId")
    suspend fun deleteReturnById(returnId: Long)

    @Query("SELECT * FROM daily_closings ORDER BY periodEndTimestamp DESC, id DESC")
    fun observeDailyClosings(): Flow<List<DailyClosingEntity>>

    @Query("SELECT * FROM daily_closings ORDER BY periodEndTimestamp DESC, id DESC")
    suspend fun getDailyClosingsSync(): List<DailyClosingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyClosing(closing: DailyClosingEntity): Long

    @Delete
    suspend fun deleteDailyClosing(closing: DailyClosingEntity)
}

@Dao
interface UsersAndAssetsDao {
    @Query("SELECT * FROM app_users ORDER BY isSuperAdmin DESC, id ASC")
    fun observeUsers(): Flow<List<AppUserEntity>>

    @Query("SELECT * FROM app_users ORDER BY isSuperAdmin DESC, id ASC")
    suspend fun getUsersSync(): List<AppUserEntity>

    @Query("SELECT * FROM app_users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): AppUserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: AppUserEntity): Long

    @Update
    suspend fun updateUser(user: AppUserEntity)

    @Delete
    suspend fun deleteUser(user: AppUserEntity)

    @Query("SELECT * FROM fixed_assets ORDER BY id DESC")
    fun observeAssets(): Flow<List<FixedAssetEntity>>

    @Query("SELECT * FROM fixed_assets ORDER BY id DESC")
    suspend fun getAssetsSync(): List<FixedAssetEntity>

    @Query("SELECT * FROM fixed_assets WHERE id = :id LIMIT 1")
    suspend fun getAssetById(id: Long): FixedAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: FixedAssetEntity): Long

    @Update
    suspend fun updateAsset(asset: FixedAssetEntity)

    @Delete
    suspend fun deleteAsset(asset: FixedAssetEntity)

    @Query("UPDATE fixed_assets SET accumulatedDepreciation = :newDep WHERE id = :id")
    suspend fun updateAssetDepreciation(id: Long, newDep: Double)
}
