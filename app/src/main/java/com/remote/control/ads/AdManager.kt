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
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"

    // Режим разработчика: если true — реклама полностью выключена во всем приложении
    private val _isDeveloperBypassEnabled = MutableStateFlow(false)
    val isDeveloperBypassEnabled: StateFlow<Boolean> = _isDeveloperBypassEnabled.asStateFlow()

    // Флаг показа стартовой рекламы: строго один раз за весь сеанс/процесс работы приложения
    var hasShownAppLaunchAd: Boolean = false

    // Флаг процесса обновления: если приложение обновляется, реклама полностью пропускается
    var isUpdating: Boolean = false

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
     * Показ рекламы при запуске приложения (Interstitial / App Open) для пользователей тарифа Free.
     * Показывается строго один раз за запуск приложения и скипается при наличии обновлений.
     */
    fun showAppLaunchAd(activity: Activity, onAdClosed: () -> Unit = {}) {
        if (_isDeveloperBypassEnabled.value || isUpdating) {
            Logger.log("AdManager: Пропуск рекламы при запуске (bypass=${_isDeveloperBypassEnabled.value}, isUpdating=$isUpdating)")
            onAdClosed()
            return
        }

        try {
            val adRequest = com.google.android.gms.ads.AdRequest.Builder().build()
            com.google.android.gms.ads.interstitial.InterstitialAd.load(
                activity,
                TEST_INTERSTITIAL_ID,
                adRequest,
                object : com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback() {
                    override fun onAdLoaded(interstitialAd: com.google.android.gms.ads.interstitial.InterstitialAd) {
                        if (isUpdating) {
                            Logger.log("AdManager: Загрузка обновления началась -> отмена показа Interstitial")
                            onAdClosed()
                            return
                        }
                        if (activity.isFinishing || activity.isDestroyed) {
                            Logger.log("AdManager: Activity уже уничтожена -> отмена показа Interstitial")
                            onAdClosed()
                            return
                        }
                        Logger.log("AdManager: Реклама при запуске (Interstitial) успешно загружена, открываем")
                        interstitialAd.fullScreenContentCallback = object : com.google.android.gms.ads.FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                Logger.log("AdManager: Реклама при запуске закрыта пользователем")
                                onAdClosed()
                            }

                            override fun onAdFailedToShowFullScreenContent(adError: com.google.android.gms.ads.AdError) {
                                Logger.log("AdManager: Ошибка показа рекламы при запуске: ${adError.message}")
                                onAdClosed()
                            }
                        }
                        interstitialAd.show(activity)
                    }

                    override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                        Logger.log("AdManager: Не удалось загрузить рекламу при запуске (${error.message})")
                        onAdClosed()
                    }
                }
            )
        } catch (e: Throwable) {
            Logger.log("AdManager: Исключение рекламы при запуске: ${e.message}")
            onAdClosed()
        }
    }

    /**
     * Показ межстраничной рекламы после окончания 5 минут работы тачпада/аэромыши.
     */
    fun showAirMouseExpiredAd(activity: Activity, onAdClosed: () -> Unit = {}) {
        if (_isDeveloperBypassEnabled.value || isUpdating) {
            Logger.log("AdManager: Пропуск рекламы окончания 5 минут (bypass=${_isDeveloperBypassEnabled.value}, isUpdating=$isUpdating)")
            onAdClosed()
            return
        }

        try {
            val adRequest = com.google.android.gms.ads.AdRequest.Builder().build()
            com.google.android.gms.ads.interstitial.InterstitialAd.load(
                activity,
                TEST_INTERSTITIAL_ID,
                adRequest,
                object : com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback() {
                    override fun onAdLoaded(interstitialAd: com.google.android.gms.ads.interstitial.InterstitialAd) {
                        if (isUpdating) {
                            Logger.log("AdManager: Загрузка обновления началась -> отмена показа Interstitial")
                            onAdClosed()
                            return
                        }
                        Logger.log("AdManager: Межстраничная реклама (5 мин тачпада истекли) загружена, открываем")
                        interstitialAd.fullScreenContentCallback = object : com.google.android.gms.ads.FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                Logger.log("AdManager: Межстраничная реклама закрыта")
                                onAdClosed()
                            }

                            override fun onAdFailedToShowFullScreenContent(adError: com.google.android.gms.ads.AdError) {
                                Logger.log("AdManager: Ошибка показа межстраничной рекламы: ${adError.message}")
                                onAdClosed()
                            }
                        }
                        interstitialAd.show(activity)
                    }

                    override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                        Logger.log("AdManager: Ошибка загрузки межстраничной рекламы (${error.message}) -> сразу открываем диалог")
                        onAdClosed()
                    }
                }
            )
        } catch (e: Throwable) {
            Logger.log("AdManager: Исключение при показе рекламы окончания 5 минут: ${e.message}")
            onAdClosed()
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
