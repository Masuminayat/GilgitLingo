# 🏔️ GilgitLingo — Indigenous Languages of Gilgit-Baltistan

<p align="center">
  <img src="GilgitLingo/app/src/main/res/drawable/app_icon_mountain.png" alt="GilgitLingo App Icon" width="120" />
</p>

<p align="center">
  <b>A modern, native Android app for learning and preserving the indigenous languages of Gilgit-Baltistan (Pakistan).</b><br>
  Featuring <b>Burushaski</b>, <b>Shina</b>, <b>Balti</b>, <b>Wakhi</b>, <b>Khowar</b>, and <b>Domaaki</b> with Duolingo-style progressive courses, native voice recordings, 3-way translation, and community linguistic preservation.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img src="https://img.shields.io/badge/Language-Kotlin%202.1-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20M3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
  <img src="https://img.shields.io/badge/Backend-Firebase%20Auth%20%2B%20Firestore-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" />
  <img src="https://img.shields.io/badge/Architecture-Clean%20%2B%20MVVM%20%2B%20Hilt-00599C?style=for-the-badge" />
</p>

---

## 🌟 Overview & Mission

Gilgit-Baltistan is home to some of the world's most unique, ancient, and critically endangered languages, including **Burushaski** (a world-famous language isolate spoken in Hunza, Nagar & Yasin) and regional languages like **Shina**, **Balti**, **Wakhi**, **Khowar**, and **Domaaki**. 

**GilgitLingo** bridges ancestral oral heritage with modern mobile technology:
- 📱 **Interactive Learning**: Duolingo-inspired progressive units with interactive exercises.
- 🎙️ **Authentic Native Audio**: Real human voice recordings for correct phonetics and tone.
- 📖 **Offline Tourist Helpbook**: Essential survival phrasebook with English, Urdu, and Romanized script.
- 🌐 **3-Way Translator & Voice Assistant**: Instant translation & real-time speech matching.
- 🌱 **Community Crowd-Sourcing**: Community submissions with an Admin Moderation Dashboard.

---

## 🚀 Key Features

### 1. 🎓 Duolingo-Style Progressive Learning Engine
- **Winding Learning Path**: Unit progression with locked, current, and mastered checkpoints.
- **Preparation First ("Learn New Word")**: Introduces vocabulary with illustrations, phonetic breakdowns, Urdu & English meanings, and **auto-pronouncing native audio** before testing.
- **Varied Exercise Techniques**:
  - 🔍 **Target Word Identification**: English ↔ Burushaski multiple-choice with spring-bounce feedback.
  - 🎧 **Audio Listening Challenge**: "What did you hear?" audio-first comprehension.
  - 🧩 **Interactive Word Matching Pairs**: 4x4 interactive tile matching with instant sound effects.
  - 🧱 **Sentence Word Bank Builder**: Clickable chip sequencer for phrase assembly.
- **Juicy Gamification**: Celebratory completion screen with animated **XP (+50 XP)**, streak day tracking, and instant cloud sync.

### 2. 🌐 Indigenous Languages Hub
- **Burushaski** (`Hunza, Nagar, Yasin`): **Available • 100% Ready**
- **Shina** (`Gilgit, Diamer, Astore, Ghizer`): **Coming Soon**
- **Balti** (`Skardu, Ghanche, Shigar, Kharmang`): **Coming Soon**
- **Wakhi** (`Gojal, Upper Hunza, Ishkoman`): **Coming Soon**
- **Khowar** (`Ghizer & Yasin Border`): **Coming Soon**
- **Domaaki** (`Bericho Communities of Hunza`): **Critically Endangered**
- Direct *"Contribute to [Language]"* triggers that open the recording studio with that language pre-selected.

### 3. 📖 Offline Phrasebook & Audio
- Categorized phrases (Greetings, Dining, Travel, Numbers, Emergency, Market Bargaining).
- Instant multi-field search (English, Urdu, Burushaski).
- Full 100% offline capability (~4.2MB standalone pack).

### 4. 🗣️ Translator & Voice Assistant
- Instant 3-way translation: English ↔ Burushaski ↔ Urdu.
- **Voice Assistant**: Real-time microphone listening with speech recognition to help tourists and learners practice their accent.

