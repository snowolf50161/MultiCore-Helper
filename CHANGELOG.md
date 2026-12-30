# Changelog

Each Minecraft/loader edition has its own release history and independent mod version. See the [release archive](https://github.com/snowolf50161/MultiCore-Helper/releases) and [version catalog](docs/versions.md) for edition-specific changes.

## Fabric, Forge and NeoForge — 24 editions

- Added a hidden advancement.

## NeoForge 1.21.1 — 1.0.8

- Fixed manual and automatic cleanup removing entities while iterating the live collection (#3).
- Prevented incomplete snapshot results with small batches. Disabling the mod now stops periodic analysis, pressure warnings and automatic cleanup (#4).
- Corrected the F3 and worker descriptions. No global ForkJoin or Netty tuning is applied.

## Fabric 1.20.1 — 1.1.0

- First standalone Fabric build for Minecraft 1.20.1 on Java 17.
- Includes adaptive background workers, CPU and entity-pressure diagnostics, manual cleanup controls, and TNT advancements.
- Adds a bounded, read-only compute API for add-ons.
- See [release notes](https://github.com/snowolf50161/MultiCore-Helper/releases/tag/fabric-1.20.1-v1.1.0).

## Forge 1.12.2 — 1.0.8

- Fix a crash when opening Advancements by adding the missing vanilla stone background to the root advancement.
- Verified in a fresh local 1.12.2 Cleanroom world: the stone background and CPU/TNT icons render normally.
- See [release notes](https://github.com/snowolf50161/MultiCore-Helper/releases/tag/forge-1.12.2-v1.0.8).

## Forge 1.12.2 — 1.0.7

- Fix the title-menu panorama corruption observed with FancyMenu customization buttons hidden ([Issue #2](https://github.com/snowolf50161/MultiCore-Helper/issues/2)).
- Retain the CPU icon and external-link confirmation.
- See [release notes](https://github.com/snowolf50161/MultiCore-Helper/releases/tag/forge-1.12.2-v1.0.7).

## Repository organization

- Group the source catalog by loader and Minecraft version without changing released code, tags or binaries.
- Add documentation, branding and contribution guidelines.
