<p align="center">
  <img src="res/drawable-nodpi/icon_preview_red.png" width="112" alt="Strivo" />
</p>

<h1 align="center">Strivo</h1>

<p align="center">
  A privacy-first, <strong>100% offline Android step counter</strong> &amp; daily walking tracker built in pure native Java.<br />
  No internet permission. No location access. No accounts. No ads.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-v1.0.2-E30512?style=flat-square" alt="Version v1.0.2" />
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-22C55E?style=flat-square" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Refresh%20Rate-120Hz%20Ready-007BFF?style=flat-square" alt="120Hz Ready" />
  <img src="https://img.shields.io/badge/Languages-16%20%2B%20System-8B5CF6?style=flat-square" alt="16 Languages" />
  <img src="https://img.shields.io/badge/Fonts-18%20Offline-F2821E?style=flat-square" alt="18 Offline Fonts" />
  <img src="https://img.shields.io/badge/Privacy-Zero%20Internet-111111?style=flat-square" alt="Zero Internet" />
  <a href="https://buymeachai.ezee.li/rachitsharma029" target="_blank" rel="noopener noreferrer"><img src="https://img.shields.io/badge/Support-Buy%20Me%20A%20Chai-FFDD00?style=flat-square" alt="Buy Me A Chai" /></a>
</p>

---

## Download

Grab **`Strivo-v1.0.2.apk`** (and `SHA256SUMS.txt`) directly from the **Assets** section on the [GitHub Releases](../../releases/latest) page *(always points to the newest release)*.

- **Signed APK:** `Strivo-v1.0.2.apk` (`v1.0.2` · `com.strivo.stepcounter` · `versionCode: 2` · Android 7.0 to Android 16+)
- **Moving from old `com.stride.stepcounter` build:** Because Strivo now uses its own package ID (`com.strivo.stepcounter`), it installs as a separate app. Export a JSON backup from **Settings → Backup & Restore → Export JSON** in the old app first, then import it into Strivo and uninstall the old app.
- **Offline by design:** All data stays locally on your device in `strivo.db`.

---

## Screenshots

<p align="center">
  <img src="screenshots/01-classic-fill.png" width="150" alt="Classic Fill" />
  <img src="screenshots/02-ring-dashboard.png" width="150" alt="Ring Dashboard" />
  <img src="screenshots/03-minimal-ring.png" width="150" alt="Minimal Ring" />
  <img src="screenshots/04-stats-calendar.png" width="150" alt="Stats &amp; Calendar" />
  <img src="screenshots/05-settings.png" width="150" alt="Settings &amp; Profile" />
</p>

<p align="center">
  <sub>Classic Fill &nbsp;·&nbsp; Ring Dashboard &nbsp;·&nbsp; Minimal Ring &nbsp;·&nbsp; Stats &amp; Calendar &nbsp;·&nbsp; Settings</sub>
</p>

---

## Features

### Home Screen & Visual Design
- **3 Home Screen Styles:** `Classic Fill` (default full-screen accent fill), `Ring Dashboard` (fixed non-scrolling glowing arc ring + metrics + 7-day mini chart), and `Minimal Ring`.
- **3 Clean Themes:** `AMOLED Dark` (default true `#000000` with zero white launch flash and zero system bar scrims), `Light`, and `System` (updates live when your phone toggles dark/light mode).
- **Custom Accent Color:** Default **Red (`#E30512`)** plus 4 quick swatches (`Lime`, `Blue`, `Green`, `Orange`) and a **Custom Hex Color** input that updates the entire app, icons, progress fills, widgets, and notifications.
- **12 Borderless HD App Icons + Hex Matcher:** Switch between `Red` (default), `Rose`, `Orange`, `Gold`, `Lime`, `Green`, `Teal`, `Blue`, `Indigo`, `Purple`, `Pink`, and `Black` launcher icons inside **Settings → Appearance**. Enter any custom hex code (or tap **MATCH ACCENT HEX**) to preview it live and auto-select the closest matching HD icon.
- **120Hz High Refresh Rate & Smooth Swipe Transitions:** Automatically selects the highest supported display refresh rate (90Hz / 120Hz / 144Hz) with directional push/pop parallax page transitions, bottom pill scale-pop, tactile press-scale feedback, and animated AMOLED dialogs.
- **Floating Capsule Pill Navigation:** Quick switching between `Today`, `Stats`, and `Settings` — plus accidental long-press Quick Actions disabled on the Today screen.
- **AMOLED Rounded Popups:** Clean `26dp` rounded dialogs matching your active theme with zero sharp system corners, including warning confirmation dialogs displaying your exact step count before any reset.

