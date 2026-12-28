package com.example.ui

import com.example.data.AppLanguage
import com.example.data.GraphicsQuality
import com.example.game.Biome

data class LocalizedStrings(
    val isRtl: Boolean,
    val titleEnglish: String = "SHADOW ESCAPE",
    val titleSubtitle: String,
    val developerCredit: String,
    val btnStart: String,
    val btnContinue: String,
    val btnNewGame: String,
    val btnStageSelect: String,
    val btnSettings: String,
    val btnAchievements: String,
    val btnExit: String,
    val btnResume: String,
    val btnRestart: String,
    val btnCheckpoint: String,
    val btnMainMenu: String,
    val btnPlayAgain: String,
    val btnClose: String,
    val btnSaveSettings: String,
    val btnCancel: String,
    val btnConfirmExit: String,
    val exitConfirmTitle: String,
    val exitConfirmBody: String,
    val pausedTitle: String,
    val gameOverTitle: String,
    val endingLine1: String,
    val endingLine2: String,
    val statusHidden: String,
    val statusDetected: String,
    val bannerCheckpoint: String,
    val bannerSecret: String,
    val bannerSettingsSaved: String,
    val bannerAchievement: String,
    val missionForest: String,
    val missionBridge: String,
    val missionCave: String,
    val missionTemple: String,
    val missionSanctuary: String,
    val ctrlJump: String,
    val ctrlAttack: String,
    val ctrlHide: String,
    val ctrlExitHide: String,
    val ctrlSpecial: String,
    val settingsTitle: String,
    val settingsMusic: String,
    val settingsSfx: String,
    val settingsGraphics: String,
    val settingsFps: String,
    val settingsSensitivity: String,
    val settingsButtonSize: String,
    val settingsButtonPos: String,
    val settingsLanguage: String,
    val settingsVibration: String,
    val settingsHints: String,
    val settingsReset: String,
    val graphicsLow: String,
    val graphicsMed: String,
    val graphicsHigh: String,
    val langPersian: String,
    val langEnglish: String,
    val stagesTitle: String,
    val stageLocked: String,
    val stagePlay: String,
    val achievementsTitle: String,
    val achievementUnlocked: String,
    val achievementLocked: String,
    val coinsLabel: String,
    val relicsLabel: String,
    val livesLabel: String,
    val healthLabel: String,
    val energyLabel: String,
    val cdPause: String,
    val cdJoystick: String,
    val cdJump: String,
    val cdAttack: String,
    val cdHide: String,
    val cdSpecial: String
) {
    fun formatDigits(raw: String): String {
        if (!isRtl) return raw
        val fa = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch in '0'..'9') sb.append(fa[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun formatNumber(value: Int): String = formatDigits(value.toString())

    fun formatTime(seconds: Float): String {
        val total = seconds.toInt().coerceAtLeast(0)
        val mins = total / 60
        val secs = total % 60
        return formatDigits("%d:%02d".format(mins, secs))
    }

    fun biomeName(biome: Biome): String = when (biome) {
        Biome.DARK_FOREST -> if (isRtl) "جنگل تاریک" else "DARK FOREST"
        Biome.RUINED_BRIDGE -> if (isRtl) "پل‌های ویران‌شده" else "RUINED BRIDGES"
        Biome.UNDERGROUND_CAVE -> if (isRtl) "غارهای سایه" else "SHADOW CAVES"
        Biome.ANCIENT_TEMPLE -> if (isRtl) "معبد باستانی" else "ANCIENT TEMPLE"
        Biome.SANCTUARY -> if (isRtl) "محراب سپیده‌دم" else "DAWN SANCTUARY"
    }

    fun stageDesc(index: Int): String = when (index) {
        0 -> if (isRtl) "آغاز راه، بوته‌های مخفی و اولین سایه‌ها" else "Begin your path, stealth bushes & first shadows"
        1 -> if (isRtl) "پل‌های معلق، تیغه‌های نوسانی و سکوهای متحرک" else "Broken bridges, swinging scythes & moving slabs"
        2 -> if (isRtl) "غارهای عمیق، شعله‌های سایه و گذرگاه مخفی" else "Deep caverns, shadow flames & secret ceiling room"
        3 -> if (isRtl) "ستون‌های باستانی و شکارچیان سریع تاریکی" else "Ancient pillars & relentless dark hunters"
        else -> if (isRtl) "آخرین مسیر به سوی گوی طلایی و رهایی" else "Final sacred steps to the Golden Orb"
    }

    fun graphicsLabel(q: GraphicsQuality): String = when (q) {
        GraphicsQuality.LOW -> graphicsLow
        GraphicsQuality.MEDIUM -> graphicsMed
        GraphicsQuality.HIGH -> graphicsHigh
    }

    fun missionForBiome(biome: Biome): String = when (biome) {
        Biome.DARK_FOREST -> missionForest
        Biome.RUINED_BRIDGE -> missionBridge
        Biome.UNDERGROUND_CAVE -> missionCave
        Biome.ANCIENT_TEMPLE -> missionTemple
        Biome.SANCTUARY -> missionSanctuary
    }
}

private val PersianStrings = LocalizedStrings(
    isRtl = true,
    titleSubtitle = "فرار از سایه‌ها",
    developerCredit = "ساخته شده توسط معین",
    btnStart = "شروع بازی",
    btnContinue = "ادامه بازی",
    btnNewGame = "بازی جدید",
    btnStageSelect = "انتخاب مرحله",
    btnSettings = "تنظیمات",
    btnAchievements = "دستاوردها",
    btnExit = "خروج",
    btnResume = "ادامه",
    btnRestart = "شروع مجدد",
    btnCheckpoint = "بازگشت به چک‌پوینت",
    btnMainMenu = "منوی اصلی",
    btnPlayAgain = "بازی دوباره",
    btnClose = "بستن",
    btnSaveSettings = "ذخیره تنظیمات",
    btnCancel = "انصراف",
    btnConfirmExit = "خروج از بازی",
    exitConfirmTitle = "خروج از بازی",
    exitConfirmBody = "آیا می‌خواهید از بازی خارج شوید؟ پیشرفت شما ذخیره خواهد شد.",
    pausedTitle = "توقف بازی",
    gameOverTitle = "سایه‌ها تو را در بر گرفتند",
    endingLine1 = "«تاریکی به پایان رسید»",
    endingLine2 = "«تو آزاد شدی»",
    statusHidden = "مخفی در سایه",
    statusDetected = "شناسایی شدی!",
    bannerCheckpoint = "چک‌پوینت ذخیره شد",
    bannerSecret = "گذرگاه مخفی کشف شد!",
    bannerSettingsSaved = "تنظیمات با موفقیت ذخیره شد",
    bannerAchievement = "دستاورد جدید باز شد",
    missionForest = "ماموریت: از بوته‌ها برای پنهان شدن استفاده کن و به پیش برو",
    missionBridge = "ماموریت: از روی پل‌های شکسته و تله‌ها عبور کن",
    missionCave = "ماموریت: مراقب شعله‌های تاریکی باش و راه مخفی را بیاب",
    missionTemple = "ماموریت: با حمله و قدرت ویژه سایه‌ها را نابود کن",
    missionSanctuary = "ماموریت: گوی طلایی را لمس کن و نور را بازگردان",
    ctrlJump = "پرش",
    ctrlAttack = "حمله",
    ctrlHide = "مخفی شدن",
    ctrlExitHide = "خروج",
    ctrlSpecial = "قدرت ویژه",
    settingsTitle = "تنظیمات",
    settingsMusic = "صدای موسیقی",
    settingsSfx = "افکت‌های صوتی",
    settingsGraphics = "کیفیت گرافیک",
    settingsFps = "نرخ فریم (FPS)",
    settingsSensitivity = "حساسیت کنترل",
    settingsButtonSize = "اندازه دکمه‌ها",
    settingsButtonPos = "موقعیت دکمه‌ها",
    settingsLanguage = "زبان",
    settingsVibration = "لرزش لمسی",
    settingsHints = "نمایش برچسب دکمه‌ها",
    settingsReset = "پاک‌سازی پیشرفت ذخیره‌شده",
    graphicsLow = "پایین",
    graphicsMed = "متوسط",
    graphicsHigh = "بالا",
    langPersian = "فارسی",
    langEnglish = "English",
    stagesTitle = "انتخاب مرحله",
    stageLocked = "قفل است",
    stagePlay = "ورود",
    achievementsTitle = "دستاوردها",
    achievementUnlocked = "کسب شده",
    achievementLocked = "قفل",
    coinsLabel = "سکه",
    relicsLabel = "یادگار",
    livesLabel = "جان",
    healthLabel = "سلامت",
    energyLabel = "قدرت",
    cdPause = "توقف بازی",
    cdJoystick = "جوی‌استیک حرکت",
    cdJump = "پرش و دوپرش",
    cdAttack = "حمله نینجا",
    cdHide = "مخفی شدن از سایه‌ها",
    cdSpecial = "قدرت ویژه"
)

private val EnglishStrings = LocalizedStrings(
    isRtl = false,
    titleSubtitle = "فرار از سایه‌ها",
    developerCredit = "Created by Moein",
    btnStart = "PLAY",
    btnContinue = "CONTINUE",
    btnNewGame = "NEW GAME",
    btnStageSelect = "STAGES",
    btnSettings = "SETTINGS",
    btnAchievements = "ACHIEVEMENTS",
    btnExit = "EXIT",
    btnResume = "RESUME",
    btnRestart = "RESTART",
    btnCheckpoint = "CHECKPOINT",
    btnMainMenu = "MAIN MENU",
    btnPlayAgain = "PLAY AGAIN",
    btnClose = "CLOSE",
    btnSaveSettings = "SAVE SETTINGS",
    btnCancel = "CANCEL",
    btnConfirmExit = "EXIT GAME",
    exitConfirmTitle = "Exit Game",
    exitConfirmBody = "Leave Shadow Escape? Your checkpoint progress stays saved.",
    pausedTitle = "PAUSED",
    gameOverTitle = "CONSUMED BY SHADOWS",
    endingLine1 = "THE DARKNESS HAS ENDED",
    endingLine2 = "YOU ARE FREE",
    statusHidden = "HIDDEN",
    statusDetected = "HUNTED!",
    bannerCheckpoint = "CHECKPOINT SAVED",
    bannerSecret = "SECRET DISCOVERED",
    bannerSettingsSaved = "SETTINGS SAVED",
    bannerAchievement = "ACHIEVEMENT UNLOCKED",
    missionForest = "Mission: Hide in bushes or strike shadows to advance",
    missionBridge = "Mission: Cross the broken bridges & swinging traps",
    missionCave = "Mission: Watch for shadow flames & hidden ceiling rooms",
    missionTemple = "Mission: Use Strike & Special Wave against dark hunters",
    missionSanctuary = "Mission: Reach the Golden Orb to restore the dawn",
    ctrlJump = "JUMP",
    ctrlAttack = "ATTACK",
    ctrlHide = "HIDE",
    ctrlExitHide = "EXIT",
    ctrlSpecial = "SPECIAL",
    settingsTitle = "SETTINGS",
    settingsMusic = "Music Volume",
    settingsSfx = "Sound Effects",
    settingsGraphics = "Graphics Quality",
    settingsFps = "Target FPS",
    settingsSensitivity = "Control Sensitivity",
    settingsButtonSize = "Button Size",
    settingsButtonPos = "Button Position",
    settingsLanguage = "Language",
    settingsVibration = "Haptics",
    settingsHints = "Control Labels",
    settingsReset = "Reset Saved Progress",
    graphicsLow = "Low",
    graphicsMed = "Medium",
    graphicsHigh = "High",
    langPersian = "فارسی",
    langEnglish = "English",
    stagesTitle = "STAGE SELECT",
    stageLocked = "Locked",
    stagePlay = "Enter",
    achievementsTitle = "ACHIEVEMENTS",
    achievementUnlocked = "Unlocked",
    achievementLocked = "Locked",
    coinsLabel = "Coins",
    relicsLabel = "Relics",
    livesLabel = "Lives",
    healthLabel = "HP",
    energyLabel = "Energy",
    cdPause = "Pause game",
    cdJoystick = "Movement joystick",
    cdJump = "Jump and double jump",
    cdAttack = "Ninja attack",
    cdHide = "Hide from shadows",
    cdSpecial = "Special ability"
)

fun stringsFor(language: AppLanguage): LocalizedStrings = when (language) {
    AppLanguage.PERSIAN -> PersianStrings
    AppLanguage.ENGLISH -> EnglishStrings
}
