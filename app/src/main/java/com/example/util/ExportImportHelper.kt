package com.example.util

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.data.local.DailyClosingEntity
import com.example.data.local.ProductEntity
import com.example.data.repository.AbotalalRepository
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream

object ExportImportHelper {

    fun parseCardTokensFromText(rawText: String): List<String> {
        if (rawText.isBlank()) return emptyList()
        val headerNoise = setOf(
            "card", "cards", "card number", "card_number", "code", "codes", "pin", "pins",
            "voucher", "vouchers", "number", "serial", "serial number", "username", "password",
            "notes", "note", "category", "price",
            "كرت", "الكرت", "رقم", "الرقم", "رقم الكرت", "الكود", "الرمز", "الرقم السري",
            "ملاحظات", "ملاحظة", "الفئة", "السعر", "التسلسل"
        )
        val result = linkedSetOf<String>()
        rawText.lines().forEach { line ->
            val trimmedLine = line.trim()
            if (trimmedLine.isBlank()) return@forEach
            val parts = trimmedLine.split(',', ';', '\t', '|')
            parts.forEach { part ->
                val token = part.trim().trim('"', '\'')
                if (token.length >= 3 && !headerNoise.contains(token.lowercase(Locale.US))) {
                    result.add(token)
                }
            }
        }
        return result.toList()
    }

    fun parseCardTokensFromCsv(stream: InputStream): List<String> {
        val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseCardTokensFromText(text)
    }

