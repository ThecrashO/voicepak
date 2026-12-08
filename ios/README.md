# VoicePak · iOS

iPhone Custom Keyboard Extension (hold-to-talk Myanmar / English → Gemini).

## Status

Source scaffold only. Building a signed `.ipa` needs:

1. Apple Developer account
2. Mac with Xcode 16+
3. App Group + Full Access for the keyboard mic
4. TestFlight or AltStore for phone install (App Store optional later)

## Open in Xcode

1. Create a new iOS App + Keyboard Extension target named **VoicePak** / **VoicePakKeyboard**
2. Replace generated sources with files under `VoicePakApp/` and `VoicePakKeyboard/`
3. Enable **RequestsOpenAccess**, Microphone usage string, and shared App Group `group.com.thecrasho.voicepak`
4. Set the Gemini API key in the host app Settings screen

## Why not APK-style sideload

iOS keyboards are App Extensions. Without a developer certificate they will not install on a normal iPhone.
