package com.example.util

import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Dobór turbiny: przepływ powietrza i spręż (pressure ratio) w punktach pracy silnika.
 *
 *  - Gęstość w kolektorze: ρ = p / (R·T), R = 287,05 J/(kg·K).
 *  - Przepływ masowy: ṁ = VE · Vs · (n / 2) / 60 · ρ (silnik 4-suwowy, ssanie co 2 obroty).
 *  - Spręż: PR = (p_kolektora + strata za sprężarką) / (p_otoczenia − strata przed sprężarką).
 *  - Przepływ skorygowany (do map sprężarek): ṁ · √(T1 / T_ref) / (p1 / p_ref).
 *  - Z mocy: powietrze [lb/min] = hp · AFR · BSFC / 60 (wzór Garrett).
 */
object TurboCalculator {

  const val R_AIR = 287.05
  const val KG_S_TO_LB_MIN = 132.277
  const val KM_TO_HP = 0.98632
  const val T_REF_K = 298.15
  const val P_REF_BAR = 1.01325
  /** Wykładnik (κ − 1) / κ dla powietrza. */
  private const val ISENTROPIC_EXP = 0.2857

  data class Engine(
    val displacementL: Double,
    val vePercent: Double,
    /** Temperatura w kolektorze (za intercoolerem) [°C]. */
    val manifoldTempC: Double,
    /** Ciśnienie otoczenia (absolutne) [bar]. */
    val ambientBar: Double,
    val ambientTempC: Double,
    /** Spadek ciśnienia przed sprężarką (filtr, dolot) [bar]. */
    val inletLossBar: Double,
    /** Spadek ciśnienia za sprężarką (intercooler, rury) [bar]. */
    val outletLossBar: Double
  )

  data class Point(
    val rpm: Double,
    val kgPerS: Double,
    val lbPerMin: Double,
    /** Przepływ skorygowany do warunków odniesienia — oś X map sprężarek. */
    val correctedLbPerMin: Double,
    val pressureRatio: Double
  )

  private fun kelvin(c: Double) = c + 273.15

  /** Ciśnienie na wlocie sprężarki [bar abs]. */
  fun inletBar(e: Engine) = e.ambientBar - e.inletLossBar

  /** Spręż przy danym doładowaniu (nadciśnienie w kolektorze) [bar]. */
  fun pressureRatio(e: Engine, boostBar: Double): Double =
    (e.ambientBar + boostBar + e.outletLossBar) / inletBar(e)

  /** Przepływ masowy [kg/s] przy danych obrotach i doładowaniu. */
  fun massFlowKgS(e: Engine, rpm: Double, boostBar: Double): Double {
    val pPa = (e.ambientBar + boostBar) * 1e5
    val rho = pPa / (R_AIR * kelvin(e.manifoldTempC))
    val vdM3 = e.displacementL / 1000.0
    return e.vePercent / 100.0 * vdM3 * rpm / 120.0 * rho
  }

  fun correctedLbMin(e: Engine, lbMin: Double): Double =
    lbMin * sqrt(kelvin(e.ambientTempC) / T_REF_K) / (inletBar(e) / P_REF_BAR)

  fun point(e: Engine, rpm: Double, boostBar: Double): Point {
    val kg = massFlowKgS(e, rpm, boostBar)
    val lb = kg * KG_S_TO_LB_MIN
    return Point(rpm, kg, lb, correctedLbMin(e, lb), pressureRatio(e, boostBar))
  }

  /** Punkty pracy od ok. 40% do 100% maksymalnych obrotów (zaokrąglone do 100). */
  fun rpmPoints(maxRpm: Double): List<Double> {
    val fractions = listOf(0.4, 0.55, 0.7, 0.85)
    val pts = fractions.map { (Math.round(maxRpm * it / 100.0) * 100).toDouble() } + maxRpm
    return pts.filter { it > 0 }.distinct()
  }

  /** Wymagany przepływ powietrza [lb/min] dla mocy (na wale) w KM. */
  fun airflowForPowerLbMin(powerKm: Double, afr: Double, bsfc: Double): Double =
    powerKm * KM_TO_HP * afr * bsfc / 60.0

  /** Doładowanie [bar] potrzebne, by przy danych obrotach osiągnąć przepływ [lb/min]. */
  fun boostForAirflow(e: Engine, rpm: Double, lbMin: Double): Double {
    val kg = lbMin / KG_S_TO_LB_MIN
    val vdM3 = e.displacementL / 1000.0
    val rho = kg / (e.vePercent / 100.0 * vdM3 * rpm / 120.0)
    val pBar = rho * R_AIR * kelvin(e.manifoldTempC) / 1e5
    return pBar - e.ambientBar
  }

  /** Temperatura za sprężarką [°C] przy danej sprawności izentropowej. */
  fun compressorOutletTempC(e: Engine, pressureRatio: Double, efficiency: Double = 0.72): Double {
    val t1 = kelvin(e.ambientTempC)
    return t1 * (1 + (pressureRatio.pow(ISENTROPIC_EXP) - 1) / efficiency) - 273.15
  }
}
