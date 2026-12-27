package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.GameMode
import com.example.game.HudSnapshot
import com.example.game.TennisViewModel
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisDeep
import com.example.ui.theme.ChassisPanel
import com.example.ui.theme.ChassisPanelHighlight
import com.example.ui.theme.ChassisRivet
import com.example.ui.theme.ControlAmberAccent
import com.example.ui.theme.PhosphorBright
import com.example.ui.theme.PhosphorCore
import com.example.ui.theme.PhosphorDim
import com.example.ui.theme.PhosphorHot
import com.example.ui.theme.PhosphorMain

@Composable
fun TennisCabinetScreen(
  viewModel: TennisViewModel,
) {
  val hud = viewModel.hudState.collectAsStateWithLifecycle().value

  // 60/120 Hz Compose frame loop synced with vsync (paused while reading history plaque)
  LaunchedEffect(hud.showHistoryDialog) {
    if (hud.showHistoryDialog) return@LaunchedEffect
    var lastNanos = withFrameNanos { it }
    while (true) {
      val nowNanos = withFrameNanos { it }
      val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
      lastNanos = nowNanos
      viewModel.advanceFrame(dtSec)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF0A140D), ChassisDeep, Color(0xFF07100A)),
        ),
      )
      .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    // Subtle decorative laboratory chassis rivets along corners
    Canvas(modifier = Modifier.fillMaxSize()) {
      val inset = 10.dp.toPx()
      val rivetR = 3.dp.toPx()
      val corners = listOf(
        Offset(inset, inset),
        Offset(size.width - inset, inset),
        Offset(inset, size.height - inset),
        Offset(size.width - inset, size.height - inset),
      )
      corners.forEach { pos ->
        drawCircle(ChassisRivet, radius = rivetR, center = pos)
        drawCircle(ChassisDeep, radius = rivetR * 0.42f, center = pos)
      }
    }

    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 8.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // LEFT CONTROL CONSOLE (P1 angle + movement in 1P mode, or P1 angle + hit in 2P mode)
      LeftControlConsole(
        hud = hud,
        onAngleChange = { viewModel.setPlayerAngle(1, it) },
        onAngleNudge = { delta -> viewModel.nudgePlayerAngle(1, delta) },
        onMoveDir = { dir -> viewModel.setPlayerMoveDir(1, dir) },
        onHit = { viewModel.triggerHitOrServe(1) },
        modifier = Modifier
          .width(128.dp)
          .fillMaxHeight(),
      )

      // CENTER CRT OSCILLOSCOPE + TOP BEZEL HUD
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        TopBezelBar(
          hud = hud,
          onToggleMode = { viewModel.toggleMode() },
          onToggleAutoReturn = { viewModel.toggleAutoReturn() },
          onToggleAudio = { viewModel.toggleAudio() },
          onReset = { viewModel.resetMatch() },
          onOpenHistory = { viewModel.setHistoryDialogVisible(true) },
        )

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        ) {
          OscilloscopeScreen(
            engine = viewModel.engine,
            frameTick = viewModel.frameTick,
            onCourtDragTarget = { playerIdx, worldX ->
              viewModel.setCourtDragTarget(playerIdx, worldX)
            },
            modifier = Modifier.fillMaxSize(),
          )

          // Etched phosphor title & rally telemetry inside CRT glass
          Column(
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = stringResource(R.string.crt_title),
              style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 12.sp,
                letterSpacing = 2.sp,
              ),
              color = PhosphorMain.copy(alpha = 0.85f),
            )
            if (hud.rallyCount > 0 || hud.bestRally > 0) {
              Text(
                text = if (hud.rallyCount > 0) {
                  stringResource(R.string.label_rally, hud.rallyCount) +
                    "  •  " + stringResource(R.string.label_best_rally, hud.bestRally)
                } else {
                  stringResource(R.string.label_best_rally, hud.bestRally)
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = PhosphorBright.copy(alpha = 0.65f),
              )
            }
          }

          // Transient glowing point banner
          androidx.compose.animation.AnimatedVisibility(
            visible = hud.pointBannerAlpha > 0.05f && hud.pointBannerWinner != 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
          ) {
            val winnerLabel = when {
              hud.pointBannerWinner == 1 -> stringResource(R.string.point_p1)
              hud.mode == GameMode.TWO_PLAYERS_LOCAL -> stringResource(R.string.point_p2)
              else -> stringResource(R.string.point_ia)
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xBB05140B))
                .border(1.2.dp, PhosphorMain.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
              Text(
                text = winnerLabel,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp),
                color = PhosphorCore,
              )
            }
          }

          // Serve prompt badge on the server's side
          if (hud.serving && hud.pointBannerAlpha <= 0.05f) {
            val serveText = if (hud.server == 1) {
              stringResource(R.string.hint_serve_p1)
            } else {
              stringResource(R.string.hint_serve_p2)
            }
            val showPrompt = hud.server == 1 || hud.mode == GameMode.TWO_PLAYERS_LOCAL
            if (showPrompt) {
              Box(
                modifier = Modifier
                  .align(if (hud.server == 1) Alignment.BottomStart else Alignment.BottomEnd)
                  .padding(horizontal = 18.dp, vertical = 48.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(Color(0x8804120A))
                  .border(1.dp, PhosphorDim, RoundedCornerShape(6.dp))
                  .padding(horizontal = 8.dp, vertical = 3.dp),
              ) {
                Text(
                  text = serveText,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = PhosphorHot,
                )
              }
            }
          }
        }
      }

      // RIGHT CONTROL CONSOLE (Huge hit/serve button in 1P mode, or P2 angle + hit in 2P mode)
      RightControlConsole(
        hud = hud,
        onAngleChange = { viewModel.setPlayerAngle(2, it) },
        onHit = { playerIdx -> viewModel.triggerHitOrServe(playerIdx) },
        modifier = Modifier
          .width(128.dp)
          .fillMaxHeight(),
      )
    }
  }

  if (hud.showHistoryDialog) {
    HistoryPlaqueDialog(
      onDismiss = { viewModel.setHistoryDialogVisible(false) },
    )
  }
}

