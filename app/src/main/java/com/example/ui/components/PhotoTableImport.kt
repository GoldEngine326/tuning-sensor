package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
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
import com.example.util.ChartCalibration
import com.example.util.OcrToken
import com.example.util.PhotoTableParser
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Jeden wiersz tabeli odczytanej ze zdjęcia, gotowy do wstawienia do formularza. */
data class PhotoTableRow(val x: String, val y: String)

private enum class PhotoImportMode { TABLE, CHART }

private enum class PhotoImportStep { CROP, OCR_RUNNING, CHART, PREVIEW }

private data class EditableRow(val id: String = UUID.randomUUID().toString(), val x: String, val y: String)

/**
 * Przycisk „Odczytaj ze zdjęcia” dla tabel w formularzu części.
 *
 * Tabela: zdjęcie → przycięcie → rozpoznanie tekstu na telefonie (Google ML Kit, bez internetu)
 * → podgląd z poprawkami → wstawienie do formularza.
 * Wykres: zdjęcie → przycięcie → dwa punkty odniesienia z wartościami → stuknięcia na krzywej
 * → ten sam podgląd.
 *
 * @param inputUnit / outputUnit jednostki tabeli w formularzu; null, gdy jednostki są stałe.
 * @param onInsert wiersze do wstawienia, wybrane jednostki (lub null) i czy zastąpić obecne wiersze.
 */
