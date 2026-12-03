package com.example.ui.schematics

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Prosty, wektorowy opis schematu w układzie współrzędnych „viewBox” (jak w SVG).
 * Schemat rysuje [SchematicCanvas]; linie, figury i napisy skalują się razem z powiększeniem.
 */
object SchematicPalette {
  val bg = Color(0xFF121316)
  val ink = Color(0xFFECECEC)
  val mute = Color(0xFFA3A6AD)
  val box = Color(0xFF1D1F23)
  val metal = Color(0xFF353840)
  val connector = Color(0xFF5B5F69)
  val red = Color(0xFFFF6B6B)
  val orange = Color(0xFFFFA94D)
  val yellow = Color(0xFFFFD43B)
  val blue = Color(0xFF74A9FF)
  val green = Color(0xFF69DB7C)
  val purple = Color(0xFFC99BFF)
  val brown = Color(0xFFD4A373)
}

enum class Anchor { START, MIDDLE, END }

sealed class SchematicOp {
  abstract val cls: String

  data class RectOp(val x: Float, val y: Float, val w: Float, val h: Float, val rx: Float, override val cls: String) : SchematicOp()
  data class CircleOp(val cx: Float, val cy: Float, val r: Float, override val cls: String) : SchematicOp()
  data class EllipseOp(
    val cx: Float, val cy: Float, val rx: Float, val ry: Float,
    val rotation: Float, val px: Float, val py: Float, override val cls: String
  ) : SchematicOp()
  data class PathOp(val d: String, override val cls: String) : SchematicOp() {
    val path: Path by lazy { PathParser().parsePathString(d).toPath() }
  }
  data class PolylineOp(val points: List<Pair<Int, Int>>, override val cls: String) : SchematicOp() {
    val path: Path by lazy {
      Path().apply {
        points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x.toFloat(), y.toFloat()) else lineTo(x.toFloat(), y.toFloat()) }
      }
    }
  }
  data class TextOp(val x: Float, val y: Float, val text: String, override val cls: String, val anchor: Anchor) : SchematicOp()
}

class Schematic(val width: Float, val height: Float, val ops: List<SchematicOp>)

/** Styl figury wynikający z klas CSS oryginalnego schematu (stosowane w kolejności arkusza). */
private data class ShapeStyle(
  val fill: Color? = Color.Black,
  val stroke: Color? = null,
  val width: Float = 1f,
  val dash: FloatArray? = null,
  val round: Boolean = false
)

private val styleCache = HashMap<String, ShapeStyle>()

private fun styleFor(cls: String): ShapeStyle = styleCache.getOrPut(cls) {
  val c = cls.split(' ').filter { it.isNotBlank() }.toSet()
  val p = SchematicPalette
  var s = ShapeStyle()
  fun has(k: String) = k in c
  if (has("w")) s = s.copy(fill = null, width = 2.2f, round = true)
  if (has("md")) s = s.copy(width = 4f)
  if (has("th")) s = s.copy(width = 6.5f)
  if (has("w30")) s = s.copy(stroke = p.red)
  if (has("w15")) s = s.copy(stroke = p.orange)
  if (has("wg")) s = s.copy(stroke = p.ink)
  if (has("wsg")) s = s.copy(stroke = p.brown)
  if (has("w5")) s = s.copy(stroke = p.yellow)
  if (has("ws")) s = s.copy(stroke = p.blue)
  if (has("wo")) s = s.copy(stroke = p.green)
  if (has("wm")) s = s.copy(stroke = p.purple)
  if (has("sh")) s = s.copy(fill = null, stroke = p.mute, width = 1.5f, dash = floatArrayOf(5f, 4f))
  if (has("bx")) s = s.copy(fill = p.box, stroke = p.ink, width = 1.5f)
  if (has("fu")) s = s.copy(fill = p.bg, stroke = p.ink, width = 1.5f)
  if (has("fl")) s = s.copy(fill = p.bg, width = 1.6f)
  if (has("dt")) s = s.copy(fill = p.ink)
  if (has("gd")) s = s.copy(fill = null, stroke = p.ink, width = 2f)
  if (has("sw")) s = s.copy(fill = p.bg, stroke = p.ink, width = 1.5f)
  if (has("mt")) s = s.copy(fill = p.metal, stroke = p.ink, width = 1.5f)
  if (has("cn")) s = s.copy(fill = p.connector, stroke = p.ink, width = 1.5f)
  if (has("ln")) s = s.copy(fill = null, stroke = p.ink, width = 1.5f)
  if (has("bore")) s = s.copy(fill = p.bg, stroke = p.ink, width = 2f)
  if (has("pl")) s = s.copy(stroke = p.ink, width = 5f, round = true)
  if (has("arm")) s = s.copy(fill = null, stroke = p.ink, width = 7f, round = true)
  if (has("teeth")) s = s.copy(fill = null, stroke = p.ink, width = 9f, dash = floatArrayOf(5f, 5f))
  s
}

