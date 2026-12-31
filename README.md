# Jemma's Roleplay Tools

A public multi-loader Minecraft roleplay utility mod by **JemmaSinclair**.

## Environment

- **Minecraft:** 1.21.1
- **Mod Loaders:** Fabric & NeoForge (via [Architectury](https://architectury.dev/))
- **Java:** JDK 21
- **Mod ID:** `jemmas_roleplay_tools`

## Project Structure

- `common/` — Shared mod logic, constants, deferred registries, commands, language files, and `@ExpectPlatform` abstractions (`live.irisyle.roleplaytools`).
- `fabric/` — Fabric loader entrypoints, `fabric.mod.json`, and Fabric platform bridge.
- `neoforge/` — NeoForge loader entrypoint, `neoforge.mods.toml`, and NeoForge platform bridge.

## Building & Testing

```bash
# Build Fabric and NeoForge JARs and run unit tests
./gradlew build

# Run only unit tests
./gradlew test

# Launch a local dev client
./gradlew :fabric:runClient
./gradlew :neoforge:runClient
```

Built JARs are written to:
- `fabric/build/libs/`
- `neoforge/build/libs/`

## Commands

- `/roleplaytools info` (alias `/jrt info`) — Displays the active mod loader and environment.

## Links

- **Source & Issues:** https://github.com/JemmaSinclair/jemmas-roleplay-tools

## License

Licensed under the [MIT License](LICENSE).
