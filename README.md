# Glider Mail (`@glider.top`)

Real-time Custom `@glider.top` Email Inbox, 6-Digit OTP Verification Hub, and Connected Apps Launcher built with Kotlin, Jetpack Compose, Material Design 3, Google Sign-In, and Cloud Firestore.

## GitHub Actions দিয়ে APK বিল্ড করার নিয়ম

1. এই প্রজেক্টটি GitHub-এ পুশ করুন (AI Studio-এর **GitHub** বাটন ব্যবহার করে)।
2. GitHub রিপোজিটরির **Actions** ট্যাবে যান।
3. **Build Glider Mail APK** ওয়ার্কফ্লো চালু হবে (না হলে **Run workflow** চাপুন)।
4. বিল্ড শেষ হলে **Artifacts → Glider-Mail-Debug-APK** থেকে `app-debug.apk` ডাউনলোড করে ফোনে ইনস্টল করুন।

## Firebase ও Google Sign-In যেন কোনো সমস্যা না করে

- `app/google-services.json` ও `app/src/main/res/values/firebase_applet_config.xml` অবশ্যই রিপোজিটরিতে রাখতে হবে।
- `applicationId` (`com.aistudio.gliderstore.vqpmlx`) পরিবর্তন করবেন না।
- GitHub Actions ওয়ার্কফ্লো `debug.keystore.base64` ডিকোড করে একই `debug.keystore` ব্যবহার করে, তাই **Google Sign-In SHA-1** ম্যাচ করে এবং লগইন কাজ করে।
- যদি নিজস্ব রিলিজ কীস্টোর ব্যবহার করে Release APK/AAB বানান, তাহলে সেই কীস্টোরের **SHA-1** ও **SHA-256** ফিঙ্গারপ্রিন্ট Firebase Console → Project Settings → Your Apps (`com.aistudio.gliderstore.vqpmlx`)-এ যোগ করতে হবে।

## Firebase Firestore Rules Deploy

```bash
firebase deploy --only firestore:rules
```

Local rules test:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
