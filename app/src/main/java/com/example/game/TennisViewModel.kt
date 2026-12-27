package com.example.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.audio.OscilloscopeAudioEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TennisViewModel : ViewModel() {
  private val audioEngine = OscilloscopeAudioEngine()

  private var audioEnabled: Boolean = true
  private var showHistoryDialog: Boolean = false

  val engine: TennisGameEngine = TennisGameEngine(
    onSoundEvent = { event ->
      when (event) {
        SoundEvent.HIT_P1 -> audioEngine.playHitP1()
        SoundEvent.HIT_P2 -> audioEngine.playHitP2()
        SoundEvent.BOUNCE -> audioEngine.playBounce()
        SoundEvent.NET -> audioEngine.playNet()
        SoundEvent.SCORE -> audioEngine.playScore()
        SoundEvent.DIAL_TICK -> audioEngine.playDialTick()
        SoundEvent.BUTTON_CLICK -> audioEngine.playButtonClick()
      }
    },
    onHudDirty = { emitHud() },
  )

  private val _hudState = MutableStateFlow(
    engine.buildHudSnapshot(
      audioEnabled = audioEnabled,
      showHistoryDialog = showHistoryDialog,
    ),
  )
  val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

  // Lightweight frame counter read exclusively inside the CRT Canvas draw block
  var frameTick by mutableLongStateOf(0L)
    private set

  fun advanceFrame(dtSec: Float) {
    if (showHistoryDialog) return
    engine.step(dtSec)
    frameTick++
  }

  fun toggleMode() {
    val next = if (engine.mode == GameMode.SINGLE_PLAYER_AI) {
      GameMode.TWO_PLAYERS_LOCAL
    } else {
      GameMode.SINGLE_PLAYER_AI
    }
    engine.setMode(next)
    frameTick++
  }

  fun toggleAudio() {
    audioEnabled = !audioEnabled
    audioEngine.enabled = audioEnabled
    if (audioEnabled) audioEngine.playButtonClick()
    emitHud()
  }

  fun toggleAutoReturn() {
    engine.setAutoReturn(!engine.autoReturnEnabled)
  }

  fun setHistoryDialogVisible(visible: Boolean) {
    showHistoryDialog = visible
    audioEngine.playButtonClick()
    emitHud()
  }

  fun setPlayerAngle(playerIndex: Int, angleDeg: Int) {
    engine.setPlayerAngle(playerIndex, angleDeg)
    frameTick++
  }

  fun nudgePlayerAngle(playerIndex: Int, delta: Int) {
    engine.nudgePlayerAngle(playerIndex, delta)
    frameTick++
  }

  fun setPlayerMoveDir(playerIndex: Int, dir: Float) {
    if (playerIndex == 1) engine.p1MoveDir = dir else engine.p2MoveDir = dir
  }

  fun setCourtDragTarget(playerIndex: Int, worldX: Float?) {
    engine.setDragTarget(playerIndex, worldX)
  }

  fun triggerHitOrServe(playerIndex: Int): Boolean {
    val struck = engine.triggerHitOrServe(playerIndex)
    frameTick++
    return struck
  }

  fun resetMatch() {
    engine.resetMatch(emitSound = true)
    frameTick++
  }

  private fun emitHud() {
    _hudState.value = engine.buildHudSnapshot(
      audioEnabled = audioEnabled,
      showHistoryDialog = showHistoryDialog,
    )
  }

  override fun onCleared() {
    super.onCleared()
    audioEngine.release()
  }
}
