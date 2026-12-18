package com.saathi.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saathi.core.CardKind
import com.saathi.core.Lang

/** Pick English or Hindi text for the current language. */
fun tr(lang: Lang, en: String, hi: String): String = if (lang == Lang.HI) hi else en

fun accent(kind: CardKind): Color = when (kind) {
    CardKind.OK -> Brand.Ok
    CardKind.WARN -> Brand.Warn
    CardKind.INFO -> Brand.Info
}

fun tint(kind: CardKind): Color = when (kind) {
    CardKind.OK -> Brand.OkBg
    CardKind.WARN -> Brand.WarnBg
    CardKind.INFO -> Brand.InfoBg
}

/** White rounded card used across the Money / Shield / Help tabs. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .border(BorderStroke(1.dp, Brand.Line), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) { content() }
}

@Composable
fun PanelTitle(text: String, sub: String? = null) {
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Brand.Navy)
    if (sub != null) Text(sub, fontSize = 12.sp, color = Brand.Muted)
    Spacer(Modifier.height(8.dp))
}

/** Card with a coloured left edge, like the pitch demo screens. */
@Composable
fun AccentCard(title: String, lines: List<String>, kind: CardKind) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .height(IntrinsicSize.Min)
            .background(tint(kind), RoundedCornerShape(10.dp))
            .border(BorderStroke(1.dp, accent(kind).copy(alpha = 0.35f)), RoundedCornerShape(10.dp))
    ) {
        Box(
            Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accent(kind), RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
        )
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF14213D))
            Spacer(Modifier.height(4.dp))
            lines.forEach { Text(it, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp), color = Color(0xFF26324D)) }
        }
    }
}

@Composable
fun Pill(text: String, color: Color, textColor: Color = Color.White, onClick: (() -> Unit)? = null) {
    val base = Modifier.background(color, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)
    Text(text, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = if (onClick != null) base.clickable { onClick() } else base)
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Brand.Navy)
    ) { Text(text, fontSize = 14.sp) }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Brand.Cyan)
    ) { Text(text, fontSize = 13.sp, color = Color(0xFF0078A8)) }
}

@Composable
fun KeyValue(k: String, v: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(k, fontSize = 13.sp, color = Brand.Muted, modifier = Modifier.weight(1f))
        Text(v, fontSize = 13.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, color = Color(0xFF14213D))
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color = Brand.Cyan) {
    val f = if (fraction < 0f) 0f else if (fraction > 1f) 1f else fraction
    Box(Modifier.fillMaxWidth().height(10.dp).background(Brand.Line, CircleShape)) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(color, CircleShape))
    }
}

/** Weekly earnings as bars, the last bar is "this week". The dashed line is the 12-week average. */
@Composable
fun EarningsChart(values: List<Int>, average: Int, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        if (values.isEmpty()) return@Canvas
        val max = maxOf(values.maxOrNull() ?: 1, average).toFloat()
        val n = values.size
        val gap = 6.dp.toPx()
        val bw = (size.width - gap * (n - 1)) / n
        values.forEachIndexed { i, v ->
            val h = size.height * (v / max)
            val color = if (i == n - 1) Brand.Cyan else Brand.Navy.copy(alpha = 0.30f)
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (bw + gap), size.height - h),
                size = Size(bw, h),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
        val y = size.height * (1f - average / max)
        drawLine(
            color = Brand.Warn,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
        )
    }
}

@Composable
fun Dot(on: Boolean, color: Color = Brand.Ok) {
    Box(Modifier.width(14.dp).height(14.dp).background(if (on) color else Brand.Line, CircleShape), contentAlignment = Alignment.Center) {}
}
