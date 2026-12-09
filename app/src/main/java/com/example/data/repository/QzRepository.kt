package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ActivityRecord
import com.example.data.model.AppNotification
import com.example.data.model.ArcadeGameId
import com.example.data.model.DailyCoinLimit
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class CollectAdRewardResult(
    val newTempBalance: Long,
    val coinsAddedToMain: Long,
    val leveledUp: Boolean
)

data class AdminDeductResult(
    val updatedProfile: UserProfile,
    val deductedAmount: Long
)

class QzRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    suspend fun ensureUserProfileExists(): Result<Unit> {
        val currentUser = auth.currentUser
        val uid = currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val userDocRef = db.collection("users").document(uid)
        return try {
            val snap = userDocRef.get().await()
            if (!snap.exists()) {
                val safeName = (currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: currentUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                    ?: "Qz Player").take(80)
                val safeEmail = currentUser.email?.takeIf { it.isNotBlank() }?.take(120)

                val batch = db.batch()
                val profilePayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    put("coins", 50L)
                    put("level", 1L)
                    put("levelProgress", 0L)
                    put("tempBalance", 0L)
                    put("dailyCoinsEarned", 0L)
                    put("dailyCoinsDate", DailyCoinLimit.todayDateKey())
                    put("quizzesCompleted", 0L)
                    put("gamesPlayed", 0L)
                    put("knifeRainBest", 0L)
                    put("ballBlastBest", 0L)
                    put("bubbleShooterBest", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(userDocRef, profilePayload)

                val welcomeNotifRef = userDocRef.collection("notifications").document()
                val notifPayload = mapOf(
                    "userId" to uid,
                    "title" to "Welcome to Qz App!",
                    "message" to "You received a 50-coin welcome bonus. Play quizzes and games to earn more!",
                    "coinsDelta" to 50L,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(welcomeNotifRef, notifPayload)
                batch.commit().await()
            } else {
                val missingDefaults = buildMap<String, Any> {
                    if (!snap.contains("level")) put("level", 1L)
                    if (!snap.contains("levelProgress")) put("levelProgress", 0L)
                    if (!snap.contains("tempBalance")) put("tempBalance", 0L)
                    if (!snap.contains("dailyCoinsEarned")) put("dailyCoinsEarned", 0L)
                    if (!snap.contains("dailyCoinsDate")) put("dailyCoinsDate", DailyCoinLimit.todayDateKey())
                }
                if (missingDefaults.isNotEmpty()) {
                    userDocRef.update(
                        missingDefaults + ("updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocRef.path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeActivities(userId: String): Flow<List<ActivityRecord>> = flow {
        val path = "users/$userId/activities"
        emitAll(
            db.collection("users").document(userId).collection("activities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActivityRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordQuizCompletion(
        topicTitle: String,
        correctAnswers: Int,
        totalQuestions: Int,
        rewardCoins: Int
    ): Result<Long> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val snap = userRef.get().await()

            val today = DailyCoinLimit.todayDateKey()
            val storedDate = snap.getString("dailyCoinsDate") ?: ""
            val currentDailyEarned = if (storedDate == today) {
                (snap.getLong("dailyCoinsEarned") ?: 0L).coerceAtLeast(0L)
            } else {
                0L
            }
            val remainingDaily = (DailyCoinLimit.MAX_COINS_PER_DAY - currentDailyEarned).coerceAtLeast(0L)
            if (remainingDaily <= 0L) {
                return Result.failure(IllegalStateException(DailyCoinLimit.LIMIT_REACHED_MESSAGE))
            }

            val requestedCoins = rewardCoins.coerceIn(0, 500).toLong()
            val safeCoins = minOf(requestedCoins, remainingDaily)
            val safeScore = correctAnswers.coerceAtLeast(0).toLong()
            val safeMax = totalQuestions.coerceAtLeast(1).toLong()
            val safeTitle = "$topicTitle Quiz".take(80)

            val activityRef = userRef.collection("activities").document()
            val notifRef = userRef.collection("notifications").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coins" to FieldValue.increment(safeCoins),
                    "quizzesCompleted" to FieldValue.increment(1L),
                    "dailyCoinsEarned" to currentDailyEarned + safeCoins,
                    "dailyCoinsDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                activityRef,
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "category" to "quiz",
                    "score" to safeScore,
                    "maxScore" to safeMax,
                    "coinsEarned" to safeCoins,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "$safeTitle Completed!",
                    "message" to "Scored $safeScore/$safeMax and earned +$safeCoins coins.",
                    "coinsDelta" to safeCoins,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(safeCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Records Game Score & Best Score only.
     * Game Score NEVER adds anything to Main Balance or Temp Balance.
     */
    suspend fun recordGameSession(
        game: ArcadeGameId,
        score: Int,
        currentBest: Long
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeScore = score.coerceAtLeast(0).toLong()
            val newBest = maxOf(currentBest, safeScore)

            val bestField = when (game) {
                ArcadeGameId.KNIFE_RAIN -> "knifeRainBest"
                ArcadeGameId.BALL_BLAST -> "ballBlastBest"
                ArcadeGameId.BUBBLE_SHOOTER -> "bubbleShooterBest"
            }

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val activityRef = userRef.collection("activities").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "gamesPlayed" to FieldValue.increment(1L),
                    bestField to newBest,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                activityRef,
                mapOf(
                    "userId" to uid,
                    "title" to game.title,
                    "category" to "game",
                    "score" to safeScore,
                    "maxScore" to newBest,
                    "coinsEarned" to 0L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Called ONLY after a user watches a full Rewarded Ad in any game:
     * - Adds 10 coins to tempBalance
     * - Only when tempBalance reaches 100 coins, transfers 100 coins to Main Balance (coins)
     *   and automatically increases Level by +1
     */
    suspend fun collectGameAdReward(gameTitle: String): Result<CollectAdRewardResult> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val snap = userRef.get().await()
            val today = DailyCoinLimit.todayDateKey()
            val storedDate = snap.getString("dailyCoinsDate") ?: ""
            val currentDailyEarned = if (storedDate == today) {
                (snap.getLong("dailyCoinsEarned") ?: 0L).coerceAtLeast(0L)
            } else {
                0L
            }
            val remainingDaily = (DailyCoinLimit.MAX_COINS_PER_DAY - currentDailyEarned).coerceAtLeast(0L)
            if (remainingDaily <= 0L) {
                return Result.failure(IllegalStateException(DailyCoinLimit.LIMIT_REACHED_MESSAGE))
            }

            val currentCoins = (snap.getLong("coins") ?: 0L).coerceAtLeast(0L)
            val currentTemp = (snap.getLong("tempBalance") ?: 0L).coerceAtLeast(0L)
            val currentLevel = (snap.getLong("level") ?: 1L).coerceAtLeast(0L)

            val grantedGameCoins = minOf(10L, remainingDaily)
            val rawTemp = currentTemp + grantedGameCoins
            val coinsAddedToMain = if (rawTemp >= 100L) {
                ((rawTemp / 100L) * 100L).coerceAtMost(500L)
            } else {
                0L
            }
            val newTemp = (rawTemp - coinsAddedToMain).coerceAtLeast(0L)
            val levelsGained = coinsAddedToMain / 100L
            val leveledUp = levelsGained > 0L
            val newLevel = currentLevel + levelsGained
            val newProgress = newTemp.coerceIn(0L, 99L)

            val updates = buildMap<String, Any> {
                put("tempBalance", newTemp)
                put("level", newLevel)
                put("levelProgress", newProgress)
                put("dailyCoinsEarned", currentDailyEarned + grantedGameCoins)
                put("dailyCoinsDate", today)
                if (coinsAddedToMain > 0L) {
                    put("coins", currentCoins + coinsAddedToMain)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            if (coinsAddedToMain > 0L) {
                val notifRef = userRef.collection("notifications").document()
                val batch = db.batch()
                batch.update(userRef, updates)
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "100 Temp Coins & Level Up!",
                        "message" to "Collected +$coinsAddedToMain Game Coins from ${gameTitle.take(40)} into your Main Balance and reached Level $newLevel.",
                        "coinsDelta" to coinsAddedToMain,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                userRef.update(updates).await()
            }

            Result.success(
                CollectAdRewardResult(
                    newTempBalance = newTemp,
                    coinsAddedToMain = coinsAddedToMain,
                    leveledUp = leveledUp
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Transfers Temp Balance into Main Balance ONLY when Temp Balance has reached at least 100 coins,
     * and automatically increases Level by +1 per 100 coins transferred.
     */
    suspend fun claimTempBalanceToWallet(): Result<Long> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val snap = userRef.get().await()
            val today = DailyCoinLimit.todayDateKey()
            val storedDate = snap.getString("dailyCoinsDate") ?: ""
            val currentDailyEarned = if (storedDate == today) {
                (snap.getLong("dailyCoinsEarned") ?: 0L).coerceAtLeast(0L)
            } else {
                0L
            }
            if (currentDailyEarned >= DailyCoinLimit.MAX_COINS_PER_DAY) {
                return Result.failure(IllegalStateException(DailyCoinLimit.LIMIT_REACHED_MESSAGE))
            }
            val currentCoins = (snap.getLong("coins") ?: 0L).coerceAtLeast(0L)
            val currentTemp = (snap.getLong("tempBalance") ?: 0L).coerceAtLeast(0L)
            val currentLevel = (snap.getLong("level") ?: 1L).coerceAtLeast(0L)
            if (currentTemp < 100L) {
                return Result.failure(
                    IllegalStateException("Need 100 Temp Coins to add to Main Balance ($currentTemp / 100)")
                )
            }
            val safeTransfer = ((currentTemp / 100L) * 100L).coerceAtMost(500L)
            val remainingTemp = (currentTemp - safeTransfer).coerceAtLeast(0L)
            val newLevel = currentLevel + (safeTransfer / 100L)

            val notifRef = userRef.collection("notifications").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coins" to currentCoins + safeTransfer,
                    "tempBalance" to remainingTemp,
                    "level" to newLevel,
                    "levelProgress" to remainingTemp.coerceIn(0L, 99L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "100 Temp Coins & Level Up!",
                    "message" to "Transferred +$safeTransfer coins from Temp Balance to your Main Balance and reached Level $newLevel.",
                    "coinsDelta" to safeTransfer,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(safeTransfer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rewardWatchedAdCoins(coins: Long = 10L): Result<Long> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val snap = userRef.get().await()

            val today = DailyCoinLimit.todayDateKey()
            val storedDate = snap.getString("dailyCoinsDate") ?: ""
            val currentDailyEarned = if (storedDate == today) {
                (snap.getLong("dailyCoinsEarned") ?: 0L).coerceAtLeast(0L)
            } else {
                0L
            }
            val remainingDaily = (DailyCoinLimit.MAX_COINS_PER_DAY - currentDailyEarned).coerceAtLeast(0L)
            if (remainingDaily <= 0L) {
                return Result.failure(IllegalStateException(DailyCoinLimit.LIMIT_REACHED_MESSAGE))
            }

            val safeCoins = minOf(coins.coerceIn(1L, 500L), remainingDaily)
            val notifRef = userRef.collection("notifications").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coins" to FieldValue.increment(safeCoins),
                    "dailyCoinsEarned" to currentDailyEarned + safeCoins,
                    "dailyCoinsDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Rewarded Ad Bonus!",
                    "message" to "You watched a full rewarded ad and earned +$safeCoins coins.",
                    "coinsDelta" to safeCoins,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(safeCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var docPath = "users/unauthenticated/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            require(notificationId.isNotBlank()) { "Notification ID cannot be blank" }
            val notifRef = db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
            docPath = notifRef.path
            notifRef.update(
                mapOf(
                    "readFlag" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> {
        var docPath = "users/unauthenticated/notifications"
        return try {
            val uid = requireUserId()
            if (unreadIds.isEmpty()) return Result.success(Unit)
            val userRef = db.collection("users").document(uid)
            docPath = "${userRef.path}/notifications"
            val batch = db.batch()
            unreadIds.take(25).forEach { id ->
                if (id.isNotBlank()) {
                    batch.update(
                        userRef.collection("notifications").document(id),
                        mapOf(
                            "readFlag" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkIsCurrentUserAdmin(): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.email.equals(ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            db.collection("admins").document(currentUser.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun isAdminWriteVerified(): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.email.equals(ADMIN_EMAIL, ignoreCase = true) && currentUser.isEmailVerified) {
            return true
        }
        return try {
            db.collection("admins").document(currentUser.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun sendAdminVerificationEmail(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            currentUser.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshAdminVerification(): Result<Boolean> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            currentUser.reload().await()
            currentUser.getIdToken(true).await()
            Result.success(isAdminWriteVerified())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminFindUserById(targetUserId: String): Result<UserProfile> {
        val trimmedId = targetUserId.trim()
        var docPath = "users/$trimmedId"
        return try {
            requireUserId()
            if (!VALID_ID_REGEX.matches(trimmedId)) {
                return Result.failure(
                    IllegalArgumentException("Enter a valid User ID (letters, numbers, _ or -).")
                )
            }
            val userRef = db.collection("users").document(trimmedId)
            docPath = userRef.path
            val snap = userRef.get().await()
            if (!snap.exists()) {
                return Result.failure(
                    IllegalStateException("No user found with User ID \"$trimmedId\".")
                )
            }
            val profile = snap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(
                IllegalStateException("Unable to read user profile for \"$trimmedId\".")
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminDeductCoins(
        targetUserId: String,
        amount: Long
    ): Result<AdminDeductResult> {
        val trimmedId = targetUserId.trim()
        var docPath = "users/$trimmedId"
        return try {
            requireUserId()
            if (!VALID_ID_REGEX.matches(trimmedId)) {
                return Result.failure(IllegalArgumentException("Invalid User ID."))
            }
            if (amount <= 0L) {
                return Result.failure(IllegalArgumentException("Enter a deduction amount greater than 0."))
            }
            val userRef = db.collection("users").document(trimmedId)
            docPath = userRef.path
            val snap = userRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No user found with User ID \"$trimmedId\"."))
            }
            val existingProfile = snap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Unable to load user profile."))

            val currentCoins = (snap.getLong("coins") ?: existingProfile.coins).coerceAtLeast(0L)
            if (currentCoins == 0L) {
                return Result.failure(IllegalStateException("User already has 0 coins."))
            }
            val actualDeducted = minOf(currentCoins, amount)
            val newCoins = (currentCoins - amount).coerceAtLeast(0L)

            val notifRef = userRef.collection("notifications").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coins" to newCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to trimmedId,
                    "title" to "Coins Deducted",
                    "message" to "$actualDeducted coins were deducted by Admin. Current balance: $newCoins coins.",
                    "coinsDelta" to 0L,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                AdminDeductResult(
                    updatedProfile = existingProfile.copy(coins = newCoins),
                    deductedAmount = actualDeducted
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminResetUserLevel(targetUserId: String): Result<UserProfile> {
        val trimmedId = targetUserId.trim()
        var docPath = "users/$trimmedId"
        return try {
            requireUserId()
            if (!VALID_ID_REGEX.matches(trimmedId)) {
                return Result.failure(IllegalArgumentException("Invalid User ID."))
            }
            val userRef = db.collection("users").document(trimmedId)
            docPath = userRef.path
            val snap = userRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No user found with User ID \"$trimmedId\"."))
            }
            val existingProfile = snap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Unable to load user profile."))

            val notifRef = userRef.collection("notifications").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "level" to 0L,
                    "levelProgress" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to trimmedId,
                    "title" to "Level Reset",
                    "message" to "Your player level was reset to Level 0 by Admin.",
                    "coinsDelta" to 0L,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                existingProfile.copy(
                    level = 0L,
                    levelProgress = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val ADMIN_EMAIL = "kobitarahman751@gmail.com"
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    }
}
