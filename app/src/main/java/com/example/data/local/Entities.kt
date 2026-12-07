package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "warehouses")
data class WarehouseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String = "WH-01",
    val location: String = "",
    val notes: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "units")
data class UnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val taxNumber: String = "",
    val address: String = "",
    val balance: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val roomNumber: String = "",
    val taxNumber: String = "",
    val address: String = "",
    val balance: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "sales_reps")
data class SalesRepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val commissionPercent: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String = "",
    val categoryName: String = "",
    val unitName: String = "",
    val warehouseId: Long = 1,
    val currentQuantity: Double = 0.0,
    val minStock: Double = 0.0,
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val wholesalePrice: Double = 0.0,
    val taxPercent: Double = 0.0,
    val expiryDate: String = "",
    val imageUri: String = "",
    val notes: String = "",
    val isFavorite: Boolean = false,
    val totalSoldQty: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "electronic_wallets")
data class ElectronicWalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accountNumber: String = "",
    val imageUri: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "purchase_invoices")
data class PurchaseInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val supplierId: Long = 0,
    val supplierName: String,
    val invoiceDate: String,
    val invoiceTimestamp: Long = System.currentTimeMillis(),
    val status: String = "COMPLETED", // COMPLETED, PENDING, CANCELLED
    val paymentMethod: String = "CASH", // CASH, CREDIT, WALLET
    val walletId: Long = 0,
    val walletName: String = "",
    val walletNoticeNumber: String = "",
    val subtotal: Double = 0.0,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "purchase_items")
data class PurchaseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val purchaseInvoiceId: Long,
    val productId: Long = 0,
    val productName: String,
    val quantity: Double,
    val purchasePrice: Double,
    val lineTotal: Double
)

@Serializable
@Entity(tableName = "sale_invoices")
data class SaleInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val customerId: Long = 0,
    val customerName: String = "عميل نقدي",
    val salesRepId: Long = 0,
    val salesRepName: String = "",
    val invoiceDate: String,
    val invoiceTimestamp: Long = System.currentTimeMillis(),
    val status: String = "COMPLETED", // COMPLETED, CANCELLED
    val paymentMethod: String = "CASH", // CASH, CREDIT, WALLET
    val walletId: Long = 0,
    val walletName: String = "",
    val walletNoticeNumber: String = "",
    val subtotal: Double = 0.0,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxPercent: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "sale_items")
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleInvoiceId: Long,
    val productId: Long = 0,
    val productName: String,
    val quantity: Double,
    val unitPrice: Double,
    val costPriceAtSale: Double = 0.0,
    val lineTotal: Double
)

@Serializable
@Entity(tableName = "laundry_invoices")
data class LaundryInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val customerId: Long = 0,
    val customerName: String,
    val customerPhone: String = "",
    val roomNumber: String = "",
    val address: String = "",
    val invoiceDate: String,
    val invoiceTimestamp: Long = System.currentTimeMillis(),
    val status: String = "IN_PROGRESS", // IN_PROGRESS, READY, DELIVERED
    val paymentMethod: String = "CASH", // CASH, CREDIT, WALLET
    val walletName: String = "",
    val walletNoticeNumber: String = "",
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "laundry_items")
data class LaundryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val laundryInvoiceId: Long,
    val garmentName: String,
    val serviceType: String = "WASH_AND_IRON", // WASH, IRON, WASH_AND_IRON
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Serializable
@Entity(tableName = "inventory_audits")
data class InventoryAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val auditNumber: String,
    val periodType: String = "WEEKLY", // WEEKLY, MONTHLY, CUSTOM
    val warehouseId: Long = 1,
    val warehouseName: String = "المستودع الرئيسي",
    val auditDate: String,
    val timestamp: Long = System.currentTimeMillis(),
    val totalVarianceQty: Double = 0.0,
    val totalVarianceValue: Double = 0.0,
    val appliedToStock: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "inventory_audit_items")
data class InventoryAuditItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val auditId: Long,
    val productId: Long,
    val productName: String,
    val systemQty: Double,
    val actualQty: Double,
    val varianceQty: Double,
    val unitCost: Double,
    val varianceValue: Double
)

@Serializable
@Entity(tableName = "treasury_vouchers")
data class TreasuryVoucherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val voucherNumber: String,
    val type: String, // RECEIPT, PAYMENT, EXPENSE
    val amount: Double,
    val voucherDate: String,
    val timestamp: Long = System.currentTimeMillis(),
    val partyType: String = "OTHER", // CUSTOMER, SUPPLIER, OTHER
    val partyId: Long = 0,
    val partyName: String = "",
    val category: String = "",
    val paymentMethod: String = "CASH", // CASH, CREDIT, WALLET
    val walletName: String = "",
    val walletNoticeNumber: String = "",
    val referenceNumber: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productName: String,
    val warehouseId: Long,
    val warehouseName: String,
    val movementType: String, // PURCHASE, SALE, ADJUST_IN, ADJUST_OUT
    val quantityDelta: Double,
    val balanceAfter: Double,
    val referenceNumber: String,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val type: String, // ASSET, LIABILITY, EQUITY, REVENUE, EXPENSE
    val balance: Double = 0.0
)

@Serializable
@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryNumber: String,
    val entryDate: String,
    val timestamp: Long = System.currentTimeMillis(),
    val description: String,
    val referenceType: String, // SALE, PURCHASE, VOUCHER, LAUNDRY, MANUAL
    val referenceNumber: String,
    val debitAccountCode: String,
    val debitAccountName: String,
    val creditAccountCode: String,
    val creditAccountName: String,
    val amount: Double
)

