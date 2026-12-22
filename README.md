# Mob Rewind: MM

An unofficial backport of newer Mowzie's Mobs content to Minecraft 1.7.10.

![logo](images/logo_small.png)

[![hub](images/badges/github.png)](https://github.com/AngelicIndustries/MobRewindMM/releases)
![forge](images/badges/forge.png)
[![67](images/badges/67.png)](https://67minecraft.com/mod/mob-rewind-mm)
[![cord](images/badges/cord.png)](https://discord.gg/xAWCqGrguG)

<!-- Not published yet
[![curse](images/badges/curse.png)](https://www.curseforge.com/minecraft/mc-mods/mob-rewind-mm)
[![modrinth](images/badges/modrinth.png)](https://modrinth.com/mod/mob-rewind-mm)
[![maven](images/badges/maven.png)](https://maven.angelic.industries/#/releases/industries/angelic/mobrewindmm/MobRewindMM)
-->

![Frostmaw in a snowy spruce forest](images/screenshots/frostmaw.png)

## Features

* [Lanterns](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Lantern.md) drop Luminous Jelly that grants a minute of Night Vision.
* Mine a [Grottol](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Grottol.md) for diamonds or capture it with Silk Touch.
* Craft a dagger or brew Poison Resistance with [Naga fangs](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Naga.md#rewards).
* [Elokosa packs](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Elokosa.md) follow a Howler and change form with the moon.
* Steal the Ice Crystal from a sleeping [Frostmaw](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Frostmaw.md) to disable its ice attacks.
* Trade with Umvuthana and earn the Sun's Blessing from Umvuthi in [savanna groves](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Savanna.md).
* The original 1.7.10 mod unlocks updated [Ferrous Wroughtnaut](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Backport.md#ferrous-wroughtnaut) attacks and gear.

See the [wiki](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Home.md) for spawn conditions, drops and configuration.

## Dependencies

Install Mob Rewind: MM and these dependencies on both the client and server.

* [Behavioral](https://github.com/AngelicIndustries/Behavioral) [2ea3377-snapshot](https://github.com/AngelicIndustries/Behavioral/releases/tag/2ea3377-snapshot) [![67](images/icons/67.png)](https://67minecraft.com/mod/behavioral) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/Behavioral/releases)
* [Salamander](https://github.com/AngelicIndustries/Salamander) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/salamander) [![67](images/icons/67.png)](https://67minecraft.com/mod/salamander) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/Salamander/releases)
* [Dep Ensurer](https://github.com/AngelicIndustries/DepEnsurer) 0.0.1 or newer [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/dep-ensurer) [![67](images/icons/67.png)](https://67minecraft.com/mod/dep-ensurer) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/DepEnsurer/releases)
* [AngelLib](https://github.com/AngelicIndustries/AngelLib) 1.0.4 or newer [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/angellib) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/angellib) [![67](images/icons/67.png)](https://67minecraft.com/mod/angellib) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/AngelLib/releases)
* [GTNHLib](https://github.com/GTNewHorizons/GTNHLib) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/gtnhlib) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/GTNHLib/releases)
* [UniMixins](https://github.com/LegacyModdingMC/UniMixins) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/unimixins) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/unimixins/versions) [![git](images/icons/git.png)](https://github.com/LegacyModdingMC/UniMixins/releases)

Dep Ensurer downloads [Mowzie's Mobs 1.8.2 for Forge 1.20.1](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/7815705) for its assets on first launch.
With the CurseForge build of Dep Ensurer, place [the 1.20.1 jar](https://github.com/AngelicIndustries/MobRewindMM/blob/main/wiki/Integration.md#separate-the-two-jars) in `depensurer/jars/` on both sides.

[Mob Rewind](https://github.com/AngelicIndustries/MobRewind) is optional. When installed, both mods share Poison Resistance.

[Mowzie's Mobs 1.2.99](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/2327392) and
[LLibrary 1.5.2](https://www.curseforge.com/minecraft/mc-mods/llibrary/files/5718845) are optional. Install both for the Wroughtnaut.

## Building

Run `./gradlew build` with JDK 25.

## Credits

* [Mowzie's Mobs](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs) by BobMowzie, Wadoo, Vakypanda, Noonyez and pau101
* [GT:NH buildscript](https://github.com/GTNewHorizons/ExampleMod1.7.10)

## License

[LGPL-3.0-only](https://github.com/AngelicIndustries/MobRewindMM/blob/main/LICENSE). Mowzie's Mobs assets stay in the original jar under the
[upstream license](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/license).

<br>

![license](images/license_small.png)
