package app.olauncher.ui

import android.content.Context
import android.os.Bundle
import android.text.Spannable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.Recycler
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppModel
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import app.olauncher.databinding.FragmentAppDrawerBinding
import app.olauncher.helper.ActionMenuItem
import app.olauncher.helper.applySafeDrawingInsets
import app.olauncher.helper.asHomeFolderApp
import app.olauncher.helper.dpToPx
import app.olauncher.helper.hideKeyboard
import app.olauncher.helper.hideOrShowApp
import app.olauncher.helper.homeShortcutId
import app.olauncher.helper.isEinkDisplay
import app.olauncher.helper.isSystemAnimationsDisabled
import app.olauncher.helper.openAppInfo
import app.olauncher.helper.openSearch
import app.olauncher.helper.openUrl
import app.olauncher.helper.showActionMenu
import app.olauncher.helper.showKeyboard
import app.olauncher.helper.showToast
import app.olauncher.helper.uninstallOrRemove

class AppDrawerFragment : BaseFragment() {

    private lateinit var prefs: Prefs
    private lateinit var adapter: AppDrawerAdapter
    private lateinit var linearLayoutManager: LinearLayoutManager
    private var searchTextView: TextView? = null
    private var cachedIsCjkKeyboard: Boolean? = null

    private var flag = Constants.FLAG_LAUNCH_APP
    private var canRename = false
    private var currentAppList: List<AppModel>? = null
    private var currentPrivateSpaceApps: List<AppModel>? = null
    private var currentPrivateSpaceLocked: Boolean = true
    private var currentPrivateSpaceAvailable: Boolean = false