@Composable
fun PhotoTableImportButton(
  xLabel: String,
  yLabel: String,
  inputUnit: String?,
  outputUnit: String?,
  onInsert: (rows: List<PhotoTableRow>, inputUnit: String?, outputUnit: String?, replace: Boolean) -> Unit,
  modifier: Modifier = Modifier,
  accent: Color = TunerCyan
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var showSourceDialog by remember { mutableStateOf(false) }
  var modeName by rememberSaveable { mutableStateOf(PhotoImportMode.TABLE.name) }
  val mode = PhotoImportMode.valueOf(modeName)

  var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var croppedBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var step by remember { mutableStateOf<PhotoImportStep?>(null) }
  var previewRows by remember { mutableStateOf<List<List<Double>>>(emptyList()) }
  var previewError by remember { mutableStateOf<String?>(null) }

  fun closeAll() {
    step = null
    sourceBitmap = null
    croppedBitmap = null
    previewRows = emptyList()
    previewError = null
  }

  val picker = rememberPhotoPicker { bmp ->
    sourceBitmap = bmp
    step = PhotoImportStep.CROP
  }
  val loading = picker.loading

  OutlinedButton(
    onClick = { showSourceDialog = true },
    enabled = !loading,
    shape = RoundedCornerShape(8.dp),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
    modifier = modifier.fillMaxWidth()
  ) {
    if (loading) {
      CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = accent)
    } else {
      Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
    }
    Spacer(Modifier.width(6.dp))
    Text("Odczytaj ze zdjęcia (tabela lub wykres)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
  }

  if (showSourceDialog) {
    AlertDialog(
      onDismissRequest = { showSourceDialog = false },
      containerColor = DarkSurfaceElevated,
      title = { Text("Odczytaj ze zdjęcia", color = TextPrimary, fontWeight = FontWeight.Bold) },
      text = {
        Column {
          Text("Co jest na zdjęciu?", color = TextSecondary, fontSize = 13.sp)
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip("Tabela", Icons.Default.TableChart, mode == PhotoImportMode.TABLE) { modeName = PhotoImportMode.TABLE.name }
            ModeChip("Wykres", Icons.Default.ShowChart, mode == PhotoImportMode.CHART) { modeName = PhotoImportMode.CHART.name }
          }
          Spacer(Modifier.height(10.dp))
          Text(
            text = if (mode == PhotoImportMode.TABLE) {
              "Liczby z tabeli zostaną rozpoznane na telefonie, bez internetu. Przed wstawieniem zobaczysz wynik i poprawisz pomyłki."
            } else {
              "Zaznaczysz dwa punkty o znanych wartościach, a potem stukniesz kilka punktów na krzywej. Aplikacja zamieni je na tabelę."
            },
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp
          )
        }
      },
      confirmButton = {
        TextButton(onClick = {
          showSourceDialog = false
          picker.launchCamera()
        }) {
          Icon(Icons.Default.CameraAlt, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Aparat", color = accent)
        }
      },
      dismissButton = {
        TextButton(onClick = {
          showSourceDialog = false
          picker.launchGallery()
        }) {
          Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Galeria", color = accent)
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
          PhotoImportStep.CROP -> {
            val src = sourceBitmap
            if (src != null) {
              CropStep(
                bitmap = src,
                title = if (mode == PhotoImportMode.TABLE) "Przytnij do samej tabeli" else "Przytnij do samego wykresu",
                onRotate = { sourceBitmap = rotateBitmap(src, 90f) },
                onCancel = { closeAll() },
                onConfirm = { rect ->
                  val cropped = cropBitmap(src, rect)
                  croppedBitmap = cropped
                  if (mode == PhotoImportMode.TABLE) {
                    step = PhotoImportStep.OCR_RUNNING
                    scope.launch {
                      val result = runCatching {
                        val tokens = recognizeTokens(upscaleForOcr(cropped))
                        withContext(Dispatchers.Default) { PhotoTableParser.buildRows(tokens) }
                      }
                      previewRows = result.getOrDefault(emptyList())
                      previewError = when {
                        result.isFailure -> "Rozpoznawanie tekstu nie powiodło się: ${result.exceptionOrNull()?.message ?: "nieznany błąd"}"
                        previewRows.isEmpty() -> "Nie znaleziono liczb. Przytnij zdjęcie ciaśniej do tabeli albo zrób ostrzejsze zdjęcie przy lepszym świetle."
                        else -> null
                      }
                      step = PhotoImportStep.PREVIEW
                    }
                  } else {
                    step = PhotoImportStep.CHART
                  }
                }
              )
            }
          }
          PhotoImportStep.OCR_RUNNING -> {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              CircularProgressIndicator(color = TunerCyan)
              Spacer(Modifier.height(12.dp))
              Text("Odczytuję tabelę…", color = TextPrimary)
            }
          }
          PhotoImportStep.CHART -> {
            val bmp = croppedBitmap
            if (bmp != null) {
              ChartStep(
                bitmap = bmp,
                xLabel = xLabel,
                yLabel = yLabel,
                onBack = { step = PhotoImportStep.CROP },
                onDone = { points ->
                  previewRows = points.sortedBy { it.first }.map { listOf(it.first, it.second) }
                  previewError = null
                  step = PhotoImportStep.PREVIEW
                }
              )
            }
          }
          PhotoImportStep.PREVIEW -> {
            PreviewStep(
              sourceRows = previewRows,
              isTable = mode == PhotoImportMode.TABLE,
              errorText = previewError,
              xLabel = xLabel,
              yLabel = yLabel,
              initialInputUnit = inputUnit,
              initialOutputUnit = outputUnit,
              onBack = {
                step = if (mode == PhotoImportMode.TABLE) PhotoImportStep.CROP else PhotoImportStep.CHART
              },
              onCancel = { closeAll() },
              onInsert = { rows, inU, outU, replace ->
                onInsert(rows, inU, outU, replace)
                Toast.makeText(context, "Wstawiono ${rows.size} wierszy do tabeli.", Toast.LENGTH_SHORT).show()
                closeAll()
              }
            )
          }
        }
      }
    }
  }
}

/** Wybór zdjęcia z aparatu albo galerii, wspólny dla odczytu tabel i pinoutu. */
internal class PhotoPicker(
  val launchCamera: () -> Unit,
  val launchGallery: () -> Unit,
  val loading: Boolean
)

@Composable
internal fun rememberPhotoPicker(onBitmap: (Bitmap) -> Unit): PhotoPicker {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }
  var loading by remember { mutableStateOf(false) }

  fun startWith(uri: Uri) {
    loading = true
    scope.launch {
      val bmp = withContext(Dispatchers.IO) { runCatching { loadBitmap(context, uri) }.getOrNull() }
      loading = false
      if (bmp == null) {
        Toast.makeText(context, "Nie udało się otworzyć zdjęcia.", Toast.LENGTH_LONG).show()
      } else {
        onBitmap(bmp)
      }
    }
  }

  val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) startWith(uri)
  }
  val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
    val uriStr = pendingCameraUri
    if (ok && uriStr != null) startWith(Uri.parse(uriStr))
  }

  return PhotoPicker(
    launchCamera = {
      try {
        val dir = File(context.cacheDir, "photo_table").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri.toString()
        cameraLauncher.launch(uri)
      } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Brak aplikacji aparatu. Wybierz zdjęcie z galerii.", Toast.LENGTH_LONG).show()
      } catch (e: Exception) {
        Toast.makeText(context, "Nie udało się uruchomić aparatu: ${e.message}", Toast.LENGTH_LONG).show()
      }
    },
    launchGallery = {
      galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    },
    loading = loading
  )
}

