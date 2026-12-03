package com.example.ui.schematics

/**
 * Pięć schematów instalacji silnika pod sterownik standalone.
 * Współrzędne i elementy przeniesione 1:1 z oryginalnych schematów SVG.
 */
object WiringDiagrams {

  /** 1. Akumulator, rozrusznik, alternator, stacyjka. */
  val power: Schematic by lazy {
    schematic(820, 500) {
      W("w30 th", 180 to 60, 620 to 60); W("w30 md", 260 to 60, 260 to 430, 689 to 430)
      R(54, 40, 18, 14, "cn", 2); R(148, 40, 18, 14, "cn", 2); R(40, 50, 140, 80, "bx", 6); P("M40 68H180", "ln")
      L(63, 90, "−", "t", "middle"); L(157, 90, "+", "t", "middle"); L(110, 106, "AKUMULATOR", "t", "middle"); L(110, 122, "12 V", "sm", "middle")
      L(440, 50, "35 mm² (25 przy krótkim)", "ga", "middle"); D(260, 60)
      R(690, 46, 104, 92, "mt", 16); P("M714 50V134M736 50V134M758 50V134", "ln"); C(803, 92, 8, "teeth"); C(803, 92, 6, "mt")
      R(620, 38, 84, 84, "bx", 14); P("M690 44V116", "ln"); L(628, 64, "30", "sm"); L(628, 114, "50", "sm"); L(705, 160, "ROZRUSZNIK", "t", "middle")
      W("w30", 260 to 110, 400 to 110); D(260, 110); F(330, 110, "30A"); L(330, 132, "2,5 mm²", "ga", "middle")
      R(400, 90, 140, 60, "bx", 4); RI(449, 106); L(470, 82, "PRZEKAŹNIK ROZRUSZNIKA", "sm", "middle")
      L(405, 105, "30", "sm"); L(535, 105, "87", "sm", "end"); L(440, 146, "86", "sm", "middle"); L(535, 141, "85", "sm", "end")
      W("w15", 540 to 110, 620 to 110); L(580, 126, "2,5 mm²", "ga", "middle")
      W("w15", 440 to 150, 440 to 230); L(447, 195, "0,5 mm²", "ga")
      W("wg", 540 to 135, 580 to 135, 580 to 170); S(580, 170); W("wg", 580 to 194, 580 to 206); G(580, 206); L(598, 186, "sprzęgło / P-N", "sm")
      W("w30", 260 to 250, 400 to 250); D(260, 250); F(330, 250, "15A"); L(330, 272, "2,5 mm²", "ga", "middle")
      R(400, 230, 140, 80, "bx", 4); C(470, 280, 20, "mt"); C(470, 280, 12, "bx"); R(466, 270, 8, 20, "cn", 2)
      L(405, 246, "30", "sm"); L(448, 246, "50 START", "sm"); L(535, 298, "15 ON", "sm", "end"); L(470, 326, "STACYJKA", "t", "middle")
      W("w15", 540 to 280, 620 to 280); L(626, 284, "+15 ON → schemat 2", "t"); L(626, 300, "przekaźnik gł., IGN w ECU", "sm")
      W("w30", 260 to 370, 400 to 370); D(260, 370); F(330, 370, "60A"); L(330, 392, "6–10 mm²", "ga", "middle")
      B(400, 345, 200, 50, "SZYNA +30", "→ bezpieczniki, schemat 2")
      F(330, 430, "125A"); L(470, 446, "10–16 mm²", "ga", "middle")
      C(772, 435, 15, "bx"); C(772, 435, 5, "cn"); C(722, 435, 33, "mt"); C(722, 435, 21, "ln")
      P("M722 402v9M722 459v9M689 435h9M746 435h9M699 412l6 6M745 412l-6 6M699 458l6-6M745 458l-6-6", "ln"); C(689, 430, 3.5f, "dt")
      L(640, 423, "B+", "sm"); L(722, 488, "ALTERNATOR", "t", "middle")
      W("wg th", 110 to 130, 110 to 206); G(110, 206); L(118, 172, "25–35 mm²", "ga"); L(128, 224, "nadwozie", "sm")
      P("M40 300H190V334L176 350H54L40 334Z", "mt"); P("M40 312H190", "ln"); L(115, 336, "BLOK SILNIKA", "t", "middle")
      W("wg th", 115 to 350, 115 to 400); G(115, 400); L(124, 380, "25–35 mm²", "ga"); L(134, 418, "nadwozie", "sm")
      L(40, 456, "Masy mocy ECU, cewek, wtrysków → blok / głowica", "sm")
      L(40, 474, "Rozrusznik ma masę przez blok — linka silnik–nadwozie jest obowiązkowa", "sm")
    }
  }

