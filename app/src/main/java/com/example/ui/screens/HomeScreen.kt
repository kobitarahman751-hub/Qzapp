package com.example.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.ArcadeGameId
import com.example.data.model.DailyCoinLimit
import com.example.data.model.QuizTopic
import com.example.data.model.UserProfile
import com.example.data.repository.QuizCatalog
import com.example.ui.ads.UnityBannerAdBar
import com.example.ui.components.QzPeachLogo
import com.example.ui.components.rememberTodayDateKey
import com.example.ui.theme.QzBackground
import com.example.ui.theme.QzBlack
import com.example.ui.theme.QzCardBg
import com.example.ui.theme.QzGold
import com.example.ui.theme.QzMuted
import com.example.ui.theme.QzOrange
import com.example.ui.theme.QzOrangeDeep
import com.example.ui.theme.QzOrangeSoft
import com.example.ui.theme.QzOutline
import com.example.ui.theme.QzPeachGradient
import com.example.ui.theme.QzPeachOrange
import com.example.ui.theme.QzRed
import com.example.ui.theme.QzRedSoft
import com.example.ui.theme.QzSurface
import com.example.ui.theme.QzWarmTint
import com.example.ui.theme.QzWhite
import com.example.ui.viewmodel.UiState
import com.example.util.openContactAdmin

