# ArabiNote — আরবি ক্লাস নোট ও PDF অ্যাপ

**ArabiNote** হলো একটি Native Android App (Kotlin + Jetpack Compose), যা আপনার আরবি ক্লাসের অডিও শুনে এবং ডিজিটাল বোর্ডের ছবি দেখে **হরকতসহ আরবি + সহজ বাংলা ব্যাখ্যায়** বিস্তারিত নোট ও ঝকঝকে PDF তৈরি করে।

## প্রধান ফিচারসমূহ
- **ব্যাকগ্রাউন্ড অডিও রেকর্ডিং:** Foreground Service ব্যবহার করা হয়েছে, তাই স্ক্রিন অফ থাকলেও বা অন্য অ্যাপে গেলেও রেকর্ডিং বন্ধ হবে না (Pause / Resume / Stop সহ)।
- **ডিজিটাল বোর্ডের ছবি:** ক্যামেরা দিয়ে তুলে বা গ্যালারি থেকে এক বা একাধিক বোর্ডের ছবি অডিওর সাথে যুক্ত করা যায়।
- **Google AI Studio (Free Gemini API):** বড় অডিও ফাইলের জন্য **Gemini Resumable File API** ব্যবহার করা হয়েছে। ডিফল্ট মডেল `gemini-2.5-flash` (Settings থেকে পরিবর্তনযোগ্য)।
- **ভোকাবুলারি ও গ্রামার আলাদা সেকশন:** সারসংক্ষেপ, বিস্তারিত আলোচনা, শব্দার্থ টেবিল, গ্রামার কার্ড, উদাহরণ বাক্য, বাড়ির কাজ ও রিভিশন প্রশ্ন।
- **History (Room Database):** প্রতিটি ক্লাসের নোট অ্যাপের ভেতরে সেভ থাকে এবং বাংলা/আরবি শব্দ দিয়ে সার্চ করা যায়।
- **সঠিক আরবি (RTL) ও বাংলা ফন্টসহ PDF:** Chromium WebView + `PrintManager` দিয়ে তৈরি, ফলে বাংলা যুক্তবর্ণ ও আরবি হরকত কখনো ভেঙে যায় না।

## ফ্রি Gemini API Key নেওয়ার নিয়ম
1. [Google AI Studio API Keys](https://aistudio.google.com/apikey) পেজে যান।
2. আপনার Google অ্যাকাউন্ট দিয়ে সাইন-ইন করে **Create API key** ক্লিক করুন।
3. Key টি কপি করে অ্যাপের **Settings** ট্যাবে বসিয়ে **Save করুন**।

## কীভাবে APK বানাবেন?

### পদ্ধতি ১: Android Studio (সবচেয়ে সহজ যদি পিসি থাকে)
1. Android Studio খুলে `Open` ক্লিক করে `ArabiNote` ফোল্ডারটি সিলেক্ট করুন।
2. Gradle Sync শেষ হলে `Build → Build Bundle(s) / APK(s) → Build APK(s)` ক্লিক করুন।
3. তৈরি হওয়া `app-debug.apk` ফোনে কপি করে ইনস্টল করুন।

### পদ্ধতি ২: GitHub Actions (পিসি ছাড়াই / অটোমেটিক APK)
1. এই `ArabiNote` ফোল্ডারের সব ফাইল একটি নতুন GitHub রিপোজিটরিতে আপলোড করুন।
2. **Actions** ট্যাবে গিয়ে **Build ArabiNote APK** ওয়ার্কফ্লো চালু করুন (push করলেই অটোমেটিক চালু হবে)।
3. বিল্ড শেষ হলে **Artifacts** থেকে `ArabiNote-debug-apk` ডাউনলোড করে ফোনে ইনস্টল করুন।

## ফাইল কাঠামো
```text
ArabiNote/
├── .github/workflows/build-apk.yml   # GitHub Actions APK বিল্ডার
├── gradle/libs.versions.toml         # Dependency ভার্সন তালিকা
├── app/src/main/
│   ├── AndroidManifest.xml
│   └── java/com/arabinote/app/
│       ├── data/
│       │   ├── model/NoteModels.kt
│       │   ├── local/NoteDao.kt, ArabiNoteDatabase.kt
│       │   ├── prefs/SettingsRepository.kt
│       │   └── remote/GeminiApiClient.kt
│       ├── service/AudioRecorderService.kt
│       ├── pdf/PdfHtmlGenerator.kt, PdfExporter.kt
│       └── ui/
│           ├── theme/Theme.kt
│           ├── viewmodel/MainViewModel.kt
│           └── screens/HomeScreen.kt, HistoryScreen.kt, NoteDetailScreen.kt, SettingsScreen.kt
```
