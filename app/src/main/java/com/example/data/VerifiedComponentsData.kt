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
      characteristic = noCharacteristic(),
      importantNotes = "• Lista numerów zastępowanych wg sprzedawcy VAG Parts.\n" +
        NOT_CONFIRMED_PINOUT + "\n" +
        "• Dwell: brak tabeli producenta. Dla czerwonej cewki Audi R8 (Denso 673-9302) Adam Walmsley z Link ECU podaje „około 1.6 ms przy 14 V”, a przy 2.5 ms cewka pobiera około 16 A. To inna cewka, więc wartość nie jest wpisana do tabeli." +
        sources(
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
        points = listOf("20" to "2500"),
        notes = "Karta podaje tylko rezystancję znamionową 2.5 kΩ ±5% przy +20 °C. Pełna krzywa jest w karcie jako wykres."
      ),
      pullupRequired = true,
      pullupRecommendedValue = "nie podano w karcie",
      pullupNote = "Pin 2 to pasywny termistor NTC, więc wejście ECU musi mieć pull-up do +5 V. Karta Boscha nie podaje wartości rezystora.",
      importantNotes = "• Zasilanie: 4.5–5.5 V (typowo 5 V). Zakres pracy: -40 do +130 °C. Czas reakcji ciśnienia 1 ms.\n" +
        "• Wtyczka (akcesoria wg karty): obudowa 1 928 403 736, styki 1 928 498 060 (4 szt.), uszczelki 1 928 300 599 (4 szt.)." +
        sources("https://www.finjector.com/documents/5226302185a2a/0281002437.pdf")
    ),
    TuningComponent(
      id = "verified_map_bosch_0281006059",
      name = "MAP Bosch 0 281 006 059 / VAG 03K 906 051",
      partNumber = "0 281 006 059 / 03K 906 051",
      category = ComponentCategory.MAP_SENSOR,
      shortDescription = "Czujnik ciśnienia doładowania Bosch stosowany w grupie VAG (TDI oraz 1.8T / 2.0T TSI). Bosch 0 281 006 059 to odpowiednik VAG 03K 906 051.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = "• Bosch 0 281 006 059 = VAG 03K 906 051 wg LM Performance i Mod In Japan.\n" +
        "• ⚠️ Źródła opisują go różnie: UroTuning jako czujnik MAP 4 bar (miejsce PUT, 1.8T / 2.0T Gen3, RS3 8V, TT-RS), a inni sprzedawcy jako „czujnik wysokiego ciśnienia”. Dlatego zakres, pinout i kalibracja są puste.\n" +
        NOT_CONFIRMED_PINOUT +
        sources(
          "https://www.urotuning.com/products/4-bar-bosch-map-sensor-for-mk7-gti-03k906051",
          "https://www.lmperformance.com/1271413/0281006059-bosch-volkswagen-tdi-intake-manifold-pressure-sensor.html",
          "https://www.modinjapan.com/bos-sensors-bosc-0281006059.html"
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
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = "• Pinout złącza 121-pin: źródła, które przeczytałem, pokazują go tylko jako obrazek albo interaktywną stronę, więc pole jest puste.\n" +
        "• rusEFI ma płytkę Hellen 121 VAG jako zamiennik „plug and play” dla tego złącza." +
        sources(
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
      importantNotes = "• W mojej wstępnej liście był opisany jako około 1000cc. Sprzedawca podaje 2200 cc/min (210 lb/h) przy 3.0 bar.\n" +
        "• Wydatek wg sprzedawcy: 2200 cc przy 3 bar, 2550 cc przy 4 bar, 2800 cc przy 5 bar (płyn testowy ASNU, +23 °C).\n" +
        "• Rezystancja 8.4 Ω, wtyczka Denso, o-ringi 14 mm góra i dół, długość 34.0 mm, struga typu V.\n" +
        "• Dead-time: nie znalazłem tabeli w źródle, więc pole jest puste." +
        sources("https://treperformance.com/i-23901678-genuine-bosch-0280158821-2200cc-short-fuel-injectors-1.html")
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
      importantNotes = "• Wydatek 875 cc/min (80 lb/h) przy 3.0 bar (43.5 psi) wg trzech sprzedawców. Highflowfuel podaje 80 lb/h przy 39.5 psi.\n" +
        "• Rezystancja 12 Ω (High-Z), wtyczka EV1 (Minitimer), o-ringi Viton, długość 60 mm od o-ringu do o-ringu.\n" +
        "• Dead-time: nie znalazłem tabeli w źródłach, więc pole jest puste." +
        sources(
          "https://www.hpacademy.com/forum/general-tuning-discussion/show/110324-fi114992-siemens-deka-ev1-80lb-fuel-injector-battery-offsets",
          "https://www.bmotorsports.com/shop/product_info.php/products_id/1589"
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
        "• UWAGA: t7design podaje inny opis pinów 2, 3, 5 i 6. Przed podłączeniem sprawdź miernikiem, który pin jest masą, a który 5 V.\n" +
        "• Średnica zewnętrzna kołnierza: brak pewnej wartości w źródłach." +
        sources(
          "https://www.efihardware.com/products/3066/bosch-74mm-dbw-electronic-throttle-body",
          "https://speeding.fi/p/engine-management/engine-control/sensors/e-throttle/bosch-e-throttle-74mm-motorsport.html",
          "https://www.bosch-motorsport-shop.com.au/electronic-throttle-body-74mm-bore",
          "https://newbuild-2025.t7design.co.uk/0280-750-474.html"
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
        "• Rozstaw otworów: brak w źródłach. Zmierz przed wpisaniem." +
        sources(
          "https://urotuning.com/products/throttle-body-1-8t-2-0t-06f133062t",
          "https://spareto.com/products/vemo-throttle-body/v10-81-0036"
        )
    ),
    TuningComponent(
      id = "verified_tb_bosch_0280750009",
      name = "Przepustnica Bosch 0 280 750 009 (VAG 06B 133 062 M)",
      partNumber = "0 280 750 009 / VAG 06B 133 062 M (wcześniej 06B 133 062 B)",
      category = ComponentCategory.THROTTLE,
      shortDescription = "Przepustnica elektroniczna Bosch, zamiennik VAG 06B 133 062 M.",
      pinout = emptyList(),
      characteristic = noCharacteristic(),
      importantNotes = "• W mojej wstępnej liście opisana jako „Opel / Saab”. Sprzedawca podaje, że to zamiennik VAG 06B 133 062 M (wcześniej 06B 133 062 B).\n" +
        "• Pasuje do Audi A4 (2000–2006), A4 Quattro (2000–2005) i VW Passat (2000–2005) wg Autobarn. Obudowa aluminiowa.\n" +
        "• Wymiary i pinout: brak w źródłach, więc pola są puste." +
        sources(
          "https://www.28carparts.com/en/bosch-0280750009-throttle-body.html",
          "https://www.autobarn.net/products/bosch-bosch-throttle-body-assembly-pa-bs0280750009"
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
