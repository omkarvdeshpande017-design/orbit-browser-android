# Orbit for Android

A touch browser for Android 9 and later using Android System WebView. Run the navigation tests and build the unsigned app with JDK 17, Android SDK Platform 36, Build Tools 36.0.0 and Bash. Set ANDROID_HOME to your SDK directory and run the build script.

    bash build.sh

The app requires a signature to install. The CI workflow uses a disposable key for its emulator. Keep your own release keys outside the project.
