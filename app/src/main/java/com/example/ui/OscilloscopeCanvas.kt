package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BurstKind
import com.example.game.GameMode
import com.example.game.PlayerState
import com.example.game.TennisGameEngine
import com.example.ui.theme.CrtBezel
import com.example.ui.theme.CrtGraticule
import com.example.ui.theme.CrtScanline
import com.example.ui.theme.CrtVoid
import com.example.ui.theme.PhosphorBright
import com.example.ui.theme.PhosphorCore
import com.example.ui.theme.PhosphorDim
import com.example.ui.theme.PhosphorHot
import com.example.ui.theme.PhosphorMain
import com.example.ui.theme.PhosphorMid
import com.example.ui.theme.ShareTechMonoFamily
import androidx.compose.ui.res.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun OscilloscopeScreen(
  engine: TennisGameEngine,
  frameTick: Long,
  onCourtDragTarget: (playerIndex: Int, worldX: Float?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()
  val courtCd = stringResource(R.string.cd_court)
  val angLabel = stringResource(R.string.label_angle_short)

  BoxWithConstraints(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    val crtShape = RoundedCornerShape(18.dp)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .shadow(
          elevation = 10.dp,
          shape = crtShape,
          ambientColor = PhosphorMain.copy(alpha = 0.25f),
          spotColor = PhosphorMain.copy(alpha = 0.28f),
        )
        .clip(crtShape)
        .background(CrtVoid)
        .border(width = 2.5.dp, color = CrtBezel, shape = crtShape)
        .semantics { contentDescription = courtCd }
        .pointerInput(engine.mode) {
          // Track simultaneous multi-touch drags for P1 (left half) and P2 (right half)
          awaitPointerEventScope {
            var p1PointerId: Long? = null
            var p2PointerId: Long? = null
            while (true) {
              val event = awaitPointerEvent()
              val w = size.width.toFloat().coerceAtLeast(1f)
              event.changes.forEach { change ->
                val id = change.id.value
                if (change.pressed) {
                  val worldX = (change.position.x / w) * TennisGameEngine.WORLD_WIDTH
                  if (id == p1PointerId) {
                    onCourtDragTarget(1, worldX)
                  } else if (id == p2PointerId) {
                    onCourtDragTarget(2, worldX)
                  } else {
                    if (change.position.x <= w * 0.5f && p1PointerId == null) {
                      p1PointerId = id
                      onCourtDragTarget(1, worldX)
                    } else if (change.position.x > w * 0.5f && p2PointerId == null && engine.mode == GameMode.TWO_PLAYERS_LOCAL) {
                      p2PointerId = id
                      onCourtDragTarget(2, worldX)
                    }
                  }
                } else {
                  if (id == p1PointerId) {
                    p1PointerId = null
                    onCourtDragTarget(1, null)
                  }
                  if (id == p2PointerId) {
                    p2PointerId = null
                    onCourtDragTarget(2, null)
                  }
                }
              }
            }
          }
        },
    ) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .padding(1.dp),
      ) {
        // Reading frameTick triggers lightweight redraw strictly inside DrawScope
        val currentTick = frameTick
        @Suppress("UNUSED_EXPRESSION")
        currentTick

        drawCrtBackdrop()
        drawGraticule()
        drawCourtAndNet()

        // Angle indicator dials etched on screen corners (faithful to attached HTML5 code)
        drawAngleIndicator(
          player = engine.p1,
          center = Offset(52f, 78f),
          facingRight = true,
          angLabel = angLabel,
          textMeasurer = textMeasurer,
        )
        if (engine.mode == GameMode.TWO_PLAYERS_LOCAL) {
          drawAngleIndicator(
            player = engine.p2,
            center = Offset(TennisGameEngine.WORLD_WIDTH - 52f, 78f),
            facingRight = false,
            angLabel = angLabel,
            textMeasurer = textMeasurer,
          )
        }

        // Serve parabolic trajectory preview
        if (engine.serving) {
          drawServePreview(engine)
        }

        // Phosphor persistence trail
        drawBallTrail(engine)

        // Impact bursts / sparks
        drawBursts(engine)

        // Vector players
        drawPlayer(engine.p1, dir = 1f)
        drawPlayer(engine.p2, dir = -1f)

        // Luminous ball
        drawBall(engine)

        // Authentic CRT scanlines, inner shadow vignette & glass reflection
        drawCrtOverlay(engine.elapsedSec)
      }
    }
  }
}

private fun DrawScope.worldToCanvas(wx: Float, wy: Float): Offset {
  return Offset(
    x = (wx / TennisGameEngine.WORLD_WIDTH) * size.width,
    y = (wy / TennisGameEngine.WORLD_HEIGHT) * size.height,
  )
}

