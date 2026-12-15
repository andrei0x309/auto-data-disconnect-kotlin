package eu.flashsoft.automatic_data_disconnect.ui.logs

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.flashsoft.automatic_data_disconnect.AppConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException

class LogsViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(LogsUiState())
    val uiState: StateFlow<LogsUiState> = _uiState.asStateFlow()

    init {
        loadAndProcessLogs()
    }

    fun loadAndProcessLogs() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val context = getApplication<Application>().applicationContext
            val sharedPrefs = context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
            val isLogsEnabled = sharedPrefs.getBoolean(AppConstants.IS_LOGS_ENABLED_KEY, false)

            if (!isLogsEnabled) {
                _uiState.value = LogsUiState(
                    isLoading = false,
                    isLogsEnabled = false,
                    errorMessage = "Logs are Disabled"
                )
                return@launch
            }

            withContext(Dispatchers.IO) {
                val file = File(context.filesDir, "logs.txt")
                if (!file.exists()) {
                    try {
                        FileWriter(file, false).close()
                    } catch (e: IOException) {
                        Log.e(AppConstants.FRAGMENT_LOGS_TAG, "Error creating log file", e)
                    }
                }
                pruneLogsFile(file)
            }

            checkLogs()
        }
    }

    fun checkLogs() {
        viewModelScope.launch {
            val context = getApplication<Application>().applicationContext
            val sharedPrefs = context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
            val isLogsEnabled = sharedPrefs.getBoolean(AppConstants.IS_LOGS_ENABLED_KEY, false)

            if (!isLogsEnabled) {
                _uiState.value = LogsUiState(
                    isLoading = false,
                    isLogsEnabled = false,
                    errorMessage = "Logs are Disabled"
                )
                return@launch
            }

            val file = File(context.filesDir, "logs.txt")
            val contents = try {
                withContext(Dispatchers.IO) {
                    if (file.exists()) {
                        file.readText()
                    } else {
                        ""
                    }
                }
            } catch (e: IOException) {
                Log.e(AppConstants.FRAGMENT_LOGS_TAG, "Error reading log file", e)
                _uiState.value = LogsUiState(
                    isLoading = false,
                    isLogsEnabled = true,
                    errorMessage = "Error reading log file."
                )
                return@launch
            }

            _uiState.value = LogsUiState(
                isLoading = false,
                isLogsEnabled = true,
                logContent = contents,
                errorMessage = null
            )
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isClearing = true)
            val context = getApplication<Application>().applicationContext
            try {
                withContext(Dispatchers.IO) {
                    val logFile = File(context.filesDir, "logs.txt")
                    FileWriter(logFile, false).close()
                }
            } catch (e: IOException) {
                Log.e(AppConstants.FRAGMENT_LOGS_TAG, "Error clearing log file", e)
                _uiState.value = _uiState.value.copy(
                    isClearing = false,
                    errorMessage = "Error clearing log file."
                )
                return@launch
            } finally {
                _uiState.value = _uiState.value.copy(isClearing = false)
                checkLogs()
            }
        }
    }

    private fun pruneLogsFile(logFile: File) {
        if (!logFile.exists()) return
        try {
            val reader = BufferedReader(FileReader(logFile))
            var lines = 0
            while (reader.readLine() != null) lines++
            reader.close()

            if (lines > 100) {
                val difLines = lines - 100
                removeLines(logFile, 1, difLines)
            }
        } catch (e: IOException) {
            Log.e(AppConstants.FRAGMENT_LOGS_TAG, "Error pruning log file", e)
        }
    }

    private fun removeLines(file: File, startLine: Int, numLines: Int) {
        if (!file.exists()) return
        try {
            val lines = file.readLines()
            val size = lines.size
            if (startLine > size) return
            val actualNumLinesToRemove = minOf(numLines, (size - startLine + 1))
            val remainingLines = lines.take(startLine - 1) + lines.drop(startLine + actualNumLinesToRemove - 1)
            file.writeText(remainingLines.joinToString(System.lineSeparator()))
        } catch (e: IOException) {
            Log.e(AppConstants.FRAGMENT_LOGS_TAG, "Error removing lines from file: ${file.path}", e)
        }
    }
}
