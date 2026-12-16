package eu.flashsoft.automatic_data_disconnect
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import androidx.core.content.edit

object OemHelper {
    private const val PREF_OEM_PROMPT_SHOWN = "oem_autostart_prompt_shown"
    fun isXiaomiOrOemRestricted(): Boolean {
        val manufacturer = Build.MANUFACTURER.lowercase()
        return manufacturer.contains("xiaomi") ||
        manufacturer.contains("redmi") ||
        manufacturer.contains("poco") ||
        manufacturer.contains("oppo") ||
        manufacturer.contains("realme") ||
        manufacturer.contains("vivo") ||
        manufacturer.contains("huawei") ||
        manufacturer.contains("honor")
    }
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
    fun showBackgroundSetupDialogIfNeeded(context: Context) {
        if (!isXiaomiOrOemRestricted() && isIgnoringBatteryOptimizations(context)) return
        val prefs = context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(PREF_OEM_PROMPT_SHOWN, false)) return
        prefs.edit { putBoolean(PREF_OEM_PROMPT_SHOWN, true) }
        val dialog = AlertDialog.Builder(context)
        .setTitle("Keep Timer Reliable in Background")
        .setMessage(
            "Your device (${Build.MANUFACTURER} ${Build.MODEL}) aggressively stops background timers.\n\n" +
            "To prevent the disconnect timer from being killed:\n" +
            "1. Tap \"Open Autostart\" and enable Autostart, then press Back.\n" +
            "2. Tap \"Battery Settings\" and set Battery saver to \"No restrictions\"."
        )
        .setPositiveButton("Open Autostart", null)
        .setNeutralButton("Battery Settings", null)
        .setNegativeButton("Done", null)
        .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                openAutostartSettings(context)
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                openBatterySettings(context)
            }
        }
        dialog.show()
    }
    fun openAutostartSettings(context: Context) {
        val intents = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.coloros.safecenter",
                    "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.vivo.permissionmanager",
                    "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                )
            )
        )
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (context.packageManager.resolveActivity(intent, 0) != null) {
                    context.startActivity(intent)
                    return
                }
            } catch (_: Exception) {
            }
        }
        openBatterySettings(context)
    }
    fun openBatterySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}