@Composable
private fun TopBezelBar(
  hud: HudSnapshot,
  onToggleMode: () -> Unit,
  onToggleAutoReturn: () -> Unit,
  onToggleAudio: () -> Unit,
  onReset: () -> Unit,
  onOpenHistory: () -> Unit,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val compactLabels = maxWidth < 460.dp
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(ChassisPanel)
        .border(1.dp, ChassisBorder, RoundedCornerShape(10.dp))
        .padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Score P1
      ScoreReadout(
        label = stringResource(R.string.label_p1),
        score = hud.score1,
        isServing = hud.serving && hud.server == 1,
        testTag = "score_p1",
      )

      // Compact bezel switches
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        BezelChipButton(
          label = if (hud.mode == GameMode.SINGLE_PLAYER_AI) {
            stringResource(R.string.label_mode_1p)
          } else {
            stringResource(R.string.label_mode_2p)
          },
          icon = if (hud.mode == GameMode.SINGLE_PLAYER_AI) Icons.Filled.Person else Icons.Filled.People,
          active = hud.mode == GameMode.TWO_PLAYERS_LOCAL,
          contentDescription = stringResource(R.string.cd_toggle_mode),
          onClick = onToggleMode,
          testTag = "mode_toggle_button",
        )
        BezelChipButton(
          label = stringResource(R.string.label_auto_short),
          active = hud.autoReturnEnabled,
          contentDescription = stringResource(R.string.cd_auto_return),
          onClick = onToggleAutoReturn,
          testTag = "auto_return_button",
        )
        BezelChipButton(
          label = if (compactLabels) {
            ""
          } else if (hud.audioEnabled) {
            stringResource(R.string.label_audio_on)
          } else {
            stringResource(R.string.label_audio_off)
          },
          icon = if (hud.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
          active = hud.audioEnabled,
          contentDescription = stringResource(R.string.cd_toggle_audio),
          onClick = onToggleAudio,
          testTag = "audio_toggle_button",
        )
        BezelChipButton(
          label = if (compactLabels) "" else stringResource(R.string.label_reset),
          icon = Icons.Filled.Refresh,
          contentDescription = stringResource(R.string.cd_reset),
          onClick = onReset,
          testTag = "reset_button",
        )
        BezelChipButton(
          label = stringResource(R.string.label_history),
          icon = Icons.Filled.HistoryEdu,
          amberAccent = true,
          contentDescription = stringResource(R.string.cd_history),
          onClick = onOpenHistory,
          testTag = "history_button",
        )
      }

      // Score P2 / IA
      ScoreReadout(
        label = if (hud.mode == GameMode.TWO_PLAYERS_LOCAL) {
          stringResource(R.string.label_p2)
        } else {
          stringResource(R.string.label_ia)
        },
        score = hud.score2,
        isServing = hud.serving && hud.server == 2,
        testTag = "score_p2",
      )
    }
  }
}

@Composable
private fun ScoreReadout(
  label: String,
  score: Int,
  isServing: Boolean,
  testTag: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    modifier = Modifier.testTag(testTag),
  ) {
    Box(
      modifier = Modifier
        .size(6.dp)
        .clip(CircleShape)
        .background(if (isServing) PhosphorCore else PhosphorDim.copy(alpha = 0.5f)),
    )
    Text(
      text = "$label:",
      style = MaterialTheme.typography.labelMedium,
      color = PhosphorMain.copy(alpha = 0.85f),
    )
    Text(
      text = "$score",
      style = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = PhosphorCore,
    )
  }
}

