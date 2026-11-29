package com.example.util

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Obliczenia stopnia sprężania (CR) dla jednego cylindra.
 *
 * Wszystkie długości w mm, objętości w cm³ (cc), kąty w stopniach wału.
 *
 * Statyczny CR = (Vs + Vc) / Vc, gdzie:
 *  - Vs = objętość skokowa cylindra = π/4 · B² · S,
 *  - Vc = objętość komory sprężania w GMP = głowica + uszczelka + deck + tłok.
 */
object CompressionCalculator {

  /** Objętość walca o średnicy [diameterMm] i wysokości [heightMm], w cm³. */
  fun cylinderVolumeCc(diameterMm: Double, heightMm: Double): Double =
    PI / 4.0 * diameterMm * diameterMm * heightMm / 1000.0

  /** Objętość skokowa jednego cylindra w cm³. */
  fun sweptVolumeCc(boreMm: Double, strokeMm: Double): Double =
    cylinderVolumeCc(boreMm, strokeMm)

  /** Stopień sprężania z objętości skokowej i komory sprężania. */
  fun compressionRatio(sweptCc: Double, clearanceCc: Double): Double =
    (sweptCc + clearanceCc) / clearanceCc

  /** Objętość komory sprężania potrzebna do uzyskania danego CR: Vc = Vs / (CR − 1). */
  fun clearanceForRatio(sweptCc: Double, ratio: Double): Double =
    sweptCc / (ratio - 1.0)

  /** Składniki komory sprężania (cm³). */
  data class ClearanceBreakdown(
    val chamberCc: Double,
    val gasketCc: Double,
    val deckCc: Double,
    val pistonCc: Double
  ) {
    val totalCc: Double get() = chamberCc + gasketCc + deckCc + pistonCc
  }

  /**
   * Komora sprężania ze składników.
   *
   * @param deckMm odległość denka tłoka od płaszczyzny bloku w GMP: dodatnia gdy tłok poniżej
   *   płaszczyzny, ujemna gdy tłok wystaje.
   * @param pistonCc objętość denka tłoka: dodatnia dla wgłębienia i kieszeni zaworowych,
   *   ujemna dla kopuły.
   */
  fun clearance(
    boreMm: Double,
    chamberCc: Double,
    gasketBoreMm: Double,
    gasketThicknessMm: Double,
    deckMm: Double,
    pistonCc: Double
  ): ClearanceBreakdown = ClearanceBreakdown(
    chamberCc = chamberCc,
    gasketCc = cylinderVolumeCc(gasketBoreMm, gasketThicknessMm),
    deckCc = cylinderVolumeCc(boreMm, deckMm),
    pistonCc = pistonCc
  )

  /**
   * Położenie tłoka (mm od GMP) przy kącie wału [crankDegFromTdc] liczonym od GMP.
   * x = r(1 − cos θ) + L − √(L² − r² sin² θ)
   */
  fun pistonPositionFromTdcMm(strokeMm: Double, rodLengthMm: Double, crankDegFromTdc: Double): Double {
    val r = strokeMm / 2.0
    val theta = Math.toRadians(crankDegFromTdc)
    val s = r * sin(theta)
    return r * (1.0 - cos(theta)) + rodLengthMm - sqrt(rodLengthMm * rodLengthMm - s * s)
  }

  /** Kąt zamknięcia dolotu po DMP z czasu otwarcia i osi krzywki: IVC = czas/2 + ICL − 180. */
  fun ivcFromDuration(durationDeg: Double, intakeCenterlineDeg: Double): Double =
    durationDeg / 2.0 + intakeCenterlineDeg - 180.0

  data class DynamicResult(
    val effectiveStrokeMm: Double,
    val effectiveSweptCc: Double,
    val dynamicRatio: Double
  )

  /**
   * Dynamiczny CR: sprężanie liczone od chwili zamknięcia zaworu dolotowego.
   * @param ivcAbdcDeg kąt zamknięcia dolotu po DMP.
   */
  fun dynamicRatio(
    boreMm: Double,
    strokeMm: Double,
    rodLengthMm: Double,
    ivcAbdcDeg: Double,
    clearanceCc: Double
  ): DynamicResult {
    val x = pistonPositionFromTdcMm(strokeMm, rodLengthMm, 180.0 - ivcAbdcDeg)
    val vEff = cylinderVolumeCc(boreMm, x)
    return DynamicResult(x, vEff, compressionRatio(vEff, clearanceCc))
  }

  /** Uproszczony „efektywny CR” przy doładowaniu: CR · (p + 1,013) / 1,013. */
  fun boostedRatio(ratio: Double, boostBar: Double): Double =
    ratio * (boostBar + ATM_BAR) / ATM_BAR

  /**
   * Zmiana potrzebna, by przejść z [currentRatio] na [targetRatio], bez znajomości komory.
   * Wartości dodatnie = trzeba DODAĆ objętość (obniżyć CR), ujemne = trzeba ZABRAĆ (podnieść CR).
   */
  data class TargetChange(
    val currentClearanceCc: Double,
    val targetClearanceCc: Double,
    /** Różnica objętości komory (cm³). */
    val deltaVolumeCc: Double,
    /** Zmiana grubości uszczelki (mm) przy podanej średnicy otworu uszczelki. */
    val gasketDeltaMm: Double,
    /** Zmiana wysokości tłoka względem bloku (mm): dodatnia = tłok niżej / gruba podkładka. */
    val deckDeltaMm: Double
  )

  fun targetChange(
    boreMm: Double,
    strokeMm: Double,
    currentRatio: Double,
    targetRatio: Double,
    gasketBoreMm: Double = boreMm
  ): TargetChange {
    val vs = sweptVolumeCc(boreMm, strokeMm)
    val vcNow = clearanceForRatio(vs, currentRatio)
    val vcTarget = clearanceForRatio(vs, targetRatio)
    val dv = vcTarget - vcNow
    return TargetChange(
      currentClearanceCc = vcNow,
      targetClearanceCc = vcTarget,
      deltaVolumeCc = dv,
      gasketDeltaMm = dv / cylinderVolumeCc(gasketBoreMm, 1.0),
      deckDeltaMm = dv / cylinderVolumeCc(boreMm, 1.0)
    )
  }

  const val ATM_BAR = 1.013
}
