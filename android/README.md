# Crash Flow · Android

မြန်မာ voice-to-text keyboard (Gemini API key) — **Play Store မလို**၊ APK sideload။

Desktop Crash Flow လိုပဲ: ခလုတ် **ဖိထား → ပြော → လွှတ်** → စာဝင်။

## Desktop မရှိရင် (အကြံပြု)

1. Phone မှာ တိုက်ရိုက် Download:
   - https://github.com/ThecrashO/crash-flow/releases/latest/download/CrashFlow-android.apk
   - သို့မဟုတ် https://crashflow.thecrasho.com/ က **Android APK Download**
2. Phone မှာ **Install unknown apps** ခွင့်ပြု → APK ထည့်
3. App ဖွင့် → **Gemini API key** ထည့် → သိမ်း
4. **Keyboard ဖွင့်မယ်** → Crash Flow Voice ON
5. **Keyboard ရွေးမယ်** → Crash Flow Voice
6. **Mic ခွင့်ပြုမယ်**
7. မည်သည့် app မဆို စာရိုက်ကွက် နှိပ် →
   - အောက်ခြေ **EN ↔ မြန်မာ** နဲ့ typing keyboard ပြောင်း
   - မြန်မာ Unicode စာရိုက် / English QWERTY · **⏎ Enter** = နောက်ကြောင်း
   - **မြန်မာ** ခလုတ် ဖိထားပြီး ပြော → မြန်မာစာ
   - **EN** ခလုတ် ဖိထားပြီး မြန်မာပြော → English
   - **⚙** = Settings (API key)

## Desktop / Android Studio ရှိရင်

1. Android Studio မှာ `android/` ဖိုလ်ဒါကို Open
2. Phone/emulator မှာ Run ▶ (သို့ `./gradlew :app:assembleDebug`)
3. အပေါ်က အဆင့် 3–7 လုပ်ပါ

## API

- Primary: `gemini-3.5-transcribe` (Interactions API) — desktop နဲ့ တူ
- Fallback: `generateContent` + Burmese prompt
- Optional: AI စာပြင် / EN translate (`gemini-3.8-flash`)

Key ကို device SharedPreferences ထဲသာ သိမ်းသည်။ Transcript server မှာ မသိမ်းပါ (Gemini သို့သာ ပို့)။

## APK sideload (local build)

```bash
cd android
./gradlew :app:assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Phone မှာ **Install unknown apps** ခွင့်ပြုပြီး APK ထည့်ပါ။ Desktop မရှိရင် အပေါ်က GitHub Actions artifact သုံးပါ။

## သိထားရန်

- Internet လိုပါတယ်
- Myanmar မှာ Gemini key ယူဖို့ VPN လိုနိုင် (desktop Crash Flow README နဲ့ တူ)
- Live streaming transcription ကို နောက်အဆင့် ထည့်မယ် — ယခုက hold-to-talk batch WAV
