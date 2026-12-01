package com.example.util

/**
 * Wyszukuje na tekście odczytanym ze zdjęcia (OCR) ciągi wyglądające na numer katalogowy
 * czujnika, np. "0 281 002 437", "0261230042", "06E 905 115", "13627585493".
 *
 * Zwraca kandydatów w kolejności wystąpienia na zdjęciu, bez duplikatów (porównanie bez spacji,
 * kresek i kropek).
 */
object PartNumberExtractor {

  private const val MIN_LEN = 5
  private const val MAX_LEN = 20
  private const val MIN_DIGITS = 4

  fun extract(lines: List<String>, max: Int = 12): List<String> {
    val seen = HashSet<String>()
    val out = ArrayList<String>()
    fun add(candidate: String) {
      val c = candidate.trim()
      val compact = compact(c)
      if (!isValid(compact)) return
      if (seen.add(compact)) out.add(c)
    }

    for (line in lines) {
      val tokens = line.split(Regex("[\\s:;,()\\[\\]/\\\\|]+"))
        .map { cleanToken(it) }
        .filter { it.isNotEmpty() }

      // Okna kolejnych "liczbowych" fragmentów. Fragment z literą rozpoczyna nowe okno
      // (np. "0 281 002 437 12V" -> "0 281 002 437" i "12V"), żeby nie doklejać napięcia itp.
      val windows = ArrayList<MutableList<String>>()
      var current = mutableListOf<String>()
      var pendingLetter: String? = null
      for (tok in tokens) {
        val numberish = isNumberish(tok)
        if (!numberish) {
          if (current.isNotEmpty()) windows.add(current)
          current = mutableListOf()
          // Osobna litera A przed cyframi to numer Mercedesa, np. "A 004 153 71 28".
          pendingLetter = if (tok == "A") tok else null
          continue
        }
        if (tok.any { it.isLetter() } && current.isNotEmpty()) {
          windows.add(current)
          current = mutableListOf()
        }
        if (current.isEmpty() && pendingLetter != null) current.add(pendingLetter)
        pendingLetter = null
        current.add(tok)
      }
      if (current.isNotEmpty()) windows.add(current)

      for (w in windows) {
        add(w.joinToString(" "))
        if (w.size > 1) w.forEach { add(it) }
      }
    }
    return out.take(max)
  }

  /** Tekst bez spacji, kresek i kropek, wielkimi literami. */
  fun compact(text: String): String = text.uppercase().filterNot { it.isWhitespace() || it == '-' || it == '.' }

  private fun isValid(compact: String): Boolean =
    compact.length in MIN_LEN..MAX_LEN &&
      compact.count { it.isDigit() } >= MIN_DIGITS &&
      compact.all { it.isLetterOrDigit() } &&
      // Odrzuca np. "00000" albo "11111" z linii i ramek
      compact.toSet().size > 1

  private fun isNumberish(tok: String): Boolean =
    tok.any { it.isDigit() } && tok.all { it.isLetterOrDigit() || it == '-' || it == '.' }

  /** Obcina znaki interpunkcyjne z brzegów i poprawia typowe pomyłki OCR w ciągach cyfr. */
  private fun cleanToken(raw: String): String {
    val t = raw.trim { !(it.isLetterOrDigit()) }.uppercase()
    if (t.isEmpty()) return t
    // W fragmencie złożonym prawie wyłącznie z cyfr litera O to zero, a I/L to jedynka.
    val confusable = setOf('O', 'I', 'L')
    val digits = t.count { it.isDigit() }
    val others = t.count { it.isLetter() && it !in confusable }
    return if (digits >= 2 && others == 0 && t.any { it in confusable }) {
      t.map { when (it) { 'O' -> '0'; 'I', 'L' -> '1'; else -> it } }.joinToString("")
    } else {
      t
    }
  }
}