### 5. 🌱 Community Linguistic Contribution & Moderation
- Users can submit new words, phrases, grammatical notes, and record high-quality pronunciations.
- **Admin Moderation Dashboard**: Gated portal for verified native speakers to approve or reject submissions before syncing into the community dictionary.

### 6. 👤 Comprehensive Profile & Cloud Sync
- **Atomic Firebase Firestore Sync**: Points, streaks, and completed lessons are saved with `FieldValue.arrayUnion()` and `FieldValue.increment()` ensuring zero progress loss across multiple devices.
- **Authentication**: Seamless Google Sign-In with Android Credential Manager, Email/Password, and Guest Mode.
- **Daily Learning Target Tracker**: Casual (10 XP), Regular (30 XP), Intense (50 XP).

---

## 🛠️ Tech Stack & Architecture

```
com.gilgitlingo.app
├── data
│   ├── local        # Room Database (WordDao, PhraseDao) & Encrypted DataStore Preferences
│   ├── model        # Word, Phrase, Contribution, QuizResult, UserProfile
│   └── repository   # LanguageRepository, UserProgressRepository, AuthRepository, ContributionRepository
├── di               # Dagger-Hilt Modules (DatabaseModule, FirebaseModule, RepositoryModule)
├── ui
│   ├── components   # AudioPlayer, MountainHeader, LanguageHubModal, StatCards
│   ├── screens      # AuthScreen, CourseScreen, LessonScreen, PhrasebookScreen, TranslatorScreen, VoiceAssistantScreen, ContributeScreen, ProfileScreen, AdminReviewScreen
│   └── theme        # Alpine Dusk Color Palette, Typography, Shapes
├── utils            # AudioRecorder, SoundManager, NotificationUtils
└── viewmodel        # CourseViewModel, AuthViewModel, PhrasebookViewModel, ContributeViewModel, ProfileViewModel, etc.
```

- **Language**: Kotlin 2.1.10
- **UI Framework**: Jetpack Compose (Material 3)
- **Architecture**: MVVM + Clean Architecture + Repository Pattern
- **Dependency Injection**: Dagger Hilt
- **Local Persistence**: Room SQLite Database + DataStore Preferences
- **Cloud Backend**: Firebase Authentication, Cloud Firestore, Firebase Storage
- **Audio Engine**: Android `MediaPlayer` + `MediaRecorder` (M4A / AAC)
- **Min SDK**: API 26 (Android 8.0 Oreo)
- **Target SDK**: API 35 (Android 15)

---

## 📦 Getting Started & Setup

### Prerequisites
1. **Android Studio**: Android Studio Ladybug / Meerkat (or newer)
2. **JDK**: OpenJDK 17, 21, or 25
3. **Android Device / Emulator**: Running Android 8.0+

### Clone & Open
```bash
git clone https://github.com/Masuminayat/GilgitLingo.git
cd GilgitLingo
```

### Firebase Configuration
1. Create a project on the [Firebase Console](https://console.firebase.google.com/).
2. Enable **Authentication** (Email/Password & Google Sign-In).
3. Enable **Cloud Firestore** and create collections for `users` and `contributions`.
4. Place your `google-services.json` in `app/google-services.json`.
5. Add your debug/release **SHA-1 Fingerprint** in Firebase Project Settings for Google Sign-In.

### Build & Run
In Android Studio:
1. Click **Sync Project with Gradle Files**.
2. Select your device and press **Run (Shift + F10)**.

Or from terminal:
```bash
./gradlew assembleDebug
```

---

## 👥 Contributing

Preserving indigenous languages is a community effort! Contributions are welcome:
1. Fork the Project.
2. Create your Feature Branch (`git checkout -b feature/NewLanguageSupport`).
3. Commit your Changes (`git commit -m 'Add vocabulary datasets for Shina'`).
4. Push to the Branch (`git push origin feature/NewLanguageSupport`).
5. Open a Pull Request.

---

## 📄 License
This project is open-source and available under the **MIT License**.

---

<p align="center">
  Made with ❤️ for the cultural and linguistic preservation of <b>Gilgit-Baltistan</b>.
</p>
