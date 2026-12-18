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

## Disabling mobs

Edit `config/mobrewindmm/mobrewindmm.cfg` on the server or in singleplayer and restart.
All entries in `mobs` default to `true`. For example, to disable the modern birds and leave the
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
