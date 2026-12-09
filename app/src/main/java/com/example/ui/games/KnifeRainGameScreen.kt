package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.QzBackground
import com.example.ui.theme.QzBlack
import com.example.ui.theme.QzCardBg
import com.example.ui.theme.QzMuted
import com.example.ui.theme.QzOrange
import com.example.ui.theme.QzPeachOrange
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class Spark(val x: Float, val y: Float, val vx: Float, val vy: Float, var life: Float)

@Composable
fun KnifeRainGameScreen(
    bestScore: Long,
    tempBalance: Long,
    level: Long,
    levelProgress: Long,
    dailyCoinsEarnedToday: Long = 0L,
    isDailyLimitReached: Boolean = false,
    onBack: () -> Unit,
    onGameOver: (score: Int) -> Unit,
    onCollectAdReward: (
        gameTitle: String,
        onSuccess: (newTempBalance: Long, coinsAddedToMain: Long, leveledUp: Boolean) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onClaimTempBalance: (
        onSuccess: (claimedCoins: Long) -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    val rewardController = rememberGameRewardController()
    var score by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(1) }
    var knivesLeft by remember { mutableIntStateOf(6) }
    var targetAngle by remember { mutableFloatStateOf(0f) }
    var flyingKnifeY by remember { mutableStateOf<Float?>(null) }
    var isGameOver by remember { mutableStateOf(false) }
    var resultRecorded by remember { mutableStateOf(false) }
    var resetTrigger by remember { mutableIntStateOf(0) }

    val stuckAngles = remember { mutableStateListOf<Float>() }
    val sparks = remember { mutableStateListOf<Spark>() }

    fun restartGame() {
        score = 0
        stage = 1
        knivesLeft = 6
        targetAngle = 0f
        flyingKnifeY = null
        isGameOver = false
        resultRecorded = false
        stuckAngles.clear()
        sparks.clear()
        resetTrigger += 1
    }

    GameRewardCoordinator(
        controller = rewardController,
        gameTitle = "Knife Rain",
        onCollectAdReward = onCollectAdReward,
        onClaimTempBalance = onClaimTempBalance
    )

    LaunchedEffect(isGameOver) {
        if (isGameOver && !resultRecorded) {
            resultRecorded = true
            // Game Score NEVER adds coins to Main Balance or Temp Balance
            onGameOver(score)
        }
    }

    LaunchedEffect(resetTrigger, isGameOver, rewardController.isAdBusy) {
        if (isGameOver || rewardController.isAdBusy) return@LaunchedEffect
        var lastNanos = 0L
        while (!isGameOver && !rewardController.isAdBusy) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = frameNanos

                val direction = if (stage % 2 == 1) 1f else -1f
                val speedDeg = (115f + stage * 22f) * direction
                targetAngle = (targetAngle + speedDeg * dt) % 360f

                val currentFly = flyingKnifeY
                if (currentFly != null) {
                    val nextY = currentFly - 2.9f * dt
                    if (nextY <= 0.45f) {
                        // Impact on bottom of target (90 degrees in screen coords, normalized relative to wheel)
                        val hitRelAngle = ((90f - targetAngle) % 360f + 360f) % 360f
                        val collision = stuckAngles.any { existing ->
                            val diff = abs(hitRelAngle - existing)
                            val wrapDiff = minOf(diff, 360f - diff)
                            wrapDiff < 15f
                        }
                        if (collision) {
                            isGameOver = true
                            flyingKnifeY = null
                        } else {
                            stuckAngles.add(hitRelAngle)
                            score += 10
                            knivesLeft -= 1
                            flyingKnifeY = null
                            for (i in 0 until 8) {
                                val a = (i * 45f) * (PI.toFloat() / 180f)
                                sparks.add(Spark(0.5f, 0.45f, cos(a) * 0.4f, sin(a) * 0.4f, 0.35f))
                            }
                            if (knivesLeft <= 0) {
                                stage += 1
                                score += 20
                                knivesLeft = 6 + (stage - 1).coerceAtMost(3)
                                stuckAngles.clear()
                                // Pre-seed 1 or 2 obstacle knives on higher stages
                                if (stage >= 2) stuckAngles.add(0f)
                                if (stage >= 4) stuckAngles.add(180f)
                            }
                        }
                    } else {
                        flyingKnifeY = nextY
                    }
                }

                val iter = sparks.listIterator()
                while (iter.hasNext()) {
                    val s = iter.next()
                    s.life -= dt
                    if (s.life <= 0f) {
                        iter.remove()
                    } else {
                        iter.set(s.copy(x = s.x + s.vx * dt, y = s.y + s.vy * dt, life = s.life))
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = QzBackground,
        topBar = {
            GameTopBar(
                title = "Knife Rain",
                subtitle = "Stage $stage • Best: ${maxOf(bestScore, score.toLong())}",
                score = score,
                tempBalance = tempBalance,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(QzBackground)
                .padding(innerPadding)
        ) {
            GameCoinRewardBar(
                tempBalance = tempBalance,
                level = level,
                levelProgress = levelProgress,
                controller = rewardController,
                dailyCoinsEarnedToday = dailyCoinsEarnedToday,
                isDailyLimitReached = isDailyLimitReached
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(isGameOver, rewardController.isAdBusy) {
                        detectTapGestures {
                            if (!isGameOver && !rewardController.isAdBusy && flyingKnifeY == null) {
                                flyingKnifeY = 0.80f
                            }
                        }
                    }
            ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w * 0.5f, h * 0.34f)
                val wheelRadius = minOf(w, h) * 0.17f

                // Draw stuck knives behind wheel edge
                stuckAngles.forEach { relAngle ->
                    val worldAngle = targetAngle + relAngle
                    rotate(degrees = worldAngle - 90f, pivot = center) {
                        // Knife protruding downward from wheel center
                        drawRoundRect(
                            color = QzBlack,
                            topLeft = Offset(center.x - 5.dp.toPx(), center.y + wheelRadius * 0.72f),
                            size = Size(10.dp.toPx(), wheelRadius * 0.65f),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRect(
                            color = Color(0xFFF3D2C4),
                            topLeft = Offset(center.x - 3.dp.toPx(), center.y + wheelRadius * 0.48f),
                            size = Size(6.dp.toPx(), wheelRadius * 0.36f)
                        )
                    }
                }

                // Target wheel
                rotate(degrees = targetAngle, pivot = center) {
                    drawCircle(
                        color = QzBlack,
                        radius = wheelRadius,
                        center = center
                    )
                    drawCircle(
                        color = QzOrange,
                        radius = wheelRadius * 0.78f,
                        center = center
                    )
                    drawCircle(
                        color = QzCardBg,
                        radius = wheelRadius * 0.44f,
                        center = center
                    )
                    drawCircle(
                        color = QzPeachOrange,
                        radius = wheelRadius * 0.22f,
                        center = center
                    )
                }

                // Flying knife or ready knife at bottom
                val knifeYFraction = flyingKnifeY ?: 0.82f
                val knifeTop = Offset(w * 0.5f, h * knifeYFraction)
                val bladePath = Path().apply {
                    moveTo(knifeTop.x, knifeTop.y)
                    lineTo(knifeTop.x - 8.dp.toPx(), knifeTop.y + 32.dp.toPx())
                    lineTo(knifeTop.x + 8.dp.toPx(), knifeTop.y + 32.dp.toPx())
                    close()
                }
                drawPath(bladePath, color = Color(0xFFC98B83))
                drawRoundRect(
                    color = QzOrange,
                    topLeft = Offset(knifeTop.x - 6.dp.toPx(), knifeTop.y + 32.dp.toPx()),
                    size = Size(12.dp.toPx(), 26.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )

                // Sparks
                sparks.forEach { s ->
                    drawCircle(
                        color = QzOrange.copy(alpha = (s.life / 0.35f).coerceIn(0f, 1f)),
                        radius = 4.dp.toPx(),
                        center = Offset(s.x * w, s.y * h)
                    )
                }
            }

            // Remaining knives indicator on left
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Knives left: $knivesLeft",
                    style = MaterialTheme.typography.labelLarge,
                    color = QzBlack
                )
                Text(
                    text = "Tap anywhere to throw",
                    style = MaterialTheme.typography.bodySmall,
                    color = QzMuted
                )
            }

            if (isGameOver) {
                GameOverOverlay(
                    title = "Knife Collision!",
                    score = score,
                    tempBalance = tempBalance,
                    level = level,
                    levelProgress = levelProgress,
                    controller = rewardController,
                    dailyCoinsEarnedToday = dailyCoinsEarnedToday,
                    isDailyLimitReached = isDailyLimitReached,
                    onPlayAgain = ::restartGame,
                    onBackHome = onBack
                )
            }
            }
        }
    }
}
