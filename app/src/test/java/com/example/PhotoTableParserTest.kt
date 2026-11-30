package com.example

import com.example.util.ChartCalibration
import com.example.util.OcrToken
import com.example.util.PhotoTableParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoTableParserTest {

  private fun tok(text: String, x: Float, y: Float, w: Float = 40f, h: Float = 20f) =
    OcrToken(text, x, y, x + w, y + h)

  @Test
  fun parseNumber_handlesCommonDatasheetFormats() {
    assertEquals(-20.0, PhotoTableParser.parseNumber("-20")!!, 1e-9)
    assertEquals(-20.0, PhotoTableParser.parseNumber("−20")!!, 1e-9)
    assertEquals(5.9, PhotoTableParser.parseNumber("5,9")!!, 1e-9)
    assertEquals(15000.0, PhotoTableParser.parseNumber("15k")!!, 1e-9)
    assertEquals(5900.0, PhotoTableParser.parseNumber("5,9kΩ")!!, 1e-9)
    assertEquals(100.0, PhotoTableParser.parseNumber("100kPa")!!, 1e-9)
    assertEquals(2.5, PhotoTableParser.parseNumber("2.5ms")!!, 1e-9)
    assertEquals(105.0, PhotoTableParser.parseNumber("1O5")!!, 1e-9)
    assertNull(PhotoTableParser.parseNumber("°C"))
    assertNull(PhotoTableParser.parseNumber("Temp"))
  }

  @Test
  fun formatNumber_dropsTrailingZeros() {
    assertEquals("15000", PhotoTableParser.formatNumber(15000.0))
    assertEquals("5.9", PhotoTableParser.formatNumber(5.9))
    assertEquals("-20", PhotoTableParser.formatNumber(-20.0))
    assertEquals("1.14", PhotoTableParser.formatNumber(1.14))
  }

  @Test
  fun buildRows_groupsWordsByLineAndSkipsHeaders() {
    val tokens = listOf(
      tok("Temp", 10f, 10f), tok("[°C]", 55f, 11f), tok("Resistance", 200f, 9f),
      tok("-20", 10f, 50f), tok("15.0", 200f, 52f),
      tok("0", 10f, 90f), tok("5.9", 200f, 88f),
      tok("20", 10f, 130f), tok("2.5", 200f, 131f)
    ).shuffled()
    val rows = PhotoTableParser.buildRows(tokens)
    assertEquals(listOf(listOf(-20.0, 15.0), listOf(0.0, 5.9), listOf(20.0, 2.5)), rows)
  }

  @Test
  fun buildRows_mergesThousandSeparators() {
    val tokens = listOf(
      tok("-40", 10f, 10f), tok("45", 200f, 10f, w = 25f), tok("313", 230f, 10f, w = 35f)
    )
    assertEquals(listOf(listOf(-40.0, 45313.0)), PhotoTableParser.buildRows(tokens))
  }

  @Test
  fun buildRows_joinsDetachedMinus() {
    val tokens = listOf(tok("-", 10f, 10f, w = 8f), tok("20", 22f, 10f, w = 20f), tok("15.0", 200f, 10f))
    assertEquals(listOf(listOf(-20.0, 15.0)), PhotoTableParser.buildRows(tokens))
  }

  @Test
  fun horizontalTable_isDetectedAndTransposed() {
    val rows = listOf(
      listOf(-20.0, 0.0, 20.0, 40.0, 80.0),
      listOf(15000.0, 5800.0, 2500.0, 1200.0, 320.0)
    )
    assertTrue(PhotoTableParser.looksHorizontal(rows))
    assertFalse(PhotoTableParser.looksHorizontal(PhotoTableParser.transpose(rows)))
    assertEquals(listOf(-20.0, 15000.0), PhotoTableParser.transpose(rows).first())
  }

  @Test
  fun chartCalibration_linearAndLog() {
    val lin = ChartCalibration(100f, 500f, 0.0, 0.0, 300f, 100f, 100.0, 5.0)
    assertNull(lin.problem())
    val (x, y) = lin.valueAt(200f, 300f)
    assertEquals(50.0, x, 1e-9)
    assertEquals(2.5, y, 1e-9)

    val log = ChartCalibration(0f, 400f, -20.0, 100.0, 200f, 0f, 120.0, 100000.0, logY = true)
    val (_, ly) = log.valueAt(100f, 200f)
    assertEquals(3162.277, ly, 0.01)
  }

  @Test
  fun chartCalibration_reportsBadInput() {
    assertTrue(ChartCalibration(100f, 100f, 0.0, 0.0, 101f, 300f, 1.0, 1.0).problem() != null)
    assertTrue(ChartCalibration(0f, 0f, 0.0, 0.0, 100f, 100f, 1.0, 1.0, logX = true).problem() != null)
  }
}
