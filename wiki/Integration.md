# Mob Rewind: MM integration

## Dependencies and layout

Follow [Sea Monsters](https://github.com/AngelicIndustries/MobRewindSeaMonsters) for the GTNH wrapper,
Java 25 Gradle daemon, Jabel, sided proxies, GTNHLib config, game-test source set and local jar overrides.
Use Forge 10.13.4.1614, mod ID `mobrewindmm`, package `industries.angelic.mobrewindmm`, main class
`MobRewindMM` and display name `Mob Rewind: MM`. Install MM on both sides.

| Dependency | Use |
| --- | --- |
| [Mob Rewind](https://github.com/AngelicIndustries/MobRewind) | Optional. MM uses its Poison Resistance for [Naga fang brewing](Naga.md) when available. MM registers its own spawn eggs in either setup. |
| [Behavioral](https://github.com/AngelicIndustries/Behavioral) | Use `99a6d1b-snapshot` or a compatible newer build. |
| [Dep Ensurer](https://github.com/AngelicIndustries/DepEnsurer) | Require 0.0.1 for the early scan, declaration and resource pack. Keep the modern jar off the compile and runtime classpaths. |
| Salamander and GTNHLib | Start with `c897c64-snapshot` and 0.12.21 respectively for animated geometry and synced config. |
| AngelLib and UniMixins | Install AngelLib 1.0.4 or newer and UniMixins on both sides. |
| Mowzie's Mobs 1.2.99 | Optional. Enabled with LLibrary in Adventura Arcana. Compile against both jars for the [Wroughtnaut hooks](Backport.md#ferrous-wroughtnaut). Only load those hooks with the legacy mod present. |
| AnExtraTouch | Optional client integration for [Frostmaw camera shake](Frostmaw.md#camera-shake), Wroughtnaut impacts and axe slams. Compile against the c49b5f4 snapshot. |
| Uralte Zauber | Optional on both sides. Compile against the a3d53f4 statue API. Use a build with the player camera fix. |
| [Past Footsteps](https://github.com/AngelicIndustries/PastFootsteps) | Optional client integration for [scorched tracks](Savanna.md#sunlight-and-footprints). Compile against 0.0.1. Use a build with ContactEvents.replaceFootprint to replace the ordinary shoe decal. |
| Sea Monsters | Reference and coexistence test only. |

The default build and dev game run without Mob Rewind. Use `-PwithMobRewind` to test with
`71915b4-snapshot` or `-PmobRewindJar=/path/to/dev.jar` for a local build. Both options affect
only the dev runtime. Use `-PbehavioralJar` and `-PdepEnsurerDir` for local overrides.

Forge orders snapshot hashes as version strings. MM keeps Behavioral mandatory and checks
for the shared `entity.PotionSlots.forRegistry` API during mod construction.

If an effect ID is in use, the log names the conflicting keys in `config/mobrewindmm/mobrewindmm.cfg`
and suggests IDs free at that point in startup. Check the rest of the pack and use the same IDs on both sides.
Ars Magica 2 can use 113-116, the defaults for Fragility, Eclipse, Sun's Blessing and Sunblock.
With the EndlessIDs potion module, you can use free IDs above 127. MM never renumbers effects automatically.

Do not pin unpublished APIs in CI. Register items, blocks and entities in common pre-init, then recipes,
effects and networking, then validated spawns in post-init. Keep renderers, sound handlers, input and HUD
in the client proxy. With Uralte Zauber installed, its Ice Statue handles full freezes, including
player input and rendering. Otherwise the tracked controller and two client mixins handle them.
The server owns position corrections. The late Wroughtnaut mixins run in Mob Rewind: MM on both sides. Client-only gear renderers stay off the server.

## Separate the two jars

Both jars identify as `mowziesmobs`. Never set `depensurer.mm182.modId` or a loose version range.
Dep Ensurer's `CoreScan.neutralize` disables even wrong-version matches when matching by mod ID.
Select the modern jar by hash only. The legacy SHA-1 is `30ab9003257200003d2fd278d9e2d472551b0aab`.

Apply `depensurer.gradle.kts` as in Sea Monsters. Start with these Gradle properties for [Lantern](Backport.md#1-lantern).
The [Modrinth file](https://modrinth.com/mod/mowzies-mobs/version/acYEfsJa) and
[CurseForge file](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/7815705) gave the same SHA-1.

```properties
modId = mobrewindmm
depensurer.version = 0.0.1
depensurer.deps = mm182
depensurer.mm182.name = Mowzie's Mobs 1.8.2 (Forge 1.20.1)
depensurer.mm182.file = mowziesmobs-1.8.2.jar
depensurer.mm182.sha1 = 25ffcd175cc03650e38e60d3cb7b3e038d9d3345
depensurer.mm182.modrinth = BFbX9xcm:acYEfsJa
depensurer.mm182.curseforge = 250498:mowzies-mobs:7815705
depensurer.mm182.neutralize = true
depensurer.mm182.side = BOTH
depensurer.mm182.optional = false
depensurer.mm182.include = assets/mowziesmobs/textures/entity/mmlantern.png; \
    assets/mowziesmobs/textures/particle/glow.png; \
    assets/mowziesmobs/textures/item/glowing_jelly.png; \
    assets/mowziesmobs/textures/item/glowing_jelly.png.mcmeta; \
    assets/mowziesmobs/sounds/entity/lantern/pop.ogg; \
    assets/mowziesmobs/sounds/entity/lantern/puff.ogg
depensurer.mm182.remap = assets/mowziesmobs/textures/item/ -> assets/mobrewindmm/textures/items/; \
    assets/mowziesmobs/ -> assets/mobrewindmm/
```

[Grottol](Grottol.md) adds 12 resource paths to the Lantern example above. The current list in
`gradle.properties` includes four Grottol skins, the Captured Grottol icon, a sparkle, four footsteps,
the rock break sound and the rail music. The death sound lives under `effects/geomancy/` in the
source jar. Only that sound is used from the directory.

[Naga](Naga.md) adds 23 paths for the body, projectile, fang, dagger, particle sprites and sounds.
[Frostmaw](Frostmaw.md) adds 39 paths for the site template, textures, particle sprites, sounds and music.
The 80 paths exclude the model definitions. The client reads model data for Grottol, Naga, Frostmaw
and the two projectiles directly from the pinned jar through Dep Ensurer.

Require the source on both sides from the start. The Frostmaw site needs server-side structure data. A missing
source should stop loading with a clear file request before a save opens. This avoids running an encounter
with only part of its data. The normal Dep Ensurer build can fetch the file. Its CurseForge build needs
a launcher or manual install. Prefer the Dep Ensurer store outside `mods/` when installing manually.

* Add only the paths each stage uses. Longest prefix wins for item icons. Write a small 1.7.10
  `sounds.json` pointing at the remapped OGG paths. Remapping a filename leaves references inside JSON intact.
* Use `DepEnsurerAPI.isPresent("mobrewindmm", "mm182")` and a wrapper around `DepEnsurerAPI.open` for raw
  entries. That method bypasses remaps and includes. Restrict it to explicit data paths, close streams and
  cache parsed data. Never load modern classes or package upstream code, resources or extracted files.
* Write original code. Credit [Mowzie's Mobs](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs)
  and label the backport unofficial. Keep the [upstream license](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/license)
  with the source references.

### Startup matrix

The declaration above passed the Dep Ensurer 0.0.1 properties generator. In isolated scans with copies of
the official jars, `CoreScan` and `AssetMap` gave the following results on first scan and rescan.

| Files present | Result before any downloader runs |
| --- | --- |
| Legacy only | Legacy stays enabled. The modern dependency is missing. |
| Forge 1.8.2 only | The modern jar becomes `.jar.disabled` once and still resolves on restart. |
| Legacy and Forge 1.8.2 | Only the modern jar is disabled. All six Lantern resources map under `mobrewindmm` without collisions. |
| Legacy and NeoForge 1.8.2 | Neither matches. Both remain untouched. Keep the wrong modern build out of the Forge mods folder. |

Repeat with an isolated client and dedicated server. Check clean download, offline cache,
corrupt file, CurseForge missing-file prompt, resource reload, mismatched peers and reopening an existing
legacy world. Verify the old egg, texture and sound still work. An unrecognized jar in `mods/` can still
reach Forge. The scanner test alone does not verify launch.

## Behavioral and rendering

1. Follow `SeaMonstersEntities.register`. Assign stable local IDs and call
   `Replacements.own("mobrewindmm.<id>", entityClass, BEHAVIOR)` for each living type. Keep projectiles and
   spell helpers server-ticked. Never let the legacy mod and our brain drive the same mob.
2. Use `Behavior.builder`, `ModernGoals.targetSelector()` and `ModernGoals.goalSelector()` for pursuit and
   navigation. Use explicit states for telegraphs, active hit frames, interruption and recovery. Give movement
   and look one writer each. Match goal evaluation cadence separately from per-tick timers.
3. Use ground navigation for Grottol, free flight for Lantern and Naga, canopy checks for Elokosa and
   clearance checks for Frostmaw. Tune selectors under `config/behavioral/mobrewindmm/`. Keep spawn,
   dimension, boss reset, griefing and effect ID settings in the MM config.
4. Persist owner UUIDs, forms, cooldowns and encounter progress in versioned NBT. Allocate DataWatcher slots
   per hierarchy. Sync state, start tick and necessary targets to new trackers. The server checks held item,
   cooldown, range and line of sight before applying an ability. Clients interpolate and play effects once.
5. The Forge jar has Java models for Lantern, Grottol, Naga and Frostmaw. Their textures alone cannot animate
   them. Use the pinned model data for original renderers. See [Grottol](Grottol.md#model-and-movement)
   for the data reader. Prototype Salamander with `elokosa.geo.json` and
   `elokosa.animation.json` for both forms and the Howler. Check bones, expressions, layers,
   attachment points and procedural movement. Treat player animations as a separate first/third-person test.
6. Follow Mob Rewind's `docs/ENTITY_ANIMATION_CONTRACT.md`. MM opts its entity package into
   Behavioral's movement-driven gait during preInit.
   Test server damage and client status 2, then inspect gait and final pivots for 300 ticks after the hit.

## Spawn modes

With the shared Behavioral spawn API, edit `config/mobrewindmm/spawning.cfg` and restart.
The sections are `grottol`, `lantern`, `naga`, `elokosa_howler` and `umvuthana_raptor`.
Each defaults to `builtin`, with inclusive `minY=0` and `maxY=-1` (unbounded). The height is
the proposed spawn position before the Naga lifts off. Built-in rules such as Grottol
minimum depth still apply. Use `disabled` to turn off natural spawning for a species.

In each species section, `S:dimensions=default` keeps the existing dimension check.
Grottols, Lanterns and Nagas default to the Overworld. Howlers and patrols have no
dimension restriction of their own. With a dimension-aware Behavioral build, use
`S:dimensions=0,-15` to allow only the Overworld and dimension -15, or `S:dimensions=*`
for any dimension. Replace -15 with the actual ID in your pack. Add the target biomes
in `mobrewindmm.cfg` too. Heights, terrain, light and other mods' checks still apply.
Older builds keep the original dimension checks.

For example, to put Grottols under an external spawner's control, keep `mobs.grottol=true`
in `mobrewindmm.cfg` and set the Grottol section of `spawning.cfg` as follows.

```text
spawning {
    grottol {
        S:mode=external
    }
}
```

MM skips its own Grottol registration. Built-in weight, Y range, dimension, biome, floor,
light, depth and spacing checks no longer apply. The mob still needs space to fit. Choose
one external spawner and give it an entry. The following examples use Overworld caves as a
starting point. Add any further habitat restrictions in that spawner.

* RiftFlux 1.5.5B, in the `mobspawning` whitelist in `config/riftflux.cfg`, for the Overworld at Y 5-40, use
  `mobrewindmm.grottol|12|1|0|||||5|40`.
* In a biome group in the Angelic JAS fork's `Roster.json`, use
  `"mobrewindmm.grottol": "12 1 under y=5-40 moon=full_moon,new_moon weather=clear,rain"`.
  Remove the last two tokens to allow all phases and weather.

These settings leave Groves, Frostmaw sites and Wrought Chambers alone. Older Behavioral
builds without the spawn API retain the original rules.

## Spawn biome lists

Edit `spawning` in `config/mobrewindmm/mobrewindmm.cfg` and restart. Custom lists require
Behavioral with `SpawnBiomes`. Enter one biome name per line, ignoring case. Keep `@default`
to include the original habitat. Remove it to allow only the biomes you name. An empty list
allows no biomes.

This example adds Plains for Lanterns and restricts Frostmaw sites to Ice Mountains.

```text
spawning {
    S:lanternBiomes <
        @default
        Plains
     >
    S:frostmawBiomes <
        Ice Mountains
     >
}
```

The other lists are `grottolBiomes`, `nagaBiomes`, `elokosaBiomes`, `patrolBiomes` and
`groveBiomes`. On upgrade MM moves legacy `savanna.extraGroveBiomes` entries into
`spawning.groveBiomes` when it contains `@default`, then removes the old setting.
Strict and empty lists keep their previous behavior. Groves and
Frostmaws generate in new chunks. Light, terrain, spacing, dimension and enable settings
still apply. Patrols and groves have independent lists.

With JAS or another spawner, set `mobs.recheckSpawnBiomes=false` to let the spawner choose
the biome at spawn time. That setting leaves spawn list registration and both world generators
alone.

## Spawn floors

In `mobrewindmm.cfg`, edit `grottol.spawnFloors` or `naga.spawnFloors` and restart.
Use one case-sensitive entry per line. A block ID matches every metadata value.
Append a value from 0 to 15 to match one variant. A wildcard namespace matches
that block name in any mod. Prefix an Ore Dictionary name with `ore:`.

```text
    S:spawnFloors <
        @default
        minecraft:sand:1
        *:deepslate
        ore:stoneGranite
     >
```

Both defaults include stone and the Ore Dictionary names `stone`, `stoneGranite`,
`stoneDiorite`, `stoneAndesite`, `stoneBasalt`, `stoneMarble` and `stoneLimestone`.
Grottols also accept deepslate and natural Deeper Caves rock. Nagas also accept grass.
Remove `@default` to replace the list. An empty list prevents built-in spawns.

## World generation

Translate biome tags to explicit 1.7.10 biomes plus configurable BiomeDictionary matches. Check block,
light, sky and group predicates separately. These are reference spawn settings before terrain adaptation.

| Mob | Weight | Group | Site |
| --- | ---: | ---: | --- |
| Lantern | 5 | 2-4 | Dark, non-snowy magical forest, Y >= 60. Start with Roofed Forest. |
| Grottol | 2 | 1 | Dark covered stone, Y <= 16, outside mushroom biomes. |
| Naga | 20 | 1-2 | Exposed rocky shore or hilly beach, Y >= 68, darkness check. |
| Elokosa | 5 | 1 | Jungle, Y >= 60. Test pack creation separately from the initial spawn. |

Read selected `data/mowziesmobs/structures/` entries from the pinned jar. Translate palettes and markers at
runtime. Handle piece selection and rotation locally. Report unmapped states before placement.
Use seeded triangular placement in new chunks only. Frostmaw and the grove default to 25 chunk spacing
and 8 separation with distinct salts. Preserve village exclusions where
applicable and record the absence of pillager outposts in vanilla 1.7.10.

Save site bounds and completed pieces in world data. Clip placement to the generating chunk, avoid loading
neighbors and persist one-shot boss and loot markers. Test interrupted placement and both chunk orders.

## Verification

Use Mob Rewind's `docs/MOB_IMPLEMENTATION_CHECKLIST.md` and Behavioral's `wiki/Game-Tests.md`.
The suite covers the resource source, legacy integration and [Lantern](Lantern.md#verification). The `-PlegacyMM` flag adds
Mowzie's Mobs 1.2.99 and LLibrary 1.5.2 to the dev runtime only. The modern jar stays in Dep Ensurer.
Run from this repo. The game-test server resets its own world in `run/gametest`.

```sh
VERSION=0.0.1 ./gradlew spotlessApply build
VERSION=0.0.1 ./gradlew runServer -PgameTests=mm
VERSION=0.0.1 ./gradlew runServer -PgameTests=mm -PlegacyMM
VERSION=0.0.1 ./gradlew runServer -PgameTests=mm -PlegacyMM -PwithMobRewind
```

Use `-PgameTests=mmlantern` for just the five Lantern tests or `-PgameTests=mm.` for just the three integration tests.
Run the legacy command with both values of `disableBarakoa` in
`run/gametest/config/mobrewindmm/mobrewindmm.cfg`. The saved villager check runs with the switch on.

### Checks for each new encounter

* Unit test remaps, state transitions, tick windows, loot conditions, biome filters and structure rotation.
  Inspect built jars and sources for upstream files, classes, nested jars and test code.
* Run game tests with warped ticks. Assert no foreign writes, no skipped hit windows under load, no duplicate
  rewards and correct restart behavior. Save failed traces. Compare CPU time per tick at several mob counts.
* Test an isolated 1.7.10 client pair with the dedicated server and compare against the same encounter on
  1.20.1. Review screenshots and sound timing, including late joins, recoil, low FPS and resource reload.
  Test with legacy MM and LLibrary first, then without them. Include a separate run with Sea Monsters.
