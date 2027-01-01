# Eelmoo Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.
>
> **Worker protocol:** Worker 1 and Worker 2 may edit only their owned files and their own block in `.ai/STATUS.md`. Never run `git commit` or `git push`; the Planner integrates and commits. Never edit `.ai/IMPLEMENTATION-PLAN.md`, `docs/*`, or `README.md` unless you are the Planner. Stop and report if a required interface is missing rather than editing another owner's file.

**Goal:** Ship Eelmoo V1: an offline-first Android companion for UPNVJT students that stores profile, KRS schedule, deadlines, announcements, and the academic roadmap in Room; opens Ilmu2 and SIAMIK in origin-guarded WebViews; syncs read-only portal data; and supports explicit semester archiving/rollover.

**Architecture:** One `app` Gradle module, Kotlin + Jetpack Compose + Material 3, package `id.eelmoo.app`, manual `AppContainer` DI. Room is the single source of truth; DataStore Proto + Tink AEAD hold settings and opted-in SIAMIK credentials; WorkManager drives reminders and remote JSON refresh; Glance renders the home widget. Portal HTML is extracted by page-context JS (assets) over a narrow `@JavascriptInterface` bridge whose native side verifies the current WebView origin and payload allowlist.

**Tech Stack:** Kotlin 2.x, Jetpack Compose + Material 3, Room + KSP, DataStore Proto + Tink Android, WorkManager, Jetpack Glance, OkHttp, kotlinx.serialization, bundled ML Kit Text Recognition (Latin), PdfRenderer, Navigation Compose, Robolectric/JUnit/kotlinx-coroutines-test.

**Spec:** `docs/superpowers/specs/2026-12-30-eelmoo-design.md`

**Repo:** `https://github.com/Alfar0nt/Eelmoo` (`origin`), raw data base `https://raw.githubusercontent.com/Alfar0nt/Eelmoo/main/data`.

## Global Constraints

- `applicationId = "id.eelmoo.app"`, `minSdk = 26`, compile/target SDK 36 (Android 16). No iOS/KMP/F-Droid flavors.
- 100% Bahasa Indonesia user-visible copy: screens, dialogs, notifications, widget, errors, content descriptions, empty states. No hardcoded English UI text.
- Hardcoded campus origins: Ilmu2 `https://ilmu2.upnjatim.ac.id`; SIAMIK `https://siamik.upnjatim.ac.id`; SIAMIK login path `/html/siamik/login2023.asp`; SIAMIK KRS `/html/siamik/cetakKRS.asp`; SIAMIK profile `/html/siamik/main2.asp`; Ilmu2 CAS navigation allowlist `https://sso.upnjatim.ac.id`; Google SSO navigation allowlist `accounts.google.com`.
- Origin guard is non-negotiable: inject CSS/JS only when `scheme == "https"`, host is exactly allowlisted, and no userinfo; autofill only on the exact SIAMIK login path; never autofill on redirects/SSO/external pages. Bridge payloads are allowlisted and host-verified in native code.
- No CAPTCHA OCR/solving/automation, no SIAMIK auto-submit, no `BiometricPrompt`. Autofill only NPM + password, then focus `#cap`.
- No backend; no student data/credentials/cookies leave the device. No credentials/cookies in logs, crash reports, or backups. Exclude the secure DataStore file from Android backup.
- Credentials: Tink AEAD backed by Android Keystore; only write when the user enables “Ingat NPM & Password” and accepts the Indonesian consent notice. `"Jangan tampilkan lagi"` persists in DataStore.
- Room is the source of truth; UI renders from Room/DataStore immediately, never blocks startup on network. Active semester queries filter `isActive = true`; archives are read-only.
- Manual user edits win: re-import KRS preserves existing schedule slots and non-blank `dosen`; Ilmu2 sync fills `dosen` only when blank; absent imported courses are never deleted automatically; `DeadlineEntity.isDone` survives sync.
- Remote JSON is HTTPS only, parsed with `ignoreUnknownKeys = true`; invalid payloads are ignored while last-good cache remains; action allowlist is only `start_new_semester`; never auto-open arbitrary URLs or execute commands from JSON.
- No backend/server; static JSON files live under repo `data/` (`data/updates.json`, `data/announcements.json`, `data/academic_roadmap.json`).
- Toolchain: user-space JDK + Android SDK via the installed `android` CLI skill; no `/dev/kvm`. Real device: Xiaomi `fleur` serial `TOGQ9PRWPVGMDIL7` (Android 16/API 36), reached from WSL through `/mnt/d/Dhata/Down/scrcpy-win64-v5.2/adb.exe`. `scrcpy.exe` mirrors the device for the user (CAPTCHA/manual login). Use `agent-device` when available; otherwise `android layout`/`adb exec-out screencap`.
- UI workers must read `agents/skills/impeccable/SKILL.md` plus `apple-design`, `frontend-design`, `android-design-guidelines`, `material-3`, and `mobile-app-ui-design` before writing Compose UI. Read `android-cli`, `testing-setup`, `edge-to-edge`, `jetpack-compose-performance`, `adaptive`, `navigation-3`, and `glance-*` references relevant to the task.
- Every behavior task leaves a deterministic unit test behind. Run tests with `./gradlew :app:testDebugUnitTest` (scoped with `--tests` while iterating); task DoD also requires `./gradlew :app:testDebugUnitTest :app:assembleDebug` and the device check named in the task.
- Do not change the approved design. If an interface in this plan conflicts with the design, stop and report to the Planner; the Planner updates both documents.

## Review Focus

1. **Malformed or hostile remote JSON** (invalid action, unknown keys, expired announcement, non-HTTPS `apk_url`/`action_url`, oversized payload): must be ignored without crash, crash-loop, or auto-action; test in Task 6 and Task 11.
2. **Re-import and sync preservation** (existing course with a manual slot and edited lecturer, course absent from new import, deadline already `isDone = true`): must retain manual fields and absent rows; test in Task 2.
3. **WebView origin/path crossing** (redirect to login/SSO/external host, `http`, misleading host suffix, userinfo, re-render/autofill replay, external page calling bridge): must not inject/autofill or accept payloads; test in Task 10 and verify live in Task 8/10.
4. **Semester transitions** (target already active, target exists archived, pending reminder/deadline, announcement target equals active): must preserve archive, create no duplicate, keep exactly one active, and mark prompt state correctly; test in Task 2 and Task 11.
5. **OCR/KRS edge inputs** (0 pages, >5 pages, wrapped/noisy row, row without day/time, duplicate `kode|kelas`, empty rows): must stay on editable confirmation with a clear Indonesian error and never auto-save; test in Task 4, Task 9, and Task 11.

## Ownership Map (merge-safe)

| Owner | Paths |
|---|---|
| Planner | `.ai/IMPLEMENTATION-PLAN.md`, `.ai/STATUS.md`, `docs/**`, `README.md`, git worktrees, merge/integration, verification |
| Worker 1 | `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/**` (including wrapper JAR), `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/proto/**`, `app/schemas/**`, `app/src/main/java/id/eelmoo/app/{core,data,domain,work,widget}/**`, `app/src/main/res/values/strings_core.xml`, `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml`, `app/src/main/res/xml/eelmoo_widget_info.xml`, `app/src/main/res/drawable/ic_stat_eelmoo.xml`, `app/src/test/java/id/eelmoo/app/{AppInfoTest.kt,core,data,domain,work,widget}/**`, `app/src/test/resources/krs/**`, `data/**` |
| Worker 2 | `app/src/main/java/id/eelmoo/app/MainActivity.kt`, `app/src/main/java/id/eelmoo/app/ui/**`, `app/src/main/java/id/eelmoo/app/portal/**`, `app/src/main/assets/portal/**`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/res/values/colors.xml`, `app/src/debug/**`, `app/src/test/java/id/eelmoo/app/{ui,portal}/**`, `app/src/test/resources/portal/**`, `design/**` |

Shared read-only files for Worker 2: `EelmooApp.kt`, `AppContainer.kt`, `app/src/main/AndroidManifest.xml`, `gradle/libs.versions.toml`. Worker 1 owns those. Worker 1 creates seed files in Task 1; Worker 2 may edit only paths listed above. Task 1 seeds `MainActivity.kt` and `res/values/strings.xml`/`themes.xml`; after Task 1 merges they are Worker 2-owned and Worker 1 does not edit them again. If a UI task needs a new `AppContainer` member, Worker 2 reports the exact signature to the Planner; the Planner or Worker 1 adds it.

## Shared Container Contract (`AppContainer`, Worker 1 owns)

Worker 1 adds these members as tasks complete; Worker 2 consumes only this surface and reports any missing member to the Planner instead of editing `AppContainer.kt`:

```kotlin
class AppContainer(context: Context) {
    val database: AppDatabase
    val settingsRepository: SettingsRepository
    val credentialStore: SecureCredentialStore
    val semesterRepository: SemesterRepository
    val courseRepository: CourseRepository
    val deadlineRepository: DeadlineRepository
    val profileRepository: ProfileRepository
    val ilmu2SyncRepository: Ilmu2SyncRepository
    val announcementRepository: AnnouncementRepository
    val roadmapRepository: RoadmapRepository
    val updateRepository: UpdateRepository
    val remoteSyncRepository: RemoteSyncRepository
    val connectivityObserver: ConnectivityObserver
    val krsDraftStore: KrsDraftStore
    val profileDraftStore: ProfileDraftStore
    val krsOcrExtractor: KrsOcrExtractor
    val reminderScheduler: ReminderScheduler
    val widgetUpdater: WidgetUpdater
}
```

## Shared Navigation Extra (`EelmooDestinations`, Worker 1 owns)

Create `app/src/main/java/id/eelmoo/app/core/navigation/EelmooDestinations.kt` in Task 1; Worker 2 reads it and never edits it. Notification `PendingIntent`s, widget taps, and `MainActivity` all use this one contract:

```kotlin
object EelmooDestinations {
    const val EXTRA_DESTINATION = "eelmoo_destination"
    const val BERANDA = "beranda"
    const val JADWAL = "jadwal"
    const val PORTAL = "portal"
    const val AKADEMIK = "akademik"
}
```

`MainActivity` reads `EXTRA_DESTINATION` on create/new intent and passes the initial tab to `EelmooApp`; unknown/missing values fall back to `BERANDA`.

## Workstreams and Gates

- **Worker 1 starts immediately:** Tasks 1 → 2 → 3 → 4 → 5 → 6 in order; each task is independently testable. Worker 1 updates only `## Worker 1` in `.ai/STATUS.md` after each task.
- **Worker 2 gate 0 (after plan approval, before UI coding):** Task 0 FigCraft UI prototype; no wiring; user reviews the exported screens before Task 7/9/10/11 UI work.
- **Worker 2 gate 1 (after Task 1 merge):** Task 8 (Spike 0) may start immediately; do not polish portal CSS until Spike 0 is recorded.
- **Worker 2 gate 2 (after Tasks 0, 1, 2, 3, 5, and 6 merge):** Task 7 (shell/theme/Beranda/settings).
- **Worker 2 gate 3 (after Tasks 4 and 7 merge):** Task 9 (Jadwal/KRS) and Task 10 (Portal).
- **Worker 2 gate 4 (after Tasks 6, 7, 9, and 10 merge):** Task 11 (Akademik/profile/semester/announcements/updates/roadmap + integration).
- **Planner:** creates worktrees, merges verified tasks into `main` locally, performs Task 8 documentation and live Playwright/device checks, updates `README.md` only at release preparation, never pushes.

---

## Worker 1 — Core, Data, Background, Widget

### Task 1: Toolchain, Gradle Scaffold, App Manifest, Seed Data

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradle/wrapper/gradle-wrapper.jar`, `gradlew`, `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/id/eelmoo/app/EelmooApp.kt`, `app/src/main/java/id/eelmoo/app/AppContainer.kt`, `app/src/main/java/id/eelmoo/app/MainActivity.kt` (placeholder host), `app/src/main/java/id/eelmoo/app/core/navigation/EelmooDestinations.kt`
- Create: `app/src/main/res/values/themes.xml`, `app/src/main/res/values/strings.xml` (`app_name` only), `app/src/main/res/xml/backup_rules.xml`, `app/src/main/res/xml/data_extraction_rules.xml`
- Create: `app/src/test/java/id/eelmoo/app/AppInfoTest.kt`
- Move/Modify: `data/updates.json`, `data/announcements.json`, `data/academic_roadmap.json` (move from repo root; remove Markdown URLs)

**Interfaces:**
- Produces: `class EelmooApp : Application { lateinit var container: AppContainer }`, `class AppContainer(context: Context)`, placeholder `MainActivity`.
- Produces dependency catalog coordinates consumed by all later tasks.

- [x] **Step 1: Install toolchain user-space**

Run:
```bash
if ! command -v android >/dev/null; then
  curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh | bash
fi
android --version
android sdk install platforms/android-36 build-tools/36.0.0 platform-tools
```
Install a current user-space JDK 17+ if `java -version` fails; do not use Windows `fnm`/`/mnt/c` shims for Gradle. Verify `command -v java` and `java -version`.

- [x] **Step 2: Write a failing smoke test**

`app/src/test/java/id/eelmoo/app/AppInfoTest.kt`:
```kotlin
class AppInfoTest {
    @Test fun applicationIdIsLocked() {
        assertEquals("id.eelmoo.app", BuildConfig.APPLICATION_ID)
    }
    @Test fun versionCodeStartsAtOne() {
        assertEquals(1, BuildConfig.VERSION_CODE)
    }
}
```
Run `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.AppInfoTest'`; expected: task failure because the module does not exist yet.

- [x] **Step 3: Create Gradle project and build config**

Use an `android create empty-activity` template if it produces a clean Compose project, then align it to these files and package names:
- `settings.gradle.kts`: include `:app`; repositories `google()`, `mavenCentral()`.
- `build.gradle.kts` + `gradle/libs.versions.toml`: plugins and libraries for Compose BOM/Material 3, Activity Compose, Navigation Compose, Lifecycle, Room + KSP, DataStore + Protobuf, Tink Android, WorkManager, Glance AppWidget, ML Kit bundled Latin text recognition, OkHttp, kotlinx.serialization JSON, core-ktx, AppCompat, and test libraries (JUnit, coroutines-test, Robolectric, AndroidX Test core, room-testing, MockWebServer, Compose UI test).
- Pin current stable (non-preview) versions in `gradle/libs.versions.toml`; do not use `+`/dynamic versions.
- `app/build.gradle.kts`: namespace/applicationId `id.eelmoo.app`; compile/target 36; min 26; `buildConfig = true`; Java/Kotlin 17; Compose enabled; KSP for Room; debug signing default; unit tests include resources; test options `unitTests.isIncludeAndroidResources = true`.
- Configure `unitTests.returnDefaultValues = true` only if a test needs shims; prefer Robolectric for logger/Android classes.

- [x] **Step 4: Manifest, backup rules, Application, placeholder host**

- `AndroidManifest.xml`: `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`; `android:name=".EelmooApp"`; `android:allowBackup="true"`, `android:fullBackupContent="@xml/backup_rules"`, `android:dataExtractionRules="@xml/data_extraction_rules"`, `android:usesCleartextTraffic="false"`; launcher `MainActivity` with `exported=true`. Do not request boot permission; WorkManager handles rescheduling internally.
- `backup_rules.xml` and `data_extraction_rules.xml`: exclude `datastore/secure_credentials.preferences_pb` and `datastore/keyset*` (or the actual Tink keyset file name chosen in Task 3); document the exact paths in a comment.
- `EelmooApp`: create `AppContainer` lazily; no network/blocking work in `onCreate`.
- `AppContainer`: `class AppContainer(private val context: Context) { }` for now; later tasks add `val` repositories.
- `MainActivity`: `ComponentActivity` with a placeholder `Text("Eelmoo")`; Task 7 replaces it.
- `themes.xml`: minimal Material 3 dark-capable host theme; `strings.xml`: `app_name = Eelmoo`.
- Move the three JSON files to `data/`; fix `updates.json.apk_url` to `https://github.com/Alfar0nt/Eelmoo/releases/latest` (plain URL, no Markdown); add a `sistem-informasi` prodi entry to `data/academic_roadmap.json` using honest placeholder summaries; keep `data/announcements.json` valid.

- [x] **Step 5: Run the smoke test and build**

Run:
```bash
./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.AppInfoTest'
./gradlew :app:assembleDebug
```
Expected: both PASS.

- [x] **Step 6: Device smoke**

```bash
ADB=/mnt/d/Dhata/Down/scrcpy-win64-v5.2/adb.exe
"$ADB" -s TOGQ9PRWPVGMDIL7 install -r "$(wslpath -w app/build/outputs/apk/debug/app-debug.apk)"
"$ADB" -s TOGQ9PRWPVGMDIL7 shell am start -n id.eelmoo.app/.MainActivity
```
Expected: app opens on the device without crash.

**DoD:** `./gradlew :app:testDebugUnitTest :app:assembleDebug` passes; device shows the placeholder; `data/` files are valid JSON; no push/commit by worker.

---

### Task 2: Room Schema, Repositories, Import/Sync Preservation Rules

**Files:**
- Create: `app/src/main/java/id/eelmoo/app/domain/model/{Term.kt,PromptState.kt,ThemeMode.kt,ScheduleItem.kt,KrsCourseRow.kt,KrsImportDraft.kt,SiamikProfilePayload.kt,Ilmu2Models.kt}`
- Create: `app/src/main/java/id/eelmoo/app/data/entity/{ProfileEntity.kt,SemesterEntity.kt,CourseEntity.kt,ScheduleSlotEntity.kt,DeadlineEntity.kt,AnnouncementEntity.kt,RoadmapProdiEntity.kt,RoadmapMilestoneEntity.kt,AppMetaEntity.kt,Ilmu2CourseEntity.kt}`
- Create: `app/src/main/java/id/eelmoo/app/data/dao/{ProfileDao.kt,SemesterDao.kt,CourseDao.kt,ScheduleSlotDao.kt,DeadlineDao.kt,AnnouncementDao.kt,RoadmapDao.kt,AppMetaDao.kt,Ilmu2CourseDao.kt}`
- Create: `app/src/main/java/id/eelmoo/app/data/AppDatabase.kt`, `app/src/main/java/id/eelmoo/app/data/Converters.kt`
- Create: `app/src/main/java/id/eelmoo/app/data/repository/{ProfileRepository.kt,SemesterRepository.kt,CourseRepository.kt,DeadlineRepository.kt,Ilmu2SyncRepository.kt,AnnouncementRepository.kt,RoadmapRepository.kt,DraftStores.kt}`
- Create: `app/src/main/java/id/eelmoo/app/core/network/ConnectivityObserver.kt`
- Create tests: `app/src/test/java/id/eelmoo/app/data/{SemesterRepositoryTest.kt,CourseRepositoryImportTest.kt,DeadlineRepositoryTest.kt,Ilmu2SyncRepositoryTest.kt}`

**Interfaces:**
- Consumes: Task 1 Gradle/Room dependencies.
- Produces (exact names; later tasks use these):
```kotlin
enum class Term(val label: String) { GANJIL("Ganjil"), GENAP("Genap") }
enum class PromptState { NONE, PENDING, DISMISSED, ACTED }
enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class KrsCourseRow(
    val kode: String? = null, val nama: String, val sks: Int? = null,
    val kelas: String? = null, val ruang: String? = null, val dosen: String? = null,
    val dayOfWeek: Int? = null, val startMinutes: Int? = null, val endMinutes: Int? = null,
)
data class KrsImportDraft(val rows: List<KrsCourseRow>, val header: KrsHeader = KrsHeader())
data class KrsHeader(val nama: String? = null, val npm: String? = null, val semester: Int? = null)
data class SiamikProfilePayload(val nama: String, val npm: String, val prodi: String)
data class Ilmu2CoursePayload(val courseId: Long, val title: String, val lecturer: String? = null)
data class Ilmu2DeadlinePayload(
    val externalId: String, val title: String, val dueAt: Long,
    val component: String, val eventType: String, val url: String?,
    val courseId: Long?, val courseName: String?,
)
data class ScheduleItem(
    val slotId: Long, val courseId: Long, val courseName: String, val room: String,
    val lecturer: String?, val dayOfWeek: Int, val startMinutes: Int, val endMinutes: Int,
)
data class KrsImportResult(val added: Int, val updated: Int)
data class RolloverTarget(val academicYear: String, val term: Term, val number: Int)
data class RolloverResult(val semester: SemesterEntity, val created: Boolean, val reactivated: Boolean)

class KrsDraftStore { val draft: StateFlow<KrsImportDraft?>; fun set(draft: KrsImportDraft?); fun clear() }
class ProfileDraftStore { val draft: StateFlow<SiamikProfilePayload?>; fun set(draft: SiamikProfilePayload?); fun clear() }

interface SemesterRepository {
    fun observeActive(): Flow<SemesterEntity?>
    fun observeArchived(): Flow<List<SemesterEntity>>
    suspend fun getActive(): SemesterEntity?
    suspend fun ensureInitial(now: Long): SemesterEntity
    suspend fun updateActiveNumber(number: Int)
    suspend fun rollover(target: RolloverTarget, now: Long): RolloverResult
}
interface CourseRepository {
    fun observeCourses(semesterId: Long): Flow<List<CourseEntity>>
    fun observeWeeklySchedule(semesterId: Long): Flow<List<ScheduleItem>>
    suspend fun importCourses(semesterId: Long, rows: List<KrsCourseRow>): KrsImportResult
    suspend fun addCourse(semesterId: Long, row: KrsCourseRow): Long
    suspend fun updateCourse(courseId: Long, row: KrsCourseRow)
    suspend fun deleteCourse(courseId: Long)
    suspend fun addScheduleSlot(courseId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?)
    suspend fun updateScheduleSlot(slotId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?)
    suspend fun deleteScheduleSlot(slotId: Long)
}
interface DeadlineRepository {
    fun observeDeadlines(semesterId: Long): Flow<List<DeadlineEntity>>
    suspend fun setDone(deadlineId: Long, done: Boolean)
}
interface Ilmu2SyncRepository {
    suspend fun applyCourses(semesterId: Long, courses: List<Ilmu2CoursePayload>): Int
    suspend fun applyDeadlines(semesterId: Long, deadlines: List<Ilmu2DeadlinePayload>): Int
}
interface ProfileRepository { fun observeProfile(): Flow<ProfileEntity?>; suspend fun saveProfile(profile: ProfileEntity) }
interface AnnouncementRepository {
    fun observeVisible(now: Long): Flow<List<AnnouncementEntity>>
    fun observePendingRollover(now: Long): Flow<AnnouncementEntity?>
    suspend fun setPromptState(id: String, state: PromptState)
    suspend fun upsertFromRemote(items: List<AnnouncementEntity>, now: Long): List<AnnouncementEntity>
}
interface RoadmapRepository { fun observeMilestones(prodi: String): Flow<List<RoadmapMilestoneEntity>> }
interface ConnectivityObserver { val isOnline: Flow<Boolean> }
```

**Data-model rules to implement exactly:**
- `SemesterEntity`: unique `(academicYear, term)`; enforce at most one `isActive = true` inside repository transactions. `rollover`: no-op if target active; reactivate existing archived target if present; otherwise insert; always archive the previously active semester with `archivedAt = now`; never copy courses/slots/deadlines.
- `CourseEntity`: unique `(semesterId, identityKey)`. `identityKey = normalize(kode) + "|" + normalize(kelas)` when `kode` nonblank, otherwise `normalize(nama)`. `normalize` = trim, uppercase, collapse whitespace.
- `importCourses`: existing row updates KRS-owned fields (`kode`, `nama`, `sks`, `kelas`, `ruang`); preserves existing schedule slots and non-blank `dosen`; if an existing course has zero slots and the row has valid day + start + end, create one slot; new rows create their slot only when day + start + end are valid; absent existing courses are untouched. `addCourse`/`updateCourse` accept schedule fields from an edit form; update only adds a slot when the course has none and the row has valid schedule; `addScheduleSlot`/`updateScheduleSlot` are the explicit multi-slot API. Repository must not duplicate slots on re-import.
- Mutation guard: `CourseRepository`, `DeadlineRepository`, `Ilmu2SyncRepository`, and semester-edit operations reject archived/inactive `semesterId` (archive views are read-only; UI hides edit controls, repository enforces it). `setDone` is allowed only on active deadlines in UI.
- `DeadlineEntity`: unique `(semesterId, source, externalId)`; `upsert` from Ilmu2 preserves `isDone`; `courseId` resolves through `CourseEntity.ilmuCourseId` when known, otherwise null; never creates placeholder courses.
- `Ilmu2CourseEntity`: cache of last Ilmu2 course list for pairing UI; upsert by `courseId`; sync updates local `CourseEntity` where `ilmuCourseId` matches and `ilmuCourseName`; fills `dosen` from `Ilmu2CoursePayload.lecturer` only when blank (payload lecturer is computed in Task 10 via `LecturerExtractor`); no local placeholder course rows. Task 2 must compile without Task 4.
- Announcement flows: repository queries filter expired rows at emission; callers refresh on app resume. `AnnouncementRepository.observePendingRollover` returns only non-expired `PENDING` rows with valid action.
- `ProfileEntity`: single row `id = 1`, fields `nama`, `npm`, `prodi`, `updatedAt`. Semester is not duplicated here.
- `AnnouncementEntity`: fields from design plus nullable action fields and `promptState`/`notified`; `id` is PK.
- Timestamps are epoch ms; schedule times are minutes-of-day in `0..1439`; day is `1=Senin..7=Minggu`.
- `Converters.kt`: Room `Term`/`PromptState` converters as needed.

- [x] **Step 1: Write failing tests first**

`SemesterRepositoryTest` (Robolectric + in-memory Room) must assert:
```kotlin
@Test fun rolloverArchivesOldAndCreatesNew() { /* old isActive=false, archivedAt=now; new active; exactly one active */ }
@Test fun rolloverToExistingArchivedReactivatesWithoutDuplicate() { /* same row id, no second row for unique academicYear+term */ }
@Test fun rolloverToActiveTargetIsNoOp() { /* active semester unchanged; no archive of current */ }
```
`CourseRepositoryImportTest` must assert:
```kotlin
@Test fun reimportPreservesScheduleSlotsAndLecturer() { /* existing slot remains; dosen remains "Bu Ani"; nama/sks update */ }
@Test fun newRowWithoutDayTimeCreatesCourseOnly() { /* course added; no slot; "Jadwal belum diatur" state */ }
@Test fun absentCourseIsNotDeleted() { /* existing course not in import remains */ }
```
`DeadlineRepositoryTest` must assert `setDone(true)` survives a second Ilmu2 upsert with changed title. `Ilmu2SyncRepositoryTest` must assert no placeholder course is created for an unmatched Ilmu2 course, unmatched deadline has `courseId = null`, matched deadline gets `courseId`, and lecturer is not overwritten when non-blank.

- [x] **Step 2: Run tests to confirm red**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.*'`
Expected: FAIL (types/tests not implemented yet).

