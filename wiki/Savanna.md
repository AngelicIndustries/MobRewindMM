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
It does not control the modern Umvuthana or Umvuthi.

## Planned encounters

Add the grove as a destination and give roaming Raptor parties their own switch.
Allow a legacy mask to serve as a disguise. Integrate this with the [backport plan](Backport.md).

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

## Grove and rewards

1. Assemble the grove from the 14 templates under `structures/umvuthana/` via Dep Ensurer. Place the throne,
   firepits, trees, platforms, spikes, thatch and loot. Use new savanna chunks and check village proximity.
   Persist one boss and one set of loot per site. Use Salamander for the masks, defenders and boss.
2. Give Umvuthana residents trade and defense states. Check the equipped mask for disguise and trading.
   Track aggression separately so equipping a mask mid-fight cannot clear an attack by accident.
3. A masked player can pay Umvuthi seven gold blocks by default. Save paid player UUIDs on that boss so
   returning players can replenish for free. Test two players, two groves, a restart and an interrupted trade.
4. The default blessing lasts 60 minutes starting with the first cast. Empty-hand controls cover Sunstrike,
   Solar Flare, Solar Beam and Supernova. Beam costs five minutes and Supernova costs 60 by default.
   Handle the two-button Supernova input before spending a single-button cast. Validate casts on the server.
5. Fighting Umvuthi triggers a stationary boss encounter with solar attacks, summoned defenders and Crane
   healers providing Sunblock. Implement Behavioral states for telegraphs, interruptions, targeting, summons,
   healing and recovery. Test line of sight, boss reset and joining during a beam.
6. A player kill drops the Sol Visage. Wear it and use a mask to summon a follower. The five familiar
   masks yield fighters. The new Mask of Faith gives Health Boost when worn and summons a Crane when used
   with the Visage. Cap followers at ten by default. Recall must return the correct mask exactly once.

## Roaming parties

The [modern hunting group](https://modrinth.com/mod/mowzies-mobs) has a Raptor leader that blocks and
counters while followers surround prey and take turns attacking. Give the group shared target and attack
turn state in Behavioral. Recover from lost leaders, unloads and blocked attacks. The modern spawn weight
is 5 with one leader per group. Count followers separately. Avoid doubling patrols in legacy savannas.

## Planned compatibility rules

| Feature | With 1.2.99 in Adventura Arcana | Without 1.2.99 |
| --- | --- | --- |
| Grove, trading and boss | Enabled | Same |
| Roaming groups | Default to modern patrols only when legacy Barakoa are disabled | Enable modern patrols with the grove |
| Masks | Accept legacy masks for disguise and summoning. Preserve item and damage on recall | Supply all six modern masks |
| Blessing | Keep the modern effect separate. Reject overlapping casts and test both handlers | Modern effect only |

The legacy mask bridge is a pack adaptation. Test a complete survival route with modern patrols off,
including access to the first disguise. Check all six masks in grove loot. Do not patch legacy targeting,
rewrite old saves or require the legacy jar. If the pack needs a change to a legacy handler, isolate it
in AdventuraArcanaCore behind a switch.
