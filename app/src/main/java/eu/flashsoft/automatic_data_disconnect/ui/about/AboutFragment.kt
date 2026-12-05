package eu.flashsoft.automatic_data_disconnect.ui.about

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import androidx.core.net.toUri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import androidx.core.view.isGone
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import eu.flashsoft.automatic_data_disconnect.R
import androidx.core.graphics.toColorInt

class AboutFragment : Fragment() {

    private lateinit var aboutViewModel: AboutViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        aboutViewModel = ViewModelProvider(this)[AboutViewModel::class.java]
        return inflater.inflate(R.layout.fragment_about, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val aboutProgress: ProgressBar = view.findViewById(R.id.aboutProgressBar)
        val aboutWebView: WebView = view.findViewById(R.id.aboutWebView)

        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val bgColor = if (isNightMode) "#121212".toColorInt() else Color.WHITE

        aboutWebView.setBackgroundColor(bgColor)
        aboutWebView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                        startActivity(intent)
                        return true
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                aboutProgress.isGone = true
            }
        }

        val html = aboutViewModel.getHtmlData(isNightMode)
        aboutWebView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}