package app.olauncher.helper

import android.content.Context
import android.os.Build
import android.os.Process
import app.olauncher.R
import app.olauncher.data.AppModel
import app.olauncher.data.Prefs

fun Context.uninstallOrRemove(appModel: AppModel) {
    when (appModel) {
        is AppModel.PrivateSpaceHeader -> {}
        is AppModel.PinnedShortcut ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                deletePinnedShortcut(
                    packageName = appModel.appPackage,
                    shortcutIdToDelete = appModel.shortcutId,
                    user = appModel.user,
                )
            }

        is AppModel.App -> {
            if (appModel.user != Process.myUserHandle()) {
                openAppInfo(this, appModel.user, appModel.appPackage)
            } else if (isSystemApp(appModel.appPackage, appModel.user)) {
                showToast(getString(R.string.system_app_cannot_delete))
                openAppInfo(this, appModel.user, appModel.appPackage)
            } else {
                uninstall(appModel.appPackage)
            }
        }
    }
}

fun hideOrShowApp(context: Context, prefs: Prefs, appModel: AppModel, showHidden: Boolean): Boolean {
    if (appModel is AppModel.PinnedShortcut) {
        context.showToast(context.getString(R.string.hiding_pinned_shortcuts_not_supported))
        return false
    }
    if (appModel.appPackage.isBlank()) return false
    val key = appModel.appPackage + "|" + appModel.user.toString()
    val hidden = prefs.hiddenApps.toMutableSet()
    if (showHidden) hidden.remove(key) else hidden.add(key)
    prefs.hiddenApps = hidden
    return true
}

fun renameIdentifier(appModel: AppModel): String? = when (appModel) {
    is AppModel.PinnedShortcut -> appModel.identity
    is AppModel.App -> appModel.appPackage
    else -> null
}

fun AppModel.asHomeFolderApp(): Prefs.HomeFolderApp? = when (this) {
    is AppModel.App -> Prefs.HomeFolderApp(
        name = appLabel,
        appPackage = appPackage,
        activityClassName = activityClassName ?: "",
        user = user.toString(),
    )
    else -> null
}

fun homeShortcutId(appModel: AppModel): String =
    (appModel as? AppModel.PinnedShortcut)?.shortcutId.orEmpty()
