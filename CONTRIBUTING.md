# Contributing to Jemma's Roleplay Tools

Thank you for your interest in contributing to **Jemma's Roleplay Tools**! Pull requests, bug reports, and feature ideas are always welcome.

## Design Principles

Please keep these core rules in mind when contributing:

1. **Everything must be customizable and toggleable** — New features should have a clear `enabled` toggle in `RoleplayToolsConfig` and be editable in-game through `RoleplayConfigScreen`.
2. **Multiplayer-only by default** — Gameplay features must remain dormant in singleplayer worlds (`RoleplayEnvironment.isMultiplayerActive(server)`).
3. **Server-side authority** — Never trust client packets for permissions or validation. Always enforce OP checks (`player.hasPermissions(2)`) and input validation on the server.
4. **Cross-loader parity** — Put shared logic in `common/` and use `PlatformBridge` (`@ExpectPlatform`) for loader-specific calls so Fabric and NeoForge stay in sync.
5. **Human-readable code** — Keep classes small, well-named, and documented.

## Project Structure

- `common/` — Shared mod logic, config, custom in-game config studio, networking, mixins, commands, and JUnit 5 unit tests.
- `fabric/` — Fabric loader entrypoints, Mod Menu integration, and Fabric platform bridge.
- `neoforge/` — NeoForge loader entrypoint, `IConfigScreenFactory` wiring, and NeoForge platform bridge.

## Local Development Setup

**Requirements:** JDK 21 (Temurin recommended).

```bash
# Clone your fork
git clone https://github.com/<your-username>/jemmas-roleplay-tools.git
cd jemmas-roleplay-tools

# Compile all modules (common, fabric, neoforge) and run JUnit 5 tests
./gradlew build

# Run only unit tests
./gradlew test

# Launch local dev environments
./gradlew :fabric:runClient
./gradlew :neoforge:runClient
./gradlew :neoforge:runServer
```

## Commit Style

Please keep commits focused on a single feature or fix using [Conventional Commits](https://www.conventionalcommits.org/):

- `feat(chat): add whisper radius command`
- `fix(onboarding): handle empty lore lines gracefully`
- `test(core): add unit tests for new validator`
- `docs(readme): document new config option`

## Submitting a Pull Request

1. Fork the repository and create a branch from `main`.
2. Make your changes and add/update JUnit 5 unit tests where applicable.
3. Run `./gradlew build` and verify all modules and tests pass.
4. Open a pull request against `main` using the PR template and link any related issue.
