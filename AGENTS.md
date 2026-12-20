# Repository Guidelines

## Project Structure

Aetas Industrialis is a single-module NeoForge mod for Minecraft 26.1.2. Java sources live in `src/main/java/aetasindustrialis/`. `AetasIndustrialis.java` is the mod entry point, and `MaterialItems.java` registers materials and ore blocks from `src/main/resources/aetasindustrialis/material_items.txt`.

Under `src/main/resources/`, use `assets/aetasindustrialis/` for models, textures, blockstates, item definitions, and translations. Use `data/aetasindustrialis/` for mod data such as loot tables and `data/minecraft/` for vanilla tags. The build expands the NeoForge metadata template in `src/main/templates/META-INF/` using values from `gradle.properties`.

## Build and Development

Use JDK 25 and the Gradle wrapper from the repository root. On Windows, use `gradlew.bat`.

- `./gradlew build` compiles, runs Gradle checks, and packages the mod in `build/libs/`.
- `./gradlew runClient` starts the development client. `./gradlew runServer` starts the headless development server.
- `./gradlew runData` launches data generation with output directed to `src/generated/resources/`.

## Coding Style and Naming

Use four spaces for Java indentation, PascalCase for classes, lowerCamelCase for methods and variables, and UPPER_SNAKE_CASE for constants. Use lowercase snake_case for registry IDs and resource filenames. A catalog entry such as `raw_bauxite` also registers `bauxite_ore`. Keep associated item definitions, models, blockstates, translations, loot tables, and mining tags aligned with those IDs. Follow the surrounding formatting. The build configures no separate formatter or linter.

## Testing

There is no checked-in test suite or coverage threshold. `./gradlew test` runs Gradle's Java test task. Use `./gradlew runGameTestServer` when registered NeoForge GameTests are available. For material or ore changes, verify creative tab entries, textures, translations, and block drops in the development client.

## Commits and Pull Requests

Use short, imperative commit subjects. In pull requests, describe what changed and how you verified it, link any related issue, and include screenshots for visible changes. Keep local `run/`, `build/`, and `.gradle/` output out of commits.