private fun DrawScope.scaleFactor(): Float {
  return min(size.width / TennisGameEngine.WORLD_WIDTH, size.height / TennisGameEngine.WORLD_HEIGHT)
}

private fun DrawScope.drawCrtBackdrop() {
  drawRect(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF0A2113), CrtVoid, Color(0xFF020804)),
      center = Offset(size.width * 0.5f, size.height * 0.45f),
      radius = size.width * 0.72f,
    ),
  )
}

private fun DrawScope.drawGraticule() {
  val cols = 10
  val rows = 6
  val strokeThin = 1.dp.toPx().coerceAtLeast(1f) * 0.75f
  val gridColor = CrtGraticule.copy(alpha = 0.65f)
  for (c in 1 until cols) {
    val x = size.width * (c.toFloat() / cols)
    drawLine(
      color = if (c == cols / 2) gridColor.copy(alpha = 0.9f) else gridColor,
      start = Offset(x, 0f),
      end = Offset(x, size.height),
      strokeWidth = strokeThin,
    )
  }
  for (r in 1 until rows) {
    val y = size.height * (r.toFloat() / rows)
    drawLine(
      color = gridColor,
      start = Offset(0f, y),
      end = Offset(size.width, y),
      strokeWidth = strokeThin,
    )
  }

  // Fine oscilloscope tick marks along the horizontal center line
  val midY = size.height * 0.5f
  val tickH = 4.dp.toPx()
  val subCols = 40
  for (i in 1 until subCols) {
    val x = size.width * (i.toFloat() / subCols)
    drawLine(
      color = PhosphorDim.copy(alpha = 0.45f),
      start = Offset(x, midY - tickH * 0.5f),
      end = Offset(x, midY + tickH * 0.5f),
      strokeWidth = strokeThin,
    )
  }
}

private fun DrawScope.drawCourtAndNet() {
  val s = scaleFactor()
  val groundStart = worldToCanvas(24f, TennisGameEngine.GROUND_Y)
  val groundEnd = worldToCanvas(TennisGameEngine.WORLD_WIDTH - 24f, TennisGameEngine.GROUND_Y)

  // Multi-pass phosphor bloom ground baseline
  drawLine(
    color = PhosphorMid.copy(alpha = 0.22f),
    start = groundStart,
    end = groundEnd,
    strokeWidth = 10f * s,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = PhosphorMain,
    start = groundStart,
    end = groundEnd,
    strokeWidth = 3.2f * s,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = PhosphorHot.copy(alpha = 0.7f),
    start = groundStart,
    end = groundEnd,
    strokeWidth = 1.2f * s,
    cap = StrokeCap.Round,
  )

  // Subtle court boundary markers on left and right edges
  val leftTop = worldToCanvas(24f, TennisGameEngine.GROUND_Y - 14f)
  val rightTop = worldToCanvas(TennisGameEngine.WORLD_WIDTH - 24f, TennisGameEngine.GROUND_Y - 14f)
  drawLine(PhosphorMain.copy(alpha = 0.55f), groundStart, leftTop, strokeWidth = 2f * s, cap = StrokeCap.Round)
  drawLine(PhosphorMain.copy(alpha = 0.55f), groundEnd, rightTop, strokeWidth = 2f * s, cap = StrokeCap.Round)

  // Dashed central net (faithful to HTML5 setLineDash([7, 7]))
  val netBottom = worldToCanvas(TennisGameEngine.NET_X, TennisGameEngine.GROUND_Y)
  val netTop = worldToCanvas(TennisGameEngine.NET_X, TennisGameEngine.GROUND_Y - TennisGameEngine.NET_HEIGHT)
  val dash = PathEffect.dashPathEffect(floatArrayOf(7f * s, 7f * s), 0f)
  drawLine(
    color = PhosphorMid.copy(alpha = 0.25f),
    start = netBottom,
    end = netTop,
    strokeWidth = 9f * s,
    pathEffect = dash,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = PhosphorMain,
    start = netBottom,
    end = netTop,
    strokeWidth = 3.2f * s,
    pathEffect = dash,
    cap = StrokeCap.Round,
  )
  // Tiny luminous net cap
  drawCircle(
    color = PhosphorHot,
    radius = 2.6f * s,
    center = netTop,
  )
}

