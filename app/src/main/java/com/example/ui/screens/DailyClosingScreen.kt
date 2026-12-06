package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.DailyClosingEntity
import com.example.data.repository.AbotalalRepository
import com.example.ui.AbotalalViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.ExportImportHelper
import com.example.util.PrintHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DailyClosingScreen(
    viewModel: AbotalalViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val closings by viewModel.dailyClosings.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val laundry by viewModel.laundryInvoices.collectAsState()
    val cardSales by viewModel.networkCardSales.collectAsState()
    val returns by viewModel.returnInvoices.collectAsState()
    val vouchers by viewModel.vouchers.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0: إغلاق اليوم, 1: الأرشيف
    var draft by remember { mutableStateOf<DailyClosingEntity?>(null) }
    var notes by remember { mutableStateOf("") }
    var applyResetOnSave by remember(settings.dailyClosingResetCounters) {
        mutableStateOf(settings.dailyClosingResetCounters)
    }
    var editingClosing by remember { mutableStateOf<DailyClosingEntity?>(null) }
    var exportTextClosing by remember { mutableStateOf<DailyClosingEntity?>(null) }

    LaunchedEffect(sales, laundry, cardSales, returns, vouchers, settings.lastDailyClosingTimestamp, settings.dailyClosingResetCounters) {
        draft = viewModel.buildLiveDailyClosingDraft(
            closingDate = AbotalalRepository.todayFormatted(),
            closingTime = AbotalalRepository.nowTimeFormatted(),
            notes = notes
        )
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val c = exportTextClosing ?: draft
        if (uri != null && c != null) {
            val txt = ExportImportHelper.dailyClosingToText(c, settings.companyName, settings.currency)
            ExportImportHelper.writeUriText(context, uri, txt)
                .onSuccess { viewModel.showMessage("تم تصدير تقرير الإغلاق اليومي بنجاح") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "الإغلاق اليومي",
            subtitle = "تقارير وإغلاق جميع الأقسام بشكل مستقل ودقيق",
            icon = Icons.Default.EventAvailable,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("حسابات الإغلاق الحالي", "سجل الإغلاقات (${closings.size})").forEachIndexed { idx, label ->
                        val active = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(Color.White))
                                .clickable { activeTab = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (active) Color.White else BrandBlueDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            if (activeTab == 0) {
                val cur = draft
                if (cur == null) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF3FF)),
                            border = BorderStroke(1.dp, BrandBluePrimary)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("رقم الإغلاق المقترح: ${cur.closingNumber}", fontWeight = FontWeight.ExtraBold, color = BrandBlueDark, fontSize = 13.sp)
                                    Text("التاريخ: ${cur.closingDate}  |  الوقت: ${cur.closingTime}", color = BrandNavyText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = BrandBluePrimary)
                            }
                        }

                        // Independent Sections Breakdown
                        AbotalalTabCard(tabTitle = "تفاصيل كل قسم بشكل مستقل", tabIcon = Icons.Default.Analytics) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SummaryRowLine(
                                    "1. مبيعات المنتجات (${cur.salesCount} فاتورة)",
                                    "${AbotalalRepository.formatMoney(cur.salesTotal)} ${settings.currency} (ربح ${AbotalalRepository.formatMoney(cur.salesProfit)})"
                                )
                                SummaryRowLine(
                                    "2. قسم المغسلة (${cur.laundryCount} فاتورة)",
                                    "${AbotalalRepository.formatMoney(cur.laundryTotal)} ${settings.currency}"
                                )
                                SummaryRowLine(
                                    "3. كروت الشبكات (${cur.cardsCount} كرت)",
                                    "${AbotalalRepository.formatMoney(cur.cardsTotal)} ${settings.currency} (ربح ${AbotalalRepository.formatMoney(cur.cardsProfit)})"
                                )
                                SummaryRowLine(
                                    "4. مرتجعات المبيعات (-)",
                                    "-${AbotalalRepository.formatMoney(cur.returnsTotal)} ${settings.currency}"
                                )
                                SummaryRowLine(
                                    "5. المصروفات التشغيلية (-)",
                                    "-${AbotalalRepository.formatMoney(cur.expensesTotal)} ${settings.currency}"
                                )
                            }
                        }

                        AbotalalTabCard(tabTitle = "الخلاصة النهائية والإغلاق", tabIcon = Icons.Default.AccountBalance) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SummaryRowLine("إجمالي الإيرادات الصافية", "${AbotalalRepository.formatMoney(cur.grandTotalRevenue)} ${settings.currency}")
                                SummaryRowLine("الرصيد النقدي الحالي بالصندوق", "${AbotalalRepository.formatMoney(cur.cashInHand)} ${settings.currency}")
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BlueHorizontalBrush)
                                        .padding(12.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("صافي الربح النهائي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("${AbotalalRepository.formatMoney(cur.netProfit)} ${settings.currency}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandSurfaceSoft)
                                        .clickable { applyResetOnSave = !applyResetOnSave }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("تصفير عداد اليوم بعد الإغلاق (بداية وردية جديدة)", fontWeight = FontWeight.Bold, color = BrandNavyText, fontSize = 11.5.sp)
                                    Switch(checked = applyResetOnSave, onCheckedChange = { applyResetOnSave = it })
                                }
                                AbotalalInputField(notes, { notes = it }, "ملاحظات الإغلاق اليومي ...")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlossyActionButton(
                                text = "حفظ الإغلاق",
                                icon = Icons.Default.Save,
                                isRed = true,
                                onClick = {
                                    val finalClosing = cur.copy(notes = notes.trim(), resetCountersApplied = applyResetOnSave)
                                    viewModel.saveDailyClosing(finalClosing, applyResetOnSave) {
                                        notes = ""
                                        activeTab = 1
                                    }
                                },
                                verticalLayout = false,
                                modifier = Modifier.weight(1.1f)
                            )
                            GlossyActionButton(
                                text = "طباعة PDF",
                                icon = Icons.Default.Print,
                                onClick = {
                                    PrintHelper.printDailyClosingReport(context, settings, cur.copy(notes = notes))
                                },
                                verticalLayout = false,
                                modifier = Modifier.weight(0.9f)
                            )
                            GlossyActionButton(
                                text = "تصدير TXT",
                                icon = Icons.Default.Description,
                                onClick = {
                                    exportTextClosing = cur.copy(notes = notes)
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    exportTxtLauncher.launch("Closing_${cur.closingNumber}_$stamp.txt")
                                },
                                verticalLayout = false,
                                modifier = Modifier.weight(0.9f)
                            )
                        }
                    }
                }
            } else {
                if (closings.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, BrandBlueBorder)
                    ) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.EventAvailable, contentDescription = null, tint = BrandBlueSky, modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("لا توجد إغلاقات يومية محفوظة بعد", fontWeight = FontWeight.Bold, color = BrandBlueDark)
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(closings, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, BrandBlueBorder)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(item.closingNumber, color = BrandRedPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                        Text("${item.closingDate} • ${item.closingTime}", color = BrandMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "مبيعات: ${AbotalalRepository.formatMoney(item.salesTotal)} | مغسلة: ${AbotalalRepository.formatMoney(item.laundryTotal)} | كروت: ${AbotalalRepository.formatMoney(item.cardsTotal)}",
                                        color = BrandNavyText,
                                        fontSize = 11.5.sp
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("صافي الربح: ${AbotalalRepository.formatMoney(item.netProfit)} ${settings.currency}", color = StatusCompletedGreen, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                        Row {
                                            IconButton(onClick = { editingClosing = item }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BrandBluePrimary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { PrintHelper.printDailyClosingReport(context, settings, item) }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Default.Print, contentDescription = "طباعة", tint = BrandBlueDark, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { viewModel.deleteDailyClosing(item) }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = BrandRedPrimary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            GlossyActionButton("رجوع للرئيسية", Icons.AutoMirrored.Filled.Undo, onClick = onBack, verticalLayout = false, modifier = Modifier.fillMaxWidth(0.55f))
        }
    }

    editingClosing?.let { c ->
        var editNotes by remember { mutableStateOf(c.notes) }
        var editCash by remember { mutableStateOf(AbotalalRepository.formatMoney(c.cashInHand).replace(",", "")) }
        Dialog(onDismissRequest = { editingClosing = null }) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تعديل الإغلاق ${c.closingNumber}", fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 16.sp)
                    AbotalalInputField(editCash, { editCash = it }, "رصيد الصندوق النقدي الفعلي", keyboardType = KeyboardType.Decimal)
                    AbotalalInputField(editNotes, { editNotes = it }, "ملاحظات الإغلاق")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            viewModel.saveDailyClosing(
                                c.copy(cashInHand = editCash.toDoubleOrNull() ?: c.cashInHand, notes = editNotes),
                                applyResetTimestamp = false
                            ) { editingClosing = null }
                        }, modifier = Modifier.weight(1f)) { Text("حفظ") }
                        TextButton(onClick = { editingClosing = null }) { Text("إلغاء") }
                    }
                }
            }
        }
    }
}
