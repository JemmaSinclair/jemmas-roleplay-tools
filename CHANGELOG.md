# Changelog

All notable changes to **Jemma's Roleplay Tools** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- MIT license, `.editorconfig`, and `.gitattributes` conventions.
- Architectury multi-loader Gradle workspace targeting Fabric and NeoForge on Minecraft 1.21.1 (Java 21).
- Refactored `common` mod foundation with `RoleplayToolsConstants`, `PlatformBridge` (`@ExpectPlatform`), `ModRegistries`, `ModCommands`, and client/common entrypoint separation.
- Toggleable human-readable JSON configuration (`config/jemmas_roleplay_tools.json`) with `/jrt reload`.
- In-game config menu support for Cloth Config (Fabric & NeoForge), Mod Menu (Fabric), NeoForge Mods / Configured / Catalogue (`IConfigScreenFactory`), and a built-in vanilla fallback screen.
- Per-world persistent character profiles (`/character name`, `/char`, `/setname`) with S2C nameplate synchronization and overhead display name mixin.
- Player join onboarding prompt displaying configured server lore, character name setup (informing players it appears in chat and above their head), and default command instructions.
- Configurable chat formatting (`&` color codes and `{name}` / `{username}` / `{message}` placeholders), server-enforced local proximity chat, and toggleable `/me` and `/ooc` commands.
- JUnit 5 unit tests covering constants, configuration loading/sanitization, character name validation, and chat formatting.
