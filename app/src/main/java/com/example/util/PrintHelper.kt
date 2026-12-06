package com.example.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.*
import com.example.data.prefs.AppSettings
import com.example.data.repository.AbotalalRepository
import java.text.NumberFormat
import java.util.Locale

object PrintHelper {
    private var activeWebView: WebView? = null

    fun formatEnglish(value: Double): String = AbotalalRepository.formatMoney(value)

    fun printPurchaseInvoice(
        context: Context,
        settings: AppSettings,
        invoice: PurchaseInvoiceEntity,
        items: List<PurchaseItemEntity>
    ) {
        val rows = items.mapIndexed { idx, item ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(item.productName)}</td>
              <td>${AbotalalRepository.formatQty(item.quantity)}</td>
              <td>${formatEnglish(item.purchasePrice)}</td>
              <td>${formatEnglish(item.lineTotal)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val payInfo = ShareHelper.paymentLabel(invoice.paymentMethod, invoice.walletName, invoice.walletNoticeNumber)
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = buildCompanySub(settings),
            title = "فاتورة مشتريات",
            metaRows = """
                <div><b>رقم الفاتورة:</b> ${escape(invoice.invoiceNumber)}</div>
                <div><b>التاريخ:</b> ${escape(invoice.invoiceDate)}</div>
                <div><b>المورد:</b> ${escape(invoice.supplierName)}</div>
                <div><b>الحالة:</b> ${statusLabel(invoice.status)}</div>
                <div><b>طريقة الدفع:</b> ${escape(payInfo)}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>الصنف</th><th>الكمية</th><th>سعر الشراء</th><th>الإجمالي</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>إجمالي الأصناف: <b>${formatEnglish(invoice.subtotal)} ${escape(settings.currency)}</b></div>
                <div>الخصم (${formatEnglish(invoice.discountPercent)}%): <b>${formatEnglish(invoice.discountAmount)} ${escape(settings.currency)}</b></div>
                <div class="grand">المبلغ الإجمالي: ${formatEnglish(invoice.totalAmount)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = invoice.notes
        )
        printHtml(context, "Purchase_${invoice.invoiceNumber}", html)
    }

    fun printSaleInvoice(
        context: Context,
        settings: AppSettings,
        invoice: SaleInvoiceEntity,
        items: List<SaleItemEntity>
    ) {
        val rows = items.mapIndexed { idx, item ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(item.productName)}</td>
              <td>${AbotalalRepository.formatQty(item.quantity)}</td>
              <td>${formatEnglish(item.unitPrice)}</td>
              <td>${formatEnglish(item.lineTotal)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val payInfo = ShareHelper.paymentLabel(invoice.paymentMethod, invoice.walletName, invoice.walletNoticeNumber)
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = buildCompanySub(settings),
            title = "فاتورة مبيعات",
            metaRows = """
                <div><b>رقم الفاتورة:</b> ${escape(invoice.invoiceNumber)}</div>
                <div><b>التاريخ:</b> ${escape(invoice.invoiceDate)}</div>
                <div><b>العميل:</b> ${escape(invoice.customerName)}</div>
                <div><b>طريقة الدفع:</b> ${escape(payInfo)}</div>
                ${if (invoice.salesRepName.isNotBlank()) "<div><b>المندوب:</b> ${escape(invoice.salesRepName)}</div>" else ""}
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>الصنف</th><th>الكمية</th><th>سعر الوحدة</th><th>الإجمالي</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>المجموع الفرعي: <b>${formatEnglish(invoice.subtotal)} ${escape(settings.currency)}</b></div>
                <div>الخصم (${formatEnglish(invoice.discountPercent)}%): <b>${formatEnglish(invoice.discountAmount)} ${escape(settings.currency)}</b></div>
                <div>الضريبة (${formatEnglish(invoice.taxPercent)}%): <b>${formatEnglish(invoice.taxAmount)} ${escape(settings.currency)}</b></div>
                <div class="grand">الإجمالي الكلي: ${formatEnglish(invoice.totalAmount)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = invoice.notes
        )
        printHtml(context, "Sale_${invoice.invoiceNumber}", html)
    }

    fun printLaundryInvoice(
        context: Context,
        settings: AppSettings,
        invoice: LaundryInvoiceEntity,
        items: List<LaundryItemEntity>
    ) {
        val rows = items.mapIndexed { idx, item ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(item.garmentName)}</td>
              <td>${escape(ShareHelper.laundryServiceLabel(item.serviceType))}</td>
              <td>${AbotalalRepository.formatQty(item.quantity)}</td>
              <td>${formatEnglish(item.unitPrice)}</td>
              <td>${formatEnglish(item.lineTotal)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val payInfo = ShareHelper.paymentLabel(invoice.paymentMethod, invoice.walletName, invoice.walletNoticeNumber)
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "قسم المغسلة - فاتورة خدمات الغسيل والكوي",
            title = "فاتورة مغسلة",
            metaRows = """
                <div><b>رقم الفاتورة:</b> ${escape(invoice.invoiceNumber)}</div>
                <div><b>التاريخ:</b> ${escape(invoice.invoiceDate)}</div>
                <div><b>العميل:</b> ${escape(invoice.customerName)}</div>
                <div><b>الهاتف:</b> ${escape(invoice.customerPhone.ifBlank { "-" })}</div>
                ${if (invoice.roomNumber.isNotBlank()) "<div><b>رقم الغرفة:</b> ${escape(invoice.roomNumber)}</div>" else ""}
                <div><b>الحالة:</b> ${escape(ShareHelper.laundryStatusLabel(invoice.status))}</div>
                <div><b>طريقة الدفع:</b> ${escape(payInfo)}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>الصنف / القطعة</th><th>الخدمة</th><th>الكمية</th><th>السعر</th><th>الإجمالي</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>المجموع الفرعي: <b>${formatEnglish(invoice.subtotal)} ${escape(settings.currency)}</b></div>
                <div>الخصم: <b>${formatEnglish(invoice.discountAmount)} ${escape(settings.currency)}</b></div>
                <div class="grand">الإجمالي المستحق: ${formatEnglish(invoice.totalAmount)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = invoice.notes
        )
        printHtml(context, "Laundry_${invoice.invoiceNumber}", html)
    }

    fun printInventoryAudit(
        context: Context,
        settings: AppSettings,
        audit: InventoryAuditEntity,
        items: List<InventoryAuditItemEntity>
    ) {
        val periodName = when (audit.periodType) {
            "WEEKLY" -> "جرد آخر الأسبوع"
            "MONTHLY" -> "جرد آخر الشهر"
            else -> "جرد مخصص"
        }
        val rows = items.mapIndexed { idx, item ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(item.productName)}</td>
              <td>${AbotalalRepository.formatQty(item.systemQty)}</td>
              <td>${AbotalalRepository.formatQty(item.actualQty)}</td>
              <td>${AbotalalRepository.formatQty(item.varianceQty)}</td>
              <td>${formatEnglish(item.varianceValue)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "تقرير الجرد المخزني",
            title = periodName,
            metaRows = """
                <div><b>رقم الجرد:</b> ${escape(audit.auditNumber)}</div>
                <div><b>التاريخ:</b> ${escape(audit.auditDate)}</div>
                <div><b>المستودع:</b> ${escape(audit.warehouseName)}</div>
                <div><b>اعتماد التسوية:</b> ${if (audit.appliedToStock) "تم الاعتماد على المخزون" else "تقرير جرد فقط"}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>المنتج</th><th>الرصيد الدفتري</th><th>الرصيد الفعلي</th><th>الفرق</th><th>قيمة الفرق</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>إجمالي فرق الكميات: <b>${AbotalalRepository.formatQty(audit.totalVarianceQty)}</b></div>
                <div class="grand">إجمالي قيمة الفروقات: ${formatEnglish(audit.totalVarianceValue)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = audit.notes
        )
        printHtml(context, "Audit_${audit.auditNumber}", html)
    }

    fun printExpensesReport(
        context: Context,
        settings: AppSettings,
        expenses: List<TreasuryVoucherEntity>
    ) {
        val rows = expenses.mapIndexed { idx, ex ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(ex.voucherNumber)}</td>
              <td>${escape(ex.voucherDate)}</td>
              <td>${escape(ex.category.ifBlank { "عام" })}</td>
              <td>${escape(ex.partyName)}</td>
              <td>${escape(ShareHelper.paymentLabel(ex.paymentMethod, ex.walletName, ex.walletNoticeNumber))}</td>
              <td>${formatEnglish(ex.amount)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")
        val total = expenses.sumOf { it.amount }
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "تقرير المصروفات التشغيلية",
            title = "سجل المصروفات",
            metaRows = """
                <div><b>تاريخ التقرير:</b> ${AbotalalRepository.todayFormatted()}</div>
                <div><b>عدد السندات:</b> ${NumberFormat.getIntegerInstance(Locale.US).format(expenses.size)}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>رقم السند</th><th>التاريخ</th><th>البند</th><th>المستفيد</th><th>الدفع</th><th>المبلغ</th></tr>",
            tableRows = rows,
            summaryHtml = "<div class='grand'>إجمالي المصروفات: ${formatEnglish(total)} ${escape(settings.currency)}</div>",
            notes = ""
        )
        printHtml(context, "Expenses_Report", html)
    }

    fun printProductsList(
        context: Context,
        settings: AppSettings,
        products: List<ProductEntity>
    ) {
        val rows = products.mapIndexed { idx, p ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(p.name)}</td>
              <td>${escape(p.barcode.ifBlank { "-" })}</td>
              <td>${escape(p.expiryDate.ifBlank { "-" })}</td>
              <td>${AbotalalRepository.formatQty(p.currentQuantity)} ${escape(p.unitName)}</td>
              <td>${formatEnglish(p.purchasePrice)}</td>
              <td>${formatEnglish(p.salePrice)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val totalStockValue = products.sumOf { it.currentQuantity * it.purchasePrice }
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "تقرير قائمة المنتجات والمخزون",
            title = "تقرير المنتجات",
            metaRows = """
                <div><b>تاريخ التقرير:</b> ${AbotalalRepository.todayFormatted()}</div>
                <div><b>عدد الأصناف:</b> ${NumberFormat.getIntegerInstance(Locale.US).format(products.size)}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>المنتج</th><th>الباركود</th><th>الصلاحية</th><th>الكمية</th><th>سعر الشراء</th><th>سعر البيع</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div class="grand">إجمالي قيمة المخزون (بالتكلفة): ${formatEnglish(totalStockValue)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = ""
        )
        printHtml(context, "Products_Report", html)
    }

    fun printFinancialSummary(
        context: Context,
        settings: AppSettings,
        salesTotal: Double,
        purchasesTotal: Double,
        expensesTotal: Double,
        cashBalance: Double,
        stockValue: Double
    ) {
        val netEstimate = salesTotal - purchasesTotal - expensesTotal
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "مركز التقارير المالية والمحاسبية",
            title = "التقرير المالي الشامل",
            metaRows = "<div><b>تاريخ الإصدار:</b> ${AbotalalRepository.todayFormatted()}</div>",
            tableHeader = "<tr><th>البند المالي</th><th>القيمة (${escape(settings.currency)})</th></tr>",
            tableRows = """
                <tr><td>إجمالي المبيعات المكتملة</td><td>${formatEnglish(salesTotal)}</td></tr>
                <tr><td>إجمالي المشتريات المكتملة</td><td>${formatEnglish(purchasesTotal)}</td></tr>
                <tr><td>إجمالي المصروفات التشغيلية</td><td>${formatEnglish(expensesTotal)}</td></tr>
                <tr><td>قيمة المخزون الحالي بالتكلفة</td><td>${formatEnglish(stockValue)}</td></tr>
                <tr><td>الرصيد النقدي الحالي بالصندوق</td><td>${formatEnglish(cashBalance)}</td></tr>
            """.trimIndent(),
            summaryHtml = "<div class='grand'>صافي التدفق التقديري: ${formatEnglish(netEstimate)} ${escape(settings.currency)}</div>",
            notes = "تم إنشاء هذا التقرير آلياً من نظام ABOTALAL SOFT المحاسبي"
        )
        printHtml(context, "Financial_Summary", html)
    }

    private fun buildCompanySub(settings: AppSettings): String = listOfNotNull(
        settings.phone.takeIf { it.isNotBlank() }?.let { "هاتف: $it" },
        settings.taxNumber.takeIf { it.isNotBlank() }?.let { "الرقم الضريبي: $it" }
    ).joinToString(" | ")

    private fun printHtml(context: Context, jobName: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                activeWebView = null
            }
        }
        activeWebView = webView
        webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
    }

