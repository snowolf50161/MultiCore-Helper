# MultiCore Helper — neoforge 1.21.1

Mod version **1.0.8** · Java **21** · Author **snowolf50161**

[Project home](https://github.com/snowolf50161/MultiCore-Helper) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/multicore-helper) · [Release](https://github.com/snowolf50161/MultiCore-Helper/releases/tag/neoforge-1.21.1-v1.0.8) · [Issues](https://github.com/snowolf50161/MultiCore-Helper/issues)

This branch contains only the 1.21.1 neoforge edition at the repository root. Run `./gradlew build` (Windows: `gradlew.bat build`) with the matching JDK. Inspect build.gradle/gradle.properties for exact loader requirements. Legacy toolchains may need additional setup.

Choose the release JAR matching both Minecraft and loader. GitHub Source code archives are not installable mods. Release notes include validation limitations and SHA256. Test separately and back up worlds before deployment.

Workers analyze captured snapshots; this is not a fully multithreaded Minecraft engine and no universal FPS improvement is guaranteed. The F8 overlay, diagnostics and other capabilities follow this edition's implementation. Existing licensing and third-party notices apply; see LICENSE.

F3 shows logical CPU count and worker activity, not CPU usage. Workers do not accelerate world initialization or run vanilla ticks. Legacy global tuning settings are inactive.

The repository's main branch preserves the complete source catalog and historical monorepo commits. This branch was reorganized on 2026-12-01 without rewriting history.