- [x] **Step 3: Implement entities, DAOs, database, repositories**

Implement the interfaces above. Use `@Transaction` in repository methods for rollover/import/upsert groups. `AppDatabase` version 1 with `exportSchema = true`, schema directory configured in `app/build.gradle.kts`. `ConnectivityObserver` uses `ConnectivityManager.NetworkCallback` and emits current connectivity immediately; make it injectable and keep it in `core/network`.

- [x] **Step 4: Run scoped tests green**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.*'`
Expected: PASS.

**DoD:** scoped tests pass; `./gradlew :app:testDebugUnitTest :app:assembleDebug` passes; Worker 1 updates `## Worker 1` in `.ai/STATUS.md` with exact test output.

---

### Task 3: Proto DataStore Settings and Tink Credential Storage

**Files:**
- Create: `app/src/main/proto/settings.proto`, `app/src/main/proto/secure_credentials.proto`
- Create: `app/src/main/java/id/eelmoo/app/core/security/{CredentialCipher.kt,TinkCredentialCipher.kt}`
- Create: `app/src/main/java/id/eelmoo/app/data/prefs/{SettingsStore.kt,SettingsRepository.kt,SecureCredentialStore.kt}`
- Create tests: `app/src/test/java/id/eelmoo/app/core/security/TinkCredentialCipherTest.kt`, `app/src/test/java/id/eelmoo/app/data/SettingsRepositoryTest.kt`

**Interfaces:**
- Consumes: Task 1 dependencies (`datastore`, protobuf, Tink, KSP/protobuf plugin).
- Produces:
```kotlin
interface SettingsRepository {
    val themeMode: Flow<ThemeMode>
    val dynamicColor: Flow<Boolean>
    val classReminderOffsetMinutes: Flow<Int>
    val notificationsEnabled: Flow<Boolean>
    val consentNeverShowAgain: Flow<Boolean>
    val siamikAutofillEnabled: Flow<Boolean>
    val lastAnnouncementCheckAt: Flow<Long?>
    val lastUpdateCheckAt: Flow<Long?>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setClassReminderOffsetMinutes(minutes: Int)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setConsentNeverShowAgain(never: Boolean)
    suspend fun setSiamikAutofillEnabled(enabled: Boolean)
    suspend fun setLastAnnouncementCheckAt(epochMs: Long)
    suspend fun setLastUpdateCheckAt(epochMs: Long)
}
interface CredentialCipher { fun encrypt(plaintext: String): String; fun decrypt(ciphertext: String): String? }
interface SecureCredentialStore {
    val hasCredentials: Flow<Boolean>
    suspend fun save(npm: String, password: String)
    suspend fun read(): Pair<String, String>?
    suspend fun clear()
}
```
- Produces `TinkCredentialCipher(context: Context)` backed by Android Keystore (`AndroidKeysetManager` + Tink AEAD; explicit keyset path `filesDir/keyset/eelmoo_keyset`). `SettingsRepository` defaults: `DARK`, `dynamicColor = true`, offset `15`, notifications `true` (permission still requested separately), `siamikAutofillEnabled = false`, consent false. Clamp offset to `5..60`; reject invalid in `setClassReminderOffsetMinutes` or coerce and document.
- Failure handling: `TinkCredentialCipher.decrypt` catches Tink/Keystore/IO errors and returns `null`; `SecureCredentialStore.read()` returns `null` and clears corrupt credentials when decrypt fails; no plaintext fallback. DataStore uses a `ReplaceFileCorruptionHandler` that resets settings to defaults; secure credentials reset to empty. Never crash on keystore invalidation/corrupt proto. Keyset file is excluded from backup together with the secure DataStore file.

- [x] **Step 1: Write failing tests**

`TinkCredentialCipherTest` tests with a Tink AEAD test keyset (not Android Keystore): same plaintext produces decryptable round-trip, two encryptions differ (random nonce), blank/short/long passwords round-trip, tampered ciphertext returns null, and `SecureCredentialStore` clears unreadable ciphertext. `SettingsRepositoryTest` uses a temporary DataStore/proto file: default values, each setter persists, invalid offset coerced to range, process-level flow updates. Add a test that `SecureCredentialStore` writes only ciphertext (the plaintext password does not appear in the serialized store bytes).

- [x] **Step 2: Run tests to confirm red**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.core.security.*' --tests 'id.eelmoo.app.data.SettingsRepositoryTest'`
Expected: FAIL.

- [x] **Step 3: Implement proto files, stores, cipher, and backup exclusion**

Proto fields mirror the interface. File names: `settings.preferences_pb` and `secure_credentials.preferences_pb`. Encrypt both NPM and password before writing; Base64 strings in Proto. Exclude secure file + Tink keyset from backup rules (update Task 1 XML if paths differ). Do not log credentials.

- [x] **Step 4: Run scoped tests green**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.core.security.*' --tests 'id.eelmoo.app.data.SettingsRepositoryTest'`
Expected: PASS.

**DoD:** scoped tests pass; `./gradlew :app:testDebugUnitTest :app:assembleDebug` passes; backup XML paths verified by inspection; status updated.

---

### Task 4: KRS Text Parser, PDF/Image OCR Extractor, Lecturer Extractor, Course Matcher

**Files:**
- Create: `app/src/main/java/id/eelmoo/app/data/krs/{KrsTextParser.kt,KrsOcrExtractor.kt,LecturerExtractor.kt}`
- Create: `app/src/main/java/id/eelmoo/app/data/matching/CourseMatcher.kt`
- Create fixtures: `app/src/test/resources/krs/siamik_sample.txt`, `app/src/test/resources/krs/ocr_noisy_sample.txt`
- Create tests: `app/src/test/java/id/eelmoo/app/data/krs/{KrsTextParserTest.kt,LecturerExtractorTest.kt}`, `app/src/test/java/id/eelmoo/app/data/matching/CourseMatcherTest.kt`

**Interfaces:**
- Consumes: Task 2 `KrsCourseRow`, `KrsHeader`, `KrsImportDraft`.
- Produces:
```kotlin
sealed class KrsExtractException(message: String) : Exception(message) {
    data object TooManyPages : KrsExtractException("KRS lebih dari 5 halaman")
    data object Unreadable : KrsExtractException("Berkas KRS tidak dapat dibaca")
}
object KrsTextParser { fun parse(rawText: String): KrsImportDraft }
object LecturerExtractor { fun extractLecturer(courseTitle: String): String? }
object CourseMatcher {
    fun suggest(local: List<CourseEntity>, ilmu2: List<Ilmu2CoursePayload>): List<CourseMatch>
}
data class CourseMatch(val courseId: Long, val ilmu2CourseId: Long, val confidence: Double)
interface KrsOcrExtractor { suspend fun extractText(uri: Uri): String }
class AndroidKrsOcrExtractor(context: Context) : KrsOcrExtractor
```

**Parser rules:**
- Header regexes tolerate OCR spacing: `NPM = <digits>`, `Semester= <n>`, `Nama = <name>`.
- SIAMIK row shape: `No | Kode | Nama Kuliah | SKS | Kelas | Ruang | Tanggal`; code matches `[A-Z]{2,}\d{4,}` (case-insensitive input normalized uppercase); SKS is 1–3 digits; class/room may be empty or include hyphens; timestamp column is ignored for schedule (never converted to day/time). Row name may contain spaces and wraps; join a continuation line to the previous row when it does not start a new row. Discard header/footer/unparseable lines. Return rows with `dayOfWeek/startMinutes/endMinutes/dosen = null`.
- OCR extractor: for PDF content URIs render up to 5 pages with `PdfRenderer` + `Bitmap`, run bundled ML Kit `TextRecognition` (Latin) on each, join text; throw a sealed `KrsExtractException.TooManyPages` or `.Unreadable` with Indonesian user-message mapping. For image URIs decode + downscale, run ML Kit, return text. Use `Dispatchers.IO`, close descriptors.
- Lecturer heuristic: split title on `" - "`; strip leading term segments (`TA ...`, `Semester ...`) and trailing `Kelas ...`; if segment equals/contains `MKU`, use the following segment; prefer segment containing honorific tokens (`Bu`, `Pak`, `Ibu`, `Bapak`, `Dr`, `Prof`) or `&`; return trimmed segment or `null` when uncertain. Do not return course-name-only segments.
- Matcher: tokenize normalized names (remove term/kelas/lecturer segments, lowercase, strip non-alphanum); require at least one distinctive token; suggest when overlap/Jaccard >= 0.5; return confidence sorted descending; never return a match for empty names. Ilmu2 payloads have no course code, so matching is title-token based only.

- [x] **Step 1: Write failing tests with concrete fixtures**

`KrsTextParserTest`:
```kotlin
@Test fun parsesSiamikLayoutIgnoringTimestampColumn() {
    val parsed = KrsTextParser.parse(readResource("krs/siamik_sample.txt"))
    assertEquals("SI231110", parsed.rows.first().kode)
    assertEquals("Sistem Informasi", parsed.rows.first().nama)
    assertEquals(3, parsed.rows.first().sks)
    assertNull(parsed.rows.first().dayOfWeek)
}
@Test fun toleratesNoisyOcrAndWrappedNames() { /* see ocr_noisy_sample.txt; expect two rows, no crash */ }
@Test fun ignoresUnparseableLinesAndReturnsEmptyForGarbage() { /* rows = empty */ }
```
Use fixtures:
```
NPM = 21083010001
Semester= 5
Nama = Mahasiswa Contoh
No | Kode | Nama Kuliah | SKS | Kelas | Ruang | Tanggal
1 | SI231110 | Sistem Informasi | 3 | A | G215 | 2026-08-12 09:00:00
```
`LecturerExtractorTest` asserts:
- `TA Gasal 26/27 - Bu X & Pak Y - IMK - Kelas A` → `Bu X & Pak Y`
- `TA Gasal 2026/2027 - MKU - Bu X & Bu Y - Pendidikan Bela Negara - Kelas G215` → `Bu X & Bu Y`
- `Metodologi Penelitian 2026 Gasal` → `null`
- `Dr. Budi - Basis Data` → `Dr. Budi`
`CourseMatcherTest` asserts exact name match, partial match threshold, no match for unrelated names.

- [x] **Step 2: Run tests to confirm red**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.krs.*' --tests 'id.eelmoo.app.data.matching.*'`
Expected: FAIL.

- [x] **Step 3: Implement parser, lecturer extractor, matcher, OCR extractor**

Implement pure Kotlin parser/extractor/matcher first; then the Android OCR extractor. Add ML Kit bundled Latin artifact in Task 1 catalog if not already present. Ensure `KrsOcrExtractor` is thin and can be faked in tests.

- [x] **Step 4: Run scoped tests green**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.krs.*' --tests 'id.eelmoo.app.data.matching.*'`
Expected: PASS.

**DoD:** scoped tests pass; `./gradlew :app:testDebugUnitTest :app:assembleDebug` passes; fixtures committed; status updated.

---

### Task 5: Notification Channels, Reminder Planner/Workers, Glance Widget

**Files:**
- Create: `app/src/main/java/id/eelmoo/app/core/notifications/{NotificationChannels.kt,NotificationPublisher.kt,ReminderPlanner.kt,ReminderScheduler.kt,ReminderWorker.kt}`
- Create: `app/src/main/java/id/eelmoo/app/widget/{WidgetData.kt,WidgetDataProvider.kt,EelmooWidget.kt,EelmooWidgetReceiver.kt,WidgetUpdater.kt}`
- Create: `app/src/main/res/values/strings_core.xml`, `app/src/main/res/drawable/ic_stat_eelmoo.xml`, `app/src/main/res/xml/eelmoo_widget_info.xml`
- Modify: `app/src/main/AndroidManifest.xml` (receiver, service/worker declarations as needed), `AppContainer.kt`
- Create tests: `app/src/test/java/id/eelmoo/app/core/notifications/ReminderPlannerTest.kt`, `app/src/test/java/id/eelmoo/app/widget/WidgetDataTest.kt`

