# Bocus Gate

Strict Android productivity app that locks distracting social media apps until you complete your daily study goal using your selected study apps (PDF readers, note apps, etc.).

## Built For
- **OnePlus Nord CE5 (Android 16 / OxygenOS 16)** — compatible with Android 8.0+ (API 26–36)
- **Strict Rules:** No skip, no bypass, and no turning off lock or lowering goal until today's study target is complete.

## Build APK Online (No Laptop Install Needed)
1. Upload this repository to GitHub (including `.github/workflows/build-apk.yml`).
2. Open the **Actions** tab on GitHub.
3. Click **Build Bocus Gate APK** (runs automatically on push, or click **Run workflow**).
4. Once finished, download **BocusGate-debug-apk** from the Artifacts section, unzip it, and install `app-debug.apk` on your phone.

## First-Time Phone Setup (OnePlus Nord CE5)
1. Install `app-debug.apk` (allow "Install unknown apps" if prompted).
2. Open **Bocus Gate** → **Settings** tab and grant:
   - **Usage Access**
   - **Display Over Other Apps**
   - **Notifications**
   - **Unrestricted Battery**
3. Select one or more apps in **Study** tab (e.g., your PDF reader).
4. Select one or more apps in **Blocked** tab (e.g., YouTube, Facebook, Instagram).
5. Set your daily goal (e.g., `2h` or `4h`) and turn on **Strict Lock Mode**.
6. On OnePlus / OxygenOS 16: lock **Bocus Gate** in Recents and enable **Allow background activity** + **Auto-launch** in App Info.