private data class TextSpec(val size: Float, val bold: Boolean, val color: Color, val halo: Boolean)

private fun textSpec(cls: String): TextSpec {
  val p = SchematicPalette
  return when (cls) {
    "t" -> TextSpec(13f, true, p.ink, false)
    "sm" -> TextSpec(12f, false, p.mute, true)
    "ga" -> TextSpec(12f, true, p.mute, true)
    "fx" -> TextSpec(11f, true, p.ink, false)
    "fi" -> TextSpec(11f, true, Color.White, false)
    else -> TextSpec(13f, false, p.ink, false)
  }
}

/** Napisy zmierzone raz, w jednostkach viewBox (1 jednostka = 1 px przed skalowaniem). */
/**
 * [haloLayout] to osobny pomiar tego samego napisu, rysowany obrysem w kolorze tła (jak paint-order w SVG).
 * Musi być osobnym obiektem: styl obrysu zostaje w pędzlu układu tekstu i bez tego napis
 * wypełniający rysował się też grubym obrysem (zlane, nieczytelne napisy).
 */
class MeasuredText(val op: SchematicOp.TextOp, val layout: TextLayoutResult, val color: Color, val haloLayout: TextLayoutResult?)

@Composable
fun rememberMeasuredTexts(schematic: Schematic): List<MeasuredText> {
  val measurer = rememberTextMeasurer(cacheSize = 0)
  val density = LocalDensity.current
  return remember(schematic, density) {
    // Rozmiar czcionki podany w sp tak, aby po przeliczeniu dał dokładnie N pikseli = N jednostek.
    val unitDensity = Density(density.density, density.fontScale)
    schematic.ops.filterIsInstance<SchematicOp.TextOp>().map { t ->
      val spec = textSpec(t.cls)
      val style = TextStyle(
        fontSize = (spec.size / (unitDensity.density * unitDensity.fontScale)).sp,
        fontWeight = if (spec.bold) FontWeight.Bold else FontWeight.Normal
      )
      MeasuredText(
        t,
        measurer.measure(t.text, style, softWrap = false, density = unitDensity),
        spec.color,
        if (spec.halo) measurer.measure(t.text, style, softWrap = false, density = unitDensity) else null
      )
    }
  }
}

/**
 * Rysuje schemat przeskalowany o [scale] i przesunięty o [offset] (w pikselach ekranu).
 */
