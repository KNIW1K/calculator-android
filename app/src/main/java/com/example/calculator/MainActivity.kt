package com.example.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BackgroundBlack = Color(0xFF121212)
private val DigitGray = Color(0xFF2A2A2E)
private val UtilityGray = Color(0xFF3D3D42)
private val OperatorGray = Color(0xFF5A5A62)
private val TextLight = Color(0xFFF2F2F7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BackgroundBlack,
                    surface = BackgroundBlack,
                    onBackground = TextLight,
                    onSurface = TextLight
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BackgroundBlack
                ) {
                    CalculatorScreen()
                }
            }
        }
    }
}

@Composable
fun CalculatorScreen() {
    val engine = remember { CalculatorEngine() }
    var state by remember { mutableStateOf(CalcState()) }

    val rows = listOf(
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomEnd
        ) {
            Text(
                text = state.display,
                color = TextLight,
                fontSize = 52.sp,
                lineHeight = 58.sp,
                textAlign = TextAlign.End,
                maxLines = 2
            )
        }

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { label ->
                    val isWide = label == "C" || label == "0"
                    val weight = if (isWide) 2f else 1f
                    val ratio = if (isWide) 2.15f else 1f
                    val buttonColor = when (label) {
                        "÷", "×", "−", "+", "=" -> OperatorGray
                        "C", "⌫" -> UtilityGray
                        else -> DigitGray
                    }
                    Button(
                        onClick = {
                            state = when (label) {
                                "C" -> engine.onClear()
                                "⌫" -> engine.onBackspace(state)
                                "=" -> engine.onEquals(state)
                                "+" -> engine.onOperator(state, "+")
                                "−" -> engine.onOperator(state, "-")
                                "×" -> engine.onOperator(state, "*")
                                "÷" -> engine.onOperator(state, "/")
                                else -> engine.onDigit(state, label)
                            }
                        },
                        modifier = Modifier
                            .weight(weight)
                            .aspectRatio(ratio),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonColor,
                            contentColor = TextLight
                        )
                    ) {
                        Text(text = label, fontSize = 26.sp)
                    }
                }
            }
        }
    }
}
