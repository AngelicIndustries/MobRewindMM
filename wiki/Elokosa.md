# Elokosa and Howler

[Forge 1.8.2 for 1.20.1](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/7815705)
is the reference. Dep Ensurer supplies the geometry, animation clips, skins, particle textures and sounds
at runtime. Salamander renders both forms. Behavioral runs the pack on the server.

## Try a pack

Use Normal difficulty or higher in an open area near trees. Both spawn eggs are available in Creative.
Summon a Howler for the whole pack, or use `/summon mobrewindmm.elokosa ~ ~ ~5` for a single animal.

```
/time set 6000
/summon mobrewindmm.elokosa_howler ~ ~ ~5
```

* Set `/time set 18000` for a full moon. Wait for the pack to change, then watch one in Survival.
  A sustained look triggers its scream and alerts others hunting the same target.
* Set `/time set 6000` for dawn recovery. Wounded animals keep the same fraction of health.
* Set `/time set 114000` for a new moon at midnight. The pack keeps its day form.
* Kill the Howler to free the followers and earn Quiet in the Canopy.

## Encounter

The jungle monster spawn list rolls one Howler at weight 5. It needs daytime and grass, logs
or leaves underfoot. Tree cover is fine. It avoids cave roofs, villages and nearby Howlers, animals and villagers.
Each Howler creates three or four followers once. Peaceful removes the pack. Followers save the leader's UUID, search
within 32 blocks when separated and share its target. A despawning Howler takes nearby followers with it.

| Form | Elokosa HP | Howler HP | Movement speed | Height |
| --- | ---: | ---: | ---: | ---: |
| Day | 3 | 6 | 0.17 | 0.7 |
| Night | 17 | 20 | 0.20 | 1.6 |

* By day they rest, scratch, flee nearby threats and leap for trees. Removing their support releases them.
* Dusk takes 55 ticks. The attributes change on tick 15. Dawn takes 25 ticks and switches on tick 10.
  Individuals start at different times. Eclipsed suppresses night form.
* At night they stalk for up to 700 ticks. A direct look for 16 ticks or an attack can end the stalk early.
  The long scream lasts 56 ticks. AnExtraTouch handles the optional shake within 20 blocks.
* Base attack damage is 5 for an Elokosa and 6 for a Howler. The landing slash hits on tick 4,
  the single attack on 16 and a combo on 12 and 22. At tick 28 a Howler within five blocks can
  chain into a tail scythe. That attack hits on its own tick 11.

## Moon paws

Both animals roll a paw at 33.3% plus 20 percentage points per Looting level. The current form
and moon phase select the drop. A forced night form on phase 4 has no matching drop.

| Form | Moon phase | Paw | Effect |
| --- | --- | --- | --- |
| Night | 0 | Full | Weakness |
| Night | 1, 7 | Gibbous | Slowness |
| Night | 2, 6 | Half | Mining Fatigue |
| Night | 3, 5 | Crescent | Fragility increases incoming damage by 20% per level, except void damage |
| Day | Any | New | Eclipsed suspends active effects, blocks additions and restores stored effects when it ends |

Right-click to affect other living entities within 10 blocks. By default each paw lasts three uses.
Effects last 600 ticks. All paws share a cooldown of 1800 ticks per player in Survival.

The `elokosa` category in `config/mobrewindmm/mobrewindmm.cfg` controls `spawnWeight`,
`numberOfUses`, `effectDuration`, `cooldown`, `fragilityPotionId` and `eclipsePotionId`.
Set the weight to zero to disable natural packs. Fragility and Eclipsed use IDs 113 and 114.
Choose free slots on both sides if another mod uses either. Restart after changing IDs, uses or weight.

## Clawed Logs

Find logs in the [grove](Savanna.md) or trade with its residents. Look for offers of one log for four
gold nuggets or two logs for seven. One log crafts into four jungle planks or smelts into one charcoal.
The ends use the 1.7.10 jungle log texture because vanilla lacks stripped logs.

## Checks and remaining work

The server checks cover spawn conditions, leader death, unload and reattachment, despawn, form changes,
saved health and action frames, eight moon phases, fleeing, clinging, stalking, pouncing, combos,
paw range, charges, cooldown and Fragility. With Mob Rewind installed, the Eclipse check
saves and restores Speed and Mosquito Repellent.

Client checks cover a summoned pack, the two transformations, a new moon, a paw cast and a survival fight.
Compare lateral and backward movement, night tail physics and particle motion against the reference.
Also check a second player joining mid-transformation and pack frequency in a naturally generated jungle.
