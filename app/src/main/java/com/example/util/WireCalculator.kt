package com.example.util

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Dobór przekroju przewodu, bezpiecznika i przekaźnika w instalacji samochodowej.
 *
 *  - Rezystancja miedzi: ρ(T) = 0,01724 · (1 + 0,00393 · (T − 20)) [Ω·mm²/m].
 *  - Spadek napięcia: ΔU = I · ρ · L / A, gdzie L to długość toru prądu
 *    (sam przewód plusowy przy masie przez karoserię, ×2 przy osobnym przewodzie masowym).
 *  - Obciążalność: orientacyjna tabela dla pojedynczego przewodu FLRY (PVC, 105 °C) w powietrzu
 *    przy 30 °C, z poprawką na temperaturę otoczenia √((Tmax − Tot) / (Tmax − 30)) i na wiązkę.
 *  - Bezpiecznik ma chronić przewód, więc przewód musi wytrzymać prąd znamionowy bezpiecznika.
 */
object WireCalculator {

  const val RHO_CU_20 = 0.01724
  const val ALPHA_CU = 0.00393
  /** Dopuszczalna temperatura żyły przewodu FLRY (PVC) [°C]. */
  const val CABLE_MAX_TEMP_C = 105.0
  /** Temperatura odniesienia tabeli obciążalności [°C]. */
  const val TABLE_AMBIENT_C = 30.0
  /** O ile żyła jest cieplejsza od otoczenia pod obciążeniem (do rezystancji) [°C]. */
  const val CONDUCTOR_RISE_C = 20.0

  /** Przekrój [mm²] → orientacyjna obciążalność ciągła [A] (pojedynczy przewód, 30 °C). */
  val SIZES: List<Pair<Double, Double>> = listOf(
    0.35 to 8.0,
    0.5 to 11.0,
    0.75 to 14.0,
    1.0 to 17.0,
    1.5 to 21.0,
    2.5 to 29.0,
    4.0 to 38.0,
    6.0 to 49.0,
    10.0 to 67.0,
    16.0 to 91.0,
    25.0 to 120.0,
    35.0 to 148.0,
    50.0 to 185.0,
    70.0 to 230.0,
    95.0 to 280.0
  )

  val FUSES: List<Double> = listOf(
    1.0, 2.0, 3.0, 4.0, 5.0, 7.5, 10.0, 15.0, 20.0, 25.0, 30.0, 35.0, 40.0,
    50.0, 60.0, 70.0, 80.0, 100.0, 125.0, 150.0, 175.0, 200.0, 225.0, 250.0, 300.0
  )

  enum class Ambient(val label: String, val tempC: Double) {
    CABIN("Kabina", 30.0),
    WARM("Pod podłogą / bagażnik", 50.0),
    ENGINE("Komora silnika", 70.0),
    HOT("Przy wydechu / turbinie", 85.0)
  }

  enum class Bundle(val label: String, val factor: Double) {
    SINGLE("Pojedynczy", 1.0),
    SMALL("Wiązka 2–6", 0.7),
    LARGE("Wiązka 7+", 0.55)
  }

  enum class Load(val label: String, val fuseFactor: Double) {
    RESISTIVE("Oświetlenie / grzałka / elektronika", 1.25),
    MOTOR("Silnik (pompa, wentylator)", 1.5)
  }

  enum class Limit { AMPACITY, VOLTAGE_DROP }

  /** Rezystywność miedzi w danej temperaturze [Ω·mm²/m]. */
  fun resistivity(tempC: Double): Double = RHO_CU_20 * (1 + ALPHA_CU * (tempC - 20.0))

  /** Mnożnik obciążalności dla temperatury otoczenia (0 przy temperaturze dopuszczalnej i wyżej). */
  fun ambientFactor(tempC: Double): Double =
    if (tempC >= CABLE_MAX_TEMP_C) 0.0
    else sqrt((CABLE_MAX_TEMP_C - tempC) / (CABLE_MAX_TEMP_C - TABLE_AMBIENT_C)).coerceAtMost(1.0)

  /** Spadek napięcia [V] na torze o długości [pathLengthM] przy przekroju [areaMm2]. */
  fun voltageDrop(currentA: Double, pathLengthM: Double, areaMm2: Double, tempC: Double): Double =
    currentA * resistivity(tempC) * pathLengthM / areaMm2

  /** Najmniejszy bezpiecznik standardowy ≥ [minA] (null gdy powyżej szeregu). */
  fun fuseFor(minA: Double): Double? = FUSES.firstOrNull { it >= minA - 1e-9 }

  fun fuseType(a: Double): String = when {
    a <= 30.0 -> "płaski (mini / ATO)"
    a <= 40.0 -> "płaski ATO / MAXI"
    a <= 100.0 -> "MAXI / MIDI"
    else -> "MEGA / ANL"
  }

