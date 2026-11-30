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
import com.example.util.WireCalculator
import com.example.util.WireCalculator.Ambient
import com.example.util.WireCalculator.Bundle
import com.example.util.WireCalculator.Load
import java.util.Locale

/**
 * Ekran kalkulatora doboru przekroju przewodów: z prądu (lub mocy), długości i warunków pracy
 * dobiera przekrój przewodu miedzianego, bezpiecznik i przekaźnik.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WireSizingScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  var byPower by rememberSaveable { mutableStateOf(false) }
  var loadIn by rememberSaveable { mutableStateOf("") }
  var voltageIn by rememberSaveable { mutableStateOf("12") }
  var lengthIn by rememberSaveable { mutableStateOf("") }
  var wireReturn by rememberSaveable { mutableStateOf(false) }
  var dropIn by rememberSaveable { mutableStateOf("3") }
  var ambient by rememberSaveable { mutableStateOf(Ambient.ENGINE) }
  var bundle by rememberSaveable { mutableStateOf(Bundle.SMALL) }
  var load by rememberSaveable { mutableStateOf(Load.MOTOR) }

  val loadValue = loadIn.num()?.takeIf { it > 0 }
  val voltage = voltageIn.num()?.takeIf { it > 0 }
  val current = if (byPower) loadValue?.let { p -> voltage?.let { p / it } } else loadValue
  val length = lengthIn.num()?.takeIf { it > 0 }
  val drop = dropIn.num()?.takeIf { it > 0 && it <= 20 }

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
            Text("Dobór przewodów", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
            Text("Przekrój, bezpiecznik i przekaźnik", fontSize = 11.sp, color = TextSecondary)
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
      Section("Odbiornik") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ModeChip("Prąd [A]", !byPower, "wire_by_current") { byPower = false }
          ModeChip("Moc [W]", byPower, "wire_by_power") { byPower = true }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(
            loadIn, { loadIn = it },
            if (byPower) "Moc odbiornika" else "Prąd odbiornika",
            if (byPower) "W" else "A",
            Modifier.weight(1f).testTag("wire_load")
          )
          NumField(voltageIn, { voltageIn = it }, "Napięcie", "V", Modifier.weight(1f).testTag("wire_voltage"))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ModeChip("12 V", voltageIn == "12", "wire_12v") { voltageIn = "12" }
          ModeChip("24 V", voltageIn == "24", "wire_24v") { voltageIn = "24" }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Load.entries.forEach { l ->
            ModeChip(l.label, load == l, "wire_load_${l.name.lowercase()}") { load = l }
          }
        }
        if (byPower && current != null) Hint("Prąd: ${f1(current)} A.")
        Hint("Silniki (pompa paliwa, wentylator, sprężarka) mają duży prąd rozruchu, więc dostają większy zapas bezpiecznika (×1,5 zamiast ×1,25).")
      }

      Section("Przewód") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(lengthIn, { lengthIn = it }, "Długość (w jedną stronę)", "m", Modifier.weight(1f).testTag("wire_length"))
          NumField(dropIn, { dropIn = it }, "Maks. spadek", "%", Modifier.weight(1f).testTag("wire_drop"))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ModeChip("Masa przez karoserię", !wireReturn, "wire_chassis_ground") { wireReturn = false }
          ModeChip("Osobny przewód masy", wireReturn, "wire_return") { wireReturn = true }
        }
        Hint("Spadek: pompa paliwa, zapłon, wtryskiwacze i sterownik do 2–3%, oświetlenie i reszta do 5%. Przy osobnym przewodzie masy (tego samego przekroju) liczona jest podwójna długość.")
      }

      Section("Warunki pracy") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Ambient.entries.forEach { a ->
            ModeChip("${a.label} (${f0(a.tempC)} °C)", ambient == a, "wire_ambient_${a.name.lowercase()}") { ambient = a }
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Bundle.entries.forEach { b ->
            ModeChip(b.label, bundle == b, "wire_bundle_${b.name.lowercase()}") { bundle = b }
          }
        }
        Hint("Wysoka temperatura i prowadzenie w wiązce zmniejszają dopuszczalny prąd przewodu.")
      }

      if (current != null && voltage != null && length != null && drop != null) {
        val r = WireCalculator.size(current, voltage, length, wireReturn, drop, ambient.tempC, bundle.factor, load.fuseFactor)
        Section("Wynik") {
          val area = r.areaMm2
          if (area == null || r.fuseA == null) {
            Warn("Prąd ${f0(current)} A wykracza poza tabelę (do 95 mm² i bezpiecznika 300 A). Rozważ kilka obwodów lub wyższe napięcie.")
          } else {
            BigResult("Przekrój przewodu", "${fArea(area)} mm²")
            ResultRow("Odpowiednik", "≈ ${WireCalculator.awgFor(area)}")
            ResultRow(
              "Decyduje",
              if (r.limit == WireCalculator.Limit.VOLTAGE_DROP) "spadek napięcia" else "obciążalność"
            )
            ResultRow("Spadek napięcia", "${f2(r.dropV!!)} V (${f1(r.dropPercent!!)}%)")
            ResultRow("Strata mocy w przewodzie", "${f1(r.lossW!!)} W")
            ResultRow("Dopuszczalny prąd przewodu", "${f0(r.deratedAmpacityA!!)} A")
            ResultRow("Bezpiecznik", "${fFuse(r.fuseA)} A", highlight = true)
            ResultRow("", WireCalculator.fuseType(r.fuseA))
            val relay = r.relay
            if (relay != null) ResultRow("Przekaźnik", relay.label, highlight = true)
            else Warn("Brak typowego przekaźnika na taki prąd. Użyj stycznika o odpowiednim prądzie lub podziel obwód.")
            Hint("Bezpiecznik montuj jak najbliżej źródła (akumulatora). Chroni przewód, dlatego przewód musi wytrzymać jego prąd. Przekaźnik dobrany z zapasem na prąd bezpiecznika.")
            if (r.limit == WireCalculator.Limit.VOLTAGE_DROP) {
              Hint("Do samej obciążalności wystarczyłby cieńszy przewód, ale przy tej długości spadek napięcia byłby za duży (minimum ${f1(r.minAreaForDropMm2)} mm²).")
            }
          }
          Hint("Wartości orientacyjne dla miedzianego przewodu samochodowego FLRY (izolacja PVC, 105 °C). Przy innej izolacji sprawdź kartę producenta.")
        }
      } else {
        Hint("Podaj prąd lub moc, napięcie, długość i dopuszczalny spadek, a dobiorę przekrój, bezpiecznik i przekaźnik.")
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
private fun fArea(v: Double) = if (v < 1) String.format(Locale.US, "%.2f", v).trimEnd('0') else if (v % 1.0 == 0.0) f0(v) else f1(v)
private fun fFuse(v: Double) = if (v % 1.0 == 0.0) f0(v) else f1(v)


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
