package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.ShareHelper

/**
 * قسم حول التطبيق والمطور م/ ابوطلال
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackgroundBrush)
    ) {
        AbotalalSubScreenHeader(
            title = "حول التطبيق",
            subtitle = "معلومات النظام والتواصل والدعم الفني",
            icon = Icons.Default.Info,
            onLogoClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Hero Brand Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandBlueBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AbotalalWordmark(compact = false)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BlueHorizontalBrush)
                            .padding(horizontal = 18.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "نظام محاسبي وتجاري متكامل - الإصدار ${BuildConfig.VERSION_NAME}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "يعمل بشكل كامل بدون إنترنت مع تشفير قاعدة البيانات بـ SQLCipher AES-256 لحماية كافة بياناتك وفواتيرك.",
                        color = BrandNavyText,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Developer Card
            AbotalalTabCard(
                tabTitle = "التطوير والبرمجة والدعم الفني",
                tabIcon = Icons.Default.Code
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandSurfaceSoft)
                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(3.dp, CircleShape)
                                .clip(CircleShape)
                                .background(BlueGradientBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("من تطوير وبرمجة", color = BrandMutedText, fontSize = 11.5.sp)
                            Text("م/ ابوطلال", color = BrandBlueDark, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text("تطوير الأنظمة المحاسبية وتطبيقات الأندرويد", color = BrandNavyText, fontSize = 11.5.sp)
                        }
                    }

                    // Phone 1: 778215553
                    ContactActionRow(
                        label = "التواصل المباشر والدعم (1)",
                        phone = "778215553",
                        onCall = { ShareHelper.dialPhone(context, "778215553") },
                        onWhatsApp = { ShareHelper.sendViaWhatsApp(context, "778215553", "السلام عليكم م/ ابوطلال، أستفسر عن نظام ABOTALAL SOFT") }
                    )

                    // Phone 2: 700897775
                    ContactActionRow(
                        label = "التواصل المباشر والدعم (2)",
                        phone = "700897775",
                        onCall = { ShareHelper.dialPhone(context, "700897775") },
                        onWhatsApp = { ShareHelper.sendViaWhatsApp(context, "700897775", "السلام عليكم م/ ابوطلال، أستفسر عن نظام ABOTALAL SOFT") }
                    )

                    // Telegram Channel Button
                    GlossyActionButton(
                        text = "قناتنا على تليجرام (t.me/abotalal_atl)",
                        icon = Icons.AutoMirrored.Filled.Send,
                        isRed = true,
                        onClick = { ShareHelper.openUrl(context, "https://t.me/abotalal_atl") },
                        verticalLayout = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Features Overview Card
            AbotalalTabCard(
                tabTitle = "أقسام ومميزات التطبيق",
                tabIcon = Icons.Default.Verified
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(
                        "• المبيعات والمشتريات مع الدفع النقدي والآجل والمحافظ الإلكترونية",
                        "• تتبع تاريخ انتهاء صلاحية المنتجات والتنبيه التلقائي بالخلفية",
                        "• قسم مستقل للمغسلة وفواتير الملابس والغسيل والكوي",
                        "• الجرد المخزني الأسبوعي والشهري الكامل مع الطباعة والحفظ",
                        "• قسم متكامل للمصروفات مع التصدير CSV والطباعة PDF",
                        "• دليل العملاء والموردين مع الإرسال عبر الواتساب والرسائل"
                    ).forEach { line ->
                        Text(line, color = BrandNavyText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
            GlossyActionButton(
                text = "رجوع للرئيسية",
                icon = Icons.AutoMirrored.Filled.Undo,
                onClick = onBack,
                verticalLayout = false,
                modifier = Modifier.fillMaxWidth(0.55f)
            )
        }
        AbotalalWaveFooter("ABOTALAL SOFT .. من تطوير م/ ابوطلال")
    }
}

@Composable
private fun ContactActionRow(
    label: String,
    phone: String,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF3F8FF))
            .border(1.dp, BrandBlueBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = BrandMutedText, fontSize = 11.sp)
            Text(phone, color = BrandBlueDark, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(BlueGradientBrush)
                    .clickable(onClick = onCall),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Call, contentDescription = "اتصال $phone", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(StatusCompletedGreen)
                    .clickable(onClick = onWhatsApp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Chat, contentDescription = "واتساب $phone", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}
