package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.auth.signOutEmailUser
import com.example.data.model.ActivityRecord
import com.example.data.model.DailyCoinLimit
import com.example.data.model.UserProfile
import com.example.ui.ads.RewardedAdHost
import com.example.ui.ads.UnityBannerAdBar
import com.example.ui.components.QzGradientButton
import com.example.ui.components.rememberTodayDateKey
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
import com.example.ui.theme.QzWarmTint
import com.example.ui.theme.QzWhite
import com.example.ui.viewmodel.UiState
import com.example.util.openContactAdmin

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile>,
    activitiesState: UiState<List<ActivityRecord>>,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onOpenAdmin: () -> Unit,
    onClaimTempBalance: (onSuccess: (Long) -> Unit, onError: (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var adRequestTrigger by remember { mutableIntStateOf(0) }
    var isAdLoading by remember { mutableStateOf(false) }
    var isSavingBalance by remember { mutableStateOf(false) }

    RewardedAdHost(
        requestTrigger = adRequestTrigger,
        rewardDescription = "Transfer 100 Temp Coins to Main Balance & Level Up",
        onLoadingChanged = { isAdLoading = it },
        onAdFullyWatched = {
            isSavingBalance = true
            onClaimTempBalance(
                { claimed ->
                    isSavingBalance = false
                    Toast.makeText(context, "+$claimed coins added & Level Up!", Toast.LENGTH_SHORT).show()
                },
                { errorMsg ->
                    isSavingBalance = false
                    Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                }
            )
        },
        onAdClosedEarly = {
            isAdLoading = false
            isSavingBalance = false
            Toast.makeText(context, "Watch full ad to collect coins", Toast.LENGTH_SHORT).show()
        }
    )

    Scaffold(
        containerColor = QzBackground,
        topBar = {
            Surface(color = QzBackground, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Player Profile",
                        style = MaterialTheme.typography.titleLarge,
                        color = QzBlack
                    )
                }
            }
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
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    when (profileState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = QzOrange)
                            }
                        }
                        is UiState.Error -> {
                            Text(
                                text = profileState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        is UiState.Success -> {
                            val profile = profileState.data
                            val todayKey = rememberTodayDateKey()
                            val dailyEarnedToday = DailyCoinLimit.effectiveEarnedToday(profile, todayKey)
                            val isDailyLimitReached = dailyEarnedToday >= DailyCoinLimit.MAX_COINS_PER_DAY
                            ProfileHeaderCard(
                                profile = profile,
                                onCopyUserId = {
                                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("User ID", profile.userId))
                                    Toast.makeText(context, "User ID copied!", Toast.LENGTH_SHORT).show()
                                }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            YourLevelCard(
                                level = profile.level.coerceAtLeast(0L),
                                tempBalance = profile.tempBalance.coerceAtLeast(0L),
                                dailyCoinsEarnedToday = dailyEarnedToday,
                                isDailyLimitReached = isDailyLimitReached,
                                isLoading = isAdLoading || isSavingBalance,
                                onCollectTempBalanceClick = {
                                    if (isDailyLimitReached) {
                                        Toast.makeText(
                                            context,
                                            DailyCoinLimit.LIMIT_REACHED_MESSAGE,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        adRequestTrigger += 1
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            StatsGridCard(profile = profile)
                            if (isAdmin) {
                                Spacer(modifier = Modifier.height(14.dp))
                                AdminPanelProfileCard(onClick = onOpenAdmin)
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            ContactAdminProfileCard(
                                onClick = { openContactAdmin(context) }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Recent Activity",
                        style = MaterialTheme.typography.titleLarge,
                        color = QzBlack
                    )
                }

                when (activitiesState) {
                    is UiState.Loading -> {
                        item {
                            CircularProgressIndicator(color = QzOrange, modifier = Modifier.size(26.dp))
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Text(
                                text = activitiesState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    is UiState.Success -> {
                        val records = activitiesState.data
                        if (records.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = QzWarmTint,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Play your first quiz or arcade game to see your history here!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = QzMuted,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(records, key = { it.id }) { record ->
                                ActivityRow(record = record)
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { signOutEmailUser(context) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, QzOutline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = QzBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = QzOrange
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Log Out",
                            style = MaterialTheme.typography.titleMedium,
                            color = QzBlack
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ProfileHeaderCard(
    profile: UserProfile,
    onCopyUserId: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(QzPeachGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.displayName.firstOrNull()?.uppercase() ?: "Q",
                        style = MaterialTheme.typography.headlineMedium,
                        color = QzWhite
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = QzBlack
                    )
                    if (!profile.email.isNullOrBlank()) {
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = QzMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = QzOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${profile.coins} Coins",
                            style = MaterialTheme.typography.titleSmall,
                            color = QzOrangeDeep
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = QzWarmTint,
                border = BorderStroke(1.dp, QzOrange.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "User ID: ${profile.userId}",
                        style = MaterialTheme.typography.labelMedium,
                        color = QzBlack,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_user_id_text")
                    )
                    IconButton(
                        onClick = onCopyUserId,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_copy_user_id_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy User ID",
                            tint = QzOrangeDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YourLevelCard(
    level: Long,
    tempBalance: Long,
    dailyCoinsEarnedToday: Long,
    isDailyLimitReached: Boolean,
    isLoading: Boolean,
    onCollectTempBalanceClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.4.dp, QzOrange.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("your_level_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(QzWarmTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MilitaryTech,
                        contentDescription = "Your Level badge",
                        tint = QzOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Level - Level $level",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = QzBlack,
                        modifier = Modifier.testTag("profile_level_value")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Coins: $tempBalance / 100",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = QzOrangeDeep,
                        modifier = Modifier.testTag("profile_temp_coins_value")
                    )
                }
            }

            androidx.compose.material3.LinearProgressIndicator(
                progress = { (tempBalance.toFloat() / 100f).coerceIn(0f, 1f) },
                color = QzOrange,
                trackColor = QzWarmTint,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            Text(
                text = "Temp Coins ($tempBalance / 100) move to Main Balance automatically at 100 coins.",
                style = MaterialTheme.typography.bodySmall,
                color = QzMuted
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDailyLimitReached) QzRedSoft else QzWarmTint,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isDailyLimitReached) {
                        "${DailyCoinLimit.LIMIT_REACHED_MESSAGE} ($dailyCoinsEarnedToday / ${DailyCoinLimit.MAX_COINS_PER_DAY} • Resets at 12:00 AM)"
                    } else {
                        "Daily Limit: $dailyCoinsEarnedToday / ${DailyCoinLimit.MAX_COINS_PER_DAY} Coins • Resets at 12:00 AM"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isDailyLimitReached) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isDailyLimitReached) QzRed else QzOrangeDeep,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("profile_daily_limit_message")
                )
            }

            if (tempBalance >= 100L && !isDailyLimitReached) {
                OutlinedButton(
                    onClick = onCollectTempBalanceClick,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, QzOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_collect_temp_balance_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = QzOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Loading Ad...",
                            style = MaterialTheme.typography.titleSmall,
                            color = QzOrangeDeep
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = QzOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add 100 Temp Coins to Main Balance",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = QzOrangeDeep
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsGridCard(profile: UserProfile) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.dp, QzOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatCell("Quizzes Done", profile.quizzesCompleted.toString(), Modifier.weight(1f))
                StatCell("Games Played", profile.gamesPlayed.toString(), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatCell("Knife Rain Best", profile.knifeRainBest.toString(), Modifier.weight(1f))
                StatCell("Ball Blast Best", profile.ballBlastBest.toString(), Modifier.weight(1f))
                StatCell("Bubbles Best", profile.bubbleShooterBest.toString(), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = QzOrangeDeep,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = QzMuted
        )
    }
}

@Composable
private fun ActivityRow(record: ActivityRecord) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.dp, QzOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(QzWarmTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (record.category == "quiz") Icons.Rounded.Quiz else Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = QzOrange,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = QzBlack
                )
                Text(
                    text = if (record.category == "quiz") "Score: ${record.score}/${record.maxScore}" else "Score: ${record.score}",
                    style = MaterialTheme.typography.bodySmall,
                    color = QzMuted
                )
            }
            Text(
                text = if (record.category == "game" && record.coinsEarned == 0L) {
                    "Score Only"
                } else {
                    "+${record.coinsEarned} coins"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (record.category == "game" && record.coinsEarned == 0L) QzMuted else QzOrangeDeep
            )
        }
    }
}

@Composable
private fun ContactAdminProfileCard(
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.2.dp, QzOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(QzPeachGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = QzWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.contact_admin),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = QzBlack
                    )
                    Text(
                        text = stringResource(R.string.contact_admin_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = QzMuted
                    )
                }
            }

            QzGradientButton(
                text = stringResource(R.string.contact_admin),
                onClick = onClick,
                leadingIcon = Icons.AutoMirrored.Rounded.Send,
                shapeRadius = 16.dp,
                height = 48.dp,
                modifier = Modifier.testTag("profile_contact_admin_button")
            )
        }
    }
}

@Composable
private fun AdminPanelProfileCard(
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = QzCardBg),
        border = BorderStroke(1.4.dp, QzOrange.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(QzPeachGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = QzWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_panel_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = QzBlack
                    )
                    Text(
                        text = stringResource(R.string.admin_panel_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = QzMuted
                    )
                }
            }

            QzGradientButton(
                text = "Open Admin Panel",
                onClick = onClick,
                leadingIcon = Icons.Rounded.AdminPanelSettings,
                shapeRadius = 16.dp,
                height = 48.dp,
                modifier = Modifier.testTag("profile_admin_panel_button")
            )
        }
    }
}
