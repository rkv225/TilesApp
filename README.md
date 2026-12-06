# Tiles

A minimalist Android launcher with Windows Phone style tiles. It turns a smartphone into something closer to a dumb phone, without losing what you need from it.

- A **tile home screen** with only the apps you pick.
- A **soft daily time limit per app**. When the time is up, you can extend today by a few minutes. Tomorrow is not affected.
- Everything else is **plain text and out of the way**.

Tiles never move on their own. There is no animation, no flipping or rotating content, and the only badge-like thing is an unread count tile, for apps you choose.

Everything stays on the phone. The app has **no internet permission**, no account, no analytics, and no ads.

> Built for my own daily driver: a Nothing Phone 4b on Android 16. It should work on any Android 10+ phone, but it is only tested on that device and on the emulator.

## Features

### Home screen

- **App tiles** for the apps you pin. Tap to open.
- Square (1x1) and wide (2x1) tiles. Tile size, tile text size, light or dark theme, grayscale, and mono or colour icons are all in Settings.
- **Edit mode**: long-press a tile or any blank space to add, remove, move, or resize tiles. A board with no tiles can still be edited, so you cannot lock yourself out.
- A limited app's tile shows a thin bar with the time left today, and is dimmed when the time is used up.

### Info and news tiles

| Tile | Shows | Tap |
|---|---|---|
| Time | The time, and the next alarm underneath when one is set | Opens the clock app on its alarms |
| Date | Day and date | Nothing |
| Phone | Missed calls (and the latest caller on a wide tile) | Opens the dialer |
| Messages | Unread texts, from the messaging app's notifications | Opens the messaging app |
| Calendar | Next event and its time | Opens the calendar |
| Battery | Charge percentage | Opens battery usage |
| Screen time | Total time on the phone today | Opens Digital Wellbeing |
| People | One tile per pinned contact | Opens the dialer with the number filled in |
| Time left | Time left today for a limited app | Opens the app |
| Unread count | Unread notifications for one app (Gmail, Outlook, Teams, WhatsApp, ...) | Opens the app |
| Lock | A padlock | Locks the screen |

News tiles (Phone, Messages, Calendar, unread counts) are always on the board and look like app tiles: the app's icon and a title. They add the detail only when there is something to show. With nothing to report, they show no "None" or "No events".

### Daily time limits

- Each app can have a daily limit in minutes. The day resets at local midnight.
- Time counts while the app is in front and the screen is on.
- A warning appears at 1 minute left.
- At zero, the app is sent home and a full-screen **Time's up** screen offers **Go home** or **Extend today +10 min** (the amount is a setting). If you do nothing for 10 seconds, you go home.
- Extending adds minutes to today's limit for that app only, then reopens the app. Each extension is recorded.
- **Essentials** are never limited: Phone, Messages, Camera, Clock, Maps, Contacts, Calculator, and Settings. They are found by the job they do, because package names differ between phones.

### Gestures

| Gesture | Where | Result |
|---|---|---|
| Swipe left | Home screen | Opens All Apps |
| Swipe right | All Apps | Back to the home screen |
| Pull down | Home screen, at the top | Opens the notification shade |
| Long-press | A tile or blank space | Edit mode |

### All Apps

A plain alphabetical text list of every launchable app, with search. No icons. Opening an app from here follows the same time-limit rules as a tile.

### Never trapped

The launcher always has a way back. Settings is an essential, so it can never be limited. Setup and Settings both open the system Home app picker, where the stock launcher can be chosen again. If Tiles crashes, Android falls back to the default home app.

## Permissions and privacy

Nothing is sent anywhere. Each permission is asked for only when you first need it, never at launch.

