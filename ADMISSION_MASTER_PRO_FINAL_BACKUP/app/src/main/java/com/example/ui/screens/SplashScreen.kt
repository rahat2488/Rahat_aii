package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.OrgLogoImage
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.EnglishFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight luxury splash screen tailored for Midnight Navy + Obsidian Black +
 * Champagne Gold + Burgundy identity. Runs smoothly even on 4GB RAM devices.
 */
@Composable
fun PremiumSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.82f) }
    val contentAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
            launch {
                contentAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
            launch {
                barProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
                )
                delay(120L)
                onFinished()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MidnightNavy,
                        ObsidianBlack,
                        Color(0xFF06080D)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("premium_splash_screen")
    ) {
        // Subtle architectural glow & hairline crest rings (cached once per layout size)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val center = Offset(size.width * 0.5f, size.height * 0.41f)
                    val goldRadius = size.minDimension * 0.58f
                    val goldBrush = Brush.radialGradient(
                        colors = listOf(
                            ChampagneGold.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = goldRadius
                    )
                    val burgundyCenter = Offset(size.width * 0.88f, size.height * 0.16f)
                    val burgundyRadius = size.minDimension * 0.46f
                    val burgundyBrush = Brush.radialGradient(
                        colors = listOf(
                            BurgundyRoyal.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = burgundyCenter,
                        radius = burgundyRadius
                    )
                    val innerRingRadius = size.minDimension * 0.26f
                    val outerRingRadius = size.minDimension * 0.34f
                    val innerStroke = Stroke(width = 1.2.dp.toPx())
                    val outerStroke = Stroke(width = 1.dp.toPx())
                    val innerColor = ChampagneGold.copy(alpha = 0.14f)
                    val outerColor = ChampagneGold.copy(alpha = 0.08f)

                    onDrawBehind {
                        drawCircle(brush = goldBrush, radius = goldRadius, center = center)
                        drawCircle(brush = burgundyBrush, radius = burgundyRadius, center = burgundyCenter)
                        drawCircle(color = innerColor, radius = innerRingRadius, center = center, style = innerStroke)
                        drawCircle(color = outerColor, radius = outerRingRadius, center = center, style = outerStroke)
                    }
                }
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp)
                .alpha(contentAlpha.value)
        ) {
            Spacer(Modifier.weight(1f))

            Surface(
                shape = RoundedCornerShape(30.dp),
                color = ObsidianBlack.copy(alpha = 0.65f),
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(GoldBright, ChampagneGold.copy(alpha = 0.35f), BurgundyRoyal.copy(alpha = 0.7f)))
                ),
                modifier = Modifier
                    .scale(logoScale.value)
                    .padding(6.dp)
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    OrgLogoImage(size = 88.dp)
                }
            }

            Spacer(Modifier.height(26.dp))

            Text(
                text = "ADMISSION MASTER PRO",
                fontFamily = EnglishFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                letterSpacing = 1.8.sp,
                color = CleanWhite,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = BurgundyRoyal.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f))
            ) {
                Text(
                    text = "ULTIMATE EDITION",
                    fontFamily = EnglishFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 2.4.sp,
                    color = GoldBright,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            // Fine gold hairline rule
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, ChampagneGold, Color.Transparent)
                        )
                    )
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "প্রিমিয়াম ভর্তি ও বিসিএস প্রস্তুতি",
                fontFamily = BengaliFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = ChampagneGold.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "রাহাত অ্যাডমিশন • AI পাওয়ার্ড মডেল টেস্ট ও OMR সিস্টেম",
                style = MaterialTheme.typography.bodySmall,
                color = CleanWhite.copy(alpha = 0.68f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.weight(1f))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("DU", "RU", "CU", "JU", "GST", "BCS").forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CleanWhite.copy(alpha = 0.06f),
                        border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = tag,
                            fontFamily = EnglishFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = CleanWhite.copy(alpha = 0.78f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            LinearProgressIndicator(
                progress = { barProgress.value },
                color = ChampagneGold,
                trackColor = CleanWhite.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(Modifier.height(18.dp))
        }
    }
}
