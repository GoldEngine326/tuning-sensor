package com.example.data

import com.example.model.CalibrationPoint
import com.example.model.CharType
import com.example.model.CharacteristicInfo
import com.example.model.ComponentCategory
import com.example.model.DeadTimePoint
import com.example.model.DeadTimeTable
import com.example.model.PinInfo
import com.example.model.PinType
import com.example.model.TuningComponent

/**
 * Paczka części do jednorazowego importu przez Administratora (menu boczne → „Importuj sprawdzone części”).
 *
 * Zasada: wpisane są tylko wartości, które znalazły się w podanym źródle (karta katalogowa,
 * dokumentacja producenta sterownika lub opis sprzedawcy). Gdy źródło czegoś nie podaje
 * albo źródła sobie przeczą, pole zostaje puste, a w „Ważnych uwagach” jest opis, czego brakuje.
 * Każda część ma listę źródeł na końcu uwag, żeby można było to sprawdzić samodzielnie.
 *
 * Autor (nick) i konto są ustawiane w chwili importu na zalogowanego Administratora.
 */
object VerifiedComponentsData {

  private fun pin(
    number: String,
    name: String,
    description: String,
    type: PinType,
    wireColor: String = "",
    connector: String = ""
  ) = PinInfo(
    pinNumber = number,
    name = name,
    description = description,
    wireColor = wireColor,
    type = type,
    connectorName = connector
  )

  private fun noCharacteristic() = CharacteristicInfo(
    type = CharType.OTHER,
    title = "",
    inputLabel = "",
    outputLabel = "",
    points = emptyList(),
    formulaOrNotes = ""
  )

  private fun pressureChar(title: String, points: List<Pair<String, String>>, notes: String) = CharacteristicInfo(
    type = CharType.VOLTAGE_PRESSURE,
    title = title,
    inputLabel = "Ciśnienie (kPa)",
    outputLabel = "Napięcie (V)",
    points = points.map { (kpa, v) -> CalibrationPoint(kpa, "kPa", v, "V") },
    formulaOrNotes = notes
  )

  private fun ntcChar(title: String, points: List<Pair<String, String>>, notes: String = "") = CharacteristicInfo(
    type = CharType.RESISTANCE_TEMP,
    title = title,
    inputLabel = "Temperatura (°C)",
    outputLabel = "Rezystancja (Ω)",
    points = points.map { (t, r) -> CalibrationPoint(t, "°C", r, "Ω") },
    formulaOrNotes = notes
  )

  private fun sources(vararg urls: String) = "\n\nŹródła:\n" + urls.joinToString("\n") { "• $it" }

  private const val NOT_CONFIRMED_PINOUT = "• Pinout: nie znalazłem źródła, które podaje go dla tego numeru części, więc pole jest puste."