    private val viewModel: MainViewModel by activityViewModels()
    private var _binding: FragmentAppDrawerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAppDrawerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())
        arguments?.let {
            flag = it.getInt(Constants.Key.FLAG, Constants.FLAG_LAUNCH_APP)
            canRename = it.getBoolean(Constants.Key.RENAME, false)
        }

        initViews()
        initSearch()
        initAdapter()
        initObservers()
        initClickListeners()
        binding.root.applySafeDrawingInsets()
        keepListClearOfKeyboard()
    }

    // Keyboard height must not reflow the weighted drawer, or the app rows jump upward.
    private fun keepListClearOfKeyboard() {
        val recycler = binding.recyclerView
        val initialBottom = recycler.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(recycler) { view, insets ->
            val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val barBottom = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            ).bottom
            view.updatePadding(bottom = initialBottom + (imeBottom - barBottom).coerceAtLeast(0))
            insets
        }
        ViewCompat.requestApplyInsets(recycler)
    }

    private fun initViews() {
        binding.search.visibility = if (prefs.showAppDrawerSearch || canRename) View.VISIBLE else View.GONE
        if (flag == Constants.FLAG_HIDDEN_APPS)
            binding.search.queryHint = getString(R.string.hidden_apps)
        else if (flag != Constants.FLAG_LAUNCH_APP)
            binding.search.queryHint = getString(R.string.please_select_an_app)
        else
            binding.search.queryHint = getString(R.string.search_apps)
        try {
            searchTextView = binding.search.findViewById(androidx.appcompat.R.id.search_src_text)
            searchTextView?.gravity = prefs.appLabelAlignment
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun initSearch() {
        binding.search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                if (query?.startsWith("!") == true)
                    requireContext().openUrl(Constants.URL_DUCK_SEARCH + query.replace(" ", "%20"))
                else if (adapter.itemCount == 0)
                    requireContext().openSearch(query?.trim())
                else
                    adapter.launchFirstInList()
                return true
            }

            override fun onQueryTextChange(newText: String): Boolean {
                try {
                    adapter.allowAutoLaunch = prefs.autoOpenSingleResult && !isSearchComposing()
                    adapter.filter.filter(newText)
                    binding.appRename.visibility =
                        if (canRename && newText.isNotBlank()) View.VISIBLE else View.GONE
                    updateEmptySearchState()
                    return true
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                return false
            }
        })
    }

    private fun isSearchComposing(): Boolean {
        val text = searchTextView?.text
        if (text !is Spannable) return false
        val start = BaseInputConnection.getComposingSpanStart(text)
        val end = BaseInputConnection.getComposingSpanEnd(text)
        if (start !in 0 until end) return false
        return isCjkKeyboard()
    }

    private fun isCjkKeyboard(): Boolean {
        cachedIsCjkKeyboard?.let { return it }
        val result = try {
            val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            val subtype = imm.currentInputMethodSubtype
            val language = when {
                subtype == null -> ""
                subtype.languageTag.isNotEmpty() -> subtype.languageTag // e.g. "zh-CN", "ja-JP", "en-US"
                else -> {
                    @Suppress("DEPRECATION")
                    subtype.locale
                }
            }
            language.startsWith("zh") || language.startsWith("ja") || language.startsWith("ko")
        } catch (e: Exception) {
            false
        }
        cachedIsCjkKeyboard = result
        return result
    }

    private fun getTodaysUsageMillisByPackage(): Map<String, Long> {
        return try {
            val usm = requireContext().getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            usm.queryAndAggregateUsageStats(cal.timeInMillis, System.currentTimeMillis())
                .mapValues { it.value.totalTimeInForeground }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun getTodaysUsageByPackage(): Map<String, String> {
        return try {
            val usm = requireContext().getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val stats = usm.queryAndAggregateUsageStats(cal.timeInMillis, System.currentTimeMillis())
            val result = mutableMapOf<String, String>()
            for ((pkg, usage) in stats) {
                val mins = usage.totalTimeInForeground / 60000L
                if (mins >= 1) {
                    val h = mins / 60
                    val m = mins % 60
                    result[pkg] = if (h > 0) "${h}h ${m}m" else "${m}m"
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun initAdapter() {
        adapter = AppDrawerAdapter(
            flag,
            prefs.appLabelAlignment,
            prefs.showNotificationDots,
            prefs.showAppIcons,
            prefs.monochromeIcons,
            if (prefs.showAppUsageInDrawer) getTodaysUsageByPackage() else emptyMap(),
            appClickListener = { appModel ->
                viewModel.selectedApp(appModel, flag)
                if (flag == Constants.FLAG_LAUNCH_APP || flag == Constants.FLAG_HIDDEN_APPS)
                    findNavController().popBackStack(R.id.mainFragment, false)
                else
                    closeDrawer()
            },
            appInfoListener = {
                openAppInfo(
                    requireContext(),
                    it.user,
                    it.appPackage
                )
                findNavController().popBackStack(R.id.mainFragment, false)
            },
            appDeleteListener = { appModel ->
                requireContext().uninstallOrRemove(appModel)
                viewModel.getAppList()
            },
            appHideListener = { appModel, position ->
                if (appModel is AppModel.PinnedShortcut) {
                    requireContext().showToast(getString(R.string.hiding_pinned_shortcuts_not_supported))
                    return@AppDrawerAdapter
                }
                adapter.appFilteredList.removeAt(position)
                adapter.notifyItemRemoved(position)
                adapter.appsList.remove(appModel)

                val newSet = mutableSetOf<String>()
                newSet.addAll(prefs.hiddenApps)
                if (flag == Constants.FLAG_HIDDEN_APPS)
                    newSet.remove(appModel.appPackage + "|" + appModel.user.toString())
                else
                    newSet.add(appModel.appPackage + "|" + appModel.user.toString())

                prefs.hiddenApps = newSet
                if (newSet.isEmpty())
                    closeDrawer()
                if (prefs.firstHide) {
                    binding.search.hideKeyboard()
                    prefs.firstHide = false
                    viewModel.showDialog.postValue(Constants.Dialog.HIDDEN)
                    findNavController().navigate(R.id.action_appListFragment_to_settingsFragment2)
                }
                viewModel.getAppList()
                viewModel.getHiddenApps()
            },
            appRenameListener = { appModel, renameLabel ->
                val identifier = when (appModel) {
                    is AppModel.PinnedShortcut -> appModel.identity
                    is AppModel.App -> appModel.appPackage
                    else -> return@AppDrawerAdapter
                }
                prefs.setAppRenameLabel(identifier, renameLabel)
                prefs.applyRenameToHome(
                    appModel.appPackage,
                    appModel.user.toString(),
                    renameLabel,
                    homeShortcutId(appModel),
                )
                viewModel.getAppList()
                viewModel.refreshHome(true)
            },
            appLongPressListener = { appModel, holder ->
                showDrawerAppMenu(appModel, holder)
            },
            privateSpaceToggleListener = {
                viewModel.togglePrivateSpaceLock()
            },
            privateSpaceSettingsListener = {
                viewModel.openPrivateSpaceSettings()
                findNavController().popBackStack(R.id.mainFragment, false)
            },
        ).also {
            it.onResultsPublished = { updateEmptySearchState() }
        }

        linearLayoutManager = object : LinearLayoutManager(requireContext()) {
            override fun scrollVerticallyBy(
                dx: Int,
                recycler: Recycler,
                state: RecyclerView.State,
            ): Int {
                val scrollRange = super.scrollVerticallyBy(dx, recycler, state)
                val overScroll = dx - scrollRange
                if (overScroll < -10 && binding.recyclerView.scrollState == RecyclerView.SCROLL_STATE_DRAGGING)
                    checkMessageAndExit()
                return scrollRange
            }
        }

        binding.recyclerView.layoutManager = linearLayoutManager
        binding.recyclerView.adapter = adapter
        binding.alphabetIndex.visibility = if (prefs.showAlphabetIndex) View.VISIBLE else View.GONE
        val indexPad = if (prefs.showAlphabetIndex) 36.dpToPx() else 0
        binding.recyclerView.setPaddingRelative(
            binding.recyclerView.paddingStart,
            binding.recyclerView.paddingTop,
            indexPad,
            binding.recyclerView.paddingBottom,
        )
        binding.alphabetIndex.onLetterSelected = { letter ->
            val index = adapter.appFilteredList.indexOfFirst { app ->
                app.appLabel.isNotEmpty() && app.appLabel.first().uppercaseChar() >= letter
            }
            if (index >= 0) {
                binding.search.hideKeyboard()
                linearLayoutManager.scrollToPositionWithOffset(index, 0)
            }
        }
        binding.recyclerView.addOnScrollListener(getRecyclerViewOnScrollListener())
        binding.recyclerView.itemAnimator = null
        if (requireContext().isEinkDisplay())
            binding.recyclerView.overScrollMode = View.OVER_SCROLL_NEVER
        else if (requireContext().isSystemAnimationsDisabled().not())
            binding.recyclerView.layoutAnimation =
                AnimationUtils.loadLayoutAnimation(requireContext(), R.anim.layout_anim_from_bottom)
    }

    private fun initObservers() {
        viewModel.firstOpen.observe(viewLifecycleOwner) {
        }
        if (flag == Constants.FLAG_HIDDEN_APPS) {
            viewModel.hiddenApps.observe(viewLifecycleOwner) {
                it?.let {
                    adapter.setAppList(it.toMutableList())
                }
            }
        } else {
            viewModel.appList.observe(viewLifecycleOwner) {
                currentAppList = it
                updateCombinedAppList()
            }
            if (flag == Constants.FLAG_LAUNCH_APP) {
                viewModel.privateSpaceAvailable.observe(viewLifecycleOwner) {
                    currentPrivateSpaceAvailable = it
                    updateCombinedAppList()
                }
                viewModel.privateSpaceLocked.observe(viewLifecycleOwner) {
                    currentPrivateSpaceLocked = it
                    updateCombinedAppList()
                }
                viewModel.privateSpaceApps.observe(viewLifecycleOwner) {
                    currentPrivateSpaceApps = it
                    updateCombinedAppList()
                }
            }
        }
    }

    private fun updateCombinedAppList() {
        val apps = currentAppList ?: return
        val sortedApps = when (prefs.appDrawerSortOrder) {
            1 -> apps.sortedByDescending { it.appLabel.lowercase() }
            2 -> {
                val usageMillis = getTodaysUsageMillisByPackage()
                apps.sortedWith(
                    compareByDescending<AppModel> { usageMillis[it.appPackage] ?: 0L }
                        .thenBy { it.appLabel.lowercase() }
                )
            }
            else -> apps
        }
        val combined = sortedApps.toMutableList()

        if (flag == Constants.FLAG_LAUNCH_APP && currentPrivateSpaceAvailable) {
            combined.add(AppModel.PrivateSpaceHeader(isLocked = currentPrivateSpaceLocked))
            if (!currentPrivateSpaceLocked) {
                currentPrivateSpaceApps?.let { combined.addAll(it) }
            }
        }

        adapter.setAppList(combined)
        adapter.filter.filter(binding.search.query)
        updateEmptySearchState()
    }

    private fun updateEmptySearchState() {
        if (_binding == null || !::adapter.isInitialized) return
        val query = binding.search.query
        val hasApps = adapter.appFilteredList.any { it.appPackage.isNotEmpty() }
        binding.emptySearch.isVisible = query.isNotBlank() && !hasApps
    }

    private fun showDrawerAppMenu(appModel: AppModel, holder: AppDrawerAdapter.ViewHolder) {
        if (appModel.appPackage.isEmpty()) return
        binding.search.hideKeyboard()
        val isShortcut = appModel is AppModel.PinnedShortcut
        val onHome = prefs.isPinnedOnHome(
            appModel.appPackage,
            appModel.user.toString(),
            isShortcut,
            homeShortcutId(appModel),
        )
        val selecting = flag != Constants.FLAG_LAUNCH_APP && flag != Constants.FLAG_HIDDEN_APPS
        val items = mutableListOf<ActionMenuItem>()
        fun add(id: Int, res: Int, destructive: Boolean = false) {
            items.add(ActionMenuItem(id, getString(res), destructive))
        }
        if (!selecting) add(DrawerMenuAction.OPEN, R.string.open_app)
        if (!selecting) {
            if (onHome) add(DrawerMenuAction.REMOVE_HOME, R.string.remove_from_home_screen)
            else add(DrawerMenuAction.ADD_HOME, R.string.add_to_home_screen)
            if (appModel is AppModel.App) add(DrawerMenuAction.ADD_FOLDER, R.string.add_to_folder)
        }
        if (flag != Constants.FLAG_HIDDEN_APPS) add(DrawerMenuAction.RENAME, R.string.rename)
        if (!isShortcut) {
            add(
                DrawerMenuAction.HIDE,
                if (flag == Constants.FLAG_HIDDEN_APPS) R.string.adapter_show else R.string.hide,
            )
        }
        add(DrawerMenuAction.INFO, R.string.info)
        add(
            DrawerMenuAction.UNINSTALL,
            if (isShortcut) R.string.remove_shortcut else R.string.delete,
            destructive = true,
        )

        holder.itemView.showActionMenu(appModel.appLabel, items) { item ->
            when (item.id) {
                DrawerMenuAction.OPEN -> {
                    viewModel.selectedApp(appModel, Constants.FLAG_LAUNCH_APP)
                    findNavController().popBackStack(R.id.mainFragment, false)
                }
                DrawerMenuAction.ADD_HOME -> addDrawerAppToHome(appModel)
                DrawerMenuAction.REMOVE_HOME -> {
                    prefs.removeFromHome(
                        appModel.appPackage,
                        appModel.user.toString(),
                        isShortcut,
                        homeShortcutId(appModel),
                    )
                    viewModel.refreshHome(true)
                    requireContext().showToast(getString(R.string.removed_from_home_screen))
                }
                DrawerMenuAction.ADD_FOLDER -> showAddToFolderMenu(holder.itemView, appModel)
                DrawerMenuAction.RENAME -> holder.startRename()
                DrawerMenuAction.HIDE -> hideDrawerApp(appModel, holder.bindingAdapterPosition)
                DrawerMenuAction.INFO -> {
                    openAppInfo(requireContext(), appModel.user, appModel.appPackage)
                    findNavController().popBackStack(R.id.mainFragment, false)
                }
                DrawerMenuAction.UNINSTALL -> {
                    requireContext().uninstallOrRemove(appModel)
                    viewModel.getAppList()
                }
            }
        }
    }

    private fun addDrawerAppToHome(appModel: AppModel) {
        val pinned = prefs.pinToHome(
            name = appModel.appLabel,
            packageName = appModel.appPackage,
            activityClassName = (appModel as? AppModel.App)?.activityClassName.orEmpty(),
            user = appModel.user.toString(),
            isShortcut = appModel is AppModel.PinnedShortcut,
            shortcutId = homeShortcutId(appModel),
        )
        if (pinned) {
            viewModel.refreshHome(true)
            requireContext().showToast(getString(R.string.added_to_home_screen))
        } else {
            requireContext().showToast(getString(R.string.home_screen_full))
        }
    }

    private fun showAddToFolderMenu(anchor: View, appModel: AppModel) {
        val folderApp = appModel.asHomeFolderApp() ?: return
        val folders = prefs.homeFolders()
        val items = folders.map { ActionMenuItem(it.first, it.second.ifEmpty { getString(R.string.folder) }) } +
            ActionMenuItem(DrawerMenuAction.NEW_FOLDER, getString(R.string.create_folder))
        anchor.showActionMenu(getString(R.string.add_to_folder), items) { item ->
            if (item.id == DrawerMenuAction.NEW_FOLDER) {
                if (prefs.createFolderWithApp(getString(R.string.folder), folderApp)) {
                    viewModel.refreshHome(true)
                    requireContext().showToast(getString(R.string.added_to_folder))
                } else {
                    requireContext().showToast(getString(R.string.home_screen_full))
                }
            } else {
                prefs.addAppToFolder(item.id, folderApp)
                viewModel.refreshHome(true)
                requireContext().showToast(getString(R.string.added_to_folder))
            }
        }
    }

    private fun hideDrawerApp(appModel: AppModel, position: Int) {
        if (!hideOrShowApp(requireContext(), prefs, appModel, showHidden = flag == Constants.FLAG_HIDDEN_APPS)) return
        if (position in adapter.appFilteredList.indices) {
            adapter.appFilteredList.removeAt(position)
            adapter.notifyItemRemoved(position)
            adapter.appsList.remove(appModel)
        }
        if (prefs.hiddenApps.isEmpty() && flag == Constants.FLAG_HIDDEN_APPS)
            closeDrawer()
        if (prefs.firstHide && flag != Constants.FLAG_HIDDEN_APPS) {
            binding.search.hideKeyboard()
            prefs.firstHide = false
            viewModel.showDialog.postValue(Constants.Dialog.HIDDEN)
            findNavController().navigate(R.id.action_appListFragment_to_settingsFragment2)
        }
        viewModel.getAppList()
        viewModel.getHiddenApps()
    }

    private fun initClickListeners() {
        binding.appRename.setOnClickListener {
            val name = binding.search.query.toString().trim()
            if (name.isEmpty()) {
                requireContext().showToast(getString(R.string.type_a_new_app_name_first))
                binding.search.showKeyboard()
                return@setOnClickListener
            }

            when (flag) {
                Constants.FLAG_SET_HOME_APP_1 -> prefs.appName1 = name
                Constants.FLAG_SET_HOME_APP_2 -> prefs.appName2 = name
                Constants.FLAG_SET_HOME_APP_3 -> prefs.appName3 = name
                Constants.FLAG_SET_HOME_APP_4 -> prefs.appName4 = name
                Constants.FLAG_SET_HOME_APP_5 -> prefs.appName5 = name
                Constants.FLAG_SET_HOME_APP_6 -> prefs.appName6 = name
                Constants.FLAG_SET_HOME_APP_7 -> prefs.appName7 = name
                Constants.FLAG_SET_HOME_APP_8 -> prefs.appName8 = name
                Constants.FLAG_SET_HOME_APP_9 -> prefs.setAppName(9, name)
                Constants.FLAG_SET_HOME_APP_10 -> prefs.setAppName(10, name)
                Constants.FLAG_SET_HOME_APP_11 -> prefs.setAppName(11, name)
                Constants.FLAG_SET_HOME_APP_12 -> prefs.setAppName(12, name)
            }
            viewModel.refreshHome(true)
            closeDrawer()
        }
    }

    private fun getRecyclerViewOnScrollListener(): RecyclerView.OnScrollListener {
        return object : RecyclerView.OnScrollListener() {

            var onTop = false

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                when (newState) {

                    RecyclerView.SCROLL_STATE_DRAGGING -> {
                        onTop = !recyclerView.canScrollVertically(-1)
                        if (onTop)
                            binding.search.hideKeyboard()
                    }

                    RecyclerView.SCROLL_STATE_IDLE -> {
                        if (!recyclerView.canScrollVertically(1))
                            binding.search.hideKeyboard()
                        else if (!recyclerView.canScrollVertically(-1))
                            if (!onTop && isRemoving.not())
                                binding.search.showKeyboard(prefs.autoShowKeyboard)
                    }
                }
            }
        }
    }

    private fun checkMessageAndExit() {
        closeDrawer()
    }

    // Pops only the drawer. A plain popBackStack() from a late overscroll frame could pop the
    // home screen too, leaving a drawer that auto-launch and back can't close (#766)
    private fun closeDrawer() = findNavController().popBackStack(R.id.appListFragment, true)

    override fun onStart() {
        super.onStart()
        cachedIsCjkKeyboard = null
        if (prefs.showAppDrawerSearch)
            binding.search.showKeyboard(prefs.autoShowKeyboard)
    }

    override fun onStop() {
        binding.search.hideKeyboard()
        super.onStop()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        searchTextView = null
        _binding = null
    }
}

private object DrawerMenuAction {
    const val OPEN = 1
    const val ADD_HOME = 2
    const val REMOVE_HOME = 3
    const val ADD_FOLDER = 4
    const val RENAME = 5
    const val HIDE = 6
    const val INFO = 7
    const val UNINSTALL = 8
    const val NEW_FOLDER = 100
}
