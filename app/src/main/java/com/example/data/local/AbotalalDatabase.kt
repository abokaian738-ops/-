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
        JournalEntryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AbotalalDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun accountingDao(): AccountingDao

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
                        .addMigrations(MIGRATION_1_2)
                        .fallbackToDestructiveMigration(false)
                        .build()
                        .also { INSTANCE = it }
                }
            }
        }
    }
}
