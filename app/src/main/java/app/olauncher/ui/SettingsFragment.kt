package app.olauncher.ui

import android.app.Activity
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import app.olauncher.BuildConfig
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import app.olauncher.databinding.DialogTextSizeBinding
import app.olauncher.databinding.FragmentSettingsBinding
import app.olauncher.helper.applySafeDrawingInsets
import app.olauncher.helper.appUsagePermissionGranted
import app.olauncher.helper.createDialog
import app.olauncher.helper.getColorFromAttr
import app.olauncher.helper.hideStatusBar
import app.olauncher.helper.isAccessServiceEnabled
import app.olauncher.helper.isDarkThemeOn
import app.olauncher.helper.isEinkDisplay
import app.olauncher.helper.isOlauncherDefault
import app.olauncher.helper.isTablet
import app.olauncher.helper.openAppInfo
import app.olauncher.helper.openUrl
import app.olauncher.helper.setPlainWallpaper
import app.olauncher.helper.OlDialog
import app.olauncher.helper.ReleaseInfo
import app.olauncher.helper.UpdateCheckStatus
import app.olauncher.helper.UpdateHelper
import app.olauncher.helper.showMessageDialog
import app.olauncher.helper.showPopupMenu
import app.olauncher.helper.showStatusBar
import app.olauncher.helper.showToast
import app.olauncher.listener.DeviceAdmin
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import org.xmlpull.v1.XmlPullParser
import java.util.Date
import java.util.Locale

// Weather display formats: menu id to label. Ids match Prefs.weatherFormat, see WeatherHelper.
private val weatherFormats = listOf(
    1 to R.string.weather_temp,
    3 to R.string.weather_cond_temp,
    4 to R.string.weather_temp_humidity,
    5 to R.string.weather_minmax,
    7 to R.string.weather_temp_minmax,
)

class SettingsFragment : BaseFragment(), View.OnClickListener, View.OnLongClickListener {

    private lateinit var prefs: Prefs
    private lateinit var viewModel: MainViewModel
    private lateinit var deviceManager: DevicePolicyManager
    private lateinit var componentName: ComponentName

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private var dialog: OlDialog? = null
    private var pendingAuthAction: (() -> Unit)? = null

