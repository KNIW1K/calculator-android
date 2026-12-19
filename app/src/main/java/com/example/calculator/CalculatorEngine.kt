package com.example.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class CalcState(
    val display: String = "0",
    val expression: String = "",
    val justEvaluated: Boolean = false
)

class CalculatorEngine {
    private val operators = setOf("+", "-", "*", "/", "^")
    private val functions = setOf("sin", "cos", "tan", "sqrt")

    fun onToken(state: CalcState, token: String): CalcState {
        val base = when {
            state.display == "Ошибка" -> ""
            state.justEvaluated && (token in operators || token == "!" || token == ")") -> state.display
            state.justEvaluated -> ""
            state.display == "0" && state.expression.isEmpty() -> ""
            else -> state.display
        }

        val next = when (token) {
            "." -> appendDot(base)
            in "0".."9" -> base + token
            in operators -> appendOperator(base, token)
            "!" -> if (base.isNotEmpty() && (base.last().isDigit() || base.last() == ')' || base.last() == '!')) {
                "$base!"
            } else {
                base
            }
            "(" -> if (base.isNotEmpty() && needsImplicitMultiply(base)) "$base*(" else "$base("
            ")" -> appendClosingParen(base)
            "sin", "cos", "tan", "sqrt" -> {
                val prefix = if (base.isNotEmpty() && needsImplicitMultiply(base)) "$base*" else base
                "$prefix$token("
            }
            else -> base
        }

        return CalcState(
            display = if (next.isEmpty()) "0" else formatForScreen(next),
            expression = if (state.justEvaluated && token !in operators && token != "!" && token != ")") {
                ""
            } else {
                state.expression
            },
            justEvaluated = false
        )
    }

    fun onClear(): CalcState = CalcState()

    fun onBackspace(state: CalcState): CalcState {
        if (state.justEvaluated || state.display == "Ошибка") return CalcState()
        val raw = toRaw(state.display)
        if (raw == "0" || raw.isEmpty()) return CalcState()

        val trimmed = when {
            raw.endsWith("sqrt(") -> raw.dropLast(5)
            raw.endsWith("sin(") || raw.endsWith("cos(") || raw.endsWith("tan(") -> raw.dropLast(4)
            else -> raw.dropLast(1)
        }
        return state.copy(display = if (trimmed.isEmpty()) "0" else formatForScreen(trimmed))
    }

    fun onEquals(state: CalcState): CalcState {
        if (state.display == "Ошибка") return CalcState()
        var raw = toRaw(state.display)
        while (raw.isNotEmpty() && raw.last().toString() in operators) {

            raw = raw.dropLast(1)
        }
        if (raw.isEmpty()) return CalcState()

        val openCount = raw.count { it == '(' } - raw.count { it == ')' }
        if (openCount > 0) {
            raw += ")".repeat(openCount)
        }

        val prettyExpr = "${formatForScreen(raw)} ="
        val value = evaluate(raw)
            ?: return CalcState(display = "Ошибка", expression = prettyExpr, justEvaluated = true)

        return CalcState(
            display = formatNumber(value),
            expression = prettyExpr,
            justEvaluated = true
        )
    }

    private fun toRaw(screen: String): String = screen
        .replace("×", "*")
        .replace("÷", "/")
        .replace("−", "-")
        .replace("√(", "sqrt(")

    private fun formatForScreen(raw: String): String = raw
        .replace("*", "×")
        .replace("/", "÷")
        .replace("-", "−")
        .replace("sqrt(", "√(")

    private fun needsImplicitMultiply(s: String): Boolean {
        val last = s.last()
        return last.isDigit() || last == ')' || last == '!' || last == '.'
    }

    private fun appendDot(base: String): String {
        val currentNumber = base.takeLastWhile { it.isDigit() || it == '.' }
        if (currentNumber.contains('.')) return base
        return if (currentNumber.isEmpty()) {
            val prefix = if (base.isNotEmpty() && (base.last() == ')' || base.last() == '!')) "$base*" else base
            "${prefix}0."
        } else {
            "$base."
        }
    }

    private fun appendOperator(base: String, op: String): String {
        if (base.isEmpty()) return if (op == "-") "-" else "0$op"
        val last = base.last()
        if (last == '(') return if (op == "-") "$base-" else base
        if (last.toString() in operators) {
            if (base.length == 1 && base == "-") return base
            if (base.length >= 2 && base[base.length - 2] == '(' && last == '-') return base
            return base.dropLast(1) + op
        }
        return base + op
    }

    private fun appendClosingParen(base: String): String {
        val balance = base.count { it == '(' } - base.count { it == ')' }
        if (balance <= 0 || base.isEmpty()) return base
        val last = base.last()
        if (last == '(' || last.toString() in operators) return base
        return "$base)"
    }

