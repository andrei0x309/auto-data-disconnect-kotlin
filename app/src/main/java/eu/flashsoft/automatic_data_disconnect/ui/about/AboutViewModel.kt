package eu.flashsoft.automatic_data_disconnect.ui.about

import androidx.lifecycle.ViewModel

class AboutViewModel : ViewModel() {

    fun getHtmlData(isDark: Boolean): String {
        val textColor = if (isDark) "#E0E0E0" else "#212121"
        val linkColor = if (isDark) "#64B5F6" else "#1976D2"
        val bgColor = if (isDark) "#121212" else "#FFFFFF"

        return """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<style>
body { 
  background-color: $bgColor;
  color: $textColor;
  width:97%;
  margin-left:auto;
  margin-right:auto;
  padding-bottom:80px;
  overflow-wrap: break-word;
  word-wrap: break-word;
  word-break: break-all;
  word-break: break-word;
  -webkit-hyphens: auto;
  hyphens: auto;
  font-family: sans-serif;
  padding: 0.9rem;
}
a {
  color: $linkColor;
}
.answer {
  margin-left:10px;
} 
ul {
  padding: 15px;
}
</style>
</head>
<body>
<div class="body">
<h2 style="padding-left:1.1rem;margin-bottom:-1rem;margin-top:0;">FAQ</h2>
<ul>

<li><p><b>Q:</b> Why does the APP need Shizuku or Root?</p>
  <p class="answer"><b>A:</b> On newer <i>Android</i> systems, the data connection can't be activated or deactivated by regular apps. You can now use either <b>Shizuku</b> (on unrooted devices via Wireless Debugging) or <b>Root</b> privileges to run the system command that turns off mobile data.</p>
</li>

<li><p><b>Q:</b> How do I use the APP without Root (via Shizuku)?</p>
  <p class="answer"><b>A:</b> Install the official <a href="https://rikka.app">Shizuku</a> app, start the Shizuku service via Wireless Debugging in Developer Options, then return here and tap <b>Grant Shizuku / Root Rights</b>.</p>
</li>

<li><p><b>Q:</b> What time interval can be set to disconnect data or both wifi and data networks?</p>
  <p class="answer"><b>A:</b> Between 1 minute and 600 minutes</p>
</li>

<li><p><b>Q:</b> What could be some use cases?</p>
  <p class="answer"><b>A:</b>
Privacy (only allow data connection enabled for a few minutes when you need, and then the phone will always disconnect from networks after that time. If you have a VPN on home Wi-Fi, you might want to leave the Wi-Fi network on)
Conserve Battery: If you don't use your Phone very often, there's no reason to have any network-enabled if you don't care about notifications. 
  </p>
</li>
 
<li><p><b>Q:</b> How does the app work?</p>
  <p class="answer"><b>A:</b> The app has been rewritten a few times to accommodate new Android requirements. At the moment, it uses a combination of: Shizuku or Root shell commands, a service, and two workers; it should be battery-efficient since it mainly relies on network callbacks.
On older Androids, the service will create a service notification that will display when the network disconnects. On newer Androids >= 13, it will omit that notification because services can keep running even without that notification, so it's not needed anymore.
    </p>
</li>

<li><p><b>Q:</b> Does the APP collect any data?</p>
  <p class="answer"><b>A:</b> No.</p>
</li>

<li><p><b>Q:</b> What does enable logs mean?</p>
  <p class="answer"><b>A:</b> It will store an entry with the date and time for every successful or failed disconnect attempt. Failed disconnection from data occurs only when the APP doesn't have active Shizuku or Root privileges.
The data is stored in a local plain-text file that is linked to the app (will be removed on uninstall).
</p>
</li>              

<li><p><b>Q:</b> Will the disconnect time be precise?</p>
  <p class="answer"><b>A:</b> It will be off by a couple of seconds to optimize performance.</p>
</li>   

<li><p><b>Q:</b> Is the APP open-source?</p>
  <p class="answer"><b>A:</b> Yes, you can check the GitHub repository: <a href="https://github.com">https://github.com</a></p>
</li>  

<li><p><b>Q:</b> Does the app work after I reboot my device?</p>
  <p class="answer"><b>A:</b> Yes, automatically on rooted devices. If you use <b>Shizuku</b> on an unrooted device, Android stops the Shizuku service on reboot, so you will need to open Shizuku and start it again via Wireless Debugging after restarting your phone.</p>
</li>

<li><p><b>Q:</b> On which device was this app tested?</p>
  <p class="answer"><b>A:</b> Mainly on AVD emulator (Android 8 [API 26] & Android 15 [API 35]).</p>
</li>

</ul>
</div>
</body>
</html>
        """.trimIndent()
    }
}
