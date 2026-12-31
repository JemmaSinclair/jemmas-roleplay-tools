# Jemma's Roleplay Tools

A public multi-loader Minecraft roleplay utility mod by **JemmaSinclair**, designed so every feature is customizable and toggleable.

## Environment

- **Minecraft:** 1.21.1
- **Mod Loaders:** Fabric & NeoForge (via [Architectury](https://architectury.dev/))
- **Java:** JDK 21
- **Mod ID:** `jemmas_roleplay_tools`

## Features

- **Fully Toggleable JSON Configuration:** Human-readable `config/jemmas_roleplay_tools.json` with live reloading (`/jrt reload`).
- **Broad Config Menu Support:**
  - **Cloth Config** (Fabric & NeoForge) — full categorized GUI with tooltips and list editors when installed.
  - **Mod Menu** (Fabric) — wired directly to open the config screen.
  - **NeoForge Mods Screen / Configured / Catalogue** (NeoForge) — wired via `IConfigScreenFactory`.
  - **Built-in Vanilla Fallback Screen** — works out of the box even with no config UI library installed.
- **Join Onboarding & Server Lore:** Prompts players on join with configurable server lore, asks them to choose a character name (with a clickable command suggestion explaining it appears in chat and above their head), and displays default command instructions (`/me`, `/ooc`, `/character name`).
- **Character Identity (Chat + Overhead Nameplates):** Persistent per-world character names synced to clients and displayed in chat and above players' heads.
- **Configurable Chat & Local Chat Enforcement:** Enforce proximity-based local chat with configurable radius, customize local/global chat templates with `&` color codes and `{name}` / `{username}` / `{message}` placeholders, and use toggleable `/me` and `/ooc` commands.

## Commands

- `/character name <name>` (aliases: `/char name <name>`, `/setname <name>`) — Set your character name.
- `/character info` / `/character clear` — View or clear your character name.
- `/character set <player> <name>` *(OP level 2)* — Set another player's character name.
- `/me <action>` — Perform an in-character action (toggleable, configurable format & radius).
- `/ooc <message>` — Speak Out Of Character (toggleable, global by default or local radius).
- `/roleplaytools info` (alias `/jrt info`) — Show active loader and environment.
- `/roleplaytools reload` (alias `/jrt reload`) *(OP level 2)* — Reload config from disk and resync nameplates.

## Project Structure

- `common/` — Shared mod logic, config, config screens, character profiles, networking, onboarding, chat formatting/routing, commands, and tests (`live.irisyle.roleplaytools`).
- `fabric/` — Fabric entrypoints, Mod Menu integration, `fabric.mod.json`, and Fabric platform bridge.
- `neoforge/` — NeoForge entrypoint, `IConfigScreenFactory` wiring, `neoforge.mods.toml`, and NeoForge platform bridge.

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

## Links

- **Source & Issues:** https://github.com/JemmaSinclair/jemmas-roleplay-tools

## License

Licensed under the [MIT License](LICENSE).
