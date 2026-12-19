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
val maxXPx = (constraints.maxWidth - 150).coerceAtLeast(1)
val maxYPx = (constraints.maxHeight - 220).coerceAtLeast(1)
val transition = rememberInfiniteTransition(label = "runner")
val progress by transition.animateFloat(
initialValue = 0f,
targetValue = 1f,
animationSpec = infiniteRepeatable(
animation = tween(durationMillis = 5200, easing = LinearEasing),
repeatMode = RepeatMode.Reverse
),
label = "progress"
)
val hopPhase by transition.animateFloat(
initialValue = 0f,
targetValue = 1f,
animationSpec = infiniteRepeatable(
animation = tween(durationMillis = 360, easing = LinearEasing),
repeatMode = RepeatMode.Restart
),
label = "hop"
)
var prevProgress by remember { mutableFloatStateOf(0f) }
var facingRight by remember { mutableStateOf(true) }
LaunchedEffect(progress) {
if (progress > prevProgress) facingRight = true
else if (progress < prevProgress) facingRight = false
prevProgress = progress
}
Column(
modifier = Modifier
.fillMaxSize()
.padding(horizontal = 20.dp, vertical = 12.dp),
verticalArrangement = Arrangement.spacedBy(4.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.Start,
verticalAlignment = Alignment.CenterVertically
) {
Box(
modifier = Modifier
.size(40.dp)
.clip(CircleShape)
.clickable { showSettings = true },
contentAlignment = Alignment.Center
) {
Text(text = "⚙", color = palette.muted, fontSize = 20.sp)
}
}
Column(
modifier = Modifier
.weight(1f)
.fillMaxWidth(),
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
Column(
modifier = Modifier
.fillMaxWidth()
.padding(bottom = 2.dp),
verticalArrangement = Arrangement.spacedBy(4.dp)
) {
scientificRows.forEach { row ->
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween
) {
row.forEach { label ->
Box(
modifier = Modifier
.weight(1f)
.height(42.dp)
.clip(RoundedCornerShape(12.dp))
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
Box(
modifier = Modifier
.weight(1f)
.height(54.dp),
contentAlignment = Alignment.Center
) {
when (label) {
"=" -> {
Box(
modifier = Modifier
.size(52.dp)
.clip(CircleShape)
.background(palette.accent)
.clickable { state = engine.onEquals(state) },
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
"SCI" -> {
Box(
modifier = Modifier
.size(52.dp)
.clip(CircleShape)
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
.size(52.dp)
.clip(CircleShape)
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
}
val hopOffset = abs(sin(hopPhase * PI)).toFloat() * 24f
val waveY = (sin(progress * 2.0 * PI) * 0.5 + 0.5).toFloat()
val posX = (16f + progress * maxXPx).roundToInt()
val posY = (110f + waveY * (maxYPx * 0.35f) - hopOffset).roundToInt()
Image(
painter = painterResource(id = R.drawable.runner_bunny),
contentDescription = null,
contentScale = ContentScale.Crop,
modifier = Modifier
.offset { IntOffset(posX, posY) }
.size(46.dp)
.clip(CircleShape)
.graphicsLayer {
scaleX = if (facingRight) 1f else -1f
}
)
}
if (showSettings) {
AlertDialog(
onDismissRequest = { showSettings = false },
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
val isSelected = item.id == palette.id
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
.clickable { onSelectPalette(item) }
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
}
},
confirmButton = {
TextButton(onClick = { showSettings = false }) {
Text(text = "Готово", color = palette.accent)
}
}
)
}
}
