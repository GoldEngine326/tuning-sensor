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
import androidx.compose.material3.HorizontalDivider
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
import com.example.util.InjectorCalculator
import com.example.util.InjectorCalculator.Fuel
import java.util.Locale

/**
 * Ekran kalkulatora doboru wtryskiwaczy: z mocy docelowej liczy wymagany wydatek
 * jednego wtryskiwacza (cc/min i lb/h), także przeliczony na inne ciśnienie paliwa.
 * Celowo nie dopasowuje wtryskiwaczy z bazy.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InjectorSizingScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  var powerIn by rememberSaveable { mutableStateOf("") }
  var cylindersIn by rememberSaveable { mutableStateOf("4") }
  var fuel by rememberSaveable { mutableStateOf(Fuel.PETROL) }
  var boosted by rememberSaveable { mutableStateOf(true) }
  var bsfcIn by rememberSaveable { mutableStateOf(f2(Fuel.PETROL.bsfcBoost)) }
  var densityIn by rememberSaveable { mutableStateOf(f3(Fuel.PETROL.density)) }
  var dutyIn by rememberSaveable { mutableStateOf("80") }
  var workingBarIn by rememberSaveable { mutableStateOf("3") }
  var ratedBarIn by rememberSaveable { mutableStateOf("3") }
  var ownFlowIn by rememberSaveable { mutableStateOf("") }

  fun applyPreset(f: Fuel, boost: Boolean) {
    if (f == Fuel.CUSTOM) return
    bsfcIn = f2(if (boost) f.bsfcBoost else f.bsfcNa)
    densityIn = f3(f.density)
  }

  val power = powerIn.num()?.takeIf { it > 0 }
  val cylinders = cylindersIn.num()?.toInt()?.takeIf { it in 1..16 }
  val bsfc = bsfcIn.num()?.takeIf { it > 0 }
  val density = densityIn.num()?.takeIf { it > 0.3 && it < 1.5 }
  val duty = dutyIn.num()?.takeIf { it > 0 && it <= 100 }
  val workingBar = workingBarIn.num()?.takeIf { it > 0 }
  val ratedBar = ratedBarIn.num()?.takeIf { it > 0 }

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
            Text("Dobór wtryskiwaczy", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
            Text("Wymagany wydatek do mocy", fontSize = 11.sp, color = TextSecondary)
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
          NumField(powerIn, { powerIn = it }, "Moc docelowa", "KM", Modifier.weight(1f).testTag("inj_power"))
          NumField(cylindersIn, { cylindersIn = it }, "Cylindry", "szt.", Modifier.weight(1f).testTag("inj_cylinders"), decimal = false)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ModeChip("Wolnossący", !boosted, "inj_na") { boosted = false; applyPreset(fuel, false) }
          ModeChip("Doładowany", boosted, "inj_boost") { boosted = true; applyPreset(fuel, true) }
        }
        Hint("Moc na wale (na kole jest mniejsza o straty napędu).")
      }

      Section("Paliwo") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Fuel.entries.forEach { f ->
            ModeChip(f.label, fuel == f, "inj_fuel_${f.name.lowercase()}") { fuel = f; applyPreset(f, boosted) }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(bsfcIn, { bsfcIn = it; fuel = Fuel.CUSTOM }, "BSFC", "lb/hp·h", Modifier.weight(1f).testTag("inj_bsfc"))
          NumField(densityIn, { densityIn = it; fuel = Fuel.CUSTOM }, "Gęstość", "g/cm³", Modifier.weight(1f))
        }
        Hint("BSFC to jednostkowe zużycie paliwa. Typowo benzyna 0,45–0,52 wolnossący i 0,55–0,65 turbo; E85 ok. 30–40% więcej. Zmiana pola przełącza na „Własne”.")
      }

      Section("Wtrysk") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumField(workingBarIn, { workingBarIn = it }, "Ciśnienie w listwie", "bar", Modifier.weight(1f).testTag("inj_working_bar"))
          NumField(dutyIn, { dutyIn = it }, "Maks. wypełnienie", "%", Modifier.weight(1f).testTag("inj_duty"))
        }
        NumField(ratedBarIn, { ratedBarIn = it }, "Ciśnienie z karty wtryskiwacza", "bar", Modifier.fillMaxWidth().testTag("inj_rated_bar"))
        Hint("Ciśnienie w listwie: to, co ustawia regulator paliwa (np. 3 lub 4 bar, względem kolektora przy regulatorze 1:1). Ciśnienie z karty: przy jakim producent zmierzył wydatek wtryskiwacza (najczęściej 3 bar = 43,5 psi). Wypełnienie: bezpiecznie 80–85%.")
      }

      if (power != null && cylinders != null && bsfc != null && density != null && duty != null && workingBar != null && ratedBar != null) {
        val r = InjectorCalculator.required(power, cylinders, bsfc, density, duty, workingBar, ratedBar)
        val differs = kotlin.math.abs(workingBar - ratedBar) > 0.001
        Section("Wynik (na jeden wtryskiwacz)") {
          ResultRow("1. Silnik potrzebuje przy ${f1(workingBar)} bar", "${f0(r.perInjectorCcMin)} cc/min")
          ResultRow("", "${f1(r.perInjectorLbHr)} lb/h")
          Hint("To faktyczny przepływ, jaki wtryskiwacz musi dać w aucie, przy Twoim ciśnieniu w listwie i ${f0(duty)}% wypełnienia.")
          BigResult("2. Szukaj w karcie (${f1(ratedBar)} bar)", "${f0(r.ratedCcMin)} cc/min")
          ResultRow("", "${f1(r.ratedLbHr)} lb/h")
          Hint("Tę liczbę porównuj z wydatkiem podanym przez producenta przy ${f1(ratedBar)} bar. Wybierz wtryskiwacz o takim lub większym wydatku.")
          if (differs) {
            val example = InjectorCalculator.flowAtPressure(r.ratedCcMin, ratedBar, workingBar)
            Explain(
              if (workingBar > ratedBar)
                "Dlaczego w karcie mniej? Ten sam wtryskiwacz przy wyższym ciśnieniu przepuszcza więcej paliwa (rośnie z pierwiastkiem ciśnienia). " +
                  "Wtryskiwacz ${f0(r.ratedCcMin)} cc/min zmierzony przy ${f1(ratedBar)} bar da w Twoim aucie przy ${f1(workingBar)} bar ok. ${f0(example)} cc/min, czyli tyle, ile trzeba. To nie błąd."
              else
                "Dlaczego w karcie więcej? Przy niższym ciśnieniu ten sam wtryskiwacz przepuszcza mniej paliwa (rośnie z pierwiastkiem ciśnienia). " +
                  "Wtryskiwacz ${f0(r.ratedCcMin)} cc/min zmierzony przy ${f1(ratedBar)} bar da w Twoim aucie przy ${f1(workingBar)} bar ok. ${f0(example)} cc/min, czyli tyle, ile trzeba."
            )
          }
          HorizontalDivider(color = BorderStroke)
          ResultRow("Paliwo dla całego silnika", "${f0(r.totalLitresPerHour)} l/h", highlight = true)
          ResultRow("", "${f0(r.totalLbHr)} lb/h")
          Hint("Pompa paliwa musi dać ten wydatek przy ciśnieniu w listwie (z doładowaniem: ciśnienie + doładowanie), najlepiej z zapasem 20–30%.")
          if (duty > 85) Warn("Wypełnienie powyżej 85% zostawia mało zapasu i grozi pracą wtryskiwacza na stałe otwartego.")
        }
      }

      Section("Sprawdź swoje wtryskiwacze") {
        NumField(ownFlowIn, { ownFlowIn = it }, "Wydatek z karty (przy ciśnieniu z karty)", "cc/min", Modifier.fillMaxWidth().testTag("inj_own_flow"))
        val own = ownFlowIn.num()?.takeIf { it > 0 }
        if (own != null && cylinders != null && bsfc != null && density != null && duty != null && workingBar != null && ratedBar != null) {
          val maxKm = InjectorCalculator.maxPowerKm(own, ratedBar, workingBar, cylinders, bsfc, density, duty)
          BigResult("Maksymalna moc", "${f0(maxKm)} KM")
          ResultRow("Realnie w aucie przy ${f1(workingBar)} bar", "${f0(InjectorCalculator.flowAtPressure(own, ratedBar, workingBar))} cc/min")
          if (power != null) {
            val reserve = (maxKm / power - 1) * 100
            if (reserve >= 0) ResultRow("Zapas względem mocy docelowej", "+${f0(reserve)}%", highlight = true)
            else Warn("Za małe na ${f0(power)} KM. Brakuje ok. ${f0(-reserve)}% wydatku.")
          }
        } else {
          Hint("Wpisz wydatek z karty wtryskiwacza, a policzę, na ile KM wystarczy przy ustawieniach powyżej.")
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
private fun Explain(text: String) {
  Text(
    text,
    fontSize = 12.sp,
    color = TextSecondary,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(DarkSurface)
      .border(1.dp, TunerCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
      .padding(10.dp)
  )
}

@Composable
private fun Warn(text: String) {
  Row(verticalAlignment = Alignment.Top) {
    Icon(Icons.Default.Warning, contentDescription = null, tint = TuningRed, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(6.dp))
    Text(text, fontSize = 12.sp, color = TuningRed)
  }
}
