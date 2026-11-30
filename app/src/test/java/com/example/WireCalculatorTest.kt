package com.example

import com.example.util.WireCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WireCalculatorTest {

  @Test
  fun copperResistivity() {
    assertEquals(0.01724, WireCalculator.resistivity(20.0), 1e-9)
    // 1 mm², 1 m przy 20 °C ≈ 17,2 mΩ; przy 70 °C ok. 20% więcej
    assertEquals(0.02063, WireCalculator.resistivity(70.0), 1e-4)
  }

  @Test
  fun fuelPump15AShortRunLimitedByFuse() {
    // pompa 15 A, 12 V, 2 m, masa przez karoserię, 3%, kabina, pojedynczy
    // bezpiecznik 15 × 1,5 = 22,5 → 25 A, przewód musi wytrzymać 25 A → 2,5 mm²
    val r = WireCalculator.size(15.0, 12.0, 2.0, false, 3.0, 30.0, 1.0, 1.5)
    assertEquals(25.0, r.fuseA!!, 1e-9)
    assertEquals(2.5, r.areaMm2!!, 1e-9)
    assertEquals(WireCalculator.Limit.AMPACITY, r.limit)
    assertEquals(30.0, r.relay!!.ratingA, 1e-9)
  }

  @Test
  fun longRunLimitedByVoltageDrop() {
    // 20 A, 12 V, 6 m + powrót masy przewodem = 12 m, 3% = 0,36 V, żyła 50 °C
    // A_min = 20 · 0,01927 · 12 / 0,36 ≈ 12,8 mm² → 16 mm²
    val r = WireCalculator.size(20.0, 12.0, 6.0, true, 3.0, 30.0, 1.0, 1.25)
    assertEquals(12.0, r.pathLengthM, 1e-9)
    assertEquals(12.85, r.minAreaForDropMm2, 0.05)
    assertEquals(16.0, r.areaMm2!!, 1e-9)
    assertEquals(WireCalculator.Limit.VOLTAGE_DROP, r.limit)
    assertEquals(0.289, r.dropV!!, 0.002)
  }

  @Test
  fun engineBayAndBundleDerating() {
    assertEquals(1.0, WireCalculator.ambientFactor(30.0), 1e-9)
    assertEquals(0.683, WireCalculator.ambientFactor(70.0), 1e-3)
    assertEquals(0.0, WireCalculator.ambientFactor(110.0), 1e-9)
    // 10 A lampy w komorze silnika w wiązce: bezpiecznik 15 A, obciążalność ×0,683×0,7
    // 1,5 mm²: 21 × 0,478 = 10,0 A < 15; 2,5: 13,9; 4: 18,2 → 4 mm²
    val r = WireCalculator.size(10.0, 12.0, 1.0, false, 5.0, 70.0, 0.7, 1.25)
    assertEquals(15.0, r.fuseA!!, 1e-9)
    assertEquals(4.0, r.areaMm2!!, 1e-9)
  }

  @Test
  fun tooBigCurrentHasNoSize() {
    val r = WireCalculator.size(400.0, 12.0, 2.0, false, 3.0, 30.0, 1.0, 1.25)
    assertNull(r.fuseA)
    assertNull(r.areaMm2)
  }

  @Test
  fun awgEquivalents() {
    assertEquals("AWG 16", WireCalculator.awgFor(1.5))
    assertEquals("AWG 14", WireCalculator.awgFor(2.5))
    assertEquals("AWG 20", WireCalculator.awgFor(0.5))
    assertEquals("AWG 1/0", WireCalculator.awgFor(50.0))
    assertEquals(1.307, WireCalculator.awgArea(16), 0.005)
  }
}
