package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ExamHistory
import com.example.data.model.ThemeMode
import com.example.data.model.UserRole
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.EnglishFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MidnightNavyMid
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBlack

@Composable
fun OrgLogoImage(
    size: Dp,
    modifier: Modifier = Modifier,
    isCircle: Boolean = false
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(size * 0.22f)
    Image(
        painter = painterResource(id = R.drawable.org_logo),
        contentDescription = "রাহাত অ্যাডমিশন লোগো",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), shape)
    )
}

@Composable
fun RoleBadge(
    role: UserRole,
    modifier: Modifier = Modifier
) {
    val bg = when (role) {
        UserRole.SUPER_ADMIN -> MaterialTheme.colorScheme.secondaryContainer
        UserRole.ADMIN -> MaterialTheme.colorScheme.primaryContainer
        UserRole.MEMBER -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = when (role) {
        UserRole.SUPER_ADMIN -> MaterialTheme.colorScheme.onSecondaryContainer
        UserRole.ADMIN -> MaterialTheme.colorScheme.onPrimaryContainer
        UserRole.MEMBER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = role.labelBn,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun BengaliEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_state_action")
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    size: Dp = 84.dp,
    strokeWidth: Dp = 9.dp,
    centerTop: String,
    centerBottom: String,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "ring_progress"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = MaterialTheme.colorScheme.secondary
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTop,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = centerBottom,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ThemeSelectorRow(
    selectedTheme: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = ThemeMode.entries.chunked(2)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        rows.forEach { rowModes ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowModes.forEach { mode ->
                    val selected = mode == selectedTheme
                    val icon = when (mode) {
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                        ThemeMode.AMOLED -> Icons.Outlined.Contrast
                        ThemeMode.SEPIA -> Icons.Outlined.MenuBook
                    }
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(mode) }
                            .testTag("theme_btn_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.labelBn,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = mode.labelBn,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExamTrendChart(
    history: List<ExamHistory>,
    modifier: Modifier = Modifier
) {
    if (history.isEmpty()) {
        BengaliEmptyState(
            icon = Icons.Outlined.MenuBook,
            title = "এখনো কোনো পরীক্ষার রেকর্ড নেই",
            subtitle = "প্রথম পরীক্ষা শেষ করলেই গত ৩০টি পরীক্ষার ফলাফলের গ্রাফ এখানে দেখা যাবে।"
        )
        return
    }
    val ordered = history.take(30).reversed()
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val errorColor = MaterialTheme.colorScheme.error

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "গত ${ordered.size}টি পরীক্ষার স্কোর ট্রেন্ড",
                    style = MaterialTheme.typography.titleSmall
                )
                val avgPct = ordered.map { if (it.maxScore > 0) (it.score / it.maxScore * 100.0) else 0.0 }.average()
                Text(
                    text = "গড় %.0f%%".format(avgPct),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(14.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val h = size.height
                val w = size.width
                // Draw subtle horizontal guide lines
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = h * (1f - frac)
                    drawLine(
                        color = gridColor.copy(alpha = 0.6f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                val barSlot = w / ordered.size.coerceAtLeast(1)
                val barWidth = (barSlot * 0.62f).coerceIn(4.dp.toPx(), 24.dp.toPx())
                ordered.forEachIndexed { idx, exam ->
                    val pct = if (exam.maxScore > 0) (exam.score / exam.maxScore).toFloat().coerceIn(0f, 1f) else 0f
                    val bh = (pct * h).coerceAtLeast(4.dp.toPx())
                    val x = idx * barSlot + (barSlot - barWidth) / 2f
                    val barBrush: Brush = when {
                        pct >= 0.75f -> Brush.verticalGradient(listOf(primaryColor, primaryColor.copy(alpha = 0.68f)))
                        pct >= 0.45f -> Brush.verticalGradient(listOf(ChampagneGold, accentColor.copy(alpha = 0.78f)))
                        else -> Brush.verticalGradient(listOf(errorColor, errorColor.copy(alpha = 0.65f)))
                    }
                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(x, h - bh),
                        size = Size(barWidth, bh),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
                // Trend polyline overlay for executive readability
                if (ordered.size >= 2) {
                    val linePath = Path()
                    ordered.forEachIndexed { idx, exam ->
                        val pct = if (exam.maxScore > 0) (exam.score / exam.maxScore).toFloat().coerceIn(0f, 1f) else 0f
                        val cx = idx * barSlot + barSlot / 2f
                        val cy = h - (pct * h).coerceAtLeast(4.dp.toPx())
                        if (idx == 0) linePath.moveTo(cx, cy) else linePath.lineTo(cx, cy)
                    }
                    drawPath(
                        path = linePath,
                        color = ChampagneGold,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    ordered.forEachIndexed { idx, exam ->
                        val pct = if (exam.maxScore > 0) (exam.score / exam.maxScore).toFloat().coerceIn(0f, 1f) else 0f
                        val cx = idx * barSlot + barSlot / 2f
                        val cy = h - (pct * h).coerceAtLeast(4.dp.toPx())
                        drawCircle(color = CleanWhite, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
                        drawCircle(color = MidnightNavy, radius = 2.dp.toPx(), center = Offset(cx, cy))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendDot(color = primaryColor, label = "৭৫%+")
                ChartLegendDot(color = ChampagneGold, label = "৪৫–৭৪%")
                ChartLegendDot(color = errorColor, label = "<৪৫%")
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SubjectDonutChart(
    englishTotal: Long,
    banglaTotal: Long,
    gkTotal: Long,
    modifier: Modifier = Modifier
) {
    val total = (englishTotal + banglaTotal + gkTotal).coerceAtLeast(1L)
    val hasData = (englishTotal + banglaTotal + gkTotal) > 0L
    val enFrac = if (hasData) englishTotal.toFloat() / total else 0.34f
    val bnFrac = if (hasData) banglaTotal.toFloat() / total else 0.33f
    val gkFrac = if (hasData) gkTotal.toFloat() / total else 0.33f

    val enColor = MaterialTheme.colorScheme.primary
    val bnColor = ChampagneGold
    val gkColor = BurgundyRoyal

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(92.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 12.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    var start = -90f
                    val slices = listOf(enFrac to enColor, bnFrac to bnColor, gkFrac to gkColor)
                    slices.forEach { (frac, color) ->
                        val sweep = (frac * 360f).coerceAtLeast(0f)
                        if (sweep > 0.5f) {
                            drawArc(
                                color = if (hasData) color else color.copy(alpha = 0.25f),
                                startAngle = start,
                                sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        start += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (hasData) "${englishTotal + banglaTotal + gkTotal}" else "0",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = EnglishFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "প্রশ্ন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = "বিষয়ভিত্তিক অনুশীলন অনুপাত",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                ChartLegendRow(enColor, "English", englishTotal, if (hasData) (enFrac * 100).toInt() else 0)
                ChartLegendRow(bnColor, "বাংলা", banglaTotal, if (hasData) (bnFrac * 100).toInt() else 0)
                ChartLegendRow(gkColor, "সাধারণ জ্ঞান", gkTotal, if (hasData) (gkFrac * 100).toInt() else 0)
            }
        }
    }
}

@Composable
private fun ChartLegendRow(color: Color, label: String, count: Long, pct: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            text = "$count ($pct%)",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun LuxuryHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    ChampagneGold.copy(alpha = 0.65f),
                    ChampagneGold.copy(alpha = 0.16f),
                    BurgundyRoyal.copy(alpha = 0.45f)
                )
            )
        ),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(MidnightNavy, MidnightNavyMid, ObsidianBlack)
                    )
                )
        ) {
            // Subtle luxury burgundy accent glow in corner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(BurgundyRoyal.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(900f, 60f),
                            radius = 520f
                        )
                    )
            )
            content()
        }
    }
}

@Composable
fun BrandWordmarkBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = BurgundyRoyal.copy(alpha = 0.9f),
        border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.75f)),
        modifier = modifier
    ) {
        Text(
            text = if (compact) "ULTIMATE" else "PRO ULTIMATE",
            fontFamily = EnglishFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 9.sp else 10.sp,
            letterSpacing = 1.2.sp,
            color = GoldBright,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun SubjectProgressBar(
    label: String,
    correct: Long,
    total: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    val pct = if (total > 0) (correct.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = "$correct/$total (${(pct * 100).toInt()}%)",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.78f)))
                    )
            )
        }
    }
}