  /** 2. Przekaźnik główny, bezpieczniki, pompa paliwa. */
  val relays: Schematic by lazy {
    val rows = listOf(
      listOf("80", "10A", "1–1,5 mm²", "ECU +12V", "zasilanie sterownika"),
      listOf("140", "15A", "1,5 mm²", "Wtryskiwacze", "szyna +12V → schemat 3"),
      listOf("200", "20A", "2,5 mm²", "Cewki zapłonowe", "szyna +12V → schemat 3"),
      listOf("260", "15A", "1,5 mm²", "ETB / moduł DBW", "→ schemat 5"),
      listOf("320", "10A", "1 mm²", "Sonda szerokopasm.", "sterownik lambdy"),
      listOf("380", "10A", "1 mm²", "VVT, N75, zawór idle", "oraz CMP Hall 12V")
    )
    schematic(820, 650) {
      L(40, 84, "+30", "t"); W("w30 md", 75 to 80, 220 to 80); F(150, 80, "40A"); L(150, 102, "4 mm²", "ga", "middle")
      W("w15 md", 370 to 80, 440 to 80, 440 to 380); W("w15", 440 to 380, 440 to 470, 260 to 470, 260 to 500)
      R(220, 50, 150, 90, "bx", 4); RI(274, 70); L(295, 38, "PRZEKAŹNIK GŁÓWNY", "t", "middle")
      L(226, 84, "30", "sm"); L(364, 84, "87", "sm", "end"); L(260, 134, "86", "sm", "middle"); L(330, 134, "85", "sm", "middle")
      for (r in rows) {
        val y = r[0].toInt()
        W("w15", 440 to y, 600 to y); D(440, y); F(490, y, r[1]); L(552, y - 7, r[2], "ga", "middle"); L(608, y + 4, r[3], "t"); L(608, y + 20, r[4], "sm")
      }
      L(350, 463, "0,5 mm²", "ga", "middle")
      L(40, 204, "+15 ON", "t"); W("w15", 95 to 200, 260 to 200, 260 to 140); D(200, 200); W("w15", 200 to 200, 200 to 280, 180 to 280)
      ECU(40, 250, 140, 330, "right"); FV(200, 240, "5A"); L(100, 420, "ECU", "t", "middle"); L(100, 436, "sterownik", "sm", "middle")
      L(166, 284, "IGN", "sm", "end"); L(166, 334, "MAIN RLY", "sm", "end"); L(166, 544, "FUEL PUMP", "sm", "end")
      W("wo", 180 to 330, 330 to 330, 330 to 140); L(255, 323, "0,5 mm²", "ga", "middle"); L(190, 354, "lub do masy, gdy ECU nie steruje", "sm")
      W("wo", 180 to 540, 220 to 540)
      R(220, 500, 150, 80, "bx", 4); RI(274, 524); L(376, 568, "przekaźnik pompy", "sm")
      L(226, 544, "85", "sm"); L(364, 544, "87", "sm", "end"); L(260, 516, "86", "sm", "middle"); L(300, 574, "30", "sm", "middle")
      L(40, 624, "+30", "t"); W("w30", 75 to 620, 300 to 620, 300 to 580); F(160, 620, "20A"); L(240, 612, "2,5–4 mm²", "ga", "middle")
      W("w15 md", 370 to 540, 528 to 540); L(445, 531, "2,5–4 mm²", "ga", "middle")
      R(636, 532, 22, 16, "bx", 3); R(526, 514, 114, 52, "mt", 22); P("M550 516V564M616 516V564", "ln"); C(534, 540, 3.5f, "dt")
      L(583, 545, "POMPA", "t", "middle"); L(662, 528, "wyjście", "sm")
      W("wg md", 595 to 566, 595 to 600); G(595, 600); L(612, 598, "masa 2,5–4 mm²", "sm")
    }
  }