### 18 Bundled Offline Fonts
Works completely offline with static TTF fonts included right inside the APK:

| | | |
| :--- | :--- | :--- |
| **iOS Bold** *(Inter — default)* | **Google Sans** | **Poppins** |
| **Kanit** | **Fira Sans** | **Prompt** |
| **Titillium Web** | **Bai Jamjuree** | **Rajdhani** |
| **Chakra Petch** | **Audiowide** | **Russo One** |
| **Righteous** | **Ubuntu** | **Barlow Condensed** |
| **Bebas Neue** | **IBM Plex Mono** | **IBM Plex Serif** |

### 16 Supported Languages (+ System Default)
Full-UI offline translations across every screen, dialog, and label via a scrollable picker (with proper alignment for Arabic/Urdu). Switch anytime under **Settings → Appearance → Language**:

| | | | |
| :--- | :--- | :--- | :--- |
| **System Default** | **English** | **हिन्दी (Hindi)** | **Español (Spanish)** |
| **Français (French)** | **Deutsch (German)** | **Português (Portuguese)** | **العربية (Arabic)** |
| **Русский (Russian)** | **中文 (Chinese)** | **বাংলা (Bengali)** | **اردو (Urdu)** |
| **Bahasa Indonesia** | **日本語 (Japanese)** | **한국어 (Korean)** | **Türkçe (Turkish)** |
| **Italiano (Italian)** | | | |

### Personal Profile
- **View Mode & Draft Edit Mode:** Clean profile showcase card with a dedicated **`Edit Profile`** button. Changes stay in draft mode with live preview and only apply when you tap **`SAVE PROFILE`** (`CANCEL` / Back safely discards unsaved changes).
- **Clear Selection & Easy Remove Controls:** Instant highlight feedback on Verified Tick badges, Banner Presets, and Gender buttons, plus always-accessible **`REMOVE DP`** / **`REMOVE BANNER`** buttons and one-tap **`✕`** clear buttons inside text fields.
- **Custom Avatar (DP) & Banner:** Pick any photo from your gallery (stored locally inside app storage — zero storage permissions required) or choose from **5 gradient banner presets**.
- **Verified Tick Badges:** Display a crisp scalloped **Blue**, **Silver**, or **Gold** verified tick next to your name (or `None`).
- **Details & Live Snapshot:** Name, `@username`, bio, city/country, age, weight (`kg`/`lb`), height (`cm`), gender, auto-calculated **BMI**, and live stats (`Today`, `Streak`, `Best Day`, `Lifetime`).

### Stats, Streaks & 1-Year History
- **Recent History (7 Days):** Strictly shows the last 7 days, each inside its own rounded card box.
- **Interactive 1-Year Calendar & Heatmap:** Browse the past **12 months** (`MONTH`) or view the full **53-week heatmap** (`1 YEAR`). Tap any day to inspect steps, distance, calories, active time, walk/run split, and goal status.
- **Charts & Strict Hourly Distribution:** 7-day thick rounded bar chart, isolated 4-period hourly chart (`Night 12a–6a / Morning 6a–12p / Afternoon 12p–6p / Evening 6p–12a`) with zero-dot suppression, Walk vs Run breakdown, and Personal Records.
- **Flexible Streak Rules:** Count streaks strictly at **100%** of your daily goal or enable **Flexible Goals** (`30%–100%` threshold) with a live Streak Status panel.

### 5 Native Home-Screen Widgets
Crisp, high-DPI native Canvas widgets that match your active theme, font, and accent color with auto-scaling numbers to prevent text overlap:

| Widget | Size | Description |
| :--- | :--- | :--- |
| **Strivo** | `2×2` | Accent progress fill with steps, goal, remaining, distance & calories |
| **Strivo Stats** | `4×2` | Wide dashboard with hero count, goal/remaining & 3 icon metrics |
| **Strivo Ring** | `2×2` | Glowing circular progress arc with percentage & distance |
| **Strivo Pill** | `4×1` | Compact horizontal bar with shoe badge, steps & progress bar |
| **Strivo Streak** | `4×2` | Current streak flame, today's total & 7-day rounded bar chart |

