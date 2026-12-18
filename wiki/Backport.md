# Mob Rewind: MM backport plan

## Scope

Use [Forge 1.8.2 for 1.20.1](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/7815705)
as the gameplay and resource reference. Compare it to
[1.2.99 for 1.7.10](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/2327392),
the version in Adventura Arcana. The [NeoForge 1.8.2 jar](https://modrinth.com/mod/mowzies-mobs/version/xgAXTl17)
has the same English translation keys. Use it to check ambiguous cases. The two jars differ in data layout.

The five core encounters are Lantern, Grottol, Naga, Frostmaw and Elokosa with its Howler.
Include their natural sources, variants, drops and player mechanics. The [modern savanna](Savanna.md)
is the sixth stage. Bluff, the monastery, Tongbi and all geomancy content are out of scope.

| 1.2.99 already supplies | Decision |
| --- | --- |
| Foliaath, baby, seed and growth | Keep the existing family. Check feeding, soil, growth and combat for specific gaps. |
| Ferrous Wroughtnaut, chamber, axe and helm | Keep the existing chamber. See the [combat and equipment comparison](#ferrous-wroughtnaut). |
| Barakoa hunters, elite, villagers, Barako and unused village pieces | Keep legacy mobs by default. Offer a reversible disable switch. The modern grove can generate independently. |
| Five masks, dart, blowgun, spear, painted acacia and slab | Reuse compatible items for recipes. Audit changed effects, reach and trades separately. |
| Sun's Blessing, Sunstrike and Solar Beam | Legacy handles two casts. The modern blessing trade and recharge are missing. |

Legacy MM is optional and will be enabled in Adventura Arcana. Test that combination first.
All six stages must work without it. Keep legacy saves and inventories readable.
See [Integration](Integration.md) for jar selection and registration.

## Build order

### 0. Prove the two jars can coexist

Run the [startup matrix](Integration.md#startup-matrix) before registering any natural spawns.
Prove the legacy entities still load, only the modern jar is disabled and its resources resolve under our domain.
Check the Lantern texture and Elokosa geometry. This catches both rendering paths early.

### 1. Lantern

The first playable build includes Lantern. See the [encounter sheet](Lantern.md) for timing, settings and test results.

* Register the egg, a flying Behavioral brain and the roofed forest spawn. Check altitude, clearance, darkness,
  drift, puff timing and recovery under a low canopy. Match the light and translucent layers, puff and pop sounds.
* Drop 0-2 Luminous Jelly before Looting. Test the animated icon, eating and temporary night vision.
* Pass when a natural group spawns at an eligible site, fails at an ineligible one, survives reload and moves
  smoothly for a second client. Verify the drop in survival and a fresh dedicated server boot.

### 2. Grottol

See the [Grottol encounter sheet](Grottol.md) for the block registry check and the capture loop.

* Make the Grottol flee on foot, burrow and escape by minecart. Include the rail easter egg.
  Check the normal and deepslate appearances. Use compatible deepslate blocks as additional spawn sites.
* Test bare hands, weak tools, iron or better, Fortune and Silk Touch. Cover capture, placement, release and
  smelting a Captured Grottol into a diamond. Map blasting to a compatible furnace if present.
* Race two players for the same capture and unload a moving cart. No duplicate drops, stranded riders or
  second mob after reloading. Distinguish burrowing from a kill.

### 3. Naga

See the [Naga encounter sheet](Naga.md) for attack timing, recovery, fang recipes and verification.

* Spawn above suitable coastal cliffs. Implement flight, circling, attack windup, acid projectile, swoop,
  interruption, fall, grounded recovery and takeoff. Test an arrow immediately before, during and after windup.
* Add Naga Fangs, the dagger with poison and backstab, Poison Resistance brewing and the eight-dart recipe.
  Reuse a compatible dart when available. Register the recipe only if its output has a working blowgun.
* Test flight near a cliff, at sea level and over water. Check projectile attribution, poison immunity and
  rear-hit detection on a server. Keep the entity ID distinct from Twilight Forest's Naga.

### 4. Frostmaw

See the [Frostmaw encounter sheet](Frostmaw.md) for attack timing, rewards and AnExtraTouch support.

* Place one sleeping Frostmaw at a snowy structure site. Track crystal ownership across theft, wakeup, melee,
  slam, ice breath, ice ball, sleep, healing and death. Include the boss bar, music and reset settings.
* Add the rechargeable Ice Crystal and Frozen effect. Test interruption, thaw by fire, logout and dimension
  change. Restore movement and input even if the caster disappears.
* Race theft against a player kill. An intact crystal drops once. A crystal-less player kill in rain uses the
  Petiole music disc reward. Check the dry case too. Revisit the site after restart to rule out a second boss.

### 5. Elokosa and Howler

See the [encounter sheet](Elokosa.md) for the jungle pack, moon cycle, paw effects and test commands.

* Build the jungle pack from a Howler and linked followers. Preserve identity through timid daytime movement,
  dusk transformation, stalking, canopy leaps, combos, the Howler's tail strike and dawn. Include Clawed Logs
  and their plank and charcoal recipes. Add the natural sources with the Umvuthana grove and its minions.
* Handle all five paws. Full gives Weakness, gibbous Slowness, half Mining Fatigue, crescent Fragility and
  new Eclipse. Test suppression and restoration of other effects, including another mod's potion.
* Exercise all eight moon phases and both forms. The Forge loot table assigns the new paw to day form and
  has no night phase 4 entry. The pack stays in day form on a new moon. Test a lost leader,
  a split pack across chunks and joining during a transformation.

### 6. Modern savanna

* See the [savanna encounter sheet](Savanna.md) for groves, Umvuthi, trades, masks, followers and roaming parties.
* Test with legacy Barakoa present, disabled and absent. Each setup needs a way to get the first mask.

## Legacy comparisons

* Audit Foliaath before proposing changes.

### Ferrous Wroughtnaut

With Mowzie's Mobs 1.2.99 and LLibrary installed, Mob Rewind: MM upgrades the existing boss,
Axe of a Thousand Metals and Wrought Helm in place. The chamber, spawn egg, entity ID,
rest coordinates and item IDs stay with the legacy mod. Without it, this encounter is absent.

The table compares the two reference jars. The port uses Behavioral for the guard, chase and
attack decisions. Dep Ensurer supplies the 1.8.2 presentation data, including both directions
of each combo swing, the player attack clips and the helm geometry.

Both versions have 40 base health and 30 base attack damage. The 105-tick overhead swing deals
1.5 times base damage on tick 27. Attack from behind on ticks 27 through 84 while the axe is stuck.
The stomp already sends out ground waves on ticks 10, 12, 14 and 16. Both drop the axe and helm.

| Mechanic | 1.2.99 | Forge 1.8.2 |
| --- | --- | --- |
| Wake distance | 5 blocks | 4.5 blocks |
| Horizontal attack | One 50-tick sweep | Up to three swings, with a forward step and an all-around hit on the third |
| Overhead tracking | Turns through tick 25 | Turns through tick 20, giving more time to dodge |
| Overhead selection | 25% chance or forced after four other attacks | 18% chance, with a longer forced interval as health falls |
| Stomp | Counter above 600 | Counter above 200 in the attack goal. Only grounded targets are hit and knockback resistance matters |
| Recovery | Applies a regeneration effect when inactive without a target | Heals 0.3 health per tick while inactive outside activation. Nearby player respawns can reset health. Both options default on |
| Presentation | Legacy textures and sounds | Revised boss and gear textures, boss music, configurable boss bar and camera shake on heavy impacts |
| Axe of a Thousand Metals | Right-click sweep | Sweep or grounded sneak-right-click slam with a traveling shockwave, debris and camera shake |
| Wrought Helm | Iron protection | Adds 0.1 knockback resistance. Helm and axe each have an optional durability setting |

The modern combo uses local ticks for each swing. Each eligible follow-up has a 60% chance.
A live target moving toward the boss extends the follow-up check by five blocks.

| Swing | Clip length | Hit tick | Next swing check |
| --- | --- | --- | --- |
| First | 50 | 27 | Tick 37, at or below 90% health, target within 7.5 blocks |
| Second | 36 | 12 | Tick 23, at or below 60% health, target within 8.5 blocks |
| Third | 59 | 24 | Ends the chain |

On a player kill, the axe, helm and any sword still in the Wroughtnaut's back drop together
when the death sequence ends at tick 110. The sword keeps its wear.
Right-click with the axe for a sweep. Sneak and right-click while grounded to slam.
The sweep hits on tick 11. The slam hits on tick 14 and sends a wave through radii 1 to 10
on ticks 16 to 25. The 16-block constant controls damage falloff. The ground fragments
do not move or break terrain. Both actions share a 30-tick cooldown. Vanilla 1.7.10
has no shield disable mechanic.

Use the `wroughtnaut` section of `config/mobrewindmm/mobrewindmm.cfg`.
`bossBar`, `music`, `healsOutOfBattle` and `resetHealthWhenRespawn` default on.
The reset applies within 40 blocks of the respawn point. `breakableAxe` and
`breakableHelm` default off. AnExtraTouch supplies optional impact shake.

#### Stealing the sword

An invisible player can approach without waking the boss. Going invisible during combat
also drops its attention. A swing or stomp already in progress can still hit you.

Right-click the Wroughtnaut from behind with a free inventory slot to pull the sword out.
A full inventory leaves the sword in place. A successful theft triggers one 360-degree
swing, even at full health. A sleeping boss wakes first and begins the swing five ticks
after it finishes standing up. An awake boss starts on its next free tick, finishing any
attack already in progress. The axe hits on tick 24 of the swing. Invisibility prevents
tracking, but anyone within 5.2 blocks after the boss steps forward can still be hit.

Removing the sword leaves the weak spot exposed during the usual overhead attack window.
The boss still drops the axe and helm on a player kill, and you keep the only copy of the
sword.

The server picks one sword per boss from `wroughtnaut.backSwords`. Each entry can end in
`*weight`, an integer from 1 to 32767. A sword's chance is its weight divided by the total
weight of valid entries for that dimension. Entries without a weight count as 1, so older
unweighted lists keep their equal odds.

Only the `*` row ships by default. Its weights give iron a 40% chance and diamond a 5% chance.
This example adds an Overworld pool with eight chances for iron to one for diamond and a
Nether pool with only gold.

```text
S:backSwords <
    *=minecraft:wooden_sword*15,minecraft:stone_sword*25,minecraft:iron_sword*40,minecraft:golden_sword*15,minecraft:diamond_sword*5
    0=minecraft:iron_sword*8,minecraft:diamond_sword
    -1=minecraft:golden_sword
 >
```

The server skips missing items and invalid weights. If a dimension has no valid choices,
the server uses `*`, then the weighted vanilla pool. Put variant metadata before the weight,
as in `modid:item@2*5`. Swords with standard durability spawn with 10-40% remaining, which
takes the place of damage metadata. Each boss saves its sword and wear, or an empty slot
after theft. Changing weights only affects new rolls, including bosses from older saves
that have never rolled a sword.

#### Testing the Wroughtnaut

To test, summon the legacy boss with `/summon mowziesmobs.FerrousWroughtnaut ~ ~ ~`.
Approach in survival, dodge a vertical strike and hit the exposed sword from behind.
Check the second and third attacks at 36 and 24 health respectively. Keep a target in
range for multiple attempts since the follow-ups are random. Leave the encounter and
return to verify that the boss can settle back at its rest position.

## Parity checks

For each stage, write a short encounter sheet before coding. Record the reference build, spawn predicates,
attributes, goal priorities, timing in ticks, hit frames, loot, persistence, sound and visual cues. Track intended
1.7.10 differences separately from bugs. Use the [upstream overview](https://modrinth.com/mod/mowzies-mobs)
for intended behavior and the pinned jar for actual results.

* Track only recipes, loot and structure sets used by the selected encounters. Check code-driven trades,
  brewing, equipment and abilities separately. Do not infer a working feature from a translation key.
* Map progression to a 1.7.10 achievement page. Cover the root, encounter kills, Grottol tool variants,
  crystal theft and, if enabled, grove stealth and blessing. Check the Howler trigger separately because its
  file is under singular `advancement/` in the Forge jar.
* Test survival acquisition and use with and without legacy MM. Document optional equivalents for modern-only
  features such as tipped arrows, lingering potions, blast furnaces, offhand input and deepslate.
* Each stage needs spawn eggs, localization, config, reload tests, multiplayer tracking and the
  [verification checks](Integration.md#verification) before moving on.
