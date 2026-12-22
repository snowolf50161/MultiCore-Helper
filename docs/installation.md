# Installation and compatibility

1. Choose the exact game version and loader in the [version catalog](versions.md).
2. Download the matching release JAR; verify its published SHA-256 checksum where available.
3. For Forge, Fabric or NeoForge, install the JAR in the selected instance's `mods` directory. Follow the edition's declared dependencies and Java requirements. Do not install multiple editions together.
4. For Paper, use only the Paper plugin, placed in the server's `plugins` directory. It is not a Folia plugin or a client mod.
5. Launch an isolated test instance before updating a production world.

## Compatibility notes

Features and validation coverage vary by edition. Background analysis does not guarantee higher FPS or TPS. Shader/rendering conflicts, JVM configuration and other mods can affect performance independently.

For a reproducible issue, use the [bug tracker](https://github.com/snowolf50161/MultiCore-Helper/issues) with the exact game, loader, Java and mod versions, steps, expected/actual behavior and sanitized logs. Never share account tokens or private world data.
