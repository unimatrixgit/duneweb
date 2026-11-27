# November planet regeneration

Worlds remain on Paper 1.21.8. Upgrading the server is a separate, later operation.

| World | Terrain and plants | Wildlife | Native structures |
| --- | --- | --- | --- |
| Caladan | Rocky jungle islands, high hills, large warm/deep oceans; jungle, spruce, cherry and bamboo | Normal biome wildlife except creepers | Vanilla eligible structures, including shipwrecks, ocean monuments and lush caves |
| Kaitain | Flower plains, smaller hills and oceans; oak, birch, dark oak, spruce, cherry, acacia | Passive wildlife | Plains villages at about half vanilla candidate density, trial chambers, outposts, woodland mansions |
| Giedi Prime | Permanent dark, mixed dirt/stone/deepslate/netherrack, lava lakes, no water; pale oak, crimson and warped trees | Nether wildlife; piglins/hoglins protected from Overworld zombification | Bastions and Nether fortresses in the main planet world |
| Sigma Draconis IV | Snowfields and snowy hills, frozen lakes; very rare mooshroom island with small volcano and warm bubbling springs | Skeleton family; mooshrooms only on rare islands | Sulfur cubes reserved for a later version that supports them |

Only the existing native planet ore profiles place mineable ores. Biome datapacks
retain vanilla decoration but remove vanilla ore features that would bypass the
planet resource split. Kaitain village placement spacing is 48 rather than 34,
giving candidate density approximately `(34/48)^2 = 50.17%` of vanilla, and the
village structure choice is restricted to plains villages.

`TemperateLandscape`, `PlanetMobs` and `NativePlants` supply the new profiles.
Plant restrictions honour existing cancelled WorldGuard build decisions. They
reject foreign saplings, propagules, bamboo and Nether fungi on placement and
growth; they do not grant build permission. Custom NPC spawns and existing pets
retain their owners. No Arrakis generator is replaced by this rollout.

Official biome JSON source: Minecraft Java 1.21.8 client distributed by Mojang,
SHA-1 `a19d9badbea944a4369fd0059e53bf7286597576`, data pack format 81. The generator
is an additive patch of the actual live `DuneTerrain` 1.0.12 bytes, input SHA-256
`e297759566aa7bcc4986cadef6a9651198b93ab3a557d68ed5aa1c40f962b5fd`.
`tools/PatchPlanetProfiles.java` checks all unrelated methods and JAR entries.
Do not deploy a full terrain JAR rebuilt from the older repository version.

An isolated Paper instance with only DuneTerrain verified all four profiles and
located the requested structure types. Its initial shallow-ocean fault was fixed
before production: the spawn-island safeguard must not clamp ocean elevation
outside the spawn radius. Regression tests include deep-ocean monument candidates.

Regeneration preserves world identity, current claim references, player inventories,
advancements/statistics and per-world ender-chest contents. Existing player positions
are moved to the verified new spawn; all unrelated player NBT fields are checked
byte-for-byte. Original worlds are moved outside active folders for rollback.

## Revision 3

Caladan has a denser island distribution while keeping large oceans. After native
cave carving, OceanAquifers fills ocean-column air below sea level with water,
before structure placement so deliberately dry structure rooms stay intact. This
also protects Kaitain oceans. Giedi uses smoother heights, larger biome zones and
a dirt/coarse-dirt cap. Sigma includes all twelve configured snow/ice/island biomes
and stronger hills, with spruce permitted in its snowy forests.

Isolated Paper located the requested structures on all four planets and the added
Sigma ice/snow biomes. The verified revision-3 additive terrain JAR has SHA-256
1c3d318dfce0e847077f2a99c970c3ea8d885c39aa3413203fd7f8f258e6bd56.
Regeneration explicitly excludes Arrakis and keeps the current connector/GUI JARs.

## Caladan expansion

The first expanded world uses 17 native biomes, with smaller islands, connected
mountain ranges, rivers, swamp/mangrove lowlands and additional forest and ocean
variants. Vanilla jungle pyramids and swamp huts were located in isolated Paper.
Pumpkin patches are removed outside Kaitain; melon patches remain Caladan-only.
Native planting/growth rules cover trees and crops without bypassing WorldGuard.
No crops are plantable on Arrakis or Giedi Prime; Arrakis retains oak only.
JarvisTranslator 0.5.17 applies fire-spread and water-source-conversion defaults
on startup and later world loads. The biome/structure additions for the other
three homeworlds are a subsequent batch; Arrakis is never regenerated.

## Remaining House expansions

Kaitain adds fourteen configured biome variants, river valleys, trail ruins and
half-density plains/savanna villages. Its isolated native locator checks passed.
Giedi adds Nether/badlands cave biomes, canyon ranges, native mineshafts and
spawner-only zombie/spider/cave-spider exceptions; native Warden spawns remain
allowed in the Deep Dark. Ancient City placement is still being validated.
Sigma adds old-growth taiga, cold-ocean variants and a custom frozen-desert biome,
with igloos and snowy/taiga villages. Existing skeleton-only wildlife and rare
mooshroom exceptions remain unchanged; villages do not override wildlife rules.
The Arrakis additive plant-policy patch preserves every generation/ecology JAR
entry and all unrelated main-class methods; it does not regenerate the world.

Ancient City validation now passes: the Deep Dark region includes vanilla's
structure start layer Y=-27 (instead of ending below it). Isolated Paper also
located native Giedi mineshafts, bastions and fortresses, and Sigma frozen desert,
old-growth spruce taiga, frozen/jagged peaks, igloos and snowy/taiga villages.
