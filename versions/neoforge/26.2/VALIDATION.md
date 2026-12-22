# Validation — 2026-12-01

- Minecraft 26.2, NeoForge 26.2.0.95, FancyModLoader 11.0.16, Temurin JDK 25.0.4.
- Gradle build/check and assertion-enabled menu layout tests passed. Added a regression test for the 26.2 icon strip above Options/Quit; it failed before the fix and passed afterward.
- Client reached the main menu with the CPU project icon aligned to the existing icon strip. Verified correct CurseForge confirmation URL, cancel returning to the menu, and successful normal Quit Game exit after the final layout fix.
- Isolated dedicated server created and reopened its own test world, bound to 127.0.0.1:25653. `/multicorecpu status`, `/multicorecpu entities`, `save-all flush`, and `stop` worked. Normal save/shutdown and Gradle exit 0 verified.
- Two test villagers in a force-loaded chunk plus naturally spawned entities exercised background analysis: 7 submitted/completed jobs and 42 entity snapshots observed, queue empty; no rejected executor exception observed. This is not a benchmark or prolonged compatibility test.
- Fixed 26.2-specific keyboard enum and config lifecycle differences. COMMON config is loaded before common setup, unlike world-specific SERVER config. Uses NeoForge iconFile metadata.
- Development runServer now forwards standard input for diagnostic/save/stop commands; use `--no-configuration-cache` for interactive runs. Initial server run without input forwarding was interrupted and subsequently reopened; the final run stopped normally through its console.
- An early simultaneous client/server launch shared development log files and emitted log rotation warnings. Final client verification ran after stopping the server. These are development harness warnings, not gameplay compatibility results.
- JAR inspected for required menu classes, local icons, JSON syntax, three maintained languages, author/version metadata and Java 25 bytecode. SHA256 is recorded in the release manifest.
- Graphify code graph updated; its Groovy extractor reported a build.gradle parse warning even though the actual Gradle build passed. No paid semantic extraction used.
- No production world/instance, old mod edition or Coffee project was modified. F8 in-world overlay, TNT advancement triggers, live update checks, large modpack compatibility and FPS performance were not exhaustively tested.
