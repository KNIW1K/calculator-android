package com.example.calculator
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
data class CalcPalette(
val id: String,
val title: String,
val background: Color,
val surface: Color,
val accent: Color,
val text: Color = Color(0xFFF5F5F7),
val muted: Color = Color(0xFF9A9AA2)
)
private val CalcPalettes = listOf(
CalcPalette("mono", "Чёрно-серый", Color(0xFF0E0E10), Color(0xFF1F1F23), Color(0xFF9E9EA8)),
CalcPalette("oled", "Чистый чёрный", Color(0xFF000000), Color(0xFF18181A), Color(0xFFB5B5BE)),
CalcPalette("amber", "Янтарный", Color(0xFF0D0E11), Color(0xFF1E2026), Color(0xFFFF9F1C)),
CalcPalette("crimson", "Рубиновый", Color(0xFF110D0F), Color(0xFF241B1F), Color(0xFFE5484D)),
CalcPalette("rose", "Розовый", Color(0xFF110D11), Color(0xFF241B23), Color(0xFFEC5B99)),
CalcPalette("coral", "Коралловый", Color(0xFF110E0D), Color(0xFF251E1B), Color(0xFFFF785A)),
CalcPalette("gold", "Золотой", Color(0xFF110F0B), Color(0xFF242017), Color(0xFFE3B341)),
CalcPalette("lime", "Лаймовый", Color(0xFF0D110B), Color(0xFF1C2418), Color(0xFF8CD147)),
CalcPalette("emerald", "Изумрудный", Color(0xFF0B110F), Color(0xFF182420), Color(0xFF2CC295)),
CalcPalette("mint", "Мятный", Color(0xFF0B1111), Color(0xFF172424), Color(0xFF38CFC2)),
CalcPalette("cyan", "Бирюзовый", Color(0xFF0B1013), Color(0xFF172229), Color(0xFF22B8CF)),
CalcPalette("ocean", "Синий", Color(0xFF0B0F14), Color(0xFF18202B), Color(0xFF4C9AFF)),
CalcPalette("indigo", "Индиго", Color(0xFF0D0D14), Color(0xFF1D1D2C), Color(0xFF748FFC)),
CalcPalette("violet", "Фиолетовый", Color(0xFF100D14), Color(0xFF221B2B), Color(0xFF9775FA)),
CalcPalette("plum", "Сливовый", Color(0xFF120C11), Color(0xFF261A24), Color(0xFFD663A8)),
CalcPalette("coffee", "Кофейный", Color(0xFF110E0C), Color(0xFF241E1A), Color(0xFFC49A76))
)
private const val PREFS_NAME = "calc_settings"
private const val KEY_PALETTE = "palette_id"
class MainActivity : ComponentActivity() {
override fun onCreate(savedInstanceState: Bundle?) {
enableEdgeToEdge(
statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
)
super.onCreate(savedInstanceState)
setContent {
val context = LocalContext.current
val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
var paletteId by remember {
mutableStateOf(prefs.getString(KEY_PALETTE, CalcPalettes.first().id) ?: CalcPalettes.first().id)
}
val palette = CalcPalettes.firstOrNull { it.id == paletteId } ?: CalcPalettes.first()
MaterialTheme(
colorScheme = darkColorScheme(
background = palette.background,
surface = palette.surface,
onBackground = palette.text,
onSurface = palette.text
)
) {
Surface(
modifier = Modifier.fillMaxSize(),
color = palette.background
) {
CalculatorScreen(
palette = palette,
onSelectPalette = { selected ->
paletteId = selected.id
prefs.edit().putString(KEY_PALETTE, selected.id).apply()
}
)
}
}
}
}
}
@Composable
private fun CalculatorScreen(
palette: CalcPalette,
onSelectPalette: (CalcPalette) -> Unit
) {
val engine = remember { CalculatorEngine() }
var state by remember { mutableStateOf(CalcState()) }
var showSettings by remember { mutableStateOf(false) }
var showScientific by remember { mutableStateOf(false) }
val scientificRows = listOf(
listOf("sin", "cos", "tan", "√"),
listOf("(", ")", "xʸ", "n!")
)
val mainRows = listOf(
listOf("AC", "⌫", "%", "÷"),
listOf("7", "8", "9", "×"),
listOf("4", "5", "6", "−"),
listOf("1", "2", "3", "+"),
listOf("SCI", "0", ".", "=")
)
val accentLabels = setOf("AC", "⌫", "%", "÷", "×", "−", "+")
BoxWithConstraints(
modifier = Modifier
.fillMaxSize()
.systemBarsPadding()
) {
val density = LocalDensity.current
val petSizeDp = 46.dp
val dockSizeDp = 54.dp
val petSizePx = with(density) { petSizeDp.toPx() }
val dockSizePx = with(density) { dockSizeDp.toPx() }
val topPadPx = with(density) { 12.dp.toPx() }
val sidePadPx = with(density) { 20.dp.toPx() }
val bottomPadPx = with(density) { 12.dp.toPx() }
val screenW = constraints.maxWidth.toFloat().coerceAtLeast(petSizePx + 1f)
val screenH = constraints.maxHeight.toFloat().coerceAtLeast(petSizePx + 1f)
val maxX = (screenW - petSizePx).coerceAtLeast(0f)
val maxY = (screenH - petSizePx).coerceAtLeast(0f)
val dockX = (screenW - sidePadPx - dockSizePx).coerceAtLeast(0f)
val dockY = topPadPx
val dockPetX = dockX + (dockSizePx - petSizePx) * 0.5f
val dockPetY = dockY + (dockSizePx - petSizePx) * 0.5f
val keypadRowsCount = if (showScientific) 7f else 5f
val keypadHeightPx = with(density) { (keypadRowsCount * 56f).dp.toPx() }
val keypadTopPx = (screenH - bottomPadPx - keypadHeightPx).coerceIn(0f, maxY)
val keypadBottomPx = (screenH - bottomPadPx - petSizePx).coerceIn(keypadTopPx, maxY)
var petX by remember { mutableFloatStateOf(sidePadPx) }
var petY by remember { mutableFloatStateOf((keypadTopPx + keypadBottomPx) * 0.5f) }
var velX by remember { mutableFloatStateOf(with(density) { 95.dp.toPx() }) }
var velY by remember { mutableFloatStateOf(with(density) { 42.dp.toPx() }) }
var isDragging by remember { mutableStateOf(false) }
var isThrown by remember { mutableStateOf(false) }
var isDocked by remember { mutableStateOf(false) }
var facingRight by remember { mutableStateOf(true) }
var hopTime by remember { mutableFloatStateOf(0f) }
val walkSpeed = with(density) { 95.dp.toPx() }
val maxThrowSpeed = with(density) { 1900.dp.toPx() }
val snapDist = with(density) { 48.dp.toPx() }
LaunchedEffect(screenW, screenH, keypadTopPx, keypadBottomPx) {
var lastNs = 0L
while (true) {
withFrameNanos { nowNs ->
if (lastNs != 0L) {
val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
if (isDragging) {
hopTime = 0f
} else if (isDocked) {
petX = dockPetX
petY = dockPetY
hopTime = 0f
} else if (isThrown) {
petX += velX * dt
petY += velY * dt
val damping = Math.pow(0.28, dt.toDouble()).toFloat()
velX *= damping
velY *= damping
if (petX < 0f) {
petX = 0f
velX = abs(velX) * 0.78f
} else if (petX > maxX) {
petX = maxX
velX = -abs(velX) * 0.78f
}
if (petY < 0f) {
petY = 0f
velY = abs(velY) * 0.78f
} else if (petY > maxY) {
petY = maxY
velY = -abs(velY) * 0.78f
}
val dDock = hypot(
(petX + petSizePx * 0.5f) - (dockX + dockSizePx * 0.5f),
(petY + petSizePx * 0.5f) - (dockY + dockSizePx * 0.5f)
)
if (dDock < snapDist * 0.85f) {
isDocked = true
isThrown = false
velX = 0f
velY = 0f
petX = dockPetX
petY = dockPetY
} else if (hypot(velX, velY) < walkSpeed * 1.15f) {
isThrown = false
velX = if (velX >= 0f) walkSpeed else -walkSpeed
velY = if (velY >= 0f) walkSpeed * 0.45f else -walkSpeed * 0.45f
}
if (abs(velX) > 4f) facingRight = velX > 0f
} else {
hopTime += dt
petX += velX * dt
petY += velY * dt
if (petX < sidePadPx) {
petX = sidePadPx
velX = abs(walkSpeed)
} else if (petX > (maxX - sidePadPx).coerceAtLeast(sidePadPx)) {
petX = (maxX - sidePadPx).coerceAtLeast(sidePadPx)
velX = -abs(walkSpeed)
}
if (petY < keypadTopPx) {
petY += (keypadTopPx - petY) * (dt * 6f).coerceAtMost(1f)
velY = abs(velY)
} else if (petY > keypadBottomPx) {
petY = keypadBottomPx
velY = -abs(velY)
}
facingRight = velX >= 0f
}
}
lastNs = nowNs
}
}
}
Column(
modifier = Modifier
.fillMaxSize()
.padding(horizontal = 8.dp, vertical = 12.dp),
verticalArrangement = Arrangement.spacedBy(0.dp)
) {
Row(
modifier = Modifier
.fillMaxWidth()
.padding(horizontal = 12.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Box(
modifier = Modifier
.size(44.dp)
.clip(CircleShape)
.clickable { showSettings = true },
contentAlignment = Alignment.Center
) {
Text(text = "⚙", color = palette.muted, fontSize = 20.sp)
}
Box(
modifier = Modifier
.size(dockSizeDp)
.clip(CircleShape)
.background(palette.surface.copy(alpha = 0.72f))
.border(
width = if (isDocked) 2.dp else 1.dp,
color = if (isDocked) palette.accent else palette.muted.copy(alpha = 0.45f),
shape = CircleShape
),
contentAlignment = Alignment.Center
) {
if (!isDocked) {
Text(
text = "⌂",
color = palette.muted.copy(alpha = 0.7f),
fontSize = 20.sp
)
}
}
}
Column(
modifier = Modifier
.weight(1f)
.fillMaxWidth()
.padding(horizontal = 12.dp),
verticalArrangement = Arrangement.Bottom,
horizontalAlignment = Alignment.End
) {
if (state.expression.isNotEmpty()) {
Text(
text = state.expression,
color = palette.muted,
fontSize = 26.sp,
lineHeight = 32.sp,
textAlign = TextAlign.End,
maxLines = 2
)
Spacer(modifier = Modifier.height(6.dp))
}
Text(
text = state.display,
color = palette.text,
fontSize = 62.sp,
lineHeight = 68.sp,
fontWeight = FontWeight.Medium,
textAlign = TextAlign.End,
maxLines = 3
)
}
Spacer(modifier = Modifier.height(6.dp))
AnimatedVisibility(
visible = showScientific,
enter = expandVertically() + fadeIn(),
exit = shrinkVertically() + fadeOut()
) {
Column(modifier = Modifier.fillMaxWidth()) {
scientificRows.forEach { row ->
Row(modifier = Modifier.fillMaxWidth()) {
row.forEach { label ->
Box(
modifier = Modifier
.weight(1f)
.height(46.dp)
.clip(RoundedCornerShape(14.dp))
.clickable {
state = when (label) {
"xʸ" -> engine.onToken(state, "^")
"√" -> engine.onToken(state, "sqrt")
"n!" -> engine.onToken(state, "!")
else -> engine.onToken(state, label)
}
},
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = palette.muted,
fontSize = 18.sp,
fontWeight = FontWeight.Medium
)
}
}
}
}
}
}
mainRows.forEach { row ->
Row(
modifier = Modifier.fillMaxWidth(),
verticalAlignment = Alignment.CenterVertically
) {
row.forEach { label ->
when (label) {
"=" -> {
Box(
modifier = Modifier
.weight(1f)
.height(58.dp)
.clip(RoundedCornerShape(16.dp))
.clickable { state = engine.onEquals(state) },
contentAlignment = Alignment.Center
) {
Box(
modifier = Modifier
.size(52.dp)
.clip(CircleShape)
.background(palette.accent),
contentAlignment = Alignment.Center
) {
Text(
text = "=",
color = Color(0xFF0E0E10),
fontSize = 26.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
"SCI" -> {
Box(
modifier = Modifier
.weight(1f)
.height(58.dp)
.clip(RoundedCornerShape(16.dp))
.clickable { showScientific = !showScientific },
contentAlignment = Alignment.Center
) {
Text(
text = if (showScientific) "⊠" else "⊞",
color = palette.accent,
fontSize = 22.sp,
fontWeight = FontWeight.Medium
)
}
}
else -> {
val textColor = if (label in accentLabels) palette.accent else palette.text
val textSize = when {
label == "AC" -> 19.sp
label in accentLabels -> 24.sp
else -> 25.sp
}
Box(
modifier = Modifier
.weight(1f)
.height(58.dp)
.clip(RoundedCornerShape(16.dp))
.clickable {
state = when (label) {
"AC" -> engine.onClear()
"⌫" -> engine.onBackspace(state)
"+" -> engine.onToken(state, "+")
"−" -> engine.onToken(state, "-")
"×" -> engine.onToken(state, "*")
"÷" -> engine.onToken(state, "/")
else -> engine.onToken(state, label)
}
},
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = textColor,
fontSize = textSize,
fontWeight = FontWeight.Medium
)
}
}
}
}
}
}
}
val hopOffset = if (!isDragging && !isThrown && !isDocked) {
abs(sin(hopTime * 8.5 * PI)).toFloat() * with(density) { 8.dp.toPx() }
} else {
0f
}
Image(
painter = painterResource(id = R.drawable.runner_bunny),
contentDescription = null,
contentScale = ContentScale.Crop,
modifier = Modifier
.offset {
IntOffset(
petX.roundToInt(),
(petY - hopOffset).coerceIn(0f, maxY).roundToInt()
)
}
.size(petSizeDp)
.clip(CircleShape)
.graphicsLayer {
scaleX = if (facingRight) 1f else -1f
}
.pointerInput(screenW, screenH, dockX, dockY) {
val tracker = VelocityTracker()
detectDragGestures(
onDragStart = {
tracker.resetTracking()
isDragging = true
isDocked = false
isThrown = false
velX = 0f
velY = 0f
},
onDragEnd = {
isDragging = false
val dDock = hypot(
(petX + petSizePx * 0.5f) - (dockX + dockSizePx * 0.5f),
(petY + petSizePx * 0.5f) - (dockY + dockSizePx * 0.5f)
)
if (dDock <= snapDist) {
isDocked = true
isThrown = false
velX = 0f
velY = 0f
petX = dockPetX
petY = dockPetY
} else {
val v = tracker.calculateVelocity()
val vx = v.x.coerceIn(-maxThrowSpeed, maxThrowSpeed)
val vy = v.y.coerceIn(-maxThrowSpeed, maxThrowSpeed)
if (hypot(vx, vy) > walkSpeed * 1.6f) {
isThrown = true
velX = vx
velY = vy
} else {
isThrown = false
velX = if (vx >= 0f) walkSpeed else -walkSpeed
velY = walkSpeed * 0.45f
}
}
},
onDragCancel = {
isDragging = false
},
onDrag = { change, dragAmount ->
change.consume()
tracker.addPosition(change.uptimeMillis, change.position)
petX = (petX + dragAmount.x).coerceIn(0f, maxX)
petY = (petY + dragAmount.y).coerceIn(0f, maxY)
if (abs(dragAmount.x) > 0.5f) {
facingRight = dragAmount.x > 0f
}
}
)
}
)
}
if (showSettings) {
SettingsDialog(
palette = palette,
onSelectPalette = onSelectPalette,
onDismiss = { showSettings = false }
)
}
}
@Composable
private fun SettingsDialog(
palette: CalcPalette,
onSelectPalette: (CalcPalette) -> Unit,
onDismiss: () -> Unit
) {
AlertDialog(
onDismissRequest = onDismiss,
containerColor = palette.surface,
titleContentColor = palette.text,
textContentColor = palette.text,
title = { Text(text = "Цвет темы", fontSize = 20.sp) },
text = {
LazyVerticalGrid(
columns = GridCells.Fixed(2),
modifier = Modifier
.fillMaxWidth()
.height(340.dp),
verticalArrangement = Arrangement.spacedBy(8.dp),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
items(CalcPalettes, key = { it.id }) { item ->
PaletteItemRow(
item = item,
isSelected = item.id == palette.id,
onClick = { onSelectPalette(item) }
)
}
}
},
confirmButton = {
TextButton(onClick = onDismiss) {
Text(text = "Готово", color = palette.accent)
}
}
)
}
@Composable
private fun PaletteItemRow(
item: CalcPalette,
isSelected: Boolean,
onClick: () -> Unit
) {
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(14.dp))
.background(item.background)
.border(
width = if (isSelected) 2.dp else 1.dp,
color = if (isSelected) item.accent else item.surface,
shape = RoundedCornerShape(14.dp)
)
.clickable(onClick = onClick)
.padding(horizontal = 10.dp, vertical = 12.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Box(
modifier = Modifier
.size(22.dp)
.clip(CircleShape)
.background(item.accent)
)
Text(
text = item.title,
color = item.text,
fontSize = 13.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
}
