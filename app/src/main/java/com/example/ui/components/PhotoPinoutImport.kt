package com.example.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PinType
import com.example.ui.theme.BorderStroke
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TunerAmber
import com.example.ui.theme.TunerCyan
import com.example.ui.theme.TuningRed
import com.example.util.PinoutParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** Pin odczytany ze zdjęcia, gotowy do wstawienia do wtyczki w formularzu. */
data class PhotoPinRow(
  val pinNumber: String,
  val name: String,
  val wireColor: String,
  val type: PinType
)

private enum class PinoutStep { CROP, OCR_RUNNING, PREVIEW }

private data class EditablePin(
  val id: String = UUID.randomUUID().toString(),
  val number: String,
  val name: String,
  val color: String,
  val type: PinType
)

/**
 * Przycisk „Odczytaj pinout ze zdjęcia” dla jednej wtyczki: zdjęcie opisu pinów z datasheetu
 * albo z obudowy → przycięcie → rozpoznanie tekstu na telefonie (ML Kit, bez internetu)
 * → podgląd z poprawkami → wstawienie pinów do tej wtyczki.
 */
@Composable
fun PhotoPinoutImportButton(
  connectorName: String,
  onInsert: (pins: List<PhotoPinRow>, replace: Boolean) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var showSourceDialog by remember { mutableStateOf(false) }
  var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var step by remember { mutableStateOf<PinoutStep?>(null) }
  var parsed by remember { mutableStateOf<List<EditablePin>>(emptyList()) }
  var errorText by remember { mutableStateOf<String?>(null) }

  fun closeAll() {
    step = null
    sourceBitmap = null
    parsed = emptyList()
    errorText = null
  }

  val picker = rememberPhotoPicker { bmp ->
    sourceBitmap = bmp
    step = PinoutStep.CROP
  }

  OutlinedButton(
    onClick = { showSourceDialog = true },
    enabled = !picker.loading,
    shape = RoundedCornerShape(8.dp),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = TunerCyan),
    modifier = modifier.fillMaxWidth()
  ) {
    if (picker.loading) {
      CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TunerCyan)
    } else {
      Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
    }
    Spacer(Modifier.width(6.dp))
    Text("Odczytaj pinout ze zdjęcia ($connectorName)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
  }

  if (showSourceDialog) {
    AlertDialog(
      onDismissRequest = { showSourceDialog = false },
      containerColor = DarkSurfaceElevated,
      title = { Text("Pinout ze zdjęcia", color = TextPrimary, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "Zrób zdjęcie opisu pinów, np. tabeli z datasheetu albo listy „1 GND, 2 +5V…”. " +
            "Tekst zostanie rozpoznany na telefonie, bez internetu. Przed wstawieniem poprawisz pomyłki.",
          color = TextSecondary,
          fontSize = 12.sp,
          lineHeight = 16.sp
        )
      },
      confirmButton = {
        TextButton(onClick = { showSourceDialog = false; picker.launchCamera() }) {
          Icon(Icons.Default.CameraAlt, contentDescription = null, tint = TunerCyan, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Aparat", color = TunerCyan)
        }
      },
      dismissButton = {
        TextButton(onClick = { showSourceDialog = false; picker.launchGallery() }) {
          Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = TunerCyan, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Galeria", color = TunerCyan)
        }
      }
    )
  }

  val currentStep = step
  if (currentStep != null) {
    Dialog(
      onDismissRequest = { closeAll() },
      properties = DialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnClickOutside = false,
        // Okno na cały ekran; marginesy na paski systemowe dodaje safeDrawingPadding poniżej,
        // żeby przyciski na dole nie chowały się pod paskiem nawigacji.
        decorFitsSystemWindows = false
      )
    ) {
      Surface(
        modifier = Modifier
          .fillMaxSize()
          .background(CarbonBlack)
          .safeDrawingPadding(),
        color = CarbonBlack
      ) {
        when (currentStep) {
          PinoutStep.CROP -> {
            val src = sourceBitmap
            if (src != null) {
              CropStep(
                bitmap = src,
                title = "Przytnij do opisu pinów",
                onRotate = { sourceBitmap = rotateBitmap(src, 90f) },
                onCancel = { closeAll() },
                onConfirm = { rect ->
                  val cropped = cropBitmap(src, rect)
                  step = PinoutStep.OCR_RUNNING
                  scope.launch {
                    val result = runCatching {
                      val tokens = recognizeTokens(upscaleForOcr(cropped))
                      withContext(Dispatchers.Default) { PinoutParser.parseTokens(tokens) }
                    }
                    parsed = result.getOrDefault(emptyList()).map {
                      EditablePin(
                        number = it.number,
                        name = it.name,
                        color = it.wireColor,
                        type = runCatching { PinType.valueOf(it.typeName) }.getOrDefault(PinType.OTHER)
                      )
                    }
                    errorText = when {
                      result.isFailure -> "Rozpoznawanie tekstu nie powiodło się: ${result.exceptionOrNull()?.message ?: "nieznany błąd"}"
                      parsed.isEmpty() -> "Nie znaleziono pinów. Przytnij zdjęcie ciaśniej do opisu pinów albo zrób ostrzejsze zdjęcie. Możesz też dodać piny ręcznie poniżej."
                      else -> null
                    }
                    step = PinoutStep.PREVIEW
                  }
                }
              )
            }
          }
          PinoutStep.OCR_RUNNING -> {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              CircularProgressIndicator(color = TunerCyan)
              Spacer(Modifier.height(12.dp))
              Text("Odczytuję pinout…", color = TextPrimary)
            }
          }
          PinoutStep.PREVIEW -> {
            PinoutPreview(
              initial = parsed,
              connectorName = connectorName,
              errorText = errorText,
              onBack = { step = PinoutStep.CROP },
              onCancel = { closeAll() },
              onInsert = { pins, replace ->
                onInsert(pins, replace)
                Toast.makeText(context, "Wstawiono ${pins.size} pinów do: $connectorName.", Toast.LENGTH_SHORT).show()
                closeAll()
              }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PinoutPreview(
  initial: List<EditablePin>,
  connectorName: String,
  errorText: String?,
  onBack: () -> Unit,
  onCancel: () -> Unit,
  onInsert: (List<PhotoPinRow>, Boolean) -> Unit
) {
  val pins = remember(initial) { mutableStateListOf<EditablePin>().apply { addAll(initial) } }
  var replace by remember { mutableStateOf(true) }
  val valid = pins.filter { it.number.isNotBlank() && (it.name.isNotBlank() || it.color.isNotBlank()) }

  Column(
    Modifier
      .fillMaxSize()
      .imePadding()
  ) {
    StepTopBar(title = "Sprawdź piny: $connectorName", onBack = onBack)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(DarkSurface)
        .padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
        Text("Anuluj", color = TextSecondary)
      }
      Button(
        onClick = {
          onInsert(valid.map { PhotoPinRow(it.number.trim(), it.name.trim(), it.color.trim(), it.type) }, replace)
        },
        enabled = valid.isNotEmpty(),
        modifier = Modifier.weight(1f),
        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen, contentColor = CarbonBlack)
      ) {
        Text("Wstaw (${valid.size})", fontWeight = FontWeight.Bold)
      }
    }
    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
      if (errorText != null) {
        item {
          Text(errorText, color = TuningRed, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(bottom = 10.dp))
        }
      }
      item {
        Text(
          "Popraw numery i opisy, usuń zbędne wiersze. Kolor przewodu i rodzaj pinu aplikacja próbuje rozpoznać sama.",
          color = TextSecondary,
          fontSize = 12.sp,
          lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurfaceVariant, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
          Text("Nr", color = TunerCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(64.dp))
          Text("Opis / funkcja", color = TunerAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
          Spacer(Modifier.width(40.dp))
        }
        Spacer(Modifier.height(4.dp))
      }
      itemsIndexed(pins, key = { _, p -> p.id }) { idx, p ->
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .background(DarkSurface, RoundedCornerShape(8.dp))
            .padding(6.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinField(p.number, { v -> pins[idx] = p.copy(number = v) }, TunerCyan, Modifier.width(64.dp))
            PinField(
              p.name,
              { v -> pins[idx] = p.copy(name = v, type = PinType.valueOf(PinoutParser.guessTypeName(v))) },
              resolvePinTextColor(p.color),
              Modifier.weight(1f)
            )
            IconButton(onClick = { pins.removeAt(idx) }, modifier = Modifier.size(40.dp)) {
              Icon(Icons.Default.Delete, contentDescription = "Usuń pin", tint = TuningRed, modifier = Modifier.size(18.dp))
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            PinField(p.color, { v -> pins[idx] = p.copy(color = v) }, TextSecondary, Modifier.width(140.dp), placeholder = "Kolor przewodu")
            Spacer(Modifier.width(8.dp))
            Text(p.type.label, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
          }
        }
      }
      item {
        TextButton(onClick = {
          val next = (pins.mapNotNull { Regex("""\d+""").find(it.number)?.value?.toIntOrNull() }.maxOrNull() ?: 0) + 1
          pins.add(EditablePin(number = next.toString(), name = "", color = "", type = PinType.OTHER))
        }) {
          Text("+ Dodaj pin ręcznie", color = TunerCyan, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(
            checked = replace,
            onCheckedChange = { replace = it },
            colors = CheckboxDefaults.colors(checkedColor = TunerCyan)
          )
          Text(
            if (replace) "Zastąp obecne piny wtyczki $connectorName" else "Dopisz na końcu wtyczki $connectorName",
            color = TextPrimary,
            fontSize = 12.sp
          )
        }
      }
    }
  }
}

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, color: Color, modifier: Modifier, placeholder: String? = null) {
  OutlinedTextField(
    value = value,
    onValueChange = onChange,
    singleLine = true,
    modifier = modifier,
    placeholder = { if (placeholder != null) Text(placeholder, fontSize = 12.sp) },
    textStyle = TextStyle(fontSize = 14.sp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedTextColor = color,
      unfocusedTextColor = color,
      focusedBorderColor = color,
      unfocusedBorderColor = BorderStroke,
      cursorColor = color,
      focusedContainerColor = CarbonBlack,
      unfocusedContainerColor = CarbonBlack
    )
  )
}
