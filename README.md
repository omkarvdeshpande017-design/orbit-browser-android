# Orbit for Android

[Download APK](https://github.com/omkarvdeshpande017-design/orbit-browser-android/releases/download/v1.0.0/Orbit-1.0.0-android.apk) · [Website](https://omkarvdeshpande017-design.github.io/orbit-browser-android/) · [SHA-256](https://github.com/omkarvdeshpande017-design/orbit-browser-android/releases/download/v1.0.0/SHA256SUMS.txt) · [Test runs](https://github.com/omkarvdeshpande017-design/orbit-browser-android/actions)

Orbit 1.0.0 is a small experimental browser built with Android System WebView. It offers tabs, bookmarks, history, find in page, editable shortcuts and three themes. Search with Google, DuckDuckGo or Bing.

<img src="docs/preview.png" alt="Orbit new tab page on Android" width="262">

## Install and use

Requires Android 9 or newer and an up-to-date Android System WebView. Download **Orbit-1.0.0-android.apk**, verify the SHA-256 in SHA256SUMS.txt and open the APK on your Android device. This is a direct APK distribution outside Google Play. Keep device security protections enabled.

Verify the download against [SHA256SUMS.txt](https://github.com/omkarvdeshpande017-design/orbit-browser-android/releases/download/v1.0.0/SHA256SUMS.txt). The expected SHA-256 for Orbit-1.0.0-android.apk is `503cc6cb3cc48bfa715a1db555b2ce1ce816b33745b9fa1a3981a263bcfffa76`.

Tap + for a tab and the counter to switch or close tabs. The star toggles a bookmark. Open the menu for History, Bookmarks, Find in page or Reopen closed tab. Long-press a shortcut to remove it, a link to open it in a new tab, or a saved entry to delete it. Tap Customize for the search engine, theme and cookie controls.

## Build from source

1. Install Git, Bash, zip, JDK 21 and Android SDK Command-line Tools on macOS or Linux. Set ANDROID_HOME to the SDK directory. The release uses plain Java and Android SDK tools.
2. Clone the public source and install the matching platform and build tools.

       git clone https://github.com/omkarvdeshpande017-design/orbit-browser-android.git
       cd orbit-browser-android
       "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-36" "build-tools;36.0.0" "platform-tools"
       bash build.sh

3. The script runs the address and search tests, compiles resources and Java, generates DEX code and aligns build/Orbit-unsigned.apk. Create your own test key outside this repository. Choose a new private file path, keep the password safe and reuse the same key for your future updates.

       keytool -genkeypair -alias orbit -keyalg RSA -keysize 3072 -validity 10000 -keystore ../my-orbit-test.p12
       "$ANDROID_HOME/build-tools/36.0.0/apksigner" sign --ks ../my-orbit-test.p12 --out build/Orbit-test.apk build/Orbit-unsigned.apk
       "$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose --print-certs build/Orbit-test.apk

4. Install on a disposable Android emulator with Android System WebView, internet access and an unlocked screen. A build signed with your key cannot update the official APK.

       "$ANDROID_HOME/platform-tools/adb" install build/Orbit-test.apk

5. For the same UI checks used in CI, use a fresh emulator profile. Put the SDK platform-tools directory on PATH, install Python 3, create the shots folder and run the test.

       export PATH="$ANDROID_HOME/platform-tools:$PATH"
       mkdir -p shots
       python3 tests/smoke.py

The GitHub Actions workflow builds from source using a temporary test key. The optional release check downloads the public signed APK, checks its hash and signature, installs it on Android 14 and tests the app. No private release key is required in CI.

## Where to change the browser

- Start in app/src/main/java/io/github/omkarvdeshpande017/orbit. MainActivity.java controls tabs, Android WebView, bookmarks, history, the search field and settings.
- Navigation.java parses addresses and search queries. Update tests/NavigationTest.java for changes to these rules.
- Sky.java draws Sunrise, Lagoon and Midnight. Edit its palette to create a different landscape.
- app/src/main/res contains the launcher and toolbar artwork. AndroidManifest.xml declares the app identity, versions and permission.
- After changes, run the build again, sign the updated APK with your own key and use adb install -r on your test device.

## Limits and privacy

Use this experimental build for public, non-sensitive HTTPS pages. It lacks automatic app updates and an independent security review. Keep Android System WebView updated. In-app downloads, site permissions and cleartext HTTP are disabled. Some sites may not work.

Orbit keeps up to 16 open tabs in memory. It stores up to 500 bookmarks, 300 recent pages, seven shortcuts and preferences locally. Full URLs are included. Search terms go to your selected provider. Sites may store cookies and web data. Clearing history leaves cookies and bookmarks in place. The separate cookie and web storage control closes all tabs. There is no account sync.
