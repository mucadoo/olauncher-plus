package app.olauncher.helper

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.BaseAdapter
import android.widget.TextView
import androidx.annotation.MenuRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.ListPopupWindow
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.databinding.DialogBaseBinding

data class ActionMenuItem(
    val id: Int,
    val title: String,
    val destructive: Boolean = false,
)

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
    val popup = PopupMenu(context, this, Gravity.END)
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

    val labels = buildList {
        if (!title.isNullOrBlank()) add(title)
        addAll(items.map { it.title })
    }
    val density = context.resources.displayMetrics.density
    val listPopup = ListPopupWindow(context).apply {
        anchorView = this@showActionMenu
        isModal = true
        setBackgroundDrawable(ContextCompat.getDrawable(context, R.drawable.bg_action_menu))
        setAdapter(ActionMenuAdapter(context, title, items))
        width = ListPopupWindow.WRAP_CONTENT
        height = ListPopupWindow.WRAP_CONTENT
        setDropDownGravity(Gravity.END)
        setContentWidth(
            (labels.maxOfOrNull { it.length } ?: 12)
                .coerceAtLeast(12)
                .let { (it * 12 * density).toInt() }
                .coerceIn(
                    (240 * density).toInt(),
                    context.resources.displayMetrics.widthPixels - (32 * density).toInt()
                )
        )
        val maxHeight = (context.resources.displayMetrics.heightPixels * 0.62f).toInt()
        if (items.size > 7) height = maxHeight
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
    if (onItemLongClick != null) {
        listPopup.listView?.setOnItemLongClickListener { _, _, position, _ ->
            val item = items.getOrNull(actionMenuItemIndex(title, position)) ?: return@setOnItemLongClickListener false
            listPopup.dismiss()
            onItemLongClick(item)
            true
        }
    }
}

private fun actionMenuItemIndex(title: String?, position: Int): Int =
    if (title.isNullOrBlank()) position else position - 1

private class ActionMenuAdapter(
    private val context: Context,
    private val title: String?,
    private val items: List<ActionMenuItem>,
) : BaseAdapter() {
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
    val dialog = OlDialog(this)
    val binding = DialogBaseBinding.inflate(LayoutInflater.from(dialog.context))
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
    val dialog = OlDialog(this)
    val binding = DialogBaseBinding.inflate(LayoutInflater.from(dialog.context))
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