**Interfaces:**
- Consumes: Tasks 1, 2, 3; `SettingsRepository`, `CourseRepository`, `DeadlineRepository`, `SemesterRepository`.
- Produces:
```kotlin
interface AnnouncementNotifier { fun notify(announcement: AnnouncementEntity) }
interface ReminderScheduler {
    fun rebuildAll()
    fun scheduleForDeadline(deadline: DeadlineEntity, now: Long)
    fun cancelForDeadline(deadlineId: Long)
}
object ReminderPlanner {
    fun nextClassReminder(now: Long, slot: ScheduleItem, offsetMinutes: Int, zone: ZoneId = ZoneId.systemDefault()): Long?
    fun deadlineReminderAt(now: Long, dueAt: Long): Long?
    fun deadlineOverdueAt(now: Long, dueAt: Long): Long
}
data class WidgetData(val nextClass: WidgetClass?, val nearestDeadline: WidgetDeadline?)
data class WidgetClass(val courseName: String, val time: String, val room: String)
data class WidgetDeadline(val title: String, val dueLabel: String, val overdue: Boolean)
```
- Channels: `kelas` ("Pengingat Kelas"), `tenggat` ("Tenggat Tugas"), `pengumuman` ("Pengumuman & Pembaruan"). All strings in `strings_core.xml` (not `strings.xml`); prefix Worker 1 resource names (`notif_*`, `widget_*`, `work_*`) so they never collide with Worker 2's `strings.xml` keys.
- Planner rules: class slots use Indonesian day numbers 1..7; next occurrence for a slot is today if `now < slotStartToday - offset` else the next matching weekday in the next 7 days; never schedule in the past; deadline reminder = `null` when `dueAt <= now`, otherwise `max(now + 60_000, dueAt - 24h)`; overdue = `dueAt` when `dueAt > now`, otherwise `now + 60_000`; unique work names include deadline/slot+occurrence; workers reschedule the next occurrence; only active semester (caller filters).
- `ReminderScheduler.rebuildAll()` cancels/re-enqueues class works for active semester and non-done deadlines; call from app start, semester activation, course/slot/deadline mutations, and a periodic safety worker.
- `NotificationPublisher` posts notification with channel, `PendingIntent` to `MainActivity` using `EelmooDestinations.EXTRA_DESTINATION`/`EelmooDestinations.*`, unique notification IDs; no credentials in text. Request `POST_NOTIFICATIONS` in UI (Task 7/11), not here. Widget tap uses the same destination constants.
- Widget: `EelmooWidget` (Glance) compact + medium; shows next class today and nearest active deadline; empty strings `"Tidak ada kelas lagi hari ini"`, `"Tidak ada tenggat terdekat"`, overdue `"Terlambat"`; tapping launches `MainActivity`; update via `WidgetUpdater.updateAll()` after repository changes and on periodic work. Widget reads only active semester.
- Register `EelmooWidgetReceiver` in manifest with widget metadata; add periodic widget refresh to WorkManager.

- [x] **Step 1: Write failing tests**

`ReminderPlannerTest` (zone `Asia/Jakarta`, fixed `now`):
```kotlin
@Test fun nextClassTodayUsesOffset() { /* 08:00 slot, now 07:30, offset 15 → trigger 07:45 today */ }
@Test fun nextClassWrapsToNextWeekWhenTodayPassed() { /* now after offset → same weekday next week, not past */ }
@Test fun deadlineReminderNeverSchedulesInPast() { /* dueAt in 5 min → now+60s, not past */ }
@Test fun deadlineInPastSchedulesOnlyOverdue() { /* dueAt in past → reminder null; overdue now+60s */ }
@Test fun overdueWorkerCanRunWhenDue() { /* dueAt in past → now+60s */ }
```
`WidgetDataTest`: no classes today → empty message data; upcoming class selected; overdue deadline true; done deadline excluded (caller/provider test with fake repo); nearest deadline chosen by dueAt.

- [x] **Step 2: Run tests to confirm red**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.core.notifications.*' --tests 'id.eelmoo.app.widget.*'`
Expected: FAIL.

- [x] **Step 3: Implement channels, planner, workers, publisher, Glance widget**

Implement pure planner and widget data first; then WorkManager wiring in `EelmooApp`/`AppContainer`. Call `NotificationChannels.create(applicationContext)` at app start. Ensure `RemoteRefreshWorker` is added in Task 6; do not implement remote poll here. Add `POST_NOTIFICATIONS` UI hook request later.

- [x] **Step 4: Run scoped tests green**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.core.notifications.*' --tests 'id.eelmoo.app.widget.*'`
Expected: PASS.

- [x] **Step 5: Device smoke**

Build/install; on device, use `adb shell cmd notification list` or a debug trigger (if no UI yet) to verify channels exist after app launch; verify widget can be added manually on the launcher. Report results in status.

**DoD:** scoped tests pass; `./gradlew :app:testDebugUnitTest :app:assembleDebug` passes; channels exist on device; status updated.

---

### Task 6: Remote JSON Contracts, Sync, Update/Announcement/Roadmap Logic, Daily WorkManager

**Files:**
- Create: `app/src/main/java/id/eelmoo/app/data/remote/{RemoteConfig.kt,RemoteModels.kt,RemoteJsonParser.kt,RemoteDataClient.kt,RemoteSyncResult.kt}`
- Create: `app/src/main/java/id/eelmoo/app/data/repository/{RemoteSyncRepository.kt,AnnouncementRepositoryImpl.kt,RoadmapRepositoryImpl.kt,UpdateRepository.kt}`
- Create: `app/src/main/java/id/eelmoo/app/work/{RemoteRefreshWorker.kt,PeriodicReminderWorker.kt}`
- Modify: `app/src/main/java/id/eelmoo/app/AppContainer.kt`, `EelmooApp.kt`, `app/src/main/AndroidManifest.xml` if needed
- Create tests: `app/src/test/java/id/eelmoo/app/data/remote/{RemoteJsonParserTest.kt,RemoteSyncRepositoryTest.kt,RoadmapProdiMatcherTest.kt}`

**Interfaces:**
- Consumes: Tasks 2, 3, 5; `AnnouncementNotifier`; `AnnouncementDao`, `RoadmapDao`, `AppMetaDao`, `SettingsRepository`; produces `RemoteDataSource`/`RemoteDataClient`.
- Produces:
```kotlin
object RemoteConfig {
    const val BASE_URL = "https://raw.githubusercontent.com/Alfar0nt/Eelmoo/main/data"
    const val UPDATES_URL = "$BASE_URL/updates.json"
    const val ANNOUNCEMENTS_URL = "$BASE_URL/announcements.json"
    const val ROADMAP_URL = "$BASE_URL/academic_roadmap.json"
}
@Serializable data class UpdatesDto(
    @SerialName("latest_version_code") val latestVersionCode: Int,
    @SerialName("latest_version_name") val latestVersionName: String,
    @SerialName("min_supported_version_code") val minSupportedVersionCode: Int,
    @SerialName("apk_url") val apkUrl: String,
    @SerialName("changelog_id") val changelogId: String,
)
@Serializable data class AnnouncementsDto(val announcements: List<RemoteAnnouncementDto>)
@Serializable data class RemoteAnnouncementDto(
    val id: String, val type: String = "info", val title: String, val body: String,
    @SerialName("published_at") val publishedAt: String,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("action_url") val actionUrl: String? = null,
    val action: RemoteActionDto? = null,
)
@Serializable data class RemoteActionDto(
    val type: String,
    @SerialName("academic_year") val academicYear: String? = null,
    val term: String? = null,
    val semester: Int? = null,
)
@Serializable data class RoadmapDto(val prodi_list: List<ProdiDto>)
@Serializable data class ProdiDto(
    val prodi_id: String, val prodi_name: String, val milestones: List<MilestoneDto>,
)
@Serializable data class MilestoneDto(val type: String, val semester_range: String, val summary: String)
data class RemoteSyncResult(val updates: UpdateCheck, val newAnnouncements: List<AnnouncementEntity>, val roadmapCount: Int)
sealed interface UpdateCheck { data object None : UpdateCheck; data class Optional(val updates: UpdatesDto) : UpdateCheck; data class Blocking(val updates: UpdatesDto) : UpdateCheck }
interface RemoteDataSource {
    suspend fun fetchUpdates(): UpdatesDto
    suspend fun fetchAnnouncements(): AnnouncementsDto
    suspend fun fetchRoadmap(): RoadmapDto
}
class RemoteDataClient(private val http: OkHttpClient, private val json: Json) : RemoteDataSource {
    override suspend fun fetchUpdates(): UpdatesDto
    override suspend fun fetchAnnouncements(): AnnouncementsDto
    override suspend fun fetchRoadmap(): RoadmapDto
}
object RemoteJsonParser {
    fun parseUpdates(raw: String): UpdatesDto
    fun parseAnnouncements(raw: String): AnnouncementsDto
    fun parseRoadmap(raw: String): RoadmapDto
    fun validActionOrNull(action: RemoteActionDto?): RemoteActionDto?
}
class RemoteSyncRepository(
    private val client: RemoteDataSource, private val announcementRepository: AnnouncementRepository,
    private val roadmapDao: RoadmapDao, private val settings: SettingsRepository,
    private val notifier: AnnouncementNotifier, private val updateRepository: UpdateRepository,
) { suspend fun refresh(now: Long = System.currentTimeMillis()): RemoteSyncResult }
class UpdateRepository(private val appMetaDao: AppMetaDao) {
    fun decide(updates: UpdatesDto, currentVersionCode: Int = BuildConfig.VERSION_CODE): UpdateCheck
    suspend fun save(updates: UpdatesDto)
    fun observe(currentVersionCode: Int = BuildConfig.VERSION_CODE): Flow<UpdateCheck>
}
```
- `Json` config: `ignoreUnknownKeys = true`, `isLenient = false`, `coerceInputValues = false`, `explicitNulls = false`.
- `RemoteDataClient`: production URLs must be HTTPS; reject redirects (or validate final URL remains HTTPS/data path); cap response body at 256 KiB; OKHttp connect 10s/read 15s; no auth/cookies. `action_url` is stored only when `https://`; never auto-opened—only opened through external browser on explicit tap. `RemoteSyncRepository.refresh` calls `updateRepository.save` for a valid updates payload before returning `UpdateCheck`; failed update fetch leaves the cached update decision unchanged.
- Parser/allowlist rules:
  - `validActionOrNull`: only `type == "start_new_semester"`, `academic_year` matches `^\d{4}/\d{4}$`, `term` exactly `"Ganjil"` or `"Genap"`, `semester` `1..14`; invalid action becomes `null` but the announcement stays valid.
  - `published_at`/`expires_at`: ISO-8601 parse; expired announcements are not inserted/visible and do not notify. Unknown fields ignored.
  - `updates`: validate `min_supported_version_code <= latest_version_code`; if invalid, ignore payload; `apk_url` must be `https://` else ignore the payload. `UpdateRepository.save` persists the last valid `UpdatesDto` JSON in `AppMetaEntity` key `last_updates_json`; `observe` maps it through `decide` and emits `None` before any valid cache. `UpdateCheck` compares BuildConfig.VERSION_CODE: blocking if min > current; optional if latest > current; else none.
  - Announcements: ignore blank ids; `AnnouncementRepositoryImpl` is the single writer; ignore expired rows; `upsertFromRemote` inserts new by id, sets `notified = true`, returns only newly unexpired rows for notification; new announcements with a valid action get `promptState = PENDING`; existing notification flags/prompt state preserved. `RemoteSyncRepository` delegates to `AnnouncementRepository.upsertFromRemote` and notifies only the returned new rows. `lastAnnouncementCheckAt` is stored in `SettingsRepository` only.
  - Roadmap: upsert prodi and milestones; generate stable `RoadmapMilestoneEntity.id = "${prodiId}:${sortOrder}"`; `observeMilestones(prodi)` normalizes `prodi` case-insensitive/trim, maps `"Sistem Informasi"` → `sistem-informasi`; if no rows show empty.
  - `RemoteSyncRepository.refresh`: fetch each endpoint independently; a failure on one endpoint returns last-good/cached data and does not fail the whole refresh; never throw raw network exceptions to UI; store `lastUpdateCheckAt`/`lastAnnouncementCheckAt` on success. No credentials/cookies attached.
- `RemoteRefreshWorker`: `CoroutineWorker`; calls `refresh`; posts notifications via `AnnouncementNotifier`; unique periodic work `eelmoo_remote_refresh` every 24h with network constraint; `PeriodicReminderWorker` every 12h calls `ReminderScheduler.rebuildAll()`; enqueue in `EelmooApp` with `ExistingPeriodicWorkPolicy.UPDATE`. Manual refresh UI will call `container.remoteSyncRepository.refresh(now)`.

- [x] **Step 1: Write failing tests**

`RemoteJsonParserTest`:
```kotlin
@Test fun parsesAnnouncementsAndKeepsOnlyValidSemesterActions() {
    /* valid action -> action retained; unknown action type -> null; bad year/term/semester -> null; announcement retained */
}
@Test fun ignoresUnknownFieldsAndParseErrorLeavesCallerLastGood() { /* malformed JSON throws IllegalArgumentException or returns Result failure; no partial row */ }
@Test fun rejectsNonHttpsApkUrl() { /* parser/remote check rejects; UpdateCheck.None */ }
```
`RemoteSyncRepositoryTest` with fake `RemoteDataSource`, fake `AnnouncementRepository`/`RoadmapDao`/`UpdateRepository`/notifier:
- new unexpired announcement once → one notification; second sync → no duplicate notification.
- expired announcement → no insertion/notification.
- invalid action → no pending prompt; valid action → `PENDING`.
- one endpoint fails → other endpoints still sync; previous cache retained.
- `UpdateRepository.decide`: current=1/min=2 → Blocking; latest=2 → Optional; equal → None. `save` + `observe` emits the cached decision after a valid payload; malformed cached JSON emits `None` without crash.
- `RemoteDataClient` is tested with `MockWebServer` for HTTPS/HTTP URL handling and malformed responses; repository tests use `FakeRemoteDataSource`.
`RoadmapProdiMatcherTest`: `"Sistem Informasi"`, `" sistem informasi "` resolve to `sistem-informasi`; unknown prodi → empty; `informatika` resolves.

- [x] **Step 2: Run tests to confirm red**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.remote.*'`
Expected: FAIL.

- [x] **Step 3: Implement remote layer and workers**

Implement DTOs, `RemoteJsonParser`, `RemoteDataClient` with OkHttp timeouts (e.g. connect 10s/read 15s), repositories, workers, scheduler registration, and `AppContainer` wiring. `data/*.json` is Worker 1-owned and is edited in Task 1 only; if a fixture mismatch is found in Task 6, report it to the Planner instead of editing Worker 2 paths.

- [x] **Step 4: Run scoped tests green**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.remote.*'`
Expected: PASS.

- [x] **Step 5: Device/network smoke**

Run app on device; trigger `RemoteRefreshWorker` once via a debug-only method or WorkManager test; verify announcements/roadmap parse and no crash without network. If remote URL is not yet reachable in the test environment, report that and verify parser tests only.

**DoD:** scoped tests pass; full unit test + assembleDebug pass; scheduler registered; status updated.

---

## Worker 2 — UI, Portal, Device Verification

### Task 0: FigCraft UI Prototype (Design Gate, No Wiring)

**Owner:** Worker 2; may start immediately after plan approval, in parallel with Worker 1 Task 1. No Compose/code/wiring and no repo file edits outside `design/**`. Do not edit `.ai/IMPLEMENTATION-PLAN.md`, `docs/*`, or `README.md`.

**Deliverables in `design/eelmoo-ui-prototype/`:**
- `eelmoo-ui-prototype.figcraft` — FigCraft document with one page per prototype section, phone frames `390 × 844`, dark-first Material 3 direction (plus a light variant of Beranda if inexpensive).
- `screens/beranda.png`, `screens/jadwal.png`, `screens/portal.png`, `screens/akademik.png`, `screens/krs-import.png`, `screens/semester-wizard.png`, `screens/consent.png` — PNG exports from FigCraft.
- `tokens.md` — color roles, type scale, spacing/radius, component inventory; no implementation code.

**Screens and content (Indonesian copy, design from the approved spec):**
1. **Beranda:** offline banner `"Mode Offline — menampilkan data tersimpan"`, next-class card, deadline card with `"Tandai selesai"`, announcements section, bottom nav (Beranda/Jadwal/Portal/Akademik), pull-to-refresh affordance.
2. **Jadwal:** weekly list Senin–Minggu with today highlighted, course time/room/lecturer, `"Jadwal belum diatur"` empty state, `"Impor KRS"` and `"Tarik KRS dari SIAMIK"` entry points, archive selector.
3. **Portal:** segmented `Ilmu2 | SIAMIK`, slim toolbar, WebView placeholder, `"Sinkronkan Ilmu2"`, `"Tarik KRS dari SIAMIK"`/`"Ambil Profil"`, `"Ingat NPM & Password"` menu, plus consent dialog state with `"Jangan tampilkan lagi"`.
4. **Akademik:** profile summary, active semester card (`Tahun Akademik`, `Ganjil/Genap`, `Semester ke-N`), `"Mulai Semester Baru"`, `"Arsip Semester"`, roadmap PKL/KKN/Magang entry, `"Pengaturan"`.
5. **KRS Import:** editable confirmation rows with `kode`, `nama`, `sks`, `kelas`, `ruang`, `dosen`, `hari`, `jam mulai`, `jam selesai`; add/remove; `"X baru, Y diperbarui"` summary; save/back actions.
6. **Semester Wizard:** target form (`Tahun Akademik`, `Ganjil/Genap`, `Semester`), archive-only confirmation copy, post-wizard checklist `"Impor/Tarik KRS"` and `"Sinkronkan Ilmu2"`; include a `"Nanti"`/`"Mulai Semester Baru"` announcement popup variant.
7. **Settings/Consent:** theme (`Gelap` default/`Terang`/`Sistem`), dynamic color, class reminder offset, notification permission state, `"Ingat NPM & Password"` toggle, consent notice.

**Rules:** use FigCraft MCP (`figcraft` document/commands/batch/screenshot/export) and the installed design skills (`impeccable`, `apple-design`, `frontend-design`, `material-3`, `mobile-app-ui-design`, `android-design-guidelines`). Do not build Compose, assets, or ViewModels. Do not use real credentials. After finishing, export PNGs and report the FigCraft document path, screenshot paths, and any design decisions/risks in the Worker 2 status block. The Planner shows the exports to the user; **Task 7/9/10/11 UI implementation starts only after the user reviews this prototype**.

**DoD:** FigCraft document exists and is exportable; all seven PNGs exist under `design/eelmoo-ui-prototype/screens/`; no code files changed; status updated with paths and a concise design summary.

**Selected final reference (user decision):** direction **B — Malam** plus light mode, expanded to 9 screens, in `design/eelmoo-ui-b/` (`eelmoo-ui-b.figcraft`, `screens/*.png`, `tokens.md`, `README.md`). The first prototype and A/C options are historical only. No UI wiring required for the prototype.

### Task 7: Design System, Theme, Navigation Shell, Beranda, Settings, Offline Banner

**Prerequisite gate:** Task 0 prototype approved by user, plus Tasks 1, 2, 3, 5, 6 merged. Worker 2 may do Task 8 (Spike 0) after Task 1 while waiting for this gate.

**Files:**
- Create: `app/src/main/java/id/eelmoo/app/ui/theme/{Theme.kt,Color.kt,Type.kt,Shape.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/app/{EelmooApp.kt,AppViewModel.kt,AppViewModelFactory.kt,EelmooNav.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/components/{EelmooComponents.kt,OfflineBanner.kt,EmptyState.kt,StatusPill.kt,SectionHeader.kt}` (split files if large)
- Create: `app/src/main/java/id/eelmoo/app/ui/home/{BerandaScreen.kt,BerandaViewModel.kt,BerandaUiState.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/settings/{SettingsScreen.kt,SettingsViewModel.kt}`
- Modify: `app/src/main/java/id/eelmoo/app/MainActivity.kt`
- Create: `app/src/main/res/values/strings.xml` (all UI strings; keep `app_name`), optionally `app/src/main/res/values/colors.xml`
- Create tests: `app/src/test/java/id/eelmoo/app/ui/home/BerandaViewModelTest.kt`, `app/src/test/java/id/eelmoo/app/ui/settings/SettingsViewModelTest.kt`

