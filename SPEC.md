# Minimal Tile Launcher: Specification

> Working name: **Tiles** (placeholder)
> Status: v1 built, 2026-12-05. All phases done; the battery check on my own phone is still to do (see 6)
> Owner use: daily driver on my own Android phone

---

## 1. Purpose

Make the phone feel like a dumb phone without losing what I need from it.

1. A **Windows Phone style tile home screen** with only the apps I pick.
2. A **daily time limit per app**. Limits are **soft**: when today's time is used up, I can **extend today** by a few minutes. Tomorrow is not affected.
3. Everything else is **plain text and out of the way**.

Tiles do not move. No animation, no flipping or rotating content. The only badge-like thing is an unread count tile, and only for apps I choose.

---

## 2. Scope

### 2.1 In v1

- Home screen with tiles (apps and info)
- All Apps list (text only, alphabetical, with search)
- Daily time limit per app, with a "Time's up" screen and an **Extend today** option
- Essentials that are never limited
- Safe way back to the stock launcher

### 2.2 Not in v1 (can be added later)

- Schedules, bedtime or focus modes
- Hard blocks
- Open-count limits, intention prompts, launch delays
- Notification filtering, and badges on app tiles (unread count tiles are the opt-in exception)
- Stats screen
- Settings lock or cooling-off periods
- Play Store release, iOS, accounts, cloud sync, ads, analytics

### 2.3 Principles

- Simple beats clever. If a rule needs a diagram to explain, cut it.
- Everything stays on the phone. No internet permission.
- Tiles never move on their own.

---

## 3. Core behaviour

### 3.1 Home screen (tiles)

- **App tiles:** apps I pinned. Tap to open.
- **Info tiles:** only basic info, static: **Time**, **Date**, **Next alarm** (or "None").
- **Time tile and alarm:** when an alarm is set, the Time tile shows it under the time ("Alarm 7:30 AM, Tomorrow"); with no alarm it shows only the time. Tapping the Time tile opens the clock app on its alarms. Because of this, the separate Next alarm tile is no longer on the starting board; it is still in Add tile for anyone who wants it.
- **Unread count tiles:** one tile per app I choose (Gmail, Outlook, Teams, ...). It shows how many unread notifications that app has, like a badge. Add one from Add tile by searching for the app's name. The first tap asks for notification access. Limits: the count is roughly the number of unread items, because it counts notifications, not messages. Dismissing a notification drops the count even if the item is unread, and an app that posts no notifications shows zero.
- **Phone tile:** number of unseen missed calls, like Windows Phone. On a wide tile it also shows the latest caller. Tap opens the dialer. The first tap asks for call-log permission. Until it is allowed, the tile says "Tap to allow".
- **News tiles** (Phone, Messages, Calendar, Alarm and unread count tiles) are always on the board and look like app tiles: the phone's own app icon and a title (Phone, Messages, Calendar, Alarm, or the app's name). Tap opens that app: dialer, messages, calendar, clock (alarms), or the app itself. Only when there is news do they add the detail, with the icon moving to the corner: missed calls, unread texts, the next event, the next alarm, an unread count. With nothing to report they show no "None" or "No events", only the icon and title. A tile still waiting for its permission shows "Tap to allow" instead, and that tap asks for the permission.
- Grid of square (1x1) and wide (2x1) tiles. **Tile size** in Settings sets the columns: Small 4, Medium 3 (default), Large 2.
- **Tile text** in Settings (Normal, Big, Bigger) sets the size of the text inside tiles, so large tiles can have large text.
- **App icons** in Settings: **Mono** (default) shows a white single-colour glyph; **Colour** shows each app's own icon. Grayscale tiles grey the icon in both modes.
- In Mono, app icons are centred above the name, and the glyph grows with the tile. It comes from the icon's monochrome layer (Android 13+) or its foreground layer. An app without a usable glyph shows its normal icon in grey.
- A board with few tiles stretches its rows to fill the screen height, up to 1.5 times the tile width. A board taller than the screen keeps square rows and scrolls.
- **Edit mode:** long-press a tile, or any blank space on the board, to add, remove, move or resize a tile. Blank space works on an empty board too, so removing every tile never locks me out of Add and Settings.
- **Screen lock tile:** tap to lock the phone at once (padlock icon, title Lock). It locks like pressing the power button, so fingerprint unlock still works. Until the accessibility service is on, the first tap opens Accessibility settings and the title says "Lock: tap to allow".
- A limited app's tile shows a thin bar with time left today. When the time is used up, the tile is dimmed.
- Light and dark theme. Grayscale option.