  /** 3. Wtryskiwacze i cewki zapłonowe. */
  val injectorsCoils: Schematic by lazy {
    val xs = listOf(220, 370, 520, 670)
    schematic(820, 555) {
      L(40, 28, "Wtryskiwacze wysokoimpedancyjne (12–16 Ω)", "t")
      L(40, 58, "+12V z przekaźnika gł. · F15A · 1,5 mm²", "sm")
      W("w15 md", 40 to 70, 690 to 70)
      ECU(150, 200, 620, 40, "top")
      xs.forEachIndexed { i, x ->
        W("w15", x to 70, x to 96); D(x, 70); W("wo", x + 16 to 106, x + 34 to 106, x + 34 to 200)
        R(x - 11, 114, 22, 30, "mt", 2); R(x - 13, 118, 26, 4, "cn", 1); R(x - 13, 136, 26, 4, "cn", 1)
        P("M${x - 8} 144H${x + 8}L${x + 4} 160H${x - 4}Z", "mt")
        P("M$x 163l-8 14M$x 163v16M$x 163l8 14", "sh"); R(x - 16, 96, 32, 18, "cn", 3)
        L(x - 20, 134, "WTRYSK ${i + 1}", "sm", "end"); L(x + 40, 178, "0,75 mm²", "ga"); L(x + 34, 225, "INJ${i + 1}", "t", "middle")
      }
      L(150, 258, "ECU – wyjścia low-side (zwierają do masy). Wtrysk n = cylinder n, kolejność wg firing order w konfiguracji.", "sm")
      L(40, 300, "Cewki COP z wbudowanym modułem zapłonowym (3–4 pin)", "t")
      L(40, 330, "+12V z przekaźnika gł. · F20A · 2,5 mm²", "sm")
      W("w15 md", 40 to 342, 690 to 342)
      ECU(150, 480, 620, 36, "top")
      xs.forEachIndexed { i, x ->
        W("w15", x to 342, x to 370); D(x, 342); W("wo", x + 36 to 380, x + 70 to 380, x + 70 to 480)
        W("wg", x + 36 to 392, x + 48 to 392, x + 48 to 436); G(x + 48, 436)
        R(x - 8, 396, 16, 48, "mt", 2); R(x - 10, 442, 20, 16, "cn", 4); R(x + 20, 374, 16, 24, "cn", 3); R(x - 22, 368, 44, 30, "bx", 5)
        P("M${x - 22} 380H${x + 22}", "ln")
        L(x - 16, 428, "CEWKA ${i + 1}", "sm", "end"); L(x + 76, 466, "0,5 mm²", "ga"); L(x + 70, 503, "IGN${i + 1}", "t", "middle")
      }
      L(40, 542, "Masa mocy cewek: 1 mm² do każdej cewki, zbiorczo 2,5 mm² do głowicy — nigdy do masy czujników", "sm")
    }
  }

