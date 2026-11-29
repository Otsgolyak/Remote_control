package com.remote.control

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import java.io.File
import java.util.Date
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.remote.control.ui.theme.AppDarkColorScheme
import com.remote.control.ui.theme.AppLightColorScheme
import com.remote.control.ui.theme.DarkAppColors
import com.remote.control.ui.theme.LightAppColors
import com.remote.control.ui.theme.LocalAppColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.remote.control.data.ConnectionManagerImpl
import com.remote.control.data.bluetooth.AirMouseController
import com.remote.control.data.device.DeviceRepository
import com.remote.control.data.lg.LgScanner
import com.remote.control.data.lg.LgWebOsConnectionManager
import com.remote.control.data.projector.ProjectorConnectionManager
import com.remote.control.data.projector.ProjectorScanner
import com.remote.control.data.samsung.SamsungConnectionManager
import com.remote.control.data.samsung.SamsungScanner
import com.remote.control.data.update.UpdateRepositoryImpl
import com.remote.control.data.wifi.NsdScanner
import com.remote.control.data.wifi.PairingRepositoryImpl
import com.remote.control.ui.HomeViewModel
import com.remote.control.ui.HomeViewModelFactory
import com.remote.control.ui.screens.HomeScreen
import com.remote.control.ui.screens.PairingScreen
import com.remote.control.ui.screens.SettingsScreen
import com.remote.control.utils.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var homeViewModelRef: HomeViewModel? = null

    fun setHomeViewModel(vm: HomeViewModel) {
        homeViewModelRef = vm
    }

    override fun onResume() {
        super.onResume()
        homeViewModelRef?.ensureConnected()
        checkPendingInstallAfterPermission()
    }

    private fun checkPendingInstallAfterPermission() {
        try {
            val updateRepo = UpdateRepositoryImpl(applicationContext)
            if (UpdateRepositoryImpl.isWaitingForInstallPermission && updateRepo.canInstall()) {
                val apk = updateRepo.getDownloadedApkFile()
                if (apk != null) {
                    Logger.log("MainActivity.onResume: получено разрешение REQUEST_INSTALL_PACKAGES, автозапуск установки ${apk.name}")
                    UpdateRepositoryImpl.isWaitingForInstallPermission = false
                    updateRepo.installUpdate(this, apk)
                }
            }
        } catch (e: Throwable) {
            Logger.log("Ошибка автоустановки в onResume: ${e.message}")
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        Logger.log(
            "Разрешения при старте: RECORD_AUDIO=${grants[Manifest.permission.RECORD_AUDIO] == true}, " +
                "BLUETOOTH_CONNECT=${grants[Manifest.permission.BLUETOOTH_CONNECT] == true}, " +
                "BLUETOOTH_SCAN=${grants[Manifest.permission.BLUETOOTH_SCAN] == true}"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            Logger.init(applicationContext)
            Logger.log("MainActivity.onCreate: запуск v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        } catch (_: Throwable) {}

        // Если при прошлом запуске был сбой, отправляем отчет разработчику в фоне
        val crashFile = File(applicationContext.filesDir, "crash.txt")
        if (crashFile.exists() && crashFile.length() > 0) {
            val oldCrash = try { crashFile.readText() } catch (_: Throwable) { null }
            if (!oldCrash.isNullOrBlank()) {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        com.remote.control.data.report.BugReportSender.sendReport("Автоматический отчет о сбое:\n\n```\n$oldCrash\n```")
                    } catch (_: Throwable) {}
                    try { crashFile.delete() } catch (_: Throwable) {}
                }
            }
        }

        // Логируем необработанные исключения и передаем стандартному обработчику
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val stack = throwable.stackTraceToString()
            try {
                Logger.log("FATAL CRASH on thread ${thread.name}: $stack")
                val f = File(applicationContext.filesDir, "crash.txt")
                f.writeText("Crash on ${Date()}:\nThread: ${thread.name}\n${throwable.message}\n\n$stack")
            } catch (_: Throwable) {}
            defaultHandler?.uncaughtException(thread, throwable)
        }

        // Асинхронная очистка старых APK в фоне
        CoroutineScope(Dispatchers.IO).launch {
            try {
                UpdateRepositoryImpl(applicationContext).cleanupOldApks(applicationContext)
            } catch (e: Throwable) {
                Logger.log("Ошибка очистки APK: ${e.message}")
            }
        }

        // AdManager.init вызывается безопасно на главном потоке (требование Google Mobile Ads SDK),
        // чтобы избежать взаимной блокировки (ANR) с системным WebView на MIUI/HyperOS
        try {
            com.remote.control.ads.AdManager.init(applicationContext)
        } catch (e: Throwable) {
            Logger.log("Ошибка инициализации AdManager: ${e.message}")
        }

        try {
            requestPermissionsOnce()
        } catch (e: Throwable) {
            Logger.log("Ошибка запроса разрешений: ${e.message}")
        }

        setContent {
            AppRoot()
        }
    }

    /**
     * Запрашивает критичные разрешения ровно один раз при запуске приложения.
     * Система Android запоминает выбор, поэтому при последующих запусках
     * диалог не появляется повторно.
     */
    private fun requestPermissionsOnce() {
        val permissions = mutableListOf<String>()
        permissions.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        } else {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val repository = remember { DeviceRepository(context) }
    val pairingRepository = remember { PairingRepositoryImpl() }
    val connectionManager = remember { ConnectionManagerImpl(pairingRepository) }
    val nsdScanner = remember { NsdScanner(context) }
    val airMouseController = remember { AirMouseController(context) }
    val samsungConnectionManager = remember { SamsungConnectionManager(context) }
    val samsungScanner = remember { SamsungScanner(context) }
    val lgWebOsConnectionManager = remember { LgWebOsConnectionManager(context) }
    val lgScanner = remember { LgScanner(context) }
    val projectorConnectionManager = remember { ProjectorConnectionManager(context) }
    val projectorScanner = remember { ProjectorScanner(context) }
    val viewModelFactory = remember {
        HomeViewModelFactory(
            context.applicationContext,
            repository,
            connectionManager,
            pairingRepository,
            nsdScanner,
            airMouseController,
            samsungConnectionManager,
            samsungScanner,
            lgWebOsConnectionManager,
            lgScanner,
            projectorConnectionManager,
            projectorScanner
        )
    }
    val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
    (context as? MainActivity)?.setHomeViewModel(homeViewModel)
    val isDarkTheme by homeViewModel.isDarkTheme.collectAsState()
    val appLanguageCode by homeViewModel.appLanguage.collectAsState()

    val subscriptionTier by homeViewModel.subscriptionTier.collectAsState()
    val isDevBypass by com.remote.control.ads.AdManager.isDeveloperBypassEnabled.collectAsState()
    val isPremium = subscriptionTier.contains("Premium", ignoreCase = true) || isDevBypass

    val updateRepository = remember { UpdateRepositoryImpl(context) }
    val downloadProgress by updateRepository.downloadProgress.collectAsState()
    var availableUpdateVersion by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    val isUpdating = downloadProgress.isDownloading || showUpdateDialog
    com.remote.control.ads.AdManager.isUpdating = isUpdating

    LaunchedEffect(Unit) {
        val newVer = updateRepository.checkForNewVersion()
        if (newVer != null) {
            availableUpdateVersion = newVer
            showUpdateDialog = true
        }
    }

    // Стартовая реклама при входе в приложение (для пользователей Free) - строго один раз за запуск приложения
    // Небольшая задержка гарантирует, что Compose успеет отрисовать первый кадр без черного экрана и ANR
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1200)
        if (!isPremium && !com.remote.control.ads.AdManager.hasShownAppLaunchAd && !com.remote.control.ads.AdManager.isUpdating) {
            com.remote.control.ads.AdManager.hasShownAppLaunchAd = true
            (context as? Activity)?.let { act ->
                com.remote.control.ads.AdManager.showAppLaunchAd(act)
            }
        }
    }

    val colorScheme = if (isDarkTheme) AppDarkColorScheme else AppLightColorScheme
    val appColors = if (isDarkTheme) DarkAppColors else LightAppColors
    val appStrings = remember(appLanguageCode) {
        com.remote.control.i18n.LocaleManager.getStrings(appLanguageCode)
    }

    CompositionLocalProvider(
        LocalAppColors provides appColors,
        com.remote.control.i18n.LocalAppStrings provides appStrings
    ) {
        MaterialTheme(colorScheme = colorScheme) {
            Surface(
                color = appColors.background
            ) {
                AppNavigation(
                    homeViewModel = homeViewModel,
                    updateRepository = updateRepository,
                    availableUpdateVersion = availableUpdateVersion,
                    onOpenUpdateDialog = { showUpdateDialog = true }
                )

                com.remote.control.ui.components.AppUpdateDialog(
                    showDialog = showUpdateDialog,
                    availableVersion = availableUpdateVersion,
                    downloadProgress = downloadProgress,
                    updateRepository = updateRepository,
                    coroutineScope = coroutineScope,
                    context = context,
                    onDismiss = { showUpdateDialog = false }
                )
            }
        }
    }
}

@Composable
fun AppNavigation(
    homeViewModel: HomeViewModel,
    updateRepository: com.remote.control.data.update.UpdateRepository,
    availableUpdateVersion: String?,
    onOpenUpdateDialog: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "pairing") {
        composable("pairing") {
            PairingScreen(
                homeViewModel = homeViewModel,
                availableUpdateVersion = availableUpdateVersion,
                updateRepository = updateRepository,
                onOpenUpdateDialog = onOpenUpdateDialog,
                onNavigateToHome = {
                    navController.navigate("home") {
                        popUpTo("pairing") { inclusive = false }
                    }
                },
                onNavigateToSettings = {
                    navController.navigate("settings")
                }
            )
        }
        composable("home") {
            HomeScreen(
                homeViewModel = homeViewModel,
                availableUpdateVersion = availableUpdateVersion,
                updateRepository = updateRepository,
                onOpenUpdateDialog = onOpenUpdateDialog,
                onNavigateToPairing = {
                    navController.navigate("pairing")
                },
                onNavigateToSettings = {
                    navController.navigate("settings")
                }
            )
        }
        composable("settings") {
            SettingsScreen(
                homeViewModel = homeViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