  fun getComponents(): List<TuningComponent> = listOf(
    // ───────────────────────── CEWKI ZAPŁONOWE ─────────────────────────
    TuningComponent(
      id = "verified_coil_vag_07k905715g",
      name = "Cewka zapłonowa VAG 07K 905 715 G (TFSI, czarna)",
      partNumber = "07K 905 715 G (zastępuje m.in. 07K 905 715 D / E / F, 06F 905 115 A / B / C / E / F, 06H 905 115 B)",
      category = ComponentCategory.COILS,
      shortDescription = "Fabryczna cewka z silników EA113 i EA888 (2.0 TFSI / TSI) Audi i Volkswagen. Nowsza wersja popularnej „cewki R8”, aktywna (z wbudowanym stopniem mocy).",
      pinout = emptyList(),
      characteristic = CharacteristicInfo(
        type = CharType.DWELL_TIME,
        title = "Dwell vs napięcie (Haltech, cewki Audi FSI)",
        inputLabel = "Napięcie instalacji (V)",
        outputLabel = "Czas ładowania (ms)",
        points = listOf(
          CalibrationPoint("6", "V", "6.0", "ms"),
          CalibrationPoint("8", "V", "5.0", "ms"),
          CalibrationPoint("10", "V", "4.0", "ms"),
          CalibrationPoint("12", "V", "3.0", "ms"),
          CalibrationPoint("14", "V", "2.5", "ms"),
          CalibrationPoint("16", "V", "2.2", "ms")
        ),
        formulaOrNotes = "Sugerowana tabela Haltech z artykułu „VW/Audi FSI Ignition Coil”, opisanego dla 06E 905 115 E (wcześniejsza cewka z tej samej rodziny). Haltech: tryb Constant Charge, zbocze Falling."
      ),
      importantNotes = "• Lista numerów zastępowanych wg sprzedawcy VAG Parts.\n" +
        NOT_CONFIRMED_PINOUT + "\n" +
        "• Dwell: tabela Haltech dla cewek Audi FSI (artykuł opisuje 06E 905 115 E, nie 07K 905 715 G): 6 V 6.0 ms, 8 V 5.0, 10 V 4.0, 12 V 3.0, 14 V 2.5, 16 V 2.2. To wartości sugerowane przez dostawcę ECU, nie karta producenta cewki.\n" +
        "• Haltech podaje pinout 06E 905 115 E: 1 +12 V, 2 masa do głowicy, 3 sygnał z ECU, 4 masa do głowicy. Nie potwierdziłem, że 07K ma ten sam układ.\n" +
        "• Dla czerwonej cewki Audi R8 (Denso 673-9302) Adam Walmsley z Link ECU podaje „około 1.6 ms przy 14 V”, a przy 2.5 ms cewka pobiera około 16 A." +
        sources(
          "https://support.haltech.com/portal/en/kb/articles/vw-audi-fsi-ignition-coil",
          "https://www.vagparts.com.au/products/ignition-coil-pack-07k905715f",
          "https://www.hpacademy.com/forum/general-tuning-discussion/show/audi-r8-ignition-coil-dwell-settings",
          "https://audizine.com/forum/showthread.php/745291-New-FSI-coil-pack-revision-07K905715G"
        )
    ),
    TuningComponent(
      id = "verified_coil_vag_06a905115d",
      name = "Cewka zapłonowa VAG 06A 905 115 D (1.8T 20V)",
      partNumber = "06A 905 115 D",
      category = ComponentCategory.COILS,
      shortDescription = "Cewka typu „coil on plug” z silników 1.8T 20V (Golf IV, Audi TT, A4 B6). Wersja 4-pinowa.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = NOT_CONFIRMED_PINOUT + "\n" +
        "• Dla starszej 4-pinowej cewki 06B 905 115 L opis (Dave Forgie) podaje: Pin 1 zasilanie uzwojenia pierwotnego, Pin 2 masa wbudowanego stopnia mocy, Pin 3 sygnał 5 V z ECU, Pin 4 masa uzwojenia wtórnego. Nie potwierdziłem, że 06A 905 115 D ma ten sam układ.\n" +
        "• Dwell: brak danych w źródłach." +
        sources(
          "https://www.ecstuning.com/News/MKIV18t_CoilpackOptions/",
          "https://audiworld.com/forums/audi-original-%22s%22-cars-25/1-8t-coil-pack-conversion-pin-outs-2159331"
        )
    ),
    TuningComponent(
      id = "verified_coil_gm_d585",
      name = "Cewka zapłonowa GM LS „truck coil” D585",
      partNumber = "D585 / GM 12570616",
      category = ComponentCategory.COILS,
      shortDescription = "Cewka z ciężarówek GM z silnikami LS, popularna w swapach i projektach standalone.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = NOT_CONFIRMED_PINOUT + " Pinout cewek Gen IV (LS2/LS3) jest w osobnym wpisie D514A.\n" +
        "• Numer GM 12570616: nie znalazłem źródła, które przypisuje go do D585. Sprawdź przed zakupem.\n" +
        "• Dwell: brak tabeli producenta. Na forum LS1Tech użytkownicy piszą, że cewka sama odpala przy ładowaniu około 4.5–5 ms, i radzą nie przekraczać 4.5 ms." +
        sources("https://ls1tech.com/forums/forced-induction/1856788-d585-coils-dwell-time.html")
    ),
    TuningComponent(
      id = "verified_coil_gm_ls_gen4_d514a",
      name = "Cewka zapłonowa GM LS2 / LS3 (Gen IV) D514A",
      partNumber = "D514A / GM 12611424",
      category = ComponentCategory.COILS,
      shortDescription = "Cewka z silników GM LS Gen IV (LS2, LS3). Ma wbudowany stopień mocy, sterowana sygnałem z ECU.",
      pinout = listOf(
        pin("A", "Masa (głowica)", "Masa przykręcona do głowicy silnika.", PinType.GROUND),
        pin("B", "Masa sygnałowa ECU", "Do masy sygnałowej sterownika (ECU Signal Ground).", PinType.SENSOR_GND),
        pin("C", "Sygnał zapłonu z ECU", "Wyjście zapłonowe ECU (Ignition Output).", PinType.IGNITION),
        pin("D", "+12 V", "Zasilanie +12 V.", PinType.POWER)
      ),
      characteristic = noCharacteristic(),
      importantNotes = "• Pinout wg Haltech dla cewek LS2/LS3 (Gen IV). Litery pinów są na obudowie wtyczki.\n" +
        "• Haltech: tryb „Constant Charge”, zbocze opadające (Falling). Zbocze narastające (Rising) uszkodzi cewki.\n" +
        "• Haltech: ładowanie cewek LS2 dłużej niż około 5 ms może powodować samoczynne wyładowanie.\n" +
        "• Dwell: Haltech podaje tabelę tylko jako obrazek, więc nie jest przepisana.\n" +
        "• Numery D514A / 12611424: nie znalazłem źródła, które przypisuje je do tego pinoutu. Sprawdź przed zakupem." +
        sources(
          "https://support.haltech.com/portal/en/kb/articles/ls2-ignition-coil",
          "https://support.haltech.com/portal/en/kb/articles/ls2-ls3-gen-4-engine"
        )
    ),
    TuningComponent(
      id = "verified_coil_honda_k_series",
      name = "Cewka zapłonowa Honda seria K (K20 / K24)",
      partNumber = "30520-PNA-007",
      category = ComponentCategory.COILS,
      shortDescription = "Cewka „coil on plug” z silników Honda serii K, z wbudowanym stopniem mocy.",
      pinout = listOf(
        pin("1", "Sygnał z ECU", "Wyjście zapłonowe ECU (Ignition Output).", PinType.IGNITION),
        pin("2", "Masa (głowica)", "Masa do głowicy silnika.", PinType.GROUND),
        pin("3", "+12 V po stacyjce", "Zasilanie +12 V (switched).", PinType.POWER)
      ),
      characteristic = noCharacteristic(),
      importantNotes = "• Pinout wg Haltech dla silników Honda serii K.\n" +
        "• Haltech: tryb „Constant Charge”, zbocze opadające (Falling).\n" +
        "• Dwell: Haltech podaje tabelę tylko jako obrazek, więc nie jest przepisana.\n" +
        "• Numer 30520-PNA-007: nie znalazłem źródła, które przypisuje go do tego pinoutu. Sprawdź przed zakupem." +
        sources(
          "https://support.haltech.com/portal/en/kb/articles/thomas-te",
          "https://hpacademy.com/forum/general-tuning-discussion/show/honda-k20-coils-are-these-ve-edgedwell"
        )
    ),

    TuningComponent(
      id = "verified_coil_bosch_0221503407",
      name = "Cewka Bosch Double Fire Coil 2x2 (0 221 503 407)",
      partNumber = "0 221 503 407",
      category = ComponentCategory.COILS,
      shortDescription = "Podwójna cewka Bosch (2 x 2 iskry, wasted spark) bez wbudowanego modułu zapłonowego.",
      pinout = emptyList(),
      characteristic = CharacteristicInfo(
        type = CharType.DWELL_TIME,
        title = "Dwell vs napięcie przy prądzie pierwotnym 8 A (karta Bosch)",
        inputLabel = "Napięcie instalacji (V)",
        outputLabel = "Czas ładowania (ms)",
        points = listOf(
          CalibrationPoint("6", "V", "22.2", "ms"),
          CalibrationPoint("8", "V", "8.1", "ms"),
          CalibrationPoint("10", "V", "5.4", "ms"),
          CalibrationPoint("12", "V", "4.1", "ms"),
          CalibrationPoint("14", "V", "3.3", "ms"),
          CalibrationPoint("16", "V", "2.7", "ms"),
          CalibrationPoint("20", "V", "2.0", "ms"),
          CalibrationPoint("22", "V", "1.8", "ms"),
          CalibrationPoint("24", "V", "1.6", "ms")
        ),
        formulaOrNotes = "Wykres pokazuje kolumnę 8 A. Pełna tabela dla 5–10 A jest w notatkach. Bosch: właściwy dwell trzeba sprawdzić pomiarem prądu."
      ),
      importantNotes = "• Charakterystyczne czasy dwell [ms] wg karty Bosch (U_batt / prąd pierwotny 5 A, 6 A, 7 A, 8 A, 9 A, 10 A):\n" +
        "  6 V: 6.9, 9.3, 13.1, 22.2, –, –\n" +
        "  8 V: 4.2, 5.3, 6.7, 8.1, 9.8, 12.0\n" +
        "  10 V: 3.0, 3.8, 4.6, 5.4, 6.2, 7.0\n" +
        "  12 V: 2.4, 2.9, 3.5, 4.1, 4.6, 5.1\n" +
        "  14 V: 1.9, 2.4, 2.8, 3.3, 3.6, 4.0\n" +
        "  16 V: 1.6, 2.0, 2.4, 2.7, 3.0, 3.3\n" +
        "  20 V: 1.2, 1.5, 1.8, 2.0, 2.3, 2.5\n" +
        "  22 V: 1.1, 1.3, 1.6, 1.8, 2.0, 2.2\n" +
        "  24 V: 1.0, 1.2, 1.4, 1.6, 1.8, 2.0\n" +
        "• Wartości zmierzone bez rezystancji wiązki. Rezystancja wiązki musi być mniejsza niż rezystancja uzwojenia pierwotnego.\n" +
        "• Cewka NIE ma wbudowanego tranzystora. Wymaga ECU z dwoma stopniami mocy zapłonu (IGBT lub BIP).\n" +
        "• Do świec potrzebne są przewody zapłonowe. Numery na cewce oznaczają cylindry, a nie kolejność zapłonu.\n" + NOT_CONFIRMED_PINOUT +
        sources("https://finjector.com/documents/550bedaf32fb6/Double_Fire_Coil_2x2_Datasheet_0221503407.pdf")
    ),

    // ───────────────────────── MAP SENSORY ─────────────────────────
    TuningComponent(
      id = "verified_map_bosch_0281002437",
      name = "TMAP Bosch 0 281 002 437 (20–300 kPa z czujnikiem IAT)",
      partNumber = "0 281 002 437",
      category = ComponentCategory.MAP_SENSOR,
      shortDescription = "Czujnik ciśnienia bezwzględnego w kolektorze ssącym z wbudowanym czujnikiem temperatury powietrza (NTC). Zakres 20–300 kPa absolutne.",
      pinout = listOf(
        pin("1", "Masa", "Masa czujnika (Ground).", PinType.SENSOR_GND),
        pin("2", "Termistor NTC", "Sygnał temperatury powietrza (NTC thermistor).", PinType.SIGNAL_OUT),
        pin("3", "+5 V", "Zasilanie +5 V z ECU.", PinType.VREF),
        pin("4", "Sygnał ciśnienia", "Wyjście sygnału ciśnienia (Output signal).", PinType.SIGNAL_OUT)
      ),
      characteristic = pressureChar(
        title = "Kalibracja ciśnienia (kPa vs V)",
        points = emptyList(),
        notes = "Karta podaje zakres 20–300 kPa i ograniczenie napięcia wyjścia 0.25–0.35 V (dół) oraz 4.75–4.85 V (góra). Krzywa jest w karcie tylko jako wykres, więc punkty nie są wpisane."
      ),
      resistanceCharacteristic = ntcChar(
        title = "Charakterystyka opornościowa IAT (NTC)",
        points = listOf(
          "-40" to "45395", "-30" to "26114", "-20" to "15462", "-10" to "9397",
          "0" to "5896", "10" to "3792", "20" to "2500", "30" to "1707",
          "50" to "834", "60" to "596", "70" to "436", "80" to "323",
          "90" to "243", "100" to "187", "120" to "113", "130" to "89"
        ),
        notes = "Karta Boscha dla tego numeru podaje 2.5 kΩ ±5% przy +20 °C, a pełną krzywą tylko jako wykres. Tabela pochodzi z ms4x.net dla Bosch TMAP 0 281 006 051 (ten sam termistor co Bosch 0 280 130 026) i zgadza się z kartą przy 20 °C. Strona nie podaje 40 °C i 110 °C."
      ),
      pullupRequired = true,
      pullupRecommendedValue = "nie podano w karcie",
      pullupNote = "Pin 2 to pasywny termistor NTC, więc wejście ECU musi mieć pull-up do +5 V. Karta Boscha nie podaje wartości rezystora.",
      importantNotes = "• Zasilanie: 4.5–5.5 V (typowo 5 V). Zakres pracy: -40 do +130 °C. Czas reakcji ciśnienia 1 ms.\n" +
        "• Wtyczka (akcesoria wg karty): obudowa 1 928 403 736, styki 1 928 498 060 (4 szt.), uszczelki 1 928 300 599 (4 szt.)." +
        sources(
          "https://www.finjector.com/documents/5226302185a2a/0281002437.pdf",
          "https://www.ms4x.net/index.php?title=Aftermarket_Upgrade_Sensor_Data"
        )
    ),
    TuningComponent(
      id = "verified_map_bosch_0281006059",
      name = "TMAP Bosch 0 281 006 059 / VAG 03K 906 051 (50–400 kPa z IAT)",
      partNumber = "0 281 006 059 / 03K 906 051 (zamiennik 0 281 006 060)",
      category = ComponentCategory.MAP_SENSOR,
      shortDescription = "Czujnik ciśnienia doładowania Bosch 4 bar (50–400 kPa) z wbudowanym czujnikiem temperatury powietrza (NTC). Stosowany w grupie VAG (TDI, 1.8T / 2.0T TSI).",
      pinout = listOf(
        pin("1", "Masa", "Masa czujnika (Ground).", PinType.SENSOR_GND),
        pin("2", "Temperatura (NTC)", "Sygnał temperatury powietrza.", PinType.SIGNAL_OUT),
        pin("3", "+5 V", "Zasilanie +5 V z ECU.", PinType.VREF),
        pin("4", "Sygnał ciśnienia", "Wyjście sygnału ciśnienia.", PinType.SIGNAL_OUT)
      ),
      characteristic = pressureChar(
        title = "Kalibracja ciśnienia (kPa vs V)",
        points = listOf("50" to "0.5", "400" to "4.5"),
        notes = "Liniowa wg ms4x.net: 0.5 V = 50 kPa, 4.5 V = 400 kPa (kPa = V × 87.5 + 6.25). Sklepy podają zakres 50–400 kPa i ograniczenie napięcia 0.25–4.48 V."
      ),
      resistanceCharacteristic = ntcChar(
        title = "Charakterystyka opornościowa IAT (NTC)",
        points = listOf(
          "-40" to "45395", "-30" to "26114", "-20" to "15462", "-10" to "9397",
          "0" to "5896", "10" to "3792", "20" to "2500", "30" to "1707",
          "50" to "834", "60" to "596", "70" to "436", "80" to "323",
          "90" to "243", "100" to "187", "120" to "113", "130" to "89"
        ),
        notes = "Tabela z ms4x.net dla czujnika Bosch 4 bar TMAP 0 281 006 051 (ten sam termistor co Bosch 0 280 130 026). Strona nie podaje wartości dla 40 °C i 110 °C."
      ),
      pullupRequired = true,
      pullupRecommendedValue = "nie podano w źródle",
      pullupNote = "Pin 2 to pasywny termistor NTC, więc wejście ECU musi mieć pull-up do +5 V. ms4x podaje napięcia dla pull-upu 2.49 kΩ w sterowniku BMW MS42/MS43.",
      importantNotes = "• Bosch 0 281 006 059 = VAG 03K 906 051 wg LM Performance i Mod In Japan. ms4x.net podaje 0 281 006 060 jako zamiennik.\n" +
        "• Pinout i kalibracja ciśnienia wg ms4x.net (sekcja „Bosch TMAP Sensor 50-400kPa (0281006059)”).\n" +
        "• Tabela NTC pochodzi z sekcji ms4x dla Bosch 4 bar TMAP 0 281 006 051, a nie bezpośrednio dla tego numeru. Wartość 2500 Ω przy 20 °C zgadza się z kartą Boscha dla innych czujników TMAP. Jeśli masz kartę dla 0 281 006 059, sprawdź tabelę.\n" +
        "• UroTuning opisuje go jako czujnik MAP 4 bar (1.8T / 2.0T Gen3, RS3 8V, TT-RS)." +
        sources(
          "https://www.ms4x.net/index.php?title=Aftermarket_Upgrade_Sensor_Data",
          "https://partsbos.shop/map-sensors/83-Bosch-0281006059-0281006060-026123202J-03K906051-03K906051A-65082040001-for-audi-man-porsche-skoda-volkswagen-4bar-4047024439016.html",
          "https://www.urotuning.com/products/4-bar-bosch-map-sensor-for-mk7-gti-03k906051",
          "https://www.lmperformance.com/1271413/0281006059-bosch-volkswagen-tdi-intake-manifold-pressure-sensor.html"
        )
    ),
    TuningComponent(
      id = "verified_map_gm_3bar_12223861",
      name = "MAP GM 3 bar 12223861",
      partNumber = "GM 12223861",
      category = ComponentCategory.MAP_SENSOR,
      shortDescription = "Czujnik MAP GM 3 bar (absolutne). Bardzo popularny w sterownikach standalone (Megasquirt, Speeduino). W TunerStudio jako „GM 3-Bar”.",
      pinout = listOf(
        pin("A", "Masa czujnika", "Sensor Ground.", PinType.SENSOR_GND),
        pin("B", "Sygnał do ECU", "Output Signal to ECU.", PinType.SIGNAL_OUT),
        pin("C", "+5 V Vref", "Zasilanie referencyjne 5 V.", PinType.VREF)
      ),
      characteristic = pressureChar(
        title = "Kalibracja liniowa MAP (kPa vs V)",
        points = listOf("1.1" to "0.0", "315.5" to "5.0"),
        notes = "Kalibracja liniowa wg DIYAutoTune: 0 V = 1.1 kPa, 5 V = 315.5 kPa. Napięcie robocze 0.1–4.9 V."
      ),
      importantNotes = "• Pinout A/B/C podają zgodnie DIYAutoTune i robietherobot.\n" +
        "• Sloppy wiki podaje też wzór dla GM 3 bar: (V × 8.94) − 14.53 [psi]." +
        sources(
          "https://diyautotune.com/products/gm-3-bar-map-sensor",
          "https://robietherobot.com/storm/mapsensor.htm",
          "https://sites.google.com/site/sloppywiki/everything-ls/gm-map-sensor-identification"
        )
    ),
    TuningComponent(
      id = "verified_map_gm_2bar_16040609",
      name = "MAP GM 2 bar 16040609",
      partNumber = "GM 16040609",
      category = ComponentCategory.MAP_SENSOR,
      shortDescription = "Czujnik MAP GM 2 bar (absolutne) z fabrycznych silników turbo GM.",
      pinout = listOf(
        pin("A", "Masa", "Ground.", PinType.SENSOR_GND),
        pin("B", "Sygnał czujnika", "Sensor output.", PinType.SIGNAL_OUT),
        pin("C", "+5 V", "Zasilanie +5 V.", PinType.VREF)
      ),
      characteristic = pressureChar(
        title = "Kalibracja MAP (kPa abs vs V)",
        points = listOf(
          "2.8" to "0.02",
          "16.6" to "0.35",
          "33.6" to "0.77",
          "50.5" to "1.19",
          "67.4" to "1.61",
          "84.4" to "2.03",
          "101.4" to "2.45",
          "115.1" to "2.79",
          "128.9" to "3.13",
          "142.7" to "3.47",
          "156.5" to "3.82",
          "170.3" to "4.16",
          "184.1" to "4.50",
          "200.0" to "4.90"
        ),
        notes = "Tabela robietherobot dla fabrycznego 2 bar GM turbo, podana w psi absolutnych. Przeliczone na kPa (1 psi = 6.895 kPa): np. 14.70 psi = 101.4 kPa → 2.45 V, 29.01 psi = 200.0 kPa → 4.90 V."
      ),
      importantNotes = "• W mojej wstępnej liście był numer 16040749. Źródła podają dla 2 bar numer 16040609.\n" +
        "• Pinout A/B/C wg robietherobot." +
        sources(
          "https://robietherobot.com/storm/mapsensor.htm",
          "https://sites.google.com/site/sloppywiki/everything-ls/gm-map-sensor-identification"
        )
    ),

    // ───────────────────────── CZUJNIKI TEMPERATURY ─────────────────────────
    TuningComponent(
      id = "verified_temp_vag_06a919501a",
      name = "Czujnik temperatury cieczy VAG 06A 919 501 A (2 piny)",
      partNumber = "06A 919 501 A (wcześniej 06A 919 501, odpowiednik 05C 919 501)",
      category = ComponentCategory.TEMP_SENSOR,
      shortDescription = "2-pinowy czujnik temperatury płynu chłodzącego z silników VAG.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      pullupRequired = true,
      pullupRecommendedValue = "nie podano w źródle",
      importantNotes = "• 2 piny, wtyczka w kształcie litery D, czujnik NTC, obudowa czarno-szara, głębokość 20 mm, klucz 21 mm (wg Sensorgal).\n" +
        "• VAG Parts podaje 05C 919 501 jako odpowiednik.\n" +
        "• Tabela rezystancji: brak karty producenta, więc pole jest puste.\n" +
        "• Instrukcje serwisowe VW / Audi dla czujnika G62 (oraz G42) podają tylko dwa punkty z wykresu: 30 °C = 1500–2000 Ω i 80 °C = 275–375 Ω. Pełnej tabeli nie ma (tylko wykres), więc charakterystyka zostaje pusta. Instrukcje nie podają numeru części.\n" + NOT_CONFIRMED_PINOUT +
        sources(
          "https://www.sensorgal.com/coolant-temperature-sensor-06a919501-volkswagen-go",
          "https://www.vagparts.com.au/products/06a919501a",
          "https://www.28carparts.com/en/audi-vw-06a-919-501a-coolant-temperature-sensor.html",
          "https://workshop-manuals.com/volkswagen/golf-mk4/power_unit/simos_injection_and_ignition_system/mixture_preparation_system_electronic_inj.gas/checking_components/checking_coolant_temperature_sender/"
        )
    ),
    TuningComponent(
      id = "verified_temp_vag_06b905379d",
      name = "Czujnik temperatury powietrza VAG 06B 905 379 D (1.8T)",
      partNumber = "06B 905 379 D",
      category = ComponentCategory.TEMP_SENSOR,
      shortDescription = "Czujnik temperatury powietrza w dolocie z silników 1.8T (Golf IV / Jetta IV).",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      pullupRequired = true,
      pullupRecommendedValue = "nie podano w źródle",
      importantNotes = "• W mojej wstępnej liście był numer 06A 905 379. Sklepy dla 1.8T podają czujnik temperatury powietrza 06B 905 379 D (oraz 06B 905 379 G).\n" +
        NOT_CONFIRMED_PINOUT + "\n• Tabela rezystancji: brak w źródłach. Instrukcja VW (Passat 1.8T AEB) mówi, że wykres dla G62 dotyczy też czujnika powietrza G42 i podaje: 30 °C = 1500–2000 Ω, 80 °C = 275–375 Ω. Nie ma tam numeru części." +
        sources(
          "https://www.ecstuning.com/b-genuine-volkswagen-audi-parts/air-temperature-sensor/06b905379d/",
          "https://www.ecstuning.com/Volkswagen-Jetta_IV--1.8T/Engine/Intake/Sensors/Temperature/",
          "https://manuals.autorepairshq.com/Volkswagen/1998/Passat%20Wagon%20%283B5%29%20L4-1.8L%20Turbo%20%28AEB%29/Repair%20and%20Diagnosis/Specifications/Electrical%20Specifications/Coolant%20Temperature%20Sensor%2FSwitch%20%28For%20Computer%29"
        )
    ),
    run {
      val gmTable = ntcChar(
        title = "Charakterystyka opornościowa NTC (Delphi 12146312)",
        points = listOf(
          "-40" to "102122", "-30" to "53249", "-20" to "28939", "-10" to "16321",
          "0" to "9516", "10" to "5728", "20" to "3555", "25" to "2830", "30" to "2268",
          "40" to "1483", "50" to "992", "60" to "679", "70" to "475", "80" to "338",
          "90" to "244.8", "100" to "180.3", "110" to "134.7", "120" to "102.2",
          "130" to "78.5", "140" to "61.1", "150" to "48.1"
        ),
        notes = "Wartości bez obciążenia z karty Delphi/Packard (co 10 °C; karta ma też kroki co 5 °C)."
      )
      TuningComponent(
        id = "verified_temp_gm_12146312",
        name = "Czujnik temperatury cieczy GM 12146312",
        partNumber = "GM 12146312",
        category = ComponentCategory.TEMP_SENSOR,
        shortDescription = "Czujnik temperatury płynu chłodzącego GM (Delphi). 2 przewody, gwint 3/8 NPT.",
        pinout = listOf(
          pin("1", "Sygnał NTC", "Do wejścia temperatury w ECU, z pull-upem do 5 V.", PinType.SIGNAL_IN),
          pin("2", "Masa", "Masa czujników ECU.", PinType.SENSOR_GND)
        ),
        characteristic = gmTable,
        resistanceCharacteristic = gmTable,
        pullupRequired = true,
        pullupRecommendedValue = "nie podano w karcie",
        pullupNote = "Karta Delphi pokazuje schemat z rezystorem pull-up do 5 V w ECU, ale nie podaje jego wartości.",
        importantNotes = "• Numeracja pinów 1/2 jest umowna. Karta nie oznacza pinów, a termistor NTC nie ma biegunowości.\n" +
          "• Wtyczka wg karty: 12162193. Uszczelniacz gwintu: GM09985473." +
          sources(
            "https://cdn.shopify.com/s/files/1/0063/7249/1316/files/GM_Coolant_Temp_Sensor.pdf",
            "https://forum.arduino.cc/t/gm-coolant-sensor-12146312-interface/410131"
          )
      )
    },
    run {
      val iatTable = ntcChar(
        title = "Charakterystyka opornościowa NTC (Delphi 25036751)",
        points = listOf(
          "-40" to "99326", "-35" to "71332", "-30" to "51791", "-25" to "37994",
          "-20" to "28146", "-15" to "21044", "-10" to "15873", "-5" to "12073",
          "0" to "9256", "5" to "7153", "10" to "5572", "15" to "4373",
          "20" to "3457", "25" to "2752", "30" to "2205", "35" to "1778",
          "40" to "1443", "45" to "1177", "50" to "965", "55" to "796",
          "60" to "660", "65" to "551", "70" to "462", "75" to "389",
          "80" to "329", "85" to "279", "90" to "238.1", "95" to "203.9",
          "100" to "175.3", "105" to "151.3", "110" to "131.0", "115" to "113.9",
          "120" to "99.4", "125" to "87.0", "130" to "76.4", "135" to "67.3",
          "140" to "59.4", "145" to "52.6", "150" to "46.7"
        ),
        notes = "Wartości bez obciążenia z karty Delphi/Packard „6751 Data Sheet” (te same liczby w karcie Merit)."
      )
      TuningComponent(
        id = "verified_temp_gm_25036751",
        name = "Czujnik temperatury powietrza GM 25036751 (otwarty element)",
        partNumber = "GM 25036751",
        category = ComponentCategory.TEMP_SENSOR,
        shortDescription = "Czujnik temperatury powietrza GM (Delphi), gwint 3/8-18 NPTF, 2 przewody.",
        pinout = listOf(
          pin("A", "Sygnał NTC", "Do wejścia temperatury w ECU, z pull-upem do 5 V.", PinType.SIGNAL_IN),
          pin("B", "Masa", "Masa czujników ECU.", PinType.SENSOR_GND)
        ),
        characteristic = iatTable,
        resistanceCharacteristic = iatTable,
        pullupRequired = true,
        pullupRecommendedValue = "nie podano w karcie",
        pullupNote = "Karta Delphi pokazuje schemat z rezystorem pull-up do 5 V w ECU, ale nie podaje jego wartości.",
        importantNotes = "• Opis pinów A (sygnał) i B (masa) wg DIYAutoTune. Karta Delphi nie oznacza pinów, a termistor NTC nie ma biegunowości.\n" +
          "• Wtyczka z uszczelką wg karty: 12162197. Gwint 3/8-18 NPTF, klucz 18.9 mm (3/4\"), moment dokręcania 20 Nm, zakres pracy −40…135 °C.\n" +
          "• DIYAutoTune podaje 3 punkty kalibracji: −40 °F = 100 700 Ω, 87 °F = 2 238 Ω, 146 °F = 177 Ω. Są zgodne z tabelą Delphi." +
          sources(
            "https://cdn.shopify.com/s/files/1/0063/7249/1316/files/GM_Intake_Air_Temp.pdf",
            "https://resources.ampheo.com/static/datasheets/merit-automotive-electronics-systems/25036751.pdf",
            "https://diyautotune.com/product/gm-open-element-iat-sensor"
          )
      )
    },

    // ───────────────────────── STEROWNIKI ECU ─────────────────────────
    TuningComponent(
      id = "verified_ecu_rusefi_proteus",
      name = "Sterownik rusEFI Proteus (v0.3 i nowsze)",
      partNumber = "rusEFI Proteus v0.3+",
      category = ComponentCategory.ECU,
      shortDescription = "Otwarty sterownik standalone rusEFI do 12 cylindrów, z dwoma kanałami przepustnicy elektronicznej (ETB). Trzy złącza: czarne 35-pin, czarne 23-pin i białe 35-pin.",
      pinout = proteusPins(),
      characteristic = noCharacteristic(),
      ecuOutputsCount = "Wtryskiwacze: 12, Cewki: 12, Low-side: 16 (w tym 12 wtrysków), High-side: 4, Wejścia analogowe: 12 (AV) + 4 termistorowe (AT), Przepustnice ETB: 2, VR: 2, Cyfrowe: 6, Knock: 2 (od v0.4), CAN: 1",
      importantNotes = "• Pinout dla płytek v0.3 i nowszych (zielone). Płytki v0.2 i starsze mają inny układ złącza 23-pin i części pinów złącza białego.\n" +
        "• Złącza: czarne 35-pin 776231-1, czarne 23-pin 776228-1, białe 35-pin 776231-2.\n" +
        "• Knock 1/2 działa od v0.4 (w v0.3 jest błąd sprzętowy).\n" +
        "• Obciążalność wg wiki: masa zasilania 20 A, 12V_MR 10 A, ETB 5 A, wyjścia low/high-side 2 A, 12V_IGN 0.5 A.\n" +
        "• Obudowa: Hammond 1590XXFL. Wymiarów nie podano w źródle." +
        sources(
          "https://gitea.interbiznw.com/rusefi/rusefi_documentation/src/commit/5b9399963374653dcea3a5b4f1432391c4b06415/Hardware-Proteus-Wiring-v03.md",
          "https://wiki.rusefi.com/Proteus"
        )
    ),
    TuningComponent(
      id = "verified_ecu_speeduino_v04",
      name = "Sterownik Speeduino v0.4",
      partNumber = "Speeduino v0.4 (v0.4.4b / v0.4.4c)",
      category = ComponentCategory.ECU,
      shortDescription = "Płytka Speeduino v0.4 na Arduino Mega. Wszystkie wejścia i wyjścia poza zasilaniem 12 V są na jednym złączu IDC40.",
      pinout = speeduinoPins(),
      characteristic = noCharacteristic(),
      ecuOutputsCount = "Wtryskiwacze: 4, Cewki: 4, Wyjścia pomocnicze średniego prądu: 4 (np. pompa, wentylator, boost, VVT), Silnik krokowy biegu jałowego: 1",
      importantNotes = "• Złącze IDC40 ma ten sam układ we wszystkich wersjach v0.4.\n" +
        "• Każdy wtryskiwacz ma dwa piny wyjściowe (np. Wtrysk 1: piny 1 i 40).\n" +
        "• Piny 14–18 to obszar „proto”. Ich funkcje (flex, wentylator, pompa, obrotomierz, sprzęgło) dotyczą płytek v0.4.4b i nowszych.\n" +
        "• Wymiarów płytki nie podano w źródle." +
        sources("https://gitea.interbiznw.com/speeduino/wiki.js/src/branch/master/boards/V04.md")
    ),
    TuningComponent(
      id = "verified_ecu_bosch_me75_vag",
      name = "Sterownik Bosch ME7.5 (VAG 1.8T)",
      partNumber = "Bosch ME7.5 (numer zależy od auta)",
      category = ComponentCategory.ECU,
      shortDescription = "Fabryczny sterownik silników VAG 1.8T 20V (Golf IV, Audi A4 B6, TT) ze złączem 121-pin.",
      pinout = listOf(
        pin("1", "Masa", "Punkt masy 131 (połączenie 2) w wiązce silnika.", PinType.GROUND, "brązowy/czerwony, 2.5 mm²", "T121"),
        pin("2", "Masa", "Punkt masy 131 (połączenie 2) w wiązce silnika.", PinType.GROUND, "brązowy/czerwony, 2.5 mm²", "T121"),
        pin("3", "Zasilanie +15 (stacyjka)", "A104, połączenie dodatnie -2- (15) w wiązce deski rozdzielczej.", PinType.POWER, "czarny, 1.5 mm²", "T121"),
        pin("5", "Sonda przednia G39 (pin 4)", "G39 przednia sonda lambda, pin 4.", PinType.OTHER, "biały, 1 mm²", "T121"),
        pin("9", "Zawór SAI N112", "N112 zawór powietrza wtórnego, pin 2.", PinType.SIGNAL_OUT, "brązowy/żółty, 0.35 mm²", "T121"),
        pin("21", "Zasilanie przełączane", "Switched power. MaxxECU opisuje ten pin jako sterowanie przekaźnikiem głównym.", PinType.POWER, "fioletowy, 0.35 mm²", "T121"),
        pin("22", "Wzmacniacz hamulca J542", "J542 brake servo unit, pin 2.", PinType.OTHER, "niebieski/zielony, 0.35 mm²", "T121"),
        pin("25", "Pompa diagnostyczna EVAP V144", "V144, pin 2, przez niebieskie złącze 10-pin (pin 7).", PinType.OTHER, "żółty/brązowy, 0.35 mm²", "T121"),
        pin("27", "MAF G70 (pin 3)", "G70 przepływomierz, pin 3.", PinType.OTHER, "zielony, 0.35 mm²", "T121"),
        pin("28", "Złącze 10-pin białe (pin 5)", "Do skrzynki 4, lewa strona komory podszybia.", PinType.OTHER, "niebieski/fioletowy, 0.35 mm²", "T121"),
        pin("29", "MAF G70 (pin 5)", "G70 przepływomierz, pin 5.", PinType.OTHER, "czarny, 0.35 mm²", "T121"),
        pin("30", "Złącze 10-pin białe (pin 7)", "Lewa strona komory podszybia.", PinType.OTHER, "biały/zielony, 0.35 mm²", "T121"),
        pin("33", "Pedał gazu G185 (pin 5)", "G185 czujnik pedału 2, pin 5, przez niebieskie złącze 10-pin (pin 6).", PinType.SIGNAL_IN, "zielony/niebieski, 0.35 mm²", "T121"),
        pin("34", "Pedał gazu G185 (pin 6)", "G185 czujnik pedału 2, pin 6, przez niebieskie złącze 10-pin (pin 1).", PinType.SIGNAL_IN, "brązowy/biały, 0.35 mm²", "T121"),
        pin("35", "Pedał gazu G79 (pin 3)", "G79 czujnik pedału, pin 3, przez niebieskie złącze 10-pin (pin 4).", PinType.SIGNAL_IN, "szary/czerwony, 0.35 mm²", "T121"),
        pin("36", "Pedał gazu G79 (pin 4)", "G79 czujnik pedału, pin 4, przez niebieskie złącze 10-pin (pin 5).", PinType.SIGNAL_IN, "biały/niebieski, 0.35 mm²", "T121"),
        pin("37", "Obrotomierz", "Pomarańczowe złącze 10-pin w podszybiu (pin 9). MaxxECU: wyjście obrotomierza.", PinType.SIGNAL_OUT, "zielony/brązowy, 0.35 mm²", "T121"),
        pin("38", "Tempomat E45 (piny 4 i 7)", "E45, piny 4 i 7, przez czarne złącze 10-pin (pin 3).", PinType.SIGNAL_IN, "czarny/biały, 0.35 mm²", "T121"),
        pin("39", "Włącznik sprzęgła", "Białe złącze 10-pin (pin 4). MaxxECU: clutch switch.", PinType.SIGNAL_IN, "biały/czerwony, 0.35 mm²", "T121"),
        pin("40", "Klimatyzacja", "Pomarańczowe złącze 10-pin w podszybiu (pin 8), A/C.", PinType.OTHER, "niebieski/czerwony, 0.35 mm²", "T121"),
        pin("41", "Klimatyzacja", "Pomarańczowe złącze 10-pin w podszybiu (pin 7), A/C.", PinType.OTHER, "zielony, 0.35 mm²", "T121"),
        pin("43", "Złącze pomarańczowe 10-pin (pin 1)", "Pomarańczowe złącze 10-pin w podszybiu (pin 1).", PinType.OTHER, "", "T121"),
        pin("47", "Kontrolka check engine", "Białe złącze 10-pin (pin 10). MaxxECU: error light.", PinType.SIGNAL_OUT, "fioletowy/żółty, 0.35 mm²", "T121"),
        pin("48", "Kontrolka EPC", "Białe złącze 10-pin (pin 8). MaxxECU: EPC light.", PinType.SIGNAL_OUT, "biały/czerwony, 0.35 mm²", "T121"),
        pin("49", "Czujnik ciśnienia wspomagania F88 (pin 1)", "F88 power steering pressure switch, pin 1.", PinType.SIGNAL_IN, "biały/fioletowy, 0.35 mm²", "T121"),
        pin("50", "Czujnik ciśnienia wspomagania F88 (pin 2)", "F88 power steering pressure switch, pin 2.", PinType.SIGNAL_IN, "biały/szary, 0.35 mm²", "T121"),
        pin("51", "Sonda przednia G39 (pin 5)", "G39 przednia sonda lambda, pin 5.", PinType.SIGNAL_IN, "szary/biały, 0.35 mm²", "T121"),
        pin("52", "Sonda przednia G39 (pin 6)", "G39 przednia sonda lambda, pin 6.", PinType.SIGNAL_IN, "szary/czerwony, 0.35 mm²", "T121"),
        pin("53", "MAF G70 (pin 4)", "G70 przepływomierz, pin 4.", PinType.OTHER, "czerwony/fioletowy, 0.35 mm²", "T121"),
        pin("54", "Sterownik skrzyni automatycznej", "Auto gear box controller. MaxxECU: wejście prędkości pojazdu.", PinType.SIGNAL_IN, "niebieski/fioletowy, 0.35 mm²", "T121"),
        pin("55", "Włącznik pedału hamulca F47", "F47, pin 3, przez czarne złącze 10-pin (pin 5).", PinType.SIGNAL_IN, "biały/żółty, 0.35 mm²", "T121"),
        pin("56", "Połączenie A18", "A18, połączenie 54 w desce rozdzielczej, przez czarne złącze 10-pin (pin 4).", PinType.OTHER, "czarny/czerwony, 0.35 mm²", "T121"),
        pin("57", "Tempomat E45 (pin 3)", "E45, pin 3, przez czarne złącze 10-pin (pin 2).", PinType.SIGNAL_IN, "czerwony/szary, 0.35 mm²", "T121"),
        pin("58", "CAN Low", "Białe złącze 10-pin (pin 3), lewa strona podszybia.", PinType.COMMUNICATION, "pomarańczowy/brązowy, 0.35 mm²", "T121"),
        pin("60", "CAN High", "Białe złącze 10-pin (pin 2), lewa strona podszybia.", PinType.COMMUNICATION, "pomarańczowy/czarny, 0.35 mm²", "T121"),
        pin("62", "Zasilanie +30", "D78, połączenie dodatnie 1 (30 A) w wiązce silnika.", PinType.POWER, "czerwony/zielony, 0.35 mm²", "T121"),
        pin("63", "Sonda tylna G130 (pin 2)", "G130 tylna sonda lambda, pin 2.", PinType.OTHER, "szary/żółty, 0.35 mm²", "T121"),
        pin("64", "Zawór EVAP N80", "N80, pin 2.", PinType.SIGNAL_OUT, "fioletowy/czerwony, 0.35 mm²", "T121"),
        pin("65", "Przekaźnik pompy paliwa J17", "J17, pin 85, przez brązowe złącze 6-pin (pin 2).", PinType.SIGNAL_OUT, "fioletowy/biały, 0.35 mm²", "T121"),
        pin("66", "Przekaźnik pompy SAI J299", "J299, pin 86.", PinType.SIGNAL_OUT, "szary/brązowy, 0.35 mm²", "T121"),
        pin("67", "Złącze 10-pin białe (pin 9)", "Lewa strona komory podszybia.", PinType.OTHER, "zielony/fioletowy, 0.35 mm²", "T121"),
        pin("68", "Sonda tylna G130 (pin 3)", "G130 tylna sonda lambda, pin 3.", PinType.SIGNAL_IN, "szary/czerwony, 0.35 mm²", "T121"),
        pin("69", "Sonda tylna G130 (pin 4)", "G130 tylna sonda lambda, pin 4.", PinType.SIGNAL_IN, "szary/biały, 0.35 mm²", "T121"),
        pin("70", "Sonda przednia G39 (pin 1)", "G39 przednia sonda lambda, pin 1.", PinType.SIGNAL_IN, "zielony, 0.35 mm²", "T121"),
        pin("71", "Sonda przednia G39 (pin 2)", "G39 przednia sonda lambda, pin 2.", PinType.SIGNAL_IN, "czarny, 0.35 mm²", "T121"),
        pin("72", "Pedał gazu G185 (pin 1)", "G185, pin 1, przez niebieskie złącze 10-pin (pin 2).", PinType.SIGNAL_IN, "zielony/biały, 0.35 mm²", "T121"),
        pin("73", "Pedał gazu G79 (pin 2)", "G79, pin 2, przez niebieskie złącze 10-pin (pin 3).", PinType.SIGNAL_IN, "żółty/zielony, 0.35 mm²", "T121"),
        pin("75", "Tempomat E45 (pin 2)", "E45, pin 2, przez czarne złącze 10-pin (pin 1).", PinType.SIGNAL_IN, "niebieski/szary, 0.35 mm²", "T121"),
        pin("76", "Tempomat E45 (pin 5)", "E45, pin 5, przez czarne złącze 10-pin (pin 9).", PinType.SIGNAL_IN, "biały, 0.35 mm²", "T121"),
        pin("80", "Pompa diagnostyczna EVAP V144 (pin 1)", "V144, pin 1, przez niebieskie złącze 10-pin (pin 9).", PinType.OTHER, "zielony/fioletowy, 0.35 mm²", "T121"),
        pin("81", "Zużycie paliwa", "Pomarańczowe złącze 10-pin w podszybiu (pin 2). MaxxECU: fuel consumption.", PinType.SIGNAL_OUT, "zielony/czerwony, 0.35 mm²", "T121"),
        pin("82", "Czujnik obrotów G28 (pin 3)", "G28 czujnik położenia wału, pin 3.", PinType.SIGNAL_IN, "biały, 0.35 mm²", "T121"),
        pin("83", "Przepustnica J338 (pin 2)", "J338, pin 2.", PinType.OTHER, "fioletowy/biały, 0.35 mm²", "T121"),
        pin("84", "TPS G188 (pin 4)", "G188 czujnik położenia przepustnicy, pin 4.", PinType.TPS, "niebieski/zielony, 0.35 mm²", "T121"),
        pin("85", "Temperatura powietrza G42", "G42, pin 1.", PinType.SIGNAL_IN, "niebieski/zielony, 0.35 mm²", "T121"),
        pin("86", "Czujnik Halla G40 (wałek)", "G40, pin 2 (sygnał).", PinType.SIGNAL_IN, "fioletowy/żółty, 0.35 mm²", "T121"),
        pin("88", "Wtryskiwacz cyl. 4", "Pin 2 wtryskiwacza.", PinType.INJECTOR, "fioletowy/niebieski, 0.35 mm²", "T121"),
        pin("89", "Wtryskiwacz cyl. 2", "Pin 2 wtryskiwacza.", PinType.INJECTOR, "fioletowy/zielony, 0.35 mm²", "T121"),
        pin("90", "Czujnik obrotów G28 (pin 2)", "G28 czujnik położenia wału, pin 2.", PinType.SIGNAL_IN, "brązowy, 0.35 mm²", "T121"),
        pin("91", "TPS G187 (pin 6)", "G187 czujnik położenia przepustnicy, pin 6.", PinType.TPS, "biały/szary, 0.35 mm²", "T121"),
        pin("92", "Przepustnica J338 (pin 1)", "J338, pin 1.", PinType.OTHER, "niebieski/biały, 0.35 mm²", "T121"),
        pin("93", "Temperatura cieczy G62", "G62, pin 3.", PinType.SIGNAL_IN, "szary/żółty, 0.35 mm²", "T121"),
        pin("94", "Cewka cyl. 4", "Pin 3 cewki (sygnał z ECU).", PinType.IGNITION, "czarny/fioletowy, 0.35 mm²", "T121"),
        pin("95", "Cewka cyl. 2", "Pin 3 cewki (sygnał z ECU).", PinType.IGNITION, "czarny/żółty, 0.35 mm²", "T121"),
        pin("96", "Wtryskiwacz cyl. 1", "Pin 2 wtryskiwacza.", PinType.INJECTOR, "fioletowy, 0.35 mm²", "T121"),
        pin("97", "Wtryskiwacz cyl. 3", "Pin 2 wtryskiwacza.", PinType.INJECTOR, "fioletowy/czerwony, 0.35 mm²", "T121"),
        pin("98", "D101 / G40 (pin 1) / MAP (pin 3)", "Wspólny pin: D101, G40 pin 1 i czujnik ciśnienia doładowania pin 3.", PinType.OTHER, "fioletowy/zielony, 0.35 mm²", "T121"),
        pin("99", "Masa czujników spalania stukowego", "G61 i G66 (pin 2) oraz masa 139 w wiązce silnika.", PinType.SENSOR_GND, "niebieski, 0.35 mm²", "T121"),
        pin("101", "Czujnik ciśnienia doładowania (pin 4)", "Boost pressure sensor, pin 4.", PinType.SIGNAL_IN, "fioletowy/szary, 0.35 mm²", "T121"),
        pin("102", "Cewka cyl. 1", "Pin 3 cewki (sygnał z ECU).", PinType.IGNITION, "fioletowy/czarny, 0.35 mm²", "T121"),
        pin("103", "Cewka cyl. 3", "Pin 3 cewki (sygnał z ECU).", PinType.IGNITION, "czarny/brązowy, 0.35 mm²", "T121"),
        pin("104", "Zawór doładowania N75", "N75, pin 2.", PinType.SIGNAL_OUT, "zielony/brązowy, 0.35 mm²", "T121"),
        pin("105", "Zawór upustowy N249", "N249 diverter valve solenoid, pin 2.", PinType.SIGNAL_OUT, "szary/zielony, 0.35 mm²", "T121"),
        pin("106", "Czujnik spalania stukowego 1 G61", "G61, pin 1.", PinType.SIGNAL_IN, "szary, 0.35 mm²", "T121"),
        pin("107", "Czujnik spalania stukowego 2 G66", "G66, pin 1.", PinType.SIGNAL_IN, "zielony, 0.35 mm²", "T121"),
        pin("108", "Masa czujników", "Punkt masy czujników 220 w wiązce silnika.", PinType.SENSOR_GND, "brązowy/niebieski, 0.35 mm²", "T121"),
        pin("115", "Zawór VVT N205", "N205, pin 2.", PinType.SIGNAL_OUT, "zielony/biały, 1 mm²", "T121"),
        pin("117", "Silnik przepustnicy G186 (pin 3)", "Napęd przepustnicy, pin 3.", PinType.MOTOR, "biały, 1 mm²", "T121"),
        pin("118", "Silnik przepustnicy G186 (pin 5)", "Napęd przepustnicy, pin 5.", PinType.MOTOR, "fioletowy/czarny, 1 mm²", "T121"),
        pin("121", "Zasilanie", "D52, połączenie dodatnie w komorze silnika, 15 A.", PinType.POWER, "czarny/fioletowy, 1.5 mm²", "T121")
      ),
      characteristic = noCharacteristic(),
      importantNotes = "• Pinout złącza 121-pin (T121) wg dokumentu „Bosch ME7.5 ECU Pinout Diagram” (Scribd, wrzucony przez Joris), przepisany ze screenów. Dokument nie podaje kodu silnika. Jest w nim przepustnica elektroniczna, pedał G79/G185, N249 i N205, więc pasuje do 1.8T 20V z ME7.5 (np. AUQ, AUM, AWP). Kolory przewodów i przekroje są z tego dokumentu.\n" +
        "• Piny 4, 6–8, 10–20, 23, 24, 26, 31, 32, 42, 44–46, 59, 61, 74, 77–79, 87, 100, 109–114, 116, 119, 120 są w dokumencie puste.\n" +
        "• Zgodne z instrukcją adaptera MaxxECU m.in.: 37 obrotomierz, 39 sprzęgło, 47 check engine, 48 EPC, 64 N80, 65 pompa paliwa, 66 pompa SAI, 104 N75, 106/107 spalanie stukowe, 115 VVT, 117/118 silnik przepustnicy. MaxxECU dodaje 24 wentylator PWM i 116 termostat elektryczny, ale tylko dla A4 BEX. Pin 9: MaxxECU pisze „intake air solenoid”, a dokument N112 (zawór SAI).\n" +
        "• Przed podłączeniem sprawdź ze schematem dla swojego auta, bo układ różni się między rocznikami.\n" +
        "• rusEFI ma płytkę Hellen 121 VAG jako zamiennik „plug and play” dla tego złącza." +
        sources(
          "https://www.scribd.com/document/756985933/me7-5-wiring",
          "https://maxxecu.com/webhelp/wirings-pluginecu-audi_me_75.html",
          "https://wiki.rusefi.com/Hellen121VAG",
          "https://support.haltech.com/portal/en/kb/articles/1-8-turbo-20v"
        )
    ),

    // ───────────────────────── WTRYSKIWACZE ─────────────────────────
    TuningComponent(
      id = "verified_inj_id1050x",
      name = "Wtryskiwacz Injector Dynamics ID1050X",
      partNumber = "ID1050X (np. 1050.48.14.14.4)",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Injector Dynamics około 1050 cc/min, następca ID1000. Producent publikuje szczegółowe dane do sterowników.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 1065.0,
      flowPressureBar = 3.0,
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "3.0 bar (43.5 psid)",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.955"),
            DeadTimePoint("10.0", "1.425"),
            DeadTimePoint("12.0", "1.125"),
            DeadTimePoint("14.0", "0.925"),
            DeadTimePoint("16.0", "0.795")
          ),
          notes = "Offset z tabeli „Slope & Offset vs Pressure” (µs przeliczone na ms)."
        ),
        DeadTimeTable(
          tableName = "3.45 bar (50.0 psid)",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.025"),
            DeadTimePoint("10.0", "1.475"),
            DeadTimePoint("12.0", "1.160"),
            DeadTimePoint("14.0", "0.955"),
            DeadTimePoint("16.0", "0.825")
          ),
          notes = "Offset z tabeli „Slope & Offset vs Pressure” (µs przeliczone na ms)."
        ),
        DeadTimeTable(
          tableName = "4.14 bar (60.0 psid)",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.140"),
            DeadTimePoint("10.0", "1.540"),
            DeadTimePoint("12.0", "1.215"),
            DeadTimePoint("14.0", "1.000"),
            DeadTimePoint("16.0", "0.860")
          ),
          notes = "Offset z tabeli „Slope & Offset vs Pressure” (µs przeliczone na ms)."
        ),
        DeadTimeTable(
          tableName = "4.83 bar (70.0 psid)",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.255"),
            DeadTimePoint("10.0", "1.575"),
            DeadTimePoint("12.0", "1.235"),
            DeadTimePoint("14.0", "1.015"),
            DeadTimePoint("16.0", "0.850")
          ),
          notes = "Offset z tabeli „Slope & Offset vs Pressure” (µs przeliczone na ms)."
        ),
        DeadTimeTable(
          tableName = "5.52 bar (80.0 psid)",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.440"),
            DeadTimePoint("10.0", "1.655"),
            DeadTimePoint("12.0", "1.265"),
            DeadTimePoint("14.0", "1.020"),
            DeadTimePoint("16.0", "0.850")
          ),
          notes = "Offset z tabeli „Slope & Offset vs Pressure” (µs przeliczone na ms)."
        )
      ),
      importantNotes = "• Wydatek nominalny 1065 cc/min przy 3.0 bar (43.5 psi), benzyna 52 °C. Maks. różnica ciśnień 10 bar. Wtyczka USCAR. Długości 48 lub 60 mm, gniazda 11 lub 14 mm.\n" +
        "• Dead-time przepisany z tabeli producenta na stronie Ballenger Motorsports (ciśnienia 3.0 / 3.45 / 4.14 / 4.83 / 5.52 bar). Tabela ma też inne ciśnienia od 40 do 100 psid.\n" +
        "• W tabeli wartość dla 100 psid i 16 V (520 µs) odstaje od reszty, więc ten wiersz nie jest wpisany.\n" +
        "• Rezystancja cewki: brak w źródle.\n" + NOT_CONFIRMED_PINOUT +
        sources(
          "https://www.bmotorsports.com/shop/product_info.php/products_id/3599",
          "https://bmotorsports.com/shop/product_info.php/products_id/3668"
        )
    ),
    TuningComponent(
      id = "verified_inj_id725",
      name = "Wtryskiwacz Injector Dynamics ID725",
      partNumber = "ID725",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Injector Dynamics około 725 cc/min.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = "• Wydatek, dead-time i rezystancja: nie znalazłem źródła z danymi producenta dla ID725, więc pola są puste. Injector Dynamics publikuje te dane na swojej stronie."
    ),
    TuningComponent(
      id = "verified_inj_honda_rdx_410",
      name = "Wtryskiwacz Honda / Acura RDX 410cc (Denso)",
      partNumber = "16450-RWC-A01",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Fabryczny wtryskiwacz Denso z Acury RDX. Popularny upgrade do silników Honda K20 / K24 i B16 / B18.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 410.0,
      flowPressureBar = 2.62,
      importantNotes = "• Wydatek wg PRL Motorsports: 410 cc przy 38 psi (2.62 bar) oraz 550 cc przy 70 psi (4.83 bar).\n" +
        "• Dead-time: nie znalazłem tabeli producenta ani sprzedawcy, więc pole jest puste.\n" +
        "• Rezystancja cewki i typ wtyczki: brak w źródłach.\n" + NOT_CONFIRMED_PINOUT +
        sources("https://prlmotorsports.com/products/oem-honda-rdx-410cc-fuel-injector")
    ),
    TuningComponent(
      id = "verified_inj_bosch_0280158821",
      name = "Wtryskiwacz Bosch EV14 2200cc (0 280 158 821)",
      partNumber = "0 280 158 821",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Bardzo duży wtryskiwacz Bosch EV14 (krótki), 2200 cc/min przy 3 bar. Do mocnych silników turbo i paliwa E85.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 2200.0,
      flowPressureBar = 3.0,
      injectorImpedance = "Wysoko-omowy (High-Z), 8.4 Ω",
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "ciśnienie nie podane",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("10.0", "1.13"),
            DeadTimePoint("12.0", "0.75"),
            DeadTimePoint("13.0", "0.59"),
            DeadTimePoint("14.0", "0.53"),
            DeadTimePoint("16.0", "0.41")
          ),
          notes = "Wartości podane na forum HP Academy (Ron Smith) jako „z karty katalogowej” dla 0280158821. Karta nie jest nazwana, ciśnienie nie podane, ms."
        )
      ),
      importantNotes = "• W mojej wstępnej liście był opisany jako około 1000cc. Sprzedawca podaje 2200 cc/min (210 lb/h) przy 3.0 bar.\n" +
        "• Wydatek wg sprzedawcy: 2200 cc przy 3 bar, 2550 cc przy 4 bar, 2800 cc przy 5 bar (płyn testowy ASNU, +23 °C).\n" +
        "• Rezystancja 8.4 Ω, wtyczka Denso, o-ringi 14 mm góra i dół, długość 34.0 mm, struga typu V.\n" +
        "• Dead-time: tabela z forum HP Academy, podana przez użytkownika jako dane z karty katalogowej (bez nazwy karty i bez ciśnienia). Ten sam użytkownik na 1.8T podniósł potem 0.53 ms do 0.70 ms i skorygował VE, więc traktuj ją jako punkt wyjścia." +
        sources(
          "https://treperformance.com/i-23901678-genuine-bosch-0280158821-2200cc-short-fuel-injectors-1.html",
          "https://www.hpacademy.com/forum/general-tuning-discussion/show/tuning-2200cc-injectors-are-low-latency/"
        )
    ),
    TuningComponent(
      id = "verified_inj_siemens_deka_110324",
      name = "Wtryskiwacz Siemens Deka 110324",
      partNumber = "110324 (FI114992)",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Siemens Deka 80 lb/h (875 cc/min przy 3 bar), format EV1, wysoko-omowy.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 875.0,
      flowPressureBar = 3.0,
      injectorImpedance = "Wysoko-omowy (High-Z), 12 Ω",
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "ciśnienie nie podane",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.777"),
            DeadTimePoint("8.5", "1.695"),
            DeadTimePoint("9.0", "1.532"),
            DeadTimePoint("9.5", "1.410"),
            DeadTimePoint("10.0", "1.288"),
            DeadTimePoint("10.5", "1.215"),
            DeadTimePoint("11.0", "1.142"),
            DeadTimePoint("11.5", "1.080"),
            DeadTimePoint("12.0", "1.017"),
            DeadTimePoint("12.5", "0.960"),
            DeadTimePoint("13.0", "0.903"),
            DeadTimePoint("13.8", "0.826"),
            DeadTimePoint("14.0", "0.801"),
            DeadTimePoint("14.5", "0.761"),
            DeadTimePoint("15.0", "0.721"),
            DeadTimePoint("15.5", "0.681"),
            DeadTimePoint("16.0", "0.641")
          ),
          notes = "Tabela wklejona na forum LinkECU (temat 2369 o 110324 / FI114992) z dopiskiem, że pochodzi z forum Haltech. Ciśnienie paliwa nie jest podane i nie wiadomo, czy to dane producenta, czy pomiar. Traktuj jako punkt wyjścia, ms."
        )
      ),
      importantNotes = "• Wydatek 875 cc/min (80 lb/h) przy 3.0 bar (43.5 psi) wg trzech sprzedawców. Highflowfuel podaje 80 lb/h przy 39.5 psi.\n" +
        "• Rezystancja 12 Ω (High-Z), wtyczka EV1 (Minitimer), o-ringi Viton, długość 60 mm od o-ringu do o-ringu.\n" +
        "• Dead-time: tabela z forum LinkECU, przekopiowana z forum Haltech. Brak podanego ciśnienia i źródła pomiaru, więc sprawdź ją na aucie. MoTeC ma dane dla 110324 (forum MoTeC, post z 30.08.2016), ale tylko jako obrazek, którego nie dałem rady odczytać.\n" +
        "• Pełna tabela LinkECU ma też kroki co 0.3 V (np. 8.3 V 1.744 ms, 12.3 V 0.988 ms, 14.3 V 0.781 ms)." +
        sources(
          "https://forums.linkecu.com/topic/2369-siemens-deka-mototron-875cc-injectors-110324-fi114992/",
          "https://forum.motec.com.au/viewtopic.php?p=15002",
          "https://www.hpacademy.com/forum/general-tuning-discussion/show/110324-fi114992-siemens-deka-ev1-80lb-fuel-injector-battery-offsets",
          "https://www.bmotorsports.com/shop/product_info.php/products_id/1589"
        )
    ),

    TuningComponent(
      id = "verified_inj_bosch_0280158123",
      name = "Wtryskiwacz Bosch 0 280 158 123",
      partNumber = "0 280 158 123",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Bosch, 610 cc/min przy 3 bar (test finjector).",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 610.0,
      flowPressureBar = 3.0,
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "2.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.419"),
            DeadTimePoint("9.0", "1.179"),
            DeadTimePoint("10.0", "0.951"),
            DeadTimePoint("11.0", "0.737"),
            DeadTimePoint("12.0", "0.647"),
            DeadTimePoint("13.0", "0.535"),
            DeadTimePoint("14.0", "0.448"),
            DeadTimePoint("15.0", "0.423"),
            DeadTimePoint("16.0", "0.325")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.541"),
            DeadTimePoint("9.0", "1.253"),
            DeadTimePoint("10.0", "1.025"),
            DeadTimePoint("11.0", "0.838"),
            DeadTimePoint("12.0", "0.690"),
            DeadTimePoint("13.0", "0.606"),
            DeadTimePoint("14.0", "0.453"),
            DeadTimePoint("15.0", "0.429"),
            DeadTimePoint("16.0", "0.394")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.669"),
            DeadTimePoint("9.0", "1.350"),
            DeadTimePoint("10.0", "1.073"),
            DeadTimePoint("11.0", "0.876"),
            DeadTimePoint("12.0", "0.733"),
            DeadTimePoint("13.0", "0.650"),
            DeadTimePoint("14.0", "0.496"),
            DeadTimePoint("15.0", "0.443"),
            DeadTimePoint("16.0", "0.406")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.781"),
            DeadTimePoint("9.0", "1.404"),
            DeadTimePoint("10.0", "1.136"),
            DeadTimePoint("11.0", "0.938"),
            DeadTimePoint("12.0", "0.739"),
            DeadTimePoint("13.0", "0.670"),
            DeadTimePoint("14.0", "0.536"),
            DeadTimePoint("15.0", "0.457"),
            DeadTimePoint("16.0", "0.418")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.919"),
            DeadTimePoint("9.0", "1.487"),
            DeadTimePoint("10.0", "1.203"),
            DeadTimePoint("11.0", "0.994"),
            DeadTimePoint("12.0", "0.822"),
            DeadTimePoint("13.0", "0.680"),
            DeadTimePoint("14.0", "0.575"),
            DeadTimePoint("15.0", "0.502"),
            DeadTimePoint("16.0", "0.500")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.023"),
            DeadTimePoint("9.0", "1.582"),
            DeadTimePoint("10.0", "1.289"),
            DeadTimePoint("11.0", "1.011"),
            DeadTimePoint("12.0", "0.889"),
            DeadTimePoint("13.0", "0.719"),
            DeadTimePoint("14.0", "0.630"),
            DeadTimePoint("15.0", "0.568"),
            DeadTimePoint("16.0", "0.518")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.245"),
            DeadTimePoint("9.0", "1.718"),
            DeadTimePoint("10.0", "1.353"),
            DeadTimePoint("11.0", "1.116"),
            DeadTimePoint("12.0", "0.945"),
            DeadTimePoint("13.0", "0.800"),
            DeadTimePoint("14.0", "0.678"),
            DeadTimePoint("15.0", "0.591"),
            DeadTimePoint("16.0", "0.544")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "6.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.413"),
            DeadTimePoint("9.0", "1.807"),
            DeadTimePoint("10.0", "1.438"),
            DeadTimePoint("11.0", "1.195"),
            DeadTimePoint("12.0", "0.963"),
            DeadTimePoint("13.0", "0.860"),
            DeadTimePoint("14.0", "0.757"),
            DeadTimePoint("15.0", "0.638"),
            DeadTimePoint("16.0", "0.574")
          ),
          notes = "Tabela finjector (ms)."
        )
      ),
      importantNotes = "• Dead-time i wydatek z karty testowej finjector (płyn testowy ASNU, 25 °C), ciśnienie paliwa 2.5–6.0 bar, napięcie 8–16 V.\n" +
        "• Wydatek statyczny: 2.5 bar = 560 cc, 3.0 bar = 610 cc, 3.5 bar = 660 cc, 4.0 bar = 710 cc, 4.5 bar = 750 cc, 5.0 bar = 820 cc, 5.5 bar = 860 cc, 6.0 bar = 880 cc.\n" +
        "• Korekta różnicy ciśnień (współczynnik): 2.5 bar = 1.10, 3.0 bar = 1.00, 3.5 bar = 0.92, 4.0 bar = 0.85, 4.5 bar = 0.81, 5.0 bar = 0.74, 5.5 bar = 0.70, 6.0 bar = 0.69.\n" +
        "• Rezystancja: nie podana na karcie.\n" + NOT_CONFIRMED_PINOUT +
        sources("https://finjector.com/documents/6450c9f86cb90/0280158123_Data.pdf")
    ),
    TuningComponent(
      id = "verified_inj_bosch_0280158298",
      name = "Wtryskiwacz Bosch 0 280 158 298",
      partNumber = "0 280 158 298",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Bosch, 640 cc/min przy 3 bar (test finjector).",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 640.0,
      flowPressureBar = 3.0,
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "2.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.439"),
            DeadTimePoint("9.0", "1.863"),
            DeadTimePoint("10.0", "1.487"),
            DeadTimePoint("11.0", "1.222"),
            DeadTimePoint("12.0", "1.033"),
            DeadTimePoint("13.0", "0.962"),
            DeadTimePoint("14.0", "0.779"),
            DeadTimePoint("15.0", "0.708"),
            DeadTimePoint("16.0", "0.670")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.479"),
            DeadTimePoint("9.0", "1.892"),
            DeadTimePoint("10.0", "1.507"),
            DeadTimePoint("11.0", "1.281"),
            DeadTimePoint("12.0", "1.106"),
            DeadTimePoint("13.0", "0.996"),
            DeadTimePoint("14.0", "0.838"),
            DeadTimePoint("15.0", "0.742"),
            DeadTimePoint("16.0", "0.681")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.534"),
            DeadTimePoint("9.0", "1.965"),
            DeadTimePoint("10.0", "1.569"),
            DeadTimePoint("11.0", "1.299"),
            DeadTimePoint("12.0", "1.145"),
            DeadTimePoint("13.0", "1.009"),
            DeadTimePoint("14.0", "0.866"),
            DeadTimePoint("15.0", "0.771"),
            DeadTimePoint("16.0", "0.708")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.632"),
            DeadTimePoint("9.0", "1.997"),
            DeadTimePoint("10.0", "1.648"),
            DeadTimePoint("11.0", "1.362"),
            DeadTimePoint("12.0", "1.195"),
            DeadTimePoint("13.0", "1.061"),
            DeadTimePoint("14.0", "0.881"),
            DeadTimePoint("15.0", "0.818"),
            DeadTimePoint("16.0", "0.730")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.870"),
            DeadTimePoint("9.0", "2.075"),
            DeadTimePoint("10.0", "1.678"),
            DeadTimePoint("11.0", "1.381"),
            DeadTimePoint("12.0", "1.243"),
            DeadTimePoint("13.0", "1.123"),
            DeadTimePoint("14.0", "0.937"),
            DeadTimePoint("15.0", "0.877"),
            DeadTimePoint("16.0", "0.750")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.979"),
            DeadTimePoint("9.0", "2.151"),
            DeadTimePoint("10.0", "1.703"),
            DeadTimePoint("11.0", "1.475"),
            DeadTimePoint("12.0", "1.251"),
            DeadTimePoint("13.0", "1.189"),
            DeadTimePoint("14.0", "0.998"),
            DeadTimePoint("15.0", "0.924"),
            DeadTimePoint("16.0", "0.811")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "3.190"),
            DeadTimePoint("9.0", "2.271"),
            DeadTimePoint("10.0", "1.759"),
            DeadTimePoint("11.0", "1.500"),
            DeadTimePoint("12.0", "1.268"),
            DeadTimePoint("13.0", "1.245"),
            DeadTimePoint("14.0", "1.057"),
            DeadTimePoint("15.0", "0.932"),
            DeadTimePoint("16.0", "0.822")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "6.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "3.409"),
            DeadTimePoint("9.0", "2.364"),
            DeadTimePoint("10.0", "1.865"),
            DeadTimePoint("11.0", "1.525"),
            DeadTimePoint("12.0", "1.325"),
            DeadTimePoint("13.0", "1.252"),
            DeadTimePoint("14.0", "1.065"),
            DeadTimePoint("15.0", "0.933"),
            DeadTimePoint("16.0", "0.871")
          ),
          notes = "Tabela finjector (ms)."
        )
      ),
      importantNotes = "• Dead-time i wydatek z karty testowej finjector (płyn testowy ASNU, 25 °C), ciśnienie paliwa 2.5–6.0 bar, napięcie 8–16 V.\n" +
        "• Wydatek statyczny: 2.5 bar = 580 cc, 3.0 bar = 640 cc, 3.5 bar = 700 cc, 4.0 bar = 730 cc, 4.5 bar = 770 cc, 5.0 bar = 830 cc, 5.5 bar = 860 cc, 6.0 bar = 900 cc.\n" +
        "• Korekta różnicy ciśnień (współczynnik): 2.5 bar = 1.10, 3.0 bar = 1.00, 3.5 bar = 0.91, 4.0 bar = 0.88, 4.5 bar = 0.83, 5.0 bar = 0.77, 5.5 bar = 0.74, 6.0 bar = 0.71.\n" +
        "• Rezystancja: nie podana na karcie.\n" + NOT_CONFIRMED_PINOUT +
        sources("https://finjector.com/documents/671f8752ae25c/0280158298_Data.pdf")
    ),
    TuningComponent(
      id = "verified_inj_bosch_0280155968",
      name = "Wtryskiwacz Bosch 0 280 155 968",
      partNumber = "0 280 155 968",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Bosch, 450 cc/min przy 3 bar (test finjector).",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 450.0,
      flowPressureBar = 3.0,
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "2.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.321"),
            DeadTimePoint("9.0", "0.970"),
            DeadTimePoint("10.0", "0.806"),
            DeadTimePoint("11.0", "0.642"),
            DeadTimePoint("12.0", "0.509"),
            DeadTimePoint("13.0", "0.395"),
            DeadTimePoint("14.0", "0.340"),
            DeadTimePoint("15.0", "0.231"),
            DeadTimePoint("16.0", "0.191")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.434"),
            DeadTimePoint("9.0", "1.103"),
            DeadTimePoint("10.0", "0.851"),
            DeadTimePoint("11.0", "0.695"),
            DeadTimePoint("12.0", "0.552"),
            DeadTimePoint("13.0", "0.460"),
            DeadTimePoint("14.0", "0.386"),
            DeadTimePoint("15.0", "0.327"),
            DeadTimePoint("16.0", "0.223")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.510"),
            DeadTimePoint("9.0", "1.197"),
            DeadTimePoint("10.0", "0.953"),
            DeadTimePoint("11.0", "0.731"),
            DeadTimePoint("12.0", "0.582"),
            DeadTimePoint("13.0", "0.479"),
            DeadTimePoint("14.0", "0.388"),
            DeadTimePoint("15.0", "0.371"),
            DeadTimePoint("16.0", "0.238")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.638"),
            DeadTimePoint("9.0", "1.339"),
            DeadTimePoint("10.0", "1.013"),
            DeadTimePoint("11.0", "0.818"),
            DeadTimePoint("12.0", "0.679"),
            DeadTimePoint("13.0", "0.521"),
            DeadTimePoint("14.0", "0.418"),
            DeadTimePoint("15.0", "0.400"),
            DeadTimePoint("16.0", "0.315")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.735"),
            DeadTimePoint("9.0", "1.355"),
            DeadTimePoint("10.0", "1.074"),
            DeadTimePoint("11.0", "0.823"),
            DeadTimePoint("12.0", "0.748"),
            DeadTimePoint("13.0", "0.577"),
            DeadTimePoint("14.0", "0.448"),
            DeadTimePoint("15.0", "0.407"),
            DeadTimePoint("16.0", "0.327")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.931"),
            DeadTimePoint("9.0", "1.457"),
            DeadTimePoint("10.0", "1.165"),
            DeadTimePoint("11.0", "0.907"),
            DeadTimePoint("12.0", "0.782"),
            DeadTimePoint("13.0", "0.592"),
            DeadTimePoint("14.0", "0.549"),
            DeadTimePoint("15.0", "0.413"),
            DeadTimePoint("16.0", "0.359")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.077"),
            DeadTimePoint("9.0", "1.539"),
            DeadTimePoint("10.0", "1.260"),
            DeadTimePoint("11.0", "0.995"),
            DeadTimePoint("12.0", "0.792"),
            DeadTimePoint("13.0", "0.617"),
            DeadTimePoint("14.0", "0.550"),
            DeadTimePoint("15.0", "0.449"),
            DeadTimePoint("16.0", "0.398")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "6.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.225"),
            DeadTimePoint("9.0", "1.704"),
            DeadTimePoint("10.0", "1.339"),
            DeadTimePoint("11.0", "1.066"),
            DeadTimePoint("12.0", "0.855"),
            DeadTimePoint("13.0", "0.682"),
            DeadTimePoint("14.0", "0.589"),
            DeadTimePoint("15.0", "0.505"),
            DeadTimePoint("16.0", "0.410")
          ),
          notes = "Tabela finjector (ms)."
        )
      ),
      importantNotes = "• Dead-time i wydatek z karty testowej finjector (płyn testowy ASNU, 25 °C), ciśnienie paliwa 2.5–6.0 bar, napięcie 8–16 V.\n" +
        "• Wydatek statyczny: 2.5 bar = 400 cc, 3.0 bar = 450 cc, 3.5 bar = 490 cc, 4.0 bar = 520 cc, 4.5 bar = 550 cc, 5.0 bar = 580 cc, 5.5 bar = 610 cc, 6.0 bar = 640 cc.\n" +
        "• Korekta różnicy ciśnień (współczynnik): 2.5 bar = 1.12, 3.0 bar = 1.00, 3.5 bar = 0.92, 4.0 bar = 0.86, 4.5 bar = 0.82, 5.0 bar = 0.77, 5.5 bar = 0.73, 6.0 bar = 0.70.\n" +
        "• Rezystancja: nie podana na karcie.\n" + NOT_CONFIRMED_PINOUT +
        sources("https://finjector.com/documents/652e7bd8ca86c/0280155968_Data.pdf")
    ),
    TuningComponent(
      id = "verified_inj_bosch_ev14_870_0280158209",
      name = "Wtryskiwacz Bosch EV14 870cc (0 280 158 209)",
      partNumber = "0 280 158 209 (finjector EV14-870)",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Bosch EV14, 870 cc/min przy 3 bar, 12 Ω (test finjector).",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 870.0,
      flowPressureBar = 3.0,
      injectorImpedance = "Wysoko-omowy (High-Z), 12 Ω",
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "2.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.114"),
            DeadTimePoint("9.0", "1.611"),
            DeadTimePoint("10.0", "1.355"),
            DeadTimePoint("11.0", "1.139"),
            DeadTimePoint("12.0", "1.009"),
            DeadTimePoint("13.0", "0.874"),
            DeadTimePoint("14.0", "0.779"),
            DeadTimePoint("15.0", "0.693"),
            DeadTimePoint("16.0", "0.646")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.290"),
            DeadTimePoint("9.0", "1.830"),
            DeadTimePoint("10.0", "1.476"),
            DeadTimePoint("11.0", "1.290"),
            DeadTimePoint("12.0", "1.102"),
            DeadTimePoint("13.0", "0.987"),
            DeadTimePoint("14.0", "0.839"),
            DeadTimePoint("15.0", "0.800"),
            DeadTimePoint("16.0", "0.692")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.443"),
            DeadTimePoint("9.0", "1.900"),
            DeadTimePoint("10.0", "1.565"),
            DeadTimePoint("11.0", "1.389"),
            DeadTimePoint("12.0", "1.135"),
            DeadTimePoint("13.0", "0.948"),
            DeadTimePoint("14.0", "0.910"),
            DeadTimePoint("15.0", "0.831"),
            DeadTimePoint("16.0", "0.742")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.565"),
            DeadTimePoint("9.0", "2.044"),
            DeadTimePoint("10.0", "1.649"),
            DeadTimePoint("11.0", "1.421"),
            DeadTimePoint("12.0", "1.226"),
            DeadTimePoint("13.0", "1.051"),
            DeadTimePoint("14.0", "0.956"),
            DeadTimePoint("15.0", "0.869"),
            DeadTimePoint("16.0", "0.797")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "3.093"),
            DeadTimePoint("9.0", "2.226"),
            DeadTimePoint("10.0", "1.805"),
            DeadTimePoint("11.0", "1.522"),
            DeadTimePoint("12.0", "1.316"),
            DeadTimePoint("13.0", "1.183"),
            DeadTimePoint("14.0", "1.035"),
            DeadTimePoint("15.0", "0.889"),
            DeadTimePoint("16.0", "0.847")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "3.554"),
            DeadTimePoint("9.0", "2.434"),
            DeadTimePoint("10.0", "1.964"),
            DeadTimePoint("11.0", "1.643"),
            DeadTimePoint("12.0", "1.368"),
            DeadTimePoint("13.0", "1.219"),
            DeadTimePoint("14.0", "1.049"),
            DeadTimePoint("15.0", "0.937"),
            DeadTimePoint("16.0", "0.900")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("9.0", "2.619"),
            DeadTimePoint("10.0", "2.054"),
            DeadTimePoint("11.0", "1.762"),
            DeadTimePoint("12.0", "1.450"),
            DeadTimePoint("13.0", "1.304"),
            DeadTimePoint("14.0", "1.160"),
            DeadTimePoint("15.0", "1.034"),
            DeadTimePoint("16.0", "0.970")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "6.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("9.0", "2.910"),
            DeadTimePoint("10.0", "2.214"),
            DeadTimePoint("11.0", "1.818"),
            DeadTimePoint("12.0", "1.557"),
            DeadTimePoint("13.0", "1.389"),
            DeadTimePoint("14.0", "1.225"),
            DeadTimePoint("15.0", "1.085"),
            DeadTimePoint("16.0", "1.015")
          ),
          notes = "Tabela finjector (ms)."
        )
      ),
      importantNotes = "• Dead-time i wydatek z karty testowej finjector (płyn testowy ASNU, 25 °C), ciśnienie paliwa 2.5–6.0 bar, napięcie 8–16 V.\n" +
        "• Wydatek statyczny: 2.5 bar = 750 cc, 3.0 bar = 870 cc, 3.5 bar = 920 cc, 4.0 bar = 970 cc, 4.5 bar = 1020 cc, 5.0 bar = 1100 cc, 5.5 bar = 1160 cc, 6.0 bar = 1200 cc.\n" +
        "• Korekta różnicy ciśnień (współczynnik): 2.5 bar = 1.15, 3.0 bar = 1, 3.5 bar = 0.94, 4.0 bar = 0.89, 4.5 bar = 0.84, 5.0 bar = 0.78, 5.5 bar = 0.74, 6.0 bar = 0.72.\n• Puste pola w tabeli finjector (niskie napięcie przy wysokim ciśnieniu) pominięte.\n" +
        "• 12 Ω wg opisu produktu finjector (EV14-870, Bosch 0280158209).\n" + NOT_CONFIRMED_PINOUT +
        sources("https://finjector.com/documents/68c16a621c3bf/EV14-870_Data.pdf")
    ),
    TuningComponent(
      id = "verified_inj_bosch_ev14_1200",
      name = "Wtryskiwacz Bosch EV14 1200cc (finjector EV14-1200)",
      partNumber = "EV14-1200 (oznaczenie finjector)",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Bosch EV14, 1180 cc/min przy 3 bar (test finjector).",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 1180.0,
      flowPressureBar = 3.0,
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "2.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.551"),
            DeadTimePoint("9.0", "2.063"),
            DeadTimePoint("10.0", "1.769"),
            DeadTimePoint("11.0", "1.565"),
            DeadTimePoint("12.0", "1.418"),
            DeadTimePoint("13.0", "1.296"),
            DeadTimePoint("14.0", "1.159"),
            DeadTimePoint("15.0", "1.112"),
            DeadTimePoint("16.0", "1.052")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.716"),
            DeadTimePoint("9.0", "2.182"),
            DeadTimePoint("10.0", "1.889"),
            DeadTimePoint("11.0", "1.681"),
            DeadTimePoint("12.0", "1.485"),
            DeadTimePoint("13.0", "1.376"),
            DeadTimePoint("14.0", "1.253"),
            DeadTimePoint("15.0", "1.163"),
            DeadTimePoint("16.0", "1.088")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "3.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "2.965"),
            DeadTimePoint("9.0", "2.371"),
            DeadTimePoint("10.0", "1.982"),
            DeadTimePoint("11.0", "1.753"),
            DeadTimePoint("12.0", "1.582"),
            DeadTimePoint("13.0", "1.407"),
            DeadTimePoint("14.0", "1.304"),
            DeadTimePoint("15.0", "1.231"),
            DeadTimePoint("16.0", "1.145")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "3.265"),
            DeadTimePoint("9.0", "2.523"),
            DeadTimePoint("10.0", "2.136"),
            DeadTimePoint("11.0", "1.847"),
            DeadTimePoint("12.0", "1.659"),
            DeadTimePoint("13.0", "1.473"),
            DeadTimePoint("14.0", "1.393"),
            DeadTimePoint("15.0", "1.274"),
            DeadTimePoint("16.0", "1.198")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "4.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("9.0", "2.694"),
            DeadTimePoint("10.0", "2.247"),
            DeadTimePoint("11.0", "1.932"),
            DeadTimePoint("12.0", "1.713"),
            DeadTimePoint("13.0", "1.565"),
            DeadTimePoint("14.0", "1.400"),
            DeadTimePoint("15.0", "1.299"),
            DeadTimePoint("16.0", "1.257")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("9.0", "2.906"),
            DeadTimePoint("10.0", "2.365"),
            DeadTimePoint("11.0", "2.015"),
            DeadTimePoint("12.0", "1.759"),
            DeadTimePoint("13.0", "1.637"),
            DeadTimePoint("14.0", "1.468"),
            DeadTimePoint("15.0", "1.341"),
            DeadTimePoint("16.0", "1.236")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "5.5 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("9.0", "3.147"),
            DeadTimePoint("10.0", "2.421"),
            DeadTimePoint("11.0", "2.093"),
            DeadTimePoint("12.0", "1.828"),
            DeadTimePoint("13.0", "1.641"),
            DeadTimePoint("14.0", "1.483"),
            DeadTimePoint("15.0", "1.359"),
            DeadTimePoint("16.0", "1.246")
          ),
          notes = "Tabela finjector (ms)."
        ),
        DeadTimeTable(
          tableName = "6.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("10.0", "2.687"),
            DeadTimePoint("11.0", "2.208"),
            DeadTimePoint("12.0", "1.928"),
            DeadTimePoint("13.0", "1.728"),
            DeadTimePoint("14.0", "1.574"),
            DeadTimePoint("15.0", "1.419"),
            DeadTimePoint("16.0", "1.353")
          ),
          notes = "Tabela finjector (ms)."
        )
      ),
      importantNotes = "• Dead-time i wydatek z karty testowej finjector (płyn testowy ASNU, 25 °C), ciśnienie paliwa 2.5–6.0 bar, napięcie 8–16 V.\n" +
        "• Wydatek statyczny: 2.5 bar = 1080 cc, 3.0 bar = 1180 cc, 3.5 bar = 1290 cc, 4.0 bar = 1400 cc, 4.5 bar = 1500 cc, 5.0 bar = 1580 cc, 5.5 bar = 1670 cc, 6.0 bar = 1760 cc.\n" +
        "• Korekta różnicy ciśnień (współczynnik): 2.5 bar = 1.09, 3.0 bar = 1, 3.5 bar = 0.91, 4.0 bar = 0.84, 4.5 bar = 0.79, 5.0 bar = 0.75, 5.5 bar = 0.71, 6.0 bar = 0.67.\n• Puste pola w tabeli finjector (niskie napięcie przy wysokim ciśnieniu) pominięte.\n" +
        "• Rezystancja: nie podana na karcie.\n" + NOT_CONFIRMED_PINOUT +
        sources("https://finjector.com/documents/68c011ecd55a1/EV14-1200_Data.pdf")
    ),
    TuningComponent(
      id = "verified_inj_siemens_deka_fi114961",
      name = "Wtryskiwacz Siemens Deka IV FI114961 (61 lb/h, 668 cc)",
      partNumber = "FI114961",
      category = ComponentCategory.INJECTORS,
      shortDescription = "Wtryskiwacz Siemens Deka IV Long, 668 cc/min (61 lb/h) przy 300 kPa, 12 Ω, wtyczka Minitimer.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      flowRateCc = 668.0,
      flowPressureBar = 3.0,
      injectorImpedance = "Wysoko-omowy (High-Z), 12.0 Ω",
      deadTimeTables = listOf(
        DeadTimeTable(
          tableName = "3.0 bar",
          pressureUnit = "bar",
          points = listOf(
            DeadTimePoint("8.0", "1.538"),
            DeadTimePoint("9.0", "1.231"),
            DeadTimePoint("10.0", "0.923"),
            DeadTimePoint("11.0", "0.708"),
            DeadTimePoint("12.0", "0.523"),
            DeadTimePoint("13.0", "0.400"),
            DeadTimePoint("14.0", "0.308"),
            DeadTimePoint("15.0", "0.215"),
            DeadTimePoint("16.0", "0.092"),
            DeadTimePoint("17.0", "0.000")
          ),
          notes = "Tabela „3 BAR dead time/latency offset” wg Fiveo Motorsport (107961 / FI114961), ms."
        )
      ),
      importantNotes = "• Dane z karty „Product Update FI114961”: ciśnienie 300 kPa, przepływ statyczny 7.64 g/s n-heptanu (61 lb/h, 668 cc).\n" +
        "• Offset (dead-time) 0.67 ms wg karty Siemens (bez podanego napięcia).\n" +
        "• Tabela dead-time przy 3 bar wg Fiveo Motorsport. LS1Tech (dane Siemens Deka 60 lb, 12 Ω) podaje podobne wartości: 10 V 0.83, 11 V 0.64, 12 V 0.50, 13 V 0.38, 14 V 0.28, 15 V 0.17 (bez jednostki i ciśnienia).\n" +
        "• Wydatek wg innych źródeł: 630 cc/min przy 3 bar i 900 cc/min przy 6 bar (LS1Tech), 646 cc/min przy 3 bar (Fiveo).\n" +
        "• Minimalny liniowy czas wtrysku 1.5 ms. Czas otwarcia / zamknięcia 1.3 / 0.7 ms. Indukcyjność 11.6 mH.\n" +
        "• Przepływ dynamiczny 15.7 mg/impuls (2.5 ms, okres 20 ms). Struga stożkowa 26°. Wtyczka Minitimer (EV1). Kolor obudowy czarny.\n" + NOT_CONFIRMED_PINOUT +
        sources(
          "https://finjector.com/documents/548af824b0ffc/FI114961.pdf",
          "https://www.fiveomotorsport.com/107961-siemens-60lbs",
          "https://ls1tech.com/forums/attachments/pcm-diagnostics-tuning/391021d1360565220-finally-some-good-data-siemens-60lb-injector-deka-60lb-specifications.pdf"
        )
    ),

    // ───────────────────────── PRZEPUSTNICE ─────────────────────────
    TuningComponent(
      id = "verified_tb_bosch_82mm_0280750101",
      name = "Przepustnica Bosch 82 mm DBW (0 280 750 101)",
      partNumber = "0 280 750 101",
      category = ComponentCategory.THROTTLE,
      shortDescription = "Elektroniczna przepustnica Bosch Motorsport o średnicy 82 mm, z podwójnym potencjometrem położenia.",
      innerDiameterMm = 82.0,
      outerDiameterMm = 90.0,
      boltSpacingWidthMm = 75.0,
      boltSpacingHeightMm = 75.0,
      boltDiagonal1Mm = 106.1,
      boltDiagonal2Mm = 106.1,
      pinout = boschEtbPins(),
      characteristic = noCharacteristic(),
      importantNotes = "• Średnica 82 mm i numer 0 280 750 101 wg karty Bosch Motorsport.\n" +
        "• Średnica kołnierza 90 mm i rozstaw otworów 75 × 75 mm wg tabeli „Pin Layouts” Boscha (wiersz opisany jako „Hole diameter”). Przekątna 106.1 mm wyliczona z kwadratu 75 × 75.\n" +
        "• Wtyczka: D 261 205 358-01. Otwieranie przeciwnie do ruchu wskazówek zegara. Masa 1.1 kg.\n" +
        "• Potencjometr 1: 0–5 V dla 0–90°. Potencjometr 2: 5–0 V dla 0–90°. Zasilanie czujnika 5 ± 0.2 V, silnika 6–16 V.\n" +
        "• Uwaga: sklepy sprzedają też 82 mm jako 0 280 750 473 (z Porsche 911). Na forum HP Academy piszą, że różni się kalibracją sterowania." +
        sources(
          "https://www.bosch-motorsport.com/content/downloads/Raceparts/Resources/pdf/Data%20Sheet_68749835_Electronic_Throttle_Body.pdf",
          "https://www.bosch-motorsport.com/content/downloads/raceparts/Resources/pdf/Pin Layouts_147514891_Electronic_Throttle_Body.pdf",
          "https://hpacademy.com/forum/general-tuning-discussion/show/bosch-82mm-electronic-throttle-bodies-whats-the-difference"
        )
    ),
    TuningComponent(
      id = "verified_tb_bosch_60mm_0280750151",
      name = "Przepustnica Bosch 60 mm DBW (0 280 750 151)",
      partNumber = "0 280 750 151",
      category = ComponentCategory.THROTTLE,
      shortDescription = "Elektroniczna przepustnica Bosch Motorsport o średnicy 60 mm, z podwójnym potencjometrem położenia.",
      innerDiameterMm = 60.0,
      outerDiameterMm = 68.5,
      boltSpacingWidthMm = 60.0,
      boltSpacingHeightMm = 60.0,
      boltDiagonal1Mm = 84.9,
      boltDiagonal2Mm = 84.9,
      pinout = boschEtbPins(),
      characteristic = noCharacteristic(),
      importantNotes = "• W mojej wstępnej liście ten numer był przypisany do wersji 82 mm. Karta Boscha podaje, że 0 280 750 151 to 60 mm.\n" +
        "• Średnica kołnierza 68.5 mm i rozstaw otworów 60 × 60 mm wg tabeli „Pin Layouts” Boscha. Przekątna 84.9 mm wyliczona z kwadratu 60 × 60.\n" +
        "• Wtyczka: D 261 205 358-01. Otwieranie przeciwnie do ruchu wskazówek zegara. Masa 0.95 kg.\n" +
        "• Potencjometr 1: 0–5 V dla 0–90°. Potencjometr 2: 5–0 V dla 0–90°. Zasilanie czujnika 5 ± 0.2 V, silnika 6–16 V." +
        sources(
          "https://www.bosch-motorsport.com/content/downloads/Raceparts/Resources/pdf/Data%20Sheet_68749835_Electronic_Throttle_Body.pdf",
          "https://www.bosch-motorsport.com/content/downloads/raceparts/Resources/pdf/Pin Layouts_147514891_Electronic_Throttle_Body.pdf"
        )
    ),
    TuningComponent(
      id = "verified_tb_bosch_74mm_0280750474",
      name = "Przepustnica Bosch 74 mm DBW (0 280 750 474)",
      partNumber = "0 280 750 474",
      category = ComponentCategory.THROTTLE,
      shortDescription = "Elektroniczna przepustnica Bosch 74 mm, popularna w projektach standalone.",
      innerDiameterMm = 74.0,
      boltSpacingWidthMm = 70.0,
      boltSpacingHeightMm = 70.0,
      boltDiagonal1Mm = 99.0,
      boltDiagonal2Mm = 99.0,
      pinout = boschEtbPins(),
      characteristic = noCharacteristic(),
      importantNotes = "• Rozstaw śrub 70 × 70 mm wg EFI Hardware i speeding.fi. Przekątna 99.0 mm wyliczona z kwadratu 70 × 70.\n" +
        "• Średnica 74 mm wg Bosch Motorsport Shop (Australia), speeding.fi i t7design.\n" +
        "• Wtyczka: D 261 205 358-01 (6-pin AMP). Masa ok. 1.0 kg. Ten sam korpus bywa sprzedawany jako 0 280 750 779.\n" +
        "• Pinout wg speeding.fi: 1 Silnik −, 2 Pot −, 3 Pot +, 4 Silnik +, 5 Pot 2, 6 Pot 1 (tak samo jak w tabeli Boscha dla innych średnic).\n" +
        "• MaxxECU podaje dla 0 280 750 474 ten sam pinout co speeding.fi. t7design opisuje piny 2, 3, 5 i 6 inaczej, ale dwa źródła są zgodne.\n" +
        "• Średnica zewnętrzna kołnierza: brak pewnej wartości w źródłach." +
        sources(
          "https://www.efihardware.com/products/3066/bosch-74mm-dbw-electronic-throttle-body",
          "https://speeding.fi/p/engine-management/engine-control/sensors/e-throttle/bosch-e-throttle-74mm-motorsport.html",
          "https://www.bosch-motorsport-shop.com.au/electronic-throttle-body-74mm-bore",
          "https://newbuild-2025.t7design.co.uk/0280-750-474.html",
          "https://www.maxxecu.com/webhelp/wirings-e-throttle_bodies.html"
        )
    ),
    TuningComponent(
      id = "verified_tb_vag_06f133062t",
      name = "Przepustnica VAG 06F 133 062 T (1.8T / 2.0T TFSI)",
      partNumber = "06F 133 062 T",
      category = ComponentCategory.THROTTLE,
      shortDescription = "Fabryczna przepustnica elektroniczna z silników VW / Audi 1.8T i 2.0T TFSI / TSI.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = "• Wtyczka owalna, 6 pinów płaskich (wg UroTuning). Opisu pinów nie znalazłem, więc pinout jest pusty.\n" +
        "• Średnica: UroTuning podaje „maksymalna średnica wlotu 59.80 mm”, a Spareto (VEMO) podaje „średnica 57 mm” bez opisu. Wartości się różnią, więc pole średnicy jest puste.\n" +
        "• Zamienne numery wg sprzedawców: 06F 133 062 A, AB, AG, J, Q, T i inne. Pasuje m.in. do VW Golf i Passat.\n" +
        "• alleuro i USP Motorsports (Pierburg 7.03703.71.0) podają „średnica 57 mm”, ale nie piszą, czy to przelot, czy kołnierz. Dlatego pole średnicy nadal jest puste.\n" +
        "• MaxxECU nie ma pinoutu dla 06F 133 062. Nie zakładaj, że jest taki sam jak w 0 280 750 009.\n" +
        "• Rozstaw otworów: brak w źródłach. Zmierz przed wpisaniem." +
        sources(
          "https://urotuning.com/products/throttle-body-1-8t-2-0t-06f133062t",
          "https://spareto.com/products/vemo-throttle-body/v10-81-0036",
          "https://alleuro.com/Parts/Pierburg/06F133062T"
        )
    ),
    TuningComponent(
      id = "verified_tb_bosch_0280750009",
      name = "Przepustnica Bosch 0 280 750 009 (VAG 06B 133 062 M)",
      partNumber = "0 280 750 009 / VAG 06B 133 062 M (wcześniej 06B 133 062 B)",
      category = ComponentCategory.THROTTLE,
      shortDescription = "Przepustnica elektroniczna Bosch, zamiennik VAG 06B 133 062 M.",
      innerDiameterMm = 57.0,
      pinout = listOf(
        pin("1", "TPS 1", "Sygnał potencjometru 1.", PinType.TPS),
        pin("2", "Masa czujnika", "Sensor GND.", PinType.SENSOR_GND),
        pin("3", "Silnik −", "Motor −. Do mostka H w ECU.", PinType.MOTOR),
        pin("4", "TPS 2", "Sygnał potencjometru 2.", PinType.TPS),
        pin("5", "Silnik +", "Motor +. Do mostka H w ECU.", PinType.MOTOR),
        pin("6", "+5 V", "Zasilanie czujnika +5 V.", PinType.VREF)
      ),
      characteristic = noCharacteristic(),
      importantNotes = "• W mojej wstępnej liście opisana jako „Opel / Saab”. Sprzedawca podaje, że to zamiennik VAG 06B 133 062 M (wcześniej 06B 133 062 B).\n" +
        "• Pasuje do Audi A4 (2000–2006), A4 Quattro (2000–2005) i VW Passat (2000–2005) wg Autobarn. Obudowa aluminiowa.\n" +
        "• Pinout wg MaxxECU (wpis „Audi S3/A4 throttle body (Bosch 0280 750 009)”). Ten sam układ MaxxECU podaje dla Audi RS6 077 133 062.\n" +
        "• Średnica 57 mm wg sklepu Loreada (opis sprzedawcy, nie karta Boscha).\n" +
        "• Zamienne numery wg alleuro: 0 280 750 524, 06B 133 062 B.\n" +
        "• Rozstaw otworów i średnica kołnierza: brak w źródłach. Zmierz przed wpisaniem." +
        sources(
          "https://www.28carparts.com/en/bosch-0280750009-throttle-body.html",
          "https://www.autobarn.net/products/bosch-bosch-throttle-body-assembly-pa-bs0280750009",
          "https://www.maxxecu.com/webhelp/wirings-e-throttle_bodies.html",
          "https://loreadaauto.com/product/06b133062m-0280750009-throttle-body-for-audi-vw-seat/",
          "https://alleuro.com/Parts/Bosch/06B133062M"
        )
    ),

    // ───────────────────────── SONDY LAMBDA ─────────────────────────
    TuningComponent(
      id = "verified_lambda_bosch_lsu42",
      name = "Sonda szerokopasmowa Bosch LSU 4.2",
      partNumber = "0 258 006 065 (Bosch) / 0 258 007 057 (wersja VW) / 0 258 007 200",
      category = ComponentCategory.LAMBDA,
      shortDescription = "Szerokopasmowa sonda lambda Bosch LSU 4.2 (poprzedniczka LSU 4.9). Wymaga sterownika sondy.",
      pinout = lsu42Pins(),
      characteristic = noCharacteristic(),
      importantNotes = "• Pinout wg instrukcji Bosch LSU 4.2 (numeracja Boscha): 1 IP/APE, 2 UN/RE, 3 VM/IPN, 4 Uh−/H−, 5 Uh+/H+, 6 IA/RT.\n" +
        "• ⚠️ Strona wbo2.com numeruje piny LSU 4.2 w odwrotną stronę (np. Ip = pin 6, Rcal = pin 2). Przy podłączaniu kieruj się nazwami sygnałów, nie samymi numerami.\n" +
        "• Kolory przewodów: wbo2 podaje kolory swoich przedłużaczy, nie przewodów sondy, więc pole koloru jest puste.\n" +
        "• Grzałka: nominalnie 9 V, moc w stanie ustalonym 10 W, częstotliwość sterowania powyżej 2 Hz.\n" +
        "• Złącze sondy Y 928 K00 050, wtyczka współpracująca D 261 205 138-01. Długość przewodu 60 cm.\n" +
        "• Numer 0 258 007 057 to wersja z VW wg wbo2." +
        sources(
          "https://www.turbozentrum.de/pdf/Anleitungen/Bosch_Lambda_Sensor_LSU_4.2.pdf",
          "https://www.electro-tech-online.com/custompdfs/2008/07/LSU42.pdf",
          "https://wbo2.com/cable/lsuconns.htm"
        )
    ),

    // ───────────────────────── CIŚNIENIE PALIWA / OLEJU ─────────────────────────
    TuningComponent(
      id = "verified_press_bosch_pstf1",
      name = "Czujnik ciśnienia i temperatury Bosch PST-F 1 (10 bar)",
      partNumber = "F 02U V0U 194-01",
      category = ComponentCategory.FUEL_PRESSURE,
      shortDescription = "Czujnik Bosch Motorsport mierzący ciśnienie 0–10 bar i temperaturę cieczy (paliwo lub olej). Gwint M10×1.",
      pinout = listOf(
        pin("2", "Sygnał ciśnienia", "Sig.", PinType.SIGNAL_OUT),
        pin("3", "Zasilanie +5 V", "US.", PinType.VREF),
        pin("4", "Masa", "Gnd.", PinType.SENSOR_GND),
        pin("5", "Sygnał temperatury NTC", "NTC.", PinType.SIGNAL_OUT)
      ),
      characteristic = pressureChar(
        title = "Kalibracja ciśnienia (kPa vs V)",
        points = listOf("0" to "0.5", "500" to "2.5", "1000" to "4.5"),
        notes = "Karta: wyjście 0.5–4.5 V ratiometryczne, czułość 400 mV/bar, offset 500 mV przy 5 V. Punkty wyliczone z tych wartości (0 bar = 0.5 V, 10 bar = 4.5 V)."
      ),
      resistanceCharacteristic = ntcChar(
        title = "Charakterystyka temperatury (NTC)",
        points = listOf(
          "-40" to "44864", "-30" to "25524", "-20" to "15067", "-10" to "9195",
          "0" to "5784", "10" to "3740", "20" to "2480", "30" to "1683", "40" to "1167",
          "50" to "824", "60" to "594", "70" to "434.9", "80" to "323.4", "90" to "244",
          "100" to "186.6", "110" to "144.5", "120" to "113.3", "130" to "89.9", "140" to "71.9"
        )
      ),
      pullupRequired = true,
      pullupRecommendedValue = "4.6 kΩ (do +5 V)",
      pullupNote = "Karta Bosch: do pomiaru temperatury użyj rezystora pull-up o optymalnej wartości 4.6 kΩ.",
      importantNotes = "• Dane wg karty Bosch Motorsport (numer zamówienia F 02U V0U 194-01). Pin 1 nie jest opisany w karcie.\n" +
        "• Zasilanie 4.75–5.25 V. Ciśnienie maks. 20 bar. Gwint M10×1 ze stożkiem, klucz 27 mm, moment 40 Nm.\n" +
        "• Wtyczka Bosch Trapezoid, wtyczka współpracująca F 02U B00 751-01.\n" +
        "• ⚠️ Turbozentrum podaje, że dawne numery tego czujnika to 0 261 230 482 / 0 261 230 340, ale opisuje piny inaczej (2 NTC, 3 masa, 4 sygnał, 5 zasilanie). Dlatego te numery nie są w polu numeru katalogowego. Przy wersji 0 261 230 482 sprawdź piny przed podłączeniem." +
        sources(
          "https://cdn.shopify.com/s/files/1/0057/7712/9587/files/Pressure_Sensor_Combined_PST-F_1_Datasheet_51_en_23446188555.pdf",
          "https://www.turbozentrum.de/Bosch-Performance-Fuel-Oil-Pressure-Sensor-026154401F-0261230482-0261230340"
        )
    ),

    // ───────────────────────── MODUŁY ─────────────────────────
    TuningComponent(
      id = "verified_module_bosch_0227100211",
      name = "Moduł zapłonowy Bosch 0 227 100 211 (4 kanały)",
      partNumber = "0 227 100 211",
      category = ComponentCategory.MODULES,
      shortDescription = "Zewnętrzny 4-kanałowy moduł zapłonowy (igniter) Bosch do cewek pasywnych, do 4 cylindrów.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = "• 4 kanały (IGN1–IGN4) wg FuelTech.\n" +
        "• Pinout: schemat w dokumencie jest nieczytelny jako tekst, więc pole jest puste.\n" +
        "• Dokument (konfiguracja MoTeC) podaje parametr „dELL” zależny od cewki: typowo 3.0 dla zwykłych cewek, 1.8 dla małych cewek „coil on plug”. To parametr MoTeC, nie czas w ms." +
        sources(
          "https://www.fueltech.net/products/bosch-ignition-trigger-module-0227100211",
          "https://cdn.shopify.com/s/files/1/0798/0249/files/Bosch_Module_0227_100_211.pdf"
        )
    ),

    // ───────────────────────── INNE ─────────────────────────
    TuningComponent(
      id = "verified_other_gm_flex_13577429",
      name = "Czujnik zawartości etanolu (flex fuel) GM / Continental",
      partNumber = "GM 13577429 (także 13577129)",
      category = ComponentCategory.OTHER,
      shortDescription = "Czujnik zawartości etanolu w paliwie. Podaje procent etanolu jako częstotliwość i temperaturę paliwa jako szerokość impulsu.",
      pinout = listOf(
        pin("A", "+12 V", "Zasilanie 12 V.", PinType.POWER),
        pin("B", "Masa sygnałowa", "Masa sygnałowa (nie masa karoserii).", PinType.SENSOR_GND),
        pin("C", "Sygnał wyjściowy", "Wyjście typu otwarty kolektor do wejścia cyfrowego ECU z pull-upem.", PinType.SIGNAL_OUT)
      ),
      characteristic = CharacteristicInfo(
        type = CharType.OTHER,
        title = "Częstotliwość vs zawartość etanolu",
        inputLabel = "Częstotliwość (Hz)",
        outputLabel = "Etanol (%)",
        points = listOf(
          CalibrationPoint("50", "Hz", "0", "%"),
          CalibrationPoint("150", "Hz", "100", "%")
        ),
        formulaOrNotes = "Etanol [%] = częstotliwość [Hz] − 50. Zakres pracy 50–150 Hz (Racetronix, Xtra Motorsport, HP Academy)."
      ),
      pullupRequired = true,
      pullupRecommendedValue = "2.2–10 kΩ do +5 V",
      pullupNote = "Wyjście sygnału wymaga pull-upa do 5 V w ECU (HP Academy, instrukcja GM). Jeśli wejście ECU go nie ma, HP Academy jako obejście podaje zewnętrzny rezystor 10 kΩ między zasilaniem a wyjściem sygnału.",
      importantNotes = "• Pinout wg Racetronix i Xtra Motorsport: A +12 V, B masa sygnałowa, C wyjście. Wtyczka GM / Delphi GT150, 3-pin.\n" +
        "• Temperatura paliwa jako szerokość impulsu: 1 ms = −40 °C, 5 ms = +125 °C (HP Academy, Xtra Motorsport). Racetronix podaje wzór [41.5 × szerokość impulsu (ms)] − 81.25.\n" +
        "• Częstotliwość 180–190 Hz oznacza zanieczyszczone paliwo (Racetronix). Instrukcja GM podaje 170 Hz jako sygnał błędu. Poniżej 50 Hz: błąd okablowania.\n" +
        "• Pull-up 2.2–10 kΩ wg Racetronix. Dokładność ±5%. Przepływ maks. 400 l/h. Złączki 3/8\" (10 mm) quick-connect, wersja bez uchwytów montażowych.\n" +
        "• Racetronix oznacza ten numer jako wycofany. Większe wersje: 13577379 i 13577394." +
        sources(
          "https://www.racetronix.biz/p/sensor-e85-qd-3-8-i-o-short-small/13577429",
          "https://xtramotorsport.com/product/ethanol-content-flex-fuel-sensor/",
          "https://www.hpacademy.com/courses/ethanol-and-flex-fuel-tuning/measuring-ethanol-content-flex-fuel-sensors",
          "https://www.continental-aftermarket.com/media/4406/oe_ffs_conti_2022.pdf"
        )
    ),
    TuningComponent(
      id = "verified_other_vag_knock_030905377c",
      name = "Czujnik spalania stukowego VAG 030 905 377 C",
      partNumber = "030 905 377 C",
      category = ComponentCategory.OTHER,
      shortDescription = "Czujnik spalania stukowego (knock) z silników VAG.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = "• Odpowiednik Bosch: 0 261 231 146 (wg CarParts247). Inne numery: 030 905 377 D.\n" +
        "• Wtyczka 2-pinowa (obudowy VAG 8K0 973 702 / 1J0 973 702, czarne). Opisu pinów nie znalazłem, więc pinout jest pusty.\n" +
        "• Moment dokręcania 20 Nm (karta Hella 6PG 013 114-301).\n" +
        "• Pasuje do aut VAG (Audi, Seat, Skoda, VW) z lat 1986–2015. Dla VW China zastąpiony numerem 03C 905 377.\n" +
        "• Karta Bosch Motorsport opisuje podobny czujnik KS4-P (0 261 231 173 / 0 261 231 188): czułość 26 ± 8 mV/g przy 5 kHz, zakres 3–25 kHz, moment dokręcania 20 ± 5 Nm. Nie potwierdziłem, że to ten sam czujnik co VAG." +
        sources(
          "https://cdn.shopify.com/s/files/1/0057/7712/9587/files/Knock_Sensor_KS4-P_Datasheet_51_en_23176461835.pdf",
          "https://carparts247.co.uk/oe-part-number/030905377c.html",
          "https://oemwolf.com/oem-parts/030905377c.html"
        )
    )
  )

  /** Pinout Bosch ETB (32/40/44/54/60/68/82 mm) wg „Pin Layouts” Bosch Motorsport. */
  private fun boschEtbPins() = listOf(
    pin("1", "Silnik −", "Motor −. Do mostka H w ECU.", PinType.MOTOR),
    pin("2", "Potencjometr − (masa)", "Poti −.", PinType.SENSOR_GND),
    pin("3", "Potencjometr + (5 V)", "Poti +. Zasilanie czujnika 5 ± 0.2 V.", PinType.VREF),
    pin("4", "Silnik +", "Motor +. Do mostka H w ECU.", PinType.MOTOR),
    pin("5", "Potencjometr 2", "Poti 2: 5–0 V dla 0–90°.", PinType.TPS),
    pin("6", "Potencjometr 1", "Poti 1: 0–5 V dla 0–90°.", PinType.TPS)
  )

  private fun lsu42Pins() = listOf(
    pin("1", "IP / APE", "Prąd pompowania (pump current).", PinType.SIGNAL_OUT),
    pin("2", "UN / RE", "Napięcie celi Nernsta.", PinType.SIGNAL_IN),
    pin("3", "VM / IPN", "Masa wirtualna.", PinType.SENSOR_GND),
    pin("4", "Uh− / H−", "Grzałka − (sterowanie z kontrolera).", PinType.HEATER),
    pin("5", "Uh+ / H+", "Grzałka + (zasilanie, nominalnie 9 V).", PinType.POWER),
    pin("6", "IA / RT", "Rezystor kalibracyjny we wtyczce.", PinType.SIGNAL_IN)
  )

  private fun proteusPins(): List<PinInfo> {
    val b35 = "Czarne 35-pin (776231-1)"
    val b23 = "Czarne 23-pin (776228-1)"
    val w35 = "Białe 35-pin (776231-2)"
    val black35 = listOf(
      Triple("1", "Highside #2", PinType.OTHER),
      Triple("2", "Highside #1", PinType.OTHER),
      Triple("3", "Wtryskiwacz #1 (Lowside #1)", PinType.INJECTOR),
      Triple("4", "Wtryskiwacz #3 (Lowside #3)", PinType.INJECTOR),
      Triple("5", "Wtryskiwacz #5 (Lowside #5)", PinType.INJECTOR),
      Triple("6", "Wtryskiwacz #6 (Lowside #6)", PinType.INJECTOR),
      Triple("7", "Wtryskiwacz #7 (Lowside #7)", PinType.INJECTOR),
      Triple("8", "Wtryskiwacz #9 (Lowside #9)", PinType.INJECTOR),
      Triple("9", "Wtryskiwacz #11 (Lowside #11)", PinType.INJECTOR),
      Triple("10", "Lowside #13 – przekaźnik główny", PinType.OTHER),
      Triple("11", "Lowside #14 – wyjście ogólne", PinType.OTHER),
      Triple("12", "Lowside #15 – przekaźnik wentylatora", PinType.OTHER),
      Triple("13", "Highside #3", PinType.OTHER),
      Triple("14", "Highside #4", PinType.OTHER),
      Triple("15", "Wtryskiwacz #2 (Lowside #2)", PinType.INJECTOR),
      Triple("16", "Wtryskiwacz #4 (Lowside #4)", PinType.INJECTOR),
      Triple("17", "Masa zasilania (Power GND)", PinType.GROUND),
      Triple("18", "Masa zasilania (Power GND)", PinType.GROUND),
      Triple("19", "Wtryskiwacz #8 (Lowside #8)", PinType.INJECTOR),
      Triple("20", "Wtryskiwacz #10 (Lowside #10)", PinType.INJECTOR),
      Triple("21", "Wtryskiwacz #12 (Lowside #12)", PinType.INJECTOR),
      Triple("22", "Zapłon 3", PinType.IGNITION),
      Triple("23", "Lowside #16 – pompa paliwa", PinType.OTHER),
      Triple("24", "Masa zasilania (Power GND)", PinType.GROUND),
      Triple("25", "Zapłon 12", PinType.IGNITION),
      Triple("26", "Zapłon 11", PinType.IGNITION),
      Triple("27", "Zapłon 10", PinType.IGNITION),
      Triple("28", "Zapłon 9", PinType.IGNITION),
      Triple("29", "Zapłon 8", PinType.IGNITION),
      Triple("30", "Zapłon 7", PinType.IGNITION),
      Triple("31", "Zapłon 6", PinType.IGNITION),
      Triple("32", "Zapłon 5", PinType.IGNITION),
      Triple("33", "Zapłon 4", PinType.IGNITION),
      Triple("34", "Zapłon 2", PinType.IGNITION),
      Triple("35", "Zapłon 1", PinType.IGNITION)
    )
    val black23 = listOf(
      Triple("1", "Cyfrowe 2 (DIGITAL 2)", PinType.SIGNAL_IN),
      Triple("2", "Cyfrowe 3 (DIGITAL 3)", PinType.SIGNAL_IN),
      Triple("3", "Cyfrowe 4 (DIGITAL 4)", PinType.SIGNAL_IN),
      Triple("4", "VR2 +", PinType.SIGNAL_IN),
      Triple("5", "VR1 +", PinType.SIGNAL_IN),
      Triple("6", "ETB1 −", PinType.MOTOR),
      Triple("7", "ETB1 +", PinType.MOTOR),
      Triple("8", "ETB2 −", PinType.MOTOR),
      Triple("9", "Cyfrowe 5 (DIGITAL 5)", PinType.SIGNAL_IN),
      Triple("10", "Cyfrowe 1 (DIGITAL 1)", PinType.SIGNAL_IN),
      Triple("11", "Cyfrowe 6 (DIGITAL 6)", PinType.SIGNAL_IN),
      Triple("12", "VR2 −", PinType.SIGNAL_IN),
      Triple("13", "VR1 −", PinType.SIGNAL_IN),
      Triple("14", "Zarezerwowany", PinType.OTHER),
      Triple("15", "ETB2 +", PinType.MOTOR),
      Triple("16", "CAN − (CAN L)", PinType.COMMUNICATION),
      Triple("17", "CAN + (CAN H)", PinType.COMMUNICATION),
      Triple("18", "+12 V raw (zasilanie po stacyjce)", PinType.POWER),
      Triple("19", "Masa zasilania (Power GND)", PinType.GROUND),
      Triple("20", "Masa zasilania (Power GND)", PinType.GROUND),
      Triple("21", "Zarezerwowany", PinType.OTHER),
      Triple("22", "Zarezerwowany", PinType.OTHER),
      Triple("23", "+12 V z przekaźnika głównego", PinType.POWER)
    )
    val white35 = (1..8).map { Triple("$it", "Masa czujników (Sensor GND)", PinType.SENSOR_GND) } + listOf(
      Triple("9", "5 V SENS 1", PinType.VREF),
      Triple("10", "5 V SENS 2", PinType.VREF),
      Triple("11", "+12 V wyjście dla czujników", PinType.POWER),
      Triple("12", "+12 V wyjście dla czujników", PinType.POWER),
      Triple("13", "AV1 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("14", "AV3 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("15", "AV5 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("16", "AV7 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("17", "AV9 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("18", "AV11 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("19", "AT1 (wejście termistora)", PinType.SIGNAL_IN),
      Triple("20", "AT3 (wejście termistora)", PinType.SIGNAL_IN),
      Triple("21", "5 V SENS 1", PinType.VREF),
      Triple("22", "5 V SENS 2", PinType.VREF),
      Triple("23", "Masa czujników (Sensor GND)", PinType.SENSOR_GND),
      Triple("24", "AV2 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("25", "AV4 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("26", "AV6 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("27", "AV8 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("28", "AV10 (wejście analogowe)", PinType.SIGNAL_IN),
      Triple("29", "Masa czujników (Sensor GND)", PinType.SENSOR_GND),
      Triple("30", "AT2 (temperatura powietrza)", PinType.SIGNAL_IN),
      Triple("31", "AT4 (wejście termistora)", PinType.SIGNAL_IN),
      Triple("32", "5 V SENS 1", PinType.VREF),
      Triple("33", "5 V SENS 2", PinType.VREF),
      Triple("34", "Knock 1 (od v0.4)", PinType.SIGNAL_IN),
      Triple("35", "Knock 2 (od v0.4)", PinType.SIGNAL_IN)
    )
    return black35.map { (n, name, t) -> pin(n, name, "", t, connector = b35) } +
      black23.map { (n, name, t) -> pin(n, name, "", t, connector = b23) } +
      white35.map { (n, name, t) -> pin(n, name, "", t, connector = w35) }
  }

  private fun speeduinoPins(): List<PinInfo> {
    val c = "IDC40"
    return listOf(
      Triple("1", "Wtryskiwacz 1 (pin 1/2)", PinType.INJECTOR),
      Triple("2", "Wtryskiwacz 2 (pin 1/2)", PinType.INJECTOR),
      Triple("3", "Wtryskiwacz 3 (pin 1/2)", PinType.INJECTOR),
      Triple("4", "Wtryskiwacz 3 (pin 2/2)", PinType.INJECTOR),
      Triple("5", "Wtryskiwacz 4 (pin 1/2)", PinType.INJECTOR),
      Triple("6", "Wtryskiwacz 4 (pin 2/2)", PinType.INJECTOR),
      Triple("7", "Zapłon 1", PinType.IGNITION),
      Triple("8", "Zapłon 4", PinType.IGNITION),
      Triple("9", "Masa", PinType.GROUND),
      Triple("10", "Masa", PinType.GROUND),
      Triple("11", "Czujnik MAP (0–5 V)", PinType.SIGNAL_IN),
      Triple("12", "Masa", PinType.GROUND),
      Triple("13", "+5 V", PinType.VREF),
      Triple("14", "Proto 1 (od v0.4.4b: czujnik flex)", PinType.OTHER),
      Triple("15", "Proto 2 (od v0.4.4b: wentylator)", PinType.OTHER),
      Triple("16", "Proto 3 (od v0.4.4b: pompa paliwa)", PinType.OTHER),
      Triple("17", "Proto 4 (od v0.4.4b: obrotomierz)", PinType.OTHER),
      Triple("18", "Proto 5 (od v0.4.4b: sprzęgło)", PinType.OTHER),
      Triple("19", "Temperatura cieczy (CLT)", PinType.SIGNAL_IN),
      Triple("20", "Temperatura powietrza (IAT)", PinType.SIGNAL_IN),
      Triple("21", "Sonda lambda (O2)", PinType.SIGNAL_IN),
      Triple("22", "Wejście TPS", PinType.TPS),
      Triple("23", "Masa", PinType.GROUND),
      Triple("24", "Wałek rozrządu / VR2 +", PinType.SIGNAL_IN),
      Triple("25", "Wał korbowy / VR1 +", PinType.SIGNAL_IN),
      Triple("26", "VR2 − (nieużywany przy czujniku Halla)", PinType.SIGNAL_IN),
      Triple("27", "VR1 − (nieużywany przy czujniku Halla)", PinType.SIGNAL_IN),
      Triple("28", "+5 V", PinType.VREF),
      Triple("29", "Silnik krokowy biegu jałowego 2B", PinType.OTHER),
      Triple("30", "Silnik krokowy biegu jałowego 2A", PinType.OTHER),
      Triple("31", "Silnik krokowy biegu jałowego 1A", PinType.OTHER),
      Triple("32", "Silnik krokowy biegu jałowego 1B", PinType.OTHER),
      Triple("33", "Zapłon 3", PinType.IGNITION),
      Triple("34", "Zapłon 2", PinType.IGNITION),
      Triple("35", "Boost (doładowanie)", PinType.OTHER),
      Triple("36", "Idle 2 (zawory 3-przewodowe)", PinType.OTHER),
      Triple("37", "Zawór biegu jałowego PWM", PinType.OTHER),
      Triple("38", "VVT", PinType.OTHER),
      Triple("39", "Wtryskiwacz 2 (pin 2/2)", PinType.INJECTOR),
      Triple("40", "Wtryskiwacz 1 (pin 2/2)", PinType.INJECTOR)
    ).map { (n, name, t) -> pin(n, name, "", t, connector = c) }
  }
}
