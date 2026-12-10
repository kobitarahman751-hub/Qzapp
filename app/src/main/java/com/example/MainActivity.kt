package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.auth.AuthSessionStore
import com.example.data.auth.authStateFlow
import com.example.data.model.ArcadeGameId
import com.example.data.model.DailyCoinLimit
import com.example.data.repository.QuizCatalog
import com.example.data.repository.QzRepository
import com.example.ui.ads.UnityAdsManager
import com.example.ui.components.rememberTodayDateKey
import com.example.ui.games.BallBlastGameScreen
import com.example.ui.games.BubbleShooterGameScreen
import com.example.ui.games.KnifeRainGameScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreCatalogScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.theme.QzAppTheme
import com.example.ui.theme.QzBackground
import com.example.ui.theme.QzOrange
import com.example.ui.viewmodel.QzViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private object QzRoutes {
    const val HOME = "home"
    const val QUIZ = "quiz/{topicId}"
    const val GAME = "game/{gameId}"
    const val MORE = "more"
    const val PROFILE = "profile"
    const val NOTIFICATIONS = "notifications"
    const val ADMIN = "admin"

    fun quiz(topicId: String) = "quiz/$topicId"
    fun game(gameId: String) = "game/$gameId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //UnityAdsManager.initialize(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            QzAppTheme {
                QzAppRoot()
            }
        }
    }
}

@Composable
private fun QzAppRoot() {
    val context = LocalContext.current
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isAuthBusy by remember { mutableStateOf(false) }
    var isRestoringSession by remember {
        mutableStateOf(auth.currentUser == null && AuthSessionStore.isLoggedIn(context))
    }

    LaunchedEffect(currentUser?.uid) {
        val signedInUser = currentUser
        if (signedInUser != null) {
            AuthSessionStore.saveSession(context, signedInUser)
            isRestoringSession = false
        } else if (isRestoringSession) {
            // Allow Firebase Auth persistence a brief moment to emit restored user on cold start
            delay(800L)
            if (auth.currentUser == null) {
                AuthSessionStore.clearSession(context)
                isRestoringSession = false
            }
        }
    }

    val user = currentUser
    when {
        user != null && !isAuthBusy -> {
            val uid = user.uid
            key(uid) {
                QzAuthenticatedNavHost(currentUserId = uid)
            }
        }
        isRestoringSession -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(QzBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = QzOrange)
            }
        }
        else -> {
            AuthScreen(
                onBusyStateChanged = { isAuthBusy = it },
                onAuthSuccess = { isAuthBusy = false }
            )
        }
    }
}

