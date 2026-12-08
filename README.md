# RecallRemind — Next-Day & Next-Week Android App (Vivo Ready)

A native Kotlin + Jetpack Compose Android app built so you never forget a **study topic** or **work task** the next day or next week.

## Key Features
- **Next-Day (+1d) & Next-Week (+7d) Auto-Schedule:** Default preset reminds you tomorrow and again 7 days later (plus `+1d`, `+7d`, `1·3·7·30d`, and custom date/time).
- **Study Topic vs. Work Task Modes:**
  - *Topic*: **Got It (+7d)** advances to next week, **Forgot (+1d)** resets for tomorrow, **Mastered** completes.
  - *Work*: **Mark Done**, **Snooze 1h**, or **Tomorrow**.
- **Daily Morning Briefing:** Exact-alarm morning digest at your chosen time (default 8:00 AM) listing all due topics and work.
- **Persistent Notification:** Keeps an ongoing silent pinned notification of due items with quick **Done** / **Snooze 1h** actions until cleared.
- **Vivo Reliability Guard:** In-app setup checklist for Notifications, Exact Alarms (`AlarmManager`), Unrestricted Battery, and Vivo Funtouch OS / OriginOS Autostart & High Background Power settings.

## Building the `.apk`

### Option 1: Build via Android Studio / Local SDK
1. Open this folder (`recall-remind-android`) in **Android Studio**.
2. Let Gradle sync, then choose **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
3. Copy `app/build/outputs/apk/debug/app-debug.apk` to your Vivo phone and tap to install.

### Option 2: Zero-Install Cloud Build (GitHub Actions)
1. Push this folder to a GitHub repository.
2. Open the **Actions** tab and run **Build Debug APK** (or let it run on push).
3. Download **RecallRemind-debug-apk** (`app-debug.apk`) and install it on your Vivo phone.

### Option 3: Build Locally via Command Line (needs JDK 17 + Android SDK)
```powershell
gradle assembleDebug
```
