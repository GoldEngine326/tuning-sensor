package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.schematics.Schematic
import com.example.ui.schematics.SchematicCanvas
import com.example.ui.schematics.SchematicPalette
import com.example.ui.schematics.WiringContent
import com.example.ui.schematics.drawSchematic
import com.example.ui.schematics.rememberMeasuredTexts
import com.example.ui.theme.BorderStroke
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TunerAmber
import com.example.ui.theme.TuningRed

/**
 * Dział „Schematy elektryczne”: lista grup (zasilanie, przekaźniki, wtryski i cewki, czujniki, ETB,
 * przekroje, zasady), a po wejściu w grupę jej schemat z opisem.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WiringSchematicsScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
  var fullscreen by rememberSaveable { mutableStateOf<String?>(null) }
  val groups = WiringContent.groups
  val selectedIndex = groups.indexOfFirst { it.id == selectedId }
  val selected = groups.getOrNull(selectedIndex)

  BackHandler {
    if (selected != null) selectedId = null else onBack()
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = CarbonBlack,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface, titleContentColor = TextPrimary),
        navigationIcon = {
          IconButton(onClick = { if (selected != null) selectedId = null else onBack() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć", tint = TextPrimary)
          }
        },
        title = {
          Column {
            Text(
              text = selected?.let { g -> (g.number?.let { "$it. " } ?: "") + g.navLabel } ?: "Schematy elektryczne",
              fontWeight = FontWeight.Black,
              style = MaterialTheme.typography.titleMedium
            )
            Text(
              text = if (selected != null) "Schematy elektryczne" else "Instalacja pod sterownik standalone",
              fontSize = 11.sp,
              color = TextSecondary
            )
          }
        }
      )
    }
  ) { inner ->
    // Osobny stan przewijania dla listy i każdej grupy, żeby nowa grupa otwierała się od góry.
    val scroll = key(selectedId) { rememberScrollState() }
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(inner)
        .verticalScroll(scroll)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (selected == null) {
        GroupList(onOpen = { selectedId = it })
      } else {
        GroupDetail(selected, onFullscreen = { fullscreen = selected.id })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          val prev = groups.getOrNull(selectedIndex - 1)
          val next = groups.getOrNull(selectedIndex + 1)
          if (prev != null) {
            TextButton(onClick = { selectedId = prev.id }) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = TextSecondary)
              Text(prev.navLabel, color = TextSecondary)
            }
          } else Spacer(Modifier.width(1.dp))
          if (next != null) {
            TextButton(onClick = { selectedId = next.id }) {
              Text(next.navLabel, color = TextSecondary)
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
            }
          }
        }
      }
    }
  }

  val fsGroup = groups.firstOrNull { it.id == fullscreen }
  val fsDiagram = fsGroup?.diagram?.invoke()
  if (fsGroup != null && fsDiagram != null) {
    ZoomableSchematicDialog(
      title = (fsGroup.number?.let { "$it. " } ?: "") + fsGroup.title,
      schematic = fsDiagram,
      onDismiss = { fullscreen = null }
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupList(onOpen: (String) -> Unit) {
  Card {
    Box(Modifier.fillMaxWidth().height(4.dp).background(TuningRed, RoundedCornerShape(2.dp)))
    Text(WiringContent.TITLE, fontWeight = FontWeight.Black, fontSize = 22.sp, lineHeight = 26.sp, color = TextPrimary)
    Text(WiringContent.LEAD, fontSize = 14.sp, color = TextSecondary)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      WiringContent.legend.forEach { item ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          LegendSwatch(item.color, item.dashed)
          Spacer(Modifier.width(6.dp))
          Text(item.label, fontSize = 12.sp, color = TextPrimary)
        }
      }
    }
    Text(WiringContent.HINT, fontSize = 12.sp, color = TextMuted)
  }

  WiringContent.groups.forEach { g ->
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(DarkSurface)
        .border(1.dp, BorderStroke, RoundedCornerShape(12.dp))
        .clickable { onOpen(g.id) }
        .padding(14.dp)
        .testTag("wiring_group_${g.id}"),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .background(if (g.number != null) TuningRed else DarkSurfaceVariant, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = g.number ?: if (g.kind == WiringContent.Kind.TABLE) "mm²" else "!",
          color = Color.White,
          fontWeight = FontWeight.Black,
          fontSize = if (g.number != null) 16.sp else 11.sp
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(Modifier.weight(1f)) {
        Text(g.navLabel, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 15.sp)
        Text(g.title, color = TextSecondary, fontSize = 12.sp)
      }
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
    }
  }

  Text(WiringContent.DISCLAIMER, fontSize = 12.sp, color = TextMuted)
}

@Composable
private fun LegendSwatch(color: Color, dashed: Boolean) {
  Canvas(Modifier.size(width = 26.dp, height = 8.dp)) {
    val y = size.height / 2f
    drawLine(
      color = color,
      start = Offset(0f, y),
      end = Offset(size.width, y),
      strokeWidth = if (dashed) 2.dp.toPx() else 4.dp.toPx(),
      pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())) else null
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupDetail(g: WiringContent.Group, onFullscreen: () -> Unit) {
  Row(verticalAlignment = Alignment.Top) {
    if (g.number != null) {
      Text(g.number, color = TuningRed, fontWeight = FontWeight.Black, fontSize = 22.sp)
      Spacer(Modifier.width(8.dp))
    }
    Text(g.title, color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 22.sp, lineHeight = 26.sp)
  }
  if (g.intro.isNotEmpty()) Text(g.intro, color = TextSecondary, fontSize = 14.sp)

  when (g.kind) {
    WiringContent.Kind.DIAGRAM -> {
      val diagram = g.diagram() ?: return
      Column(
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .border(1.dp, BorderStroke, RoundedCornerShape(10.dp))
          .background(SchematicPalette.bg)
      ) {
        InlineSchematic(diagram, onFullscreen)
        Row(
          Modifier
            .fillMaxWidth()
            .background(DarkSurface)
            .padding(horizontal = 8.dp),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(onClick = onFullscreen, modifier = Modifier.testTag("wiring_fullscreen")) {
            Icon(Icons.Default.Fullscreen, contentDescription = null, tint = TunerAmber)
            Spacer(Modifier.width(6.dp))
            Text("Pełny ekran i powiększanie", color = TunerAmber, fontSize = 13.sp)
          }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderStroke))
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          g.notes.forEach { Bullet(it) }
        }
      }
    }
    WiringContent.Kind.TABLE -> {
      WiringContent.wireTable.forEach { r ->
        Card {
          Text(r.circuit, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LabeledValue("Przekrój", r.gauge)
            LabeledValue("Bezpiecznik", r.fuse)
          }
          if (r.notes.isNotEmpty()) Text(r.notes, color = TextSecondary, fontSize = 12.sp)
        }
      }
    }
    WiringContent.Kind.RULES -> {
      Card {
        WiringContent.rules.forEach { Bullet(it) }
      }
      Row(Modifier.fillMaxWidth()) {
        Box(Modifier.width(3.dp).height(84.dp).background(TuningRed))
        Spacer(Modifier.width(12.dp))
        Text(WiringContent.DISCLAIMER, color = TextMuted, fontSize = 13.sp)
      }
    }
  }
}

/** Schemat w szerokości co najmniej 720 dp (jak w oryginale), z przewijaniem w bok na telefonie. */
@Composable
private fun InlineSchematic(s: Schematic, onOpen: () -> Unit) {
  BoxWithConstraints(Modifier.fillMaxWidth()) {
    val w = if (maxWidth < 720.dp) 720.dp else maxWidth
    val h = w * (s.height / s.width)
    Box(
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
    ) {
      SchematicCanvas(
        schematic = s,
        modifier = Modifier
          .width(w)
          .height(h)
          .padding(4.dp)
          .pointerInput(s) { detectTapGestures(onDoubleTap = { onOpen() }) }
      )
    }
  }
}

