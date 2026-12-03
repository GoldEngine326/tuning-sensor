package com.example.ui.schematics

import androidx.compose.ui.graphics.Color

/** Treść działu „Schematy elektryczne”: grupy, opisy, tabela przekrojów i zasady. */
object WiringContent {

  const val TITLE = "Instalacja silnika pod sterownik standalone"
  const val LEAD = "Pięć schematów: zasilanie i rozruch, przekaźniki i bezpieczniki, wtryski i cewki, czujniki, " +
    "przepustnica elektroniczna z wyjściami pomocniczymi. Przy każdym przewodzie podany jest przekrój, a przy każdym obwodzie bezpiecznik."
  const val HINT = "Schemat możesz przesuwać w bok, a po otwarciu na pełnym ekranie powiększać dwoma palcami. " +
    "Skrzyżowanie bez kropki oznacza brak połączenia, a etykiety o tej samej nazwie (np. S-GND) łączą się w jednym punkcie."

  data class LegendItem(val color: Color, val label: String, val dashed: Boolean = false)

  val legend = listOf(
    LegendItem(SchematicPalette.red, "+30 stałe z akumulatora"),
    LegendItem(SchematicPalette.orange, "+12V przełączane (ON / przekaźnik)"),
    LegendItem(SchematicPalette.ink, "masa mocy"),
    LegendItem(SchematicPalette.brown, "masa czujników (S-GND)"),
    LegendItem(SchematicPalette.yellow, "+5V referencja"),
    LegendItem(SchematicPalette.blue, "sygnał do ECU"),
    LegendItem(SchematicPalette.green, "wyjście ECU"),
    LegendItem(SchematicPalette.purple, "silnik ETB"),
    LegendItem(SchematicPalette.mute, "ekran przewodu", dashed = true)
  )

  enum class Kind { DIAGRAM, TABLE, RULES }

  data class Group(
    val id: String,
    val number: String?,
    val navLabel: String,
    val title: String,
    val intro: String,
    val kind: Kind,
    val diagram: () -> Schematic? = { null },
    val notes: List<String> = emptyList()
  )

