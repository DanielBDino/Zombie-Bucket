# Zombie in a Bucket — Fabric 26.3

A Fabric mod prototype that captures and releases vanilla zombie-family mobs using the **existing `minecraft:bucket` item**.

## Hard requirements

- No new item is registered.
- No new entity or mob is registered.
- The held item remains `minecraft:bucket` before, during, and after capture.
- Captured entity data is stored in the bucket's vanilla `minecraft:custom_data` component.
- Uses the official Mojang class names shipped with Minecraft 26.3 (no Yarn mappings).

## Supported vanilla zombie family

The capture check uses `instanceof net.minecraft.world.entity.monster.zombie.Zombie`. In Minecraft 26.3, this base class includes:

- Normal zombies (including baby zombies)
- Husks
- Drowned
- Zombie villagers
- Zombified piglins

Future vanilla subclasses of this `Zombie` base class are also accepted automatically. This is intentionally a class-family check rather than a hard-coded list of entity IDs.

## Interactions

- Right-click a supported zombie with an ordinary empty bucket to capture it.
- Right-click a block with a filled bucket to release the mob on the adjacent block face.
- Right-click in the air with a filled bucket to release the mob in front of the player.
- On a successful release, the mod removes only its own data key (leaving unrelated custom-data keys intact) and clears the display name, returning the stack to an ordinary bucket.
- If the release position is obstructed or entity creation fails, the bucket keeps the captured mob data.
- The serialization stores the entity's full save data, including its variant, baby state, equipment, health, custom name, effects, and other vanilla persistent fields.

## Build configuration

Pinned to the FabricMC `fabric-example-mod` 26.3 template values:

- Minecraft 26.3
- Java 25
- Fabric Loader 0.20.1
- Fabric API 0.170.0+26.3
- Fabric Loom 1.20-SNAPSHOT
- Gradle wrapper distribution 9.9.4

Open the project in IntelliJ IDEA with Gradle support, configure Gradle 9.9.4 and JDK 25, then run the Gradle `build` task. The output should be under `build/libs/`. This source archive includes the wrapper distribution settings but not the wrapper launcher JAR/scripts; use the IDE Gradle integration or an installed Gradle 9.9.4 for this iteration.

## Current status

This is a revised source prototype. Build configuration and class package references have been aligned to the official Fabric 26.3 example template. **It has not yet been compiled or tested in a running Minecraft client/server in this environment.** The environment used to prepare this source only has Java 21 and has no installed Gradle, so a Java 25 + Gradle 9.9.4 build and in-game validation are still required before calling it a working release.

## Multiplayer and safety notes

All capture and release mutations are performed server-side; the client callback only predicts that the interaction was handled. No custom entity registration or item registration is performed. Multiplayer behavior still needs a two-player test on a Fabric 26.3 server.
