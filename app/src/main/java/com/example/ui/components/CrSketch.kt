package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TunerAmber
import com.example.ui.theme.TunerCyan
import com.example.ui.theme.TuningRed

private val HeadColor = Color(0xFF5A6275)
private val BlockColor = Color(0xFF454C5C)
private val GasColor = Color(0xFF1A1E28)
private val PistonColor = Color(0xFF8A93A6)
private val RodColor = Color(0xFF737C90)
private val WaterColor = Color(0xFF2C3A52)
private val MetalColor = Color(0xFFC9CED8)

/**
 * Stały szkic przekroju silnika: głowica (zawory, świeca, komora spalania), uszczelki,
 * blok z cylindrem i tłok z korbowodem. Rysunek jest zawsze taki sam, zmienia się tylko
 * podpis wymiaru.
 *
 * @param addPlate true: dodatkowa uszczelka z płytą dekompresyjną (obniżenie CR),
 *   false: brak płyty, zaznaczone planowanie bloku (podniesienie CR).
 * @param dimensionLabel podpis wymiaru, np. „+2.35 mm”.
 */
@Composable
fun CrSketch(addPlate: Boolean, dimensionLabel: String, modifier: Modifier = Modifier) {
  val measurer = rememberTextMeasurer()
  val description = if (addPlate) {
    "Szkic: głowica, dodatkowa uszczelka z płytą dekompresyjną, obecna uszczelka, blok z tłokiem. Wysokość zestawu $dimensionLabel"
  } else {
    "Szkic: głowica, uszczelka, blok z tłokiem i zaznaczonym planowaniem $dimensionLabel"
  }
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(310.dp)
      .testTag(if (addPlate) "cr_sketch_plate" else "cr_sketch_milling")
      .semantics { contentDescription = description }
  ) {
    drawSketch(measurer, addPlate, dimensionLabel)
  }
}

private fun DrawScope.drawSketch(measurer: TextMeasurer, plate: Boolean, dimText: String) {
  fun d(v: Float) = v.dp.toPx()

  drawRect(DarkSurface)
  val w = size.width
  val h = size.height
  val left = w * 0.25f
  val right = w * 0.71f
  val sw = right - left
  val bore = sw * 0.56f
  val boreL = left + (sw - bore) / 2
  val boreR = boreL + bore
  val cx = (left + right) / 2
  val gasketL = boreL - bore * 0.03f
  val gasketR = boreR + bore * 0.03f

  val top = d(8f)
  val deck = d(160f)
  val headB: Float
  val g1: Float // spód dodatkowej uszczelki (wariant z płytą)
  val plateB: Float // spód płyty (wariant z płytą)
  val gasketB: Float
  if (plate) {
    headB = d(120f); g1 = d(126f); plateB = d(154f); gasketB = d(160f)
  } else {
    headB = d(132f); g1 = 0f; plateB = 0f; gasketB = d(138f)
  }

  // ---------- Głowica ----------
  drawRect(HeadColor, Offset(left, top), Size(sw, headB - top))
  val roof = headB - d(22f)
  val vx1 = boreL + bore * 0.27f
  val vx2 = boreR - bore * 0.27f
  val vw = bore * 0.24f
  // kanały dolotowy i wydechowy
  drawPoly(GasColor, listOf(Offset(left, top + d(40f)), Offset(vx1 + vw / 2, roof), Offset(vx1 - vw / 2, roof), Offset(left, top + d(62f))))
  drawPoly(GasColor, listOf(Offset(right, top + d(40f)), Offset(vx2 - vw / 2, roof), Offset(vx2 + vw / 2, roof), Offset(right, top + d(62f))))
  // komora spalania (dach dwuspadowy)
  drawPoly(GasColor, listOf(Offset(boreL, headB), Offset(boreL + bore * 0.14f, roof), Offset(boreR - bore * 0.14f, roof), Offset(boreR, headB)))
  // zawory ze sprężynami
  for (vx in listOf(vx1, vx2)) {
    drawLine(MetalColor, Offset(vx, roof), Offset(vx, top + d(4f)), d(3f))
    drawPoly(MetalColor, listOf(Offset(vx - vw / 2, roof + d(4f)), Offset(vx + vw / 2, roof + d(4f)), Offset(vx + d(2f), roof - d(2f)), Offset(vx - d(2f), roof - d(2f))))
    for (i in 0 until 6) {
      val xa = if (i % 2 == 1) vx - d(6f) else vx + d(6f)
      val xb = if (i % 2 == 1) vx + d(6f) else vx - d(6f)
      drawLine(TextSecondary, Offset(xa, top + d(8f + i * 3.5f)), Offset(xb, top + d(8f + (i + 1) * 3.5f)), d(1.2f))
    }
  }
  // świeca zapłonowa
  drawRect(MetalColor, Offset(cx - d(4f), top), Size(d(8f), roof - top - d(6f)))
  drawRect(TextSecondary, Offset(cx - d(6f), top), Size(d(12f), d(12f)))
  drawLine(MetalColor, Offset(cx, roof - d(6f)), Offset(cx, roof + d(3f)), d(2f))

  // ---------- Uszczelki / płyta (z otworem cylindra) ----------
  fun layer(y1: Float, y2: Float, color: Color) {
    drawRect(color, Offset(left, y1), Size(gasketL - left, y2 - y1))
    drawRect(color, Offset(gasketR, y1), Size(right - gasketR, y2 - y1))
    drawRect(GasColor, Offset(gasketL, y1), Size(gasketR - gasketL, y2 - y1))
  }
  val dimTop: Float
  val dimBottom: Float
  val dimColor: Color
  if (plate) {
    layer(headB, g1, TunerCyan)
    layer(g1, plateB, TunerCyan)
    drawLine(DarkSurface, Offset(left, g1), Offset(gasketL, g1), d(1f))
    drawLine(DarkSurface, Offset(gasketR, g1), Offset(right, g1), d(1f))
    layer(plateB, gasketB, TunerAmber)
    dimTop = headB; dimBottom = plateB; dimColor = TunerCyan
  } else {
    layer(headB, gasketB, TunerAmber)
    // materiał zbierany z bloku: kreskowanie i przerywany obrys
    for ((x1, x2) in listOf(left to boreL, boreR to right)) {
      drawRect(TuningRed.copy(alpha = 0.18f), Offset(x1, gasketB), Size(x2 - x1, deck - gasketB))
      var x = x1
      while (x < x2) {
        val xe = (x + (deck - gasketB)).coerceAtMost(x2)
        drawLine(TuningRed.copy(alpha = 0.6f), Offset(x, deck), Offset(xe, deck - (xe - x)), d(1f))
        x += d(8f)
      }
      drawRect(
        TuningRed, Offset(x1, gasketB), Size(x2 - x1, deck - gasketB),
        style = Stroke(width = d(1.5f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(d(6f), d(5f))))
      )
    }
    drawRect(GasColor, Offset(boreL, gasketB), Size(bore, deck - gasketB))
    dimTop = gasketB; dimBottom = deck; dimColor = TuningRed
  }

  // ---------- Blok z cylindrem ----------
  drawRect(BlockColor, Offset(left, deck), Size(sw, h - deck))
  val wall = (sw - bore) / 2
  for (x1 in listOf(left, boreR)) {
    drawRect(WaterColor, Offset(x1 + wall * 0.28f, deck + d(14f)), Size(wall * 0.44f, h - deck - d(14f)))
  }
  drawRect(GasColor, Offset(boreL, deck), Size(bore, h - deck))

  // ---------- Tłok z korbowodem ----------
  val pTop = deck + d(8f)
  val pL = boreL + d(2f)
  val pW = bore - d(4f)
  drawRect(PistonColor, Offset(pL, pTop), Size(pW, d(62f)))
  for (dy in listOf(6f, 11f, 16f)) {
    drawLine(GasColor, Offset(pL, pTop + d(dy)), Offset(pL + pW, pTop + d(dy)), d(1.5f))
  }
  val pinY = pTop + d(38f)
  drawPoly(RodColor, listOf(Offset(cx - d(8f), pinY), Offset(cx + d(8f), pinY), Offset(cx + d(13f), h), Offset(cx - d(13f), h)))
  drawCircle(MetalColor, d(9f), Offset(cx, pinY))
  drawCircle(RodColor, d(4f), Offset(cx, pinY))

  // ---------- Podpisy ----------
  val lx = w * 0.23f
  label(measurer, "głowica", lx, (top + headB) / 2, TextSecondary)
  if (plate) {
    label(measurer, "+ uszczelka", lx, (headB + g1) / 2, TunerCyan)
    label(measurer, "płyta", lx, (g1 + plateB) / 2 + d(2f), TunerCyan)
    label(measurer, "uszczelka", lx, (plateB + gasketB) / 2 + d(4f), TunerAmber)
  } else {
    label(measurer, "uszczelka", lx, (headB + gasketB) / 2 - d(2f), TunerAmber)
    label(measurer, "planowanie", lx, (gasketB + deck) / 2 + d(3f), TuningRed)
  }
  label(measurer, "tłok", lx, pTop + d(25f), TextSecondary)
  label(measurer, "blok", lx, deck + d(110f), TextSecondary)

  // ---------- Wymiar ----------
  dimension(measurer, w * 0.75f, right, dimTop, dimBottom, dimText, dimColor)
}