  val groups = listOf(
    Group(
      id = "zasilanie", number = "1", navLabel = "Zasilanie i rozruch",
      title = "Akumulator, rozrusznik, alternator, stacyjka",
      intro = "Obwody wysokoprądowe biorą zasilanie z jednej szyny +30, a każde odgałęzienie ma bezpiecznik jak najbliżej akumulatora.",
      kind = Kind.DIAGRAM, diagram = { WiringDiagrams.power },
      notes = listOf(
        "Rozrusznik dostaje prąd przez przekaźnik, a nie bezpośrednio ze stacyjki, bo stacyjka nie zniesie prądu cewki elektromagnesu (zacisk 50).",
        "Wyłącznik sprzęgła lub P/N w masie przekaźnika blokuje rozruch na biegu.",
        "Akumulator w bagażniku: przewód 50 mm², bezpiecznik MEGA przy akumulatorze i wyłącznik główny (masa odłącza też alternator).",
        "Przewód D+/L alternatora idzie przez kontrolkę ładowania do +15 ON."
      )
    ),
    Group(
      id = "przekazniki", number = "2", navLabel = "Przekaźniki",
      title = "Przekaźnik główny, bezpieczniki, pompa paliwa",
      intro = "Przekaźnik główny zasila wszystko, co działa tylko przy włączonym zapłonie. Pompa ma osobny przekaźnik sterowany z ECU, " +
        "który załącza ją na 2–3 s priming i podczas pracy silnika.",
      kind = Kind.DIAGRAM, diagram = { WiringDiagrams.relays },
      notes = listOf(
        "Wejście IGN w ECU idzie zawsze ze stacyjki. Jeśli ECU ma wyjście sterujące przekaźnikiem głównym, może go podtrzymać po wyłączeniu zapłonu, np. na zapis ustawień lub pracę wentylatora.",
        "Do zacisków 85/86 przekaźnika najlepiej użyć przekaźnika z diodą lub rezystorem gaszącym, żeby przepięcia z cewki nie trafiały do ECU.",
        "Pompa paliwa: dla dwóch pomp albo E85 daj 4 mm² i bezpiecznik 30 A."
      )
    ),
    Group(
      id = "wtryski", number = "3", navLabel = "Wtryski i cewki",
      title = "Wtryskiwacze i cewki zapłonowe",
      intro = "Obie grupy mają wspólną szynę +12V z przekaźnika głównego, a ECU steruje masą wtrysku (low-side) albo podaje sygnał logiczny do modułu w cewce.",
      kind = Kind.DIAGRAM, diagram = { WiringDiagrams.injectorsCoils },
      notes = listOf(
        "Wtryski niskoimpedancyjne (2–4 Ω) wymagają rezystorów balastowych albo sterownika peak&hold. Najpierw sprawdź, co obsługuje Twoje ECU.",
        "Cewki bez modułu (2 piny) potrzebują zewnętrznego igniter'a. Nie podłączaj ich bezpośrednio do wyjść IGN, które są logiką 5V.",
        "Przy 6 lub 8 cylindrach schemat jest ten sam, tylko z większą liczbą odgałęzień. Szynę cewek dzieli się wtedy na dwa bezpieczniki."
      )
    ),
    Group(
      id = "czujniki", number = "4", navLabel = "Czujniki",
      title = "Czujniki",
      intro = "Każdy czujnik bierze masę z wyprowadzenia SENS GND sterownika, a nie z nadwozia ani bloku. To najczęstsza przyczyna skaczących odczytów.",
      kind = Kind.DIAGRAM, diagram = { WiringDiagrams.sensors },
      notes = listOf(
        "CKP typu Hall (3 piny) podłączasz jak CMP: +12V lub 5V, masa S-GND i sygnał. Dla czujnika VR dobierz polaryzację, sprawdzając sygnał na trigger loggerze.",
        "Ekran łączysz z masą tylko po stronie ECU, a od strony czujnika zostawiasz go niepodłączony.",
        "Sterownik sondy szerokopasmowej: +12V z przekaźnika głównego (10 A, 1 mm²), masa mocy do bloku, wyjście 0–5 V na wejście AN, a masa analogowa do S-GND.",
        "Rozdzielenie 5V REF i S-GND na kilka czujników (splice) rób blisko ECU."
      )
    ),
    Group(
      id = "etb", number = "5", navLabel = "ETB i wyjścia",
      title = "Przepustnica elektroniczna, pedał gazu, wyjścia",
      intro = "Przepustnica i pedał mają po dwa niezależne tory. Sterownik porównuje je i przy rozbieżności przechodzi w tryb awaryjny, dlatego żadnego toru nie wolno pominąć.",
      kind = Kind.DIAGRAM, diagram = { WiringDiagrams.throttle },
      notes = listOf(
        "ETB podłączaj tylko do ECU z wbudowanym mostkiem H i obsługą bezpieczeństwa DBW (dwa tory TPS i APP) albo przez dedykowany moduł DBW.",
        "Przed pierwszym uruchomieniem zrób kalibrację min/max obu torów i sprawdź, czy przepustnica zamyka się po zdjęciu nogi z gazu.",
        "Wentylator: przekaźnik z wyjścia ECU, a przy dwóch wentylatorach osobny przekaźnik i bezpiecznik dla każdego."
      )
    ),
    Group(
      id = "przekroje", number = null, navLabel = "Przekroje",
      title = "Zalecane przekroje przewodów i bezpieczniki",
      intro = "Wartości dla przewodu miedzianego FLRY/TXL na długościach typowych dla komory silnika. Przy dłuższych odcinkach weź jeden rozmiar wyżej.",
      kind = Kind.TABLE
    ),
    Group(
      id = "zasady", number = null, navLabel = "Zasady",
      title = "Zasady, które oszczędzą Ci szukania usterek",
      intro = "",
      kind = Kind.RULES
    )
  )

  data class WireRow(val circuit: String, val gauge: String, val fuse: String, val notes: String)