@Composable
private fun ZoomableSchematicDialog(title: String, schematic: Schematic, onDismiss: () -> Unit) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
  ) {
    val texts = rememberMeasuredTexts(schematic)
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    Box(
      Modifier
        .fillMaxSize()
        .background(SchematicPalette.bg)
    ) {
      Canvas(
        Modifier
          .fillMaxSize()
          .pointerInput(schematic) {
            detectTransformGestures { centroid, gesturePan, gestureZoom, _ ->
              val newZoom = (zoom * gestureZoom).coerceIn(1f, 8f)
              val k = newZoom / zoom
              pan = centroid - (centroid - pan) * k + gesturePan
              zoom = newZoom
            }
          }
          .pointerInput(schematic) {
            detectTapGestures(onDoubleTap = { tap ->
              if (zoom > 1.01f) {
                zoom = 1f; pan = Offset.Zero
              } else {
                val k = 2.5f
                pan = tap - (tap - pan) * k
                zoom = k
              }
            })
          }
          .testTag("wiring_zoom_canvas")
      ) {
        val fit = minOf(size.width / schematic.width, size.height / schematic.height)
        val base = Offset((size.width - schematic.width * fit) / 2f, (size.height - schematic.height * fit) / 2f)
        drawSchematic(schematic, texts, fit * zoom, base * zoom + pan)
      }
      Row(
        Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .background(DarkSurface.copy(alpha = 0.85f))
          .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Zamknij", tint = TextPrimary)
        }
        Column(Modifier.weight(1f)) {
          Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
          Text("Powiększ dwoma palcami, dwuklik: przybliż / cofnij. Obróć telefon dla większego widoku.", color = TextMuted, fontSize = 11.sp)
        }
      }
    }
  }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(DarkSurface)
      .border(1.dp, BorderStroke, RoundedCornerShape(12.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) { content() }
}

@Composable
private fun Bullet(text: String) {
  Row {
    Text("•", color = TuningRed, fontWeight = FontWeight.Black, fontSize = 14.sp)
    Spacer(Modifier.width(8.dp))
    Text(text, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
  }
}

@Composable
private fun LabeledValue(label: String, value: String) {
  Column {
    Text(label, color = TextMuted, fontSize = 11.sp)
    Text(value, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
  }
}
