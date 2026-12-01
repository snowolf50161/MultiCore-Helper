# Validation — 2026-12-01

- Minecraft 26.2, Forge 65.1.6, Temurin JDK 25.0.4.
- Gradle build/check and assertion-enabled menu layout tests passed.
- Client reached the main menu with the bundled CPU project icon aligned to the existing icon row. Verified correct CurseForge confirmation URL and cancel returning to the menu. Normal Quit Game exited successfully.
- Isolated dedicated server created and reopened its own test world, bound to 127.0.0.1:25652. `/multicorecpu status`, `/multicorecpu entities`, `save-all flush`, and `stop` worked. Normal save/shutdown and Gradle exit 0 verified.
- Two test villagers in a force-loaded chunk plus naturally spawned entities exercised background analysis: 6 submitted/completed jobs and 72 entity snapshots observed, queue empty; no rejected executor exception observed. This is a smoke test, not a performance benchmark or prolonged compatibility test.
- JAR inspected for required menu classes, local icons, all JSON syntax, three maintained languages, author, version metadata and Java 25 bytecode. SHA256 is recorded in the release manifest.
- Development client Realms authentication errors were expected with the development access token; no Realms service/login test was performed.
- Graphify code graph updated; its Groovy extractor reported a build.gradle parse warning even though the actual Gradle build passed. No paid semantic extraction used.
- No production world/instance, old mod edition or Coffee project was modified. F8 in-world overlay, TNT advancement triggers, live update checks, large modpack compatibility and FPS performance were not exhaustively tested.
