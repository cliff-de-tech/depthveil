# Phase 5.2 — Application foundation

Design reference: https://www.figma.com/design/V3bxKpucjm1vzccA77gd8C?node-id=1-46

Foundation PR #1 was merged after CI #3 and #4 succeeded. This separate milestone implements native navigation, persistent onboarding and themes, actual private photo imports, project details, library rename/duplicate/delete and measured source-file storage. Settings is a top-level destination without a Done CTA; storage has one heading. Real system bars and Material 3 navigation are used instead of the Figma status bar illustration.

Acceptance checks:
- First launch shows onboarding; finish and restart; guide remains accessible.
- Switch theme, restart, verify persisted selection and system mode.
- Cancel Photo Picker: no draft. Import supported photo: source copy, dimensions and project appear.
- Unsupported/oversized/corrupt photo: recoverable message, no project.
- Open, rename, duplicate and delete draft; duplicated immutable source remains readable after deleting one project.
- Storage reflects actual private source bytes rather than fixture numbers.
- Verify navigation and back behavior, small-screen/large-font accessibility, process recreation and memory under repeated imports.
- Run lintDebug, testDebugUnitTest, assembleDebug. Inspect generated Room schema; device integration tests still required.

Not implemented here: crop transform, segmentation/model download, mask editor, complete Clock Studio, applied snapshots, imported live wallpaper, persistent signing, full storage categorization or font assets. Internal built-in compatibility sample remains accessible from Settings. The full alpha remains gated by the blueprint and physical A17 verification.
