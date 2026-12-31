# Changelog

All notable changes to **Jemma's Roleplay Tools** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.0.1] - 2026-12-31

### Added

- **Multi-Loader Support (Minecraft 1.21.1):** Built with Architectury for both **Fabric** and **NeoForge** on Java 21.
- **Multiplayer-Only Mode:** Automatically stays dormant in singleplayer worlds so solo gameplay is never interrupted.
- **Custom 5-Tab In-Game Config Studio (`/op`-only on servers):**
  - All config menu mods (Mod Menu, NeoForge Mods, Configured, Catalogue) and `/jrt config` open the custom responsive studio with **Presets**, **Lore**, **Identity**, **Chat**, and **Commands** tabs.
  - Includes 1-click server presets, interactive sliders, color/style code chips, live chat/nameplate/`/me`/`/ooc` previews, and an interactive onboarding popup preview.
  - Live server editing for `/op` players with automatic server-side persistence to `config/jemmas_roleplay_tools.json` and `/jrt reload`.
- **Forced Character Name Onboarding Popup:** Prompts players joining a multiplayer server with configured server lore, a character name setup (informing them it appears in chat and above their head), and default command instructions.
- **Character Identity (Chat & Overhead Nameplates):** Persistent per-world character names (`/character name`, `/char`, `/setname`, `/character clear`, `/character info`, OP `/character set`) synced to clients and displayed in chat and above players' heads.
- **Anonymous Characters & Block-Occluded Nametags:**
  - Toggleable Anonymous Mode displaying unmet strangers as `???` or hiding their nametag completely.
  - Toggleable visual raycast nametag occlusion blocking player nametags through solid walls (while keeping glass transparent).
  - `/meet [player]` command with nearby players sorted closest-first and a distance readout tooltip so characters can introduce themselves.
- **Configurable Chat & Commands:**
  - Server-enforced local proximity chat with configurable radius and Storybook default formatting (`&6{name} &8» &f{message}`), plus custom global chat templates.
  - Toggleable `/me <action>` and `/ooc <message>` commands with customizable templates and radii.
  - `/jrt version` command with async GitHub Releases update checking.
