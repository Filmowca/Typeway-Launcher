package com.typeway.launcher.search

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow

/**
 * Result shown in the inline calculator/converter card while typing.
 *
 * [displayValue] is the formatted result (e.g. "598" or "31.0686 mi"), [expression] is the raw
 * query, and [clipboardValue] is what gets copied on tap.
 */
data class InlineResult(
    val displayValue: String,
    val expression: String,
    val clipboardValue: String = displayValue,
    val isConversion: Boolean = false,
)

/**
 * Safe pure-Kotlin inline math evaluator and offline unit converter. Never uses eval/scripting.
 *
 * Math supports `+`, `-`, `*`, `/`, `^`, `%`, parentheses, unary signs, and both `.` and `,`
 * decimal separators. `%` is postfix percent when not followed by an operand (50% = 0.5) and
 * modulo when followed by an operand (10 % 3 = 1).
 */
object InlineCalculator {

    private const val MAX_INPUT_LENGTH = 100

    fun evaluate(input: String): InlineResult? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_INPUT_LENGTH) return null
        evaluateConversion(trimmed)?.let { return it }
        if (!looksLikeMath(trimmed)) return null
        val value = evaluateMath(trimmed) ?: return null
        val formatted = formatNumber(value)
        return InlineResult(
            displayValue = formatted,
            expression = trimmed,
            clipboardValue = formatted,
        )
    }

    /** Evaluates a math expression, returning null for invalid input or division/modulo by zero. */
    fun evaluateMath(input: String): Double? {
        val normalized = normalizeMathInput(input)
        if (normalized.isEmpty() || normalized.length > MAX_INPUT_LENGTH) return null
        if (normalized.none { it.isDigit() }) return null
        val allowed = "0123456789.+-*/^%()"
        if (normalized.any { it !in allowed }) return null
        return try {
            val tokens = tokenize(normalized)
            if (tokens.isEmpty()) return null
            val result = Parser(tokens).parse()
            if (result.isFinite()) result else null
        } catch (_: Exception) {
            null
        }
    }

    fun formatNumber(value: Double, maxDecimals: Int = 10): String {
        if (!value.isFinite()) return ""
        if (value == 0.0) return "0"
        return BigDecimal.valueOf(value)
            .setScale(maxDecimals, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    // --- Unit conversion -------------------------------------------------------------------

    private enum class UnitCategory { LENGTH, MASS, TEMPERATURE }

    private data class UnitDef(
        val category: UnitCategory,
        val symbol: String,
        val factorToBase: Double,
    )

    private val MILLIMETER = UnitDef(UnitCategory.LENGTH, "mm", 0.001)
    private val CENTIMETER = UnitDef(UnitCategory.LENGTH, "cm", 0.01)
    private val METER = UnitDef(UnitCategory.LENGTH, "m", 1.0)
    private val KILOMETER = UnitDef(UnitCategory.LENGTH, "km", 1000.0)
    private val INCH = UnitDef(UnitCategory.LENGTH, "in", 0.0254)
    private val FOOT = UnitDef(UnitCategory.LENGTH, "ft", 0.3048)
    private val YARD = UnitDef(UnitCategory.LENGTH, "yd", 0.9144)
    private val MILE = UnitDef(UnitCategory.LENGTH, "mi", 1609.344)

    private val MILLIGRAM = UnitDef(UnitCategory.MASS, "mg", 0.001)
    private val GRAM = UnitDef(UnitCategory.MASS, "g", 1.0)
    private val KILOGRAM = UnitDef(UnitCategory.MASS, "kg", 1000.0)
    private val OUNCE = UnitDef(UnitCategory.MASS, "oz", 28.349523125)
    private val POUND = UnitDef(UnitCategory.MASS, "lb", 453.59237)

    private val CELSIUS = UnitDef(UnitCategory.TEMPERATURE, "°C", 1.0)
    private val FAHRENHEIT = UnitDef(UnitCategory.TEMPERATURE, "°F", 1.0)

    private val UNIT_ALIASES: Map<String, UnitDef> = buildMap {
        fun register(unit: UnitDef, vararg names: String) {
            names.forEach { alias -> put(normalizeUnitAlias(alias), unit) }
        }

        // Length
        register(MILLIMETER, "mm", "millimeter", "millimeters", "milimetr", "milimetry", "milimetrow")
        register(CENTIMETER, "cm", "centimeter", "centimeters", "centymetr", "centymetry", "centymetrow")
        register(METER, "m", "meter", "meters", "metr", "metry", "metrow")
        register(KILOMETER, "km", "kilometer", "kilometers", "kilometry", "kilometr", "kilometrow")
        register(INCH, "in", "inch", "inches", "cal", "cale", "cali")
        register(FOOT, "ft", "foot", "feet", "stopa", "stopy", "stop")
        register(YARD, "yd", "yard", "yards", "jard", "jardy", "jardow")
        register(MILE, "mi", "mile", "miles", "mila", "mile", "mil")

        // Mass
        register(MILLIGRAM, "mg", "milligram", "milligrams", "miligram", "miligramy", "miligramow")
        register(GRAM, "g", "gram", "grams", "gramy", "gramow")
        register(KILOGRAM, "kg", "kilogram", "kilograms", "kilogramy", "kilogramow")
        register(OUNCE, "oz", "ounce", "ounces", "uncja", "uncje", "uncji")
        register(POUND, "lb", "lbs", "pound", "pounds", "funt", "funty", "funtow")

        // Temperature
        register(CELSIUS, "c", "celsius", "celsjusz", "celsjusza", "stc")
        register(FAHRENHEIT, "f", "fahrenheit", "farenheit")
    }

    private val CONVERSION_REGEX = Regex(
        pattern = """^\s*([+-]?(?:\d+(?:[.,]\d+)?|[.,]\d+))\s*([a-zA-Z°]+)\s*(?:to|na|in|->|=>)\s*([a-zA-Z°]+)\s*$""",
        option = RegexOption.IGNORE_CASE,
    )

    private fun evaluateConversion(input: String): InlineResult? {
        val match = CONVERSION_REGEX.matchEntire(input) ?: return null
        val rawValue = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val sourceUnit = UNIT_ALIASES[normalizeUnitAlias(match.groupValues[2])] ?: return null
        val targetUnit = UNIT_ALIASES[normalizeUnitAlias(match.groupValues[3])] ?: return null
        if (sourceUnit.category != targetUnit.category) return null

        val converted = when (sourceUnit.category) {
            UnitCategory.TEMPERATURE -> convertTemperature(rawValue, sourceUnit, targetUnit)
            UnitCategory.LENGTH, UnitCategory.MASS -> {
                val base = rawValue * sourceUnit.factorToBase
                base / targetUnit.factorToBase
            }
        }
        if (!converted.isFinite()) return null
        val numberText = formatNumber(converted, maxDecimals = 4)
        val display = "$numberText ${targetUnit.symbol}"
        return InlineResult(
            displayValue = display,
            expression = input,
            clipboardValue = display,
            isConversion = true,
        )
    }

    private fun convertTemperature(value: Double, source: UnitDef, target: UnitDef): Double {
        if (source == target) return value
        return when {
            source == CELSIUS && target == FAHRENHEIT -> value * 9.0 / 5.0 + 32.0
            source == FAHRENHEIT && target == CELSIUS -> (value - 32.0) * 5.0 / 9.0
            else -> value
        }
    }

    private fun normalizeUnitAlias(raw: String): String =
        SearchNormalizer.normalize(raw).filter { it.isLetter() }

    // --- Math parsing ----------------------------------------------------------------------

    private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{1,2}-\d{1,2}$""")

    private fun looksLikeMath(input: String): Boolean {
        // Do not turn ISO dates like 2026-12-22 into subtraction noise.
        if (ISO_DATE_REGEX.matches(input.trim())) return false
        var hasDigit = false
        var hasOperator = false
        for (ch in input) {
            if (ch.isDigit()) hasDigit = true
            if (ch in "+-*/×÷^%()") hasOperator = true
        }
        return hasDigit && hasOperator
    }

    private fun normalizeMathInput(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                ',', '.' -> append('.')
                '×' -> append('*')
                '÷' -> append('/')
                '−', '–' -> append('-')
                ' ', '\t', '\n', '\r' -> Unit
                else -> append(ch)
            }
        }
    }

    private enum class TokenType {
        NUMBER, PLUS, MINUS, TIMES, DIVIDE, POWER, PERCENT, LPAREN, RPAREN,
    }

    private data class Token(val type: TokenType, val number: Double = 0.0)

    private fun tokenize(input: String): List<Token> {
        val tokens = ArrayList<Token>()
        var index = 0
        while (index < input.length) {
            val ch = input[index]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = index
                    var dotSeen = false
                    while (index < input.length) {
                        val c = input[index]
                        if (c.isDigit()) {
                            index++
                        } else if (c == '.' && !dotSeen) {
                            dotSeen = true
                            index++
                        } else {
                            break
                        }
                    }
                    val numberText = input.substring(start, index)
                    val number = numberText.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid number")
                    tokens += Token(TokenType.NUMBER, number)
                }

                ch == '+' -> {
                    tokens += Token(TokenType.PLUS)
                    index++
                }

                ch == '-' -> {
                    tokens += Token(TokenType.MINUS)
                    index++
                }

                ch == '*' -> {
                    tokens += Token(TokenType.TIMES)
                    index++
                }

                ch == '/' -> {
                    tokens += Token(TokenType.DIVIDE)
                    index++
                }

                ch == '^' -> {
                    tokens += Token(TokenType.POWER)
                    index++
                }

                ch == '%' -> {
                    tokens += Token(TokenType.PERCENT)
                    index++
                }

                ch == '(' -> {
                    tokens += Token(TokenType.LPAREN)
                    index++
                }

                ch == ')' -> {
                    tokens += Token(TokenType.RPAREN)
                    index++
                }

                else -> throw IllegalArgumentException("Unsupported character")
            }
        }
        return tokens
    }

    private class Parser(private val tokens: List<Token>) {
        private var position = 0

        fun parse(): Double {
            val value = parseAdditive()
            if (position != tokens.size) throw IllegalArgumentException("Unexpected trailing token")
            return value
        }

        private fun peek(): Token? = tokens.getOrNull(position)

        private fun parseAdditive(): Double {
            var left = parseMultiplicative()
            while (true) {
                when (peek()?.type) {
                    TokenType.PLUS -> {
                        position++
                        left += parseMultiplicative()
                    }

                    TokenType.MINUS -> {
                        position++
                        left -= parseMultiplicative()
                    }

                    else -> return left
                }
            }
        }

        private fun parseMultiplicative(): Double {
            var left = parseUnary()
            while (true) {
                when (peek()?.type) {
                    TokenType.TIMES -> {
                        position++
                        left *= parseUnary()
                    }

                    TokenType.DIVIDE -> {
                        position++
                        val right = parseUnary()
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left /= right
                    }

                    TokenType.PERCENT -> {
                        position++
                        val nextType = peek()?.type
                        if (nextType == TokenType.NUMBER || nextType == TokenType.LPAREN) {
                            // Modulo when followed by an operand: 10 % 3
                            val right = parseUnary()
                            if (right == 0.0) throw ArithmeticException("Modulo by zero")
                            left %= right
                        } else {
                            // Postfix percent: 50% = 0.5, 200 * 15% = 30
                            left *= 0.01
                        }
                    }

                    else -> return left
                }
            }
        }

        private fun parseUnary(): Double = when (peek()?.type) {
            TokenType.PLUS -> {
                position++
                parseUnary()
            }

            TokenType.MINUS -> {
                position++
                -parseUnary()
            }

            else -> parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePrimary()
            if (peek()?.type == TokenType.POWER) {
                position++
                val exponent = parseUnary()
                return base.pow(exponent)
            }
            return base
        }

        private fun parsePrimary(): Double {
            val token = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
            return when (token.type) {
                TokenType.NUMBER -> {
                    position++
                    token.number
                }

                TokenType.LPAREN -> {
                    position++
                    val value = parseAdditive()
                    val closing = peek()
                    if (closing?.type != TokenType.RPAREN) {
                        throw IllegalArgumentException("Missing closing parenthesis")
                    }
                    position++
                    value
                }

                else -> throw IllegalArgumentException("Unexpected token ${token.type}")
            }
        }
    }
}
