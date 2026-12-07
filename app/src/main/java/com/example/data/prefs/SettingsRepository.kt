package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.CryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "abotalal_app_settings")

data class AppSettings(
    val companyName: String = "ABOTALAL SOFT",
    val taxNumber: String = "",
    val phone: String = "",
    val address: String = "",
    val currency: String = "ريال",
    val defaultTaxPercent: Double = 0.0,
    val salePrefix: String = "S-",
    val purchasePrefix: String = "P-",
    val laundryPrefix: String = "L-",
    val isPinEnabled: Boolean = false,
    val pinHash: String = "",
    // Notifications & Background alerts
    val notificationsEnabled: Boolean = true,
    val expiryAlertsEnabled: Boolean = true,
    val lowStockAlertsEnabled: Boolean = true,
    val expiryAlertDaysBefore: Int = 30,
    val backgroundMonitoringEnabled: Boolean = true,
    val permissionsPromptedOnce: Boolean = false,
    // Auto Backup & Reminders
    val autoBackupEnabled: Boolean = false,
    val autoBackupFrequency: String = "DAILY", // DAILY, WEEKLY
    val autoBackupHour: Int = 23,
    val autoBackupMinute: Int = 0,
    val autoBackupFormat: String = "ENCRYPTED", // ENCRYPTED, TEXT
    val backupReminderEnabled: Boolean = true,
    val backupReminderDays: Int = 7,
    val lastBackupTimestamp: Long = 0L,
    // Daily Closing
    val dailyClosingEnabled: Boolean = true,
    val dailyClosingResetCounters: Boolean = true,
    val lastDailyClosingTimestamp: Long = 0L,
    // Module visibility controls
    val showSales: Boolean = true,
    val showPurchases: Boolean = true,
    val showProducts: Boolean = true,
    val showWarehouses: Boolean = true,
    val showLaundry: Boolean = true,
    val showAudit: Boolean = true,
    val showExpenses: Boolean = true,
    val showCustomers: Boolean = true,
    val showSuppliers: Boolean = true,
    val showFinance: Boolean = true,
    val showAccounting: Boolean = true,
    val showReports: Boolean = true,
    val showBackup: Boolean = true,
    val showNetworkCards: Boolean = true,
    val showReturns: Boolean = true,
    val showDebts: Boolean = true,
    val showDailyClosing: Boolean = true,
    val showUsers: Boolean = true,
    val showVouchers: Boolean = true,
    val showAssets: Boolean = true,
    val activeUserId: Long = 1L
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val COMPANY_NAME = stringPreferencesKey("company_name")
        val TAX_NUMBER = stringPreferencesKey("tax_number")
        val PHONE = stringPreferencesKey("phone")
        val ADDRESS = stringPreferencesKey("address")
        val CURRENCY = stringPreferencesKey("currency")
        val DEFAULT_TAX = doublePreferencesKey("default_tax")
        val SALE_PREFIX = stringPreferencesKey("sale_prefix")
        val PURCHASE_PREFIX = stringPreferencesKey("purchase_prefix")
        val LAUNDRY_PREFIX = stringPreferencesKey("laundry_prefix")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val EXPIRY_ALERTS = booleanPreferencesKey("expiry_alerts")
        val LOW_STOCK_ALERTS = booleanPreferencesKey("low_stock_alerts")
        val EXPIRY_DAYS_BEFORE = intPreferencesKey("expiry_days_before")
        val BG_MONITORING = booleanPreferencesKey("bg_monitoring")
        val PERMISSIONS_PROMPTED = booleanPreferencesKey("permissions_prompted")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val AUTO_BACKUP_HOUR = intPreferencesKey("auto_backup_hour")
        val AUTO_BACKUP_MINUTE = intPreferencesKey("auto_backup_minute")
        val AUTO_BACKUP_FORMAT = stringPreferencesKey("auto_backup_format")
        val BACKUP_REMINDER_ENABLED = booleanPreferencesKey("backup_reminder_enabled")
        val BACKUP_REMINDER_DAYS = intPreferencesKey("backup_reminder_days")
        val LAST_BACKUP_TS = longPreferencesKey("last_backup_ts")
        val DAILY_CLOSING_ENABLED = booleanPreferencesKey("daily_closing_enabled")
        val DAILY_CLOSING_RESET = booleanPreferencesKey("daily_closing_reset")
        val LAST_DAILY_CLOSING_TS = longPreferencesKey("last_daily_closing_ts")
        val SHOW_SALES = booleanPreferencesKey("show_sales")
        val SHOW_PURCHASES = booleanPreferencesKey("show_purchases")
        val SHOW_PRODUCTS = booleanPreferencesKey("show_products")
        val SHOW_WAREHOUSES = booleanPreferencesKey("show_warehouses")
        val SHOW_LAUNDRY = booleanPreferencesKey("show_laundry")
        val SHOW_AUDIT = booleanPreferencesKey("show_audit")
        val SHOW_EXPENSES = booleanPreferencesKey("show_expenses")
        val SHOW_CUSTOMERS = booleanPreferencesKey("show_customers")
        val SHOW_SUPPLIERS = booleanPreferencesKey("show_suppliers")
        val SHOW_FINANCE = booleanPreferencesKey("show_finance")
        val SHOW_ACCOUNTING = booleanPreferencesKey("show_accounting")
        val SHOW_REPORTS = booleanPreferencesKey("show_reports")
        val SHOW_BACKUP = booleanPreferencesKey("show_backup")
        val SHOW_NETWORK_CARDS = booleanPreferencesKey("show_network_cards")
        val SHOW_RETURNS = booleanPreferencesKey("show_returns")
        val SHOW_DEBTS = booleanPreferencesKey("show_debts")
        val SHOW_DAILY_CLOSING = booleanPreferencesKey("show_daily_closing")
        val SHOW_USERS = booleanPreferencesKey("show_users")
        val SHOW_VOUCHERS = booleanPreferencesKey("show_vouchers")
        val SHOW_ASSETS = booleanPreferencesKey("show_assets")
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            companyName = prefs[Keys.COMPANY_NAME] ?: "ABOTALAL SOFT",
            taxNumber = prefs[Keys.TAX_NUMBER] ?: "",
            phone = prefs[Keys.PHONE] ?: "",
            address = prefs[Keys.ADDRESS] ?: "",
            currency = prefs[Keys.CURRENCY] ?: "ريال",
            defaultTaxPercent = prefs[Keys.DEFAULT_TAX] ?: 0.0,
            salePrefix = prefs[Keys.SALE_PREFIX] ?: "S-",
            purchasePrefix = prefs[Keys.PURCHASE_PREFIX] ?: "P-",
            laundryPrefix = prefs[Keys.LAUNDRY_PREFIX] ?: "L-",
            isPinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
            expiryAlertsEnabled = prefs[Keys.EXPIRY_ALERTS] ?: true,
            lowStockAlertsEnabled = prefs[Keys.LOW_STOCK_ALERTS] ?: true,
            expiryAlertDaysBefore = prefs[Keys.EXPIRY_DAYS_BEFORE] ?: 30,
            backgroundMonitoringEnabled = prefs[Keys.BG_MONITORING] ?: true,
            permissionsPromptedOnce = prefs[Keys.PERMISSIONS_PROMPTED] ?: false,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupFrequency = prefs[Keys.AUTO_BACKUP_FREQUENCY] ?: "DAILY",
            autoBackupHour = prefs[Keys.AUTO_BACKUP_HOUR] ?: 23,
            autoBackupMinute = prefs[Keys.AUTO_BACKUP_MINUTE] ?: 0,
            autoBackupFormat = prefs[Keys.AUTO_BACKUP_FORMAT] ?: "ENCRYPTED",
            backupReminderEnabled = prefs[Keys.BACKUP_REMINDER_ENABLED] ?: true,
            backupReminderDays = prefs[Keys.BACKUP_REMINDER_DAYS] ?: 7,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TS] ?: 0L,
            dailyClosingEnabled = prefs[Keys.DAILY_CLOSING_ENABLED] ?: true,
            dailyClosingResetCounters = prefs[Keys.DAILY_CLOSING_RESET] ?: true,
            lastDailyClosingTimestamp = prefs[Keys.LAST_DAILY_CLOSING_TS] ?: 0L,
            showSales = prefs[Keys.SHOW_SALES] ?: true,
            showPurchases = prefs[Keys.SHOW_PURCHASES] ?: true,
            showProducts = prefs[Keys.SHOW_PRODUCTS] ?: true,
            showWarehouses = prefs[Keys.SHOW_WAREHOUSES] ?: true,
            showLaundry = prefs[Keys.SHOW_LAUNDRY] ?: true,
            showAudit = prefs[Keys.SHOW_AUDIT] ?: true,
            showExpenses = prefs[Keys.SHOW_EXPENSES] ?: true,
            showCustomers = prefs[Keys.SHOW_CUSTOMERS] ?: true,
            showSuppliers = prefs[Keys.SHOW_SUPPLIERS] ?: true,
            showFinance = prefs[Keys.SHOW_FINANCE] ?: true,
            showAccounting = prefs[Keys.SHOW_ACCOUNTING] ?: true,
            showReports = prefs[Keys.SHOW_REPORTS] ?: true,
            showBackup = prefs[Keys.SHOW_BACKUP] ?: true,
            showNetworkCards = prefs[Keys.SHOW_NETWORK_CARDS] ?: true,
            showReturns = prefs[Keys.SHOW_RETURNS] ?: true,
            showDebts = prefs[Keys.SHOW_DEBTS] ?: true,
            showDailyClosing = prefs[Keys.SHOW_DAILY_CLOSING] ?: true,
            showUsers = prefs[Keys.SHOW_USERS] ?: true,
            showVouchers = prefs[Keys.SHOW_VOUCHERS] ?: true,
            showAssets = prefs[Keys.SHOW_ASSETS] ?: true,
            activeUserId = prefs[Keys.ACTIVE_USER_ID] ?: 1L
        )
    }

    suspend fun updateSettings(settings: AppSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.COMPANY_NAME] = settings.companyName
            prefs[Keys.TAX_NUMBER] = settings.taxNumber
            prefs[Keys.PHONE] = settings.phone
            prefs[Keys.ADDRESS] = settings.address
            prefs[Keys.CURRENCY] = settings.currency
            prefs[Keys.DEFAULT_TAX] = settings.defaultTaxPercent
            prefs[Keys.SALE_PREFIX] = settings.salePrefix
            prefs[Keys.PURCHASE_PREFIX] = settings.purchasePrefix
            prefs[Keys.LAUNDRY_PREFIX] = settings.laundryPrefix
            prefs[Keys.NOTIF_ENABLED] = settings.notificationsEnabled
            prefs[Keys.EXPIRY_ALERTS] = settings.expiryAlertsEnabled
            prefs[Keys.LOW_STOCK_ALERTS] = settings.lowStockAlertsEnabled
            prefs[Keys.EXPIRY_DAYS_BEFORE] = settings.expiryAlertDaysBefore
            prefs[Keys.BG_MONITORING] = settings.backgroundMonitoringEnabled
            prefs[Keys.PERMISSIONS_PROMPTED] = settings.permissionsPromptedOnce
            prefs[Keys.AUTO_BACKUP_ENABLED] = settings.autoBackupEnabled
            prefs[Keys.AUTO_BACKUP_FREQUENCY] = settings.autoBackupFrequency
            prefs[Keys.AUTO_BACKUP_HOUR] = settings.autoBackupHour
            prefs[Keys.AUTO_BACKUP_MINUTE] = settings.autoBackupMinute
            prefs[Keys.AUTO_BACKUP_FORMAT] = settings.autoBackupFormat
            prefs[Keys.BACKUP_REMINDER_ENABLED] = settings.backupReminderEnabled
            prefs[Keys.BACKUP_REMINDER_DAYS] = settings.backupReminderDays
            prefs[Keys.LAST_BACKUP_TS] = settings.lastBackupTimestamp
            prefs[Keys.DAILY_CLOSING_ENABLED] = settings.dailyClosingEnabled
            prefs[Keys.DAILY_CLOSING_RESET] = settings.dailyClosingResetCounters
            prefs[Keys.LAST_DAILY_CLOSING_TS] = settings.lastDailyClosingTimestamp
            prefs[Keys.SHOW_SALES] = settings.showSales
            prefs[Keys.SHOW_PURCHASES] = settings.showPurchases
            prefs[Keys.SHOW_PRODUCTS] = settings.showProducts
            prefs[Keys.SHOW_WAREHOUSES] = settings.showWarehouses
            prefs[Keys.SHOW_LAUNDRY] = settings.showLaundry
            prefs[Keys.SHOW_AUDIT] = settings.showAudit
            prefs[Keys.SHOW_EXPENSES] = settings.showExpenses
            prefs[Keys.SHOW_CUSTOMERS] = settings.showCustomers
            prefs[Keys.SHOW_SUPPLIERS] = settings.showSuppliers
            prefs[Keys.SHOW_FINANCE] = settings.showFinance
            prefs[Keys.SHOW_ACCOUNTING] = settings.showAccounting
            prefs[Keys.SHOW_REPORTS] = settings.showReports
            prefs[Keys.SHOW_BACKUP] = settings.showBackup
            prefs[Keys.SHOW_NETWORK_CARDS] = settings.showNetworkCards
            prefs[Keys.SHOW_RETURNS] = settings.showReturns
            prefs[Keys.SHOW_DEBTS] = settings.showDebts
            prefs[Keys.SHOW_DAILY_CLOSING] = settings.showDailyClosing
            prefs[Keys.SHOW_USERS] = settings.showUsers
            prefs[Keys.SHOW_VOUCHERS] = settings.showVouchers
            prefs[Keys.SHOW_ASSETS] = settings.showAssets
            prefs[Keys.ACTIVE_USER_ID] = settings.activeUserId
        }
    }

    suspend fun setActiveUserId(userId: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_USER_ID] = userId
        }
    }

    suspend fun updateLastBackupTimestamp(timestamp: Long = System.currentTimeMillis()) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_TS] = timestamp
        }
    }

    suspend fun updateLastDailyClosingTimestamp(timestamp: Long = System.currentTimeMillis()) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_DAILY_CLOSING_TS] = timestamp
        }
    }

    suspend fun markPermissionsPrompted() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PERMISSIONS_PROMPTED] = true
        }
    }

    suspend fun setPin(pin: String) {
        val hash = CryptoManager.hashPin(pin)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = true
            prefs[Keys.PIN_HASH] = hash
        }
    }

    suspend fun disablePin() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs[Keys.PIN_HASH] = ""
        }
    }
}
