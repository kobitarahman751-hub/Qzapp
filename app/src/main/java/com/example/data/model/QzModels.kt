package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Player",
    val email: String? = null,
    val coins: Long = 0L,
    val level: Long = 1L,
    val levelProgress: Long = 0L,
    val tempBalance: Long = 0L,
    val dailyCoinsEarned: Long = 0L,
    val dailyCoinsDate: String = "",
    val quizzesCompleted: Long = 0L,
    val gamesPlayed: Long = 0L,
    val knifeRainBest: Long = 0L,
    val ballBlastBest: Long = 0L,
    val bubbleShooterBest: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object DailyCoinLimit {
    const val MAX_COINS_PER_DAY = 2000L
    const val LIMIT_REACHED_MESSAGE = "Daily Limit Reached, Try Tomorrow"

    fun todayDateKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun effectiveEarnedToday(profile: UserProfile?, today: String = todayDateKey()): Long {
        if (profile == null) return 0L
        return if (profile.dailyCoinsDate == today) {
            profile.dailyCoinsEarned.coerceIn(0L, MAX_COINS_PER_DAY)
        } else {
            0L
        }
    }

    fun remainingToday(profile: UserProfile?, today: String = todayDateKey()): Long {
        return (MAX_COINS_PER_DAY - effectiveEarnedToday(profile, today)).coerceAtLeast(0L)
    }

    fun isReached(profile: UserProfile?, today: String = todayDateKey()): Boolean {
        return effectiveEarnedToday(profile, today) >= MAX_COINS_PER_DAY
    }
}

@Keep
@IgnoreExtraProperties
data class ActivityRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "quiz",
    val score: Long = 0L,
    val maxScore: Long = 0L,
    val coinsEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val coinsDelta: Long = 0L,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class QuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class QuizTopic(
    val id: String,
    val title: String,
    val rewardText: String,
    val rewardCoins: Int,
    val questionCount: Int,
    val tag: String,
    val questions: List<QuizQuestion>
)

enum class ArcadeGameId(val routeArg: String, val title: String, val subtitle: String, val maxCoinsPerRun: Int) {
    KNIFE_RAIN("knife_rain", "Knife Rain", "Hit the spinning target", 25),
    BALL_BLAST("ball_blast", "Ball Blast", "Blast numbered spheres", 25),
    BUBBLE_SHOOTER("bubble_shooter", "Bubble Shooter", "Pop matching clusters", 25)
}
