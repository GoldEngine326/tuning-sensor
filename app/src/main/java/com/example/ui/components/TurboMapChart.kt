package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BorderStroke
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TunerAmber
import com.example.ui.theme.TunerCyan
import com.example.util.TurboCalculator
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * Siatka jak na mapie sprężarki: oś X przepływ skorygowany [lb/min], oś Y spręż (PR).
 * Punkty pracy silnika połączone linią i podpisane obrotami.
 */
@Composable
fun TurboMapChart(points: List<TurboCalculator.Point>, modifier: Modifier = Modifier) {
  val measurer = rememberTextMeasurer()
  val description = "Wykres punktów pracy: " + points.joinToString { p ->
    "${p.rpm.toInt()} obr/min: ${String.format(Locale.US, "%.1f", p.correctedLbPerMin)} lb/min, PR ${String.format(Locale.US, "%.2f", p.pressureRatio)}"
  }
  val maxFlow = points.maxOfOrNull { it.correctedLbPerMin } ?: 10.0
  val maxPr = points.maxOfOrNull { it.pressureRatio } ?: 2.0
  // Zakresy z zapasem, „okrągłe” jak na mapach producentów
  val xStep = when {
    maxFlow <= 30 -> 5.0
    maxFlow <= 80 -> 10.0
    else -> 20.0
  }
  val xMax = max(xStep * 2, ceil(maxFlow * 1.25 / xStep) * xStep)
  val yMax = max(2.0, ceil((maxPr + 0.4) * 2) / 2)
  val yStep = if (yMax <= 3.0) 0.25 else 0.5

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(280.dp)
      .testTag("turbo_chart")
      .semantics { contentDescription = description }
  ) {
    drawRect(DarkSurface)
    val labelStyle = TextStyle(color = TextMuted, fontSize = 10.sp)
    val padL = 36.dp.toPx()
    val padB = 30.dp.toPx()
    val padT = 10.dp.toPx()
    val padR = 12.dp.toPx()
    val plotW = size.width - padL - padR
    val plotH = size.height - padT - padB
    fun x(v: Double) = padL + (v / xMax * plotW).toFloat()
    fun y(v: Double) = padT + plotH - ((v - 1.0) / (yMax - 1.0) * plotH).toFloat()

    // Siatka pionowa (przepływ)
    var gx = 0.0
    while (gx <= xMax + 1e-9) {
      drawLine(BorderStroke, Offset(x(gx), padT), Offset(x(gx), padT + plotH), 1.dp.toPx())
      val t = measurer.measure(gx.toInt().toString(), labelStyle)
      drawText(t, topLeft = Offset(x(gx) - t.size.width / 2f, padT + plotH + 3.dp.toPx()))
      gx += xStep
    }
    // Siatka pozioma (spręż)
    var gy = 1.0
    while (gy <= yMax + 1e-9) {
      drawLine(BorderStroke, Offset(padL, y(gy)), Offset(padL + plotW, y(gy)), 1.dp.toPx())
      val t = measurer.measure(String.format(Locale.US, if (yStep < 0.5) "%.2f" else "%.1f", gy), labelStyle)
      drawText(t, topLeft = Offset(padL - t.size.width - 4.dp.toPx(), y(gy) - t.size.height / 2f))
      gy += yStep
    }
    val xLabel = measurer.measure("przepływ skorygowany [lb/min]", labelStyle)
    drawText(xLabel, topLeft = Offset(padL + plotW - xLabel.size.width, size.height - xLabel.size.height))
    val yLabel = measurer.measure("PR", labelStyle.copy(fontWeight = FontWeight.Bold))
    drawText(yLabel, topLeft = Offset(2.dp.toPx(), padT))

    if (points.isEmpty()) return@Canvas
    val path = Path()
    points.forEachIndexed { i, p ->
      val px = x(p.correctedLbPerMin)
      val py = y(p.pressureRatio)
      if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(path, TunerCyan, style = Stroke(width = 2.5.dp.toPx()))
    points.forEachIndexed { i, p ->
      val c = Offset(x(p.correctedLbPerMin), y(p.pressureRatio))
      drawCircle(if (i == points.lastIndex) TunerAmber else TunerCyan, radius = 4.5.dp.toPx(), center = c)
      val t = measurer.measure(
        "${p.rpm.toInt()}",
        TextStyle(color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
      )
      // Podpisy na przemian nad i pod linią, żeby się nie nakładały
      val above = i % 2 == 0
      val ty = if (above) c.y - t.size.height - 6.dp.toPx() else c.y + 6.dp.toPx()
      val tx = (c.x - t.size.width / 2f).coerceIn(padL, padL + plotW - t.size.width)
      drawText(t, topLeft = Offset(tx, ty.coerceIn(padT, padT + plotH - t.size.height)))
    }
  }
}
