# Phase 5.7 — First polish and quality pass

Internal v0.0.8; not alpha. Stacked on PR #6 until the persistence branch passes and merges.

Adds bounded mask-region occlusion estimation, optional subject-aware position suggestions, photo-sampled contrast recommendation, pinch size adjustment with slider alternatives, reset layout sizing, accessible switch descriptions, fixed typography hierarchy and compatibility/privacy guidance. Shared renderer caches clock/date geometry and uses a stable two-digit reference region to reduce size jitter. Exact glyph overlap, full text shaping and visual goldens remain pending. Pinch gestures currently record individual changes; grouping and explicit resize handles remain open. No automatic movement or native clock modifications.

## Acceptance audit (source-level only)
| Requirement | Status / remaining verification |
|---|---|
| FR-01–06 | Source paths implemented; real model/gesture/error tests required |
| FR-08–13 | Source paths implemented; actual picker, process death, reboot, snapshot and autosave tests required |
| FR-14–15 | Partial guidance/privacy/storage; formal privacy policy, notices and accessible device tests pending |
| CS-01 | Six layouts, sliders, movement, pinch; explicit handles and gesture grouping pending |
| CS-02 | Outfit, Inter and JetBrains Mono with pinned OFL provenance and weight ranges, plus system families; glyph/fallback testing and further font categories pending |
| CS-03 | Palette, HEX, gradient, sampled contrast; full color picker pending |
| CS-04–05 | Canvas materials and effects; visual quality and performance benchmarks pending |
| CS-06 | Time/numerals and boundary tests; localized separator, shaping and DST validation pending |
| CS-07 | Independent date, above/below clock and compact inline row; visual alignment validation pending |
| CS-08–09 | Layer ordering and approximate mask-region guidance; user-selected reserved areas and placement locks pending |
| CS-10 | Presets and autosave proposed in PR #6; runtime/fault validation pending |
| CS-11 | Shared renderer and caches; fallback disclosure and device validation pending |
| CS-12 | Some labels, target sizes and JVM tests; TalkBack, goldens, screen sizes and performance tests pending |

Tests: ReadabilityTest checks clear/opaque masks, position suggestions and contrast calculations. Full quality gates: lint/test/assemble, instrumented persistence/lifecycle/picker tests, bundled font glyph and quality validation, bounded detailed render assets (2340 edge/3 MP) performance validation, physical A17 compatibility POC, measured performance, signed build and explicit release approval. Do not equate source completion with P0 acceptance.

Additional quality pass: original private source decoded for applied assets at up to 2340 px / 3 MP, with interpolated 1024-edge mask; unmodified licensed font binaries and accessible license notices; date placement modes remain backward-readable from prior JSON. Approximate linked positions and compact row require visual tests. APK artifact includes signing-certificate fingerprint. Default debug signing remains ephemeral on clean CI runners; no stable signing or release key has been configured.
