package com.example.ui.games

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyCoinLimit
import com.example.ui.ads.RewardedAdHost
import com.example.ui.ads.UnityAdsManager
import com.example.ui.ads.findActivity
import com.example.ui.components.QzGradientButton
import com.example.ui.theme.QzBackground
import com.example.ui.theme.QzBlack
import com.example.ui.theme.QzCardBg
import com.example.ui.theme.QzMuted
import com.example.ui.theme.QzOrange
import com.example.ui.theme.QzOrangeDeep
import com.example.ui.theme.QzOutline
import com.example.ui.theme.QzPeachGradient
import com.example.ui.theme.QzRed
import com.example.ui.theme.QzRedSoft
import com.example.ui.theme.QzSurface
import com.example.ui.theme.QzWarmTint
import com.example.ui.theme.QzWhite
import kotlinx.coroutines.delay

const val GAME_COLLECT_TIMER_SECONDS = 35
const val GAME_COLLECT_COINS_AMOUNT = 10
const val GAME_COIN_TARGET = 100L

internal enum class GameAdAction {
    COLLECT_TEN,
    CLAIM_TEMP_BALANCE
}

class GameRewardController(
    initialTimerSeconds: Int = GAME_COLLECT_TIMER_SECONDS
) {
    var timerSeconds by mutableIntStateOf(initialTimerSeconds)
    internal var pendingAction by mutableStateOf(GameAdAction.COLLECT_TEN)
    var adRequestTrigger by mutableIntStateOf(0)
    var isAdLoading by mutableStateOf(false)
    var isSavingReward by mutableStateOf(false)
    var statusMessage by mutableStateOf<String?>(null)
    var isErrorStatus by mutableStateOf(false)

    val isAdBusy: Boolean
        get() = isAdLoading || isSavingReward || adInDialog

    internal var adInDialog by mutableStateOf(false)

    fun startCollectTenCoins(isDailyLimitReached: Boolean = false) {
        if (isDailyLimitReached) {
            isErrorStatus = true
            statusMessage = DailyCoinLimit.LIMIT_REACHED_MESSAGE
            return
        }
        if (timerSeconds > 0 || isAdBusy) return
        statusMessage = null
        isErrorStatus = false
        pendingAction = GameAdAction.COLLECT_TEN
        adInDialog = true
        adRequestTrigger += 1
    }

    fun startClaimTempBalance(isDailyLimitReached: Boolean = false) {
        if (isDailyLimitReached) {
            isErrorStatus = true
            statusMessage = DailyCoinLimit.LIMIT_REACHED_MESSAGE
            return
        }
        if (isAdBusy) return
        statusMessage = null
        isErrorStatus = false
        pendingAction = GameAdAction.CLAIM_TEMP_BALANCE
        adInDialog = true
        adRequestTrigger += 1
    }
}

@Composable
fun rememberGameRewardController(): GameRewardController {
    return remember { GameRewardController() }
}