@Composable
private fun ModeChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label) },
    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
    colors = FilterChipDefaults.filterChipColors(
      containerColor = DarkSurface,
      labelColor = TextSecondary,
      iconColor = TextSecondary,
      selectedContainerColor = TunerCyan.copy(alpha = 0.2f),
      selectedLabelColor = TunerCyan,
      selectedLeadingIconColor = TunerCyan
    )
  )
}

@Composable
internal fun StepTopBar(title: String, onBack: () -> Unit, backIsClose: Boolean = false, actions: @Composable () -> Unit = {}) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(DarkSurface)
      .padding(horizontal = 4.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    IconButton(onClick = onBack) {
      Icon(
        if (backIsClose) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = if (backIsClose) "Zamknij" else "Wstecz",
        tint = TextPrimary
      )
    }
    Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
    actions()
  }
}

/** Prostokąt, w którym obraz jest wyświetlany przy ContentScale.Fit. */
internal fun fitRect(containerW: Float, containerH: Float, imgW: Int, imgH: Int): Rect {
  val scale = min(containerW / imgW, containerH / imgH)
  val w = imgW * scale
  val h = imgH * scale
  val left = (containerW - w) / 2f
  val top = (containerH - h) / 2f
  return Rect(left, top, left + w, top + h)
}

// ---------------------------------------------------------------------------------------------
// Krok 1: przycięcie
// ---------------------------------------------------------------------------------------------