@Composable
private fun QzAuthenticatedNavHost(currentUserId: String) {
    val viewModel: QzViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                QzViewModel(QzRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val adminUiState by viewModel.adminUiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val profile = (profileState as? UiState.Success)?.data
    val todayKey = rememberTodayDateKey()
    val dailyCoinsEarnedToday = DailyCoinLimit.effectiveEarnedToday(profile, todayKey)
    val isDailyLimitReached = dailyCoinsEarnedToday >= DailyCoinLimit.MAX_COINS_PER_DAY

    NavHost(
        navController = navController,
        startDestination = QzRoutes.HOME
    ) {
        composable(QzRoutes.HOME) {
            HomeScreen(
                profileState = profileState,
                notificationsState = notificationsState,
                actionMessage = actionMessage,
                onClearActionMessage = viewModel::clearActionMessage,
                onOpenNotifications = { navController.navigate(QzRoutes.NOTIFICATIONS) },
                onOpenProfile = { navController.navigate(QzRoutes.PROFILE) },
                onQuizClick = { topic -> navController.navigate(QzRoutes.quiz(topic.id)) },
                onGameClick = { game -> navController.navigate(QzRoutes.game(game.routeArg)) },
                onMoreClick = { navController.navigate(QzRoutes.MORE) }
            )
        }

        composable(
            route = QzRoutes.QUIZ,
            arguments = listOf(navArgument("topicId") { type = NavType.StringType })
        ) { backStackEntry ->
            val topicId = backStackEntry.arguments?.getString("topicId") ?: "knowledge"
            val topic = QuizCatalog.findTopicById(topicId)
            QuizScreen(
                topic = topic,
                isDailyLimitReached = isDailyLimitReached,
                onBack = { navController.popBackStack() },
                onQuizCompleted = { correct, total, reward ->
                    viewModel.submitQuizResult(
                        topicTitle = topic.title,
                        correctAnswers = correct,
                        totalQuestions = total,
                        rewardCoins = reward
                    )
                }
            )
        }

        composable(
            route = QzRoutes.GAME,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { backStackEntry ->
            val gameId = backStackEntry.arguments?.getString("gameId") ?: ArcadeGameId.KNIFE_RAIN.routeArg
            val tempBalance = profile?.tempBalance ?: 0L
            val level = profile?.level ?: 1L
            val levelProgress = profile?.levelProgress ?: 0L
            when (ArcadeGameId.entries.firstOrNull { it.routeArg == gameId } ?: ArcadeGameId.KNIFE_RAIN) {
                ArcadeGameId.KNIFE_RAIN -> {
                    KnifeRainGameScreen(
                        bestScore = profile?.knifeRainBest ?: 0L,
                        tempBalance = tempBalance,
                        level = level,
                        levelProgress = levelProgress,
                        dailyCoinsEarnedToday = dailyCoinsEarnedToday,
                        isDailyLimitReached = isDailyLimitReached,
                        onBack = { navController.popBackStack() },
                        onGameOver = { score ->
                            viewModel.submitGameResult(ArcadeGameId.KNIFE_RAIN, score)
                        },
                        onCollectAdReward = viewModel::collectGameAdReward,
                        onClaimTempBalance = viewModel::claimTempBalanceToWallet
                    )
                }
                ArcadeGameId.BALL_BLAST -> {
                    BallBlastGameScreen(
                        bestScore = profile?.ballBlastBest ?: 0L,
                        tempBalance = tempBalance,
                        level = level,
                        levelProgress = levelProgress,
                        dailyCoinsEarnedToday = dailyCoinsEarnedToday,
                        isDailyLimitReached = isDailyLimitReached,
                        onBack = { navController.popBackStack() },
                        onGameOver = { score ->
                            viewModel.submitGameResult(ArcadeGameId.BALL_BLAST, score)
                        },
                        onCollectAdReward = viewModel::collectGameAdReward,
                        onClaimTempBalance = viewModel::claimTempBalanceToWallet
                    )
                }
                ArcadeGameId.BUBBLE_SHOOTER -> {
                    BubbleShooterGameScreen(
                        bestScore = profile?.bubbleShooterBest ?: 0L,
                        tempBalance = tempBalance,
                        level = level,
                        levelProgress = levelProgress,
                        dailyCoinsEarnedToday = dailyCoinsEarnedToday,
                        isDailyLimitReached = isDailyLimitReached,
                        onBack = { navController.popBackStack() },
                        onGameOver = { score ->
                            viewModel.submitGameResult(ArcadeGameId.BUBBLE_SHOOTER, score)
                        },
                        onCollectAdReward = viewModel::collectGameAdReward,
                        onClaimTempBalance = viewModel::claimTempBalanceToWallet
                    )
                }
            }
        }

        composable(QzRoutes.MORE) {
            MoreCatalogScreen(
                dailyCoinsEarnedToday = dailyCoinsEarnedToday,
                isDailyLimitReached = isDailyLimitReached,
                onBack = { navController.popBackStack() },
                onQuizClick = { topic -> navController.navigate(QzRoutes.quiz(topic.id)) },
                onGameClick = { game -> navController.navigate(QzRoutes.game(game.routeArg)) }
            )
        }

        composable(QzRoutes.PROFILE) {
            ProfileScreen(
                profileState = profileState,
                activitiesState = activitiesState,
                isAdmin = adminUiState.isAdmin,
                onBack = { navController.popBackStack() },
                onOpenAdmin = { navController.navigate(QzRoutes.ADMIN) },
                onClaimTempBalance = viewModel::claimTempBalanceToWallet
            )
        }

        composable(QzRoutes.ADMIN) {
            AdminScreen(
                adminState = adminUiState,
                currentUserId = currentUserId,
                onBack = { navController.popBackStack() },
                onSearchQueryChange = viewModel::updateAdminSearchQuery,
                onSearchUser = viewModel::searchUserById,
                onDeductAmountChange = viewModel::updateAdminDeductAmount,
                onDeductCoins = viewModel::deductCoinsFromSearchedUser,
                onResetLevel = viewModel::resetSearchedUserLevel,
                onSendVerificationEmail = viewModel::sendAdminVerificationEmail,
                onRefreshVerification = viewModel::refreshAdminVerification
            )
        }

        composable(QzRoutes.NOTIFICATIONS) {
            NotificationsScreen(
                notificationsState = notificationsState,
                onBack = { navController.popBackStack() },
                onMarkRead = viewModel::markNotificationRead,
                onMarkAllRead = viewModel::markAllNotificationsRead
            )
        }
    }
}
