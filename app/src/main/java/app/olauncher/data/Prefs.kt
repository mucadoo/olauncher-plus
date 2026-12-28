package app.olauncher.data

import android.content.Context
import android.content.SharedPreferences
import android.view.Gravity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

class Prefs(context: Context) {
    private val PREFS_FILENAME = "app.olauncher"

    private val FIRST_OPEN = "FIRST_OPEN"
    private val FIRST_OPEN_TIME = "FIRST_OPEN_TIME"
    private val FIRST_SETTINGS_OPEN = "FIRST_SETTINGS_OPEN"
    private val FIRST_HIDE = "FIRST_HIDE"
    private val USER_STATE = "USER_STATE"
    private val LOCK_MODE = "LOCK_MODE"
    private val HOME_APPS_NUM = "HOME_APPS_NUM"
    private val AUTO_SHOW_KEYBOARD = "AUTO_SHOW_KEYBOARD"
    private val KEYBOARD_MESSAGE = "KEYBOARD_MESSAGE"
    private val DAILY_WALLPAPER = "DAILY_WALLPAPER"
    private val DAILY_WALLPAPER_URL = "DAILY_WALLPAPER_URL"
    private val HOME_ALIGNMENT = "HOME_ALIGNMENT"
    private val HOME_BOTTOM_ALIGNMENT = "HOME_BOTTOM_ALIGNMENT"
    private val APP_LABEL_ALIGNMENT = "APP_LABEL_ALIGNMENT"
    private val STATUS_BAR = "STATUS_BAR"
    private val SHOW_GOOGLE_SEARCH = "SHOW_GOOGLE_SEARCH"
    private val SHOW_BATTERY = "SHOW_BATTERY"
    private val DATE_FORMAT = "DATE_FORMAT"
    private val SHOW_WEATHER = "SHOW_WEATHER"
    private val WEATHER_FORMAT = "WEATHER_FORMAT"
    private val WEATHER_UNIT = "WEATHER_UNIT"
    private val WEATHER_SHOW_ICON = "WEATHER_SHOW_ICON"
    private val WEATHER_CACHE = "WEATHER_CACHE"
    private val WEATHER_LAST_UPDATED = "WEATHER_LAST_UPDATED"
    private val DATE_TIME_VISIBILITY = "DATE_TIME_VISIBILITY"
    private val SWIPE_LEFT_ENABLED = "SWIPE_LEFT_ENABLED"
    private val SWIPE_RIGHT_ENABLED = "SWIPE_RIGHT_ENABLED"
    private val SWIPE_DOWN_ACTION = "SWIPE_DOWN_ACTION"
    private val HIDDEN_APPS = "HIDDEN_APPS"
    private val HIDDEN_APPS_UPDATED = "HIDDEN_APPS_UPDATED"
    private val SHOW_HINT_COUNTER = "SHOW_HINT_COUNTER"
    private val APP_THEME = "APP_THEME"
    private val ABOUT_CLICKED = "ABOUT_CLICKED"
    private val RATE_CLICKED = "RATE_CLICKED"
    private val WALLPAPER_MSG_SHOWN = "WALLPAPER_MSG_SHOWN"
    private val SHARE_SHOWN_TIME = "SHARE_SHOWN_TIME"
    private val TEXT_SIZE_SCALE = "TEXT_SIZE_SCALE"
    private val HOME_SIZE_SCALE = "HOME_SIZE_SCALE"
    private val BOLD_FONT = "BOLD_FONT"
    private val FONT_FAMILY = "FONT_FAMILY"
    private val SHOW_ALPHABET_INDEX = "SHOW_ALPHABET_INDEX"
    private val SHOW_APP_DRAWER_SEARCH = "SHOW_APP_DRAWER_SEARCH"
    private val HOME_APP_SPACING = "HOME_APP_SPACING"
    private val OLED_BLACK = "OLED_BLACK"
    private val TEXT_COLOR_ACCENT = "TEXT_COLOR_ACCENT"
    private val LOCK_HIDDEN_APPS = "LOCK_HIDDEN_APPS"
    private val SHOW_NOTIFICATION_DOTS = "SHOW_NOTIFICATION_DOTS"
    private val WALLPAPER_DIM = "WALLPAPER_DIM"
    private val SHOW_APP_ICONS = "SHOW_APP_ICONS"
    private val SHOW_APP_USAGE_IN_DRAWER = "SHOW_APP_USAGE_IN_DRAWER"
    private val CLOCK_FORMAT = "CLOCK_FORMAT"
    private val MONOCHROME_ICONS = "MONOCHROME_ICONS"
    private val SEARCH_ENGINE = "SEARCH_ENGINE"
    private val APP_DRAWER_SORT_ORDER = "APP_DRAWER_SORT_ORDER"
    private val AUTO_UPDATE = "AUTO_UPDATE"
    private val LAST_UPDATE_CHECK = "LAST_UPDATE_CHECK"
    private val AUTO_OPEN_SINGLE_RESULT = "AUTO_OPEN_SINGLE_RESULT"
    private val SHOW_SCREEN_TIME = "SHOW_SCREEN_TIME"
    private val HIDE_SET_DEFAULT_LAUNCHER = "HIDE_SET_DEFAULT_LAUNCHER"
    private val SCREEN_TIME_LAST_UPDATED = "SCREEN_TIME_LAST_UPDATED"
    private val LAUNCHER_RESTART_TIMESTAMP = "LAUNCHER_RECREATE_TIMESTAMP"
    private val SHOWN_ON_DAY_OF_YEAR = "SHOWN_ON_DAY_OF_YEAR"
    // Home button for recents feature disabled
    // private val HOME_BUTTON_SHOW_RECENTS = "HOME_BUTTON_SHOW_RECENTS"

