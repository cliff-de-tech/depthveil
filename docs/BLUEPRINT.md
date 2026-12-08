# Depthveil — Product Blueprint

**Version:** 1.1.0 | **Date:** 2026-12-08 | **Status:** Revised scope — full Clock Studio; technical validation pending  
**Owner:** Cliff-De-Tech / Clifford Opoku-Sarkodie  
**Approved brand:** Depthveil · DV Aperture monogram (concept 02) · “Your wallpaper. Beyond flat.” · primary violet `#8B5CF6`  
**Proposed application ID:** `dev.cliffdetech.depthveil`  
**Repository:** Existing repository, confirmed by owner; contents not inspected or modified.

## 1. Product definition

Depthveil is a native Android creative editor for building live depth-effect wallpapers from personally selected images. It extracts foreground subjects locally, draws a real-time digital clock between the original image and the extracted foreground, and applies the composition through the Android wallpaper picker. Users retain normal Android authentication and notifications. The app is not a replacement lock screen or a system clock modification tool.

**Problem:** Wallpaper collections restrict creative choice; users also face inaccurate cutouts, inflexible clock positioning, unnecessary network dependencies and performance overhead. Custom importing is already offered by competitors; our differentiation is the editing experience, local processing, transparent compatibility, low resource use and free core functionality.

**Audience:** Android customization enthusiasts, photographers, gamers, anime fans, minimalists and users of budget devices. Initial reference device: Samsung Galaxy A17 4G, 4 GB RAM, 1080 × 2340 display. The first release is intentionally Android-only.

**Principles:** User-owned images; no mandatory account, ads, subscription, watermark or server for MVP; no privileged device access; explicit consent for selected image access; accessible, honest interfaces; use native system authentication unchanged.

## 2. Scope and release boundaries

P0 = must ship for the release; P1 = desirable, may be deferred with explicit scope change; P2 = post-MVP. The lock-screen proof of concept (POC) is a prerequisite, not a completed deliverable.

| ID | Priority | Capability | Acceptance criteria |
|---|---|---|---|
| FR-01 | P0 | Onboarding and model readiness | Explain what is local, the initial model download, and device-dependent system-clock behavior; show readiness and retry; no account or forced network once ready. |
| FR-02 | P0 | Image import | System photo picker selects one image; cancellation leaves state unchanged; supported JPEG, PNG and static WebP decode or produce recoverable error; source is copied into private storage. |
| FR-03 | P0 | Crop and orientation | EXIF orientation handled; crop, pan, zoom and reset preview without distortion; masks and image share the same transform. |
| FR-04 | P0 | Automatic segmentation | User triggers local extraction, sees progress, can cancel/retry, and receives usable mask or a clear failure; no inference in wallpaper service. |
| FR-05 | P0 | Foreground selection | Select/deselect detected subjects, including multi-subject images; no detected subject offers retry, manual mask or flat mode. |
| FR-06 | P0 | Mask correction | Add/erase brush, adjustable size, undo/redo and reset; mask edges preview accurately; edits are non-destructive. |
| FR-07 | P1 | Tap-assisted segmentation | Optional MediaPipe point-guided selection, only if size and latency budgets pass; manual brush remains available. |
| FR-08 | P0 | Depth composition | Layer order background → app clock → foreground; depth on/off; clock can be placed in front for readability; no original image destruction. |
| FR-09 | P0 | Full Clock Studio | All P0 requirements CS-01–CS-12 below pass, including independent height/width, compact and stacked layouts, font weights, solid/gradient/glass-inspired finishes, independent date controls, adaptive fit, and reusable presets. |
| FR-10 | P0 | Preview | Editor and wallpaper renderer use equivalent transforms; lock/home simulations clearly labeled as approximations; user sees warning about original system clock. |
| FR-11 | P0 | Apply | Invoke Android live wallpaper picker; only system-supported destinations appear; cancellation does not replace active project; distinguish requested from confirmed application. |
| FR-12 | P0 | Project library | Create, name, reopen, duplicate and delete local projects; autosave draft; thumbnail; applied project protected until replacement or removal. |
| FR-13 | P0 | Restoration | Persist committed wallpaper snapshot; recover after process death and normal reboot, at least after first unlock; safe fallback if assets missing. |
| FR-14 | P0 | Compatibility guidance | Device help, duplicate-clock warning, supported OEM settings guidance and flat/clock-off fallback; never guarantee native clock suppression. |
| FR-15 | P0 | Settings and privacy | System/light/dark themes, storage use, delete projects, model status, privacy policy, licenses, accessibility; no hidden tracking. |
| FR-16 | P1 | Export | Save a static image without clock by default; optional frozen clock labeled static; use system media APIs; no watermark. |
| FR-17 | P1 | Edge refinement | Mask feather and edge smoothing; visual confirmation before commit. |
| FR-18 | P2 | Extended creative features | Parallax, motion effects, video, custom font imports, community, templates, sync and generated art are explicitly outside MVP. |

