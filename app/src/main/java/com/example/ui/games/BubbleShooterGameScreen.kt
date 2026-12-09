package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.QzBackground
import com.example.ui.theme.QzBlack
import com.example.ui.theme.QzOrange
import com.example.ui.theme.QzOrangeDeep
import com.example.ui.theme.QzPeachOrange
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

private data class GridBubble(
    val row: Int,
    val col: Int,
    val colorIndex: Int
)

private data class FlyingBubble(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val colorIndex: Int
)

private val BubblePalette = listOf(
    QzOrange,
    QzPeachOrange,
    QzBlack,
    QzOrangeDeep
)

@Composable
fun BubbleShooterGameScreen(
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
    val cols = 8
    var score by remember { mutableIntStateOf(0) }
    var shooterColor by remember { mutableIntStateOf(Random.nextInt(BubblePalette.size)) }
    var nextColor by remember { mutableIntStateOf(Random.nextInt(BubblePalette.size)) }
    var flyingBubble by remember { mutableStateOf<FlyingBubble?>(null) }
    var isGameOver by remember { mutableStateOf(false) }
    var resultRecorded by remember { mutableStateOf(false) }
    var resetTrigger by remember { mutableIntStateOf(0) }

    val gridBubbles = remember { mutableStateListOf<GridBubble>() }

    fun populateBoard() {
        gridBubbles.clear()
        for (r in 0 until 4) {
            val rowCount = if (r % 2 == 0) cols else cols - 1
            for (c in 0 until rowCount) {
                gridBubbles.add(GridBubble(r, c, Random.nextInt(BubblePalette.size)))
            }
        }
    }

    fun bubbleCenter(row: Int, col: Int): Pair<Float, Float> {
        val spacingX = 1f / (cols + 0.5f)
        val offsetX = if (row % 2 == 0) spacingX * 0.75f else spacingX * 1.25f
        val x = offsetX + col * spacingX
        val y = 0.08f + row * (spacingX * 0.88f)
        return x to y
    }

    fun restartGame() {
        score = 0
        flyingBubble = null
        isGameOver = false
        resultRecorded = false
        shooterColor = Random.nextInt(BubblePalette.size)
        nextColor = Random.nextInt(BubblePalette.size)
        populateBoard()
        resetTrigger += 1
    }

    GameRewardCoordinator(
        controller = rewardController,
        gameTitle = "Bubble Shooter",
        onCollectAdReward = onCollectAdReward,
        onClaimTempBalance = onClaimTempBalance
    )

    LaunchedEffect(Unit) {
        if (gridBubbles.isEmpty()) populateBoard()
    }

    LaunchedEffect(isGameOver) {
        if (isGameOver && !resultRecorded) {
            resultRecorded = true
            // Game Score NEVER adds coins to Main Balance or Temp Balance
            onGameOver(score)
        }
    }

    fun snapAndMatch(fx: Float, fy: Float, colorIdx: Int) {
        val spacingX = 1f / (cols + 0.5f)
        val approxRow = (((fy - 0.08f) / (spacingX * 0.88f)) + 0.5f).toInt().coerceIn(0, 9)
        val rowCount = if (approxRow % 2 == 0) cols else cols - 1
        val offsetX = if (approxRow % 2 == 0) spacingX * 0.75f else spacingX * 1.25f
        val approxCol = (((fx - offsetX) / spacingX) + 0.5f).toInt().coerceIn(0, rowCount - 1)

        var targetRow = approxRow
        var targetCol = approxCol
        if (gridBubbles.any { it.row == targetRow && it.col == targetCol }) {
            targetRow = (targetRow + 1).coerceAtMost(9)
            val maxC = if (targetRow % 2 == 0) cols - 1 else cols - 2
            targetCol = targetCol.coerceIn(0, maxC)
        }

        val placed = GridBubble(targetRow, targetCol, colorIdx)
        gridBubbles.add(placed)

        // BFS to find connected same-color cluster
        val visited = mutableSetOf<Pair<Int, Int>>()
        val cluster = mutableListOf<GridBubble>()
        val queue = ArrayDeque<GridBubble>()
        queue.add(placed)
        visited.add(placed.row to placed.col)

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            cluster.add(cur)
            val (cx, cy) = bubbleCenter(cur.row, cur.col)
            for (other in gridBubbles) {
                if ((other.row to other.col) !in visited && other.colorIndex == colorIdx) {
                    val (ox, oy) = bubbleCenter(other.row, other.col)
                    if (hypot(cx - ox, cy - oy) < spacingX * 1.35f) {
                        visited.add(other.row to other.col)
                        queue.add(other)
                    }
                }
            }
        }

        if (cluster.size >= 3) {
            val clusterKeys = cluster.map { it.row to it.col }.toSet()
            gridBubbles.removeAll { (it.row to it.col) in clusterKeys }
            score += cluster.size * 15
        }

        if (gridBubbles.isEmpty()) {
            score += 50
            populateBoard()
        } else if (gridBubbles.any { it.row >= 8 }) {
            isGameOver = true
        }
    }

    LaunchedEffect(resetTrigger, isGameOver, rewardController.isAdBusy) {
        if (isGameOver || rewardController.isAdBusy) return@LaunchedEffect
        var lastNanos = 0L
        while (!isGameOver && !rewardController.isAdBusy) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = frameNanos

                val fly = flyingBubble
                if (fly != null) {
                    var nx = fly.x + fly.vx * dt
                    val ny = fly.y + fly.vy * dt
                    var nvx = fly.vx
                    if (nx < 0.06f) {
                        nx = 0.06f
                        nvx = abs(nvx)
                    } else if (nx > 0.94f) {
                        nx = 0.94f
                        nvx = -abs(nvx)
                    }

                    val spacingX = 1f / (cols + 0.5f)
                    val hitExisting = gridBubbles.any { b ->
                        val (bx, by) = bubbleCenter(b.row, b.col)
                        hypot(nx - bx, (ny - by) * 1.2f) < spacingX * 0.92f
                    }
                    if (ny <= 0.08f || hitExisting) {
                        flyingBubble = null
                        snapAndMatch(nx, ny, fly.colorIndex)
                    } else {
                        flyingBubble = fly.copy(x = nx, y = ny, vx = nvx)
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = QzBackground,
        topBar = {
            GameTopBar(
                title = "Bubble Shooter",
                subtitle = "Tap to aim & shoot • Best: ${maxOf(bestScore, score.toLong())}",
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
                        detectTapGestures { offset ->
                            if (!isGameOver && !rewardController.isAdBusy && flyingBubble == null && size.width > 0 && size.height > 0) {
                                val tx = offset.x / size.width.toFloat()
                                val ty = offset.y / size.height.toFloat()
                                val dx = tx - 0.5f
                                val dy = (ty - 0.86f).coerceAtMost(-0.15f)
                                val len = hypot(dx, dy)
                                val speed = 1.25f
                                flyingBubble = FlyingBubble(
                                    x = 0.5f,
                                    y = 0.86f,
                                    vx = (dx / len) * speed,
                                    vy = (dy / len) * speed,
                                    colorIndex = shooterColor
                                )
                                shooterColor = nextColor
                                nextColor = Random.nextInt(BubblePalette.size)
                            }
                        }
                    }
            ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val bubbleRadius = (w / (cols + 0.5f)) * 0.45f

                // Danger line
                drawLine(
                    color = QzOrange.copy(alpha = 0.35f),
                    start = Offset(0f, h * 0.74f),
                    end = Offset(w, h * 0.74f),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )

                // Grid bubbles
                gridBubbles.forEach { b ->
                    val (fx, fy) = bubbleCenter(b.row, b.col)
                    val c = Offset(fx * w, fy * h)
                    val color = BubblePalette[b.colorIndex % BubblePalette.size]
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), color),
                            center = Offset(c.x - bubbleRadius * 0.3f, c.y - bubbleRadius * 0.3f),
                            radius = bubbleRadius * 1.25f
                        ),
                        radius = bubbleRadius,
                        center = c
                    )
                }

                // Flying bubble
                flyingBubble?.let { fb ->
                    val c = Offset(fb.x * w, fb.y * h)
                    val color = BubblePalette[fb.colorIndex % BubblePalette.size]
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), color),
                            center = Offset(c.x - bubbleRadius * 0.3f, c.y - bubbleRadius * 0.3f),
                            radius = bubbleRadius * 1.25f
                        ),
                        radius = bubbleRadius,
                        center = c
                    )
                }

                // Active shooter bubble
                val shooterPos = Offset(w * 0.5f, h * 0.86f)
                val activeColor = BubblePalette[shooterColor % BubblePalette.size]
                drawCircle(
                    color = activeColor.copy(alpha = 0.16f),
                    radius = bubbleRadius * 1.45f,
                    center = shooterPos
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.9f), activeColor),
                        center = Offset(shooterPos.x - bubbleRadius * 0.25f, shooterPos.y - bubbleRadius * 0.25f),
                        radius = bubbleRadius * 1.2f
                    ),
                    radius = bubbleRadius * 1.05f,
                    center = shooterPos
                )

                // Next bubble preview
                val nextPos = Offset(w * 0.28f, h * 0.88f)
                val upcomingColor = BubblePalette[nextColor % BubblePalette.size]
                drawCircle(
                    color = upcomingColor,
                    radius = bubbleRadius * 0.65f,
                    center = nextPos
                )
            }

            if (isGameOver) {
                GameOverOverlay(
                    title = "Board Full!",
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
