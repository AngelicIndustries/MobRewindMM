# Modern savanna

## Legacy Barakoa switch

In `config/mobrewindmm/mobrewindmm.cfg`, set the following on the server or in singleplayer and restart.

```ini
savanna {
    B:disableBarakoa=true
}
```

The default is `false`. Enabling the switch suppresses Barakoa hunters, elite leaders, villagers and
Barako himself. This includes natural spawns, eggs, spawners and summons. The old eggs remain registered.
Saved mobs are kept in the chunk save data and return after switching back to `false` and restarting.
Riders and mounts are separated when a disabled mob is saved.

Masks, weapons, Foliaaths and Wroughtnauts stay available. The setting has no effect without legacy MM.
Use [`mobs.umvuthana`](Home.md#disabling-mobs) to disable the modern birds separately.
When set to `false`, it overrides `groves` and `patrols`, including `patrols=ON`.

## Visiting a grove

Look in new Overworld savanna chunks with structures enabled. Get a disguise from a grove chest,
a dropped mask or the old mod. All six modern masks can roll in grove loot. Equip the mask in the
helmet slot before entering sight. Changing hats during a fight does not clear aggression.
Hitting a resident alerts nearby defenders.

Wild Umvuthana have a 33.3% chance to drop the mask they wear in both Creative and Survival.
Each Looting level adds 20 percentage points. The mask appears where the animation leaves it
after 70 ticks. Summoned companions do not drop extra masks.
The six masks and Sol Visage follow the wearer's head, including with Even Mo' Bends installed.

Right-click an idle resident to see their current offer. They trade food, feathers, gold nuggets,
Clawed Logs and other supplies. Put the payment in the lower slot and confirm the offer. Closing
the screen returns unused payment. Nine pieces of tall grass craft a block of thatch.

Right-click Umvuthi while disguised. The default price is seven **gold blocks**. Shift-click the blocks
into the payment slot and press Trade. After that, the same player can use Replenish for free at
that throne. Umvuthi saves paid player UUIDs. A different player or a different boss needs a new
payment. Killing the boss ends trading there, even if you already paid.

## Sun's Blessing

Start with an empty hand. The default 60-minute timer starts on the first successful cast.
The server checks the blessing, target and cooldown. The modern effect is separate from the
legacy blessing. While the legacy blessing is active its handler keeps the controls.

| Input | Spell | Effect | Cooldown | Time spent |
| --- | --- | --- | --- | --- |
| Use | Sunstrike | Aim at the top of a block within 15 blocks under open sky. Impact on tick 35 hits within three blocks. | 15 ticks | None |
| Sneak and attack | Solar Flare | Push nearby enemies away. | 30 ticks | None |
| Sneak and use | Solar Beam | Follow the player's aim up to 20 blocks. Solid blocks stop the beam. | 95 ticks | 5 minutes |
| Sneak and press both | Supernova | Pull enemies inward and release an expanding blast. Press the buttons within two ticks of each other. | 100 ticks | 60 minutes |

MM's Solar Beam counts as fire damage against Thaumic Concilium's Quicksilver Elementals.
To disable this interaction, set `B:solarBeamQuicksilver=false` under `compatibility` in
`config/mobrewindmm/mobrewindmm.cfg`. This setting leaves the legacy mod's beam alone.

## The fight and the Sol Visage

Umvuthi's [health bar and theme](Home.md#boss-fights) appear only in combat. Trading leaves both off.

Umvuthi has 150 health and stays on his throne. Watch the ground for Sunstrike, expect Solar Flare
at close range and watch for guards. After 45 accumulated damage he can call Cranes. Break their
line of sight or kill them to remove Sunblock. It protects Umvuthi from direct damage and heals him.
At 60 percent health or less he can use Solar Beam and Supernova. Keep pressure on him to stop
out-of-combat healing.

A player kill drops the Sol Visage at the final mask position after Umvuthi's 115-tick death
animation. Wear it and right-click a mask in hand to summon a follower.
In Survival this spends the mask and two points of Visage durability. Right-click your follower
to recall it. A successful recall returns the original item, including its damage, name and tags.
With a full inventory the mask drops on the ground. Creative summons do not generate a spare mask.
The roster counts unloaded followers toward the limit. Loaded followers retract if their owner is
dead or missing after the first 30 ticks.

| Mask | Worn effect | Follower |
| --- | --- | --- |
| Fury | Strength | Fighter |
| Fear | Speed | Fighter |
| Rage | Haste | Fighter |
| Bliss | Jump Boost | Fighter |
| Misery | Resistance | Fighter |
| Faith | Health Boost | Crane healer |

## Sunlight and footprints

Umvuthi and Umvuthana have separate pulses for the sun and the glow around it. Smoke rises
from the animated sun position. Umvuthi's glow is larger and follows the sun during attacks.

Without shaders, Umvuthi has a white core with four translucent shells. Umvuthana use the
original sun sprite. Both have a bright yellow glow with a stepped circular edge.

With shaders, both use a smooth white disc and a warm halo based on Complementary Unbound's
midday sun. This palette stays the same across packs and at night. Depth testing keeps the
light behind masks and terrain. Vintage Damage Indicators portraits use the same sun as the
world, including when switching shaders. Uralte Zauber is optional.

With Angelica dynamic lights enabled, Umvuthi emits level 15 light and Umvuthana emit level 9.
Supernova can use their gold RGB values. Shader packs that take over world lighting may suppress
dynamic lights. These are visual effects and do not change spawn conditions.

[Past Footsteps](https://github.com/AngelicIndustries/PastFootsteps) is optional on the client.
With footprints enabled, Umvuthana leave smoking three-toed tracks and players with Sun's Blessing
leave smaller prints. They cool from gold to charcoal over the first 30 percent of their lifetime.
In dry weather the tracks last ten seconds for birds and five seconds for players. Past Footsteps
controls gait, contact positions, size, density, viewing distance and weather shortening.
The version with the footprint replacement hook skips the ordinary shoe print on a scorched step.
Older builds with the contact listener may show both. Without Past Footsteps there are no scorched
tracks. The scorch at the center of a Sunstrike is independent of footsteps.

## Spawning and settings

Edit the same `savanna` section as the Barakoa switch. Restart after changing spawns or potion IDs.

| Setting | Default | Purpose |
| --- | --- | --- |
| `groves` | true | Generate new groves independently of patrols. |
| `groveSpacing` | 25 | Side length of each candidate region in chunks, from 5 to 4096. Smaller regions give more attempts. |
| `groveSeparation` | 8 | Gap in chunks between potential sites, from 4 to 4095. Capped at spacing minus one. |
| `groveTryAllRotations` | true | Try all four throne directions before rejecting a grove. The seeded direction wins ties. |
| `groveTerrainAdaptation` | true | Allow small changes to the firepit and throne elevation and surrounding natural ground. |
| `groveMaxCut` | 2 | Maximum number of surface blocks to remove per column. Zero disables cutting. |
| `groveMaxFill` | 2 | Maximum number of blocks to add per column. Zero disables filling. |
| `groveMaxVerticalAdjustment` | 2 | Maximum distance in blocks to raise or lower the firepit and throne from their original heights. |
| `groveTerrainBlendRadius` | 3 | Distance in blocks to taper changes into nearby terrain. Zero disables blending. |
| `patrols` | AUTO | Enable modern patrols when legacy MM is absent or Barakoa are disabled. ON and OFF override AUTO. |
| `patrolWeight` | 5 | Savanna monster spawn weight. Zero disables natural patrols. |
| `goldBlocks` | 7 | First blessing price on each boss. |
| `followerLimit` | 10 | Maximum active followers per player. |
| `blessingMinutes` | 60 | Duration after first use. |
| `beamCost` and `novaCost` | 5 and 60 | Minutes consumed per cast. |
| `blessingPotionId` and `sunblockPotionId` | 115 and 116 | Pick two unused IDs on both server and client. |

A Raptor spawn, including its egg, creates one leader and four or five hunters. The group shares
targets and attack turns through Behavioral. The leader can block frontal hits and counterattack.
Use the regular Umvuthana egg for one merchant.

Set [grove biomes](Integration.md#spawn-biome-lists) in `spawning.groveBiomes`.
Each region gets one candidate using triangular placement and salt 23311138.
Explore new chunks to test changes. Previously rejected sites are not retried.
The site must have dry ground clear of villages. Flowers and double plants can be cleared during
placement. The generator tries the seeded direction first and prefers layouts that move fewer blocks.
It checks the actual template columns and requires a firepit, a throne and at least one platform
before changing the ground. Grading is limited to ordinary grass, dirt and stone. Set both
`groveMaxCut` and `groveMaxFill` to zero to keep height adjustments without grading.
Set `groveTerrainAdaptation=false` to disable height adjustments and grading together.
Rotation retries are independent.

Placement waits for a player within six chunks, populated
terrain in a five-by-five chunk area and a difficulty above Peaceful. The site records its location
to avoid respawning the boss or refilling chests. Placement attempts five to nine residents.

Dep Ensurer supplies all 14 grove templates, the loot table and client resources from the pinned
jar. Vanilla 1.7.10 lacks some palette entries. The grove uses acacia, jungle wood and ordinary
wooden fittings for mangrove and stripped wood, stone for andesite, sandstone and red clay for
smooth red sandstone, and netherrack for magma. Campfire Backport supplies fires when available.
Otherwise the grove uses torches. Trades for unavailable campfires and beetroot are skipped.

## Quick checks

Use a flat area and face south for the boss command. Equip a mask before switching to Survival.

```text
/give <player> mobrewindmm:umvuthana_mask_faith
/summon mobrewindmm.umvuthi ~ ~ ~5 {Rotation:[180f,0f]}
/summon mobrewindmm.umvuthana ~3 ~ ~
/summon mobrewindmm.umvuthana_crane ~4 ~ ~
/summon mobrewindmm.umvuthana_raptor ~10 ~ ~
/give <player> mobrewindmm:grant_suns_blessing
/give <player> mobrewindmm:sol_visage
```

Right-click the grant item to test casts without a payment. Use separate areas to test trading
and combat. Try two players at the same throne, close a trade with gold still in the slot, and
check paid status after reloading. Test recall with a named damaged mask, including a legacy mask.

Remaining comparisons include natural site and patrol frequency in Adventura Arcana, procedural
movement, attack animation timing, particles and shader visuals. Test joining during an active
beam and separating owners and followers across chunk and dimension boundaries.

## What the two jars provide

[Legacy 1.2.99](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/2327392)
registers the elite for savannas. The pack's generated Just Another Spawner config gives it weight 3
in Savanna and lists the chief as NONE. Verify actual spawn frequency in an isolated pack test.

The jar contains Barako and village pieces, but the surface generator only calls the Wroughtnaut chamber
routine. It never calls its village builder. Barako's interaction handles a test item. There is no gold trade
there. The legacy player handler already listens for Sunstrike and Solar Beam while the blessing is active.

[Modern 1.8.2](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/7815705)
adds two reasons to visit a grove. Trading keeps the boss alive for repeat blessings. Killing him awards
the Sol Visage and ends that grove's trade. A player can trade first and fight later.
