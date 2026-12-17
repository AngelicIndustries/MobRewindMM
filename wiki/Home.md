# Mob Rewind: MM

Backport the missing content from [Mowzie's Mobs](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs)
to Forge 1.7.10 as an unofficial [Mob Rewind](https://github.com/AngelicIndustries/MobRewind) add-on.

* [Backport plan](Backport.md) covers the content gap, build order and tests for each encounter.
* [Lantern](Lantern.md) covers flight, spawning, Luminous Jelly, rendering and tests.
* [Modern savanna](Savanna.md) separates the new grove from roaming packs and legacy compatibility.
* [Integration](Integration.md) covers Behavioral, Dep Ensurer, the original 1.7.10 mod and the build.

## Progress

The first playable build includes [Lantern and Luminous Jelly](Lantern.md) and the reversible
[legacy Barakoa switch](Savanna.md#legacy-barakoa-switch). The legacy mod is optional.

Next come [Grottol](Backport.md#2-grottol), [Naga](Backport.md#3-naga),
[Frostmaw](Backport.md#4-frostmaw), [Elokosa and Howler](Backport.md#5-elokosa-and-howler)
and the [modern savanna](Savanna.md), in that order.
