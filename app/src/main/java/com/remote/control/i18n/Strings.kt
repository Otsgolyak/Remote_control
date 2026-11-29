package com.remote.control.i18n

import androidx.compose.runtime.staticCompositionLocalOf

interface AppStrings {
    // Top Bar & Global
    val appTitle: String
    val tvTitle: String
    val statusConnected: String
    val statusConnecting: String
    val statusDisconnected: String
    val freeTier: String
    val premiumTier: String
    val settings: String
    val back: String
    val voice: String
    val home: String
    val cancel: String
    val save: String
    val delete: String
    val ok: String
    val close: String
    val apply: String

    // Shortcuts
    val add: String
    val addShortcut: String
    val shortcutBrowser: String
    val shortcutYouTube: String
    val shortcutNetflix: String
    val shortcutPrimeVideo: String

    // Tabs
    val tabDpad: String
    val tabAirMouse: String
    val tabKeyboard: String
    val premiumBadge: String

    // D-Pad
    val volume: String
    val channel: String
    val mute: String
    val power: String

    // Air Mouse & Touchpad
    val gyroscope: String
    val btMouse: String
    val btCursorOn: String
    val magicRemoteWifi: String
    val mouseCursorTv: String
    val mouseCursorTvHint: String
    val connect: String
    val touchpadHint: String
    val touchpadNeedsPairing: String
    val btDiscoverableToast: String

    // Keyboard
    val keyboardInputHint: String
    val voiceInput: String
    val sendToTv: String
    val clear: String

    // Air Mouse Expired Dialog
    val airMouseExpiredTitle: String
    val airMouseExpiredMessage: String
    val watchAdBtn: String
    val upgradeToPremiumBtn: String

    // Settings Screen
    val settingsTitle: String
    val languageSection: String
    val languageSubtitle: String
    val systemLanguage: String
    val russian: String
    val english: String
    val appearanceSection: String
    val darkTheme: String
    val darkThemeDesc: String
    val adsSection: String
    val adsSubtitle: String
    val devBypassTitle: String
    val devBypassDesc: String
    val airMouseRemaining: String
    val minUnit: String
    val secUnit: String
    val add5Min: String
    val resetToZero: String
    val testAdsTitle: String
    val testAdLaunch: String
    val testAdExpired: String
    val airMouseSensitivity: String
    val tvToolsSection: String
    val clearCacheTitle: String
    val clearCacheDesc: String
    val clearCacheRunning: String
    val adBlockTitle: String
    val adBlockDesc: String
    val connectionSection: String
    val tvIpAddress: String
    val adbPort: String
    val changeTvOrScan: String
    val aboutSection: String
    val versionTitle: String
    val checkUpdates: String
    val premiumRequiredHint: String

    // Subscription & Paywall
    val paywallTitle: String
    val paywallSubtitle: String
    val featureAirMouse: String
    val featureAirMouseDesc: String
    val featureNoAds: String
    val featureNoAdsDesc: String
    val featureKeyboard: String
    val featureKeyboardDesc: String
    val featureAdBlock: String
    val featureAdBlockDesc: String
    val choosePlan: String
    val plan1Month: String
    val plan1Year: String
    val planLifetime: String
    val badgeBestseller: String
    val badgeLifetime: String
    val savings40: String
    val oneTimePurchase: String
    val perMonth: String
    val perYear: String
    val activatePlanTest: String
    val promoCodeTitle: String
    val promoCodeHint: String
    val planActivatedToast: String

    // Pairing Screen
    val pairingTitle: String
    val scanningForTv: String
    val savedTvs: String
    val discoveredTvs: String
    val noDevicesFound: String
    val activeTv: String
    val tapToConnect: String
    val connectManualIp: String
    val enterTvIpHint: String
    val connectionError: String

    // Rename TV Dialog
    val renameTvTitle: String
    val newTvNameLabel: String

    // Shortcuts Dialog
    val addToQuickLaunch: String
    val inputMode: String
    val manualInputPrompt: String
    val shortcutNamePrompt: String
    val shortcutUrlPrompt: String
    val searchAppPrompt: String
    val queryingTvApps: String
    val allAppsAdded: String
    val appNotFound: String
    val installedOnTv: String
    val deleteShortcut: String

    // Source Selection Dialog
    val selectSourceTitle: String
    val selectSourcePrompt: String
    val sourceMenuAll: String

    // Bluetooth Mouse Dialog & Messages
    val btPairingTitle: String
    val btPairingPrompt: String
    val btPairingInstructions: String
    val makePhoneDiscoverable: String
    val gotIt: String
    val rightClickMenu: String

    // Voice & Keyboard Details
    val micPermissionRequired: String
    val textAddedToInput: String
    val textSentToTv: String
    val speakForTvInput: String
    val voiceUnavailable: String
    val keyboardPremiumOnly: String
    val pasteToTv: String
    val byLetter: String
    val eraseLetter: String
    val spaceKey: String
    val speakIntoMicHint: String

