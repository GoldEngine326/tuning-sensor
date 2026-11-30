package com.example

import com.example.util.InjectorCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class InjectorCalculatorTest {

  @Test
  fun petrolTurbo300KmFourCylinders() {
    // 300 KM = 295,9 hp; × 0,60 = 177,5 lb/h; / 4 / 0,8 = 55,5 lb/h ≈ 567 cc/min
    val r = InjectorCalculator.required(300.0, 4, 0.60, 0.74, 80.0, 3.0, 3.0)
    assertEquals(177.54, r.totalLbHr, 0.05)
    assertEquals(55.48, r.perInjectorLbHr, 0.05)
    assertEquals(566.8, r.perInjectorCcMin, 0.5)
    assertEquals(r.perInjectorCcMin, r.ratedCcMin, 1e-9)
  }

  @Test
  fun higherWorkingPressureNeedsSmallerRatedInjector() {
    // przy 4 bar roboczych wystarczy mniejszy wtryskiwacz katalogowo (3 bar): × √(3/4)
    val r = InjectorCalculator.required(300.0, 4, 0.60, 0.74, 80.0, 4.0, 3.0)
    assertEquals(566.8 * 0.8660, r.ratedCcMin, 0.5)
  }

  @Test
  fun unitConversionRoundTrip() {
    val cc = InjectorCalculator.lbHrToCcMin(30.0, 0.74)
    assertEquals(30.0, InjectorCalculator.ccMinToLbHr(cc, 0.74), 1e-9)
  }

  @Test
  fun maxPowerIsInverseOfRequired() {
    val r = InjectorCalculator.required(250.0, 6, 0.80, 0.785, 85.0, 3.5, 3.0)
    val km = InjectorCalculator.maxPowerKm(r.ratedCcMin, 3.0, 3.5, 6, 0.80, 0.785, 85.0)
    assertEquals(250.0, km, 1e-6)
  }
}
