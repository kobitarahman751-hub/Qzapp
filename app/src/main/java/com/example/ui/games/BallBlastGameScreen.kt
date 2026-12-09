package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.QzBackground
import com.example.ui.theme.QzBlack
import com.example.ui.theme.QzOrange
import com.example.ui.theme.QzOrangeDeep
import com.example.ui.theme.QzPeachOrange
import kotlin.math.hypot
import kotlin.random.Random

private data class BlastBall(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var hp: Int,
    val radius: Float,
    val color: Color
)

private data class Pellet(var x: Float, var y: Float)

@Composable
fun BallBlastGameScreen(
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
    var cannonX by remember { mutableFloatStateOf(0.5f) }
    var isGameOver by remember { mutableStateOf(false) }
    var resultRecorded by remember { mutableStateOf(false) }
    var resetTrigger by remember { mutableIntStateOf(0) }

    val balls = remember { mutableStateListOf<BlastBall>() }
    val pellets = remember { mutableStateListOf<Pellet>() }

    fun spawnBall(currentScore: Int) {
        val hp = (4 + currentScore / 18 + Random.nextInt(1, 8)).coerceAtMost(35)
        val radius = (0.055f + (hp / 35f) * 0.03f)
        val palette = listOf(QzOrange, QzPeachOrange, QzOrangeDeep, QzBlack)
        balls.add(
            BlastBall(
                x = Random.nextFloat().coerceIn(0.15f, 0.85f),
                y = 0.08f,
                vx = if (Random.nextBoolean()) 0.22f else -0.22f,
                vy = 0.05f,
                hp = hp,
                radius = radius,
                color = palette[Random.nextInt(palette.size)]
            )
        )
    }

    fun restartGame() {
        score = 0
        cannonX = 0.5f
        isGameOver = false
        resultRecorded = false
        balls.clear()
        pellets.clear()
        resetTrigger += 1
    }

    GameRewardCoordinator(
        controller = rewardController,
        gameTitle = "Ball Blast",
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
        if (balls.isEmpty()) spawnBall(score)
        var lastNanos = 0L
        var fireTimer = 0f
        var spawnTimer = 0f

        while (!isGameOver && !rewardController.isAdBusy) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = frameNanos

                fireTimer += dt
                if (fireTimer >= 0.11f) {
                    fireTimer = 0f
                    pellets.add(Pellet(cannonX, 0.85f))
                }

                spawnTimer += dt
                if (spawnTimer >= 3.2f && balls.size < 4) {
                    spawnTimer = 0f
                    spawnBall(score)
                }

                // Move pellets
                val pelletIter = pellets.listIterator()
                while (pelletIter.hasNext()) {
                    val p = pelletIter.next()
                    val ny = p.y - 1.35f * dt
                    if (ny < 0.02f) {
                        pelletIter.remove()
                    } else {
                        pelletIter.set(p.copy(y = ny))
                    }
                }

                // Move balls & check collisions
                val ballIter = balls.listIterator()
                while (ballIter.hasNext()) {
                    val b = ballIter.next()
                    val nvy = b.vy + 0.65f * dt
                    var nx = b.x + b.vx * dt
                    var ny = b.y + nvy * dt
                    var nvx = b.vx

                    if (nx < b.radius) {
                        nx = b.radius
                        nvx = kotlin.math.abs(nvx)
                    } else if (nx > 1f - b.radius) {
                        nx = 1f - b.radius
                        nvx = -kotlin.math.abs(nvx)
                    }

                    var finalVy = nvy
                    if (ny > 0.88f - b.radius) {
                        ny = 0.88f - b.radius
                        finalVy = -0.62f
                    }

                    // Check pellet hits
                    var remainingHp = b.hp
                    val pIter = pellets.listIterator()
                    while (pIter.hasNext() && remainingHp > 0) {
                        val p = pIter.next()
                        if (hypot(p.x - nx, (p.y - ny) * 1.4f) < b.radius * 1.25f) {
                            pIter.remove()
                            remainingHp -= 1
                            score += 2
                        }
                    }

                    if (remainingHp <= 0) {
                        score += 10
                        ballIter.remove()
                        if (balls.isEmpty()) spawnBall(score)
                    } else {
                        // Check cannon hit
                        if (hypot(nx - cannonX, (ny - 0.89f) * 1.35f) < b.radius + 0.045f) {
                            isGameOver = true
                        }
                        ballIter.set(b.copy(x = nx, y = ny, vx = nvx, vy = finalVy, hp = remainingHp))
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = QzBackground,
        topBar = {
            GameTopBar(
                title = "Ball Blast",
                subtitle = "Drag to move • Best: ${maxOf(bestScore, score.toLong())}",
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
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (!isGameOver && !rewardController.isAdBusy && size.width > 0) {
                                cannonX = (cannonX + dragAmount.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                            }
                        }
                    }
            ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val floorY = h * 0.90f

                // Floor line
                drawLine(
                    color = QzBlack.copy(alpha = 0.12f),
                    start = Offset(0f, floorY),
                    end = Offset(w, floorY),
                    strokeWidth = 2.dp.toPx()
                )

                // Pellets
                pellets.forEach { p ->
                    drawCircle(
                        color = QzOrange,
                        radius = 4.5.dp.toPx(),
                        center = Offset(p.x * w, p.y * h)
                    )
                }

                // Balls with numbers
                val textPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = 16.dp.toPx()
                    isFakeBoldText = true
                }
                balls.forEach { b ->
                    val cx = b.x * w
                    val cy = b.y * h
                    val r = b.radius * w
                    drawCircle(color = b.color, radius = r, center = Offset(cx, cy))
                    drawContext.canvas.nativeCanvas.drawText(
                        b.hp.toString(),
                        cx,
                        cy + 6.dp.toPx(),
                        textPaint
                    )
                }

                // Cannon
                val cx = cannonX * w
                drawRoundRect(
                    color = QzBlack,
                    topLeft = Offset(cx - 18.dp.toPx(), floorY - 26.dp.toPx()),
                    size = Size(36.dp.toPx(), 26.dp.toPx()),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )
                drawRoundRect(
                    color = QzOrange,
                    topLeft = Offset(cx - 7.dp.toPx(), floorY - 40.dp.toPx()),
                    size = Size(14.dp.toPx(), 20.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
                drawCircle(
                    color = QzOrange,
                    radius = 7.dp.toPx(),
                    center = Offset(cx - 14.dp.toPx(), floorY)
                )
                drawCircle(
                    color = QzOrange,
                    radius = 7.dp.toPx(),
                    center = Offset(cx + 14.dp.toPx(), floorY)
                )
            }

            if (isGameOver) {
                GameOverOverlay(
                    title = "Cannon Hit!",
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
