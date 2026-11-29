package com.example

import com.example.util.CompressionCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

/** Sprawdza obliczenia na przykładzie z analizy: silnik 86 × 86 mm. */
class CompressionCalculatorTest {

  private val bore = 86.0
  private val stroke = 86.0

  @Test
  fun sweptVolume() {
    assertEquals(499.56, CompressionCalculator.sweptVolumeCc(bore, stroke), 0.01)
  }

  @Test
  fun staticRatioFromComponents() {
    val vc = CompressionCalculator.clearance(
      boreMm = bore,
      chamberCc = 45.0,
      gasketBoreMm = 87.0,
      gasketThicknessMm = 1.0,
      deckMm = 0.5,
      pistonCc = 6.0
    )
    assertEquals(5.94, vc.gasketCc, 0.01)
    assertEquals(2.90, vc.deckCc, 0.01)
    assertEquals(59.85, vc.totalCc, 0.01)
    val cr = CompressionCalculator.compressionRatio(CompressionCalculator.sweptVolumeCc(bore, stroke), vc.totalCc)
    assertEquals(9.35, cr, 0.01)
  }

  @Test
  fun domedPistonAndPopUpDeckReduceVolume() {
    val vc = CompressionCalculator.clearance(bore, 45.0, 87.0, 1.0, -0.5, -3.0)
    assertEquals(45.0 + 5.94 - 2.90 - 3.0, vc.totalCc, 0.01)
  }

  @Test
  fun dynamicRatio() {
    val d = CompressionCalculator.dynamicRatio(bore, stroke, 145.0, 50.0, 59.849)
    assertEquals(74.43, d.effectiveStrokeMm, 0.01)
    assertEquals(8.22, d.dynamicRatio, 0.01)
  }

  @Test
  fun pistonPositionAtDeadCentres() {
    assertEquals(0.0, CompressionCalculator.pistonPositionFromTdcMm(stroke, 145.0, 0.0), 1e-9)
    assertEquals(stroke, CompressionCalculator.pistonPositionFromTdcMm(stroke, 145.0, 180.0), 1e-9)
  }

  @Test
  fun ivcFromCamCard() {
    assertEquals(60.0, CompressionCalculator.ivcFromDuration(260.0, 110.0), 1e-9)
  }

  @Test
  fun targetChangeWithoutChamberVolume() {
    val c = CompressionCalculator.targetChange(bore, stroke, 9.35, 10.0, 87.0)
    assertEquals(59.83, c.currentClearanceCc, 0.01)
    assertEquals(55.51, c.targetClearanceCc, 0.01)
    assertEquals(-4.32, c.deltaVolumeCc, 0.01)
    assertEquals(-0.727, c.gasketDeltaMm, 0.002)
    assertEquals(-0.744, c.deckDeltaMm, 0.002)
  }

  @Test
  fun lowerTargetNeedsMoreVolume() {
    val c = CompressionCalculator.targetChange(bore, stroke, 10.0, 9.0)
    assertEquals(true, c.deltaVolumeCc > 0)
    assertEquals(true, c.gasketDeltaMm > 0)
  }

  @Test
  fun boostedRatio() {
    assertEquals(18.58, CompressionCalculator.boostedRatio(9.35, 1.0), 0.01)
  }
}
