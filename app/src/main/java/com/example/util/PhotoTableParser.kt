package com.example.util

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Jedno słowo rozpoznane na zdjęciu (np. przez ML Kit) z prostokątem położenia w pikselach.
 */
data class OcrToken(
  val text: String,
  val left: Float,
  val top: Float,
  val right: Float,
  val bottom: Float
) {
  val centerX: Float get() = (left + right) / 2f
  val centerY: Float get() = (top + bottom) / 2f
  val height: Float get() = bottom - top
}

/**
 * Zamienia rozpoznany tekst ze zdjęcia tabeli na wiersze liczb.
 * Kod nie zależy od Androida, dzięki czemu da się go sprawdzić testami jednostkowymi.
 */
object PhotoTableParser {

  private val numberRegex = Regex("""^[+\-−–]?\d+(?:[.,]\d+)?""")

  /**
   * Odczytuje liczbę z pojedynczego słowa. Obsługuje przecinek dziesiętny, minus typograficzny,
   * przedrostki k/M przyklejone do liczby (np. "15k", "5,9kΩ") oraz literę O pomyloną z zerem
   * między cyframi. Zwraca null, gdy słowo nie zaczyna się od liczby.
   */
  fun parseNumber(raw: String): Double? {
    var s = raw.trim()
      .replace(Regex("""(?<=\d)[Oo](?=\d)"""), "0")
      .replace(Regex("""(?<=\d)[lI|](?=\d)"""), "1")
      .trimEnd('.', ',', ';', ':')
    if (s.startsWith("(") ) s = s.drop(1)
    val m = numberRegex.find(s) ?: return null
    val numText = m.value
      .replace('−', '-')
      .replace('–', '-')
      .replace(',', '.')
    var value = numText.toDoubleOrNull() ?: return null
    val rest = s.substring(m.range.last + 1)
    // Przedrostek wielokrotności przyklejony do liczby, np. 15k, 2.2kΩ, 1M
    if (rest.isNotEmpty()) {
      val first = rest[0]
      val second = rest.getOrNull(1)
      val prefixLooksLikeUnit = second == null || second == 'Ω' || second == 'Q' || second == 'O' ||
        second == 'o' || second.isWhitespace() || second == ')'
      if (prefixLooksLikeUnit) {
        when (first) {
          'k', 'K' -> value *= 1_000.0
          'M' -> value *= 1_000_000.0
        }
      }
    }
    return value
  }

