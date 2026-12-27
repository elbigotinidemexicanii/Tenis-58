package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

enum class GameMode {
  SINGLE_PLAYER_AI,
  TWO_PLAYERS_LOCAL,
}

enum class SoundEvent {
  HIT_P1,
  HIT_P2,
  BOUNCE,
  NET,
  SCORE,
  DIAL_TICK,
  BUTTON_CLICK,
}

enum class BurstKind {
  HIT,
  BOUNCE,
  NET,
  SCORE,
}

data class TrailPoint(
  var x: Float,
  var y: Float,
  var ageSec: Float,
)

data class PhosphorBurst(
  val x: Float,
  val y: Float,
  var ageSec: Float = 0f,
  val maxAgeSec: Float = 0.42f,
  val maxRadius: Float = 36f,
  val kind: BurstKind = BurstKind.HIT,
)

data class PlayerState(
  var x: Float,
  var y: Float,
  var vx: Float = 0f,
  var hitCooldown: Float = 0f,
  var swingTimer: Float = 0f,
  var angleDeg: Int = TennisGameEngine.ANGLE_DEFAULT,
)

data class BallState(
  var x: Float,
  var y: Float,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var bounces: Int = 0,
  var lastSide: Int = 1,
)

data class HudSnapshot(
  val score1: Int = 0,
  val score2: Int = 0,
  val p1AngleDeg: Int = TennisGameEngine.ANGLE_DEFAULT,
  val p2AngleDeg: Int = TennisGameEngine.ANGLE_DEFAULT,
  val server: Int = 1,
  val serving: Boolean = true,
  val mode: GameMode = GameMode.SINGLE_PLAYER_AI,
  val audioEnabled: Boolean = true,
  val autoReturnEnabled: Boolean = true,
  val showHistoryDialog: Boolean = false,
  val rallyCount: Int = 0,
  val bestRally: Int = 0,
  val pointBannerWinner: Int = 0,
  val pointBannerAlpha: Float = 0f,
)

/**
 * Pure Kotlin physics engine faithfully adapted from Osciloscopio_1958.
 * Coordinate space: 800 x 500 matching the original HTML5 canvas.
 */
