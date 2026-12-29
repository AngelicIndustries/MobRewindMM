# Naga

The third [encounter](Backport.md) targets Mowzie's Mobs Forge 1.8.2 for Minecraft 1.20.1.
The registry name is `mobrewindmm.naga`. Twilight Forest's Naga is independent.

## Shore patrol

The Naga uses the monster list at weight 20, groups of 1-2. By default it needs dark, sky-exposed grass or [rock](Integration.md#spawn-floors)
in Stone Beach or a beach tagged hilly or mountainous. Villages are excluded.
Set `naga.needsDarkness=false` to allow daylight and block light. The open sky check
still applies. Other mods can independently veto daytime monster spawns.

With RiftFlux 1.5.5B, an explicit time window in the `mobspawning` whitelist allows
daylight attempts after the grace period. This example replaces the biome entries
for Nagas in dimension 0. Adjust the weight and biomes for your pack.

```text
mobrewindmm.naga|40|1-2|0||Extreme Hills,Extreme Hills+,Extreme Hills Edge,Stone Beach,Luminous Cliffs Shores||all
```

The ground or water
in at least one of eight nearby columns must be five blocks lower. Set `naga.minimumDrop` to 0
to allow flat shores. The spawn check then raises the Naga five blocks and checks that its full
3 by 1 hitbox is clear. Set `naga.spawnWeight` to zero
to disable natural spawns. A Naga has 30 health, a movement speed attribute of 12, 4 melee
damage, a 40-block follow range and a 50-block home radius. It can despawn beyond 128 blocks
and despawns immediately beyond 256 unless persistent.
It gives 10 XP. It resists poison and takes fall damage only when knocked out of the air.

## Combat clock

The Naga escapes water, retaliates against attackers and hunts nearby players. It wanders when idle.
Inside 29.5 blocks the Naga hovers. Orbit destinations are 16 blocks from the target and 8-13
blocks higher. When idle it can sidestep incoming projectiles. Each attack has a 1 in 80 check
per eligible tick. The Naga checks swoop first when above the target.

| Action | Length in ticks | Events |
| --- | ---: | --- |
| Flap | 25 | Gain lift on ticks 4-9. |
| Dodge | 10 | Sidestep a projectile approaching head-on. |
| Spit | 50 | Charge, then launch on tick 30. Cooldown 120 ticks. |
| Swoop | 54 | Turn toward the target for 15 ticks. Roar at 22 and strike within four blocks on ticks 23-43. Cooldown 90 ticks. |
| Knockdown | 20 | Damage before spit tick 30 or swoop tick 25 interrupts the attack. Start falling on tick 17. |
| Landing | 8 | Stop horizontal motion. The 60-tick grounded timer starts on contact, including water. |
| Recovery | 33 | Flap at 13, lift off at 15 and resume hovering at 26. |
| Death | 50 | Use the air or ground sequence. Start falling on tick 15 if airborne. |

A poison ball loses 0.05 vertical speed each tick and expires after 50 ticks. Contact within
one block deals 3 damage and Poison II for 80 ticks. On a block impact it splashes within
two blocks for 3 damage and Poison I for 80 ticks. Exclude the caster and other Nagas.

## Rewards

* Roll 0-1 Naga Fang plus a Looting bonus. One fang above an iron ingot and stick makes a
  Naga Fang Dagger. Repair it with fangs. It applies Poison IV for 40 ticks. A rear hit
  doubles damage when the target's horizontal facing and the direction from attacker to
  target have a dot product greater than 0.7.
* Brew a fang into an awkward potion for three minutes of Poison Resistance. Redstone extends
  it to eight minutes. Gunpowder makes the splash version. Vanilla 1.7.10 has no lingering
  potion or tipped arrow.
* With a compatible blowgun, a fang above a stick and feather makes eight darts.

## Model and movement

The client reads both model definitions through Dep Ensurer. It reads the bone hierarchy, UVs,
pivots, cuboids and keyed animation tracks once. The renderer computes the moving wing surfaces,
throat inflation, banking and tail motion each frame. The mouth socket anchors the charge particles.
Server updates include the wing timers so a client tracking a Naga halfway through an attack can
start at the current pose. The tail uses six points in world space. The renderer keeps each link
at its original length during turns.

The flight controller uses Behavioral on 1.7.10. It checks the swept path to an orbit destination
and picks another if blocked. Modern flying navigation and the modern melee cooldown are absent
on this version. The dagger uses 1.7.10 sword hit timing.

Fang potions have a custom tag to distinguish the recipe. MM shares Poison Resistance with
Mob Rewind when installed. Otherwise MM registers the effect at `naga.poisonResistancePotionId`
(default `28`). Match the ID on the client and server. Keep the same ID when adding or removing
Mob Rewind so existing bottles still grant Poison Resistance.

## Verification

The model comparison checked 97 parts, 74 visible boxes, 93 parent links, UVs, mirrors, pivots
and orientations. Across 480 samples of eight animation tracks, all 46,560 local transforms
were within 0.00002 model units or radians of the reference values. This check precedes procedural
motion, world placement and lighting. A regression check also compared 132 Grottol poses.

The dedicated server suite passed all 33 checks with legacy MM 1.2.99 and again without it.
Fifteen external Naga tests covered the following behavior.

* A controlled Stone Beach site passed the spawn check at night. Daylight, sea level and a
  blocked airspace failed. This checks eligibility. Natural spawn frequency in generated
  terrain still needs a playthrough.
* The Naga acquired a player off its initial heading, aimed, spat and poisoned the player.
  Tests covered incoming arrows, dodge, both interruption windows, the first swoop hit, poison
  immunity, direct and splash damage, and caster exclusion after reload.
* The Naga recovered on land and in water. Both deaths took 50 ticks. The loot test restored a
  pending fang midway through an air death and checked the fang and 10 XP at the landing site.
* The dagger recipe, front and rear damage, poison, awkward potion, redstone and gunpowder
  passed. The eight-dart recipe was available only with the legacy blowgun and dart.

Isolated client runs with Angelica, Supernova and legacy MM covered the wing membranes,
swoop, charge, projectile trail, reload during spit, knockdown, recovery and both death poses.
In survival, the client and server tracked one projectile during spit and the player took poison damage.
The floor check used a flat stone platform. Shader packs and a second connected client remain
untested for the Naga.

To spawn one for a flight check, stand outdoors and run the following command.

```text
/summon mobrewindmm.naga ~ ~8 ~12
```
