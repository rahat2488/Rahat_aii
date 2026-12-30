# Existing Feature Inventory — রাহাত অ্যাডমিশন (`com.rahat.rahataddmition`)

**Date:** 2026-12-26  
**Original Project Root:** `/` (unchanged)  
**Untouched Backup:** `/ADMISSION_MASTER_PRO_OLD_BACKUP/` (3,669 files verified byte-for-byte against original)  
**New Working Copy:** `/ADMISSION_MASTER_PRO_ULTIMATE/` (3,669 files verified byte-for-byte against backup)  

> **Security Note:** No API keys, keystore contents, or private credentials are recorded in this document.

---

## 1. Technology Stack & Project Configuration

| Layer | Technology / Version | Original Location |
|---|---|---|
| Language & UI | Kotlin `2.4.21`, Jetpack Compose (BOM `2026.06.01`), Material 3 | `gradle/libs.versions.toml`, `app/build.gradle.kts` |
| Build System | Gradle Kotlin DSL, AGP `9.1.1`, KSP, `compileSdk` 37, `targetSdk` 37, `minSdk` 24 | `build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts` |
| App Identity | `applicationId`: `com.rahat.rahataddmition`, `namespace`: `com.example`, `app_name`: `রাহাত অ্যাডমিশন`, v`1.0` (`versionCode` 1) | `app/build.gradle.kts`, `app/src/main/res/values/strings.xml`, `metadata.json` |
| Cloud Backend | Firebase BOM `35.1.0` — Firestore, Auth (Google Sign-In via Credential Manager `1.5.0`), Firebase AI Logic (`Firebase.ai`), App Check (Debug + reCAPTCHA Enterprise) | `app/google-services.json`, `app/src/main/res/values/firebase_applet_config.xml`, `firestore.rules`, `firebase-blueprint.json` |
| Local Persistence | Room `2.7.0` (`rahat_ai_cache.db`), DataStore Preferences `1.1.7`, local JSON/file caches (`OfflineQuestionCache`, `RevisionNotesStore`) | `app/src/main/java/com/example/data/local/` |
| Media & Assets | Coil Compose `2.7.0`, 206 bundled `img_vocab_*.jpg` drawables, 4 vocab seed `.txt` assets (1,094 entries), 3 bundled fonts (`noto_sans_bengali.ttf`, `plus_jakarta_sans.ttf`, `jetbrains_mono.ttf`), custom adaptive launcher icons & org logo | `app/src/main/res/`, `app/src/main/assets/` |
| Architecture | Single-activity Compose shell (`MainActivity.kt`) with custom tab + overlay navigation & `BackHandler`, centralized MVVM `RahatViewModel` (2,423 lines) + `RahatRepository` (1,846 lines) + `RahatAiEngine` (869 lines) | `app/src/main/java/com/example/` |
| Code Size | **57 Kotlin source files (35,252 total lines)** + 302 files under `app/src/` | `app/src/` |

---

## 2. Firestore Security Rules & Collections Inventory

From `firestore.rules` (note: `firebase-blueprint.json` documents the initial 15 paths; 3 newer collections are also defined in `firestore.rules`):

- `/users/{userId}` + subcollections: `activeSessions`, `examHistory`, `weakTopics`, `questionNotes`, `vocabProgress`, `dailyProgress`
- `/publicProfiles/{userId}`
- `/friendships/{friendshipId}` + subcollection: `messages`
- `/admins/{adminId}`
- `/questions/{questionId}`
- `/vaultFiles/{fileId}`
- `/customSets/{setId}`
- `/vocabDecks/{deckId}`
- `/modelTestAttempts/{attemptId}` *(added after blueprint)*
- `/quizBattles/{battleId}` *(added after blueprint)*
- `/studyGroups/{groupId}` *(added after blueprint)*

---

## 3. Feature Inventory & Classification

### Classification Legend
- **Working** — Fully implemented, wired to real backend/local storage, compiles and verified in build.
- **Partially Working** — Implemented and usable, with known scope limits, incomplete asset coverage, or edge cases requiring live-device verification.
- **Incomplete** — Stubbed or missing parts/assets relative to full user goal.
- **Broken** — Known reproducible crash or hard failure.

