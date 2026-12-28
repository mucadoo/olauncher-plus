package app.olauncher.ui

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.res.Configuration
import android.os.BatteryManager
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ImageSpan
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import androidx.core.view.updatePadding
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppModel
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import app.olauncher.databinding.FragmentHomeBinding
import androidx.core.view.ViewCompat
import app.olauncher.helper.ActionMenuItem
import app.olauncher.helper.applySafeDrawingInsets
import app.olauncher.helper.appUsagePermissionGranted
import app.olauncher.helper.dpToPx
import app.olauncher.helper.expandNotificationDrawer
import app.olauncher.helper.getChangedAppTheme
import app.olauncher.helper.getUserHandleFromString
import app.olauncher.helper.hideOrShowApp
import app.olauncher.helper.isPackageInstalled
import app.olauncher.helper.openAlarmApp
import app.olauncher.helper.openAppInfo
import app.olauncher.helper.openCalendar
import app.olauncher.helper.openCameraApp
import app.olauncher.helper.openDialerApp
import app.olauncher.helper.openGoogleSearch
import app.olauncher.helper.setPlainWallpaperByTheme
import app.olauncher.helper.fixTouchOffsetAfterShow
import app.olauncher.helper.showActionMenu
import app.olauncher.helper.showPopupMenu
import app.olauncher.helper.showToast
import app.olauncher.helper.uninstallOrRemove
import app.olauncher.helper.WeatherData
import app.olauncher.helper.WeatherHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import app.olauncher.listener.OnSwipeTouchListener
import app.olauncher.listener.ViewSwipeTouchListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val OBJECT_REPLACEMENT_CHAR = '\uFFFC'

class HomeFragment : BaseFragment(), View.OnClickListener, View.OnLongClickListener {

