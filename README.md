# SpyDetector
Scans every app for spy-like permission + internet combinations, graded LOW, MEDIUM, HIGH

---

A permission alone is innocent. A permission plus a road out is the story.
Spy Detector audits every app on the phone, grades the spy risk of the
*combination*, and shows its work — written in **plain Java**, built
**without Gradle**, small enough to read all of it (thirteen Java files,
about 2,700 lines).

It was built from one question: can you detect an app running like a spy —
collecting data, then sending it to the outside world? This is the answer
that fits in a phone: not a guess about intentions, but an audit of
capabilities. What an app *can* do is written in its manifest, in the open.

## How the grading works

- **LOW** — no INTERNET permission. Whatever it collects stays on the phone.
- **MEDIUM** — INTERNET plus one or two sensitive capabilities.
- **HIGH** — INTERNET plus three or more: it can see, hear, locate — and send.

The grade counts **capabilities, not permission strings** (v2.1): fine and
coarse location are one capability at two precisions, so they count once.
An earlier version counted them twice and pushed honest apps over the
HIGH line; the builder's own travel app caught the fault, and the model
was corrected. That correction is part of the study.

## What it does

- **The scan** — every installed app listed with its risk badge, and the
  data it has sent and received.
- **Detail screen** — the full permission list behind any badge, with a
  CLOSE button.
- **App activity** and **24-hour data history** (mobile + WiFi), read under
  the Usage access grant you give in Settings.
- **Device admins list** — which apps hold the phone's deepest powers
  (lock, wipe, password rules), where a spy would want to live.
- **Notification log** — titles only, never bodies — under the notification
  listener grant.
- **Overlay Catcher** — flags background apps drawing windows over others,
  the classic spy posture, through an accessibility service you enable.
- **Spy Detector itself holds no INTERNET permission.** The watcher has
  no road out; that is deliberate, and you can verify it in the manifest.

## The honest limits — read this before trusting it

- It sees **how much** data an app moves and **which** permissions it
  holds — not **what** the data is or **where** it goes. No tool on a
  stock phone can see that; one that claims to is guessing.
- A HIGH grade is a statement about capability, not a conviction. Plenty
  of honest apps hold powerful combinations; the badge tells you where
  to look, not what to conclude.
- On some phones the per-app traffic figures read unavailable (the
  system's TrafficStats answers −1); the app shows that plainly rather
  than inventing numbers.
- The activity, history, notification and overlay doors each open only
  under a grant **you** give in Settings. Without the grant, the door
  stays shut and says so.

## How it works, block by block

| # | File | Job |
|---|------|-----|
| 1 | `SpyScan.java` | the grading engine: permissions read, capabilities counted, badge decided |
| 2 | `SpyDetectorActivity.java` | the face: the scan list, badges, data columns |
| 3 | `AppDetailActivity.java` | one app in full: every permission, the CLOSE button |
| 4 | `ActivityActivity.java` | app activity under the usage grant |
| 5 | `DataHistoryActivity.java` | 24-hour per-app data history, mobile + WiFi |
| 6 | `DeviceAdminsActivity.java` | the device-admin list |
| 7 | `SpyNotificationService.java` | the notification listener (titles only) |
| 8 | `NotificationLogActivity.java` | the notification log's screen |
| 9 | `SpyOverlayService.java` | the overlay catcher (accessibility service) |
| 10 | `OverlayLogActivity.java` | the overlay log's screen |
| 11 | `UsageGate.java` | the usage-access gate: granted or shut, stated plainly |
| 12 | `SpyLog.java` | the session log |
| 13 | `LogViewActivity.java` | the log's viewer screen |

## Build it

You need JDK 17+ and the Android SDK (platform android-34, build-tools).
No Gradle, no Android Studio.

```bash
bash build.sh
```

The APK lands in `build/SpyDetector.apk`, signed with your debug key —
fine for study and testing. In Termux the same script works if you point
`ANDROID_HOME` (or the individual tool variables) at your SDK.

For a **release** signed with your own key:

```bash
KEYSTORE_FILE=my.keystore KEYSTORE_PASS=... KEY_ALIAS=... KEY_PASS=... \
  bash build.sh
```

The version lives in `AndroidManifest.xml` (`versionCode` / `versionName`).
Android grades updates by `versionCode`: same package, same key, higher
code — or the update will not install over the old one.

### GitHub Actions (optional)

- **Build APK** runs on every push and offers the APK as an artifact.
- **Release APK** runs when you push a tag like `v2.1` and publishes a
  release whose asset carries its tag: `SpyDetector-v2.1.apk`.
- Add a `KEYSTORE_B64` secret (base64 of your keystore) plus `KEYSTORE_PASS`,
  `KEY_ALIAS`, `KEY_PASS` and releases sign with your key. Without them,
  a temporary debug key is used — fine for study, but it cannot update an
  earlier install.

## Study it

Read in this order: the manifest first (three permissions and two bound
services — that is the watcher's whole promise, including the INTERNET
permission it does *not* hold), then `SpyScan`, then the doors. Then try,
one at a time:

1. Follow one grade end to end: pick an app you know, find its permissions
   in `SpyScan`, and watch the capability count become its badge.
2. Find where location counts once — and work out which real apps the old
   double-count would have pushed to HIGH.
3. Find what `QUERY_ALL_PACKAGES` changed: why the first version scanned
   zero apps on Android 11+, and what this permission admits.
4. Read the Overlay Catcher: which accessibility events it listens to,
   and why drawing-over is the posture it hunts.
5. Open the detail screen of a HIGH app and find the exact CLOSE call —
   and the permission that allows it.

Every statement must be understood. That is the exercise.

## License

GNU GPL v2 — see `LICENSE`.

Developed by Bain Amigo. Built on a phone, with Termux and the Android
SDK command-line tools — no desktop, no IDE.
