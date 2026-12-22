# Contributing to MultiCore Helper

Thank you for helping maintain MultiCore Helper. Reproducible reports, compatibility testing, documentation and focused patches are welcome.

## Develop an edition

Choose a project in `versions/<loader>/<minecraft-version>/` on `main`, or check out the corresponding standalone edition branch. Consult [the version catalog](docs/versions.md) and the edition's build files for the required toolchain. Use the bundled Gradle wrapper (`./gradlew build` or `gradlew.bat build` on Windows). Do not assume that mappings or loader APIs are interchangeable.

Keep edits scoped to the affected edition. Background workers must not mutate live world, entity or player state asynchronously. Preserve existing mod IDs and resource paths. Use isolated test worlds, not production data.

## Submit a patch

- Describe the problem and exact environment; link relevant issues.
- Include the smallest compatible fix, and explain tests that did and did not run.
- Validate resources, build the release JAR and exercise affected client/server paths where applicable.
- Do not commit credentials, personal instance logs, build caches, worlds or unrelated generated files.

Release identifiers follow `<loader>-<minecraft>-v<mod-version>`. Published tags and artifacts must not be overwritten. Releases are reviewed and published manually by the maintainer. A pull request does not automatically publish a mod.