## 3. User journeys and screen map

### Primary flow

```mermaid
flowchart TD
  A[Launch or open library] --> B[Create project]
  B --> C[Select image via Photo Picker]
  C --> D[Crop and position]
  D --> E{Segmentation model ready?}
  E -->|No| F[Download or retry; manual/flat fallback]
  E -->|Yes| G[Extract subjects]
  F --> G
  F --> H[Manual mask or flat mode]
  G --> H[Select and refine foreground]
  H --> I[Customize clock and depth]
  I --> J[Preview and save draft]
  J --> K[System wallpaper picker]
  K -->|Confirmed if observable| L[Commit active snapshot]
  K -->|Cancelled or unconfirmed| J
```

Screen inventory: S01 onboarding (skip/revisit), S02 home/library, S03 system picker (external), S04 crop, S05 model setup/segmentation progress, S06 mask editor, S07 Clock Studio (layout, geometry, typography, color, material, effects, date, depth and preset panels), S08 preview/apply, S09 system wallpaper picker (external), S10 project details and deletion, S11 settings/storage/privacy, S12 compatibility help. Editor has Back, Save draft, Undo/Redo where applicable; no login screen. Accessible controls include 48dp touch targets, text labels, meaningful screen-reader descriptions, contrast checks and non-color-only status indicators. Figma designs must cover loading, empty, error, disabled, model-not-ready and unsupported states, as well as small/large screens and light/dark themes.

### Recovery scenarios

- Picker cancelled: no project or unchanged existing project. Corrupt/unsupported image: preserve draft and offer reimport. Large image: subsample decode, reject safely if needed; never allocate source at full resolution merely to show a preview.
- Offline model unavailable: explain setup requires connectivity; manual mask and flat mode remain usable. Model download failure: retry without losing crop. Poor mask: brush correction, subject choice, reset. No subjects: allow manual/flat mode rather than inventing a subject.
- Wallpaper apply cancelled: do not overwrite committed active configuration. If OEM result is ambiguous, mark unconfirmed, prompt user to verify; no false success.
- Source moved/deleted: private project copy remains available. Storage full: fail atomic save, preserve previous snapshot, show cleanup guidance. Delete active project: require replacement/removal first. Missing/corrupt snapshot: render a safe neutral fallback, never crash-loop.
- Time zone, locale, system time format changes: redraw visible clock promptly; process recreation reads persisted settings. Clock overlap: show guide to supported OEM clock settings only, offer clock-off/flat fallback.

## 4. Rendering and AI requirements

