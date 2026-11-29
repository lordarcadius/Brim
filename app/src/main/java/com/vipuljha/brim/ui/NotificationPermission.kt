package com.vipuljha.brim.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.vipuljha.brim.ui.mvi.OnResume

enum class NotificationRequest { None, ShowDialog, OpenSettings }

/**
 * Android shows its notification dialog if the app never asked, or once more after a single denial
 * (when it reports a rationale is due). After that, or before Android 13, only settings can help.
 */
fun notificationRequest(sdk: Int, enabled: Boolean, asked: Boolean, rationale: Boolean): NotificationRequest = when {
    enabled -> NotificationRequest.None
    notificationsBlocked(sdk, enabled, asked, rationale) -> NotificationRequest.OpenSettings
    else -> NotificationRequest.ShowDialog
}

fun notificationsBlocked(sdk: Int, enabled: Boolean, asked: Boolean, rationale: Boolean): Boolean =
    !enabled && (sdk < Build.VERSION_CODES.TIRAMISU || (asked && !rationale))

@Stable
class NotificationPermission internal constructor() {
    /** True when a tap can only open system settings. */
    var blocked by mutableStateOf(false)
        internal set

    internal var onRequest: () -> Unit = {}

    fun request() = onRequest()
}

/** Asks for notifications the right way: the system dialog when Android allows it, settings otherwise. */
@Composable
fun rememberNotificationPermission(onResult: (Boolean) -> Unit = {}): NotificationPermission {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val result by rememberUpdatedState(onResult)
    val permission = remember(context) { NotificationPermission() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permission.blocked = blocked(context, prefs.getBoolean(KEY_ASKED, false))
        result(granted)
    }
    SideEffect {
        permission.onRequest = {
            val asked = prefs.getBoolean(KEY_ASKED, false)
            when (notificationRequest(Build.VERSION.SDK_INT, enabled(context), asked, rationale(context))) {
                NotificationRequest.None -> Unit

                NotificationRequest.ShowDialog -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    prefs.edit { putBoolean(KEY_ASKED, true) }
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }

                NotificationRequest.OpenSettings -> SystemSettings.notifications(context)
            }
        }
    }
    OnResume { permission.blocked = blocked(context, prefs.getBoolean(KEY_ASKED, false)) }
    return permission
}

private fun enabled(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

private fun rationale(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    val activity = context.findActivity() ?: return false
    return ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
}

private fun blocked(context: Context, asked: Boolean) =
    notificationsBlocked(Build.VERSION.SDK_INT, enabled(context), asked, rationale(context))

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val PREFS = "permission_requests"
private const val KEY_ASKED = "notifications_asked"
