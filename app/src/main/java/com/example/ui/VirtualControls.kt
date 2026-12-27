package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.TennisGameEngine
import com.example.ui.theme.ChassisPanel
import com.example.ui.theme.ChassisPanelHighlight
import com.example.ui.theme.ControlAmberAccent
import com.example.ui.theme.ControlOutline
import com.example.ui.theme.ControlSurface
import com.example.ui.theme.ControlSurfacePressed
import com.example.ui.theme.PhosphorBright
import com.example.ui.theme.PhosphorCore
import com.example.ui.theme.PhosphorDim
import com.example.ui.theme.PhosphorHot
import com.example.ui.theme.PhosphorMain
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Vintage 1958 Brookhaven aluminum-box rotary potentiometer knob.
 * Drag vertically (up = higher angle, down = lower angle) to dial the launch angle.
 */
@Composable
fun RotaryAngleKnob(
  angleDeg: Int,
  onAngleChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
  diameter: Dp = 74.dp,
  testTag: String = "angle_knob",
) {
  val haptic = LocalHapticFeedback.current
  val cd = stringResource(R.string.cd_angle_dial)
  var lastAngleRef by remember { mutableStateOf(angleDeg) }
  lastAngleRef = angleDeg

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = stringResource(R.string.label_angle),
      style = MaterialTheme.typography.labelSmall,
      color = PhosphorMain.copy(alpha = 0.85f),
    )

    Box(
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .size(diameter)
        .testTag(testTag)
        .semantics {
          contentDescription = "$cd: $angleDeg°"
        }
        .pointerInput(Unit) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var accumDeltaY = 0f
            val startAngle = lastAngleRef
            drag(down.id) { change ->
              change.consume()
              accumDeltaY -= change.position.y - change.previousPosition.y
              val target = (startAngle + (accumDeltaY / 3.4f).roundToInt())
                .coerceIn(TennisGameEngine.ANGLE_MIN, TennisGameEngine.ANGLE_MAX)
              if (target != lastAngleRef) {
                lastAngleRef = target
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAngleChange(target)
              }
            }
          }
        },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = size.minDimension * 0.48f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val fraction = (angleDeg - TennisGameEngine.ANGLE_MIN).toFloat() /
          (TennisGameEngine.ANGLE_MAX - TennisGameEngine.ANGLE_MIN).toFloat()
        // Sweep from -220° to +40°
        val sweepStartDeg = 140f
        val sweepTotalDeg = 260f
        val needleDeg = sweepStartDeg + fraction * sweepTotalDeg

        // Calibration ticks
        val tickCount = 11
        for (i in 0..tickCount) {
          val tAng = (sweepStartDeg + (i.toFloat() / tickCount) * sweepTotalDeg) * (PI / 180.0).toFloat()
          val innerR = radius * 0.84f
          val outerR = radius * 0.99f
          val isMajor = i == 0 || i == tickCount || i == tickCount / 2
          drawLine(
            color = if (i.toFloat() / tickCount <= fraction) PhosphorMain else PhosphorDim.copy(alpha = 0.7f),
            start = Offset(center.x + cos(tAng) * innerR, center.y + sin(tAng) * innerR),
            end = Offset(center.x + cos(tAng) * outerR, center.y + sin(tAng) * outerR),
            strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }

        // Knurled Bakelite knob body
        val knobR = radius * 0.72f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF1F3626), Color(0xFF0A170F), Color(0xFF040A06)),
            center = Offset(center.x - knobR * 0.2f, center.y - knobR * 0.25f),
            radius = knobR * 1.4f,
          ),
          radius = knobR,
          center = center,
        )
        drawCircle(
          color = ControlOutline.copy(alpha = 0.9f),
          radius = knobR,
          center = center,
          style = Stroke(width = 1.6.dp.toPx()),
        )

        // Glowing pointer line on knob cap
        val needleRad = needleDeg * (PI / 180.0).toFloat()
        drawLine(
          color = PhosphorCore,
          start = Offset(center.x + cos(needleRad) * (knobR * 0.42f), center.y + sin(needleRad) * (knobR * 0.42f)),
          end = Offset(center.x + cos(needleRad) * (knobR * 0.88f), center.y + sin(needleRad) * (knobR * 0.88f)),
          strokeWidth = 3.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      Text(
        text = "${angleDeg}°",
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
        color = PhosphorHot,
        textAlign = TextAlign.Center,
      )
    }
  }
}

