package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.AbotalalViewModel
import com.example.ui.screens.*
import com.example.ui.theme.AbotalalSoftTheme
import com.example.ui.theme.BrandBlueDark
import kotlinx.serialization.Serializable

@Serializable object DashboardRoute
@Serializable object PurchasesRoute
@Serializable data class PurchaseEditorRoute(val invoiceId: Long = -1L)
@Serializable object SalesRoute
@Serializable data class SaleEditorRoute(val invoiceId: Long = -1L)
@Serializable object ProductsRoute
@Serializable data class ProductEditorRoute(val productId: Long = -1L)
@Serializable object WarehousesRoute
@Serializable object LaundryRoute
@Serializable data class LaundryEditorRoute(val invoiceId: Long = -1L)
@Serializable object InventoryAuditRoute
@Serializable object ExpensesRoute
@Serializable object CustomersRoute
@Serializable object SuppliersRoute
@Serializable object FinanceRoute
@Serializable object AccountingRoute
@Serializable object ReportsRoute
@Serializable object NetworkCardsRoute
@Serializable object ReturnsRoute
@Serializable object DebtsRoute
@Serializable object DailyClosingRoute
@Serializable object UsersRoute
@Serializable object VouchersRoute
@Serializable object AssetsRoute
@Serializable object BackupRoute
@Serializable object SettingsRoute
@Serializable object AboutRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbotalalSoftTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AbotalalSoftApp()
                }
            }
        }
    }
}

