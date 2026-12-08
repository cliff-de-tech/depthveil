# Phase 5.3 — Internal image editor and subject engine

Stacked on Phase 5.2 until PR #2 merges. This is not a release. Source changes require CI verification.

- Source-oriented 9:19.5 crop geometry with pan, zoom and reset.
- ML Kit subject segmentation beta1, explicit Play services availability and install requests, retry, cancellation that discards late results, no cloud image endpoint. Installation completion is rechecked rather than assumed; there is no percentage progress.
- Up to 16 subject patches, selectable with confidence-mask union; aggregate fallback when separate masks are unavailable.
- Source-space manual restore/erase, interpolated strokes, soft edge, bounded eight-step undo and redo, clear, Before/After and 48dp color targets.
- Bounded working image (1024 long edge); preview composites background, existing sample clock and masked foreground with the same crop transform. No actual wallpaper application.
- Model processing and bitmap creation off the main thread; brush strokes operate on bounded arrays. Runtime profiling and integration tests remain required.

Limitations: crop/mask/subject selection are temporary session state; they are not yet saved to Room or restored after navigation/process death. Changing subject selection replaces the pixel mask and history tracks pixels, not checkbox selection. Source remains immutable. Preview uses fixed sample typography and date, not the advanced Clock Studio. Imported renderer is a preview-only path pending shared service integration. No physical compatibility claim. Initial model download needs Play services and may require connectivity. Model accuracy, subject offset alignment, device memory and accessibility still require testing. Mask dimension is working-image pixels, not original resolution. No schema migration in this phase pending review of the exported v1 schema.

Reference: https://developers.google.com/ml-kit/vision/subject-segmentation/android

CI: lintDebug, testDebugUnitTest, assembleDebug. Unit coverage includes crop bounds, clipped subject union, confidence clamping, stroke interpolation, bounded history. Device gate: actual model download, multi-subject mask alignment, touch gestures, cancellation, performance, save/reopen, and native picker compatibility remain unverified.
