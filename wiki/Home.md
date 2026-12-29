# Mob Rewind: MM

An unofficial backport of newer [Mowzie's Mobs](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs)
content to Forge 1.7.10. [Mob Rewind](https://github.com/AngelicIndustries/MobRewind) is optional.

* [Backport plan](Backport.md) covers the content gap, build order and tests for each encounter.
* [Lantern](Lantern.md) covers flight, spawning, Luminous Jelly, rendering and tests.
* [Grottol](Grottol.md) covers cave spawns, the chase, mining, capture and minecart escapes.
* [Naga](Naga.md) covers the cliff encounter, midair interruptions, fang recipes and brewing.
* [Frostmaw](Frostmaw.md) covers snowy sites, crystal theft, freezing and optional camera shake.
* [Elokosa and Howler](Elokosa.md) covers jungle packs, moon phases, hunting and paw effects.
* [Modern savanna](Savanna.md) separates the new grove from roaming packs and legacy compatibility.
* [Ferrous Wroughtnaut](Backport.md#ferrous-wroughtnaut) covers the optional legacy boss and gear upgrades.
* [Integration](Integration.md) covers Behavioral, Dep Ensurer, the original 1.7.10 mod and the build.

## Boss fights

The health bar and music start when you have line of sight to a fighting Frostmaw,
Wroughtnaut or Umvuthi within 50 blocks. Once the fight starts, turning away or taking
cover keeps both active. Leaving range gives you three seconds to return. Losing the
target in range, death or unloading the boss ends the encounter.

## Pack spawners

To hand one species to a pack spawner or limit its dimensions and spawn height, see
[spawn modes](Integration.md#spawn-modes). The following settings apply to built-in spawning.

Use the [spawning category](Integration.md#spawn-biome-lists) to add biomes or set a strict
whitelist for each mob, patrol or generated site. No external spawner is required.

By default MM checks each spawn against the biome in its column. When a pack spawner such
as Just Another Spawner selects biomes, set `mobs.recheckSpawnBiomes=false` in
`config/mobrewindmm/mobrewindmm.cfg`. This skips the second biome check for Lanterns, Grottols,
Nagas, Howlers and Raptor patrols. Spawn lists, weights, terrain, light and other checks still apply.
Keep the weights positive and enable patrols if the pack uses them.

World generation has its own biome checks. Set `spawning.groveBiomes` for groves and
`spawning.patrolBiomes` for patrols.

The old `grottol.maximumY`, `naga.minimumY` and `lantern.minimumY` settings are unused.
See [Grottol](Grottol.md) for depth and [Naga](Naga.md) for cliff height. Lanterns, Howlers
and patrols check for surface ground and allow tree cover at any height. A gap of 16 blocks
ends the ground check so a floating island overhead does not count as cave cover.

## Disabling mobs

Edit `config/mobrewindmm/mobrewindmm.cfg` on the server or in singleplayer and restart.
All mob switches default to `true`. For example, to disable the modern birds and leave the
legacy Barakoa alone, change just this entry.

```ini
mobs {
    B:umvuthana=false
}
```

| Set to `false` in `mobs` | What it disables |
| --- | --- |
| `lantern` | Lanterns |
| `grottol` | Grottols, including releases from captured items |
| `naga` | Nagas |
| `frostmaw` | Frostmaws and new snowy sites |
| `elokosa` | Elokosas and Howlers |
| `umvuthana` | Umvuthi, all Umvuthana, new groves, patrols and mask followers |
| `foliaath` | Legacy Foliaaths, babies and seed planting |
| `wroughtnaut` | Legacy Ferrous Wroughtnauts and new chambers |

The [legacy Barakoa switch](Savanna.md#legacy-barakoa-switch) stays in `savanna`. Set
`disableBarakoa=true` to disable Barakoa and Barako independently of the modern birds.

These switches block natural spawns, eggs, spawners and summons. Disabled mobs stay in the save
and return when re-enabled. Riders and mounts are separated. Existing structures and items remain.
To keep eggs and summons available, use the individual spawn weights or generation settings instead.
