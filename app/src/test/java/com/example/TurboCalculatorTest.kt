package com.example

import com.example.util.TurboCalculator
import com.example.util.TurboCalculator.Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TurboCalculatorTest {

  private val e = Engine(
    displacementL = 2.0,
    vePercent = 90.0,
    manifoldTempC = 40.0,
    ambientBar = 1.013,
    ambientTempC = 25.0,
    inletLossBar = 0.0,
    outletLossBar = 0.0
  )

  @Test
  fun twoLitre1_2Bar6500Rpm() {
    // ρ = 2,213e5 / (287,05 · 313,15) = 2,462 kg/m³; 0,9 · 0,002 · 54,17 · 2,462 = 0,240 kg/s
    val p = TurboCalculator.point(e, 6500.0, 1.2)
    assertEquals(0.2400, p.kgPerS, 0.001)
    assertEquals(31.75, p.lbPerMin, 0.15)
    assertEquals(2.213 / 1.013, p.pressureRatio, 1e-6)
  }

  @Test
  fun lossesRaisePressureRatio() {
    val lossy = e.copy(inletLossBar = 0.05, outletLossBar = 0.15)
    assertEquals((1.013 + 1.2 + 0.15) / (1.013 - 0.05), TurboCalculator.pressureRatio(lossy, 1.2), 1e-9)
    assertTrue(TurboCalculator.pressureRatio(lossy, 1.2) > TurboCalculator.pressureRatio(e, 1.2))
  }

  @Test
  fun boostForAirflowInvertsMassFlow() {
    val lb = TurboCalculator.point(e, 6000.0, 1.5).lbPerMin
    assertEquals(1.5, TurboCalculator.boostForAirflow(e, 6000.0, lb), 1e-9)
  }

  @Test
  fun airflowFromPowerGarrettRule() {
    // 400 hp · 12 · 0,55 / 60 = 44 lb/min
    assertEquals(44.0, TurboCalculator.airflowForPowerLbMin(400.0 / TurboCalculator.KM_TO_HP, 12.0, 0.55), 1e-6)
  }

  @Test
  fun correctedFlowEqualsActualAtReference() {
    val ref = e.copy(ambientBar = TurboCalculator.P_REF_BAR, ambientTempC = 25.0)
    assertEquals(30.0, TurboCalculator.correctedLbMin(ref, 30.0), 1e-9)
    // Na wysokości (niższe ciśnienie) przepływ skorygowany jest większy
    assertTrue(TurboCalculator.correctedLbMin(ref.copy(ambientBar = 0.85), 30.0) > 30.0)
  }

  @Test
  fun rpmPointsEndAtMax() {
    assertEquals(listOf(2600.0, 3600.0, 4600.0, 5500.0, 6500.0), TurboCalculator.rpmPoints(6500.0))
  }
}
