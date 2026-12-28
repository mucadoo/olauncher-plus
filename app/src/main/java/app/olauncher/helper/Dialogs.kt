package app.olauncher.helper

import android.content.Context
import android.graphics.Rect
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.annotation.MenuRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.ListPopupWindow
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.databinding.DialogBaseBinding
import kotlin.math.max
import kotlin.math.min

data class ActionMenuItem(
    val id: Int,
    val title: String,
    val destructive: Boolean = false,
)

internal data class ActionMenuPlacement(
    val height: Int,
    val verticalOffset: Int,
    val scrolls: Boolean,
)

/**
 * Places a drop-down so it stays inside [viewportTop, viewportBottom].
 * [ListPopupWindow] puts the popup top at `anchorBottom + verticalOffset`
 * when it does not overlap the anchor, so a negative offset opens upward.
 */
internal fun placeActionMenuVertically(
    contentHeight: Int,
    anchorTop: Int,
    anchorBottom: Int,
    viewportTop: Int,
    viewportBottom: Int,
    margin: Int,
): ActionMenuPlacement {
    val minTop = viewportTop + margin
    val maxBottom = viewportBottom - margin
    val maxHeight = (maxBottom - minTop).coerceAtLeast(1)
    val height = contentHeight.coerceIn(1, maxHeight)
    val spaceBelow = maxBottom - anchorBottom
    val spaceAbove = anchorTop - minTop
    val preferredTop = when {
        height <= spaceBelow -> anchorBottom
        height <= spaceAbove -> anchorTop - height
        spaceAbove >= spaceBelow -> maxBottom - height
        else -> minTop
    }
    val maxTop = (maxBottom - height).coerceAtLeast(minTop)
    val top = preferredTop.coerceIn(minTop, maxTop)
    return ActionMenuPlacement(
        height = height,
        verticalOffset = top - anchorBottom,
        scrolls = contentHeight > height,
    )
}

/**
 * Shows a popup menu hanging off the end edge of this view.
 * [configure] can add or tweak items before the menu is shown.
 */
fun View.showPopupMenu(
    @MenuRes menuRes: Int = 0,
    title: CharSequence? = null,
    configure: (Menu) -> Unit = {},
    onItemClick: (MenuItem) -> Unit,
): PopupMenu {
    val popup = PopupMenu(context.withTextSize(), this, Gravity.END)
    if (menuRes != 0) popup.menuInflater.inflate(menuRes, popup.menu)
    configure(popup.menu)
    val visibleItems = (0 until popup.menu.size())
        .map { popup.menu.getItem(it) }
        .filter { it.isVisible }
    // Long lists use ListPopupWindow (anchored to this view) so translucent
    // status/nav bars can't shift dialog touch targets off by one row.
    if (visibleItems.size > 2 || !title.isNullOrBlank()) {
        showActionMenu(
            title = title?.toString(),
            items = visibleItems.map { ActionMenuItem(it.itemId, it.title?.toString().orEmpty()) },
        ) { item ->
            visibleItems.firstOrNull { it.itemId == item.id }?.let(onItemClick)
        }
        return popup
    }
    popup.setOnMenuItemClickListener { item ->
        onItemClick(item)
        true
    }
    popup.show()
    return popup
}