@Composable
internal fun CropStep(
  bitmap: Bitmap,
  title: String,
  onRotate: () -> Unit,
  onCancel: () -> Unit,
  onConfirm: (Rect) -> Unit
) {
  val image = remember(bitmap) { bitmap.asImageBitmap() }
  // Prostokąt przycięcia w ułamkach szerokości i wysokości obrazu (0..1)
  var crop by remember(bitmap) { mutableStateOf(Rect(0.05f, 0.05f, 0.95f, 0.95f)) }
  val handleRadiusPx = with(LocalDensity.current) { 36.dp.toPx() }

  Column(Modifier.fillMaxSize()) {
    StepTopBar(title = title, onBack = onCancel, backIsClose = true) {
      IconButton(onClick = onRotate) {
        Icon(Icons.Default.Rotate90DegreesCw, contentDescription = "Obróć", tint = TextPrimary)
      }
    }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedButton(onClick = { crop = Rect(0f, 0f, 1f, 1f) }, modifier = Modifier.weight(1f)) {
        Text("Całe zdjęcie", color = TextSecondary)
      }
      Button(
        onClick = { onConfirm(crop) },
        modifier = Modifier.weight(1f),
        colors = ButtonDefaults.buttonColors(containerColor = TunerCyan, contentColor = CarbonBlack)
      ) {
        Text("Dalej", fontWeight = FontWeight.Bold)
      }
    }
    Text(
      "Przeciągnij narożniki, żeby zostawić tylko potrzebny fragment. Krzywe zdjęcie obróć przyciskiem u góry.",
      color = TextSecondary,
      fontSize = 12.sp,
      lineHeight = 16.sp,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
    BoxWithConstraints(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(12.dp)
    ) {
      val density = LocalDensity.current
      val cw = with(density) { maxWidth.toPx() }
      val ch = with(density) { maxHeight.toPx() }
      val fit = fitRect(cw, ch, bitmap.width, bitmap.height)

      Image(image, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(bitmap, fit) {
            var handle = -1
            detectDragGestures(
              onDragStart = { pos ->
                val r = toScreen(crop, fit)
                val corners = listOf(r.topLeft, r.topRight, r.bottomLeft, r.bottomRight)
                val nearest = corners.withIndex().minBy { (it.value - pos).getDistance() }
                handle = when {
                  (nearest.value - pos).getDistance() <= handleRadiusPx -> nearest.index
                  r.contains(pos) -> 4
                  else -> -1
                }
              },
              onDrag = { change, drag ->
                change.consume()
                val dx = drag.x / fit.width
                val dy = drag.y / fit.height
                val minSize = 0.05f
                crop = when (handle) {
                  0 -> crop.copy(
                    left = (crop.left + dx).coerceIn(0f, crop.right - minSize),
                    top = (crop.top + dy).coerceIn(0f, crop.bottom - minSize)
                  )
                  1 -> crop.copy(
                    right = (crop.right + dx).coerceIn(crop.left + minSize, 1f),
                    top = (crop.top + dy).coerceIn(0f, crop.bottom - minSize)
                  )
                  2 -> crop.copy(
                    left = (crop.left + dx).coerceIn(0f, crop.right - minSize),
                    bottom = (crop.bottom + dy).coerceIn(crop.top + minSize, 1f)
                  )
                  3 -> crop.copy(
                    right = (crop.right + dx).coerceIn(crop.left + minSize, 1f),
                    bottom = (crop.bottom + dy).coerceIn(crop.top + minSize, 1f)
                  )
                  4 -> {
                    val mx = dx.coerceIn(-crop.left, 1f - crop.right)
                    val my = dy.coerceIn(-crop.top, 1f - crop.bottom)
                    crop.translate(mx, my)
                  }
                  else -> crop
                }
              }
            )
          }
      ) {
        val r = toScreen(crop, fit)
        val dim = Color.Black.copy(alpha = 0.55f)
        // Przyciemnienie poza prostokątem
        drawRect(dim, topLeft = Offset(fit.left, fit.top), size = Size(fit.width, r.top - fit.top))
        drawRect(dim, topLeft = Offset(fit.left, r.bottom), size = Size(fit.width, fit.bottom - r.bottom))
        drawRect(dim, topLeft = Offset(fit.left, r.top), size = Size(r.left - fit.left, r.height))
        drawRect(dim, topLeft = Offset(r.right, r.top), size = Size(fit.right - r.right, r.height))
        drawRect(TunerCyan, topLeft = r.topLeft, size = r.size, style = Stroke(width = 2.dp.toPx()))
        listOf(r.topLeft, r.topRight, r.bottomLeft, r.bottomRight).forEach {
          drawCircle(TunerCyan, radius = 9.dp.toPx(), center = it)
          drawCircle(CarbonBlack, radius = 4.dp.toPx(), center = it)
        }
      }
    }
  }
}

private fun toScreen(norm: Rect, fit: Rect) = Rect(
  fit.left + norm.left * fit.width,
  fit.top + norm.top * fit.height,
  fit.left + norm.right * fit.width,
  fit.top + norm.bottom * fit.height
)

// ---------------------------------------------------------------------------------------------
// Krok 2b: wykres
// ---------------------------------------------------------------------------------------------

private data class RefPoint(val px: Float, val py: Float, val x: Double, val y: Double)

