# UKI AI

UKI AI is an Android browser and AI companion built from the NOVA V2 codebase.

## First version
- Native Android app: Kotlin, Jetpack Compose, Material 3, Android WebView.
- Yuki is the default assistant; her character profile is based on NOVA V2.
- Multi-tab browser, navigation, history and bookmarks.
- AI chat with provider API support inherited from NOVA V2.
- Encrypted API-key storage with Android Keystore.
- Customizable glass-style theme, accent, wallpaper and assistant profiles.
- GitHub Actions builds a debug APK.

## Build
Open this repository in Android Studio and run the app configuration, or use the Android APK workflow under Actions.

The first version uses the NOVA V2 Android application as its foundation. Offline local-model integration is planned for the next milestone; this version does not claim offline inference yet.

## Security
Never commit API keys. Add provider keys locally in the app settings.