package com.example.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class CalcState(
    val display: String = "0",
    val previous: BigDecimal? = null,
    val operator: String? = null,
    val resetNext: Boolean = false
)

class CalculatorEngine {
    fun onDigit(state: CalcState, digit: String): CalcState {
        if (state.display == "Ошибка" || state.resetNext) {
            return state.copy(
                display = if (digit == ".") "0." else digit,
                resetNext = false
            )
        }
        if (digit == "." && state.display.contains(".")) return state
        val next = if (state.display == "0" && digit != ".") digit else state.display + digit
        return state.copy(display = next)
    }

    fun onOperator(state: CalcState, op: String): CalcState {
        val current = state.display.toBigDecimalOrNull() ?: return state
        if (state.previous != null && state.operator != null && !state.resetNext) {
            val res = compute(state.previous, current, state.operator)
                ?: return CalcState(display = "Ошибка")
            return CalcState(
                display = format(res),
                previous = res,
                operator = op,
                resetNext = true
            )
        }
        return state.copy(previous = current, operator = op, resetNext = true)
    }

    fun onEquals(state: CalcState): CalcState {
        val prev = state.previous ?: return state
        val op = state.operator ?: return state
        val current = state.display.toBigDecimalOrNull() ?: return state
        val res = compute(prev, current, op) ?: return CalcState(display = "Ошибка")
        return CalcState(display = format(res), resetNext = true)
    }

    fun onClear(): CalcState = CalcState()

    fun onBackspace(state: CalcState): CalcState {
        if (state.resetNext || state.display == "Ошибка") return state
        val next = if (state.display.length > 1) state.display.dropLast(1) else "0"
        return state.copy(display = next)
    }

    private fun compute(a: BigDecimal, b: BigDecimal, op: String): BigDecimal? = when (op) {
        "+" -> a.add(b)
        "-" -> a.subtract(b)
        "*" -> a.multiply(b)
        "/" -> if (b.compareTo(BigDecimal.ZERO) == 0) null
               else a.divide(b, 12, RoundingMode.HALF_UP)
        else -> b
    }

    private fun format(value: BigDecimal): String =
        value.round(MathContext(12, RoundingMode.HALF_UP))
            .stripTrailingZeros()
            .toPlainString()
}