  /** Popularne rozmiary AWG (n ≤ 0 to 1/0, 2/0, 3/0, 4/0). */
  private val COMMON_AWG = listOf(22, 20, 18, 16, 14, 12, 10, 8, 6, 4, 2, 0, -1, -2, -3)

  /** Najbliższy (w skali logarytmicznej) popularny rozmiar AWG dla przekroju [areaMm2]. */
  fun awgFor(areaMm2: Double): String {
    val n = COMMON_AWG.minBy { abs(ln(awgArea(it) / areaMm2)) }
    return if (n >= 1) "AWG $n" else "AWG ${1 - n}/0"
  }

  /** Pole przekroju dla AWG [mm²] (do testów i porównań). */
  fun awgArea(n: Int): Double = 0.012668 * 92.0.pow((36.0 - n) / 19.5)

  data class Relay(val ratingA: Double, val label: String)

  fun relayFor(minA: Double): Relay? = when {
    minA <= 20.0 -> Relay(20.0, "mikro 20 A")
    minA <= 30.0 -> Relay(30.0, "mini ISO 30 A")
    minA <= 40.0 -> Relay(40.0, "mini ISO 40 A")
    minA <= 70.0 -> Relay(70.0, "mini ISO wysokoprądowy 70 A")
    minA <= 100.0 -> Relay(100.0, "przekaźnik 100 A")
    minA <= 200.0 -> Relay(200.0, "stycznik 200 A")
    minA <= 300.0 -> Relay(300.0, "stycznik 300 A")
    else -> null
  }

  data class Result(
    val currentA: Double,
    /** Długość toru prądu (z powrotem masy, jeśli osobny przewód) [m]. */
    val pathLengthM: Double,
    /** Minimalny przekrój z warunku spadku napięcia [mm²]. */
    val minAreaForDropMm2: Double,
    /** Bezpiecznik dobrany do prądu obciążenia (null gdy prąd za duży). */
    val fuseA: Double?,
    /** Dobrany przekrój standardowy (null gdy poza tabelą). */
    val areaMm2: Double?,
    /** Obciążalność dobranego przewodu po poprawkach [A]. */
    val deratedAmpacityA: Double?,
    val dropV: Double?,
    val dropPercent: Double?,
    /** Moc tracona w przewodzie [W]. */
    val lossW: Double?,
    val limit: Limit?,
    val relay: Relay?
  )

  /**
   * @param currentA prąd obciążenia [A]
   * @param voltage napięcie instalacji [V]
   * @param lengthM długość przewodu od źródła do odbiornika (w jedną stronę) [m]
   * @param wireReturn true gdy masa wraca osobnym przewodem tego samego przekroju
   * @param maxDropPercent dopuszczalny spadek napięcia [%]
   * @param ambientC temperatura otoczenia [°C]
   * @param bundleFactor mnożnik obciążalności dla wiązki
   * @param fuseFactor zapas bezpiecznika ponad prąd obciążenia
   */
  fun size(
    currentA: Double,
    voltage: Double,
    lengthM: Double,
    wireReturn: Boolean,
    maxDropPercent: Double,
    ambientC: Double,
    bundleFactor: Double,
    fuseFactor: Double
  ): Result {
    val path = lengthM * if (wireReturn) 2.0 else 1.0
    val conductorC = ambientC + CONDUCTOR_RISE_C
    val rho = resistivity(conductorC)
    val maxDropV = voltage * maxDropPercent / 100.0
    val minAreaDrop = currentA * rho * path / maxDropV
    val fuse = fuseFor(currentA * fuseFactor)
    // przewód musi wytrzymać bezpiecznik, a przynajmniej sam prąd obciążenia
    val needAmp = fuse ?: currentA
    val derate = ambientFactor(ambientC) * bundleFactor

    val byAmp = SIZES.firstOrNull { it.second * derate >= needAmp - 1e-9 }
    val byDrop = SIZES.firstOrNull { it.first >= minAreaDrop - 1e-9 }
    val chosen = if (byAmp == null || byDrop == null) null else if (byAmp.first >= byDrop.first) byAmp else byDrop

    val limit = when {
      chosen == null -> null
      byAmp!!.first >= byDrop!!.first -> Limit.AMPACITY
      else -> Limit.VOLTAGE_DROP
    }
    val area = chosen?.first
    val drop = area?.let { voltageDrop(currentA, path, it, conductorC) }
    val relayNeed = maxOf(currentA * fuseFactor, fuse ?: 0.0)
    return Result(
      currentA = currentA,
      pathLengthM = path,
      minAreaForDropMm2 = minAreaDrop,
      fuseA = fuse,
      areaMm2 = area,
      deratedAmpacityA = chosen?.let { it.second * derate },
      dropV = drop,
      dropPercent = drop?.let { it / voltage * 100.0 },
      lossW = drop?.let { abs(it * currentA) },
      limit = limit,
      relay = relayFor(relayNeed)
    )
  }
}
