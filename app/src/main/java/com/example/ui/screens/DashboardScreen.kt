package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppUserEntity
import com.example.data.prefs.AppSettings
import com.example.data.repository.AbotalalRepository
import com.example.ui.DashboardMetrics
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

private enum class ModuleIconKind {
    SALES, PURCHASES, WAREHOUSES,
    FINANCE, ACCOUNTING, REPORTS,
    PRODUCTS, LAUNDRY, AUDIT,
    VOUCHERS, EXPENSES, ASSETS, CUSTOMERS, SUPPLIERS,
    NETWORK_CARDS, RETURNS, DEBTS, DAILY_CLOSING,
    USERS, SETTINGS, BACKUP, ABOUT
}

private data class DashboardModule(
    val route: String,
    val title: String,
    val isRed: Boolean,
    val iconKind: ModuleIconKind,
    val testTag: String,
    val visible: Boolean = true
)

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    settings: AppSettings,
    activeUser: AppUserEntity? = null,
    onNavigate: (String) -> Unit
) {
    val isAdmin = activeUser == null || activeUser.isSuperAdmin
    fun canAccess(perm: Boolean): Boolean = isAdmin || perm

    val allModules = listOf(
        DashboardModule("sales", "المبيعات", false, ModuleIconKind.SALES, "module_sales", settings.showSales && canAccess(activeUser?.permSales == true)),
        DashboardModule("purchases", "المشتريات", true, ModuleIconKind.PURCHASES, "module_purchases", settings.showPurchases && canAccess(activeUser?.permPurchases == true)),
        DashboardModule("warehouses", "المستودعات", false, ModuleIconKind.WAREHOUSES, "module_warehouses", settings.showWarehouses && canAccess(activeUser?.permWarehousesAndAudit == true)),
        DashboardModule("laundry", "المغسلة", true, ModuleIconKind.LAUNDRY, "module_laundry", settings.showLaundry && canAccess(activeUser?.permLaundry == true)),
        DashboardModule("inventory_audit", "الجرد", false, ModuleIconKind.AUDIT, "module_audit", settings.showAudit && canAccess(activeUser?.permWarehousesAndAudit == true)),
        DashboardModule("vouchers", "سند قبض / صرف", true, ModuleIconKind.VOUCHERS, "module_vouchers", settings.showVouchers && canAccess(activeUser?.permVouchers == true)),
        DashboardModule("expenses", "المصروفات", false, ModuleIconKind.EXPENSES, "module_expenses", settings.showExpenses && canAccess(activeUser?.permExpensesAndAssets == true)),
        DashboardModule("assets", "الأصول الثابتة", true, ModuleIconKind.ASSETS, "module_assets", settings.showAssets && canAccess(activeUser?.permExpensesAndAssets == true)),
        DashboardModule("customers", "العملاء", false, ModuleIconKind.CUSTOMERS, "module_customers", settings.showCustomers && canAccess(activeUser?.permDebts == true || activeUser?.permSales == true)),
        DashboardModule("suppliers", "الموردون", true, ModuleIconKind.SUPPLIERS, "module_suppliers", settings.showSuppliers && canAccess(activeUser?.permPurchases == true)),
        DashboardModule("products", "المنتجات", false, ModuleIconKind.PRODUCTS, "module_products", settings.showProducts && canAccess(activeUser?.permProducts == true)),
        DashboardModule("network_cards", "كروت الشبكات", true, ModuleIconKind.NETWORK_CARDS, "module_network_cards", settings.showNetworkCards && canAccess(activeUser?.permNetworkCards == true)),
        DashboardModule("returns", "المرتجعات", false, ModuleIconKind.RETURNS, "module_returns", settings.showReturns && canAccess(activeUser?.permReturns == true)),
        DashboardModule("debts", "الديون والذمم", true, ModuleIconKind.DEBTS, "module_debts", settings.showDebts && canAccess(activeUser?.permDebts == true)),
        DashboardModule("finance", "المالية", false, ModuleIconKind.FINANCE, "module_finance", settings.showFinance && canAccess(activeUser?.permFinanceAndAccounting == true)),
        DashboardModule("accounting", "المحاسبة", true, ModuleIconKind.ACCOUNTING, "module_accounting", settings.showAccounting && canAccess(activeUser?.permFinanceAndAccounting == true)),
        DashboardModule("daily_closing", "الإغلاق اليومي", false, ModuleIconKind.DAILY_CLOSING, "module_daily_closing", settings.showDailyClosing && settings.dailyClosingEnabled && canAccess(activeUser?.permDailyClosing == true)),
        DashboardModule("reports", "مركز التقارير", true, ModuleIconKind.REPORTS, "module_reports", settings.showReports && canAccess(activeUser?.permReports == true)),
        DashboardModule("users", "المستخدمون", false, ModuleIconKind.USERS, "module_users", settings.showUsers && canAccess(activeUser?.permSettingsAndUsers == true)),
        DashboardModule("backup", "النسخ الاحتياطي", true, ModuleIconKind.BACKUP, "module_backup", settings.showBackup && canAccess(activeUser?.permBackup == true)),
        DashboardModule("settings", "الإعدادات", false, ModuleIconKind.SETTINGS, "module_settings", canAccess(activeUser?.permSettingsAndUsers == true)),
        DashboardModule("about", "حول التطبيق", true, ModuleIconKind.ABOUT, "module_about", true)
    )
    val visibleModules = allModules.filter { it.visible }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalDashboardHeader()

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Active User Strip (quick access to switch account)
            if (activeUser != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onNavigate("users") },
                    shape = RoundedCornerShape(11.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.94f)),
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "المستخدم الحالي: ${activeUser.fullName}",
                            color = BrandNavyText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "تبديل الحساب",
                            color = BrandBluePrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Live Expiry / Low-Stock Alert Strip
            if (metrics.expiredCount > 0 || metrics.expiringSoonCount > 0 || metrics.lowStockCount > 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onNavigate("products") },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF2F3)),
                    border = BorderStroke(1.dp, BrandRedPrimary)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        val parts = buildList {
                            if (metrics.expiredCount > 0) add("منتهي الصلاحية: ${metrics.expiredCount}")
                            if (metrics.expiringSoonCount > 0) add("قريب الانتهاء: ${metrics.expiringSoonCount}")
                            if (metrics.lowStockCount > 0) add("نقص مخزون: ${metrics.lowStockCount}")
                        }
                        Text(
                            text = "تنبيهات: ${parts.joinToString(" • ")}",
                            color = BrandRedPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = BrandRedPrimary)
                    }
                }
            }

            // Dynamic 3-column Module Grid respecting Settings visibility
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val rows = visibleModules.chunked(3)
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        rowItems.forEach { mod ->
                            DashboardModuleTile(
                                module = mod,
                                onClick = { onNavigate(mod.route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // Overview Section Card ("نظرة عامة على أعمالك")
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 15.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.92f)),
                    border = BorderStroke(1.dp, BrandBlueBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .padding(top = 24.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            val intFmt = NumberFormat.getIntegerInstance(Locale.US)
                            OverviewKpiTile(
                                value = intFmt.format(metrics.todaySalesCount),
                                label = "مبيعات اليوم",
                                icon = Icons.Default.ShoppingCart,
                                isRed = true,
                                onClick = { onNavigate("sales") },
                                modifier = Modifier.weight(1f)
                            )
                            OverviewKpiTile(
                                value = intFmt.format(metrics.todayPurchasesCount),
                                label = "مشتريات اليوم",
                                icon = Icons.Default.ShoppingBag,
                                isRed = false,
                                onClick = { onNavigate("purchases") },
                                modifier = Modifier.weight(1f)
                            )
                            OverviewKpiTile(
                                value = AbotalalRepository.formatQty(metrics.totalSales),
                                label = "إجمالي المبيعات",
                                icon = Icons.Default.MonetizationOn,
                                isRed = true,
                                onClick = { onNavigate("reports") },
                                modifier = Modifier.weight(1f)
                            )
                            OverviewKpiTile(
                                value = AbotalalRepository.formatQty(metrics.currentBalance),
                                label = "الرصيد الحالي",
                                icon = Icons.Default.AccountBalanceWallet,
                                isRed = false,
                                onClick = { onNavigate("finance") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Floating Pill Header with flanking divider lines
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f).height(1.5.dp).background(BrandBlueBorder))
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .shadow(4.dp, RoundedCornerShape(50))
                            .clip(RoundedCornerShape(50))
                            .background(BlueHorizontalBrush)
                            .padding(horizontal = 22.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "نظرة عامة على أعمالك",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f).height(1.5.dp).background(BrandBlueBorder))
                }
            }
        }

        AbotalalDashboardFooter()
    }
}