  val wireTable = listOf(
    WireRow("Akumulator → rozrusznik (do ~2 m)", "35 mm²", "—", "25 mm² wystarczy przy bardzo krótkim przewodzie i małym silniku"),
    WireRow("Akumulator w bagażniku → rozrusznik", "50 mm²", "MEGA 250–300 A", "Bezpiecznik przy akumulatorze i wyłącznik główny"),
    WireRow("Masy: akumulator–nadwozie, silnik–nadwozie", "25–35 mm²", "—", "Ten sam przekrój co przewód rozrusznika"),
    WireRow("Alternator B+", "10–16 mm²", "MIDI 100–150 A", "10 mm² do ~90 A, 16 mm² do ~150 A"),
    WireRow("Szyna +30 / skrzynka bezpieczników", "6–10 mm²", "MAXI 60–80 A", "Bezpiecznik zaraz przy akumulatorze"),
    WireRow("Przekaźnik główny (30 → 87)", "4 mm²", "40 A", "Zasila ECU, wtryski, cewki, ETB, sondę"),
    WireRow("Stacyjka – zasilanie", "2,5 mm²", "15–20 A", ""),
    WireRow("Przekaźnik rozrusznika → zacisk 50", "2,5 mm²", "30 A", "Cewka elektromagnesu pobiera 10–30 A"),
    WireRow("Cewki przekaźników (85/86), sterowanie, IGN", "0,5 mm²", "5 A", ""),
    WireRow("Zasilanie ECU", "1–1,5 mm²", "10 A", "Według instrukcji ECU"),
    WireRow("Masy mocy ECU", "1,5 mm²", "—", "Każda osobno do bloku lub głowicy"),
    WireRow("Szyna zasilania wtrysków", "1,5 mm²", "15 A", "Do pojedynczego wtrysku 0,75 mm²"),
    WireRow("Sygnał INJ (ECU → wtrysk)", "0,75 mm²", "—", ""),
    WireRow("Szyna zasilania cewek", "2,5 mm²", "20–25 A", "Do pojedynczej cewki 1 mm²"),
    WireRow("Masa mocy cewek", "1 mm² / 2,5 mm²", "—", "1 mm² do cewki, 2,5 mm² zbiorczo do głowicy"),
    WireRow("Sygnał IGN (ECU → cewka)", "0,5 mm²", "—", "Z dala od przewodów WN"),
    WireRow("Pompa paliwa", "2,5–4 mm²", "20–30 A", "4 mm² przy dwóch pompach lub E85"),
    WireRow("Wentylator chłodnicy", "4 mm²", "30–40 A", "Każdy wentylator ma osobny przekaźnik"),
    WireRow("Silnik przepustnicy ETB", "1–1,5 mm²", "15 A", "Para skręcona, bez przedłużania wiązki"),
    WireRow("Grzałka sondy szerokopasmowej", "1 mm²", "10 A", "Masa grzałki do bloku"),
    WireRow("Czujniki, 5V REF, S-GND", "0,35–0,5 mm²", "—", "TXL/GXL, splice blisko ECU"),
    WireRow("CKP, CMP (VR), czujnik stuku", "2×0,5 mm² ekran.", "—", "Ekran do masy tylko po stronie ECU")
  )

  val rules = listOf(
    "Bezpiecznik dobierasz do przewodu, a nie do odbiornika, i montujesz go jak najbliżej źródła zasilania.",
    "Masy mocy (ECU, cewki, wtryski, sonda) prowadź do bloku lub głowicy. Masa czujników (S-GND) idzie tylko do ECU.",
    "Zachowaj spadek napięcia poniżej 3% w obwodach mocy. Przy pompie i wentylatorze sprawdź go multimetrem pod obciążeniem.",
    "Sygnały VR, stuku i sondy prowadź z dala od przewodów cewek i świec. Krzyżuj je pod kątem prostym.",
    "W komorze silnika stosuj przewody o odporności co najmniej 125°C (TXL/GXL, silikon przy wydechu) i oplot albo DR-25.",
    "Złącza zaciskaj właściwą praską i zabezpiecz koszulką termokurczliwą z klejem. Nie lutuj przewodów narażonych na drgania bez odciążenia.",
    "Przed pierwszym włączeniem zrób test omomierzem każdego obwodu: zwarcia do masy, ciągłość i pinout zgodny z dokumentacją.",
    "Oznacz każdy przewód na obu końcach numerem pinu ECU."
  )

  const val DISCLAIMER = "To schematy ogólne. Nazwy pinów, liczba wejść i wyjść oraz sposób sterowania przekaźnikiem głównym różnią się " +
    "między sterownikami (Speeduino, ECUMaster EMU, Link, Haltech, MaxxECU i inne). Przed podłączeniem sprawdź pinout i instrukcję " +
    "swojego ECU oraz dane katalogowe czujników."
}
