package com.example.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Bridges Compose ad triggers to Unity Ads Rewarded placement (Rewarded_Android).
 * Rewards are granted ONLY when Unity Ads completes with UnityAdsShowCompletionState.COMPLETED.
 */
@Composable
fun RewardedAdHost(
    requestTrigger: Int,
    @Suppress("UNUSED_PARAMETER") rewardDescription: String = "+10 Coins",
    onLoadingChanged: (Boolean) -> Unit,
    onAdFullyWatched: () -> Unit,
    onAdClosedEarly: () -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(context) {
        UnityAdsManager.initialize(context)
    }

    LaunchedEffect(requestTrigger) {
        if (requestTrigger == 0) return@LaunchedEffect
        val activity = context.findActivity()
        UnityAdsManager.showRewarded(
            activity = activity,
            onLoadingChanged = onLoadingChanged,
            onAdCompleted = onAdCompleted@{ onAdFullyWatched() },
            onAdSkippedOrFailed = { _ -> onAdClosedEarly() }
        )
    }
}