@Composable
private fun ChartStep(
  bitmap: Bitmap,
  xLabel: String,
  yLabel: String,
  onBack: () -> Unit,
  onDone: (List<Pair<Double, Double>>) -> Unit
) {
  val image: ImageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
  val refs = remember(bitmap) { mutableStateListOf<RefPoint>() }
  val curve = remember(bitmap) { mutableStateListOf<Offset>() }
  var pendingTap by remember { mutableStateOf<Offset?>(null) }
  var logX by remember { mutableStateOf(false) }
  var logY by remember { mutableStateOf(false) }

  val calibration = if (refs.size == 2) {
    ChartCalibration(
      refs[0].px, refs[0].py, refs[0].x, refs[0].y,
      refs[1].px, refs[1].py, refs[1].x, refs[1].y,
      logX = logX, logY = logY
    )
  } else null
  val calibrationProblem = calibration?.problem()

  val instruction = when {
    refs.isEmpty() -> "Krok 1 z 3: stuknij punkt, którego obie wartości znasz, najlepiej przecięcie linii siatki w lewym dolnym rogu."
    refs.size == 1 -> "Krok 2 z 3: stuknij drugi taki punkt, jak najdalej od pierwszego, np. w prawym górnym rogu."
    calibrationProblem != null -> calibrationProblem
    else -> "Krok 3 z 3: stukaj kolejne punkty na krzywej (${curve.size} zaznaczone). Na końcu kliknij „Gotowe”."
  }

  Column(Modifier.fillMaxSize()) {
    StepTopBar(title = "Odczyt z wykresu", onBack = onBack) {
      if (refs.isNotEmpty()) {
        IconButton(onClick = { refs.clear(); curve.clear() }) {
          Icon(Icons.Default.RestartAlt, contentDescription = "Zacznij od nowa", tint = TextPrimary)
        }
      }
    }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedButton(
        onClick = {
          if (curve.isNotEmpty()) curve.removeAt(curve.lastIndex) else if (refs.isNotEmpty()) refs.removeAt(refs.lastIndex)
        },
        enabled = curve.isNotEmpty() || refs.isNotEmpty(),
        modifier = Modifier.weight(1f)
      ) {
        Text("Cofnij", color = TextSecondary)
      }
      Button(
        onClick = {
          val cal = calibration ?: return@Button
          onDone(curve.map { cal.valueAt(it.x, it.y) })
        },
        enabled = calibration != null && calibrationProblem == null && curve.size >= 2,
        modifier = Modifier.weight(1f),
        colors = ButtonDefaults.buttonColors(containerColor = TunerCyan, contentColor = CarbonBlack)
      ) {
        Text("Gotowe", fontWeight = FontWeight.Bold)
      }
    }
    Text(
      instruction,
      color = if (calibrationProblem != null) TuningRed else TextSecondary,
      fontSize = 12.sp,
      lineHeight = 16.sp,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilterChip(
        selected = logX, onClick = { logX = !logX },
        label = { Text("Oś X logarytmiczna", fontSize = 11.sp) },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TunerAmber.copy(alpha = 0.2f), selectedLabelColor = TunerAmber, labelColor = TextSecondary)
      )
      FilterChip(
        selected = logY, onClick = { logY = !logY },
        label = { Text("Oś Y logarytmiczna", fontSize = 11.sp) },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TunerAmber.copy(alpha = 0.2f), selectedLabelColor = TunerAmber, labelColor = TextSecondary)
      )
    }
    BoxWithConstraints(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(12.dp)
    ) {
      val density = LocalDensity.current
      val cw = with(density) { maxWidth.toPx() }
      val ch = with(density) { maxHeight.toPx() }
      val fit = fitRect(cw, ch, bitmap.width, bitmap.height)
      val scale = fit.width / bitmap.width

      Image(image, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(bitmap, fit) {
            detectTapGestures { pos ->
              if (!fit.contains(pos)) return@detectTapGestures
              val imgPt = Offset((pos.x - fit.left) / scale, (pos.y - fit.top) / scale)
              if (refs.size < 2) {
                pendingTap = imgPt
              } else {
                curve.add(imgPt)
              }
            }
          }
      ) {
        fun screen(p: Offset) = Offset(fit.left + p.x * scale, fit.top + p.y * scale)
        val arm = 14.dp.toPx()
        refs.forEach { r ->
          val c = screen(Offset(r.px, r.py))
          drawLine(TunerAmber, Offset(c.x - arm, c.y), Offset(c.x + arm, c.y), strokeWidth = 2.dp.toPx())
          drawLine(TunerAmber, Offset(c.x, c.y - arm), Offset(c.x, c.y + arm), strokeWidth = 2.dp.toPx())
          drawCircle(TunerAmber, radius = 6.dp.toPx(), center = c, style = Stroke(2.dp.toPx()))
        }
        curve.forEach { p ->
          drawCircle(TunerCyan, radius = 5.dp.toPx(), center = screen(p))
          drawCircle(CarbonBlack, radius = 2.dp.toPx(), center = screen(p))
        }
      }
    }
  }

  val tap = pendingTap
  if (tap != null) {
    var xText by remember(tap) { mutableStateOf("") }
    var yText by remember(tap) { mutableStateOf("") }
    val xVal = xText.replace(',', '.').toDoubleOrNull()
    val yVal = yText.replace(',', '.').toDoubleOrNull()
    AlertDialog(
      onDismissRequest = { pendingTap = null },
      containerColor = DarkSurfaceElevated,
      title = { Text("Wartości punktu ${refs.size + 1}", color = TextPrimary, fontWeight = FontWeight.Bold) },
      text = {
        Column {
          Text("Odczytaj z osi, jakie wartości ma zaznaczony punkt.", color = TextSecondary, fontSize = 12.sp)
          Spacer(Modifier.height(8.dp))
          NumberField(xText, { xText = it }, "X: $xLabel", TunerCyan)
          Spacer(Modifier.height(6.dp))
          NumberField(yText, { yText = it }, "Y: $yLabel", TunerAmber)
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            if (xVal != null && yVal != null) refs.add(RefPoint(tap.x, tap.y, xVal, yVal))
            pendingTap = null
          },
          enabled = xVal != null && yVal != null
        ) { Text("OK", color = TunerCyan) }
      },
      dismissButton = {
        TextButton(onClick = { pendingTap = null }) { Text("Anuluj", color = TextSecondary) }
      }
    )
  }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String, color: Color, modifier: Modifier = Modifier.fillMaxWidth()) {
  OutlinedTextField(
    value = value,
    onValueChange = onChange,
    label = { Text(label, fontSize = 12.sp) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = modifier,
    colors = OutlinedTextFieldDefaults.colors(
      focusedTextColor = color,
      unfocusedTextColor = color,
      focusedBorderColor = color,
      focusedLabelColor = color,
      cursorColor = color,
      focusedContainerColor = DarkSurface,
      unfocusedContainerColor = DarkSurface
    )
  )
}

// ---------------------------------------------------------------------------------------------
// Krok 3: podgląd i poprawki
// ---------------------------------------------------------------------------------------------

private val multipliers = listOf(1.0 to "×1", 1000.0 to "×1000", 0.001 to "×0,001")

@Composable
private fun PreviewStep(
  sourceRows: List<List<Double>>,
  isTable: Boolean,
  errorText: String?,
  xLabel: String,
  yLabel: String,
  initialInputUnit: String?,
  initialOutputUnit: String?,
  onBack: () -> Unit,
  onCancel: () -> Unit,
  onInsert: (List<PhotoTableRow>, String?, String?, Boolean) -> Unit
) {
  var transposed by remember(sourceRows) { mutableStateOf(isTable && PhotoTableParser.looksHorizontal(sourceRows)) }
  val rows = if (transposed) PhotoTableParser.transpose(sourceRows) else sourceRows
  val columnCount = rows.maxOfOrNull { it.size } ?: 0
  var xCol by remember(sourceRows, transposed) { mutableStateOf(0) }
  var yCol by remember(sourceRows, transposed) { mutableStateOf(if (columnCount > 1) 1 else 0) }
  var xMult by remember(sourceRows) { mutableStateOf(1.0) }
  var yMult by remember(sourceRows) { mutableStateOf(1.0) }
  var inUnit by remember { mutableStateOf(initialInputUnit ?: "") }
  var outUnit by remember { mutableStateOf(initialOutputUnit ?: "") }
  var replace by remember { mutableStateOf(true) }

  val editRows = remember(sourceRows) { mutableStateListOf<EditableRow>() }
  LaunchedEffect(sourceRows, transposed, xCol, yCol, xMult, yMult) {
    editRows.clear()
    rows.forEach { r ->
      val x = r.getOrNull(xCol)
      val y = r.getOrNull(yCol)
      if (x != null || y != null) {
        editRows.add(
          EditableRow(
            x = x?.let { PhotoTableParser.formatNumber(it * xMult) } ?: "",
            y = y?.let { PhotoTableParser.formatNumber(it * yMult) } ?: ""
          )
        )
      }
    }
  }

  val validRows = editRows.filter { it.x.isNotBlank() && it.y.isNotBlank() }

  Column(
    Modifier
      .fillMaxSize()
      .imePadding()
  ) {
    StepTopBar(title = "Sprawdź odczytane wartości", onBack = onBack)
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
          onInsert(
            validRows.map { PhotoTableRow(it.x.trim().replace(',', '.'), it.y.trim().replace(',', '.')) },
            if (initialInputUnit != null) inUnit.trim() else null,
            if (initialOutputUnit != null) outUnit.trim() else null,
            replace
          )
        },
        enabled = validRows.isNotEmpty(),
        modifier = Modifier.weight(1f),
        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen, contentColor = CarbonBlack)
      ) {
        Text("Wstaw (${validRows.size})", fontWeight = FontWeight.Bold)
      }
    }
    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
      if (errorText != null) {
        item {
          Text(errorText, color = TuningRed, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(bottom = 10.dp))
        }
      }
      item {
        Text(
          "Popraw źle odczytane liczby i usuń zbędne wiersze. Nic nie trafi do formularza, dopóki nie klikniesz „Wstaw”.",
          color = TextSecondary,
          fontSize = 12.sp,
          lineHeight = 16.sp
        )
        Spacer(Modifier.height(10.dp))
      }
      if (isTable && sourceRows.isNotEmpty()) {
        item {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
              checked = transposed,
              onCheckedChange = { transposed = it },
              colors = CheckboxDefaults.colors(checkedColor = TunerCyan)
            )
            Text("Tabela ułożona poziomo (zamień wiersze z kolumnami)", color = TextPrimary, fontSize = 12.sp)
          }
        }
        if (columnCount > 2) {
          item {
            Text("Rozpoznano $columnCount kolumn liczb. Wybierz, które wstawić:", color = TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            ColumnPicker("X ($xLabel)", columnCount, xCol, TunerCyan) { xCol = it }
            ColumnPicker("Y ($yLabel)", columnCount, yCol, TunerAmber) { yCol = it }
          }
        }
      }
      if (sourceRows.isNotEmpty()) {
        item {
          MultiplierPicker("Mnożnik X", xMult, TunerCyan) { xMult = it }
          MultiplierPicker("Mnożnik Y (np. kΩ → Ω: ×1000)", yMult, TunerAmber) { yMult = it }
        }
      }
      if (initialInputUnit != null || initialOutputUnit != null) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            if (initialInputUnit != null) {
              OutlinedTextField(
                value = inUnit, onValueChange = { inUnit = it }, singleLine = true,
                label = { Text("Jednostka X", fontSize = 12.sp) }, modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedContainerColor = DarkSurface, unfocusedContainerColor = DarkSurface)
              )
            }
            if (initialOutputUnit != null) {
              OutlinedTextField(
                value = outUnit, onValueChange = { outUnit = it }, singleLine = true,
                label = { Text("Jednostka Y", fontSize = 12.sp) }, modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, focusedContainerColor = DarkSurface, unfocusedContainerColor = DarkSurface)
              )
            }
          }
        }
      }
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .background(DarkSurfaceVariant, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
          Text(xLabel, color = TunerCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
          Text(yLabel, color = TunerAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
          Spacer(Modifier.width(40.dp))
        }
        Spacer(Modifier.height(4.dp))
      }
      itemsIndexed(editRows, key = { _, r -> r.id }) { idx, r ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          CompactNumberField(r.x, { v -> editRows[idx] = r.copy(x = v) }, TunerCyan, Modifier.weight(1f))
          CompactNumberField(r.y, { v -> editRows[idx] = r.copy(y = v) }, TunerAmber, Modifier.weight(1f))
          IconButton(onClick = { editRows.removeAt(idx) }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Usuń wiersz", tint = TuningRed, modifier = Modifier.size(18.dp))
          }
        }
      }
      item {
        TextButton(onClick = { editRows.add(EditableRow(x = "", y = "")) }) {
          Text("+ Dodaj wiersz ręcznie", color = TunerCyan, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(
            checked = replace,
            onCheckedChange = { replace = it },
            colors = CheckboxDefaults.colors(checkedColor = TunerCyan)
          )
          Text(
            if (replace) "Zastąp obecne wiersze tabeli" else "Dopisz na końcu tabeli",
            color = TextPrimary,
            fontSize = 12.sp
          )
        }
      }
    }
  }
}

