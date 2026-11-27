package com.example.abyte

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.Typography
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val navy = Color(0xFF0E1B48)
private val rose = Color(0xFFC18DB4)
private val blush = Color(0xFFE2CAD8)
private val blue = Color(0xFF87A7D0)
private val slate = Color(0xFF27425D)
private val midnight = Color(0xFF0E1F2F)

private val Day = lightColorScheme(
    primary = navy, onPrimary = Color.White, primaryContainer = blush, onPrimaryContainer = navy,
    secondary = slate, secondaryContainer = blue, onSecondaryContainer = navy,
    background = Color(0xFFFCF8FC), onBackground = navy, surface = Color.White,
    onSurface = navy, surfaceVariant = Color(0xFFF3E5EF), onSurfaceVariant = Color(0xFF52617B), outline = Color(0xFFDDDCE8),
)
private val Night = darkColorScheme(
    primary = blush, onPrimary = navy, primaryContainer = slate, onPrimaryContainer = Color.White,
    secondary = blue, secondaryContainer = navy, onSecondaryContainer = blush,
    background = midnight, onBackground = blush, surface = Color(0xFF1B334B),
    onSurface = Color(0xFFF9EDF6), surfaceVariant = slate, onSurfaceVariant = Color(0xFFD3E3F4), outline = Color(0xFF6982A0),
)

@Composable
fun ByteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) Night else Day, typography = byteTypography, content = content)
}

private val defaultTypography = Typography()
private val byteTypography = defaultTypography.run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = FontFamily.Serif),
        displayMedium = displayMedium.copy(fontFamily = FontFamily.Serif),
        displaySmall = displaySmall.copy(fontFamily = FontFamily.Serif),
        headlineLarge = headlineLarge.copy(fontFamily = FontFamily.Serif),
        headlineMedium = headlineMedium.copy(fontFamily = FontFamily.Serif, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontFamily = FontFamily.Serif),
        titleLarge = titleLarge.copy(fontFamily = FontFamily.Serif, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontFamily = FontFamily.Serif, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
        titleSmall = titleSmall.copy(fontFamily = FontFamily.Serif),
        bodyLarge = bodyLarge.copy(fontFamily = FontFamily.Serif, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = bodyMedium.copy(fontFamily = FontFamily.Serif, fontSize = 15.sp, lineHeight = 22.sp),
        bodySmall = bodySmall.copy(fontFamily = FontFamily.Serif, fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = labelLarge.copy(fontFamily = FontFamily.Serif),
        labelMedium = labelMedium.copy(fontFamily = FontFamily.Serif),
        labelSmall = labelSmall.copy(fontFamily = FontFamily.Serif),
    )
}

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .imePadding().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content,
        )
    }
}

@Composable
fun Brand(large: Boolean = false) {
    Text("Byte", fontFamily = FontFamily(Font(R.font.press_start_2p)),
        fontSize = if (large) 40.sp else 18.sp, color = MaterialTheme.colorScheme.primary)
}

@Composable
fun Heading(text: String) = Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

@Composable
fun SectionTitle(text: String) = Text(text, style = MaterialTheme.typography.titleMedium)

@Composable
fun SupportingText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun Art(id: Int, modifier: Modifier) {
    val bitmap = ImageBitmap.imageResource(id)
    Image(remember(bitmap) { BitmapPainter(bitmap, filterQuality = FilterQuality.None) }, null, modifier)
}

@Composable
fun Tile(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    BytePanel(onClick = onClick, content = content)

@Composable
fun Field(label: String, value: String, change: (String) -> Unit, singleLine: Boolean = true) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = singleLine, shape = RoundedCornerShape(13.dp))
}

@Composable
fun Choice(label: String, value: String, options: List<String>, select: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("$label · $value ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (option in options) DropdownMenuItem(text = { Text(option) }, onClick = {
                select(option)
                open = false
            })
        }
    }
}

@Composable
fun ByteButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
               variant: String = "rose", content: @Composable RowScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background == midnight
    val fill = when (variant) {
        "soft" -> if (dark) blue else blush
        "blue" -> if (dark) blue else Color(0xFFDBE8F7)
        else -> rose
    }
    Button(onClick, modifier, enabled, shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = fill, contentColor = navy),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp), content = content)
}

@Composable
fun Eyebrow(text: String) {
    Text(text, fontSize = 11.sp, letterSpacing = 1.7.sp, fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun PixelTagline() {
    Text("stay on track,\nbyte at a time", fontFamily = FontFamily(Font(R.font.press_start_2p)),
        fontSize = 11.sp, lineHeight = 22.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        color = MaterialTheme.colorScheme.primary)
}

@Composable
fun BytePanel(modifier: Modifier = Modifier, kind: String = "card", onClick: (() -> Unit)? = null,
              content: @Composable ColumnScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background == midnight
    val shape = RoundedCornerShape(if (kind == "points") 24.dp else 19.dp)
    val fill = when (kind) {
        "points" -> if (dark) SolidColor(Color(0xFF263C57)) else Brush.linearGradient(listOf(blush, Color(0xFFD0DFF3)))
        "gem" -> SolidColor(if (dark) Color(0xFF253B58) else Color(0xFFE8EFFB))
        "hero" -> SolidColor(if (dark) slate else blush)
        else -> SolidColor(MaterialTheme.colorScheme.surface)
    }
    val border = when {
        dark -> Color(0xFF48627F)
        kind == "gem" -> Color(0xFFC6D9F1)
        kind == "points" -> Color(0xFFD8BDD2)
        else -> Color(0xFFEADCE8)
    }
    Box(modifier.fillMaxWidth().clip(shape).background(fill).border(1.dp, border, shape)
        .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))) {
        if (kind == "deadline") Box(Modifier.align(Alignment.CenterStart).matchParentSize().drawBehind {
            drawRect(rose, size = androidx.compose.ui.geometry.Size(5.dp.toPx(), size.height))
        })
        Column(Modifier.padding(if (kind == "points") 20.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}
@Composable
fun Pill(text: String, tint: Color? = null) {
    val dark = MaterialTheme.colorScheme.background == midnight
    Surface(shape = RoundedCornerShape(9.dp), color = tint?.copy(alpha = 0.25f) ?: if (dark) Color(0xFF41617E) else Color(0xFFE8EFFA),
        contentColor = if (dark) blush else navy) {
        Text(text, Modifier.padding(horizontal = 9.dp, vertical = 5.dp), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun SearchField(hint: String, value: String, change: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(value, change, modifier.fillMaxWidth(), placeholder = { Text(hint, style = MaterialTheme.typography.bodySmall) },
        singleLine = true, shape = RoundedCornerShape(13.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
        ))
}

@Composable
fun HeaderButton(symbol: String, label: String, onClick: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background == midnight
    Surface(
        onClick = onClick, modifier = Modifier.size(46.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (dark) Color(0xFF2A4966) else blush,
        contentColor = if (dark) Color(0xFFF7E6F2) else navy,
    ) {
        Box(Modifier.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
            Text(symbol, fontSize = 20.sp)
        }
    }
}
@Composable
fun PersonIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        drawCircle(color, radius = unit * 4f, center = Offset(size.width / 2f, unit * 6f))
        drawRoundRect(color, topLeft = Offset(size.width / 2f - unit * 8f, unit * 12f),
            size = androidx.compose.ui.geometry.Size(unit * 16f, unit * 9f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * 4f))
    }
}