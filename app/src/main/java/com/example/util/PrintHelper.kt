package com.example.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.*
import com.example.data.prefs.AppSettings
import com.example.data.repository.AbotalalRepository
import com.example.data.repository.CustomerDebtSummary
import com.google.zxing.BarcodeFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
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
        val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.US)
        val rows = products.mapIndexed { idx, p ->
            val addedDate = sdf.format(Date(p.createdAt))
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(p.name)}</td>
              <td>${escape(p.categoryName.ifBlank { "عام" })}</td>
              <td>${escape(p.unitName.ifBlank { "حبة" })}</td>
              <td>${escape(addedDate)}</td>
              <td>${escape(p.expiryDate.ifBlank { "-" })}</td>
              <td>${AbotalalRepository.formatQty(p.currentQuantity)}</td>
              <td>${formatEnglish(p.purchasePrice)}</td>
              <td>${formatEnglish(p.salePrice)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val totalStockValue = products.sumOf { it.currentQuantity * it.purchasePrice }
        val totalRetailValue = products.sumOf { it.currentQuantity * it.salePrice }
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "كشف المنتجات الفخم الشامل والمخزون",
            title = "تقرير المنتجات",
            metaRows = """
                <div><b>تاريخ التقرير:</b> ${AbotalalRepository.todayFormatted()}</div>
                <div><b>عدد الأصناف:</b> ${NumberFormat.getIntegerInstance(Locale.US).format(products.size)}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>اسم المنتج</th><th>النوع</th><th>الوحدة</th><th>تاريخ الإضافة</th><th>الصلاحية</th><th>الكمية</th><th>الشراء</th><th>البيع</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>إجمالي قيمة المخزون بالتكلفة: <b>${formatEnglish(totalStockValue)} ${escape(settings.currency)}</b></div>
                <div class="grand">إجمالي القيمة البيعية المتوقعة: ${formatEnglish(totalRetailValue)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = "تم إصدار كشف المنتجات الكامل من نظام ABOTALAL SOFT"
        )
        printHtml(context, "Products_Report", html)
    }

    fun printNetworkCardSaleReceipt(
        context: Context,
        settings: AppSettings,
        sale: NetworkCardSaleEntity
    ) {
        val barcodeDataUrl = BarcodeGenerator.toBase64PngDataUrl(sale.cardNumber, BarcodeFormat.CODE_128, 480, 110)
        val qrDataUrl = BarcodeGenerator.toBase64PngDataUrl(sale.cardNumber, BarcodeFormat.QR_CODE, 220, 220)
        val payInfo = ShareHelper.paymentLabel(sale.paymentMethod, sale.walletName, sale.walletNoticeNumber)
        val extra = """
            <div style="text-align:center;margin:18px 0;padding:14px;border:2px dashed #0047B3;border-radius:10px;background:#F7FAFF;">
              <div style="font-size:13px;color:#4F658B;margin-bottom:6px;">رقم كرت الشبكة</div>
              <div style="font-size:24px;font-weight:bold;letter-spacing:2px;color:#0B224B;margin-bottom:10px;">${escape(sale.cardNumber)}</div>
              ${if (barcodeDataUrl.isNotBlank()) "<img src='$barcodeDataUrl' style='max-width:90%;height:75px;margin:4px auto;display:block;'/><br/>" else ""}
              ${if (qrDataUrl.isNotBlank()) "<img src='$qrDataUrl' style='width:120px;height:120px;margin:4px auto;display:block;'/>" else ""}
              <div style="font-size:11px;color:#6E82A6;margin-top:4px;">امسح الباركود بكاميرا الهاتف للتعبئة السريعة</div>
            </div>
        """.trimIndent()

        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "قسم كروت الشبكات - إيصال بيع كرت",
            title = "فاتورة كرت شبكة",
            metaRows = """
                <div><b>رقم الفاتورة:</b> ${escape(sale.invoiceNumber)}</div>
                <div><b>التاريخ:</b> ${escape(sale.saleDate)}</div>
                <div><b>الفئة:</b> ${escape(sale.categoryName)}</div>
                <div><b>العميل:</b> ${escape(sale.customerName)}</div>
                <div><b>طريقة الدفع:</b> ${escape(payInfo)}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>الفئة</th><th>رقم الكرت</th><th>السعر (${escape(settings.currency)})</th></tr>",
            tableRows = "<tr><td>${escape(sale.categoryName)}</td><td><b>${escape(sale.cardNumber)}</b></td><td>${formatEnglish(sale.salePrice)}</td></tr>",
            summaryHtml = "<div class='grand'>الإجمالي المدفوع: ${formatEnglish(sale.salePrice)} ${escape(settings.currency)}</div>$extra",
            notes = sale.notes
        )
        printHtml(context, "NetworkCard_${sale.invoiceNumber}", html)
    }

    fun printNetworkCardsReport(
        context: Context,
        settings: AppSettings,
        sales: List<NetworkCardSaleEntity>,
        availableCount: Int
    ) {
        val rows = sales.mapIndexed { idx, s ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(s.invoiceNumber)}</td>
              <td>${escape(s.categoryName)}</td>
              <td>${escape(s.cardNumber)}</td>
              <td>${escape(s.customerName)}</td>
              <td>${escape(s.saleDate)}</td>
              <td>${formatEnglish(s.salePrice)}</td>
              <td>${formatEnglish(s.profit)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")
        val totalSales = sales.sumOf { it.salePrice }
        val totalProfit = sales.sumOf { it.profit }
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "التقرير المستقل لقسم كروت الشبكات",
            title = "تقرير كروت الشبكات",
            metaRows = """
                <div><b>تاريخ التقرير:</b> ${AbotalalRepository.todayFormatted()}</div>
                <div><b>الكروت المتوفرة حالياً:</b> $availableCount كرت</div>
                <div><b>عدد الكروت المباعة:</b> ${sales.size} كرت</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>الفاتورة</th><th>الفئة</th><th>رقم الكرت</th><th>العميل</th><th>التاريخ</th><th>البيع</th><th>الربح</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>إجمالي مبيعات الكروت: <b>${formatEnglish(totalSales)} ${escape(settings.currency)}</b></div>
                <div class="grand">صافي ربح الكروت: ${formatEnglish(totalProfit)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = ""
        )
        printHtml(context, "NetworkCards_Report", html)
    }

    fun printReturnInvoice(
        context: Context,
        settings: AppSettings,
        returnInv: ReturnInvoiceEntity,
        items: List<ReturnItemEntity>
    ) {
        val typeTitle = if (returnInv.returnType == "SALE_RETURN") "فاتورة مرتجع مبيعات" else "فاتورة مرتجع مشتريات"
        val partyTitle = if (returnInv.returnType == "SALE_RETURN") "العميل" else "المورد"
        val refundLabel = when (returnInv.refundMethod) {
            "CREDIT_ADJUST" -> "خصم/تسوية من الحساب الآجل"
            "WALLET" -> "${returnInv.walletName} (${returnInv.walletNoticeNumber})"
            else -> "نقدي"
        }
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
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "قسم المرتجعات والمردودات",
            title = typeTitle,
            metaRows = """
                <div><b>رقم المرتجع:</b> ${escape(returnInv.returnNumber)}</div>
                <div><b>التاريخ:</b> ${escape(returnInv.returnDate)}</div>
                <div><b>$partyTitle:</b> ${escape(returnInv.partyName)}</div>
                <div><b>المرجع:</b> ${escape(returnInv.originalInvoiceNumber.ifBlank { "-" })}</div>
                <div><b>طريقة التسوية:</b> ${escape(refundLabel)}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>الصنف</th><th>الكمية المرتجعة</th><th>السعر</th><th>الإجمالي</th></tr>",
            tableRows = rows,
            summaryHtml = "<div class='grand'>إجمالي قيمة المرتجع: ${formatEnglish(returnInv.totalAmount)} ${escape(settings.currency)}</div>",
            notes = returnInv.notes
        )
        printHtml(context, "Return_${returnInv.returnNumber}", html)
    }

    fun printCustomerDebtStatement(
        context: Context,
        settings: AppSettings,
        debt: CustomerDebtSummary
    ) {
        val rows = debt.lines.mapIndexed { idx, line ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(line.date)}</td>
              <td>${escape(line.refNumber)}</td>
              <td>${escape(line.description)}</td>
              <td>${formatEnglish(line.debit)}</td>
              <td>${formatEnglish(line.credit)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "كشف حساب ومديونية عميل",
            title = "كشف ذمة عميل",
            metaRows = """
                <div><b>اسم العميل:</b> ${escape(debt.customerName)}</div>
                <div><b>الهاتف:</b> ${escape(debt.phone.ifBlank { "-" })}</div>
                ${if (debt.roomNumber.isNotBlank()) "<div><b>رقم الغرفة:</b> ${escape(debt.roomNumber)}</div>" else ""}
                <div><b>تاريخ الكشف:</b> ${AbotalalRepository.todayFormatted()}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>التاريخ</th><th>المرجع</th><th>البيان</th><th>عليه (مدين)</th><th>له (سداد)</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>إجمالي الفواتير الآجلة: <b>${formatEnglish(debt.totalDebit)} ${escape(settings.currency)}</b></div>
                <div>إجمالي المدفوع والمرتجع: <b>${formatEnglish(debt.totalPaid)} ${escape(settings.currency)}</b></div>
                <div class="grand">الرصيد المتبقي (الدين): ${formatEnglish(debt.remainingDebt)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = "يرجى مراجعة الحساب وسداد المبلغ المتبقي"
        )
        printHtml(context, "Debt_${debt.customerName}", html)
    }

    fun printDailyClosingReport(
        context: Context,
        settings: AppSettings,
        closing: DailyClosingEntity
    ) {
        val rows = """
            <tr><td>1</td><td>مبيعات المنتجات الرئيسية</td><td>${closing.salesCount} فاتورة</td><td>${formatEnglish(closing.salesTotal)}</td><td>${formatEnglish(closing.salesProfit)}</td></tr>
            <tr><td>2</td><td>قسم المغسلة (خدمات الغسيل والكوي)</td><td>${closing.laundryCount} فاتورة</td><td>${formatEnglish(closing.laundryTotal)}</td><td>${formatEnglish(closing.laundryTotal)}</td></tr>
            <tr><td>3</td><td>قسم كروت الشبكات</td><td>${closing.cardsCount} كرت</td><td>${formatEnglish(closing.cardsTotal)}</td><td>${formatEnglish(closing.cardsProfit)}</td></tr>
            <tr><td>4</td><td>مرتجعات المبيعات (-)</td><td>-</td><td>-${formatEnglish(closing.returnsTotal)}</td><td>-${formatEnglish(closing.returnsTotal)}</td></tr>
            <tr><td>5</td><td>المصروفات التشغيلية (-)</td><td>-</td><td>-</td><td>-${formatEnglish(closing.expensesTotal)}</td></tr>
        """.trimIndent()
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "تقرير الإغلاق اليومي الشامل",
            title = "إغلاق يومي ${escape(closing.closingNumber)}",
            metaRows = """
                <div><b>رقم الإغلاق:</b> ${escape(closing.closingNumber)}</div>
                <div><b>تاريخ الإغلاق:</b> ${escape(closing.closingDate)}</div>
                <div><b>وقت الإغلاق:</b> ${escape(closing.closingTime)}</div>
                <div><b>نوع الإغلاق:</b> ${if (closing.resetCountersApplied) "مع تصفير العداد اليومي" else "مستمر تراكمي"}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>القسم</th><th>العدد</th><th>الإيراد</th><th>الربح/الأثر</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>إجمالي الإيرادات الصافية: <b>${formatEnglish(closing.grandTotalRevenue)} ${escape(settings.currency)}</b></div>
                <div>الرصيد النقدي بالصندوق: <b>${formatEnglish(closing.cashInHand)} ${escape(settings.currency)}</b></div>
                <div class="grand">صافي الربح النهائي: ${formatEnglish(closing.netProfit)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = closing.notes
        )
        printHtml(context, "DailyClosing_${closing.closingNumber}", html)
    }

    fun printCustomReportTable(
        context: Context,
        settings: AppSettings,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        summaryHtml: String
    ) {
        val headerHtml = "<tr>" + headers.joinToString("") { "<th>${escape(it)}</th>" } + "</tr>"
        val bodyHtml = rows.joinToString("\n") { row ->
            "<tr>" + row.joinToString("") { "<td>${escape(it)}</td>" } + "</tr>"
        }
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = subtitle,
            title = title,
            metaRows = "<div><b>تاريخ الإصدار:</b> ${AbotalalRepository.todayFormatted()}</div><div><b>عدد السجلات:</b> ${rows.size}</div>",
            tableHeader = headerHtml,
            tableRows = bodyHtml,
            summaryHtml = summaryHtml,
            notes = "تقرير احترافي صادر عن نظام ABOTALAL SOFT"
        )
        printHtml(context, "Report_${System.currentTimeMillis() % 10000}", html)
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

    fun printTreasuryVoucher(
        context: Context,
        settings: AppSettings,
        voucher: TreasuryVoucherEntity
    ) {
        val title = when (voucher.type) {
            "RECEIPT" -> "سند قبض مالي"
            "DEBT_PAYMENT" -> "سند سداد ذمة عميل"
            "PAYMENT" -> "سند صرف مالي"
            else -> "سند مصروف تشغيلي"
        }
        val partyTitle = when (voucher.partyType) {
            "CUSTOMER" -> "العميل"
            "SUPPLIER" -> "المورد"
            else -> "الجهة / المستفيد"
        }
        val payInfo = ShareHelper.paymentLabel(voucher.paymentMethod, voucher.walletName, voucher.walletNoticeNumber)
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = buildCompanySub(settings),
            title = title,
            metaRows = """
                <div><b>رقم السند:</b> ${escape(voucher.voucherNumber)}</div>
                <div><b>التاريخ:</b> ${escape(voucher.voucherDate)}</div>
                <div><b>$partyTitle:</b> ${escape(voucher.partyName)}</div>
                <div><b>طريقة الدفع:</b> ${escape(payInfo)}</div>
                ${if (voucher.referenceNumber.isNotBlank()) "<div><b>مرجع:</b> ${escape(voucher.referenceNumber)}</div>" else ""}
            """.trimIndent(),
            tableHeader = "<tr><th>البيان / البند</th><th>الجهة</th><th>الطريقة</th><th>المبلغ (${escape(settings.currency)})</th></tr>",
            tableRows = """
                <tr>
                  <td>${escape(voucher.category.ifBlank { title })}</td>
                  <td>${escape(voucher.partyName)}</td>
                  <td>${escape(payInfo)}</td>
                  <td><b>${formatEnglish(voucher.amount)}</b></td>
                </tr>
            """.trimIndent(),
            summaryHtml = "<div class='grand'>إجمالي مبلغ السند: ${formatEnglish(voucher.amount)} ${escape(settings.currency)}</div>",
            notes = voucher.notes
        )
        printHtml(context, "Voucher_${voucher.voucherNumber}", html)
    }

    fun printAssetsReport(
        context: Context,
        settings: AppSettings,
        assets: List<FixedAssetEntity>
    ) {
        val rows = assets.mapIndexed { idx, a ->
            val st = when (a.status) {
                "MAINTENANCE" -> "تحت الصيانة"
                "DISPOSED" -> "مستبعد"
                else -> "نشط"
            }
            """
            <tr>
              <td>${idx + 1}</td>
              <td>${escape(a.assetCode)}</td>
              <td>${escape(a.name)}</td>
              <td>${escape(a.category)}</td>
              <td>${escape(a.purchaseDate)}</td>
              <td>${formatEnglish(a.purchaseCost)}</td>
              <td>${formatEnglish(a.accumulatedDepreciation)}</td>
              <td><b>${formatEnglish(a.bookValue)}</b></td>
              <td>$st</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")
        val totalCost = assets.sumOf { it.purchaseCost }
        val totalDep = assets.sumOf { it.accumulatedDepreciation }
        val totalBook = assets.sumOf { it.bookValue }
        val html = buildDocumentHtml(
            companyName = settings.companyName,
            companySub = "سجل الأصول الثابتة والإهلاكات",
            title = "تقرير سجل الأصول الثابتة",
            metaRows = """
                <div><b>تاريخ التقرير:</b> ${AbotalalRepository.todayFormatted()}</div>
                <div><b>عدد الأصول:</b> ${assets.size}</div>
            """.trimIndent(),
            tableHeader = "<tr><th>م</th><th>الرمز</th><th>اسم الأصل</th><th>الفئة</th><th>تاريخ الشراء</th><th>التكلفة</th><th>مجمع الإهلاك</th><th>القيمة الدفترية</th><th>الحالة</th></tr>",
            tableRows = rows,
            summaryHtml = """
                <div>إجمالي تكلفة الأصول: <b>${formatEnglish(totalCost)} ${escape(settings.currency)}</b></div>
                <div>إجمالي مجمع الإهلاك: <b>${formatEnglish(totalDep)} ${escape(settings.currency)}</b></div>
                <div class='grand'>صافي القيمة الدفترية للأصول: ${formatEnglish(totalBook)} ${escape(settings.currency)}</div>
            """.trimIndent(),
            notes = "سجل معتمد من نظام ABOTALAL SOFT"
        )
        printHtml(context, "Assets_Register", html)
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
          @font-face { font-family: 'CairoApp'; src: url('file:///android_res/font/cairo_bold.ttf'); }
          body { font-family: 'CairoApp', sans-serif; color: #0B224B; margin: 20px; }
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
