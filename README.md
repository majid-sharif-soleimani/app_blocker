# App Blocker

An Android application (`com.majid.appblocker`) that permanently blocks selected apps from being installed or opened, restarts automatically on reboot, and locks itself against uninstallation once switched to **Armed Mode**.

## Features

- **Append-Only Block List**: Add apps permanently; once added, an app cannot be removed from the list.
- **Built-in Selectable Presets**:
  - LinkedIn (`com.linkedin.android`)
  - Facebook (`com.facebook.katana`, `com.facebook.lite`)
  - Instagram (`com.instagram.android`, `com.instagram.lite`)
  - TikTok (`com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`)
- **Add Any App**: Pick from installed apps on the device or add manually by app name / package name (to block installing apps before they are even on the phone).
- **Two Operational Modes**:
  - **Preparation Mode**: Configure permissions and block list; App Blocker can still be uninstalled.
  - **Armed Mode (Irreversible)**: Strictly one-way lock. Prevents uninstalling or disabling App Blocker.
- **Hybrid Enforcement**:
  - Works out of the box using **Accessibility Service + Device Administrator + Full-Screen Blocking Overlay**.
  - Automatically upgrades to **OS-level uninstall lock & app suspension** (`DevicePolicyManager`) when provisioned as Device Owner via ADB.
- **Reboot Persistence**: Automatically restarts protection on `BOOT_COMPLETED` and `LOCKED_BOOT_COMPLETED` (Direct Boot aware).
- **Anti-Kill & Auto-Restart**: Intercepts Force Stop / Kill attempts in Armed Mode (`DISALLOW_APPS_CONTROL` in Device Owner mode + Accessibility tamper rules), and automatically restarts via `AlarmManager` + persistent `JobScheduler` watchdog if the process or task is killed.
- **Clear Data / Clear Cache Protection**: Uses `android:manageSpaceActivity` to block clearing app storage/data in Settings, plus `DISALLOW_APPS_CONTROL` (Device Owner) and Accessibility interception of Storage & Cache screens in Armed Mode.

## Optional Device Owner Setup (Maximum OS-Level Protection)

For OS-level uninstall locking and system app suspension (even in Safe Mode), run once from a computer via ADB:

```bash
adb shell dpm set-device-owner com.majid.appblocker/com.majid.appblocker.enforcement.AppBlockerDeviceAdminReceiver
```

## Building with GitHub Actions

Every push to `main` runs unit tests and builds an installable debug APK via `.github/workflows/android-build.yml`. Download the APK from the **Actions -> Artifacts -> `app-blocker-debug-apk`** tab.
