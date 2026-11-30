package com.example

import com.example.ui.screens.compactForSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNormalizationTest {
  @Test
  fun partNumberWithSpacesMatchesQueryWithoutSpaces() {
    assertTrue(compactForSearch("0 221 503 407").contains(compactForSearch("0221")))
    assertTrue(compactForSearch("0 221 503 407").contains(compactForSearch("0221503407")))
  }

  @Test
  fun queryWithSpacesMatchesStoredNumberWithoutSpaces() {
    assertTrue(compactForSearch("06E905115").contains(compactForSearch("06E 905 115")))
    assertTrue(compactForSearch("06E-905-115").contains(compactForSearch("06e 905")))
  }

  @Test
  fun removesWhitespaceDashesAndDotsAndLowercases() {
    assertEquals("0280158xyz", compactForSearch(" 0 280-158.XYZ "))
  }
}