fun DrawScope.drawSchematic(schematic: Schematic, texts: List<MeasuredText>, scale: Float, offset: Offset) {
  withTransform({
    translate(offset.x, offset.y)
    scale(scale, scale, pivot = Offset.Zero)
  }) {
    drawRect(SchematicPalette.bg, size = Size(schematic.width, schematic.height))
    var textIndex = 0
    for (op in schematic.ops) {
      if (op is SchematicOp.TextOp) {
        val m = texts[textIndex++]
        val w = m.layout.size.width.toFloat()
        val left = when (op.anchor) {
          Anchor.START -> op.x
          Anchor.MIDDLE -> op.x - w / 2f
          Anchor.END -> op.x - w
        }
        val topLeft = Offset(left, op.y - m.layout.firstBaseline)
        m.haloLayout?.let { halo ->
          drawText(halo, color = SchematicPalette.bg, topLeft = topLeft, drawStyle = Stroke(width = 4f, join = StrokeJoin.Round))
        }
        drawText(m.layout, color = m.color, topLeft = topLeft, drawStyle = Fill)
        continue
      }
      val st = styleFor(op.cls)
      val sc = st.stroke ?: Color.Transparent
      val stroke = st.stroke?.let {
        Stroke(
          width = st.width,
          cap = if (st.round) StrokeCap.Round else StrokeCap.Butt,
          join = if (st.round) StrokeJoin.Round else StrokeJoin.Miter,
          pathEffect = st.dash?.let { d -> PathEffect.dashPathEffect(d, 0f) }
        )
      }
      when (op) {
        is SchematicOp.RectOp -> {
          val cr = CornerRadius(op.rx, op.rx)
          st.fill?.let { drawRoundRect(it, Offset(op.x, op.y), Size(op.w, op.h), cr, Fill) }
          stroke?.let { drawRoundRect(sc, Offset(op.x, op.y), Size(op.w, op.h), cr, style = it) }
        }
        is SchematicOp.CircleOp -> {
          st.fill?.let { drawCircle(it, op.r, Offset(op.cx, op.cy), style = Fill) }
          stroke?.let { drawCircle(sc, op.r, Offset(op.cx, op.cy), style = it) }
        }
        is SchematicOp.EllipseOp -> {
          rotate(op.rotation, Offset(op.px, op.py)) {
            val tl = Offset(op.cx - op.rx, op.cy - op.ry)
            val sz = Size(op.rx * 2, op.ry * 2)
            st.fill?.let { drawOval(it, tl, sz, style = Fill) }
            stroke?.let { drawOval(sc, tl, sz, style = it) }
          }
        }
        is SchematicOp.PathOp -> {
          st.fill?.let { drawPath(op.path, it, style = Fill) }
          stroke?.let { drawPath(op.path, sc, style = it) }
        }
        is SchematicOp.PolylineOp -> {
          st.fill?.let { drawPath(op.path, it, style = Fill) }
          stroke?.let { drawPath(op.path, sc, style = it) }
        }
        is SchematicOp.TextOp -> Unit
      }
    }
  }
}

/** Schemat dopasowany do szerokości komponentu (wysokość wg proporcji viewBox ustawia wywołujący). */
@Composable
fun SchematicCanvas(schematic: Schematic, modifier: Modifier = Modifier) {
  val texts = rememberMeasuredTexts(schematic)
  Canvas(modifier) {
    val s = minOf(size.width / schematic.width, size.height / schematic.height)
    val ox = (size.width - schematic.width * s) / 2f
    val oy = (size.height - schematic.height * s) / 2f
    drawSchematic(schematic, texts, s, Offset(ox, oy))
  }
}

/**
 * Pomocnicze funkcje odpowiadające funkcjom z oryginalnego schematu (B, W, F, FV, D, G, L, FL, S, SH, R, C, P, RI, ECU).
 */
class SchematicBuilder {
  val ops = mutableListOf<SchematicOp>()

  fun R(x: Number, y: Number, w: Number, h: Number, c: String, rx: Number = 0) {
    ops += SchematicOp.RectOp(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat(), rx.toFloat(), c)
  }

  fun C(x: Number, y: Number, r: Number, c: String) {
    ops += SchematicOp.CircleOp(x.toFloat(), y.toFloat(), r.toFloat(), c)
  }

  fun E(cx: Number, cy: Number, rx: Number, ry: Number, rot: Number, px: Number, py: Number, c: String) {
    ops += SchematicOp.EllipseOp(cx.toFloat(), cy.toFloat(), rx.toFloat(), ry.toFloat(), rot.toFloat(), px.toFloat(), py.toFloat(), c)
  }

  fun P(d: String, c: String) {
    ops += SchematicOp.PathOp(d, c)
  }

  fun L(x: Number, y: Number, t: String, c: String = "", a: String = "start") {
    val anchor = when (a) { "middle" -> Anchor.MIDDLE; "end" -> Anchor.END; else -> Anchor.START }
    ops += SchematicOp.TextOp(x.toFloat(), y.toFloat(), t, c, anchor)
  }

