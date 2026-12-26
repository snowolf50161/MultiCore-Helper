# MultiCore Helper — Minecraft 1.20.1 / Fabric

By snowolf50161, under the MIT license. Ported from MultiCore Helper for Fabric 1.21.1.

Run with Java 17, Fabric Loader 0.17.3 or newer, and Fabric API for Minecraft 1.20.1 (tested with 0.92.13+1.20.1). Do not install alongside the Forge edition.

Adaptive background workers process snapshots and provide CPU and entity-pressure diagnostics. The mod also includes manual cleanup controls, configurable debug information, the CPU menu icon and TNT advancements.

The optional read-only compute API shares a bounded worker pool. Submitted jobs must not touch live world state; callers should retain their normal fallback when work is rejected.

To build, use JDK 21 for Gradle and a JDK 17 toolchain: `./gradlew build`. See [CHANGELOG.md](CHANGELOG.md).