### Notifications, Cross-OS Live Alerts & Vibration
- **Dedicated Notifications Screen:** Ongoing silent step counter and Goal Complete alert, plus a shortcut straight to phone OS Notification Settings.
- **Cross-OS Live Alerts / Dynamic Island Ready:** Pure native ongoing notification configured with `POST_PROMOTED_NOTIFICATIONS`, shoe icon on the left, live step count on the right, and your selected accent color:
  - **ColorOS / OxygenOS / Realme UI:** Verified native **Live Alerts** pill support.
  - **Android 16 (Pixel / AOSP):** Native `Notification.ProgressStyle` + `setShortCriticalText` Live Updates.
  - **Samsung One UI 7 / 8:** Includes `com.samsung.android.support.ongoing_activity` manifest metadata & Now Bar extras.
  - **vivo OriginOS / Xiaomi HyperOS / Honor MagicOS:** Supported on Android 16+ Live Updates builds *(older vendor OS versions restrict islands to OEM-allowlisted apps)*.
- **Dedicated Vibration & Haptics Screen:** Choose `Off`, `Light`, `Medium`, or `Strong` tap feedback, toggle **Goal Complete double-pulse vibration**, and test both directly in settings.

### Step Accuracy, Health Connect & Backup
- **Hardware Sensor Priority:** Uses `TYPE_STEP_COUNTER` with a shared `db` lock, same-day baseline tracking (`last_hw_counter_date`), reboot cleanup, single `Calendar` midnight snapshots, and realistic walking-rate spike rejection (`4.2 steps/s`, max `1,500` per batch) to prevent cross-day leaks and morning step spikes.
- **Accelerometer Fallback:** Gravity-removed dynamic acceleration detector with valley hysteresis, `300–1400ms` cadence gate, and 3-step confirmation buffer.
- **Vehicle Filter & Calibration:** Adjustable vehicle filtering (`Off / Low / Medium / High`) and step calibration (`-15%` to `+15%`).
- **Health Connect:** Optional read/write sync for steps and active calories on Android 14+ / Health Connect devices.
- **Backup & Restore:** Export/import full history as **JSON** or **CSV**, plus optional daily SAF auto-backup.

### Organized Settings & About
- Clean drill-down **Settings Hub** that **remembers your exact scroll position** with **fixed vibrant category icons** distinct from your accent color.
- Separate pages for `Profile`, `Appearance & Themes` (Accent Color, Home Style, App Theme, 12 App Icons + Hex Matcher, Font Style, Language), `Daily Goal & Streak`, `Units & Display`, `Vibration & Haptics`, `Notifications`, `Motion & Battery`, `Health Connect`, `Backup & Restore`, `Widgets & Tools`, and `About & Share`.
- **About & Share:** Includes **`Check for updates`** (opens GitHub Releases externally), **`What's new`** changelog viewer, developer **Instagram** (`@rachitsharma029`), **`Buy Me A Chai`** support card, and direct sharing to Instagram, Facebook, X, and Telegram.

---

## Privacy & Permissions

Strivo is strictly **local-only**. It does **not** request:
- `INTERNET` (zero network access)
- Location / GPS permissions
- Contacts, Microphone, Camera, or Storage permissions

Permissions used:
- `ACTIVITY_RECOGNITION` — hardware step counting
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_HEALTH` — reliable background tracking
- `RECEIVE_BOOT_COMPLETED` — auto-resume tracking after reboot
- `POST_NOTIFICATIONS` & `POST_PROMOTED_NOTIFICATIONS` — ongoing step notification, Live Alerts & goal alert
- `VIBRATE` — configurable Light / Medium / Strong haptic feedback
- Health Connect (`READ_STEPS`, `WRITE_STEPS`, `WRITE_ACTIVE_CALORIES_BURNED`) — optional, user-enabled only

---

## Build from Source

Pure Android Java project with **zero Gradle / zero third-party SDK dependencies**. Requires Android SDK Build-Tools `35.0.0`, compile Platform `android-36`, and JDK 11+ *(optional `zopfli` enables lossless extra deflate packing for bundled TTF fonts)*.

```bash
./build.sh
```

> **Note:** Release signing keystores (`*.keystore`, `*.jks`) and compiled binaries (`*.apk`, `build/`) are excluded via `.gitignore` for security. When building locally without a keystore, `build.sh` generates a local signing key automatically.

---

## Support

If **Strivo** helps you stay active every day, consider supporting its free, ad-free, offline development:

<p align="left">
  <a href="https://buymeachai.ezee.li/rachitsharma029" target="_blank" rel="noopener noreferrer"><img src="screenshots/buymeachai-hd.png" width="220" alt="Buy Me A Chai" /></a>
</p>

---

## Developer

Made by **[@RachitSharma029](https://github.com/rachitsharma029)** · **Instagram:** [@rachitsharma029](https://www.instagram.com/rachitsharma029)  
Share Strivo directly from **Settings → About & Share** to Instagram, Facebook, X, Telegram, and more.
