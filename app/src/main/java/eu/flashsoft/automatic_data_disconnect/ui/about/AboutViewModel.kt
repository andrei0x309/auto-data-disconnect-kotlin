package eu.flashsoft.automatic_data_disconnect.ui.about

import androidx.lifecycle.ViewModel

data class FaqSegment(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val url: String? = null
)
data class FaqItem(
    val question: String,
    val answerSegments: List<FaqSegment>
)
class AboutViewModel : ViewModel() {
    val faqs: List<FaqItem> = listOf(
        FaqItem(
            question = "Why does the APP need Shizuku or Root?",
            answerSegments = listOf(
                FaqSegment("On newer "),
                FaqSegment("Android", italic = true),
                FaqSegment(" systems, the data connection can't be activated or deactivated by regular apps. You can now use either "),
                FaqSegment("Shizuku", bold = true),
                FaqSegment(" (on unrooted devices via USB Debugging (ADB) or Wireless Debugging) or "),
                FaqSegment("Root", bold = true),
                FaqSegment(" privileges to run the system command that turns off mobile data.")
            )
        ),
        FaqItem(
            question = "How do I use the APP without Root (via Shizuku)?",
            answerSegments = listOf(
                FaqSegment("Install the official "),
                FaqSegment("Shizuku", url = "https://rikka.app"),
                    FaqSegment(" app, start the Shizuku service via USB Debugging (ADB) or Wireless Debugging in Developer Options, then return here and tap "),
                    FaqSegment("Grant Shizuku / Root Rights", bold = true),
                    FaqSegment(".")
                )
            ),
            FaqItem(
                question = "What time interval can be set to disconnect data or both wifi and data networks?",
                answerSegments = listOf(
                    FaqSegment("Between 1 minute and 600 minutes.")
                )
            ),
            FaqItem(
                question = "What could be some use cases?",
                answerSegments = listOf(
                    FaqSegment("Privacy: Only allow data connection enabled for a few minutes when you need, and then the phone will always disconnect from networks after that time. If you have a VPN on home Wi-Fi, you might want to leave the Wi-Fi network on.\n\nConserve Battery: If you don't use your phone very often, there's no reason to have any network enabled if you don't care about notifications.")
                )
            ),
            FaqItem(
                question = "How does the app work?",
                answerSegments = listOf(
                    FaqSegment("The app has been rewritten a few times to accommodate new Android requirements. At the moment, it uses a combination of: Shizuku or Root shell commands, a service, and two workers; it should be battery-efficient since it mainly relies on network callbacks.\n\nOn older Androids (< 13), the service will create a persistent service notification icon. On newer Androids (>= 13), it will omit that notification because foreground services keep running even without notification permission, so it's not needed anymore.")
                )
            ),
            FaqItem(
                question = "Does the APP collect any data?",
                answerSegments = listOf(
                    FaqSegment("No.")
                )
            ),
            FaqItem(
                question = "What does enable logs mean?",
                answerSegments = listOf(
                    FaqSegment("It will store an entry with the date and time for every successful or failed disconnect attempt. Failed disconnection from data occurs only when the APP doesn't have active Shizuku or Root privileges.\nThe data is stored in a local plain-text file that is linked to the app (will be removed on uninstall).")
                )
            ),
            FaqItem(
                question = "Will the disconnect time be precise?",
                answerSegments = listOf(
                    FaqSegment("It will be off by a couple of seconds to optimize performance.")
                )
            ),
            FaqItem(
                question = "Is the APP open-source?",
                answerSegments = listOf(
                    FaqSegment("Yes, you can check the GitHub repository: "),
                    FaqSegment("https://github.com/andrei0x309/auto-data-disconnect-kotlin", url = "https://github.com/andrei0x309/auto-data-disconnect-kotlin")
                    )
                ),
                FaqItem(
                    question = "Does the app work after I reboot my device?",
                    answerSegments = listOf(
                        FaqSegment("Yes, automatically on rooted devices. If you use "),
                        FaqSegment("Shizuku", bold = true),
                        FaqSegment(" on an unrooted device, Android stops the Shizuku service on reboot, so you will need to open Shizuku and start it again via USB Debugging (ADB) or Wireless Debugging after restarting your phone.")
                    )
                ),
                FaqItem(
                    question = "On which device was this app tested?",
                    answerSegments = listOf(
                        FaqSegment("Mainly on AVD emulator (Android 8 [API 26] & Android 15 [API 35]) and physical Android 10 device.")
                    )
                )
            )
        }