@Composable
internal fun CompactNumberField(value: String, onChange: (String) -> Unit, color: Color, modifier: Modifier) {
  OutlinedTextField(
    value = value,
    onValueChange = onChange,
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = modifier,
    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedTextColor = color,
      unfocusedTextColor = color,
      focusedBorderColor = color,
      unfocusedBorderColor = BorderStroke,
      cursorColor = color,
      focusedContainerColor = DarkSurface,
      unfocusedContainerColor = DarkSurface
    )
  )
}

@Composable
private fun ColumnPicker(label: String, count: Int, selected: Int, color: Color, onSelect: (Int) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
    Text(label, color = color, fontSize = 12.sp, modifier = Modifier.width(110.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      (0 until min(count, 6)).forEach { i ->
        FilterChip(
          selected = selected == i,
          onClick = { onSelect(i) },
          label = { Text("${i + 1}", fontSize = 11.sp) },
          colors = FilterChipDefaults.filterChipColors(selectedContainerColor = color.copy(alpha = 0.2f), selectedLabelColor = color, labelColor = TextSecondary)
        )
      }
    }
  }
}

@Composable
private fun MultiplierPicker(label: String, selected: Double, color: Color, onSelect: (Double) -> Unit) {
  Column(Modifier.padding(vertical = 2.dp)) {
    Text(label, color = TextSecondary, fontSize = 11.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      multipliers.forEach { (m, text) ->
        FilterChip(
          selected = abs(selected - m) < 1e-12,
          onClick = { onSelect(m) },
          label = { Text(text, fontSize = 11.sp) },
          colors = FilterChipDefaults.filterChipColors(selectedContainerColor = color.copy(alpha = 0.2f), selectedLabelColor = color, labelColor = TextSecondary)
        )
      }
    }
  }
}

