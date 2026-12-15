package eu.flashsoft.automatic_data_disconnect.ui.logs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkManager
import eu.flashsoft.automatic_data_disconnect.R
import eu.flashsoft.automatic_data_disconnect.ui.theme.AppTheme
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class LogsFragmentComposeTest {

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        try {
            val config = Configuration.Builder().build()
            WorkManager.initialize(context, config)
        } catch (_: Exception) {
            // WorkManager already initialized
        }
    }

    private fun saveScreenshot(bitmap: Bitmap, fileName: String) {
        val localDir = File("build/outputs/screenshots/${this::class.java.simpleName}")
        if (!localDir.exists()) {
            localDir.mkdirs()
        }
        val file = File(localDir, "$fileName.png")
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            println("SCREENSHOT_DIR: ${localDir.absolutePath}")
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    @Test
    fun captureLogsLayout_PopulatedState() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setTheme(R.style.Theme_AutomaticDataDisconnect)
        activity.setContent {
            AppTheme {
                LogsScreen(
                    uiState = LogsUiState(
                        isLoading = false,
                        isLogsEnabled = true,
                        logContent = "2025-01-01 10:00:00: Service Started\n2025-01-01 10:05:00: Data Disconnected\n2025-01-01 10:10:00: Wi-Fi Connected"
                    ),
                    onClearLogs = {}
                )
            }
        }

        ShadowLooper.idleMainLooper()

        val root = activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        root.draw(canvas)

        saveScreenshot(bitmap, "testLogsLayout_01_populated")
    }

    @Test
    fun captureLogsLayout_ErrorDisabledState() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setTheme(R.style.Theme_AutomaticDataDisconnect)
        activity.setContent {
            AppTheme {
                LogsScreen(
                    uiState = LogsUiState(
                        isLoading = false,
                        isLogsEnabled = false,
                        errorMessage = "Logs are Disabled"
                    ),
                    onClearLogs = {}
                )
            }
        }

        ShadowLooper.idleMainLooper()

        val root = activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        root.draw(canvas)

        saveScreenshot(bitmap, "testLogsLayout_02_disabled")
    }
}
