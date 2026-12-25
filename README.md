# UKI AI

UKI AI is a standalone Android browser and AI companion. Its first Android MVP is based on the user's NOVA V2 project, preserving the existing browser, Yuki assistant, settings and secure key-storage implementation while giving the app its own repository and application ID.

## Included in MVP 0.1.0
- Kotlin + Jetpack Compose + Material 3 Android application.
- Android WebView browser with multi-tab navigation, address/search, history and bookmarks.
- Yuki as the default assistant, using the character profile from NOVA V2.
- Persistent chat history and support for multiple custom assistant profiles.
- AI provider connections inherited from NOVA V2: Groq, DeepSeek and Google Gemini (editable model IDs).
- API keys encrypted locally using Android Keystore (AES-GCM).
- Appearance customization inherited from NOVA V2: dark/light mode, accent color, glass-like panels, panel opacity, corner radius, UI scale and wallpaper.
- GitHub Actions workflow for unit tests and a debug APK artifact.

## Build
Open the repository root in Android Studio. The GitHub Actions workflow also builds the debug APK on pushes to `main` and can be started manually from the Actions tab. The artifact is named `UKI AI-debug-apk`.

## Important MVP limitations
- **Offline/local model inference is not implemented in this first commit.** Local model support (for example, connecting to Ollama on a reachable local network or bundling an on-device runtime) is the next development milestone.
- The current chat/provider behavior is inherited from NOVA V2; verify provider model IDs against each provider's current catalog.
- This is a debug build for testing, not a Play Store-signed release.

## Security
Never commit API keys. Add keys locally through the app settings; they are encrypted on-device and are not stored in this repository.