@Composable
fun PrimaryGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        border = if (enabled) BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.45f)) else null,
        modifier = modifier.height(50.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Physical tabbed luxury folder card resembling a layered premium dossier/folder.
 */
@Composable
fun LuxuryFolderCard(
    title: String,
    subtitle: String,
    tabLabel: String,
    badge: String,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    highlightBorder: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 16.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
            .clickable(onClick = onClick)
    ) {
        // Raised physical folder tab ear
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = accentColor,
                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 12.dp),
                border = BorderStroke(
                    width = if (highlightBorder) 1.dp else 0.75.dp,
                    color = ChampagneGold.copy(alpha = if (highlightBorder) 0.85f else 0.45f)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ChampagneGold)
                    )
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = EnglishFontFamily),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CleanWhite,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (badge.isNotBlank()) {
                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.4f)),
                    modifier = Modifier.padding(bottom = 3.dp, end = 6.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Main layered folder body
        Surface(
            shape = RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 3.dp,
            border = BorderStroke(
                width = if (highlightBorder) 1.4.dp else 1.dp,
                color = if (highlightBorder) ChampagneGold.copy(alpha = 0.8f) else accentColor.copy(alpha = 0.35f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                // Inner metallic top crease mimicking a folder spine
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accentColor, ChampagneGold.copy(alpha = 0.8f), accentColor.copy(alpha = 0.35f))
                            )
                        )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(accentColor, accentColor.copy(alpha = 0.78f))
                                )
                            )
                            .border(1.dp, ChampagneGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = CleanWhite,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (progress != null) {
                            Spacer(Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(listOf(accentColor, ChampagneGold))
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

