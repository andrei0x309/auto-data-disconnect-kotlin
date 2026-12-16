package eu.flashsoft.automatic_data_disconnect.ui.home

import android.annotation.SuppressLint
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import eu.flashsoft.automatic_data_disconnect.R
import eu.flashsoft.automatic_data_disconnect.ui.theme.AppTheme
import androidx.compose.ui.platform.LocalContext

@Composable
fun HomeScreen(
    grantRootBtn: Button,
    appSwitch: SwitchCompat,
    wifiSwitch: SwitchCompat,
    logsSwitch: SwitchCompat,
    timerMinTextEdit: EditText,
    timerTextView: TextView,
    statusTextView: TextView,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val textColor = MaterialTheme.colors.onSurface

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Grant Root Button
        AndroidView(
            factory = { grantRootBtn },
            modifier = Modifier.width(220.dp)
        )

        // Why Root Text
        Text(
            text = stringResource(id = R.string.text_why_root),
            color = textColor,
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // App Enable Switch Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(id = R.string.enable_app), color = textColor, fontSize = 18.sp)
            AndroidView(factory = { appSwitch })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(id = R.string.disconnect_wifi), color = textColor, fontSize = 18.sp)
            AndroidView(factory = { wifiSwitch })
        }

        // Logs Switch Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(id = R.string.enable_logs), color = textColor, fontSize = 18.sp)
            AndroidView(factory = { logsSwitch })
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Disconnect Data Connection Header
        Text(
            text = stringResource(id = R.string.disconnect_data_connection),
            color = textColor,
            textAlign = TextAlign.Center,
            fontSize = 20.sp
        )

        // Timer Row: After [EditText] minutes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(id = R.string.after), color = textColor, fontSize = 20.sp)
            Spacer(modifier = Modifier.width(8.dp))
            AndroidView(
                factory = { timerMinTextEdit },
                modifier = Modifier.width(90.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(id = R.string.minutes), color = textColor, fontSize = 20.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Status Header
        Text(text = "Status:", color = textColor, fontSize = 24.sp)

        // Status & Counter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "State", fontSize = 12.sp, color = textColor.copy(alpha = 0.7f))
                AndroidView(factory = { statusTextView })
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Timer", fontSize = 12.sp, color = textColor.copy(alpha = 0.7f))
                AndroidView(factory = { timerTextView })
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@SuppressLint("SetTextI18n")
@Preview(showBackground = true, showSystemUi = false)
@Composable
fun HomeScreenPreview() {
    val context = LocalContext.current
    val grantRootBtn = Button(context).apply { text = "Grant Root Rights" }
    val appSwitch = SwitchCompat(context).apply { isChecked = true }
    val wifiSwitch = SwitchCompat(context).apply { isChecked = false }
    val logsSwitch = SwitchCompat(context).apply { isChecked = true }
    val timerMinTextEdit = EditText(context).apply { setText("5") }
    val timerTextView = TextView(context).apply { text = "00:05" }
    val statusTextView = TextView(context).apply { text = "Running" }

    AppTheme {
        HomeScreen(
            grantRootBtn = grantRootBtn,
            appSwitch = appSwitch,
            wifiSwitch = wifiSwitch,
            logsSwitch = logsSwitch,
            timerMinTextEdit = timerMinTextEdit,
            timerTextView = timerTextView,
            statusTextView = statusTextView
        )
    }
}
