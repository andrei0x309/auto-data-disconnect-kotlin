package eu.flashsoft.automatic_data_disconnect.ui.logs

data class LogsUiState(
    val isLoading: Boolean = true,
    val isLogsEnabled: Boolean = true,
    val logContent: String = "",
    val errorMessage: String? = null,
    val isClearing: Boolean = false
)