    private lateinit var prefs: Prefs
    private lateinit var viewModel: MainViewModel
    private var weatherTextRange: IntRange? = null
    private var lastDateTouchX = 0f
    private var lastDateTouchY = 0f
    private var isEditMode = false
    private lateinit var deviceManager: DevicePolicyManager

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())
        viewModel = activity?.run {
            ViewModelProvider(this)[MainViewModel::class.java]
        } ?: throw Exception("Invalid Activity")

        deviceManager = context?.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

        initObservers()
        setHomeAlignment(prefs.homeAlignment)
        initSwipeTouchListener()
        initClickListeners()
        binding.mainLayout.applySafeDrawingInsets()
    }

    override fun onResume() {
        super.onResume()
        populateHomeScreen(false)
        applyHomeAppSpacing()
        applyWallpaperDim()
        binding.googleSearch.isVisible = prefs.showGoogleSearch
        viewModel.isOlauncherDefault()
        updateHomeFooterSpacing()
        if (prefs.showStatusBar) showStatusBar()
        else hideStatusBar()
        ViewCompat.requestApplyInsets(binding.mainLayout)
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.lock -> {}
            // Home button for recents feature disabled
            // R.id.recents -> {}
            R.id.clock -> openClockApp()
            R.id.date -> if (isWeatherTap()) openWeatherApp() else openCalendarApp()
            R.id.setDefaultLauncher -> viewModel.resetLauncherLiveData.call()
            R.id.tvScreenTime -> openScreenTimeDigitalWellbeing()
            R.id.googleSearch -> requireContext().openGoogleSearch()

            else -> {
                try { // Launch app
                    val appLocation = view.tag.toString().toInt()
                    homeAppClicked(appLocation)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun handleSwipeDown() {
        when (prefs.swipeDownAction) {
            Constants.SwipeDownAction.NOTIFICATIONS -> expandNotificationDrawer(requireContext())
            Constants.SwipeDownAction.SEARCH -> requireContext().openGoogleSearch()
            Constants.SwipeDownAction.APP_DRAWER -> showAppList(Constants.FLAG_LAUNCH_APP)
        }
    }

    private fun openClockApp() {
        if (prefs.clockAppPackage.isBlank())
            openAlarmApp(requireContext())
        else
            launchApp(
                "Clock",
                prefs.clockAppPackage,
                prefs.clockAppClassName,
                prefs.clockAppUser
            )
    }

    private fun openWeatherApp() {
        if (prefs.weatherAppPackage.isBlank()) {
            requireContext().showToast(getString(R.string.please_select_an_app))
            showAppList(Constants.FLAG_SET_WEATHER_APP)
        } else {
            launchApp(
                "Weather",
                prefs.weatherAppPackage,
                prefs.weatherAppClassName,
                prefs.weatherAppUser
            )
        }
    }

    // The date and weather share one TextView, so taps are routed by the character under the finger.
    private fun isWeatherTap(): Boolean {
        val range = weatherTextRange ?: return false
        val layout = binding.date.layout ?: return false
        val x = lastDateTouchX - binding.date.totalPaddingLeft + binding.date.scrollX
        val y = lastDateTouchY - binding.date.totalPaddingTop + binding.date.scrollY
        val line = layout.getLineForVertical(y.toInt())
        return layout.getOffsetForHorizontal(line, x) in range
    }

    private fun openCalendarApp() {
        if (prefs.calendarAppPackage.isBlank())
            openCalendar(requireContext())
        else
            launchApp(
                "Calendar",
                prefs.calendarAppPackage,
                prefs.calendarAppClassName,
                prefs.calendarAppUser
            )
    }

    override fun onLongClick(view: View): Boolean {
        when (view.id) {
            R.id.homeApp1 -> onHomeAppLongClicked(view, Constants.FLAG_SET_HOME_APP_1)
            R.id.homeApp2 -> onHomeAppLongClicked(view, Constants.FLAG_SET_HOME_APP_2)
            R.id.homeApp3 -> onHomeAppLongClicked(view, Constants.FLAG_SET_HOME_APP_3)
            R.id.homeApp4 -> onHomeAppLongClicked(view, Constants.FLAG_SET_HOME_APP_4)
            R.id.homeApp5 -> onHomeAppLongClicked(view, Constants.FLAG_SET_HOME_APP_5)
            R.id.homeApp6 -> onHomeAppLongClicked(view, Constants.FLAG_SET_HOME_APP_6)
            R.id.homeApp7 -> onHomeAppLongClicked(view, Constants.FLAG_SET_HOME_APP_7)
            R.id.homeApp8 -> onHomeAppLongClicked(view, Constants.FLAG_SET_HOME_APP_8)
            R.id.homeApp9 -> onHomeAppLongClicked(view, 9)
            R.id.homeApp10 -> onHomeAppLongClicked(view, 10)
            R.id.homeApp11 -> onHomeAppLongClicked(view, 11)
            R.id.homeApp12 -> onHomeAppLongClicked(view, 12)
            R.id.clock -> {
                showAppList(Constants.FLAG_SET_CLOCK_APP)
                prefs.clockAppPackage = ""
                prefs.clockAppClassName = ""
                prefs.clockAppUser = ""
            }

            R.id.date -> {
                if (isWeatherTap()) {
                    showAppList(Constants.FLAG_SET_WEATHER_APP)
                    prefs.weatherAppPackage = ""
                    prefs.weatherAppClassName = ""
                    prefs.weatherAppUser = ""
                } else {
                    showAppList(Constants.FLAG_SET_CALENDAR_APP)
                    prefs.calendarAppPackage = ""
                    prefs.calendarAppClassName = ""
                    prefs.calendarAppUser = ""
                }
            }

            R.id.tvScreenTime -> {
                showAppList(Constants.FLAG_SET_SCREEN_TIME_APP)
                prefs.screenTimeAppPackage = ""
                prefs.screenTimeAppClassName = ""
                prefs.screenTimeAppUser = ""
            }

            R.id.setDefaultLauncher -> {
                prefs.hideSetDefaultLauncher = true
                binding.setDefaultLauncher.visibility = View.GONE
                updateHomeFooterSpacing()
                if (viewModel.isOlauncherDefault.value != true) {
                    requireContext().showToast(R.string.set_as_default_launcher)
                    findNavController().navigate(R.id.action_mainFragment_to_settingsFragment)
                }
            }
        }
        return true
    }

    private fun initObservers() {
        binding.firstRunTips.visibility = View.GONE

        viewModel.refreshHome.observe(viewLifecycleOwner) {
            populateHomeScreen(it)
        }
        viewModel.enterEditMode.observe(viewLifecycleOwner) {
            isEditMode = true
            populateHomeScreen(true)
        }
        viewModel.isOlauncherDefault.observe(viewLifecycleOwner, Observer {
            if (it != true) {
                if (prefs.dailyWallpaper && prefs.appTheme == AppCompatDelegate.MODE_NIGHT_YES) {
                    prefs.dailyWallpaper = false
                    viewModel.cancelWallpaperWorker()
                }
                prefs.homeBottomAlignment = false
                setHomeAlignment()
            }
            if (binding.firstRunTips.isVisible) return@Observer
            binding.setDefaultLauncher.isVisible = it.not() && prefs.hideSetDefaultLauncher.not()
            updateHomeFooterSpacing()
        })
        viewModel.homeAppAlignment.observe(viewLifecycleOwner) {
            setHomeAlignment(it)
        }
        viewModel.toggleDateTime.observe(viewLifecycleOwner) {
            populateDateTime()
        }
        viewModel.screenTimeValue.observe(viewLifecycleOwner) {
            it?.let { binding.tvScreenTime.text = it }
        }
        // Home button for recents feature disabled
        // viewModel.showRecentApps.observe(viewLifecycleOwner) {
        //     binding.recents.performClick()
        // }
    }

    private fun initSwipeTouchListener() {
        val context = requireContext()
        binding.mainLayout.setOnTouchListener(getSwipeGestureListener(context))
        binding.homeApp1.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp1))
        binding.homeApp2.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp2))
        binding.homeApp3.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp3))
        binding.homeApp4.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp4))
        binding.homeApp5.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp5))
        binding.homeApp6.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp6))
        binding.homeApp7.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp7))
        binding.homeApp8.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp8))
        binding.homeApp9.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp9))
        binding.homeApp10.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp10))
        binding.homeApp11.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp11))
        binding.homeApp12.setOnTouchListener(getViewSwipeTouchListener(context, binding.homeApp12))
    }

    private fun initClickListeners() {
        binding.lock.setOnClickListener(this)
        // Home button for recents feature disabled
        // binding.recents.setOnClickListener(this)
        binding.clock.setOnClickListener(this)
        binding.date.setOnClickListener(this)
        binding.addHomeApp.setOnClickListener {
            val slot = prefs.nextFreeHomeAppSlot() ?: return@setOnClickListener
            showAppList(homeAppFlag(slot), false, true)
        }
        binding.addHomeFolder.setOnClickListener {
            val slot = prefs.nextFreeHomeAppSlot() ?: return@setOnClickListener
            promptFolderNameAndPickApps(slot, "", emptyList())
        }
        binding.doneEditMode.setOnClickListener {
            isEditMode = false
            populateHomeScreen(true)
        }
        binding.clock.setOnLongClickListener(this)
        binding.date.setOnLongClickListener(this)
        binding.date.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                lastDateTouchX = event.x
                lastDateTouchY = event.y
            }
            false
        }
        binding.setDefaultLauncher.setOnClickListener(this)
        binding.setDefaultLauncher.setOnLongClickListener(this)
        binding.tvScreenTime.setOnClickListener(this)
        binding.tvScreenTime.setOnLongClickListener(this)
        binding.googleSearch.setOnClickListener(this)

        // These fire only on d-pad/keyboard events; touch is consumed by ViewSwipeTouchListener
        binding.homeApp1.setOnClickListener(this)
        binding.homeApp2.setOnClickListener(this)
        binding.homeApp3.setOnClickListener(this)
        binding.homeApp4.setOnClickListener(this)
        binding.homeApp5.setOnClickListener(this)
        binding.homeApp6.setOnClickListener(this)
        binding.homeApp7.setOnClickListener(this)
        binding.homeApp8.setOnClickListener(this)
        binding.homeApp9.setOnClickListener(this)
        binding.homeApp10.setOnClickListener(this)
        binding.homeApp11.setOnClickListener(this)
        binding.homeApp12.setOnClickListener(this)
        binding.homeApp1.setOnLongClickListener(this)
        binding.homeApp2.setOnLongClickListener(this)
        binding.homeApp3.setOnLongClickListener(this)
        binding.homeApp4.setOnLongClickListener(this)
        binding.homeApp5.setOnLongClickListener(this)
        binding.homeApp6.setOnLongClickListener(this)
        binding.homeApp7.setOnLongClickListener(this)
        binding.homeApp8.setOnLongClickListener(this)
        binding.homeApp9.setOnLongClickListener(this)
        binding.homeApp10.setOnLongClickListener(this)
        binding.homeApp11.setOnLongClickListener(this)
        binding.homeApp12.setOnLongClickListener(this)
    }

    private fun setHomeAlignment(horizontalGravity: Int = prefs.homeAlignment) {
        val verticalGravity = if (prefs.homeBottomAlignment) Gravity.BOTTOM else Gravity.CENTER_VERTICAL
        binding.homeAppsLayout.gravity = horizontalGravity or verticalGravity
        binding.dateTimeLayout.gravity = horizontalGravity
        val appGravity = horizontalGravity or Gravity.CENTER_VERTICAL
        binding.homeApp1.gravity = appGravity
        binding.homeApp2.gravity = appGravity
        binding.homeApp3.gravity = appGravity
        binding.homeApp4.gravity = appGravity
        binding.homeApp5.gravity = appGravity
        binding.homeApp6.gravity = appGravity
        binding.homeApp7.gravity = appGravity
        binding.homeApp8.gravity = appGravity
        binding.homeApp9.gravity = appGravity
        binding.homeApp10.gravity = appGravity
        binding.homeApp11.gravity = appGravity
        binding.homeApp12.gravity = appGravity
    }

    private fun populateDateTime() {
        binding.dateTimeLayout.isVisible = prefs.dateTimeVisibility != Constants.DateTime.OFF
        binding.clock.isVisible = Constants.DateTime.isTimeVisible(prefs.dateTimeVisibility)
        binding.date.isVisible = Constants.DateTime.isDateVisible(prefs.dateTimeVisibility)

        when (prefs.clockFormat) {
            1 -> {
                binding.clock.format12Hour = "h:mm a"
                binding.clock.format24Hour = "h:mm a"
            }
            2 -> {
                binding.clock.format12Hour = "HH:mm"
                binding.clock.format24Hour = "HH:mm"
            }
            else -> {
                binding.clock.format12Hour = "h:mm"
                binding.clock.format24Hour = "HH:mm"
            }
        }

        val dateFormat = SimpleDateFormat(prefs.dateFormat, Locale.getDefault())
        var dateText = dateFormat.format(Date())

        if (prefs.showBattery) {
            val battery = (requireContext().getSystemService(Context.BATTERY_SERVICE) as BatteryManager)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (battery > 0)
                dateText = getString(R.string.day_battery, dateText, battery)
        }
        val dateLine = SpannableStringBuilder(dateText.replace(".,", ","))
        weatherTextRange = null
        if (prefs.showWeather) {
            WeatherData.decode(prefs.weatherCache)?.let { appendWeather(dateLine, it) }
            val thirtyMinutes = 30 * 60 * 1000L
            if (System.currentTimeMillis() - prefs.weatherLastUpdated > thirtyMinutes) {
                viewLifecycleOwner.lifecycleScope.launch {
                    val weather = WeatherHelper.fetchWeather(requireContext(), useFahrenheit = prefs.weatherUnit == 1)
                    if (weather != null && isAdded) {
                        prefs.weatherCache = weather.encode()
                        prefs.weatherLastUpdated = System.currentTimeMillis()
                        populateDateTime()
                    }
                }
            }
        }
        binding.date.text = dateLine
    }

    private fun appendWeather(line: SpannableStringBuilder, weather: WeatherData) {
        val context = requireContext()
        line.append(" · ")
        val start = line.length
        if (prefs.showWeatherIcon) {
            WeatherHelper.icon(context, weather)?.let { icon ->
                val size = (binding.date.textSize * 0.9f).roundToInt()
                icon.setBounds(0, 0, size, size)
                val start = line.length
                line.append(OBJECT_REPLACEMENT_CHAR)
                line.setSpan(ImageSpan(icon), start, line.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                line.append(" ")
            }
        }
        line.append(WeatherHelper.label(context, weather, prefs.weatherFormat))
        weatherTextRange = start until line.length
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun populateScreenTime() {
        if (!prefs.showScreenTime || requireContext().appUsagePermissionGranted().not()) {
            binding.tvScreenTime.visibility = View.GONE
            return
        }

        viewModel.getTodaysScreenTime()
        binding.tvScreenTime.visibility = View.VISIBLE

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val horizontalMargin = if (isLandscape) 64.dpToPx() else 10.dpToPx()
        val marginTop = if (isLandscape) {
            if (prefs.dateTimeVisibility == Constants.DateTime.DATE_ONLY) 36.dpToPx() else 56.dpToPx()
        } else {
            if (prefs.dateTimeVisibility == Constants.DateTime.DATE_ONLY) 45.dpToPx() else 72.dpToPx()
        }
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = marginTop
            marginStart = horizontalMargin
            marginEnd = horizontalMargin
            gravity = if (prefs.homeAlignment == Gravity.END) Gravity.START else Gravity.END
        }
        binding.tvScreenTime.layoutParams = params
        binding.tvScreenTime.setPadding(10.dpToPx())
    }

    private fun populateHomeScreen(appCountUpdated: Boolean) {
        applyHomeSizeScale()
        hideHomeApps()
        populateDateTime()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            populateScreenTime()

        prefs.compactHomeApps()
        var populatedCount = 0
        for (i in 1..12) {
            if (!prefs.isHomeSlotPopulated(i)) continue
            val tv = homeAppView(i) as TextView
            tv.visibility = View.VISIBLE
            val folderApps = prefs.getFolderApps(i)
            if (folderApps.isNotEmpty()) {
                val label = prefs.getAppName(i).ifEmpty { getString(R.string.folder) }
                tv.text = if (isEditMode) "↕ $label (${folderApps.size})" else "$label (${folderApps.size})"
                populatedCount++
            } else if (!setHomeAppText(tv, prefs.getAppName(i), prefs.getAppPackage(i), prefs.getAppUser(i), prefs.getIsShortcut(i), prefs.getShortcutId(i))) {
                prefs.clearHomeApp(i)
                tv.visibility = View.GONE
            } else {
                populatedCount++
                if (isEditMode) tv.text = "↕ ${tv.text}"
            }
        }

        if (isEditMode) {
            binding.editModeBar.visibility = View.VISIBLE
            val hasFreeSlot = prefs.nextFreeHomeAppSlot() != null
            binding.addHomeApp.visibility = if (hasFreeSlot) View.VISIBLE else View.GONE
            binding.addHomeFolder.visibility = if (hasFreeSlot) View.VISIBLE else View.GONE
            binding.doneEditMode.visibility = View.VISIBLE
            attachEditModeDragListeners(populatedCount)
        } else if (populatedCount == 0) {
            binding.editModeBar.visibility = View.VISIBLE
            binding.addHomeApp.visibility = View.VISIBLE
            binding.addHomeFolder.visibility = View.VISIBLE
            binding.doneEditMode.visibility = View.GONE
            attachNormalHomeAppListeners()
        } else {
            binding.editModeBar.visibility = View.GONE
            attachNormalHomeAppListeners()
        }
    }

    private fun attachNormalHomeAppListeners() {
        val ctx = context ?: return
        for (i in 1..12) {
            val v = homeAppView(i)
            v.translationY = 0f
            v.alpha = 1f
            v.scaleX = 1f
            v.scaleY = 1f
            v.setOnTouchListener(getViewSwipeTouchListener(ctx, v))
        }
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun attachEditModeDragListeners(total: Int) {
        val touchSlop = android.view.ViewConfiguration.get(requireContext()).scaledTouchSlop
        for (i in 1..total) {
            val initialView = homeAppView(i)
            initialView.setOnTouchListener(object : View.OnTouchListener {
                private var currentLoc = i
                private var startRawY = 0f
                private var moved = false

                private fun resetAll() {
                    for (k in 1..12) {
                        homeAppView(k).apply {
                            translationY = 0f
                            alpha = 1f
                            scaleX = 1f
                            scaleY = 1f
                        }
                    }
                }

                private fun highlight(v: View) {
                    v.alpha = 0.7f
                    v.scaleX = 1.05f
                    v.scaleY = 1.05f
                }

                private fun viewCenterY(v: View): Float {
                    val loc = IntArray(2)
                    v.getLocationOnScreen(loc)
                    return loc[1] + v.height / 2f
                }

                override fun onTouch(v: View, event: MotionEvent): Boolean {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            currentLoc = i
                            startRawY = event.rawY
                            moved = false
                            highlight(homeAppView(currentLoc))
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                            return true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dy = event.rawY - startRawY
                            if (kotlin.math.abs(dy) > touchSlop) moved = true
                            val activeView = homeAppView(currentLoc)
                            activeView.translationY = dy
                            val activeCenterY = viewCenterY(activeView)

                            if (currentLoc > 1) {
                                val prevView = homeAppView(currentLoc - 1)
                                if (activeCenterY < viewCenterY(prevView)) {
                                    swapVisualAndPrefs(currentLoc, currentLoc - 1, event.rawY)
                                }
                            }
                            if (currentLoc < total) {
                                val nextView = homeAppView(currentLoc + 1)
                                if (activeCenterY > viewCenterY(nextView)) {
                                    swapVisualAndPrefs(currentLoc, currentLoc + 1, event.rawY)
                                }
                            }
                            return true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                            resetAll()
                            if (!moved && event.actionMasked == MotionEvent.ACTION_UP) {
                                showEditAppMenu(homeAppView(currentLoc), currentLoc)
                            } else {
                                populateHomeScreen(true)
                            }
                            return true
                        }
                    }
                    return false
                }

                private fun swapVisualAndPrefs(from: Int, to: Int, rawY: Float) {
                    prefs.swapHomeApps(from, to)
                    val fromTv = homeAppView(from) as TextView
                    val toTv = homeAppView(to) as TextView
                    val tmp = fromTv.text
                    fromTv.text = toTv.text
                    toTv.text = tmp
                    fromTv.translationY = 0f
                    fromTv.alpha = 1f
                    fromTv.scaleX = 1f
                    fromTv.scaleY = 1f
                    currentLoc = to
                    startRawY = rawY
                    highlight(toTv)
                }
            })
        }
    }

    private fun setHomeAppText(
        textView: TextView,
        appName: String,
        packageName: String,
        userString: String,
        isShortcut: Boolean,
        shortcutId: String?,
    ): Boolean {
        // Get user handle for the app/shortcut
        val userHandle = getUserHandleFromString(requireContext(), userString)

        // If it's a shortcut, verify it still exists
        if (isShortcut) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
                textView.text = ""
                return false
            }
            val launcherApps = requireContext().getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps

            // Query for the specific shortcut
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            }

            try {
                val shortcuts = launcherApps.getShortcuts(query, userHandle)
                // Check if our shortcut still exists
                if (shortcuts?.any { it.id == shortcutId } == true) {
                    textView.text = appName
                    return true
                }
                textView.text = ""
                return false
            } catch (e: Exception) {
                e.printStackTrace()
                textView.text = ""
                return false
            }
        }

        // Regular app check
        if (isPackageInstalled(requireContext(), packageName, userString)) {
            textView.text = appName
            return true
        }
        textView.text = ""
        return false
    }

    private fun hideHomeApps() {
        binding.homeApp1.visibility = View.GONE
        binding.homeApp2.visibility = View.GONE
        binding.homeApp3.visibility = View.GONE
        binding.homeApp4.visibility = View.GONE
        binding.homeApp5.visibility = View.GONE
        binding.homeApp6.visibility = View.GONE
        binding.homeApp7.visibility = View.GONE
        binding.homeApp8.visibility = View.GONE
        binding.homeApp9.visibility = View.GONE
        binding.homeApp10.visibility = View.GONE
        binding.homeApp11.visibility = View.GONE
        binding.homeApp12.visibility = View.GONE
    }

    private fun launchAppOrShortcut(
        appName: String,
        packageName: String,
        activityClassName: String?,
        shortcutId: String?,
        isShortcut: Boolean,
        userString: String,
        fallback: (() -> Unit)? = null,
    ) {
        if (appName.isEmpty()) {
            showLongPressToast()
            return
        }
        if (isShortcut && !shortcutId.isNullOrEmpty()) {
            launchShortcut(
                packageName = packageName,
                shortcutId = shortcutId,
                shortcutLabel = appName,
                userString = userString
            )
        } else if (packageName.isNotEmpty()) {
            launchApp(
                appName = appName,
                packageName = packageName,
                activityClassName = activityClassName,
                userString = userString
            )
        } else {
            fallback?.invoke()
        }
    }

    private fun launchShortcut(shortcutId: String, packageName: String, shortcutLabel: String, userString: String) {
        viewModel.selectedApp(
            AppModel.PinnedShortcut(
                shortcutId = shortcutId,
                appLabel = shortcutLabel,
                user = getUserHandleFromString(requireContext(), userString),
                key = null,
                appPackage = packageName,
                isNew = false,
            ),
            Constants.FLAG_LAUNCH_APP
        )
    }

    private fun launchApp(appName: String, packageName: String, activityClassName: String?, userString: String) {
        viewModel.selectedApp(
            AppModel.App(
                appLabel = appName,
                key = null,
                appPackage = packageName,
                activityClassName = activityClassName,
                isNew = false,
                user = getUserHandleFromString(requireContext(), userString)
            ),
            Constants.FLAG_LAUNCH_APP
        )
    }

    private fun applyWallpaperDim() {
        val alpha = when (prefs.wallpaperDim) {
            1 -> 64
            2 -> 128
            3 -> 192
            else -> 0
        }
        binding.mainLayout.setBackgroundColor(android.graphics.Color.argb(alpha, 0, 0, 0))
    }

    private fun applyHomeSizeScale() {
        val fontScale = resources.configuration.fontScale.coerceAtLeast(0.01f)
        val factor = prefs.homeSizeScale / fontScale
        fun scaled(dimen: Int) = resources.getDimension(dimen) * factor
        binding.clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaled(R.dimen.time_size))
        binding.date.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaled(R.dimen.date_size))
        binding.tvScreenTime.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaled(R.dimen.date_size))
        binding.setDefaultLauncher.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaled(R.dimen.text_medium))
        binding.firstRunTips.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaled(R.dimen.text_small))
        binding.addHomeApp.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaled(R.dimen.text_small))
        binding.addHomeFolder.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaled(R.dimen.text_small))
        binding.doneEditMode.setTextSize(TypedValue.COMPLEX_UNIT_PX, scaled(R.dimen.text_small))
        val appSize = scaled(R.dimen.text_large)
        for (i in 1..12) {
            (homeAppView(i) as TextView).setTextSize(TypedValue.COMPLEX_UNIT_PX, appSize)
        }
    }

    private fun updateHomeFooterSpacing() {
        binding.homeFooter.post {
            if (_binding == null) return@post
            val minBottom = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                binding.homeAppsLayout.paddingTop
            } else {
                48.dpToPx()
            }
            binding.homeAppsLayout.updatePadding(bottom = maxOf(minBottom, binding.homeFooter.height))
        }
    }

    private fun applyHomeAppSpacing() {
        val paddingPx = when (prefs.homeAppSpacing) {
            0 -> 8.dpToPx()
            2 -> 22.dpToPx()
            else -> 14.dpToPx()
        }
        for (i in 1..12) {
            val v = homeAppView(i)
            v.setPadding(v.paddingLeft, paddingPx, v.paddingRight, paddingPx)
        }
    }

    private fun homeAppView(location: Int): View = when (location) {
        1 -> binding.homeApp1
        2 -> binding.homeApp2
        3 -> binding.homeApp3
        4 -> binding.homeApp4
        5 -> binding.homeApp5
        6 -> binding.homeApp6
        7 -> binding.homeApp7
        8 -> binding.homeApp8
        9 -> binding.homeApp9
        10 -> binding.homeApp10
        11 -> binding.homeApp11
        else -> binding.homeApp12
    }

    private fun homeAppFlag(location: Int): Int = when (location) {
        9 -> Constants.FLAG_SET_HOME_APP_9
        10 -> Constants.FLAG_SET_HOME_APP_10
        11 -> Constants.FLAG_SET_HOME_APP_11
        12 -> Constants.FLAG_SET_HOME_APP_12
        else -> location
    }

    private fun onHomeAppLongClicked(anchor: View, location: Int) {
        if (isEditMode) {
            showHomeItemMenu(anchor, location)
            return
        }
        val hasApp = prefs.getAppName(location).isNotEmpty()
        val isFolder = prefs.isFolder(location)
        if (!hasApp && !isFolder) {
            showAppList(homeAppFlag(location), false, true)
            return
        }
        showHomeItemMenu(anchor, location)
    }

    private fun showEditAppMenu(anchor: View, location: Int) = showHomeItemMenu(anchor, location)

    private fun showHomeItemMenu(anchor: View, location: Int) {
        val isFolder = prefs.isFolder(location)
        val title = if (isFolder) {
            prefs.getAppName(location).ifEmpty { getString(R.string.folder) }
        } else {
            prefs.getAppName(location)
        }
        val total = (1..12).count { prefs.isHomeSlotPopulated(it) }
        val items = mutableListOf<ActionMenuItem>()
        fun add(id: Int, res: Int, destructive: Boolean = false) {
            items.add(ActionMenuItem(id, getString(res), destructive))
        }

        if (isEditMode) {
            if (location > 1) add(HomeMenuAction.MOVE_UP, R.string.move_up)
            if (location < total) add(HomeMenuAction.MOVE_DOWN, R.string.move_down)
        }
        if (isFolder) {
            add(HomeMenuAction.EDIT_FOLDER, R.string.edit_folder)
            add(HomeMenuAction.RENAME, R.string.rename_folder)
            add(HomeMenuAction.MOVE_ITEM_OUT, R.string.move_item_out)
            add(HomeMenuAction.UNGROUP, R.string.ungroup_folder)
            add(HomeMenuAction.REMOVE_HOME, R.string.remove_from_home_screen, destructive = true)
        } else {
            add(HomeMenuAction.OPEN, R.string.open_app)
            add(HomeMenuAction.RENAME, R.string.rename)
            add(HomeMenuAction.CHANGE, R.string.change_app)
            add(HomeMenuAction.MOVE_TO_FOLDER, R.string.move_to_folder)
            add(HomeMenuAction.INFO, R.string.info)
            if (!prefs.getIsShortcut(location)) add(HomeMenuAction.HIDE, R.string.hide)
            add(HomeMenuAction.REMOVE_HOME, R.string.remove_from_home_screen, destructive = true)
            add(
                HomeMenuAction.UNINSTALL,
                if (prefs.getIsShortcut(location)) R.string.remove_shortcut else R.string.delete,
                destructive = true,
            )
        }
        if (!isEditMode) add(HomeMenuAction.EDIT_HOME, R.string.edit_home_apps)

        anchor.showActionMenu(title, items) { item ->
            when (item.id) {
                HomeMenuAction.OPEN -> homeAppClicked(location)
                HomeMenuAction.RENAME -> if (isFolder) promptRenameFolder(location) else promptRenameHomeApp(location)
                HomeMenuAction.CHANGE -> showAppList(homeAppFlag(location), true, true)
                HomeMenuAction.MOVE_TO_FOLDER -> showMoveToFolderDialog(location)
                HomeMenuAction.INFO -> openHomeAppInfo(location)
                HomeMenuAction.HIDE -> hideHomeApp(location)
                HomeMenuAction.REMOVE_HOME -> removeHomeApp(location)
                HomeMenuAction.UNINSTALL -> uninstallHomeApp(location)
                HomeMenuAction.EDIT_HOME -> {
                    isEditMode = true
                    populateHomeScreen(true)
                }
                HomeMenuAction.EDIT_FOLDER ->
                    promptFolderNameAndPickApps(location, prefs.getAppName(location), prefs.getFolderApps(location))
                HomeMenuAction.MOVE_ITEM_OUT -> showMoveItemOutMenu(anchor, location)
                HomeMenuAction.UNGROUP -> moveAllOutOfFolder(location)
                HomeMenuAction.MOVE_UP -> {
                    prefs.swapHomeApps(location, location - 1)
                    populateHomeScreen(true)
                }
                HomeMenuAction.MOVE_DOWN -> {
                    prefs.swapHomeApps(location, location + 1)
                    populateHomeScreen(true)
                }
            }
        }
    }

    private fun showMoveItemOutMenu(anchor: View, location: Int) {
        val folderApps = prefs.getFolderApps(location)
        if (folderApps.isEmpty()) return
        anchor.showActionMenu(
            title = prefs.getAppName(location).ifEmpty { getString(R.string.folder) },
            items = folderApps.mapIndexed { index, app -> ActionMenuItem(index, app.name) },
        ) { item ->
            val targetSlot = prefs.nextFreeHomeAppSlot()
            val moved = folderApps.removeAt(item.id)
            if (targetSlot != null) {
                prefs.setAppName(targetSlot, moved.name)
                prefs.setAppPackage(targetSlot, moved.appPackage)
                prefs.setAppActivityClassName(targetSlot, moved.activityClassName)
                prefs.setAppUser(targetSlot, moved.user)
                prefs.setIsShortcut(targetSlot, false)
                prefs.setShortcutId(targetSlot, "")
                prefs.setFolderApps(targetSlot, emptyList())
            }
            when (folderApps.size) {
                0 -> prefs.clearHomeApp(location)
                1 -> {
                    val only = folderApps.first()
                    prefs.setFolderApps(location, emptyList())
                    prefs.setAppName(location, only.name)
                    prefs.setAppPackage(location, only.appPackage)
                    prefs.setAppActivityClassName(location, only.activityClassName)
                    prefs.setAppUser(location, only.user)
                }
                else -> prefs.setFolderApps(location, folderApps)
            }
            prefs.compactHomeApps()
            populateHomeScreen(true)
        }
    }

    private fun moveAllOutOfFolder(location: Int) {
        val folderApps = prefs.getFolderApps(location)
        if (folderApps.isEmpty()) return
        val first = folderApps.removeAt(0)
        prefs.setFolderApps(location, emptyList())
        prefs.setAppName(location, first.name)
        prefs.setAppPackage(location, first.appPackage)
        prefs.setAppActivityClassName(location, first.activityClassName)
        prefs.setAppUser(location, first.user)
        prefs.setIsShortcut(location, false)
        prefs.setShortcutId(location, "")

        for (app in folderApps) {
            val slot = prefs.nextFreeHomeAppSlot() ?: break
            prefs.setAppName(slot, app.name)
            prefs.setAppPackage(slot, app.appPackage)
            prefs.setAppActivityClassName(slot, app.activityClassName)
            prefs.setAppUser(slot, app.user)
            prefs.setIsShortcut(slot, false)
            prefs.setShortcutId(slot, "")
            prefs.setFolderApps(slot, emptyList())
        }
        prefs.compactHomeApps()
        populateHomeScreen(true)
    }

    private fun showMoveToFolderDialog(location: Int) {
        val existingFolders = (1..12).filter { it != location && prefs.isFolder(it) }
        val labels = existingFolders.map {
            prefs.getAppName(it).ifEmpty { getString(R.string.folder) }
        } + getString(R.string.new_folder)

        val currentApp = Prefs.HomeFolderApp(
            name = prefs.getAppName(location),
            appPackage = prefs.getAppPackage(location),
            activityClassName = prefs.getAppActivityClassName(location),
            user = prefs.getAppUser(location),
        )

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(R.string.move_to_folder)
            .setItems(labels.toTypedArray()) { _, which ->
                if (which < existingFolders.size) {
                    val targetSlot = existingFolders[which]
                    val apps = prefs.getFolderApps(targetSlot)
                    if (apps.none { it.appPackage == currentApp.appPackage && it.user == currentApp.user }) {
                        apps.add(currentApp)
                        prefs.setFolderApps(targetSlot, apps)
                    }
                    prefs.clearHomeApp(location)
                    prefs.compactHomeApps()
                    populateHomeScreen(true)
                } else {
                    promptFolderNameAndPickApps(location, "", listOf(currentApp))
                }
            }
            .show()
            .fixTouchOffsetAfterShow()
    }

    private fun promptFolderNameAndPickApps(
        slot: Int,
        initialName: String,
        preselected: List<Prefs.HomeFolderApp>,
    ) {
        val input = android.widget.EditText(requireContext()).apply {
            hint = getString(R.string.folder_name)
            setText(initialName)
            setSingleLine()
            val pad = 20.dpToPx()
            setPadding(pad, pad, pad, pad)
        }
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(if (initialName.isEmpty()) R.string.new_folder else R.string.edit_folder)
            .setView(input)
            .setPositiveButton(R.string.okay) { _, _ ->
                val name = input.text.toString().trim().ifEmpty { getString(R.string.folder) }
                showFolderAppsChecklist(slot, name, preselected)
            }
            .setNegativeButton(R.string.close, null)
            .show()
            .fixTouchOffsetAfterShow()
    }

    private fun showFolderAppsChecklist(
        slot: Int,
        folderName: String,
        preselected: List<Prefs.HomeFolderApp>,
    ) {
        val allApps = (viewModel.appList.value ?: emptyList())
            .filterIsInstance<AppModel.App>()
            .sortedBy { it.appLabel.lowercase() }
        if (allApps.isEmpty()) {
            viewModel.getAppList(true)
            return
        }

        val selectedKeys = preselected.map { "${it.appPackage}|${it.user}" }.toMutableSet()
        val density = resources.displayMetrics.density
        val pad = (16 * density).toInt()

        val search = android.widget.EditText(requireContext()).apply {
            hint = getString(R.string.search_apps)
            setSingleLine()
            setPadding(pad, pad / 2, pad, pad / 2)
        }
        val listView = android.widget.ListView(requireContext()).apply {
            choiceMode = android.widget.AbsListView.CHOICE_MODE_MULTIPLE
        }

        fun visibleApps(query: String): List<AppModel.App> {
            val q = query.trim().lowercase()
            return if (q.isEmpty()) allApps
            else allApps.filter { it.appLabel.lowercase().contains(q) }
        }

        fun bindList(query: String) {
            val visible = visibleApps(query)
            val labels = visible.map { it.appLabel }.toTypedArray()
            listView.adapter = android.widget.ArrayAdapter(
                requireContext(),
                android.R.layout.simple_list_item_multiple_choice,
                labels
            )
            visible.forEachIndexed { index, app ->
                listView.setItemChecked(index, "${app.appPackage}|${app.user}" in selectedKeys)
            }
            listView.setOnItemClickListener { _, _, position, _ ->
                val app = visible[position]
                val key = "${app.appPackage}|${app.user}"
                if (listView.isItemChecked(position)) selectedKeys.add(key) else selectedKeys.remove(key)
            }
        }

        bindList("")
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                bindList(s?.toString().orEmpty())
            }
        })

        val container = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            addView(
                search,
                android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            addView(
                listView,
                android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    (360 * density).toInt()
                )
            )
        }

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(folderName)
            .setView(container)
            .setPositiveButton(R.string.save) { _, _ ->
                val selected = allApps
                    .filter { "${it.appPackage}|${it.user}" in selectedKeys }
                    .map { app ->
                        Prefs.HomeFolderApp(
                            name = app.appLabel,
                            appPackage = app.appPackage,
                            activityClassName = app.activityClassName ?: "",
                            user = app.user.toString(),
                        )
                    }
                when (selected.size) {
                    0 -> removeHomeApp(slot)
                    else -> {
                        prefs.setAppName(slot, folderName)
                        prefs.setAppPackage(slot, selected.first().appPackage)
                        prefs.setAppActivityClassName(slot, selected.first().activityClassName)
                        prefs.setAppUser(slot, selected.first().user)
                        prefs.setFolderApps(slot, selected)
                        populateHomeScreen(true)
                    }
                }
            }
            .setNegativeButton(R.string.close, null)
            .show()
            .fixTouchOffsetAfterShow()
    }

    private fun removeHomeApp(location: Int) {
        prefs.clearHomeApp(location)
        prefs.compactHomeApps()
        populateHomeScreen(true)
        requireContext().showToast(getString(R.string.removed_from_home_screen))
    }

    private fun promptRenameFolder(location: Int) {
        promptRename(prefs.getAppName(location).ifEmpty { getString(R.string.folder) }) { name ->
            prefs.setAppName(location, name)
            populateHomeScreen(true)
        }
    }

    private fun promptRenameHomeApp(location: Int) {
        promptRename(prefs.getAppName(location)) { name ->
            val identifier = if (prefs.getIsShortcut(location)) {
                app.olauncher.data.shortcutIdentity(
                    prefs.getAppPackage(location),
                    prefs.getShortcutId(location),
                    prefs.getAppUser(location),
                )
            } else {
                prefs.getAppPackage(location)
            }
            prefs.setAppRenameLabel(identifier, name)
            prefs.applyRenameToHome(
                prefs.getAppPackage(location),
                prefs.getAppUser(location),
                name,
                if (prefs.getIsShortcut(location)) prefs.getShortcutId(location) else "",
            )
            viewModel.getAppList()
            populateHomeScreen(true)
        }
    }

    private fun promptRename(current: String, onSave: (String) -> Unit) {
        val input = android.widget.EditText(requireContext()).apply {
            setText(current)
            setSingleLine()
            setSelectAllOnFocus(true)
            val pad = 20.dpToPx()
            setPadding(pad, pad, pad, pad)
        }
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(R.string.rename)
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) onSave(name)
            }
            .setNegativeButton(R.string.close, null)
            .show()
            .fixTouchOffsetAfterShow()
    }

    private fun openHomeAppInfo(location: Int) {
        openAppInfo(
            requireContext(),
            getUserHandleFromString(requireContext(), prefs.getAppUser(location)),
            prefs.getAppPackage(location),
        )
    }

    private fun hideHomeApp(location: Int) {
        val appModel = homeAppModel(location) ?: return
        if (!hideOrShowApp(requireContext(), prefs, appModel, showHidden = false)) return
        viewModel.getAppList()
        viewModel.getHiddenApps()
        requireContext().showToast(getString(R.string.app_hidden))
        if (prefs.firstHide) {
            prefs.firstHide = false
            viewModel.showDialog.postValue(Constants.Dialog.HIDDEN)
            findNavController().navigate(R.id.action_mainFragment_to_settingsFragment)
        }
    }

    private fun uninstallHomeApp(location: Int) {
        val appModel = homeAppModel(location) ?: return
        requireContext().uninstallOrRemove(appModel)
        if (appModel is AppModel.PinnedShortcut) {
            removeHomeApp(location)
            viewModel.getAppList()
        }
    }

    private fun homeAppModel(location: Int): AppModel? {
        val packageName = prefs.getAppPackage(location)
        if (packageName.isBlank()) return null
        val user = getUserHandleFromString(requireContext(), prefs.getAppUser(location))
        return if (prefs.getIsShortcut(location)) {
            AppModel.PinnedShortcut(
                shortcutId = prefs.getShortcutId(location),
                appLabel = prefs.getAppName(location),
                user = user,
                key = null,
                appPackage = packageName,
                isNew = false,
            )
        } else {
            AppModel.App(
                appLabel = prefs.getAppName(location),
                key = null,
                appPackage = packageName,
                activityClassName = prefs.getAppActivityClassName(location),
                isNew = false,
                user = user,
            )
        }
    }

    private fun showRemoveFromFolderMenu(anchor: View, location: Int) {
        val folderApps = prefs.getFolderApps(location)
        if (folderApps.isEmpty()) return
        anchor.showPopupMenu(
            configure = { menu ->
                folderApps.forEachIndexed { index, app ->
                    menu.add(android.view.Menu.NONE, index, index, app.name)
                }
            }
        ) { item ->
            folderApps.removeAt(item.itemId)
            when (folderApps.size) {
                0 -> removeHomeApp(location)
                1 -> {
                    val only = folderApps.first()
                    prefs.setFolderApps(location, emptyList())
                    prefs.setAppName(location, only.name)
                    prefs.setAppPackage(location, only.appPackage)
                    prefs.setAppActivityClassName(location, only.activityClassName)
                    prefs.setAppUser(location, only.user)
                    populateHomeScreen(true)
                }
                else -> {
                    prefs.setFolderApps(location, folderApps)
                    populateHomeScreen(true)
                }
            }
        }
    }

    private fun homeAppClicked(location: Int) {
        if (isEditMode) {
            showEditAppMenu(homeAppView(location), location)
            return
        }
        val folderApps = prefs.getFolderApps(location)
        if (folderApps.isNotEmpty()) {
            val items = folderApps.mapIndexed { index, app -> ActionMenuItem(index, app.name) } +
                ActionMenuItem(-1, getString(R.string.edit_folder))
            homeAppView(location).showActionMenu(
                title = prefs.getAppName(location).ifEmpty { getString(R.string.folder) },
                items = items,
                onItemLongClick = { item ->
                    if (item.id in folderApps.indices) showFolderAppMenu(location, item.id)
                },
            ) { item ->
                if (item.id < 0) {
                    promptFolderNameAndPickApps(location, prefs.getAppName(location), prefs.getFolderApps(location))
                } else {
                    val app = folderApps[item.id]
                    launchApp(app.name, app.appPackage, app.activityClassName, app.user)
                }
            }
            return
        }
        launchAppOrShortcut(
            appName = prefs.getAppName(location),
            packageName = prefs.getAppPackage(location),
            activityClassName = prefs.getAppActivityClassName(location),
            shortcutId = prefs.getShortcutId(location),
            isShortcut = prefs.getIsShortcut(location),
            userString = prefs.getAppUser(location)
        )
    }

    private fun openSwipeRightApp() {
        if (!prefs.swipeRightEnabled) return
        launchAppOrShortcut(
            appName = prefs.appNameSwipeRight,
            packageName = prefs.appPackageSwipeRight,
            activityClassName = prefs.appActivityClassNameRight,
            shortcutId = prefs.shortcutIdSwipeRight,
            isShortcut = prefs.isShortcutSwipeRight,
            userString = prefs.appUserSwipeRight,
            fallback = { openDialerApp(requireContext()) }
        )
    }

    private fun openSwipeLeftApp() {
        if (!prefs.swipeLeftEnabled) return
        launchAppOrShortcut(
            appName = prefs.appNameSwipeLeft,
            packageName = prefs.appPackageSwipeLeft,
            activityClassName = prefs.appActivityClassNameSwipeLeft,
            shortcutId = prefs.shortcutIdSwipeLeft,
            isShortcut = prefs.isShortcutSwipeLeft,
            userString = prefs.appUserSwipeLeft,
            fallback = { openCameraApp(requireContext()) }
        )
    }

    private fun showAppList(flag: Int, rename: Boolean = false, includeHiddenApps: Boolean = false) {
        viewModel.getAppList(includeHiddenApps)
        try {
            findNavController().navigate(
                R.id.action_mainFragment_to_appListFragment,
                Bundle().apply {
                    putInt(Constants.Key.FLAG, flag)
                    putBoolean(Constants.Key.RENAME, rename)
                }
            )
        } catch (e: Exception) {
            findNavController().navigate(
                R.id.appListFragment,
                Bundle().apply {
                    putInt(Constants.Key.FLAG, flag)
                    putBoolean(Constants.Key.RENAME, rename)
                }
            )
            e.printStackTrace()
        }
    }

    private fun lockPhone() {
        requireActivity().runOnUiThread {
            try {
                deviceManager.lockNow()
            } catch (e: SecurityException) {
                requireContext().showToast(getString(R.string.please_turn_on_double_tap_to_unlock), Toast.LENGTH_LONG)
                findNavController().navigate(R.id.action_mainFragment_to_settingsFragment)
            } catch (e: Exception) {
                requireContext().showToast(getString(R.string.launcher_failed_to_lock_device), Toast.LENGTH_LONG)
                prefs.lockModeOn = false
            }
        }
    }

    private fun showStatusBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
            requireActivity().window.insetsController?.show(WindowInsets.Type.statusBars())
        else
            @Suppress("DEPRECATION", "InlinedApi")
            requireActivity().window.decorView.apply {
                systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            }
    }

    private fun hideStatusBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
            requireActivity().window.insetsController?.hide(WindowInsets.Type.statusBars())
        else {
            @Suppress("DEPRECATION")
            requireActivity().window.decorView.apply {
                systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE or View.SYSTEM_UI_FLAG_FULLSCREEN
            }
        }
    }

    private fun changeAppTheme() {
        if (prefs.dailyWallpaper.not()) return
        val changedAppTheme = getChangedAppTheme(requireContext(), prefs.appTheme)
        prefs.appTheme = changedAppTheme
        if (prefs.dailyWallpaper) {
            setPlainWallpaperByTheme(requireContext(), changedAppTheme)
            viewModel.setWallpaperWorker()
        }
        requireActivity().recreate()
    }

    private fun openScreenTimeDigitalWellbeing() {
        if (prefs.screenTimeAppPackage.isNotBlank()) {
            launchApp(
                "Screen Time",
                prefs.screenTimeAppPackage,
                prefs.screenTimeAppClassName,
                prefs.screenTimeAppUser
            )
            return
        }
        val intent = Intent()
        try {
            intent.setClassName(
                Constants.DIGITAL_WELLBEING_PACKAGE_NAME,
                Constants.DIGITAL_WELLBEING_ACTIVITY
            )
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                intent.setClassName(
                    Constants.DIGITAL_WELLBEING_SAMSUNG_PACKAGE_NAME,
                    Constants.DIGITAL_WELLBEING_SAMSUNG_ACTIVITY
                )
                startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun showLongPressToast() = requireContext().showToast(getString(R.string.long_press_to_select_app))

    private fun textOnClick(view: View) = onClick(view)

    private fun textOnLongClick(view: View) = onLongClick(view)

    private fun getSwipeGestureListener(context: Context): View.OnTouchListener {
        return object : OnSwipeTouchListener(context) {
            override fun onSwipeLeft() {
                super.onSwipeLeft()
                openSwipeLeftApp()
            }

            override fun onSwipeRight() {
                super.onSwipeRight()
                openSwipeRightApp()
            }

            override fun onSwipeUp() {
                super.onSwipeUp()
                showAppList(Constants.FLAG_LAUNCH_APP)
            }

            override fun onSwipeDown() {
                super.onSwipeDown()
                handleSwipeDown()
            }

            override fun onLongClick() {
                super.onLongClick()
                try {
                    findNavController().navigate(R.id.action_mainFragment_to_settingsFragment)
                    viewModel.firstOpen(false)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            override fun onDoubleClick() {
                super.onDoubleClick()
                if (!prefs.lockModeOn) return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
                    binding.lock.performClick()
                else
                    lockPhone()
            }
        }
    }

    private fun getViewSwipeTouchListener(context: Context, view: View): View.OnTouchListener {
        return object : ViewSwipeTouchListener(context, view) {
            override fun onSwipeLeft() {
                super.onSwipeLeft()
                openSwipeLeftApp()
            }

            override fun onSwipeRight() {
                super.onSwipeRight()
                openSwipeRightApp()
            }

            override fun onSwipeUp() {
                super.onSwipeUp()
                showAppList(Constants.FLAG_LAUNCH_APP)
            }

            override fun onSwipeDown() {
                super.onSwipeDown()
                handleSwipeDown()
            }

            override fun onLongClick(view: View) {
                super.onLongClick(view)
                textOnLongClick(view)
            }

            override fun onClick(view: View) {
                super.onClick(view)
                textOnClick(view)
            }
        }
    }

    private fun showFolderAppMenu(location: Int, index: Int) {
        val folderApps = prefs.getFolderApps(location)
        val app = folderApps.getOrNull(index) ?: return
        val appModel = AppModel.App(
            appLabel = app.name,
            key = null,
            appPackage = app.appPackage,
            activityClassName = app.activityClassName,
            isNew = false,
            user = getUserHandleFromString(requireContext(), app.user),
        )
        val items = listOf(
            ActionMenuItem(HomeMenuAction.OPEN, getString(R.string.open_app)),
            ActionMenuItem(HomeMenuAction.RENAME, getString(R.string.rename)),
            ActionMenuItem(HomeMenuAction.INFO, getString(R.string.info)),
            ActionMenuItem(HomeMenuAction.HIDE, getString(R.string.hide)),
            ActionMenuItem(HomeMenuAction.MOVE_ITEM_OUT, getString(R.string.move_item_out)),
            ActionMenuItem(HomeMenuAction.REMOVE_HOME, getString(R.string.remove_from_folder), destructive = true),
            ActionMenuItem(HomeMenuAction.UNINSTALL, getString(R.string.delete), destructive = true),
        )
        homeAppView(location).showActionMenu(app.name, items) { item ->
            when (item.id) {
                HomeMenuAction.OPEN -> launchApp(app.name, app.appPackage, app.activityClassName, app.user)
                HomeMenuAction.RENAME -> promptRename(app.name) { name ->
                    prefs.setAppRenameLabel(app.appPackage, name)
                    prefs.applyRenameToHome(app.appPackage, app.user, name)
                    viewModel.getAppList()
                    populateHomeScreen(true)
                }
                HomeMenuAction.INFO -> openAppInfo(requireContext(), appModel.user, app.appPackage)
                HomeMenuAction.HIDE -> {
                    if (hideOrShowApp(requireContext(), prefs, appModel, showHidden = false)) {
                        viewModel.getAppList()
                        viewModel.getHiddenApps()
                        requireContext().showToast(getString(R.string.app_hidden))
                    }
                }
                HomeMenuAction.MOVE_ITEM_OUT -> showMoveItemOutMenu(homeAppView(location), location)
                HomeMenuAction.REMOVE_HOME -> {
                    folderApps.removeAt(index)
                    when (folderApps.size) {
                        0 -> removeHomeApp(location)
                        1 -> {
                            val only = folderApps.first()
                            prefs.setFolderApps(location, emptyList())
                            prefs.setAppName(location, only.name)
                            prefs.setAppPackage(location, only.appPackage)
                            prefs.setAppActivityClassName(location, only.activityClassName)
                            prefs.setAppUser(location, only.user)
                            populateHomeScreen(true)
                        }
                        else -> {
                            prefs.setFolderApps(location, folderApps)
                            populateHomeScreen(true)
                        }
                    }
                }
                HomeMenuAction.UNINSTALL -> requireContext().uninstallOrRemove(appModel)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

private object HomeMenuAction {
    const val OPEN = 1
    const val RENAME = 2
    const val CHANGE = 3
    const val MOVE_TO_FOLDER = 4
    const val INFO = 5
    const val HIDE = 6
    const val REMOVE_HOME = 7
    const val UNINSTALL = 8
    const val EDIT_HOME = 9
    const val EDIT_FOLDER = 10
    const val MOVE_ITEM_OUT = 11
    const val UNGROUP = 12
    const val MOVE_UP = 13
    const val MOVE_DOWN = 14
}