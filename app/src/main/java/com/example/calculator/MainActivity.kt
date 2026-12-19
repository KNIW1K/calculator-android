package com.example.calculator

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class CalcPalette(
    val id: String,
    val title: String,
    val background: Color,
    val digit: Color,
    val utility: Color,
    val operator: Color,
    val text: Color = Color(0xFFF2F2F7),
    val muted: Color = Color(0xFF9A9AA2)
)

private val CalcPalettes = listOf(
    CalcPalette("mono", "Чёрно-серый", Color(0xFF121212), Color(0xFF2A2A2E), Color(0xFF3D3D42), Color(0xFF5A5A62)),
    CalcPalette("oled", "Чистый чёрный", Color(0xFF000000), Color(0xFF1C1C1E), Color(0xFF333336), Color(0xFF636366)),
    CalcPalette("amber", "Янтарный", Color(0xFF121212), Color(0xFF2A2A2E), Color(0xFF3D3D42), Color(0xFFE67E22)),
    CalcPalette("crimson", "Рубиновый", Color(0xFF141012), Color(0xFF2C2226), Color(0xFF423037), Color(0xFFC0392B)),
    CalcPalette("rose", "Розовый", Color(0xFF141014), Color(0xFF2D222B), Color(0xFF433140), Color(0xFFD84B8A)),
    CalcPalette("coral", "Коралловый", Color(0xFF141110), Color(0xFF2E2421), Color(0xFF44342F), Color(0xFFE06348)),
    CalcPalette("gold", "Золотой", Color(0xFF14120E), Color(0xFF2C271E), Color(0xFF423A2B), Color(0xFFC89B2B)),
    CalcPalette("lime", "Лаймовый", Color(0xFF10140E), Color(0xFF222B1E), Color(0xFF32402C), Color(0xFF689F38)),
    CalcPalette("emerald", "Изумрудный", Color(0xFF0E1412), Color(0xFF1E2B26), Color(0xFF2C4038), Color(0xFF1E8E68)),
    CalcPalette("mint", "Мятный", Color(0xFF0E1414), Color(0xFF1D2B2B), Color(0xFF2B4040), Color(0xFF26A69A)),
    CalcPalette("cyan", "Бирюзовый", Color(0xFF0D1316), Color(0xFF1C2930), Color(0xFF293D47), Color(0xFF0097A7)),
    CalcPalette("ocean", "Синий", Color(0xFF0E1217), Color(0xFF1E2733), Color(0xFF2C3A4C), Color(0xFF2B6CB0)),
    CalcPalette("indigo", "Индиго", Color(0xFF101018), Color(0xFF222235), Color(0xFF32324F), Color(0xFF4C51BF)),
    CalcPalette("violet", "Фиолетовый", Color(0xFF131017), Color(0xFF292233), Color(0xFF3D324C), Color(0xFF7E57C2)),
    CalcPalette("plum", "Сливовый", Color(0xFF150F14), Color(0xFF2E202C), Color(0xFF442F41), Color(0xFF9C3D7A)),
    CalcPalette("coffee", "Кофейный", Color(0xFF14110F), Color(0xFF2B2420), Color(0xFF40352F), Color(0xFF8D6E63))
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
                    surface = palette.background,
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

    val rows = listOf(
        listOf("sin", "cos", "tan", "√"),
        listOf("(", ")", "xʸ", "n!"),
        listOf("C", "⌫", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { showSettings = true },
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.utility,
                    contentColor = palette.text
                )
            ) {
                Text(text = "⚙", fontSize = 20.sp)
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
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    textAlign = TextAlign.End,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = state.display,
                color = palette.text,
                fontSize = 40.sp,
                lineHeight = 46.sp,
                textAlign = TextAlign.End,
                maxLines = 3
            )
        }

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { label ->
                    val isWide = label == "C" || label == "0"
                    val weight = if (isWide) 2f else 1f
                    val buttonColor = when (label) {
                        "÷", "×", "−", "+", "=" -> palette.operator
                        "C", "⌫", "sin", "cos", "tan", "√", "(", ")", "xʸ", "n!" -> palette.utility
                        else -> palette.digit
                    }
                    val fontSize = if (label.length > 1) 18.sp else 24.sp
                    Button(
                        onClick = {
                            state = when (label) {
                                "C" -> engine.onClear()
                                "⌫" -> engine.onBackspace(state)
                                "=" -> engine.onEquals(state)
                                "+" -> engine.onToken(state, "+")
                                "−" -> engine.onToken(state, "-")
                                "×" -> engine.onToken(state, "*")
                                "÷" -> engine.onToken(state, "/")
                                "xʸ" -> engine.onToken(state, "^")
                                "√" -> engine.onToken(state, "sqrt")
                                "n!" -> engine.onToken(state, "!")
                                else -> engine.onToken(state, label)
                            }
                        },
                        modifier = Modifier
                            .weight(weight)
                            .height(62.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonColor,
                            contentColor = palette.text
                        )
                    ) {
                        Text(text = label, fontSize = fontSize)
                    }
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = palette.digit,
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
color = if (isSelected) item.text else item.utility,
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
.background(item.operator)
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
Text(text = "Готово", color = palette.text)
}
}
)
}
}
