package com.remote.control

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Date
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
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

class MainActivity : ComponentActivity() {

    private var homeViewModelRef: HomeViewModel? = null

    fun setHomeViewModel(vm: HomeViewModel) {
        homeViewModelRef = vm
    }

    override fun onResume() {
        super.onResume()
        homeViewModelRef?.ensureConnected()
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

        // 1. Проверяем наличие отчета о предыдущем падении
        val crashFile = File(applicationContext.filesDir, "crash.txt")
        if (crashFile.exists() && crashFile.length() > 0) {
            val oldCrash = try { crashFile.readText() } catch (_: Throwable) { null }
            if (!oldCrash.isNullOrBlank()) {
                showFallbackCrashUi(oldCrash)
                return
            }
        }

        // 2. Ловим любые необработанные исключения и сразу выводим диагностический экран
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val stack = throwable.stackTraceToString()
            try {
                Logger.log("FATAL CRASH on thread ${thread.name}: $stack")
                val f = File(applicationContext.filesDir, "crash.txt")
                f.writeText("Crash on ${Date()}:\nThread: ${thread.name}\n${throwable.message}\n\n$stack")
            } catch (_: Throwable) {}

            try {
                runOnUiThread {
                    showFallbackCrashUi("💥 СБОЙ (${thread.name}):\n\n${throwable.message}\n\n$stack")
                }
            } catch (_: Throwable) {}
        }

        try {
            Logger.init(applicationContext)
        } catch (_: Throwable) {}

        try {
            com.remote.control.ads.AdManager.init(applicationContext)
        } catch (e: Throwable) {
            Logger.log("Ошибка инициализации AdManager: ${e.message}")
        }

        try {
            UpdateRepositoryImpl(applicationContext).cleanupOldApks(applicationContext)
        } catch (e: Throwable) {
            Logger.log("Ошибка очистки APK: ${e.message}")
        }

        try {
            requestPermissionsOnce()
        } catch (e: Throwable) {
            Logger.log("Ошибка запроса разрешений: ${e.message}")
        }

        try {
            setContent {
                AppRoot()
            }
        } catch (e: Throwable) {
            val msg = "💥 Ошибка при создании UI (Compose):\n\n${e.message}\n\n${e.stackTraceToString()}"
            try { crashFile.writeText(msg) } catch (_: Throwable) {}
            showFallbackCrashUi(msg)
        }
    }

    /**
     * Показывает надежный нативный экран ошибки без Compose.
     * Позволяет скопировать лог ошибки в буфер обмена или сбросить настройки.
     */
    private fun showFallbackCrashUi(errorText: String) {
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(android.graphics.Color.parseColor("#121216"))
            setPadding(40, 60, 40, 60)
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "⚠️ Ошибка запуска Magic Wand"
            textSize = 20f
            setTextColor(android.graphics.Color.parseColor("#FF5252"))
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, 30)
        }
        layout.addView(title)

        val copyBtn = Button(this).apply {
            text = "📋 Скопировать ошибку"
            setBackgroundColor(android.graphics.Color.parseColor("#00E5FF"))
            setTextColor(android.graphics.Color.BLACK)
            setOnClickListener {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Crash Log", errorText)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this@MainActivity, "Скопировано в буфер обмена!", Toast.LENGTH_SHORT).show()
            }
        }
        layout.addView(copyBtn)

        val restartBtn = Button(this).apply {
            text = "🔄 Очистить кэш и перезапустить"
            setBackgroundColor(android.graphics.Color.parseColor("#282838"))
            setTextColor(android.graphics.Color.WHITE)
            setOnClickListener {
                try { File(filesDir, "crash.txt").delete() } catch (_: Throwable) {}
                try {
                    val sharedPrefsDir = File(applicationInfo.dataDir, "shared_prefs")
                    if (sharedPrefsDir.exists()) sharedPrefsDir.deleteRecursively()
                } catch (_: Throwable) {}
                try {
                    val dataStoreDir = File(filesDir, "datastore")
                    if (dataStoreDir.exists()) dataStoreDir.deleteRecursively()
                } catch (_: Throwable) {}
                val intent = packageManager.getLaunchIntentForPackage(packageName)
                intent?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                finish()
                Runtime.getRuntime().exit(0)
            }
        }
        layout.addView(restartBtn)

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 30
            )
        }
        layout.addView(spacer)

        val text = TextView(this).apply {
            this.text = errorText
            textSize = 12f
            setTextColor(android.graphics.Color.parseColor("#E0E0E0"))
            setTextIsSelectable(true)
            typeface = Typeface.MONOSPACE
        }
        layout.addView(text)

        scrollView.addView(layout)
        setContentView(scrollView)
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
            lgScanner
        )
    }
    val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
    (context as? MainActivity)?.setHomeViewModel(homeViewModel)
    val isDarkTheme by homeViewModel.isDarkTheme.collectAsState()
    val appLanguageCode by homeViewModel.appLanguage.collectAsState()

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
                AppNavigation(homeViewModel = homeViewModel)
            }
        }
    }
}

@Composable
fun AppNavigation(homeViewModel: HomeViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "pairing") {
        composable("pairing") {
            PairingScreen(
                homeViewModel = homeViewModel,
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
