package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyCoinLimit
import com.example.data.model.QuizTopic
import com.example.ui.ads.UnityAdsManager
import com.example.ui.ads.findActivity
import com.example.ui.components.QzGradientButton
import com.example.ui.theme.QzBackground
import com.example.ui.theme.QzBlack
import com.example.ui.theme.QzCardBg
import com.example.ui.theme.QzEmerald
import com.example.ui.theme.QzEmeraldSoft
import com.example.ui.theme.QzMuted
import com.example.ui.theme.QzOrange
import com.example.ui.theme.QzOrangeDeep
import com.example.ui.theme.QzOutline
import com.example.ui.theme.QzRed
import com.example.ui.theme.QzRedSoft
import com.example.ui.theme.QzWarmTint
import com.example.ui.theme.QzWhite
import kotlin.math.ceil
import kotlinx.coroutines.delay

private const val QUESTION_DURATION_MILLIS = 10_000L
private const val QUESTIONS_PER_AD = 3

@Composable
fun QuizScreen(
    topic: QuizTopic,
    isDailyLimitReached: Boolean = false,
    onBack: () -> Unit,
    onQuizCompleted: (correctCount: Int, totalCount: Int, rewardCoins: Int) -> Unit
) {
    val context = LocalContext.current
    val questions = topic.questions
    var currentIndex by remember(topic.id) { mutableIntStateOf(0) }
    var selectedOption by remember(topic.id) { mutableStateOf<Int?>(null) }
    var correctCount by remember(topic.id) { mutableIntStateOf(0) }
    var isFinished by remember(topic.id) { mutableStateOf(false) }
    var coinsClaimed by remember(topic.id) { mutableStateOf(false) }
    var rewardSubmitted by remember(topic.id) { mutableStateOf(false) }
    var interstitialCheckedForFinish by remember(topic.id) { mutableStateOf(false) }

    var questionTimerMillis by remember(topic.id) { mutableLongStateOf(QUESTION_DURATION_MILLIS) }
    var isShowingMidQuizAd by remember(topic.id) { mutableStateOf(false) }
    var isClaimAdLoading by remember(topic.id) { mutableStateOf(false) }

    LaunchedEffect(context) {
        UnityAdsManager.initialize(context)
        UnityAdsManager.preloadInterstitial()
        UnityAdsManager.preloadRewarded()
    }

    LaunchedEffect(isFinished) {
        if (isFinished && !interstitialCheckedForFinish) {
            interstitialCheckedForFinish = true
            UnityAdsManager.recordCompletionAndMaybeShowInterstitial(
                context = context,
                activity = context.findActivity()
            )
        }
    }

    fun moveToNextStep() {
        if (currentIndex + 1 < questions.size) {
            questionTimerMillis = QUESTION_DURATION_MILLIS
            currentIndex += 1
            selectedOption = null
        } else {
            isFinished = true
        }
    }

    fun advanceAfterQuestion() {
        val completedQuestionNumber = currentIndex + 1
        if (completedQuestionNumber % QUESTIONS_PER_AD == 0) {
            isShowingMidQuizAd = true
            UnityAdsManager.showInterstitial(context.findActivity()) {
                isShowingMidQuizAd = false
                moveToNextStep()
            }
        } else {
            moveToNextStep()
        }
    }

    LaunchedEffect(currentIndex, isFinished, isShowingMidQuizAd) {
        if (!isFinished && !isShowingMidQuizAd) {
            questionTimerMillis = QUESTION_DURATION_MILLIS
            while (questionTimerMillis > 0L) {
                delay(100L)
                questionTimerMillis = (questionTimerMillis - 100L).coerceAtLeast(0L)
            }
        }
    }

    Scaffold(
        containerColor = QzBackground,
        topBar = {
            Surface(color = QzBackground, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("quiz_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = QzBlack
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "${topic.title} Quiz",
                                style = MaterialTheme.typography.titleLarge,
                                color = QzBlack
                            )
                            Text(
                                text = "${questions.size} Questions",
                                style = MaterialTheme.typography.bodySmall,
                                color = QzMuted
                            )
                        }
                    }

                    Surface(
                        color = QzWarmTint,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, QzOrange.copy(alpha = 0.35f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = QzOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+${topic.rewardCoins} Coins",
                                style = MaterialTheme.typography.labelMedium,
                                color = QzBlack
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(QzBackground)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!isFinished) {
                val question = questions[currentIndex]
                val progress by animateFloatAsState(
                    targetValue = (currentIndex + 1).toFloat() / questions.size.toFloat(),
                    label = "quizProgress"
                )
                val timerSeconds = ceil(questionTimerMillis / 1000.0).toInt().coerceIn(0, 10)
                val timerFraction = (questionTimerMillis.toFloat() / QUESTION_DURATION_MILLIS.toFloat())
                    .coerceIn(0f, 1f)
                val isTimerExpired = questionTimerMillis <= 0L

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    if (isDailyLimitReached) {
                        Surface(
                            color = QzRedSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, QzRed.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = "${DailyCoinLimit.LIMIT_REACHED_MESSAGE} (Resets at 12:00 AM)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = QzRed,
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("quiz_daily_limit_banner")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question ${currentIndex + 1} of ${questions.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = QzOrangeDeep,
                            modifier = Modifier.testTag("quiz_question_counter")
                        )
                        Text(
                            text = "Score: $correctCount/${questions.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = QzBlack
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        color = QzOrange,
                        trackColor = QzWarmTint,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 10-second Question Countdown Timer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Question countdown timer",
                                tint = if (timerSeconds <= 3) QzRed else QzOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Time Left",
                                style = MaterialTheme.typography.labelLarge,
                                color = QzBlack
                            )
                        }
                        Text(
                            text = "${timerSeconds}s",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (timerSeconds <= 3) QzRed else QzOrangeDeep,
                            modifier = Modifier.testTag("quiz_question_timer_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { timerFraction },
                        color = if (timerSeconds <= 3) QzRed else QzOrange,
                        trackColor = QzWarmTint,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .testTag("quiz_question_timer_bar")
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = QzWarmTint),
                        border = BorderStroke(1.dp, QzOrange.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = question.prompt,
                            style = MaterialTheme.typography.headlineSmall,
                            color = QzBlack,
                            modifier = Modifier
                                .padding(20.dp)
                                .testTag("quiz_question_prompt")
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val labels = listOf("A", "B", "C", "D")
                    question.options.forEachIndexed { index, optionText ->
                        val isAnswered = selectedOption != null
                        val isSelected = selectedOption == index
                        val isCorrect = index == question.correctIndex

                        val cardColor by animateColorAsState(
                            targetValue = when {
                                !isAnswered -> QzCardBg
                                isCorrect -> QzEmeraldSoft
                                isSelected -> QzRedSoft
                                else -> QzCardBg
                            },
                            label = "optionBg"
                        )

                        val borderColor by animateColorAsState(
                            targetValue = when {
                                !isAnswered -> QzOutline
                                isCorrect -> QzEmerald
                                isSelected -> QzRed
                                else -> QzOutline.copy(alpha = 0.6f)
                            },
                            label = "optionBorder"
                        )

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardColor),
                            border = BorderStroke(1.4.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !isAnswered && !isTimerExpired) {
                                    selectedOption = index
                                    if (index == question.correctIndex) {
                                        correctCount += 1
                                    }
                                }
                                .testTag("quiz_option_$index")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 15.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isAnswered && isCorrect -> QzEmerald
                                                isAnswered && isSelected -> QzRed
                                                else -> QzWarmTint
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = labels.getOrElse(index) { "${index + 1}" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isAnswered && (isCorrect || isSelected)) QzWhite else QzOrangeDeep
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = optionText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = QzBlack,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isAnswered && isCorrect) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Correct",
                                        tint = QzEmerald
                                    )
                                } else if (isAnswered && isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Incorrect",
                                        tint = QzRed
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedOption != null,
                        enter = fadeIn() + slideInVertically { it / 3 }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = QzWhite,
                                border = BorderStroke(1.dp, QzOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = if (selectedOption == question.correctIndex) "Great Answer!" else "Quick Fact",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selectedOption == question.correctIndex) QzEmerald else QzOrange
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = question.explanation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = QzMuted
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isTimerExpired,
                        enter = fadeIn() + slideInVertically { it / 3 }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(18.dp))

                            QzGradientButton(
                                text = if (currentIndex + 1 < questions.size) "Next Question" else "Finish Quiz",
                                onClick = ::advanceAfterQuestion,
                                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                shapeRadius = 18.dp,
                                height = 54.dp,
                                modifier = Modifier.testTag("quiz_next_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            } else {
                // Results Celebration + Claim Flow
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = QzWarmTint,
                        border = BorderStroke(2.dp, QzOrange.copy(alpha = 0.35f)),
                        modifier = Modifier.size(96.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Quiz completed trophy",
                                tint = QzOrange,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "${topic.title} Quiz Complete!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = QzBlack,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "You answered $correctCount out of ${questions.size} questions correctly.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = QzMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDailyLimitReached && !coinsClaimed) QzRedSoft else QzWarmTint
                        ),
                        border = BorderStroke(
                            1.5.dp,
                            if (isDailyLimitReached && !coinsClaimed) QzRed.copy(alpha = 0.4f) else QzOrange.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = if (isDailyLimitReached && !coinsClaimed) QzRed else QzOrange,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when {
                                        coinsClaimed -> "+${topic.rewardCoins} Coins Earned"
                                        isDailyLimitReached -> DailyCoinLimit.LIMIT_REACHED_MESSAGE
                                        else -> "Reward: +${topic.rewardCoins} Coins"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (isDailyLimitReached && !coinsClaimed) QzRed else QzOrangeDeep
                                )
                                Text(
                                    text = when {
                                        coinsClaimed -> "Added to your Qz App wallet"
                                        isDailyLimitReached -> "You reached today's 2,000 coin limit. Limit resets at 12:00 AM."
                                        else -> "Tap Claim and watch a Unity Rewarded Ad to collect coins"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = QzBlack
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    if (!coinsClaimed) {
                        if (isDailyLimitReached) {
                            QzGradientButton(
                                text = "Daily Limit Reached",
                                onClick = {
                                    Toast.makeText(
                                        context,
                                        DailyCoinLimit.LIMIT_REACHED_MESSAGE,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                enabled = false,
                                shapeRadius = 18.dp,
                                height = 54.dp,
                                modifier = Modifier.testTag("quiz_claim_button")
                            )
                        } else {
                            QzGradientButton(
                                text = if (isClaimAdLoading) "Loading Ad..." else "Claim",
                                onClick = {
                                    if (isClaimAdLoading) return@QzGradientButton
                                    UnityAdsManager.showRewarded(
                                        activity = context.findActivity(),
                                        onLoadingChanged = { loading -> isClaimAdLoading = loading },
                                        onAdCompleted = {
                                            coinsClaimed = true
                                            if (!rewardSubmitted) {
                                                rewardSubmitted = true
                                                onQuizCompleted(correctCount, questions.size, topic.rewardCoins)
                                            }
                                        },
                                        onAdSkippedOrFailed = { msg ->
                                            isClaimAdLoading = false
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                },
                                enabled = !isClaimAdLoading,
                                isLoading = isClaimAdLoading,
                                shapeRadius = 18.dp,
                                height = 54.dp,
                                modifier = Modifier.testTag("quiz_claim_button")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.2.dp, QzOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("quiz_done_home_button")
                        ) {
                            Text(
                                text = "Back to Home",
                                style = MaterialTheme.typography.titleMedium,
                                color = QzBlack
                            )
                        }
                } else {
                    QzGradientButton(
                        text = "Back to Home",
                        onClick = onBack,
                        shapeRadius = 18.dp,
                        height = 54.dp,
                        modifier = Modifier.testTag("quiz_done_home_button")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            currentIndex = 0
                            selectedOption = null
                            correctCount = 0
                            isFinished = false
                            coinsClaimed = false
                            rewardSubmitted = false
                            interstitialCheckedForFinish = false
                            isShowingMidQuizAd = false
                            isClaimAdLoading = false
                            questionTimerMillis = QUESTION_DURATION_MILLIS
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, QzOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = QzBlack
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Play Again",
                            style = MaterialTheme.typography.titleMedium,
                            color = QzBlack
                        )
                    }
                }
            }
        }
    }
}
}



