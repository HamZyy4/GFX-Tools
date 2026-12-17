# GFX Tools

Android-native companion app for device monitoring, local graphics recommendation presets, and launching installed apps.

## Features
- Graphics recommendation profiles: Smooth, Balanced, HD, Ultra.
- Target FPS selector (recommendation only).
- RAM, storage, battery level and battery temperature overview.
- Launcher app list with tap-to-launch.
- Dark mobile-first interface.
- No root, no overlay permission, no game-file modification, and no network permission.

## Important compatibility note
Android apps cannot universally force graphics quality, GPU settings, or FPS in third-party games. The graphics controls in this app are recommendations that users apply in each game's own settings. Device-specific behavior and game support vary.

## Build without a PC
1. Extract this project on Android.
2. Create a new empty GitHub repository.
3. In Termux, install Git: `pkg update && pkg install git`.
4. Move into this extracted project folder.
5. Run:
   ```sh
   git init
   git add .
   git commit -m "Initial release - GFX Tools"
   git branch -M main
   git remote add origin https://github.com/USERNAME/REPOSITORY.git
   git push -u origin main
   ```
6. Open the repository on GitHub → **Actions**. The Android Build workflow will run automatically.
7. Open the completed workflow → **Artifacts** → download `gfx-tools-android`. It contains a debug APK and a release AAB.

## Install APK
Download the APK artifact, extract it if GitHub downloads it as a ZIP, then install the `.apk`. Android may ask you to allow installation from your browser/file manager.

## Google Play publishing
The workflow's release AAB is currently unsigned. Google Play requires an upload key/signing configuration before publishing. Create and protect an upload keystore, then configure Gradle signing using GitHub Actions Secrets. Never commit keystore files or passwords. Also prepare a privacy policy, store listing, screenshots, app icon, content rating, and complete Play Console's current app-content/data-safety declarations. Test on physical devices before release.

## App identity
- Application ID: `com.forkt.gfx`
- Version: `1.0.0`
- Developer credit: `@sukitovone`

Change the application ID before first Play Store publication if you want a different permanent package name.
