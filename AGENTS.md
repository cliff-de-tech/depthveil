# Contributor and agent instructions

Read docs/BLUEPRINT.md, docs/ARCHITECTURE.md, docs/BRAND_GUIDELINES.md and docs/ROADMAP.md first. The blueprint governs feature requirements; document any intentional architecture deviation in an ADR. The first owner-facing APK is intended to be feature-complete and polished, not an unfinished demo. Internal POCs are explicitly permitted to resolve risks.

- Do not claim features are implemented without verified code and tests.
- Use native Kotlin, Compose, offline-first data and shared editor/wallpaper rendering. Do not introduce a backend, analytics, ads, root, accessibility/overlay requirements or native Keyguard replacement.
- Keep source images private; minimize permissions and avoid logging personal data.
- Preserve draft/active snapshot isolation and handle ambiguous wallpaper picker results.
- Avoid inference or continuous render loops in the wallpaper service.
- Add meaningful tests and run lint, tests and builds before reporting completion. Document device-dependent limitations.
- Use versioned migrations, explicit dependency versions, licensed assets and minimal CI permissions. Never commit keystores, tokens or secrets.
- Keep PRs focused and update documentation when behavior changes. Do not publish a release or change signing/visibility without authorization.
