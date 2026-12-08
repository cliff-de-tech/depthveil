# Depthveil — System architecture and engineering specification

Version 1.0.0 • 2026-12-08 • Proposed implementation, not validated
Product blueprint: v1.1.0 • First user-facing alpha: v0.1.0

## Decisions and constraints

Native Kotlin Android, Jetpack Compose and Material 3, MVVM with unidirectional state flow and pragmatic clean architecture. Hilt for DI, Coroutines/Flow for asynchronous work, Room for structured local records, DataStore for global preferences, Android Photo Picker for import, Canvas for shared composition, WallpaperService for application. Provisional minSdk 31; choose and pin a compatible stable AGP/Kotlin/JDK/compileSdk toolchain before implementation; target current Play requirements before publication. No separate backend, account, root, accessibility service or overlay. ML Kit subject segmentation is beta and model download is required; abstraction and manual fallback mandatory. MediaPipe interactive segmentation is P1, not a blocking dependency. All image inference is local after model installation.

## Module boundaries

| Module | Responsibility |
|---|---|
| :app | Composition root, navigation, manifest, app lifecycle, dependency wiring |
| :core:model | Pure Kotlin domain entities, immutable configs, typed errors, normalized geometry |
| :core:data | Room, DataStore, private image files, project repository, applied snapshot store |
| :core:imaging | EXIF-aware decoding, sampling, crop transforms, mask editing, segmentation adapters |
| :core:render | Shared clock layout, font metrics, transforms, material shaders, compositor, bitmap cache |
| :core:designsystem | Depthveil Material 3 theme and accessible reusable Compose components |
| :feature:editor | Crop, extraction, mask, clock studio, preview, draft state |
| :feature:library | Project creation, thumbnails, rename, duplicate and delete |
| :feature:settings | Privacy, storage, compatibility, model status and themes |
| :wallpaper | Android WallpaperService, engine lifecycle, active and preview snapshot loading |

Start with this logical partition; consolidate Gradle modules where it reduces complexity until boundaries stabilize. Domain types and interfaces never depend on Android UI. Feature modules consume repository/use-case contracts, not concrete database or ML Kit types. Render depends on model and Android graphics but not Compose, Room or segmentation. Wallpaper consumes render and applied-snapshot access only; no inference. Prefer one process initially, measure PSS for the whole process when wallpaper is active and editor is closed.

```mermaid
flowchart TD
    APP[App composition root] --> F[Feature UI / ViewModels]
    F --> D[Domain contracts and use cases]
    D --> R[Repositories]
    R --> P[Room / files / DataStore]
    D --> S[Segmentation adapter and mask editing]
    F --> C[Shared compositor]
    W[WallpaperService] --> C
    W --> A[Immutable applied snapshot]
    A --> P
    C --> G[Clock and graphics engines]
```

## Contracts

Use suspend functions and typed outcomes for long-running work; cancellation propagates, including dropping stale model callbacks. UI exposes StateFlow<EditorUiState> and one-shot events. IO and CPU dispatchers are injected for testing.

```kotlin
interface ProjectRepository {
    fun observeProjects(): Flow<List<WallpaperProject>>
    suspend fun load(id: ProjectId): WallpaperProject?
    suspend fun saveDraft(draft: ProjectDraft): RevisionId
    suspend fun duplicate(id: ProjectId): ProjectId
    suspend fun delete(id: ProjectId)
}
interface SubjectSegmenter {
    suspend fun readiness(): ModelState
    suspend fun prepare(): ModelState
    suspend fun segment(input: ImageInput): SegmentationResult
}
interface SnapshotStore {
    suspend fun stage(project: ProjectId, revision: RevisionId): SnapshotId
    suspend fun active(): AppliedSnapshot?
    suspend fun candidate(): AppliedSnapshot?
    suspend fun commit(id: SnapshotId)
    suspend fun discardCandidate(id: SnapshotId)
}
```

Illustrative contracts; define domain models and failure types before compilation. Avoid storing large bitmap data in UI state, bundles or Room. Use files and small immutable metadata.

## Data schema and storage

