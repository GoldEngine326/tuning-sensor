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
import java.util.Locale
import com.example.ui.components.TurboMapChart
import com.example.util.TurboCalculator

/**
 * Kalkulator doboru turbiny: z danych silnika i doładowania (albo z mocy docelowej) liczy
 * przepływ powietrza i spręż w kilku punktach obrotów i rysuje je na siatce jak mapa
 * sprężarki. Celowo nie dopasowuje konkretnych turbin z bazy.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TurboSizingScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  var fromPower by rememberSaveable { mutableStateOf(false) }
  var dispIn by rememberSaveable { mutableStateOf("2.0") }
  var rpmIn by rememberSaveable { mutableStateOf("6500") }
  var boostIn by rememberSaveable { mutableStateOf("1.2") }
  var powerIn by rememberSaveable { mutableStateOf("") }
  var afrIn by rememberSaveable { mutableStateOf("11.5") }
  var bsfcIn by rememberSaveable { mutableStateOf("0.55") }
  var veIn by rememberSaveable { mutableStateOf("90") }
  var iatIn by rememberSaveable { mutableStateOf("40") }
  var ambBarIn by rememberSaveable { mutableStateOf("1.013") }
  var ambTempIn by rememberSaveable { mutableStateOf("25") }
  var inLossIn by rememberSaveable { mutableStateOf("0.05") }
  var outLossIn by rememberSaveable { mutableStateOf("0.15") }

  val disp = dispIn.num()?.takeIf { it > 0.05 && it < 20 }
  val maxRpm = rpmIn.num()?.takeIf { it >= 1000 && it <= 20000 }
  val ve = veIn.num()?.takeIf { it > 10 && it <= 150 }
  val iat = iatIn.num()?.takeIf { it > -40 && it < 200 }
  val ambBar = ambBarIn.num()?.takeIf { it > 0.5 && it < 1.2 }
  val ambTemp = ambTempIn.num()?.takeIf { it > -40 && it < 60 }
  val inLoss = inLossIn.num()?.takeIf { it >= 0 && it < 0.3 } ?: if (inLossIn.isBlank()) 0.0 else null
  val outLoss = outLossIn.num()?.takeIf { it >= 0 && it < 1.0 } ?: if (outLossIn.isBlank()) 0.0 else null

  val engine = if (disp != null && ve != null && iat != null && ambBar != null && ambTemp != null && inLoss != null && outLoss != null) {
    TurboCalculator.Engine(disp, ve, iat, ambBar, ambTemp, inLoss, outLoss)
  } else null

  // Doładowanie: wpisane albo wyliczone z mocy przy maksymalnych obrotach
  val requiredAirLbMin: Double?
  val boost: Double?
  if (fromPower) {
    val power = powerIn.num()?.takeIf { it > 0 }
    val afr = afrIn.num()?.takeIf { it > 5 && it < 20 }
    val bsfc = bsfcIn.num()?.takeIf { it > 0.2 && it < 1.5 }
    requiredAirLbMin = if (power != null && afr != null && bsfc != null) TurboCalculator.airflowForPowerLbMin(power, afr, bsfc) else null
    boost = if (requiredAirLbMin != null && engine != null && maxRpm != null) TurboCalculator.boostForAirflow(engine, maxRpm, requiredAirLbMin) else null
  } else {
    requiredAirLbMin = null
    boost = boostIn.num()?.takeIf { it >= 0 && it < 6 }
  }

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
            Text("Dobór turbiny", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
            Text("Przepływ powietrza i spręż", fontSize = 11.sp, color = TextSecondary)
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
      Section("Silnik") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(dispIn, { dispIn = it }, "Pojemność", "l", Modifier.weight(1f).testTag("turbo_disp"))
          NumField(rpmIn, { rpmIn = it }, "Maks. obroty", "obr/min", Modifier.weight(1f).testTag("turbo_rpm"), decimal = false)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(veIn, { veIn = it }, "Sprawność napełn. (VE)", "%", Modifier.weight(1f).testTag("turbo_ve"))
          NumField(iatIn, { iatIn = it }, "Temp. za IC", "°C", Modifier.weight(1f).testTag("turbo_iat"), signed = true)
        }
        Hint("VE: seryjne 8V ok. 80–85%, 16V 85–95%, mocno zmodyfikowane głowice nawet 100%+. Temperatura za intercoolerem typowo 35–50 °C.")
      }

      Section("Cel") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ModeChip("Doładowanie", !fromPower, "turbo_mode_boost") { fromPower = false }
          ModeChip("Moc docelowa", fromPower, "turbo_mode_power") { fromPower = true }
        }
        if (!fromPower) {
          NumField(boostIn, { boostIn = it }, "Docelowe doładowanie", "bar", Modifier.fillMaxWidth().testTag("turbo_boost"))
          Hint("Nadciśnienie w kolektorze (to, co pokazuje zegar doładowania).")
        } else {
          NumField(powerIn, { powerIn = it }, "Moc docelowa", "KM", Modifier.fillMaxWidth().testTag("turbo_power"))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(afrIn, { afrIn = it }, "AFR", ":1", Modifier.weight(1f).testTag("turbo_afr"))
            NumField(bsfcIn, { bsfcIn = it }, "BSFC", "lb/hp·h", Modifier.weight(1f).testTag("turbo_bsfc"))
          }
          Hint("Moc na wale przy maksymalnych obrotach. Benzyna turbo: AFR 11,5–12, BSFC 0,55–0,60. E85: AFR ok. 8, BSFC ok. 0,8.")
        }
      }

      Section("Warunki i straty") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(ambBarIn, { ambBarIn = it }, "Ciśn. otoczenia", "bar", Modifier.weight(1f).testTag("turbo_amb_bar"))
          NumField(ambTempIn, { ambTempIn = it }, "Temp. otoczenia", "°C", Modifier.weight(1f).testTag("turbo_amb_temp"), signed = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(inLossIn, { inLossIn = it }, "Strata przed spręż.", "bar", Modifier.weight(1f).testTag("turbo_in_loss"))
          NumField(outLossIn, { outLossIn = it }, "Strata za spręż.", "bar", Modifier.weight(1f).testTag("turbo_out_loss"))
        }
        Hint("Ciśnienie na poziomie morza 1,013 bar, ok. 0,9 bar na 1000 m n.p.m. Strata przed sprężarką to filtr i dolot (0,03–0,07 bar), za sprężarką intercooler i rury (0,1–0,2 bar). Sprężarka musi dać o tyle więcej.")
      }

      if (engine != null && maxRpm != null && boost != null) {
        val points = TurboCalculator.rpmPoints(maxRpm).map { TurboCalculator.point(engine, it, boost) }
        val top = points.last()
        Section("Wynik") {
          if (fromPower && requiredAirLbMin != null) {
            ResultRow("Wymagane powietrze", "${f1(requiredAirLbMin)} lb/min")
            if (boost < 0) {
              Warn("Ta moc nie wymaga doładowania przy tych ustawieniach (silnik wolnossący by ją dał).")
            } else {
              BigResult("Wymagane doładowanie", "${f2(boost)} bar")
            }
          }
          if (boost >= 0) {
            BigResult("Spręż (PR)", f2(top.pressureRatio))
            ResultRow("Przepływ przy ${top.rpm.toInt()} obr/min", "${f1(top.lbPerMin)} lb/min", highlight = true)
            ResultRow("", "${f3(top.kgPerS)} kg/s")
            ResultRow("Przepływ skorygowany (do mapy)", "${f1(top.correctedLbPerMin)} lb/min")
            ResultRow("Temp. za sprężarką (sprawn. 72%)", "${f0(TurboCalculator.compressorOutletTempC(engine, top.pressureRatio))} °C")
            if (top.pressureRatio > 3.5) Warn("Spręż powyżej 3,5 to granica większości pojedynczych sprężarek. Rozważ większą turbinę o wysokim sprężu lub układ dwustopniowy.")
          }
        }

        if (boost >= 0) {
          Section("Punkty pracy") {
            Row(Modifier.fillMaxWidth()) {
              TableCell("obr/min", header = true)
              TableCell("lb/min", header = true)
              TableCell("kg/s", header = true)
              TableCell("PR", header = true)
            }
            points.forEach { p ->
              Row(Modifier.fillMaxWidth().testTag("turbo_row_${p.rpm.toInt()}")) {
                TableCell(p.rpm.toInt().toString())
                TableCell(f1(p.lbPerMin))
                TableCell(f3(p.kgPerS))
                TableCell(f2(p.pressureRatio))
              }
            }
            Hint("Przy stałym doładowaniu i VE spręż jest taki sam w całym zakresie, rośnie tylko przepływ. W praktyce na niskich obrotach turbina daje mniej, a VE zmienia się z obrotami.")
          }

          Section("Na mapie sprężarki") {
            TurboMapChart(points)
            Hint("Porównaj z mapą sprężarki z karty producenta: ta sama skala (lb/min i PR). Punkty powinny leżeć w wyspach o dobrej sprawności (najlepiej 65%+), z prawej strony linii pompażu (surge) i z dala od prawej krawędzi mapy (choke). Producenci korygują przepływ do nieco innych warunków odniesienia, więc to przybliżenie ±5%.")
          }
        }
      } else {
        Section("Wynik") {
          Hint(if (fromPower) "Wpisz moc docelową i dane silnika." else "Uzupełnij dane silnika i doładowanie.")
        }
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}

// ---------- Elementy pomocnicze ----------

private fun String.num(): Double? = replace(",", ".").trim().toDoubleOrNull()
private fun f0(v: Double) = String.format(Locale.US, "%.0f", v)
private fun f1(v: Double) = String.format(Locale.US, "%.1f", v)
private fun f2(v: Double) = String.format(Locale.US, "%.2f", v)
private fun f3(v: Double) = String.format(Locale.US, "%.3f", v)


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

@Composable
private fun androidx.compose.foundation.layout.RowScope.TableCell(text: String, header: Boolean = false) {
  Text(
    text,
    modifier = Modifier.weight(1f),
    fontSize = if (header) 11.sp else 13.sp,
    fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
    fontFamily = if (header) null else FontFamily.Monospace,
    color = if (header) TextMuted else TextPrimary
  )
}
