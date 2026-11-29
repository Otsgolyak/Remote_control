package com.remote.control.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.remote.control.data.projector.DeviceClassifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.remote.control.BuildConfig
import com.remote.control.data.bluetooth.DiscoveredBluetoothDevice
import com.remote.control.data.update.UpdateRepository
import com.remote.control.data.update.UpdateRepositoryImpl
import com.remote.control.ui.AppShortcut
import com.remote.control.ui.HomeViewModel
import com.remote.control.ui.components.SubscriptionPaywallDialog
import com.remote.control.ui.theme.AppTheme
import com.remote.control.utils.Logger
import kotlinx.coroutines.launch
import remote.RemoteKeyCode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    availableUpdateVersion: String? = null,
    updateRepository: UpdateRepository? = null,
    onOpenUpdateDialog: () -> Unit = {},
    onNavigateToPairing: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val state by homeViewModel.uiState.collectAsState()
    val subscriptionTier by homeViewModel.subscriptionTier.collectAsState()
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    var selectedTab by remember { mutableIntStateOf(0) }
    var keyboardText by remember { mutableStateOf("") }

    var showRenameDialog by remember { mutableStateOf(false) }
    var newTvName by remember { mutableStateOf("") }

    var showAddShortcutDialog by remember { mutableStateOf(false) }
    var shortcutTitle by remember { mutableStateOf("") }
    var shortcutUrl by remember { mutableStateOf("") }
    var shortcutIcon by remember { mutableStateOf("star") }

    var showSourceDialog by remember { mutableStateOf(false) }

    val tabs = listOf(strings.tabDpad, strings.tabAirMouse, strings.tabKeyboard)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDevBypass by com.remote.control.ads.AdManager.isDeveloperBypassEnabled.collectAsState()
    val isPremium = subscriptionTier.contains("Premium", ignoreCase = true) || isDevBypass
    val airMouseSeconds by homeViewModel.airMouseSecondsRemaining.collectAsState()
    val showAdDialog by homeViewModel.showAirMouseAdDialog.collectAsState()
    val isMuted by homeViewModel.isMuted.collectAsState()
    var showPaywallDialog by remember { mutableStateOf(false) }

    val isUpdating = com.remote.control.ads.AdManager.isUpdating

    // Реклама после окончания 5 минут работы тачпада/аэромыши
    var hasShownExpiredAdForCurrentSession by remember { mutableStateOf(false) }
    LaunchedEffect(showAdDialog, isPremium, isUpdating) {
        if (showAdDialog && !isPremium && !hasShownExpiredAdForCurrentSession && !isUpdating) {
            hasShownExpiredAdForCurrentSession = true
            (context as? Activity)?.let { act ->
                com.remote.control.ads.AdManager.showAirMouseExpiredAd(act)
            }
        } else if (!showAdDialog) {
            hasShownExpiredAdForCurrentSession = false
        }
    }

    LaunchedEffect(selectedTab, isPremium, airMouseSeconds) {
        if (selectedTab == 1) {
            homeViewModel.onAirMouseTabOpened()
            if (!isPremium) {
                if (airMouseSeconds > 0) {
                    homeViewModel.startAirMouseTimer()
                } else {
                    homeViewModel.stopAirMouseTimer()
                }
            }
        } else {
            homeViewModel.stopAirMouseTimer()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            homeViewModel.toggleVoice()
        } else {
            Toast.makeText(context, strings.micPermissionRequired, Toast.LENGTH_SHORT).show()
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // После предоставления разрешений Bluetooth:
        // тихо запускаем автоподключение к ближайшему ТВ
        Logger.log("HomeScreen: получены разрешения Bluetooth, тихое автоподключение к ТВ")
        homeViewModel.autoConnectBluetoothMouse()
    }

    val sttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
        val spokenText = matches?.firstOrNull()
        if (!spokenText.isNullOrBlank()) {
            if (selectedTab == 2) {
                // На вкладке клавиатуры: не отправляем сразу на ТВ, а вписываем в поле ввода для проверки и редактирования
                keyboardText = if (keyboardText.isBlank()) spokenText else "$keyboardText $spokenText"
                Toast.makeText(context, strings.textAddedToInput, Toast.LENGTH_SHORT).show()
            } else {
                // Проверяем, является ли это голосовой командой управления (запуск приложения, медиа-контроль, громкость и т.д.)
                val handled = homeViewModel.handleVoiceCommand(spokenText, context)
                if (!handled) {
                    // Если не распознано как команда управления - отправляем как текст на ТВ
                    keyboardText = spokenText
                    homeViewModel.sendText(spokenText)
                    Toast.makeText(context, strings.textSentToTv.format(spokenText), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchPhoneSpeechToText() {
        try {
            val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, strings.speakForTvInput)
            }
            sttLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, strings.voiceUnavailable, Toast.LENGTH_SHORT).show()
        }
    }

    val neonGradient = Brush.linearGradient(
        colors = listOf(colors.secondary, colors.primary)
    )

    fun pressKey(keyCode: RemoteKeyCode) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        com.remote.control.utils.Logger.log("HomeScreen UI: Нажата кнопка ${keyCode.name}")
        homeViewModel.sendKey(keyCode)
    }

    fun iconForShortcut(iconName: String): ImageVector {
        return when (iconName) {
            "youtube" -> Icons.Default.PlayCircle
            "movie" -> Icons.Default.Movie
            "video" -> Icons.Default.LiveTv
            "web" -> Icons.Default.Language
            "settings" -> Icons.Default.Settings
            "apps" -> Icons.Default.Apps
            "music" -> Icons.Default.MusicNote
            else -> Icons.Default.Star
        }
    }

    fun colorForShortcut(iconName: String): Color {
        return when (iconName) {
            "youtube" -> Color(0xFFFF3B30)
            "movie" -> Color(0xFFE50914)
            "video" -> Color(0xFF00A8E1)
            "web" -> Color(0xFF34C759)
            "settings" -> colors.primary
            "apps" -> Color(0xFFFF9F0A)
            else -> colors.secondary
        }
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (!isPremium) {
                com.remote.control.ads.AdBannerView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                )
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.topBarBackground
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { pressKey(RemoteKeyCode.KEYCODE_POWER) }
                    ) {
                        Icon(
                            Icons.Default.PowerSettingsNew,
                            contentDescription = "Power",
                            tint = colors.error
                        )
                    }
                },
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.Start,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateToPairing() }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = state.selectedDeviceName,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.isProjectorMode || DeviceClassifier.isProjector(state.selectedDeviceName)) {
                                    Surface(
                                        color = Color(0xFFFF9800).copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Videocam,
                                                contentDescription = null,
                                                tint = Color(0xFFFF9800),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = strings.deviceProjector,
                                                color = Color(0xFFFF9800),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    contentDescription = strings.choosePlan,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (state.isConnected) colors.success else colors.error)
                                )
                                Text(
                                    text = if (state.isConnected) strings.statusConnected else strings.statusDisconnected,
                                    color = if (state.isConnected) colors.success else colors.error,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (state.selectedDeviceIp != null) {
                            IconButton(
                                onClick = {
                                    newTvName = state.selectedDeviceName
                                    showRenameDialog = true
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = strings.renameTvTitle,
                                    tint = colors.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Центральный бейдж: Free / Premium
                        val isBadgePremium = subscriptionTier.contains("Premium", ignoreCase = true)
                        val displayBadgeText = if (isBadgePremium) strings.premiumTier else strings.freeTier
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isBadgePremium) Color(0xFFFFB300).copy(alpha = 0.15f) else colors.cardBackground,
                            border = BorderStroke(1.dp, if (isBadgePremium) Color(0xFFFFB300) else colors.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showPaywallDialog = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isBadgePremium) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = strings.premiumTier,
                                        tint = Color(0xFFFFB300),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = displayBadgeText,
                                    color = if (isBadgePremium) Color(0xFFFFB300) else colors.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (availableUpdateVersion != null) {
                                onOpenUpdateDialog()
                            } else if (updateRepository != null) {
                                scope.launch {
                                    Toast.makeText(context, strings.checkingGithubUpdate, Toast.LENGTH_SHORT).show()
                                    val newVer = updateRepository.checkForNewVersion()
                                    if (newVer != null) {
                                        onOpenUpdateDialog()
                                    } else {
                                        Toast.makeText(context, strings.latestVersionOrError, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    ) {
                        BadgedBox(
                            badge = {
                                if (availableUpdateVersion != null) {
                                    Badge(containerColor = colors.primary)
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.CloudDownload,
                                contentDescription = strings.checkUpdateGithubBtn,
                                tint = if (availableUpdateVersion != null) colors.primary else colors.textPrimary
                            )
                        }
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = strings.settings, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Shortcuts Row with Icons and '+' Add Button
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                items(state.apps) { shortcut ->
                    ShortcutTile(
                        shortcut = shortcut,
                        icon = iconForShortcut(shortcut.iconName),
                        iconTint = colorForShortcut(shortcut.iconName),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            homeViewModel.launchShortcut(shortcut, context)
                        },
                        onDelete = if (shortcut.isCustom) {
                            { homeViewModel.removeCustomShortcut(shortcut.title) }
                        } else null
                    )
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .size(width = 84.dp, height = 72.dp)
                            .border(1.dp, colors.primary, RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                homeViewModel.loadAvailableTvApps(context)
                                showAddShortcutDialog = true
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.AddCircleOutline,
                                contentDescription = strings.add,
                                tint = colors.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                strings.add,
                                color = colors.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 2. Mode Switcher Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = colors.cardBackground,
                contentColor = colors.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
            ) {
                tabs.forEachIndexed { index, title ->
                    val isAirMouse = index == 1
                    val isAirMouseExpired = !isPremium && airMouseSeconds <= 0
                    val isKeyboard = index == 2
                    val isLocked = (!isPremium && isKeyboard) || (isAirMouse && isAirMouseExpired)
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isAirMouse && isAirMouseExpired) {
                                (context as? Activity)?.let { act ->
                                    com.remote.control.ads.AdManager.showAirMouseRewardedAd(act) {
                                        homeViewModel.addAirMouseMinutes(5)
                                        selectedTab = 1
                                    }
                                } ?: run {
                                    homeViewModel.addAirMouseMinutes(5)
                                    selectedTab = 1
                                }
                            } else if (!isPremium && isKeyboard) {
                                Toast.makeText(
                                    context,
                                    strings.keyboardPremiumOnly,
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                if (selectedTab == 1 && index != 1 && state.isGyroEnabled) {
                                    homeViewModel.setGyroEnabled(false)
                                }
                                selectedTab = index
                            }
                        },
                        text = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = if (isLocked && !isAirMouse) Modifier.alpha(0.6f) else Modifier
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = title,
                                        color = if (selectedTab == index) colors.primary else colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (isLocked && !isAirMouse) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = strings.premiumTier,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                                if (isAirMouse && !isPremium) {
                                    if (airMouseSeconds > 0) {
                                        val minutes = airMouseSeconds / 60
                                        val secs = airMouseSeconds % 60
                                        val timeStr = "%02d:%02d".format(minutes, secs)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (airMouseSeconds > 60) colors.primary.copy(alpha = 0.15f) else colors.error.copy(alpha = 0.15f),
                                            border = BorderStroke(0.5.dp, if (airMouseSeconds > 60) colors.primary else colors.error),
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .widthIn(min = 38.dp)
                                        ) {
                                            Text(
                                                text = timeStr,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (airMouseSeconds > 60) colors.primary else colors.error,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                maxLines = 1,
                                                softWrap = false,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.warning.copy(alpha = 0.15f),
                                            border = BorderStroke(0.5.dp, colors.warning),
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .widthIn(min = 38.dp)
                                        ) {
                                            Text(
                                                text = "+5 мин",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.warning,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                maxLines = 1,
                                                softWrap = false,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }

            // 3. Central Control Area (D-Pad / Air Mouse / Keyboard)
            when (selectedTab) {
                0 -> {
                    // Circular D-Pad
                    Box(
                        modifier = Modifier
                            .size(248.dp)
                            .border(2.dp, neonGradient, CircleShape)
                            .background(colors.dpadBackground, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = { pressKey(RemoteKeyCode.KEYCODE_DPAD_UP) },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp)
                                .size(56.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, "Up", tint = colors.dpadIcon, modifier = Modifier.size(40.dp))
                        }
                        IconButton(
                            onClick = { pressKey(RemoteKeyCode.KEYCODE_DPAD_DOWN) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .size(56.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, "Down", tint = colors.dpadIcon, modifier = Modifier.size(40.dp))
                        }
                        IconButton(
                            onClick = { pressKey(RemoteKeyCode.KEYCODE_DPAD_LEFT) },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 12.dp)
                                .size(56.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowLeft, "Left", tint = colors.dpadIcon, modifier = Modifier.size(40.dp))
                        }
                        IconButton(
                            onClick = { pressKey(RemoteKeyCode.KEYCODE_DPAD_RIGHT) },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 12.dp)
                                .size(56.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowRight, "Right", tint = colors.dpadIcon, modifier = Modifier.size(40.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(colors.dpadOk)
                                .border(1.5.dp, neonGradient, CircleShape)
                                .clickable { pressKey(RemoteKeyCode.KEYCODE_DPAD_CENTER) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.ok, color = colors.dpadIcon, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                    }
                }

                1 -> {
                    // Air Mouse Touchpad + Gyroscope + BT HID Mouse Cursor on TV
                    var isTouchingTouchpad by remember { mutableStateOf(false) }
                    var touchpadTouchPos by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Switch(
                                    checked = state.isGyroEnabled,
                                    onCheckedChange = { enabled ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        homeViewModel.setGyroEnabled(enabled)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.surface,
                                        checkedTrackColor = colors.primary,
                                        uncheckedThumbColor = colors.surface,
                                        uncheckedTrackColor = colors.divider
                                    )
                                )
                                Text(strings.gyroscope, color = colors.textPrimary, fontSize = 13.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (state.isLgMode) {
                                    Surface(
                                        color = Color(0xFFA50034).copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.AdsClick,
                                                contentDescription = null,
                                                tint = Color(0xFFE50914),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                strings.magicRemoteWifi,
                                                fontSize = 11.sp,
                                                color = Color(0xFFE50914),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                btPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.BLUETOOTH_CONNECT,
                                                        Manifest.permission.BLUETOOTH_ADVERTISE,
                                                        Manifest.permission.BLUETOOTH_SCAN
                                                    )
                                                )
                                            } else {
                                                homeViewModel.autoConnectBluetoothMouse()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (state.isBtMouseConnected) colors.success.copy(alpha = 0.2f) else colors.actionButton
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Mouse,
                                            contentDescription = null,
                                            tint = if (state.isBtMouseConnected) colors.success else colors.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            if (state.isBtMouseConnected) strings.btCursorOn else strings.btMouse,
                                            fontSize = 11.sp,
                                            color = if (state.isBtMouseConnected) colors.success else colors.actionButtonText
                                        )
                                    }
                                }
                            }
                        }

                        if (!state.isLgMode && !state.isBtMouseConnected) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = colors.surface.copy(alpha = 0.85f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        homeViewModel.makeBluetoothDiscoverable(context)
                                        Toast.makeText(context, strings.phoneDiscoverableToast, Toast.LENGTH_LONG).show()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.BluetoothSearching,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            strings.mouseCursorTv,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            strings.mouseCursorTvHint,
                                            fontSize = 10.sp,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = colors.primary.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.clickable {
                                            homeViewModel.makeBluetoothDiscoverable(context)
                                            Toast.makeText(context, strings.phoneDiscoverableToast, Toast.LENGTH_LONG).show()
                                        }
                                    ) {
                                        Text(
                                            strings.connect,
                                            color = colors.primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!isPremium && airMouseSeconds <= 0) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
                                border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(155.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = colors.warning,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        strings.airMouseExpiredTitle,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        strings.airMouseExpiredMessage,
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            (context as? Activity)?.let { act ->
                                                com.remote.control.ads.AdManager.showAirMouseRewardedAd(act) {
                                                    homeViewModel.addAirMouseMinutes(5)
                                                }
                                            } ?: run {
                                                homeViewModel.addAirMouseMinutes(5)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.watchAdBtn, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        } else {
                            var scrollAccumulator by remember { mutableStateOf(0f) }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(155.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.5.dp, neonGradient, RoundedCornerShape(18.dp))
                                    .background(colors.touchpadBackground)
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onTap = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                homeViewModel.onMouseClick(left = true)
                                            },
                                            onDoubleTap = {
                                                homeViewModel.resetCursorCenter()
                                            }
                                        )
                                    }
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                isTouchingTouchpad = true
                                                touchpadTouchPos = offset
                                            },
                                            onDragEnd = {
                                                isTouchingTouchpad = false
                                            },
                                            onDragCancel = {
                                                isTouchingTouchpad = false
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                touchpadTouchPos = change.position
                                                homeViewModel.updateCursor(dragAmount.x, dragAmount.y)
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 4.dp, start = 8.dp, end = 44.dp)
                                ) {
                                    Text(
                                        strings.touchpadHint,
                                        color = colors.textSecondary.copy(alpha = 0.7f),
                                        fontSize = 9.5.sp,
                                        maxLines = 1
                                    )
                                    if (state.btMouseStatus.isNotBlank()) {
                                        Text(
                                            state.btMouseStatus,
                                            color = colors.primary,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Visual Cursor: follows touch directly during drag, rests in center when idle
                                if (isTouchingTouchpad) {
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                androidx.compose.ui.unit.IntOffset(
                                                    (touchpadTouchPos.x - 9.dp.toPx()).toInt(),
                                                    (touchpadTouchPos.y - 9.dp.toPx()).toInt()
                                                )
                                            }
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(colors.touchpadCursor)
                                            .border(2.dp, colors.surface, CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(colors.touchpadCursor.copy(alpha = 0.6f))
                                            .border(1.5.dp, colors.surface.copy(alpha = 0.6f), CircleShape)
                                    )
                                }

                                // Right-Edge Scroll Strip for Web Browsers & Lists
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .width(38.dp)
                                        .background(colors.surface.copy(alpha = 0.35f))
                                        .pointerInput(Unit) {
                                            detectVerticalDragGestures(
                                                onDragStart = { scrollAccumulator = 0f },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    scrollAccumulator += dragAmount
                                                    if (scrollAccumulator <= -24f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        homeViewModel.onMouseScroll(1)
                                                        scrollAccumulator = 0f
                                                    } else if (scrollAccumulator >= 24f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        homeViewModel.onMouseScroll(-1)
                                                        scrollAccumulator = 0f
                                                    }
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp)
                                    ) {
                                        Text("▲", fontSize = 11.sp, color = colors.primary, fontWeight = FontWeight.Bold)
                                        Text("↕", fontSize = 13.sp, color = colors.textSecondary.copy(alpha = 0.6f))
                                        Text("▼", fontSize = 11.sp, color = colors.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    homeViewModel.onMouseClick(left = true)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.actionButton)
                            ) {
                                Text(strings.ok, color = colors.actionButtonText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    homeViewModel.onMouseScroll(1)
                                }
                            ) {
                                Text("▲")
                            }
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    homeViewModel.onMouseScroll(-1)
                                }
                            ) {
                                Text("▼")
                            }
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    homeViewModel.onMouseClick(left = true)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.actionButton)
                            ) {
                                Text(strings.ok, color = colors.actionButtonText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                2 -> {
                    // Keyboard Tab (Authentic RemoteImeBatchEdit + Key Fallback)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, neonGradient, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = keyboardText,
                                onValueChange = { keyboardText = it },
                                label = { Text(strings.keyboardInputLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { launchPhoneSpeechToText() }) {
                                            Icon(Icons.Default.Mic, contentDescription = strings.voiceInput, tint = colors.primary)
                                        }
                                        if (keyboardText.isNotEmpty()) {
                                            IconButton(onClick = { keyboardText = "" }) {
                                                Icon(Icons.Default.Clear, contentDescription = strings.clear)
                                            }
                                        }
                                    }
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        homeViewModel.sendText(keyboardText)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondary),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Text(strings.pasteToTv, color = Color.White, fontSize = 12.sp, maxLines = 1, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        homeViewModel.sendTextAsKeys(keyboardText)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(strings.byLetter, fontSize = 12.sp, maxLines = 1, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { pressKey(RemoteKeyCode.KEYCODE_DEL) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Backspace, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Text(strings.eraseWord, fontSize = 12.sp, maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { pressKey(RemoteKeyCode.KEYCODE_SPACE) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Text(strings.spaceBtn, fontSize = 12.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = { pressKey(RemoteKeyCode.KEYCODE_ENTER) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Text("Enter ↵", color = if (colors.isDark) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Navigation & Voice Row (Назад, Голос, Домой)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Явная кнопка "Назад" с понятной подписью (долгое нажатие = ПКМ / контекстное меню)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.actionButton,
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { pressKey(RemoteKeyCode.KEYCODE_BACK) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    homeViewModel.onMouseClick(left = false)
                                    Toast.makeText(context, strings.rightClickMenu, Toast.LENGTH_SHORT).show()
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = strings.back, tint = colors.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.back, color = colors.actionButtonText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, neonGradient, CircleShape)
                            .background(if (state.isVoiceActive) colors.error.copy(alpha = 0.25f) else colors.actionButton)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                launchPhoneSpeechToText()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (state.isVoiceActive) Icons.Default.MicNone else Icons.Default.Mic,
                            contentDescription = strings.voiceInput,
                            tint = if (state.isVoiceActive) colors.error else colors.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    // Кнопка "Домой"
                    FilledTonalButton(
                        onClick = { pressKey(RemoteKeyCode.KEYCODE_HOME) },
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = colors.actionButton),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(44.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = strings.home, tint = colors.secondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.home, color = colors.actionButtonText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
                if (state.isVoiceActive) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        strings.speakIntoMicHint,
                        color = colors.secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 5. Bottom Volume, Source & Exit Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Кнопка выбора источника сигнала (HDMI 1/2/3/TV) с открытием меню слева
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        com.remote.control.utils.Logger.log("HomeScreen UI: Нажата кнопка Источник/HDMI -> открытие диалога выбора")
                        showSourceDialog = true
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = colors.actionButton)
                ) {
                    Icon(Icons.Default.Input, contentDescription = strings.selectSourceTitle, tint = colors.secondary)
                }

                // Отцентрированный блок управления громкостью
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { pressKey(RemoteKeyCode.KEYCODE_VOLUME_DOWN) },
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = colors.actionButton),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("VOL -", color = colors.actionButtonText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        homeViewModel.toggleMute()
                    }) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = strings.mute,
                            tint = if (isMuted) colors.error else colors.textPrimary
                        )
                    }
                    FilledTonalButton(
                        onClick = { pressKey(RemoteKeyCode.KEYCODE_VOLUME_UP) },
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = colors.actionButton),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("VOL +", color = colors.actionButtonText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                // Кнопка выхода из приложения справа
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        (context as? Activity)?.finishAffinity()
                    }
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = strings.close, tint = colors.error)
                }
            }
        }
    }

    // Rename TV Dialog
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.renameTvTitle, color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newTvName,
                    onValueChange = { newTvName = it },
                    label = { Text(strings.newTvNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        state.selectedDeviceIp?.let { ip ->
                            homeViewModel.renameDevice(ip, newTvName)
                        }
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text(strings.save, color = if (colors.isDark) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }



    // Add Custom App Shortcut Dialog (выбор из списка установленных/доступных приложений)
    if (showAddShortcutDialog) {
        var searchQuery by remember { mutableStateOf("") }
        var selectedCandidate by remember { mutableStateOf<com.remote.control.data.apps.TvAppCandidate?>(null) }
        var showManualInput by remember { mutableStateOf(false) }

        val availableApps = state.availableTvApps
        val filteredApps = remember(availableApps, searchQuery) {
            if (searchQuery.isBlank()) availableApps
            else availableApps.filter { it.title.contains(searchQuery, ignoreCase = true) }
        }

        AlertDialog(
            onDismissRequest = {
                showAddShortcutDialog = false
                selectedCandidate = null
                showManualInput = false
            },
            containerColor = colors.cardBackground,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.addToQuickLaunch,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    IconButton(onClick = { showManualInput = !showManualInput }) {
                        Icon(
                            if (showManualInput) Icons.Default.List else Icons.Default.Edit,
                            contentDescription = strings.inputMode,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showManualInput) {
                        Text(
                            strings.manualInputPrompt,
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = shortcutTitle,
                            onValueChange = { shortcutTitle = it },
                            label = { Text(strings.shortcutNamePrompt) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = shortcutUrl,
                            onValueChange = { shortcutUrl = it },
                            label = { Text(strings.shortcutUrlPrompt) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(strings.searchAppPrompt) },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = colors.textSecondary) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (state.isLoadingApps) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = colors.primary, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(strings.queryingTvApps, color = colors.textSecondary, fontSize = 12.sp)
                                }
                            }
                        } else if (filteredApps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (searchQuery.isBlank()) strings.allAppsAdded else strings.appNotFound,
                                    color = colors.textSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredApps) { candidate ->
                                    val isSelected = selectedCandidate?.packageNameOrAppId == candidate.packageNameOrAppId
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) colors.primary.copy(alpha = 0.2f) else colors.surface
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                1.5.dp,
                                                if (isSelected) colors.primary else Color.Transparent,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                selectedCandidate = candidate
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = iconForShortcut(candidate.iconName),
                                                    contentDescription = null,
                                                    tint = colorForShortcut(candidate.iconName),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Column {
                                                    Text(
                                                        candidate.title,
                                                        color = colors.textPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp
                                                    )
                                                    if (candidate.isInstalledOnTv) {
                                                        Text(
                                                            strings.installedOnTv,
                                                            color = colors.success,
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = colors.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (showManualInput) {
                            if (shortcutTitle.isNotBlank() && shortcutUrl.isNotBlank()) {
                                homeViewModel.addCustomShortcut(shortcutTitle, shortcutUrl, "tv")
                                showAddShortcutDialog = false
                                shortcutTitle = ""
                                shortcutUrl = ""
                                showManualInput = false
                            }
                        } else {
                            val chosen = selectedCandidate
                            if (chosen != null) {
                                val link = chosen.deepLink.ifBlank { chosen.packageNameOrAppId }
                                homeViewModel.addCustomShortcut(chosen.title, link, chosen.iconName)
                                showAddShortcutDialog = false
                                selectedCandidate = null
                            }
                        }
                    },
                    enabled = (showManualInput && shortcutTitle.isNotBlank() && shortcutUrl.isNotBlank()) ||
                        (!showManualInput && selectedCandidate != null),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.success)
                ) {
                    Text(strings.add, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddShortcutDialog = false
                    selectedCandidate = null
                    showManualInput = false
                }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    // Source / HDMI Selection Dialog
    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            containerColor = colors.cardBackground,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Input, contentDescription = null, tint = colors.secondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.selectSourceTitle, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        strings.selectSourcePrompt,
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )

                    // Кнопка HDMI 1
                    Button(
                        onClick = {
                            pressKey(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_1)
                            showSourceDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.actionButton)
                    ) {
                        Text("HDMI 1", color = colors.actionButtonText, fontWeight = FontWeight.Bold)
                    }

                    // Кнопка HDMI 2
                    Button(
                        onClick = {
                            pressKey(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_2)
                            showSourceDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.actionButton)
                    ) {
                        Text("HDMI 2", color = colors.actionButtonText, fontWeight = FontWeight.Bold)
                    }

                    // Кнопка HDMI 3
                    Button(
                        onClick = {
                            pressKey(RemoteKeyCode.KEYCODE_TV_INPUT_HDMI_3)
                            showSourceDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.actionButton)
                    ) {
                        Text("HDMI 3", color = colors.actionButtonText, fontWeight = FontWeight.Bold)
                    }

                    // Кнопка общего вызова меню входов (TV_INPUT)
                    OutlinedButton(
                        onClick = {
                            pressKey(RemoteKeyCode.KEYCODE_TV_INPUT)
                            showSourceDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.hdmiMenu, color = colors.primary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSourceDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    // Диалог сопряжения Bluetooth для мыши/курсора
    state.btPairingPromptDevice?.let { devName ->
        AlertDialog(
            onDismissRequest = { homeViewModel.dismissBtPairingPrompt() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.BluetoothSearching, contentDescription = null, tint = colors.primary)
                    Text(strings.btPairingTitle, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        strings.btPairingPrompt.format(devName),
                        color = colors.textPrimary,
                        fontSize = 14.sp
                    )
                    Text(
                        strings.btPairingInstructions,
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        homeViewModel.makeBluetoothDiscoverable(context)
                        homeViewModel.dismissBtPairingPrompt()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text(strings.makePhoneDiscoverable, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { homeViewModel.dismissBtPairingPrompt() }) {
                    Text(strings.gotIt, color = colors.textSecondary)
                }
            }
        )
    }

    if (showAdDialog && !isPremium) {
        AlertDialog(
            onDismissRequest = {
                homeViewModel.dismissAirMouseAdDialog()
                selectedTab = 0
            },
            containerColor = colors.cardBackground,
            title = {
                Text(strings.airMouseExpiredTitle, color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        strings.airMouseExpiredMessage,
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        (context as? Activity)?.let { act ->
                            com.remote.control.ads.AdManager.showAirMouseRewardedAd(act) {
                                homeViewModel.addAirMouseMinutes(5)
                                selectedTab = 1
                            }
                        } ?: run {
                            homeViewModel.addAirMouseMinutes(5)
                            selectedTab = 1
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text(strings.watchAdBtn, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        homeViewModel.dismissAirMouseAdDialog()
                        selectedTab = 0
                        showPaywallDialog = true
                    }) {
                        Text(strings.upgradeToPremiumBtn, color = colors.primary, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = {
                        homeViewModel.dismissAirMouseAdDialog()
                        selectedTab = 0
                        onNavigateToSettings()
                    }) {
                        Text(strings.promoCodeTitle, color = colors.textSecondary)
                    }
                }
            }
        )
    }

    if (showPaywallDialog) {
        SubscriptionPaywallDialog(
            onDismiss = { showPaywallDialog = false },
            onPlanActivated = { plan ->
                homeViewModel.setSubscriptionPlan("Premium (${plan.title})")
            }
        )
    }
}

@Composable
private fun ShortcutTile(
    shortcut: AppShortcut,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .size(width = 88.dp, height = 72.dp)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (onDelete != null) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = strings.deleteShortcut,
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(14.dp)
                        .clickable { onDelete() }
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = shortcut.title,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                val displayTitle = when (shortcut.title) {
                    "Браузер", "Browser" -> strings.shortcutBrowser
                    "YouTube" -> strings.shortcutYouTube
                    "Netflix" -> strings.shortcutNetflix
                    "Prime Video" -> strings.shortcutPrimeVideo
                    else -> shortcut.title
                }
                Text(
                    text = displayTitle,
                    color = colors.textPrimary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
