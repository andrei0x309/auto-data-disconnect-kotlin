package eu.flashsoft.automatic_data_disconnect
import kotlin.system.exitProcess
class ShellUserService : IShellService.Stub() {
    override fun destroy() {
        exitProcess(0)
    }
    override fun runCommand(command: String): Int {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            process.inputStream.bufferedReader().readText()
            process.errorStream.bufferedReader().readText()
            process.waitFor()
        } catch (e: Exception) {
            e.printStackTrace()
            -1
        }
    }
}