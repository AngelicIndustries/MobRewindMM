# Lantern

Lantern is the first playable encounter in the [backport plan](Backport.md). The gameplay reference is
[Mowzie's Mobs 1.8.2 for Forge 1.20.1](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/7815705).
The [integration guide](Integration.md#separate-the-two-jars) explains where to put the resource jar.
The original 1.7.10 mod is optional.

## Finding and using Lanterns

Look for green lights drifting under the canopy of a Roofed Forest at night. Lanterns can also appear in
Roofed Forest M and non-snowy biomes tagged as both forest and magical. Each has 4 health. Killing one
drops 0-2 Luminous Jelly, with up to one extra per level of Looting. Eat a jelly when hungry to restore
one hunger point and gain a minute of Night Vision I.

In creative, use **Spawn Lantern** on a block or in a dispenser. To try the encounter with commands, run

```text
/summon mobrewindmm.lantern ~ ~1 ~
/give @p mobrewindmm:spawn_egg_lantern 1
/give @p mobrewindmm:glowing_jelly 1
```

In `config/mobrewindmm/mobrewindmm.cfg`, edit the `lantern` section. The default values are

```text
lantern {
    I:spawnWeight=5
}
```

Set `spawnWeight` to 0 and restart to turn off natural spawns. Existing Lanterns, eggs and commands
still work. The [Barakoa switch](Savanna.md#legacy-barakoa-switch) is independent.

## Encounter design

* **Spawning.** Register an ambient spawn in the [configured dimensions](Integration.md#spawn-modes) (Overworld by default) with group bounds 2-4. Check for surface grass, wood or leaves,
  zero block light, total light no higher than a random integer from 0 through 7, and an unobstructed
  1 by 1 hitbox. Vanilla 1.7.10 checks for a solid top first, so expect grass and log sites. Pack spawners
  that skip the solid-top check can also use leaves. The ambient cap and placement attempts affect group size.
* **Flight.** A Behavioral task measures up to 16 air blocks below the body every five ticks. An idle
  Lantern puffs immediately below five blocks of clearance. From 5 through 15 it rolls a 1 in 13 chance
  every tick. At 16 or more it coasts down. A puff lasts 28 ticks. On tick 7 the server applies lift
  and tries a sideways impulse, then lets drag slow the glide. The local steering checks alternate
  paths for obstructions. Taking damage interrupts the puff.
* **Tracking.** The server updates the tracker every tick and saves the puff phase in NBT. A reload after
  tick 7 must never repeat the launch. The client interpolates movement and uses the tracked phase for
  animation. Hurt feedback has a separate timer.
* **Model.** The leaf crown and the four lower lobes are rotated 45 degrees relative to the gel.
  Four bubbles sit inside a translucent core and a 15-pixel outer shell. The crown stays anchored
  as the body expands through tick 7, stretches through tick 10 and returns to rest by tick 17.
  The lobes fold toward the center during the jet.
* **Glow and sound.** A camera-facing glow pulses over 70 ticks at 80% of the mob's height.
  It uses the particle texture from the same jar as the skin. It leaves block light unchanged.
  Dep Ensurer supplies both textures, the jelly icon and its animation metadata, and the puff
  and pop sounds. The impulse and death each have a distinct particle burst.
* **Food.** Luminous Jelly uses a saturation modifier of 0.1 and grants Night Vision I for 1,200 ticks.

## Verification

Run [the dedicated-server suite](Integration.md#verification) with `-PgameTests=mm`. The five Lantern
tests and three integration tests passed with Behavioral 0.3.2 in each setup below.

| Legacy 1.2.99 | disableBarakoa | spawnWeight | Passed |
| --- | --- | ---: | ---: |
| Absent | false | 5 | 8/8 |
| Present | false | 5 | 8/8 |
| Present | true | 0 | 8/8 |

| Lantern test | Checks |
| --- | --- |
| impulse | Registry ID, dimensions, health, launch on tick 7 and no second launch after reload |
| canopy | Roof collisions, hurt interruption, recovery and 300 more ticks without competing movement writes |
| highFlight | Descent, delayed puff and no fall damage |
| habitat | Spawn list, group bounds, tree and cave cover, darkness, grass, wood, stone, biome exclusions and weight zero |
| jelly | Survival player kills, base drops, Looting III, hunger, stack consumption and Night Vision duration |

For a repeatable natural spawn check, use the superflat Roofed Forest preset `2;7,66x3,2;29;` at
midnight with mob spawning enabled. A fresh isolated client with legacy MM counted 18 Lanterns on
both sides at Y 68 terrain height. The count varies with the ambient cap. Flat worlds with ground
ending just below Y 63 and Y 64 yielded none during the test window.

The client check also covered egg use, summoning, the jelly icon, a hit and reload, puff effects and
the death burst. Two clients saw the same moving Lantern and puff effects on a dedicated server,
including one that joined late. The harness used muted audio. The puff event was logged. Listening
to both sounds and comparing the original model and motion side by side remain manual checks.

## Lighting

* **No shader pack.** A depth-tested green halo uses `textures/particle/glow.png` from the pinned
  asset jar. It stays behind the gel and disappears behind solid blocks.
* **Active Angelica shader pack.** The renderer skips the halo and sends the glowing gel through
  Angelica's `ENTITY_EYES` pass. The shader pack controls bloom and colored light. Shader authors
  can match the registered 1.7.10 name `mobrewindmm.lantern` in `shaders/entity.properties`.
* **Dynamic lights.** Angelica tracks the Lantern as a level 12 moving light, with RGB channels
  5, 12 and 2 on the 0-15 scale. This respects Angelica's dynamic light and entity settings.
  Some shader packs handle their own lighting and Angelica normally suspends dynamic lights while
  shaders are active.
* **[Supernova](https://github.com/GTNewHorizons/supernova).** Optional. Use RGB mode with ChunkAPI,
  Angelica and dynamic lights enabled to tint nearby surfaces. Angelica combines the moving light
  with Supernova's block colors. No temporary blocks or server light updates are needed.

Tested in isolated clients with legacy MM 1.2.99. The halo rendered without Angelica or Supernova.
With Angelica 2.2.47, Supernova 0.1.2 and ChunkAPI 0.8.4, the light probe returned level 12 and
packed RGB `0x5C2`. Stone near the Lantern brightened and returned to ambient after removal.
Switching BSL 10.1.8 on replaced the halo with shader bloom. Switching it off restored the halo
without reloading the world.
