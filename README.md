# SpyDetector
Scans every app for spy-like permission + internet combinations, graded LOW, MEDIUM, HIGH

![Spy Detector poster](docs/spy-detector-poster.png)

*Spy Detector, on the phone it audits.*

![Spy Detector running](docs/spy-detector.jpg)

*At work on the builder's own phone — 125 apps scanned, 25 HIGH, 26 MEDIUM. Note the "? sent / ? received" columns: where the system gives no numbers, the app shows "?" rather than inventing them. That honesty is Lesson 4 below.*

---

## A study app, not just a scanner

Spy Detector is a working tool — but it was also built to be *read*. It is
written in plain Java, built without Gradle, in thirteen files of about
2,700 lines, so a student can hold the whole of it and understand every
statement. If you are learning Android, this repository teaches five
lessons. They are worth more than the app.

### Lesson 1 — The manifest is a public promise

Everything an app *can* do is declared in its `AndroidManifest.xml` before
it ever runs: which permissions it holds, which services it binds, what it
is allowed to touch. Spy Detector invents nothing — it reads what every
app has already published about itself. **Before you study any app, read
its manifest. It is the contract; the code is only the delivery.**

### Lesson 2 — Risk lives in combinations, not in single permissions

A microphone alone is a voice recorder. A microphone plus INTERNET is a
room that can be listened to from anywhere on Earth. Neither permission is
"bad" — the *combination* is the capability, and the capability is the
risk. Spy Detector grades combinations:

| Grade | Meaning |
|-------|---------|
| **LOW** | No INTERNET permission — whatever it collects stays on the phone |
| **MEDIUM** | INTERNET + 1–2 sensitive capabilities |
| **HIGH** | INTERNET + 3 or more — it can see, hear, locate, *and send* |

A HIGH grade is a statement about capability, not a conviction. Plenty of
honest apps hold powerful combinations. The badge tells you *where to
look*, not *what to conclude* — grading evidence without overclaiming is
itself a skill this app is teaching.

### Lesson 3 — Count capabilities, not strings (the v2.1 correction)

Version 2.0 counted permission *strings*. Android grants location as two
strings — fine and coarse — which are really **one capability at two
precisions**. The double-count pushed honest apps over the HIGH line,
including the builder's own travel app, which holds location and a
microphone for its ask-a-question feature. The builder caught it in his
own scan, and v2.1 was rebuilt to count capabilities: location counts
once, however many strings declare it.

*The lesson: model the real world, not the spelling of the data. And when
your own tool misgrades your own work, believe the evidence and fix the
model — that correction is preserved in this repository on purpose.*

### Lesson 4 — A tool must state its limits, in the open

Spy Detector sees **how much** data an app moves and **which** permissions
it holds. It cannot see **what** the data is or **where** it goes — no tool
on a stock phone can, and one that claims to is guessing. Where the
system's traffic counters answer "unavailable," the app prints "?" rather
than a made-up number (look at the screenshot above). A measuring tool
that hides its blind spots is not a measuring tool.

### Lesson 5 — The watcher must watch itself

Spy Detector holds **no INTERNET permission**. The app that audits
everyone else's road out has no road out of its own — deliberate, and
verifiable by anyone in its manifest (Lesson 1, applied at home). Its two
bound services — a notification listener that records *titles only, never
bodies*, and an accessibility service that hunts apps drawing windows
over others — open only under grants the phone's owner gives in Settings.
Authority in this app is always granted, never taken.

## The doors, as a tour

- **SCAN NOW** — every installed app, its badge, its data sent/received.
- **Detail screen** — one app in full: every permission behind the badge,
  and a CLOSE button (find its call; find the permission that allows it).
- **APP ACTIVITY** and **DATA HISTORY** — when apps run and how much they
  move in 24 hours, under the Usage access grant.
- **DEVICE ADMINS** — the apps holding the phone's deepest powers: lock,
  wipe, password rules. Where a real spy would want to live.
- **NOTIFICATIONS** — the log of titles, under the listener grant.
- **OVERLAYS** — the Overlay Catcher's catch: background apps drawing
  over other apps, the classic spy posture.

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

## Exercises — do these in order

1. **Predict before you scan.** Pick three apps on your own phone. From
   what each one *does*, predict its grade. Then scan and grade your
   predictions. Where you were wrong, find the permission that surprised
   you — that surprise is the lesson working.
2. **Follow one grade end to end.** In `SpyScan.java`, trace how one app's
   permission list becomes a capability count, and the count becomes a
   badge. Every statement, understood.
3. **Break the model on purpose.** Write down a permission set that the
   v2.0 string-counter would grade HIGH but the v2.1 capability-counter
   grades MEDIUM. Then find, in the source, the exact place the two
   models part ways.
4. **Audit the auditor.** List Spy Detector's own permissions and bound
   services from its manifest, and state — in one sentence each — why
   each is necessary and what it cannot do.
5. **Find the blind spot.** Locate where the "?" in the data columns is
   produced, and what the system answered to cause it. Then state what an
   honest repair would need (a different system service, under which
   grant) — design it, even if you do not build it.

Every statement must be understood. That is the exercise.

## License

GNU GPL v2 — see `LICENSE`.

Developed by Bain Amigo. Built on a phone, with Termux and the Android
SDK command-line tools — no desktop, no IDE.