/**
 * Tactile spring-animated push button styled after the 1958 aluminum controller button.
 * Fires immediately on pointer DOWN for zero-latency arcade response.
 */
@Composable
fun TactileHitButton(
  label: String,
  isHighlighted: Boolean,
  onPress: () -> Unit,
  modifier: Modifier = Modifier,
  diameter: Dp = 84.dp,
  testTag: String = "hit_button",
) {
  val haptic = LocalHapticFeedback.current
  var isPressed by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.92f else 1f,
    animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
    label = "hit_scale",
  )

  val borderColor = when {
    isPressed -> PhosphorCore
    isHighlighted -> PhosphorMain
    else -> ControlOutline
  }

  val innerBrush = if (isPressed) {
    Brush.radialGradient(listOf(Color(0xFF287843), ControlSurfacePressed))
  } else if (isHighlighted) {
    Brush.radialGradient(listOf(Color(0xFF1D5D33), ControlSurface))
  } else {
    Brush.radialGradient(listOf(ChassisPanelHighlight, ControlSurface))
  }

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(diameter)
      .scale(scale)
      .clip(CircleShape)
      .background(innerBrush, CircleShape)
      .border(width = if (isHighlighted || isPressed) 2.5.dp else 1.8.dp, color = borderColor, shape = CircleShape)
      .testTag(testTag)
      .semantics {
        role = Role.Button
        contentDescription = label
      }
      .pointerInput(onPress) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          isPressed = true
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onPress()
          waitForUpOrCancellation()
          isPressed = false
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(CircleShape)
          .background(if (isHighlighted || isPressed) PhosphorCore else PhosphorDim),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 13.sp,
        ),
        color = if (isHighlighted || isPressed) PhosphorCore else PhosphorBright,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
      )
    }
  }
}

/**
 * Press-and-hold directional button for smooth horizontal player movement.
 */
@Composable
fun HoldDirectionButton(
  icon: ImageVector,
  contentDescription: String,
  onPressChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  sizeDp: Dp = 50.dp,
  testTag: String,
) {
  val haptic = LocalHapticFeedback.current
  var isPressed by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(sizeDp)
      .clip(RoundedCornerShape(12.dp))
      .background(if (isPressed) ControlSurfacePressed else ControlSurface)
      .border(
        width = if (isPressed) 2.dp else 1.2.dp,
        color = if (isPressed) PhosphorMain else ControlOutline,
        shape = RoundedCornerShape(12.dp),
      )
      .testTag(testTag)
      .semantics {
        role = Role.Button
        this.contentDescription = contentDescription
      }
      .pointerInput(onPressChange) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          isPressed = true
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onPressChange(true)
          waitForUpOrCancellation()
          isPressed = false
          onPressChange(false)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (isPressed) PhosphorCore else PhosphorBright,
      modifier = Modifier.size(26.dp),
    )
  }
}

@Composable
fun FineStepButton(
  label: String,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  val haptic = LocalHapticFeedback.current
  Surface(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clip(RoundedCornerShape(10.dp))
      .clickable {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      }
      .testTag(testTag)
      .semantics { this.contentDescription = contentDescription },
    color = ControlSurface,
    shape = RoundedCornerShape(10.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, ControlOutline),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = PhosphorBright,
      )
    }
  }
}

/**
 * Compact top-bezel toggle button guaranteeing a >= 48.dp accessible touch target
 * while maintaining a sleek laboratory instrument silhouette.
 */
@Composable
fun BezelChipButton(
  label: String,
  icon: ImageVector? = null,
  active: Boolean = false,
  amberAccent: Boolean = false,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  val haptic = LocalHapticFeedback.current
  val accentColor = if (amberAccent) ControlAmberAccent else PhosphorMain
  val textColor = when {
    amberAccent -> ControlAmberAccent
    active -> PhosphorCore
    else -> PhosphorBright.copy(alpha = 0.85f)
  }

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clickable(role = Role.Button) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      }
      .testTag(testTag)
      .semantics { this.contentDescription = contentDescription },
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .background(if (active) ControlSurfacePressed else ChassisPanel)
        .border(
          width = if (active) 1.4.dp else 1.dp,
          color = if (active || amberAccent) accentColor.copy(alpha = 0.8f) else ControlOutline.copy(alpha = 0.8f),
          shape = RoundedCornerShape(8.dp),
        )
        .padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = textColor,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
        color = textColor,
        maxLines = 1,
      )
    }
  }
}
