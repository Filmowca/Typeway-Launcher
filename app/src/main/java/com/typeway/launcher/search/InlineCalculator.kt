package com.typeway.launcher.search

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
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

    fun evaluate(
        input: String,
        currencyRates: CurrencyRatesSnapshot? = null,
        nowZoned: ZonedDateTime = ZonedDateTime.now(),
    ): InlineResult? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_INPUT_LENGTH) return null
        evaluateTimezoneQuery(trimmed, nowZoned)?.let { return it }
        evaluateDateCountdown(trimmed, nowZoned.toLocalDate())?.let { return it }
        if (currencyRates != null && currencyRates.rates.size > 1) {
            evaluateCurrencyConversion(trimmed, currencyRates)?.let { return it }
        }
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

    private enum class UnitCategory { LENGTH, MASS, TEMPERATURE, DIGITAL, VOLUME, AREA, SPEED, TIME }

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
    private val KELVIN = UnitDef(UnitCategory.TEMPERATURE, "K", 1.0)

    // Digital storage (base: bytes)
    private val BYTE = UnitDef(UnitCategory.DIGITAL, "B", 1.0)
    private val KILOBYTE = UnitDef(UnitCategory.DIGITAL, "KB", 1_000.0)
    private val MEGABYTE = UnitDef(UnitCategory.DIGITAL, "MB", 1_000_000.0)
    private val GIGABYTE = UnitDef(UnitCategory.DIGITAL, "GB", 1_000_000_000.0)
    private val TERABYTE = UnitDef(UnitCategory.DIGITAL, "TB", 1_000_000_000_000.0)
    private val KIBIBYTE = UnitDef(UnitCategory.DIGITAL, "KiB", 1024.0)
    private val MEBIBYTE = UnitDef(UnitCategory.DIGITAL, "MiB", 1024.0 * 1024.0)
    private val GIBIBYTE = UnitDef(UnitCategory.DIGITAL, "GiB", 1024.0 * 1024.0 * 1024.0)

    // Volume (base: liters)
    private val MILLILITER = UnitDef(UnitCategory.VOLUME, "ml", 0.001)
    private val LITER = UnitDef(UnitCategory.VOLUME, "l", 1.0)
    private val GALLON_US = UnitDef(UnitCategory.VOLUME, "gal", 3.785411784)
    private val FLUID_OUNCE_US = UnitDef(UnitCategory.VOLUME, "fl oz", 0.0295735295625)
    private val CUP_US = UnitDef(UnitCategory.VOLUME, "cup", 0.2365882365)

    // Area (base: m²)
    private val SQ_CM = UnitDef(UnitCategory.AREA, "cm²", 0.0001)
    private val SQ_M = UnitDef(UnitCategory.AREA, "m²", 1.0)
    private val SQ_KM = UnitDef(UnitCategory.AREA, "km²", 1_000_000.0)
    private val HECTARE = UnitDef(UnitCategory.AREA, "ha", 10_000.0)
    private val SQ_FT = UnitDef(UnitCategory.AREA, "ft²", 0.09290304)
    private val ACRE = UnitDef(UnitCategory.AREA, "acre", 4046.8564224)

    // Speed (base: m/s)
    private val METERS_PER_SEC = UnitDef(UnitCategory.SPEED, "m/s", 1.0)
    private val KM_PER_HOUR = UnitDef(UnitCategory.SPEED, "km/h", 1.0 / 3.6)
    private val MILES_PER_HOUR = UnitDef(UnitCategory.SPEED, "mph", 0.44704)
    private val KNOTS = UnitDef(UnitCategory.SPEED, "kn", 0.5144444444)

    // Time (base: seconds)
    private val SECOND = UnitDef(UnitCategory.TIME, "s", 1.0)
    private val MINUTE = UnitDef(UnitCategory.TIME, "min", 60.0)
    private val HOUR = UnitDef(UnitCategory.TIME, "h", 3600.0)
    private val DAY = UnitDef(UnitCategory.TIME, "d", 86_400.0)
    private val WEEK = UnitDef(UnitCategory.TIME, "wk", 604_800.0)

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
        register(KELVIN, "k", "kelvin", "kelwina")

        // Digital
        register(BYTE, "b", "byte", "bytes", "bajt", "bajty")
        register(KILOBYTE, "kb", "kilobyte", "kilobytes", "kilobajt")
        register(MEGABYTE, "mb", "megabyte", "megabytes", "megabajt")
        register(GIGABYTE, "gb", "gigabyte", "gigabytes", "gigabajt")
        register(TERABYTE, "tb", "terabyte", "terabytes", "terabajt")
        register(KIBIBYTE, "kib", "kibibyte")
        register(MEBIBYTE, "mib", "mebibyte")
        register(GIBIBYTE, "gib", "gibibyte")

        // Volume
        register(MILLILITER, "ml", "milliliter", "milliliters", "mililitr", "mililitry")
        register(LITER, "l", "liter", "liters", "litre", "litres", "litr", "litry", "litrow")
        register(GALLON_US, "gal", "gallon", "gallons", "galon", "galony")
        register(FLUID_OUNCE_US, "floz")
        register(CUP_US, "cup", "cups", "szklanka", "szklanki")

        // Area
        register(SQ_CM, "cm2", "sqcm")
        register(SQ_M, "m2", "sqm")
        register(SQ_KM, "km2", "sqkm")
        register(HECTARE, "ha", "hectare", "hectares", "hektar", "hektary")
        register(SQ_FT, "ft2", "sqft")
        register(ACRE, "acre", "acres", "akr", "akry")

        // Speed
        register(METERS_PER_SEC, "ms", "mps")
        register(KM_PER_HOUR, "kmh", "kph")
        register(MILES_PER_HOUR, "mph")
        register(KNOTS, "kn", "kt", "knot", "knots", "wezel", "wezly")

        // Time
        register(SECOND, "s", "sec", "secs", "second", "seconds", "sek", "sekunda", "sekundy", "sekund")
        register(MINUTE, "min", "mins", "minute", "minutes", "minuta", "minuty", "minut")
        register(HOUR, "h", "hr", "hrs", "hour", "hours", "godz", "godzina", "godziny", "godzin")
        register(DAY, "d", "day", "days", "dzien", "dni")
        register(WEEK, "wk", "week", "weeks", "tydzien", "tygodnie", "tygodni")
    }

    private val CONVERSION_REGEX = Regex(
        pattern = """^\s*([+-]?(?:\d+(?:[.,]\d+)?|[.,]\d+))\s*([a-zA-Z°/²2]+)\s*(?:to|na|in|->|=>)\s*([a-zA-Z°/²2]+)\s*$""",
        option = RegexOption.IGNORE_CASE,
    )

    private val CURRENCY_REGEX = Regex(
        pattern = """^\s*([€$£¥]?)\s*([+-]?(?:\d+(?:[.,]\d+)?|[.,]\d+))\s*([a-zA-Z€$£¥złćśółńźż]+)?\s*(?:(?:to|na|in|->|=>|=)\s*|\s+)([a-zA-Z€$£¥złćśółńźż]+)\s*$""",
        option = RegexOption.IGNORE_CASE,
    )

    private fun evaluateCurrencyConversion(
        input: String,
        snapshot: CurrencyRatesSnapshot,
    ): InlineResult? {
        val match = CURRENCY_REGEX.matchEntire(input) ?: return null
        val prefixSymbol = match.groupValues[1].trim()
        val rawAmount = match.groupValues[2].replace(',', '.').toDoubleOrNull() ?: return null
        val suffixUnit = match.groupValues[3].trim()
        val sourceToken = suffixUnit.ifEmpty { prefixSymbol }
        if (sourceToken.isEmpty()) return null
        val fromCode = CurrencyRatesParser.normalizeCurrencyCode(sourceToken) ?: return null
        val toCode = CurrencyRatesParser.normalizeCurrencyCode(match.groupValues[4]) ?: return null
        val converted = CurrencyRatesParser.convert(rawAmount, fromCode, toCode, snapshot) ?: return null
        val formatted = formatNumber(converted, maxDecimals = 2)
        val display = "$formatted $toCode"
        return InlineResult(
            displayValue = display,
            expression = "${formatNumber(rawAmount, 2)} $fromCode → $toCode",
            clipboardValue = display,
            isConversion = true,
        )
    }

    private fun evaluateConversion(input: String): InlineResult? {
        val match = CONVERSION_REGEX.matchEntire(input) ?: return null
        val rawValue = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val sourceUnit = UNIT_ALIASES[normalizeUnitAlias(match.groupValues[2])] ?: return null
        val targetUnit = UNIT_ALIASES[normalizeUnitAlias(match.groupValues[3])] ?: return null
        if (sourceUnit.category != targetUnit.category) return null

        val converted = when (sourceUnit.category) {
            UnitCategory.TEMPERATURE -> convertTemperature(rawValue, sourceUnit, targetUnit)
            else -> {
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
        val celsius = when (source) {
            CELSIUS -> value
            FAHRENHEIT -> (value - 32.0) * 5.0 / 9.0
            KELVIN -> value - 273.15
            else -> value
        }
        return when (target) {
            CELSIUS -> celsius
            FAHRENHEIT -> celsius * 9.0 / 5.0 + 32.0
            KELVIN -> celsius + 273.15
            else -> celsius
        }
    }

    private fun normalizeUnitAlias(raw: String): String =
        SearchNormalizer.normalize(raw)
            .replace("²", "2")
            .filter { it.isLetterOrDigit() }

    // --- Offline timezone & date countdown -------------------------------------------------

    private val TIMEZONE_QUERY_REGEX = Regex(
        pattern = """^(?:time|czas|godzina)\s+(?:in\s+|w\s+)?(.+)$""",
        option = RegexOption.IGNORE_CASE,
    )

    private val CITY_TIMEZONES: Map<String, Pair<String, String>> = mapOf(
        "tokyo" to ("Tokyo" to "Asia/Tokyo"),
        "tokio" to ("Tokio" to "Asia/Tokyo"),
        "london" to ("London" to "Europe/London"),
        "londyn" to ("Londyn" to "Europe/London"),
        "warsaw" to ("Warsaw" to "Europe/Warsaw"),
        "warszawa" to ("Warszawa" to "Europe/Warsaw"),
        "krakow" to ("Kraków" to "Europe/Warsaw"),
        "berlin" to ("Berlin" to "Europe/Berlin"),
        "paris" to ("Paris" to "Europe/Paris"),
        "paryz" to ("Paryż" to "Europe/Paris"),
        "madrid" to ("Madrid" to "Europe/Madrid"),
        "madryt" to ("Madryt" to "Europe/Madrid"),
        "rome" to ("Rome" to "Europe/Rome"),
        "rzym" to ("Rzym" to "Europe/Rome"),
        "new york" to ("New York" to "America/New_York"),
        "nowy jork" to ("Nowy Jork" to "America/New_York"),
        "nyc" to ("New York" to "America/New_York"),
        "los angeles" to ("Los Angeles" to "America/Los_Angeles"),
        "la" to ("Los Angeles" to "America/Los_Angeles"),
        "san francisco" to ("San Francisco" to "America/Los_Angeles"),
        "sf" to ("San Francisco" to "America/Los_Angeles"),
        "chicago" to ("Chicago" to "America/Chicago"),
        "toronto" to ("Toronto" to "America/Toronto"),
        "sydney" to ("Sydney" to "Australia/Sydney"),
        "dubai" to ("Dubai" to "Asia/Dubai"),
        "dubaj" to ("Dubaj" to "Asia/Dubai"),
        "singapore" to ("Singapore" to "Asia/Singapore"),
        "singapur" to ("Singapur" to "Asia/Singapore"),
        "seoul" to ("Seoul" to "Asia/Seoul"),
        "seul" to ("Seul" to "Asia/Seoul"),
        "bangkok" to ("Bangkok" to "Asia/Bangkok"),
        "mumbai" to ("Mumbai" to "Asia/Kolkata"),
        "delhi" to ("Delhi" to "Asia/Kolkata"),
        "utc" to ("UTC" to "UTC"),
        "gmt" to ("GMT" to "GMT"),
    )

    private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    private fun evaluateTimezoneQuery(input: String, nowZoned: ZonedDateTime): InlineResult? {
        val match = TIMEZONE_QUERY_REGEX.matchEntire(input) ?: return null
        val placeNorm = SearchNormalizer.normalize(match.groupValues[1])
        if (placeNorm.isEmpty()) return null
        val entry = CITY_TIMEZONES[placeNorm]
            ?: CITY_TIMEZONES.entries.firstOrNull { (k, _) -> k.startsWith(placeNorm) && placeNorm.length >= 3 }?.value
            ?: return null
        val targetZone = runCatching { ZoneId.of(entry.second) }.getOrNull() ?: return null
        val localTime = nowZoned.withZoneSameInstant(targetZone)
        val formatted = localTime.format(TIME_FORMATTER)
        val offsetHours = (localTime.offset.totalSeconds - nowZoned.offset.totalSeconds) / 3600
        val offsetLabel = when {
            offsetHours == 0 -> ""
            offsetHours > 0 -> " (+${offsetHours}h)"
            else -> " (${offsetHours}h)"
        }
        val display = "$formatted · ${entry.first}$offsetLabel"
        return InlineResult(
            displayValue = display,
            expression = input,
            clipboardValue = formatted,
            isConversion = true,
        )
    }

    private val DATE_COUNTDOWN_REGEX = Regex(
        pattern = """^(?:days\s+(?:until|to)|dni\s+do)\s+(.+)$""",
        option = RegexOption.IGNORE_CASE,
    )

    private fun evaluateDateCountdown(input: String, today: LocalDate): InlineResult? {
        val match = DATE_COUNTDOWN_REGEX.matchEntire(input) ?: return null
        val targetRaw = SearchNormalizer.normalize(match.groupValues[1])
        val isPolish = input.trim().lowercase().startsWith("dni")
        val targetDate = when (targetRaw) {
            "christmas", "xmas", "swiat", "swieta", "bozego narodzenia", "boze narodzenie" -> {
                val thisYear = LocalDate.of(today.year, 12, 25)
                if (thisYear.isBefore(today)) thisYear.plusYears(1) else thisYear
            }

            "new year", "new years", "nowego roku", "nowy rok", "sylwestra", "sylwester" -> {
                LocalDate.of(today.year + 1, 1, 1)
            }

            else -> runCatching { LocalDate.parse(match.groupValues[1].trim()) }.getOrNull()
        } ?: return null

        val days = ChronoUnit.DAYS.between(today, targetDate)
        val display = if (isPolish) {
            "$days dni ($targetDate)"
        } else {
            "$days days ($targetDate)"
        }
        return InlineResult(
            displayValue = display,
            expression = input,
            clipboardValue = days.toString(),
            isConversion = true,
        )
    }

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