    // Update Dialog
    val updateAvailableTitle: String
    val updateAvailableDesc: String
    val updateDownloadError: String
    val allowUnknownSources: String
    val updatingBtn: String
    val updateNowBtn: String
    val updateLaterBtn: String

    // Settings ADB & Tools
    val adbOnlyAndroidTv: String
    val connectToAndroidTvForAdb: String
    val transferringApk: String
    val connectToAndroidTvForApk: String
    val themeTitle: String
    val darkThemeActive: String
    val lightThemeActive: String
    val subscriptionCardTitle: String
    val currentStatus: String
    val changePlanTest: String
    val selectPlanChoose: String
    val enterPromoHint: String
    val planActivatedResult: String
    val invalidPromo: String
    val cleanCacheBtn: String
    val blockAdsBtn: String
    val blockingAds: String
    val resetTvSettings: String
    val resettingTvSettings: String
    val restoringTvSettings: String
    val blockingAdsAdb: String
    val cleaningCacheAdb: String
    val installFilesSection: String
    val installFilesDesc: String
    val installMsxAdb: String
    val installingBtn: String
    val installMsxBtn: String
    val chooseApkBtn: String
    val filePickerError: String
    val checkingGithubUpdate: String
    val latestVersionOrError: String
    val checkUpdateGithubBtn: String
    val feedbackSection: String
    val sendingBugReport: String
    val reportSentSuccess: String
    val reportSendFailed: String
    val sendingBtn: String
    val bugReportBtn: String
    val logsSection: String
    val showLogs: String
    val hideLogs: String
    val logsCopied: String
    val copyLogs: String
    val logsCleared: String
    val clearLogs: String
    val logsEmpty: String
    val operationSuccess: String
    val operationResult: String
    val feedbackDialogTitle: String
    val feedbackDialogDesc: String
    val yourNameOptional: String
    val problemDescription: String
    val sendReport: String

    // Pairing Additional
    val searchingWifi: String
    val searchingWifiDesc: String
    val makeSureSameRouter: String
    val manualConnectTitle: String
    val connectionHelpCd: String
    val tvNameLabel: String
    val pairingPinTitle: String
    val pairingPinSubtitle: String
    val alreadyPairedTitle: String
    val alreadyPairedSubtitle: String
    val connectLgTitle: String
    val connectSamsungTitle: String
    val allowPromptSubtitle: String
    val openRemoteControlBtn: String
    val howToChooseMethodTitle: String
    val helpPinTitle: String
    val helpPinDesc: String
    val helpPairedTitle: String
    val helpPairedDesc: String
    val helpSamsungDesc: String
    val enterPinTitle: String
    val enterPinPrompt: String
    val pinLabel: String
    val confirm: String

    // Paywall Additional
    val testModeNotice: String
    val restorePurchases: String
    val purchasesRestored: String
    val savings1Month: String
    val savings1Year: String
    val savingsLifetime: String

    // Additional
    val changeMode: String
    val savedTvsCount: String
    val discoveredTvsCount: String
    val rename: String
    val hdmiMenu: String
    val phoneDiscoverableToast: String
    val keyboardInputLabel: String
    val eraseWord: String
    val spaceBtn: String
    val feedbackPlaceholder: String
    val attachLogsCheckbox: String
    val feedbackSentSuccess: String
    val feedbackFallbackEmail: String
    val mbUnit: String
    val deviceProjector: String get() = "Проектор"
}