**Interfaces:**
- Consumes: `AppContainer`, `SettingsRepository`, `SemesterRepository`, `CourseRepository`, `DeadlineRepository`, `ProfileRepository`, `AnnouncementRepository`, `ConnectivityObserver`, `ReminderScheduler`, `ThemeMode`.
- Produces: root `@Composable fun EelmooApp(container: AppContainer)`, `@Composable fun EelmooTheme(mode: ThemeMode, dynamicColor: Boolean, content: @Composable () -> Unit)`, navigation routes with destinations `Beranda`, `Jadwal`, `Portal`, `Akademik`, plus detail routes.
- `BerandaUiState`: next class today, nearest deadline (with overdue flag), active announcements, offline flag, profile prompt; derived from flows. Empty state copy must be Indonesian.
- Settings includes: Theme (`Gelap` default, `Terang`, `Sistem`), `Warna dinamis` (Android 12+), `Pengingat kelas` offset 5–60 with `Simpan`/slider, `Aktifkan notifikasi` (triggers `POST_NOTIFICATIONS` permission request on API 33+), `Ingat NPM & Password` toggle, `Ambil dari SIAMIK` hint, `Jangan tampilkan lagi` only in consent dialog. Credential save/clear delegates to `SecureCredentialStore` and only after consent.
- Offline banner exact text: `"Mode Offline — menampilkan data tersimpan"` when offline; never blocks local data. Connectivity comes from `ConnectivityObserver`; no blocking network on startup.
- Deadline actions: nearest/upcoming deadlines show `"Tandai selesai"`; toggling calls `DeadlineRepository.setDone` and `ReminderScheduler.cancelForDeadline`/rebuild; completed deadlines are excluded from overdue state/alerts. The same action is available on the deadline detail/list used by Beranda.
- Read the local design skills named in Global Constraints before writing screens; ensure 48dp touch targets, content descriptions, no color-only status, edge-to-edge insets.

- [x] **Step 1: Write failing ViewModel tests**

`BerandaViewModelTest` with fake repositories:
```kotlin
@Test fun offlineBannerStateIsTrueWhenConnectivityOffline() { /* state.offline == true */ }
@Test fun nextClassAndNearestDeadlineComeFromActiveSemesterOnly() { /* archived semester data ignored; overdue flag set */ }
@Test fun emptyStatesUseIndonesianCopy() { /* next class null -> "Tidak ada kelas lagi hari ini" */ }
@Test fun tandaiSelesaiCallsSetDoneAndCancelsDeadlineReminder() { /* fake repo records done=true; fake scheduler records cancel */ }
```
`SettingsViewModelTest`: default dark mode; setting theme emits `LIGHT`; offset coerces 5..60; disabling autofill clears remembered credential store (verify fake call); enabling autofill without consent does not save.

- [x] **Step 2: Run tests to confirm red**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.home.*' --tests 'id.eelmoo.app.ui.settings.*'`
Expected: FAIL.

- [x] **Step 3: Implement theme, root shell, Beranda, Settings**

- `MainActivity`: `enableEdgeToEdge()`, set `EelmooApp(container)` as content, collect settings theme at root, apply dynamic color on API 31+; dark default.
- Bottom navigation 4 tabs, icon + Indonesian labels; preserve scroll state; system back behavior.
- Root `AppViewModel` collects `settingsRepository` + connectivity; root `Scaffold` shows `OfflineBanner` as a subtle top banner.
- Beranda: next class card, deadline card, announcements section, pull-to-refresh hook calling `remoteSyncRepository.refresh(now)` (if Task 6 ready), empty states and `Lihat semua`/`Pengaturan` actions. Do not implement semester wizard here.
- Settings: all controls; `POST_NOTIFICATIONS` launch using `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`; if denied show a banner/link to app notification settings.
- All visible strings in `strings.xml`; no English text.
- Keep Task 7 scope to shell/home/settings; do not implement Portal, KRS import, semester wizard, or announcement/update root overlays in this task. Task 11 owns adding those overlays/state to `EelmooApp`/`AppViewModel`; Task 7 leaves the root composable clean.
- `MainActivity` reads `EelmooDestinations.EXTRA_DESTINATION` and supplies the initial tab to `EelmooApp`; also handle `onNewIntent` for notification taps while the activity is alive.

- [x] **Step 4: Run tests and build**

Run:
```bash
./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.home.*' --tests 'id.eelmoo.app.ui.settings.*'
./gradlew :app:assembleDebug
```
Expected: PASS.

- [x] **Step 5: Device UI smoke**

Install on `TOGQ9PRWPVGMDIL7`; verify dark default, 4 tabs navigate, offline banner text when airplane mode/network off, no crash on cold start. Capture screenshot with `adb exec-out screencap -p > /tmp/eelmoo-shell.png`; inspect via `android layout` or `adb shell uiautomator dump`; report in status.

**DoD:** scoped tests pass; assembleDebug passes; device smoke evidence (screenshot/layout summary) reported; status updated.

---

### Task 8: Spike 0 — Ilmu2 Google SSO in Real WebView

**Prerequisite gate:** Task 1 merged. Run before Task 10 portal CSS polish.

**Files:**
- Create: `app/src/debug/java/id/eelmoo/app/Spike0Activity.kt`
- Create: `app/src/debug/AndroidManifest.xml` (debug-only activity; `exported=false`; no release impact)
- Do not commit credentials or real session cookies.

**Behavior:**
- Minimal `WebView` loading `https://ilmu2.upnjatim.ac.id/login/index.php`, default Android WebView UA, JS/cookies/DOM storage enabled, mixed content blocked. Log status/URL/console to Logcat tag `EelmooSpike0` with no credentials. Provide visible status text (`URL`, `HTTP status`, `last error`) for the user.
- Steps: experiment 1 Google SSO via WebView; if it fails (`403: disallowed_useragent` or equivalent), experiment 2 CAS SSO via `https://sso.upnjatim.ac.id/cas/login`; if CAS lands authenticated in WebView, use CAS as fallback; experiment 3 Chrome-like UA override in WebView (document risk); only then experiment 4 Chrome Custom Tabs fallback, recording that Custom Tabs cookies are isolated so authenticated WebView/DOM sync is disabled in that branch.
- The user performs manual login with `scrcpy` visible; worker may start/stop app, install, and capture logs with:
```bash
ADB=/mnt/d/Dhata/Down/scrcpy-win64-v5.2/adb.exe
"$ADB" -s TOGQ9PRWPVGMDIL7 install -r "$(wslpath -w app/build/outputs/apk/debug/app-debug.apk)"
"$ADB" -s TOGQ9PRWPVGMDIL7 shell am start -n id.eelmoo.app/.Spike0Activity
"$ADB" -s TOGQ9PRWPVGMDIL7 logcat -d -s EelmooSpike0
```
- Record exact URL, HTTP status, error/console message, and selected path in `.ai/STATUS.md` under Worker 2. The Planner writes `docs/spike-0-ilmu2-sso.md` from this evidence and updates the design if needed.
- **DoD:** evidence recorded; selected login path known; no credentials in logs; status updated. Do not move to portal CSS polish until Planner confirms the selected path.

---

### Task 9: Jadwal, Weekly Schedule Editing, KRS Import Confirmation, Pairing UI

**Prerequisite gate:** Tasks 2 and 4 merged; Task 3 for settings/consent; Task 7 for shell/navigation.

**Files:**
- Create: `app/src/main/java/id/eelmoo/app/ui/schedule/{ScheduleScreen.kt,ScheduleViewModel.kt,ScheduleUiState.kt,ScheduleEditorScreen.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/krs/{KrsImportScreen.kt,KrsImportViewModel.kt,KrsImportUiState.kt,KrsPairingDialog.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/schedule/ScheduleValidation.kt` (pure validation for day/time)
- Modify: `app/src/main/java/id/eelmoo/app/ui/app/EelmooNav.kt` (register routes; coordinate with Task 7 file ownership)
- Create tests: `app/src/test/java/id/eelmoo/app/ui/schedule/ScheduleValidationTest.kt`, `app/src/test/java/id/eelmoo/app/ui/krs/KrsImportViewModelTest.kt`

**Interfaces:**
- Consumes: `CourseRepository`, `KrsDraftStore`, `KrsOcrExtractor`, `KrsTextParser`, `CourseMatcher`, `SemesterRepository`, `ScheduleItem`.
- Produces: `@Composable fun ScheduleScreen(...)`, `@Composable fun KrsImportScreen(...)`; `ScheduleViewModel` exposes `StateFlow<ScheduleUiState>`; `KrsImportViewModel` exposes `StateFlow<KrsImportUiState>` with `rows`, `header`, `added`, `updated`, `error`, `saved`, `pairingSuggestions`.
- Confirmation screen: every parsed KRS row is editable; fields as design (`kode`, `nama`, `sks`, `kelas`, `ruang`, `dosen`, `hari`, `jam mulai`, `jam selesai`); add/remove; visible validation; no save before confirm. Show `"X baru, Y diperbarui"` after save; keep parse errors on the edit screen.
- Schedule validation: if any time is present, day + start + end must be present and `0 <= start < end <= 1439`; day `1..7`; empty schedule allowed. New course with no schedule shows `"Jadwal belum diatur"`; schedule can be added/edited later.
- Entry points: Jadwal empty state, Akademik “Impor KRS”, Portal SIAMIK “Tarik KRS dari SIAMIK” (via `KrsDraftStore` + navigation). File picker supports PDFs (`OpenDocument` with `application/pdf`) and images (`PickVisualMedia`/`GetContent`); call `KrsOcrExtractor`, parse, put draft in `KrsDraftStore`, navigate to confirmation. Show Indonesian error on `KrsExtractException.TooManyPages` / `.Unreadable`.
- Pairing: after save, if Ilmu2 cache exists, show suggested matches via `CourseMatcher`; user confirms; matched `ilmuCourseId` is stored; lecturer fills only when blank. Do not show pairing when cache empty.
- Weekly screen: group by Senin–Minggu, today highlighted, show time/course/room/lecturer; manual add/edit/delete course/slot; archive read-only selector; no “Tandai selesai” on schedule (that belongs to deadlines).
- UI strings all Indonesian; read design skills. Do not implement Portal WebView in this task; only the Portal entry stub hooking `KrsDraftStore` can navigate to confirmation (Task 10 supplies the extraction).

- [x] **Step 1: Write failing tests**

`ScheduleValidationTest`:
```kotlin
@Test fun startMustBeBeforeEnd() { assertFalse(validSchedule(day = 1, start = 600, end = 600)) }
@Test fun incompleteTimeIsRejected() { assertFalse(validSchedule(day = 1, start = 600, end = null)) }
@Test fun emptyScheduleIsAllowed() { assertTrue(validSchedule(null, null, null)) }
```
`KrsImportViewModelTest` with fake `KrsOcrExtractor` and fake `CourseRepository`:
```kotlin
@Test fun parsedRowsLandInDraftWithoutSaving() { /* repository.saveCalls == 0 */ }
@Test fun saveCallsImportCoursesAndReportsCounts() { /* result "1 baru, 1 diperbarui" */ }
@Test fun parseErrorKeepsDraftEditable() { /* error shown; rows still present */ }
```
- [x] **Step 2: Run tests to confirm red**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.schedule.*' --tests 'id.eelmoo.app.ui.krs.*'`
Expected: FAIL.

- [x] **Step 3: Implement schedule and KRS screens/ViewModels**

Implement pure validation first, then ViewModels, then Compose. Use `rememberLauncherForActivityResult` for pickers; request persistable permissions where required. Keep file read in IO dispatcher. Reuse `KrsDraftStore` so Portal can navigate. Respect `CourseRepository` ownership; do not duplicate import logic in ViewModel.

- [x] **Step 4: Run scoped tests and build**

Run:
```bash
./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.schedule.*' --tests 'id.eelmoo.app.ui.krs.*'
./gradlew :app:assembleDebug
```
Expected: PASS.

- [x] **Step 5: Device smoke**

Install; navigate to Jadwal; manually add a course/slot; edit time; delete; open KRS import from Jadwal and verify confirmation screen (use a fixture PDF/image if available, otherwise verify empty/permission errors); report screenshot/layout evidence.

**DoD:** scoped tests pass; build passes; device smoke verified; status updated.

---

### Task 10: Portal WebView, Origin Guard, Bridge, Injection, Autofill, SIAMIK/Ilmu2 Extraction

**Prerequisite gate:** Tasks 2 and 4 merged; Task 8 result known; Task 7 navigation available.

**Files:**
- Create: `app/src/main/java/id/eelmoo/app/portal/{PortalOriginGuard.kt,PortalPayloadValidator.kt,PortalBridge.kt,PortalInjection.kt,SiamikAutofillScript.kt,Ilmu2PayloadModels.kt,SiamikPayloadModels.kt}`
- Create assets: `app/src/main/assets/portal/{siamik_theme.css,ilmu2_theme.css,ilmu2_extract.js,siamik_extract.js}` (JavaScript must be plain, no remote URLs)
- Create: `app/src/main/java/id/eelmoo/app/ui/portal/{PortalScreen.kt,PortalWebView.kt,PortalViewModel.kt,PortalUiState.kt,ConsentDialog.kt}`
- Modify: `app/src/main/java/id/eelmoo/app/ui/app/EelmooNav.kt` (route registration)
- Create tests: `app/src/test/java/id/eelmoo/app/portal/{PortalOriginGuardTest.kt,PortalPayloadValidatorTest.kt,SiamikAutofillScriptTest.kt}`
- Create fixtures: `app/src/test/resources/portal/{siamik_login.html,siamik_krs.html,siamik_profile.html,ilmu2_courses.html,ilmu2_calendar.html}` (saved non-sensitive HTML shapes or JSON payloads)

**Interfaces:**
- Consumes: `AppContainer`, `SettingsRepository`, `SecureCredentialStore`, `KrsDraftStore`, `ProfileDraftStore`, `KrsOcrExtractor` not needed here, `CourseRepository`, `Ilmu2SyncRepository`, `DeadlineRepository`, `RemoteSyncRepository` if pull-to-refresh is wired.
- Produces:
```kotlin
object PortalOriginGuard {
    fun isAllowed(url: String?): Boolean
    fun isSiamikLogin(url: String?): Boolean
    fun isIlmu2(url: String?): Boolean
    fun isSiamik(url: String?): Boolean
    fun isNavigationAllowed(url: String?, tab: PortalTab): Boolean
    fun injectionKind(url: String?): InjectionKind?
}
enum class PortalTab { ILMU2, SIAMIK }
enum class InjectionKind { ILMU2_THEME, ILMU2_EXTRACT, SIAMIK_THEME, SIAMIK_EXTRACT, SIAMIK_AUTOFILL }
data class PortalPayload(val type: PayloadType, val json: String)
enum class PayloadType { ILMU2_COURSES, ILMU2_DEADLINES, SIAMIK_KRS, SIAMIK_PROFILE, SYNC_ERROR }
object PortalPayloadValidator {
    fun parse(type: String, json: String, pageUrl: String?): PortalPayload?
}
object SiamikAutofillScript {
    fun build(npm: String, password: String, nonce: String): String
}
```
- Host/URL rules (exact):
  - `isAllowed`: only `https`, `userInfo == null`, no fragment, and host exactly `ilmu2.upnjatim.ac.id` or `siamik.upnjatim.ac.id`; reject `http`, subdomain/suffix tricks, credentials in URL, and unknown hosts. Allow navigation separately for `sso.upnjatim.ac.id` and `accounts.google.com` in the Ilmu2 WebView; never inject there.
  - `isNavigationAllowed(url, tab)`: Ilmu2 tab allows exact `ilmu2.upnjatim.ac.id`, `sso.upnjatim.ac.id` (CAS), and `accounts.google.com` over HTTPS; SIAMIK tab allows only exact `siamik.upnjatim.ac.id`; everything else opens externally and is rejected. `sso`/Google pages never get injection/autofill.
  - `isSiamikLogin`: exactly `https://siamik.upnjatim.ac.id/html/siamik/login2023.asp` with empty query and no fragment; reject path suffix, extra query params, other hosts/paths.
  - `injectionKind`: Ilmu2 host/path → theme + extract; SIAMIK host/path → theme + extract; exact login page → autofill only when credentials + `siamikAutofillEnabled`; never other pages.
  - `PortalPayloadValidator`: type must match both current page host and, for SIAMIK, exact path: `SIAMIK_KRS` only when page URL path is exactly `/html/siamik/cetakKRS.asp`; `SIAMIK_PROFILE` only when path is exactly `/html/siamik/main2.asp`; `ILMU2_*` only on Ilmu2 host; `SYNC_ERROR` only on allowlisted portal pages; max JSON size 64 KiB; reject malformed JSON; unknown type or stale page path → null.
- Bridge:
  - JS interface name `EelmooBridge`; single method `onPayload(type: String, json: String)`. Native `PortalBridge` posts to main thread, re-checks `webView.url` through `PortalOriginGuard`, validates via `PortalPayloadValidator`, then emits to `PortalViewModel`; no file/system APIs exposed. Register only in `PortalWebView`; never log credentials/JSON payloads containing profile data.
  - `PortalWebView` increments a `loadGeneration` on every main-frame navigation start; `PortalBridge` captures the generation at injection and drops any payload from an earlier generation; pending payloads are discarded on navigation/redirect. Inject only after a committed `onPageFinished` for the current URL/generation; never inject from `shouldOverrideUrlLoading` or `onReceivedHttpError`.
  - Payloads: `ILMU2_COURSES { courses: [{ id, title }] }`, `ILMU2_DEADLINES { deadlines: [{ id, title, timestart, url, component, eventtype, courseId, courseName }] }`, `SIAMIK_KRS { rows: [{ kode, nama, sks, kelas, ruang, tanggal }] }`, `SIAMIK_PROFILE { nama, npm, prodi }`, `SYNC_ERROR { message }`.
- Autofill:
  - Only when exact SIAMIK login page is loaded, user has opted in, credentials exist, and consent is accepted. Build script via `SiamikAutofillScript.build` with JSON-escaped strings; set the NPM/password selectors, dispatch `input` and `change`, focus the CAPTCHA selector, never submit; per-page-load nonce in `data-eelmoo-autofill-nonce` prevents a second inject from overwriting user edits; if the nonce already matches, do nothing. Do not inject on redirects/SSO/error pages.
  - Login DOM selectors are **unverified**: live recon found field names `npm`, `pass`, `cap`. Before coding Task 10, verify the exact CSS selectors on `login2023.asp` (live or saved fixture), record them in `.ai/STATUS.md` for Planner, and keep them in one constant map used by `SiamikAutofillScript`; tests assert the constant selector is focused, not a guessed ID.
  - Remember toggle: enabling requires consent; writes via `SecureCredentialStore`; disabling clears credentials; when autofill is off, do not read credentials into JS.
- Consent: before first portal login or enabling remember, show Indonesian notice with local-only encrypted storage, no developer servers, device-access risk, and checkbox `"Jangan tampilkan lagi"` persisted through `settingsRepository.setConsentNeverShowAgain`. The dialog must appear before any credential write/open; if user declines, don't store/autofill.
- WebView settings: JS + DOM storage + cookies; mixed content never; safe browsing; `allowFileAccess = false`, `allowContentAccess = false`, no file access except the `onShowFileChooser` callback; external links (`shouldOverrideUrlLoading`) open Custom Tabs/browser and are not injected; use `PortalOriginGuard.isNavigationAllowed(url, tab)`; forward file chooser to an ActivityResultLauncher; clean up WebView on dispose.
- Ilmu2 extraction JS:
  - Read `/my/courses.php` (use current page DOM if there, else fetch same-origin), collect course links `/course/view.php?id=<id>` + titles; dedupe by id.
  - Fetch `/calendar/view.php?view=month&time=<epochSec>` for current month and next month (optionally +2) and collect unique `[data-event-id]`; if present, call `M.cfg.sesskey`/`POST /lib/ajax/service.php?sesskey=...&info=core_calendar_get_calendar_event_by_id` with body `[{"index":0,"methodname":"core_calendar_get_calendar_event_by_id","args":{"eventid":"<id>"}}]`. Filter `component == "mod_assign" && eventtype == "due"` and `component == "mod_quiz" && eventtype == "close"`; map `timestart` seconds to ms; include `course { id, fullname }`; send `ilmu2_courses` + `ilmu2_deadlines` payloads. Catch errors and emit `SYNC_ERROR` with Indonesian message; never fabricate data.
  - Native handling: before `Ilmu2SyncRepository.applyCourses`, compute `lecturer = LecturerExtractor.extractLecturer(title)` for each payload; `applyCourses` updates local courses where `ilmuCourseId` matches (updates `ilmuCourseName`, fills `dosen` only when blank); `applyDeadlines` upserts deadlines preserving `isDone`; show last sync time; if zero Ilmu2 courses while active semester has courses, show dismissible hint `"Course Ilmu2 tidak ditemukan — mulai semester baru?"` linking to wizard (do not mutate data).
