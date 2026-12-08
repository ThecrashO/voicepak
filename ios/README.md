# VoicePak · iPhone

မြန်မာ / English **hold-to-talk** custom keyboard (Gemini API key) — Android VoicePak နဲ့ တူသော စီးဆင်းမှု။

## Phone မှာ သုံးနည်း (အကျဉ်း)

Android လို APK sideload **မရ**ပါ။ လိုအပ်သည်:

1. **Apple Developer** account (သို့မဟုတ် Xcode free team — ၇ ရက်)
2. **Mac + Xcode 16+** (သို့မဟုတ် CI က build ထုတ်ပြီး TestFlight)
3. App ထည့် → Keyboard ဖွင့် → **Allow Full Access**

### Xcode နဲ့ တိုက်ရိုက်ထည့် (အကြံပြု)

```bash
cd ios
brew install xcodegen   # တစ်ခါ
xcodegen generate
open VoicePak.xcodeproj
```

1. Xcode မှာ **Signing & Capabilities** → သင့် Team ရွေး
2. App Group `group.com.thecrasho.voicepak` ရှိကြောင်း စစ်
3. iPhone ချိတ် → **Run ▶** (VoicePak host app)
4. Phone: **Settings → General → Keyboard → Keyboards → Add New Keyboard → VoicePak**
5. VoicePak → **Allow Full Access = ON**
6. VoicePak app ဖွင့် → Gemini API key ထည့် → သိမ်း
7. Notes / Messenger စာရိုက်ကွက် → 🌐 → VoicePak  
   - **မြန်မာ · ဖိပြော** = မြန်မာစာ  
   - **EN · ဖိပြော** = မြန်မာပြော → English  
   - Space / ⌫ / ⏎ / 🌐 = အခြား keyboard

### TestFlight

Apple Developer ($99/yr) ရှိရင် Archive → Distribute → TestFlight။  
Cloud Agent က Mac မရှိလို့ **signed IPA ကို phone ဆီ တိုက်ရိုက် မပို့နိုင်**ပါ — source + `ios.yml` simulator build သာ CI မှာ စစ်သည်။

## Architecture

| Target | Role |
|---|---|
| `VoicePak` | Host app — API key, mic permission, setup |
| `VoicePakKeyboard` | `UIInputViewController` — record WAV → Gemini → insert text |
| `Shared/` | Prefs (App Group), WavRecorder 16 kHz, GeminiClient |

- Primary model: `gemini-3.5-transcribe` (Interactions API)
- Fallback: `gemini-3.8-flash` `generateContent`
- EN mode: Burmese → English rewrite

## Files

```
ios/
  project.yml
  Shared/
  VoicePak/VoicePakApp/
  VoicePak/VoicePakKeyboard/
  README.md
```
