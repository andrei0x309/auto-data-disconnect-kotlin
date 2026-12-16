package eu.flashsoft.automatic_data_disconnect
import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.core.content.edit
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class WorkerHelper {
    companion object {
        fun isMobileOnAllNetworks(context: Context): Boolean {
            val sharedPrefs = context.getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
            val wifiAlso = sharedPrefs.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
            // 1. Check active ConnectivityManager networks (reliable on Xiaomi MIUI & Dual-SIM)
            try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                @Suppress("DEPRECATION")
                for (network in cm.allNetworks) {
                    val caps = cm.getNetworkCapabilities(network) ?: continue
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                        return true
                    }
                    if (wifiAlso && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        return true
                    }
                }
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
            // 2. Fallback to Global Settings (including Xiaomi MIUI mobile_data0 / mobile_data1)
            val keys = listOf("mobile_data", "mobile_data0", "mobile_data1")
            for (key in keys) {
                try {
                    if (Settings.Global.getInt(context.contentResolver, key, 0) == 1) {
                        return true
                    }
                } catch (_: Exception) {
                }
            }
            return false
        }
        fun registerDisconnectWorker(context: Context) {
            val sharedPrefs = context.getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
            val timerDisconnect = sharedPrefs.getInt(AppConstants.DISCONNECT_TIMER_KEY, 15)
            sharedPrefs.edit {
                putBoolean(AppConstants.NETWORK_STATUS_KEY, true)
            }
            val uploadWorkRequest = OneTimeWorkRequestBuilder<DisconnectWorker>()
            .setInitialDelay(timerDisconnect.toLong(), TimeUnit.MINUTES)
            .addTag(AppConstants.WORKER_DISCONNECT_TAG)
            .build()
            WorkManager.getInstance(context)
            .enqueue(uploadWorkRequest)
        }
        fun unregisterDisconnectWorker(context: Context) {
            WorkManager.getInstance(context).cancelAllWorkByTag(AppConstants.WORKER_DISCONNECT_TAG)
        }
        fun registerServiceMonitorWorker(context: Context) {
            val uploadWorkRequest = OneTimeWorkRequestBuilder<ServiceMonitorWorker>()
            .setInitialDelay(1, TimeUnit.MINUTES)
            .addTag(AppConstants.WORKER_SERVICE_TAG)
            .build()
            WorkManager.getInstance(context)
            .enqueue(uploadWorkRequest)
        }
        fun unregisterServiceMonitorWorker(context: Context) {
            WorkManager.getInstance(context).cancelAllWorkByTag(AppConstants.WORKER_SERVICE_TAG)
        }
    }
}