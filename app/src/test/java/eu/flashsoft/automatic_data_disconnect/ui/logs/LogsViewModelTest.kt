package eu.flashsoft.automatic_data_disconnect.ui.logs

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LogsViewModelTest {

    @Test
    fun testViewModelInitialization() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LogsViewModel(app)
        val state = viewModel.uiState.value
        // By default logs are disabled in fresh preferences context
        assertEquals(false, state.isLogsEnabled)
        assertEquals("Logs are Disabled", state.errorMessage)
    }
}
