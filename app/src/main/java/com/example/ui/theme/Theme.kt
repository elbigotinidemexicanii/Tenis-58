package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OscilloscopeDarkScheme = darkColorScheme(
  primary = PhosphorMain,
  onPrimary = CrtVoid,
  primaryContainer = PhosphorDim,
  onPrimaryContainer = PhosphorCore,
  secondary = PhosphorBright,
  onSecondary = CrtVoid,
  secondaryContainer = ControlSurface,
  onSecondaryContainer = PhosphorHot,
  tertiary = ControlAmberAccent,
  onTertiary = ChassisDeep,
  background = ChassisDeep,
  onBackground = PhosphorBright,
  surface = ChassisPanel,
  onSurface = PhosphorHot,
  surfaceVariant = ControlSurface,
  onSurfaceVariant = PhosphorMain,
  outline = ControlOutline,
  outlineVariant = CrtBezel,
)

private val OscilloscopeShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(18.dp),
)

@Composable
fun Tennis1958Theme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = OscilloscopeDarkScheme,
    typography = Typography,
    shapes = OscilloscopeShapes,
    content = content,
  )
}
