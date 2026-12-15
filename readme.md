# [Root] Auto Data Disconnect

![Auto Data Disconnect Logo](logo.svg)

## Description

The application does not allow mobile data connection and/or Wi-Fi to stay active for more than a fixed amount of minutes ( 1 to 600 ) that the user has set.

It has been rewritten a few times to accommodate many Android restrictions that have been added to newer Android systems.

A rooted device is necessary to shut down your data connection.

It also requires a service that monitors the state of your data connection, manages timers, and issues disconnects if the data connection state changes. The timer will be reset, for example, if I set my timer to 4 min, and then I turn off my data connection. When the connection is available again, the 4-minute timer will restart, ensuring that data can only be connected for 4 minutes.

If you run out of resources and the service gets somehow shut down, there’s a second monitoring worker restarting the service.

It also starts on device boot. You can disable the service from the application if there’s a time when you don’t need it.

The service uses system-level network callbacks optimized to be lightweight.

UI is simple and clean, the logic of the app needs to jump through many hoops to make this functionality available on newer.

## Download

**Google Play:** [https://play.google.com/store/apps/details?id=eu.flashsoft.automatic_data_disconnect](https://play.google.com/store/apps/details?id=eu.flashsoft.automatic_data_disconnect)

## Use-cases

* **Privacy** - only allow data connection enabled for a few minutes when you need, and then the phone will always disconnect from networks after that time. If you have a VPN on home Wi-Fi, you might want to leave the Wi-Fi network on
* **Conserve Battery** - if you don’t use your Phone very often, there’s no reason to have any network-enabled if you don’t care about notifications.

## Demo

<!-- markdownlint-disable-next-line MD034 -->
https://github.com/user-attachments/assets/a7d3a089-f39f-4396-97ea-c591b57324ce

## Changelog

[CHANGELOG.md](CHANGELOG.md)

## Privacy Policy

[PRIVACY_POLICY.md](PRIVACY_POLICY.md)

## License

MIT
