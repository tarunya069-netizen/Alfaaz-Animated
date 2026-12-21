# suuui67Music

A native Android music-player starter with a dark, violet Liquid Glass-inspired interface.

## Included
- Kotlin + Jetpack Compose UI
- Local audio selection using Android's document picker
- Media3 playback foundation
- GitHub Actions workflow to build and upload a debug APK artifact

## Build
Open this project in Android Studio or run:

`gradle assembleDebug`

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Status and limitations
This is an early source build. Playback and background-service integration still require testing on a physical Android device. Streaming catalogue search, synced lyrics, playlists, equalizer, favourites, and AI recommendations are not implemented yet.

## Security
Never put API keys in this repository or in the Android app. AI requests must go through a protected server endpoint.
