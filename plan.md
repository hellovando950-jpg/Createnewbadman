# Sieve Terminal Project Plan & Milestone Tracking

This document outlines the master architecture, feature implementation milestones, outstanding objectives, and verification checklist for the **Sieve Terminal** HFT custom client.

## 1. Architectural Integrity

*   **UI Architecture**: Built exclusively with Jetpack Compose using Material 3 guidelines and responsive window scaling safely.
*   **State Pipeline**: ViewModel-driven state lifecycle via standard Kotlin standard Mutables and Coroutines without heavy DI frameworks.
*   **Database Engine**: Persistent trade logging via SQLite-backed Room library.
*   **Communication Layer**: Real-time parallel WebSockets stream client subscribing continuously to global Volatility Indices quotes from the Deriv API.
*   **Audio Core**: Real-time synthesized low-latency audio alarms using native `AudioTrack` producing clear, clicking-free sonic feedback.

---

## 2. Milestone Realization Tracker

### [MILESTONE 1] Visual Redirection & Clean Routing
- [x] Clean and map navigation bar tabs configuration to match structural arrangement:
  1. **Quadrant**: Parallel indicators scanner list focusing strictly on volatility indexes without account stats.
  2. **Predictions**: Advanced math candidate pools, cooldown occurrence timelines, and historical logs.
  3. **Signals**: Micro timing gates check, automated contract templates, and instant execution dispatch port.
  4. **Wallet**: Account parameters router, session profit progress tracking, and emergency secure stop override.
  5. **Settings**: Algorithmic thresholds tuning and theme settings selectors.
- [x] Create strict isolated layouts for the screens to prevent mixed metadata exposure.

### [MILESTONE 2] Zero-UI Dispatch & Execution Timing Gates
- [x] Implement dual-layered gates system checking latency limits, micro freeze patterns, and macro drift metrics.
- [x] Connect `force_dispatch_btn` template autoconfigurator allowing manual trades instantly.

### [MILESTONE 3] Dynamic Account Switcher & Real-Time Exposures
- [x] Integrate high-contrast demo and live real accounts router switches.
- [x] Add real-time profit and loss tracking calculating resolved trade statistics on demand.
- [x] Build linear session progress tracker illustrating target progress.
- [x] Display real-time active open risk exposures/pending contracts.

### [MILESTONE 4] Low-Latency Background & Permission Compliance
- [x] Register persistent background `SieveBackgroundService` to sustain tick scans outside active view.
- [x] Configure permissions setup flow to initialize network and feedback alerts.

---

## 3. High-Quality Code Auditing Checkpoint

*   **Build System Compliance**: Version dot-notated Kotlin Gradle dependencies checked.
*   **Touch Targets**: Interactive actions meet native Material 48dp size minimum bounds.
*   **TestTags**: Tagging interactive targets safely with distinct labels (e.g. `force_dispatch_btn`, `toggle_demo_mode`).