fun View.showActionMenu(
    title: String? = null,
    items: List<ActionMenuItem>,
    onItemLongClick: ((ActionMenuItem) -> Unit)? = null,
    onItemClick: (ActionMenuItem) -> Unit,
) {
    if (items.isEmpty()) return
    val originalScaleX = scaleX
    val originalScaleY = scaleY
    animate().scaleX(1.04f).scaleY(1.04f).setDuration(90).start()

    val menuContext = context.withTextSize()
    val adapter = ActionMenuAdapter(menuContext, title, items)
    val viewport = visibleViewport()
    val density = resources.displayMetrics.density
    val margin = (12 * density).toInt()
    val maxWidth = (viewport.width() - margin * 2).coerceAtLeast((160 * density).toInt())
    val minWidth = min((240 * density).toInt(), maxWidth)
    val measured = measureActionMenu(adapter, maxWidth)
    val popupWidth = measured.first.coerceIn(minWidth, maxWidth)
    val contentHeight = measureActionMenu(adapter, popupWidth).second

    val anchorOnScreen = IntArray(2)
    getLocationOnScreen(anchorOnScreen)
    val anchorTop = anchorOnScreen[1]
    val anchorBottom = anchorTop + height

    val preferredLeft = anchorOnScreen[0].coerceAtLeast(viewport.left + margin)
    val popupLeft = if (preferredLeft + popupWidth <= viewport.right - margin) {
        preferredLeft
    } else {
        (viewport.right - margin - popupWidth).coerceAtLeast(viewport.left + margin)
    }
    val horizontalOffset = popupLeft - anchorOnScreen[0]
    val placement = placeActionMenuVertically(
        contentHeight = contentHeight,
        anchorTop = anchorTop,
        anchorBottom = anchorBottom,
        viewportTop = viewport.top,
        viewportBottom = viewport.bottom,
        margin = margin,
    )

    val listPopup = ListPopupWindow(menuContext).apply {
        anchorView = this@showActionMenu
        isModal = true
        setBackgroundDrawable(ContextCompat.getDrawable(menuContext, R.drawable.bg_action_menu))
        setAdapter(adapter)
        width = popupWidth
        height = placement.height
        setDropDownGravity(Gravity.START)
        this.horizontalOffset = horizontalOffset
        verticalOffset = placement.verticalOffset
        setOverlapAnchor(false)
        setOnItemClickListener { _, _, position, _ ->
            val item = items.getOrNull(actionMenuItemIndex(title, position)) ?: return@setOnItemClickListener
            dismiss()
            onItemClick(item)
        }
        setOnDismissListener {
            this@showActionMenu.animate().scaleX(originalScaleX).scaleY(originalScaleY).setDuration(90).start()
        }
    }
    listPopup.show()
    listPopup.listView?.apply {
        divider = null
        dividerHeight = 0
        overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        isVerticalScrollBarEnabled = placement.scrolls
        choiceMode = ListView.CHOICE_MODE_NONE
    }
    if (onItemLongClick != null) {
        listPopup.listView?.setOnItemLongClickListener { _, _, position, _ ->
            val item = items.getOrNull(actionMenuItemIndex(title, position)) ?: return@setOnItemLongClickListener false
            listPopup.dismiss()
            onItemLongClick(item)
            true
        }
    }
}

private fun View.visibleViewport(): Rect {
    val root = rootView
    val origin = IntArray(2)
    root.getLocationOnScreen(origin)
    val width = root.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
    val height = root.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
    val insets = ViewCompat.getRootWindowInsets(this)?.getInsets(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
    )
    val left = origin[0] + (insets?.left ?: 0)
    val top = origin[1] + (insets?.top ?: 0)
    val right = origin[0] + width - (insets?.right ?: 0)
    val bottom = origin[1] + height - (insets?.bottom ?: 0)
    return Rect(left, top, right.coerceAtLeast(left + 1), bottom.coerceAtLeast(top + 1))
}

private fun measureActionMenu(adapter: ActionMenuAdapter, maxWidth: Int): Pair<Int, Int> {
    val widthSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST)
    val heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
    var contentWidth = 0
    var contentHeight = 0
    for (position in 0 until adapter.count) {
        val row = adapter.getView(position, null, adapter.measureParent)
        row.measure(widthSpec, heightSpec)
        contentWidth = max(contentWidth, row.measuredWidth)
        contentHeight += row.measuredHeight
    }
    return contentWidth to contentHeight
}

private fun actionMenuItemIndex(title: String?, position: Int): Int =
    if (title.isNullOrBlank()) position else position - 1

private class ActionMenuAdapter(
    private val context: Context,
    private val title: String?,
    private val items: List<ActionMenuItem>,
) : BaseAdapter() {
    val measureParent: ViewGroup = android.widget.FrameLayout(context)
    private val hasTitle = !title.isNullOrBlank()

    override fun getCount(): Int = items.size + if (hasTitle) 1 else 0
    override fun getItem(position: Int): Any =
        if (hasTitle && position == 0) title.orEmpty() else items[actionMenuItemIndex(title, position)]
    override fun getItemId(position: Int): Long = position.toLong()
    override fun getViewTypeCount(): Int = 2
    override fun getItemViewType(position: Int): Int = if (hasTitle && position == 0) 0 else 1
    override fun isEnabled(position: Int): Boolean = !(hasTitle && position == 0)

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val inflater = LayoutInflater.from(context)
        return if (getItemViewType(position) == 0) {
            val view = convertView ?: inflater.inflate(R.layout.item_action_menu_title, parent, false)
            (view as TextView).text = title
            view
        } else {
            val view = convertView ?: inflater.inflate(R.layout.item_action_menu, parent, false)
            val item = items[actionMenuItemIndex(title, position)]
            (view as TextView).apply {
                text = item.title
                alpha = if (item.destructive) 0.72f else 1f
            }
            view
        }
    }
}