class TennisGameEngine(
  private val onSoundEvent: (SoundEvent) -> Unit,
  private val onHudDirty: () -> Unit,
) {
  companion object {
    const val WORLD_WIDTH = 800f
    const val WORLD_HEIGHT = 500f
    const val GROUND_Y = WORLD_HEIGHT - 56f
    const val NET_X = WORLD_WIDTH / 2f
    const val NET_HEIGHT = 82f
    const val GRAVITY = 640f
    const val BALL_SPEED = 470f
    const val MOVE_SPEED = 260f
    const val ANGLE_MIN = 18
    const val ANGLE_MAX = 62
    const val ANGLE_DEFAULT = 34
    const val TRAIL_MAX_AGE = 0.60f
    private const val TRAIL_MAX_POINTS = 48
    private const val AI_SERVE_DELAY_SEC = 0.90f
  }

  val p1 = PlayerState(x = 135f, y = GROUND_Y, angleDeg = ANGLE_DEFAULT)
  val p2 = PlayerState(x = WORLD_WIDTH - 135f, y = GROUND_Y, angleDeg = ANGLE_DEFAULT)
  val ball = BallState(x = 175f, y = GROUND_Y - 110f)

  val trail = ArrayList<TrailPoint>(TRAIL_MAX_POINTS)
  val bursts = ArrayList<PhosphorBurst>(12)

  var score1: Int = 0
    private set
  var score2: Int = 0
    private set
  var server: Int = 1
    private set
  var serving: Boolean = true
    private set
  var mode: GameMode = GameMode.SINGLE_PLAYER_AI
    private set
  var autoReturnEnabled: Boolean = true
    private set
  var rallyCount: Int = 0
    private set
  var bestRally: Int = 0
    private set
  var elapsedSec: Float = 0f
    private set

  var pointBannerWinner: Int = 0
    private set
  var pointBannerTimer: Float = 0f
    private set

  // Live input state
  var p1MoveDir: Float = 0f // -1f left, +1f right, 0f idle
  var p2MoveDir: Float = 0f
  private var p1DragTargetX: Float? = null
  private var p2DragTargetX: Float? = null

  private var aiServeTimer: Float = 0f
  private var trailEmitAccum: Float = 0f
  private var lastBannerVisible: Boolean = false

  fun setMode(newMode: GameMode) {
    if (mode == newMode) return
    mode = newMode
    onSoundEvent(SoundEvent.BUTTON_CLICK)
    resetMatch(emitSound = false)
  }

  fun setAutoReturn(enabled: Boolean) {
    autoReturnEnabled = enabled
    onSoundEvent(SoundEvent.BUTTON_CLICK)
    onHudDirty()
  }

  fun setPlayerAngle(playerIndex: Int, newAngleDeg: Int, playTick: Boolean = true) {
    val clamped = newAngleDeg.coerceIn(ANGLE_MIN, ANGLE_MAX)
    val player = if (playerIndex == 1) p1 else p2
    if (player.angleDeg != clamped) {
      player.angleDeg = clamped
      if (playTick) onSoundEvent(SoundEvent.DIAL_TICK)
      onHudDirty()
    }
  }

  fun nudgePlayerAngle(playerIndex: Int, delta: Int) {
    val player = if (playerIndex == 1) p1 else p2
    setPlayerAngle(playerIndex, player.angleDeg + delta, playTick = true)
  }

  fun setDragTarget(playerIndex: Int, worldX: Float?) {
    if (playerIndex == 1) {
      p1DragTargetX = worldX?.coerceIn(45f, NET_X - 42f)
    } else if (mode == GameMode.TWO_PLAYERS_LOCAL) {
      p2DragTargetX = worldX?.coerceIn(NET_X + 42f, WORLD_WIDTH - 45f)
    }
  }

  fun triggerHitOrServe(playerIndex: Int): Boolean {
    if (playerIndex == 1) {
      if (serving && server == 1) {
        launchBall(p1, dir = 1f)
        p1.hitCooldown = 0.22f
        return true
      }
      val dist = hypot(ball.x - p1.x, ball.y - (p1.y - 18f))
      if (!serving && dist < 96f && p1.hitCooldown <= 0f) {
        launchBall(p1, dir = 1f)
        p1.hitCooldown = 0.22f
        return true
      }
      // Still animate racket swing feedback when tapped early
      p1.swingTimer = 0.16f
      onSoundEvent(SoundEvent.BUTTON_CLICK)
      return false
    } else {
      if (mode != GameMode.TWO_PLAYERS_LOCAL) return false
      if (serving && server == 2) {
        launchBall(p2, dir = -1f)
        p2.hitCooldown = 0.22f
        return true
      }
      val dist = hypot(ball.x - p2.x, ball.y - (p2.y - 18f))
      if (!serving && dist < 96f && p2.hitCooldown <= 0f) {
        launchBall(p2, dir = -1f)
        p2.hitCooldown = 0.22f
        return true
      }
      p2.swingTimer = 0.16f
      onSoundEvent(SoundEvent.BUTTON_CLICK)
      return false
    }
  }

  fun resetMatch(emitSound: Boolean = true) {
    score1 = 0
    score2 = 0
    rallyCount = 0
    pointBannerWinner = 0
    pointBannerTimer = 0f
    lastBannerVisible = false
    trail.clear()
    bursts.clear()
    resetServe(newServer = 1)
    if (emitSound) onSoundEvent(SoundEvent.BUTTON_CLICK)
    onHudDirty()
  }

  private fun resetServe(newServer: Int) {
    server = newServer
    serving = true
    aiServeTimer = AI_SERVE_DELAY_SEC
    p1.x = 135f
    p1.y = GROUND_Y
    p1.vx = 0f
    p1.hitCooldown = 0f
    p2.x = WORLD_WIDTH - 135f
    p2.y = GROUND_Y
    p2.vx = 0f
    p2.hitCooldown = 0f
    p1DragTargetX = null
    p2DragTargetX = null
    ball.x = if (newServer == 1) 175f else WORLD_WIDTH - 175f
    ball.y = GROUND_Y - 100f
    ball.vx = 0f
    ball.vy = 0f
    ball.bounces = 0
    ball.lastSide = newServer
    onHudDirty()
  }

  private fun launchBall(fromPlayer: PlayerState, dir: Float) {
    val rad = (fromPlayer.angleDeg * PI / 180.0).toFloat()
    ball.x = fromPlayer.x + dir * 24f
    ball.y = min(fromPlayer.y - 26f, GROUND_Y - 20f)
    ball.vx = cos(rad) * BALL_SPEED * dir
    ball.vy = -sin(rad) * BALL_SPEED
    ball.bounces = 0
    ball.lastSide = if (dir > 0f) 1 else 2
    fromPlayer.swingTimer = 0.24f

    if (serving) {
      serving = false
      rallyCount = 1
    } else {
      rallyCount++
    }
    if (rallyCount > bestRally) bestRally = rallyCount

    spawnBurst(ball.x, ball.y, BurstKind.HIT, maxRadius = 42f, maxAge = 0.34f)
    onSoundEvent(if (dir > 0f) SoundEvent.HIT_P1 else SoundEvent.HIT_P2)
    onHudDirty()
  }

  private fun scorePoint(winner: Int) {
    if (winner == 1) score1++ else score2++
    pointBannerWinner = winner
    pointBannerTimer = 1.25f
    lastBannerVisible = true
    rallyCount = 0
    spawnBurst(
      x = ball.x.coerceIn(28f, WORLD_WIDTH - 28f),
      y = ball.y.coerceIn(28f, GROUND_Y),
      kind = BurstKind.SCORE,
      maxRadius = 68f,
      maxAge = 0.55f,
    )
    onSoundEvent(SoundEvent.SCORE)
    resetServe(newServer = if (winner == 1) 2 else 1)
  }

  private fun spawnBurst(
    x: Float,
    y: Float,
    kind: BurstKind,
    maxRadius: Float,
    maxAge: Float,
  ) {
    if (bursts.size >= 12) bursts.removeAt(0)
    bursts.add(PhosphorBurst(x = x, y = y, ageSec = 0f, maxAgeSec = maxAge, maxRadius = maxRadius, kind = kind))
  }

  fun step(rawDtSec: Float) {
    val dt = rawDtSec.coerceIn(0f, 0.033f)
    if (dt <= 0f) return
    elapsedSec += dt

    p1.hitCooldown = (p1.hitCooldown - dt).coerceAtLeast(0f)
    p2.hitCooldown = (p2.hitCooldown - dt).coerceAtLeast(0f)
    p1.swingTimer = (p1.swingTimer - dt).coerceAtLeast(0f)
    p2.swingTimer = (p2.swingTimer - dt).coerceAtLeast(0f)

    if (pointBannerTimer > 0f) {
      pointBannerTimer = (pointBannerTimer - dt).coerceAtLeast(0f)
      if (pointBannerTimer == 0f && lastBannerVisible) {
        lastBannerVisible = false
        onHudDirty()
      }
    }

    // Age phosphor trail
    var i = trail.size - 1
    while (i >= 0) {
      val tp = trail[i]
      tp.ageSec += dt
      if (tp.ageSec >= TRAIL_MAX_AGE) trail.removeAt(i)
      i--
    }

    // Age bursts
    var bIdx = bursts.size - 1
    while (bIdx >= 0) {
      val burst = bursts[bIdx]
      burst.ageSec += dt
      if (burst.ageSec >= burst.maxAgeSec) bursts.removeAt(bIdx)
      bIdx--
    }

    // Player 1 movement (buttons or direct drag on left court)
    val p1Drag = p1DragTargetX
    if (p1MoveDir != 0f) {
      p1.vx = p1MoveDir * MOVE_SPEED
      p1.x = (p1.x + p1.vx * dt).coerceIn(45f, NET_X - 42f)
    } else if (p1Drag != null) {
      val dx = p1Drag - p1.x
      p1.vx = (dx * 12f).coerceIn(-MOVE_SPEED * 1.6f, MOVE_SPEED * 1.6f)
      p1.x = (p1.x + p1.vx * dt).coerceIn(45f, NET_X - 42f)
    } else {
      p1.vx = 0f
    }

    // Player 2 movement (AI or local human)
    if (mode == GameMode.SINGLE_PLAYER_AI) {
      updateAi(dt)
    } else {
      val p2Drag = p2DragTargetX
      if (p2MoveDir != 0f) {
        p2.vx = p2MoveDir * MOVE_SPEED
        p2.x = (p2.x + p2.vx * dt).coerceIn(NET_X + 42f, WORLD_WIDTH - 45f)
      } else if (p2Drag != null) {
        val dx = p2Drag - p2.x
        p2.vx = (dx * 12f).coerceIn(-MOVE_SPEED * 1.6f, MOVE_SPEED * 1.6f)
        p2.x = (p2.x + p2.vx * dt).coerceIn(NET_X + 42f, WORLD_WIDTH - 45f)
      } else {
        p2.vx = 0f
      }
    }

    if (serving) {
      ball.x = if (server == 1) p1.x + 34f else p2.x - 34f
      ball.y = GROUND_Y - 95f + sin(elapsedSec * 6f) * 8f
      trail.clear()
      return
    }

    // Integrate ball physics (exact constants from attached HTML5 code)
    ball.vy += GRAVITY * dt
    ball.x += ball.vx * dt
    ball.y += ball.vy * dt

    // Record phosphor trail at steady density
    trailEmitAccum += dt
    if (trailEmitAccum >= 0.014f || trail.isEmpty()) {
      trailEmitAccum = 0f
      if (trail.size >= TRAIL_MAX_POINTS) trail.removeAt(0)
      trail.add(TrailPoint(ball.x, ball.y, 0f))
    }

    // Central net collision
    if (abs(ball.x - NET_X) < 6f && ball.y > GROUND_Y - NET_HEIGHT) {
      ball.vx *= -0.55f
      ball.x = if (ball.x < NET_X) NET_X - 8f else NET_X + 8f
      spawnBurst(NET_X, ball.y, BurstKind.NET, maxRadius = 26f, maxAge = 0.28f)
      onSoundEvent(SoundEvent.NET)
    }

    // Ground bounce
    if (ball.y >= GROUND_Y - 5f) {
      ball.y = GROUND_Y - 5f
      ball.vy = -abs(ball.vy) * 0.74f
      ball.vx *= 0.92f
      ball.bounces++
      spawnBurst(ball.x, GROUND_Y, BurstKind.BOUNCE, maxRadius = 32f, maxAge = 0.34f)
      onSoundEvent(SoundEvent.BOUNCE)

      val side = if (ball.x < NET_X) 1 else 2
      if (ball.bounces >= 2) {
        scorePoint(winner = if (side == 1) 2 else 1)
        return
      }
    }

    // Close-range auto-return for P1 (matches original HTML5 code when enabled)
    if (autoReturnEnabled && ball.vx < 0f && p1.hitCooldown <= 0f) {
      val dist1 = hypot(ball.x - p1.x, ball.y - (p1.y - 18f))
      if (dist1 < 54f) {
        launchBall(p1, dir = 1f)
        p1.hitCooldown = 0.22f
      }
    }

    // Close-range auto-return for P2 in 2P mode when autoReturnEnabled
    if (mode == GameMode.TWO_PLAYERS_LOCAL && autoReturnEnabled && ball.vx > 0f && p2.hitCooldown <= 0f) {
      val dist2 = hypot(ball.x - p2.x, ball.y - (p2.y - 18f))
      if (dist2 < 54f) {
        launchBall(p2, dir = -1f)
        p2.hitCooldown = 0.22f
      }
    }

    // Lateral court limits
    if (ball.x < 12f) {
      scorePoint(winner = 2)
    } else if (ball.x > WORLD_WIDTH - 12f) {
      scorePoint(winner = 1)
    }
  }

  private fun updateAi(dt: Float) {
    val targetX = when {
      serving && server == 2 -> WORLD_WIDTH - 150f
      ball.x > NET_X -> (ball.x + 26f).coerceIn(NET_X + 55f, WORLD_WIDTH - 65f)
      else -> WORLD_WIDTH - 155f
    }
    val dx = targetX - p2.x
    p2.vx = (dx * 4.2f).coerceIn(-230f, 230f)
    p2.x = (p2.x + p2.vx * dt).coerceIn(NET_X + 42f, WORLD_WIDTH - 45f)

    if (serving && server == 2) {
      aiServeTimer -= dt
      if (aiServeTimer <= 0f) {
        // Vary AI serve angle subtly for classic lively rallies
        val vary = when ((score1 + score2) % 3) {
          0 -> 34
          1 -> 29
          else -> 40
        }
        p2.angleDeg = vary
        launchBall(p2, dir = -1f)
        p2.hitCooldown = 0.25f
      }
      return
    }

    val dist = hypot(ball.x - p2.x, ball.y - (p2.y - 18f))
    if (!serving && ball.vx > 0f && dist < 56f && p2.hitCooldown <= 0f) {
      // AI picks a natural return angle based on distance from net
      val distFromNet = (p2.x - NET_X).coerceIn(60f, 340f)
      p2.angleDeg = (26f + (distFromNet / 340f) * 20f).toInt().coerceIn(ANGLE_MIN, ANGLE_MAX)
      launchBall(p2, dir = -1f)
      p2.hitCooldown = 0.25f
    }
  }

  fun computeServePreviewPoints(maxPoints: Int = 22): List<Pair<Float, Float>> {
    if (!serving) return emptyList()
    val shooter = if (server == 1) p1 else p2
    val dir = if (server == 1) 1f else -1f
    val rad = (shooter.angleDeg * PI / 180.0).toFloat()
    var x = shooter.x + dir * 24f
    var y = min(shooter.y - 26f, GROUND_Y - 20f)
    val vx = cos(rad) * BALL_SPEED * dir
    var vy = -sin(rad) * BALL_SPEED
    val dt = 0.042f
    val pts = ArrayList<Pair<Float, Float>>(maxPoints)
    for (i in 0 until maxPoints) {
      x += vx * dt
      vy += GRAVITY * dt
      y += vy * dt
      if (y > GROUND_Y - 4f || x < 16f || x > WORLD_WIDTH - 16f) break
      pts.add(x to y)
    }
    return pts
  }

  fun buildHudSnapshot(
    audioEnabled: Boolean,
    showHistoryDialog: Boolean,
  ): HudSnapshot {
    return HudSnapshot(
      score1 = score1,
      score2 = score2,
      p1AngleDeg = p1.angleDeg,
      p2AngleDeg = p2.angleDeg,
      server = server,
      serving = serving,
      mode = mode,
      audioEnabled = audioEnabled,
      autoReturnEnabled = autoReturnEnabled,
      showHistoryDialog = showHistoryDialog,
      rallyCount = rallyCount,
      bestRally = bestRally,
      pointBannerWinner = pointBannerWinner,
      pointBannerAlpha = (pointBannerTimer / 0.35f).coerceIn(0f, 1f),
    )
  }
}
