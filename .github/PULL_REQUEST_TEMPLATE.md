## Summary

<!-- Briefly describe what this pull request changes and why. -->

## Related Issue

<!-- Closes #123 -->

## Type of Change

- [ ] Bug fix (`fix`)
- [ ] New feature (`feat`)
- [ ] Documentation update (`docs`)
- [ ] Refactor / chore (`refactor` / `chore`)
- [ ] Tests (`test`)

## Checklist

- [ ] `./gradlew build` passes cleanly (all modules + JUnit 5 tests).
- [ ] New features are customizable and toggleable in `RoleplayToolsConfig` and `RoleplayConfigScreen`.
- [ ] Gameplay features remain dormant in singleplayer (`RoleplayEnvironment.isMultiplayerActive`).
- [ ] Server-side permissions and validation are enforced on any C2S packets or commands.
- [ ] Tested on Fabric and/or NeoForge 1.21.1.
- [ ] Updated `CHANGELOG.md` under `[Unreleased]` if user-facing.