  /** Przewód: łamana przez punkty. */
  fun W(c: String, vararg p: Pair<Int, Int>) {
    ops += SchematicOp.PolylineOp(p.toList(), "w $c")
  }

  /** Prostokąt z podpisem i opcjonalnym podtytułem. */
  fun B(x: Int, y: Int, w: Int, h: Int, t: String?, s: String? = null) {
    R(x, y, w, h, "bx", 4)
    val cx = x + w / 2f
    val cy = y + h / 2f
    if (t != null) L(cx, cy + (if (s != null) -3 else 5), t, "t", "middle")
    if (s != null) L(cx, cy + 13, s, "sm", "middle")
  }

  /** Bezpiecznik poziomy. */
  fun F(x: Int, y: Int, a: String) {
    R(x - 19, y - 8, 38, 16, "fu", 3)
    L(x, y + 4, a, "fx", "middle")
  }

  /** Bezpiecznik pionowy. */
  fun FV(x: Int, y: Int, a: String) {
    R(x - 8, y - 19, 16, 38, "fu", 3)
    L(x + 14, y + 4, a, "fx")
  }

  /** Kropka połączenia. */
  fun D(x: Int, y: Int) = C(x, y, 3.6f, "dt")

  /** Symbol masy. */
  fun G(x: Int, y: Int) = P("M$x ${y}v6M${x - 11} ${y + 6}h22M${x - 7} ${y + 11}h14M${x - 3} ${y + 16}h6", "gd")

  /** Etykieta-strzałka (np. S-GND), grot po prawej stronie w punkcie x. */
  fun FL(x: Float, y: Int, t: String, c: String) {
    val w = t.length * 6.6f + 16f
    P("M${x - w} ${y - 9}H${x - 8}L$x ${y}L${x - 8} ${y + 9}H${x - w}Z", "fl $c")
    L(x - w / 2f - 4f, y + 4, t, "fx", "middle")
  }

  fun FL(x: Int, y: Int, t: String, c: String) = FL(x.toFloat(), y, t, c)

  /** Etykieta-strzałka zaczynająca się w punkcie x. */
  fun FLR(x: Int, y: Int, t: String, c: String) = FL(x + t.length * 6.6f + 16f, y, t, c)

  /** Wyłącznik. */
  fun S(x: Int, y: Int) {
    P("M$x ${y}L${x + 13} ${y + 20}", "gd")
    C(x, y, 3, "sw")
    C(x, y + 24, 3, "sw")
  }

  /** Ekran przewodu (przerywana ramka). */
  fun SH(x: Int, y: Int, w: Int, h: Int) = R(x, y, w, h, "sh", 10)

  /** Wnętrze przekaźnika: cewka i styk. */
  fun RI(x: Int, y: Int) {
    R(x, y, 10, 22, "ln")
    P("M$x ${y + 22}L${x + 10} $y", "ln")
    P("M${x + 10} ${y + 11}H${x + 22}", "sh")
    P("M${x + 24} ${y + 20}L${x + 38} ${y + 7}", "ln")
    C(x + 24, y + 20, 2.5f, "dt")
    C(x + 40, y + 20, 2.5f, "dt")
  }

  /** Obudowa sterownika ze złączem z boku lub u góry. */
  fun ECU(x: Int, y: Int, w: Int, h: Int, side: String) {
    if (side != "top") {
      R(x + w / 2f - 16, y - 9, 32, 14, "bx", 4)
      R(x + w / 2f - 16, y + h - 5, 32, 14, "bx", 4)
    }
    R(x, y, w, h, "bx", 8)
    when (side) {
      "left" -> R(x - 3, y + 12, 12, h - 24, "cn", 3)
      "right" -> R(x + w - 9, y + 12, 12, h - 24, "cn", 3)
      else -> R(x + 10, y - 3, w - 20, 10, "cn", 3)
    }
  }
}

fun schematic(width: Int, height: Int, block: SchematicBuilder.() -> Unit): Schematic {
  val b = SchematicBuilder().apply(block)
  return Schematic(width.toFloat(), height.toFloat(), b.ops.toList())
}
