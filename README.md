# The Simulation

A small cooperative horror-survival mod for Minecraft 26.2, NeoForge, Java 25.

## Gameplay
There is no campaign or mandatory story. Players simply survive in a normal Minecraft world while unpredictable anomalies happen around them:
- strange sounds and distant activity;
- brief visual glitches and sanity effects;
- unusual sightings and monster encounters;
- occasional world events that can affect both players.

The goal is to make an ordinary survival session unsettling without turning it into a long quest.

## Core systems
- [x] NeoForge 26.2 / Java 25 workspace
- [x] Persistent player sanity attachment
- [x] Sanity penalties for selected in-game events
- [x] Stabilizer item with 30 uses per container
- [x] Sanity visual profile, CRT overlay, and Minecraft screen-effects accessibility integration
- [x] GeckoLib 5.5.8 dependency configured
- [x] GeckoLib entity types, renderers, idle/walk/run/attack and special animation controllers
- [x] Seven random survival anomaly variants, including harmless ambient events, entity encounters, particles, audio, and sanity effects; event frequency rises as sanity falls
- [x] Rare Distorted stalking teleport with matching GeckoLib animation and audio
- [x] Distorted and Observer geometry, animations, and textures
- [x] GeckoLib stabilizer model, texture, idle and use animations
- [x] Custom sound registry, 29 sound events, Russian voice clips, and complete Russian/English subtitles
- [x] Analog-research branding overlay for title, pause, and other menu screens
- [ ] Multiplayer test with two clients

## Models and assets
The custom Blockbench exports are included in the repository as GeckoLib animated models:
- Geometry: `assets/project_null/geckolib/models/entity/<entity>.geo.json`
- Animations: `assets/project_null/geckolib/animations/entity/<entity>.animation.json`
- Texture: `assets/project_null/textures/entity/<entity>.png`

The entity IDs are `project_null:distorted` and `project_null:observer`. Both also have spawn eggs in the mod's creative tab. For a quick local check, use `/summon project_null:distorted` or `/summon project_null:observer` after the exported model files are present.

Stabilizer geometry and animation files use `assets/project_null/geckolib/models/item/stabilizer.geo.json` and `assets/project_null/geckolib/animations/item/stabilizer.animation.json`. Audio is registered through `assets/project_null/sounds.json`; all referenced OGG files are present.

## Build
Use JDK 25 and Gradle 9.2.1 or newer:
- `gradle build`
- `gradle runClient`

The mod is intended to be installed on both players' clients and the host/server.
