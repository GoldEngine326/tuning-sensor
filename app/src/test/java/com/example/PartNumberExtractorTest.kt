package com.example

import com.example.util.PartNumberExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartNumberExtractorTest {
  @Test
  fun boschNumberWithSpacesIsKeptTogether() {
    val found = PartNumberExtractor.extract(listOf("BOSCH", "0 281 002 437 12V", "Made in Germany"))
    assertEquals("0 281 002 437", found.first())
  }

  @Test
  fun vwNumberWithLetter() {
    val found = PartNumberExtractor.extract(listOf("VW 06E 905 115"))
    assertTrue(found.contains("06E 905 115"))
  }

  @Test
  fun prefixLabelIsStrippedAndOcrLettersFixed() {
    val found = PartNumberExtractor.extract(listOf("P/N: 026123OO42"))
    assertEquals(listOf("0261230042"), found)
  }

  @Test
  fun mercedesLeadingLetter() {
    val found = PartNumberExtractor.extract(listOf("A 004 153 71 28"))
    assertTrue(found.contains("A 004 153 71 28"))
  }

  @Test
  fun severalNumbersAreDeduplicated() {
    val found = PartNumberExtractor.extract(listOf("13627585493", "13 62 7 585 493", "7585493", "1234"))
    assertEquals(listOf("13627585493", "7585493"), found)
  }

  @Test
  fun noNumbers() {
    assertTrue(PartNumberExtractor.extract(listOf("SENSOR", "12V", "00000")).isEmpty())
  }
}
