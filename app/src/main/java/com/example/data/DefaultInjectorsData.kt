package com.example.data

import com.example.model.CharType
import com.example.model.CharacteristicInfo
import com.example.model.ComponentCategory
import com.example.model.DeadTimePoint
import com.example.model.DeadTimeTable
import com.example.model.PinInfo
import com.example.model.PinType
import com.example.model.TuningComponent

/**
 * Wtryskiwacze z publicznie dostępnymi danymi dead time (offset w funkcji napięcia).
 * Wszystkie liczby przepisane z kart producentów; źródło podane w importantNotes każdej pozycji.
 */
object DefaultInjectorsData {

  private const val DW_CDN = "https://cdn.shopify.com/s/files/1/0414/1681/8852/files/"

  private val injectorPinout = listOf(
    PinInfo(
      pinNumber = "Pin 1",
      name = "+12V Zasilanie po stacyjce",
      description = "+12V z przekaźnika wtryskiwaczy / pompy paliwa. Cewka wtryskiwacza nie ma polaryzacji, piny można zamienić.",
      type = PinType.POWER
    ),
    PinInfo(
      pinNumber = "Pin 2",
      name = "Sterowanie masą z ECU (Low Side)",
      description = "Wyjście INJ sterownika zwiera ten pin do masy na czas wtrysku.",
      type = PinType.INJECTOR
    )
  )

  private fun injectorCharacteristic(title: String) = CharacteristicInfo(
    type = CharType.OTHER,
    title = title,
    inputLabel = "Napięcie (V)",
    outputLabel = "Czas martwy (ms)",
    points = emptyList()
  )

  /** Tabela dead time: napięcia i czasy podane w tej samej kolejności. */
  private fun table(name: String, volts: List<String>, ms: List<String>, notes: String = ""): DeadTimeTable {
    require(volts.size == ms.size)
    return DeadTimeTable(
      tableName = name,
      pressureUnit = "bar",
      points = volts.zip(ms).map { (v, t) -> DeadTimePoint(v, t) },
      notes = notes
    )
  }

  private val dwVolts = listOf("8.0", "10.0", "12.0", "14.0", "16.0")

  private fun dwInjector(
    id: String,
    name: String,
    partNumber: String,
    description: String,
    pdf: String,
    flows: List<Int>, // cc/min przy 2, 3, 4, 5 bar
    slope: Int,
    deadTimes: List<List<String>>, // wiersze 2, 3, 4, 5 bar; kolumny 8/10/12/14/16 V
    extraNotes: String = ""
  ): TuningComponent {
    val pressures = listOf("2.0", "3.0", "4.0", "5.0")
    return TuningComponent(
      id = id,
      name = name,
      partNumber = partNumber,
      category = ComponentCategory.INJECTORS,
      shortDescription = description,
      pinout = injectorPinout,
      characteristic = injectorCharacteristic(name),
      flowRateCc = flows[1].toDouble(),
      flowPressureBar = 3.0,
      deadTimeTables = pressures.indices.map { i ->
        table(
          name = "${pressures[i]} bar (Diff)",
          volts = dwVolts,
          ms = deadTimes[i],
          notes = "Przepływ przy ${pressures[i]} bar: ${flows[i]} cc/min."
        )
      },
      importantNotes = buildString {
        append("• Przepływ (DW, pomiar pulsacyjny 3 bar / 13.5 V): 2 bar ${flows[0]} cc/min, 3 bar ${flows[1]} cc/min, 4 bar ${flows[2]} cc/min, 5 bar ${flows[3]} cc/min.\n")
        append("• Slope (część liniowa): $slope cc/min.\n")
        append("• Karta producenta nie podaje wtyczki ani rezystancji cewki – sprawdź na opakowaniu / u sprzedawcy dla konkretnej wersji (-XX- w numerze to wariant wtyczki / zestawu).\n")
        if (extraNotes.isNotBlank()) append(extraNotes).append("\n")
        append("• Źródło: DeatschWerks, Injector Characterization Summary (rev. 4/2018): $DW_CDN$pdf")
      },
      authorNick = "Społeczność Tunerów"
    )
  }