Room tables: projects(id UUID, name, createdAt, updatedAt, currentRevisionId); revisions(id UUID, projectId, sourceAssetId, maskAssetId nullable, composition JSON versioned, clockConfig JSON versioned, createdAt); assets(id UUID, relativePath, type, width, height, checksum, sizeBytes); clock_presets(id UUID, name, schemaVersion, configJson); snapshots(id UUID, revisionId, renderAssetPaths, state, createdAt). Index foreign keys and updatedAt. Use transactional metadata updates, migration tests and explicit reference tracking; protect any asset referenced by active or candidate snapshots. Keep source and masks in filesDir with private permissions; cacheDir is disposable thumbnails/transients only. Atomic writes via temporary file and rename, validate checksum and schema before publishing, garbage collect only unreferenced assets. DataStore contains theme, onboarding completion, preferred units and compatibility hints; image content excluded from Auto Backup and device transfer per privacy requirements.

ClockConfig fields: layout enum, fontId, sizeNormalized, scaleX, scaleY, weight or supported font axes, tracking, lineSpacing, anchorX/Y, alignment, timeFormat, numeralStyle, material enum, color/gradient stops, opacity, frost, stroke, shadow, showClock, dateConfig, occlusion mode, adaptiveFit. DateConfig independent format, font, size, color, position. Use bounded finite values, schema versions and safe defaults. Normalize positions and crop geometry against the intended wallpaper viewport, preserving aspect ratio and original orientation.

## Image processing

1. Use system picker; copy the selected image into private storage with bounded size, validate format/decoding and EXIF orientation.
2. Downsample for inference and preview; maintain transforms from original oriented source to working image and mask. Avoid full-resolution decode for oversized files.
3. Request model readiness; download with consent/clear progress. Use ML Kit output masks and subject selection. Never infer in the wallpaper service.
4. Compose selected subjects with alpha, brush add/erase, adjustable size and bounded undo/redo; save masks non-destructively. Optional MediaPipe selection via same contract.
5. Produce display-sized render assets; handle no subject, model unavailable, cancellation, corrupt files and memory pressure with manual/flat fallback.
6. Retain the original for future edits, use private storage, never upload photos.

## Shared rendering and Clock Studio

Render original background, live clock/date, then masked foreground (or clock in front when selected). Cache immutable background and foreground at target resolution. Reuse Paint, paths, matrices, typefaces and masks; compute layout with actual glyph bounds for each time string. Clip to viewport; apply clock width and height independently with normalized anchors; support compact/classic/stacked/wide/minimal/stretch presets. Prefer variable font width/weight axes where available, fall back to geometric transforms and supported font weights. Support font selection, spacing, alignment, independent date and 12/24/system formats; localized digits, RTL and locale changes. Smart fit is heuristic, based on available space and mask coverage; warn about unreadable clocks without silently overriding user intent.

Solid and gradient materials use Canvas paints; clear/frosted glass is a Depthveil-specific approximation using a cached background sample, tinted fill, edge highlights and optional blur. Android 13+ RuntimeShader is an optional enhanced path; capability-check and fall back to cached Canvas effects on API 31/32 or problematic GPUs. Do not copy Apple fonts/assets. User can adjust material, transparency, frost, outline and shadows. Avoid full-screen continuous blur. Editor gestures can render interactively while visible; wallpaper redraw only on necessary events. Test deterministic rendering at fixed time, compare golden images and verify visual parity with actual wallpaper viewport and crop behavior.

## Wallpaper lifecycle and safety

WallpaperService creates independent Engine instances for system previews and active wallpaper. Track surface readiness, visibility, size, offsets and destruction; schedule only when visible. Render on surface creation/change, visibility, configuration/time/zone/locale events and the next minute boundary. Cancel scheduled work and release instance-owned buffers on destruction; no wake locks, foreground service or perpetual FPS loop. Observe current time on resume, not a stale incremented counter. Treat shared cache ownership explicitly.