| For | Permission |
|---|---|
| Being the home screen | Home intent filter, `ROLE_HOME` |
| Listing apps | `LauncherApps` and a `<queries>` entry for launchable apps (no `QUERY_ALL_PACKAGES`) |
| Knowing the app in front (limits, Screen time) | Usage access |
| Showing Time's up over an app | Display over other apps |
| Keeping the timer alive | Foreground service, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, battery optimisation exemption |
| Phone tile | `READ_CALL_LOG` |
| Calendar tile | `READ_CALENDAR` |
| Unread count and Messages tiles | Notification access. Only the count is used; message content is never read or stored |
| Lock tile and pull-down | An accessibility service that only presses two system actions: Lock screen and Notifications. It declares no event types and no window content, so it reads nothing |
| People tile | None. The system contacts picker grants access to the picked contact only |

The Lock tile uses an accessibility service rather than a device admin on purpose. A device admin's lock forces the PIN afterwards and turns off fingerprint unlock. The accessibility lock behaves like the power button, so fingerprint keeps working.

## Known limits

- **Unread counts are approximate.** They count notifications, not messages, so a chat with five unread messages usually counts as one. A notification you swipe away no longer counts, even if the item is still unread. An app that posts no notifications, or silences them, shows zero.
- **Screen time reads higher than Digital Wellbeing.** Tiles counts time on its own home screen too, and Digital Wellbeing does not.
- **Aggressive battery management can stop the timer.** If limits stop working on a Nothing phone, set App info, Battery to Unrestricted.
- Sideloaded installs may need App info, three dots, **Allow restricted settings**, before notification access or the accessibility service can be turned on.

## Requirements

- Android 10 (API 29) or newer. Built for Android 16 (API 36).
- To build: JDK 21 and the Android SDK with platform 37 (the Compose BOM in use needs compileSdk 37.1).

## Build and run

The Gradle wrapper is included.

```sh
# Unit tests
./gradlew :app:testDebugUnitTest

# Debug build
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Run it from Android Studio on an emulator or a USB-connected phone, then follow the setup screen.

### Release APK (no developer mode needed)

```sh
./gradlew :app:assembleRelease
```

The release build is not debuggable, so installing it needs no developer mode or USB debugging. It is signed with a key that lives outside the project, in `~/.tiles-signing/signing.properties`:

```properties
storeFile=/Users/you/.tiles-signing/tiles.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without that file, the release build is left unsigned instead of failing. **Back up your key.** An update only installs over an older build if it is signed with the same key. A debug build and a release build use different keys, so one cannot be installed over the other.

### Installing on a phone

1. Copy the signed APK to the phone and open it, allowing "Install unknown apps" for the app you opened it with (Files or Chrome).
2. Open Tiles, and follow the **Setup** screen: pick Tiles as the home app, then grant usage access, display over other apps, and unrestricted battery.
3. Optional: notifications, notification access (for unread tiles), and the Tiles screen lock accessibility service (for the Lock tile and pull-down).

## Project structure

```
app/src/main/java/com/rishabhvarshney/tiles/
  MainActivity.kt        Home activity, tile taps, permission results
  data/                  Tile model, layout, palette, and DataStore persistence
  launcher/              App list, repositories (calls, calendar, contacts, battery),
                         unread notification listener, accessibility service
  limits/                Usage tracking, daily limits, foreground service, boot receiver
  ui/                    Home, All Apps, Settings, Setup, Add tile, App limit screens
    tiles/               Tile board and tile content
    timesup/             The full-screen Time's up activity
    theme/               Theme
app/src/test/            Unit tests (50)
SPEC.md                  The full design, phases, and decisions
```

Stack: Kotlin, Jetpack Compose (Material 3), DataStore Preferences. Min SDK 29, target SDK 36.

## Tests

The pure logic is unit tested with a fake clock: tile layout, foreground tracking and day boundaries, limit snapshots, screen time, unread counting, and when a tile has news to show.

```sh
./gradlew :app:testDebugUnitTest
```

## More detail

[SPEC.md](SPEC.md) has the full specification: scope, behaviour, permissions, how time is counted, phases, and what was checked on the emulator and what still needs checking on a phone.
