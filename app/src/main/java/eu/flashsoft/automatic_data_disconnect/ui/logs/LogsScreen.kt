package eu.flashsoft.automatic_data_disconnect.ui.logs

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.flashsoft.automatic_data_disconnect.R
import eu.flashsoft.automatic_data_disconnect.ui.theme.AppTheme
import eu.flashsoft.automatic_data_disconnect.ui.theme.BlackOverlay
import eu.flashsoft.automatic_data_disconnect.ui.theme.ButtonBlue
import eu.flashsoft.automatic_data_disconnect.ui.theme.LogBackgroundDark
import eu.flashsoft.automatic_data_disconnect.ui.theme.LogBackgroundLight
import eu.flashsoft.automatic_data_disconnect.ui.theme.LogBorderDark
import eu.flashsoft.automatic_data_disconnect.ui.theme.LogBorderLight
import eu.flashsoft.automatic_data_disconnect.ui.theme.LogErrorTextDark
import eu.flashsoft.automatic_data_disconnect.ui.theme.LogErrorTextLight
import eu.flashsoft.automatic_data_disconnect.ui.theme.LogTextDark
import eu.flashsoft.automatic_data_disconnect.ui.theme.LogTextLight

@Composable
fun LogsScreen(
    uiState: LogsUiState,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val textColor = if (isDark) LogTextDark else LogTextLight
    val errorTextColor = if (isDark) LogErrorTextDark else LogErrorTextLight
    val backgroundColor = if (isDark) LogBackgroundDark else LogBackgroundLight
    val borderColor = if (isDark) LogBorderDark else LogBorderLight

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                color = BlackOverlay,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 100.dp)
            )
        } else if (!uiState.isLogsEnabled || uiState.errorMessage != null || uiState.logContent.isEmpty()) {
            val message = when {
                !uiState.isLogsEnabled -> "Logs are Disabled"
                uiState.errorMessage != null -> uiState.errorMessage
                else -> "Log File is empty!\n\n      Check later."
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 200.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_baseline_error_outline_24),
                    contentDescription = stringResource(id = R.string.error_image),
                    tint = Color.Unspecified,
                    modifier = Modifier.size(width = 57.dp, height = 59.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    color = errorTextColor,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Log Text Scroll Box - occupies top 74%
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.74f)
                        .padding(top = 16.dp)
                        .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(2.dp))
                        .background(backgroundColor, shape = RoundedCornerShape(2.dp))
                        .padding(4.dp)
                ) {
                    val verticalScroll = rememberScrollState()
                    val horizontalScroll = rememberScrollState()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(verticalScroll)
                            .horizontalScroll(horizontalScroll)
                    ) {
                        Text(
                            text = AnnotatedString.fromHtml(uiState.logContent),
                            color = textColor,
                            fontSize = 16.sp
                        )
                    }
                }

                // Clear Button Container - bottom 26%
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.26f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        if (uiState.isClearing) {
                            CircularProgressIndicator(
                                color = BlackOverlay,
                                modifier = Modifier.size(32.dp)
                            )
                        } else {
                            Button(
                                onClick = onClearLogs,
                                enabled = !uiState.isClearing,
                                colors = ButtonDefaults.buttonColors(
                                    backgroundColor = ButtonBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.width(205.dp)
                            ) {
                                Text(text = stringResource(id = R.string.btn_clear_logs))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LogsScreenPreview_Populated() {
    AppTheme {
        LogsScreen(
            uiState = LogsUiState(
                isLoading = false,
                isLogsEnabled = true,
                logContent = "2025-01-01 10:00:00: Service Started<br/>2025-01-01 10:05:00: Data Disconnected"
            ),
            onClearLogs = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LogsScreenPreview_Disabled() {
    AppTheme {
        LogsScreen(
            uiState = LogsUiState(
                isLoading = false,
                isLogsEnabled = false
            ),
            onClearLogs = {}
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun LogsScreenPreview_DarkTheme() {
    AppTheme(darkTheme = true) {
        LogsScreen(
            uiState = LogsUiState(
                isLoading = false,
                isLogsEnabled = true,
                logContent = "2025-01-01 10:00:00: Service Started<br/>2025-01-01 10:05:00: Data Disconnected"
            ),
            onClearLogs = {}
        )
    }
}
