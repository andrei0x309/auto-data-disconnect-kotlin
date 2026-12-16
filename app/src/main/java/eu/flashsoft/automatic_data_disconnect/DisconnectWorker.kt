package eu.flashsoft.automatic_data_disconnect

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogMode(val value: Int) {
    DATA_ONLY(1),
    ALSO_WIFI(2)
}

class DisconnectWorker(appContext: Context, workerParams: WorkerParameters) :
    Worker(appContext, workerParams) {

    private fun disableMobileData(wifiAlso: Boolean = false): Boolean {
        val commands = mutableListOf("svc data disable")
        if (wifiAlso) {
            commands.add("svc wifi disable")
        }
        return PrivilegeHelper.executeCommands(applicationContext, commands)
    }

    private fun writeLogLine(success: Boolean, mode: LogMode = LogMode.DATA_ONLY) {
        val currentDate: String =
            SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val filename = "logs.txt"

        val whatDisconnected = if (mode == LogMode.DATA_ONLY) "DATA" else "DATA and WIFI"
        val backendNote = when (PrivilegeHelper.getActiveBackend()) {
            PrivilegeBackend.SHIZUKU -> "via Shizuku"
            PrivilegeBackend.ROOT -> "via Root"
            PrivilegeBackend.NONE -> ""
        }

        val logLine = if (success) {
            "<font color='#114444'>[ $currentDate ]</font> $whatDisconnected was disconnected ($backendNote)\n<br>"
        } else {
            "<font color='#114444'>[ $currentDate ]</font> Failed to disconnect DATA - missing Root or active Shizuku permission\n<br>"
        }

        applicationContext.openFileOutput(filename, Context.MODE_APPEND).use {
            it.write(logLine.toByteArray())
        }
    }

    override fun doWork(): Result {
        val sharedPrefs = applicationContext.getSharedPreferences(
            AppConstants.PREFS_NAME,
            Context.MODE_PRIVATE,
        )

        if (!sharedPrefs.getBoolean(AppConstants.NETWORK_STATUS_KEY, false)) {
            return Result.success()
        }

        val logOn = sharedPrefs.getBoolean(AppConstants.IS_LOGS_ENABLED_KEY, false)
        val isWifiDisconnectEnabled =
            sharedPrefs.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)

        Log.d(
            AppConstants.WORKER_DISCONNECT_TAG,
            "Disconnect Worker: doWork, also WIFI: $isWifiDisconnectEnabled",
        )

        val cmdSuccess = disableMobileData(isWifiDisconnectEnabled)
        Thread.sleep(1500)
        val disableSuccess = cmdSuccess && !WorkerHelper.isMobileOnAllNetworks(applicationContext)

        if (logOn) {
            writeLogLine(
                disableSuccess,
                if (isWifiDisconnectEnabled) LogMode.ALSO_WIFI else LogMode.DATA_ONLY
            )
        }

        if (disableSuccess) {
            sharedPrefs.edit {
                putBoolean(AppConstants.NETWORK_STATUS_KEY, false)
            }
        } else {
            WorkerHelper.registerDisconnectWorker(applicationContext)
        }

        return Result.success()
    }
}