    private val confirmCredentialLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                pendingAuthAction?.invoke()
            }
            pendingAuthAction = null
        }

    private val enableAdminLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK)
                prefs.lockModeOn = true
            populateLockSettings()
        }

    private var pendingWeatherFormat: Int? = null
    private val weatherPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val format = pendingWeatherFormat ?: return@registerForActivityResult
            pendingWeatherFormat = null
            if (granted) applyWeatherFormat(format)
            else requireContext().showToast(getString(R.string.weather_location_permission))
        }

    private val exportBackupLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                requireContext().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(prefs.exportToJson().toByteArray(Charsets.UTF_8))
                }
                requireContext().showToast(R.string.backup_saved)
            } catch (e: Exception) {
                e.printStackTrace()
                requireContext().showToast(R.string.backup_failed)
            }
        }

    private val importBackupLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                val json = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (json != null && prefs.importFromJson(json)) {
                    requireContext().showToast(R.string.backup_restored)
                    requireActivity().recreate()
                } else {
                    requireContext().showToast(R.string.backup_failed)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                requireContext().showToast(R.string.backup_failed)
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())
        viewModel = activity?.run {
            ViewModelProvider(this)[MainViewModel::class.java]
        } ?: throw Exception("Invalid Activity")
        viewModel.isOlauncherDefault()

        deviceManager = requireContext().getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        componentName = ComponentName(requireContext(), DeviceAdmin::class.java)
        checkAdminPermission()

        populateKeyboardText()
        populateScreenTimeOnOff()
        populateLockSettings()
        // Home button for recents feature disabled
        // populateHomeButtonRecents()
        populateWallpaperText()
        populateWallpaperDim()
        populateAppThemeText()
        populateLanguageText()
        populateAutoUpdate()
        populateOledBlack()
        populateTextColor()
        populateTextSize()
        populateBoldFont()
        populateFontFamily()
        populateAlignment()
        populateHomeAppSpacing()
        populateAppListAlignment()
        populateAppDrawerSort()
        populateAlphabetIndex()
        populateAppDrawerSearch()
        populateAutoOpenSingleResult()
        populateNotificationDots()
        populateAppIcons()
        populateMonochromeIcons()
        populateAppUsageDrawer()
        populateGoogleSearch()
        populateSearchEngine()
        populateBattery()
        populateWeather()
        populateWeatherIcon()
        populateWeatherUnit()
        populateDateFormat()
        populateClockFormat()
        populateStatusBar()
        populateDateTime()
        populateSwipeApps()
        populateSwipeDownAction()
        populateLockHiddenApps()
        initCollapsibleSections()
        initClickListeners()
        expandSettingsRowHitTargets(binding.scrollLayout)
        initObservers()
        binding.mainActivityLayout.applySafeDrawingInsets()
    }

    /** Lets a tap on a settings label activate the same control as the value on the right. */
    private fun expandSettingsRowHitTargets(root: View) {
        if (root !is ViewGroup) return
        for (index in 0 until root.childCount) {
            expandSettingsRowHitTargets(root.getChildAt(index))
        }
        if (root is LinearLayout && root.orientation == LinearLayout.HORIZONTAL) {
            val action = (0 until root.childCount)
                .map { root.getChildAt(it) }
                .firstOrNull { it.isClickable && it.id != View.NO_ID }
                ?: return
            root.isClickable = true
            root.isFocusable = true
            root.setOnClickListener { action.performClick() }
        }
    }

    private fun initCollapsibleSections() {
        setupSection(binding.sectionHomeHeader, binding.sectionHomeContent, binding.sectionHomeIndicator)
        setupSection(binding.sectionAppDrawerHeader, binding.sectionAppDrawerContent, binding.sectionAppDrawerIndicator)
        setupSection(binding.sectionAppearanceHeader, binding.sectionAppearanceContent, binding.sectionAppearanceIndicator)
        setupSection(binding.sectionGesturesHeader, binding.sectionGesturesContent, binding.sectionGesturesIndicator)
        setupSection(binding.sectionAdvancedHeader, binding.sectionAdvancedContent, binding.sectionAdvancedIndicator)
    }

    private fun setupSection(header: View, content: View, indicator: android.widget.TextView) {
        header.setOnClickListener {
            val expand = content.visibility != View.VISIBLE
            content.visibility = if (expand) View.VISIBLE else View.GONE
            indicator.text = if (expand) "−" else "+"
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.olauncherHiddenApps -> showHiddenApps()
            R.id.backupSettings -> exportBackupLauncher.launch("olauncher_backup.json")
            R.id.restoreSettings -> importBackupLauncher.launch(arrayOf("application/json", "*/*"))
            R.id.checkUpdates -> checkForUpdates()
            R.id.autoUpdateToggle -> toggleAutoUpdate()
            R.id.screenTimeOnOff -> toggleScreenTime()
            R.id.appInfo -> openAppInfo(requireContext(), Process.myUserHandle(), BuildConfig.APPLICATION_ID)
            R.id.setLauncher -> viewModel.resetLauncherLiveData.call()
            R.id.toggleLock -> toggleLockMode()
            // Home button for recents feature disabled
            // R.id.homeButtonRecents -> toggleHomeButtonRecents()
            R.id.autoShowKeyboard -> toggleKeyboardText()
            R.id.homeAppsNum -> {
                viewModel.enterEditMode.call()
                findNavController().popBackStack(R.id.mainFragment, false)
            }
            R.id.dailyWallpaperUrl -> requireContext().openUrl(prefs.dailyWallpaperUrl)
            R.id.dailyWallpaper -> toggleDailyWallpaperUpdate()
            R.id.wallpaperDimValue -> showWallpaperDimMenu(view)
            R.id.alignment -> showAlignmentMenu(view)
            R.id.homeAppSpacingValue -> showHomeAppSpacingMenu(view)
            R.id.appListAlignment -> showAppListAlignmentMenu(view)
            R.id.appDrawerSortValue -> showAppDrawerSortMenu(view)
            R.id.alphabetIndexToggle -> toggleAlphabetIndex()
            R.id.appDrawerSearchToggle -> toggleAppDrawerSearch()
            R.id.autoOpenSingleResultToggle -> toggleAutoOpenSingleResult()
            R.id.notificationDotsToggle -> toggleNotificationDots()
            R.id.showAppIconsToggle -> toggleAppIcons()
            R.id.monochromeIconsToggle -> toggleMonochromeIcons()
            R.id.appUsageDrawerToggle -> toggleAppUsageDrawer()
            R.id.googleSearchToggle -> toggleGoogleSearch()
            R.id.searchEngineValue -> showSearchEngineMenu(view)
            R.id.showBatteryToggle -> toggleBattery()
            R.id.showWeatherToggle -> showWeatherMenu(view)
            R.id.weatherIconToggle -> toggleWeatherIcon()
            R.id.weatherUnitToggle -> toggleWeatherUnit()
            R.id.dateFormatValue -> showDateFormatMenu(view)
            R.id.clockFormatValue -> showClockFormatMenu(view)
            R.id.statusBar -> toggleStatusBar()
            R.id.dateTime -> showDateTimeMenu(view)
            R.id.appThemeText -> showAppThemeMenu(view, showSystem = false)
            R.id.languageValue -> showLanguageMenu(view)
            R.id.oledBlackToggle -> toggleOledBlack()
            R.id.textColorValue -> showTextColorMenu(view)
            R.id.textSizeValue -> showTextSizeDialog()
            R.id.boldFont -> toggleBoldFont()
            R.id.fontFamilyValue -> showFontFamilyMenu(view)

            R.id.swipeLeftApp -> showAppListIfEnabled(Constants.FLAG_SET_SWIPE_LEFT_APP)
            R.id.swipeRightApp -> showAppListIfEnabled(Constants.FLAG_SET_SWIPE_RIGHT_APP)
            R.id.swipeDownAction -> showSwipeDownActionMenu(view)
            R.id.lockHiddenAppsToggle -> toggleLockHiddenApps()
            R.id.github -> requireContext().openUrl(Constants.URL_OLAUNCHER_GITHUB)
        }
    }

    override fun onLongClick(view: View): Boolean {
        when (view.id) {
            R.id.alignment -> {
                prefs.appLabelAlignment = prefs.homeAlignment
                populateAppListAlignment()
                findNavController().navigate(R.id.action_settingsFragment_to_appListFragment)
                requireContext().showToast(getString(R.string.alignment_changed))
            }

            R.id.dailyWallpaper -> removeWallpaper()
            R.id.appThemeText -> showAppThemeMenu(view, showSystem = true)
            R.id.swipeLeftApp -> toggleSwipeLeft()
            R.id.swipeRightApp -> toggleSwipeRight()
            R.id.toggleLock -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // Turning the service off needs no disclosure, turning it on does
                if (isAccessServiceEnabled(requireContext()))
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                else
                    showAccessibilityDialog()
            }
        }
        return true
    }

    private fun initClickListeners() {
        binding.olauncherHiddenApps.setOnClickListener(this)
        binding.appInfo.setOnClickListener(this)
        binding.setLauncher.setOnClickListener(this)
        binding.backupSettings.setOnClickListener(this)
        binding.restoreSettings.setOnClickListener(this)
        binding.checkUpdates.setOnClickListener(this)
        binding.autoUpdateToggle.setOnClickListener(this)
        binding.autoShowKeyboard.setOnClickListener(this)
        binding.toggleLock.setOnClickListener(this)
        // Home button for recents feature disabled
        // binding.homeButtonRecents.setOnClickListener(this)
        binding.homeAppsNum.setOnClickListener(this)
        binding.screenTimeOnOff.setOnClickListener(this)
        binding.dailyWallpaperUrl.setOnClickListener(this)
        binding.dailyWallpaper.setOnClickListener(this)
        binding.wallpaperDimValue.setOnClickListener(this)
        binding.alignment.setOnClickListener(this)
        binding.homeAppSpacingValue.setOnClickListener(this)
        binding.appListAlignment.setOnClickListener(this)
        binding.appDrawerSortValue.setOnClickListener(this)
        binding.alphabetIndexToggle.setOnClickListener(this)
        binding.appDrawerSearchToggle.setOnClickListener(this)
        binding.autoOpenSingleResultToggle.setOnClickListener(this)
        binding.notificationDotsToggle.setOnClickListener(this)
        binding.showAppIconsToggle.setOnClickListener(this)
        binding.monochromeIconsToggle.setOnClickListener(this)
        binding.appUsageDrawerToggle.setOnClickListener(this)
        binding.googleSearchToggle.setOnClickListener(this)
        binding.searchEngineValue.setOnClickListener(this)
        binding.showBatteryToggle.setOnClickListener(this)
        binding.showWeatherToggle.setOnClickListener(this)
        binding.weatherIconToggle.setOnClickListener(this)
        binding.weatherUnitToggle.setOnClickListener(this)
        binding.dateFormatValue.setOnClickListener(this)
        binding.clockFormatValue.setOnClickListener(this)
        binding.statusBar.setOnClickListener(this)
        binding.dateTime.setOnClickListener(this)
        binding.swipeLeftApp.setOnClickListener(this)
        binding.swipeRightApp.setOnClickListener(this)
        binding.swipeDownAction.setOnClickListener(this)
        binding.lockHiddenAppsToggle.setOnClickListener(this)
        binding.appThemeText.setOnClickListener(this)
        binding.languageValue.setOnClickListener(this)
        binding.oledBlackToggle.setOnClickListener(this)
        binding.textColorValue.setOnClickListener(this)
        binding.textSizeValue.setOnClickListener(this)
        binding.boldFont.setOnClickListener(this)
        binding.fontFamilyValue.setOnClickListener(this)

        binding.github.setOnClickListener(this)

        binding.dailyWallpaper.setOnLongClickListener(this)
        binding.alignment.setOnLongClickListener(this)
        binding.appThemeText.setOnLongClickListener(this)
        binding.swipeLeftApp.setOnLongClickListener(this)
        binding.swipeRightApp.setOnLongClickListener(this)
        binding.toggleLock.setOnLongClickListener(this)
    }

    private fun initObservers() {
        if (prefs.firstSettingsOpen) prefs.firstSettingsOpen = false
        viewModel.isOlauncherDefault.observe(viewLifecycleOwner) {
            if (it) {
                binding.setLauncher.text = getString(R.string.change_default_launcher)
                prefs.toShowHintCounter += 1
            }
        }
        viewModel.homeAppAlignment.observe(viewLifecycleOwner) {
            populateAlignment()
        }
        viewModel.updateSwipeApps.observe(viewLifecycleOwner) {
            populateSwipeApps()
        }
    }

    // Popup menus

    private fun showHomeAppsNumMenu(anchor: View) {
        anchor.showPopupMenu(
            configure = { menu ->
                for (num in 0..12) menu.add(Menu.NONE, num, num, num.toString())
            }
        ) { item -> updateHomeAppsNum(item.itemId) }
    }

    private fun showDateTimeMenu(anchor: View) {
        anchor.showPopupMenu(R.menu.date_time) { item ->
            when (item.itemId) {
                R.id.dateTimeOn -> toggleDateTime(Constants.DateTime.ON)
                R.id.dateTimeOff -> toggleDateTime(Constants.DateTime.OFF)
                R.id.dateOnly -> toggleDateTime(Constants.DateTime.DATE_ONLY)
            }
        }
    }

    private fun showAlignmentMenu(anchor: View) {
        anchor.showPopupMenu(
            R.menu.alignment,
            configure = { menu ->
                menu.findItem(R.id.alignmentBottom).setTitle(
                    if (prefs.homeBottomAlignment) R.string.bottom_on else R.string.bottom_off
                )
            }
        ) { item ->
            when (item.itemId) {
                R.id.alignmentLeft -> viewModel.updateHomeAlignment(Gravity.START)
                R.id.alignmentCenter -> viewModel.updateHomeAlignment(Gravity.CENTER)
                R.id.alignmentRight -> viewModel.updateHomeAlignment(Gravity.END)
                R.id.alignmentBottom -> updateHomeBottomAlignment()
            }
        }
    }

    private fun showAppListAlignmentMenu(anchor: View) {
        anchor.showPopupMenu(
            R.menu.alignment,
            configure = { menu -> menu.findItem(R.id.alignmentBottom).isVisible = false }
        ) { item ->
            when (item.itemId) {
                R.id.alignmentLeft -> updateAppListAlignment(Gravity.START)
                R.id.alignmentCenter -> updateAppListAlignment(Gravity.CENTER)
                R.id.alignmentRight -> updateAppListAlignment(Gravity.END)
            }
        }
    }

    private fun showLanguageMenu(anchor: View) {
        val tags = supportedLanguageTags()
        anchor.showPopupMenu(
            configure = { menu ->
                // Item 0 is "System default"; item n + 1 is tags[n].
                menu.add(Menu.NONE, 0, 0, getString(R.string.language_system_default))
                tags.forEachIndexed { index, tag ->
                    menu.add(Menu.NONE, index + 1, index + 1, languageDisplayName(tag))
                }
            }
        ) { item ->
            // Setting the application locales recreates the activity with the new language.
            val locales = if (item.itemId == 0) LocaleListCompat.getEmptyLocaleList()
            else LocaleListCompat.forLanguageTags(tags[item.itemId - 1])
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    // Languages are read from res/xml/locales_config.xml so the picker always matches shipped translations.
    private fun supportedLanguageTags(): List<String> {
        val tags = mutableListOf<String>()
        val parser = resources.getXml(R.xml.locales_config)
        try {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "locale") tags.add(parser.getAttributeValue(0))
                event = parser.next()
            }
        } finally {
            parser.close()
        }
        return tags.sortedBy { languageDisplayName(it).lowercase() }
    }

    private fun languageDisplayName(tag: String): String {
        // Legacy codes used by Android resource folders: "in" = Indonesian, "iw" = Hebrew.
        val locale = Locale.forLanguageTag(
            when (tag) {
                "in" -> "id"
                "iw" -> "he"
                else -> tag
            }
        )
        return locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
    }

    private fun populateLanguageText() {
        val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        binding.languageValue.text =
            if (tag.isEmpty()) getString(R.string.language_system_default) else languageDisplayName(tag)
    }

    private fun toggleAutoUpdate() {
        prefs.autoUpdate = !prefs.autoUpdate
        populateAutoUpdate()
    }

    private fun populateAutoUpdate() {
        binding.autoUpdateToggle.text = getString(if (prefs.autoUpdate) R.string.on else R.string.off)
    }

    private fun checkForUpdates() {
        requireContext().showToast(getString(R.string.checking_for_updates))
        viewLifecycleOwner.lifecycleScope.launch {
            val result = UpdateHelper.checkForUpdate()
            if (!isAdded) return@launch
            prefs.lastUpdateCheck = System.currentTimeMillis()
            when (result.status) {
                UpdateCheckStatus.UPDATE_AVAILABLE -> result.release?.let { showUpdatePrompt(it) }
                UpdateCheckStatus.UP_TO_DATE -> requireContext().showToast(getString(R.string.up_to_date))
                UpdateCheckStatus.ERROR -> requireContext().showToast(getString(R.string.update_failed))
            }
        }
    }

    private fun showUpdatePrompt(release: ReleaseInfo) {
        val context = requireContext()
        context.showMessageDialog(
            title = R.string.update_available,
            messageText = getString(R.string.update_available_message, release.versionName),
            action = R.string.update_now,
        ) {
            context.showToast(getString(R.string.downloading_update))
            viewLifecycleOwner.lifecycleScope.launch {
                val ok = UpdateHelper.downloadAndInstall(context.applicationContext, release)
                if (!ok && isAdded) context.showToast(getString(R.string.update_failed))
            }
        }
    }

    // "System" stays hidden unless the row is long pressed
    private fun showAppThemeMenu(anchor: View, showSystem: Boolean) {
        anchor.showPopupMenu(
            R.menu.app_theme,
            configure = { menu -> menu.findItem(R.id.themeSystem).isVisible = showSystem }
        ) { item ->
            when (item.itemId) {
                R.id.themeLight -> updateTheme(AppCompatDelegate.MODE_NIGHT_NO)
                R.id.themeDark -> updateTheme(AppCompatDelegate.MODE_NIGHT_YES)
                R.id.themeSystem -> updateTheme(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
        }
    }

    // Dialogs

    private fun showDialog(newDialog: OlDialog) {
        dialog?.dismiss()
        dialog = newDialog
        newDialog.showRespectingStatusBar()
    }

    private fun showTextSizeDialog() {
        var stepper: DialogTextSizeBinding? = null
        val dialog = requireContext().createDialog(R.string.text_size, R.string.okay) { container ->
            DialogTextSizeBinding.inflate(layoutInflater, container, false).also { stepper = it }.root
        }
        stepper?.apply {
            textSizeCurrent.text = formatScale(pendingOrCurrentTextSizeScale())
            textSizeMinus.setOnClickListener { adjustTextSizePreview(-0.1f, this) }
            textSizePlus.setOnClickListener { adjustTextSizePreview(0.1f, this) }
        }
        dialog.setOnDismissListener { applyTextSizeScale() }
        showDialog(dialog)
    }

    // Play policy: prominent disclosure and an explicit Accept before sending the user to
    // accessibility settings. Not now, the close icon, back or tapping outside never count as consent.
    private fun showAccessibilityDialog() {
        showDialog(
            requireContext().createDialog(
                title = R.string.accessibility_permission,
                action = R.string.accept,
                message = R.string.accessibility_disclosure,
                neutral = R.string.not_now,
                onAction = { openAccessibilityService() },
            )
        )
    }

    private fun toggleSwipeLeft() {
        prefs.swipeLeftEnabled = !prefs.swipeLeftEnabled
        if (prefs.swipeLeftEnabled) {
            binding.swipeLeftApp.setTextColor(requireContext().getColorFromAttr(R.attr.primaryColor))
            requireContext().showToast(getString(R.string.swipe_left_app_enabled))
        } else {
            binding.swipeLeftApp.setTextColor(requireContext().getColorFromAttr(R.attr.primaryColorTrans50))
            requireContext().showToast(getString(R.string.swipe_left_app_disabled))
        }
    }

    private fun toggleSwipeRight() {
        prefs.swipeRightEnabled = !prefs.swipeRightEnabled
        if (prefs.swipeRightEnabled) {
            binding.swipeRightApp.setTextColor(requireContext().getColorFromAttr(R.attr.primaryColor))
            requireContext().showToast(getString(R.string.swipe_right_app_enabled))
        } else {
            binding.swipeRightApp.setTextColor(requireContext().getColorFromAttr(R.attr.primaryColorTrans50))
            requireContext().showToast(getString(R.string.swipe_right_app_disabled))
        }
    }

    private fun toggleStatusBar() {
        prefs.showStatusBar = !prefs.showStatusBar
        populateStatusBar()
    }

    private fun toggleGoogleSearch() {
        prefs.showGoogleSearch = !prefs.showGoogleSearch
        populateGoogleSearch()
    }

    private fun populateGoogleSearch() {
        binding.googleSearchToggle.text = getString(if (prefs.showGoogleSearch) R.string.on else R.string.off)
    }

    private fun showSearchEngineMenu(anchor: View) {
        val engines = listOf(
            0 to R.string.engine_google,
            1 to R.string.engine_duckduckgo,
            2 to R.string.engine_brave,
            3 to R.string.engine_startpage,
        )
        anchor.showPopupMenu(
            configure = { menu ->
                engines.forEachIndexed { index, (id, labelRes) ->
                    menu.add(Menu.NONE, id, index, labelRes)
                }
            }
        ) { item ->
            prefs.searchEngine = item.itemId
            populateSearchEngine()
        }
    }

    private fun populateSearchEngine() {
        binding.searchEngineValue.text = getString(
            when (prefs.searchEngine) {
                1 -> R.string.engine_duckduckgo
                2 -> R.string.engine_brave
                3 -> R.string.engine_startpage
                else -> R.string.engine_google
            }
        )
    }

    private fun toggleAlphabetIndex() {
        prefs.showAlphabetIndex = !prefs.showAlphabetIndex
        populateAlphabetIndex()
    }

    private fun populateAlphabetIndex() {
        binding.alphabetIndexToggle.text = getString(if (prefs.showAlphabetIndex) R.string.on else R.string.off)
    }

    private fun toggleAppDrawerSearch() {
        prefs.showAppDrawerSearch = !prefs.showAppDrawerSearch
        populateAppDrawerSearch()
    }

    private fun populateAppDrawerSearch() {
        binding.appDrawerSearchToggle.text = getString(if (prefs.showAppDrawerSearch) R.string.on else R.string.off)
    }

    private fun toggleAutoOpenSingleResult() {
        prefs.autoOpenSingleResult = !prefs.autoOpenSingleResult
        populateAutoOpenSingleResult()
    }

    private fun populateAutoOpenSingleResult() {
        binding.autoOpenSingleResultToggle.text =
            getString(if (prefs.autoOpenSingleResult) R.string.on else R.string.off)
    }

    private fun toggleNotificationDots() {
        val enabledListeners = Settings.Secure.getString(
            requireContext().contentResolver,
            "enabled_notification_listeners"
        ) ?: ""
        if (!prefs.showNotificationDots && !enabledListeners.contains(requireContext().packageName)) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        prefs.showNotificationDots = !prefs.showNotificationDots
        populateNotificationDots()
    }

    private fun populateNotificationDots() {
        binding.notificationDotsToggle.text = getString(if (prefs.showNotificationDots) R.string.on else R.string.off)
    }

    private fun toggleAppIcons() {
        prefs.showAppIcons = !prefs.showAppIcons
        populateAppIcons()
    }

    private fun populateAppIcons() {
        binding.showAppIconsToggle.text = getString(if (prefs.showAppIcons) R.string.on else R.string.off)
    }

    private fun toggleMonochromeIcons() {
        prefs.monochromeIcons = !prefs.monochromeIcons
        populateMonochromeIcons()
    }

    private fun populateMonochromeIcons() {
        binding.monochromeIconsToggle.text = getString(if (prefs.monochromeIcons) R.string.on else R.string.off)
    }

    private fun toggleAppUsageDrawer() {
        if (!prefs.showAppUsageInDrawer &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !requireContext().appUsagePermissionGranted()
        ) {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        prefs.showAppUsageInDrawer = !prefs.showAppUsageInDrawer
        populateAppUsageDrawer()
    }

    private fun populateAppUsageDrawer() {
        binding.appUsageDrawerToggle.text = getString(if (prefs.showAppUsageInDrawer) R.string.on else R.string.off)
    }

    private val dateFormats = listOf("EEE, d MMM", "EEEE, d MMM", "dd/MM/yyyy", "MMM d")

    private fun toggleBattery() {
        prefs.showBattery = !prefs.showBattery
        populateBattery()
        viewModel.toggleDateTime()
    }

    private fun populateBattery() {
        binding.showBatteryToggle.text = getString(if (prefs.showBattery) R.string.on else R.string.off)
    }

    private fun showWeatherMenu(anchor: View) {
        anchor.showPopupMenu(
            configure = { menu ->
                menu.add(Menu.NONE, 0, 0, getString(R.string.off))
                weatherFormats.forEachIndexed { index, (format, labelRes) ->
                    menu.add(Menu.NONE, format, index + 1, getString(labelRes))
                }
            }
        ) { item ->
            when (item.itemId) {
                0 -> {
                    prefs.showWeather = false
                    populateWeather()
                    viewModel.toggleDateTime()
                }
                else -> selectWeatherFormat(item.itemId)
            }
        }
    }

    private fun toggleWeatherIcon() {
        prefs.showWeatherIcon = !prefs.showWeatherIcon
        populateWeatherIcon()
        viewModel.toggleDateTime()
    }

    private fun populateWeatherIcon() {
        binding.weatherIconToggle.text = getString(if (prefs.showWeatherIcon) R.string.on else R.string.off)
    }

    private fun toggleWeatherUnit() {
        prefs.weatherUnit = if (prefs.weatherUnit == 0) 1 else 0
        prefs.weatherLastUpdated = 0L
        prefs.weatherCache = ""
        populateWeatherUnit()
        viewModel.toggleDateTime()
    }

    private fun populateWeatherUnit() {
        binding.weatherUnitToggle.text = if (prefs.weatherUnit == 1) "°F" else "°C"
    }

    // Weather needs the approximate location, so ask for it the first time a weather format is picked.
    private fun selectWeatherFormat(format: Int) {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            applyWeatherFormat(format)
        } else {
            pendingWeatherFormat = format
            weatherPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    private fun applyWeatherFormat(format: Int) {
        prefs.showWeather = true
        prefs.weatherFormat = format
        prefs.weatherLastUpdated = 0L
        prefs.weatherCache = ""
        populateWeather()
        viewModel.toggleDateTime()
    }

    private fun populateWeather() {
        if (!prefs.showWeather) {
            binding.showWeatherToggle.text = getString(R.string.off)
            return
        }
        val normalized = when (prefs.weatherFormat) {
            2 -> 1
            6 -> 5
            8 -> 7
            else -> prefs.weatherFormat
        }
        val label = getString(weatherFormats.firstOrNull { it.first == normalized }?.second ?: R.string.weather_temp)
        binding.showWeatherToggle.text = label
    }

    private fun showDateFormatMenu(anchor: View) {
        val now = Date()
        anchor.showPopupMenu(
            configure = { menu ->
                dateFormats.forEachIndexed { index, pattern ->
                    val preview = SimpleDateFormat(pattern, Locale.getDefault()).format(now).replace(".,", ",")
                    menu.add(Menu.NONE, index, index, preview)
                }
            }
        ) { item ->
            prefs.dateFormat = dateFormats[item.itemId]
            populateDateFormat()
            viewModel.toggleDateTime()
        }
    }

    private fun populateDateFormat() {
        val preview = SimpleDateFormat(prefs.dateFormat, Locale.getDefault()).format(Date()).replace(".,", ",")
        binding.dateFormatValue.text = preview
    }

    private fun showClockFormatMenu(anchor: View) {
        val options = listOf(
            0 to R.string.clock_system,
            1 to R.string.clock_12h,
            2 to R.string.clock_24h,
        )
        anchor.showPopupMenu(
            configure = { menu ->
                options.forEachIndexed { index, (id, labelRes) ->
                    menu.add(Menu.NONE, id, index, labelRes)
                }
            }
        ) { item ->
            prefs.clockFormat = item.itemId
            populateClockFormat()
            viewModel.toggleDateTime()
        }
    }

    private fun populateClockFormat() {
        binding.clockFormatValue.text = getString(
            when (prefs.clockFormat) {
                1 -> R.string.clock_12h
                2 -> R.string.clock_24h
                else -> R.string.clock_system
            }
        )
    }

    private fun populateStatusBar() {
        if (prefs.showStatusBar) {
            requireActivity().window.showStatusBar()
            binding.statusBar.text = getString(R.string.on)
        } else {
            requireActivity().window.hideStatusBar()
            binding.statusBar.text = getString(R.string.off)
        }
    }

    private fun toggleDateTime(selected: Int) {
        prefs.dateTimeVisibility = selected
        populateDateTime()
        viewModel.toggleDateTime()
    }

    private fun populateDateTime() {
        binding.dateTime.text = getString(
            when (prefs.dateTimeVisibility) {
                Constants.DateTime.DATE_ONLY -> R.string.date
                Constants.DateTime.ON -> R.string.on
                else -> R.string.off
            }
        )
    }

    private fun showHiddenApps() {
        if (prefs.hiddenApps.isEmpty()) {
            requireContext().showToast(getString(R.string.no_hidden_apps))
            return
        }
        val openHidden = {
            viewModel.getHiddenApps()
            findNavController().navigate(
                R.id.action_settingsFragment_to_appListFragment,
                Bundle().apply { putInt(Constants.Key.FLAG, Constants.FLAG_HIDDEN_APPS) }
            )
        }
        if (prefs.lockHiddenApps) {
            authenticateDevice(openHidden)
        } else {
            openHidden()
        }
    }

    private fun toggleLockHiddenApps() {
        if (prefs.lockHiddenApps) {
            authenticateDevice {
                prefs.lockHiddenApps = false
                populateLockHiddenApps()
            }
        } else {
            prefs.lockHiddenApps = true
            populateLockHiddenApps()
        }
    }

    private fun populateLockHiddenApps() {
        binding.lockHiddenAppsToggle.text = getString(if (prefs.lockHiddenApps) R.string.on else R.string.off)
    }

    @Suppress("DEPRECATION")
    private fun authenticateDevice(onSuccess: () -> Unit) {
        val keyguard = requireContext().getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val intent = keyguard.createConfirmDeviceCredentialIntent(
            getString(R.string.hidden_apps),
            getString(R.string.authenticate_to_continue)
        )
        if (intent == null) {
            onSuccess()
        } else {
            pendingAuthAction = onSuccess
            confirmCredentialLauncher.launch(intent)
        }
    }

    private fun checkAdminPermission() {
        val isAdmin: Boolean = deviceManager.isAdminActive(componentName)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P)
            prefs.lockModeOn = isAdmin
    }

    private fun openAccessibilityService() {
        // prefs.lockModeOn = true
        populateLockSettings()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun toggleLockMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (!prefs.lockModeOn && !isAccessServiceEnabled(requireContext())) {
                showAccessibilityDialog()
                return
            }
            prefs.lockModeOn = !prefs.lockModeOn
        } else {
            val isAdmin: Boolean = deviceManager.isAdminActive(componentName)
            if (isAdmin) {
                removeActiveAdmin(getString(R.string.admin_permission_removed))
                prefs.lockModeOn = false
            } else {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName)
                intent.putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    getString(R.string.admin_permission_message)
                )
                enableAdminLauncher.launch(intent)
                return
            }
        }
        populateLockSettings()
    }

    private fun removeActiveAdmin(toastMessage: String? = null) {
        try {
            deviceManager.removeActiveAdmin(componentName) // for backward compatibility
            requireContext().showToast(toastMessage)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun removeWallpaper() {
        if (requireContext().isEinkDisplay()) {
            prefs.appTheme = AppCompatDelegate.MODE_NIGHT_NO
            setPlainWallpaper(requireContext(), android.R.color.white)
        } else {
            prefs.appTheme = AppCompatDelegate.MODE_NIGHT_YES
            setPlainWallpaper(requireContext(), android.R.color.black)
        }
        if (!prefs.dailyWallpaper) return
        prefs.dailyWallpaper = false
        populateWallpaperText()
        viewModel.cancelWallpaperWorker()
    }

    private fun toggleDailyWallpaperUpdate() {
        if (prefs.dailyWallpaper.not() && prefs.appTheme == AppCompatDelegate.MODE_NIGHT_YES && viewModel.isOlauncherDefault.value == false) {
            requireContext().showToast(R.string.set_as_default_launcher_first)
            return
        }
        prefs.dailyWallpaper = !prefs.dailyWallpaper
        populateWallpaperText()
        if (prefs.dailyWallpaper) {
            viewModel.setWallpaperWorker()
            showWallpaperToasts()
        } else viewModel.cancelWallpaperWorker()
    }

    private fun showWallpaperToasts() {
        if (isOlauncherDefault(requireContext()))
            requireContext().showToast(getString(R.string.your_wallpaper_will_update_shortly))
        else
            requireContext().showToast(getString(R.string.olauncher_is_not_default_launcher), Toast.LENGTH_LONG)
    }

    private fun updateHomeAppsNum(num: Int) {
        binding.homeAppsNum.text = num.toString()
        prefs.homeAppsNum = num
        viewModel.refreshHome(true)
    }

    private var pendingTextSizeScale: Float = -1f

    private fun pendingOrCurrentTextSizeScale(): Float =
        if (pendingTextSizeScale > 0) pendingTextSizeScale else prefs.textSizeScale

    private fun formatScale(scale: Float): String = String.format("%.1f", scale)

    private fun adjustTextSizePreview(delta: Float, dialogBinding: DialogTextSizeBinding) {
        val maxScale = if (isTablet(requireContext())) 2.0f else 1.5f
        val current = pendingOrCurrentTextSizeScale()
        val newScale = Math.round((current + delta) * 10f) / 10f
        val clamped = newScale.coerceIn(0.5f, maxScale)
        if (clamped == current) return
        pendingTextSizeScale = clamped
        val formatted = formatScale(clamped)
        binding.textSizeValue.text = formatted
        dialogBinding.textSizeCurrent.text = formatted
    }

    private fun applyTextSizeScale() {
        if (pendingTextSizeScale < 0 || prefs.textSizeScale == pendingTextSizeScale) {
            pendingTextSizeScale = -1f
            return
        }
        prefs.textSizeScale = pendingTextSizeScale
        pendingTextSizeScale = -1f
        val activity = activity ?: return
        if (activity.isChangingConfigurations.not())
            activity.recreate()
    }

    private fun toggleKeyboardText() {
        prefs.autoShowKeyboard = !prefs.autoShowKeyboard
        populateKeyboardText()
    }

    private fun updateTheme(appTheme: Int) {
        if (AppCompatDelegate.getDefaultNightMode() == appTheme) return
        if (prefs.dailyWallpaper) applyTheme(appTheme)
        else showThemeWallpaperDialog(appTheme)
    }

    private fun applyTheme(appTheme: Int) {
        prefs.appTheme = appTheme
        populateAppThemeText(appTheme)
        setAppTheme(appTheme)
    }

    // Daily wallpaper off: keep the user's own wallpaper, or switch to a plain one matching the theme.
    // Closing the dialog (X or back) cancels the theme change.
    private fun showThemeWallpaperDialog(appTheme: Int) {
        val dark = when (appTheme) {
            AppCompatDelegate.MODE_NIGHT_YES -> true
            AppCompatDelegate.MODE_NIGHT_NO -> false
            else -> Resources.getSystem().configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        val color = if (dark) android.R.color.black else android.R.color.white
        showDialog(
            requireContext().createDialog(
                title = R.string.wallpaper,
                action = if (dark) R.string.black else R.string.white,
                message = R.string.theme_wallpaper_message,
                neutral = R.string.keep_current,
                onNeutral = { applyTheme(appTheme) },
                onAction = {
                    setPlainWallpaper(requireContext(), color)
                    applyTheme(appTheme)
                },
            )
        )
    }

    private fun setAppTheme(theme: Int) {
        if (AppCompatDelegate.getDefaultNightMode() == theme) return
        if (prefs.dailyWallpaper) {
            setPlainWallpaper(theme)
            viewModel.setWallpaperWorker()
        }
        requireActivity().recreate()
    }

    private fun setPlainWallpaper(appTheme: Int) {
        when (appTheme) {
            AppCompatDelegate.MODE_NIGHT_YES -> setPlainWallpaper(requireContext(), android.R.color.black)
            AppCompatDelegate.MODE_NIGHT_NO -> setPlainWallpaper(requireContext(), android.R.color.white)
            else -> {
                if (requireContext().isDarkThemeOn())
                    setPlainWallpaper(requireContext(), android.R.color.black)
                else setPlainWallpaper(requireContext(), android.R.color.white)
            }
        }
    }

    private fun populateAppThemeText(appTheme: Int = prefs.appTheme) {
        when (appTheme) {
            AppCompatDelegate.MODE_NIGHT_YES -> binding.appThemeText.text = getString(R.string.dark)
            AppCompatDelegate.MODE_NIGHT_NO -> binding.appThemeText.text = getString(R.string.light)
            else -> binding.appThemeText.text = getString(R.string.system_default)
        }
    }

    private fun populateTextSize() {
        binding.textSizeValue.text = formatScale(prefs.textSizeScale)
    }

    private fun toggleOledBlack() {
        prefs.oledBlack = !prefs.oledBlack
        populateOledBlack()
        requireActivity().recreate()
    }

    private fun populateOledBlack() {
        binding.oledBlackToggle.text = getString(if (prefs.oledBlack) R.string.on else R.string.off)
    }

    private fun showTextColorMenu(anchor: View) {
        val colors = listOf(
            0 to R.string.color_default,
            1 to R.string.color_green,
            2 to R.string.color_amber,
            3 to R.string.color_blue,
            4 to R.string.color_rose,
        )
        anchor.showPopupMenu(
            configure = { menu ->
                colors.forEachIndexed { index, (id, labelRes) ->
                    menu.add(Menu.NONE, id, index, labelRes)
                }
            }
        ) { item ->
            if (prefs.textColorAccent == item.itemId) return@showPopupMenu
            prefs.textColorAccent = item.itemId
            populateTextColor()
            requireActivity().recreate()
        }
    }

    private fun populateTextColor() {
        binding.textColorValue.text = getString(
            when (prefs.textColorAccent) {
                1 -> R.string.color_green
                2 -> R.string.color_amber
                3 -> R.string.color_blue
                4 -> R.string.color_rose
                else -> R.string.color_default
            }
        )
    }

    private fun toggleBoldFont() {
        prefs.boldFont = !prefs.boldFont
        populateBoldFont()
        requireActivity().recreate()
    }

    private fun populateBoldFont() {
        binding.boldFont.text = getString(if (prefs.boldFont) R.string.on else R.string.off)
    }

    private fun showFontFamilyMenu(anchor: View) {
        val fonts = listOf(
            Constants.FontFamily.LIGHT to R.string.font_light,
            Constants.FontFamily.SANS to R.string.font_sans,
            Constants.FontFamily.CONDENSED to R.string.font_condensed,
            Constants.FontFamily.SERIF to R.string.font_serif,
            Constants.FontFamily.MONOSPACE to R.string.font_monospace,
        )
        anchor.showPopupMenu(
            configure = { menu ->
                fonts.forEachIndexed { index, (id, labelRes) ->
                    menu.add(Menu.NONE, id, index, labelRes)
                }
            }
        ) { item ->
            if (prefs.fontFamily == item.itemId) return@showPopupMenu
            prefs.fontFamily = item.itemId
            populateFontFamily()
            requireActivity().recreate()
        }
    }

    private fun populateFontFamily() {
        binding.fontFamilyValue.text = getString(
            when (prefs.fontFamily) {
                Constants.FontFamily.SANS -> R.string.font_sans
                Constants.FontFamily.CONDENSED -> R.string.font_condensed
                Constants.FontFamily.SERIF -> R.string.font_serif
                Constants.FontFamily.MONOSPACE -> R.string.font_monospace
                else -> R.string.font_light
            }
        )
    }

    private fun toggleScreenTime() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && requireContext().appUsagePermissionGranted()) {
            prefs.showScreenTime = !prefs.showScreenTime
            populateScreenTimeOnOff()
            viewModel.toggleDateTime()
        } else {
            prefs.showScreenTime = true
            viewModel.showDialog.postValue(Constants.Dialog.DIGITAL_WELLBEING)
        }
    }

    private fun populateScreenTimeOnOff() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (prefs.showScreenTime && requireContext().appUsagePermissionGranted())
                binding.screenTimeOnOff.text = getString(R.string.on)
            else
                binding.screenTimeOnOff.text = getString(R.string.off)
        } else binding.screenTimeLayout.visibility = View.GONE
    }

    private fun populateKeyboardText() {
        if (prefs.autoShowKeyboard) binding.autoShowKeyboard.text = getString(R.string.on)
        else binding.autoShowKeyboard.text = getString(R.string.off)
    }

    private fun populateWallpaperText() {
        if (prefs.dailyWallpaper) binding.dailyWallpaper.text = getString(R.string.on)
        else binding.dailyWallpaper.text = getString(R.string.off)
    }

    private fun showWallpaperDimMenu(anchor: View) {
        val options = listOf(
            0 to R.string.off,
            1 to R.string.dim_light,
            2 to R.string.dim_medium,
            3 to R.string.dim_dark,
        )
        anchor.showPopupMenu(
            configure = { menu ->
                options.forEachIndexed { index, (id, labelRes) ->
                    menu.add(Menu.NONE, id, index, labelRes)
                }
            }
        ) { item ->
            prefs.wallpaperDim = item.itemId
            populateWallpaperDim()
        }
    }

    private fun populateWallpaperDim() {
        binding.wallpaperDimValue.text = getString(
            when (prefs.wallpaperDim) {
                1 -> R.string.dim_light
                2 -> R.string.dim_medium
                3 -> R.string.dim_dark
                else -> R.string.off
            }
        )
    }

    private fun updateHomeBottomAlignment() {
        if (viewModel.isOlauncherDefault.value != true) {
            requireContext().showToast(getString(R.string.please_set_olauncher_as_default_first), Toast.LENGTH_LONG)
            return
        }
        prefs.homeBottomAlignment = !prefs.homeBottomAlignment
        populateAlignment()
        viewModel.updateHomeAlignment(prefs.homeAlignment)
    }

    private fun populateAlignment() {
        when (prefs.homeAlignment) {
            Gravity.START -> binding.alignment.text = getString(R.string.left)
            Gravity.CENTER -> binding.alignment.text = getString(R.string.center)
            Gravity.END -> binding.alignment.text = getString(R.string.right)
        }
    }

    private fun showHomeAppSpacingMenu(anchor: View) {
        val options = listOf(
            0 to R.string.spacing_compact,
            1 to R.string.spacing_normal,
            2 to R.string.spacing_relaxed,
        )
        anchor.showPopupMenu(
            configure = { menu ->
                options.forEachIndexed { index, (id, labelRes) ->
                    menu.add(Menu.NONE, id, index, labelRes)
                }
            }
        ) { item ->
            prefs.homeAppSpacing = item.itemId
            populateHomeAppSpacing()
        }
    }

    private fun populateHomeAppSpacing() {
        binding.homeAppSpacingValue.text = getString(
            when (prefs.homeAppSpacing) {
                0 -> R.string.spacing_compact
                2 -> R.string.spacing_relaxed
                else -> R.string.spacing_normal
            }
        )
    }

    private fun updateAppListAlignment(gravity: Int) {
        prefs.appLabelAlignment = gravity
        populateAppListAlignment()
    }

    private fun populateAppListAlignment() {
        when (prefs.appLabelAlignment) {
            Gravity.START -> binding.appListAlignment.text = getString(R.string.left)
            Gravity.CENTER -> binding.appListAlignment.text = getString(R.string.center)
            Gravity.END -> binding.appListAlignment.text = getString(R.string.right)
        }
    }

    private fun showAppDrawerSortMenu(anchor: View) {
        val options = listOf(
            0 to R.string.sort_az,
            1 to R.string.sort_za,
            2 to R.string.sort_most_used,
        )
        anchor.showPopupMenu(
            configure = { menu ->
                options.forEachIndexed { index, (id, labelRes) ->
                    menu.add(Menu.NONE, id, index, labelRes)
                }
            }
        ) { item ->
            if (item.itemId == 2 &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                !requireContext().appUsagePermissionGranted()
            ) {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            prefs.appDrawerSortOrder = item.itemId
            populateAppDrawerSort()
        }
    }

    private fun populateAppDrawerSort() {
        binding.appDrawerSortValue.text = getString(
            when (prefs.appDrawerSortOrder) {
                1 -> R.string.sort_za
                2 -> R.string.sort_most_used
                else -> R.string.sort_az
            }
        )
    }

    // Home button for recents feature disabled
    // private fun toggleHomeButtonRecents() {
    //     if (!prefs.homeButtonShowRecents && !isAccessServiceEnabled(requireContext())) {
    //         showAccessibilityDialog()
    //         return
    //     }
    //     prefs.homeButtonShowRecents = !prefs.homeButtonShowRecents
    //     populateHomeButtonRecents()
    // }

    // private fun populateHomeButtonRecents() {
    //     binding.homeButtonRecents.text = getString(
    //         if (prefs.homeButtonShowRecents && isAccessServiceEnabled(requireContext())) R.string.on
    //         else R.string.off
    //     )
    // }

    private fun populateLockSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            binding.toggleLock.text = getString(
                if (prefs.lockModeOn && isAccessServiceEnabled(requireContext())) R.string.on
                else R.string.off
            )
        } else {
            binding.toggleLock.text = getString(
                if (prefs.lockModeOn) R.string.on
                else R.string.off
            )
        }
    }

    private fun populateSwipeApps() {
        binding.swipeLeftApp.text = prefs.appNameSwipeLeft
        binding.swipeRightApp.text = prefs.appNameSwipeRight
        if (!prefs.swipeLeftEnabled)
            binding.swipeLeftApp.setTextColor(requireContext().getColorFromAttr(R.attr.primaryColorTrans50))
        if (!prefs.swipeRightEnabled)
            binding.swipeRightApp.setTextColor(requireContext().getColorFromAttr(R.attr.primaryColorTrans50))
    }

    private fun showSwipeDownActionMenu(anchor: View) {
        val actions = listOf(
            Constants.SwipeDownAction.NOTIFICATIONS to R.string.notifications,
            Constants.SwipeDownAction.SEARCH to R.string.google_search,
            Constants.SwipeDownAction.APP_DRAWER to R.string.app_drawer,
            Constants.SwipeDownAction.OFF to R.string.off,
        )
        anchor.showPopupMenu(
            configure = { menu ->
                actions.forEachIndexed { index, (id, labelRes) ->
                    menu.add(Menu.NONE, id, index, labelRes)
                }
            }
        ) { item ->
            prefs.swipeDownAction = item.itemId
            populateSwipeDownAction()
        }
    }

    private fun populateSwipeDownAction() {
        binding.swipeDownAction.text = getString(
            when (prefs.swipeDownAction) {
                Constants.SwipeDownAction.SEARCH -> R.string.google_search
                Constants.SwipeDownAction.APP_DRAWER -> R.string.app_drawer
                Constants.SwipeDownAction.OFF -> R.string.off
                else -> R.string.notifications
            }
        )
    }

