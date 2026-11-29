package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
private val BoreColor = Color(0xFF1A1E28)
private val PistonColor = Color(0xFF8A93A6)

/**
 * Stały szkic przekroju silnika (głowica, uszczelki, blok). Rysunek jest zawsze taki sam,
 * zmienia się tylko podpis wymiaru.
 *
 * @param addPlate true: dodatkowa uszczelka z płytą dekompresyjną (obniżenie CR),
 *   false: brak płyty, zaznaczone planowanie bloku (podniesienie CR).
 * @param dimensionLabel podpis wymiaru, np. „+2.35 mm”.
 */
@Composable
fun CrSketch(addPlate: Boolean, dimensionLabel: String, modifier: Modifier = Modifier) {
  val measurer = rememberTextMeasurer()
  val description = if (addPlate) {
    "Szkic: głowica, dodatkowa uszczelka z płytą dekompresyjną, obecna uszczelka, blok. Wysokość zestawu $dimensionLabel"
  } else {
    "Szkic: głowica, uszczelka, blok z zaznaczonym planowaniem $dimensionLabel"
  }
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(200.dp)
      .testTag(if (addPlate) "cr_sketch_plate" else "cr_sketch_milling")
      .semantics { contentDescription = description }
  ) {
    drawRect(DarkSurface)
    val w = size.width
    val left = w * 0.36f
    val right = w * 0.70f
    val stackW = right - left
    val top = 10.dp.toPx()
    val gasket = 6.dp.toPx()

    if (addPlate) {
      val headBottom = 62.dp.toPx()
      val extraGasketBottom = headBottom + gasket
      val plateBottom = extraGasketBottom + 20.dp.toPx()
      val gasketBottom = plateBottom + gasket
      val blockBottom = size.height - 8.dp.toPx()

      drawHead(left, top, stackW, headBottom - top)
      drawRect(TunerCyan.copy(alpha = 0.55f), Offset(left, headBottom), Size(stackW, gasket))
      drawRect(TunerCyan, Offset(left, extraGasketBottom), Size(stackW, plateBottom - extraGasketBottom))
      drawRect(TunerAmber, Offset(left, plateBottom), Size(stackW, gasket))
      drawBlock(left, gasketBottom, stackW, blockBottom - gasketBottom)

      label(measurer, "głowica", (top + headBottom) / 2)
      label(measurer, "+ uszczelka", headBottom + gasket / 2, TunerCyan)
      label(measurer, "płyta", (extraGasketBottom + plateBottom) / 2, TunerCyan)
      label(measurer, "uszczelka", plateBottom + gasket / 2, TunerAmber)
      label(measurer, "blok", (gasketBottom + blockBottom) / 2)

      dimension(measurer, w * 0.75f, headBottom, plateBottom, dimensionLabel, TunerCyan)
    } else {
      val headBottom = 70.dp.toPx()
      val gasketBottom = headBottom + gasket
      val millBottom = gasketBottom + 16.dp.toPx()
      val blockBottom = size.height - 8.dp.toPx()

      drawHead(left, top, stackW, headBottom - top)
      drawRect(TunerAmber, Offset(left, headBottom), Size(stackW, gasket))
      // Zbierany materiał bloku: przerywany obrys z kreskowaniem
      drawRect(TuningRed.copy(alpha = 0.18f), Offset(left, gasketBottom), Size(stackW, millBottom - gasketBottom))
      val step = 8.dp.toPx()
      var x = left
      while (x < right) {
        val x2 = (x + (millBottom - gasketBottom)).coerceAtMost(right)
        drawLine(TuningRed.copy(alpha = 0.6f), Offset(x, millBottom), Offset(x2, millBottom - (x2 - x)), 1.dp.toPx())
        x += step
      }
      drawRect(
        TuningRed,
        Offset(left, gasketBottom),
        Size(stackW, millBottom - gasketBottom),
        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
      )
      drawBlock(left, millBottom, stackW, blockBottom - millBottom)

      label(measurer, "głowica", (top + headBottom) / 2)
      label(measurer, "uszczelka", headBottom + gasket / 2, TunerAmber)
      label(measurer, "planowanie", (gasketBottom + millBottom) / 2, TuningRed)
      label(measurer, "blok", (millBottom + blockBottom) / 2)

      dimension(measurer, w * 0.75f, gasketBottom, millBottom, dimensionLabel, TuningRed)
    }
  }
}

private fun DrawScope.drawHead(left: Float, top: Float, width: Float, height: Float) {
  drawRect(HeadColor, Offset(left, top), Size(width, height))
  // komora spalania w głowicy
  val cw = width * 0.40f
  val ch = height * 0.35f
  drawArc(
    color = BoreColor,
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = true,
    topLeft = Offset(left + (width - cw) / 2, top + height - ch),
    size = Size(cw, ch * 2)
  )
}

private fun DrawScope.drawBlock(left: Float, top: Float, width: Float, height: Float) {
  drawRect(BlockColor, Offset(left, top), Size(width, height))
  val boreW = width * 0.50f
  val boreLeft = left + (width - boreW) / 2
  drawRect(BoreColor, Offset(boreLeft, top), Size(boreW, height))
  val pistonTop = top + height * 0.25f
  drawRect(PistonColor, Offset(boreLeft + 2.dp.toPx(), pistonTop), Size(boreW - 4.dp.toPx(), height - (pistonTop - top)))
}

/** Podpis warstwy z lewej strony szkicu, wyśrodkowany w pionie na [centerY]. */
private fun DrawScope.label(measurer: TextMeasurer, text: String, centerY: Float, color: Color = TextSecondary) {
  val layout = measurer.measure(text, TextStyle(fontSize = 10.sp, color = color))
  val x = (size.width * 0.34f - layout.size.width).coerceAtLeast(2.dp.toPx())
  drawText(layout, topLeft = Offset(x, centerY - layout.size.height / 2f))
}

/** Pionowy wymiar z kreskami granicznymi i podpisem. */
private fun DrawScope.dimension(
  measurer: TextMeasurer,
  x: Float,
  y1: Float,
  y2: Float,
  text: String,
  color: Color
) {
  val stroke = 1.5.dp.toPx()
  val tick = 6.dp.toPx()
  val ext = size.width * 0.70f
  // linie pomocnicze od szkicu do wymiaru
  drawLine(color.copy(alpha = 0.5f), Offset(ext, y1), Offset(x + tick, y1), 1.dp.toPx())
  drawLine(color.copy(alpha = 0.5f), Offset(ext, y2), Offset(x + tick, y2), 1.dp.toPx())
  drawLine(color, Offset(x, y1), Offset(x, y2), stroke)
  // groty strzałek
  val a = 4.dp.toPx()
  drawLine(color, Offset(x, y1), Offset(x - a, y1 + a), stroke)
  drawLine(color, Offset(x, y1), Offset(x + a, y1 + a), stroke)
  drawLine(color, Offset(x, y2), Offset(x - a, y2 - a), stroke)
  drawLine(color, Offset(x, y2), Offset(x + a, y2 - a), stroke)
  val layout = measurer.measure(text, TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary))
  val tx = (x + 6.dp.toPx()).coerceAtMost(size.width - layout.size.width - 2.dp.toPx())
  drawText(layout, topLeft = Offset(tx, (y1 + y2) / 2 - layout.size.height / 2f))
}
