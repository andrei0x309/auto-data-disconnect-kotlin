package eu.flashsoft.automatic_data_disconnect.ui.logs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.flashsoft.automatic_data_disconnect.ui.theme.AppTheme

class LogsFragment : Fragment() {

    private lateinit var logsViewModel: LogsViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        logsViewModel = ViewModelProvider(this)[LogsViewModel::class.java]

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AppTheme {
                    val uiState by logsViewModel.uiState.collectAsStateWithLifecycle()
                    LogsScreen(
                        uiState = uiState,
                        onClearLogs = { logsViewModel.clearLogs() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::logsViewModel.isInitialized) {
            logsViewModel.checkLogs()
        }
    }
}
