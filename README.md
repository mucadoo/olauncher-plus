# Olauncher Plus

A minimal, distraction-free Android launcher based on [Olauncher](https://github.com/tanujnotes/Olauncher).

## Customizations

- **Configurable app list alignment**: Independently align the main app drawer list (Left, Center, or Right) under **Settings → Appearance → App list alignment**.
- **Distraction-free (no nags)**: Removed unsolicited popups and prompts (review, rate, share, wallpaper, welcome, and promo dialogs).
- **Optional Google Search button**: Minimal search icon at the bottom of the Home screen (off by default, toggle under **Settings → Home screen → Google Search**) that opens Google Search with the search bar and keyboard focused.
- **Home screen folders**: Long-press any home app slot to convert it into a folder, add apps, or remove apps; tap the folder to launch any app inside.
- **Custom fonts**: Choose from Light, Sans, Condensed, Serif, or Monospace under **Settings → Appearance → Font**.
- **Battery % & date format**: Toggle battery percentage independently and choose from multiple date formats under **Settings → Home screen**.
- **Configurable swipe-down gesture**: Map swipe down to Notifications, Google Search, App Drawer, or Off under **Settings → Gestures → Swipe down**.
- **Backup & restore**: Export and import all launcher settings as JSON under **Settings → Backup settings / Restore settings**.
- **App drawer A–Z index**: Quick-jump alphabet bar on the right edge of the app drawer (toggle under **Settings → Appearance → A–Z index**).
- **Weather**: Optional weather next to the date on the Home screen, off by default. Pick temperature, icon, condition, humidity, min/max, or combinations, and switch between °C and °F under **Settings → Home screen → Weather**. Uses the last known approximate location (coarse location permission) and sends only the coordinates to [Open-Meteo](https://open-meteo.com), which is free and needs no key. Weather data by Open-Meteo.com (CC BY 4.0).
- **Hide app drawer search bar**: Toggle the app drawer search bar under **Settings → Appearance → App drawer search bar**.
- **Home app spacing**: Choose Compact, Normal, or Relaxed vertical spacing under **Settings → Home screen → App spacing**.
- **OLED black & custom text colors**: Pure `#000000` OLED black mode and custom text accent colors (Default, Green, Amber, Blue, Rose) under **Settings → Appearance**.
- **Biometric / PIN lock for hidden apps**: Require device authentication before viewing hidden apps (**Settings → Gestures → Lock hidden apps**).
- **Unread notification dots**: Minimal dot (`•`) next to apps with unread notifications (**Settings → Appearance → Notification dots**).
- **Wallpaper dim**: Dim the home screen wallpaper (Off, Light, Medium, Dark) for better text contrast (**Settings → Appearance → Wallpaper dim**).
- **Optional app icons**: Show minimal app icons in the app drawer (**Settings → Appearance → App icons**).
- **Daily app usage time**: Display today's usage time next to apps in the drawer (**Settings → Appearance → App usage time**).
- **Up to 12 home screen apps**: Expanded pinned home screen slots from 8 to 12.
- **Custom clock format**: Choose System, 12-hour, or 24-hour clock format (**Settings → Home screen → Clock format**).
- **Monochrome app icons**: Optional grayscale filter for app drawer icons (**Settings → Appearance → Monochrome icons**).
- **Custom search engine**: Choose Google, DuckDuckGo, Brave, or Startpage (**Settings → Home screen → Search engine**).
- **App drawer sort order**: Sort the app list by A–Z, Z–A, or Most used (**Settings → Appearance → App list sort**).

## Building

Requires JDK 21 and Android SDK 37.2.

```bash
./gradlew assembleDebug
```

## License

Based on [Olauncher](https://github.com/tanujnotes/Olauncher) by [@tanujnotes](https://x.com/tanujnotes), licensed under [GNU GPLv3](LICENSE).
