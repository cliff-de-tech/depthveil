# Android engineering handoff — v1.1

Approved 2026-12-08. Design: https://www.figma.com/design/V3bxKpucjm1vzccA77gd8C?node-id=1-46

The design is approved for implementation; physical feasibility remains unresolved. Implement 360 × 800 reference layouts adaptively using Compose system insets, not hardcoded fake status bars or camera cutouts. Respect font scaling and screen sizes. 16dp margins, 8dp spacing system, Material 3 navigation, minimum 48dp touch targets. Native OS system bars are rendered by Android.

Accepted code-stage amendments:
- Settings screens 16 and 20: no redundant Done action; Settings is a top-level destination.
- Screen 24: single Local storage heading, measured storage categories, never sample values.
- Screen 08: Undo/Redo grouped in toolbar; Before/After and mask overlay palette with selected ring and 48dp hit area.
- Clock Studio: non-linear horizontally scrollable Layout / Type / Material / Color / Position / Date / Presets tab row; consistent shared preview; top-right Preview action rather than bottom Done. Switches, navigation and swatches are semantic, functional controls. Preview OEM clock is simulation only.

## Implementation gates
1. Foundation + CI + isolated sample wallpaper compatibility experiment.
2. Confirm system picker destinations, duplicate clock behavior, cancellation, reboot and performance on A17; no assertion of success from an activity launch.
3. Full Compose editor and project library, bounded image import, ML Kit model readiness/segmentation and mask editor, complete Clock Studio, immutable revision/snapshot storage and shared live rendering.
4. Integration, privacy, accessibility, physical performance and release signing checks. First owner-facing full test remains v0.1.0 alpha; internal build is not that release.

This commit uses a single :app module with package boundaries initially, as permitted by the architecture. Hilt, Room, DataStore and ML Kit are deferred until their real integration; the foundation does not claim their functionality. System/light/dark selection is currently session state only. The sample renderer has no imported image, AI, configurable presets or project persistence. No release or persistent signing key has been created. Use a securely managed alpha key before distributing update-compatible test APKs.

Build baseline: AGP 8.9.2, Gradle 8.11.1, JDK 17, Kotlin 2.1.20, compile/target 35, min 31. This is a conservative compatibility baseline, not a claim of latest versions. Upgrade and audit before release, including target SDK policy. Official wrapper from Gradle v8.11.1, verified in CI against published SHA-256. See https://developer.android.com/build/releases/agp-8-9-0-release-notes and https://gradle.org/release-checksums/.

Run ./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug with SDK 35 and JDK 17. On GitHub, internal APK artifact is available only after successful CI; debug signing may change across runners. Do not treat artifacts as a release.