  /** 4. Czujniki. */
  val sensors: Schematic by lazy {
    schematic(840, 660) {
      fun th(y: Int, name: String, sub: String) {
        W("ws", 296 to y + 18, 640 to y + 18); W("wsg", 296 to y + 34, 322 to y + 34); FLR(322, y + 34, "S-GND", "wsg"); L(470, y + 11, "0,5 mm²", "ga", "middle")
        R(170, y + 19, 14, 12, "mt", 5); R(180, y + 16, 42, 18, "mt", 1)
        P("M188 ${y + 16}l-4 18M196 ${y + 16}l-4 18M204 ${y + 16}l-4 18M212 ${y + 16}l-4 18M220 ${y + 16}l-4 18", "ln")
        R(220, y + 7, 28, 36, "mt", 2); P("M229 ${y + 7}v36M239 ${y + 7}v36", "ln"); R(248, y + 9, 48, 32, "cn", 4)
        L(272, y + 29, name, "fi", "middle"); L(233, y + 63, sub, "sm", "middle")
      }
      ECU(640, 30, 170, 610, "left"); L(735, 56, "ECU", "t", "middle")
      W("w5", 600 to 74, 640 to 74); FL(600, 74, "5V REF", "w5"); L(656, 78, "5V REF", "sm")
      W("wsg", 600 to 100, 640 to 100); FL(600, 100, "S-GND", "wsg"); L(656, 104, "SENS GND", "sm")
      W("w5", 296 to 136, 330 to 136); FLR(330, 136, "5V REF", "w5"); W("ws", 296 to 155, 640 to 155); W("wsg", 296 to 174, 330 to 174); FLR(330, 174, "S-GND", "wsg")
      L(656, 159, "AN1 (MAP)", "sm"); L(470, 148, "0,5 mm²", "ga", "middle")
      R(158, 149, 24, 12, "mt", 2); R(180, 126, 82, 58, "bx", 8); C(198, 140, 4, "sw"); L(226, 160, "MAP", "t", "middle"); R(260, 128, 36, 54, "cn", 4)
      L(228, 204, "ciśnienie dolotu", "sm", "middle")
      th(215, "CLT", "temp. cieczy"); L(656, 237, "CLT", "sm")
      th(290, "IAT", "temp. powietrza"); L(656, 312, "IAT", "sm")
      C(118, 405, 36, "teeth"); C(118, 405, 30, "mt"); C(118, 405, 8, "bx")
      W("ws", 296 to 390, 640 to 390); W("ws", 296 to 420, 640 to 420); SH(318, 378, 300, 54); W("sh", 600 to 432, 600 to 452, 640 to 452)
      R(166, 393, 72, 24, "mt", 4); R(238, 382, 10, 46, "mt", 2); R(248, 384, 48, 42, "cn", 4); L(272, 409, "VR", "fi", "middle")
      L(656, 394, "CRANK +", "sm"); L(656, 424, "CRANK −", "sm"); L(656, 456, "EKRAN → S-GND", "sm")
      L(468, 371, "skrętka ekranowana 2×0,5 mm²", "ga", "middle"); L(233, 452, "CKP · wał korbowy", "sm", "middle")
      C(112, 515, 28, "ln"); P("M84 515A28 28 0 0 1 140 515Z", "cn")
      W("w15", 296 to 499, 322 to 499); FLR(322, 499, "+12V gł.", "w15"); W("ws", 296 to 515, 640 to 515); W("wsg", 296 to 531, 322 to 531); FLR(322, 531, "S-GND", "wsg")
      R(160, 507, 14, 16, "mt", 3); R(198, 482, 22, 16, "bx", 6); C(209, 489, 3, "sw"); R(172, 496, 76, 38, "bx", 5); L(210, 519, "HALL", "fx", "middle"); R(246, 494, 50, 42, "cn", 4)
      L(656, 519, "CAM", "sm"); L(470, 508, "0,5 mm² (ekran zalecany)", "ga", "middle"); L(209, 560, "CMP · wałek rozrządu", "sm", "middle")
      W("ws", 296 to 594, 640 to 594); W("wsg", 296 to 614, 640 to 614); SH(318, 583, 300, 42)
      C(210, 604, 22, "mt"); C(210, 604, 8, "sw"); R(232, 594, 22, 20, "mt", 2); R(254, 586, 42, 36, "cn", 4)
      L(656, 598, "KNOCK +", "sm"); L(656, 618, "KNOCK −", "sm"); L(468, 575, "ekranowany 2×0,5 mm²", "ga", "middle"); L(210, 644, "czujnik stuku", "sm", "middle")
    }
  }

