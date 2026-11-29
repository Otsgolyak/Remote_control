package com.remote.control.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.remote.control.ui.theme.AppTheme

enum class SubscriptionPlan(
    val id: String,
    val title: String,
    val price: String,
    val period: String,
    val badge: String? = null,
    val savings: String? = null,
    val isBestValue: Boolean = false
) {
    MONTHLY(
        id = "monthly",
        title = "1 месяц",
        price = "99 ₽",
        period = "/ месяц",
        badge = null,
        savings = "Без рекламы на 30 дней"
    ),
    ANNUAL(
        id = "annual",
        title = "1 год",
        price = "699 ₽",
        period = "/ год (58 ₽/мес)",
        badge = "ХИТ ПРОДАЖ",
        savings = "Экономия 40%",
        isBestValue = true
    ),
    LIFETIME(
        id = "lifetime",
        title = "Навсегда",
        price = "1 190 ₽",
        period = "разовая покупка",
        badge = "НАВСЕГДА",
        savings = "Один раз и навсегда",
        isBestValue = false
    )
}

@Composable
fun SubscriptionPaywallDialog(
    onDismiss: () -> Unit,
    onPlanActivated: (SubscriptionPlan) -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var selectedPlan by remember { mutableStateOf(SubscriptionPlan.ANNUAL) }

    val neonGradient = Brush.linearGradient(
        colors = listOf(colors.secondary, colors.primary)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, colors.cardBorder, RoundedCornerShape(24.dp)),
            color = colors.cardBackground,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Верхняя панель: закрыть и бейдж
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFB300).copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, Color(0xFFFFB300))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                                Text("PREMIUM", color = Color(0xFFFFB300), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = colors.textSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Заголовок
                    Text(
                        text = "Magic Wand Premium",
                        color = colors.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Максимальный контроль над телевизором без рекламы и ограничений",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Список преимуществ Premium
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FeatureRow(Icons.Default.Block, "Полное отключение рекламы", "Никаких баннеров и всплывающих видео")
                    FeatureRow(Icons.Default.Mouse, "Неограниченная Аэромышь", "Magic Remote без 5-минутных таймеров")
                    FeatureRow(Icons.Default.Keyboard, "Клавиатура и голосовой поиск", "Быстрый набор текста в фильмах и YouTube")
                    FeatureRow(Icons.Default.Apps, "Кастомные ярлыки и автоподключение", "Мгновенный запуск любимых ТВ приложений")
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 3. Выбор тарифа
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Выберите подходящий план:",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )

                    SubscriptionPlan.values().forEach { plan ->
                        val isSelected = selectedPlan == plan
                        val planBorder = if (isSelected) colors.primary else colors.cardBorder
                        val planBackground = if (isSelected) colors.primary.copy(alpha = 0.12f) else colors.background

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(if (isSelected) 2.dp else 1.dp, planBorder, RoundedCornerShape(16.dp))
                                .clickable { selectedPlan = plan },
                            colors = CardDefaults.cardColors(containerColor = planBackground),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedPlan = plan },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = colors.primary,
                                            unselectedColor = colors.textSecondary
                                        )
                                    )

                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = plan.title,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            if (plan.badge != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (plan.isBestValue) Color(0xFFFFB300) else colors.primary
                                                ) {
                                                    Text(
                                                        text = plan.badge,
                                                        color = Color.Black,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 9.sp,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (plan.savings != null) {
                                            Text(
                                                text = plan.savings,
                                                color = colors.textSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = plan.price,
                                        color = if (isSelected) colors.primary else colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = plan.period,
                                        color = colors.textSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 4. Кнопка действия (CTA) и тестовое предупреждение
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            Toast.makeText(
                                context,
                                "Тестовая покупка: план «${selectedPlan.title}» активирован!",
                                Toast.LENGTH_LONG
                            ).show()
                            onPlanActivated(selectedPlan)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = if (selectedPlan == SubscriptionPlan.LIFETIME) "Купить навсегда (${selectedPlan.price})" else "Оформить подписку (${selectedPlan.price})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Text(
                        text = "Тестовый режим интерфейса: реальное списание средств не производится",
                        color = colors.textSecondary.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                Toast.makeText(context, "Покупки успешно восстановлены (Premium активен)", Toast.LENGTH_SHORT).show()
                                onPlanActivated(SubscriptionPlan.ANNUAL)
                                onDismiss()
                            }
                        ) {
                            Text("Восстановить покупки", color = colors.primary, fontSize = 12.sp)
                        }

                        Text("•", color = colors.textSecondary, fontSize = 12.sp)

                        TextButton(onClick = onDismiss) {
                            Text("Позже", color = colors.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, subtitle: String) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
        }

        Column {
            Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(subtitle, color = colors.textSecondary, fontSize = 11.sp)
        }
    }
}
