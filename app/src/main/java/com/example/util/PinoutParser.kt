package com.example.util

/** Pin odczytany ze zdjęcia opisu wtyczki. [typeName] to nazwa wartości PinType. */
data class ParsedPin(
  val number: String,
  val name: String,
  val wireColor: String,
  val typeName: String
)

/**
 * Zamienia rozpoznany tekst ze zdjęcia opisu wtyczki (np. „1 GND masa”, „Pin 2: +5V”,
 * tabela „Pin | Funkcja | Kolor”) na listę pinów. Kod nie zależy od Androida.
 */
object PinoutParser {

  private val pinWords = setOf("pin", "pins", "nr", "nr.", "no", "no.", "#", "kontakt", "terminal", "styk")
  private val pinNumberRegex = Regex("""^#?([A-Za-z]?\d{1,3}[A-Za-z]?)$""")
  private val leadingSeparators = charArrayOf('-', '–', '—', ':', '|', '=', '.', ',', ';', ')', ' ')

  private val colorPrefixes: List<Pair<List<String>, String>> = listOf(
    listOf("czerwon", "red", "rot") to "Czerwony",
    listOf("brąz", "braz", "brown", "braun") to "Brązowy",
    listOf("biał", "bial", "white", "weiß", "weiss") to "Biały",
    listOf("niebiesk", "blue", "blau") to "Niebieski",
    listOf("czarn", "black", "schwarz") to "Czarny",
    listOf("żółt", "zolt", "yellow", "gelb") to "Żółty",
    listOf("zielon", "green", "grün", "grun") to "Zielony",
    listOf("szar", "grey", "gray", "grau") to "Szary",
    listOf("pomarańcz", "pomarancz", "orange") to "Pomarańczowy",
    listOf("fiolet", "violet", "purple") to "Fioletowy",
    listOf("różow", "rozow", "pink") to "Różowy"
  )

  /** Skróty kolorów przewodów według IEC 60757 (tylko wielkimi literami, żeby nie łapać zwykłych słów). */
  private val colorCodes = mapOf(
    "RD" to "Czerwony", "BN" to "Brązowy", "WH" to "Biały", "BU" to "Niebieski", "BK" to "Czarny",
    "YE" to "Żółty", "GN" to "Zielony", "GY" to "Szary", "OG" to "Pomarańczowy", "VT" to "Fioletowy", "PK" to "Różowy"
  )

  /** Kolor przewodu zapisany w słowie albo null. Przy parach jak „BK/WH” liczy się pierwszy. */
  fun colorOf(word: String): String? {
    val first = word.trim().split('/', '-', '_').firstOrNull()?.trim(*leadingSeparators) ?: return null
    if (first.isEmpty()) return null
    colorCodes[first]?.let { return it }
    val lower = first.lowercase()
    if (lower.length < 3) return null
    return colorPrefixes.firstOrNull { (prefixes, _) -> prefixes.any { lower.startsWith(it) } }?.second
  }

  /** Odgaduje rodzaj pinu z jego opisu. Zwraca nazwę wartości PinType. */
  fun guessTypeName(name: String): String {
    val l = " " + name.lowercase() + " "
    fun has(vararg patterns: String) = patterns.any { Regex(it).containsMatchIn(l) }
    return when {
      has("""sensor\s*(gnd|ground|masa)""", """masa\s+czujn""", """sig(nal)?\s*(gnd|ground)""", """\be2\b""") -> "SENSOR_GND"
      has("""heater""", """grza[łl]""", """\bhtr\b""") -> "HEATER"
      has("""motor""", """silnik""", """\bm[+\-]""") -> "MOTOR"
      has("""\btps\b""", """throttle\s+pos""", """po[łl]o[żz]eni\w*\s+przepustn""") -> "TPS"
      has("""inject""", """wtry""", """\binj""") -> "INJECTOR"
      has("""ignit""", """zap[łl]on""", """\bigt\b""", """trigger""") -> "IGNITION"
      has("""\bcan\b""", """\bcan[\s_-]?[hl]""", """\blin\b""", """k[\s-]?line""", """\brx\b""", """\btx\b""") -> "COMMUNICATION"
      has("""\b5\s?v\b""", """vref""", """\bvcc\b""", """\bvc\b""") -> "VREF"
      has("""\b12\s?v\b""", """\+\s?b\b""", """batt""", """\bu\s?bat""", """zasilan""", """power""", """supply""") -> "POWER"
      has("""\bgnd\b""", """ground""", """\bmasa\b""", """\be1\b""", """\bmass""") -> "GROUND"
      has("""input""", """wej[śs]ci""") -> "SIGNAL_IN"
      has("""signal""", """sygna[łl]""", """output""", """\bout\b""", """wyj[śs]ci""") -> "SIGNAL_OUT"
      else -> "OTHER"
    }
  }

  /** Numer pinu z pojedynczego słowa (np. „1”, „12.”, „A3”, „(4)”, „#2”) albo null. */
  fun pinNumberOf(word: String): String? {
    val cleaned = word.trim().trimStart('(', '[').trimEnd(*leadingSeparators).trimEnd(']')
    return pinNumberRegex.matchEntire(cleaned)?.groupValues?.get(1)?.uppercase()
  }

  /** Rozpoznaje piny z linii tekstu (każda linia to słowa od lewej do prawej). */
  fun parseLines(lines: List<List<String>>): List<ParsedPin> {
    val numbered = mutableListOf<ParsedPin>()
    var sawNumber = false
    for (words in lines) {
      var rest = words.filter { it.isNotBlank() }
      // „Pin 3”, „Nr 3”
      while (rest.isNotEmpty() && rest.first().lowercase().trimEnd(':', '.') in pinWords.map { it.trimEnd('.') }) {
        rest = rest.drop(1)
      }
      if (rest.isEmpty()) continue
      // „PIN3” jako jedno słowo
      val firstWord = rest.first().replace(Regex("""^(?i)pin"""), "")
      val number = pinNumberOf(firstWord) ?: continue
      // Nie bierzemy samych wartości typu „12V” albo „5V” za numer pinu
      if (number.endsWith("V") && firstWord.trimEnd(*leadingSeparators).endsWith("V", ignoreCase = true)) continue
      sawNumber = true
      val pin = buildPin(number, rest.drop(1)) ?: continue
      numbered.add(pin)
    }
    if (numbered.isNotEmpty() || sawNumber) return numbered

    // Brak numerów: każda linia z tekstem to kolejny pin
    return lines.mapNotNull { words -> words.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() } }
      .mapIndexedNotNull { idx, words -> buildPin((idx + 1).toString(), words) }
  }

  private fun buildPin(number: String, words: List<String>): ParsedPin? {
    var color = ""
    val nameWords = mutableListOf<String>()
    for (w in words) {
      val c = colorOf(w)
      if (c != null && color.isEmpty()) {
        color = c
      } else {
        nameWords.add(w)
      }
    }
    val name = nameWords.joinToString(" ")
      .trimStart(*leadingSeparators)
      .trimEnd('|', ' ', ';', ',')
      .replace(Regex("""\s*\|\s*"""), " ")
      .trim()
    if (name.isEmpty() && color.isEmpty()) return null
    return ParsedPin(number = number, name = name, wireColor = color, typeName = guessTypeName(name))
  }

  /** Rozpoznaje piny bezpośrednio ze słów rozpoznanych na zdjęciu. */
  fun parseTokens(tokens: List<OcrToken>): List<ParsedPin> =
    parseLines(PhotoTableParser.groupLines(tokens).map { line -> line.map { it.text } })
}