val RuStrings: AppStrings = object : AppStrings {
    override val appTitle = "Magic Wand"
    override val tvTitle = "TV"
    override val deviceProjector = "Projector"
    override val statusConnected = "Подключено"
    override val statusConnecting = "Подключение..."
    override val statusDisconnected = "Не подключено"
    override val freeTier = "Free"
    override val premiumTier = "Premium"
    override val settings = "Настройки"
    override val back = "Назад"
    override val voice = "Голос"
    override val home = "Домой"
    override val cancel = "Отмена"
    override val save = "Сохранить"
    override val delete = "Удалить"
    override val ok = "ОК"
    override val close = "Закрыть"
    override val apply = "Применить"

    override val add = "Добавить"
    override val addShortcut = "Добавить ярлык"
    override val shortcutBrowser = "Браузер"
    override val shortcutYouTube = "YouTube"
    override val shortcutNetflix = "Netflix"
    override val shortcutPrimeVideo = "Prime Video"

    override val tabDpad = "D-Pad"
    override val tabAirMouse = "Air Mouse"
    override val tabKeyboard = "Клавиатура"
    override val premiumBadge = "Премиум"

    override val volume = "Громкость"
    override val channel = "Канал"
    override val mute = "Без звука"
    override val power = "Питание"

    override val gyroscope = "Гироскоп"
    override val btMouse = "BT Мышь"
    override val btCursorOn = "BT Курсор: ВКЛ"
    override val magicRemoteWifi = "Magic Remote (Wi-Fi)"
    override val mouseCursorTv = "Стрелка мыши на ТВ (Android / Samsung)"
    override val mouseCursorTvHint = "На ТВ в 'Пульты' выберите телефон для стрелки мыши"
    override val connect = "Подключить"
    override val touchpadHint = "Тачпад (свайп = курсор, тап = ОК, 2x тап = центр)"
    override val touchpadNeedsPairing = "Требуется сопряжение"
    override val btDiscoverableToast = "Телефон видим для ТВ 5 минут. На ТВ выберите его в 'Пульты и аксессуары'"

    override val keyboardInputHint = "Введите текст (рус/англ) для поля ввода ТВ"
    override val voiceInput = "Голосовой ввод"
    override val sendToTv = "Отправить на ТВ"
    override val clear = "Очистить"

    override val airMouseExpiredTitle = "Время аэромыши истекло"
    override val airMouseExpiredMessage = "Бесплатный 5-минутный лимит завершен. Посмотрите короткую рекламу для получения еще +5 минут, или перейдите на Premium."
    override val watchAdBtn = "Смотреть рекламу (+5 мин)"
    override val upgradeToPremiumBtn = "Перейти на Premium"

    override val settingsTitle = "Настройки"
    override val languageSection = "Язык приложения"
    override val languageSubtitle = "Выбор языка интерфейса"
    override val systemLanguage = "По языку системы"
    override val russian = "Русский"
    override val english = "English"
    override val appearanceSection = "Внешний вид"
    override val darkTheme = "Тёмная тема"
    override val darkThemeDesc = "Переключение между светлой и тёмной темой"
    override val adsSection = "Реклама и монетизация"
    override val adsSubtitle = "Управление для тестов и разработки"
    override val devBypassTitle = "Режим разработчика (Bypass)"
    override val devBypassDesc = "Полностью отключает всю рекламу и таймеры, чтобы не мешать тестированию"
    override val airMouseRemaining = "Остаток таймера аэромыши:"
    override val minUnit = "мин"
    override val secUnit = "сек"
    override val add5Min = "+5 минут"
    override val resetToZero = "Сбросить в 0"
    override val testAdsTitle = "Тестовый запуск форматов рекламы:"
    override val testAdLaunch = "При запуске"
    override val testAdExpired = "После 5 мин"
    override val airMouseSensitivity = "Чувствительность аэромыши"
    override val tvToolsSection = "Оптимизация и инструменты ТВ"
    override val clearCacheTitle = "Очистить кэш"
    override val clearCacheDesc = "Удаление временных файлов приложений ТВ через ADB"
    override val clearCacheRunning = "Очистка кэша..."
    override val adBlockTitle = "Блокировка рекламы"
    override val adBlockDesc = "Блокировка рекламы и трекеров на ТВ через DNS"
    override val connectionSection = "Подключение к ТВ"
    override val tvIpAddress = "IP-адрес ТВ"
    override val adbPort = "ADB порт"
    override val changeTvOrScan = "Сменить ТВ / Поиск"
    override val aboutSection = "О приложении"
    override val versionTitle = "Версия"
    override val checkUpdates = "Проверить обновления"
    override val premiumRequiredHint = "Доступно в Premium подписке. Активируйте промокод выше."

    override val paywallTitle = "Magic Wand Premium"
    override val paywallSubtitle = "Максимальный комфорт и управление без ограничений"
    override val featureAirMouse = "Бесконечная аэромышь и тачпад"
    override val featureAirMouseDesc = "Без таймеров и ограничений по 5 минут"
    override val featureNoAds = "Полное отключение рекламы"
    override val featureNoAdsDesc = "Никаких баннеров, заставок и видеовставок"
    override val featureKeyboard = "Умная клавиатура и голосовой ввод"
    override val featureKeyboardDesc = "Ввод текста в поиск YouTube, браузер и онлайн-кинотеатры"
    override val featureAdBlock = "Блокировка рекламы на ТВ"
    override val featureAdBlockDesc = "Ускорение работы и фильтрация рекламы на телевизоре"
    override val choosePlan = "Выберите план"
    override val plan1Month = "1 месяц"
    override val plan1Year = "1 год"
    override val planLifetime = "Навсегда"
    override val badgeBestseller = "ХИТ ПРОДАЖ"
    override val badgeLifetime = "НАВСЕГДА"
    override val savings40 = "Экономия 40%"
    override val oneTimePurchase = "разовая покупка"
    override val perMonth = "/ месяц"
    override val perYear = "/ год (58 ₽/мес)"
    override val activatePlanTest = "Активировать (Тестовый режим)"
    override val promoCodeTitle = "Или введите промокод"
    override val promoCodeHint = "Промокод (VIP2025, TEST, PREMIUM)"
    override val planActivatedToast = "План успешно активирован!"

    override val pairingTitle = "Выбор и подключение ТВ"
    override val scanningForTv = "Поиск ТВ в сети..."
    override val savedTvs = "Сохраненные ТВ"
    override val discoveredTvs = "Найденные ТВ"
    override val noDevicesFound = "ТВ не найдены. Убедитесь, что телефон и ТВ подключены к одной Wi-Fi сети."
    override val activeTv = "Активное ТВ"
    override val tapToConnect = "Нажмите для подключения"
    override val connectManualIp = "Подключить вручную по IP"
    override val enterTvIpHint = "Введите IP-адрес ТВ (например, 192.168.1.100)"
    override val connectionError = "Ошибка подключения"

    override val renameTvTitle = "Переименовать ТВ"
    override val newTvNameLabel = "Новое название ТВ"

    override val addToQuickLaunch = "Добавить в быстрый запуск"
    override val inputMode = "Режим ввода"
    override val manualInputPrompt = "Вручную укажите название и ссылку/пакет:"
    override val shortcutNamePrompt = "Название (например Kinopoisk)"
    override val shortcutUrlPrompt = "Ссылка или DeepLink (например https://...)"
    override val searchAppPrompt = "Поиск приложения..."
    override val queryingTvApps = "Опрос приложений на ТВ..."
    override val allAppsAdded = "Все доступные приложения уже добавлены"
    override val appNotFound = "Приложение не найдено"
    override val installedOnTv = "Установлено на ТВ"
    override val deleteShortcut = "Удалить ярлык"

    override val selectSourceTitle = "Выбор источника сигнала"
    override val selectSourcePrompt = "Выберите вход телевизора для переключения:"
    override val sourceMenuAll = "Меню входов ТВ (Source / Input)"

    override val btPairingTitle = "Сопряжение Bluetooth с ТВ"
    override val btPairingPrompt = "Телевизор \"%s\" требует сопряжения для работы курсора мыши."
    override val btPairingInstructions = "1. Подтвердите запрос на экране ТВ (или на телефоне).\n2. Либо на ТВ откройте «Настройки» ➔ «Пульты и аксессуары» ➔ «Добавить устройство» и нажмите кнопку ниже, чтобы ТВ увидел телефон."
    override val makePhoneDiscoverable = "Сделать телефон видимым"
    override val gotIt = "Понятно"
    override val rightClickMenu = "ПКМ (Меню)"

    override val micPermissionRequired = "Разрешите доступ к микрофону для голосового поиска"
    override val textAddedToInput = "Текст добавлен в поле ввода"
    override val textSentToTv = "Отправлено на ТВ: %s"
    override val speakForTvInput = "Говорите для ввода текста на ТВ..."
    override val voiceUnavailable = "Голосовой ввод Google недоступен на телефоне"
    override val keyboardPremiumOnly = "Клавиатура доступна в Premium"
    override val pasteToTv = "Вставить на ТВ"
    override val byLetter = "По буквам"
    override val eraseLetter = "Стереть"
    override val spaceKey = "Пробел"
    override val speakIntoMicHint = "Говорите в микрофон телефона... Нажмите для отправки"

    override val updateAvailableTitle = "Доступно обновление"
    override val updateAvailableDesc = "Найдена новая версия %s (у вас установлена v%s)."
    override val updateDownloadError = "Ошибка загрузки обновления"
    override val allowUnknownSources = "Разрешите установку из неизвестных источников"
    override val updatingBtn = "Загрузка..."
    override val updateNowBtn = "Обновить сейчас"
    override val updateLaterBtn = "Позже"

    override val adbOnlyAndroidTv = "Функции ADB доступны только для Android TV"
    override val connectToAndroidTvForAdb = "Подключитесь к Android TV для работы с ADB"
    override val transferringApk = "Передача и установка APK на ТВ..."
    override val connectToAndroidTvForApk = "Подключитесь к Android TV для установки APK"
    override val themeTitle = "Тема оформления"
    override val darkThemeActive = "Тёмная тема активна"
    override val lightThemeActive = "Светлая тема активна"
    override val subscriptionCardTitle = "Тарифный план"
    override val currentStatus = "Текущий статус: %s"
    override val changePlanTest = "Сменить тариф (Тест Paywall)"
    override val selectPlanChoose = "Выбрать тариф (Месяц / Год / Навсегда)"
    override val enterPromoHint = "Введите промокод (1 или 2)"
    override val planActivatedResult = "Активирован тариф: %s"
    override val invalidPromo = "Неверный промокод"
    override val cleanCacheBtn = "Очистить кэш"
    override val blockAdsBtn = "Блокировать рекламу"
    override val blockingAds = "Блокировка..."
    override val resetTvSettings = "Сброс"
    override val resettingTvSettings = "Сброс..."
    override val restoringTvSettings = "Восстановление настроек ТВ..."
    override val blockingAdsAdb = "Блокировка рекламы по ADB..."
    override val cleaningCacheAdb = "Очистка кэша ТВ по ADB..."
    override val installFilesSection = "Установка файлов и приложений"
    override val installFilesDesc = "Установка медиа-комбайна Media Station X (msx.cc.ua) для бесплатного просмотра фильмов и ТВ, либо установка любого APK-файла со смартфона на ТВ."
    override val installMsxAdb = "Установка Media Station X по ADB..."
    override val installingBtn = "Установка..."
    override val installMsxBtn = "Установить MSX"
    override val chooseApkBtn = "Выбрать APK"
    override val filePickerError = "Не удалось открыть выбор файлов: %s"
    override val checkingGithubUpdate = "Проверка и загрузка с GitHub..."
    override val latestVersionOrError = "У вас уже последняя версия или ошибка сети"
    override val checkUpdateGithubBtn = "Проверить и обновить с GitHub"
    override val feedbackSection = "Обратная связь"
    override val sendingBugReport = "Отправка баг-репорта на GitHub..."
    override val reportSentSuccess = "✅ Репорт #%s успешно отправлен разработчику!"
    override val reportSendFailed = "❌ Не удалось отправить: %s"
    override val sendingBtn = "Отправка..."
    override val bugReportBtn = "Баг-репорт"
    override val logsSection = "Журнал событий (Логи)"
    override val showLogs = "Показать"
    override val hideLogs = "Скрыть"
    override val logsCopied = "Логи скопированы в буфер обмена"
    override val copyLogs = "Копировать"
    override val logsCleared = "Журнал логов очищен"
    override val clearLogs = "Очистить"
    override val logsEmpty = "Логи пусты"
    override val operationSuccess = "Операция выполнена успешно"
    override val operationResult = "Результат операции"
    override val feedbackDialogTitle = "Обратная связь"
    override val feedbackDialogDesc = "Напишите ваше имя и текст обращения. Сообщение и диагностические логи будут отправлены напрямую разработчику."
    override val yourNameOptional = "Ваше имя (необязательно)"
    override val problemDescription = "Текст письма / описание проблемы"
    override val sendReport = "Отправить отчет"

    override val searchingWifi = "Поиск Wi-Fi..."
    override val searchingWifiDesc = "Идет поиск Android TV / Xiaomi TV в вашей Wi-Fi сети..."
    override val makeSureSameRouter = "Убедитесь, что телефон и телевизор подключены к одному роутеру, либо введите IP телевизора вручную ниже."
    override val manualConnectTitle = "Ручное подключение по IP"
    override val connectionHelpCd = "Справка по подключению"
    override val tvNameLabel = "Название ТВ"
    override val pairingPinTitle = "Сопряжение (PIN)"
    override val pairingPinSubtitle = "1-й раз (код с экрана)"
    override val alreadyPairedTitle = "Уже спарен"
    override val alreadyPairedSubtitle = "Прямой вход без PIN"
    override val connectLgTitle = "Подключить как LG Smart TV (webOS)"
    override val connectSamsungTitle = "Подключить как Samsung Smart TV (Tizen)"
    override val allowPromptSubtitle = "Запрос «Разрешить» на экране ТВ"
    override val openRemoteControlBtn = "Открыть пульт управления ->"
    override val howToChooseMethodTitle = "Как выбрать способ подключения?"
    override val helpPinTitle = "🟢 Сопряжение (PIN)"
    override val helpPinDesc = "Для первого подключения к Android TV / Xiaomi TV. Телефон и ТВ свяжутся защищенным каналом, а на экране ТВ появится код, который нужно ввести в приложении."
    override val helpPairedTitle = "⚪ Уже спарен"
    override val helpPairedDesc = "Прямой вход без ввода кода. Используйте, если ТВ уже сопрягался ранее, но роутер выдал ему новый IP-адрес, либо автопоиск в Wi-Fi не видит ТВ."
    override val helpSamsungDesc = "Для телевизоров марки Samsung. Ввод PIN-кода не требуется — на экране ТВ появится системный запрос «Разрешить подключение?»."
    override val enterPinTitle = "Введите PIN-код с экрана ТВ"
    override val enterPinPrompt = "На экране %s (%s) появился 6-значный код (цифры и буквы A-F):"
    override val pinLabel = "6-значный PIN (например 902E60)"
    override val confirm = "Подтвердить"

    override val testModeNotice = "Тестовый режим интерфейса: реальное списание средств не производится"
    override val restorePurchases = "Восстановить покупки"
    override val purchasesRestored = "Покупки успешно восстановлены (Premium активен)"
    override val savings1Month = "Без рекламы на 30 дней"
    override val savings1Year = "Экономия 40%"
    override val savingsLifetime = "Один раз и навсегда"

    override val changeMode = "Сменить режим"
    override val savedTvsCount = "Сохраненные ТВ (%d)"
    override val discoveredTvsCount = "Найденные ТВ в сети (%d)"
    override val rename = "Переименовать"
    override val hdmiMenu = "Меню входов ТВ (Source / Input)"
    override val phoneDiscoverableToast = "Телефон видим для ТВ 5 минут. На ТВ выберите его в 'Пульты и аксессуары'"
    override val keyboardInputLabel = "Введите текст (рус/англ) для поля ввода ТВ"
    override val eraseWord = "Стереть"
    override val spaceBtn = "Пробел"
    override val feedbackPlaceholder = "Опишите, что произошло или ваше пожелание..."
    override val attachLogsCheckbox = "Прикрепить журнал событий (логи)"
    override val feedbackSentSuccess = "✅ Ваше сообщение успешно отправлено разработчику!"
    override val feedbackFallbackEmail = "Не удалось отправить напрямую (%s). Открываем почту..."
    override val mbUnit = "МБ"
}