    private val APP_NAME_1 = "APP_NAME_1"
    private val APP_NAME_2 = "APP_NAME_2"
    private val APP_NAME_3 = "APP_NAME_3"
    private val APP_NAME_4 = "APP_NAME_4"
    private val APP_NAME_5 = "APP_NAME_5"
    private val APP_NAME_6 = "APP_NAME_6"
    private val APP_NAME_7 = "APP_NAME_7"
    private val APP_NAME_8 = "APP_NAME_8"
    private val APP_PACKAGE_1 = "APP_PACKAGE_1"
    private val APP_PACKAGE_2 = "APP_PACKAGE_2"
    private val APP_PACKAGE_3 = "APP_PACKAGE_3"
    private val APP_PACKAGE_4 = "APP_PACKAGE_4"
    private val APP_PACKAGE_5 = "APP_PACKAGE_5"
    private val APP_PACKAGE_6 = "APP_PACKAGE_6"
    private val APP_PACKAGE_7 = "APP_PACKAGE_7"
    private val APP_PACKAGE_8 = "APP_PACKAGE_8"
    private val APP_ACTIVITY_CLASS_NAME_1 = "APP_ACTIVITY_CLASS_NAME_1"
    private val APP_ACTIVITY_CLASS_NAME_2 = "APP_ACTIVITY_CLASS_NAME_2"
    private val APP_ACTIVITY_CLASS_NAME_3 = "APP_ACTIVITY_CLASS_NAME_3"
    private val APP_ACTIVITY_CLASS_NAME_4 = "APP_ACTIVITY_CLASS_NAME_4"
    private val APP_ACTIVITY_CLASS_NAME_5 = "APP_ACTIVITY_CLASS_NAME_5"
    private val APP_ACTIVITY_CLASS_NAME_6 = "APP_ACTIVITY_CLASS_NAME_6"
    private val APP_ACTIVITY_CLASS_NAME_7 = "APP_ACTIVITY_CLASS_NAME_7"
    private val APP_ACTIVITY_CLASS_NAME_8 = "APP_ACTIVITY_CLASS_NAME_8"
    private val APP_USER_1 = "APP_USER_1"
    private val APP_USER_2 = "APP_USER_2"
    private val APP_USER_3 = "APP_USER_3"
    private val APP_USER_4 = "APP_USER_4"
    private val APP_USER_5 = "APP_USER_5"
    private val APP_USER_6 = "APP_USER_6"
    private val APP_USER_7 = "APP_USER_7"
    private val APP_USER_8 = "APP_USER_8"

    private val APP_NAME_SWIPE_LEFT = "APP_NAME_SWIPE_LEFT"
    private val APP_NAME_SWIPE_RIGHT = "APP_NAME_SWIPE_RIGHT"
    private val APP_PACKAGE_SWIPE_LEFT = "APP_PACKAGE_SWIPE_LEFT"
    private val APP_PACKAGE_SWIPE_RIGHT = "APP_PACKAGE_SWIPE_RIGHT"
    private val APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT = "APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT"
    private val APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT = "APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT"
    private val APP_USER_SWIPE_LEFT = "APP_USER_SWIPE_LEFT"
    private val APP_USER_SWIPE_RIGHT = "APP_USER_SWIPE_RIGHT"
    private val CLOCK_APP_PACKAGE = "CLOCK_APP_PACKAGE"
    private val CLOCK_APP_USER = "CLOCK_APP_USER"
    private val CLOCK_APP_CLASS_NAME = "CLOCK_APP_CLASS_NAME"
    private val CALENDAR_APP_PACKAGE = "CALENDAR_APP_PACKAGE"
    private val CALENDAR_APP_USER = "CALENDAR_APP_USER"
    private val CALENDAR_APP_CLASS_NAME = "CALENDAR_APP_CLASS_NAME"
    private val WEATHER_APP_PACKAGE = "WEATHER_APP_PACKAGE"
    private val WEATHER_APP_USER = "WEATHER_APP_USER"
    private val WEATHER_APP_CLASS_NAME = "WEATHER_APP_CLASS_NAME"
    private val SCREEN_TIME_APP_PACKAGE = "SCREEN_TIME_APP_PACKAGE"
    private val SCREEN_TIME_APP_USER = "SCREEN_TIME_APP_USER"
    private val SCREEN_TIME_APP_CLASS_NAME = "SCREEN_TIME_APP_CLASS_NAME"

    private val IS_SHORTCUT_1 = "IS_SHORTCUT_1"
    private val SHORTCUT_ID_1 = "SHORTCUT_ID_1"
    private val IS_SHORTCUT_2 = "IS_SHORTCUT_2"
    private val SHORTCUT_ID_2 = "SHORTCUT_ID_2"
    private val IS_SHORTCUT_3 = "IS_SHORTCUT_3"
    private val SHORTCUT_ID_3 = "SHORTCUT_ID_3"
    private val IS_SHORTCUT_4 = "IS_SHORTCUT_4"
    private val SHORTCUT_ID_4 = "SHORTCUT_ID_4"
    private val IS_SHORTCUT_5 = "IS_SHORTCUT_5"
    private val SHORTCUT_ID_5 = "SHORTCUT_ID_5"
    private val IS_SHORTCUT_6 = "IS_SHORTCUT_6"
    private val SHORTCUT_ID_6 = "SHORTCUT_ID_6"
    private val IS_SHORTCUT_7 = "IS_SHORTCUT_7"
    private val SHORTCUT_ID_7 = "SHORTCUT_ID_7"
    private val IS_SHORTCUT_8 = "IS_SHORTCUT_8"
    private val SHORTCUT_ID_8 = "SHORTCUT_ID_8"

