

<div align="center">
  <img src="logo.svg" alt="ScrubRS Logo" width="120" />
  <h1>Shizuku Network AutoDisconnect</h1>
</div>

## Description

The application does not allow mobile data connection and/or Wi-Fi to stay active for more than a fixed amount of minutes (1 to 600) that the user has set.
Built with Jetpack Compose and continuously updated for modern Android releases, it supports Shizuku (no root required) as well as Root privileges.

## How It Works

- **Privilege Backends:** Uses Shizuku (via Wireless Debugging on Android 11+ or USB Debugging / ADB on Android 10) or Root (su) to execute system commands that disable mobile data and optionally Wi-Fi.
- **Automatic Timer Reset:** A foreground monitoring service tracks network state via lightweight system callbacks. For example, if you set a 4-minute limit and turn mobile data off early, the 4-minute countdown resets automatically the next time data connects.
- **Background Reliability:** Includes a secondary watchdog worker, boot-completed startup (automatic on rooted devices), and quick shortcuts to OEM Autostart and battery settings on devices like Xiaomi/MIUI, Oppo, Vivo, and Huawei.
- **Privacy-First:** Runs completely offline with zero tracking or data collection, and stores optional disconnect logs locally inside the app.

## Download

**Google Play:** [https://play.google.com/store/apps/details?id=eu.flashsoft.automatic_data_disconnect](https://play.google.com/store/apps/details?id=eu.flashsoft.automatic_data_disconnect)

## Use-cases

- **Privacy:** - Keep mobile data active only for a few minutes when needed on the go, while optionally leaving home Wi-Fi (with VPN) untouched.
- **Conserve Battery:** - Prevent idle cellular drain and background syncing when you do not need constant notifications.

## Demo

<!-- markdownlint-disable-next-line MD034 -->
https://github.com/user-attachments/assets/7c3be6c8-b72c-463b-9a91-281b6e853294

## Screenshots

| Main | Logs | About |
| :---: | :---: | :---: |
| ![Main Tab](app_screenshots/01_control_dark.webp?v=2) | ![Logs Tab](app_screenshots/02_logs_dark.webp?v=2) | ![About Menu](app_screenshots/03_about_dark.webp) |

## Changelog

[CHANGELOG.md](CHANGELOG.md)

## Privacy Policy

[PRIVACY_POLICY.md](PRIVACY_POLICY.md)

## License

[MIT.md](LICENSE.md)
