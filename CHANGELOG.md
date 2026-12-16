# Changelog

## Version Code 7 (3.0.0)

- added Shizuku support for non-rooted devices (Android 10 via ADB and Android 11+ via Wireless Debugging) alongside Root
- migrated UI screens to Jetpack Compose with updated light/dark theming and app header icon
- replaced slow WebView FAQ with a fast native Compose About screen
- added OEM Autostart and battery optimization helper prompts/shortcuts for Xiaomi/MIUI and other restrictive ROMs
- enforced privilege verification before enabling the service and improved dual-SIM mobile data detection
- executed foreground timer disconnects directly in MobileDataMonitorService with local HTML-formatted logging

## Version Code 6

- refactored to work with SDK 37
- removed various deprecated code
- removed notification code
- added tests
- improved dark/light theme

## Version Code 5

- refactored to work with SDK 35
- added support for Wi-Fi disconnect
- updated dependencies

## Version Code 3

- refactored to work with SDK 34
- added PRIVACY_POLICY
- updated dependencies

## Version Code 1

- initial release