Stage an immutable candidate snapshot separately from the active snapshot before launching the system live wallpaper chooser. Never replace the committed wallpaper merely because editing/saving occurs. Engine uses isPreview to resolve candidate vs active state where supported. Android picker results and active service identity cannot always prove which revision was accepted, especially when reapplying the same service; investigate this on-device during POC. On ambiguity retain previous revision and require explicit confirmation/retry, with no false success claim. Recover after process death or reboot (at least after first unlock); safe fallback if assets unavailable.

Native Android Keyguard owns authentication, notifications, shortcuts and native clock. Public wallpaper APIs do not promise control of system clock suppression, independent lock-only selection, notification positions or always-on display. Provide tested device-specific instructions, visible warnings and clock-off/flat fallback. Do not replace Keyguard. The POC must establish supported destinations, behavior of picker cancellation and duplicate-clock handling before committing to a lock-screen marketing claim.

## Security and failure handling

Photo Picker only; avoid broad media/storage permissions. No personal image uploads, ads, trackers or mandatory account. Network may be needed for initial ML Kit model download; do not claim initial setup is offline. Exclude source images, masks, presets and snapshots from unintended backup; test backup rules. Sanitize filenames, use bounded decode limits, isolate corrupt assets, avoid logging file paths or photo data. Handle storage full, model unavailable, permission revoked, process death, low memory and unsupported devices with meaningful recovery. All bundled fonts and assets require redistribution-compatible licensing and notices.

## Cloud build and distribution

Use checked-in Gradle wrapper, pinned dependencies and version catalog, Java toolchain aligned with AGP, and a GitHub Actions Android build on PRs and main. First run wrapper validation, lint, JVM tests and assembleDebug; add instrumentation on a compatible emulator and screenshot regression tests. Use minimal workflow token permissions; pin third-party actions to reviewed commit SHAs; no secrets in PR builds or logs. Separate release workflow on manually approved tags; verify signing and checksum, attach APK to GitHub Releases. Persistent alpha signing key must be generated and managed securely outside the public repo; store protected secrets, never check in keystores. A normal runner-generated debug key can change across builds and prevent in-place updates. Keep release and alpha signing distinct. GitHub-hosted CI is not evidence of physical Samsung compatibility.

## Verification and release gates

Internal POC: simple image/clock/mask composition, native picker, visible system clock and lock/home behavior, process death/reboot and actual A17 performance. It is an engineering gate, not a substitute for the polished alpha. If phone behavior blocks core use, revise scope/compatibility before feature completion.

Feature-complete alpha: every P0 requirement in blueprint v1.1.0 (including CS-01–CS-12) passes automated/manual acceptance; full light/dark UI, functional mask editor, complete Clock Studio, project library, settings, recoverable failures, no mock features. Run unit tests for geometry, text bounds, minute scheduling, mask operations, data validation; Room migrations, snapshot state, offline and process recreation integration tests; screenshot tests at different font scales, locales and sizes. Record build SHA, APK hash, device model/OS, failures and limitations.

Provisional A17 targets: median warm segmentation <=5 s on representative photos; steady-state wallpaper-only app PSS <=80 MiB where practical; extra battery drain <=1 percentage point over an 8-hour matched static-wallpaper baseline; no inference/render loop when hidden. Measure via controlled physical-device tests, not estimates. Provide in-app opt-in diagnostic report (no sensitive image data) for phone-only testers. No claim of bug-free or universal compatibility.

## Technical references

- https://developer.android.com/reference/android/service/wallpaper/WallpaperService
- https://developer.android.com/reference/android/service/wallpaper/WallpaperService.Engine
- https://developer.android.com/reference/android/app/WallpaperManager
- https://developer.android.com/reference/android/graphics/Canvas
- https://developer.android.com/reference/android/graphics/RuntimeShader
- https://developers.google.com/ml-kit/vision/subject-segmentation/android
- https://developers.google.com/edge/mediapipe/solutions/vision/interactive_segmenter
- https://developer.android.com/training/data-storage/shared/photopicker
- https://developer.android.com/identity/data/autobackup
- https://developer.android.com/build/building-cmdline
- https://docs.github.com/actions

Implementation, SDK versions, signing keys and APK are not yet present. Confirm choices against current documentation and tests when scaffolding.
