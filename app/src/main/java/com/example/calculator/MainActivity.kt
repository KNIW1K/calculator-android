package com.example.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomEnd
        ) {
            Text(
                text = state.display,
                fontSize = 52.sp,
                lineHeight = 58.sp,
                textAlign = TextAlign.End,
                maxLines = 2
            )
        }

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { label ->
                    val weight = if (label == "C" || label == "0") 2f else 1f
                    val isAccent = label in listOf("÷", "×", "−", "+", "=")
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
                            .height(72.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = if (isAccent) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            ButtonDefaults.filledTonalButtonColors()
                        }
                    ) {
                        Text(text = label, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}
