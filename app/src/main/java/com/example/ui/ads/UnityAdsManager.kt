package com.example.ui.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.QzBackground
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UnityAdsManager {
    private const val TAG = "UnityAdsManager"

    const val UNITY_GAME_ID = "800494730"
    const val BANNER_PLACEMENT_ID = "Banner_Android"
    const val INTERSTITIAL_PLACEMENT_ID = "Interstitial_Android"
    const val REWARDED_PLACEMENT_ID = "Rewarded_Android"
    const val TEST_MODE = false

    private const val PREFS_NAME = "qz_unity_ads_prefs"
    private const val KEY_ACTIVITY_FINISH_COUNT = "activity_finish_count"
    private const val INTERSTITIAL_INTERVAL = 3

    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    @Volatile
    private var isInitializing = false

    @Volatile
    private var isInterstitialLoaded = false

    @Volatile
    private var isInterstitialLoading = false

    @Volatile
    private var loadedInterstitialObjectId: String? = null

    @Volatile
    private var isRewardedLoaded = false

    @Volatile
    private var isRewardedLoading = false

    @Volatile
    private var loadedRewardedObjectId: String? = null

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    fun initialize(context: Context) {
        if (UnityAds.isInitialized) {
            _isInitialized.value = true
            preloadInterstitial()
            preloadRewarded()
            return
        }
        if (isInitializing) return
        isInitializing = true

        UnityAds.initialize(
            context.applicationContext,
            UNITY_GAME_ID,
            TEST_MODE,
            object : IUnityAdsInitializationListener {
                override fun onInitializationComplete() {
                    Log.d(TAG, "Unity Ads initialized (gameId=$UNITY_GAME_ID, testMode=$TEST_MODE)")
                    isInitializing = false
                    _isInitialized.value = true
                    preloadInterstitial()
                    preloadRewarded()
                }

                override fun onInitializationFailed(
                    error: UnityAds.UnityAdsInitializationError?,
                    message: String?
                ) {
                    isInitializing = false
                    Log.e(TAG, "Unity Ads init failed: $error - $message")
                }
            }
        )
    }

    fun preloadInterstitial() {
        if (!UnityAds.isInitialized || isInterstitialLoaded || isInterstitialLoading) return
        loadInterstitialInternal(onLoaded = null, onFailed = null)
    }

    private fun loadInterstitialInternal(
        onLoaded: ((String) -> Unit)?,
        onFailed: (() -> Unit)?
    ) {
        val objectId = UUID.randomUUID().toString()
        val loadOptions = UnityAdsLoadOptions().apply {
            this.objectId = objectId
        }
        isInterstitialLoading = true
        UnityAds.load(
            INTERSTITIAL_PLACEMENT_ID,
            loadOptions,
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(loadedId: String?) {
                    isInterstitialLoading = false
                    isInterstitialLoaded = true
                    loadedInterstitialObjectId = objectId
                    Log.d(TAG, "Interstitial loaded: $loadedId")
                    onLoaded?.invoke(objectId)
                }

                override fun onUnityAdsFailedToLoad(
                    failedId: String?,
                    error: UnityAds.UnityAdsLoadError?,
                    message: String?
                ) {
                    isInterstitialLoading = false
                    isInterstitialLoaded = false
                    loadedInterstitialObjectId = null
                    Log.w(TAG, "Interstitial failed to load ($failedId): $error - $message")
                    onFailed?.invoke()
                }
            }
        )
    }

    fun preloadRewarded() {
        if (!UnityAds.isInitialized || isRewardedLoaded || isRewardedLoading) return
        loadRewardedInternal(onLoaded = null, onFailed = null)
    }

    private fun loadRewardedInternal(
        onLoaded: ((String) -> Unit)?,
        onFailed: ((String) -> Unit)?
    ) {
        val objectId = UUID.randomUUID().toString()
        val loadOptions = UnityAdsLoadOptions().apply {
            this.objectId = objectId
        }
        isRewardedLoading = true
        UnityAds.load(
            REWARDED_PLACEMENT_ID,
            loadOptions,
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(loadedId: String?) {
                    isRewardedLoading = false
                    isRewardedLoaded = true
                    loadedRewardedObjectId = objectId
                    Log.d(TAG, "Rewarded ad loaded: $loadedId")
                    onLoaded?.invoke(objectId)
                }

                override fun onUnityAdsFailedToLoad(
                    failedId: String?,
                    error: UnityAds.UnityAdsLoadError?,
                    message: String?
                ) {
                    isRewardedLoading = false
                    isRewardedLoaded = false
                    loadedRewardedObjectId = null
                    Log.w(TAG, "Rewarded ad failed to load ($failedId): $error - $message")
                    onFailed?.invoke("Ad not available right now. Please try again.")
                }
            }
        )
    }

    fun recordCompletionAndMaybeShowInterstitial(
        context: Context,
        activity: Activity?,
        onDone: () -> Unit = {}
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val newCount = prefs.getInt(KEY_ACTIVITY_FINISH_COUNT, 0) + 1
        prefs.edit().putInt(KEY_ACTIVITY_FINISH_COUNT, newCount).apply()
        Log.d(TAG, "Completion count=$newCount")

        if (newCount % INTERSTITIAL_INTERVAL == 0 && activity != null) {
            showInterstitial(activity, onDone)
        } else {
            preloadInterstitial()
            onDone()
        }
    }

    fun showInterstitial(activity: Activity?, onDone: () -> Unit = {}) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            runOnMain(onDone)
            return
        }
        initialize(activity)

        val showListener = object : IUnityAdsShowListener {
            override fun onUnityAdsShowStart(placementId: String?) {
                Log.d(TAG, "Interstitial started: $placementId")
            }

            override fun onUnityAdsShowClick(placementId: String?) {
                Log.d(TAG, "Interstitial clicked: $placementId")
            }

            override fun onUnityAdsShowComplete(
                placementId: String?,
                state: UnityAds.UnityAdsShowCompletionState?
            ) {
                Log.d(TAG, "Interstitial completed ($placementId): $state")
                preloadInterstitial()
                runOnMain(onDone)
            }

            override fun onUnityAdsShowFailure(
                placementId: String?,
                error: UnityAds.UnityAdsShowError?,
                message: String?
            ) {
                Log.w(TAG, "Interstitial show failed ($placementId): $error - $message")
                preloadInterstitial()
                runOnMain(onDone)
            }
        }

        if (isInterstitialLoaded) {
            val objectIdToShow = loadedInterstitialObjectId
            isInterstitialLoaded = false
            loadedInterstitialObjectId = null
            val showOptions = UnityAdsShowOptions().apply {
                if (objectIdToShow != null) objectId = objectIdToShow
            }
            UnityAds.show(activity, INTERSTITIAL_PLACEMENT_ID, showOptions, showListener)
            return
        }

        if (!UnityAds.isInitialized) {
            runOnMain(onDone)
            return
        }

        loadInterstitialInternal(
            onLoaded = { objId ->
                isInterstitialLoaded = false
                loadedInterstitialObjectId = null
                runOnMain {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        val showOptions = UnityAdsShowOptions().apply {
                            objectId = objId
                        }
                        UnityAds.show(activity, INTERSTITIAL_PLACEMENT_ID, showOptions, showListener)
                    } else {
                        onDone()
                    }
                }
            },
            onFailed = {
                runOnMain(onDone)
            }
        )
    }

    fun showRewarded(
        activity: Activity?,
        onLoadingChanged: (Boolean) -> Unit,
        onAdCompleted: () -> Unit,
        onAdSkippedOrFailed: (String) -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onLoadingChanged(false)
            onAdSkippedOrFailed("Unable to open ad right now")
            return
        }

        initialize(activity)

        val showListener = object : IUnityAdsShowListener {
            override fun onUnityAdsShowStart(placementId: String?) {
                Log.d(TAG, "Rewarded ad started: $placementId")
            }

            override fun onUnityAdsShowClick(placementId: String?) {
                Log.d(TAG, "Rewarded ad clicked: $placementId")
            }

            override fun onUnityAdsShowComplete(
                placementId: String?,
                state: UnityAds.UnityAdsShowCompletionState?
            ) {
                Log.d(TAG, "Rewarded ad finished ($placementId): $state")
                preloadRewarded()
                runOnMain {
                    onLoadingChanged(false)
                    if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                        onAdCompleted()
                    } else {
                        onAdSkippedOrFailed("Watch full ad to collect coins")
                    }
                }
            }

            override fun onUnityAdsShowFailure(
                placementId: String?,
                error: UnityAds.UnityAdsShowError?,
                message: String?
            ) {
                Log.w(TAG, "Rewarded ad show failed ($placementId): $error - $message")
                preloadRewarded()
                runOnMain {
                    onLoadingChanged(false)
                    onAdSkippedOrFailed("Ad not ready yet. Please try again.")
                }
            }
        }

        if (isRewardedLoaded) {
            val objectIdToShow = loadedRewardedObjectId
            isRewardedLoaded = false
            loadedRewardedObjectId = null
            val showOptions = UnityAdsShowOptions().apply {
                if (objectIdToShow != null) objectId = objectIdToShow
            }
            runOnMain {
                onLoadingChanged(false)
                UnityAds.show(activity, REWARDED_PLACEMENT_ID, showOptions, showListener)
            }
            return
        }

        if (!UnityAds.isInitialized) {
            runOnMain {
                onLoadingChanged(false)
                onAdSkippedOrFailed("Ad SDK is initializing. Please try again in a moment.")
            }
            return
        }

        runOnMain { onLoadingChanged(true) }
        loadRewardedInternal(
            onLoaded = { objId ->
                isRewardedLoaded = false
                loadedRewardedObjectId = null
                runOnMain {
                    onLoadingChanged(false)
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        val showOptions = UnityAdsShowOptions().apply {
                            objectId = objId
                        }
                        UnityAds.show(activity, REWARDED_PLACEMENT_ID, showOptions, showListener)
                    } else {
                        onAdSkippedOrFailed("Watch full ad to collect coins")
                    }
                }
            },
            onFailed = { userMessage ->
                runOnMain {
                    onLoadingChanged(false)
                    onAdSkippedOrFailed(userMessage)
                }
            }
        )
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun UnityBannerAdBar(
    placementId: String = UnityAdsManager.BANNER_PLACEMENT_ID,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val isSdkInitialized by UnityAdsManager.isInitialized.collectAsStateWithLifecycle()
    var bannerLoadedRequested by remember(placementId, activity) { mutableStateOf(false) }

    LaunchedEffect(context) {
        UnityAdsManager.initialize(context)
    }

    val bannerView = remember(activity, placementId) {
        if (activity != null) {
            BannerView(activity, placementId, UnityBannerSize(320, 50)).apply {
                listener = object : BannerView.IListener {
                    override fun onBannerLoaded(bannerAdView: BannerView?) {
                        Log.d("UnityBannerAd", "Banner loaded: ${bannerAdView?.placementId}")
                    }

                    override fun onBannerShown(bannerAdView: BannerView?) {
                        Log.d("UnityBannerAd", "Banner shown: ${bannerAdView?.placementId}")
                    }

                    override fun onBannerClick(bannerAdView: BannerView?) {
                        Log.d("UnityBannerAd", "Banner clicked: ${bannerAdView?.placementId}")
                    }

                    override fun onBannerFailedToLoad(
                        bannerAdView: BannerView?,
                        errorInfo: BannerErrorInfo?
                    ) {
                        Log.w(
                            "UnityBannerAd",
                            "Banner failed to load (${bannerAdView?.placementId}): ${errorInfo?.errorMessage}"
                        )
                    }

                    override fun onBannerLeftApplication(bannerView: BannerView?) {
                        Log.d("UnityBannerAd", "Banner left application")
                    }
                }
            }
        } else {
            null
        }
    }

    LaunchedEffect(bannerView, isSdkInitialized) {
        if (bannerView != null && isSdkInitialized && !bannerLoadedRequested) {
            bannerLoadedRequested = true
            bannerView.load()
        }
    }

    DisposableEffect(bannerView) {
        onDispose {
            bannerView?.destroy()
        }
    }

    Surface(
        color = QzBackground,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("home_unity_banner_container")
    ) {
        if (bannerView != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(QzBackground)
                    .padding(vertical = 4.dp)
                    .heightIn(min = 50.dp),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (bannerView.parent as? android.view.ViewGroup)?.removeView(bannerView)
                            addView(
                                bannerView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                    Gravity.CENTER
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
