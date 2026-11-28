# Optional Paper fullscreen Decisions provider

DuneGit builds this provider as a separate development artifact. It requires Paper 26.2 build 135 and Java 25. Build `DuneRealmsGUI` first, then run `gradle -p DuneFullscreenPaper test jar` with Java 25 and Gradle 9.2.1.

The Java Decisions dashboard uses this provider only for UUIDs listed under `development.fullscreen-decisions-viewers` in the DunerealmsGUI config. Keep the allowlist empty on live servers. The existing menu path handles unsupported clients, unavailable providers and documents outside the current six-card development layout.

The current visual prototype still exposes parts of the vanilla HUD and hand, along with the mount prompt.