### 3.2 All Apps

- Opened by swiping left on the board. Swiping right on this screen goes back to the board (same result as Android's back gesture).
- **Pull down on the board** opens the notification shade. It only fires when the board is at the top, and not while editing.

- Plain alphabetical text list of every launchable app. No icons.
- Search box at the top.
- Opening an app from here follows the same time-limit rules as a tile.

### 3.3 Daily time limit

- Each app can have a **daily limit** in minutes (or no limit).
- The day resets at **midnight**.
- The limit counts time the app is in the foreground while the screen is on.
- **Warning** at 1 minute left.
- **Time's up** when the limit is reached. The app is sent to the home screen and a full-screen "Time's up" screen appears with two buttons:
  - **Go home**
  - **Extend today +10 min** (the amount is a setting; default 10)
- If I do nothing for 10 seconds, the screen closes and I go home.

### 3.4 Extend today

- Extending adds minutes to **today's limit for that app only**, then opens the app again.
- Tomorrow's limit is unchanged.
- There is no cap on how many times I can extend. (Simple first. A cap can be added later if I find I need one.)
- Each extension is recorded (app, time, minutes) so I can see how often I used it.

### 3.5 Essentials

- A fixed set of apps (Phone, Messages, Camera, Clock, Maps, Contacts, Calculator, Settings) is never limited.
- Essentials can be on the home screen as tiles. They are never dimmed.
- Package names differ between phones, so each essential is found by the job it does: the default dialer and SMS app, and every app that handles dial, still camera, show alarms, `geo:` links, contacts, calculator, messaging or the Settings screen.
- The App limit screen for an essential says it is never limited instead of offering limits. A limit saved before an app became essential is ignored, by the watcher and by the tiles.

### 3.6 Safe escape hatch

- The launcher must never trap me. Settings and the stock launcher can always be reached.
- Before setup, the app shows how to set the stock launcher back as default.
- If the launcher crashes, Android falls back to the default home app, so nothing is lost.
- The setup screen and Settings both have a button that opens the system Home app picker, where the stock launcher can be picked again.
- Settings is an essential, so it can never be limited, and it is always in All Apps.

### 3.7 Setup

- Opens on the first run, before the board. Leaving it with **Done** saves that it was seen. It opens again from Settings, under **Setup and permissions**, which shows how many steps are left.
- Pressing Home keeps first-run setup open, because Android sends Home again right after starting the launcher. Back and Done leave it.
- Needed for limits: home app, usage access, display over other apps, unrestricted battery (exempt from battery optimisation).
- Optional: notifications (for the watcher's small notification, Android 13+), notification access (for unread tiles) and the Tiles screen lock accessibility service (for the Screen lock tile and the pull-down).
- Each row shows Done or "Tap to allow" and opens the system page or dialog for it.
- A Nothing phones note says to set App info, Battery to Unrestricted if limits stop working, with a button to App info.
- A "Getting back to your old launcher" section explains the escape hatch, lists the essentials, and has a button to the Home app picker.

---

## 4. Screens

| Screen | Contents |
|---|---|
| Home | Tile grid (app and info tiles). Long-press for edit mode |
| All Apps | Text list with search |
| Time's up | Full-screen, shown after the app is sent home: Go home or Extend today +10 min |
| App settings | Daily limit (none, or minutes) for one app. Remove from home |
| Settings | Extend amount, theme, grayscale, tile size, tile text, app icons, tile limit, setup status, switch home app |
| Setup | Home app, usage access, display over other apps, unrestricted battery, notifications, notification access, Nothing battery note, how to get back to the old launcher (see 3.7) |

---

## 5. Technical plan

| Item | Decision |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Storage | DataStore for limits, today's usage, tiles and settings. Room was planned but dropped: the data is a few small maps, and JSON in DataStore keeps it simple |
| Min SDK | 29 (Android 10) |
| Target device | Nothing Phone 4b, Android 16 (API 36) |
| Target SDK | 36 (platform 36 is installed locally) |
| Build | Gradle Kotlin DSL, JDK 21 |
| Tests | Unit tests for the limit logic with a fake clock |
| Run | Android Studio, emulator first, then my phone over USB |

### 5.1 Permissions

| Need | Permission / API |
|---|---|
| Be the home screen | Home intent filter and `RoleManager` (`ROLE_HOME`) |
| List apps | `LauncherApps`, plus a `<queries>` entry for MAIN and LAUNCHER so every launchable app is visible (no `QUERY_ALL_PACKAGES`). Without it, Android 11+ hides most apps from the list |
| Find essentials | `<queries>` entries for the dial, camera, alarms, `geo:`, contacts, calculator, messaging and Settings intents |
| Know the app in front | Usage access (`UsageStatsManager`), granted in Settings |
| Show "Time's up" over an app | Display over other apps (`SYSTEM_ALERT_WINDOW`) |
| Keep timing alive | Foreground service with a small notification |
| Restart after reboot or update | `RECEIVE_BOOT_COMPLETED`. A receiver for boot and for this app being updated starts the watcher when some app has a limit and usage access is granted |
| Not stopped in the background | `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, asked from the setup screen. Fine for a sideloaded app; Play would restrict it |
| Watcher notification | `POST_NOTIFICATIONS` (Android 13+), asked from the setup screen. The watcher runs without it; only the notification is hidden |
| Phone tile: missed-call count | `READ_CALL_LOG`, asked on the first tap of the Phone tile, never at launch |
| Messages tile: unread count | Notification access, the same as unread tiles. Counts unread notifications from the phone's messaging apps, so it matches what the app shows. Nothing is read from the SMS store, so no SMS permission is needed |
| People tile: pinned contacts | None. The system contacts picker grants access to the picked contact only |
| Battery tile | None |
| Screen time tile: total today | Usage access, the same as limits. Asked for from the tile, never at launch. Tapping the tile (once access is on) opens Digital Wellbeing; the manifest lists that one package under `<queries>` so its launcher entry can be found |
| Unread count tiles (Gmail, Outlook, Teams...) | Notification access, granted by the user in system settings, never asked at launch. A listener service counts each app's notifications that are not group summaries and not ongoing; an app that posts only a group summary counts as 1. Each app counts once even if it is listed twice (Messages adds up the default SMS app and the messaging-intent handlers, which can be the same app). If access is on but Android dropped the binding, the launcher asks Android to rebind when it opens. Nothing is stored or sent. Tiles cannot read message content, only the count |
| Calendar tile: next event | `READ_CALENDAR`, asked on first tap, never at launch |
| Screen lock tile and pull-down | An accessibility service (`ScreenControlService`) that only presses two system actions: Lock screen and Notifications. It declares no event types and no window content, so it reads nothing. Used instead of a device admin because `lockNow` forces the PIN after every lock and turns fingerprint off. `EXPAND_STATUS_BAR` is a backup for the pull-down when the service is off. Sideloaded installs may need App info, three dots, Allow restricted settings, before it can be turned on |

No internet permission. The accessibility service is used only for lock and the notification shade, never to read the screen.

### 5.1.1 App icon

- Adaptive icon: two square tiles (orange, blue) above a wide tile (green) on a dark grey background, kept inside the safe zone so every launcher mask shows it whole.
- Has a monochrome layer, so Android 13+ themed icons tint it.
- The manifest sets the icon, the round icon and the name "Tiles" for the launcher entry and the Time's up screen.
- The watcher's notification uses a matching single-colour tile icon instead of a stock alarm icon.

### 5.2 How time is counted

- A foreground service checks which app is in front (`UsageStatsManager` events): once per second while the screen is on, every 5 seconds when it is off.
- The service runs only while at least one app has a limit and usage access is granted. It stops itself when the last limit is removed.
- The service is started after boot and after an app update by a receiver, and also whenever the launcher resumes. It ignores limits on essentials.
- Usage is saved to DataStore every 5 seconds, so a restart does not lose more than that.
- Limits are keyed by package name, because that is what usage events report.
- Day boundary is local midnight.
- Known gotcha: usage events can arrive a few seconds late, so each check re-reads the last 15 seconds. Revoked usage access returns no events rather than an error, so the app checks the permission each time.
- Nothing OS (on Android 16) has its own battery optimisation. The setup screen asks to exempt the app from battery optimisation and points to App info, Battery, Unrestricted. Whether that is enough on the Nothing Phone 4b is checked on the phone (see 6).
- After midnight the tiles re-read today's usage within a minute, so yesterday's usage does not linger on a limited tile.
- A runtime permission denied twice can no longer show its dialog. Tapping "Tap to allow" then opens App info, where it can still be turned on.
- If an app fails to open, a short "Could not open" message appears instead of nothing.

---

## 6. Phases

| Phase | Outcome | Status |
|---|---|---|
| 0. Setup | Android Studio project, Compose, theme, run on emulator | Done |
| 1. Launcher | Home intent, set as default, All Apps list with search, launch apps | Done |
| 2. Tiles | Tile grid, app and info tiles (Time, Date, Next alarm, Phone with missed calls), edit mode, save layout, themes and grayscale | Done |
| 2b. More tiles | Messages (unread SMS count), People (pinned contacts, tap to call), Calendar (next event), Battery (charge %). Each asks for its permission on first tap | Done |
| 3. Limits | Daily limit per app, usage tracking, foreground service, warning, Time's up overlay, Go home and Extend today, Time left tile. Later: Screen time and unread count tiles, tile size, tile text, app icons | Done |
| 4. Essentials and escape | Essentials list, setup screen, escape hatch and default-launcher check | Done |
| 5. Hardening | Reboot test, battery behaviour on my phone, edge cases | Done on the emulator. Battery behaviour on the Nothing Phone 4b still to check |

Each phase ends with a runnable app that I can test.

### 6.0 Installing on my phone (no developer mode)

- Build: `gradle :app:assembleRelease`. The APK is `app/build/outputs/apk/release/app-release.apk`, signed, not debuggable.
- The signing key is in `~/.tiles-signing` (a keystore and `signing.properties`), outside the project, so it is never committed. **Back it up.** An update only installs over the old one if it is signed with the same key; if the key is lost, the app has to be uninstalled first and its settings are lost.
- Install: copy the APK to the phone and open it, allowing "Install unknown apps" for the app used to open it (Files or Chrome). USB debugging is not needed.
- Then follow the setup screen. A debug build and this release build use different keys, so one cannot be installed over the other.

### 6.1 Checked on the emulator (Android 16)

Everything below was repeated on the signed release APK, on a clean install, including the reboot test.


- Setup opens on the first run, shows each step's state, and stays closed after Done, also after a restart.
- The battery exemption and notification dialogs open from setup and show Done afterwards.
- The Home app button opens the system picker with the stock launcher in it.
- Settings has an old limit that is used up, yet it opens with no Time's up, and its App limit screen says it is essential.
- After a reboot, the boot receiver starts the watcher, and a 1 minute limit on Play Store still ends in Time's up.
- After an app update, the receiver runs and starts the watcher only when a limit exists.
- The Phone tile, denied twice, opens App info on the next tap.
- All Apps lists every launchable app, Gmail included, so the Gmail unread tile shows its name.

### 6.2 To check on my phone

- Use a limited app for a day with the screen going on and off, and see that the watcher is still running in the evening (its notification is shown).
- Reboot the phone and see that a limit works before opening the home screen.
- If the watcher gets stopped, set App info, Battery to Unrestricted and try again.
- Unread tiles with real Gmail, Outlook or Teams notifications.

---

## 7. Open questions

None for now. Device is Nothing Phone 4b on Android 16. Extension default is 10 minutes.

---

## 8. Approved extra tiles

Ideas taken from Windows Phone, kept only if they stay calm and static. All approved by me on 2026-12-05. Each one that needs a permission asks for it on first tap, never at launch.

| Tile | Shows | Notes | Phase |
|---|---|---|---|
| Messages | Unread count from the messaging app's notifications | Needs notification access, not `READ_SMS`. Changed after Phase 2b: the SMS store kept old unread rows after the messaging app marked them read. No message text | 2b |
| People | One tile per pinned contact, tap to open the dialer with the number filled in | No permission. Contacts come from the system picker, which grants access to the picked contact only | 2b |
| Calendar | Next event and its time | Needs `READ_CALENDAR` | 2b |
| Battery | Charge percentage | No permission needed | 2b |
| Time left | Time left today for a limited app | Fits the core feature | 3 |
| Screen time | Total time on the phone today, all apps | Added after Phase 3. Uses the usage access that limits already need. Tap opens Digital Wellbeing (its main settings screen, then its launcher icon, else a short message). Sums foreground time from midnight, including the launcher | 3 |
| Screen lock | Padlock tile that locks the phone on tap | Added after Phase 5. Uses the accessibility service so fingerprint keeps working | 5 |
| Unread count | Unread items for one app: Gmail, Outlook, Teams or any app that posts notifications. Wide tile shows the app name and the count | Added after Phase 3. Needs notification access. Counts notifications, so it is approximate. Tap opens the app | 3 |

Left out on purpose: flip or rotating live tiles, photo rotators, news feeds. They conflict with the static design.
