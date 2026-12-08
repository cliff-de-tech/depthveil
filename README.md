<div align="center">

<img src="assets/branding/aperture/readme-hero.svg" alt="Depthveil — Your wallpaper. Beyond flat." width="100%" />

# Depthveil

**An Android wallpaper studio for a screen that's unmistakably yours.**

[![Status: In development](https://img.shields.io/badge/status-in%20development-8B5CF6?style=flat-square)](docs/ROADMAP.md)
[![Platform: Android](https://img.shields.io/badge/platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](docs/BLUEPRINT.md)
[![Kotlin](https://img.shields.io/badge/planned-Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](docs/ARCHITECTURE.md)
[![Jetpack Compose](https://img.shields.io/badge/planned-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](docs/ARCHITECTURE.md)

[Product vision](#the-vision) · [Clock Studio](#clock-studio) · [Architecture](#engineering) · [Roadmap](#roadmap) · [Documentation](#documentation)

</div>

> **Development status:** Planning and architecture are documented. Application implementation and physical-device validation are pending. No APK is available yet. The first intended user-facing release is a polished, feature-complete **v0.1.0 alpha**.

## The vision

Your favorite photograph, artwork or illustration deserves more than a static backdrop.

Depthveil is a native Android personalization studio designed to bring depth to your own images. Import a wallpaper, isolate its foreground using on-device AI, and compose a live clock that sits naturally between image layers. Refine the result until it feels uniquely yours.

No mandatory account. No predefined wallpaper collection required. No planned advertisements or watermarks in the alpha.

## Clock Studio

<div align="center">
  <img src="assets/branding/aperture/clock-studio-concept.svg" alt="Illustrative classic, stretched glass and stacked depth clock concepts" width="100%" />
  <sub>Design concepts, not screenshots of an implemented application.</sub>
</div>

Inspired by modern lock-screen personalization, Clock Studio is intended to give you independent control over clock geometry, typography, materials and placement.

| Capability | Planned experience |
| --- | --- |
| **Clock layouts** | Classic, vertically stretched, compact, stacked, wide and minimal |
| **Shape and typography** | Independent width and height, font size, weight, tracking and spacing |
| **Visual materials** | Solid, gradient, clear glass and frosted-glass-inspired finishes |
| **Color and effects** | Custom colors, wallpaper-derived colors, opacity, outlines and shadows |
| **Composition** | Drag, align, snap, smart-fit and position the clock in front of or behind the subject |
| **Date and time** | Independent date styling, locale-aware time and 12/24-hour formats |
| **Presets** | Save and reuse personalized clock configurations |

All core Clock Studio controls are intended to be free in the alpha. Glass rendering is Depthveil's own implementation, not Apple's proprietary Liquid Glass.

## Make it yours

The planned creation flow is deliberately simple:

1. **Import** — Choose an image using Android's system photo picker.
2. **Compose** — Crop, zoom and position your wallpaper.
3. **Extract** — Detect foreground subjects with on-device AI.
4. **Refine** — Select subjects and repair the mask manually.
5. **Personalize** — Customize your clock, date, materials and depth.
6. **Preview** — Inspect the full composition before applying.
7. **Apply** — Use Android's live wallpaper picker on compatible devices.

Saved projects, light and dark themes, model setup, recovery states and compatibility guidance are part of the planned alpha.

## Engineering

Depthveil is designed to work locally, without a mandatory backend. One shared compositor will render both the interactive editor and the live wallpaper, while keeping expensive AI inference out of the wallpaper service.

| Layer | Planned technology |
| --- | --- |
| Application | Kotlin · Jetpack Compose · Material 3 |
| Architecture | MVVM · Clean Architecture · Hilt |
| Image processing | ML Kit subject segmentation · optional MediaPipe |
| Rendering | Android Canvas · optional supported graphics shaders |
| Wallpaper integration | Android WallpaperService |
| Local persistence | Room · DataStore · private image files |
| Asynchronous work | Kotlin Coroutines · Flow |
| Build and distribution | Gradle Kotlin DSL · GitHub Actions · GitHub Releases |

```mermaid
flowchart TD
    I[User-selected image] --> S[On-device segmentation]
    S --> M[Foreground mask and refinement]
    I --> C[Shared compositor]
    M --> C
    T[Live clock and date] --> C
    C --> P[Editor preview]
    C --> W[Android live wallpaper]
```

The wallpaper is designed to redraw on relevant events and minute boundaries rather than continuously rendering at display refresh rate. Performance targets will be measured on physical devices, including a 4 GB RAM Galaxy A17.

[Read the engineering specification →](docs/ARCHITECTURE.md)

## Compatibility and privacy

Android 12 (API 31) is the provisional minimum. The application will render its own clock; Android controls the native lock screen, authentication, notifications and system clock. Hiding the native clock and applying a live wallpaper to a particular destination are device-dependent and must be validated. No root, accessibility service or replacement lock screen is planned.

Personal images are intended to stay on-device. Initial AI model setup may require an internet connection; ongoing image inference is designed to run locally. Broad media permissions, trackers and mandatory cloud storage are outside the alpha scope. See the [blueprint](docs/BLUEPRINT.md) for privacy and compatibility requirements.

## Roadmap

| Milestone | Status |
| --- | --- |
| Technical feasibility | Desk research complete; physical proof of concept pending |
| Brand identity | Approved — DV Aperture |
| Product blueprint | v1.1.0 documented |
| System architecture | Specification documented |
| High-fidelity UI/UX | Planned |
| Complete implementation | Planned |
| Cloud compilation and automated testing | Planned |
| Feature-complete alpha v0.1.0 | Planned |
| Galaxy A17 hands-on testing | Planned |
| Google Play release | Planned |

The internal lock-screen proof of concept is a mandatory engineering gate, not a substitute for the polished alpha. [Detailed roadmap and quality gates](docs/ROADMAP.md).

## Installation

**Depthveil is not available for installation yet.** Once the alpha passes its build and quality gates, the signed test APK is intended to be distributed through [GitHub Releases](https://github.com/cliff-de-tech/depthveil/releases), allowing installation directly on a compatible Android phone without a computer.

No local build instructions are published until the Gradle project and reproducible build pipeline exist.

## Documentation

| Resource | Purpose |
| --- | --- |
| [Product blueprint v1.1.0](docs/BLUEPRINT.md) | Features, requirements and acceptance criteria |
| [System architecture](docs/ARCHITECTURE.md) | Modules, rendering, AI, storage and engineering |
| [Brand guidelines](docs/BRAND_GUIDELINES.md) | Visual identity and design language |
| [Roadmap](docs/ROADMAP.md) | Milestones, release gates and validation |
| [Agent instructions](AGENTS.md) | Implementation and contribution standards |
| [Brand assets](assets/branding/aperture/) | Approved logo and adaptive icon source files |

## License and contributions

The repository is public; a distribution and contribution license has not yet been selected. Do not assume that public visibility grants permission to redistribute the source or artwork. Contribution policies will be established before external contributions are invited.

---

<div align="center">

<img src="assets/branding/aperture/symbol-color.svg" width="52" alt="DV Aperture monogram" />

**Depthveil — a Cliff-De-Tech product.**

[Cliff-De-Tech](https://github.com/cliff-de-tech) · [cliffdetech.dev](https://cliffdetech.dev)

*Learn. Build. Play. Evolve.*

</div>
