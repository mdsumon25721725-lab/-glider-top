# Glider Mail (`@glider.top`)

Real-time Custom `@glider.top` Email Inbox, 6-Digit OTP Verification Hub, and Connected Apps Launcher built with Kotlin, Jetpack Compose, Material Design 3, Google Sign-In, and Cloud Firestore.

## GitHub Actions দিয়ে ১ ক্লিকে APK বিল্ড

1. এই প্রজেক্টটি **GitHub** বাটন দিয়ে GitHub-এ পুশ করুন।
2. GitHub রিপোজিটরির **Actions → Build Glider Mail APK** ওপেন করে **Run workflow** চাপুন (পুশ করলেই অটো-বিল্ডও শুরু হয়)।
3. বিল্ড শেষ হলে **Artifacts → Glider-Mail-Debug-APK** থেকে `app-debug.apk` ডাউনলোড করুন।

## রিয়েল Firebase ও Google Sign-In চালু রাখার সহজ ১ ধাপ

AI Studio নিরাপত্তার কারণে `app/google-services.json` ফাইলটি GitHub-এ অটো-পুশ করে না। তাই:
- **APK বিল্ড এখনই কোনো এরর ছাড়াই পাস হবে**, তবে ফোনে **Google Sign-In ও রিয়েল-টাইম Firestore** চালু করতে:
  1. AI Studio (অথবা Firebase Console) থেকে `app/google-services.json` ফাইলের পুরো লেখা কপি করুন।
  2. GitHub রিপোজিটরির **Settings → Secrets and variables → Actions → New repository secret** এ যান।
  3. **Name:** `GOOGLE_SERVICES_JSON` এবং **Secret:** ওই JSON লেখাটা পেস্ট করে **Add secret** দিন।
  4. এরপর আবার **Run workflow** দিলেই ফুল Firebase + Google Sign-In ওয়ালা APK তৈরি হয়ে যাবে!

- (বিকল্প) চাইলে `app/google-services.json` ফাইলটি সরাসরি GitHub-এ `app/` ফোল্ডারের ভেতর আপলোডও করতে পারেন।
- `applicationId` (`com.aistudio.gliderstore.vqpmlx`) পরিবর্তন করবেন না।
- `debug.keystore.base64` রিপোজিটরিতে থাকলে GitHub Actions নিজেই একই SHA-1 কীস্টোর ব্যবহার করবে।

## Firebase Firestore Rules Deploy

```bash
firebase deploy --only firestore:rules
```

Local rules test:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
