package app.olauncher.helper

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.annotation.MenuRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import app.olauncher.data.Prefs
import app.olauncher.databinding.DialogBaseBinding

/**
 * Shows a popup menu hanging off the end edge of this view.
 * [configure] can add or tweak items before the menu is shown.
 */
fun View.showPopupMenu(
    @MenuRes menuRes: Int = 0,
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
    if (visibleItems.size > 2) {
        val labels = visibleItems.map { it.title?.toString().orEmpty() }
        val listPopup = androidx.appcompat.widget.ListPopupWindow(context).apply {
            anchorView = this@showPopupMenu
            isModal = true
            setAdapter(
                android.widget.ArrayAdapter(
                    context,
                    android.R.layout.simple_list_item_1,
                    labels
                )
            )
            width = androidx.appcompat.widget.ListPopupWindow.WRAP_CONTENT
            val maxHeight = (context.resources.displayMetrics.heightPixels * 0.6f).toInt()
            height = androidx.appcompat.widget.ListPopupWindow.WRAP_CONTENT
            setContentWidth(
                (labels.maxOfOrNull { it.length } ?: 12)
                    .coerceAtLeast(12)
                    .let { (it * 14 * context.resources.displayMetrics.density).toInt() }
                    .coerceIn(
                        (160 * context.resources.displayMetrics.density).toInt(),
                        context.resources.displayMetrics.widthPixels - (32 * context.resources.displayMetrics.density).toInt()
                    )
            )
            // Cap height after measuring by using a fixed max when list is long.
            if (visibleItems.size > 8) height = maxHeight
            setOnItemClickListener { _, _, position, _ ->
                dismiss()
                onItemClick(visibleItems[position])
            }
        }
        listPopup.show()
        return popup
    }
    popup.setOnMenuItemClickListener { item ->
        onItemClick(item)
        true
    }
    popup.show()
    return popup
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
