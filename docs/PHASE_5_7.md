# Phase 5.7 — First polish and quality pass

Internal v0.0.7; not alpha. Stacked on PR #6 until the persistence branch passes and merges.

Adds bounded mask-region occlusion estimation, optional subject-aware position suggestions, photo-sampled contrast recommendation, pinch size adjustment with slider alternatives, reset layout sizing, accessible switch descriptions, fixed typography hierarchy and compatibility/privacy guidance. Shared renderer caches clock/date geometry and uses a stable two-digit reference region to reduce size jitter. Exact glyph overlap, full text shaping and visual goldens remain pending. Pinch gestures currently record individual changes; grouping and explicit resize handles remain open. No automatic movement or native clock modifications.

## Acceptance audit (source-level only)
| Requirement | Status / remaining verification |
|---|---|
| FR-01–06 | Source paths implemented; real model/gesture/error tests required |
| FR-08–13 | Source paths implemented; actual picker, process death, reboot, snapshot and autosave tests required |
| FR-14–15 | Partial guidance/privacy/storage; formal privacy policy, notices and accessible device tests pending |
| CS-01 | Six layouts, sliders, movement, pinch; explicit handles and gesture grouping pending |
| CS-02 | System families only; licensed bundled fonts, capability detection and glyph tests pending |
| CS-03 | Palette, HEX, gradient, sampled contrast; full color picker pending |
| CS-04–05 | Canvas materials and effects; visual quality and performance benchmarks pending |
| CS-06 | Time/numerals and boundary tests; localized separator, shaping and DST validation pending |
| CS-07 | Independent date; linked and compact inline modes pending |
| CS-08–09 | Layer ordering and approximate mask-region guidance; user-selected reserved areas and placement locks pending |
| CS-10 | Presets and autosave proposed in PR #6; runtime/fault validation pending |
| CS-11 | Shared renderer and caches; fallback disclosure and device validation pending |
| CS-12 | Some labels, target sizes and JVM tests; TalkBack, goldens, screen sizes and performance tests pending |

Tests: ReadabilityTest checks clear/opaque masks, position suggestions and contrast calculations. Full quality gates: lint/test/assemble, instrumented persistence/lifecycle/picker tests, licensed font assets, full-resolution render assets, physical A17 compatibility POC, measured performance, signed build and explicit release approval. Do not equate source completion with P0 acceptance.
