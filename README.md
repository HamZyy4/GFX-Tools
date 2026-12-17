# GFX Tools — ForktHubX

Native Android companion app for live device monitoring, per-game graphics recommendation profiles, a local CPU benchmark, thermal awareness, and game launching.

## Included features
- Live RAM, storage, battery, battery temperature, Android thermal status, CPU core count, display refresh rate, OpenGL ES version, and Vulkan feature detection.
- Per-game locally saved graphics profiles: quality, render-resolution recommendation, shadow recommendation, graphics API preference, and target FPS.
- FPS sampling for the GFX Tools UI itself. It does **not** read or measure FPS inside other games.
- Short CPU compute benchmark. Scores are device- and run-dependent and are not universal rankings.
- Thermal warning based on Android thermal status and battery temperature.
- RAM usage monitor and a shortcut to Android's app-management settings.
- Indonesia / English language selection and first-run onboarding.
- App-permission management shortcut and a custom ForktHubX app icon.
- About branding: FORKTHUBX · Developer @sukitovone.

## Important Android limitations
A regular, non-root Android app cannot force resolution, shadow quality, graphics API, or FPS in third-party games. These controls are stored as **per-game recommendations** for the user to apply in that game's own settings. Vulkan detection reports device feature support, not whether every game supports Vulkan.

Android manages memory itself. This app does not claim to kill background apps or magically free RAM. The RAM section reports system memory and opens Android settings so the user can manage apps safely.

The FPS analyzer measures this app's own rendered UI frame rate only. Android does not expose a universal API for reading another app's live game FPS.

Battery temperature is not CPU/GPU temperature. Thermal status uses Android's thermal service on API 29+; older versions show it as unavailable. Hardware may expose limited thermal information.

## Build with GitHub Actions from Android / Termux
1. Extract the project.
2. In Termux install Git: `pkg update && pkg install git`.
3. Enter the project folder and push it to your GitHub repository:

   ```sh
   git add .
   git commit -m "Update GFX Tools performance suite"
   git push
   ```

4. Open GitHub → Actions → Android Build. The workflow builds a debug APK and release AAB and uploads both as artifacts.
5. Download `gfx-tools-android` from the completed workflow. The AAB is unsigned; configure a protected upload keystore through GitHub Actions Secrets before Google Play publishing.

## App identity
- Application ID: `com.forkt.gfx`
- Version: `2.0.0`
- Brand: `FORKTHUBX`
- Developer: `@sukitovone`

Test on multiple physical devices before release. Benchmark results and thermal readings vary by hardware and Android vendor implementation.