- SIAMIK extraction JS (exact-page model; no cross-page fetch):
  - KRS: `PortalViewModel` loads `https://siamik.upnjatim.ac.id/html/siamik/cetakKRS.asp`; after committed `onPageFinished` on that exact path, inject `siamik_extract.js` to parse the current DOM table into `{kode, nama, sks, kelas, ruang, tanggal}` and send `SIAMIK_KRS`. If final URL is the login page, emit `SYNC_ERROR` `"Silakan login ke SIAMIK terlebih dahulu."`. Native `PortalViewModel` puts rows into `KrsDraftStore` as `KrsCourseRow` (day/time/dosen null) and emits navigation to confirmation.
  - Profile: `PortalViewModel` loads/fetches `https://siamik.upnjatim.ac.id/html/siamik/main2.asp`; after commit on that exact path, inject profile parser, extract `Nama`, `NPM`, `Program Studi`, send `SIAMIK_PROFILE`; store in `ProfileDraftStore`; Profile screen asks for confirmation; never store address/phone/parent fields.
  - Existing SIAMIK session cookies are used; no credentials are sent to extraction endpoints.
- Theme injection: apply `assets/portal/{siamik,ilmu2}_theme.css` only on exact hosts; SIAMIK KRS table readable at 390px (no horizontal overflow) with injected max-width/table wrap; dark/light alignment via CSS variables; do not break Moodle JS. Insert style tag id `eelmoo-theme`; update if already present.
- `PortalScreen`: segmented `Ilmu2 | SIAMIK`; toolbar refresh, `Sinkronkan Ilmu2` or `Tarik KRS dari SIAMIK`/`Ambil Profil` depending on tab; overflow `Ingat NPM & Password`; WebView lifecycle; display consent/online/error states. `PortalViewModel` exposes `StateFlow<PortalUiState>`, consumes `PortalBridge` payloads, writes repositories and draft stores; all errors Indonesian.
- Portal request contract: `enum class PortalRequest { NONE, PROFILE, KRS }` (in `PortalUiState.kt`). `ProfileScreen`'s `"Ambil dari SIAMIK"` navigates to Portal with `PortalRequest.PROFILE`; `Jadwal`/Akademik/Portal's `"Tarik KRS dari SIAMIK"` uses `PortalRequest.KRS`. On `PortalRequest.PROFILE`, `PortalViewModel` loads `main2.asp`, writes `ProfileDraftStore`, then invokes `onProfileReady` so the root pops back to Profile; on `PortalRequest.KRS`, loads `cetakKRS.asp`, writes `KrsDraftStore`, then invokes `onKrsReady` to open KRS confirmation. If not logged in/redirected to login, show the Indonesian login message and leave the current screen unchanged.

**Moodle multi-tab prompt (user note):** On the same device, opening Ilmu2 in another tab triggers Moodle's "already logged in" prompt. Pressing Logout ends the session; pressing Cancel keeps it. Portal injection must detect this prompt and automatically choose **Cancel/keep session** (never Logout); verify on device in Task 10.

- [x] **Step 1: Write failing unit tests**

`PortalOriginGuardTest`:
```kotlin
@Test fun rejectsHttpAndSuffixTricks() { /* http, evil.com, ilmu2.upnjatim.ac.id.evil.com, userinfo -> false */ }
@Test fun allowsOnlyExactCampusHostsOverHttps() { /* exact two hosts -> true; sso/google -> false for injection */ }
@Test fun siamikAutofillOnlyOnExactLoginPath() { /* login2023.asp true; login2023.asp/extra, query, fragment, main2.asp -> false */ }
@Test fun navigationAllowlistSeparatesPortalTabs() { /* Ilmu2 tab allows CAS/Google; SIAMIK tab rejects them; external -> false */ }
```
`PortalPayloadValidatorTest`: host/type pairing, `SIAMIK_KRS` only on exact `cetakKRS.asp`, `SIAMIK_PROFILE` only on exact `main2.asp`, size limit, malformed JSON, unknown type, stale page URL. `SiamikAutofillScriptTest`:
```kotlin
@Test fun jsonEscapesQuotesAndScriptTerminators() { /* string contains no raw closing script; parses safely */ }
@Test fun setsValuesDispatchesEventsFocusesCaptchaAndNeverSubmits() { /* contains dispatchEvent(input), dispatchEvent(change), selector constant focus, no requestSubmit/form.submit */ }
@Test fun nonceGuardPreventsReplayOverwrite() { /* same nonce -> no-op branch; different nonce -> writes */ }
```
- [x] **Step 2: Run tests to confirm red**

Run: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.portal.*'`
Expected: FAIL.

- [x] **Step 3: Implement guard, validator, bridge, script builder, assets**

Implement pure classes first; then asset JS/CSS. Use `node --check` on each JS asset:
```bash
node --check app/src/main/assets/portal/ilmu2_extract.js
node --check app/src/main/assets/portal/siamik_extract.js
```
Expected: exit 0. Then implement `PortalWebView`, `PortalScreen`, `PortalViewModel`, consent. Use actual DOM IDs from live pages; if not available, keep selector map in one Kotlin/JS constant and document it in status for Planner verification.

- [x] **Step 4: Run unit tests and build**

Run:
```bash
./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.portal.*'
./gradlew :app:assembleDebug
```
Expected: PASS.

- [x] **Step 5: Device smoke with manual login**

Install on device; open Portal; verify consent appears; log in manually via scrcpy (CAPTCHA human); verify:
- SIAMIK KRS extraction opens confirmation with rows and no auto-save.
- SIAMIK profile extraction fills the draft only after user confirmation path exists.
- Ilmu2 sync works according to Spike 0 selected path; if Custom Tabs fallback, verify the honest limitation message and disabled DOM sync.
- Origin guard: navigate to `https://example.com` from a page link and confirm it opens externally, no injection; check Logcat has no credentials. Report evidence in status.

**DoD:** unit tests and JS syntax checks pass; build passes; device smoke evidence reported; no secret/credential files; status updated.

---

### Task 11: Akademik Tab — Profile, Semester Wizard/Archive, Announcement Action, Updates, Roadmap

**Prerequisite gate:** Tasks 2, 3, 4, 5, 6 merged; Task 7 navigation and Task 10 portal profile/KRS hooks available.

**Files:**
- Create: `app/src/main/java/id/eelmoo/app/ui/academic/{AcademicScreen.kt,AcademicViewModel.kt,AcademicUiState.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/profile/{ProfileScreen.kt,ProfileViewModel.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/semester/{SemesterWizardScreen.kt,SemesterViewModel.kt,ArchiveScreen.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/roadmap/{RoadmapScreen.kt,RoadmapViewModel.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/announcements/{AnnouncementDialog.kt,AnnouncementViewModel.kt,AnnouncementBanner.kt}`
- Create: `app/src/main/java/id/eelmoo/app/ui/updates/{UpdateDialog.kt,UpdateViewModel.kt}`
- Modify: `app/src/main/java/id/eelmoo/app/ui/app/{EelmooNav.kt,EelmooApp.kt,AppViewModel.kt}`, `app/src/main/res/values/strings.xml` (add strings)
- Create tests: `app/src/test/java/id/eelmoo/app/ui/academic/AcademicViewModelTest.kt`, `app/src/test/java/id/eelmoo/app/ui/semester/SemesterViewModelTest.kt`, `app/src/test/java/id/eelmoo/app/ui/updates/UpdateViewModelTest.kt`

**Interfaces:**
- Consumes: `ProfileRepository`, `ProfileDraftStore`, `SemesterRepository`, `AnnouncementRepository`, `RoadmapRepository`, `UpdateRepository`, `SettingsRepository`, `AppContainer.remoteSyncRepository`, `EelmooDestinations`.
- Produces: `@Composable fun AcademicScreen(...)`, `ProfileScreen`, `SemesterWizardScreen`, `ArchiveScreen`, `RoadmapScreen`, `AnnouncementDialog`, `UpdateDialog`; ViewModels expose `StateFlow`.
- Profile: `Nama`, `NPM`, `Prodi`, `Semester` fields; edit/save; semester edit calls `semesterRepository.updateActiveNumber`; display semester number from active semester (no duplicate field); “Ambil dari SIAMIK” navigates to Portal with `PortalRequest.PROFILE`, then on return `ProfileViewModel` observes `ProfileDraftStore.draft` and shows a confirmation form with values, never silently overwriting; save updates `ProfileEntity` and preserves other fields. Empty state prompts complete profile/import KRS; no startup blocking.
- Akademik screen: profile summary, roadmap entry, active semester card (`Tahun Akademik`, `Ganjil/Genap`, `Semester ke-N`), `Mulai Semester Baru`, `Arsip Semester`, `Impor KRS`, `Pengaturan`. Archived semester viewer is read-only: courses, schedule, deadlines; no reminders/widget.
- Semester wizard:
  1. target form (`academic_year`, `term`, `semester`) defaults: Ganjil → Genap same TA and number+1; Genap → next TA Ganjil and number+1; editable; prefill from pending announcement target.
  2. confirmation copy explicitly says old semester will be archived, not deleted; call `semesterRepository.rollover(target, now)`.
  3. after success show post-wizard checklist buttons `"Impor/Tarik KRS"` and `"Sinkronkan Ilmu2"`; no data copied; mark pending announcement `ACTED` for target; update prompt state if already active; keep banner for `DISMISSED`.
- Announcement action:
  - On app open (root/VM): for each non-expired `PENDING` announcement with valid `start_new_semester` action whose target differs from active, show popup with title/body + `"Mulai Semester Baru"` (opens prefilled wizard) and `"Nanti"` (set `DISMISSED`; keep Beranda banner linking to wizard). If target already equals active, set `ACTED` silently. Never auto-reset.
  - Show visible announcements on Beranda; expired hidden; detail sheet; no HTML rendering.
- Updates:
  - Root `AppViewModel` observes `updateRepository.observe(BuildConfig.VERSION_CODE)` for the cached last-good check and triggers `remoteSyncRepository.refresh(now)` on manual refresh/pull; `RemoteSyncRepository` updates the cache. `Blocking` → non-dismissible dialog with Indonesian copy and button to open `apk_url` in external browser; `Optional` → dismissible; `None` → no dialog. Never auto-open; validate https URL; use `Intent.ACTION_VIEW`. Show `changelog_id` and version name.
  - Task 11 is the sole owner of root announcement/update overlay wiring in `EelmooApp`/`AppViewModel`; Task 7 leaves those overlays out.
- Roadmap:
  - Observe milestones for normalized prodi; show PKL/KKN/Magang cards with `semester_range` and `summary`; if no match, show `"Roadmap untuk prodi ini belum tersedia"` and manual refresh; map `Sistem Informasi` to `sistem-informasi`; if user prodi is empty, show profile hint.
- All copy Indonesian; read design skills; use Nav routes from Task 7; do not duplicate navigation shell.
- Tests:
  - `SemesterViewModelTest`: defaults Ganjil→Genap / Genap→next year; restoring target; rollover calls repository once; post-wizard checklist; error keeps wizard open; pending announcement becomes ACTED only after target match; `Nanti` sets DISMISSED.
  - `AcademicViewModelTest`: profile semester derived from active; `Ambil dari SIAMIK` draft only shows preview; archived semester read-only selection.
  - `UpdateViewModelTest`: blocking/optional/none mapping; tapping open invokes external URL handler (fake) and never auto-opens.
  - Optionally test roadmap prodi mapping via `RoadmapRepository`/matcher.

- [x] **Step 1: Write failing tests**

Write the tests above with fakes; assert exact Indonesian labels/messages where user-visible (e.g. `"Mulai Semester Baru"`, `"Nanti"`, `"Mode Offline — menampilkan data tersimpan"`, `"Tandai selesai"`). Run red:
```bash
./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.academic.*' --tests 'id.eelmoo.app.ui.semester.*' --tests 'id.eelmoo.app.ui.updates.*'
```
Expected: FAIL.

- [x] **Step 2: Implement screens and ViewModels**

Implement ViewModels and pure mapping first, then Compose screens. Use `SemesterEntity`/`RolloverResult` from Task 2; no duplicate semester state. Wire `ProfileDraftStore` from Task 10. Wire `AnnouncementDialog` in the root app with `announcementRepository.observePendingRollover(now)`, and `UpdateDialog` with `updateRepository`/`remoteSyncRepository`. Ensure no popup on every recomposition; persist state before dismiss; no auto-action.

- [x] **Step 3: Run tests and build**

Run:
```bash
./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.academic.*' --tests 'id.eelmoo.app.ui.semester.*' --tests 'id.eelmoo.app.ui.updates.*'
./gradlew :app:assembleDebug
```
Expected: PASS.

- [x] **Step 4: Device full-flow smoke**

Install; verify on `TOGQ9PRWPVGMDIL7`:
- Edit profile; verify semester field edits active semester only.
- Run semester wizard with a dummy next semester; verify old courses disappear from active, appear in Arsip read-only, new active is empty, profile semester increments, settings/profile preserved.
- Inject/test a local announcement action to target the next semester; verify popup `"Mulai Semester Baru"`/`"Nanti"`, `ACTED` after wizard, no repeated popup.
- Check update dialog logic with fake/local `updates.json` (no real remote bump required).
- Open roadmap and verify `Sistem Informasi` mapping / unavailable message.
- Verify notifications appear for class/deadline using a short test offset; verify widget shows next class/deadline; capture screenshots/layout.
- Report evidence in status.

**DoD:** scoped tests pass; full `:app:testDebugUnitTest :app:assembleDebug` passes; device evidence reported; status updated.

---

## Planner Integration & Final Verification

- [x] Create Worker 1 worktree after plan approval (unique path; `../wt-worker-*` belongs to another project):
  `git worktree add ../Eelmoo-wt-worker-1 -b worker/1-core main`
- [x] Create Worker 2 worktree after plan approval for Task 0 and subsequent UI tasks:
  `git worktree add ../Eelmoo-wt-worker-2 -b worker/2-ui main`
- [x] Review Task 0 FigCraft exports with the user before allowing Task 7/9/10/11 UI work.
- [x] Merge `main` into Worker 2's worktree/branch after Task 1 and each gate task before UI implementation.
- [x] After each worker task: review diff, run scoped tests, merge to local `main` (no push), update `.ai/STATUS.md`.
- [x] Write `docs/spike-0-ilmu2-sso.md` from Worker 2 evidence; record Google/CAS/UA/Custom Tabs outcome and selected fallback; update design/plan if the Custom Tabs branch applies.
- [ ] Run live Playwright MCP checks against a fresh isolated Brave session with user login: `PortalOriginGuard` / `SiamikAutofillScript` / extraction scripts on live Ilmu2 and SIAMIK; no credentials committed; assert autofill events and focus; restore no-session fallback fixtures if login unavailable.
- [ ] Run final:
  `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`
  install APK on `TOGQ9PRWPVGMDIL7`; run `adb devices` and full smoke; verify widget, notifications, KRS import, semester wizard, announcement action, portal sync, offline banner.
- [x] Update `README.md` with build/install/static JSON instructions (Planner only); ensure no secrets/session/cookies in repo; `git status` clean.
- [ ] Do not `git push` without explicit user instruction. Remove worktrees and merged worker branches after verification only.

## Verification Matrix

| Surface | Cheapest check | Task |
|---|---|---|
| Gradle/App ID | `./gradlew :app:testDebugUnitTest --tests AppInfoTest` | 1 |
| Room preservation/semester | `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.*'` | 2 |
| Settings/Tink | scoped `SettingsRepositoryTest`, `TinkCredentialCipherTest` | 3 |
| KRS/lecturer/matcher | scoped `data.krs.*`, `data.matching.*` | 4 |
| Reminders/widget | scoped `core.notifications.*`, `widget.*` | 5 |
| Remote JSON/actions | scoped `data.remote.*` | 6 |
| Shell/theme/home | scoped `ui.home.*`, `ui.settings.*` + device smoke | 7 |
| Spike 0 | debug `Spike0Activity` logcat + user login | 8 |
| Schedule/KRS UI | scoped `ui.schedule.*`, `ui.krs.*` + device smoke | 9 |
| Portal security/autofill | scoped `portal.*` + `node --check` + live Playwright | 10 |
| Profile/semester/announcements/updates | scoped `ui.academic.*`, `ui.semester.*`, `ui.updates.*` + device | 11 |
| Full app | `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` | Planner |

---

## Phase 2 — Post-V1 Manual Review (2026-12-31)

Planning updated from user's manual review. No code is changed by this phase document update. Follow the same workflow, worker ownership, tests-first, and DoD rules as V1. Do not implement CAPTCHA automation; see §12 of the design doc.

### Task 12 — Design Token Compliance Audit and Refactor (all screens)

**Status:** Complete locally (2026-12-31); merged and verified.

**Owner:** Worker 2 (UI) + Worker 1 (parallel screen subset; see split below).

**Scope:** `ui/theme/*`, `ui/components/*`, `ui/home/*`, `ui/settings/*`, `ui/schedule/*`, `ui/krs/*`, `ui/portal/*`, `ui/academic/*`, `ui/profile/*`, `ui/semester/*`, `ui/roadmap/*`, `ui/updates/*`, `ui/announcements/*`, `ui/app/*`.

**Parallel split (2026-12-31):**
- **Worker 2:** `ui/theme/*`, `ui/components/*`, `ui/app/*`, `ui/home/*`, `ui/settings/*` — design system, shared components, app shell, Beranda, Settings.
- **Worker 1:** `ui/schedule/*`, `ui/krs/*`, `ui/portal/*`, `ui/academic/*`, `ui/profile/*`, `ui/semester/*`, `ui/roadmap/*`, `ui/updates/*`, `ui/announcements/*` — secondary screens. Worker 1 must not edit Worker 2's shared components; report any shared-component gap to Planner.
- Both branches must stay file-disjoint; Planner reviews and merges Worker 2 first, then Worker 1, resolving only integration glue.
- Post-merge cleanup (2026-12-31): Worker 1 must replace remaining hard-coded spacing literals in its owned screens with `EelmooSpacing` / `eelmooScreenPadding` / `EelmooRadius` / `EelmooSize` from the merged `ui/theme/Tokens.kt`. Worker 2 owns shared components/theme and must not edit Worker 1 screens.

**Required outcome:**
- Apply B tokens from `design/eelmoo-ui-b/tokens.md` and approved references (`design/eelmoo-ui-b/screens/*`) consistently: colors (`background/surface/elevated/accent/separator`), typography scale/tracking, radii, spacing rhythm, grouped surfaces vs ad-hoc cards, primary/secondary buttons, top bars, bottom nav, empty states, and status pills.
- Eliminate generic Material defaults and local hard-coded colors/spacing where a token exists.
- Verify dark default and Terang; check 390dp phone layout, 48dp touch targets, accessibility labels, and no color-only status.
- Do not change product flows or add new features in this task.

**Tests/verification:** existing unit tests remain green; `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`; device smoke on `TOGQ9PRWPVGMDIL7` with screenshots of Beranda/Jadwal/Portal/Akademik/Settings in dark + Terang; report any intentional token gaps in `.ai/STATUS.md`.

### Task 13 — SIAMIK Login-First Default and Black-Page Fix

