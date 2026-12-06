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
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.AbotalalRepository
import com.example.security.CryptoManager
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_EXPIRY = "abotalal_expiry_alerts"
    const val CHANNEL_STOCK = "abotalal_stock_alerts"
    const val CHANNEL_GENERAL = "abotalal_general_alerts"
    private const val WORK_NAME = "abotalal_background_expiry_worker"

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
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply { description = "تنبيه عند وصول المنتج للحد الأدنى" },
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
                val names = lowStock.take(3).joinToString("، ") { it.name }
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
}

class ExpiryAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val settings = SettingsRepository(applicationContext).settingsFlow.first()
            if (!settings.notificationsEnabled || !settings.backgroundMonitoringEnabled) {
                return Result.success()
            }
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
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
