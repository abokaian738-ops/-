package com.example

import com.example.data.local.*
import com.example.data.prefs.AppSettings
import com.example.data.repository.AbotalalRepository
import com.example.security.CryptoManager
import com.example.util.ExportImportHelper
import com.example.util.ShareHelper
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AccountingAndCryptoTest {

    @Test
    fun accountingFormatting_usesEnglishDigitsAndTwoDecimals() {
        assertEquals("2,750.00", AbotalalRepository.formatMoney(2750.0))
        assertEquals("0.00", AbotalalRepository.formatMoney(0.0))
        assertEquals("12.35", AbotalalRepository.formatMoney(12.345))
        assertEquals("24", AbotalalRepository.formatQty(24.0))
        assertEquals("2.50", AbotalalRepository.formatQty(2.5))
    }

    @Test
    fun backupEncryption_roundTripSucceeds() {
        val sampleJson = """{"company":"ABOTALAL SOFT","balance":21780.00}""".toByteArray(Charsets.UTF_8)
        val password = "StrongPass#2026"
        val encrypted = CryptoManager.encryptBackup(sampleJson, password)
        val decrypted = CryptoManager.decryptBackup(encrypted, password)
        assertArrayEquals(sampleJson, decrypted)
    }

    @Test
    fun pinHash_producesDeterministicDigest() {
        val h1 = CryptoManager.hashPin("1234")
        val h2 = CryptoManager.hashPin("1234")
        val h3 = CryptoManager.hashPin("5678")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }

    @Test
    fun expiryDateCalculation_worksAccurately() {
        assertNull(AbotalalRepository.daysUntilExpiry(""))
        val fmt = SimpleDateFormat("yyyy/MM/dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 10)
        val in10Days = fmt.format(cal.time)
        val days = AbotalalRepository.daysUntilExpiry(in10Days)
        assertTrue(days != null && days in 9L..10L)

        cal.add(Calendar.DAY_OF_YEAR, -20)
        val past10Days = fmt.format(cal.time)
        val pastDays = AbotalalRepository.daysUntilExpiry(past10Days)
        assertTrue(pastDays != null && pastDays < 0L)
    }

    @Test
    fun shareHelper_formatsPaymentAndLaundryInvoice() {
        assertEquals("نقدي", ShareHelper.paymentLabel("CASH", "", ""))
        assertEquals("آجل", ShareHelper.paymentLabel("CREDIT", "", ""))
        assertEquals("محفظة جيب - إشعار: 998877", ShareHelper.paymentLabel("WALLET", "محفظة جيب", "998877"))

        val msg = ShareHelper.formatLaundryInvoiceMessage(
            AppSettings(companyName = "ABOTALAL SOFT", currency = "ريال"),
            LaundryInvoiceEntity(
                invoiceNumber = "L-00001",
                customerName = "أحمد علي",
                roomNumber = "204",
                invoiceDate = "2026/12/06",
                status = "READY",
                totalAmount = 15.0
            ),
            listOf(
                LaundryItemEntity(
                    laundryInvoiceId = 1,
                    garmentName = "ثوب",
                    serviceType = "WASH_AND_IRON",
                    quantity = 3.0,
                    unitPrice = 5.0,
                    lineTotal = 15.0
                )
            )
        )
        assertTrue(msg.contains("L-00001"))
        assertTrue(msg.contains("204"))
        assertTrue(msg.contains("15.00"))
    }

    @Test
    fun cardImportParser_extractsAndDeduplicatesTokensCleanly() {
        val raw = """
            رقم الكرت,ملاحظات
            8844112200;8844112201
            8844112202
            8844112200
            99110022
        """.trimIndent()
        val parsed = ExportImportHelper.parseCardTokensFromText(raw)
        assertEquals(listOf("8844112200", "8844112201", "8844112202", "99110022"), parsed)
    }

    @Test
    fun productsExport_formatsCsvAndTextWithExpiryAndCategory() {
        val items = listOf(
            ProductEntity(
                id = 1L,
                name = "شاي أبو جبل",
                barcode = "6281001",
                categoryName = "مشروبات",
                unitName = "علبة",
                purchasePrice = 10.0,
                salePrice = 15.0,
                wholesalePrice = 13.0,
                currentQuantity = 12.0,
                minStock = 3.0,
                expiryDate = "2027/05/01"
            )
        )
        val csv = ExportImportHelper.productsToCsv(items, "ريال")
        assertTrue(csv.contains("شاي أبو جبل"))
        assertTrue(csv.contains("2027/05/01"))

        val txt = ExportImportHelper.productsToFormattedText(items, "ABOTALAL SOFT", "ريال")
        assertTrue(txt.contains("ABOTALAL SOFT"))
        assertTrue(txt.contains("شاي أبو جبل"))
        assertTrue(txt.contains("2027/05/01"))
    }

    @Test
    fun computeCustomerDebts_aggregatesCreditInvoicesAndPaymentsAccurately() {
        val customers = listOf(
            CustomerEntity(id = 1L, name = "خالد محمد", phone = "777123456", roomNumber = "101")
        )
        val sales = listOf(
            SaleInvoiceEntity(
                id = 10L, invoiceNumber = "S-00001", customerId = 1L, customerName = "خالد محمد",
                invoiceDate = "2026/12/01", paymentMethod = "CREDIT", totalAmount = 100.0, status = "COMPLETED"
            )
        )
        val laundry = listOf(
            LaundryInvoiceEntity(
                id = 20L, invoiceNumber = "L-00001", customerId = 1L, customerName = "خالد محمد",
                invoiceDate = "2026/12/02", paymentMethod = "CREDIT", totalAmount = 30.0
            )
        )
        val cardSales = listOf(
            NetworkCardSaleEntity(
                id = 30L, invoiceNumber = "NC-00001", cardId = 1L, cardNumber = "778899",
                categoryId = 1L, categoryName = "100 ريال",
                purchasePrice = 8.0, salePrice = 10.0, customerId = 1L, customerName = "خالد محمد",
                paymentMethod = "CREDIT", saleDate = "2026/12/03"
            )
        )
        val returns = listOf(
            ReturnInvoiceEntity(
                id = 40L, returnNumber = "SR-00001", returnType = "SALE_RETURN", partyId = 1L,
                partyName = "خالد محمد", returnDate = "2026/12/04", refundMethod = "CREDIT_ADJUST", totalAmount = 20.0
            )
        )
        val vouchers = listOf(
            TreasuryVoucherEntity(
                id = 50L, voucherNumber = "RC-00001", type = "DEBT_PAYMENT", amount = 50.0,
                voucherDate = "2026/12/05", partyType = "CUSTOMER", partyId = 1L, partyName = "خالد محمد"
            )
        )

        val summary = AbotalalRepository.computeCustomerDebts(customers, sales, laundry, cardSales, returns, vouchers)
        assertEquals(1, summary.size)
        val c = summary.first()
        assertEquals(140.0, c.totalDebit, 0.001)
        assertEquals(70.0, c.totalPaid, 0.001)
        assertEquals(70.0, c.remainingDebt, 0.001)
    }

    @Test
    fun zxingWriter_encodesCode128AndQrCodeMatrices() {
        val code128 = MultiFormatWriter().encode("NET-99887766", BarcodeFormat.CODE_128, 300, 100)
        assertTrue(code128.width >= 300 && code128.height >= 100)

        val qr = MultiFormatWriter().encode("NET-99887766", BarcodeFormat.QR_CODE, 200, 200)
        assertEquals(200, qr.width)
        assertEquals(200, qr.height)
    }

    @Test
    fun fixedAsset_computesBookValueAndClampsAtZero() {
        val asset = FixedAssetEntity(
            id = 1L,
            assetCode = "AST-00001",
            name = "سيارة توصيل",
            purchaseDate = "2026/01/01",
            purchaseCost = 15000.0,
            accumulatedDepreciation = 3500.0
        )
        assertEquals(11500.0, asset.bookValue, 0.001)

        val fullyDepreciated = asset.copy(accumulatedDepreciation = 20000.0)
        assertEquals(0.0, fullyDepreciated.bookValue, 0.001)
    }

    @Test
    fun backupPayloadV4_roundTripIncludesUsersAndFixedAssets() {
        val json = Json { ignoreUnknownKeys = true }
        val user = AppUserEntity(
            id = 2L,
            fullName = "سالم المحاسب",
            username = "salem",
            role = "ACCOUNTANT",
            pinHash = CryptoManager.hashPin("4321"),
            permVouchers = true,
            permExpensesAndAssets = true,
            permSettingsAndUsers = false
        )
        val asset = FixedAssetEntity(
            id = 5L,
            assetCode = "AST-00005",
            name = "جهاز نقاط بيع",
            purchaseDate = "2026/12/01",
            purchaseCost = 2500.0,
            accumulatedDepreciation = 250.0
        )
        val payload = BackupPayload(
            version = 4,
            appUsers = listOf(user),
            fixedAssets = listOf(asset)
        )
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<BackupPayload>(encoded)

        assertEquals(4, decoded.version)
        assertEquals(1, decoded.appUsers.size)
        assertEquals("salem", decoded.appUsers.first().username)
        assertTrue(decoded.appUsers.first().permVouchers)
        assertFalse(decoded.appUsers.first().permSettingsAndUsers)
        assertEquals(1, decoded.fixedAssets.size)
        assertEquals(2250.0, decoded.fixedAssets.first().bookValue, 0.001)
    }
}