**Status:** Complete locally (2026-12-31); merged and verified. Live authenticated login/extraction remains a verification gap.

**Current dispatch:** Worker 1 owns Task 13 + Task 14 + post-merge token cleanup; Worker 2 starts Task 15 shared avatar component/Beranda only, then finishes Task 15 after Worker 1 merges.

**Owner:** Worker 2 (Portal/UI).

**Scope:** `ui/portal/PortalViewModel.kt`, `PortalWebView.kt`, `PortalScreen.kt`, `portal/*` assets/tests, `ui/app/EelmooNav.kt` if needed.

**Confirmed decisions (2026-12-31):** detect an existing SIAMIK session via SIAMIK cookie; no cookie → open `login2023.asp`; existing session → open `main2.asp`. After a successful login continue to the requested page (`main2.asp` by default).
- When opening SIAMIK with no valid session, load `https://siamik.upnjatim.ac.id/html/siamik/login2023.asp` directly. Do not require hamburger → Login.
- After successful login, continue to `main2.asp` (or requested KRS/profile request path).
- Fix the observed black page on the SIAMIK login page; verify CSS injection does not hide the login form, and keep the origin guard intact.
- Keep user credential autofill opt-in; NPM/password only; focus CAPTCHA; no auto-submit; no CAPTCHA reading/autofill.
- Preserve existing behavior when a session already exists: open the intended page without forcing login.

**Tests/verification:** unit tests for default URL selection/no-session vs session; live browser/Playwright check against logged-in Brave session or device smoke; verify login form visible, login succeeds, and KRS/profile request still works.

### Task 14 — KRS Import Flow Priority: SIAMIK First, Upload Second, Manual Last

**Status:** Complete locally (2026-12-31); merged and verified (live authenticated extraction remains a verification gap).

**Owner:** Worker 2 (KRS/Portal/Jadwal UI).

**Scope:** `ui/krs/*`, `ui/schedule/ScheduleScreen.kt`, `ui/portal/*` request contract, strings.

**Confirmed decisions (2026-12-31):** pressing the primary SIAMIK CTA switches to the Portal SIAMIK tab first (login if needed), requests `cetakKRS.asp`, then returns to the editable confirmation flow.
- Primary CTA in KRS import/Jadwal: `"Ambil dari SIAMIK"` / `"Tarik KRS dari SIAMIK"` → open SIAMIK login/page → extract `cetakKRS.asp` → mandatory editable confirmation screen.
- Secondary: upload PDF/photo (existing `KrsOcrExtractor` path).
- Last resort: manual add/edit.
- Keep all confirmation, validation, pairing, and save semantics; no silent save from extraction.
- Make empty/error states clear if not logged in or extraction fails.

**Tests/verification:** existing KRS/schedule tests plus new route/priority tests; device smoke with logged-in SIAMIK session and fixture fallback; verify no regression to PDF/image upload or manual edit.

### Task 15 — Profile Entry as Top-Right Round Avatar on All Main Tabs

**Status:** Complete locally (2026-12-31); merged and verified.

**Current dispatch:** Worker 2 starts with shared `ProfileAvatarButton` in `ui/components` and Beranda integration; final integration on Schedule/Portal/Academic and `EelmooNav.kt` waits for Worker 1's Task 13/14 merge to avoid file conflicts.

**Owner:** Worker 2 (UI/Nav).

**Scope:** `ui/app/*`, `ui/home/*`, `ui/schedule/ScheduleScreen.kt`, `ui/portal/PortalScreen.kt`, `ui/academic/AcademicScreen.kt`, `ui/profile/*`, `ui/components/*`.

**Confirmed decisions (2026-12-31):** avatar uses initials only in Phase 2 (no photo picker/storage/permission changes).
- Remove the large profile card/entry from Akademik; keep profile actions accessible via the avatar.
- Add a circular avatar (photo if available, otherwise initials) in the top-right of Beranda, Jadwal, Portal, and Akademik. Tapping opens Profile.
- Keep profile editing (`nama`, `NPM`, `prodi`, `semester`) and SIAMIK profile draft confirmation intact.
- Ensure the avatar does not collide with top app bar titles/actions or edge-to-edge insets; accessible content description in Indonesian.

**Tests/verification:** navigation/UI tests for avatar opening Profile from each tab; assemble + lint; device smoke in dark + Terang.

### Task 16 — Live Verification, Documentation Sync, and Release Prep

**Status:** Complete locally (2026-12-31); docs synced, integrated verification and cleanup done. Live authenticated portal checks remain documented as a gap.

**Owner:** Planner (with worker reports).

**Required outcome:**
- Run live authenticated Playwright/Brave checks for Ilmu2/SIAMIK guarded portal behavior, autofill, extraction, login-first flow, and multi-tab prompt auto-Cancel (no credential/session committed).
- Run final `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`; install on `TOGQ9PRWPVGMDIL7`; full smoke including widget, notifications, KRS sync/upload/manual, semester wizard, announcement action, update dialog, offline banner.
- Update `README.md`, `docs/spike-0-ilmu2-sso.md`, design doc, `.ai/STATUS.md`, and plan checkboxes; remove merged worktrees/branches after verification.
- Do not push without explicit user instruction.

### Phase 2 verification matrix

| Surface | Check |
|---|---|
| Design tokens | Full build/test/lint + screenshots dark/Terang for all main screens |
| SIAMIK login-first | Unit route tests + live/device login smoke + no-session URL assertion |
| KRS priority | Route/CTA tests + device SIAMIK extraction/confirmation smoke |
| Profile avatar | Navigation tests + device smoke on all 4 tabs |
| Regression | Full `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug` |

---

## Phase 3 — Deferred Help / Guide (after Phase 2 is complete)

Do not implement until Tasks 12–16 are verified and the app is otherwise finished. This is a planning placeholder only.

### Task 17 — In-App Help / Panduan Penggunaan

**Owner:** TBD (UI, after Phase 2).

**Required outcome (draft):**
- Add an accessible help entry point (`?` / "Bantuan") reachable from Settings and/or the main tabs.
- Provide a concise Indonesian guide covering: the four tabs, KRS import order (SIAMIK → PDF/foto → manual), Ilmu2/SIAMIK portal login and autofill (CAPTCHA is manual), offline mode, semester rollover/archive, announcements/updates, notifications, and the Glance widget.
- Static/offline content only; no credentials, no network requirement, no CAPTCHA automation.
- Keep the help UI consistent with the approved B design tokens.

**Open choices:** one help center vs contextual help per screen; placement of the entry icon. Confirm when Phase 2 is done.

---

## Phase 4 — Post-Phase-2 UX and SIAMIK Sync (2026-12-31)

User confirmed the following decisions after reviewing the installed Phase 2 build. No code is changed by this planning pass. Follow the existing worker ownership, tests-first, and DoD rules. Do not implement CAPTCHA automation; the existing security rule remains in force.

**Confirmed decisions (2026-12-31):**
1. Feedback: use one global snackbar host (not modal popup) for routine success/info/error feedback; critical errors may remain inline/dialog.
2. SIAMIK sync scope: **A) core academic first** — profile, KRS, presensi, transkrip/KHS derived; defer PKL, skripsi, lesan, UKT, registrasi, MBKM.
3. KRS from sync must still go through the mandatory editable confirmation screen; never silently overwrite the schedule.
4. Profile from sync must still use the confirmation draft dialog; never silently overwrite the profile.
5. Synced presensi/transkrip must be stored in Room and displayed in the app (summary + history UI).
6. The primary sync action lives in the Portal SIAMIK tab; shortcuts live in Profile and KRS Import.

### Task 18 — Global Feedback / Snackbar System

**Owner:** Worker 2 (shared components/root), with Worker 1 applying feedback to its owned screens after the contract is merged.

**Scope:**
- Worker 2: new `core/feedback/FeedbackBus.kt` (or equivalent), `ui/components/FeedbackHost.kt`, `ui/app/EelmooApp.kt`, `ui/app/EelmooNav.kt`, `AppContainer.kt` wiring, `ui/settings/*`, `ui/home/*`, `ui/announcements/*`, `ui/updates/*`, shared strings.
- Worker 1: feedback emissions in `ui/profile/*`, `ui/krs/*`, `ui/schedule/*`, `ui/semester/*`, `ui/portal/*`, `ui/academic/*`, `ui/roadmap/*` (no changes to Worker 2 shared files).

**Required outcome:**
- Root snackbar host above bottom navigation, safe-area aware, using approved B tokens, 100% Indonesian copy.
- Success/info auto-dismiss ~3s; errors stay longer and may offer retry/dismiss; no snackbar spam for trivial toggles.
- Cover at least: profile save, KRS save/import, schedule save/delete, semester rollover, credentials save/forget, consent, announcement action, remote refresh/update, portal sync start/success/failure, and settings changes.
- Loading/progress states remain visible on the triggering button/screen; snackbar confirms completion/failure.
- Accessibility: snackbar text readable, action buttons ≥48dp, no color-only meaning.

**Tests/verification:** unit tests for feedback bus/host semantics; existing suite green; `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`; device smoke dark + Terang for representative success/error messages.

### Task 19 — Single “Sinkronkan SIAMIK” Full Core Sync

**Owner:** Worker 1 (portal/data/JS), with Worker 2 consuming the result contract for history UI in Task 21.

**Scope:** `portal/*`, `ui/portal/*`, `app/src/main/assets/portal/siamik_extract.js`, `data/entity/*`, `data/dao/*`, `data/repository/*`, `AppDatabase.kt`, `AppContainer.kt`, `ui/app/EelmooNav.kt` route contract as needed, strings, tests.

**Required outcome:**
- Portal SIAMIK has one primary action `Sinkronkan SIAMIK`; remove separate `Tarik KRS` / `Ambil Profil` buttons from that toolbar. Profile and KRS Import screens expose shortcuts that route to the Portal SIAMIK sync flow.
- One same-origin extraction run on authenticated `main2.asp` fetches and parses: profile (`main2.asp`), KRS (`cetakKRS.asp`), presensi (`presensiKuliah.asp`), transkrip (`transkripPertor6.asp`). No other SIAMIK menu pages in this task.
- KHS/IPS/IPK are derived from transcript rows grouped by semester; do not invent a separate SIAMIK KHS endpoint.
- New Room storage for transcript rows and presensi rows (with stable keys and sync timestamp); profile remains existing `ProfileEntity` + draft confirmation; KRS remains `KrsDraftStore` + mandatory confirmation.
- Auth failure/login page during sync must surface `Silakan login ke SIAMIK terlebih dahulu` and keep login-first flow; never treat login HTML as empty data.
- Progress state (`Menyinkronkan SIAMIK…`) and result summary (`Profil`, `KRS n MK`, `Presensi n MK`, `Transkrip n baris`) in Indonesian.
- After sync: store profile draft and KRS draft; show a result dialog/snackbar with actions `Konfirmasi KRS` (if rows), `Periksa Profil` (if profile), `Tutup`. KRS confirmation opens the existing editable KRS screen; Profile confirmation opens the existing draft dialog. Do not auto-save either.
- Payload validation remains strict: allowlisted types, HTTPS host check, bounded JSON size, no credentials/cookies in payloads/logs.

**Tests/verification:** parser fixtures for profile/KRS/presensi/transkrip; payload validator; ViewModel tests for auth failure, partial data, full sync, confirmation routing, progress/result; `node --check` on assets; scoped + full build/test/lint; live/device authenticated SIAMIK sync smoke where session is available.

### Task 20 — Ilmu2 Auth/Empty Course State Fix

**Owner:** Worker 1 (portal/JS/ViewModel), with Worker 2 consuming the state contract in shared Portal UI only if needed.

**Scope:** `app/src/main/assets/portal/ilmu2_extract.js`, `portal/*`, `ui/portal/*`, `ui/app/EelmooNav.kt` only if route contract changes, strings, tests.

**Required outcome:**
- Distinguish:
  - `ILMU2_AUTH_REQUIRED`: login page/redirect or login HTML returned by `/my/courses.php`.
  - `ILMU2_EMPTY`: authenticated but zero courses returned.
  - `ILMU2_SYNCED`: authenticated with courses.
- Remove the `Course Ilmu2 tidak ditemukan — mulai semester baru?` hint and its `Mulai semester baru` action from Portal.
- Auth-required UI: `Silakan login ke Ilmu2 terlebih dahulu.` with `Buka Ilmu2` action.
- Empty UI: `Course Ilmu2 belum ditemukan. Pastikan sudah join course, lalu muat ulang.` with `Muat ulang` and `Buka Ilmu2` actions.
- Manual semester rollover remains available from Akademik only; no automatic rollover or start-semester suggestion from empty Ilmu2 state.
- Preserve existing deadline sync, multi-tab prompt auto-Cancel, origin guard, and no credential logging.

**Tests/verification:** JS fixture tests for login HTML vs empty vs courses; ViewModel state tests; node syntax check; device smoke with logged-out/empty/logged-in states where feasible; full build/test/lint.

### Task 21 — Academic History UI for Synced SIAMIK Data

**Owner:** Worker 2 (UI), consuming Task 19 repository contract.

**Scope:** `ui/academic/*`, new `ui/academic/AcademicHistoryScreen.kt` (or equivalent), `ui/app/EelmooNav.kt`, strings, tests. Do not modify portal extraction/data files owned by Worker 1.

**Required outcome:**
- Add an entry from Akademik to `Riwayat Akademik` (read-only) with sections/tabs for:
  - `KHS`: rows grouped by semester, grade, SKS, IPS/IPK summary.
  - `Transkrip`: all transcript rows with code, course, SKS, grade, semester, credit, n×k, note.
  - `Presensi`: course, code, SKS, class, attendance percentage.
- Add compact Akademik summary cards when synced data exists: IPK, total SKS, average attendance; empty state with `Belum ada data SIAMIK` and a shortcut to sync.
- Keep B design tokens, dark/Terang, accessible labels, no network requirement, no editing of synced history.
- Do not duplicate storage; observe Task 19 repository/DAO.

**Tests/verification:** ViewModel mapping tests (KHS grouping, IPS/IPK, empty state), UI/navigation tests; assemble/lint; device smoke with seeded/synced data.

### Task 22 — Integrated Verification, Documentation Sync, Cleanup

**Owner:** Planner.

**Required outcome:**
- Merge tasks in ownership-safe order; run full `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`.
- Live authenticated Playwright/device checks: SIAMIK full sync (profile/KRS/presensi/transkrip), profile/KRS confirmation, Ilmu2 logged-out/empty/logged-in states, global snackbar dark/Terang.
- Update `README.md`, design doc, `.ai/STATUS.md`, plan checkboxes; remove merged worktrees/branches only after verification; no push unless explicitly requested.

### Phase 4 verification matrix

| Surface | Check |
|---|---|
| Global feedback | Feedback unit tests + device success/error smoke dark/Terang |
| SIAMIK full sync | Parser/ViewModel tests + `node --check` + live/device authenticated sync |
| KRS/Profile confirmation | Existing KRS/Profile tests + sync result routing smoke |
| Ilmu2 auth/empty | JS/ViewModel tests + device logged-out/empty states |
| Academic history | Mapping tests + seeded/device UI smoke |
| Regression | Full `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug` |

---

## Phase 5 — Neo-Brutalism Dual Style, WebView, Skeleton, Developer Mode (Draft for Worker Critique)

User approved (2026-12-31): whole app follows the Neo-Brutalism Figma design; Settings offers **Tampilan** style (`Neo-Brutalism` default, `Apple-like` as the previous B style) and existing mode (`Gelap` / `Terang` / `Sistem`), producing four style×mode combinations. WebViews must feel native: native portal chrome + injected theme for SIAMIK and Ilmu2; use the Figma `Login SIAMIK` and `Tugas Ilmu2` frames as the visual target. Skeleton loading and Developer mode are in scope. Direct KRS-server submission is planning-only (Task 28), not implemented. Task 17 Help/Guide remains deferred.

Figma reference: `7zyxvFMDCLMb0tXoaRz45O`; light frames `1:2`, `1:202`, `1:287`, `1:364`, `1:107`, `1:842`; dark frames `1:422`, `1:622`, `1:707`, `1:784`, `1:527`, `1:906`. Figma uses `#F4F4F0` background, `#0D0D0D` ink/border, `#D9FF00` acid accent, `#FF5A1F` orange, `#00D066` green, `#3D3D38` muted; 2px borders, hard 2px/4px shadows, 16px page padding, `Space Grotesk` bold headings and `Space Mono` bold uppercase labels. Dark reference from Figma: `#16171A`, `#1F2126`, `#4A4E58`, `#B8CC52`, `#D97757`, `#4EAD7B`.

### Task 23A — Dual-Style Foundation (Worker 2; merge before 23B)

**Owner:** Worker 2. **Do not touch Worker 1 screens.**

**Files:** `domain/model/VisualStyle.kt`, `data/prefs/settings.proto`, `data/prefs/SettingsRepository.kt`, `ui/theme/{NeoBrutalismTokens,DesignTokens,Theme,Color,Type,Shape,Tokens}.kt`, `ui/components/*`, `ui/app/{AppViewModel,AppViewModelFactory,EelmooApp,EelmooNav}.kt`, `ui/home/*`, `ui/settings/*`, `res/font/*`, `res/values/strings.xml`, tests.

**Required contract:**
- `enum class VisualStyle { NEO_BRUTALISM, APPLE_LIKE }`; persisted as `SettingsProto.visual_style` (new field 9), default `NEO_BRUTALISM`.
- `EelmooDesign(style, colors, type, radius, spacing, border, shadow)` exposed via `LocalEelmooDesign`; `EelmooTheme(style, mode, dynamicColor)` selects Neo or Apple tokens for the resolved light/dark mode. Apple tokens stay the existing `design/eelmoo-ui-b/tokens.md` values. Neo tokens use the Figma values above; cards/buttons/inputs use 0–2px radius, 2px borders, hard offset shadow; headings use bundled `Space Grotesk` and labels/uppercase metadata use bundled `Space Mono`.
- Keep existing `EelmooType`/`EelmooRadius`/`EelmooSpacing`/`LocalEelmooColors` only as deprecated compatibility until Task 23B is merged; new UI must read `LocalEelmooDesign`.
- Settings adds `Gaya tampilan` segmented control (`Neo-Brutalism`, `Apple-like`); `Tema` remains `Gelap`/`Terang`/`Sistem`. Dynamic color is ignored in Neo-Brutalism and remains available only for Apple-like. Persist both choices through SettingsRepository.
- Root `EelmooApp`, navigation shell, Beranda, Settings and shared components render correctly in all four combinations; accessibility labels and 48dp targets remain.

**Tests/verification:** `SettingsRepositoryTest` for default + persistence; `EelmooThemeTokensTest` for four style×mode color/radius/shadow selections; existing tests green; `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`; device screenshots Beranda/Settings for all four combinations.

### Task 23B — Migrate Worker 1 Screens to Dual-Style Design Tokens

**Owner:** Worker 1; starts after Task 23A merges to `main`.

**Files:** `ui/schedule/*`, `ui/krs/*`, `ui/portal/*`, `ui/academic/*`, `ui/profile/*`, `ui/semester/*`, `ui/roadmap/*`, `ui/updates/*`, `ui/announcements/*` and their tests. Do not edit `ui/theme`, `ui/components`, `ui/app`, `ui/home`, `ui/settings` without reporting a shared gap to Planner.

**Required outcome:** every screen reads `LocalEelmooDesign`; no direct `EelmooType`, `EelmooRadius`, `EelmooSpacing`, or hard-coded brand colors remain in owned files. Dialogs/fields/buttons/cards visibly switch between Neo and Apple, dark/light. Preserve all flows, routes, feedback, autofill, origin guard, and tests.

**Tests/verification:** scoped screen tests + full build/test/lint; grep gate; device screenshots Jadwal/KRS/Portal/Akademik/Profile in Neo dark/light and one Apple regression pair.

### Task 24 — Neo-Brutalism WebView + Native Portal Chrome (Worker 1)

