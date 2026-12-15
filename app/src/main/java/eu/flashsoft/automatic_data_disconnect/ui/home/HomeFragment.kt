package eu.flashsoft.automatic_data_disconnect.ui.home

import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.text.InputFilter
import android.text.InputFilter.LengthFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import eu.flashsoft.automatic_data_disconnect.MainActivity
import eu.flashsoft.automatic_data_disconnect.R
import eu.flashsoft.automatic_data_disconnect.ui.theme.AppTheme

class HomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val context = requireContext()
        val mA = activity as MainActivity

        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val textColor = if (isDark) AndroidColor.WHITE else AndroidColor.BLACK
        val hintColor = if (isDark) AndroidColor.LTGRAY else AndroidColor.DKGRAY

        val appSwitch = SwitchCompat(context).apply { id = View.generateViewId(); setTextColor(textColor) }
        val logsSwitch = SwitchCompat(context).apply { id = View.generateViewId(); setTextColor(textColor) }
        val wifiSwitch = SwitchCompat(context).apply { id = View.generateViewId(); setTextColor(textColor) }
        val timerMinTextEdit = EditText(context).apply {
            id = View.generateViewId()
            filters = arrayOf<InputFilter>(LengthFilter(9))
            hint = getString(R.string.minutes)
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setTextColor(textColor)
            setHintTextColor(hintColor)
        }
        val grantRootBtn = Button(context).apply {
            id = View.generateViewId()
            text = getString(R.string.grant_root_rights)
        }
        val timerTextView = TextView(context).apply { id = View.generateViewId(); textSize = 18f; setTextColor(textColor) }
        val statusTextView = TextView(context).apply { id = View.generateViewId(); textSize = 18f; setTextColor(textColor) }

        mA.swAppEnable = appSwitch
        mA.swLogs = logsSwitch
        mA.timerMinTextEdit = timerMinTextEdit
        mA.grantRootBtn = grantRootBtn
        mA.timerTextView = timerTextView
        mA.statusTextView = statusTextView
        mA.swWiFIAlso = wifiSwitch

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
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
        }

        mA.homeFragment = composeView
        mA.homeFragmentLoaded()

        return composeView
    }
}
