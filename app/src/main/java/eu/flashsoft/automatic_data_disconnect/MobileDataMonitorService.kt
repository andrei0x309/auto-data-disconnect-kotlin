package eu.flashsoft.automatic_data_disconnect
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MobileDataMonitorService : Service() {
    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var networkCallback: ConnectivityManager.NetworkCallback
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var mobileDataObserver: android.database.ContentObserver? = null
    private lateinit var sharedPreferences: SharedPreferences
    private var notificationTimerJob: Job? = null
    private val isDisconnecting = java.util.concurrent.atomic.AtomicBoolean(false)
    companion object {
        private val activeCellularNetworks = java.util.concurrent.ConcurrentHashMap.newKeySet<android.net.Network>()
        private val activeWifiNetworks = java.util.concurrent.ConcurrentHashMap.newKeySet<android.net.Network>()
        fun hasTrackedActiveNetwork(includeWifi: Boolean): Boolean {
            if (activeCellularNetworks.isNotEmpty()) return true
            if (includeWifi && activeWifiNetworks.isNotEmpty()) return true
            return false
        }
        fun isServiceRunning(context: Context): Boolean {
            val prefs = context.getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
            return prefs.getBoolean(AppConstants.IS_SERVICE_RUNNING_KEY, false)
        }
        fun isServiceEnabled(context: Context): Boolean {
            val prefs = context.getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
            return prefs.getBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)
        }
        fun enableService(context: Context) {
            val prefs = context.getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
            prefs.edit {
                putBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, true)
            }
        }
        fun disableService(context: Context) {
            val prefs = context.getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
            prefs.edit {
                putBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)
            }
        }
        fun startService(context: Context) {
            val serviceIntent = Intent(context, MobileDataMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }
        fun stopService(context: Context) {
            val serviceIntent = Intent(context, MobileDataMonitorService::class.java)
            context.stopService(serviceIntent)
        }
    }
    override fun onCreate() {
        super.onCreate()
        Log.d(AppConstants.SERVICE_TAG, "Service created")
        connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        sharedPreferences = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
        sharedPreferences.edit {
            putBoolean(AppConstants.IS_SERVICE_RUNNING_KEY, true)
        }
        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                AppConstants.NOTIFICATION_ID,
                createNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(AppConstants.NOTIFICATION_ID, createNotification())
        }
        registerNetworkCallback()
        registerMobileDataObserver()
        if (isServiceEnabled(applicationContext) && WorkerHelper.isMobileOnAllNetworks(applicationContext)) {
            sharedPreferences.edit {
                putBoolean(AppConstants.NETWORK_STATUS_KEY, true)
                putLong(AppConstants.DISCONNECT_TIMESTAMP, System.currentTimeMillis())
            }
            WorkerHelper.unregisterDisconnectWorker(applicationContext)
            WorkerHelper.registerDisconnectWorker(applicationContext)
            startNotificationTimer(System.currentTimeMillis())
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (isServiceEnabled(applicationContext)) {
            startService(applicationContext)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(AppConstants.SERVICE_TAG, "Service started command")
        return START_STICKY
    }
    override fun onDestroy() {
        super.onDestroy()
        Log.d(AppConstants.SERVICE_TAG, "Service destroyed")
        unregisterNetworkCallback()
        unregisterMobileDataObserver()
        serviceScope.cancel()
        sharedPreferences.edit {
            putBoolean(AppConstants.IS_SERVICE_RUNNING_KEY, false)
        }
    }
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun registerMobileDataObserver() {
        unregisterMobileDataObserver()
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                val isDataOn = WorkerHelper.isMobileOnAllNetworks(applicationContext)
                Log.d(AppConstants.SERVICE_TAG, "Mobile data setting changed, isDataOn=$isDataOn")
                if (isDataOn) {
                    if (notificationTimerJob == null || notificationTimerJob?.isActive != true) {
                        handleNetworkConnected()
                    }
                } else {
                    handleNetworkDisconnected()
                }
            }
        }
        mobileDataObserver = observer
        listOf("mobile_data", "mobile_data0", "mobile_data1").forEach { key ->
            android.provider.Settings.Global.getUriFor(key)?.let { uri ->
                contentResolver.registerContentObserver(uri, false, observer)
            }
        }
    }

    private fun unregisterMobileDataObserver() {
        mobileDataObserver?.let {
            try {
                contentResolver.unregisterContentObserver(it)
            } catch (_: Exception) {}
        }
        mobileDataObserver = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Mobile Data Monitor"
            val descriptionText = "Monitors mobile data connection status"
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(AppConstants.NOTIFICATION_CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, AppConstants.NOTIFICATION_CHANNEL_ID)
        .setContentTitle("Mobile Data Monitor Active")
        .setContentText("Monitoring mobile data connection...")
        .setSmallIcon(R.drawable.ic_auto_disconnect_fg)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setOngoing(true)
        .build()
    }
    private fun updateNotification(contentText: String) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val notificationBuilder = NotificationCompat.Builder(this, AppConstants.NOTIFICATION_CHANNEL_ID)
        .setContentTitle("Mobile Data Monitor Active")
        .setContentText(contentText)
        .setSmallIcon(R.drawable.ic_auto_disconnect_fg)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        notificationManager.notify(AppConstants.NOTIFICATION_ID, notificationBuilder.build())
    }
    private suspend fun executeDisconnectNow() {
        if (!isDisconnecting.compareAndSet(false, true)) return
        try {
            WorkerHelper.unregisterDisconnectWorker(applicationContext)
            val logOn = sharedPreferences.getBoolean(AppConstants.IS_LOGS_ENABLED_KEY, false)
            val wifiAlso = sharedPreferences.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
            val commands = mutableListOf("svc data disable")
            if (wifiAlso) {
                commands.add("svc wifi disable")
            }
            val cmdSuccess = PrivilegeHelper.executeCommands(applicationContext, commands)
            kotlinx.coroutines.delay(1500)
            if (cmdSuccess) {
                activeCellularNetworks.clear()
                if (wifiAlso) activeWifiNetworks.clear()
            }
            val disableSuccess = cmdSuccess
            if (logOn) {
                val currentDate = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                val whatDisconnected = if (wifiAlso) "DATA and WIFI" else "DATA"
                val backendNote = when (PrivilegeHelper.getActiveBackend()) {
                    PrivilegeBackend.SHIZUKU -> "via Shizuku"
                    PrivilegeBackend.ROOT -> "via Root"
                    PrivilegeBackend.NONE -> ""
                }
                val logLine = if (disableSuccess) {
                    "<font color='#114444'>[ $currentDate ]</font> $whatDisconnected was disconnected ($backendNote)\n<br>"
                } else {
                    "<font color='#114444'>[ $currentDate ]</font> Failed to disconnect $whatDisconnected - missing Root or active Shizuku permission\n<br>"
                }
                try {
                    applicationContext.openFileOutput("logs.txt", Context.MODE_APPEND).use {
                        it.write(logLine.toByteArray())
                    }
                } catch (e: Exception) {
                    Log.e(AppConstants.SERVICE_TAG, "Failed writing log", e)
                }
            }
            if (disableSuccess) {
                WorkerHelper.unregisterDisconnectWorker(applicationContext)
                sharedPreferences.edit {
                    putBoolean(AppConstants.NETWORK_STATUS_KEY, false)
                }
                updateNotification("Network disconnected")
            } else {
                updateNotification("Failed to disconnect network")
            }
        } catch (e: Exception) {
            Log.e(AppConstants.SERVICE_TAG, "Failed to disconnect network", e)
        } finally {
            isDisconnecting.set(false)
        }
    }
    private fun startNotificationTimer(startTimestampMillis: Long? = null) {
        stopNotificationTimer()
        if (!sharedPreferences.getBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)) {
            updateNotification("Monitoring mobile data connection...")
            return
        }
        notificationTimerJob = serviceScope.launch {
            val disconnectTimerMinutes = sharedPreferences.getInt(AppConstants.DISCONNECT_TIMER_KEY, 15)
            val disconnectTimestamp = startTimestampMillis
            ?: sharedPreferences.getLong(AppConstants.DISCONNECT_TIMESTAMP, System.currentTimeMillis())
            val targetDisconnectTimeMillis =
            DisconnectCountdown.deadlineMillis(disconnectTimestamp, disconnectTimerMinutes)
            while (isActive) {
                val remainingTimeMillis = targetDisconnectTimeMillis - System.currentTimeMillis()
                if (remainingTimeMillis <= 0) {
                    updateNotification("Disconnecting network...")
                    executeDisconnectNow()
                    break
                } else {
                    val timeString = DisconnectCountdown.formatRemainingMillis(remainingTimeMillis)
                    updateNotification("Disconnecting in $timeString")
                }
                delay(1000L)
            }
        }
    }
    private fun stopNotificationTimer() {
        notificationTimerJob?.cancel()
        notificationTimerJob = null
    }
    private var cellularCallback: ConnectivityManager.NetworkCallback? = null
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null
    private fun handleNetworkConnected() {
        serviceScope.launch {
            if (isServiceEnabled(applicationContext)) {
                val now = System.currentTimeMillis()
                WorkerHelper.unregisterDisconnectWorker(applicationContext)
                WorkerHelper.registerDisconnectWorker(applicationContext)
                sharedPreferences.edit(commit = true) {
                    putBoolean(AppConstants.NETWORK_STATUS_KEY, true)
                    putLong(AppConstants.DISCONNECT_TIMESTAMP, now)
                }
                startNotificationTimer(now)
            }
        }
    }
    private fun handleNetworkDisconnected() {
        serviceScope.launch {
            delay(300)
            if (!WorkerHelper.isMobileOnAllNetworks(applicationContext)) {
                WorkerHelper.unregisterDisconnectWorker(applicationContext)
                stopNotificationTimer()
                sharedPreferences.edit {
                    putBoolean(AppConstants.NETWORK_STATUS_KEY, false)
                }
                updateNotification("Monitoring mobile data connection...")
            }
        }
    }
    private fun registerNetworkCallback() {
        unregisterNetworkCallback()
        val cellRequest = NetworkRequest.Builder()
        .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
        .build()
        val cellCb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                Log.d(AppConstants.SERVICE_TAG, "Cellular available: $network")
                activeCellularNetworks.add(network)
                handleNetworkConnected()
            }
            override fun onLost(network: Network) {
                super.onLost(network)
                Log.d(AppConstants.SERVICE_TAG, "Cellular lost: $network")
                activeCellularNetworks.remove(network)
                handleNetworkDisconnected()
            }
        }
        cellularCallback = cellCb
        connectivityManager.registerNetworkCallback(cellRequest, cellCb)
        val wiFiAlso = sharedPreferences.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
        if (wiFiAlso) {
            val wifiRequest = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
            val wifiCb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    super.onAvailable(network)
                    Log.d(AppConstants.SERVICE_TAG, "Wi-Fi available: $network")
                    activeWifiNetworks.add(network)
                    handleNetworkConnected()
                }
                override fun onLost(network: Network) {
                    super.onLost(network)
                    Log.d(AppConstants.SERVICE_TAG, "Wi-Fi lost: $network")
                    activeWifiNetworks.remove(network)
                    handleNetworkDisconnected()
                }
            }
            wifiCallback = wifiCb
            connectivityManager.registerNetworkCallback(wifiRequest, wifiCb)
        }
    }
    private fun unregisterNetworkCallback() {
        try {
            cellularCallback?.let { connectivityManager.unregisterNetworkCallback(it) }
            cellularCallback = null
            activeWifiNetworks.clear()
            activeCellularNetworks.clear()
        } catch (e: Exception) {
            Log.e(AppConstants.SERVICE_TAG, "Error unregistering cellular callback: ${e.message}")
        }
        try {
            wifiCallback?.let { connectivityManager.unregisterNetworkCallback(it) }
            wifiCallback = null
        } catch (e: Exception) {
            Log.e(AppConstants.SERVICE_TAG, "Error unregistering wifi callback: ${e.message}")
        }
    }
}