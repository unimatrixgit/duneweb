# DuneMenus
Custom Dune-themed menus for DuneRealms. No ChestCommands. One menu definition, rendered as a chest inventory (Java), a Floodgate form (Bedrock), or a full-screen provider (optional `FullscreenProvider` service).
Build JarvisConnector first, then run `gradle test jar` in this module (Java 21, Paper 1.21.8). Commands use `/dm [menu|reload]`. The plugin requires JarvisTranslator. The optional fullscreen service is a contract in the supplied module and requires a compatible implementation.

Exchange, House and mission actions use the existing J.A.R.V.I.S. service. Methods without an authoritative adapter remain unavailable. See docs/BACKEND.md for the original backend contract.