**Owner:** Worker 1 (portal/data/JS/assets); starts after Task 23A/23B contract is available.

**Files:** `app/src/main/assets/portal/{siamik_theme.css,ilmu2_theme.css,siamik_extract.js,ilmu2_extract.js}`, `portal/{PortalInjection,PortalOriginGuard,PortalWebView,PortalViewModel,PortalUiState}.kt`, `ui/portal/{PortalScreen,PortalWebView,PortalUiState}.kt` (actual filenames in repo are under `ui/portal`), `res/values/strings.xml`, tests.

**Required outcome:**
- Inject style/mode-aware CSS variables (generated from `LocalEelmooDesign`) into SIAMIK and Ilmu2 WebViews; style login card, forms, buttons, notices, headings, calendar/assignment/course lists to match Figma light/dark Neo-Brutalism. Do not hide the SIAMIK login form or CAPTCHA; preserve scroll; no login auto-submit and no CAPTCHA reading.
- Add native portal chrome (header/status/notice/footer) using app components so the portal looks like part of Eelmoo, including `WEBVIEW AMAN`/origin-guard notice; keep origin guard, credential consent, autofill, extraction, multi-tab auto-Cancel, and exact URL rules intact.
- WebView theme must update when Settings style or mode changes without losing session; loading/error/auth states use app components, not blank/black pages.
- Ilmu2 custom skin covers login, course/dashboard, and assignment pages; SIAMIK covers login, dashboard, KRS/profile/presensi/transkrip pages visually. Keep extraction selectors and payload contract stable.

**Tests/verification:** `PortalOriginGuardTest`, `PortalPayloadValidatorTest`, `SiamikAutofillScriptTest`, `PortalInjectionTest` for four style×mode CSS vars and root classes; `node --check` both JS assets; Playwright/Brave and device smoke for SIAMIK login, logged-in SIAMIK, Ilmu2 login/empty/logged-in/assignment, dark + light, no credentials/cookies logged; full build/test/lint.

### Task 25 — Skeleton Loading Across Async Screens (Worker 2 foundation, both workers screens)

**Owner:** Worker 2 owns `ui/components/EelmooSkeleton.kt`, shared loading components, and `ui/home/*`, `ui/settings/*`, `ui/app/*`; Worker 1 owns skeleton wiring in its screens and portal WebView loading overlay.

**Required outcome:**
- Reusable `EelmooSkeleton`/`EelmooSkeletonList`/`EelmooWebViewSkeleton` using design tokens, subtle shimmer that respects reduced-motion; accessible labels; no layout jump.
- Expose explicit `isLoading`/initial-load state in UI states where data is async: Beranda (deadlines/courses/announcements), Jadwal, Akademik/Riwayat, Profile, KRS, Roadmap, remote refresh, SIAMIK sync, and Portal WebView page load. Replace blank/spinner-only waits; retain content during refresh where possible. Do not show skeleton over an already usable cached offline state.
- Portal WebView reports loading start/finish/error to `PortalScreen`; skeleton disappears on finish/error and error state offers `Muat ulang`.

**Tests/verification:** ViewModel loading-state tests for representative screens + `PortalUiState`; full build/test/lint; device smoke for cold load, refresh, and offline cached state in Neo dark/light.

### Task 26 — Developer Mode and In-App Debug Log (Worker 2 + Worker 1 instrumentation)

**Owner:** Worker 2 owns `core/debug/DebugLog.kt`, `SettingsProto` field 10, `SettingsRepository`, Settings UI, `DeveloperLogScreen`, route/nav; Worker 1 adds log calls in portal/data screens.

**Required contract:**
- Settings has `Mode pengembang` switch (off by default). When on, show `Lihat log debug`, build info (version, SDK, device, active style/mode), and `Bersihkan log`.
- `DebugLog` is an in-memory ring buffer (max 200 entries) with timestamp/category/message; `entries: StateFlow<List<DebugLogEntry>>`, `record(category, message)`, `clear()`. Never log credentials, cookies, tokens, CAPTCHA text, or full HTML; truncate messages; redact URL query strings. Copy-clear actions use clipboard; no network upload.
- Record at least: portal page start/finish/HTTP error (safe URL), WebView injection/autofill applied boolean, SIAMIK sync start/result/error, Ilmu2 auth/empty/synced, remote fetch start/result/error, settings/theme changes. Developer mode itself does not expose Android logcat or unrestricted filesystem.

**Tests/verification:** `DebugLogTest` ring cap/order/clear/redaction; `SettingsRepositoryTest` developerMode persistence; UI/navigation test for toggle + log screen; grep/assert no secret fields; full build/test/lint; device smoke toggle on → log entries visible → copy/clear → toggle off hides section; crash buffer clean.

### Task 27 — Integrated Verification, Documentation Sync, Cleanup (Planner)

**Owner:** Planner.

**Required outcome:**
- Merge in order 23A → 23B → 24/25/26 integration; full `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`.
- Device `TOGQ9PRWPVGMDIL7`: verify 4 style×mode combinations on Beranda/Jadwal/Portal/Akademik/Settings; SIAMIK and Ilmu2 WebView login/authenticated states; skeleton loading/refresh/offline; developer log toggle/clear; existing V1/P4 flows regression; no credentials in logs/repo.
- Update design doc, README, `.ai/STATUS.md`, plan checkboxes; remove worker worktrees/branches after verification; **do not push without explicit user instruction**.

### Task 28 — Direct KRS Server Integration (Planning Only, Do Not Implement)

**Owner:** Planner/notes.

Record only: investigate SIAMIK KRS input endpoint, session/cookie behavior, CAPTCHA/validation constraints, read/write safety, consent and rollback. No code, no new dependencies, no CAPTCHA automation. Requires a separate approved design/plan before implementation.

### Phase 5 verification matrix

| Surface | Check |
|---|---|
| Dual style | Settings persistence + 4 style×mode token tests + device screenshots |
| Screen migration | Scoped tests + grep gate + full build/lint |
| WebView | Playwright + device login/authenticated checks, JS syntax, origin/security tests |
| Skeleton | Loading-state tests + device cold/refresh/offline smoke |
| Developer log | Ring/redaction tests + device toggle/copy/clear smoke |
| KRS server note | Planning-only document review; no product code |

### Phase 5 critique resolutions (2026-12-31)

Worker 1 and Worker 2 reviewed the draft; no code was changed. Apply these decisions before implementation:
- **Token contract:** define `EelmooDesignTokens(style, colors, type, spacing, radius, border: EelmooBorder(width: Dp, color: Color), shadow: EelmooShadow(x: Dp, y: Dp, color: Color))`; `LocalEelmooDesign`. `LocalEelmooColors` remains a compatibility alias to active `design.colors` until Task 23B. `EelmooTheme(style: VisualStyle = APPLE_LIKE, mode, dynamicColor)` keeps old test callsites compiling; `EelmooApp` explicitly passes persisted `VisualStyle` (default Neo). `EelmooType`/`EelmooRadius`/`EelmooSpacing` remain Apple compatibility until 23B.
- **Neo palette:** add the full role table (light: bg `#F4F4F0`, surface `#FFFFFF`, ink/border `#0D0D0D`, muted `#3D3D38`, accent/fill `#D9FF00`, success `#00D066`, error/orange `#FF5A1F`, segment `#EAEAE2`; dark: bg `#16171A`, surface `#1F2126`, elevated `#1A1C20`, border `#4A4E58`, ink `#E4E6EB`, muted text `#9CA3AF` (not `#4A4E58`), accent `#B8CC52`, success `#4EAD7B`, orange `#D97757`). Add `onStatus`/`errorInk` roles; never use green/orange/acid as text on light background; 2px Figma border maps to **2.dp**; hard shadow is a `drawBehind` offset rect (not `Modifier.shadow` blur). Make MaterialTheme colors/shapes/typography style-aware; dynamic color applies only to Apple-like.
- **Fonts:** bundle static `SpaceGrotesk-{Regular,Medium,Bold}.ttf` and `SpaceMono-{Regular,Bold}.ttf` plus OFL license; do not silently fall back in release. Uppercase metadata is a component concern, not mutation of user data.
- **Settings:** `visual_style` field 9 (optional string, absent/unknown → `NEO_BRUTALISM`) and `developer_mode` field 10 (optional bool, default false). Add style selector before mode; in Neo disable dynamic-color switch with hint while preserving its stored value. Update all SettingsRepository fakes (`SettingsViewModelTest`, `PortalSyncViewModelTest`, `RemoteSyncRepositoryTest`).
- **Portal bridge:** Task 23A exports pure `PortalThemeTokens.toCssVariables(design)`; Worker 1 consumes it instead of duplicating Neo values. Keep injection after committed allowed URL; revalidate generation/nonce on every page start/redirect; do not add WebKit dependency unless device measurement proves flicker. Style/mode changes re-inject CSS into the current page without reloading or logging out.
- **Skeleton:** contract is `isInitialLoading` + `isRefreshing` + `hasCachedContent`; skeleton only when initial loading and no cached content (use ~150ms gate to avoid flash), never over offline/cached Room data; refresh/sync uses inline progress. `EelmooSkeletonList` takes per-item placeholder slots; reduced motion uses `ValueAnimator.areAnimatorsEnabled()`; container has one accessibility label.
- **DebugLog:** thread-safe synchronized ring (max 200, immutable snapshots), always record when running, Developer mode only gates UI visibility; central redaction strips URL userinfo/query/fragment and credentials/tokens/captcha/HTML, truncates messages; no persistence, no logcat, no network. Settings exposes build info/style/mode and `DeveloperLogScreen` route; copy/clear actions.
- **Merge order:** 23A → 25A/26A (Worker 2 shared foundation/API) → 23B (Worker 1 screens) → 24 + 25B + 26B (Worker 1 portal/screen wiring). Worker 2 owns shared string keys; Worker 1 adds only screen-specific keys and rebases before merge. Worker 1 may begin 23B after 23A but must not merge before Worker 2 foundation contracts land.


**Phase 5 status (2026-12-31, local only, no push):** Tasks 23A, 23B, 24, 25, 26 complete and integrated. Verification: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL; 165 unit tests, 0 failures/errors; lint 0 errors; `node --check` portal JS assets OK; APK installed/launched on `TOGQ9PRWPVGMDIL7`. Worktrees/branches cleaned after merge. Live authenticated SIAMIK/Ilmu2 visual re-smoke deferred until manual login. Commit: `76f2dd6` (before docs commit). No push per user instruction.

---

## Phase 6 — Bugfixes, Onboarding, and Figma Neo-Brutalism Parity

**Decision record (2026-12-31):** user approved all-screens Figma parity; Jadwal uses exactly 5 weekday chips (Sen–Jum as Figma); welcome creator is **Dhiar Harianto** with repo link `https://github.com/Alfar0nt/Eelmoo`; Portal selector is compact-left. Defaults: schedule selected day = today when Mon–Fri else Monday; onboarding has `Lewati` + `Lanjut`; no new dependencies.

**Merge order:** Planner commits this plan → create `worker/6-core` and `worker/6-ui` worktrees → Worker 2 (theme/shared/app/home/settings/onboarding/nav) and Worker 1 (schedule/portal/profile/KRS) work in parallel on disjoint files → Planner reviews, builds/tests/lints, merges Worker 1 then Worker 2 or rebase-safe order, device smoke, docs, cleanup. No push.

### Task 29 — Token semantics + shared Neo parity foundation (Worker 2)

**Files (exclusive):** `ui/theme/*`, `ui/components/*`, `res/values/strings.xml` shared strings, theme/component tests.
- Add explicit `accentText` color role to `EelmooColors` (Apple: existing `accent`; Neo light `#0D0D0D`; Neo dark `#D9E88A`). Keep `accentFill`/`onAccent` for fills; update `PortalThemeTokens` so `--eelmoo-accent` maps to `accentText`, and CSS fallback values are accessible on light/dark.
- Fix Neo light/dark contrast: acid/green/orange only fills, text uses ink/onAccent/accentText. Ensure `EelmooSegmentedControl`, `EelmooCard`, buttons, fields, status pill, skeleton, avatar, OfflineBanner use design tokens; no hard-coded colors.
- Evolve shared components for Figma parity without breaking existing call sites: `EelmooLargeTitle` accepts optional `eyebrow: String? = null`, renders uppercase Space Mono eyebrow + uppercase Space Grotesk title in Neo; card/button/pill/stroke/shadow match Figma (2dp border, 4dp/4dp hard shadow, Figma radii). Add `EelmooBrutalistHeader`/`EelmooButtonRow` only if shared by both workers; publish signatures in STATUS.
- Export `MotionTokens` (durations/easing) and reduced-motion helper for Task 31/worker 1 use; use `accentText` in shared components.
- Tests: token role values, Portal CSS var accessibility (light accent text != fill), component tests where existing. Build/test/lint.

### Task 30 — Bugfix profile popup + Portal/Schedule Figma fixes (Worker 1)

