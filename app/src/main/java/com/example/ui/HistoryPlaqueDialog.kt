package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisDeep
import com.example.ui.theme.ChassisPanel
import com.example.ui.theme.ControlAmberAccent
import com.example.ui.theme.ControlOutline
import com.example.ui.theme.ControlSurface
import com.example.ui.theme.PhosphorBright
import com.example.ui.theme.PhosphorCore
import com.example.ui.theme.PhosphorHot
import com.example.ui.theme.PhosphorMain

@Composable
fun HistoryPlaqueDialog(
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0xAA020704))
        .padding(horizontal = 24.dp, vertical = 16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .widthIn(max = 580.dp)
          .fillMaxWidth()
          .border(1.5.dp, ControlAmberAccent.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = ChassisPanel,
      ) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp),
                color = ControlAmberAccent,
              )
              Text(
                text = stringResource(R.string.crt_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = PhosphorMain.copy(alpha = 0.85f),
              )
            }
          }

          HorizontalDivider(color = ChassisBorder)

          Text(
            text = stringResource(R.string.history_body_1),
            style = MaterialTheme.typography.bodyMedium,
            color = PhosphorHot,
          )
          Text(
            text = stringResource(R.string.history_body_2),
            style = MaterialTheme.typography.bodyMedium,
            color = PhosphorBright.copy(alpha = 0.92f),
          )
          Text(
            text = stringResource(R.string.history_body_3),
            style = MaterialTheme.typography.bodyMedium,
            color = PhosphorBright.copy(alpha = 0.92f),
          )

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(ControlSurface)
              .border(1.dp, ControlOutline, RoundedCornerShape(10.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = stringResource(R.string.history_controls_tip),
              style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
              color = PhosphorMain,
            )
          }

          Spacer(modifier = Modifier.height(2.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            Box(
              modifier = Modifier
                .defaultMinSize(minWidth = 104.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PhosphorMain)
                .clickable(role = Role.Button, onClick = onDismiss)
                .testTag("history_close_button")
                .padding(horizontal = 20.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = stringResource(R.string.label_close),
                style = MaterialTheme.typography.labelLarge,
                color = ChassisDeep,
              )
            }
          }
        }
      }
    }
  }
}