private fun DrawScope.drawAngleIndicator(
  player: PlayerState,
  center: Offset,
  facingRight: Boolean,
  angLabel: String,
  textMeasurer: TextMeasurer,
) {
  val s = scaleFactor()
  val origin = worldToCanvas(center.x, center.y)
  val radius = 32f * s
  val dir = if (facingRight) 1f else -1f
  val rad = (player.angleDeg * PI / 180.0).toFloat()

  // Protractor reference arc
  val arcSize = Size(radius * 2f, radius * 2f)
  val topLeft = Offset(origin.x - radius, origin.y - radius)
  drawArc(
    color = PhosphorDim.copy(alpha = 0.7f),
    startAngle = if (facingRight) -70f else -180f,
    sweepAngle = 70f,
    useCenter = false,
    topLeft = topLeft,
    size = arcSize,
    style = Stroke(width = 1.4f * s),
  )

  // Baseline reference tick
  drawLine(
    color = PhosphorDim.copy(alpha = 0.7f),
    start = origin,
    end = Offset(origin.x + dir * radius, origin.y),
    strokeWidth = 1.2f * s,
  )

  // Active vector needle
  val tip = Offset(
    x = origin.x + cos(rad) * radius * dir,
    y = origin.y - sin(rad) * radius,
  )
  drawLine(
    color = PhosphorMid.copy(alpha = 0.30f),
    start = origin,
    end = tip,
    strokeWidth = 7f * s,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = PhosphorBright,
    start = origin,
    end = tip,
    strokeWidth = 2.4f * s,
    cap = StrokeCap.Round,
  )
  drawCircle(color = PhosphorCore, radius = 2.2f * s, center = origin)

  // Numeric angle label
  val label = "$angLabel ${player.angleDeg}°"
  val style = TextStyle(
    fontFamily = ShareTechMonoFamily,
    fontSize = (11.5f * s).coerceAtLeast(8.5f).sp,
    color = PhosphorBright.copy(alpha = 0.92f),
    letterSpacing = 0.6.sp,
  )
  val measured = textMeasurer.measure(label, style)
  val textX = if (facingRight) origin.x - 4f * s else origin.x - measured.size.width + 4f * s
  drawText(
    textLayoutResult = measured,
    topLeft = Offset(textX, origin.y + 6f * s),
  )
}

private fun DrawScope.drawServePreview(engine: TennisGameEngine) {
  val points = engine.computeServePreviewPoints(maxPoints = 22)
  if (points.isEmpty()) return
  val s = scaleFactor()
  val pulse = 0.65f + 0.35f * sin(engine.elapsedSec * 5f)
  points.forEachIndexed { idx, (wx, wy) ->
    val fade = (1f - idx.toFloat() / points.size).coerceIn(0.12f, 1f)
    val pos = worldToCanvas(wx, wy)
    drawCircle(
      color = PhosphorMain.copy(alpha = 0.42f * fade * pulse),
      radius = (2.2f - idx * 0.05f).coerceAtLeast(1.0f) * s,
      center = pos,
    )
  }
}