    private fun evaluate(expr: String): Double? {
        val tokens = tokenize(expr) ?: return null
        val rpn = toRpn(tokens) ?: return null
        val stack = ArrayDeque<Double>()

        for (tok in rpn) {
            when {
                tok[0].isDigit() || tok[0] == '.' -> {
                    val num = tok.toDoubleOrNull() ?: return null
                    stack.addLast(num)
                }
                tok == "u-" -> {
                    val a = stack.removeLastOrNull() ?: return null
                    stack.addLast(-a)
                }
                tok == "!" -> {
                    val a = stack.removeLastOrNull() ?: return null
                    val f = factorial(a) ?: return null
                    stack.addLast(f)
                }
                tok in functions -> {
                    val a = stack.removeLastOrNull() ?: return null
                    val res = applyFunction(tok, a) ?: return null
                    stack.addLast(res)
                }
                tok in operators -> {
                    val b = stack.removeLastOrNull() ?: return null
                    val a = stack.removeLastOrNull() ?: return null
                    val res = applyBinary(tok, a, b) ?: return null
                    stack.addLast(res)
                }
                else -> return null
            }
        }

        if (stack.size != 1) return null
        val result = stack.last()
        return if (result.isFinite()) result else null
    }

    private fun tokenize(expr: String): List<String>? {
        val result = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                    result.add(expr.substring(start, i))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < expr.length && expr[i].isLetter()) i++
                    val word = expr.substring(start, i)
                    if (word !in functions) return null
                    result.add(word)
                }
                c == '(' || c == ')' || c == '!' || c.toString() in operators -> {
                    val prev = result.lastOrNull()
                    val isUnaryMinus = c == '-' && (
                        prev == null || prev == "(" || prev in operators || prev == "u-"
                    )
                    result.add(if (isUnaryMinus) "u-" else c.toString())
                    i++
                }
                else -> return null
            }
        }
        return result
    }

    private fun precedence(op: String): Int = when (op) {
        "+", "-" -> 1
        "*", "/" -> 2
        "u-" -> 3
        "^" -> 4
        "!" -> 5
        else -> 0
    }

    private fun isRightAssociative(op: String): Boolean = op == "^" || op == "u-"

    private fun toRpn(tokens: List<String>): List<String>? {
        val output = mutableListOf<String>()
        val ops = ArrayDeque<String>()

        for (tok in tokens) {
            when {
                tok[0].isDigit() || tok[0] == '.' -> output.add(tok)
                tok == "!" -> output.add(tok)
                tok in functions || tok == "(" -> ops.addLast(tok)
                tok in operators || tok == "u-" -> {
                    while (ops.isNotEmpty()) {
                        val top = ops.last()
                        val shouldPop = (top in operators || top == "u-") && (
                            precedence(top) > precedence(tok) ||
                                (precedence(top) == precedence(tok) && !isRightAssociative(tok))
                        )
                        if (shouldPop) output.add(ops.removeLast()) else break
                    }
                    ops.addLast(tok)
                }
                tok == ")" -> {
                    while (ops.isNotEmpty() && ops.last() != "(") {
                        output.add(ops.removeLast())
                    }
                    if (ops.isEmpty()) return null
                    ops.removeLast()
                    if (ops.isNotEmpty() && ops.last() in functions) {
                        output.add(ops.removeLast())
                    }
                }
            }
        }

        while (ops.isNotEmpty()) {
            val top = ops.removeLast()
            if (top == "(" || top == ")") return null
            output.add(top)
        }
        return output
    }

    private fun applyFunction(fn: String, x: Double): Double? = when (fn) {
        "sqrt" -> if (x < 0.0) null else sqrt(x)
        "sin" -> cleanTrig(sin(Math.toRadians(x)))
"cos" -> cleanTrig(cos(Math.toRadians(x)))
"tan" -> {
val c = cos(Math.toRadians(x))
if (abs(c) < 1e-12) null else cleanTrig(tan(Math.toRadians(x)))
}
else -> null
}
private fun cleanTrig(v: Double): Double = if (abs(v) < 1e-12) 0.0 else v
private fun applyBinary(op: String, a: Double, b: Double): Double? = when (op) {
"+" -> a + b
"-" -> a - b
"*" -> a * b
"/" -> if (b == 0.0) null else a / b
"^" -> a.pow(b)
else -> null
}
private fun factorial(x: Double): Double? {
if (x < 0.0 || x > 170.0) return null
val n = Math.round(x).toInt()
if (abs(x - n) > 1e-12) return null
var acc = 1.0
for (i in 2..n) {
acc *= i
}
return acc
}
private fun formatNumber(value: Double): String {
if (!value.isFinite()) return "Ошибка"
val clean = if (abs(value) < 1e-12) 0.0 else value
val bd = BigDecimal.valueOf(clean)
.round(MathContext(12, RoundingMode.HALF_UP))
.stripTrailingZeros()
return if (abs(clean) >= 1e12 || (clean != 0.0 && abs(clean) < 1e-7)) {
bd.toString()
} else {
bd.toPlainString()
}
}
}
