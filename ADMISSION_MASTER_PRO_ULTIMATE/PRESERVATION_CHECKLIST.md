# Preservation Checklist & Comparison Report — PART 02

**Working Project:** `/ADMISSION_MASTER_PRO_ULTIMATE/`  
**Untouched Backup:** `/ADMISSION_MASTER_PRO_OLD_BACKUP/` (328 files, verified untouched)  
**Original Root:** `/` (unchanged)  
**Date:** 2026-12-27  

---

## 1. Automated Verification Summary (Real Results)

All verification commands were executed strictly against **`ADMISSION_MASTER_PRO_ULTIMATE`**:

- **Gradle Build (`:app:assembleDebug`)**: `BUILD SUCCESSFUL`
- **Unit & Robolectric Tests (`:app:testDebugUnitTest`)**: **8 / 8 PASSED (`0` failures, `0` errors, `0` skipped)**
  - `ExampleUnitTest`: 1 / 1 passed
  - `ExampleRobolectricTest`: 1 / 1 passed
  - `PreservationVerificationTest`: **6 / 6 passed**
    1. `app identity and firebase config resources are preserved` (PASSED)
    2. `vocab seed assets contain all 1094 entries across days 1 to 16` (PASSED)
    3. `study curriculum preserves 22 routine days and 20 vocab days` (PASSED)
    4. `import parsers handle json csv txt and export round trip` (PASSED)
    5. `question markup encodes and extracts passage cleanly` (PASSED)
    6. `manifest preserves required permissions widgets and receivers` (PASSED)
- **Vocabulary Drawable Audit (`VocabScreen.kt`)**: **212 references / 206 unique `img_vocab_*.jpg` drawables, `0` missing**
- **Firestore Blueprint Sync**: **18 / 18 entities & collections** valid JSON, synced with `firestore.rules`
- **Backup Integrity Check**: `diff -rq ADMISSION_MASTER_PRO_OLD_BACKUP/app/src/main ADMISSION_MASTER_PRO_ULTIMATE/app/src/main` -> **ZERO differences** (every original screen, feature, asset, font, icon, and config preserved).

---

## 2. Improvements Fixed in PART 02 (Inside `ADMISSION_MASTER_PRO_ULTIMATE` Only)

