# Changelog

## Unreleased

- Use `snapTo` instead of the removed `moveTo` when releasing a mob.
- Remove `dependencyResolutionManagement` (`FAIL_ON_PROJECT_REPOS`), which conflicts with the repositories Loom adds.
- Block entity interactions with a filled bucket so the captured mob cannot be lost by milking.

## 0.1.1 — project continuation

- Updated the Fabric build to match the official FabricMC 26.3 example template: Loom 1.20-SNAPSHOT, Loader 0.20.1, Fabric API 0.170.0+26.3, Java 25, Gradle 9.9.4.
- Removed the legacy Mojang-mappings declaration; the 26.3 template uses the game's current official class names directly.
- Fixed the Zombie import to `net.minecraft.world.entity.monster.zombie.Zombie`.
- Changed capture validation to check the mod's own bucket payload rather than rejecting every bucket with any custom-data component.
- Preserve unrelated custom-data keys already present on the bucket when adding the captured entity payload.
- Expanded documentation with supported Zombie subclasses and honest build/test status.

- Namespaced the serialized payload key and preserve unrelated custom-data entries when releasing a mob.