  /** Zapis liczby bez zbędnych zer na końcu, z kropką dziesiętną. */
  fun formatNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return ""
    val absV = abs(value)
    val decimals = when {
      absV == 0.0 -> 0
      absV >= 1000 -> 0
      absV >= 100 -> 1
      absV >= 10 -> 2
      absV >= 1 -> 3
      else -> 4
    }
    val factor = 10.0.pow(decimals)
    val rounded = (value * factor).roundToLong() / factor
    if (rounded == rounded.toLong().toDouble()) return rounded.toLong().toString()
    return rounded.toBigDecimal().stripTrailingZeros().toPlainString()
  }

  /**
   * Układa słowa w wiersze według położenia w pionie i zwraca dla każdego wiersza liczby
   * od lewej do prawej. Wiersze bez liczb (np. nagłówki) są pomijane.
   */
  fun buildRows(tokens: List<OcrToken>): List<List<Double>> {
    val usable = tokens.filter { it.text.isNotBlank() && it.height > 0f }
    if (usable.isEmpty()) return emptyList()
    val medianH = medianHeight(usable)
    return groupLines(usable).mapNotNull { row ->
      val merged = mergeSplitNumbers(row, medianH)
      val numbers = merged.mapNotNull { parseNumber(it.text) }
      numbers.takeIf { it.isNotEmpty() }
    }
  }

  internal fun medianHeight(tokens: List<OcrToken>): Float {
    val heights = tokens.map { it.height }.sorted()
    return heights[heights.size / 2]
  }

  /**
   * Układa słowa w linie według położenia w pionie, od góry do dołu.
   * W każdej linii słowa są posortowane od lewej do prawej.
   */
  fun groupLines(tokens: List<OcrToken>): List<List<OcrToken>> {
    val usable = tokens.filter { it.text.isNotBlank() && it.height > 0f }
    if (usable.isEmpty()) return emptyList()
    val tolerance = medianHeight(usable) * 0.55f

    val rows = mutableListOf<MutableList<OcrToken>>()
    val rowCenters = mutableListOf<Float>()
    for (t in usable.sortedBy { it.centerY }) {
      val idx = rowCenters.indexOfLast { abs(it - t.centerY) <= tolerance }
      if (idx >= 0) {
        rows[idx].add(t)
        rowCenters[idx] = rows[idx].map { it.centerY }.average().toFloat()
      } else {
        rows.add(mutableListOf(t))
        rowCenters.add(t.centerY)
      }
    }
    return rows.map { row -> row.sortedBy { it.left } }
  }

  /**
   * Łączy liczby rozbite na dwa słowa: spacja tysięcy ("12 500") albo minus oddzielony od cyfr ("- 20").
   */
  private fun mergeSplitNumbers(row: List<OcrToken>, medianH: Float): List<OcrToken> {
    val out = mutableListOf<OcrToken>()
    for (t in row) {
      val prev = out.lastOrNull()
      if (prev != null && prev.text in setOf("-", "−", "–") &&
        Regex("""^\d.*""").matches(t.text) &&
        t.left - prev.right in -2f..(medianH * 0.6f)
      ) {
        // Minus rozpoznany jako osobne słowo: "- 20"
        out[out.size - 1] = OcrToken("-" + t.text, prev.left, minOf(prev.top, t.top), t.right, maxOf(prev.bottom, t.bottom))
      } else if (prev != null &&
        Regex("""^[+\-−–]?\d{1,3}$""").matches(prev.text) &&
        Regex("""^\d{3}(?:[.,]\d+)?\D*$""").matches(t.text) &&
        t.left - prev.right in -2f..(medianH * 0.45f)
      ) {
        out[out.size - 1] = OcrToken(prev.text + t.text, prev.left, minOf(prev.top, t.top), t.right, maxOf(prev.bottom, t.bottom))
      } else {
        out.add(t)
      }
    }
    return out
  }

  /** Zamienia wiersze z kolumnami (dla tabel ułożonych poziomo). */
  fun transpose(rows: List<List<Double>>): List<List<Double>> {
    val width = rows.maxOfOrNull { it.size } ?: 0
    return (0 until width).map { c -> rows.mapNotNull { it.getOrNull(c) } }
  }

  /**
   * Czy tabela wygląda na poziomą: kilka długich wierszy (np. temperatura w pierwszym,
   * rezystancja w drugim), a nie wiele krótkich.
   */
  fun looksHorizontal(rows: List<List<Double>>): Boolean {
    if (rows.size !in 2..4) return false
    val maxLen = rows.maxOf { it.size }
    return maxLen >= 4 && maxLen > rows.size * 2
  }
}

/**
 * Przelicza stuknięcia na zdjęciu wykresu na wartości, na podstawie dwóch punktów odniesienia,
 * których wartości X i Y podał użytkownik. Osie mogą być liniowe albo logarytmiczne.
 */
data class ChartCalibration(
  val px1: Float, val py1: Float, val x1: Double, val y1: Double,
  val px2: Float, val py2: Float, val x2: Double, val y2: Double,
  val logX: Boolean = false,
  val logY: Boolean = false
) {
  /** Opis problemu z kalibracją albo null, gdy da się z niej liczyć. */
  fun problem(): String? = when {
    abs(px2 - px1) < 5f -> "Punkty odniesienia muszą leżeć w różnych miejscach w poziomie."
    abs(py2 - py1) < 5f -> "Punkty odniesienia muszą leżeć w różnych miejscach w pionie."
    x1 == x2 -> "Wartości X obu punktów odniesienia muszą się różnić."
    y1 == y2 -> "Wartości Y obu punktów odniesienia muszą się różnić."
    logX && (x1 <= 0.0 || x2 <= 0.0) -> "Na osi logarytmicznej X wartości muszą być większe od zera."
    logY && (y1 <= 0.0 || y2 <= 0.0) -> "Na osi logarytmicznej Y wartości muszą być większe od zera."
    else -> null
  }

  fun valueAt(px: Float, py: Float): Pair<Double, Double> =
    interpolate(px, px1, px2, x1, x2, logX) to interpolate(py, py1, py2, y1, y2, logY)

  private fun interpolate(p: Float, p1: Float, p2: Float, v1: Double, v2: Double, log: Boolean): Double {
    val t = (p - p1).toDouble() / (p2 - p1).toDouble()
    return if (log) {
      10.0.pow(log10(v1) + t * (log10(v2) - log10(v1)))
    } else {
      v1 + t * (v2 - v1)
    }
  }
}
