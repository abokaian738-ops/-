package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.AbotalalLogoIcon
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Luxury animated splash screen with brand emblem, royal blue/red wave motif,
 * developer credit (م/ ابوطلال), and version badge.
 */
@Composable
fun SplashScreen(
    isReady: Boolean,
    onFinished: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    LaunchedEffect(isReady) {
        if (isReady) {
            delay(1750L)
            onFinished()
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "logoScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(700),
        label = "logoAlpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ringPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BrandBlueDeep, BrandBlueDark, BrandBluePrimary, Color(0xFF0A2458))
                )
            )
    ) {
        // Decorative curved wave layers matching brand identity
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topCurve = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.16f)
                quadraticTo(w * 0.45f, h * 0.25f, 0f, h * 0.10f)
                close()
            }
            drawPath(topCurve, color = Color.White.copy(alpha = 0.08f))

            val redWave = Path().apply {
                moveTo(0f, h * 0.80f)
                quadraticTo(w * 0.40f, h * 0.72f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(redWave, color = BrandRedPrimary.copy(alpha = 0.92f))

            val bottomBlue = Path().apply {
                moveTo(0f, h * 0.83f)
                quadraticTo(w * 0.42f, h * 0.75f, w, h * 0.87f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(bottomBlue, color = BrandBlueDeep)
        }

        // Center Brand Emblem
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .scale(scale)
                .alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .scale(ringScale)
                    .shadow(18.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(4.dp, Color(0xFF9AC5FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AbotalalLogoIcon(modifier = Modifier.size(94.dp))
            }

            Spacer(Modifier.height(22.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "ABOTALAL",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp,
                        letterSpacing = 2.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(34.dp).height(2.5.dp).background(BrandRedBright))
                        Text(
                            text = " SOFT ",
                            color = Color(0xFFFFD1D5),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        )
                        Box(Modifier.width(34.dp).height(2.5.dp).background(BrandRedBright))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 22.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "النظام المحاسبي والإداري المتكامل",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "تشفير محلي كامل • دقة محاسبية • عمل بدون إنترنت",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp
            )

            Spacer(Modifier.height(26.dp))

            LinearProgressIndicator(
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
            )
        }

        // Bottom Developer & App Version Info
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 16.dp, end = 16.dp)
                .alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "تصميم وبرمجة وتطوير: المبرمج م/ ابوطلال",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "إصدار التطبيق: v${BuildConfig.VERSION_NAME}",
                color = Color.White.copy(alpha = 0.85f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
        }
    }
}