// ---------------------------------------------------------------------------------------------
// Obróbka obrazu i rozpoznawanie tekstu
// ---------------------------------------------------------------------------------------------

/** Wczytuje zdjęcie zmniejszone do rozsądnego rozmiaru i obrócone zgodnie z EXIF. */
internal fun loadBitmap(context: Context, uri: Uri, maxDim: Int = 2600): Bitmap? {
  val resolver = context.contentResolver
  val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
  if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
  var sample = 1
  while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
  val opts = BitmapFactory.Options().apply { inSampleSize = sample }
  val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
  val rotation = runCatching {
    resolver.openInputStream(uri)?.use { input ->
      when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
      }
    } ?: 0f
  }.getOrDefault(0f)
  return if (rotation != 0f) rotateBitmap(bmp, rotation) else bmp
}

internal fun rotateBitmap(src: Bitmap, degrees: Float): Bitmap {
  val m = Matrix().apply { postRotate(degrees) }
  return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
}

internal fun cropBitmap(src: Bitmap, norm: Rect): Bitmap {
  val x = (norm.left * src.width).roundToInt().coerceIn(0, src.width - 1)
  val y = (norm.top * src.height).roundToInt().coerceIn(0, src.height - 1)
  val w = ((norm.right - norm.left) * src.width).roundToInt().coerceIn(1, src.width - x)
  val h = ((norm.bottom - norm.top) * src.height).roundToInt().coerceIn(1, src.height - y)
  return Bitmap.createBitmap(src, x, y, w, h)
}

