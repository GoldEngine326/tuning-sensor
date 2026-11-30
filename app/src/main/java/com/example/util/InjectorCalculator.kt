package com.example.util

import kotlin.math.sqrt

/**
 * Dobór wydajności wtryskiwaczy do mocy.
 *
 *  - Zapotrzebowanie na paliwo [lb/h] = moc [hp] × BSFC [lb/(hp·h)].
 *  - Na jeden wtryskiwacz: dzielone przez liczbę cylindrów i maksymalne wypełnienie (duty cycle).
 *  - Przeliczenie lb/h ↔ cc/min przez gęstość paliwa.
 *  - Zmiana ciśnienia: Q2 = Q1 × √(P2 / P1).
 */
object InjectorCalculator {

  /** 1 KM (koń mechaniczny, PS) = 0,98632 hp. */
  const val KM_TO_HP = 0.98632
  const val GRAMS_PER_LB = 453.59237

  enum class Fuel(
    val label: String,
    /** Gęstość [g/cm³]. */
    val density: Double,
    val bsfcNa: Double,
    val bsfcBoost: Double
  ) {
    PETROL("Benzyna", 0.74, 0.50, 0.60),
    E85("E85", 0.785, 0.72, 0.82),
    CUSTOM("Własne", 0.74, 0.50, 0.60)
  }

  /** lb/h → cc/min przy danej gęstości paliwa. */
  fun lbHrToCcMin(lbHr: Double, density: Double): Double = lbHr * GRAMS_PER_LB / density / 60.0

  /** cc/min → lb/h przy danej gęstości paliwa. */
  fun ccMinToLbHr(ccMin: Double, density: Double): Double = ccMin * 60.0 * density / GRAMS_PER_LB

  /** Przeliczenie wydatku na inne ciśnienie paliwa. */
  fun flowAtPressure(flow: Double, fromBar: Double, toBar: Double): Double = flow * sqrt(toBar / fromBar)

  data class Result(
    /** Całkowite zapotrzebowanie silnika [lb/h]. */
    val totalLbHr: Double,
    /** Całkowite zapotrzebowanie silnika [l/h] (do doboru pompy). */
    val totalLitresPerHour: Double,
    /** Wymagany wydatek jednego wtryskiwacza przy ciśnieniu roboczym. */
    val perInjectorLbHr: Double,
    val perInjectorCcMin: Double,
    /** Wymagany wydatek jednego wtryskiwacza przeliczony na ciśnienie katalogowe. */
    val ratedCcMin: Double,
    val ratedLbHr: Double
  )

  /**
   * @param powerKm moc docelowa na wale [KM]
   * @param cylinders liczba cylindrów (= liczba wtryskiwaczy)
   * @param bsfc jednostkowe zużycie paliwa [lb/(hp·h)]
   * @param density gęstość paliwa [g/cm³]
   * @param maxDutyPercent maksymalne wypełnienie wtryskiwacza [%]
   * @param workingBar ciśnienie robocze paliwa [bar]
   * @param ratedBar ciśnienie, przy którym podawany jest wydatek wtryskiwacza [bar]
   */
  fun required(
    powerKm: Double,
    cylinders: Int,
    bsfc: Double,
    density: Double,
    maxDutyPercent: Double,
    workingBar: Double,
    ratedBar: Double
  ): Result {
    val hp = powerKm * KM_TO_HP
    val totalLbHr = hp * bsfc
    val perLbHr = totalLbHr / cylinders / (maxDutyPercent / 100.0)
    val perCc = lbHrToCcMin(perLbHr, density)
    val ratedCc = flowAtPressure(perCc, workingBar, ratedBar)
    val totalLh = lbHrToCcMin(totalLbHr, density) * 60.0 / 1000.0
    return Result(
      totalLbHr = totalLbHr,
      totalLitresPerHour = totalLh,
      perInjectorLbHr = perLbHr,
      perInjectorCcMin = perCc,
      ratedCcMin = ratedCc,
      ratedLbHr = ccMinToLbHr(ratedCc, density)
    )
  }

  /** Maksymalna moc [KM] dla posiadanych wtryskiwaczy (wydatek podany przy [ratedBar]). */
  fun maxPowerKm(
    injectorCcMin: Double,
    ratedBar: Double,
    workingBar: Double,
    cylinders: Int,
    bsfc: Double,
    density: Double,
    maxDutyPercent: Double
  ): Double {
    val atWorking = flowAtPressure(injectorCcMin, ratedBar, workingBar)
    val lbHr = ccMinToLbHr(atWorking, density) * cylinders * (maxDutyPercent / 100.0)
    return lbHr / bsfc / KM_TO_HP
  }
}
