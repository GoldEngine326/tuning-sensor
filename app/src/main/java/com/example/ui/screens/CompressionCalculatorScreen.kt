package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BorderStroke
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TunerAmber
import com.example.ui.theme.TunerCyan
import com.example.ui.theme.TuningRed
import com.example.ui.components.CrSketch
import com.example.util.CompressionCalculator
import java.util.Locale
import kotlin.math.abs

private enum class CrMode { FROM_CURRENT, FULL }
private enum class PistonShape(val label: String, val sign: Double) {
  DISH("Wgłębienie", 1.0), FLAT("Płaski", 0.0), DOME("Kopuła", -1.0)
}

/**
 * Ekran kalkulatora stopnia sprężania.
 *  - Tryb „Aktualny → docelowy CR”: nie wymaga znajomości komory, liczy potrzebną zmianę.
 *  - Tryb „Pełne obliczenie”: CR ze wszystkich objętości (głowica, uszczelka, deck, tłok).
 * Opcjonalnie: dynamiczny CR (zamknięcie dolotu + korbowód) i efektywny CR przy doładowaniu.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompressionCalculatorScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  var mode by rememberSaveable { mutableStateOf(CrMode.FROM_CURRENT) }

  // Wspólne
  var boreIn by rememberSaveable { mutableStateOf("") }
  var strokeIn by rememberSaveable { mutableStateOf("") }
  var cylindersIn by rememberSaveable { mutableStateOf("4") }

  // Tryb aktualny → docelowy
  var currentCrIn by rememberSaveable { mutableStateOf("") }
  var targetCrIn by rememberSaveable { mutableStateOf("") }
  var gasketBoreAIn by rememberSaveable { mutableStateOf("") }
  var currentGasketIn by rememberSaveable { mutableStateOf("") }

  // Tryb pełny
  var chamberIn by rememberSaveable { mutableStateOf("") }
  var gasketBoreIn by rememberSaveable { mutableStateOf("") }
  var gasketThickIn by rememberSaveable { mutableStateOf("") }
  var deckIn by rememberSaveable { mutableStateOf("0") }
  var pistonShape by rememberSaveable { mutableStateOf(PistonShape.DISH) }
  var pistonVolIn by rememberSaveable { mutableStateOf("") }

  // Opcjonalne: dynamiczny CR i doładowanie
  var showDynamic by rememberSaveable { mutableStateOf(false) }
  var ivcFromCamCard by rememberSaveable { mutableStateOf(false) }
  var ivcIn by rememberSaveable { mutableStateOf("") }
  var durationIn by rememberSaveable { mutableStateOf("") }
  var iclIn by rememberSaveable { mutableStateOf("") }
  var rodIn by rememberSaveable { mutableStateOf("") }
  var boostIn by rememberSaveable { mutableStateOf("") }

  val bore = boreIn.num()?.takeIf { it > 0 }
  val stroke = strokeIn.num()?.takeIf { it > 0 }
  val cylinders = cylindersIn.num()?.toInt()?.takeIf { it in 1..16 }
  val swept = if (bore != null && stroke != null) CompressionCalculator.sweptVolumeCc(bore, stroke) else null

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = CarbonBlack,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface, titleContentColor = TextPrimary),
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć", tint = TextPrimary)
          }
        },
        title = {
          Column {
            Text("Kalkulator CR", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
            Text("Stopień sprężania silnika", fontSize = 11.sp, color = TextSecondary)
          }
        }
      )
    }
  ) { inner ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(inner)
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Wybór trybu
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ModeChip("Aktualny → docelowy CR", mode == CrMode.FROM_CURRENT, "cr_mode_current") { mode = CrMode.FROM_CURRENT }
        ModeChip("Pełne obliczenie", mode == CrMode.FULL, "cr_mode_full") { mode = CrMode.FULL }
      }

      Section("Silnik") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(boreIn, { boreIn = it }, "Średnica cylindra", "mm", Modifier.weight(1f).testTag("cr_bore"))
          NumField(strokeIn, { strokeIn = it }, "Skok", "mm", Modifier.weight(1f).testTag("cr_stroke"))
        }
        NumField(cylindersIn, { cylindersIn = it }, "Liczba cylindrów", "szt.", Modifier.fillMaxWidth(), decimal = false)
        if (swept != null) {
          ResultRow("Pojemność jednego cylindra", "${f1(swept)} cm³")
          if (cylinders != null) ResultRow("Pojemność silnika", "${f0(swept * cylinders)} cm³")
        }
      }

      // Komora sprężania wynikająca z bieżącego trybu (do dynamicznego CR i doładowania)
      var clearanceNow: Double? = null
      var clearanceAfter: Double? = null
      var staticNow: Double? = null
      var staticAfter: Double? = null

      when (mode) {
        CrMode.FROM_CURRENT -> {
          Section("Stopień sprężania") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              NumField(currentCrIn, { currentCrIn = it }, "Aktualny CR", ":1", Modifier.weight(1f).testTag("cr_current"))
              NumField(targetCrIn, { targetCrIn = it }, "Docelowy CR", ":1", Modifier.weight(1f).testTag("cr_target"))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              NumField(gasketBoreAIn, { gasketBoreAIn = it }, "Otwór uszczelki", "mm", Modifier.weight(1f))
              NumField(currentGasketIn, { currentGasketIn = it }, "Obecna uszczelka", "mm", Modifier.weight(1f))
            }
            Hint("Nie musisz znać objętości komory. Otwór uszczelki: puste = średnica cylindra. Grubość obecnej uszczelki (po ściśnięciu) jest opcjonalna, pozwala policzyć nową grubość.")
          }

          val cur = currentCrIn.num()?.takeIf { it > 1 }
          val tgt = targetCrIn.num()?.takeIf { it > 1 }
          if (bore != null && stroke != null && cur != null) {
            val gBore = gasketBoreAIn.num()?.takeIf { it > 0 } ?: bore
            val tgtOrCur = tgt ?: cur
            val change = CompressionCalculator.targetChange(bore, stroke, cur, tgtOrCur, gBore)
            clearanceNow = change.currentClearanceCc
            staticNow = cur
            if (tgt != null) {
              clearanceAfter = change.targetClearanceCc
              staticAfter = tgt
            }

            Section("Wynik") {
              ResultRow("Obecna komora sprężania", "${f2(change.currentClearanceCc)} cm³")
              if (tgt != null) {
                ResultRow("Potrzebna komora", "${f2(change.targetClearanceCc)} cm³")
                val dv = change.deltaVolumeCc
                if (abs(dv) < 0.005) {
                  Hint("Docelowy CR jest taki sam jak aktualny.")
                } else {
                  val add = dv > 0
                  ResultRow(
                    if (add) "Komorę trzeba powiększyć o" else "Komorę trzeba zmniejszyć o",
                    "${f2(abs(dv))} cm³",
                    highlight = true
                  )
                  val curGasket = currentGasketIn.num()?.takeIf { it > 0 }
                  val stackMm = abs(change.gasketDeltaMm)
                  val millMm = abs(change.deckDeltaMm)
                  if (add) {
                    // Obniżenie CR: dodatkowa uszczelka + płyta dekompresyjna
                    OptionCard(
                      title = "Dodatkowa uszczelka z płytą dekompresyjną",
                      value = "Wysokość zestawu do dodania: ${f2(stackMm)} mm"
                    ) {
                      Text(
                        "To łączna grubość płyty i dodatkowej uszczelki (po ściśnięciu), którą wkładasz oprócz obecnej uszczelki. Komora sprężania rośnie i CR spada do docelowego.",
                        fontSize = 12.sp,
                        color = TextSecondary
                      )
                      if (curGasket != null) {
                        Text(
                          "Razem między blokiem a głowicą: ${f2(curGasket)} + ${f2(stackMm)} = ${f2(curGasket + stackMm)} mm",
                          fontSize = 12.sp,
                          color = TextPrimary
                        )
                      }
                      Spacer(Modifier.height(4.dp))
                      CrSketch(addPlate = true, dimensionLabel = "+${f2(stackMm)} mm")
                    }
                    OptionCard(
                      title = "Albo: tłok z większym wgłębieniem",
                      value = "o ${f2(abs(dv))} cm³"
                    ) {}
                  } else {
                    // Podniesienie CR: cieńsza uszczelka albo planowanie
                    OptionCard(
                      title = "Cieńsza uszczelka lub planowanie",
                      value = "Cieńsza uszczelka o ${f2(stackMm)} mm\nlub planowanie bloku o ${f2(millMm)} mm"
                    ) {
                      if (curGasket != null) {
                        val newG = curGasket - stackMm
                        if (newG < MIN_GASKET_MM) {
                          Warn("Sama cieńsza uszczelka nie wystarczy: wyszłoby ${f2(newG)} mm. Zostaw obecną uszczelkę i zaplanuj blok albo połącz oba sposoby.")
                        } else {
                          Text("Nowa uszczelka: ${f2(newG)} mm zamiast ${f2(curGasket)} mm (po ściśnięciu)", fontSize = 12.sp, color = TextPrimary)
                        }
                      }
                      Spacer(Modifier.height(4.dp))
                      CrSketch(addPlate = false, dimensionLabel = "−${f2(millMm)} mm")
                      Hint("Planowanie głowicy zbiera mniej objętości na każdy milimetr niż planowanie bloku, bo komora jest mniejsza od cylindra. Dla głowicy wymiar będzie większy, traktuj go orientacyjnie.")
                    }
                    OptionCard(
                      title = "Albo: tłok z mniejszym wgłębieniem lub kopułą",
                      value = "o ${f2(abs(dv))} cm³"
                    ) {}
                  }
                }
              } else {
                Hint("Wpisz docelowy CR, żeby zobaczyć, co trzeba zmienić.")
              }
            }
          } else {
            Hint("Wpisz średnicę, skok i aktualny CR.")
          }
        }

        CrMode.FULL -> {
          Section("Komora sprężania") {
            NumField(chamberIn, { chamberIn = it }, "Objętość komory w głowicy", "cm³", Modifier.fillMaxWidth().testTag("cr_chamber"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              NumField(gasketBoreIn, { gasketBoreIn = it }, "Otwór uszczelki", "mm", Modifier.weight(1f))
              NumField(gasketThickIn, { gasketThickIn = it }, "Grubość uszczelki", "mm", Modifier.weight(1f).testTag("cr_gasket"))
            }
            NumField(deckIn, { deckIn = it }, "Deck: tłok poniżej bloku (+) / wystaje (−)", "mm", Modifier.fillMaxWidth(), signed = true)
            Text("Denko tłoka", fontSize = 12.sp, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              PistonShape.entries.forEach { s ->
                ModeChip(s.label, pistonShape == s, "cr_piston_${s.name.lowercase()}") { pistonShape = s }
              }
            }
            if (pistonShape != PistonShape.FLAT) {
              NumField(
                pistonVolIn, { pistonVolIn = it },
                if (pistonShape == PistonShape.DISH) "Objętość wgłębienia + kieszeni" else "Objętość kopuły (po odjęciu kieszeni)",
                "cm³", Modifier.fillMaxWidth()
              )
            }
            Hint("Otwór uszczelki: puste = średnica cylindra. Grubość uszczelki bierz po ściśnięciu (z karty producenta).")
          }

          val chamber = chamberIn.num()?.takeIf { it > 0 }
          val gThick = gasketThickIn.num()?.takeIf { it >= 0 }
          val deck = deckIn.num() ?: 0.0
          val pistonVol = if (pistonShape == PistonShape.FLAT) 0.0 else (pistonVolIn.num()?.let { abs(it) } ?: 0.0)
          if (bore != null && swept != null && chamber != null && gThick != null) {
            val gBore = gasketBoreIn.num()?.takeIf { it > 0 } ?: bore
            val vc = CompressionCalculator.clearance(bore, chamber, gBore, gThick, deck, pistonShape.sign * pistonVol)
            val cr = if (vc.totalCc > 0) CompressionCalculator.compressionRatio(swept, vc.totalCc) else null
            if (cr != null) {
              clearanceNow = vc.totalCc
              staticNow = cr
            }
            Section("Wynik") {
              if (cr == null) {
                Warn("Komora sprężania wychodzi ujemna. Sprawdź znaki: kopuła i tłok wystający z bloku odejmują objętość.")
              } else {
                BigResult("Statyczny CR", "${f2(cr)} : 1")
                ResultRow("Głowica", "${f2(vc.chamberCc)} cm³")
                ResultRow("Uszczelka", "${f2(vc.gasketCc)} cm³")
                ResultRow("Deck", "${signed(vc.deckCc)} cm³")
                ResultRow("Tłok", "${signed(vc.pistonCc)} cm³")
                ResultRow("Komora sprężania razem", "${f2(vc.totalCc)} cm³", highlight = true)
              }
            }
          } else {
            Hint("Wpisz średnicę, skok, objętość komory w głowicy i grubość uszczelki.")
          }
        }
      }

      // Dynamiczny CR i doładowanie (opcjonalnie)
      Section("Dynamiczny CR i doładowanie (opcjonalnie)") {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Pokaż", fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
          Switch(
            checked = showDynamic,
            onCheckedChange = { showDynamic = it },
            modifier = Modifier.testTag("cr_dynamic_switch"),
            colors = SwitchDefaults.colors(checkedTrackColor = TunerCyan)
          )
        }
        if (showDynamic) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip("Kąt zamknięcia dolotu", !ivcFromCamCard, "cr_ivc_direct") { ivcFromCamCard = false }
            ModeChip("Z karty wałka", ivcFromCamCard, "cr_ivc_cam") { ivcFromCamCard = true }
          }
          if (ivcFromCamCard) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              NumField(durationIn, { durationIn = it }, "Czas otwarcia dolotu", "°", Modifier.weight(1f))
              NumField(iclIn, { iclIn = it }, "Oś krzywki (ICL)", "°", Modifier.weight(1f))
            }
          } else {
            NumField(ivcIn, { ivcIn = it }, "Zamknięcie dolotu po DMP (IVC)", "°", Modifier.fillMaxWidth(), signed = true)
          }
          NumField(rodIn, { rodIn = it }, "Długość korbowodu (między osiami)", "mm", Modifier.fillMaxWidth())
          NumField(boostIn, { boostIn = it }, "Nadciśnienie doładowania", "bar", Modifier.fillMaxWidth())
          Hint("IVC zależy od tego, przy jakim wzniosie go zmierzono. Najlepiej wpisz wartość „advertised” (0,15 mm) albo wartość przy 1,27 mm (0,050\") powiększoną o ok. 15°.")

          val ivc = if (ivcFromCamCard) {
            val d = durationIn.num()
            val icl = iclIn.num()
            if (d != null && icl != null) CompressionCalculator.ivcFromDuration(d, icl) else null
          } else ivcIn.num()
          val rod = rodIn.num()
          val boost = boostIn.num()?.takeIf { it > 0 }

          if (ivcFromCamCard && ivc != null) ResultRow("Zamknięcie dolotu wychodzi", "${f1(ivc)}° po DMP")

          val vcs = listOfNotNull(
            clearanceNow?.let { Triple(if (clearanceAfter != null) "obecnie" else null, it, staticNow) },
            clearanceAfter?.let { Triple("po zmianie", it, staticAfter) }
          )
          if (vcs.isEmpty()) {
            Hint("Najpierw uzupełnij dane powyżej, żeby była znana komora sprężania.")
          } else {
            vcs.forEach { (label, vc, staticCr) ->
              val suffix = label?.let { " ($it)" } ?: ""
              if (bore != null && stroke != null && ivc != null && rod != null) {
                if (rod <= stroke / 2 || ivc < -30 || ivc > 120) {
                  Warn("Sprawdź korbowód i kąt zamknięcia dolotu, wartości są poza sensownym zakresem.")
                } else {
                  val dyn = CompressionCalculator.dynamicRatio(bore, stroke, rod, ivc, vc)
                  BigResult("Dynamiczny CR$suffix", "${f2(dyn.dynamicRatio)} : 1")
                  ResultRow("Efektywny skok$suffix", "${f2(dyn.effectiveStrokeMm)} mm")
                }
              }
              if (boost != null && staticCr != null) {
                ResultRow("Efektywny CR przy ${f2(boost)} bar$suffix", "${f1(CompressionCalculator.boostedRatio(staticCr, boost))} : 1")
              }
            }
            if (boost != null) Hint("Efektywny CR przy doładowaniu to uproszczony wskaźnik do porównywania zestawów, nie wartość fizyczna.")
          }
        }
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}

private const val MIN_GASKET_MM = 0.3

// ---------- Elementy pomocnicze ----------

private fun String.num(): Double? = replace(",", ".").trim().toDoubleOrNull()
private fun f0(v: Double) = String.format(Locale.US, "%.0f", v)
private fun f1(v: Double) = String.format(Locale.US, "%.1f", v)
private fun f2(v: Double) = String.format(Locale.US, "%.2f", v)
private fun signed(v: Double) = if (v > 0) "+${f2(v)}" else f2(v)

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(DarkSurfaceElevated)
      .border(1.dp, BorderStroke, RoundedCornerShape(14.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Text(
      title.uppercase(),
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = TunerAmber,
      letterSpacing = 0.5.sp
    )
    content()
  }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, fontSize = 12.sp) },
    modifier = Modifier.testTag(tag),
    colors = FilterChipDefaults.filterChipColors(
      containerColor = DarkSurfaceVariant,
      labelColor = TextSecondary,
      selectedContainerColor = TuningRed,
      selectedLabelColor = Color.White
    )
  )
}

@Composable
private fun NumField(
  value: String,
  onChange: (String) -> Unit,
  label: String,
  unit: String,
  modifier: Modifier,
  decimal: Boolean = true,
  signed: Boolean = false
) {
  OutlinedTextField(
    value = value,
    onValueChange = { v ->
      val allowed = v.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) || (signed && it == '-') }
      onChange(allowed)
    },
    label = { Text(label, fontSize = 12.sp) },
    suffix = { Text(unit, color = TextMuted, fontSize = 12.sp) },
    singleLine = true,
    modifier = modifier,
    keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
    colors = OutlinedTextFieldDefaults.colors(
      focusedTextColor = TextPrimary,
      unfocusedTextColor = TextPrimary,
      focusedBorderColor = TunerCyan,
      unfocusedBorderColor = BorderStroke,
      cursorColor = TunerCyan,
      focusedContainerColor = DarkSurface,
      unfocusedContainerColor = DarkSurface,
      focusedLabelColor = TunerCyan,
      unfocusedLabelColor = TextSecondary
    )
  )
}

@Composable
private fun ResultRow(label: String, value: String, highlight: Boolean = false) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(label, fontSize = 13.sp, color = if (highlight) TextPrimary else TextSecondary, modifier = Modifier.weight(1f))
    Text(
      value,
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold,
      fontFamily = FontFamily.Monospace,
      color = if (highlight) TunerAmber else TextPrimary
    )
  }
}

@Composable
private fun BigResult(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, modifier = Modifier.weight(1f))
    Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, color = StatusGreen)
  }
}

@Composable
private fun OptionCard(title: String, value: String, extra: @Composable () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(DarkSurface)
      .border(1.dp, TunerCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
      .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    Text(title, fontSize = 12.sp, color = TextSecondary)
    Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TunerCyan)
    extra()
  }
}

@Composable
private fun Hint(text: String) {
  Row(verticalAlignment = Alignment.Top) {
    Icon(Icons.Default.Info, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp).padding(top = 2.dp))
    Spacer(Modifier.width(6.dp))
    Text(text, fontSize = 11.5.sp, color = TextMuted)
  }
}

@Composable
private fun Warn(text: String) {
  Row(verticalAlignment = Alignment.Top) {
    Icon(Icons.Default.Warning, contentDescription = null, tint = TuningRed, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(6.dp))
    Text(text, fontSize = 12.sp, color = TuningRed)
  }
}
