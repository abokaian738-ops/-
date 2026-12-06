package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.ElectronicWalletEntity
import com.example.ui.theme.*
import com.example.util.ShareHelper

/**
 * Reusable payment selector supporting: نقدي (CASH) | آجل (CREDIT) | محفظة إلكترونية (WALLET)
 * with electronic wallet cards (with custom images) and notice number input.
 */
@Composable
fun PaymentMethodCard(
    paymentMethod: String,
    onPaymentMethodChange: (String) -> Unit,
    wallets: List<ElectronicWalletEntity>,
    selectedWalletId: Long,
    selectedWalletName: String,
    onSelectWallet: (ElectronicWalletEntity) -> Unit,
    noticeNumber: String,
    onNoticeNumberChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val enabledWallets = remember(wallets) { wallets.filter { it.isEnabled } }

    AbotalalTabCard(
        tabTitle = "طريقة الدفع والمحفظة",
        tabIcon = Icons.Default.Payment,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("CASH", "نقدي", Icons.Default.Money),
                    Triple("CREDIT", "آجل", Icons.Default.EventNote),
                    Triple("WALLET", "محفظة إلكترونية", Icons.Default.AccountBalanceWallet)
                ).forEach { (code, label, icon) ->
                    val selected = paymentMethod == code
                    Row(
                        modifier = Modifier
                            .weight(if (code == "WALLET") 1.35f else 0.9f)
                            .defaultMinSize(minHeight = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BlueHorizontalBrush else androidx.compose.ui.graphics.SolidColor(BrandSurfaceSoft))
                            .border(1.dp, if (selected) BrandBluePrimary else BrandBlueBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                onPaymentMethodChange(code)
                                if (code == "WALLET" && selectedWalletName.isBlank() && enabledWallets.isNotEmpty()) {
                                    onSelectWallet(enabledWallets.first())
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) Color.White else BrandBluePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = label,
                            color = if (selected) Color.White else BrandNavyText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (paymentMethod == "WALLET") {
                if (enabledWallets.isEmpty()) {
                    Text(
                        text = "لا توجد محافظ مفعلة. يمكنك إضافتها من الإعدادات -> المحافظ الإلكترونية.",
                        color = BrandRedPrimary,
                        fontSize = 12.sp
                    )
                } else {
                    Text(
                        text = "اختر المحفظة الإلكترونية:",
                        color = BrandNavyText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        enabledWallets.forEach { wallet ->
                            val isChosen = selectedWalletId == wallet.id || selectedWalletName == wallet.name
                            Column(
                                modifier = Modifier
                                    .width(102.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isChosen) Color(0xFFE3EEFF) else Color.White)
                                    .border(
                                        width = if (isChosen) 2.dp else 1.dp,
                                        color = if (isChosen) BrandBluePrimary else BrandBlueBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectWallet(wallet) }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandBlueCardTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (wallet.imageUri.isNotBlank()) {
                                        AsyncImage(
                                            model = Uri.parse(wallet.imageUri),
                                            contentDescription = wallet.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = wallet.name,
                                            tint = BrandBluePrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = wallet.name,
                                    color = BrandNavyText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    AbotalalInputField(
                        value = noticeNumber,
                        onValueChange = onNoticeNumberChange,
                        placeholder = "أدخل رقم الإشعار / المرجع ...",
                        leadingIcon = Icons.Default.ConfirmationNumber,
                        keyboardType = KeyboardType.Text
                    )
                }
            }
        }
    }
}

/**
 * Dialog for sending an invoice or custom alert via WhatsApp or SMS.
 */
@Composable
fun ShareMessageDialog(
    title: String,
    initialPhone: String,
    initialMessage: String,
    onDismiss: () -> Unit,
    onResultMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var phone by remember { mutableStateOf(initialPhone) }
    var message by remember { mutableStateOf(initialMessage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Send, contentDescription = null, tint = BrandBluePrimary)
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.Bold, color = BrandBlueDark, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AbotalalInputField(
                    value = phone,
                    onValueChange = { phone = it },
                    placeholder = "رقم الهاتف / الواتساب ...",
                    leadingIcon = Icons.Default.Phone,
                    keyboardType = KeyboardType.Phone
                )
                AbotalalInputField(
                    value = message,
                    onValueChange = { message = it },
                    placeholder = "نص الرسالة أو الفاتورة ...",
                    singleLine = false,
                    modifier = Modifier.heightIn(min = 96.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlossyActionButton(
                        text = "إرسال واتساب",
                        icon = Icons.Default.Chat,
                        onClick = {
                            val ok = ShareHelper.sendViaWhatsApp(context, phone, message)
                            onResultMessage(if (ok) "تم فتح واتساب لإرسال الرسالة" else "تعذر فتح تطبيق واتساب")
                            onDismiss()
                        },
                        verticalLayout = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlossyActionButton(
                        text = "رسالة نصية SMS",
                        icon = Icons.Default.Sms,
                        isRed = true,
                        onClick = {
                            val ok = ShareHelper.sendSms(context, phone, message, tryDirectIfGranted = false)
                            onResultMessage(if (ok) "تم فتح تطبيق الرسائل" else "تعذر فتح الرسائل النصية")
                            onDismiss()
                        },
                        verticalLayout = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