Original oriented image is the base layer (no inpainting required for static effect). Draw the app-owned clock on that layer; then draw selected foreground pixels using their alpha mask. Share image-to-screen crop/transform between renderer and editor, including surface dimensions and supported launcher zoom/offsets. Mask is editable, versioned and aligned to source coordinates. User can switch depth, set foreground selection, move/resize clock, hide date/clock. Warn when mask obscures excessive clock area; do not silently override user design. Keep all required renderer assets in a self-contained applied snapshot. Save draft and active snapshots independently; preview and active wallpaper engines can coexist, so prevent preview edits from mutating active state. On older Android APIs or OEMs without reliable destination/confirmation signals, degrade conservatively and document behavior; no bypasses.

ML Kit Subject Segmentation (beta, Google Play services model download) is the initial candidate; wrap it behind `SubjectSegmentationEngine` so it can be replaced. On-device inference after model installation is the intended experience. MediaPipe interactive segmentation is P1, subject to model distribution, licensing, accuracy and benchmark review. Manual mask editor is required regardless of provider. Validate human, animal, vehicle, illustration, anime and multi-subject inputs; quality varies with image and model. No claim of universal detection. No cloud AI, image uploading or continuous segmentation.

### 4.1 Clock Studio — mandatory launch scope (v1.1.0)

The owner requests full iOS 27-inspired clock customization, especially stretched clocks. Apple documents vertical resizing, font and transparency customization, and adaptive photo layouts; contemporary reporting documents the compact clock layout with retained font, weight and color controls. Depthveil implements an original Android wallpaper clock, not Apple's proprietary rendering engine or native keyguard. Six initial presets are Classic, Stretched, Compact, Stacked, Wide and Minimal; presets are starting points, not restrictions. All core controls below are free P0 requirements. Extra design decisions are proposed implementation defaults, subject to physical-device validation.

| ID | Priority | Requirement | Acceptance criteria |
|---|---|---|---|
| CS-01 | P0 | Layouts and geometry | Six presets; independent horizontal and vertical scaling, proportional resize lock, drag handles, free movement, pinch resize, reset and numeric/slider alternatives; no unexpected clipping or movement. | 
| CS-02 | P0 | Typography | Licensed sans, serif, rounded, condensed, futuristic and minimalist fonts; weight slider where supported, size, digit spacing and stacked line spacing; unsupported font axes clearly disabled; test all displayed glyphs. |
| CS-03 | P0 | Solid and gradient colors | Color presets, HEX and picker, sampled wallpaper palette and adaptive contrast suggestions; gradient stops and direction; manual override preserved. |
| CS-04 | P0 | Glass-inspired material | Solid, translucent and original clear-to-frosted glass-inspired clock finishes; adjustable opacity, frost, tint and edge highlight; use cached background samples and glyph masks, no Apple assets or claims of exact Liquid Glass equivalence; benchmark on A17. |
| CS-05 | P0 | Outline and shadow | Independent outline color/width, shadow color, offset and intensity; preserve bounds, preview and applied appearance match. |
| CS-06 | P0 | Localized time | System/12/24-hour time, optional AM/PM, supported localized numeral systems, localized separator and leading-zero behavior where configurable; correct at midnight/noon, DST and time-zone transitions. No seconds in MVP. |
| CS-07 | P0 | Independent date | Date visibility, supported localized formats, font, weight, size, color, position and alignment; clock/date can be linked or independent; compact time/date row supported. |
| CS-08 | P0 | Depth and readability | Foreground/clock order, depth toggle, mask-occlusion warning; independent clock/date depth behavior; user can restore readability without losing edits. |
| CS-09 | P0 | Smart fit and alignment | Optional adaptive size/position based on subject mask, safe canvas bounds and user-selected reserved areas; center/edge snapping and guides; manual placement locks and override. Real notification-driven repositioning is not promised because native notification geometry is not available through wallpaper APIs. |
| CS-10 | P0 | Presets and editing | Save, rename, reuse, reset and delete reusable clock presets; live preview, undo/redo and autosave; switching layouts retains compatible settings, active wallpaper stays unchanged until apply. |
| CS-11 | P0 | Shared renderer and fallback | Same geometry, typeface, material and compositing parameters in editor and service; cache glyph paths and downsampled blur; fall back to lightweight glass-inspired/solid appearance if necessary with explicit indication; never silently drop settings. |
| CS-12 | P0 | Accessibility and testing | Every gesture has labeled alternative controls; TalkBack, 48dp touch targets, contrast/occlusion guidance, screen-size variation, and golden tests across all presets and material modes; benchmark active/hidden rendering on A17. |