    private fun buildDocumentHtml(
        companyName: String,
        companySub: String,
        title: String,
        metaRows: String,
        tableHeader: String,
        tableRows: String,
        summaryHtml: String,
        notes: String
    ): String = """
        <!DOCTYPE html>
        <html dir="rtl" lang="ar">
        <head>
        <meta charset="utf-8"/>
        <style>
          body { font-family: sans-serif; color: #0B224B; margin: 20px; }
          .header { background: linear-gradient(90deg, #003B9E, #0E74F4); color: white; padding: 16px; border-radius: 10px; display: flex; justify-content: space-between; align-items: center; }
          .brand { font-size: 20px; font-weight: bold; }
          .title { font-size: 22px; font-weight: bold; text-align: left; }
          .meta { margin: 14px 0; padding: 12px; background: #F3F7FF; border: 1px solid #BDD4F4; border-radius: 8px; display: grid; grid-template-columns: 1fr 1fr; gap: 6px; font-size: 13px; }
          table { width: 100%; border-collapse: collapse; margin-top: 12px; font-size: 12.5px; }
          th { background: #0047B3; color: white; padding: 8px; border: 1px solid #BDD4F4; }
          td { padding: 8px; border: 1px solid #D6E4F8; text-align: center; }
          tr:nth-child(even) { background: #F7FAFF; }
          .summary { margin-top: 16px; padding: 12px; background: #F3F7FF; border: 1px solid #BDD4F4; border-radius: 8px; text-align: left; font-size: 14px; line-height: 1.8; }
          .grand { background: #0047B3; color: white; padding: 8px 12px; border-radius: 6px; font-weight: bold; font-size: 16px; margin-top: 6px; display: inline-block; }
          .notes { margin-top: 12px; font-size: 12px; color: #4F658B; }
          .footer { margin-top: 24px; text-align: center; font-size: 11px; color: #7D8FA9; border-top: 2px solid #D9121F; padding-top: 8px; }
        </style>
        </head>
        <body>
          <div class="header">
            <div>
              <div class="brand">${escape(companyName)}</div>
              <div style="font-size:12px;">${escape(companySub)}</div>
            </div>
            <div class="title">$title</div>
          </div>
          <div class="meta">$metaRows</div>
          <table>
            <thead>$tableHeader</thead>
            <tbody>$tableRows</tbody>
          </table>
          <div class="summary">$summaryHtml</div>
          ${if (notes.isNotBlank()) "<div class='notes'><b>ملاحظات:</b> ${escape(notes)}</div>" else ""}
          <div class="footer">ABOTALAL SOFT .. م/ ابوطلال - نظام محاسبي متكامل</div>
        </body>
        </html>
    """.trimIndent()

    private fun statusLabel(status: String): String = when (status) {
        "COMPLETED" -> "مكتملة"
        "PENDING" -> "قيد المراجعة"
        else -> "ملغاة"
    }

    private fun escape(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
}
