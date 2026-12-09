package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivityRecord
import com.example.data.model.AppNotification
import com.example.data.model.ArcadeGameId
import com.example.data.model.UserProfile
import com.example.data.repository.QzRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AdminPanelUiState(
    val isAdmin: Boolean = false,
    val isAdminVerified: Boolean = false,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchedUser: UserProfile? = null,
    val deductAmountInput: String = "",
    val isProcessingAction: Boolean = false,
    val isVerificationSending: Boolean = false,
    val statusMessage: String? = null,
    val isErrorStatus: Boolean = false
)

class QzViewModel(
    private val repository: QzRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _adminUiState = MutableStateFlow(AdminPanelUiState())
    val adminUiState: StateFlow<AdminPanelUiState> = _adminUiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists()
                .onFailure { error ->
                    Log.w(TAG, "Profile initialization failed", error)
                    _actionMessage.value = error.localizedMessage ?: "Unable to sync profile"
                }
            val admin = repository.checkIsCurrentUserAdmin()
            val verified = if (admin) repository.isAdminWriteVerified() else false
            _adminUiState.update {
                it.copy(isAdmin = admin, isAdminVerified = verified)
            }
        }
    }

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) {
                UiState.Success(profile)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val activitiesState: StateFlow<UiState<List<ActivityRecord>>> = repository.observeActivities(currentUserId)
        .map<List<ActivityRecord>, UiState<List<ActivityRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing activities", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications(currentUserId)
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing notifications", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load notifications"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun submitQuizResult(
        topicTitle: String,
        correctAnswers: Int,
        totalQuestions: Int,
        rewardCoins: Int
    ) {
        viewModelScope.launch {
            repository.recordQuizCompletion(
                topicTitle = topicTitle,
                correctAnswers = correctAnswers,
                totalQuestions = totalQuestions,
                rewardCoins = rewardCoins
            ).onSuccess { earnedCoins ->
                _actionMessage.value = "+$earnedCoins coins added to your balance!"
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Failed to save quiz reward"
            }
        }
    }

    fun submitGameResult(
        game: ArcadeGameId,
        score: Int
    ) {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        val currentBest = when (game) {
            ArcadeGameId.KNIFE_RAIN -> currentProfile?.knifeRainBest ?: 0L
            ArcadeGameId.BALL_BLAST -> currentProfile?.ballBlastBest ?: 0L
            ArcadeGameId.BUBBLE_SHOOTER -> currentProfile?.bubbleShooterBest ?: 0L
        }
        viewModelScope.launch {
            repository.recordGameSession(
                game = game,
                score = score,
                currentBest = currentBest
            ).onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Failed to save game score"
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead(notifications: List<AppNotification>) {
        val unreadIds = notifications.filter { !it.readFlag }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(unreadIds)
        }
    }

    fun collectGameAdReward(
        gameTitle: String,
        onSuccess: (newTempBalance: Long, coinsAddedToMain: Long, leveledUp: Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.collectGameAdReward(gameTitle)
                .onSuccess { result ->
                    if (result.coinsAddedToMain > 0L) {
                        _actionMessage.value = "+${result.coinsAddedToMain} Game Coins added to Main Balance & Level Up!"
                    }
                    onSuccess(result.newTempBalance, result.coinsAddedToMain, result.leveledUp)
                }
                .onFailure { error ->
                    onError(error.localizedMessage ?: "Failed to collect coins")
                }
        }
    }

    fun claimTempBalanceToWallet(
        onSuccess: (claimedCoins: Long) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.claimTempBalanceToWallet()
                .onSuccess { claimed ->
                    if (claimed > 0L) {
                        _actionMessage.value = "+$claimed coins moved to your Main Balance!"
                    }
                    onSuccess(claimed)
                }
                .onFailure { error ->
                    onError(error.localizedMessage ?: "Failed to transfer Temp Balance")
                }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun updateAdminSearchQuery(query: String) {
        _adminUiState.update {
            it.copy(searchQuery = query, statusMessage = null, isErrorStatus = false)
        }
    }

    fun updateAdminDeductAmount(rawInput: String) {
        val digitsOnly = rawInput.filter { it.isDigit() }.take(12)
        _adminUiState.update {
            it.copy(deductAmountInput = digitsOnly, statusMessage = null, isErrorStatus = false)
        }
    }

    fun searchUserById(overrideId: String? = null) {
        val targetId = (overrideId ?: _adminUiState.value.searchQuery).trim()
        if (targetId.isEmpty()) {
            _adminUiState.update {
                it.copy(
                    statusMessage = "Please enter a User ID to search.",
                    isErrorStatus = true
                )
            }
            return
        }
        _adminUiState.update {
            it.copy(
                searchQuery = targetId,
                isSearching = true,
                statusMessage = null,
                isErrorStatus = false
            )
        }
        viewModelScope.launch {
            repository.adminFindUserById(targetId)
                .onSuccess { found ->
                    _adminUiState.update {
                        it.copy(
                            isSearching = false,
                            searchedUser = found,
                            statusMessage = null,
                            isErrorStatus = false
                        )
                    }
                }
                .onFailure { error ->
                    _adminUiState.update {
                        it.copy(
                            isSearching = false,
                            searchedUser = null,
                            statusMessage = error.localizedMessage ?: "User lookup failed.",
                            isErrorStatus = true
                        )
                    }
                }
        }
    }

    fun deductCoinsFromSearchedUser() {
        val state = _adminUiState.value
        val targetUser = state.searchedUser ?: return
        val amount = state.deductAmountInput.trim().toLongOrNull()
        if (amount == null || amount <= 0L) {
            _adminUiState.update {
                it.copy(
                    statusMessage = "Enter a valid coin amount greater than 0.",
                    isErrorStatus = true
                )
            }
            return
        }
        _adminUiState.update {
            it.copy(isProcessingAction = true, statusMessage = null, isErrorStatus = false)
        }
        viewModelScope.launch {
            repository.adminDeductCoins(targetUser.userId, amount)
                .onSuccess { result ->
                    _adminUiState.update {
                        it.copy(
                            isProcessingAction = false,
                            searchedUser = result.updatedProfile,
                            deductAmountInput = "",
                            statusMessage = "Deducted ${result.deductedAmount} coins. New balance: ${result.updatedProfile.coins} coins.",
                            isErrorStatus = false
                        )
                    }
                }
                .onFailure { error ->
                    _adminUiState.update {
                        it.copy(
                            isProcessingAction = false,
                            statusMessage = error.localizedMessage ?: "Failed to deduct coins.",
                            isErrorStatus = true
                        )
                    }
                }
        }
    }

    fun resetSearchedUserLevel() {
        val targetUser = _adminUiState.value.searchedUser ?: return
        _adminUiState.update {
            it.copy(isProcessingAction = true, statusMessage = null, isErrorStatus = false)
        }
        viewModelScope.launch {
            repository.adminResetUserLevel(targetUser.userId)
                .onSuccess { updated ->
                    _adminUiState.update {
                        it.copy(
                            isProcessingAction = false,
                            searchedUser = updated,
                            statusMessage = "Level reset to Level 0 for ${updated.displayName}.",
                            isErrorStatus = false
                        )
                    }
                }
                .onFailure { error ->
                    _adminUiState.update {
                        it.copy(
                            isProcessingAction = false,
                            statusMessage = error.localizedMessage ?: "Failed to reset level.",
                            isErrorStatus = true
                        )
                    }
                }
        }
    }

    fun sendAdminVerificationEmail() {
        _adminUiState.update {
            it.copy(isVerificationSending = true, statusMessage = null, isErrorStatus = false)
        }
        viewModelScope.launch {
            repository.sendAdminVerificationEmail()
                .onSuccess {
                    _adminUiState.update {
                        it.copy(
                            isVerificationSending = false,
                            statusMessage = "Verification email sent. Open the link in your email, then tap Refresh Status.",
                            isErrorStatus = false
                        )
                    }
                }
                .onFailure { error ->
                    _adminUiState.update {
                        it.copy(
                            isVerificationSending = false,
                            statusMessage = error.localizedMessage ?: "Failed to send verification email.",
                            isErrorStatus = true
                        )
                    }
                }
        }
    }

    fun refreshAdminVerification() {
        _adminUiState.update {
            it.copy(isVerificationSending = true, statusMessage = null, isErrorStatus = false)
        }
        viewModelScope.launch {
            repository.refreshAdminVerification()
                .onSuccess { verified ->
                    _adminUiState.update {
                        it.copy(
                            isVerificationSending = false,
                            isAdminVerified = verified,
                            statusMessage = if (verified) {
                                "Admin account verified!"
                            } else {
                                "Email is not verified yet. Please click the verification link in your email."
                            },
                            isErrorStatus = !verified
                        )
                    }
                }
                .onFailure { error ->
                    _adminUiState.update {
                        it.copy(
                            isVerificationSending = false,
                            statusMessage = error.localizedMessage ?: "Unable to refresh verification status.",
                            isErrorStatus = true
                        )
                    }
                }
        }
    }

    private companion object {
        const val TAG = "QzViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