//    private fun populateDigitalWellbeing() {
//        binding.digitalWellbeing.isVisible = requireContext().isPackageInstalled(Constants.DIGITAL_WELLBEING_PACKAGE_NAME).not()
//                && requireContext().isPackageInstalled(Constants.DIGITAL_WELLBEING_SAMSUNG_PACKAGE_NAME).not()
//                && prefs.hideDigitalWellbeing.not()
//    }

    private fun showAppListIfEnabled(flag: Int) {
        if ((flag == Constants.FLAG_SET_SWIPE_LEFT_APP) and !prefs.swipeLeftEnabled) {
            requireContext().showToast(getString(R.string.long_press_to_enable))
            return
        }
        if ((flag == Constants.FLAG_SET_SWIPE_RIGHT_APP) and !prefs.swipeRightEnabled) {
            requireContext().showToast(getString(R.string.long_press_to_enable))
            return
        }
        viewModel.getAppList(true)
        findNavController().navigate(
            R.id.action_settingsFragment_to_appListFragment,
            Bundle().apply { putInt(Constants.Key.FLAG, flag) }
        )
    }

    override fun onDestroyView() {
        // Dismissing the text size dialog applies any pending scale via its dismiss listener
        dialog?.dismiss()
        dialog = null
        applyTextSizeScale()
        super.onDestroyView()
        _binding = null
    }
}