    private val SHORTCUT_ID_SWIPE_LEFT = "SHORTCUT_ID_SWIPE_LEFT"
    private val IS_SHORTCUT_SWIPE_LEFT = "IS_SHORTCUT_SWIPE_LEFT"
    private val SHORTCUT_ID_SWIPE_RIGHT = "SHORTCUT_ID_SWIPE_RIGHT"
    private val IS_SHORTCUT_SWIPE_RIGHT = "IS_SHORTCUT_SWIPE_RIGHT"

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_FILENAME, 0)

    var firstOpen: Boolean
        get() = prefs.getBoolean(FIRST_OPEN, true)
        set(value) = prefs.edit { putBoolean(FIRST_OPEN, value).apply() }

    var firstOpenTime: Long
        get() = prefs.getLong(FIRST_OPEN_TIME, 0L)
        set(value) = prefs.edit { putLong(FIRST_OPEN_TIME, value).apply() }

    var firstSettingsOpen: Boolean
        get() = prefs.getBoolean(FIRST_SETTINGS_OPEN, true)
        set(value) = prefs.edit { putBoolean(FIRST_SETTINGS_OPEN, value).apply() }

    var firstHide: Boolean
        get() = prefs.getBoolean(FIRST_HIDE, true)
        set(value) = prefs.edit { putBoolean(FIRST_HIDE, value).apply() }

    var userState: String
        get() = prefs.getString(USER_STATE, Constants.UserState.START).toString()
        set(value) = prefs.edit { putString(USER_STATE, value).apply() }

    var lockModeOn: Boolean
        get() = prefs.getBoolean(LOCK_MODE, false)
        set(value) = prefs.edit { putBoolean(LOCK_MODE, value).apply() }

    var autoShowKeyboard: Boolean
        get() = prefs.getBoolean(AUTO_SHOW_KEYBOARD, true)
        set(value) = prefs.edit { putBoolean(AUTO_SHOW_KEYBOARD, value).apply() }

    var keyboardMessageShown: Boolean
        get() = prefs.getBoolean(KEYBOARD_MESSAGE, false)
        set(value) = prefs.edit { putBoolean(KEYBOARD_MESSAGE, value).apply() }

    var dailyWallpaper: Boolean
        get() = prefs.getBoolean(DAILY_WALLPAPER, false)
        set(value) = prefs.edit { putBoolean(DAILY_WALLPAPER, value).apply() }

    var dailyWallpaperUrl: String
        get() = prefs.getString(DAILY_WALLPAPER_URL, "").toString()
        set(value) = prefs.edit { putString(DAILY_WALLPAPER_URL, value).apply() }

    var homeAppsNum: Int
        get() = prefs.getInt(HOME_APPS_NUM, 4)
        set(value) = prefs.edit { putInt(HOME_APPS_NUM, value).apply() }

    var homeAlignment: Int
        get() = prefs.getInt(HOME_ALIGNMENT, Gravity.START)
        set(value) = prefs.edit { putInt(HOME_ALIGNMENT, value).apply() }

    var homeBottomAlignment: Boolean
        get() = prefs.getBoolean(HOME_BOTTOM_ALIGNMENT, false)
        set(value) = prefs.edit { putBoolean(HOME_BOTTOM_ALIGNMENT, value).apply() }

    var appLabelAlignment: Int
        get() = prefs.getInt(APP_LABEL_ALIGNMENT, Gravity.START)
        set(value) = prefs.edit { putInt(APP_LABEL_ALIGNMENT, value).apply() }

    var showStatusBar: Boolean
        get() = prefs.getBoolean(STATUS_BAR, false)
        set(value) = prefs.edit { putBoolean(STATUS_BAR, value).apply() }

    var showGoogleSearch: Boolean
        get() = prefs.getBoolean(SHOW_GOOGLE_SEARCH, false)
        set(value) = prefs.edit { putBoolean(SHOW_GOOGLE_SEARCH, value).apply() }

    var showBattery: Boolean
        get() = prefs.getBoolean(SHOW_BATTERY, false)
        set(value) = prefs.edit { putBoolean(SHOW_BATTERY, value).apply() }

    var dateFormat: String
        get() = prefs.getString(DATE_FORMAT, "EEE, d MMM").toString()
        set(value) = prefs.edit { putString(DATE_FORMAT, value).apply() }

    var showWeather: Boolean
        get() = prefs.getBoolean(SHOW_WEATHER, false)
        set(value) = prefs.edit { putBoolean(SHOW_WEATHER, value).apply() }

    var weatherFormat: Int
        get() = prefs.getInt(WEATHER_FORMAT, 1)
        set(value) = prefs.edit { putInt(WEATHER_FORMAT, value).apply() }

    var weatherUnit: Int
        get() = prefs.getInt(WEATHER_UNIT, 0)
        set(value) = prefs.edit { putInt(WEATHER_UNIT, value).apply() }

    var showWeatherIcon: Boolean
        get() = prefs.getBoolean(WEATHER_SHOW_ICON, true)
        set(value) = prefs.edit { putBoolean(WEATHER_SHOW_ICON, value).apply() }

    var weatherCache: String
        get() = prefs.getString(WEATHER_CACHE, "").toString()
        set(value) = prefs.edit { putString(WEATHER_CACHE, value).apply() }

    var weatherLastUpdated: Long
        get() = prefs.getLong(WEATHER_LAST_UPDATED, 0L)
        set(value) = prefs.edit { putLong(WEATHER_LAST_UPDATED, value).apply() }

    var dateTimeVisibility: Int
        get() = prefs.getInt(DATE_TIME_VISIBILITY, Constants.DateTime.ON)
        set(value) = prefs.edit { putInt(DATE_TIME_VISIBILITY, value).apply() }

    var swipeLeftEnabled: Boolean
        get() = prefs.getBoolean(SWIPE_LEFT_ENABLED, true)
        set(value) = prefs.edit { putBoolean(SWIPE_LEFT_ENABLED, value).apply() }

    var swipeRightEnabled: Boolean
        get() = prefs.getBoolean(SWIPE_RIGHT_ENABLED, true)
        set(value) = prefs.edit { putBoolean(SWIPE_RIGHT_ENABLED, value).apply() }

    var swipeDownAction: Int
        get() = prefs.getInt(SWIPE_DOWN_ACTION, Constants.SwipeDownAction.NOTIFICATIONS)
        set(value) = prefs.edit { putInt(SWIPE_DOWN_ACTION, value).apply() }

    var appTheme: Int
        get() = prefs.getInt(APP_THEME, AppCompatDelegate.MODE_NIGHT_YES)
        set(value) = prefs.edit { putInt(APP_THEME, value).apply() }

    var textSizeScale: Float
        get() = prefs.getFloat(TEXT_SIZE_SCALE, 1.0f)
        set(value) {
            freezeHomeSizeIfNeeded()
            prefs.edit(commit = true) { putFloat(TEXT_SIZE_SCALE, value) }
        }

    var homeSizeScale: Float
        get() {
            freezeHomeSizeIfNeeded()
            return prefs.getFloat(HOME_SIZE_SCALE, 1.0f)
        }
        set(value) = prefs.edit(commit = true) { putFloat(HOME_SIZE_SCALE, value) }

    // Home size used to follow text size until it was saved on its own.
    private fun freezeHomeSizeIfNeeded() {
        if (!prefs.contains(HOME_SIZE_SCALE))
            prefs.edit(commit = true) { putFloat(HOME_SIZE_SCALE, textSizeScale) }
    }

    var boldFont: Boolean
        get() = prefs.getBoolean(BOLD_FONT, false)
        set(value) = prefs.edit { putBoolean(BOLD_FONT, value).apply() }

    var fontFamily: Int
        get() = prefs.getInt(FONT_FAMILY, Constants.FontFamily.LIGHT)
        set(value) = prefs.edit { putInt(FONT_FAMILY, value).apply() }

    var showAlphabetIndex: Boolean
        get() = prefs.getBoolean(SHOW_ALPHABET_INDEX, true)
        set(value) = prefs.edit { putBoolean(SHOW_ALPHABET_INDEX, value).apply() }

    var showAppDrawerSearch: Boolean
        get() = prefs.getBoolean(SHOW_APP_DRAWER_SEARCH, true)
        set(value) = prefs.edit { putBoolean(SHOW_APP_DRAWER_SEARCH, value).apply() }

    var homeAppSpacing: Int
        get() = prefs.getInt(HOME_APP_SPACING, 1)
        set(value) = prefs.edit { putInt(HOME_APP_SPACING, value).apply() }

    var oledBlack: Boolean
        get() = prefs.getBoolean(OLED_BLACK, false)
        set(value) = prefs.edit { putBoolean(OLED_BLACK, value).apply() }

    var textColorAccent: Int
        get() = prefs.getInt(TEXT_COLOR_ACCENT, 0)
        set(value) = prefs.edit { putInt(TEXT_COLOR_ACCENT, value).apply() }

    var lockHiddenApps: Boolean
        get() = prefs.getBoolean(LOCK_HIDDEN_APPS, false)
        set(value) = prefs.edit { putBoolean(LOCK_HIDDEN_APPS, value).apply() }

    var showNotificationDots: Boolean
        get() = prefs.getBoolean(SHOW_NOTIFICATION_DOTS, false)
        set(value) = prefs.edit { putBoolean(SHOW_NOTIFICATION_DOTS, value).apply() }

    var wallpaperDim: Int
        get() = prefs.getInt(WALLPAPER_DIM, 0)
        set(value) = prefs.edit { putInt(WALLPAPER_DIM, value).apply() }

    var showAppIcons: Boolean
        get() = prefs.getBoolean(SHOW_APP_ICONS, false)
        set(value) = prefs.edit { putBoolean(SHOW_APP_ICONS, value).apply() }

    var showAppUsageInDrawer: Boolean
        get() = prefs.getBoolean(SHOW_APP_USAGE_IN_DRAWER, false)
        set(value) = prefs.edit { putBoolean(SHOW_APP_USAGE_IN_DRAWER, value).apply() }

    var clockFormat: Int
        get() = prefs.getInt(CLOCK_FORMAT, 0)
        set(value) = prefs.edit { putInt(CLOCK_FORMAT, value).apply() }

    var monochromeIcons: Boolean
        get() = prefs.getBoolean(MONOCHROME_ICONS, true)
        set(value) = prefs.edit { putBoolean(MONOCHROME_ICONS, value).apply() }

    var searchEngine: Int
        get() = prefs.getInt(SEARCH_ENGINE, 0)
        set(value) = prefs.edit { putInt(SEARCH_ENGINE, value).apply() }

    var appDrawerSortOrder: Int
        get() = prefs.getInt(APP_DRAWER_SORT_ORDER, 0)
        set(value) = prefs.edit { putInt(APP_DRAWER_SORT_ORDER, value).apply() }

    var autoUpdate: Boolean
        get() = prefs.getBoolean(AUTO_UPDATE, true)
        set(value) = prefs.edit { putBoolean(AUTO_UPDATE, value).apply() }

    var lastUpdateCheck: Long
        get() = prefs.getLong(LAST_UPDATE_CHECK, 0L)
        set(value) = prefs.edit { putLong(LAST_UPDATE_CHECK, value).apply() }

    var autoOpenSingleResult: Boolean
        get() = prefs.getBoolean(AUTO_OPEN_SINGLE_RESULT, true)
        set(value) = prefs.edit { putBoolean(AUTO_OPEN_SINGLE_RESULT, value).apply() }

    var showScreenTime: Boolean
        get() = prefs.getBoolean(SHOW_SCREEN_TIME, true)
        set(value) = prefs.edit { putBoolean(SHOW_SCREEN_TIME, value).apply() }

    var hideSetDefaultLauncher: Boolean
        get() = prefs.getBoolean(HIDE_SET_DEFAULT_LAUNCHER, false)
        set(value) = prefs.edit { putBoolean(HIDE_SET_DEFAULT_LAUNCHER, value).apply() }

    var screenTimeLastUpdated: Long
        get() = prefs.getLong(SCREEN_TIME_LAST_UPDATED, 0L)
        set(value) = prefs.edit { putLong(SCREEN_TIME_LAST_UPDATED, value).apply() }

    var launcherRestartTimestamp: Long
        get() = prefs.getLong(LAUNCHER_RESTART_TIMESTAMP, 0L)
        set(value) = prefs.edit { putLong(LAUNCHER_RESTART_TIMESTAMP, value).apply() }

    var shownOnDayOfYear: Int
        get() = prefs.getInt(SHOWN_ON_DAY_OF_YEAR, 0)
        set(value) = prefs.edit { putInt(SHOWN_ON_DAY_OF_YEAR, value).apply() }

    // Home button for recents feature disabled
    // var homeButtonShowRecents: Boolean
    //     get() = prefs.getBoolean(HOME_BUTTON_SHOW_RECENTS, false)
    //     set(value) = prefs.edit { putBoolean(HOME_BUTTON_SHOW_RECENTS, value).apply() }

    var hiddenApps: MutableSet<String>
        get() = prefs.getStringSet(HIDDEN_APPS, mutableSetOf()) as MutableSet<String>
        set(value) = prefs.edit { putStringSet(HIDDEN_APPS, value).apply() }

    var hiddenAppsUpdated: Boolean
        get() = prefs.getBoolean(HIDDEN_APPS_UPDATED, false)
        set(value) = prefs.edit { putBoolean(HIDDEN_APPS_UPDATED, value).apply() }

    var toShowHintCounter: Int
        get() = prefs.getInt(SHOW_HINT_COUNTER, 1)
        set(value) = prefs.edit { putInt(SHOW_HINT_COUNTER, value).apply() }

    var aboutClicked: Boolean
        get() = prefs.getBoolean(ABOUT_CLICKED, false)
        set(value) = prefs.edit { putBoolean(ABOUT_CLICKED, value).apply() }

    var rateClicked: Boolean
        get() = prefs.getBoolean(RATE_CLICKED, false)
        set(value) = prefs.edit { putBoolean(RATE_CLICKED, value).apply() }

    var wallpaperMsgShown: Boolean
        get() = prefs.getBoolean(WALLPAPER_MSG_SHOWN, false)
        set(value) = prefs.edit { putBoolean(WALLPAPER_MSG_SHOWN, value).apply() }

    var shareShownTime: Long
        get() = prefs.getLong(SHARE_SHOWN_TIME, 0L)
        set(value) = prefs.edit { putLong(SHARE_SHOWN_TIME, value).apply() }

    var appName1: String
        get() = prefs.getString(APP_NAME_1, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_1, value).apply() }

    var appName2: String
        get() = prefs.getString(APP_NAME_2, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_2, value).apply() }

    var appName3: String
        get() = prefs.getString(APP_NAME_3, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_3, value).apply() }

    var appName4: String
        get() = prefs.getString(APP_NAME_4, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_4, value).apply() }

    var appName5: String
        get() = prefs.getString(APP_NAME_5, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_5, value).apply() }

    var appName6: String
        get() = prefs.getString(APP_NAME_6, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_6, value).apply() }

    var appName7: String
        get() = prefs.getString(APP_NAME_7, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_7, value).apply() }

    var appName8: String
        get() = prefs.getString(APP_NAME_8, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_8, value).apply() }

    var appPackage1: String
        get() = prefs.getString(APP_PACKAGE_1, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_1, value).apply() }

    var appPackage2: String
        get() = prefs.getString(APP_PACKAGE_2, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_2, value).apply() }

    var appPackage3: String
        get() = prefs.getString(APP_PACKAGE_3, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_3, value).apply() }

    var appPackage4: String
        get() = prefs.getString(APP_PACKAGE_4, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_4, value).apply() }

    var appPackage5: String
        get() = prefs.getString(APP_PACKAGE_5, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_5, value).apply() }

    var appPackage6: String
        get() = prefs.getString(APP_PACKAGE_6, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_6, value).apply() }

    var appPackage7: String
        get() = prefs.getString(APP_PACKAGE_7, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_7, value).apply() }

    var appPackage8: String
        get() = prefs.getString(APP_PACKAGE_8, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_8, value).apply() }

    var appActivityClassName1: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_1, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_1, value).apply() }

    var appActivityClassName2: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_2, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_2, value).apply() }

    var appActivityClassName3: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_3, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_3, value).apply() }

    var appActivityClassName4: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_4, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_4, value).apply() }

    var appActivityClassName5: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_5, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_5, value).apply() }

    var appActivityClassName6: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_6, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_6, value).apply() }

    var appActivityClassName7: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_7, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_7, value).apply() }

    var appActivityClassName8: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_8, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_8, value).apply() }

    var appUser1: String
        get() = prefs.getString(APP_USER_1, "").toString()
        set(value) = prefs.edit { putString(APP_USER_1, value).apply() }

    var appUser2: String
        get() = prefs.getString(APP_USER_2, "").toString()
        set(value) = prefs.edit { putString(APP_USER_2, value).apply() }

    var appUser3: String
        get() = prefs.getString(APP_USER_3, "").toString()
        set(value) = prefs.edit { putString(APP_USER_3, value).apply() }

    var appUser4: String
        get() = prefs.getString(APP_USER_4, "").toString()
        set(value) = prefs.edit { putString(APP_USER_4, value).apply() }

    var appUser5: String
        get() = prefs.getString(APP_USER_5, "").toString()
        set(value) = prefs.edit { putString(APP_USER_5, value).apply() }

    var appUser6: String
        get() = prefs.getString(APP_USER_6, "").toString()
        set(value) = prefs.edit { putString(APP_USER_6, value).apply() }

    var appUser7: String
        get() = prefs.getString(APP_USER_7, "").toString()
        set(value) = prefs.edit { putString(APP_USER_7, value).apply() }

    var appUser8: String
        get() = prefs.getString(APP_USER_8, "").toString()
        set(value) = prefs.edit { putString(APP_USER_8, value).apply() }

    var appNameSwipeLeft: String
        get() = prefs.getString(APP_NAME_SWIPE_LEFT, "Camera").toString()
        set(value) = prefs.edit { putString(APP_NAME_SWIPE_LEFT, value).apply() }

    var appNameSwipeRight: String
        get() = prefs.getString(APP_NAME_SWIPE_RIGHT, "Phone").toString()
        set(value) = prefs.edit { putString(APP_NAME_SWIPE_RIGHT, value).apply() }

    var appPackageSwipeLeft: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_LEFT, value).apply() }

    var appActivityClassNameSwipeLeft: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT, value).apply() }

    var appPackageSwipeRight: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_RIGHT, value).apply() }

    var appActivityClassNameRight: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT, value).apply() }

    var appUserSwipeLeft: String
        get() = prefs.getString(APP_USER_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_USER_SWIPE_LEFT, value).apply() }

    var appUserSwipeRight: String
        get() = prefs.getString(APP_USER_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_USER_SWIPE_RIGHT, value).apply() }

    var clockAppPackage: String
        get() = prefs.getString(CLOCK_APP_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(CLOCK_APP_PACKAGE, value).apply() }

    var clockAppUser: String
        get() = prefs.getString(CLOCK_APP_USER, "").toString()
        set(value) = prefs.edit { putString(CLOCK_APP_USER, value).apply() }

    var clockAppClassName: String?
        get() = prefs.getString(CLOCK_APP_CLASS_NAME, "").toString()
        set(value) = prefs.edit { putString(CLOCK_APP_CLASS_NAME, value).apply() }

    var calendarAppPackage: String
        get() = prefs.getString(CALENDAR_APP_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_PACKAGE, value).apply() }

    var calendarAppUser: String
        get() = prefs.getString(CALENDAR_APP_USER, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_USER, value).apply() }

    var calendarAppClassName: String?
        get() = prefs.getString(CALENDAR_APP_CLASS_NAME, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_CLASS_NAME, value).apply() }

    var weatherAppPackage: String
        get() = prefs.getString(WEATHER_APP_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(WEATHER_APP_PACKAGE, value).apply() }

    var weatherAppUser: String
        get() = prefs.getString(WEATHER_APP_USER, "").toString()
        set(value) = prefs.edit { putString(WEATHER_APP_USER, value).apply() }

    var weatherAppClassName: String?
        get() = prefs.getString(WEATHER_APP_CLASS_NAME, "").toString()
        set(value) = prefs.edit { putString(WEATHER_APP_CLASS_NAME, value).apply() }

    var screenTimeAppPackage: String
        get() = prefs.getString(SCREEN_TIME_APP_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(SCREEN_TIME_APP_PACKAGE, value).apply() }

    var screenTimeAppUser: String
        get() = prefs.getString(SCREEN_TIME_APP_USER, "").toString()
        set(value) = prefs.edit { putString(SCREEN_TIME_APP_USER, value).apply() }

    var screenTimeAppClassName: String?
        get() = prefs.getString(SCREEN_TIME_APP_CLASS_NAME, "").toString()
        set(value) = prefs.edit { putString(SCREEN_TIME_APP_CLASS_NAME, value).apply() }

    var isShortcut1: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_1, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_1, value) }

    var shortcutId1: String
        get() = prefs.getString(SHORTCUT_ID_1, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_1, value) }

    var isShortcut2: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_2, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_2, value) }

    var shortcutId2: String
        get() = prefs.getString(SHORTCUT_ID_2, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_2, value) }

    var isShortcut3: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_3, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_3, value) }

    var shortcutId3: String
        get() = prefs.getString(SHORTCUT_ID_3, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_3, value) }

    var isShortcut4: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_4, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_4, value) }

    var shortcutId4: String
        get() = prefs.getString(SHORTCUT_ID_4, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_4, value) }

    var isShortcut5: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_5, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_5, value) }

    var shortcutId5: String
        get() = prefs.getString(SHORTCUT_ID_5, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_5, value) }

    var isShortcut6: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_6, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_6, value) }

    var shortcutId6: String
        get() = prefs.getString(SHORTCUT_ID_6, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_6, value) }

    var isShortcut7: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_7, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_7, value) }

    var shortcutId7: String
        get() = prefs.getString(SHORTCUT_ID_7, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_7, value) }

    var isShortcut8: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_8, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_8, value) }

    var shortcutId8: String
        get() = prefs.getString(SHORTCUT_ID_8, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_8, value) }

    var shortcutIdSwipeLeft: String
        get() = prefs.getString(SHORTCUT_ID_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_SWIPE_LEFT, value) }

    var isShortcutSwipeLeft: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_SWIPE_LEFT, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_SWIPE_LEFT, value) }

    var shortcutIdSwipeRight: String
        get() = prefs.getString(SHORTCUT_ID_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_SWIPE_RIGHT, value) }

    var isShortcutSwipeRight: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_SWIPE_RIGHT, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_SWIPE_RIGHT, value) }

    fun getAppName(location: Int): String = prefs.getString("APP_NAME_$location", "").toString()

    fun setAppName(location: Int, name: String) = prefs.edit { putString("APP_NAME_$location", name) }

    fun getAppPackage(location: Int): String = prefs.getString("APP_PACKAGE_$location", "").toString()

    fun setAppPackage(location: Int, pkg: String) = prefs.edit { putString("APP_PACKAGE_$location", pkg) }

    fun getAppActivityClassName(location: Int): String =
        prefs.getString("APP_ACTIVITY_CLASS_NAME_$location", "").toString()

    fun getAppUser(location: Int): String = prefs.getString("APP_USER_$location", "").toString()

    fun setAppUser(location: Int, user: String) = prefs.edit { putString("APP_USER_$location", user) }

    fun getShortcutId(location: Int): String = prefs.getString("SHORTCUT_ID_$location", "").toString()

    fun setShortcutId(location: Int, id: String) = prefs.edit { putString("SHORTCUT_ID_$location", id) }

    fun getIsShortcut(location: Int): Boolean = prefs.getBoolean("IS_SHORTCUT_$location", false)

    fun setIsShortcut(location: Int, isShortcut: Boolean) = prefs.edit { putBoolean("IS_SHORTCUT_$location", isShortcut) }

    fun setAppActivityClassName(location: Int, activityClassName: String) {
        prefs.edit { putString("APP_ACTIVITY_CLASS_NAME_$location", activityClassName) }
    }

    fun updateAppActivityClassName(packageName: String, activityClassName: String) {
        for (i in 1..12) {
            if (getAppPackage(i) == packageName) setAppActivityClassName(i, activityClassName)
        }
        if (clockAppPackage == packageName) clockAppClassName = activityClassName
        if (calendarAppPackage == packageName) calendarAppClassName = activityClassName
        if (weatherAppPackage == packageName) weatherAppClassName = activityClassName
        if (screenTimeAppPackage == packageName) screenTimeAppClassName = activityClassName
        if (appPackageSwipeLeft == packageName) appActivityClassNameSwipeLeft = activityClassName
        if (appPackageSwipeRight == packageName) appActivityClassNameRight = activityClassName
    }

    fun getAppRenameLabel(appPackage: String): String = prefs.getString(appPackage, "").toString()

    fun setAppRenameLabel(appPackage: String, renameLabel: String) = prefs.edit { putString(appPackage, renameLabel) }

    data class HomeFolderApp(
        val name: String,
        val appPackage: String,
        val activityClassName: String,
        val user: String,
    )

    private fun folderKey(location: Int) = "HOME_FOLDER_APPS_$location"

    fun isFolder(location: Int): Boolean = getFolderApps(location).isNotEmpty()

    fun isHomeSlotPopulated(location: Int): Boolean =
        getAppName(location).isNotEmpty() || isFolder(location)

    fun nextFreeHomeAppSlot(): Int? =
        (1..12).firstOrNull { !isHomeSlotPopulated(it) }

    fun isPinnedOnHome(
        packageName: String,
        user: String,
        isShortcut: Boolean = false,
        shortcutId: String = "",
    ): Boolean = (1..12).any { location ->
        homeLocationContains(location, packageName, user, isShortcut, shortcutId)
    }

    fun pinToHome(
        name: String,
        packageName: String,
        activityClassName: String,
        user: String,
        isShortcut: Boolean = false,
        shortcutId: String = "",
    ): Boolean {
        val slot = nextFreeHomeAppSlot() ?: return false
        setFolderApps(slot, emptyList())
        setAppName(slot, name)
        setAppPackage(slot, packageName)
        setAppActivityClassName(slot, activityClassName)
        setAppUser(slot, user)
        setIsShortcut(slot, isShortcut)
        setShortcutId(slot, shortcutId)
        return true
    }

    fun removeFromHome(
        packageName: String,
        user: String,
        isShortcut: Boolean = false,
        shortcutId: String = "",
    ) {
        for (location in 1..12) {
            if (isShortcut) {
                if (getIsShortcut(location)
                    && getAppPackage(location) == packageName
                    && getAppUser(location) == user
                    && getShortcutId(location) == shortcutId
                ) {
                    clearHomeApp(location)
                }
                continue
            }
            if (isFolder(location)) {
                val remaining = getFolderApps(location).filterNot {
                    it.appPackage == packageName && it.user == user
                }
                when {
                    remaining.size == getFolderApps(location).size -> {}
                    remaining.isEmpty() -> clearHomeApp(location)
                    remaining.size == 1 -> {
                        val only = remaining.first()
                        setFolderApps(location, emptyList())
                        setAppName(location, only.name)
                        setAppPackage(location, only.appPackage)
                        setAppActivityClassName(location, only.activityClassName)
                        setAppUser(location, only.user)
                        setIsShortcut(location, false)
                        setShortcutId(location, "")
                    }
                    else -> setFolderApps(location, remaining)
                }
            } else if (!getIsShortcut(location)
                && getAppPackage(location) == packageName
                && getAppUser(location) == user
            ) {
                clearHomeApp(location)
            }
        }
        compactHomeApps()
    }

    fun applyRenameToHome(packageName: String, user: String, newName: String, shortcutId: String = "") {
        for (location in 1..12) {
            if (shortcutId.isNotEmpty()) {
                if (getIsShortcut(location)
                    && getAppPackage(location) == packageName
                    && getAppUser(location) == user
                    && getShortcutId(location) == shortcutId
                ) {
                    setAppName(location, newName)
                }
                continue
            }
            if (isFolder(location)) {
                val apps = getFolderApps(location)
                var changed = false
                val updated = apps.map { app ->
                    if (app.appPackage == packageName && app.user == user) {
                        changed = true
                        app.copy(name = newName)
                    } else app
                }
                if (changed) setFolderApps(location, updated)
            } else if (!getIsShortcut(location)
                && getAppPackage(location) == packageName
                && getAppUser(location) == user
            ) {
                setAppName(location, newName)
            }
        }
    }

    fun homeFolders(): List<Pair<Int, String>> =
        (1..12).filter { isFolder(it) }.map { it to getAppName(it) }

    fun addAppToFolder(location: Int, app: HomeFolderApp) {
        val folderApps = getFolderApps(location)
        if (folderApps.isEmpty() && getAppPackage(location).isNotEmpty() && !getIsShortcut(location)) {
            folderApps.add(
                HomeFolderApp(
                    name = getAppName(location),
                    appPackage = getAppPackage(location),
                    activityClassName = getAppActivityClassName(location),
                    user = getAppUser(location),
                )
            )
        }
        if (folderApps.none { it.appPackage == app.appPackage && it.user == app.user }) {
            folderApps.add(app)
        }
        if (getAppName(location).isEmpty()) setAppName(location, app.name)
        if (getAppPackage(location).isEmpty()) {
            setAppPackage(location, app.appPackage)
            setAppActivityClassName(location, app.activityClassName)
            setAppUser(location, app.user)
        }
        setFolderApps(location, folderApps)
    }

    fun createFolderWithApp(folderName: String, app: HomeFolderApp): Boolean {
        val slot = nextFreeHomeAppSlot() ?: return false
        setAppName(slot, folderName)
        setAppPackage(slot, app.appPackage)
        setAppActivityClassName(slot, app.activityClassName)
        setAppUser(slot, app.user)
        setIsShortcut(slot, false)
        setShortcutId(slot, "")
        setFolderApps(slot, listOf(app))
        return true
    }

    private fun homeLocationContains(
        location: Int,
        packageName: String,
        user: String,
        isShortcut: Boolean,
        shortcutId: String,
    ): Boolean {
        if (isShortcut) {
            return getIsShortcut(location)
                && getAppPackage(location) == packageName
                && getAppUser(location) == user
                && getShortcutId(location) == shortcutId
        }
        if (isFolder(location)) {
            return getFolderApps(location).any { it.appPackage == packageName && it.user == user }
        }
        return !getIsShortcut(location)
            && getAppPackage(location) == packageName
            && getAppUser(location) == user
            && getAppPackage(location).isNotEmpty()
    }

    fun clearHomeApp(location: Int) {
        setAppName(location, "")
        setAppPackage(location, "")
        setAppUser(location, "")
        setAppActivityClassName(location, "")
        setIsShortcut(location, false)
        setShortcutId(location, "")
        setFolderApps(location, emptyList())
    }

    fun swapHomeApps(a: Int, b: Int) {
        if (a == b || a !in 1..12 || b !in 1..12) return
        val aName = getAppName(a); val aPkg = getAppPackage(a); val aUser = getAppUser(a)
        val aCls = getAppActivityClassName(a) ?: ""; val aShort = getIsShortcut(a)
        val aShortId = getShortcutId(a); val aFolder = getFolderApps(a)

        setAppName(a, getAppName(b)); setAppPackage(a, getAppPackage(b)); setAppUser(a, getAppUser(b))
        setAppActivityClassName(a, getAppActivityClassName(b) ?: ""); setIsShortcut(a, getIsShortcut(b))
        setShortcutId(a, getShortcutId(b)); setFolderApps(a, getFolderApps(b))

        setAppName(b, aName); setAppPackage(b, aPkg); setAppUser(b, aUser)
        setAppActivityClassName(b, aCls); setIsShortcut(b, aShort)
        setShortcutId(b, aShortId); setFolderApps(b, aFolder)
    }

    fun compactHomeApps() {
        var write = 1
        for (read in 1..12) {
            if (isHomeSlotPopulated(read)) {
                if (write != read) {
                    swapHomeApps(write, read)
                    clearHomeApp(read)
                }
                write++
            }
        }
        homeAppsNum = write - 1
    }

    fun getFolderApps(location: Int): MutableList<HomeFolderApp> {
        val raw = prefs.getString(folderKey(location), "") ?: ""
        if (raw.isBlank()) return mutableListOf()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<HomeFolderApp>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    HomeFolderApp(
                        name = obj.optString("name"),
                        appPackage = obj.optString("pkg"),
                        activityClassName = obj.optString("cls"),
                        user = obj.optString("user"),
                    )
                )
            }
            list
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun setFolderApps(location: Int, apps: List<HomeFolderApp>) {
        if (apps.isEmpty()) {
            prefs.edit { remove(folderKey(location)) }
            return
        }
        val arr = JSONArray()
        apps.forEach { app ->
            arr.put(
                JSONObject().apply {
                    put("name", app.name)
                    put("pkg", app.appPackage)
                    put("cls", app.activityClassName)
                    put("user", app.user)
                }
            )
        }
        prefs.edit { putString(folderKey(location), arr.toString()) }
    }

    fun exportToJson(): String {
        val root = JSONObject()
        for ((key, value) in prefs.all) {
            if (value == null) continue
            val entry = JSONObject()
            when (value) {
                is Boolean -> {
                    entry.put("type", "boolean")
                    entry.put("value", value)
                }
                is Int -> {
                    entry.put("type", "int")
                    entry.put("value", value)
                }
                is Long -> {
                    entry.put("type", "long")
                    entry.put("value", value)
                }
                is Float -> {
                    entry.put("type", "float")
                    entry.put("value", value.toDouble())
                }
                is String -> {
                    entry.put("type", "string")
                    entry.put("value", value)
                }
                is Set<*> -> {
                    entry.put("type", "string_set")
                    val arr = JSONArray()
                    value.filterIsInstance<String>().forEach { arr.put(it) }
                    entry.put("value", arr)
                }
            }
            if (entry.has("type")) root.put(key, entry)
        }
        return root.toString(2)
    }

    fun importFromJson(json: String): Boolean {
        return try {
            val root = JSONObject(json)
            prefs.edit {
                clear()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val entry = root.optJSONObject(key) ?: continue
                    when (entry.optString("type")) {
                        "boolean" -> putBoolean(key, entry.getBoolean("value"))
                        "int" -> putInt(key, entry.getInt("value"))
                        "long" -> putLong(key, entry.getLong("value"))
                        "float" -> putFloat(key, entry.getDouble("value").toFloat())
                        "string" -> putString(key, entry.getString("value"))
                        "string_set" -> {
                            val arr = entry.getJSONArray("value")
                            val set = mutableSetOf<String>()
                            for (i in 0 until arr.length()) set.add(arr.getString(i))
                            putStringSet(key, set)
                        }
                    }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}