1. **Completed `firebase-blueprint.json` (was Incomplete #28):** Added the 3 live Firestore entity & collection definitions (`ModelTestAttempt` at `/modelTestAttempts/{attemptId}`, `QuizBattle` at `/quizBattles/{battleId}`, `StudyGroup` at `/studyGroups/{groupId}`) matching `firestore.rules` field-for-field.
2. **Expanded Automated Verification Suite (was Incomplete #29):** Added `app/src/test/java/com/example/PreservationVerificationTest.kt` verifying real app identity, Firebase/reCAPTCHA config, 1,094 vocab entries, 22-day curriculum, JSON/CSV/TXT parsers + export round-trip, rich markup encoding/extraction, and manifest permissions/widgets/receivers/FileProvider.

---

## 3. Feature-by-Feature Preservation Matrix

| # | Original Feature | New Location (`ADMISSION_MASTER_PRO_ULTIMATE/...`) | Preserved? | Verification Status |
|---|---|---|---|---|
| 1 | Google Sign-In & Credential Manager Auth | `app/src/main/java/com/example/auth/AuthHelper.kt`, `ui/screens/AuthScreen.kt`, `MainActivity.kt` | Yes | Compiled + wired; manual device sign-in recommended |
| 2 | Email Verification Gate | `ui/screens/EmailVerificationScreen.kt`, `MainActivity.kt` | Yes | Compiled + `BackHandler` wired |
| 3 | Adaptive Shell, 6 Tabs, 9 Overlays & 3 Themes | `MainActivity.kt`, `ui/theme/`, `data/local/ThemePreferences.kt` | Yes | Compiled + all `AppTab`/`OverlayScreen`/`BackHandler` routes verified |
| 4 | Home Dashboard | `ui/screens/HomeScreen.kt` | Yes | Compiled + wired to all tabs & overlays |
| 5 | 22-Day Serial Study Routine | `ui/screens/Routine22Screen.kt`, `data/model/StudyCurriculum.kt` | Yes | Unit-tested (22 days, subtopics intact) + compiled |
| 6 | Vocabulary Master (1,094 Words, Quiz, Flashcards, Speed Drill, TTS) | `ui/screens/VocabScreen.kt`, `VocabSpeedDrillPane.kt`, `data/local/AppDatabase.kt`, `VocabSeedLoader.kt`, `data/tts/VocabSpeaker.kt` | Yes | Robolectric-tested (all 1,094 entries across Days 1–16 valid) |
| 7 | Bundled Vocab Illustrations (Days 1–3 Complete) | `app/src/main/res/drawable/img_vocab_*.jpg`, `VocabScreen.kt` | Yes | Verified 212 refs / 206 unique files, **0 missing** *(884 entries in Days 4–16 remain on-demand AI generation via `ছবি তৈরি`)* |
| 8 | Vault Folders, Question Bank / Model Test Hierarchy & Remix | `ui/screens/VaultFoldersScreen.kt`, `StudioVaultScreen.kt`, `QbMtCrossRemixView.kt` | Yes | Compiled + `BackHandler` hierarchy verified |
| 9 | Exam & Practice Session Engine (OMR, Unlimited, Resume) | `ui/screens/ExamSessionScreen.kt`, `ScrollableOmrPaperView.kt`, `OmrVerificationScreen.kt`, `data/model/QuestionMarkup.kt`, `ui/components/RichQuestionText.kt` | Yes | Markup unit-tested + compiled + wired |
| 10 | Firebase AI Logic Engine & App Check Patch | `ai/RahatAiEngine.kt`, `ai/AppCheckInit.kt`, `res/values/firebase_applet_config.xml` | Yes | Non-placeholder `recaptcha_site_key` & `firestore_database_id` unit-tested; live phone AI verification recommended |
| 11 | AI Study Coach & MCQ Explanation Dialogs | `ui/screens/AiCoachExplainViews.kt`, `ai/RahatAiEngine.kt` | Yes | Compiled + wired (shares #10 live-device check) |
| 12 | Written Practice AI Evaluation | `ui/screens/WrittenPracticeScreen.kt`, `ai/RahatAiEngine.kt` | Yes | Compiled + `BackHandler` wired (shares #10 live-device check) |
| 13 | Daily Current Affairs (AI-Generated) | `ui/screens/CurrentAffairsScreen.kt`, `ai/RahatAiEngine.kt` | Yes | Compiled + `BackHandler` wired (shares #10 live-device check) |
| 14 | Exam Countdown, Daily & Night Reminders | `ui/screens/CountdownReminderScreen.kt`, `notifications/DailyReminderScheduler.kt`, `AndroidManifest.xml` | Yes | Manifest receivers & `POST_NOTIFICATIONS` / `RECEIVE_BOOT_COMPLETED` unit-tested |
| 15 | Home Screen Widgets (2 Widgets) | `widget/ExamCountdownWidgetProvider.kt`, `widget/StudyProgressWidgetProvider.kt` | Yes | Both receivers verified in manifest unit test |
| 16 | Model Test Merit List & Percentile | `ui/screens/MeritListScreen.kt`, `data/firebase/RahatRepository.kt`, `firestore.rules`, `firebase-blueprint.json` | Yes | Compiled + blueprint schema synced |
| 17 | Digital Result Card & Question Sheet PDF Export | `util/ResultCardExporter.kt`, `util/QuestionSheetPdfExporter.kt`, `res/xml/file_paths.xml` | Yes | `FileProvider` verified in manifest unit test |
| 18 | Mistake Notebook & Bookmark Folder | `ui/screens/MistakeBookmarkScreen.kt`, `data/firebase/RahatRepository.kt` | Yes | Compiled + `BackHandler` wired |
| 19 | Revision Notes & Study Extras | `ui/screens/RevisionNotesScreen.kt`, `data/local/RevisionNotesStore.kt`, `AdmissionExtras.kt`, `StudyExtrasModels.kt` | Yes | Compiled + `BackHandler` wired |
| 20 | 1v1 Live Quiz Battle | `ui/screens/LiveQuizBattleScreen.kt`, `data/firebase/RahatRepository.kt`, `firestore.rules`, `firebase-blueprint.json` | Yes | Compiled + blueprint schema synced |
| 21 | Friends, Leaderboard & Real-Time Chat | `ui/screens/FriendsChatScreen.kt`, `ui/components/StudentAvatar.kt`, `data/firebase/RahatRepository.kt` | Yes | Compiled + `BackHandler` wired |
| 22 | Study Groups / Clans | `ui/screens/StudyGroupScreen.kt`, `data/firebase/RahatRepository.kt`, `firestore.rules`, `firebase-blueprint.json` | Yes | Compiled + blueprint schema synced |
| 23 | Study Focus Timer & Daily Target Logs | `ui/screens/StudyFocusScreen.kt`, `data/local/ThemePreferences.kt` | Yes | Compiled + `BackHandler` wired |
| 24 | Insights, Badges & Analytics Menu | `ui/screens/InsightsBadgesScreen.kt`, `ui/screens/AnalyticsMenuScreen.kt` | Yes | Compiled + `BackHandler` wired |
| 25 | Global Search with Play-Policy-Safe Voice Search | `ui/components/GlobalSearchDialog.kt` | Yes | Zero `RECORD_AUDIO` permission verified in manifest test |
| 26 | JSON / CSV / TXT / PDF Import & Prompt Helpers | `ui/components/JsonAiPromptComponents.kt`, `data/parser/ImportParsers.kt` | Yes | JSON, CSV, TXT & export round-trip unit-tested |
| 27 | Offline Question Cache | `data/local/OfflineQuestionCache.kt` | Yes | Compiled + preserved |
| 28 | Firestore Blueprint Documentation Sync | `firebase-blueprint.json` | **Fixed** | Added `ModelTestAttempt`, `QuizBattle`, `StudyGroup` (18/18 synced) |
| 29 | Automated Unit / Robolectric Tests | `app/src/test/java/com/example/PreservationVerificationTest.kt` | **Fixed** | 8 / 8 automated tests passing |

---

## 4. Items Still Requiring Live-Device / Future-Phase Action

- **Physical-Device Live Cloud Verification:** Because no emulator/ADB is available in this container, live Google Sign-In, Firestore reads/writes, and real-phone AI calls (using `RecaptchaAppCheckProviderFactory`) should be verified on device.
- **Remaining Vocabulary Images (Days 4–16):** 884 entries remain without offline bundled drawables; on-demand AI generation (`ছবি তৈরি`) is preserved inside `VocabScreen.kt`.
- **Untouched Backup Confirmation:** `ADMISSION_MASTER_PRO_OLD_BACKUP/` remains completely untouched (328 files).
