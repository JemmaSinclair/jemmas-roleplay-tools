# Changelog

All notable changes to **Jemma's Roleplay Tools** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- MIT license, `.editorconfig`, and `.gitattributes` conventions.
- Architectury multi-loader Gradle workspace targeting Fabric and NeoForge on Minecraft 1.21.1 (Java 21).
- Refactored `common` mod foundation with `RoleplayToolsConstants`, `PlatformBridge` (`@ExpectPlatform`), `ModRegistries`, `ModCommands` (`/roleplaytools info` / `/jrt info`), and client/common entrypoint separation.
- Fabric and NeoForge loader entrypoints, platform bridge implementations, and mod metadata.
- JUnit 5 unit test suite for core constants and identifier helpers.