/** Małe wycinki powiększamy, bo ML Kit słabo czyta znaki niższe niż ok. 16 pikseli. */
internal fun upscaleForOcr(src: Bitmap): Bitmap {
  val target = 1600
  if (src.width >= target) return src
  val factor = min(3f, target.toFloat() / src.width)
  return Bitmap.createScaledBitmap(src, (src.width * factor).roundToInt(), (src.height * factor).roundToInt(), true)
}

/** Rozpoznaje słowa na obrazie na telefonie (Google ML Kit, model wbudowany w aplikację). */
internal suspend fun recognizeTokens(bitmap: Bitmap): List<OcrToken> = suspendCancellableCoroutine { cont ->
  val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
  recognizer.process(InputImage.fromBitmap(bitmap, 0))
    .addOnSuccessListener { text ->
      val tokens = buildList {
        for (block in text.textBlocks) {
          for (line in block.lines) {
            for (el in line.elements) {
              val box = el.boundingBox ?: continue
              add(OcrToken(el.text, box.left.toFloat(), box.top.toFloat(), box.right.toFloat(), box.bottom.toFloat()))
            }
          }
        }
      }
      recognizer.close()
      if (cont.isActive) cont.resume(tokens)
    }
    .addOnFailureListener { e ->
      recognizer.close()
      if (cont.isActive) cont.resumeWithException(e)
    }
}
