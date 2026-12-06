package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

val BlueGradientBrush = Brush.verticalGradient(
    colors = listOf(BrandBlueBright, BrandBluePrimary, BrandBlueDark)
)

val BlueHorizontalBrush = Brush.horizontalGradient(
    colors = listOf(BrandBlueDark, BrandBlueBright)
)

val RedGradientBrush = Brush.verticalGradient(
    colors = listOf(BrandRedBright, BrandRedPrimary, BrandRedDeep)
)

val ScreenBackgroundBrush = Brush.verticalGradient(
    colors = listOf(BrandBlueIceTop, Color(0xFFEAF2FE), BrandBlueIceBottom)
)

/**
 * Custom Canvas rendering of the iconic ABOTALAL 'A' brand emblem:
 * royal blue A-frame, 3 rising chart bars, and vivid red growth swoosh.
 */
@Composable
fun AbotalalLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left & Right legs of 'A'
        val aPath = Path().apply {
            moveTo(w * 0.45f, h * 0.08f)
            lineTo(w * 0.60f, h * 0.08f)
            lineTo(w * 0.92f, h * 0.92f)
            lineTo(w * 0.72f, h * 0.92f)
            lineTo(w * 0.52f, h * 0.34f)
            lineTo(w * 0.31f, h * 0.92f)
            lineTo(w * 0.12f, h * 0.92f)
            close()
        }
        drawPath(
            path = aPath,
            brush = Brush.verticalGradient(listOf(BrandBlueBright, BrandBlueDeep))
        )

        // 3 rising bars inside 'A'
        drawRect(
            color = BrandBlueBright,
            topLeft = Offset(w * 0.36f, h * 0.72f),
            size = Size(w * 0.08f, h * 0.20f)
        )
        drawRect(
            color = BrandBluePrimary,
            topLeft = Offset(w * 0.48f, h * 0.59f),
            size = Size(w * 0.08f, h * 0.33f)
        )
        drawRect(
            color = BrandBlueDark,
            topLeft = Offset(w * 0.60f, h * 0.46f),
            size = Size(w * 0.08f, h * 0.46f)
        )

        // Red sweeping curve across the 'A'
        val swoosh = Path().apply {
            moveTo(w * 0.04f, h * 0.88f)
            quadraticTo(w * 0.42f, h * 0.38f, w * 0.97f, h * 0.28f)
            quadraticTo(w * 0.46f, h * 0.50f, w * 0.14f, h * 0.91f)
            close()
        }
        drawPath(path = swoosh, color = BrandRedPrimary)
    }
}

@Composable
fun AbotalalWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AbotalalLogoIcon(
                modifier = Modifier.size(if (compact) 42.dp else 56.dp)
            )
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ABOTALAL",
                    color = BrandBlueDark,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 15.sp else 20.sp,
                    letterSpacing = 0.5.sp,
                    lineHeight = if (compact) 16.sp else 21.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier
                            .width(if (compact) 16.dp else 22.dp)
                            .height(2.dp)
                            .background(BrandRedPrimary)
                    )
                    Text(
                        text = " SOFT ",
                        color = BrandRedPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (compact) 13.sp else 17.sp,
                        lineHeight = if (compact) 14.sp else 18.sp
                    )
                    Box(
                        Modifier
                            .width(if (compact) 16.dp else 22.dp)
                            .height(2.dp)
                            .background(BrandRedPrimary)
                    )
                }
            }
        }
    }
}

/**
 * Matches Screenshot 1 top curved header banner with ABOTALAL SOFT branding + financial illustration.
 */
