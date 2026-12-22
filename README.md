# Mob Rewind: MM

An unofficial backport of newer Mowzie's Mobs content to Minecraft 1.7.10.

![logo](images/logo_small.png)

[![hub](images/badges/github.png)](https://github.com/AngelicIndustries/MobRewindMM/releases)
![forge](images/badges/forge.png)
[![cord](images/badges/cord.png)](https://discord.gg/xAWCqGrguG)

<!-- Not published yet
[![curse](images/badges/curse.png)](https://www.curseforge.com/minecraft/mc-mods/mob-rewind-mm)
[![modrinth](images/badges/modrinth.png)](https://modrinth.com/mod/mob-rewind-mm)
[![67](images/badges/67.png)](https://67minecraft.com/mod/mob-rewind-mm)
[![maven](images/badges/maven.png)](https://maven.angelic.industries/#/releases/industries/angelic/mobrewindmm/MobRewindMM)
-->

![Frostmaw in a snowy spruce forest](images/screenshots/frostmaw.png)

## Features

* [Lanterns](wiki/Lantern.md), [Grottols](wiki/Grottol.md), [Nagas](wiki/Naga.md) and [Elokosa packs](wiki/Elokosa.md) led by Howlers.
* [Frostmaw](wiki/Frostmaw.md) with freezing attacks and a stealable Ice Crystal.
* [Savanna groves](wiki/Savanna.md) with Umvuthana, Umvuthi, masks, trading and the Sun's Blessing.
* Updated [Ferrous Wroughtnaut](wiki/Backport.md#ferrous-wroughtnaut) attacks and gear, with configurable sword loot by dimension.
  Requires the original 1.7.10 mod.

See the [wiki](wiki/Home.md) for spawn conditions, drops and configuration.

## Dependencies

Install Mob Rewind: MM and these dependencies on both the client and server.

* [Behavioral](https://github.com/AngelicIndustries/Behavioral) [2ea3377-snapshot](https://github.com/AngelicIndustries/Behavioral/releases/tag/2ea3377-snapshot) [![67](images/icons/67.png)](https://67minecraft.com/mod/behavioral) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/Behavioral/releases)
* [Salamander](https://github.com/AngelicIndustries/Salamander) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/salamander) [![67](images/icons/67.png)](https://67minecraft.com/mod/salamander) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/Salamander/releases)
* [Dep Ensurer](https://github.com/AngelicIndustries/DepEnsurer) 0.0.1 or newer [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/dep-ensurer) [![67](images/icons/67.png)](https://67minecraft.com/mod/dep-ensurer) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/DepEnsurer/releases)
* [AngelLib](https://github.com/AngelicIndustries/AngelLib) 1.0.4 or newer [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/angellib) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/angellib) [![67](images/icons/67.png)](https://67minecraft.com/mod/angellib) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/AngelLib/releases)
* [GTNHLib](https://github.com/GTNewHorizons/GTNHLib) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/gtnhlib) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/GTNHLib/releases)
* [UniMixins](https://github.com/LegacyModdingMC/UniMixins) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/unimixins) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/unimixins/versions) [![git](images/icons/git.png)](https://github.com/LegacyModdingMC/UniMixins/releases)

Dep Ensurer reads the assets from [Mowzie's Mobs 1.8.2 for Forge 1.20.1](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/7815705). at runtime.

[Mob Rewind](https://github.com/AngelicIndustries/MobRewind) is optional. When installed, both mods share Poison Resistance.

[Mowzie's Mobs 1.2.99](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/2327392) and
[LLibrary 1.5.2](https://www.curseforge.com/minecraft/mc-mods/llibrary/files/5718845) are optional. Install both for the Wroughtnaut.

## Building

Run `./gradlew build` with JDK 25.

## Credits

* [Mowzie's Mobs](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs) by BobMowzie, Wadoo, Vakypanda, Noonyez and pau101
* [GT:NH buildscript](https://github.com/GTNewHorizons/ExampleMod1.7.10)

## License

[LGPL-3.0-only](LICENSE). Mowzie's Mobs assets stay in the original jar under the
[upstream license](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/license).

<br>

![license](images/license_small.png)