**Editor interaction:** select clock → drag to reposition or drag bottom/right resize handles → adjust Layout, Font, Color, Material, Effects, Date and Depth panels. Provide aspect lock, guides, undo/redo, preset save and reset. The preview uses a sample or actual time, clearly labeled as appropriate. System lock-screen preview is illustrative, not a guarantee of placement relative to native UI.

**Rendering contract:** separate clock layout, typographic shaping, glyph geometry, material fill, outlines/shadows and foreground compositing. Prefer licensed variable-font axes (e.g. `wght`, `wdth`) when supported, then bounded affine scaling for independent height/width; compute stable bounds across possible time strings, avoid digit jitter, and normalize position against actual surface dimensions. Use Canvas/Paint, cached glyph paths or alpha masks and precomputed/downsampled wallpaper blur for glass-inspired fill; no continuously running shader loop. Any optional advanced refraction implementation is gated by benchmarking. No Apple San Francisco font redistribution or Apple proprietary assets without appropriate license.

**System boundaries:** only app-owned wallpaper clock/date are customized. The operating system controls authentication, notification placement, native clock, quick controls and always-on display. Native clock suppression, system widgets, and real notification-aware layout are not promised; any richer integration is a separate feasibility decision. Preserve Phase 0 security constraints and the mandatory physical A17 proof of concept.

## 5. Device compatibility contract

Proposed `minSdk = 31` (Android 12); API 36 is the current Google Play baseline identified in research, recheck target SDK and other requirements before release; compile/target selection finalized during architecture. Guard newer APIs by version. Google Play services required for ML Kit automatic extraction; devices without the dependency may use manual editing if supported. Live wallpaper availability and destination options are controlled by OS and OEM. Do not promise lock-only wallpaper on all devices, hide system clock programmatically, guarantee depth over notifications, alter always-on display, replace keyguard, request root/ADB, or use accessibility/overlay tricks. Samsung A17 is P0 device; a physical Pixel or equivalent reference Android device is required before broad claims; Xiaomi/Redmi, Tecno/Infinix/itel and other OEMs are follow-on tests. Use emulator for lifecycle and screen layouts, not proof of OEM lock behavior.

Supported modes: (A) verified live depth on the supported destination with native clock visually resolved; (B) live depth with native clock present, explicit duplicate-clock warning and clock-off option; (C) flat/static wallpaper fallback as supported. Compatibility matrix must record model, firmware, OS, system picker options, screen behavior, security/notifications, and whether clock suppression is supported by user settings. Market claims reflect measured results, not intended functionality.

## 6. Proposed data and architecture boundaries

| Entity | Key fields / responsibility |
|---|---|
| Project | UUID, title, created/updated, draft revision, thumbnail, source reference, schema version |
| SourceAsset | Local relative path, dimensions, orientation normalized, type, optional hash; strip unnecessary metadata from derivatives |
| Mask | Asset reference, selected subject IDs, dimensions, revision and transform basis |
| Composition | Project ID, crop/scale/translation, depth enabled, mask version, clock config |
| ClockConfig | Schema version, layout ID, font ID/axes, font size, X/Y scales, aspect lock, normalized anchor, alignment, digit/line spacing, time format, numeral style, AM/PM and leading-zero options, visibility, depth order, adaptive-fit settings, material and effects |
| ClockMaterial | Solid/gradient/glass-inspired mode, colors/stops/direction, opacity, frost, tint, highlight, outline and shadow parameters |
| DateConfig | Visibility, localized format, font/weight/size/color, normalized anchor, alignment, depth order, linked/independent positioning |
| ClockPreset | ID, name, versioned clock/date configuration, creation/update timestamps |
| AppliedSnapshot | Immutable revision, renderer-ready assets, settings, requested destination and verification status; active references protected |
| Preferences | Theme, onboarding status, app settings and non-sensitive model readiness hints |