/** Clears translucent/fullscreen flags that cause dialog list taps to hit the wrong row. */
fun android.app.Dialog.fixTouchOffsetAfterShow() {
    window?.apply {
        clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            setDecorFitsSystemWindows(true)
        }
    }
}

/**
 * App dialog: shows without bringing back a hidden status bar, and blurs the
 * screen behind it on Android 12+, fading blur and dialog out together on dismiss.
 */
class OlDialog(context: Context) : AlertDialog(context) {

    private var blur: WindowBlur? = null

    fun showRespectingStatusBar() {
        val window = window
        if (window == null || Prefs(context).showStatusBar) {
            show()
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            show()
            window.hideStatusBar()
            window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        }
        fixTouchOffsetAfterShow()
        blur = this.window?.let { WindowBlur(it).apply { fadeIn() } }
    }

    override fun dismiss() {
        val blur = blur ?: return super.dismiss()
        this.blur = null
        blur.fadeOut { super.dismiss() }
    }
}

/**
 * Builds a dialog using the app's own layout: a title row with a close icon,
 * an optional [message] or custom [content], and a text [action] at the end.
 * [content] receives the container so the inflated view keeps its XML margins.
 */
fun Context.createDialog(
    @StringRes title: Int,
    @StringRes action: Int,
    @StringRes message: Int = 0,
    @StringRes neutral: Int = 0,
    onNeutral: () -> Unit = {},
    onAction: () -> Unit = {},
    content: ((ViewGroup) -> View)? = null,
): OlDialog {
    val scaled = withTextSize()
    val dialog = OlDialog(scaled)
    val binding = DialogBaseBinding.inflate(LayoutInflater.from(scaled))
    binding.tvTitle.setText(title)
    binding.tvAction.setText(action)
    if (message != 0) {
        binding.tvMessage.setText(message)
        binding.tvMessage.isVisible = true
    }
    if (neutral != 0) {
        binding.tvNeutral.setText(neutral)
        binding.tvNeutral.isVisible = true
    }
    content?.let {
        binding.contentContainer.addView(it(binding.contentContainer))
        binding.contentContainer.isVisible = true
    }
    dialog.setView(binding.root)
    binding.ivClose.setOnClickListener { dialog.dismiss() }
    binding.tvNeutral.setOnClickListener {
        onNeutral()
        dialog.dismiss()
    }
    binding.tvAction.setOnClickListener {
        onAction()
        dialog.dismiss()
    }
    return dialog
}

/** Title with a close icon, a message and a single action. */
fun Context.showMessageDialog(
    @StringRes title: Int,
    @StringRes message: Int,
    @StringRes action: Int,
    onAction: () -> Unit,
): OlDialog {
    val dialog = createDialog(title, action, message = message, onAction = onAction)
    dialog.showRespectingStatusBar()
    return dialog
}

/** Title with a close icon, a formatted message string, and a single action. */
fun Context.showMessageDialog(
    @StringRes title: Int,
    messageText: CharSequence,
    @StringRes action: Int,
    onAction: () -> Unit,
): OlDialog {
    val scaled = withTextSize()
    val dialog = OlDialog(scaled)
    val binding = DialogBaseBinding.inflate(LayoutInflater.from(scaled))
    binding.tvTitle.setText(title)
    binding.tvMessage.text = messageText
    binding.tvMessage.isVisible = true
    binding.tvAction.setText(action)
    dialog.setView(binding.root)
    binding.ivClose.setOnClickListener { dialog.dismiss() }
    binding.tvAction.setOnClickListener {
        onAction()
        dialog.dismiss()
    }
    dialog.showRespectingStatusBar()
    return dialog
}