val EnStrings: AppStrings = object : AppStrings {
    override val appTitle = "Magic Wand"
    override val tvTitle = "TV"
    override val deviceProjector = "Projector"
    override val statusConnected = "Connected"
    override val statusConnecting = "Connecting..."
    override val statusDisconnected = "Not Connected"
    override val freeTier = "Free"
    override val premiumTier = "Premium"
    override val settings = "Settings"
    override val back = "Back"
    override val voice = "Voice"
    override val home = "Home"
    override val cancel = "Cancel"
    override val save = "Save"
    override val delete = "Delete"
    override val ok = "OK"
    override val close = "Close"
    override val apply = "Apply"

    override val add = "Add"
    override val addShortcut = "Add Shortcut"
    override val shortcutBrowser = "Browser"
    override val shortcutYouTube = "YouTube"
    override val shortcutNetflix = "Netflix"
    override val shortcutPrimeVideo = "Prime Video"

    override val tabDpad = "D-Pad"
    override val tabAirMouse = "Air Mouse"
    override val tabKeyboard = "Keyboard"
    override val premiumBadge = "Premium"

    override val volume = "Volume"
    override val channel = "Channel"
    override val mute = "Mute"
    override val power = "Power"

    override val gyroscope = "Gyroscope"
    override val btMouse = "BT Mouse"
    override val btCursorOn = "BT Cursor: ON"
    override val magicRemoteWifi = "Magic Remote (Wi-Fi)"
    override val mouseCursorTv = "Mouse pointer on TV (Android / Samsung)"
    override val mouseCursorTvHint = "On TV open 'Remotes' and select phone for pointer"
    override val connect = "Connect"
    override val touchpadHint = "Touchpad (swipe = cursor, tap = OK, 2x tap = center)"
    override val touchpadNeedsPairing = "Pairing required"
    override val btDiscoverableToast = "Phone is discoverable for 5 min. Select it under 'Remotes & Accessories' on TV"

    override val keyboardInputHint = "Type text to send to TV input field"
    override val voiceInput = "Voice typing"
    override val sendToTv = "Send to TV"
    override val clear = "Clear"

    override val airMouseExpiredTitle = "Air Mouse time expired"
    override val airMouseExpiredMessage = "Free 5-minute session has ended. Watch a short ad for +5 more minutes, or upgrade to Premium."
    override val watchAdBtn = "Watch Ad (+5 min)"
    override val upgradeToPremiumBtn = "Upgrade to Premium"

    override val settingsTitle = "Settings"
    override val languageSection = "App Language"
    override val languageSubtitle = "Select interface language"
    override val systemLanguage = "System default"
    override val russian = "Русский"
    override val english = "English"
    override val appearanceSection = "Appearance"
    override val darkTheme = "Dark Theme"
    override val darkThemeDesc = "Toggle between light and dark themes"
    override val adsSection = "Ads & Monetization"
    override val adsSubtitle = "Testing & developer controls"
    override val devBypassTitle = "Developer Mode (Bypass)"
    override val devBypassDesc = "Completely disables all ads and timers for testing"
    override val airMouseRemaining = "Air Mouse remaining time:"
    override val minUnit = "min"
    override val secUnit = "sec"
    override val add5Min = "+5 minutes"
    override val resetToZero = "Reset to 0"
    override val testAdsTitle = "Test ad formats:"
    override val testAdLaunch = "On launch"
    override val testAdExpired = "After 5 min"
    override val airMouseSensitivity = "Air Mouse Sensitivity"
    override val tvToolsSection = "TV Tools & Optimization"
    override val clearCacheTitle = "Clear Cache"
    override val clearCacheDesc = "Remove temporary TV app cache files via ADB"
    override val clearCacheRunning = "Clearing cache..."
    override val adBlockTitle = "Ad Blocker"
    override val adBlockDesc = "Block TV ads and trackers via private DNS"
    override val connectionSection = "TV Connection"
    override val tvIpAddress = "TV IP Address"
    override val adbPort = "ADB Port"
    override val changeTvOrScan = "Change TV / Scan"
    override val aboutSection = "About App"
    override val versionTitle = "Version"
    override val checkUpdates = "Check for Updates"
    override val premiumRequiredHint = "Available in Premium subscription. Activate promo code above."

    override val paywallTitle = "Magic Wand Premium"
    override val paywallSubtitle = "Ultimate comfort and unlimited TV control"
    override val featureAirMouse = "Unlimited Air Mouse & Touchpad"
    override val featureAirMouseDesc = "No timers or 5-minute session limits"
    override val featureNoAds = "Zero Advertisements"
    override val featureNoAdsDesc = "No banner ads, launch popups, or video ads"
    override val featureKeyboard = "Smart Keyboard & Voice Typing"
    override val featureKeyboardDesc = "Quick text entry for YouTube, browser, and streaming apps"
    override val featureAdBlock = "TV Ad Blocker"
    override val featureAdBlockDesc = "Speed up TV and filter unwanted tracker domains"
    override val choosePlan = "Choose a Plan"
    override val plan1Month = "1 Month"
    override val plan1Year = "1 Year"
    override val planLifetime = "Lifetime"
    override val badgeBestseller = "BEST VALUE"
    override val badgeLifetime = "LIFETIME"
    override val savings40 = "Save 40%"
    override val oneTimePurchase = "one-time purchase"
    override val perMonth = "/ month"
    override val perYear = "/ year ($0.79/mo)"
    override val activatePlanTest = "Activate (Test mode)"
    override val promoCodeTitle = "Or enter promo code"
    override val promoCodeHint = "Promo code (VIP2025, TEST, PREMIUM)"
    override val planActivatedToast = "Plan successfully activated!"

    override val pairingTitle = "Select and Connect TV"
    override val scanningForTv = "Scanning Wi-Fi network..."
    override val savedTvs = "Saved TVs"
    override val discoveredTvs = "Discovered TVs"
    override val noDevicesFound = "No TVs found. Make sure phone and TV are connected to the same Wi-Fi network."
    override val activeTv = "Active TV"
    override val tapToConnect = "Tap to connect"
    override val connectManualIp = "Connect manually by IP"
    override val enterTvIpHint = "Enter TV IP address (e.g. 192.168.1.100)"
    override val connectionError = "Connection Error"

    override val renameTvTitle = "Rename TV"
    override val newTvNameLabel = "New TV Name"

    override val addToQuickLaunch = "Add to Quick Launch"
    override val inputMode = "Input mode"
    override val manualInputPrompt = "Enter name and URL/package manually:"
    override val shortcutNamePrompt = "Name (e.g. Netflix)"
    override val shortcutUrlPrompt = "URL or DeepLink (e.g. https://...)"
    override val searchAppPrompt = "Search app..."
    override val queryingTvApps = "Querying apps on TV..."
    override val allAppsAdded = "All available apps have been added"
    override val appNotFound = "App not found"
    override val installedOnTv = "Installed on TV"
    override val deleteShortcut = "Delete shortcut"

    override val selectSourceTitle = "Select Signal Source"
    override val selectSourcePrompt = "Select TV input to switch:"
    override val sourceMenuAll = "TV Input Menu (Source / Input)"

    override val btPairingTitle = "Bluetooth Pairing with TV"
    override val btPairingPrompt = "TV \"%s\" requires pairing for mouse pointer."
    override val btPairingInstructions = "1. Confirm the request on TV screen (or phone).\n2. Or open 'Settings' ➔ 'Remotes & accessories' ➔ 'Add accessory' on TV and tap the button below."
    override val makePhoneDiscoverable = "Make Phone Discoverable"
    override val gotIt = "Got it"
    override val rightClickMenu = "RMB (Menu)"

    override val micPermissionRequired = "Grant microphone access for voice search"
    override val textAddedToInput = "Text added to input field"
    override val textSentToTv = "Sent to TV: %s"
    override val speakForTvInput = "Speak to enter text on TV..."
    override val voiceUnavailable = "Google voice input unavailable on phone"
    override val keyboardPremiumOnly = "Keyboard available in Premium"
    override val pasteToTv = "Paste to TV"
    override val byLetter = "By letter"
    override val eraseLetter = "Backspace"
    override val spaceKey = "Space"
    override val speakIntoMicHint = "Speak into phone microphone... Tap to send"

    override val updateAvailableTitle = "Update Available"
    override val updateAvailableDesc = "New version %s is available (you have v%s)."
    override val updateDownloadError = "Failed to download update"
    override val allowUnknownSources = "Allow installation from unknown sources"
    override val updatingBtn = "Downloading..."
    override val updateNowBtn = "Update Now"
    override val updateLaterBtn = "Later"

    override val adbOnlyAndroidTv = "ADB features are only available for Android TV"
    override val connectToAndroidTvForAdb = "Connect to Android TV to use ADB"
    override val transferringApk = "Transferring and installing APK on TV..."
    override val connectToAndroidTvForApk = "Connect to Android TV to install APK"
    override val themeTitle = "Theme"
    override val darkThemeActive = "Dark theme active"
    override val lightThemeActive = "Light theme active"
    override val subscriptionCardTitle = "Subscription Plan"
    override val currentStatus = "Current status: %s"
    override val changePlanTest = "Change Plan (Test Paywall)"
    override val selectPlanChoose = "Choose Plan (Month / Year / Lifetime)"
    override val enterPromoHint = "Enter promo code (1 or 2)"
    override val planActivatedResult = "Plan activated: %s"
    override val invalidPromo = "Invalid promo code"
    override val cleanCacheBtn = "Clear Cache"
    override val blockAdsBtn = "Block Ads"
    override val blockingAds = "Blocking..."
    override val resetTvSettings = "Reset"
    override val resettingTvSettings = "Resetting..."
    override val restoringTvSettings = "Restoring TV settings..."
    override val blockingAdsAdb = "Blocking ads via ADB..."
    override val cleaningCacheAdb = "Clearing TV cache via ADB..."
    override val installFilesSection = "Install Files & Apps"
    override val installFilesDesc = "Install Media Station X (msx.cc.ua) for streaming movies & TV, or install any APK file from phone to TV."
    override val installMsxAdb = "Installing Media Station X via ADB..."
    override val installingBtn = "Installing..."
    override val installMsxBtn = "Install MSX"
    override val chooseApkBtn = "Choose APK"
    override val filePickerError = "Failed to open file picker: %s"
    override val checkingGithubUpdate = "Checking and downloading from GitHub..."
    override val latestVersionOrError = "You already have the latest version or network error"
    override val checkUpdateGithubBtn = "Check & update from GitHub"
    override val feedbackSection = "Feedback"
    override val sendingBugReport = "Sending bug report to GitHub..."
    override val reportSentSuccess = "✅ Report #%s successfully sent to developer!"
    override val reportSendFailed = "❌ Failed to send: %s"
    override val sendingBtn = "Sending..."
    override val bugReportBtn = "Bug Report"
    override val logsSection = "Event Logs"
    override val showLogs = "Show"
    override val hideLogs = "Hide"
    override val logsCopied = "Logs copied to clipboard"
    override val copyLogs = "Copy"
    override val logsCleared = "Event logs cleared"
    override val clearLogs = "Clear"
    override val logsEmpty = "Logs are empty"
    override val operationSuccess = "Operation completed successfully"
    override val operationResult = "Operation Result"
    override val feedbackDialogTitle = "Feedback & Bug Report"
    override val feedbackDialogDesc = "Enter your name and message. The message and diagnostic logs will be sent directly to the developer."
    override val yourNameOptional = "Your name (optional)"
    override val problemDescription = "Message / problem description"
    override val sendReport = "Send Report"

    override val searchingWifi = "Searching Wi-Fi..."
    override val searchingWifiDesc = "Searching for Android TV / Xiaomi TV on your Wi-Fi network..."
    override val makeSureSameRouter = "Make sure phone and TV are connected to the same router, or enter TV IP manually below."
    override val manualConnectTitle = "Manual IP Connection"
    override val connectionHelpCd = "Connection Help"
    override val tvNameLabel = "TV Name"
    override val pairingPinTitle = "Pairing (PIN)"
    override val pairingPinSubtitle = "1st time (code from screen)"
    override val alreadyPairedTitle = "Already Paired"
    override val alreadyPairedSubtitle = "Direct connection without PIN"
    override val connectLgTitle = "Connect as LG Smart TV (webOS)"
    override val connectSamsungTitle = "Connect as Samsung Smart TV (Tizen)"
    override val allowPromptSubtitle = "Prompt 'Allow' on TV screen"
    override val openRemoteControlBtn = "Open remote control ->"
    override val howToChooseMethodTitle = "How to choose connection method?"
    override val helpPinTitle = "🟢 Pairing (PIN)"
    override val helpPinDesc = "For initial connection to Android TV / Xiaomi TV. Phone and TV connect via a secure channel, and a code appears on TV screen to enter in the app."
    override val helpPairedTitle = "⚪ Already Paired"
    override val helpPairedDesc = "Direct connection without PIN. Use if TV was paired previously, but the router gave it a new IP address, or Wi-Fi auto-discovery cannot find TV."
    override val helpSamsungDesc = "For Samsung TVs. No PIN code required — a system prompt 'Allow connection?' will appear on the TV screen."
    override val enterPinTitle = "Enter PIN code from TV screen"
    override val enterPinPrompt = "A 6-digit code appeared on screen of %s (%s):"
    override val pinLabel = "6-digit PIN (e.g. 902E60)"
    override val confirm = "Confirm"

    override val testModeNotice = "UI test mode: no real payments or charges are made"
    override val restorePurchases = "Restore Purchases"
    override val purchasesRestored = "Purchases successfully restored (Premium active)"
    override val savings1Month = "Ad-free for 30 days"
    override val savings1Year = "Save 40%"
    override val savingsLifetime = "One-time and forever"

    override val changeMode = "Change mode"
    override val savedTvsCount = "Saved TVs (%d)"
    override val discoveredTvsCount = "Discovered TVs on network (%d)"
    override val rename = "Rename"
    override val hdmiMenu = "TV Input Menu (Source / Input)"
    override val phoneDiscoverableToast = "Phone is discoverable for 5 minutes. On TV select it in 'Remotes & accessories'"
    override val keyboardInputLabel = "Enter text for TV input field"
    override val eraseWord = "Backspace"
    override val spaceBtn = "Space"
    override val feedbackPlaceholder = "Describe what happened or your feedback..."
    override val attachLogsCheckbox = "Attach diagnostic logs"
    override val feedbackSentSuccess = "✅ Your message has been successfully sent to the developer!"
    override val feedbackFallbackEmail = "Could not send directly (%s). Opening email client..."
    override val mbUnit = "MB"
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { RuStrings }