All metadata is local (Room candidate), simple preferences DataStore, assets app-private filesystem. Use versioned schema and safe migration. Atomic metadata/file updates: stage files, validate, commit references, then reclaim orphan files; handle interruptions, low storage and concurrent readers. No public backend endpoints, API keys, login, telemetry or network service required. Proposed modules: Compose UI, domain/use cases, data/repository, segmentation, editor/rendering, wallpaper service. Kotlin, coroutines, Canvas, Room, DataStore, Hilt candidate; Phase 3 will decide exact module granularity, dependencies, API guards and Gradle versions. GitHub Actions for builds/tests and reproducible debug APK artifacts is proposed; no repo changes made.

## 7. Nonfunctional requirements and measurable release gates

These are provisional targets, not benchmarks. Record device firmware, build, thermal state, image size, battery mode and test procedure. Use release-like builds, not debug alone.

| ID | Metric | Target / test |
|---|---|---|
| NFR-01 | Inference | Median ≤5 s warm model on reference A17 for 20 representative images with capped input size; report p95, cold startup and failures separately. |
| NFR-02 | Memory | Steady visible wallpaper process PSS target ≤80 MiB where practical; capture app/service combined and peak editing separately; no OOM on large-image or repeated edit tests. |
| NFR-03 | Rendering | Minute-boundary redraw, plus visibility/configuration/surface changes; no continuous frame loop in normal static-depth mode. Invisible engine schedules no periodic draws. |
| NFR-04 | Clock correctness | Within 1 s of minute transition while visible in normal conditions; refresh immediately on return, time/zone change; no guaranteed always-on display behavior. |
| NFR-05 | Battery | Target ≤1 percentage point added drain vs static wallpaper across matched 8-hour runs; repeat ≥3 runs and report variability. |
| NFR-06 | Reliability | 0 crashes/ANRs in core scripted smoke suite, 100 apply/edit/visibility cycles and 5 reboot/restore cycles on reference device; cancellation and errors preserve active revision. |
| NFR-07 | Offline | After model setup, create/edit/save/apply with airplane mode and verify no image upload; separately document SDK network behavior and model updates. |
| NFR-08 | Storage | Initial working asset budget target ≤25 MiB per typical project, excluding imported original; show storage usage, preserve active assets on cleanup. |
| NFR-09 | Accessibility | 48dp targets, TalkBack-readable controls, font scaling and contrast tested; clock itself is decorative, not a substitute for accessible system time. |
| NFR-10 | Security | No broad photo-library permission, overlay, accessibility service or root; service protected with platform binding permission; audit merged manifest and dependency data practices. |

For A17, two full 1080×2340 ARGB_8888 buffers cost about 19.28 MiB total before model/runtime/surface allocations. Bound decoded pixels, avoid simultaneous unnecessary full-size copies, release invisible-engine resources as appropriate, and use memory-trim callbacks. Proposed capped editing decode: longest edge ~2560 px, adjusted by benchmark and actual screen; do not confuse compressed file size with decoded memory.

## 8. Privacy and security requirements

