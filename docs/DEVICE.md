# Device: Samsung Galaxy S20 FE

- Models: SM-G780F/G780G (4G, Exynos 990 or Snapdragon 865) or SM-G781B (5G, Snapdragon 865). All are arm64.
- Display: 6.5" 1080×2400 (20:9), up to 120 Hz, centre punch-hole camera.
- OS: shipped with Android 10. The last major update was Android 13 / One UI 5.x (API 33).
  **Confirm with adb in Phase 0** and record it below.
- WebView: Android System WebView / Chrome, updated through the Play Store. Record the version.

## Record from Phase 0
| Property | Command | Value |
|----------|---------|-------|
| Model | `adb shell getprop ro.product.model` | SM-G781B (Galaxy S20 FE 5G, Snapdragon 865, arm64-v8a); serial <serial> |
| Android version | `adb shell getprop ro.build.version.release` | 13 (One UI 5, build TP1A.220624.014.G781BXXSIHYJ4) |
| API level | `adb shell getprop ro.build.version.sdk` | 33 |
| WebView package/version | `adb shell dumpsys webviewupdate \| grep -i 'current webview'` | com.google.android.webview 157.0.8103.50 |
| Screen | `adb shell wm size; adb shell wm density` | 1080x2400, density 480 |

## One-time phone setup (owner does this, Claude walks them through it)
1. Settings → About phone → Software information → tap **Build number** 7 times → enter PIN.
2. Settings → **Developer options** → turn on **USB debugging**.
3. Connect with a USB data cable and tap **Allow** on the "Allow USB debugging?" prompt
   (tick "Always allow from this computer").
4. Optional, wireless: Developer options → **Wireless debugging** → Pair device with pairing code →
   `adb pair <ip>:<port>` then `adb connect <ip>:<port>`.
5. For 120 Hz: Settings → Display → **Motion smoothness → Adaptive**.

## Everyday workflow
```sh
adb devices                                   # phone must show as "device"
./gradlew installDebug                        # build + install
adb shell am start -n <appId>/.MainActivity   # launch
adb shell am start -S -n <appId>/.MainActivity --es slug chopping   # straight into a game (-S restarts the app;
                                              # GameActivity isn't exported, MainActivity forwards the slug)
adb exec-out screencap -p > /tmp/shot.png     # screenshot (then view it)
adb logcat -v brief GoofyWeb:V chromium:W AndroidRuntime:E '*:S'   # JS console + crashes
adb shell input tap 540 1200                  # simulate a tap (coords in px)
```
Inspect a running game's JS from the Mac without Chrome (used in Phase 2):
`adb forward tcp:9222 localabstract:webview_devtools_remote_$(adb shell pidof <appId>)`, then talk to the
DevTools protocol at `http://localhost:9222/json` (e.g. a small Node script using `Runtime.evaluate` to read
`localStorage` or `document.visibilityState`). That script is `scripts/cdp-eval.mjs` (Phase 4):
`node scripts/cdp-eval.mjs 'typeof planck'`. Check vibrations the app actually fired with
`adb shell dumpsys vibrator_manager | grep goofyfish`.

Camera permission and airplane mode from adb (Phase 5):
`adb shell pm revoke com.vikasdeswal.goofyfish android.permission.CAMERA` (+ `pm clear-permission-flags … user-set user-fixed`
so Android shows the dialog again), and `adb shell cmd connectivity airplane-mode enable|disable`.
The phone's keyboard is Samsung Keyboard (`com.samsung.android.honeyboard`); Gboard is not installed.

Remote-debug a game's JS: in desktop Chrome open `chrome://inspect/#devices` (debug builds call
`WebView.setWebContentsDebuggingEnabled(true)`).