    fun parseCardTokensFromXlsx(stream: InputStream): List<String> {
        val sharedStrings = mutableListOf<String>()
        val worksheetXmls = mutableListOf<String>()

        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.lowercase(Locale.US)
                    if (name == "xl/sharedstrings.xml") {
                        val bytes = zis.readBytes()
                        parseSharedStringsXml(bytes.inputStream(), sharedStrings)
                    } else if (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml")) {
                        worksheetXmls.add(zis.readBytes().toString(Charsets.UTF_8))
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val extractedLines = mutableListOf<String>()
        worksheetXmls.forEach { xmlStr ->
            parseWorksheetXml(xmlStr.byteInputStream(Charsets.UTF_8), sharedStrings, extractedLines)
        }
        return parseCardTokensFromText(extractedLines.joinToString("\n"))
    }

    private fun parseSharedStringsXml(stream: InputStream, out: MutableList<String>) {
        runCatching {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(stream, "UTF-8")
            var event = parser.eventType
            var insideSi = false
            val currentText = StringBuilder()
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "si") {
                            insideSi = true
                            currentText.clear()
                        } else if (insideSi && parser.name == "t") {
                            currentText.append(parser.nextText())
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "si") {
                            out.add(currentText.toString())
                            insideSi = false
                        }
                    }
                }
                event = parser.next()
            }
        }
    }

    private fun parseWorksheetXml(
        stream: InputStream,
        sharedStrings: List<String>,
        out: MutableList<String>
    ) {
        runCatching {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(stream, "UTF-8")
            var event = parser.eventType
            var cellType = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "c" -> cellType = parser.getAttributeValue(null, "t") ?: ""
                            "v" -> {
                                val raw = parser.nextText().trim()
                                val resolved = if (cellType == "s") {
                                    val idx = raw.toIntOrNull()
                                    if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                                } else {
                                    raw
                                }
                                if (resolved.isNotBlank()) out.add(resolved)
                            }
                            "t" -> {
                                val inline = parser.nextText().trim()
                                if (inline.isNotBlank()) out.add(inline)
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "c") cellType = ""
                    }
                }
                event = parser.next()
            }
        }
    }

    fun parseCardTokensFromPdf(context: Context, stream: InputStream): List<String> {
        runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
        return PDDocument.load(stream).use { doc ->
            val stripper = PDFTextStripper()
            val text = stripper.getText(doc)
            parseCardTokensFromText(text)
        }
    }

    fun importCardNumbersFromUri(context: Context, uri: Uri, forcedType: String = "AUTO"): List<String> {
        val displayName = uri.lastPathSegment?.lowercase(Locale.US).orEmpty()
        val mime = context.contentResolver.getType(uri)?.lowercase(Locale.US).orEmpty()
        val effectiveType = when {
            forcedType != "AUTO" -> forcedType
            displayName.endsWith(".pdf") || mime.contains("pdf") -> "PDF"
            displayName.endsWith(".xlsx") || mime.contains("spreadsheetml") -> "XLSX"
            displayName.endsWith(".csv") || displayName.endsWith(".xls") || mime.contains("csv") || mime.contains("excel") -> "CSV"
            else -> "TXT"
        }

        return context.contentResolver.openInputStream(uri)?.use { stream ->
            when (effectiveType) {
                "PDF" -> parseCardTokensFromPdf(context, stream)
                "XLSX" -> parseCardTokensFromXlsx(stream)
                "CSV" -> {
                    // Try detecting ZIP magic bytes for .xlsx even if opened via CSV/Excel picker
                    val bytes = stream.readBytes()
                    if (bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                        parseCardTokensFromXlsx(bytes.inputStream())
                    } else {
                        parseCardTokensFromCsv(bytes.inputStream())
                    }
                }
                else -> parseCardTokensFromText(stream.bufferedReader(Charsets.UTF_8).readText())
            }
        } ?: emptyList()
    }

    // --- Products Export (CSV Excel + Formatted Text) ---
    fun productsToCsv(products: List<ProductEntity>, currency: String): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Arabic Excel compatibility
        sb.appendLine("#,اسم المنتج,الباركود,التصنيف,الوحدة,الكمية الحالية,الحد الأدنى,سعر الشراء ($currency),سعر البيع ($currency),سعر الجملة ($currency),تاريخ الإضافة,تاريخ انتهاء الصلاحية,الملاحظات")
        products.forEachIndexed { idx, p ->
            val addedDate = sdf.format(Date(p.createdAt))
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    csvEscape(p.name),
                    csvEscape(p.barcode),
                    csvEscape(p.categoryName.ifBlank { "عام" }),
                    csvEscape(p.unitName.ifBlank { "حبة" }),
                    AbotalalRepository.round2(p.currentQuantity).toString(),
                    AbotalalRepository.round2(p.minStock).toString(),
                    AbotalalRepository.round2(p.purchasePrice).toString(),
                    AbotalalRepository.round2(p.salePrice).toString(),
                    AbotalalRepository.round2(p.wholesalePrice).toString(),
                    csvEscape(addedDate),
                    csvEscape(p.expiryDate.ifBlank { "-" }),
                    csvEscape(p.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun productsToFormattedText(products: List<ProductEntity>, companyName: String, currency: String): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        val nowStr = sdf.format(Date())
        val sb = StringBuilder()
        sb.appendLine("================================================================")
        sb.appendLine("   $companyName - كشف وبيان المنتجات الفخم")
        sb.appendLine("   تاريخ التصدير: $nowStr")
        sb.appendLine("   إجمالي الأصناف: ${products.size} | إجمالي قيمة المخزون: ${AbotalalRepository.formatMoney(products.sumOf { it.currentQuantity * it.purchasePrice })} $currency")
        sb.appendLine("================================================================")
        sb.appendLine()
        products.forEachIndexed { idx, p ->
            val addedDate = sdf.format(Date(p.createdAt))
            val expiryInfo = if (p.expiryDate.isBlank()) "غير محدد" else p.expiryDate
            sb.appendLine("(${idx + 1}) ${p.name}")
            sb.appendLine("    النوع / التصنيف : ${p.categoryName.ifBlank { "عام" }} | الوحدة: ${p.unitName.ifBlank { "حبة" }} | الباركود: ${p.barcode.ifBlank { "-" }}")
            sb.appendLine("    الكمية المتوفرة : ${AbotalalRepository.formatQty(p.currentQuantity)} (الحد الأدنى: ${AbotalalRepository.formatQty(p.minStock)})")
            sb.appendLine("    الأسعار         : شراء ${AbotalalRepository.formatMoney(p.purchasePrice)} | بيع ${AbotalalRepository.formatMoney(p.salePrice)} | جملة ${AbotalalRepository.formatMoney(p.wholesalePrice)} $currency")
            sb.appendLine("    تاريخ الإضافة   : $addedDate | تاريخ الصلاحية: $expiryInfo")
            if (p.notes.isNotBlank()) sb.appendLine("    ملاحظات         : ${p.notes}")
            sb.appendLine("----------------------------------------------------------------")
        }
        sb.appendLine("نهاية التقرير - ABOTALAL SOFT")
        return sb.toString()
    }

    // --- Generic Table & Daily Closing Exports ---
    fun reportTableToCsv(
        title: String,
        headers: List<String>,
        rows: List<List<String>>,
        totalsRow: List<String>? = null
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine(csvEscape(title))
        sb.appendLine(headers.joinToString(",") { csvEscape(it) })
        rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { csvEscape(it) })
        }
        if (totalsRow != null) {
            sb.appendLine(totalsRow.joinToString(",") { csvEscape(it) })
        }
        return sb.toString()
    }

    fun reportTableToFormattedText(
        companyName: String,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        totalsRow: List<String>? = null
    ): String {
        val sb = StringBuilder()
        sb.appendLine("================================================================")
        sb.appendLine("   $companyName")
        sb.appendLine("   $title")
        if (subtitle.isNotBlank()) sb.appendLine("   $subtitle")
        sb.appendLine("   تاريخ الإصدار: ${SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date())}")
        sb.appendLine("================================================================")
        sb.appendLine(headers.joinToString(" | "))
        sb.appendLine("----------------------------------------------------------------")
        rows.forEachIndexed { idx, row ->
            sb.appendLine("${idx + 1}. ${row.joinToString(" | ")}")
        }
        if (totalsRow != null) {
            sb.appendLine("================================================================")
            sb.appendLine("الإجمالي: ${totalsRow.joinToString(" | ")}")
        }
        sb.appendLine("================================================================")
        return sb.toString()
    }

    fun dailyClosingToText(closing: DailyClosingEntity, companyName: String, currency: String): String {
        val sb = StringBuilder()
        sb.appendLine("================================================================")
        sb.appendLine("   $companyName - تقرير الإغلاق اليومي المستقل")
        sb.appendLine("   رقم الإغلاق : ${closing.closingNumber}")
        sb.appendLine("   التاريخ     : ${closing.closingDate}   الوقت: ${closing.closingTime}")
        sb.appendLine("================================================================")
        sb.appendLine("1. مبيعات المنتجات (${closing.salesCount} فاتورة) : ${AbotalalRepository.formatMoney(closing.salesTotal)} $currency | الربح: ${AbotalalRepository.formatMoney(closing.salesProfit)} $currency")
        sb.appendLine("2. قسم المغسلة (${closing.laundryCount} فاتورة)     : ${AbotalalRepository.formatMoney(closing.laundryTotal)} $currency")
        sb.appendLine("3. كروت الشبكات (${closing.cardsCount} كرت)       : ${AbotalalRepository.formatMoney(closing.cardsTotal)} $currency | الربح: ${AbotalalRepository.formatMoney(closing.cardsProfit)} $currency")
        sb.appendLine("4. المرتجعات والمصروفات                      : مرتجعات ${AbotalalRepository.formatMoney(closing.returnsTotal)} | مصروفات ${AbotalalRepository.formatMoney(closing.expensesTotal)} $currency")
        sb.appendLine("----------------------------------------------------------------")
        sb.appendLine("إجمالي الإيرادات الصافية : ${AbotalalRepository.formatMoney(closing.grandTotalRevenue)} $currency")
        sb.appendLine("صافي الربح النهائي       : ${AbotalalRepository.formatMoney(closing.netProfit)} $currency")
        sb.appendLine("رصيد الصندوق (النقدية)   : ${AbotalalRepository.formatMoney(closing.cashInHand)} $currency")
        if (closing.notes.isNotBlank()) sb.appendLine("ملاحظات: ${closing.notes}")
        sb.appendLine("================================================================")
        return sb.toString()
    }

    fun writeUriText(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use {
            it.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("تعذر فتح مسار الحفظ")
    }

    fun saveReportLocally(context: Context, fileName: String, content: String): File {
        val dir = File(context.filesDir, "abotalal_reports").apply { if (!exists()) mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }
}
