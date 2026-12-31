# Jemma's Roleplay Tools

A public multi-loader Minecraft roleplay utility mod by **JemmaSinclair**, designed so every feature is customizable and toggleable.

## Environment

- **Minecraft:** 1.21.1
- **Mod Loaders:** Fabric & NeoForge (via [Architectury](https://architectury.dev/))
- **Java:** JDK 21
- **Mod ID:** `jemmas_roleplay_tools`

## Features

- **Multiplayer-Only:** Intentionally remains dormant in singleplayer worlds so solo gameplay is never interrupted.
- **100% In-Game Configuration:** Built-in 4-tab config editor (`Onboarding`, `Character`, `Chat`, `Commands`) for every toggle, text format, radius, and multi-line lore/guide list—plus `/jrt config` for OP admins to edit live server configuration directly in-game, alongside Cloth Config, Mod Menu (Fabric), and NeoForge Mods / Configured / Catalogue support.
- **Forced Join Onboarding Popup:** Prompts players joining a multiplayer server with a modal screen showing configured server lore, a character name input (informing them it appears in chat and above their head), and default command instructions (`/me`, `/ooc`, `/character name`).
- **Character Identity & Anonymous Characters:** Persistent per-world character names synced to clients and displayed in chat and above players' heads, plus toggleable Anonymous Mode (`???` or hidden nametags for unmet strangers), block-occluded nametags (blocking nametags through solid walls), and `/meet <player>` with distance-sorted nearby suggestions.
- **Configurable Chat & Local Chat Enforcement:** Enforce proximity-based local chat with configurable radius, customize local/global chat templates with `&` color codes and `{name}` / `{username}` / `{message}` placeholders, and use toggleable `/me` and `/ooc` commands.

## Screenshots

### Forced Character Name Onboarding Popup
![Forced Character Name Onboarding Popup](docs/screenshots/01-onboarding-popup.png)

### Custom 5-Tab In-Game Config Studio (`/op` Only on Servers)
![Roleplay Studio — Presets & Master Switches](docs/screenshots/02-config-presets.png)
![Roleplay Studio — Identity & Anonymous Characters](docs/screenshots/03-config-identity-anonymous.png)
![Roleplay Studio — Chat & Storybook Live Preview](docs/screenshots/04-config-chat-storybook.png)
![Roleplay Studio — /me & /ooc Command Previews](docs/screenshots/05-config-commands.png)

### In-Game Storybook Chat, `/me`, Anonymous `???`, `/meet`, and `/ooc`
![In-Game Roleplay Chat](docs/screenshots/06-ingame-roleplay-chat.png)

## Commands

- `/character name <name>` (aliases: `/char name <name>`, `/setname <name>`) — Set your character name.
- `/character info` / `/character clear` — View or clear your character name.
- `/character set <player> <name>` *(OP level 2)* — Set another player's character name.
- `/meet [player]` — Introduce yourself to a nearby player so they can see your character name (tab-completes nearby characters sorted by distance with a distance readout).
- `/me <action>` — Perform an in-character action (toggleable, configurable format & radius).
- `/ooc <message>` — Speak Out Of Character (toggleable, global by default or local radius).
- `/roleplaytools version` (alias `/jrt version`) — Display the installed mod version and check GitHub Releases for updates.
- `/roleplaytools config` (alias `/jrt config`) *(OP level 2)* — Open the full 4-tab in-game server configuration editor.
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
