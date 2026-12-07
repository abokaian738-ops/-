package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        WarehouseEntity::class,
        CategoryEntity::class,
        UnitEntity::class,
        SupplierEntity::class,
        CustomerEntity::class,
        SalesRepEntity::class,
        ProductEntity::class,
        ElectronicWalletEntity::class,
        PurchaseInvoiceEntity::class,
        PurchaseItemEntity::class,
        SaleInvoiceEntity::class,
        SaleItemEntity::class,
        LaundryInvoiceEntity::class,
        LaundryItemEntity::class,
        InventoryAuditEntity::class,
        InventoryAuditItemEntity::class,
        TreasuryVoucherEntity::class,
        StockMovementEntity::class,
        AccountEntity::class,
        JournalEntryEntity::class,
        NetworkCardCategoryEntity::class,
        NetworkCardEntity::class,
        NetworkCardSaleEntity::class,
        ReturnInvoiceEntity::class,
        ReturnItemEntity::class,
        DailyClosingEntity::class,
        AppUserEntity::class,
        FixedAssetEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AbotalalDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun accountingDao(): AccountingDao
    abstract fun networkCardsDao(): NetworkCardsDao
    abstract fun returnsAndClosingDao(): ReturnsAndClosingDao
    abstract fun usersAndAssetsDao(): UsersAndAssetsDao

    companion object {
        private const val DB_NAME = "abotalal_soft_encrypted.db"

        @Volatile
        private var INSTANCE: AbotalalDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN roomNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN expiryDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE purchase_invoices ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE purchase_invoices ADD COLUMN walletId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE purchase_invoices ADD COLUMN walletName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE purchase_invoices ADD COLUMN walletNoticeNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sale_invoices ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE sale_invoices ADD COLUMN walletId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sale_invoices ADD COLUMN walletName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sale_invoices ADD COLUMN walletNoticeNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE treasury_vouchers ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'CASH'")
                db.execSQL("ALTER TABLE treasury_vouchers ADD COLUMN walletName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE treasury_vouchers ADD COLUMN walletNoticeNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE treasury_vouchers ADD COLUMN referenceNumber TEXT NOT NULL DEFAULT ''")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS electronic_wallets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        accountNumber TEXT NOT NULL,
                        imageUri TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS laundry_invoices (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        invoiceNumber TEXT NOT NULL,
                        customerId INTEGER NOT NULL,
                        customerName TEXT NOT NULL,
                        customerPhone TEXT NOT NULL,
                        roomNumber TEXT NOT NULL,
                        address TEXT NOT NULL,
                        invoiceDate TEXT NOT NULL,
                        invoiceTimestamp INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        paymentMethod TEXT NOT NULL,
                        walletName TEXT NOT NULL,
                        walletNoticeNumber TEXT NOT NULL,
                        subtotal REAL NOT NULL,
                        discountAmount REAL NOT NULL,
                        totalAmount REAL NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS laundry_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        laundryInvoiceId INTEGER NOT NULL,
                        garmentName TEXT NOT NULL,
                        serviceType TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        unitPrice REAL NOT NULL,
                        lineTotal REAL NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS inventory_audits (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        auditNumber TEXT NOT NULL,
                        periodType TEXT NOT NULL,
                        warehouseId INTEGER NOT NULL,
                        warehouseName TEXT NOT NULL,
                        auditDate TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        totalVarianceQty REAL NOT NULL,
                        totalVarianceValue REAL NOT NULL,
                        appliedToStock INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS inventory_audit_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        auditId INTEGER NOT NULL,
                        productId INTEGER NOT NULL,
                        productName TEXT NOT NULL,
                        systemQty REAL NOT NULL,
                        actualQty REAL NOT NULL,
                        varianceQty REAL NOT NULL,
                        unitCost REAL NOT NULL,
                        varianceValue REAL NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS network_card_categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        purchasePrice REAL NOT NULL,
                        salePrice REAL NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS network_cards (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        categoryId INTEGER NOT NULL,
                        categoryName TEXT NOT NULL,
                        cardNumber TEXT NOT NULL,
                        serialNumber TEXT NOT NULL,
                        purchasePrice REAL NOT NULL,
                        salePrice REAL NOT NULL,
                        status TEXT NOT NULL,
                        soldInvoiceId INTEGER NOT NULL,
                        customerName TEXT NOT NULL,
                        soldAt INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS network_card_sales (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        invoiceNumber TEXT NOT NULL,
                        categoryId INTEGER NOT NULL,
                        categoryName TEXT NOT NULL,
                        cardId INTEGER NOT NULL,
                        cardNumber TEXT NOT NULL,
                        customerId INTEGER NOT NULL,
                        customerName TEXT NOT NULL,
                        customerPhone TEXT NOT NULL,
                        paymentMethod TEXT NOT NULL,
                        walletName TEXT NOT NULL,
                        walletNoticeNumber TEXT NOT NULL,
                        saleDate TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        purchasePrice REAL NOT NULL,
                        salePrice REAL NOT NULL,
                        profit REAL NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS return_invoices (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        returnNumber TEXT NOT NULL,
                        returnType TEXT NOT NULL,
                        originalInvoiceId INTEGER NOT NULL,
                        originalInvoiceNumber TEXT NOT NULL,
                        partyId INTEGER NOT NULL,
                        partyName TEXT NOT NULL,
                        returnDate TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        refundMethod TEXT NOT NULL,
                        walletName TEXT NOT NULL,
                        walletNoticeNumber TEXT NOT NULL,
                        totalAmount REAL NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS return_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        returnInvoiceId INTEGER NOT NULL,
                        productId INTEGER NOT NULL,
                        productName TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        unitPrice REAL NOT NULL,
                        lineTotal REAL NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS daily_closings (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        closingNumber TEXT NOT NULL,
                        closingDate TEXT NOT NULL,
                        closingTime TEXT NOT NULL,
                        periodStartTimestamp INTEGER NOT NULL,
                        periodEndTimestamp INTEGER NOT NULL,
                        salesCount INTEGER NOT NULL,
                        salesTotal REAL NOT NULL,
                        salesProfit REAL NOT NULL,
                        laundryCount INTEGER NOT NULL,
                        laundryTotal REAL NOT NULL,
                        cardsCount INTEGER NOT NULL,
                        cardsTotal REAL NOT NULL,
                        cardsProfit REAL NOT NULL,
                        returnsTotal REAL NOT NULL,
                        expensesTotal REAL NOT NULL,
                        grandTotalRevenue REAL NOT NULL,
                        netProfit REAL NOT NULL,
                        cashInHand REAL NOT NULL,
                        resetCountersApplied INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS app_users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        fullName TEXT NOT NULL,
                        username TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        role TEXT NOT NULL,
                        pinHash TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        isSuperAdmin INTEGER NOT NULL,
                        permSales INTEGER NOT NULL,
                        permPurchases INTEGER NOT NULL,
                        permProducts INTEGER NOT NULL,
                        permWarehousesAndAudit INTEGER NOT NULL,
                        permLaundry INTEGER NOT NULL,
                        permNetworkCards INTEGER NOT NULL,
                        permReturns INTEGER NOT NULL,
                        permDebts INTEGER NOT NULL,
                        permVouchers INTEGER NOT NULL,
                        permExpensesAndAssets INTEGER NOT NULL,
                        permFinanceAndAccounting INTEGER NOT NULL,
                        permReports INTEGER NOT NULL,
                        permDailyClosing INTEGER NOT NULL,
                        permBackup INTEGER NOT NULL,
                        permSettingsAndUsers INTEGER NOT NULL,
                        permDeleteRecords INTEGER NOT NULL,
                        permEditPrices INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS fixed_assets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assetCode TEXT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        purchaseDate TEXT NOT NULL,
                        purchaseCost REAL NOT NULL,
                        accumulatedDepreciation REAL NOT NULL,
                        annualDepreciationRate REAL NOT NULL,
                        fundingSource TEXT NOT NULL,
                        status TEXT NOT NULL,
                        location TEXT NOT NULL,
                        custodianName TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        fun getInstance(context: Context, passphrase: ByteArray): AbotalalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    System.loadLibrary("sqlcipher")
                    val factory = SupportOpenHelperFactory(passphrase)
                    Room.databaseBuilder(
                        context.applicationContext,
                        AbotalalDatabase::class.java,
                        DB_NAME
                    )
                        .openHelperFactory(factory)
                        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                        .fallbackToDestructiveMigration(false)
                        .build()
                        .also { INSTANCE = it }
                }
            }
        }
    }
}
