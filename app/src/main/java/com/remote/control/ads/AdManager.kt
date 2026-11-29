package com.remote.control.ads

import android.app.Activity
import android.content.Context
import com.remote.control.utils.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Менеджер монетизации и рекламы для Magic Wand.
 * Включает безопасный режим разработчика (Developer Bypass),
 * при котором реклама полностью выключена и не мешает разработке и тестированию.
 */
object AdManager {
    // Официальные тестовые Ad Unit ID от Google AdMob (гарантированно работают в разработке и никогда не приводят к бану)
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"

    // Режим разработчика: если true — реклама полностью выключена во всем приложении
    private val _isDeveloperBypassEnabled = MutableStateFlow(false)
    val isDeveloperBypassEnabled: StateFlow<Boolean> = _isDeveloperBypassEnabled.asStateFlow()

    private var isInitialized = false

    fun setDeveloperBypass(enabled: Boolean) {
        _isDeveloperBypassEnabled.value = enabled
        Logger.log("AdManager: Developer bypass установлен в $enabled")
    }

    fun init(context: Context) {
        if (isInitialized) return
        try {
            com.google.android.gms.ads.MobileAds.initialize(context) { status ->
                isInitialized = true
                Logger.log("AdManager: Google Mobile Ads инициализирован: ${status.adapterStatusMap.keys}")
            }
        } catch (e: Throwable) {
            Logger.log("AdManager: Ошибка инициализации MobileAds: ${e.message}")
        }
    }

    /**
     * Показ Rewarded-ролика за 5 минут аэромыши.
     * Если включен режим разработчика, или нет сети, или произошла ошибка загрузки —
     * доступ дается бонусом мгновенно, чтобы тестирование и разработка никогда не прерывались!
     */
    fun showAirMouseRewardedAd(activity: Activity, onRewardGranted: () -> Unit) {
        if (_isDeveloperBypassEnabled.value) {
            Logger.log("AdManager: Developer bypass активен -> мгновенный доступ к Аэромыши")
            onRewardGranted()
            return
        }

        try {
            val adRequest = com.google.android.gms.ads.AdRequest.Builder().build()
            com.google.android.gms.ads.rewarded.RewardedAd.load(
                activity,
                TEST_REWARDED_ID,
                adRequest,
                object : com.google.android.gms.ads.rewarded.RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: com.google.android.gms.ads.rewarded.RewardedAd) {
                        Logger.log("AdManager: Rewarded ролик успешно загружен, запускаем показ")
                        ad.show(activity) {
                            Logger.log("AdManager: Награда получена (пользователь досмотрел видео) -> +5 минут")
                            onRewardGranted()
                        }
                    }

                    override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                        Logger.log("AdManager: Ошибка загрузки Rewarded (${error.message}) -> fallback: доступ предоставлен бонусом")
                        onRewardGranted()
                    }
                }
            )
        } catch (e: Throwable) {
            Logger.log("AdManager: Исключение при показе Rewarded: ${e.message} -> fallback доступ")
            onRewardGranted()
        }
    }
}