  /** 5. Przepustnica elektroniczna, pedał gazu, wyjścia. */
  val throttle: Schematic by lazy {
    val ep = listOf(
      listOf("70", "M+", "wm md", "ETB M+"), listOf("100", "M−", "wm md", "ETB M−"), listOf("135", "5V", "w5", "5V REF"),
      listOf("160", "TPS1", "ws", "TPS1"), listOf("185", "TPS2", "ws", "TPS2"), listOf("210", "GND", "wsg", "SENS GND")
    )
    val ap = listOf(
      listOf("290", "5V A", "w5", "5V REF"), listOf("315", "APP1", "ws", "APP1"), listOf("340", "GND A", "wsg", "SENS GND"),
      listOf("370", "5V B", "w5", "5V REF 2"), listOf("395", "APP2", "ws", "APP2"), listOf("420", "GND B", "wsg", "SENS GND 2")
    )
    schematic(840, 630) {
      fun pin(p: List<String>) {
        val y = p[0].toInt()
        W(p[2], 250 to y, 620 to y); L(246, y + 4, p[1], "fi", "end"); L(636, y + 4, p[3], "sm")
      }
      ECU(620, 30, 190, 590, "left"); L(720, 54, "ECU / moduł DBW", "t", "middle")
      R(64, 58, 124, 124, "mt", 10); C(78, 72, 4, "sw"); C(174, 72, 4, "sw"); C(78, 168, 4, "sw"); C(174, 168, 4, "sw")
      C(126, 120, 46, "bore"); P("M96 150L156 90", "pl"); C(126, 120, 4, "dt")
      R(186, 78, 30, 84, "bx", 10); P("M196 82V158M206 82V158", "ln"); R(212, 60, 38, 164, "cn", 4)
      ep.forEach { pin(it) }; L(126, 204, "PRZEPUSTNICA ETB", "sm", "middle")
      L(435, 89, "1–1,5 mm², skręcone", "ga", "middle"); L(435, 152, "0,5 mm²", "ga", "middle")
      R(160, 282, 50, 52, "mt", 8); C(183, 308, 8, "sw"); P("M183 308L120 402", "arm")
      P("M90 392L140 404L132 434L82 422Z", "bx"); P("M94 402L134 412M91 412L131 422", "ln"); R(206, 280, 44, 150, "cn", 4)
      ap.forEach { pin(it) }; L(60, 460, "PEDAŁ GAZU (APP)", "sm"); L(435, 387, "0,5 mm²", "ga", "middle")
      W("wo", 620 to 500, 480 to 500); L(636, 504, "FAN", "sm"); L(550, 493, "0,5 mm²", "ga", "middle")
      W("w15", 410 to 470, 410 to 452); L(418, 456, "+12V gł. (0,5 mm²)", "sm")
      L(262, 494, "+30", "t", "end"); W("w30 md", 270 to 490, 340 to 490); F(305, 490, "30A")
      W("w15 md", 340 to 525, 210 to 525); L(295, 542, "4 mm²", "ga", "middle")
      R(340, 470, 140, 70, "bx", 4); RI(389, 496); L(410, 558, "PRZEKAŹNIK WENTYLATORA", "sm", "middle")
      L(474, 504, "85", "sm", "end"); L(410, 486, "86", "sm", "middle"); L(346, 494, "30", "sm"); L(346, 529, "87", "sm")
      R(150, 500, 60, 60, "bx", 8); C(180, 530, 26, "ln")
      listOf(20, 110, 200, 290).forEach { a -> E(180, 517, 6, 12, a, 180, 530, "mt") }; C(180, 530, 6, "cn")
      L(142, 534, "WENTYLATOR", "sm", "end")
      W("wg md", 180 to 560, 180 to 575); G(180, 575); L(196, 590, "4 mm²", "ga")
      W("wo", 620 to 585, 470 to 585); L(636, 589, "TACHO", "sm"); L(462, 589, "obrotomierz w zegarach", "sm", "end")
      W("wo", 620 to 608, 470 to 608); L(636, 612, "CEL", "sm"); L(462, 612, "kontrolka CHECK (żarówka/LED z +15)", "sm", "end")
    }
  }
}
