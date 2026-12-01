package com.example.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.TuningComponent
import com.example.ui.theme.BorderStroke
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TunerCyan
import com.example.util.PartNumberExtractor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Numer odczytany ze zdjęcia razem z pasującą pozycją z bazy (jeśli jest). */
private data class ScannedNumber(val text: String, val match: TuningComponent?)

/**
 * Ikona skanera przy polu wyszukiwania: robi zdjęcie (dotknięcie) albo bierze je z galerii
 * (przytrzymanie), odczytuje numer czujnika na telefonie (Google ML Kit, bez internetu)
 * i wpisuje go do wyszukiwarki. Gdy na zdjęciu jest kilka numerów, pokazuje listę do wyboru.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PartNumberScanButton(
  components: List<TuningComponent>,
  onNumber: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var scanning by remember { mutableStateOf(false) }
  var candidates by remember { mutableStateOf<List<ScannedNumber>>(emptyList()) }

  val picker = rememberPhotoPicker { bmp ->
    scanning = true
    scope.launch {
      val numbers = runCatching { scanPartNumbers(bmp) }
      scanning = false
      numbers.onFailure {
        Toast.makeText(context, "Nie udało się odczytać tekstu: ${it.message}", Toast.LENGTH_LONG).show()
      }
      val found = numbers.getOrDefault(emptyList()).map { ScannedNumber(it, findMatch(components, it)) }
        // Numery, które są w bazie, na górze listy
        .sortedByDescending { it.match != null }
      when {
        numbers.isFailure -> Unit
        found.isEmpty() -> Toast.makeText(
          context,
          "Nie znaleziono numeru. Zrób zdjęcie bliżej, tak żeby numer był ostry i poziomo.",
          Toast.LENGTH_LONG
        ).show()
        found.size == 1 -> onNumber(found.first().text)
        else -> candidates = found
      }
    }
  }
  val busy = picker.loading || scanning

  Box(
    modifier = modifier
      .size(40.dp)
      .clip(CircleShape)
      .combinedClickable(
        enabled = !busy,
        onClick = { picker.launchCamera() },
        onLongClick = { picker.launchGallery() },
        onClickLabel = "Skanuj numer aparatem",
        onLongClickLabel = "Wybierz zdjęcie z galerii"
      )
      .testTag("scan_part_number_button"),
    contentAlignment = Alignment.Center
  ) {
    if (busy) {
      CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = TunerCyan)
    } else {
      Icon(Icons.Default.DocumentScanner, contentDescription = "Skanuj numer czujnika aparatem", tint = TunerCyan)
    }
  }

  if (candidates.isNotEmpty()) {
    Dialog(onDismissRequest = { candidates = emptyList() }) {
      Surface(shape = RoundedCornerShape(16.dp), color = DarkSurfaceElevated) {
        Column(Modifier.padding(bottom = 12.dp)) {
          // Przyciski na górze, żeby nie chowały się pod paskiem nawigacji
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(DarkSurface)
              .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              "Wybierz numer",
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { candidates = emptyList(); picker.launchCamera() }) {
              Icon(Icons.Default.CameraAlt, contentDescription = "Zrób zdjęcie ponownie", tint = TunerCyan)
            }
            IconButton(onClick = { candidates = emptyList(); picker.launchGallery() }) {
              Icon(Icons.Default.PhotoLibrary, contentDescription = "Z galerii", tint = TunerCyan)
            }
            IconButton(onClick = { candidates = emptyList() }) {
              Icon(Icons.Default.Close, contentDescription = "Zamknij", tint = TextPrimary)
            }
          }
          Text(
            "Na zdjęciu jest kilka numerów. Dotknij właściwego, a trafi do wyszukiwarki.",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
          )
          LazyColumn(
            modifier = Modifier.heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            items(candidates) { c ->
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .border(
                    1.dp,
                    if (c.match != null) StatusGreen.copy(alpha = 0.6f) else BorderStroke,
                    RoundedCornerShape(10.dp)
                  )
                  .clickable {
                    candidates = emptyList()
                    onNumber(c.text)
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
              ) {
                Text(
                  c.text,
                  color = TextPrimary,
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 16.sp
                )
                Spacer(Modifier.height(2.dp))
                if (c.match != null) {
                  Text("W bazie: ${c.match.name}", color = StatusGreen, fontSize = 12.sp, maxLines = 1)
                } else {
                  Text("Brak w bazie", color = TextMuted, fontSize = 12.sp)
                }
              }
            }
          }
        }
      }
    }
  }
}

/** Pierwsza pozycja z bazy, której numer pasuje do odczytanego (bez spacji, kresek i kropek). */
private fun findMatch(components: List<TuningComponent>, number: String): TuningComponent? {
  val q = PartNumberExtractor.compact(number)
  if (q.length < 5) return null
  return components.firstOrNull { comp ->
    val pn = PartNumberExtractor.compact(comp.partNumber)
    pn.isNotEmpty() && (pn.contains(q) || (pn.length >= 5 && q.contains(pn)))
  }
}

/** Odczytuje tekst ze zdjęcia; gdy nic nie wygląda na numer, próbuje jeszcze obróconego zdjęcia. */
private suspend fun scanPartNumbers(bitmap: Bitmap): List<String> {
  for (degrees in listOf(0f, 90f, 270f)) {
    val img = if (degrees == 0f) bitmap else withContext(Dispatchers.Default) { rotateBitmap(bitmap, degrees) }
    val found = PartNumberExtractor.extract(recognizeLines(img))
    if (found.isNotEmpty()) return found
  }
  return emptyList()
}

/** Linie tekstu rozpoznane na telefonie przez Google ML Kit (model wbudowany w aplikację). */
private suspend fun recognizeLines(bitmap: Bitmap): List<String> = suspendCancellableCoroutine { cont ->
  val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
  recognizer.process(InputImage.fromBitmap(bitmap, 0))
    .addOnSuccessListener { text ->
      val lines = text.textBlocks.flatMap { block -> block.lines.map { it.text } }
      recognizer.close()
      if (cont.isActive) cont.resume(lines)
    }
    .addOnFailureListener { e ->
      recognizer.close()
      if (cont.isActive) cont.resumeWithException(e)
    }
}