**Files (exclusive):** `ui/portal/*`, `ui/schedule/*`, `ui/profile/*`, `ui/krs/*`, `assets/portal/*.css` (no `ui/components`/theme edits).
- **Profile popup (#1):** canonical comparator: trim + collapse whitespace + Unicode NFC + case-insensitive for nama/prodi; NPM trimmed exact; clear `ProfileDraftStore` when equal or after `ProfileViewModel.save()`. Add regression tests (`PortalSyncViewModelTest`, `AcademicViewModelTest`) incl uppercase/extra-space SIAMIK vs title-case saved.
- **Portal dark selected tab (#3):** active tab text uses `onAccent` (or `accentText`) on `segmentActive`, never `accent`; audit PortalScreen for same collision.
- **Neo light readability (#6):** schedule time label uses Figma time-chip style (white/surface chip with ink text, border); portal action/body/link text uses `colors.ink`/`colors.accentText`, not lime; portal CSS links/active text use `--eelmoo-accent`/`--eelmoo-ink` safely; check all 4 style×mode.
- **Compact Portal selector (#5):** replace 48dp full-width `PortalTabs` with compact-left segmented control (visual ~40dp, width 220–240dp max, Space Mono micro/label, active fill `segmentActive` + `onAccent`, 2dp border/hard shadow in Neo, touch target >=44dp).
- **Jadwal layout (#7):** add selected-day state in `ScheduleScreen`/UiState; show exactly 5 chips `SEN SEL RAB KAM JUM` when data permits, selected chip Figma style (lime fill + border + hard shadow); default selected = today if Mon–Fri else Monday; heading `${HARI}_${DD}_${MON}` + `${n} SKS HARI INI`; render only selected day’s cards. Card layout matches Figma: time chip, status (`BERLANGSUNG`/`SESI SIANG`/upcoming based on time), course name, `Dosen: ...`, divider, `RUANG: ...` left + `n SKS` right. Keep unscheduled section below; keep edit actions accessible. Add SKS to schedule entry query/model as needed; selected empty day shows clear empty state. Keep Saturday/Sunday courses reachable under `Tanpa jadwal` or a non-primary section—do not lose data.
- **Token/parity migration in owned screens:** replace all direct `EelmooType`, `EelmooSpacing`, `EelmooRadius` with `LocalEelmooDesign` (`design.type`, `design.spacing`, `design.radius`) across owned folders; add brutalist eyebrow/title header semantics via shared `EelmooLargeTitle` optional `eyebrow` if present, otherwise local token-styled eyebrow. All owned screens Neo light/dark match Figma structure (headers, cards, chips, buttons, dialogs).
- Tests: profile comparator/clear, portal tab color role, schedule day selection/filter/sks, existing tests updated; full test/build/lint and device smoke for owned screens (dark/light Neo + Apple regression).

### Task 31 — Welcome onboarding + nav motion (Worker 2)

**Files (exclusive):** `ui/onboarding/*` (new), `ui/app/*`, `ui/home/*`, `ui/settings/*`, `data/prefs/*`, proto/settings tests, strings (shared keys), manifest/activity if needed.
- **Welcome (#2):** 4-page pager/screen: Welcome + fitur utama + pembuat **Dhiar Harianto** + link `https://github.com/Alfar0nt/Eelmoo` (contribution/open in browser) + disclaimer aplikasi tidak resmi UPNVJT. Buttons `Lewati`, `Lanjut`, final `Mulai`. Store `onboarding_seen` in SettingsProto (next field number, default false) and expose in SettingsRepository; root shows onboarding before main shell when false; after finish/skip persists true. Must be usable Neo/Apple and dark/light; no permission prompts. Update all SettingsRepository fakes.
- **Nav motion (#4):** coordinate `NavHost` enter/exit/pop transitions with `BottomBar` using `AnimatedVisibility`/matching `MotionTokens` so bottom bar appears only with top-level content; no abrupt pop-in. Respect reduced motion. Check Profile/Portal request transitions and detail routes.
- **All-screen parity in owned folders (part of #8):** migrate every owned screen (home/settings/app/academic/roadmap/semester/announcements/updates/onboarding + dialogs) from direct `EelmooType`/`EelmooSpacing`/`EelmooRadius` to `LocalEelmooDesign`; use shared `EelmooLargeTitle(eyebrow=...)`/brutalist cards/chips/buttons; match Figma light/dark structure (uppercase eyebrow/title, section meta, card borders/shadows, status chips). Preserve behavior/tests.
- Tests: onboarding seen persistence/skip flow; nav motion unit where possible; token grep gate on owned files; full test/build/lint; no device until Planner gives device access (avoid collision with Worker 1).

### Task 32 — Integrated verification, docs, cleanup (Planner)

**Phase 6 status (2026-12-31, local only, no push):** Tasks 29–31 implemented and merged. Worker 1 branch initially failed due partial migration; Planner reset worktree and completed Task 30 directly. Integrated `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL; 174 tests, 0 failures/errors/skipped; lint 0 errors. Device `TOGQ9PRWPVGMDIL7`: onboarding 4 pages + creator/disclaimer verified and once-only relaunch; schedule 5-day chips/cards/SKS verified; Portal compact selector/eyebrow verified; no crash. Help/guide remains deferred (Task 17).

- Merge both branches, resolve conflicts, run `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`; `node --check` portal JS; full grep gate `EelmooType\.|EelmooSpacing\.|EelmooRadius\.` outside compatibility files/tests.
- Device `TOGQ9PRWPVGMDIL7`: onboarding once/skipped persists; profile repeated-sync no popup; Portal compact selector + dark selected readability; Neo light time/portal/button readability; schedule 5-day selector + Figma cards + unscheduled reachable; nav bar/content animation sync; 4 style×mode default screens; crash buffer clean; restore display/theme/data.
- Update README, design spec, STATUS, checkboxes; remove worktrees/branches. **Do not push.**

---

## Phase 7 — Manual Review Bugfixes and About/Onboarding Polish

**Decision record (2026-12-31):** Keep welcome wording **“Mahasigma”**; replace em dash with plain punctuation; creator line `Dhiar Harianto · SIFO 25`; Instagram `https://instagram.com/dhiarharianto`; GitHub `https://github.com/Alfar0nt/Eelmoo`; Saweria placeholder link; About screen at bottom of Settings with MIT license (`LICENSE`); support copy “Aplikasi ini hanya dibuat oleh 1 orang, jadi support dari kalian akan sangat membantu.”; highlight only the currently ongoing class; optionally emphasis the next nearest class with a distinct secondary highlight. Prioritize bugfixes.

**Merge order:** create `worker/7-core` (Worker 1) and `worker/7-ui` (Worker 2) from `main`; Worker 1 owns portal assets/screens/tests; Worker 2 owns theme/onboarding/settings/home/schedule/app/nav/strings/LICENSE; Planner reviews, runs integrated tests/lint/device smoke, merges, updates docs, cleans worktrees. No push.

### Task 33 — Portal/Ilmu2 bugfixes (Worker 1)

**Files (exclusive):** `app/src/main/java/id/eelmoo/app/ui/portal/*`, `app/src/main/assets/portal/*`, portal tests, `app/src/test/.../portal/*`, new `res/values/strings_portal.xml` only.
- **#5/#10 Ilmu2 extraction:** Moodle `/my/courses.php` loads courses asynchronously; extractor sees empty placeholder and emits `ILMU2_EMPTY` even when authenticated. Poll/wait for rendered course links (up to ~10s) and/or use Moodle AJAX `core_course_get_enrolled_courses_by_timeline_classification` with `sesskey` fallback; emit `ILMU2_EMPTY` only after authenticated page and exhausted wait. Sync button must set visible `isSyncing` state and show success/error feedback; no blink-only no-op.
- **#5 empty dialog:** dismissible close button; hides card until next sync; no persistence.
- **#7 Ilmu2 white box:** WebView background follows active theme `background`; CSS html/body/overscroll background; update on style/mode change; no white flash.
- **#6/#11:** remove “WebView aman…” notice and `STRICT ORIGIN GUARD` eyebrow.
- **#8 Portal selected tab:** selected text uses `if (design.isNeo) colors.onAccent else colors.ink` so Apple light selected tab is readable; audit all four combos.
- Verify: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`, `node --check` portal JS, device smoke with authenticated Ilmu2/SIAMIK if available. Report in pane; no commit/push.

### Task 34 — Theme, onboarding, About, Settings, Schedule/Home polish (Worker 2)

**Files (exclusive):** `ui/theme/*`, `ui/onboarding/*`, `ui/settings/*`, `ui/home/*`, `ui/schedule/*`, `ui/app/*`, `res/values/strings.xml`, new About screen/route, `LICENSE`, theme/onboarding/settings/schedule/home tests. Do not edit portal files or `strings_portal.xml`.
- **#1/#2 onboarding copy:** exact “Selamat datang di Eelmoo: Aplikasi Penunjang Akademik Mahasigma UPNVJT yang seharusnya disediakan oleh kampus.”; guide copy without em dash: “Eelmoo menyatukan Ilmu2 dan SIAMIK dalam satu aplikasi. Layanan kampus lain belum tersedia, tapi akan terus dikembangkan. Stay tuned.”
- **#3/#6 support/About:** creator `Dhiar Harianto · SIFO 25`; footer support text “Aplikasi ini hanya dibuat oleh 1 orang, jadi support dari kalian akan sangat membantu.”; Saweria placeholder link; GitHub/Instagram icon links; About/Tentang Eelmoo entry at bottom of Settings with background story, creator, links, MIT license; add root `LICENSE`.
- **#4 Settings order:** “Aktifkan notifikasi” before “Pengingat kelas”; when notifications off, class-reminder slider is muted/disabled and non-interactive.
- **#8/#9 theme & Figma parity:** selected Schedule day and Apple light segments use readable ink; Neo dark shadow `#0A0B0D`, light shadow `#0D0D0D`, dark onAccent `#12140A`; Beranda deadline card uses orange error fill (`#FF5A1F` light / `#D97757` dark) with readable ink; ongoing schedule card uses accent highlight; next nearest class gets distinct secondary highlight; audit owned normal screens for Neo light/dark color/layout parity with Figma.
- Verify: test/build/lint; report in pane; no commit/push; no device collision (Worker 1 owns device).

## Phase 9 — Legal, Data Wipe, Settings Order, README Stats (2027-01-01)

Decisions (user): #7 analytics = **Option A** (zero-backend; GitHub Releases downloads + repo stars only, no user data). Legal step after welcome = 2 required checkboxes. Delete-data requires typing `yakin` then `yakin banget`. Developer mode section moves to the very bottom of Settings. Beranda deadline card loses `Tandai selesai`.

### Task 35 — Legal acceptance + data wipe (Worker 1, worktree `../Eelmoo-wt-worker-1`, branch `worker/9-core`)
**Files:** Create `ui/legal/LegalTexts.kt`, `ui/legal/LegalScreen.kt`; Modify `ui/onboarding/OnboardingScreen.kt`, `ui/app/AppViewModel.kt`, `ui/app/AppUiState.kt` (if separate), `ui/app/EelmooApp.kt`, `data/prefs/SettingsRepository.kt` + proto `settings.proto` (field `legal_accepted = 12`), `data/AppDatabase.kt` (or new `data/WipeAllData.kt`), `ui/settings/SettingsViewModel.kt`, `ui/settings/SettingsScreen.kt` (only the `developer` item move + `Hapus data` item), `res/values/strings.xml`; Test `LegalAcceptanceTest`, `WipeAllDataTest`, `SettingsViewModelTest`, fakes updated.
**Interfaces:**
- Produces: `SettingsRepository.legalAccepted: Flow<Boolean>`, `suspend fun setLegalAccepted(Boolean)`; `class WipeAllData(db: AppDatabase, credentialStore: SecureCredentialStore, draftStores: List<DraftStore>, dataStoreCleanup: suspend () -> Unit)` with `suspend fun wipeAllData()` (Room `clearAllTables`, credential `clear()`, drafts `clear()`, WebView cookies/cache via injected lambda); `LegalDocument { PRIVACY_POLICY, TERMS_OF_SERVICE }` + `legalTitleRes(doc)`, `legalBodyRes(doc)`; `EelmooDestinations.LEGAL = "legal/{doc}"`.
- Consumes: `SettingsRepository.onboardingSeen/setOnboardingSeen`, `FeedbackBus`.
**Steps (TDD):**
1. Write failing tests: `OnboardingScreenTest.mulaiDisabledUntilBothChecked` (tap `Mulai` with none/one checked → `completeOnboarding()` not called; both → called once); `WipeAllDataTest.wipeClearsRoomCredentialAndDrafts`; `SettingsViewModelTest.confirmWipeRequiresBothPhrases` (`yakin` only → no wipe; `yakin`+`yakin banget` → wipe called once and feedback `Data aplikasi dihapus`).
2. Implement: onboarding page 5 after welcome: two checkboxes `Saya membaca dan menyetujui Kebijakan Privasi` + `Syarat & Layanan` (each title is a link opening `EelmooDestinations.LEGAL`); `Mulai` enabled iff both; `completeOnboarding()` also sets `legalAccepted=true`. Existing users (`onboardingSeen && !legalAccepted`) see the legal page once on launch.
3. `LegalTexts.kt` (Bahasa Indonesia): privacy = data lokal (Room/DataStore), kredensial SIAMIK terenkripsi Tink/Keystore, tidak ada server/analytics, tidak mengirim data ke pengembang, hanya koneksi ke domain UPNVJT + raw.githubusercontent.com; terms = tidak resmi UPNVJT, tanpa jaminan, CAPTCHA manual, pengguna bertanggung jawab, dilarang menyalahgunakan. Keep each ≤ 12 paragraphs, plain language.
4. `WipeAllData.wipeAllData()` + `SettingsViewModel` state `wipeStep: 0|1|2`, `wipeInput`, `confirmWipePhrase()`; dialog 1: warning + field `Ketik yakin`; dialog 2: field `Ketik yakin banget` + `Hapus permanen`; on success feedback success and app returns to onboarding (onboardingSeen=false, legalAccepted=false).
5. Settings: move `developer` section to the last item (after `about`); add `Hapus data aplikasi` item (destructive style) inside `about` section above `Tentang Eelmoo` link.
6. `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL; `node --check` n/a. Device smoke (exclusive): fresh install → welcome → legal page (Mulai disabled until both) → Beranda; Settings → Hapus data → type both phrases → back to onboarding; developer mode last.
**DoD:** tests above pass; lint 0 errors; status block updated; no commit/push by worker.

### Task 36 — Beranda compact + README stats (Worker 2, worktree `../Eelmoo-wt-worker-2`, branch `worker/9-ui`)
**Files:** Modify `ui/home/BerandaScreen.kt`, `ui/home/BerandaViewModel.kt` (remove `setDeadlineDone` wiring only if unused elsewhere; keep repository API), `res/values/strings.xml` (remove `beranda_mark_done` if unused), `README.md` (Planner owns docs — Worker 2 provides the README snippet in its status block instead of editing README); Test `BerandaScreenTest` (update any assertion on `Tandai selesai`).
**Steps:**
1. Update `BerandaScreenTest`: assert no node with text `TANDAI SELESAI` exists and that `Pengumuman` section header is visible without scrolling on a 390×844 viewport when 2 deadlines exist.
2. Remove the `Tandai selesai` button + its string; deadline card keeps title, course, due, overdue color.
3. Draft README section `## Statistik` in the status block: GitHub release-download badge (`https://img.shields.io/github/downloads/Alfar0nt/Eelmoo/total`), stars badge, and Star History chart (`https://api.star-history.com/svg?repos=Alfar0nt/Eelmoo&type=Date`) with a note that no user analytics exist by design. Planner pastes it.
4. `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL. No device access (Worker 1 owns device).
**DoD:** tests pass; no `beranda_mark_done` reference remains; lint 0 errors; status block updated with README snippet.

## Phase 10 — Onboarding polish, sync-both result, Ilmu2 guest detection, setup checklist, QA sweep (2027-01-01)

Decisions (user): sync-both result = dialog with two buttons (Periksa profil / Periksa KRS). Setup checklist lives at the top of Beranda `Pengumuman` area and auto-hides when every item is done; item "jadwal" stays unchecked when courses exist without slots and shows hint text. Delete-data gets its own section below developer mode.

### Task 37 — Ilmu2 guest detection + sync-both result + onboarding/legal/Settings layout (Worker 1, `../Eelmoo-wt-worker-1`, `worker/10-core`)
**Files:** Modify `assets/portal/ilmu2_extract.js`, `ui/portal/PortalViewModel.kt`, `ui/portal/PortalScreen.kt` (result dialog), `ui/onboarding/OnboardingScreen.kt`, `ui/legal/LegalScreen.kt`, `ui/settings/SettingsScreen.kt`, `res/values/strings.xml`; Test `PortalViewModelTest` (sync-both result → two actions), `OnboardingScreenTest`.
**Steps:**
1. `ilmu2_extract.js`: extend `isLoginDocument` → also true when `document.body.classList.contains('logged-out')`, or `body.textContent` matches `/guest access|you are not enrolled|not logged in/i`, or `.logininfo a[href*="login"]` exists and `.logininfo a[href*="logout"]` does not. Guest on `/my/courses.php` must send `ILMU2_AUTH_REQUIRED`. Add `node --check` + a JS unit fixture if a JS test harness exists; otherwise unit-test the Kotlin side and document manual check.
2. `PortalViewModel`: after SIAMIK success inside sync-both, result dialog exposes `onOpenProfile` and `onOpenKrs` (KRS opens `krs/confirm` even when the draft was just written); toast `Buka` routes to KRS when profile already saved. Test: `syncBothShowsProfileAndKrsActions`.
3. Onboarding: remove top-left wordmark on all pages; legal page content vertically centered (`Arrangement.Center`) with larger checkboxes; welcome page centered with lightweight vector illustration per page drawn via Compose `Canvas` (no assets), page transition `Crossfade` at `MotionTokens.STANDARD_MS`, respects reduced motion. Update `OnboardingScreenTest` (no duplicate `EELMOO` node on page 1; `Mulai` gating unchanged).
4. Settings: `Hapus data aplikasi` moved to its own last section below `Pengembang` (delete-data section after developer). `SettingsViewModelTest` unchanged.
5. `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL; `node --check app/src/main/assets/portal/ilmu2_extract.js`. Device smoke (exclusive): fresh install → onboarding visuals → legal centered; Settings bottom order: Pengembang → Hapus data; logout Ilmu2 (clear WebView cookies for ilmu2 host via debug build step or `adb` if available) → Sinkronkan Ilmu2 → `Perlu login` prompt appears; sync-both after SIAMIK login → dialog with two buttons.
**DoD:** tests + node check pass; lint 0 errors; status block updated; no commit/push.

### Task 38 — Setup checklist on Beranda (Worker 2, `../Eelmoo-wt-worker-2`, `worker/10-ui`)
**Files:** Create `ui/home/SetupChecklist.kt` (pure reducer: `SetupChecklist.from(profile: ProfileEntity?, courses: List<CourseEntity>, slots: List<ScheduleItem>, ilmu2Courses: Int, siamikKrs: Int): List<SetupItem>`), Modify `ui/home/BerandaViewModel.kt`, `BerandaUiState.kt`, `BerandaScreen.kt`, `res/values/strings.xml`; Test `SetupChecklistTest`.
**Interface:** `SetupItem(key: String, title: String, done: Boolean, hint: String?)` keys: `siamik_login_sync` (done when SIAMIK KRS count > 0 or profile from SIAMIK exists), `ilmu2_login_sync` (done when ilmu2 course count > 0), `profile` (profile != null && name/npm/prodi non-blank), `schedule` (done when every course has ≥1 slot; if courses exist and some lack slots → `done=false`, hint = "Ada mata kuliah yang belum punya jadwal. Buka Jadwal lalu pilih Atur jadwal."). Items are tappable: siamik/ilmu2 → Portal tab; profile → profile screen; schedule → Jadwal tab.
**Steps:**
1. Failing test `SetupChecklistTest`: all-empty → 4 items unchecked; courses without slots → schedule unchecked + hint; all done → empty list (checklist hidden); course with slots + profile + synced data → empty list.
2. Implement reducer + wire into BerandaViewModel (observe profile, courses, slots for active semester, ilmu2 course count, siamik KRS count). Checklist card rendered above `Pengumuman` only when list non-empty, titled `Mulai dari sini`; whole card disappears when complete.
3. `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL. No device access.
**DoD:** tests pass; lint 0 errors; status block updated; no commit/push.

### Task 39 — QA sweep: flows, notifications, announcements/update (Planner, after merge)
Checklist on device `TOGQ9PRWPVGMDIL7` (fresh install → onboarding → legal → setup checklist → SIAMIK login+sync → profile save → KRS confirm → schedule slot add → Ilmu2 login+sync → deadlines; background sync; airplane mode banner; notification: class reminder fires with offset, deadline reminder, new announcement → local notification, update dialog from `updates.json`; `start_new_semester` announcement → wizard). Each finding recorded in `.ai/STATUS.md` as `QA-##` with severity; blocking bugs fixed in a follow-up task, minor ones listed for user.

## Phase 11 — Welcome polish, apply-both sync, login loading fix, Ilmu2 tasks, semester detection (2027-01-01)

Decisions (user): onboarding = 4 pages; `Lewati` only page 1, `Kembali` on pages 2–4; creator + disclaimer + support links merged into one page; sync-both result gets `Terapkan keduanya` (saves profile + KRS draft rows into active semester); semester active is derived from transcript (`max semester + 1`, clamp 1..8, or profile `Semester: N` if SIAMIK shows it) and only applied after confirmation inside the sync result dialog; loading bar stops while user is on the login WebView and sync resumes automatically after login.

### Task 40 — Onboarding 4 pages + illustration/variant layout (Worker 2, `../Eelmoo-wt-worker-2`, `worker/11-ui`)
**Files:** Modify `ui/onboarding/OnboardingScreen.kt`, `res/values/strings.xml` (append keys only), `OnboardingScreenTest`.
**Steps:**
1. `ONBOARDING_PAGE_COUNT = 4`: page 0 welcome, page 1 fitur, page 2 kreator + catatan penting + link GitHub/Instagram/Saweria, page 3 legal. Remove the separate creator page or merge copy; ensure no duplicate creator text and no leftover wordmark.
2. Bottom row: page 0 → `Lewati` (jump to legal page 3) + `Lanjut`; pages 1–2 → `Kembali` (page-1) + `Lanjut`; page 3 → `Mulai` (gated on both checkboxes) and secondary `Kembali` if space allows (keep gating).
3. `OnboardingIllustration`: fixed aspect/size box (`Modifier.size(160.dp)`) or `aspectRatio(1f)` so the warning drawing is never stretched; keep Compose `Canvas` (no assets); respect reduced motion for `Crossfade`.
4. Legal page content vertically centered (`Arrangement.Center`), checkboxes larger, padding not stuck to top.
5. Update `OnboardingScreenTest`: pages count 04; page 1 shows `Lewati`+`Lanjut`; page 2 shows `Kembali` and no `Lewati`; legal `Mulai` disabled until both checkboxes; illustration modifier test not feasible — verify via device smoke by Planner.
6. `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL. No device access.
**DoD:** tests pass; lint 0 errors; status block updated; no commit/push.

### Task 41 — Portal sync-both apply, login loading fix, Ilmu2 tasks via AJAX, semester from transcript (Worker 1, `../Eelmoo-wt-worker-1`, `worker/11-core`)
**Files:** Modify `assets/portal/ilmu2_extract.js`, `ui/portal/PortalViewModel.kt`, `ui/portal/PortalScreen.kt`, `ui/portal/PortalUiState.kt`, `data/repository/SemesterRepository.kt` (only if an update-number API is missing), `res/values/strings.xml` (append keys only), tests `PortalViewModelTest`, `SiamikExtractTest`/JS fixture if present.
**Steps:**
1. **Login loading bar:** in `confirmLoginPrompt()`, set `isSyncing = false` and a `pendingSyncTab`; store the sync request that was blocked (`loginPromptTab`, e.g. `SYNC_BOTH`/`SYNC_SIAMIK`/`SYNC_ILMU2`). When `onPageVisited` reports an authenticated Ilmu2/SIAMIK page and `pendingSyncTab` matches, clear the pending flag and re-run the original sync request (for sync-both continue to SIAMIK). Test: `confirmLoginPromptStopsProgressAndResumesAfterLogin`.
2. **Sync-both apply:** extend `SiamikSyncResultUi` with `canApplyProfile`, `krsCount > 0`, `detectedSemester: Int?`, `currentSemester: Int?`; add `applySiamikSync()` in ViewModel that (a) saves profile from `profileDraftStore` into `ProfileRepository` when valid and different (clear draft), (b) imports KRS draft via existing KRS confirm/import repository path into the active semester without opening the confirm screen (courses with empty slots stay `Tanpa jadwal`), (c) if `detectedSemester` differs and user confirmed, updates active `SemesterEntity.number`, (d) emits success snackbar and closes dialog. Dialog gets third button `Terapkan keduanya`; keep `Periksa profil`, `Periksa KRS`, `Tutup`. Test: `applyBothSavesProfileAndKrsAndSemester`.
3. **Semester detection:** in `siamik_extract.js` profile parser, also capture `semester` when a `Semester`/`Semester Aktif` label exists; in `handleSiamikSync`, derive `detected = profileSemester ?: (max transcript semester numeric + 1).coerceIn(1, 8)` when transcript rows exist; pass to result UI. Only apply after `Terapkan keduanya` / explicit confirm in dialog. Unit test transcript semester 1..2 → 3, inactive/empty transcript → null.
4. **Ilmu2 tasks:** in `ilmu2_extract.js`, replace/augment month-calendar scraping with Moodle AJAX `core_calendar_get_action_events_by_timesort` (POST `/lib/ajax/service.php?sesskey=<sesskey>&info=core_calendar_get_action_events_by_timesort`, args `[0, limitnum=100, timesortfrom=now-180d, timesortto=now+180d, aftereventid=0]`) using `M.cfg.sesskey`; map action events (`mod_assign`, `mod_quiz` etc.) to existing task payload with `url`, `courseName`, `dueAt`, `submitted` from `action.event.actionable`/`event.action` if available; keep month-calendar scrape as fallback. `node --check` required; verify live on device after login (exclusive device).
5. Device smoke (exclusive, `TOGQ9PRWPVGMDIL7`): clear Ilmu2 cookies → Sinkronkan keduanya → login prompt → during Google login loading bar is NOT running continuously → after login sync resumes automatically; SIAMIK sync result dialog shows `Terapkan keduanya` and applies profile + KRS + semester; Ilmu2 sync shows tasks in Beranda/Tugas.
**DoD:** `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` BUILD SUCCESSFUL; `node --check app/src/main/assets/portal/ilmu2_extract.js`; lint 0 errors; status block updated; no commit/push.