@Composable
fun AbotalalSoftApp(
    viewModel: AbotalalViewModel = viewModel()
) {
    val isDbReady by viewModel.isDbReady.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val context = LocalContext.current

    var splashElapsed by remember { mutableStateOf(false) }
    var showPermissionsPrompt by remember { mutableStateOf(false) }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.markPermissionsPrompted()
        showPermissionsPrompt = false
        viewModel.runAlertsCheckNow()
    }

    LaunchedEffect(isDbReady, splashElapsed, settings.permissionsPromptedOnce) {
        if (isDbReady && splashElapsed && !settings.permissionsPromptedOnce) {
            val missingAny = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
                add(Manifest.permission.CAMERA)
                add(Manifest.permission.READ_CONTACTS)
                add(Manifest.permission.SEND_SMS)
            }.any {
                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
            }
            if (missingAny) {
                showPermissionsPrompt = true
            } else {
                viewModel.markPermissionsPrompted()
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    fun navigateTopLevel(routeKey: String) {
        when (routeKey) {
            "dashboard" -> navController.navigate(DashboardRoute) {
                popUpTo(DashboardRoute) { inclusive = true }
                launchSingleTop = true
            }
            "purchases" -> navController.navigate(PurchasesRoute) { launchSingleTop = true }
            "sales" -> navController.navigate(SalesRoute) { launchSingleTop = true }
            "products" -> navController.navigate(ProductsRoute) { launchSingleTop = true }
            "warehouses" -> navController.navigate(WarehousesRoute) { launchSingleTop = true }
            "laundry" -> navController.navigate(LaundryRoute) { launchSingleTop = true }
            "inventory_audit" -> navController.navigate(InventoryAuditRoute) { launchSingleTop = true }
            "expenses" -> navController.navigate(ExpensesRoute) { launchSingleTop = true }
            "customers" -> navController.navigate(CustomersRoute) { launchSingleTop = true }
            "suppliers" -> navController.navigate(SuppliersRoute) { launchSingleTop = true }
            "finance" -> navController.navigate(FinanceRoute) { launchSingleTop = true }
            "accounting" -> navController.navigate(AccountingRoute) { launchSingleTop = true }
            "reports" -> navController.navigate(ReportsRoute) { launchSingleTop = true }
            "network_cards" -> navController.navigate(NetworkCardsRoute) { launchSingleTop = true }
            "returns" -> navController.navigate(ReturnsRoute) { launchSingleTop = true }
            "debts" -> navController.navigate(DebtsRoute) { launchSingleTop = true }
            "daily_closing" -> navController.navigate(DailyClosingRoute) { launchSingleTop = true }
            "users" -> navController.navigate(UsersRoute) { launchSingleTop = true }
            "vouchers" -> navController.navigate(VouchersRoute) { launchSingleTop = true }
            "assets" -> navController.navigate(AssetsRoute) { launchSingleTop = true }
            "backup" -> navController.navigate(BackupRoute) { launchSingleTop = true }
            "settings" -> navController.navigate(SettingsRoute) { launchSingleTop = true }
            "about" -> navController.navigate(AboutRoute) { launchSingleTop = true }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            !isDbReady || !splashElapsed -> {
                SplashScreen(
                    isReady = isDbReady,
                    onFinished = { splashElapsed = true }
                )
            }
            !isUnlocked -> {
                PinLockScreen(onVerify = { pin -> viewModel.verifyPin(pin) })
            }
            else -> {
                NavHost(
                    navController = navController,
                    startDestination = DashboardRoute,
                    enterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(230)
                        ) + fadeIn(tween(200))
                    },
                    exitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(210)
                        ) + fadeOut(tween(180))
                    },
                    popEnterTransition = {
                        slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(230)
                        ) + fadeIn(tween(200))
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(210)
                        ) + fadeOut(tween(180))
                    }
                ) {
                    composable<DashboardRoute> {
                        DashboardScreen(
                            metrics = metrics,
                            settings = settings,
                            activeUser = activeUser,
                            onNavigate = ::navigateTopLevel
                        )
                    }
                    composable<PurchasesRoute> {
                        PurchasesListScreen(
                            viewModel = viewModel,
                            onNavigate = ::navigateTopLevel,
                            onNewPurchase = { navController.navigate(PurchaseEditorRoute(-1L)) },
                            onEditPurchase = { id -> navController.navigate(PurchaseEditorRoute(id)) }
                        )
                    }
                    composable<PurchaseEditorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<PurchaseEditorRoute>()
                        NewPurchaseInvoiceScreen(
                            viewModel = viewModel,
                            editInvoiceId = route.invoiceId.takeIf { it > 0L },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<SalesRoute> {
                        SalesListScreen(
                            viewModel = viewModel,
                            onNavigate = ::navigateTopLevel,
                            onNewSale = { navController.navigate(SaleEditorRoute(-1L)) },
                            onEditSale = { id -> navController.navigate(SaleEditorRoute(id)) }
                        )
                    }
                    composable<SaleEditorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<SaleEditorRoute>()
                        NewSaleInvoiceScreen(
                            viewModel = viewModel,
                            editInvoiceId = route.invoiceId.takeIf { it > 0L },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<ProductsRoute> {
                        ProductsListScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onAddProduct = { navController.navigate(ProductEditorRoute(-1L)) },
                            onEditProduct = { id -> navController.navigate(ProductEditorRoute(id)) }
                        )
                    }
                    composable<ProductEditorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<ProductEditorRoute>()
                        AddEditProductScreen(
                            viewModel = viewModel,
                            editProductId = route.productId.takeIf { it > 0L },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<WarehousesRoute> {
                        WarehousesScreen(
                            viewModel = viewModel,
                            onNavigate = ::navigateTopLevel
                        )
                    }
                    composable<LaundryRoute> {
                        LaundryListScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onNewLaundry = { navController.navigate(LaundryEditorRoute(-1L)) },
                            onEditLaundry = { id -> navController.navigate(LaundryEditorRoute(id)) }
                        )
                    }
                    composable<LaundryEditorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<LaundryEditorRoute>()
                        NewLaundryInvoiceScreen(
                            viewModel = viewModel,
                            editInvoiceId = route.invoiceId.takeIf { it > 0L },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<InventoryAuditRoute> {
                        InventoryAuditScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<ExpensesRoute> {
                        ExpensesScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<CustomersRoute> {
                        CustomersScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<SuppliersRoute> {
                        SuppliersScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<FinanceRoute> {
                        FinanceScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<AccountingRoute> {
                        AccountingScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<ReportsRoute> {
                        ReportsScreen(
                            viewModel = viewModel,
                            onNavigate = ::navigateTopLevel
                        )
                    }
                    composable<NetworkCardsRoute> {
                        NetworkCardsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<ReturnsRoute> {
                        ReturnsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<DebtsRoute> {
                        DebtsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<DailyClosingRoute> {
                        DailyClosingScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<UsersRoute> {
                        UsersScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<VouchersRoute> {
                        VouchersScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<AssetsRoute> {
                        AssetsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<BackupRoute> {
                        BackupScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            viewModel = viewModel,
                            onNavigate = ::navigateTopLevel
                        )
                    }
                    composable<AboutRoute> {
                        AboutScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }

        if (showPermissionsPrompt) {
            AlertDialog(
                onDismissRequest = {
                    viewModel.markPermissionsPrompted()
                    showPermissionsPrompt = false
                },
                containerColor = Color.White,
                title = {
                    Text(
                        "تفعيل صلاحيات النظام والتنبيهات",
                        fontWeight = FontWeight.Bold,
                        color = BrandBlueDark
                    )
                },
                text = {
                    Text(
                        "للحصول على تنبيهات انتهاء صلاحية المنتجات بالخلفية، وماسح الباركود، واستيراد جهات الاتصال وإرسال الفواتير عبر الرسائل، يرجى منح الصلاحيات المطلوبة. كما يمكنك تخصيصها في أي وقت من الإعدادات."
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        val perms = buildList {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            add(Manifest.permission.CAMERA)
                            add(Manifest.permission.READ_CONTACTS)
                            add(Manifest.permission.SEND_SMS)
                        }
                        runtimePermLauncher.launch(perms.toTypedArray())
                    }) {
                        Text("منح الصلاحيات")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        viewModel.markPermissionsPrompted()
                        showPermissionsPrompt = false
                        val pm = context.getSystemService(PowerManager::class.java)
                        if (pm != null && !pm.isIgnoringBatteryOptimizations(context.packageName)) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    }) {
                        Text("لاحقاً")
                    }
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 72.dp)
        )
    }
}