private fun DrawScope.drawPoly(color: Color, pts: List<Offset>) {
  val path = Path().apply {
    moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
    close()
  }
  drawPath(path, color)
}

/** Podpis warstwy wyrównany do prawej krawędzi [rightX], wyśrodkowany w pionie na [centerY]. */
private fun DrawScope.label(measurer: TextMeasurer, text: String, rightX: Float, centerY: Float, color: Color) {
  val layout = measurer.measure(text, TextStyle(fontSize = 10.sp, color = color))
  val x = (rightX - layout.size.width).coerceAtLeast(2.dp.toPx())
  drawText(layout, topLeft = Offset(x, centerY - layout.size.height / 2f))
}

/** Pionowy wymiar ze strzałkami, liniami pomocniczymi od szkicu i podpisem. */
private fun DrawScope.dimension(
  measurer: TextMeasurer,
  x: Float,
  fromX: Float,
  y1: Float,
  y2: Float,
  text: String,
  color: Color
) {
  val stroke = 1.5.dp.toPx()
  val a = 4.dp.toPx()
  val tick = 6.dp.toPx()
  drawLine(color.copy(alpha = 0.5f), Offset(fromX, y1), Offset(x + tick, y1), 1.dp.toPx())
  drawLine(color.copy(alpha = 0.5f), Offset(fromX, y2), Offset(x + tick, y2), 1.dp.toPx())
  drawLine(color, Offset(x, y1), Offset(x, y2), stroke)
  drawLine(color, Offset(x, y1), Offset(x - a, y1 + a), stroke)
  drawLine(color, Offset(x, y1), Offset(x + a, y1 + a), stroke)
  drawLine(color, Offset(x, y2), Offset(x - a, y2 - a), stroke)
  drawLine(color, Offset(x, y2), Offset(x + a, y2 - a), stroke)
  val layout = measurer.measure(text, TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary))
  val tx = (x + tick).coerceAtMost(size.width - layout.size.width - 2.dp.toPx())
  drawText(layout, topLeft = Offset(tx, (y1 + y2) / 2 - layout.size.height / 2f))
}
