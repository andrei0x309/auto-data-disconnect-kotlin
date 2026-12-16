package eu.flashsoft.automatic_data_disconnect
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import rikka.shizuku.Shizuku
import java.io.DataOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import androidx.core.content.edit

enum class PrivilegeBackend {
    SHIZUKU,
    ROOT,
    NONE
}
object PrivilegeHelper {
    private const val TAG = "PrivilegeHelper"
    const val SHIZUKU_REQUEST_CODE = 3090
    @Volatile
    private var cachedShellService: IShellService? = null
    fun isShizukuAvailable(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
    }
    fun isShizukuGranted(): Boolean {
        return try {
            isShizukuAvailable() &&
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }
    fun requestShizukuPermission() {
        try {
            if (isShizukuAvailable()) {
                Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "requestShizukuPermission failed", e)
        }
    }
    fun requestRootAccess(): Boolean {
        if (!RootUtil.isDeviceRooted) return false

        // 1. Trigger su (if already granted, returns true immediately; if first time, triggers the prompt)
        if (trySingleSuCheck()) return true

        // 2. The su binary likely spawned an asynchronous permission popup and exited immediately.
        // Poll every 150ms for up to 15 seconds until the user taps "Grant" in the dialog.
        val deadline = System.currentTimeMillis() + 15_000L
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(150L)
            if (trySingleSuCheck()) {
                return true
            }
        }
        return false
    }

    private fun trySingleSuCheck(): Boolean {
        return try {
            val process = ProcessBuilder("su", "-c", "id")
            .redirectErrorStream(true)
            .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val exitCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                if (!process.waitFor(3, TimeUnit.SECONDS)) {
                    process.destroyForcibly()
                    -1
                } else {
                    process.exitValue()
                }
            } else {
                process.waitFor()
            }
            exitCode == 0 && output.contains("uid=0")
        } catch (e: Exception) {
            false
        }
    }
    fun hasRootAccess(): Boolean {
        return RootUtil.isDeviceRooted && try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            process.waitFor() == 0
        } catch (_: Throwable) {
            false
        }
    }
    fun getActiveBackend(): PrivilegeBackend {
        if (isShizukuGranted()) return PrivilegeBackend.SHIZUKU
        if (hasRootAccess()) return PrivilegeBackend.ROOT
        return PrivilegeBackend.NONE
    }
    fun executeCommands(context: Context, commands: List<String>): Boolean {
        if (isShizukuGranted()) {
            Log.d(TAG, "Executing commands via Shizuku")
            if (executeViaShizuku(context, commands)) return true
            Log.w(TAG, "Shizuku execution failed, attempting root fallback")
        }
        if (hasRootAccess()) {
            Log.d(TAG, "Executing commands via Root (su)")
            return executeViaRoot(context, commands)
        }
        return false
    }
    private fun getOrBindShizukuService(context: Context): IShellService? {
        val existing = cachedShellService
        if (existing != null && existing.asBinder().pingBinder()) {
            return existing
        }
        val latch = CountDownLatch(1)
        val userServiceArgs = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShellUserService::class.java.name)
        )
        .daemon(true)
        .processNameSuffix("shell_service")
        .debuggable(false)
        .version(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                if (binder != null && binder.pingBinder()) {
                    cachedShellService = IShellService.Stub.asInterface(binder)
                }
                latch.countDown()
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                cachedShellService = null
            }
        }
        Handler(Looper.getMainLooper()).post {
            try {
                Shizuku.bindUserService(userServiceArgs, connection)
            } catch (e: Exception) {
                Log.e(TAG, "bindUserService failed", e)
                latch.countDown()
            }
        }
        latch.await(5, TimeUnit.SECONDS)
        return cachedShellService
    }
    private fun executeViaShizuku(context: Context, commands: List<String>): Boolean {
        return try {
            val shell = getOrBindShizukuService(context) ?: return false
            var allSucceeded = true
            for (cmd in commands) {
                val exitCode = shell.runCommand(cmd)
                Log.d(TAG, "Shizuku cmd '$cmd' exited with $exitCode")
                if (exitCode != 0) allSucceeded = false
            }
            allSucceeded
        } catch (e: Exception) {
            Log.e(TAG, "Shizuku UserService error", e)
            cachedShellService = null
            false
        }
    }
    private fun executeViaRoot(context: Context, commands: List<String>): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("su")
            DataOutputStream(process.outputStream).use { os ->
                for (cmd in commands) {
                    os.writeBytes("$cmd\n")
                }
                os.writeBytes("exit\n")
                os.flush()
            }
            val success = process.waitFor() == 0
            if (!success) {
                context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
                .edit {
                    putBoolean(AppConstants.PRIVILEGES_GRANTED_KEY, false)
                }
            }
            success
        } catch (e: Exception) {
            context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putBoolean(AppConstants.PRIVILEGES_GRANTED_KEY, false) }
            Log.e(TAG, "Root execution error", e)
            false
        }
    }
}