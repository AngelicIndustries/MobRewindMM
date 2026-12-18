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
| Ferrous Wroughtnaut, chamber, axe and helm | Keep the encounter and gear. Compare the weak point, attack windows, axe swing and shockwave before adding any differences. |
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

* Follow the [savanna plan](Savanna.md) for groves, Umvuthi, trades, masks, followers and roaming parties.
* Test with legacy Barakoa present, disabled and absent. Each setup needs a way to get the first mask.

## Legacy comparisons

* Audit Foliaath and Wroughtnaut differences before proposing changes. Keep the existing chamber.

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
