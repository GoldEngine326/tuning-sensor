package com.example

import com.example.util.OcrToken
import com.example.util.PinoutParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PinoutParserTest {

  private fun line(vararg words: String) = words.toList()

  @Test
  fun parsesNumberedLinesWithColorsAndTypes() {
    val pins = PinoutParser.parseLines(
      listOf(
        line("Pin", "Funkcja", "Kolor"),
        line("1", "Sensor", "GND", "Brown"),
        line("Pin", "2:", "+5V", "VREF", "RD"),
        line("3.", "-", "MAP", "signal", "out", "biały"),
        line("PIN4", "Heater", "+12V")
      )
    )
    assertEquals(listOf("1", "2", "3", "4"), pins.map { it.number })
    assertEquals(listOf("Sensor GND", "+5V VREF", "MAP signal out", "Heater +12V"), pins.map { it.name })
    assertEquals(listOf("Brązowy", "Czerwony", "Biały", ""), pins.map { it.wireColor })
    assertEquals(listOf("SENSOR_GND", "VREF", "SIGNAL_OUT", "HEATER"), pins.map { it.typeName })
  }

  @Test
  fun letterNumbersAndBrackets() {
    assertEquals("A1", PinoutParser.pinNumberOf("a1"))
    assertEquals("4", PinoutParser.pinNumberOf("(4)"))
    assertEquals("12", PinoutParser.pinNumberOf("12."))
    assertNull(PinoutParser.pinNumberOf("GND"))
  }

  @Test
  fun skipsVoltageAsPinNumber() {
    val pins = PinoutParser.parseLines(listOf(line("12V", "zasilanie"), line("2", "masa")))
    assertEquals(1, pins.size)
    assertEquals("GROUND", pins[0].typeName)
  }

  @Test
  fun withoutNumbersEachLineBecomesPin() {
    val pins = PinoutParser.parseLines(listOf(line("Masa"), line("Sygnał", "TPS")))
    assertEquals(listOf("1", "2"), pins.map { it.number })
    assertEquals("TPS", pins[1].typeName)
  }

  @Test
  fun parseTokens_groupsTableRows() {
    val t = { s: String, x: Float, y: Float -> OcrToken(s, x, y, x + 30f, y + 20f) }
    val pins = PinoutParser.parseTokens(
      listOf(t("2", 10f, 60f), t("CAN", 100f, 61f), t("H", 135f, 59f), t("1", 10f, 20f), t("GND", 100f, 21f))
    )
    assertEquals(listOf("1" to "GND", "2" to "CAN H"), pins.map { it.number to it.name })
    assertEquals("COMMUNICATION", pins[1].typeName)
  }
}
