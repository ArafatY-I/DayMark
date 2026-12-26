# 📱 DayMark - Daily Habit & Focus Tracker

**DayMark** is a modern, offline-first Android productivity application designed to help you stay intentional every day. Track daily habits, manage tasks, log focus sessions, and sync your data seamlessly across all your devices using Google Sign-In and Cloud Firestore.

---

## 📸 Screenshots

<img width="702" height="1600" alt="WhatsApp Image 2026-12-26 at 10 09 24 PM" src="https://github.com/user-attachments/assets/3f009d58-17f2-4df2-a570-8b0aefc9d754" /><img width="702" height="1600" alt="WhatsApp Image 2026-12-26 at 10 09 19 PM" src="https://github.com/user-attachments/assets/5b2768f5-1810-425f-939f-b87903732aaf" />
<img width="702" height="1600" alt="WhatsApp Image 2026-12-26 at 10 09 19 PM (1)" src="https://github.com/user-attachments/assets/f3859141-0c5a-44a4-a739-e883e52af002" />
<img width="702" height="1600" alt="WhatsApp Image 2026-12-26 at 10 09 19 PM (2)" src="https://github.com/user-attachments/assets/0cda1488-bfc9-4114-bc51-7ce6548fd652" />
<img width="702" height="1600" alt="WhatsApp Image 2026-12-26 at 10 09 20 PM" src="https://github.com/user-attachments/assets/e030decd-d7eb-498e-8475-2c28e011ba94" />
<img width="702" height="1600" alt="WhatsApp Image 2026-12-26 at 10 09 20 PM (1)" src="https://github.com/user-attachments/assets/ddb90a28-f9da-4dda-9db8-78993bbeaa4f" />
<img width="702" height="1600" alt="WhatsApp Image 2026-12-26 at 10 09 20 PM (2)" src="https://github.com/user-attachments/assets/2030fe4d-1514-4876-9ed6-4ee1e43fa90c" />


---

## ✨ Features

- 🎯 **Custom Habit Trackers**: Track daily habits with tailored goals (Duration, Number, Count, Yes/No) and custom color themes.
- ⏱️ **Focus Timer & Stopwatch**: Pomodoro-style focus sessions and break timers integrated with Android `AlarmManager` and real system notifications.
- 🏠 **Today & Tasks Dashboard**: Interactive daily task checklists and progress tracking.
- 📝 **Daily Journal & Notes**: Quick daily note-taking linked to specific calendar dates.
- 🔐 **Google Sign-In**: Secure authentication using Android Credential Manager and Firebase Auth.
- ☁️ **Real-Time Cloud Sync**: Automatic cross-device synchronization powered by Cloud Firestore.
- 🔌 **Offline-First Architecture**: Full offline functionality with persistent caching; updates sync automatically when internet is restored.
- 🎨 **Material 3 Design**: Clean UI with full support for Light, Dark, and System appearance modes.

---

## 🛠️ Tech Stack & Architecture

- **Language**: [Kotlin](https://kotlinlang.org/)
- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) (Material Design 3)
- **Authentication**: Firebase Auth & Android Credential Manager API (`GetGoogleIdOption`)
- **Database**: Cloud Firestore with Offline Persistence enabled
- **System APIs**: `AlarmManager`, `BroadcastReceiver`, `NotificationChannel`
- **Build System**: Gradle Version Catalog (`libs.versions.toml`) with Google Services plugin

---

## 📥 Download & Installation

You can download the latest pre-built APK file directly onto your Android device:

1. Go to the [Releases](https://github.com/ArafatY-I/DayMark/releases) section of this repository.
2. Download **`DayMark.apk`**.
3. Open the downloaded file on your Android device and tap **Install**.
4. Launch the app and tap **Sign in with Google** to activate cloud backup and sync!

---

## 💻 Building from Source

To build and run DayMark locally in Android Studio:

1. Clone the repository:
   ```bash
   git clone https://github.com/ArafatY-I/DayMark.git
   2.
Open the project in Android Studio.
3.
Obtain your local debug SHA-1 fingerprint by running:
./gradlew signingReport
4.
Register your debug SHA-1 in your Firebase Console under Android App settings.
5.
Hit Run ▶ to launch the app on your emulator or physical device!
👨‍💻 Developer
Developed with care by Yasin Arafat.

---
