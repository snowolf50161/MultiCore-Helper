<p align="center">
  <img src="branding/logo.png" width="128" alt="MultiCore Helper CPU logo">
</p>

<h1 align="center">MultiCore Helper</h1>
<p align="center">Adaptive background analysis &amp; diagnostics for Minecraft Java Edition.</p>
<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/multicore-helper"><img alt="CurseForge downloads" src="https://img.shields.io/curseforge/dt/1600650?label=CurseForge%20downloads"></a>
  <a href="https://github.com/snowolf50161/MultiCore-Helper/releases"><img alt="GitHub releases" src="https://img.shields.io/badge/GitHub-Releases-blue"></a>
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/badge/License-MIT-green"></a>
  <a href="https://github.com/snowolf50161/MultiCore-Helper/issues"><img alt="Issues" src="https://img.shields.io/github/issues/snowolf50161/MultiCore-Helper"></a>
</p>

## Overview

MultiCore Helper is a Minecraft performance utility maintained by **snowolf50161**. It uses bounded background workers to analyze captured game-state snapshots and provide diagnostics without moving arbitrary world mutations onto worker threads. It is not a fully multithreaded replacement for Minecraft's engine. Actual performance depends on the workload, edition and modpack.

- Adaptive worker counts and CPU/entity diagnostics.
- Configurable debug overlay and update notifications in supported editions.
- Bundled project icon and optional edition-specific features.
- Independent builds for Forge, Fabric, NeoForge and a separate Paper plugin.

## Get started

| Platform | Download / information |
| --- | --- |
| Minecraft mods | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/multicore-helper) · [GitHub Releases](https://github.com/snowolf50161/MultiCore-Helper/releases) |
| Version and loader selection | [Supported versions](docs/versions.md) |
| Paper | [Plugin project](https://www.curseforge.com/minecraft/bukkit-plugins/multicore-helper-paper) · [Source](versions/paper/26.3) |

Choose a JAR matching both your Minecraft version and loader. Do not install the GitHub-generated source archives as mods. Back up worlds and test compatibility in an independent instance before updating a production world.

## Community

[Join the MultiCore Helper Discord](https://discord.gg/WTvKxxzWAq) for questions, feedback, and community discussion.

## Documentation

- [Installation and compatibility](docs/installation.md)
- [Supported editions, Java requirements and release links](docs/versions.md)
- [Development and build workflow](CONTRIBUTING.md)
- [Changelog](CHANGELOG.md)
- [Report a bug](https://github.com/snowolf50161/MultiCore-Helper/issues/new/choose)

## Source layout

Each edition is an independent Gradle project. The `main` branch is the complete source catalog; edition branches continue to expose a standalone build at their roots. Existing release tags and downloads remain unchanged.

| Loader | Source |
| --- | --- |
| Forge | [versions/forge](versions/forge) |
| Fabric | [versions/fabric](versions/fabric) |
| NeoForge | [versions/neoforge](versions/neoforge) |
| Paper (plugin) | [versions/paper](versions/paper) |

## Contributing

Bug reports, reproducible test results and code contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and our [community guidelines](CODE_OF_CONDUCT.md). For security concerns, see [SECURITY.md](SECURITY.md).

## License

MIT — see [LICENSE](LICENSE). Retain applicable copyright and third-party notices. Not affiliated with Mojang or Microsoft.

## 中文

MultiCore Helper 是 Minecraft Java 版的背景分析與效能診斷工具，並非完整的多執行緒遊戲引擎。請依遊戲版本及 Loader 選擇下載檔案：[版本支援表](docs/versions.md) · [問題回報](https://github.com/snowolf50161/MultiCore-Helper/issues)。