  fun getComponents(): List<TuningComponent> = listOf(
    // DeatschWerks 565cc – Subaru EJ top feed
    dwInjector(
      id = "dw_21s_0565",
      name = "Wtryskiwacze DeatschWerks 565cc (Subaru top feed)",
      partNumber = "DW 21S-XX-0565-XX (np. 21S-01-0565-4)",
      description = "Wtryskiwacze DeatschWerks 565 cc/min z serii 21S (Subaru EJ20/EJ25 top feed: WRX, STI, Legacy GT). Pełna tabela dead time od producenta dla 2–5 bar.",
      pdf = "21S-XX-0565-XX_Injector_Characterization_Summary.pdf",
      flows = listOf(496, 602, 698, 785),
      slope = 578,
      deadTimes = listOf(
        listOf("1.574", "1.060", "0.661", "0.377", "0.208"),
        listOf("1.653", "1.109", "0.695", "0.411", "0.258"),
        listOf("1.725", "1.185", "0.766", "0.469", "0.294"),
        listOf("2.087", "1.481", "1.003", "0.654", "0.434")
      )
    ),
    // DeatschWerks 440cc – seria 21S
    dwInjector(
      id = "dw_21s_0440",
      name = "Wtryskiwacze DeatschWerks 440cc (seria 21S)",
      partNumber = "DW 21S-XX-0440-X",
      description = "Wtryskiwacze DeatschWerks 440 cc z serii 21S (Subaru top feed). ~474 cc/min przy 3 bar. Pełna tabela dead time od producenta dla 2–5 bar.",
      pdf = "21S-XX-0440-X_Injector_Characterization_Summary.pdf",
      flows = listOf(394, 474, 555, 623),
      slope = 465,
      deadTimes = listOf(
        listOf("1.150", "0.799", "0.515", "0.300", "0.152"),
        listOf("1.191", "0.834", "0.544", "0.320", "0.164"),
        listOf("1.288", "0.889", "0.572", "0.338", "0.186"),
        listOf("1.513", "1.032", "0.657", "0.388", "0.226")
      )
    ),
    // DeatschWerks 39 lb/hr
    dwInjector(
      id = "dw_18u_0039",
      name = "Wtryskiwacze DeatschWerks 39 lb/hr (~418cc)",
      partNumber = "DW 18U-XX-0039-X",
      description = "Wtryskiwacze DeatschWerks 39 lb/hr z serii 18U. ~418 cc/min przy 3 bar. Pełna tabela dead time od producenta dla 2–5 bar.",
      pdf = "18U-XX-0039-X_Injector_Characterization_Summary.pdf",
      flows = listOf(344, 418, 482, 547),
      slope = 417,
      deadTimes = listOf(
        listOf("1.863", "1.332", "0.916", "0.613", "0.426"),
        listOf("2.102", "1.488", "1.011", "0.669", "0.463"),
        listOf("2.224", "1.599", "1.112", "0.762", "0.550"),
        listOf("2.513", "1.771", "1.200", "0.801", "0.575")
      )
    ),
    // DeatschWerks 13U 525
    dwInjector(
      id = "dw_13u_0525",
      name = "Wtryskiwacze DeatschWerks 13U-0525 (~638cc)",
      partNumber = "DW 13U-XX-0525-X",
      description = "Wtryskiwacze DeatschWerks z serii 13U, ~638 cc/min przy 3 bar. Pełna tabela dead time od producenta dla 2–5 bar.",
      pdf = "13U-XX-0525-X_Injector_Characterization_Summary.pdf",
      flows = listOf(504, 638, 772, 866),
      slope = 619,
      deadTimes = listOf(
        listOf("1.571", "1.180", "0.857", "0.601", "0.414"),
        listOf("1.611", "1.208", "0.879", "0.622", "0.438"),
        listOf("1.750", "1.343", "0.989", "0.714", "0.516"),
        listOf("1.889", "1.496", "1.155", "0.865", "0.628")
      ),
      extraNotes = "• Dopasowanie do konkretnego silnika nie zostało potwierdzone – sprawdź przed zakupem."
    ),

    // DeatschWerks 1800cc low-Z (peak & hold)
    TuningComponent(
      id = "dw_42m_1800",
      name = "Wtryskiwacze DeatschWerks 1800cc (Low-Z)",
      partNumber = "DW 42M-XX-1800-X",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Nisko-omowe (2.0 Ω) wtryskiwacze DeatschWerks 1800cc do benzyny i mieszanek z etanolem. Wymagają sterowania peak & hold. Tabela offsetu od producenta dla dwóch typów sterownika.",
      pinout = injectorPinout,
      characteristic = injectorCharacteristic("Wtryskiwacz DeatschWerks 1800cc Low-Z"),
      flowRateCc = 1806.0,
      flowPressureBar = 3.0,
      injectorImpedance = "Nisko-omowy (Low-Z) 2.0 Ω",
      deadTimeTables = listOf(
        table(
          name = "3.0 bar – sterownik A (2A peak / 0.5A hold)",
          volts = listOf("6.0", "8.0", "10.0", "11.0", "12.0", "13.0", "14.0", "15.0", "16.0"),
          ms = listOf("1.913", "1.279", "1.079", "0.946", "0.840", "0.765", "0.698", "0.642", "0.592"),
          notes = "Sterownik typu A: 2 A peak, 0.5 A hold, zener 43 V (np. Motec, Autronic A2)."
        ),
        table(
          name = "3.0 bar – sterownik B (4A peak / 1A hold)",
          volts = listOf("6.0", "8.0", "10.0", "11.0", "12.0", "13.0", "14.0", "15.0", "16.0"),
          ms = listOf("2.221", "1.203", "0.814", "0.638", "0.485", "0.357", "0.525", "0.452", "0.421"),
          notes = "Sterownik typu B: 4 A peak, 1 A hold, timer 4 ms, zener 33 V (np. AEM, Haltech, Motec, Autronic A4). Skok między 13 a 14 V jest w danych producenta: powyżej ~14 V sterownik przechodzi w tryb hold."
        )
      ),
      importantNotes = "• Rezystancja cewki: 2.0 Ω (Low-Z) – NIE podłączać bezpośrednio do wyjść saturated (High-Z). Potrzebny sterownik peak & hold albo rezystory.\n" +
        "• Przepływ statyczny: 1235 g/min n-heptanu przy 3 bar i 14.0 V (≈1806 cc/min wg przelicznika Bosch g/min ÷ 0.684). Slope 20.58 mg/ms.\n" +
        "• Paliwo: benzyna i mieszanki z etanolem.\n" +
        "• Karta nie podaje wtyczki – sprawdź dla swojej wersji (-XX-).\n" +
        "• Źródło: DeatschWerks, Fuel Injector Technical Data 42M-XX-1800-X (rev. 7/17/2015): ${DW_CDN}42M_1800cc_Technical_Data_Sheet.pdf",
      authorNick = "Społeczność Tunerów"
    ),

    // Injector Dynamics ID1050X / ID1050-XDS
    TuningComponent(
      id = "id_1050x",
      name = "Wtryskiwacze Injector Dynamics ID1050X / ID1050-XDS",
      partNumber = "ID1050X / ID1050-XDS",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Popularne wtryskiwacze Injector Dynamics 1065 cc/min przy 43.5 psi (3.0 bar). ID1050-XDS używa tych samych danych co ID1050X. Tabela dead time od producenta (6–15 V).",
      pinout = injectorPinout,
      characteristic = injectorCharacteristic("Wtryskiwacz Injector Dynamics ID1050X"),
      flowRateCc = 1065.0,
      flowPressureBar = 3.0,
      deadTimeTables = listOf(
        table(
          name = "3.0 bar (43.5 psid)",
          volts = listOf("6.0", "7.0", "8.0", "9.0", "10.0", "11.0", "12.0", "13.0", "14.0", "15.0"),
          ms = listOf("2.704", "2.301", "1.954", "1.663", "1.427", "1.256", "1.125", "1.013", "0.924", "0.851"),
          notes = "Dane ID dla Link ECU (8-24-17). Producent podaje jedną tabelę dla ciśnienia bazowego 43.5 psid; zakres pracy 29–87 psid."
        )
      ),
      importantNotes = "• Przepływ: 1065 cc/min przy 43.5 psid (3.0 bar).\n" +
        "• Minimalny efektywny czas wtrysku: 0.20 ms. ID podaje też tabelę korekty krótkich impulsów (short pulse adder) – pobierz ją ze strony ID dla swojego ECU.\n" +
        "• Wg ID: ID1050-XDS używa danych ID1050X.\n" +
        "• Wtyczka i rezystancja nie są podane w arkuszu – sprawdź na karcie produktu.\n" +
        "• Źródło: Injector Dynamics, \"ID1050x - Link Characterization Tables - 8-24-17\" (help.injectordynamics.com → Link Engine Management).",
      authorNick = "Społeczność Tunerów"
    ),

    // Siemens Deka IV 61 lb/hr
    TuningComponent(
      id = "siemens_deka_iv_61lb",
      name = "Wtryskiwacze Siemens Deka IV 61 lb/hr (668cc)",
      partNumber = "EFI Hardware 855-646H (długi) / 855-646HS (krótki)",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wysokooporowe (12 Ω) wtryskiwacze Siemens Deka IV 61 lb/hr (668 cc/min przy 3 bar), kompatybilne z etanolem. Producent podaje jeden offset 0.67 ms (bez tabeli od napięcia).",
      pinout = injectorPinout,
      characteristic = injectorCharacteristic("Wtryskiwacz Siemens Deka IV 61 lb/hr"),
      flowRateCc = 668.0,
      flowPressureBar = 3.0,
      injectorImpedance = "Wysoko-omowy (High-Z) 12.0 Ω",
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "3.0 bar – offset nominalny",
          pressureUnit = "bar",
          points = listOf(DeadTimePoint("—", "0.67")),
          notes = "Karta podaje tylko jedną wartość offsetu (0.67 ms) bez napięcia. Czas otwarcia / zamknięcia: 1.3 ms / 0.7 ms. Min. liniowy czas wtrysku: 1.5 ms. Pełną tabelę od napięcia trzeba zmierzyć lub wziąć z danych ECU."
        )
      ),
      importantNotes = "• Przepływ statyczny: 7.64 g/s n-heptanu (61 lb/hr, 668 cc) przy 300 kPa.\n" +
        "• Rezystancja cewki: 12.0 Ω, indukcyjność 11.6 mH.\n" +
        "• Wtyczka: Minitimer.\n" +
        "• Wersje: 855-646H długi korpus, 855-646HS krótki korpus.\n" +
        "• Źródło: EFI Hardware, Siemens Ethanol Compatible Injector Datasheet 855-646H / 855-646HS (efihardware.com/download/76 i /77).",
      authorNick = "Społeczność Tunerów"
    )
  )
}
