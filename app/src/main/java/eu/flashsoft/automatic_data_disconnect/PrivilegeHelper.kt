package eu.flashsoft.automatic_data_disconnect
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.util.Log
import rikka.shizuku.Shizuku
import java.io.DataOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
enum class PrivilegeBackend {
    SHIZUKU,
    ROOT,
    NONE
}
object PrivilegeHelper {
    private const val TAG = "PrivilegeHelper"
    const val SHIZUKU_REQUEST_CODE = 3090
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
    fun hasRootAccess(): Boolean {
        if (!RootUtil.isDeviceRooted) return false
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (_: Throwable) {
            false
        }
    }
    fun hasAnyPrivilege(): Boolean {
        return isShizukuGranted() || hasRootAccess()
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
        Log.d(TAG, "Executing commands via Root (su)")
        return executeViaRoot(commands)
    }
    private fun executeViaShizuku(context: Context, commands: List<String>): Boolean {
        val latch = CountDownLatch(1)
        var service: IShellService? = null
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
                    service = IShellService.Stub.asInterface(binder)
                }
                latch.countDown()
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
        return try {
            Shizuku.bindUserService(userServiceArgs, connection)
            latch.await(5, TimeUnit.SECONDS)
            val shell = service ?: return false
            var allSucceeded = true
            for (cmd in commands) {
                val exitCode = shell.runCommand(cmd)
                if (exitCode != 0) allSucceeded = false
            }
            allSucceeded
        } catch (e: Exception) {
            Log.e(TAG, "Shizuku UserService error", e)
            false
        } finally {
            try {
                Shizuku.unbindUserService(userServiceArgs, connection, false)
            } catch (_: Exception) {
            }
        }
    }
    private fun executeViaRoot(commands: List<String>): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("su")
            DataOutputStream(process.outputStream).use { os ->
                for (cmd in commands) {
                    os.writeBytes("$cmd\n")
                }
                os.writeBytes("exit\n")
                os.flush()
            }
            process.waitFor() == 0
        } catch (e: Exception) {
            Log.e(TAG, "Root execution error", e)
            false
        }
    }
}