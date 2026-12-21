# suuui67Music

Android music player project maintained by Tarunya.

## Source and build

The Android application is built from the latest `main` branch of
[tarunya069-netizen/Echo-Music](https://github.com/tarunya069-netizen/Echo-Music),
which is the source repository selected for this project. The original source
repository is not modified by this build workflow.

The source already carries the `suuui67Music` application label and package
identity. Its upstream GPL-3.0 licence and copyright notices are retained.

## Build an APK

1. Open the **Actions** tab.
2. Select **Build suuui67Music APK**.
3. Tap **Run workflow** on branch `suuui67music-app`.
4. When the run completes, open it and download the
   `suuui67Music-universal-apk` artifact.

The workflow builds the universal FOSS release variant using Java 21 and the
Android SDK/NDK versions required by the source project.

**Note:** A successful build confirms compilation and packaging; it does not
replace testing the APK on a physical Android device.
