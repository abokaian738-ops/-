package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.example.data.local.*
import com.example.data.prefs.AppSettings
import com.example.data.repository.AbotalalRepository
import java.net.URLEncoder

object ShareHelper {

    fun sendViaWhatsApp(context: Context, phone: String, message: String): Boolean {
        val cleanPhone = phone.replace(Regex("[^0-9+]"), "").let { raw ->
            when {
                raw.isBlank() -> ""
                raw.startsWith("+") -> raw.drop(1)
                raw.startsWith("00") -> raw.drop(2)
                raw.length == 9 && raw.startsWith("7") -> "967$raw" // Yemen local format support
                else -> raw
            }
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = if (cleanPhone.isNotBlank()) {
            "https://wa.me/$cleanPhone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(share, "إرسال عبر واتساب").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
    }

    fun sendSms(context: Context, phone: String, message: String, tryDirectIfGranted: Boolean = false): Boolean {
        val cleanPhone = phone.trim()
        if (tryDirectIfGranted && cleanPhone.isNotBlank() &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        ) {
            val directSuccess = runCatching {
                @Suppress("DEPRECATION")
                val smsManager = context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
                val parts = smsManager.divideMessage(message)
                smsManager.sendMultipartTextMessage(cleanPhone, null, parts, null, null)
                true
            }.getOrDefault(false)
            if (directSuccess) return true
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(cleanPhone)}")).apply {
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun dialPhone(context: Context, phone: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openUrl(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun readContactFromUri(context: Context, contactUri: Uri): Pair<String, String>? {
        return runCatching {
            var name = ""
            var phone = ""
            context.contentResolver.query(contactUri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                    val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    val hasPhoneIdx = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx).orEmpty()
                    val hasPhone = if (hasPhoneIdx >= 0) cursor.getInt(hasPhoneIdx) > 0 else false
                    if (idIdx >= 0 && hasPhone) {
                        val contactId = cursor.getString(idIdx)
                        context.contentResolver.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            null,
                            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                            arrayOf(contactId),
                            null
                        )?.use { pCursor ->
                            if (pCursor.moveToFirst()) {
                                val pIdx = pCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                if (pIdx >= 0) phone = pCursor.getString(pIdx).orEmpty()
                            }
                        }
                    }
                }
            }
            if (name.isBlank() && phone.isBlank()) null else name to phone
        }.getOrNull()
    }

    fun formatSaleInvoiceMessage(
        settings: AppSettings,
        invoice: SaleInvoiceEntity,
        items: List<SaleItemEntity>
    ): String = buildString {
        appendLine("*${settings.companyName}*")
        appendLine("فاتورة مبيعات رقم: ${invoice.invoiceNumber}")
        appendLine("التاريخ: ${invoice.invoiceDate}")
        appendLine("العميل: ${invoice.customerName}")
        appendLine("طريقة الدفع: ${paymentLabel(invoice.paymentMethod, invoice.walletName, invoice.walletNoticeNumber)}")
        appendLine("------------------")
        items.forEachIndexed { idx, item ->
            appendLine("${idx + 1}. ${item.productName} × ${AbotalalRepository.formatQty(item.quantity)} = ${AbotalalRepository.formatMoney(item.lineTotal)} ${settings.currency}")
        }
        appendLine("------------------")
        appendLine("الإجمالي الكلي: ${AbotalalRepository.formatMoney(invoice.totalAmount)} ${settings.currency}")
        append("شكراً لتعاملكم معنا.")
    }

    fun formatPurchaseInvoiceMessage(
        settings: AppSettings,
        invoice: PurchaseInvoiceEntity,
        items: List<PurchaseItemEntity>
    ): String = buildString {
        appendLine("*${settings.companyName}*")
        appendLine("فاتورة مشتريات رقم: ${invoice.invoiceNumber}")
        appendLine("التاريخ: ${invoice.invoiceDate}")
        appendLine("المورد: ${invoice.supplierName}")
        appendLine("طريقة الدفع: ${paymentLabel(invoice.paymentMethod, invoice.walletName, invoice.walletNoticeNumber)}")
        appendLine("------------------")
        items.forEachIndexed { idx, item ->
            appendLine("${idx + 1}. ${item.productName} × ${AbotalalRepository.formatQty(item.quantity)} = ${AbotalalRepository.formatMoney(item.lineTotal)} ${settings.currency}")
        }
        appendLine("------------------")
        append("المبلغ الإجمالي: ${AbotalalRepository.formatMoney(invoice.totalAmount)} ${settings.currency}")
    }

    fun formatLaundryInvoiceMessage(
        settings: AppSettings,
        invoice: LaundryInvoiceEntity,
        items: List<LaundryItemEntity>
    ): String = buildString {
        appendLine("*${settings.companyName} - قسم المغسلة*")
        appendLine("فاتورة غسيل رقم: ${invoice.invoiceNumber}")
        appendLine("التاريخ: ${invoice.invoiceDate}")
        appendLine("العميل: ${invoice.customerName}")
        if (invoice.roomNumber.isNotBlank()) appendLine("رقم الغرفة: ${invoice.roomNumber}")
        appendLine("الحالة: ${laundryStatusLabel(invoice.status)}")
        appendLine("------------------")
        items.forEachIndexed { idx, item ->
            val svc = laundryServiceLabel(item.serviceType)
            appendLine("${idx + 1}. ${item.garmentName} ($svc) × ${AbotalalRepository.formatQty(item.quantity)} = ${AbotalalRepository.formatMoney(item.lineTotal)} ${settings.currency}")
        }
        appendLine("------------------")
        appendLine("الإجمالي: ${AbotalalRepository.formatMoney(invoice.totalAmount)} ${settings.currency}")
        append("شكراً لثقتكم بنا.")
    }

    fun paymentLabel(method: String, walletName: String, notice: String): String = when (method) {
        "CREDIT" -> "آجل"
        "WALLET" -> listOfNotNull(
            walletName.ifBlank { "محفظة إلكترونية" },
            notice.takeIf { it.isNotBlank() }?.let { "إشعار: $it" }
        ).joinToString(" - ")
        else -> "نقدي"
    }

    fun laundryServiceLabel(type: String): String = when (type) {
        "WASH" -> "غسيل"
        "IRON" -> "كوي"
        else -> "غسيل وكوي"
    }

    fun laundryStatusLabel(status: String): String = when (status) {
        "READY" -> "جاهز للتسليم"
        "DELIVERED" -> "تم التسليم"
        else -> "قيد الغسيل"
    }
}