@Composable
fun HomeScreen(
    profileState: UiState<UserProfile>,
    notificationsState: UiState<List<AppNotification>>,
    actionMessage: String?,
    onClearActionMessage: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onQuizClick: (QuizTopic) -> Unit,
    onGameClick: (ArcadeGameId) -> Unit,
    onMoreClick: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        if (actionMessage != null) {
            snackbarHostState.showSnackbar(actionMessage)
            onClearActionMessage()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val todayKey = rememberTodayDateKey()
    val dailyEarnedToday = DailyCoinLimit.effectiveEarnedToday(profile, todayKey)
    val isDailyLimitReached = dailyEarnedToday >= DailyCoinLimit.MAX_COINS_PER_DAY
    val coins = profile?.coins?.toInt() ?: 0
    val animatedCoins by animateIntAsState(
        targetValue = coins,
        animationSpec = spring(),
        label = "coinCounter"
    )
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.readFlag }

    Scaffold(
        containerColor = QzBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            QzTopBar(
                coins = animatedCoins,
                unreadCount = unreadCount,
                onNotificationsClick = onOpenNotifications,
                onProfileClick = onOpenProfile
            )
        },
        bottomBar = {
            UnityBannerAdBar()
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(QzBackground)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    DailyCoinLimitCard(
                        earnedToday = dailyEarnedToday,
                        isLimitReached = isDailyLimitReached
                    )
                }

                item {
                    SectionHeader(
                        title = stringResource(R.string.section_recommended_quizzes),
                        icon = Icons.Rounded.Quiz,
                        badgeText = "Earn Coins"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    RecommendedQuizzesRow(
                        onQuizClick = onQuizClick
                    )
                }

                item {
                    SectionHeader(
                        title = stringResource(R.string.section_trending_games),
                        icon = Icons.Rounded.Whatshot,
                        badgeText = "Hot"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    TrendingGamesGrid(
                        profile = profile,
                        onGameClick = onGameClick,
                        onMoreClick = onMoreClick
                    )
                }

                item {
                    ContactAdminBannerCard(
                        onClick = { openContactAdmin(context) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun QzTopBar(
    coins: Int,
    unreadCount: Int,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Surface(
        color = QzBackground,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: "Welcome To Qz App"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    QzPeachLogo(size = 40.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.welcome_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = QzBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("welcome_header_title")
                        )
                        Text(
                            text = "Play quizzes & win coins",
                            style = MaterialTheme.typography.bodySmall,
                            color = QzOrangeDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right: Notification bell, Profile icon, Coin balance
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box {
                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("notification_bell_button")
                        ) {
                            Icon(
                                imageVector = if (unreadCount > 0) Icons.Rounded.Notifications else Icons.Outlined.Notifications,
                                contentDescription = stringResource(R.string.cd_notifications),
                                tint = QzBlack
                            )
                        }
                        if (unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(QzOrange)
                            )
                        }
                    }

                    IconButton(
                        onClick = onProfileClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = stringResource(R.string.cd_profile),
                            tint = QzBlack
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = QzWarmTint,
                        border = BorderStroke(1.2.dp, QzOrange.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .testTag("coin_balance_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = stringResource(R.string.cd_coins),
                                tint = QzOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = coins.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = QzBlack,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(QzOutline.copy(alpha = 0.65f))
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(QzWarmTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = QzOrange,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = QzBlack
            )
        }

        Surface(
            color = QzWarmTint,
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = QzOrangeDeep,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun RecommendedQuizzesRow(
    onQuizClick: (QuizTopic) -> Unit
) {
    val knowledge = QuizCatalog.knowledgeTopic
    val technology = QuizCatalog.technologyTopic

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 340.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                RecommendedQuizCard(
                    topic = knowledge,
                    imageRes = R.drawable.img_quiz_knowledge_1796644588410,
                    onClick = { onQuizClick(knowledge) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_card_knowledge")
                )
                RecommendedQuizCard(
                    topic = technology,
                    imageRes = R.drawable.img_quiz_technology_1796644589103,
                    onClick = { onQuizClick(technology) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_card_technology")
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RecommendedQuizCard(
                    topic = knowledge,
                    imageRes = R.drawable.img_quiz_knowledge_1796644588410,
                    onClick = { onQuizClick(knowledge) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quiz_card_knowledge")
                )
                RecommendedQuizCard(
                    topic = technology,
                    imageRes = R.drawable.img_quiz_technology_1796644589103,
                    onClick = { onQuizClick(technology) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quiz_card_technology")
                )
            }
        }
    }
}

@Composable
private fun RecommendedQuizCard(
    topic: QuizTopic,
    imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(QzWarmTint)
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = "${topic.title} quiz illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = QzCardBg.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, QzOrange.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = QzOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "+${topic.rewardCoins}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QzBlack
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = QzBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = topic.rewardText,
                        style = MaterialTheme.typography.bodySmall,
                        color = QzOrangeDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${topic.questionCount} Questions",
                            style = MaterialTheme.typography.labelSmall,
                            color = QzMuted
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(QzPeachGradient)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Play",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QzWhite
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = QzWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun TrendingGamesGrid(
    profile: UserProfile?,
    onGameClick: (ArcadeGameId) -> Unit,
    onMoreClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TrendingImageGameCard(
                title = stringResource(R.string.game_knife_rain),
                subtitle = if ((profile?.knifeRainBest ?: 0L) > 0L) "Best: ${profile?.knifeRainBest}" else "Tap & throw",
                imageRes = R.drawable.img_game_knife_rain_1796644589470,
                onClick = { onGameClick(ArcadeGameId.KNIFE_RAIN) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("game_card_knife_rain")
            )
            TrendingImageGameCard(
                title = stringResource(R.string.game_ball_blast),
                subtitle = if ((profile?.ballBlastBest ?: 0L) > 0L) "Best: ${profile?.ballBlastBest}" else "Blast spheres",
                imageRes = R.drawable.img_game_ball_blast_1796644591478,
                onClick = { onGameClick(ArcadeGameId.BALL_BLAST) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("game_card_ball_blast")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BubbleShooterGameCard(
                title = stringResource(R.string.game_bubble_shooter),
                subtitle = if ((profile?.bubbleShooterBest ?: 0L) > 0L) "Best: ${profile?.bubbleShooterBest}" else "Pop bubbles",
                onClick = { onGameClick(ArcadeGameId.BUBBLE_SHOOTER) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("game_card_bubble_shooter")
            )
            MoreGamesCard(
                onClick = onMoreClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("game_card_more")
            )
        }
    }
}

@Composable
private fun TrendingImageGameCard(
    title: String,
    subtitle: String,
    imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = "$title game card",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(QzSurface)
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = QzBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = QzOrangeDeep,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BubbleShooterGameCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(QzWarmTint, QzCardBg)
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val r = w * 0.088f
                    val palette = listOf(
                        QzOrange,
                        QzPeachOrange,
                        QzBlack,
                        Color(0xFFE8747C),
                        Color(0xFFFFC599)
                    )
                    val coords = listOf(
                        Triple(0.24f, 0.25f, 0),
                        Triple(0.42f, 0.25f, 1),
                        Triple(0.60f, 0.25f, 2),
                        Triple(0.78f, 0.25f, 0),
                        Triple(0.33f, 0.43f, 3),
                        Triple(0.51f, 0.43f, 0),
                        Triple(0.69f, 0.43f, 4),
                        Triple(0.42f, 0.61f, 2),
                        Triple(0.60f, 0.61f, 1)
                    )
                    coords.forEach { (fx, fy, cIdx) ->
                        val center = Offset(w * fx, h * fy)
                        val baseColor = palette[cIdx % palette.size]
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.85f), baseColor),
                                center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
                                radius = r * 1.2f
                            ),
                            radius = r,
                            center = center
                        )
                    }
                    // Shooter cannon orb at bottom center
                    val shooterCenter = Offset(w * 0.5f, h * 0.86f)
                    drawCircle(
                        color = QzOrange.copy(alpha = 0.22f),
                        radius = r * 1.55f,
                        center = shooterCenter
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, QzOrange),
                            center = Offset(shooterCenter.x - r * 0.25f, shooterCenter.y - r * 0.25f),
                            radius = r * 1.15f
                        ),
                        radius = r * 1.05f,
                        center = shooterCenter
                    )
                }
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = QzBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = QzOrangeDeep,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MoreGamesCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOrange.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(QzWarmTint, QzOrangeSoft.copy(alpha = 0.7f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = QzCardBg,
                    border = BorderStroke(1.5.dp, QzOrange.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "More games",
                            tint = QzOrangeDeep,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.game_more),
                        style = MaterialTheme.typography.titleMedium,
                        color = QzBlack,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = QzOrangeDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Bonus quizzes & games",
                    style = MaterialTheme.typography.bodySmall,
                    color = QzOrangeDeep,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ContactAdminBannerCard(
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("home_contact_admin_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(QzPeachGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.contact_admin),
                        tint = QzWhite,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.contact_admin),
                        style = MaterialTheme.typography.titleMedium,
                        color = QzBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.contact_admin_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = QzMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(QzPeachGradient)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Chat",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = QzWhite
                )
            }
        }
    }
}

@Composable
private fun DailyCoinLimitCard(
    earnedToday: Long,
    isLimitReached: Boolean
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLimitReached) QzRedSoft else QzCardBg
        ),
        border = BorderStroke(
            1.2.dp,
            if (isLimitReached) QzRed.copy(alpha = 0.45f) else QzOutline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daily_limit_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLimitReached) DailyCoinLimit.LIMIT_REACHED_MESSAGE else "Daily Coin Limit",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isLimitReached) QzRed else QzBlack,
                    modifier = Modifier.testTag("home_daily_limit_message")
                )
                Text(
                    text = "$earnedToday / ${DailyCoinLimit.MAX_COINS_PER_DAY}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isLimitReached) QzRed else QzOrangeDeep
                )
            }

            LinearProgressIndicator(
                progress = { (earnedToday.toFloat() / DailyCoinLimit.MAX_COINS_PER_DAY.toFloat()).coerceIn(0f, 1f) },
                color = if (isLimitReached) QzRed else QzOrange,
                trackColor = QzWarmTint,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            Text(
                text = if (isLimitReached) {
                    "Daily limit (2,000 coins) resets at 12:00 AM."
                } else {
                    "Earn up to 2,000 coins/day from Quiz, Ads & Rewards • Resets 12:00 AM"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isLimitReached) QzRed else QzMuted
            )
        }
    }
}
