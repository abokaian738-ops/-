package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.MainActivity
import com.example.R
import com.example.data.local.AbotalalDatabase
import com.example.data.local.ProductEntity
import com.example.data.prefs.AppSettings
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.AbotalalRepository
import com.example.security.CryptoManager
import kotlinx.coroutines.flow.first
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_EXPIRY = "abotalal_expiry_alerts"
    const val CHANNEL_STOCK = "abotalal_stock_alerts"
    const val CHANNEL_GENERAL = "abotalal_general_alerts"
    const val CHANNEL_BACKUP = "abotalal_backup_alerts"
    private const val WORK_NAME = "abotalal_background_expiry_worker"
    private const val AUTO_BACKUP_WORK_NAME = "abotalal_auto_backup_worker"

    fun localBackupDir(context: Context): File {
        val dir = File(context.filesDir, "abotalal_backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun listLocalBackups(context: Context): List<File> {
        return localBackupDir(context)
            .listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".abotalal") || it.name.endsWith(".json") || it.name.endsWith(".txt")) }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannels(
                listOf(
                    NotificationChannel(
                        CHANNEL_EXPIRY,
                        "تنبيهات انتهاء الصلاحية",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply { description = "إشعارات المنتجات القريبة من انتهاء الصلاحية أو المنتهية" },
                    NotificationChannel(
                        CHANNEL_STOCK,
                        "تنبيهات المخزون المنخفض",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply { description = "تنبيه عند وصول المنتج للحد الأدنى" },
                    NotificationChannel(
                        CHANNEL_BACKUP,
                        "النسخ الاحتياطي التلقائي والتذكير",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply { description = "إشعارات النسخ الاحتياطي التلقائي وتذكير النسخ" },
                    NotificationChannel(
                        CHANNEL_GENERAL,
                        "إشعارات النظام",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply { description = "إشعارات عامة من ABOTALAL SOFT" }
                )
            )
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun evaluateAndNotify(
        context: Context,
        products: List<ProductEntity>,
        notificationsEnabled: Boolean,
        expiryAlertsEnabled: Boolean,
        lowStockAlertsEnabled: Boolean,
        daysThreshold: Int
    ) {
        if (!notificationsEnabled || !hasNotificationPermission(context)) return

        if (expiryAlertsEnabled) {
            val expired = products.filter {
                val days = AbotalalRepository.daysUntilExpiry(it.expiryDate)
                days != null && days < 0
            }
            val nearing = products.filter {
                val days = AbotalalRepository.daysUntilExpiry(it.expiryDate)
                days != null && days in 0..daysThreshold.toLong()
            }

            if (expired.isNotEmpty()) {
                val names = expired.take(3).joinToString("، ") { it.name }
                postNotification(
                    context = context,
                    channelId = CHANNEL_EXPIRY,
                    notificationId = 1001,
                    title = "تنبيه: منتجات منتهية الصلاحية (${expired.size})",
                    body = "يرجى مراجعة: $names"
                )
            }
            if (nearing.isNotEmpty()) {
                val names = nearing.take(3).joinToString("، ") { "${it.name} (${it.expiryDate})" }
                postNotification(
                    context = context,
                    channelId = CHANNEL_EXPIRY,
                    notificationId = 1002,
                    title = "تنبيه: منتجات تقترب من انتهاء الصلاحية (${nearing.size})",
                    body = "خلال $daysThreshold يوم: $names"
                )
            }
        }

        if (lowStockAlertsEnabled) {
            val lowStock = products.filter { it.minStock > 0.0 && it.currentQuantity <= it.minStock }
            if (lowStock.isNotEmpty()) {
                val names = lowStock.take(3).joinToString("، ") { "${it.name} (${AbotalalRepository.formatQty(it.currentQuantity)})" }
                postNotification(
                    context = context,
                    channelId = CHANNEL_STOCK,
                    notificationId = 1003,
                    title = "تنبيه نقص المخزون (${lowStock.size} أصناف)",
                    body = "الأصناف التي بلغت الحد الأدنى: $names"
                )
            }
        }
    }

    fun checkBackupReminder(context: Context, settings: AppSettings) {
        if (!settings.notificationsEnabled || !settings.backupReminderEnabled) return
        val intervalMillis = TimeUnit.DAYS.toMillis(settings.backupReminderDays.coerceAtLeast(1).toLong())
        val elapsed = System.currentTimeMillis() - settings.lastBackupTimestamp
        if (settings.lastBackupTimestamp == 0L || elapsed >= intervalMillis) {
            postNotification(
                context = context,
                channelId = CHANNEL_BACKUP,
                notificationId = 1004,
                title = "تذكير النسخ الاحتياطي - ABOTALAL SOFT",
                body = if (settings.lastBackupTimestamp == 0L) {
                    "لم تقم بأخذ نسخة احتياطية لبياناتك حتى الآن، يُنصح بحفظ نسخة احتياطية الآن."
                } else {
                    "مضى أكثر من ${settings.backupReminderDays} أيام على آخر نسخة احتياطية. يُنصح بحفظ نسخة جديدة لحماية بياناتك."
                }
            )
        }
    }

    fun scheduleBackgroundMonitoring(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<ExpiryAlertWorker>(6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(false).build())
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleAutoBackup(context: Context, settings: AppSettings) {
        val wm = WorkManager.getInstance(context)
        if (!settings.autoBackupEnabled) {
            wm.cancelUniqueWork(AUTO_BACKUP_WORK_NAME)
            return
        }
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.autoBackupHour.coerceIn(0, 23))
            set(Calendar.MINUTE, settings.autoBackupMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val initialDelayMinutes = TimeUnit.MILLISECONDS.toMinutes(target.timeInMillis - now.timeInMillis).coerceAtLeast(1L)
        val repeatDays = if (settings.autoBackupFrequency == "WEEKLY") 7L else 1L

        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(repeatDays, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            AUTO_BACKUP_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

class ExpiryAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val settings = SettingsRepository(applicationContext).settingsFlow.first()
            if (settings.notificationsEnabled && settings.backgroundMonitoringEnabled) {
                val passphrase = CryptoManager.getOrCreateDatabasePassphrase(applicationContext)
                val db = AbotalalDatabase.getInstance(applicationContext, passphrase)
                val products = db.catalogDao().getProductsSync()
                NotificationHelper.evaluateAndNotify(
                    context = applicationContext,
                    products = products,
                    notificationsEnabled = settings.notificationsEnabled,
                    expiryAlertsEnabled = settings.expiryAlertsEnabled,
                    lowStockAlertsEnabled = settings.lowStockAlertsEnabled,
                    daysThreshold = settings.expiryAlertDaysBefore
                )
            }
            NotificationHelper.checkBackupReminder(applicationContext, settings)
            Result.success()
        }.getOrElse { Result.retry() }
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val settingsRepo = SettingsRepository(applicationContext)
            val settings = settingsRepo.settingsFlow.first()
            if (!settings.autoBackupEnabled) return Result.success()

            val dbPassphrase = CryptoManager.getOrCreateDatabasePassphrase(applicationContext)
            val db = AbotalalDatabase.getInstance(applicationContext, dbPassphrase)
            val repo = AbotalalRepository(db)

            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val dir = NotificationHelper.localBackupDir(applicationContext)

            if (settings.autoBackupFormat == "TEXT") {
                val jsonText = repo.exportTextBackup()
                val file = File(dir, "auto_backup_${stamp}.json")
                file.writeText(jsonText, Charsets.UTF_8)
            } else {
                val passStr = String(dbPassphrase, Charsets.UTF_8)
                val enc = repo.exportEncryptedBackup(passStr)
                val file = File(dir, "auto_backup_${stamp}.abotalal")
                file.writeBytes(enc)
            }

            // Retain latest 15 auto-backups
            NotificationHelper.listLocalBackups(applicationContext)
                .drop(15)
                .forEach { runCatching { it.delete() } }

            settingsRepo.updateLastBackupTimestamp(System.currentTimeMillis())

            if (settings.notificationsEnabled) {
                NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_BACKUP,
                    notificationId = 1005,
                    title = "تم النسخ الاحتياطي التلقائي",
                    body = "تم حفظ نسخة احتياطية محلية شاملة بنجاح (${if (settings.autoBackupFormat == "TEXT") "نصية JSON" else "محاسبية مشفرة"})"
                )
            }
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