private fun DrawScope.drawBallTrail(engine: TennisGameEngine) {
  val trail = engine.trail
  if (trail.size < 2) return
  val s = scaleFactor()
  for (i in 1 until trail.size) {
    val prev = trail[i - 1]
    val curr = trail[i]
    val life = (1f - curr.ageSec / TennisGameEngine.TRAIL_MAX_AGE).coerceIn(0f, 1f)
    val alpha = life * life
    val p0 = worldToCanvas(prev.x, prev.y)
    val p1 = worldToCanvas(curr.x, curr.y)

    // Wide outer phosphor decay bloom
    drawLine(
      color = PhosphorMid.copy(alpha = alpha * 0.28f),
      start = p0,
      end = p1,
      strokeWidth = (10f * life + 2f) * s,
      cap = StrokeCap.Round,
    )
    // Bright phosphor trace
    drawLine(
      color = PhosphorMain.copy(alpha = alpha * 0.78f),
      start = p0,
      end = p1,
      strokeWidth = (3.4f * life + 0.8f) * s,
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawBursts(engine: TennisGameEngine) {
  val s = scaleFactor()
  engine.bursts.forEach { burst ->
    val progress = (burst.ageSec / burst.maxAgeSec).coerceIn(0f, 1f)
    val alpha = (1f - progress) * (1f - progress)
    val center = worldToCanvas(burst.x, burst.y)
    val radius = (6f + burst.maxRadius * progress) * s
    val color = when (burst.kind) {
      BurstKind.HIT -> PhosphorHot
      BurstKind.BOUNCE -> PhosphorMain
      BurstKind.NET -> PhosphorBright
      BurstKind.SCORE -> PhosphorCore
    }
    drawCircle(
      color = color.copy(alpha = alpha * 0.55f),
      radius = radius,
      center = center,
      style = Stroke(width = (2.6f * (1f - progress) + 0.8f) * s),
    )
    if (burst.kind == BurstKind.HIT || burst.kind == BurstKind.BOUNCE) {
      // Crisp radial vector ticks for impact feel
      for (k in 0 until 6) {
        val ang = (k * 60f + progress * 20f) * (PI / 180.0).toFloat()
        val inner = radius * 0.65f
        val outer = radius * 1.15f
        drawLine(
          color = color.copy(alpha = alpha * 0.75f),
          start = Offset(center.x + cos(ang) * inner, center.y + sin(ang) * inner),
          end = Offset(center.x + cos(ang) * outer, center.y + sin(ang) * outer),
          strokeWidth = 1.6f * s,
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

private fun DrawScope.drawPlayer(player: PlayerState, dir: Float) {
  val s = scaleFactor()
  val base = worldToCanvas(player.x, player.y)
  val head = worldToCanvas(player.x, player.y - 36f)
  val shoulder = worldToCanvas(player.x, player.y - 22f)

  // Dynamic racket swing angle when striking
  val swingProgress = (player.swingTimer / 0.24f).coerceIn(0f, 1f)
  val armLift = 30f + sin(swingProgress * PI.toFloat()) * 16f
  val armReach = 24f + sin(swingProgress * PI.toFloat()) * 8f
  val racketTip = worldToCanvas(player.x + dir * armReach, player.y - armLift)

  val glowWidth = (9f + swingProgress * 6f) * s
  val glowAlpha = 0.24f + swingProgress * 0.22f
  val coreColor = if (swingProgress > 0.2f) PhosphorCore else PhosphorBright

  // Body beam glow + core
  drawLine(PhosphorMid.copy(alpha = glowAlpha), base, head, strokeWidth = glowWidth, cap = StrokeCap.Round)
  drawLine(coreColor, base, head, strokeWidth = 3.2f * s, cap = StrokeCap.Round)

  // Racket arm glow + core
  drawLine(PhosphorMid.copy(alpha = glowAlpha), shoulder, racketTip, strokeWidth = glowWidth, cap = StrokeCap.Round)
  drawLine(coreColor, shoulder, racketTip, strokeWidth = 3.2f * s, cap = StrokeCap.Round)

  // Small phosphor dot at racket tip & head
  drawCircle(color = PhosphorCore, radius = (2.4f + swingProgress * 1.4f) * s, center = racketTip)
  drawCircle(color = PhosphorHot, radius = 2.0f * s, center = head)

  // Ground contact bloom
  drawOval(
    color = PhosphorMain.copy(alpha = 0.22f),
    topLeft = Offset(base.x - 14f * s, base.y - 3f * s),
    size = Size(28f * s, 6f * s),
  )
}

private fun DrawScope.drawBall(engine: TennisGameEngine) {
  val s = scaleFactor()
  val center = worldToCanvas(engine.ball.x, engine.ball.y)
  val flicker = 0.94f + 0.06f * sin(engine.elapsedSec * 60f)

  // Outer phosphor bloom halo
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(
        PhosphorMain.copy(alpha = 0.55f * flicker),
        PhosphorMid.copy(alpha = 0.22f * flicker),
        Color.Transparent,
      ),
      center = center,
      radius = 22f * s,
    ),
    radius = 22f * s,
    center = center,
  )

  // Bright core beam spot
  drawCircle(
    color = PhosphorCore,
    radius = 5.8f * s,
    center = center,
  )
}

private fun DrawScope.drawCrtOverlay(elapsedSec: Float) {
  // Subtle horizontal CRT scanlines
  val step = 3.dp.toPx().coerceAtLeast(3f)
  var y = 0f
  while (y < size.height) {
    drawRect(
      color = CrtScanline,
      topLeft = Offset(0f, y),
      size = Size(size.width, step * 0.42f),
    )
    y += step
  }

  // Gentle glass vignette around CRT perimeter
  drawRect(
    brush = Brush.radialGradient(
      colors = listOf(
        Color.Transparent,
        Color.Transparent,
        Color(0x88000804),
      ),
      center = Offset(size.width * 0.5f, size.height * 0.5f),
      radius = size.width * 0.62f,
    ),
  )

  // Very subtle glass specular sheen near top-left
  drawRoundRect(
    brush = Brush.linearGradient(
      colors = listOf(Color(0x14A4FFBE), Color.Transparent),
      start = Offset(0f, 0f),
      end = Offset(size.width * 0.45f, size.height * 0.45f),
    ),
    topLeft = Offset(0f, 0f),
    size = Size(size.width, size.height),
    cornerRadius = CornerRadius(16.dp.toPx()),
  )

  // Micro phosphor ambient pulse border line
  val alpha = 0.14f + 0.03f * sin(elapsedSec * 3.1f)
  drawRoundRect(
    color = PhosphorMain.copy(alpha = alpha),
    topLeft = Offset(2f, 2f),
    size = Size(size.width - 4f, size.height - 4f),
    cornerRadius = CornerRadius(16.dp.toPx()),
    style = Stroke(width = 1.5.dp.toPx()),
  )
}