@Composable
fun AbotalalDashboardHeader(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFCFE2FC), Color(0xFFEAF2FE), Color.White)
                )
            )
    ) {
        // Curved top-left red/blue corner & bottom wave
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Top-left decorative blue & red arc
            val topBlueArc = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.25f, 0f)
                quadraticTo(w * 0.10f, h * 0.22f, 0f, h * 0.34f)
                close()
            }
            drawPath(topBlueArc, color = BrandBluePrimary)

            val topRedArc = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.19f, 0f)
                quadraticTo(w * 0.08f, h * 0.16f, 0f, h * 0.26f)
                close()
            }
            drawPath(topRedArc, color = BrandRedPrimary)

            // Subtle geometric financial grid squares in background
            drawRect(
                color = Color(0x120052CC),
                topLeft = Offset(w * 0.45f, 0f),
                size = Size(w * 0.18f, h * 0.65f)
            )
            drawRect(
                color = Color(0x0D0052CC),
                topLeft = Offset(w * 0.65f, h * 0.08f),
                size = Size(w * 0.16f, h * 0.50f)
            )

            // Bottom sweeping blue curve
            val bottomWave = Path().apply {
                moveTo(0f, h * 0.72f)
                quadraticTo(w * 0.25f, h * 0.92f, w * 0.58f, h * 0.88f)
                quadraticTo(w * 0.85f, h * 0.84f, w, h * 0.68f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                bottomWave,
                brush = Brush.horizontalGradient(listOf(BrandBluePrimary, BrandBlueBright))
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left/Center Branding
                Column(
                    modifier = Modifier.weight(1.35f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AbotalalWordmark(compact = false)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BlueHorizontalBrush)
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "برنامج محاسبي متكامل",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 12.5.sp
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "إدارة أعمالك .. بكل سهولة واحترافية",
                        color = BrandNavyText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                // Right Financial Laptop + Coins Illustration
                DashboardHeroIllustration(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(92.dp)
                )
            }
        }
    }
}

