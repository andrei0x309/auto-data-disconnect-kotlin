package eu.flashsoft.automatic_data_disconnect

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.*
import rikka.shizuku.Shizuku
import java.io.IOException

class MainActivity : AppCompatActivity(), SharedPreferences.OnSharedPreferenceChangeListener {

    // Home Fragment
    lateinit var swAppEnable: SwitchCompat
    lateinit var swLogs: SwitchCompat
    lateinit var swWiFIAlso: SwitchCompat
    lateinit var timerMinTextEdit: EditText
    lateinit var grantRootBtn: Button
    lateinit var timerTextView: TextView
    lateinit var statusTextView: TextView
    lateinit var homeFragment: View
    private var isUpdatingEnableSwitch = false
    private lateinit var sharedPrefs: SharedPreferences
    private var awaitingRootPromptResult = false

    private val activityScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val shizukuPermissionListener =
    Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == PrivilegeHelper.SHIZUKU_REQUEST_CODE) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            if (granted) {
                sharedPrefs.edit(commit = true) {
                    putBoolean(AppConstants.PRIVILEGES_GRANTED_KEY, true)
                }
            }
            val msgRes = if (granted) {
                R.string.shizuku_granted
            } else {
                R.string.shizuku_denied
            }
            Toast.makeText(applicationContext, getString(msgRes), Toast.LENGTH_SHORT).show()
        }
    }

    private val shizukuBinderListener = Shizuku.OnBinderReceivedListener {
        runOnUiThread {
            if (PrivilegeHelper.isShizukuGranted()) {
                val sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
                if (::swAppEnable.isInitialized && sharedPrefs.getBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)) {
                    swAppEnable.isChecked = true
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    fun homeFragmentLoaded() {
        Log.d(AppConstants.MAIN_ACTIVITY_TAG, "Fragment mounted")

        grantRootBtn.setOnClickListener {
            grantRootBtn.isEnabled = false
            activityScope.launch {
                try {
                    if (PrivilegeHelper.isShizukuGranted()) {
                        sharedPrefs.edit(commit = true) {
                            putBoolean(AppConstants.PRIVILEGES_GRANTED_KEY, true)
                        }
                        Toast.makeText(this@MainActivity, getString(R.string.shizuku_granted), Toast.LENGTH_SHORT).show()
                        return@launch
                    }

                    if (PrivilegeHelper.isShizukuAvailable()) {
                        PrivilegeHelper.requestShizukuPermission()
                        return@launch
                    }

                    awaitingRootPromptResult = true
                    val rootGranted = withContext(Dispatchers.IO) {
                        PrivilegeHelper.hasRootAccess() // Triggers the prompt once
                    }

                    if (rootGranted) {
                        awaitingRootPromptResult = false
                        sharedPrefs.edit(commit = true) {
                            putBoolean(AppConstants.PRIVILEGES_GRANTED_KEY, true)
                        }
                        Toast.makeText(this@MainActivity, "Root privileges granted!", Toast.LENGTH_SHORT).show()
                    } else if (!RootUtil.isDeviceRooted) {
                        awaitingRootPromptResult = false
                        alertNoRoot()
                    }
                    // If device IS rooted and rootGranted was false, keep awaitingRootPromptResult = true
                    // so onWindowFocusChanged(true) checks the result as soon as you tap "Grant"!
                } finally {
                    grantRootBtn.isEnabled = true
                }
            }
        }

        val sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
        val mainLayout: ConstraintLayout? = findViewById(R.id.container)

        // Get pref
        val boolAppEnabled = sharedPrefs.getBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)
        val boolLogsEnabled = sharedPrefs.getBoolean(AppConstants.IS_LOGS_ENABLED_KEY, true)
        var networkStatus = sharedPrefs.getBoolean(AppConstants.NETWORK_STATUS_KEY, false)
        var boolWiFIAlso = sharedPrefs.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
        val intTimerDisconnectMin = sharedPrefs.getInt(AppConstants.DISCONNECT_TIMER_KEY, 15)

        // Set View comp
        swAppEnable.isChecked = boolAppEnabled
        swLogs.isChecked = boolLogsEnabled
        timerMinTextEdit.text = Editable.Factory.getInstance().newEditable(intTimerDisconnectMin.toString())
        swWiFIAlso.isChecked = boolWiFIAlso

        // Initial state for logs switch based on app enable state
        swLogs.isEnabled = boolAppEnabled
        if (!boolAppEnabled) {
            swLogs.isChecked = false
            swWiFIAlso.isChecked = false
            swLogs.isEnabled = false
            swWiFIAlso.isEnabled = false
        }

        if (!boolAppEnabled) {
            statusTextView.text = resources.getString(R.string.service_off)
        } else if (!networkStatus) {
            statusTextView.text = resources.getString(
                if (boolWiFIAlso) R.string.status_networks_off
                else R.string.status_off
            )
        } else {
            statusTextView.text = resources.getString(
                if (boolWiFIAlso) R.string.status_networks_on
                else R.string.status_on
            )
        }

        // Set initial timer state when fragment is loaded
        startTimer()
        updateTimerDisplay()

        mainLayout?.setOnClickListener {
            timerMinTextEdit.clearFocus()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(it.windowToken, 0)
        }

        swAppEnable.setOnCheckedChangeListener { buttonView, isChecked ->
            if (isUpdatingEnableSwitch) return@setOnCheckedChangeListener

            if (isChecked) {
                val isGranted = sharedPrefs.getBoolean(AppConstants.PRIVILEGES_GRANTED_KEY, false) ||
                PrivilegeHelper.isShizukuGranted()

                if (!isGranted) {
                    isUpdatingEnableSwitch = true
                    buttonView.isChecked = false
                    isUpdatingEnableSwitch = false
                    alertNoRoot() // Or prompt user to tap "Grant Shizuku / Root Rights" first
                    return@setOnCheckedChangeListener
                }

                // Privileges are verified — safe to enable service
                boolWiFIAlso = sharedPrefs.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
                networkStatus = sharedPrefs.getBoolean(AppConstants.NETWORK_STATUS_KEY, false)
                MobileDataMonitorService.enableService(applicationContext)
                OemHelper.showBackgroundSetupDialogIfNeeded(this@MainActivity)
                sharedPrefs.edit(commit = true) {
                    putBoolean(AppConstants.IS_LOGS_ENABLED_KEY, true)
                    putLong(AppConstants.DISCONNECT_TIMESTAMP, System.currentTimeMillis())
                }
                swLogs.isChecked = true
                swLogs.isEnabled = true
                swWiFIAlso.isEnabled = true

                if (!networkStatus) {
                    statusTextView.text = resources.getString(
                        if (boolWiFIAlso) R.string.status_networks_off else R.string.status_off
                    )
                } else {
                    statusTextView.text = resources.getString(
                        if (boolWiFIAlso) R.string.status_networks_on else R.string.status_on
                    )
                }

                if (boolWiFIAlso) {
                    swWiFIAlso.isChecked = true
                } else {
                    startApp(applicationContext)
                }
                startTimer()
                updateTimerDisplay()
            } else {
                stopApp(applicationContext)
                MobileDataMonitorService.disableService(applicationContext)
                sharedPrefs.edit(commit = true) {
                    putBoolean(AppConstants.IS_LOGS_ENABLED_KEY, false)
                }
                swLogs.isEnabled = false
                swLogs.isChecked = false
                swWiFIAlso.isChecked = false
                swWiFIAlso.isEnabled = false

                stopTimer()
                timerTextView.text = "Timer stopped"
                timerTextView.visibility = View.INVISIBLE
                statusTextView.text = resources.getString(R.string.service_off)
            }
        }

        swLogs.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit {
                putBoolean(AppConstants.IS_LOGS_ENABLED_KEY, isChecked)
            }
        }

        swWiFIAlso.setOnCheckedChangeListener { _, isChecked ->
            networkStatus = sharedPrefs.getBoolean(AppConstants.NETWORK_STATUS_KEY, false)
            if (isChecked) {
                sharedPrefs.edit {
                    putBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, true)
                }
                statusTextView.text = resources.getString(
                    if (networkStatus) R.string.status_networks_on
                    else R.string.status_networks_off
                )
            } else {
                sharedPrefs.edit {
                    putBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
                }
                statusTextView.text = resources.getString(
                    if (networkStatus) R.string.status_on
                    else R.string.status_off
                )
            }
            if (MobileDataMonitorService.isServiceEnabled(applicationContext)) {
                restartApp(applicationContext)
                updateTimerDisplay()
                startTimer()
            }
        }

        timerMinTextEdit.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable) {
                    val sInInt = try {
                        s.toString().toInt()
                    } catch (_: NumberFormatException) {
                        0
                    }
                    val currentTimer = sharedPrefs.getInt(AppConstants.DISCONNECT_TIMER_KEY, 15)
                    val isSame = sInInt.compareTo(currentTimer) == 0
                    if (isSame) {
                        return
                    }
                    if (sInInt !in 1..600) {
                        timerMinTextEdit.error = "Minutes must be between 1 and 600"
                    } else {
                        timerMinTextEdit.error = null
                        sharedPrefs.edit {
                            putInt(AppConstants.DISCONNECT_TIMER_KEY, sInInt)
                        }

                        if (MobileDataMonitorService.isServiceEnabled(applicationContext)) {
                            sharedPrefs.edit {
                                putLong(AppConstants.DISCONNECT_TIMESTAMP, System.currentTimeMillis())
                            }
                            Toast.makeText(applicationContext, "Timer Reset", Toast.LENGTH_SHORT).show()
                            startTimer()
                        } else {
                            Toast.makeText(applicationContext, "Timer Set", Toast.LENGTH_SHORT).show()
                        }

                        restartApp(applicationContext)
                        updateTimerDisplay()
                        startTimer()
                    }
                }

                override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
        })

        timerMinTextEdit.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                v.clearFocus()
                true
            } else {
                false
            }
        }

        timerMinTextEdit.onFocusChangeListener = View.OnFocusChangeListener { v, hasFocus ->
            if (!hasFocus) {
                val imm: InputMethodManager =
                getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(v.windowToken, 0)
            }
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        when (key) {
            AppConstants.NETWORK_STATUS_KEY,
            AppConstants.DISCONNECT_TIMESTAMP -> {
                val isOn = sharedPreferences?.getBoolean(AppConstants.NETWORK_STATUS_KEY, false) == true
                val isWifiAlso = sharedPreferences?.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false) == true
                Log.d("PrefsListener", "$key changed to $isOn")
                updateTimerDisplay()
                startTimer()
                if (isOn) {
                    statusTextView.text = resources.getString(
                        if (isWifiAlso) R.string.status_networks_on
                        else R.string.status_on
                    )
                    timerTextView.visibility = View.VISIBLE
                } else {
                    statusTextView.text = resources.getString(
                        if (isWifiAlso) R.string.status_networks_off
                        else R.string.status_off
                    )
                    timerTextView.visibility = View.INVISIBLE
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        WindowCompat.setDecorFitsSystemWindows(window, true)
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener);
        Shizuku.addBinderReceivedListenerSticky(shizukuBinderListener);

        sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)

        if (!sharedPrefs.contains(AppConstants.PREFERENCES_INITIALIZED_KEY)) {
            sharedPrefs.edit {
                putBoolean(AppConstants.PREFERENCES_INITIALIZED_KEY, true)
                putBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)
                putBoolean(AppConstants.IS_LOGS_ENABLED_KEY, true)
                putLong(AppConstants.DISCONNECT_TIMESTAMP, System.currentTimeMillis())
                putInt(AppConstants.DISCONNECT_TIMER_KEY, 15)
                putBoolean(AppConstants.NETWORK_STATUS_KEY, WorkerHelper.isMobileOnAllNetworks(applicationContext))
                putBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
            }
        }

        val navView: BottomNavigationView = findViewById(R.id.nav_view)

        val navHostFragment =
        supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController: NavController = navHostFragment.navController

        navController.addOnDestinationChangedListener { _, destination, _ ->
            Log.d(AppConstants.MAIN_ACTIVITY_TAG, "Destination changed ${destination.id} ${R.id.navigation_home}")
        }

        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_home, R.id.navigation_dashboard, R.id.navigation_notifications
            )
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)

        supportActionBar?.setDisplayShowHomeEnabled(true)
        supportActionBar?.setLogo(R.drawable.ic_logo)
        supportActionBar?.setDisplayUseLogoEnabled(true)

        val isServiceEnabled = sharedPrefs.getBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)

        Log.d(AppConstants.MAIN_ACTIVITY_TAG, " isServiceEnabled $isServiceEnabled ")

        if (isServiceEnabled) {
            startApp(applicationContext)
        }
    }

    override fun onResume() {
        super.onResume()
        val sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
        sharedPrefs.registerOnSharedPreferenceChangeListener(this)
        if (!::timerTextView.isInitialized || !::statusTextView.isInitialized) return
        val isServiceOn = sharedPrefs.getBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)
        val isWifiAlso = sharedPrefs.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
        if (!isServiceOn) {
            stopTimer()
            statusTextView.text = resources.getString(R.string.service_off)
            timerTextView.visibility = View.INVISIBLE
            return
        }
        val isNetworkActuallyOn = WorkerHelper.isMobileOnAllNetworks(applicationContext)
        if (isNetworkActuallyOn) {
            val timerMinutes = sharedPrefs.getInt(AppConstants.DISCONNECT_TIMER_KEY, 15)
            val savedTimestamp = sharedPrefs.getLong(AppConstants.DISCONNECT_TIMESTAMP, 0L)
            val deadline = DisconnectCountdown.deadlineMillis(savedTimestamp, timerMinutes)
            if (!sharedPrefs.getBoolean(AppConstants.NETWORK_STATUS_KEY, false) ||
                savedTimestamp == 0L ||
                System.currentTimeMillis() >= deadline
            ) {
                sharedPrefs.edit {
                    putBoolean(AppConstants.NETWORK_STATUS_KEY, true)
                    putLong(AppConstants.DISCONNECT_TIMESTAMP, System.currentTimeMillis())
                }
                restartApp(applicationContext)
            }
            statusTextView.text = resources.getString(
                if (isWifiAlso) R.string.status_networks_on else R.string.status_on
            )
            startTimer()
            timerTextView.visibility = View.VISIBLE
        } else {
            sharedPrefs.edit {
                putBoolean(AppConstants.NETWORK_STATUS_KEY, false)
            }
            stopTimer()
            statusTextView.text = resources.getString(
                if (isWifiAlso) R.string.status_networks_off else R.string.status_off
            )
            timerTextView.visibility = View.INVISIBLE
        }
    }

    override fun onPause() {
        super.onPause()
        stopTimer()
        val sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
        sharedPrefs.unregisterOnSharedPreferenceChangeListener(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && awaitingRootPromptResult) {
            awaitingRootPromptResult = false
            activityScope.launch {
                // Give Magisk/KernelSU 250ms to commit the grant decision
                kotlinx.coroutines.delay(250L)
                val granted = withContext(Dispatchers.IO) {
                    PrivilegeHelper.hasRootAccess()
                }
                if (granted) {
                    sharedPrefs.edit(commit = true) {
                        putBoolean(AppConstants.PRIVILEGES_GRANTED_KEY, true)
                    }
                    Toast.makeText(this@MainActivity, "Root privileges granted!", Toast.LENGTH_SHORT).show()
                } else {
                    alertNoRoot()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.removeBinderReceivedListener(shizukuBinderListener)
        activityScope.cancel()
    }

    private fun alertNoRoot() {
        val alertDialog = AlertDialog.Builder(this).create()
        alertDialog.setTitle(getString(R.string.privilege_dialog_title))
        alertDialog.setMessage(getString(R.string.privilege_dialog_message))
        alertDialog.setButton(AlertDialog.BUTTON_POSITIVE, getString(android.R.string.ok)) { dialogInterface, _ ->
            dialogInterface.dismiss()
        }
        alertDialog.show()
    }

    @SuppressLint("SetTextI18n")
    private fun startTimer() {
        stopTimer()

        val sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
        val disconnectTimerMinutes = sharedPrefs.getInt(AppConstants.DISCONNECT_TIMER_KEY, 15)
        val disconnectTimestamp = sharedPrefs.getLong(AppConstants.DISCONNECT_TIMESTAMP, System.currentTimeMillis())
        val dataStatus = sharedPrefs.getBoolean(AppConstants.NETWORK_STATUS_KEY, false)

        val targetDisconnectTimeMillis =
        DisconnectCountdown.deadlineMillis(disconnectTimestamp, disconnectTimerMinutes)

        activityScope.launch {
            while (isActive) {
                val currentTimeMillis = System.currentTimeMillis()
                val remainingTimeMillis = targetDisconnectTimeMillis - currentTimeMillis

                if (remainingTimeMillis <= 0 || !dataStatus) {
                    updateTimerDisplay(0)
                    stopTimer()
                    timerTextView.text = "Disconnecting..."
                    timerTextView.visibility = View.INVISIBLE
                    break
                } else {
                    updateTimerDisplay(remainingTimeMillis)
                    timerTextView.visibility = View.VISIBLE
                }

                delay(1000L)
            }
        }
        Log.d(AppConstants.SERVICE_TAG, "Timer started")
    }

    private fun stopTimer() {
        activityScope.coroutineContext.cancelChildren()
        Log.d(AppConstants.SERVICE_TAG, "Timer stopped")
    }

    @SuppressLint("SetTextI18n")
    private fun updateTimerDisplay(remainingTimeMillis: Long? = null) {
        if (remainingTimeMillis != null) {
            timerTextView.text = DisconnectCountdown.formatRemainingMillis(remainingTimeMillis)
        } else {
            timerTextView.text = "Timer not active"
            timerTextView.visibility = View.INVISIBLE
        }
    }

    private companion object {

        fun startApp(context: Context) {
            Log.d(AppConstants.MAIN_ACTIVITY_TAG, "Starting app monitoring")
            MobileDataMonitorService.startService(context)
            WorkerHelper.registerServiceMonitorWorker(context)
            val sharedPrefs = context.getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
            if (WorkerHelper.isMobileOnAllNetworks(context)) {
                sharedPrefs.edit {
                    putBoolean(AppConstants.NETWORK_STATUS_KEY, true)
                }
            } else {
                sharedPrefs.edit {
                    putBoolean(AppConstants.NETWORK_STATUS_KEY, false)
                }
            }
        }

        fun stopApp(context: Context) {
            Log.d(AppConstants.MAIN_ACTIVITY_TAG, "Stopping app monitoring")
            MobileDataMonitorService.stopService(context)
            WorkerHelper.unregisterServiceMonitorWorker(context)
            WorkerHelper.unregisterDisconnectWorker(context)
        }

        fun restartApp(context: Context) {
            stopApp(context)
            startApp(context)
        }
    }
}