- Use Android Photo Picker; avoid broad media/storage permissions. Copy only explicitly selected input. Store image, mask and project assets privately; exclude personal image assets and related metadata from both cloud backup and device-transfer rules where supported. Verify OEM backup behavior. No image upload, analytics, ads or advertising identifiers added by Depthveil MVP; audit third-party SDK data behavior before publishing statements or Play Data safety disclosures.
- Do not log image bytes, personal paths or EXIF location; normalize orientation and remove unnecessary metadata from generated assets. Use bounded decoding, validation of type/dimensions, safe paths and cancellation for untrusted files.
- Keep Android keyguard, PIN, biometrics, emergency calls and notification privacy untouched. Bind wallpaper service with `android.permission.BIND_WALLPAPER` as platform requires. Do not collect lock-screen notifications, location, contacts, camera or credentials.
- Deletion removes unreferenced private assets, thumbnails and metadata; system-managed applied wallpapers, exported images, original gallery files and external backups are outside app deletion scope and must be explained. No account means no account-deletion flow; provide local data deletion and privacy policy.
- Store no signing keys in repo. Use dependency review, license notices for fonts and models, reproducible CI, signed release artifacts, minimal GitHub Actions permissions and secret scanning. Verify actual Google Play policy/SDK obligations when publishing.

## 9. Milestones and engineering backlog

| Milestone | Outcome | Exit criteria |
|---|---|---|
| M0 — Technical spike | Hardcoded foreground mask + clock wallpaper, then import/segmentation; no polished UI | Validate actual A17 lock behavior, picker destinations, duplicate clock, normal unlock/notifications, home behavior, lifecycle, persistence and basic memory. |
| M1 — Core project foundation | Native scaffold, navigation, local persistence, photo import, CI | Build passes; project survives restart; errors and cancellation tested. |
| M2 — Editor | Crop, model readiness, automatic mask, manual correction | Dataset tested; undo/redo and transforms correct; offline fallback. |
| M3 — Clock and service | Shared rendering, styles, live picker integration, snapshots | CS-01–CS-12 verified; real time correct; shared preview/active rendering; glass and stretch benchmarks; lifecycle/confirmation/reboot tests pass. |
| M4 — Product completion | Library, settings, privacy, compatibility guidance, accessibility | Core functional requirements accepted; no blockers; approved brand applied. |
| M5 — Beta | A17 and second OEM/reference device, battery and memory tests, distribution | Test matrix and benchmark report; fix critical defects; publish only verified claims. |
| M6 — Release | Signed AAB, store materials, policy review | All P0 requirements and release gates met or explicitly revised by owner; P1 deferrals documented. |

Order: M0 may proceed in parallel with Phase 3 architecture and Phase 4 design, but must pass before major implementation investment. If POC cannot achieve practical lock-screen depth on the A17 without insecure workarounds, stop and obtain owner approval for a home-screen-first/editor pivot, rather than silently redefining the product. If lock works but duplicate clock is unavoidable, document and evaluate whether user accepts the fallback. No dates promised; development hardware availability is a constraint.

## 10. QA plan and release criteria

Unit: clock formatter/time-zone, crop and mask transform math, compositing layer order, asset validation, snapshot state, migration and cleanup. Instrumented: Photo Picker contract and cancel, editor state, storage errors, service lifecycle, multiple engines, visibility, configuration changes, reapply, restart and reboot. Visual golden images: portrait, landscape, multi-subject, transparent PNG, anime, hair/fur, no subject, high-resolution image, off-screen mask and clock occlusion. Manual: verify real A17 and second reference device, secure lock, notification behavior, system clock duplication, unsupported modes, low-memory pressure, battery comparison, TalkBack. Record OS version, firmware, actual outcomes and limitations. Security: merged manifest, backup exclusions, local logs, airplane-mode flow, dependencies, release signing. Release gate: no open critical/high user-impact issues; verified P0 stories; acceptance and benchmark evidence; store copy, policy disclosures, icon licensing and target SDK confirmed; founder approves launch.

## 11. Brand and commercialization