| # | Feature / Module | Status | Original File Locations | Functionality & Notes |
|---|---|---|---|---|
| 1 | **Authentication (Google Sign-In & Credential Manager)** | **Working** | `auth/AuthHelper.kt`, `ui/screens/AuthScreen.kt`, `MainActivity.kt` | Auto sign-in (`GetGoogleIdOption`), interactive Google Sign-In (`GetSignInWithGoogleOption`), cancellation handling, sign-out with credential state clearing, HSC profile completion dialog (`HscProfileCompletionScreen`). |
| 2 | **Email Verification Gate** | **Working** | `ui/screens/EmailVerificationScreen.kt`, `MainActivity.kt` | Verification status screen for authenticated profiles requiring verification. |
| 3 | **Adaptive Shell, Navigation & Theming** | **Working** | `MainActivity.kt`, `ui/theme/Theme.kt`, `ui/theme/Color.kt`, `ui/theme/Type.kt`, `data/local/ThemePreferences.kt` | 6 primary tabs (`HOME`, `ROUTINE`, `VOCAB`, `STUDIO`, `FRIENDS`, `MENU`) + 9 overlay screens (`COUNTDOWN`, `MISTAKES`, `REVISION_NOTES`, `LIVE_BATTLE`, `FOCUS_TIMER`, `WRITTEN_AI`, `CURRENT_AFFAIRS`, `STUDY_GROUPS`, `INSIGHTS_BADGES`), adaptive `NavigationBar` / `NavigationRail`, Light/Dark/Sepia themes, bundled Bengali/Latin/Mono fonts. |
| 4 | **Home Dashboard** | **Working** | `ui/screens/HomeScreen.kt` | Streak/progress cards, live exam countdown banner, folder quick-access grid, AI Study Coach trigger, active session resume banner. |
| 5 | **22-Day Serial Study Routine** | **Working** | `ui/screens/Routine22Screen.kt`, `data/model/StudyCurriculum.kt`, `data/firebase/RahatRepository.kt` | Day 1–22 topic curriculum with 3-pillar progress tracking (`routineDone`, `vocabReviewed`, `qbSolved`/`mtSolved`), synced to Firestore `dailyProgress`. |
| 6 | **Vocabulary Master (1,094 Words, Flashcards, Quiz, Speed Drill, TTS)** | **Working** | `ui/screens/VocabScreen.kt`, `ui/screens/VocabSpeedDrillPane.kt`, `data/local/AppDatabase.kt`, `data/local/VocabSeedLoader.kt`, `data/tts/VocabSpeaker.kt`, `assets/vocab_*.txt` | 1,094 seeded entries across 4 asset files + custom words in Room (`rahat_ai_cache.db`), 16-day + revision filters, flashcard flip mode, 10-question mini recall quiz with stat filters, speed drill pane, UK/US TTS pronunciation, mastery/bookmark sync to Firestore `vocabProgress`, exam mode (images hidden). |
| 7 | **Bundled Vocabulary Illustrations** | **Partially Working** | `app/src/main/res/drawable/img_vocab_*.jpg`, `ui/screens/VocabScreen.kt` (`BUNDLED_VOCAB_DRAWABLES`) | **206 bundled JPEG illustrations** covering **210 / 1,094 entries** — **Day 1 (69/69), Day 2 (69/69), Day 3 (69/69)** are 100% complete plus 3 duplicate words in Days 6–7. **Remaining 884 entries (Days 4–16)** do not yet have bundled offline drawables and rely on on-demand AI generation (`ছবি তৈরি` button). |
| 8 | **Vault Folders & Question Bank / Model Test Hierarchy** | **Working** | `ui/screens/VaultFoldersScreen.kt`, `ui/screens/StudioVaultScreen.kt`, `ui/screens/QbMtCrossRemixView.kt` | Hierarchical folders (Question Bank & Model Test → Unit B / Unit D → sets), search, tag filters, Mix & Build custom exam studio, QB+MT cross-remix builder, JSON/CSV/TXT import parsers (`ImportParsers.kt`). |
| 9 | **Exam & Practice Session Engine (OMR, Unlimited Practice, Resume)** | **Working** | `ui/screens/ExamSessionScreen.kt`, `ui/screens/ScrollableOmrPaperView.kt`, `ui/screens/OmrVerificationScreen.kt`, `data/model/QuestionMarkup.kt`, `ui/components/RichQuestionText.kt` | Practice & Timed Exam modes, ORIGINAL/SHUFFLE/SERIAL ordering, OMR bubble paper view, OMR verification sheet, active session auto-save/resume (`activeSessions`), rich markup rendering, unlimited AI-powered practice loading, positive/negative marking. |
| 10 | **Firebase AI Logic Engine & App Check** | **Partially Working** | `ai/RahatAiEngine.kt`, `ai/AppCheckInit.kt`, `app/src/main/res/values/firebase_applet_config.xml` | Uses `gemini-4-hydrogen` (LOW), `gemini-3.5-flash-lite` (MINIMAL), `gemini-3.8-flash` (LOW), `gemini-nano-banana-2.1`, and `gemini-3.1-flash-lite-image`. **Recently patched** `AppCheckInit.kt` so standalone `app-debug.apk` installs on real phones use `RecaptchaAppCheckProviderFactory` instead of an unregistered random debug UUID (fixing prior HTTP 403 screenshots). **Needs live physical-device verification** after installing the latest APK; AI image generation also depends on Firebase Blaze plan/quota. |
| 11 | **AI Study Coach & MCQ Explanation Dialogs** | **Partially Working** | `ui/screens/AiCoachExplainViews.kt`, `ai/RahatAiEngine.kt` | Personalized study advice and question-by-question Bengali MCQ explanations via Firebase AI Logic; shares the same App Check live-device verification requirement as #10. |
| 12 | **Written Practice AI Evaluation (DU Style)** | **Partially Working** | `ui/screens/WrittenPracticeScreen.kt`, `ai/RahatAiEngine.kt` | Translation/paragraph written practice graded with Bengali feedback via Firebase AI Logic; shares the same App Check live-device verification requirement as #10. |
| 13 | **Daily Current Affairs (AI-Generated)** | **Partially Working** | `ui/screens/CurrentAffairsScreen.kt`, `ai/RahatAiEngine.kt` | Generates daily current affairs summaries and quiz items in Bengali via Firebase AI Logic; shares the same App Check live-device verification requirement as #10. |
| 14 | **Exam Countdown, Daily & Night Revision Reminders** | **Working** | `ui/screens/CountdownReminderScreen.kt`, `notifications/DailyReminderScheduler.kt`, `AndroidManifest.xml` | Live countdown target presets, `AlarmManager` daily & night revision reminders, `BootReceiver` reschedule on reboot, `POST_NOTIFICATIONS` permission declared. |
| 15 | **Home Screen Widgets (2 Widgets)** | **Working** | `widget/ExamCountdownWidgetProvider.kt`, `widget/StudyProgressWidgetProvider.kt`, `res/layout/widget_*.xml`, `res/xml/*_widget_info.xml` | Countdown widget and daily study progress widget synced via DataStore/SharedPreferences mirror keys. |
| 16 | **Model Test Merit List & Percentile** | **Working** | `ui/screens/MeritListScreen.kt`, `data/firebase/RahatRepository.kt`, `firestore.rules` | Real-time rankings, score/time/accuracy breakdown via Firestore `modelTestAttempts`. |
| 17 | **Digital Result Card & Question Sheet PDF Export** | **Working** | `util/ResultCardExporter.kt`, `util/QuestionSheetPdfExporter.kt`, `res/xml/file_paths.xml` | Generates shareable digital result card image/PDF and printable PDF question sheets via `FileProvider`. |
| 18 | **Mistake Notebook & Bookmark Folder** | **Working** | `ui/screens/MistakeBookmarkScreen.kt`, `data/firebase/RahatRepository.kt` | Subject-wise wrong question archive (`weakTopics`, spaced repetition 1/3/7/15 days), bookmarked questions & personal notes (`questionNotes`), mistake re-test launch, PDF export button. |
| 19 | **Revision Notes & Study Extras** | **Working** | `ui/screens/RevisionNotesScreen.kt`, `data/local/RevisionNotesStore.kt`, `data/local/AdmissionExtras.kt`, `data/local/StudyExtrasModels.kt` | Searchable Bangla/English/GK revision notes, grammar shortcuts, and admission extras stored locally. |
| 20 | **1v1 Live Quiz Battle** | **Working** | `ui/screens/LiveQuizBattleScreen.kt`, `data/firebase/RahatRepository.kt`, `firestore.rules` | Real-time head-to-head quiz battles with friends backed by Firestore `quizBattles`. |
| 21 | **Friends, Leaderboard & Real-Time Chat** | **Working** | `ui/screens/FriendsChatScreen.kt`, `ui/components/StudentAvatar.kt`, `data/firebase/RahatRepository.kt` | Public profile discovery (`publicProfiles`), friend requests & acceptance (`friendships`), real-time 1-to-1 messaging (`messages`), avatar picker (Photo Picker). |
| 22 | **Study Groups / Clans** | **Working** | `ui/screens/StudyGroupScreen.kt`, `data/firebase/RahatRepository.kt`, `firestore.rules` | Create/join groups with 6-character code, sync member stats, delete group (`studyGroups`). |
| 23 | **Study Focus Timer & Daily Target Logs** | **Working** | `ui/screens/StudyFocusScreen.kt`, `data/local/ThemePreferences.kt` | Selectable daily target hours (`1..16`), Pomodoro/focus timer, daily/weekly/subject focus logs persisted locally. |
| 24 | **Insights, Badges & Analytics Menu** | **Working** | `ui/screens/InsightsBadgesScreen.kt`, `ui/screens/AnalyticsMenuScreen.kt` | Exam statistics, subject performance overview, achievement badges, settings (theme, profile, admin/role tools, sign-out). |
| 25 | **Global Search with Voice Search** | **Working** | `ui/components/GlobalSearchDialog.kt` | Cross-bank search across questions, topics, and vocab; Play-policy-safe system speech recognizer (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`, zero `RECORD_AUDIO` permission). |
| 26 | **JSON/AI Prompt Import Helpers** | **Working** | `ui/components/JsonAiPromptComponents.kt`, `data/parser/ImportParsers.kt` | Paste/parse structured JSON/CSV/TXT question batches, prompt builders for external import workflows, validation & error counters. |
| 27 | **Offline Question Cache** | **Working** | `data/local/OfflineQuestionCache.kt` | Local cache allowing faster access and offline resilience for previously fetched questions. |
| 28 | **Blueprint Documentation Sync** | **Incomplete** | `firebase-blueprint.json` | `modelTestAttempts`, `quizBattles`, and `studyGroups` exist in `firestore.rules` and app code, but have not yet been documented inside `firebase-blueprint.json`. |
| 29 | **Automated Tests Coverage** | **Incomplete** | `app/src/test/java/com/example/ExampleUnitTest.kt`, `ExampleRobolectricTest.kt`, `firestore.test.js` | Template/initial test files exist; comprehensive unit/Robolectric tests for newly added screens and AI parsing edge cases are not yet expanded. |

---

## 4. Notable Preservation & Build Artifacts

- **Current Verified APK:** `app/build/outputs/apk/debug/app-debug.apk`, `.build-outputs/app-debug.apk`, and `APK_DOWNLOAD/app-debug.apk` (**43,592,286 bytes**, SHA-256 `54e49203d43cb402ed72255cba87560b75bdf45efe3afa0521bfa8a7c45c8ac8`).
- **Original Untouched Backup:** `ADMISSION_MASTER_PRO_OLD_BACKUP/` (3,669 files, verified zero diff on `app/src` and all key configs/hidden files/APKs).
- **Working Copy for Upgrades:** `ADMISSION_MASTER_PRO_ULTIMATE/` (3,669 files, verified zero diff on `app/src`).
- **No original project files were deleted, renamed, overwritten, or simplified.**