@Composable
private fun DashboardModuleTile(
    module: DashboardModule,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Card(
        modifier = modifier
            .testTag(module.testTag)
            .height(104.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFDCE8FA))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White,
                                if (module.isRed) Color(0xFFFFF5F6) else Color(0xFFF3F8FF)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                ModuleCustomArtwork(
                    kind = module.iconKind,
                    modifier = Modifier.size(52.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (module.isRed) RedGradientBrush else BlueGradientBrush)
                    .padding(vertical = 4.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = module.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun OverviewKpiTile(
    value: String,
    label: String,
    icon: ImageVector,
    isRed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Card(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F8FE)),
        border = BorderStroke(1.dp, BrandBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isRed) RedGradientBrush else BlueGradientBrush)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(3.dp))
                Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = label,
                color = BrandNavyText,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ModuleCustomArtwork(kind: ModuleIconKind, modifier: Modifier = Modifier) {
    when (kind) {
        ModuleIconKind.SALES -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(BrandRedPrimary)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        ModuleIconKind.PURCHASES -> {
            Canvas(modifier = modifier) {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = BrandRedPrimary,
                    topLeft = Offset(w * 0.30f, h * 0.12f),
                    size = Size(w * 0.44f, h * 0.36f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = Offset(w * 0.48f, h * 0.12f),
                    size = Size(w * 0.08f, h * 0.18f)
                )
                val hand = Path().apply {
                    moveTo(w * 0.14f, h * 0.56f)
                    lineTo(w * 0.34f, h * 0.56f)
                    lineTo(w * 0.46f, h * 0.62f)
                    lineTo(w * 0.86f, h * 0.56f)
                    lineTo(w * 0.88f, h * 0.68f)
                    lineTo(w * 0.44f, h * 0.82f)
                    lineTo(w * 0.14f, h * 0.82f)
                    close()
                }
                drawPath(hand, color = BrandBluePrimary)
            }
        }
        ModuleIconKind.WAREHOUSES -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Warehouse, contentDescription = null, tint = BrandBlueDark, modifier = Modifier.size(44.dp))
                Icon(Icons.Default.Inventory2, contentDescription = null, tint = CardboardDark, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(20.dp))
            }
        }
        ModuleIconKind.FINANCE -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Savings, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(42.dp))
                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldCoinDark, modifier = Modifier.align(Alignment.BottomEnd).size(22.dp))
            }
        }
        ModuleIconKind.ACCOUNTING -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.align(Alignment.CenterStart).size(38.dp))
                Icon(Icons.Default.Calculate, contentDescription = null, tint = BrandBlueDeep, modifier = Modifier.align(Alignment.BottomEnd).size(28.dp))
            }
        }
        ModuleIconKind.REPORTS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.BarChart, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.align(Alignment.CenterStart).size(40.dp))
                Icon(Icons.Default.PieChart, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(24.dp))
            }
        }
        ModuleIconKind.PRODUCTS -> {
            Canvas(modifier = modifier) {
                val w = size.width
                val h = size.height
                fun box(x: Float, y: Float, bw: Float, bh: Float) {
                    drawRoundRect(color = CardboardLight, topLeft = Offset(x, y), size = Size(bw, bh), cornerRadius = CornerRadius(4f, 4f))
                    drawRect(color = CardboardDark, topLeft = Offset(x + bw * 0.55f, y), size = Size(bw * 0.45f, bh))
                }
                box(w * 0.28f, h * 0.14f, w * 0.42f, h * 0.36f)
                box(w * 0.10f, h * 0.46f, w * 0.40f, h * 0.40f)
                box(w * 0.48f, h * 0.46f, w * 0.40f, h * 0.40f)
            }
        }
        ModuleIconKind.LAUNDRY -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.LocalLaundryService, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                Icon(Icons.Default.DryCleaning, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(22.dp))
            }
        }
        ModuleIconKind.AUDIT -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.FactCheck, contentDescription = null, tint = BrandBlueDark, modifier = Modifier.size(44.dp))
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusCompletedGreen, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
        ModuleIconKind.VOUCHERS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Payments, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(42.dp))
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(22.dp))
            }
        }
        ModuleIconKind.EXPENSES -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.size(42.dp))
                Icon(Icons.Default.Payments, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.align(Alignment.BottomEnd).size(22.dp))
            }
        }
        ModuleIconKind.ASSETS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.BusinessCenter, contentDescription = null, tint = BrandBlueDark, modifier = Modifier.size(42.dp))
                Icon(Icons.Default.Domain, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(22.dp))
            }
        }
        ModuleIconKind.CUSTOMERS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.People, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
        ModuleIconKind.SUPPLIERS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = BrandBlueDark, modifier = Modifier.size(44.dp))
                Icon(Icons.Default.Storefront, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
        ModuleIconKind.NETWORK_CARDS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Wifi, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(42.dp))
                Icon(Icons.Default.QrCode2, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(22.dp))
            }
        }
        ModuleIconKind.RETURNS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.AssignmentReturn, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(42.dp))
                Icon(Icons.Default.Sync, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
        ModuleIconKind.DEBTS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.RequestQuote, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.size(42.dp))
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
        ModuleIconKind.DAILY_CLOSING -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.LockClock, contentDescription = null, tint = BrandBlueDark, modifier = Modifier.size(42.dp))
                Icon(Icons.Default.Verified, contentDescription = null, tint = StatusCompletedGreen, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
        ModuleIconKind.USERS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ManageAccounts, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                Icon(Icons.Default.Security, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
        ModuleIconKind.SETTINGS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                Icon(Icons.Default.Build, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(22.dp))
            }
        }
        ModuleIconKind.BACKUP -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.CloudDone, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(BrandRedPrimary)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        }
        ModuleIconKind.ABOUT -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Info, contentDescription = null, tint = BrandBluePrimary, modifier = Modifier.size(44.dp))
                Icon(Icons.Default.Verified, contentDescription = null, tint = BrandRedPrimary, modifier = Modifier.align(Alignment.BottomEnd).size(20.dp))
            }
        }
    }
}