@Composable
private fun DashboardHeroIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Rising blue arrow behind laptop
        val arrowPath = Path().apply {
            moveTo(w * 0.40f, h * 0.56f)
            lineTo(w * 0.80f, h * 0.16f)
            lineTo(w * 0.72f, h * 0.14f)
            lineTo(w * 0.90f, h * 0.04f)
            lineTo(w * 0.90f, h * 0.25f)
            lineTo(w * 0.83f, h * 0.20f)
            lineTo(w * 0.44f, h * 0.62f)
            close()
        }
        drawPath(arrowPath, color = BrandBlueBright.copy(alpha = 0.75f))

        // Laptop screen frame
        drawRoundRect(
            color = Color(0xFF1F2F4D),
            topLeft = Offset(w * 0.12f, h * 0.14f),
            size = Size(w * 0.58f, h * 0.48f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.15f, h * 0.18f),
            size = Size(w * 0.52f, h * 0.40f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Bars inside laptop screen
        val barColors = listOf(BrandBlueSky, BrandBlueBright, BrandBluePrimary, BrandBlueDark)
        barColors.forEachIndexed { idx, col ->
            val bh = h * (0.12f + idx * 0.055f)
            drawRect(
                color = col,
                topLeft = Offset(w * (0.20f + idx * 0.11f), h * 0.54f - bh),
                size = Size(w * 0.07f, bh)
            )
        }
        // Red line chart on laptop
        val chartLine = Path().apply {
            moveTo(w * 0.18f, h * 0.44f)
            lineTo(w * 0.34f, h * 0.34f)
            lineTo(w * 0.46f, h * 0.38f)
            lineTo(w * 0.62f, h * 0.22f)
        }
        drawPath(
            chartLine,
            color = BrandRedPrimary,
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Laptop base
        val basePath = Path().apply {
            moveTo(w * 0.10f, h * 0.63f)
            lineTo(w * 0.72f, h * 0.63f)
            lineTo(w * 0.64f, h * 0.80f)
            lineTo(w * 0.02f, h * 0.80f)
            close()
        }
        drawPath(basePath, color = Color(0xFFB3C7E6))

        // Calculator foreground
        drawRoundRect(
            color = Color(0xFF283956),
            topLeft = Offset(w * 0.46f, h * 0.45f),
            size = Size(w * 0.28f, h * 0.42f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color(0xFFD8E9FF),
            topLeft = Offset(w * 0.49f, h * 0.48f),
            size = Size(w * 0.22f, h * 0.09f),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // Stack of gold coins on right
        for (i in 0..4) {
            val cy = h * (0.84f - i * 0.08f)
            drawOval(
                color = GoldCoinDark,
                topLeft = Offset(w * 0.72f, cy),
                size = Size(w * 0.22f, h * 0.10f)
            )
            drawOval(
                color = GoldCoinLight,
                topLeft = Offset(w * 0.72f, cy - 2f),
                size = Size(w * 0.22f, h * 0.08f)
            )
        }
    }
}

/**
 * Matches Screenshots 2-7 top curved banner header.
 */
@Composable
fun AbotalalSubScreenHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    showSubLogoTagline: Boolean = false,
    onLogoClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFEAF2FE))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Left white/ice glow
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFEAF3FF), Color(0xFFD6E6FC), Color(0xFF0A66DB))
                )
            )

            // Red wave edge underneath the blue sweep
            val redWave = Path().apply {
                moveTo(w * 0.05f, h * 0.90f)
                quadraticTo(w * 0.48f, h * 0.78f, w * 0.75f, h * 0.92f)
                quadraticTo(w * 0.90f, h * 0.98f, w, h * 0.88f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(redWave, color = BrandRedPrimary)

            // Main curved royal blue sweep on right side
            val blueSweep = Path().apply {
                moveTo(w * 0.36f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.86f)
                quadraticTo(w * 0.82f, h * 0.96f, w * 0.56f, h * 0.84f)
                quadraticTo(w * 0.34f, h * 0.72f, w * 0.44f, 0f)
                close()
            }
            drawPath(
                blueSweep,
                brush = Brush.linearGradient(
                    colors = listOf(BrandBlueBright, BrandBluePrimary, BrandBlueDeep),
                    start = Offset(w * 0.4f, 0f),
                    end = Offset(w, h)
                )
            )

            // Left smooth white/ice mask curve
            val leftWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.46f, 0f)
                quadraticTo(w * 0.34f, h * 0.55f, w * 0.56f, h * 0.83f)
                quadraticTo(w * 0.25f, h * 0.90f, 0f, h * 0.76f)
                close()
            }
            drawPath(
                leftWave,
                brush = Brush.verticalGradient(listOf(Color(0xFFF6FAFF), Color(0xFFE0ECFC)))
            )

            // Bottom subtle red ribbon line
            val ribbon = Path().apply {
                moveTo(w * 0.22f, h * 0.91f)
                quadraticTo(w * 0.58f, h * 0.80f, w, h * 0.86f)
                lineTo(w, h * 0.93f)
                quadraticTo(w * 0.60f, h * 0.87f, w * 0.22f, h * 0.94f)
                close()
            }
            drawPath(ribbon, color = BrandRedPrimary)
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left Brand Wordmark
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .clip(RoundedCornerShape(10.dp))
                        .then(if (onLogoClick != null) Modifier.clickable(onClick = onLogoClick) else Modifier),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AbotalalWordmark(compact = true)
                    if (showSubLogoTagline) {
                        Text(
                            text = "إدارة أعمالك .. بكل سهولة واحترافية",
                            color = BrandNavyText,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                // Right Screen Title + White Circular Badge
                Row(
                    modifier = Modifier.weight(0.54f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, Color(0xFFB5D4FF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = BrandBluePrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Matches Screenshot 1 bottom developer wave banner.
 */
@Composable
fun AbotalalDashboardFooter(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            val redWave = Path().apply {
                moveTo(0f, h * 0.24f)
                quadraticTo(w * 0.35f, 0f, w * 0.72f, h * 0.14f)
                quadraticTo(w * 0.88f, h * 0.20f, w, h * 0.04f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(redWave, color = BrandRedPrimary)

            val blueWave = Path().apply {
                moveTo(0f, h * 0.30f)
                quadraticTo(w * 0.36f, h * 0.08f, w * 0.74f, h * 0.22f)
                quadraticTo(w * 0.90f, h * 0.28f, w, h * 0.12f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                blueWave,
                brush = Brush.horizontalGradient(listOf(BrandBlueDeep, BrandBlueBright))
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 24.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "من تطوير وبرمجة",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp
                        )
                        Text(
                            text = "م/ ابوطلال",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                            .padding(5.dp)
                    )
                }

                Box(
                    Modifier
                        .width(1.5.dp)
                        .height(34.dp)
                        .background(Color.White.copy(alpha = 0.65f))
                )

                Text(
                    text = "نظام متكامل .. لنجاح أكبر",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

/**
 * Matches Screenshots 5-7 bottom curved blue/red footer strip.
 */
@Composable
fun AbotalalWaveFooter(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            val redBand = Path().apply {
                moveTo(0f, h * 0.12f)
                quadraticTo(w * 0.50f, h * 0.42f, w, h * 0.05f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(redBand, color = BrandRedPrimary)

            val blueBand = Path().apply {
                moveTo(0f, h * 0.24f)
                quadraticTo(w * 0.50f, h * 0.54f, w, h * 0.18f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                blueBand,
                brush = Brush.horizontalGradient(listOf(BrandBlueDeep, BrandBluePrimary, BrandBlueDeep))
            )
        }
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 8.dp),
            maxLines = 1
        )
    }
}

/**
 * Custom card matching Screenshots 3-7 with the slanted royal blue header tab on the top-right.
 */
@Composable
fun AbotalalTabCard(
    tabTitle: String,
    tabIcon: ImageVector,
    modifier: Modifier = Modifier,
    tabIsFullWidth: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val slantShape = GenericShape { size, _ ->
        moveTo(size.width * 0.12f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
        border = BorderStroke(1.dp, BrandBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (tabIsFullWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BlueHorizontalBrush)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tabIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tabTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(slantShape)
                                .background(BlueHorizontalBrush)
                                .padding(start = 24.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tabTitle,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                content = content
            )
        }
    }
}

/**
 * Glossy 3D gradient button matching Screenshots 2-7 action bars.
 */
@Composable
fun GlossyActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isRed: Boolean = false,
    enabled: Boolean = true,
    compactHorizontal: Boolean = false,
    verticalLayout: Boolean = true
) {
    val bgBrush = if (isRed) RedGradientBrush else BlueGradientBrush
    val shape = RoundedCornerShape(12.dp)

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .shadow(if (enabled) 4.dp else 0.dp, shape)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .then(if (!enabled) Modifier.background(Color.Black.copy(alpha = 0.25f)) else Modifier)
                .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                .padding(
                    horizontal = if (compactHorizontal) 8.dp else 10.dp,
                    vertical = if (verticalLayout) 7.dp else 10.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            if (verticalLayout) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = text,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = text,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        lineHeight = 14.sp
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = text,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = text,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AbotalalInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    textAlign: TextAlign = TextAlign.Start,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 42.dp)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, BrandBlueBorder, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = BrandBluePrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = BrandHintText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = textAlign
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                readOnly = readOnly,
                enabled = onClick == null,
                singleLine = singleLine,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = TextStyle(
                    fontFamily = CairoFontFamily,
                    color = BrandNavyText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    textAlign = textAlign
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailingText != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = trailingText,
                color = BrandMutedText,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun AbotalalDropdownSelector(
    selectedLabel: String,
    placeholder: String,
    options: List<String>,
    onSelect: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 42.dp)
                .clip(shape)
                .background(Color.White)
                .border(1.dp, BrandBlueBorder, shape)
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = selectedLabel.ifBlank { placeholder },
                color = if (selectedLabel.isBlank()) BrandHintText else BrandNavyText,
                fontWeight = if (selectedLabel.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = placeholder,
                tint = BrandBlueDark,
                modifier = Modifier.size(22.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color.White
        ) {
            if (options.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("لا توجد عناصر مضافة بعد", color = BrandHintText) },
                    onClick = { expanded = false }
                )
            } else {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                color = BrandNavyText,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(index, option)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Matches Screenshot 2 bottom navigation bar:
 * 5 tabs right-to-left: الرئيسية | المشتريات | المستودعات | التقارير | الإعدادات
 */
@Composable
fun AbotalalBottomNavBar(
    activeRoute: String,
    onNavigate: (String) -> Unit
) {
    data class NavTab(val route: String, val label: String, val icon: ImageVector)

    val tabs = listOf(
        NavTab("dashboard", "الرئيسية", Icons.Default.Home),
        NavTab("purchases", "المشتريات", Icons.Default.ShoppingCart),
        NavTab("warehouses", "المستودعات", Icons.Default.Warehouse),
        NavTab("reports", "التقارير", Icons.AutoMirrored.Filled.TrendingUp),
        NavTab("settings", "الإعدادات", Icons.Default.Settings)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(BlueGradientBrush)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, tab ->
                val isSelected = activeRoute == tab.route
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp, vertical = if (isSelected) 0.dp else 4.dp)
                        .clip(
                            if (isSelected) RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                            else RoundedCornerShape(8.dp)
                        )
                        .then(
                            if (isSelected) Modifier.background(RedGradientBrush)
                            else Modifier
                        )
                        .clickable { onNavigate(tab.route) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
                if (idx < tabs.lastIndex && !isSelected) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(Color.White.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

/**
 * Custom 3D-inspired illustration for Products empty state (clipboard + cardboard boxes + magnifier).
 */
@Composable
fun ProductsEmptyIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft shadow floor
        drawOval(
            color = Color(0x180052CC),
            topLeft = Offset(w * 0.12f, h * 0.78f),
            size = Size(w * 0.76f, h * 0.16f)
        )

        // Clipboard background
        drawRoundRect(
            color = BrandBluePrimary,
            topLeft = Offset(w * 0.38f, h * 0.12f),
            size = Size(w * 0.32f, h * 0.64f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.41f, h * 0.18f),
            size = Size(w * 0.26f, h * 0.54f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Clipboard clip
        drawRoundRect(
            color = BrandBlueDark,
            topLeft = Offset(w * 0.48f, h * 0.08f),
            size = Size(w * 0.12f, h * 0.08f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Lines on clipboard
        for (i in 0..3) {
            drawRoundRect(
                color = Color(0xFF9EC2FA),
                topLeft = Offset(w * 0.44f, h * (0.26f + i * 0.09f)),
                size = Size(w * 0.18f, h * 0.03f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Stacked cardboard boxes on left
        fun drawBox(x: Float, y: Float, bw: Float, bh: Float) {
            drawRoundRect(
                color = CardboardLight,
                topLeft = Offset(x, y),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRect(
                color = CardboardDark,
                topLeft = Offset(x + bw * 0.55f, y),
                size = Size(bw * 0.45f, bh)
            )
            drawRect(
                color = Color(0xFF8C5320).copy(alpha = 0.35f),
                topLeft = Offset(x + bw * 0.20f, y),
                size = Size(bw * 0.14f, bh * 0.35f)
            )
        }
        drawBox(w * 0.24f, h * 0.30f, w * 0.14f, h * 0.18f)
        drawBox(w * 0.16f, h * 0.50f, w * 0.17f, h * 0.24f)
        drawBox(w * 0.32f, h * 0.53f, w * 0.19f, h * 0.24f)

        // Magnifying glass on right
        val lensCenter = Offset(w * 0.64f, h * 0.48f)
        val radius = w * 0.11f
        drawCircle(
            color = Color(0xFFD8E9FF).copy(alpha = 0.7f),
            radius = radius,
            center = lensCenter
        )
        drawCircle(
            color = BrandBluePrimary,
            radius = radius,
            center = lensCenter,
            style = Stroke(width = 10f)
        )
        drawLine(
            color = BrandBlueDark,
            start = Offset(lensCenter.x + radius * 0.72f, lensCenter.y + radius * 0.72f),
            end = Offset(w * 0.80f, h * 0.76f),
            strokeWidth = 14f,
            cap = StrokeCap.Round
        )
    }
}
