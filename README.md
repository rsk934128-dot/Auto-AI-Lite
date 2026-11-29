<div align="center">

# ✨ Auto AI Lite

**হ্যান্ডস-ফ্রি ভয়েস, ফ্লোটিং অর্ভ ও স্ক্রিন-ভিশন এআই অ্যাসিস্ট্যান্ট (বাংলা ও ইংরেজি)**  
*Hands-Free Voice, Floating Overlay Orb & Real-Time Screen Analysis Assistant for Android*

![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-00E676?style=for-the-badge&logo=jetpackcompose&logoColor=black)
![Android](https://img.shields.io/badge/Android-API%2024%E2%80%9336-00E5FF?style=for-the-badge&logo=android&logoColor=black)
![Firebase](https://img.shields.io/badge/Firebase%20AI%20Logic-App%20Check-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)

<br/>

![Auto AI Lite Hero Banner](docs/images/hero_banner.jpg)

</div>

---

## 🌟 পরিচিতি (Overview)

**Auto AI Lite** হলো একটি আধুনিক অ্যান্ড্রয়েড এআই অ্যাসিস্ট্যান্ট অ্যাপ, যা যেকোনো অ্যাপ বা ব্রাউজারের উপর ভাসমান **Floating AI Orb** হিসেবে কাজ করে। এটি রিয়েল-টাইমে আপনার স্ক্রিন স্ক্যান করে ট্রেডিং ক্যান্ডেলস্টিক ও বায়ার-বনাম-সেলার শক্তি বিশ্লেষণ করতে পারে, বাংলা ও ইংরেজিতে ভয়েসে কথা বলতে পারে এবং **হাইব্রিড অনলাইন + অন-ডিভাইস ব্রেইন**-এর মাধ্যমে লাইভ মার্কেট রেট, আবহাওয়া ও সাধারণ জ্ঞানের উত্তর দেয়।

---

## 🚀 মূল ফিচারসমূহ (Key Features)

### ১. ভাসমান এআই অর্ভ ও স্ক্রিন স্ক্যানার (`MediaProjection` + Overlay)

![Floating Orb Screen & Chart Vision](docs/images/floating_orb_vision.jpg)

- **Floating AI Orb (`SYSTEM_ALERT_WINDOW`)**: যেকোনো অ্যাপ (যেমন Chrome, Trading Chart, বা মেসেজিং অ্যাপ) খোলা থাকা অবস্থায় স্ক্রিনের উপর ভাসমান **ON / OFF** অর্ভ ড্র্যাগ করে ব্যবহার করা যায়।
- **লাইভ স্ক্রিন ক্যাপচার (`MediaProjection`)**: ফোরগ্রাউন্ড সার্ভিসের (`FloatingAiService`) মাধ্যমে সরাসরি ডিভাইসের স্ক্রিন ফ্রেম ক্যাপচার করে অ্যানিমেটেড লেজার স্ক্যান (`AI SCANNING %`) চালায়।
- **ক্যান্ডেলস্টিক ও মোমেন্টাম বিশ্লেষণ**: চার্টের সবুজ ও লাল ক্যান্ডেল স্ক্যান করে **Trend Direction (`BULLISH` / `BEARISH` / `NEUTRAL`)**, **Buyer vs Seller Strength (%)**, সাপোর্ট/রেজিস্ট্যান্স জোন এবং ঝুঁকি-সতর্কতা (Risk Note) দেখায় ও ভয়েসে পড়ে শোনায়।
- **গ্যালারি ও ডেমো চার্ট স্ক্যানার**: জিরো-পারমিশন Android Photo Picker দিয়ে যেকোনো স্ক্রিনশট বা বিল্ট-ইন লাইভ ডেমো চার্ট (USD/BRL, EUR/USD, BTC/USD) পরীক্ষা করা যায়।

---

### ২. হাইব্রিড অনলাইন ব্রেইন ও ভয়েস অ্যাসিস্ট্যান্ট (Voice + Online Brain)

![Hybrid Voice & Online AI Brain](docs/images/voice_online_brain.jpg)

- **বাংলা ও ইংরেজি ভয়েস ইন্টারঅ্যাকশন**: `SpeechRecognizer` ও `AudioRecord`-এর মাধ্যমে লাইভ ওয়েভফর্মসহ ভয়েস-টু-টেক্সট ইনপুট নেয় এবং Android `TextToSpeech` দিয়ে স্বাভাবিক বাংলা ও ইংরেজি কণ্ঠে উত্তর শোনায়।
- **হাইব্রিড এআই ইঞ্জিন (`AutoAiRepository`)**:
  - **Cloud AI**: Firebase AI Logic (`gemini-3.8-flash` / `gemini-3.5-flash-lite`) ও App Check ইন্টিগ্রেশন।
  - **Free Online Brain (`OnlineBrainEngine`)**: বিলিং ছাড়াই সরাসরি অনলাইন তথ্য প্রদান করে—
    - 🌐 **Wikipedia (বাংলা ও ইংরেজি)** এবং **DuckDuckGo** থেকে যেকোনো সাধারণ জ্ঞান ও তথ্যের সংক্ষিপ্ত উত্তর।
    - 💱 **Open Exchange Rates** থেকে লাইভ ডলার/ইউরো/টাকা (`USD/BDT`, `USD/BRL`, `EUR/USD`) রেট।
    - ₿ **CoinGecko** থেকে লাইভ Bitcoin, Ethereum ও Solana প্রাইস।
    - ⛅ **Open-Meteo** থেকে যেকোনো শহরের লাইভ আবহাওয়া ও তাপমাত্রা।
  - **On-Device Vision & Assistant (`LocalChartVisionEngine` & `LocalAiAssistantEngine`)**: ইন্টারনেট না থাকলেও পিক্সেল-ভিত্তিক চার্ট বিশ্লেষণ, ক্যান্ডেলস্টিক গাইড, সময়/তারিখ ও তাৎক্ষণিক গণিত হিসাব করে।

---

## 🏗️ প্রজেক্ট আর্কিটেকচার (Architecture & Tech Stack)

| স্তর / মডিউল | ফাইল ও প্যাকেজ | ভূমিকা |
| :--- | :--- | :--- |
| **UI ও নেভিগেশন** | `MainActivity.kt`, `HomeScreen.kt`, `AnalyzerScreen.kt`, `AssistantScreen.kt` | Jetpack Compose (Material 3), Edge-to-Edge, বাংলা/ইংরেজি টগল ও স্টেটফুল নেভিগেশন |
| **AI ও ভিশন ইঞ্জিন** | `AutoAiRepository.kt`, `OnlineBrainEngine.kt`, `LocalChartVisionEngine.kt`, `LocalAiAssistantEngine.kt`, `AppCheckConfig.kt` | Firebase AI Logic + হাইব্রিড অনলাইন ও অফলাইন পিক্সেল-ভিশন এবং চ্যাট ইঞ্জিন |
| **ওভারলে ও স্ক্রিন ক্যাপচার** | `FloatingAiService.kt`, `ScreenCaptureManager.kt`, `OrbOverlayViews.kt`, `ServiceStateBus.kt` | Foreground Service (`mediaProjection \| microphone \| specialUse`), ভাসমান অর্ভ ও লেজার স্ক্যানার |
| **ভয়েস ও অডিও** | `VoiceEngine.kt`, `AudioRecorder.kt` | `SpeechRecognizer`, `TextToSpeech` ও 16kHz PCM/WAV মাইক্রোফোন রেকর্ডিং |
| **স্টেট ও সেটিংস** | `AutoAiViewModel.kt`, `Theme.kt`, `Type.kt` | `StateFlow` ভিত্তিক MVVM আর্কিটেকচার এবং DataStore ভাষা সংরক্ষণ |

---

## 🔐 প্রয়োজনীয় অনুমতিসমূহ (Permissions)

| অনুমতি (Permission) | ব্যবহারের উদ্দেশ্য |
| :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | অন্যান্য অ্যাপের উপর ভাসমান **Auto AI Orb** ও রেজাল্ট কার্ড প্রদর্শন |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | ব্যবহারকারীর অনুমতিক্রমে রিয়েল-টাইম স্ক্রিন স্ক্যান ও চার্ট বিশ্লেষণ |
| `RECORD_AUDIO` & `FOREGROUND_SERVICE_MICROPHONE` | বাংলা ও ইংরেজিতে হ্যান্ডস-ফ্রি ভয়েস ইনপুট গ্রহণ |
| `POST_NOTIFICATIONS` | ফোরগ্রাউন্ড সার্ভিস চালু থাকা অবস্থায় স্ট্যাটাস ও কুইক-স্টপ নোটিফিকেশন |
| `INTERNET` & `ACCESS_NETWORK_STATE` | ক্লাউড এআই ও লাইভ অনলাইন ডেটা (রেট, আবহাওয়া, উইকিপিডিয়া) সংগ্রহ |

---

## 🛠️ বিল্ড ও সেটআপ (Build & Setup)

```bash
# প্রজেক্ট বিল্ড করুন
gradle assembleDebug

# ইউনিট টেস্ট রান করুন
gradle :app:testDebugUnitTest --tests com.example.LocalAiEngineTest
```

1. **Application ID**: `com.aistudio.autoailite.vqznkp`
2. **Minimum SDK**: Android 7.0 (API 24) • **Target SDK**: Android 16 (API 36)
3. **Firebase & Google Services**: `app/google-services.json` এবং `AppCheckConfig.kt` ইতিমধ্যেই প্রজেক্টের সাথে কনফিগার করা আছে।

### 📦 GitHub থেকে অটোমেটিক APK রিলিজ (GitHub Releases CI/CD)

প্রজেক্টটিতে `.github/workflows/android-release.yml` ওয়ার্কফ্লো যুক্ত করা আছে:
- `main` / `master` ব্রাঞ্চে কোড পুশ করলে, `v*` ট্যাগ (যেমন `v1.0.0`) দিলে, অথবা GitHub **Actions → Build & Release Android APK → Run workflow** চালালে স্বয়ংক্রিয়ভাবে ইউনিট টেস্ট রান করে **APK** তৈরি হয় এবং **GitHub Releases** পেজে ডাউনলোডের জন্য পাবলিশ হয়।
- **নিজস্ব প্রোডাকশন সাইনিং কী (ঐচ্ছিক)**: GitHub Repository **Settings → Secrets and variables → Actions**-এ `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD` এবং `KEY_PASSWORD` যোগ করলে স্বয়ংক্রিয়ভাবে সাইন করা `release.apk` তৈরি হবে; আর তা না থাকলে সাথে সাথে ইনস্টলযোগ্য সাইন করা ডিফল্ট APK রিলিজ হবে।

### 🌐 Vercel ওয়েব রিমোট কন্ট্রোল সেন্টার (`web/` + `vercel.json`)

প্রজেক্টের `web/` ফোল্ডারে একটি **End-to-End Encrypted (AES-256-GCM)** ওয়েব কন্ট্রোল ড্যাশবোর্ড যুক্ত করা আছে যা **Vercel**-এ সরাসরি হোস্ট করা যায়:
- **Vercel ডিপ্লয়মেন্ট**: GitHub রিপোজিটরিটি Vercel-এ ইম্পোর্ট করলেই `vercel.json` স্বয়ংক্রিয়ভাবে `web/` ডিরেক্টরি লাইভ করে দেবে (কোনো বাড়তি বিল্ড কমান্ড লাগবে না)।
- **পেয়ারিং ও কন্ট্রোল**: Android অ্যাপের হোম স্ক্রিন থেকে **ওয়েব পেয়ারিং কোড (`AUTO-XXXX-XXXX-XXXX`)** কপি করে ওয়েবসাইটে বসালেই ফ্লোটিং অর্ভ চালু/বন্ধ, রিমোট স্ক্রিন স্ক্যান, ফোনে ভয়েস TTS, ভাষা পরিবর্তন এবং লাইভ AI চ্যাট কন্ট্রোল করা যাবে।

---

<div align="center">

**Auto AI Lite** — *শিক্ষামূলক ও বিশ্লেষণমূলক ভয়েস ও স্ক্রিন এআই অ্যাসিস্ট্যান্ট। আর্থিক ট্রেডিংয়ে সবসময় ঝুঁকি থাকে—চূড়ান্ত সিদ্ধান্ত সর্বদা আপনার।*

</div>