@Composable
fun GameRewardCoordinator(
    controller: GameRewardController,
    gameTitle: String,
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
    val context = LocalContext.current

    // 35-second Collect timer (ticks while not in an ad)
    LaunchedEffect(controller.timerSeconds, controller.isAdBusy) {
        if (!controller.isAdBusy && controller.timerSeconds > 0) {
            delay(1000L)
            controller.timerSeconds = (controller.timerSeconds - 1).coerceAtLeast(0)
        }
    }

    RewardedAdHost(
        requestTrigger = controller.adRequestTrigger,
        rewardDescription = when (controller.pendingAction) {
            GameAdAction.COLLECT_TEN -> "+10 Game Coins ($GAME_COIN_TARGET = Main Balance & Level Up)"
            GameAdAction.CLAIM_TEMP_BALANCE -> "Transfer 100 Temp Coins to Main Balance & Level Up"
        },
        onLoadingChanged = { loading ->
            controller.isAdLoading = loading
        },
        onAdFullyWatched = {
            controller.adInDialog = false
            controller.isSavingReward = true
            when (controller.pendingAction) {
                GameAdAction.COLLECT_TEN -> {
                    onCollectAdReward(
                        gameTitle,
                        { newTemp, coinsAddedToMain, _ ->
                            controller.isSavingReward = false
                            controller.timerSeconds = GAME_COLLECT_TIMER_SECONDS
                            controller.isErrorStatus = false
                            if (coinsAddedToMain > 0L) {
                                controller.statusMessage =
                                    "100 / 100 reached! +$coinsAddedToMain added to Main Balance & Level Up!"
                                Toast.makeText(
                                    context,
                                    "+$coinsAddedToMain coins added & Level Up!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                controller.statusMessage = "+10 Game Coins added ($newTemp / $GAME_COIN_TARGET)"
                                Toast.makeText(
                                    context,
                                    "+10 Game Coins ($newTemp / $GAME_COIN_TARGET)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        { err ->
                            controller.isSavingReward = false
                            controller.timerSeconds = GAME_COLLECT_TIMER_SECONDS
                            controller.isErrorStatus = true
                            controller.statusMessage = err
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                GameAdAction.CLAIM_TEMP_BALANCE -> {
                    onClaimTempBalance(
                        { claimed ->
                            controller.isSavingReward = false
                            controller.timerSeconds = GAME_COLLECT_TIMER_SECONDS
                            controller.isErrorStatus = false
                            controller.statusMessage = "+$claimed coins moved to Main Balance!"
                            Toast.makeText(
                                context,
                                "+$claimed coins added to Main Balance!",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        { err ->
                            controller.isSavingReward = false
                            controller.timerSeconds = GAME_COLLECT_TIMER_SECONDS
                            controller.isErrorStatus = true
                            controller.statusMessage = err
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        },
        onAdClosedEarly = {
            // Rule 1 & 3: Closed or skipped in middle -> give NOTHING, show error, restart 35s timer
            controller.adInDialog = false
            controller.isAdLoading = false
            controller.isSavingReward = false
            controller.timerSeconds = GAME_COLLECT_TIMER_SECONDS
            controller.isErrorStatus = true
            controller.statusMessage = "Watch full ad to collect coins"
            Toast.makeText(context, "Watch full ad to collect coins", Toast.LENGTH_SHORT).show()
        }
    )
}

@Composable
fun GameCoinRewardBar(
    tempBalance: Long,
    level: Long,
    levelProgress: Long,
    controller: GameRewardController,
    dailyCoinsEarnedToday: Long = 0L,
    isDailyLimitReached: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("game_coin_reward_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = "Temp Game Coins",
                        tint = QzOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Column {
                        Text(
                            text = "Coins: $tempBalance / $GAME_COIN_TARGET",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = QzBlack,
                            modifier = Modifier.testTag("game_temp_balance_text")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MilitaryTech,
                                contentDescription = null,
                                tint = QzOrangeDeep,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Lv.$level • Daily: $dailyCoinsEarnedToday/${DailyCoinLimit.MAX_COINS_PER_DAY}",
                                style = MaterialTheme.typography.labelSmall,
                                color = QzOrangeDeep,
                                modifier = Modifier.testTag("game_level_progress_text")
                            )
                        }
                    }
                }

                val isCollectEnabled = !isDailyLimitReached && controller.timerSeconds == 0 && !controller.isAdBusy
                val collectBrush = if (isCollectEnabled) {
                    QzPeachGradient
                } else {
                    Brush.horizontalGradient(listOf(QzWarmTint, QzWarmTint))
                }
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(collectBrush)
                        .clickable(enabled = isCollectEnabled) {
                            controller.startCollectTenCoins(isDailyLimitReached = isDailyLimitReached)
                        }
                        .padding(horizontal = 14.dp)
                        .testTag("game_collect_coins_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isDailyLimitReached) {
                            Text(
                                text = "Limit Reached",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = QzRed
                            )
                        } else if (controller.isAdBusy) {
                            CircularProgressIndicator(
                                color = QzOrangeDeep,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (controller.timerSeconds > 0) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = QzOrangeDeep,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Collect (${controller.timerSeconds}s)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = QzOrangeDeep
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                tint = QzWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Collect +10",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = QzWhite
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (tempBalance.toFloat() / GAME_COIN_TARGET.toFloat()).coerceIn(0f, 1f) },
                color = QzOrange,
                trackColor = QzWarmTint,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )

            if (isDailyLimitReached) {
                Surface(
                    color = QzRedSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = DailyCoinLimit.LIMIT_REACHED_MESSAGE,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = QzRed,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("game_daily_limit_banner")
                    )
                }
            }

            controller.statusMessage?.let { msg ->
                if (!isDailyLimitReached || msg != DailyCoinLimit.LIMIT_REACHED_MESSAGE) {
                    Surface(
                        color = if (controller.isErrorStatus) QzRedSoft else QzWarmTint,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (controller.isErrorStatus) QzRed else QzOrangeDeep,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("game_reward_status_message")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    title: String,
    score: Int,
    tempBalance: Long,
    level: Long,
    levelProgress: Long,
    controller: GameRewardController,
    dailyCoinsEarnedToday: Long = 0L,
    isDailyLimitReached: Boolean = false,
    onPlayAgain: () -> Unit,
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        UnityAdsManager.recordCompletionAndMaybeShowInterstitial(
            context = context,
            activity = context.findActivity()
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QzBlack.copy(alpha = 0.45f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = QzCardBg),
            border = BorderStroke(1.5.dp, QzOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = QzBlack
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Game Score: $score",
                    style = MaterialTheme.typography.titleLarge,
                    color = QzBlack,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Score is for leaderboard only",
                    style = MaterialTheme.typography.labelSmall,
                    color = QzMuted
                )
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = QzWarmTint,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = QzOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Coins: $tempBalance / $GAME_COIN_TARGET",
                                style = MaterialTheme.typography.titleSmall,
                                color = QzOrangeDeep
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Adds +100 Main Balance & Level Up at 100 • Level $level",
                            style = MaterialTheme.typography.bodySmall,
                            color = QzMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Daily Limit: $dailyCoinsEarnedToday / ${DailyCoinLimit.MAX_COINS_PER_DAY} • Resets at 12:00 AM",
                            style = MaterialTheme.typography.labelSmall,
                            color = QzOrangeDeep
                        )
                    }
                }

                if (isDailyLimitReached) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = QzRedSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = DailyCoinLimit.LIMIT_REACHED_MESSAGE,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = QzRed,
                            modifier = Modifier
                                .padding(10.dp)
                                .testTag("gameover_daily_limit_banner")
                        )
                    }
                }

                controller.statusMessage?.let { msg ->
                    if (!isDailyLimitReached || msg != DailyCoinLimit.LIMIT_REACHED_MESSAGE) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = if (controller.isErrorStatus) QzRedSoft else QzWarmTint,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (controller.isErrorStatus) QzRed else QzOrangeDeep,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                QzGradientButton(
                    text = when {
                        isDailyLimitReached -> "Daily Limit Reached"
                        controller.timerSeconds > 0 -> "Collect +10 Coins (${controller.timerSeconds}s)"
                        else -> "Watch Full Ad to Collect +10"
                    },
                    onClick = { controller.startCollectTenCoins(isDailyLimitReached = isDailyLimitReached) },
                    enabled = !isDailyLimitReached && controller.timerSeconds == 0 && !controller.isAdBusy,
                    leadingIcon = if (controller.timerSeconds > 0 && !isDailyLimitReached) Icons.Rounded.Timer else Icons.Rounded.PlayCircle,
                    shapeRadius = 16.dp,
                    height = 48.dp,
                    modifier = Modifier.testTag("gameover_collect_coins_button")
                )

                if (tempBalance >= GAME_COIN_TARGET && !isDailyLimitReached) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { controller.startClaimTempBalance(isDailyLimitReached = isDailyLimitReached) },
                        enabled = !controller.isAdBusy,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, QzOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("gameover_claim_temp_button")
                    ) {
                        Text(
                            text = "Add 100 Coins to Main Balance",
                            color = QzOrangeDeep,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                QzGradientButton(
                    text = "Play Again",
                    onClick = onPlayAgain,
                    leadingIcon = Icons.Rounded.Refresh,
                    shapeRadius = 16.dp,
                    height = 48.dp
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onBackHome,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, QzOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Back to Home", color = QzBlack, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
fun GameTopBar(
    title: String,
    subtitle: String,
    score: Int,
    tempBalance: Long,
    onBack: () -> Unit
) {
    Surface(color = QzBackground, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = QzBlack
                    )
                }
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = QzBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = QzMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = QzWarmTint,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, QzOrange.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("game_topbar_coins")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Temp Coins",
                            tint = QzOrange,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Coins: $tempBalance / $GAME_COIN_TARGET",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = QzOrangeDeep
                        )
                    }
                }
                Surface(
                    color = QzSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, QzOutline),
                    modifier = Modifier.testTag("game_topbar_score")
                ) {
                    Text(
                        text = "Score: $score",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = QzBlack,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