@Serializable
@Entity(tableName = "network_card_categories")
data class NetworkCardCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "network_cards")
data class NetworkCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val categoryName: String,
    val cardNumber: String,
    val serialNumber: String = "",
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val status: String = "AVAILABLE", // AVAILABLE, SOLD
    val soldInvoiceId: Long = 0,
    val customerName: String = "",
    val soldAt: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "network_card_sales")
data class NetworkCardSaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val categoryId: Long,
    val categoryName: String,
    val cardId: Long,
    val cardNumber: String,
    val customerId: Long = 0,
    val customerName: String = "عميل نقدي",
    val customerPhone: String = "",
    val paymentMethod: String = "CASH", // CASH, CREDIT, WALLET
    val walletName: String = "",
    val walletNoticeNumber: String = "",
    val saleDate: String,
    val timestamp: Long = System.currentTimeMillis(),
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val profit: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "return_invoices")
data class ReturnInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val returnNumber: String,
    val returnType: String = "SALE_RETURN", // SALE_RETURN, PURCHASE_RETURN
    val originalInvoiceId: Long = 0,
    val originalInvoiceNumber: String = "",
    val partyId: Long = 0,
    val partyName: String = "",
    val returnDate: String,
    val timestamp: Long = System.currentTimeMillis(),
    val refundMethod: String = "CASH", // CASH, CREDIT_ADJUST, WALLET
    val walletName: String = "",
    val walletNoticeNumber: String = "",
    val totalAmount: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "return_items")
data class ReturnItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val returnInvoiceId: Long,
    val productId: Long = 0,
    val productName: String,
    val quantity: Double,
    val unitPrice: Double,
    val lineTotal: Double
)

@Serializable
@Entity(tableName = "daily_closings")
data class DailyClosingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val closingNumber: String,
    val closingDate: String,
    val closingTime: String,
    val periodStartTimestamp: Long = 0,
    val periodEndTimestamp: Long = System.currentTimeMillis(),
    val salesCount: Int = 0,
    val salesTotal: Double = 0.0,
    val salesProfit: Double = 0.0,
    val laundryCount: Int = 0,
    val laundryTotal: Double = 0.0,
    val cardsCount: Int = 0,
    val cardsTotal: Double = 0.0,
    val cardsProfit: Double = 0.0,
    val returnsTotal: Double = 0.0,
    val expensesTotal: Double = 0.0,
    val grandTotalRevenue: Double = 0.0,
    val netProfit: Double = 0.0,
    val cashInHand: Double = 0.0,
    val resetCountersApplied: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "app_users")
data class AppUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val username: String,
    val phone: String = "",
    val role: String = "STAFF", // ADMIN, ACCOUNTANT, CASHIER, STOREKEEPER, STAFF
    val pinHash: String = "",
    val isActive: Boolean = true,
    val isSuperAdmin: Boolean = false,
    val permSales: Boolean = true,
    val permPurchases: Boolean = false,
    val permProducts: Boolean = true,
    val permWarehousesAndAudit: Boolean = false,
    val permLaundry: Boolean = true,
    val permNetworkCards: Boolean = true,
    val permReturns: Boolean = false,
    val permDebts: Boolean = true,
    val permVouchers: Boolean = false,
    val permExpensesAndAssets: Boolean = false,
    val permFinanceAndAccounting: Boolean = false,
    val permReports: Boolean = false,
    val permDailyClosing: Boolean = false,
    val permBackup: Boolean = false,
    val permSettingsAndUsers: Boolean = false,
    val permDeleteRecords: Boolean = false,
    val permEditPrices: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "fixed_assets")
data class FixedAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetCode: String,
    val name: String,
    val category: String = "أجهزة ومعدات",
    val purchaseDate: String,
    val purchaseCost: Double = 0.0,
    val accumulatedDepreciation: Double = 0.0,
    val annualDepreciationRate: Double = 10.0,
    val fundingSource: String = "CASH", // CASH, CAPITAL, CREDIT
    val status: String = "ACTIVE", // ACTIVE, MAINTENANCE, DISPOSED
    val location: String = "",
    val custodianName: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val bookValue: Double
        get() = (purchaseCost - accumulatedDepreciation).coerceAtLeast(0.0)
}

@Serializable
data class BackupPayload(
    val version: Int = 4,
    val exportedAt: Long = System.currentTimeMillis(),
    val warehouses: List<WarehouseEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val units: List<UnitEntity> = emptyList(),
    val suppliers: List<SupplierEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val salesReps: List<SalesRepEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val electronicWallets: List<ElectronicWalletEntity> = emptyList(),
    val purchaseInvoices: List<PurchaseInvoiceEntity> = emptyList(),
    val purchaseItems: List<PurchaseItemEntity> = emptyList(),
    val saleInvoices: List<SaleInvoiceEntity> = emptyList(),
    val saleItems: List<SaleItemEntity> = emptyList(),
    val laundryInvoices: List<LaundryInvoiceEntity> = emptyList(),
    val laundryItems: List<LaundryItemEntity> = emptyList(),
    val inventoryAudits: List<InventoryAuditEntity> = emptyList(),
    val inventoryAuditItems: List<InventoryAuditItemEntity> = emptyList(),
    val treasuryVouchers: List<TreasuryVoucherEntity> = emptyList(),
    val stockMovements: List<StockMovementEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val networkCardCategories: List<NetworkCardCategoryEntity> = emptyList(),
    val networkCards: List<NetworkCardEntity> = emptyList(),
    val networkCardSales: List<NetworkCardSaleEntity> = emptyList(),
    val returnInvoices: List<ReturnInvoiceEntity> = emptyList(),
    val returnItems: List<ReturnItemEntity> = emptyList(),
    val dailyClosings: List<DailyClosingEntity> = emptyList(),
    val appUsers: List<AppUserEntity> = emptyList(),
    val fixedAssets: List<FixedAssetEntity> = emptyList()
)
