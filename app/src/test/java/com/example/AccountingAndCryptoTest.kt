package com.example

import com.example.data.local.LaundryInvoiceEntity
import com.example.data.local.LaundryItemEntity
import com.example.data.prefs.AppSettings
import com.example.data.repository.AbotalalRepository
import com.example.security.CryptoManager
import com.example.util.ShareHelper
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
}
