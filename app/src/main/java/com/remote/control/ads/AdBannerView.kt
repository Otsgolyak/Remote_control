package com.remote.control.ads

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.remote.control.ui.theme.AppTheme
import com.remote.control.utils.Logger

/**
 * Нижний адаптивный рекламный баннер.
 * Загружает реальный Google AdMob тест-баннер либо отображает аккуратный fallback макет,
 * если устройство офлайн или библиотека AdMob не вернула рекламу.
 */
@Composable
fun AdBannerView(
    modifier: Modifier = Modifier,
    adUnitId: String = AdManager.TEST_BANNER_ID
) {
    val colors = AppTheme.colors
    var adLoadFailed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .wrapContentHeight()
            .background(colors.cardBackground.copy(alpha = 0.95f))
            .border(0.5.dp, colors.cardBorder),
        contentAlignment = Alignment.Center
    ) {
        if (!adLoadFailed) {
            AndroidView(
                modifier = Modifier.wrapContentSize(),
                factory = { context ->
                    try {
                        val adView = com.google.android.gms.ads.AdView(context).apply {
                            setAdSize(com.google.android.gms.ads.AdSize.BANNER)
                            this.adUnitId = adUnitId
                            adListener = object : com.google.android.gms.ads.AdListener() {
                                override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                                    Logger.log("AdBannerView: баннер не загрузился (${error.message}) -> fallback")
                                    adLoadFailed = true
                                }
                            }
                            loadAd(com.google.android.gms.ads.AdRequest.Builder().build())
                        }
                        adView
                    } catch (e: Throwable) {
                        Logger.log("AdBannerView: ошибка создания AdView: ${e.message}")
                        adLoadFailed = true
                        android.view.View(context)
                    }
                }
            )
        }

        // Если нет интернета или тест AdMob не ответил — отображаем стильный fallback без сбоев
        if (adLoadFailed) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFFB300))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text("Ad", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Magic Wand: Тестовый рекламный баннер",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Ad Info",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