Approved DV Aperture concept 02; apply chosen existing vector asset (no recreation or alteration without approval). Palette: `#8B5CF6`, `#C4B5FD`, `#6D28D9`, `#0C0914`, `#171321`, `#F5F3FF`, `#A1A1AA`. Proposed typefaces Outfit (brand), Inter (UI), JetBrains Mono (technical). Verify actual font assets and licenses. Material 3, restrained animations, light/dark support; restrained, cached clock-specific glass effects; no required UI-wide live blur. Proposed store name “Depthveil: Depth Wallpaper”; validate availability, title policy and trademarks before release. Core free and no ads/account/watermark in MVP. Optional premium packs or advanced effects may be considered later only with owner approval; no payment integration now. No server hosting bill required for local core; Play developer registration, hardware and optional distribution services may cost money.

## 12. Risks, open decisions and change control

| Risk | Rating | Action |
|---|---|---|
| OEM native clock duplication / lock live wallpaper unavailable | Critical | M0 on actual A17; compatibility fallback or explicit product pivot. |
| AI model beta/dependency/download | High | Provider abstraction, manual fallback, benchmark, check SDK changes. |
| Memory, battery, thermal cost | High | Capped bitmaps, event-driven rendering, real device profiling. |
| Mask quality on anime/hair/multi-subject | Medium | Curated test corpus, manual brush, optional interactive engine. |
| OS backup/SDK data practices | High | Exclusions, manifest and network audit, truthful disclosures. |
| Preview/apply/reboot inconsistencies | High | Immutable snapshots, lifecycle tests, OEM compatibility matrix. |
| Brand availability and font licensing | Medium | Formal clearance and asset license audit before publishing. |
| Development hardware unavailable | High | Use CI for build artifacts where feasible; actual physical device test remains mandatory. |

Open decisions: exact repo identifier and existing contents; final font package; target/compile SDK at release; model/asset size cap after measurement; whether interactive MediaPipe and static export ship in v1; fallback acceptance on A17; actual device coverage; project license and distribution approach. Owner-approved brand decisions are distinct from proposed scope and implementation choices. Change requests should identify affected FR/NFR IDs, cost/risk, and owner decision; version blueprint accordingly. No application built, repository modified, or device testing performed in Phase 2.

### v1.1.0 change record

Expanded FR-09 into mandatory Clock Studio CS-01–CS-12 per owner request; updated S07, clock/date/preset model, M3 exit gate and references. All clock features remain app-owned and subject to performance and compatibility tests; exact ranges, licensed font selection and glass-rendering fidelity are Phase 3 decisions. No APK, repository changes or device verification performed.

## 13. Authoritative technical references

- Apple iOS 27 Lock Screen guide: https://support.apple.com/guide/iphone/create-a-custom-lock-screen-iph4d0e6c351/27/ios/27
- iOS 27 compact clock (secondary reference): https://www.macrumors.com/how-to/ios-use-compact-lock-screen-clock/
- Android Canvas: https://developer.android.com/reference/android/graphics/Canvas
- Android Paint / variable font settings: https://developer.android.com/reference/android/graphics/Paint


- Android WallpaperService: https://developer.android.com/reference/android/service/wallpaper/WallpaperService
- Android WallpaperService.Engine: https://developer.android.com/reference/android/service/wallpaper/WallpaperService.Engine
- Android WallpaperManager: https://developer.android.com/reference/android/app/WallpaperManager
- Android Photo Picker: https://developer.android.com/training/data-storage/shared/photo-picker
- ML Kit subject segmentation: https://developers.google.com/ml-kit/vision/subject-segmentation/android
- ML Kit subject segmentation status: https://developers.google.com/ml-kit/vision/subject-segmentation
- Android Auto Backup: https://developer.android.com/identity/data/autobackup
- Google Play target SDK: https://developer.android.com/google/play/requirements/target-sdk

**Next deliverable:** Phase 3 — architecture and technical specification (ADRs, module dependency graph, schema, rendering and lifecycle contracts, CI, tests and M0 prototype build plan). Phase 2 is drafted and ready for owner review; implementation approval is separate.