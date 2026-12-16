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

    private val activityScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == PrivilegeHelper.SHIZUKU_REQUEST_CODE) {
                val msgRes = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    R.string.shizuku_granted
                } else {
                    R.string.shizuku_denied
                }
                Toast.makeText(applicationContext, getString(msgRes), Toast.LENGTH_LONG).show()
            }
        }
    
    private val shizukuBinderListener = Shizuku.OnBinderReceivedListener {
    runOnUiThread {
        if (PrivilegeHelper.hasAnyPrivilege()) {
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
            when {
                PrivilegeHelper.isShizukuGranted() -> {
                    Toast.makeText(
                        applicationContext,
                        getString(R.string.shizuku_already_granted),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                PrivilegeHelper.isShizukuAvailable() -> {
                    Shizuku.requestPermission(PrivilegeHelper.SHIZUKU_REQUEST_CODE)
                }
                else -> {
                    try {
                        Runtime.getRuntime().exec("su")
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.root_granted),
                            Toast.LENGTH_LONG,
                        ).show()
                    } catch (e: IOException) {
                        e.printStackTrace()
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.no_privilege_found),
                            Toast.LENGTH_LONG
                        ).show()
                    }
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

        if (!boolAppEnabled || !networkStatus) {
            statusTextView.text = resources.getString(R.string.service_off)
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
            if (isChecked) {
                if (!PrivilegeHelper.hasAnyPrivilege()) {
                    buttonView.isChecked = false
                    alertNoRoot()
                    return@setOnCheckedChangeListener
                }
                boolWiFIAlso = sharedPrefs.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)
                networkStatus = sharedPrefs.getBoolean(AppConstants.NETWORK_STATUS_KEY, false)
                MobileDataMonitorService.enableService(applicationContext)
                OemHelper.showBackgroundSetupDialogIfNeeded(this)
                sharedPrefs.edit {
                    putBoolean(AppConstants.IS_LOGS_ENABLED_KEY, true)
                    putLong(AppConstants.DISCONNECT_TIMESTAMP, System.currentTimeMillis())
                }
                swLogs.isChecked = true
                swLogs.isEnabled = true
                swWiFIAlso.isEnabled = true

                if (boolWiFIAlso && !networkStatus) {
                    statusTextView.text = resources.getString(R.string.status_off)
                } else if (!networkStatus) {
                    statusTextView.text = resources.getString(R.string.status_networks_off)
                } else if (boolWiFIAlso) {
                    statusTextView.text = resources.getString(R.string.status_networks_on)
                } else {
                    statusTextView.text = resources.getString(R.string.status_on)
                }

                if (boolWiFIAlso) {
                    swWiFIAlso.isChecked = true
                } else {
                    restartApp(applicationContext)
                }
                startTimer()
                updateTimerDisplay()
            } else {
                stopApp(applicationContext)
                MobileDataMonitorService.disableService(applicationContext)
                sharedPrefs.edit {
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

    @SuppressLint("SetTextI18n")
    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        when (key) {
            AppConstants.NETWORK_STATUS_KEY -> {
                val isOn = sharedPreferences?.getBoolean(key, false) == true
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

        val sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)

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
        val hasPrivilege = PrivilegeHelper.hasAnyPrivilege()
        if (!hasPrivilege) {
            sharedPrefs.edit { putBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false) }
            stopApp(applicationContext)
            alertNoRoot()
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

        val isServiceEnabled = hasPrivilege && sharedPrefs.getBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)

        Log.d(AppConstants.MAIN_ACTIVITY_TAG, " isServiceEnabled $isServiceEnabled ")

        if (isServiceEnabled) {
            startApp(applicationContext)
        }
    }

    override fun onResume() {
        super.onResume()
        val sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
        startTimer()
        timerTextView.visibility = View.VISIBLE

        if (sharedPrefs.getBoolean(AppConstants.NETWORK_STATUS_KEY, false)) {
            val isServiceOn = sharedPrefs.getBoolean(AppConstants.IS_SERVICE_ENABLED_KEY, false)
            val isWifiAlso = sharedPrefs.getBoolean(AppConstants.IS_WIFI_DISCONNECT_ENABLED_KEY, false)

            fun getStatusText() = if (isWifiAlso) R.string.status_networks_on else R.string.status_on

            statusTextView.text = resources.getString(
                if (!isServiceOn) R.string.service_off
                else getStatusText()
            )
        } else {
            statusTextView.text = resources.getString(R.string.service_off)
            timerTextView.visibility = View.INVISIBLE
        }

        sharedPrefs.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onPause() {
        super.onPause()
        stopTimer()
        val sharedPrefs = getSharedPreferences(AppConstants.PREFS_NAME, MODE_PRIVATE)
        sharedPrefs.unregisterOnSharedPreferenceChangeListener(this)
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
