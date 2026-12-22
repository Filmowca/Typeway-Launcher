package com.typeway.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InlineCalculatorTest {

    // --- Arithmetic -----------------------------------------------------------------------

    @Test
    fun `basic arithmetic and operator precedence`() {
        assertEquals(14.0, InlineCalculator.evaluateMath("2+3*4")!!, 0.000001)
        assertEquals(20.0, InlineCalculator.evaluateMath("(2+3)*4")!!, 0.000001)
        assertEquals(50.0, InlineCalculator.evaluate("(120+30)/3")!!.displayValue.toDouble(), 0.000001)
        assertEquals(7.0, InlineCalculator.evaluateMath("10-3")!!, 0.000001)
        assertEquals(8.0, InlineCalculator.evaluateMath("2^3")!!, 0.000001)
    }

    @Test
    fun `unicode operators and power associativity and unary signs`() {
        assertEquals(42.0, InlineCalculator.evaluateMath("6 × 7")!!, 0.000001)
        assertEquals(42.0, InlineCalculator.evaluateMath("84 ÷ 2")!!, 0.000001)
        assertEquals(512.0, InlineCalculator.evaluateMath("2^3^2")!!, 0.000001)
        assertEquals(0.125, InlineCalculator.evaluateMath("2^-3")!!, 0.000001)
        assertEquals(-4.0, InlineCalculator.evaluateMath("-2^2")!!, 0.000001)
        assertEquals(4.0, InlineCalculator.evaluateMath("(-2)^2")!!, 0.000001)
        assertEquals(5.0, InlineCalculator.evaluateMath("--5")!!, 0.000001)
        assertEquals(1.5, InlineCalculator.evaluateMath("+1.5")!!, 0.000001)
    }

    @Test
    fun `polish comma decimals are supported everywhere`() {
        val result = InlineCalculator.evaluate("149,5 * 4")
        assertNotNull(result)
        assertEquals("598", result!!.displayValue)
        assertEquals("598", result.clipboardValue)
        assertFalse(result.isConversion)

        assertEquals(0.5, InlineCalculator.evaluateMath(",5")!!, 0.000001)
        assertEquals(2.25, InlineCalculator.evaluateMath("1,5 + 0,75")!!, 0.000001)
        assertEquals(1.5, InlineCalculator.evaluateMath("1,5")!!, 0.000001)
    }

    @Test
    fun `percent works as postfix percentage and as modulo`() {
        assertEquals(0.5, InlineCalculator.evaluateMath("50%")!!, 0.000001)
        assertEquals(30.0, InlineCalculator.evaluateMath("200 * 15%")!!, 0.000001)
        assertEquals(1.0, InlineCalculator.evaluateMath("10 % 3")!!, 0.000001)
        assertEquals(1.5, InlineCalculator.evaluateMath("50% + 1")!!, 0.000001)
        assertEquals(1.0, InlineCalculator.evaluateMath("50% * 2")!!, 0.000001)
    }

    @Test
    fun `number formatting trims trailing zeros and rounds cleanly`() {
        assertEquals("598", InlineCalculator.formatNumber(598.0))
        assertEquals("0.5", InlineCalculator.formatNumber(0.5))
        assertEquals("0.33", InlineCalculator.formatNumber(0.3333333333, maxDecimals = 2))
        assertEquals("0", InlineCalculator.formatNumber(-0.0))
        assertEquals("1000000", InlineCalculator.formatNumber(1_000_000.0))
    }

    @Test
    fun `division and modulo by zero return null without throwing`() {
        assertNull(InlineCalculator.evaluateMath("1/0"))
        assertNull(InlineCalculator.evaluateMath("1 / (2-2)"))
        assertNull(InlineCalculator.evaluateMath("5 % 0"))
        assertNull(InlineCalculator.evaluateMath("0/0"))
        assertNull(InlineCalculator.evaluate("1/0"))
    }

    @Test
    fun `invalid or non math input returns null`() {
        assertNull(InlineCalculator.evaluateMath(""))
        assertNull(InlineCalculator.evaluateMath("   "))
        assertNull(InlineCalculator.evaluateMath("2+"))
        assertNull(InlineCalculator.evaluateMath("*5"))
        assertNull(InlineCalculator.evaluateMath("(2+3"))
        assertNull(InlineCalculator.evaluateMath("2+3)"))
        assertNull(InlineCalculator.evaluateMath("1.2.3 + 4"))
        assertNull(InlineCalculator.evaluateMath("2 + abc"))
        assertNull(InlineCalculator.evaluateMath("alert(1)"))
        assertNull(InlineCalculator.evaluateMath("1/0 + 2"))
        // Plain words and bare numbers are not treated as expressions to avoid noisy cards.
        assertNull(InlineCalculator.evaluate("youtube"))
        assertNull(InlineCalculator.evaluate("12345"))
        assertNull(InlineCalculator.evaluate("1,5"))
        assertNull(InlineCalculator.evaluate("2024-12-22"))
    }

    // --- Unit conversions ------------------------------------------------------------------

    @Test
    fun `length conversions support symbolic and word units in English and Polish`() {
        assertEquals("31.0686 mi", InlineCalculator.evaluate("50 km to mi")!!.displayValue)
        assertEquals("31.0686 mi", InlineCalculator.evaluate("50 km to mile")!!.displayValue)
        assertEquals("62.1371 mi", InlineCalculator.evaluate("100 km na mile")!!.displayValue)
        assertEquals("39.3701 in", InlineCalculator.evaluate("100 cm to in")!!.displayValue)
        assertEquals("39370.0787 in", InlineCalculator.evaluate("1 km to inches")!!.displayValue.replace(",", ""))
        assertEquals("10 km", InlineCalculator.evaluate("10 km to km")!!.displayValue)
        assertEquals("3.2808 ft", InlineCalculator.evaluate("1 m to ft")!!.displayValue)
        assertEquals("1000 mm", InlineCalculator.evaluate("1 m to mm")!!.displayValue)
        assertEquals("2.54 cm", InlineCalculator.evaluate("1 in to cm")!!.displayValue)
        val kmToMiles = InlineCalculator.evaluate("50 km -> mi")
        assertNotNull(kmToMiles)
        assertTrue(kmToMiles!!.isConversion)
        assertEquals("31.0686 mi", kmToMiles.clipboardValue)
        assertEquals("50 km -> mi", kmToMiles.expression)
    }

    @Test
    fun `mass conversions kg lb and aliases`() {
        assertEquals("176.3698 lb", InlineCalculator.evaluate("80 kg to lb")!!.displayValue)
        assertEquals("176.3698 lb", InlineCalculator.evaluate("80 kg na funty")!!.displayValue)
        assertEquals("2.2046 lb", InlineCalculator.evaluate("1 kg to lbs")!!.displayValue)
        assertEquals("1000 g", InlineCalculator.evaluate("1 kg to g")!!.displayValue)
        assertEquals("28.3495 g", InlineCalculator.evaluate("1 oz to g")!!.displayValue)
    }

    @Test
    fun `temperature conversions celsius fahrenheit in both languages`() {
        assertEquals(77.0, 25.0 * 9.0 / 5.0 + 32.0, 0.0001)
        assertEquals("77 °F", InlineCalculator.evaluate("25 c to f")!!.displayValue)
        assertEquals("77 °F", InlineCalculator.evaluate("25 c na f")!!.displayValue)
        assertEquals("77 °F", InlineCalculator.evaluate("25°C to °F")!!.displayValue)
        assertEquals("32 °F", InlineCalculator.evaluate("0 c to f")!!.displayValue)
        assertEquals("-40 °F", InlineCalculator.evaluate("-40 c to f")!!.displayValue)
        assertEquals("100 °C", InlineCalculator.evaluate("212 f to c")!!.displayValue)
        assertEquals("0 °C", InlineCalculator.evaluate("32 f to c")!!.displayValue)
        assertEquals("25 °C", InlineCalculator.evaluate("25 c to c")!!.displayValue)
    }

    @Test
    fun `invalid incompatible or unknown conversions return null`() {
        assertNull(InlineCalculator.evaluate("50 km to kg"))
        assertNull(InlineCalculator.evaluate("50 km to zz"))
        assertNull(InlineCalculator.evaluate("abc to mi"))
        assertNull(InlineCalculator.evaluate("50 to mi"))
        assertNull(InlineCalculator.evaluate("50 km mi"))
        // A typo in a unit does not silently fall back to math.
        assertNull(InlineCalculator.evaluate("50 kmm to mi"))
    }
}
