# Changelog

All notable changes to **Jemma's Roleplay Tools** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- MIT license, `.editorconfig`, and `.gitattributes` conventions.
- Architectury multi-loader Gradle workspace targeting Fabric and NeoForge on Minecraft 1.21.1 (Java 21).
- Refactored `common` mod foundation with `RoleplayToolsConstants`, `PlatformBridge` (`@ExpectPlatform`), `ModRegistries`, `ModCommands`, and client/common entrypoint separation.
- Toggleable human-readable JSON configuration (`config/jemmas_roleplay_tools.json`) with `/jrt reload` and live OP in-game server editing via `/jrt config`.
- Full 4-tab built-in in-game configuration screen (plus Cloth Config, Mod Menu, and NeoForge `IConfigScreenFactory` support).
- Multiplayer-only activation guard so the mod remains completely dormant in singleplayer worlds.
- Per-world persistent character profiles (`/character name`, `/char`, `/setname`) with S2C nameplate synchronization and overhead display name mixin.
- Forced modal join onboarding popup displaying configured server lore, character name input (informing players it appears in chat and above their head), and default command instructions.
- Configurable chat formatting (`&` color codes and `{name}` / `{username}` / `{message}` placeholders, Storybook default), server-enforced local proximity chat, and toggleable `/me` and `/ooc` commands.
- Anonymous Characters (`???` or hidden nametags for unmet players), toggleable nametag occlusion through solid blocks, and `/meet <player>` with distance-sorted nearby suggestions and distance readouts.
- `/jrt version` command with async GitHub Releases update checking.
- JUnit 5 unit tests covering constants, multiplayer guards, configuration loading/JSON round-tripping, character name validation, chat formatting, and network payload codecs.
