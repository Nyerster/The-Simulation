# Multiplayer and GeckoLib implementation notes

> This document replaces the earlier Generic Model pipeline plan. The project now uses GeckoLib for animated entities and items.

## Intended gameplay
Empty Simulation is a small cooperative horror-survival mod. There is no campaign or required plot. Players continue ordinary survival while a server-side event director occasionally triggers anomalies.

## Multiplayer rules
- The server owns event timing, entity spawning, AI, and shared world changes.
- Player sanity is individual and synchronized to its owner.
- Personal screen effects are client-side and never modify the world.
- Stabilizer charges and successful uses are server-authoritative.
- Random events should be infrequent, varied, and safe to ignore; avoid repeatedly interrupting routine survival.

## GeckoLib asset format
Use Blockbench's GeckoLib Animated Model export:
- Geometry: `assets/project_null/geckolib/models/entity/<entity>.geo.json`
- Animation: `assets/project_null/geckolib/animations/entity/<entity>.animation.json`
- Texture: `assets/project_null/textures/entity/<entity>.png`

For each monster, the minimum useful animation set is idle, walk, and attack. Add a special animation only if the model already has one and it is useful in-game.

## Current dependency
- Minecraft 26.2
- NeoForge 26.2.0.95
- Java 25
- GeckoLib NeoForge 26.2, version 5.5.8

## Integration order
1. Confirm dependency resolves and the mod compiles.
2. Register the two entity types and their GeckoLib renderers.
3. Add model, animation, and texture exports from Blockbench.
4. Add simple survival AI and spawn rules.
5. Add a server-side random event director.
6. Verify a two-player session.

## Scope control
Prioritize a playable survival session over custom menus, a campaign, cutscenes, or complex configuration.