@Composable
private fun LeftControlConsole(
  hud: HudSnapshot,
  onAngleChange: (Int) -> Unit,
  onAngleNudge: (Int) -> Unit,
  onMoveDir: (Float) -> Unit,
  onHit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isTwoPlayers = hud.mode == GameMode.TWO_PLAYERS_LOCAL

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(
        Brush.verticalGradient(listOf(ChassisPanelHighlight, ChassisPanel)),
      )
      .border(1.2.dp, ChassisBorder, RoundedCornerShape(14.dp))
      .padding(horizontal = 6.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = if (isTwoPlayers) stringResource(R.string.label_box_p1) else stringResource(R.string.label_ctrl_p1),
      style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
      color = ControlAmberAccent.copy(alpha = 0.9f),
    )

    RotaryAngleKnob(
      angleDeg = hud.p1AngleDeg,
      onAngleChange = onAngleChange,
      diameter = if (isTwoPlayers) 68.dp else 72.dp,
      testTag = "p1_angle_knob",
    )

    if (isTwoPlayers) {
      TactileHitButton(
        label = if (hud.serving && hud.server == 1) {
          stringResource(R.string.label_serve)
        } else {
          stringResource(R.string.label_hit)
        },
        isHighlighted = hud.serving && hud.server == 1,
        onPress = onHit,
        diameter = 80.dp,
        testTag = "p1_hit_button",
      )
    } else {
      // Fine +/- angle buttons from original HTML5 code
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FineStepButton(
          label = "−",
          contentDescription = stringResource(R.string.label_angle_down),
          onClick = { onAngleNudge(-4) },
          testTag = "angle_down_button",
        )
        FineStepButton(
          label = "+",
          contentDescription = stringResource(R.string.label_angle_up),
          onClick = { onAngleNudge(4) },
          testTag = "angle_up_button",
        )
      }

      // Smooth hold-to-move directional pad
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HoldDirectionButton(
          icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
          contentDescription = stringResource(R.string.label_move_left),
          onPressChange = { pressed -> onMoveDir(if (pressed) -1f else 0f) },
          sizeDp = 52.dp,
          testTag = "move_left_button",
        )
        HoldDirectionButton(
          icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = stringResource(R.string.label_move_right),
          onPressChange = { pressed -> onMoveDir(if (pressed) 1f else 0f) },
          sizeDp = 52.dp,
          testTag = "move_right_button",
        )
      }
    }
  }
}

@Composable
private fun RightControlConsole(
  hud: HudSnapshot,
  onAngleChange: (Int) -> Unit,
  onHit: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isTwoPlayers = hud.mode == GameMode.TWO_PLAYERS_LOCAL

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(
        Brush.verticalGradient(listOf(ChassisPanelHighlight, ChassisPanel)),
      )
      .border(1.2.dp, ChassisBorder, RoundedCornerShape(14.dp))
      .padding(horizontal = 6.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    if (isTwoPlayers) {
      Text(
        text = stringResource(R.string.label_box_p2),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
        color = ControlAmberAccent.copy(alpha = 0.9f),
      )

      RotaryAngleKnob(
        angleDeg = hud.p2AngleDeg,
        onAngleChange = onAngleChange,
        diameter = 68.dp,
        testTag = "p2_angle_knob",
      )

      TactileHitButton(
        label = if (hud.serving && hud.server == 2) {
          stringResource(R.string.label_serve)
        } else {
          stringResource(R.string.label_hit)
        },
        isHighlighted = hud.serving && hud.server == 2,
        onPress = { onHit(2) },
        diameter = 80.dp,
        testTag = "p2_hit_button",
      )
    } else {
      // Iconic Brookhaven brass plaque + power LED
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = stringResource(R.string.label_brookhaven),
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.sp,
            letterSpacing = 1.2.sp,
          ),
          color = ControlAmberAccent.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(if (hud.audioEnabled) PhosphorMain else PhosphorDim),
          )
          Text(
            text = stringResource(R.string.label_oct_1958),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = PhosphorBright.copy(alpha = 0.78f),
          )
        }
      }

      // Primary right-thumb GOLPE / SAQUE button for P1 ergonomics
      TactileHitButton(
        label = if (hud.serving && hud.server == 1) {
          stringResource(R.string.label_serve)
        } else {
          stringResource(R.string.label_hit_serve)
        },
        isHighlighted = hud.serving && hud.server == 1,
        onPress = { onHit(1) },
        diameter = 96.dp,
        testTag = "hit_serve_button",
      )

      // Compact analog telemetry readout
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = stringResource(R.string.label_best_rally, hud.bestRally),
          style = MaterialTheme.typography.labelSmall,
          color = PhosphorMain.copy(alpha = 0.8f),
        )
        Text(
          text = stringResource(R.string.label_donner_m30),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
          color = PhosphorDim.copy(alpha = 0.9f),
        )
      }
    }
  }
}
