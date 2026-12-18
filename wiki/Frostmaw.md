# Frostmaw

Look for a sleeping Frostmaw on open snowy ground in new Overworld chunks, or use the spawn egg.
For a quick check, stand on flat ground and run `/summon mobrewindmm.frostmaw ~ ~ ~10`.

## Wake or steal

Frostmaw wakes when a visible survival player comes within eight blocks. Arrows wake it but bounce off.
Fire deals 25% extra damage. A sleeping Frostmaw heals 0.3 health per tick by default.

To steal the Ice Crystal, leave an inventory slot free and approach the crystal in the sleeping
Frostmaw's hand while invisible. Creative mode also works. After the first 20 ticks the pickup
is automatic within 1.8 blocks of the crystal. Theft awards Big Brain Time and leaves the boss
without its ice attacks. It wakes unless the difficulty is Peaceful.

A player kill awards Rude Awakening. The death animation takes 74 ticks. An intact crystal drops once.
If it was stolen, a player kill during rain drops the Petiole record. In dry weather there is no
second reward. The boss returns to sleep after 1,200 ticks without a target.

## Combat

Frostmaw has 250 health and a 50-block follow range. Timings below are server ticks from action start.

| Action | Timing |
| --- | --- |
| Wake | 118 ticks with the crystal, 100 after theft. The roar sounds at tick 52 or 34 respectively. |
| Swipe | A 135-degree arc at tick 9. A double swipe hits again at 21. |
| Dodge | After taking enough damage up close, Frostmaw jumps at tick 6 and can follow with breath. |
| Ice breath | Frostmaw roars once as the breath begins at tick 13. After ten warm-up ticks the cone spans 45 degrees and reaches ten blocks. |
| Ice ball | Samples target motion on ticks 32 and 33, then fires at 1.6 blocks per tick. |
| Slam | Available below 60% health. The impact at tick 87 hits within three blocks of a point four blocks ahead. |

Hold right-click with the Ice Crystal to breathe freezing air. Players hear the wind without the
boss roar. Starting a cast costs five charge and sustaining it costs five per tick.
An idle crystal recovers one charge per tick in inventory.
Repeated breath hits slow and then freeze the victim. An ice ball freezes on a successful hit.
Fire thaws a victim early. While frozen, the local player cannot turn, walk or jump. Gravity
still applies. Input resumes on thaw without changing key bindings. Temporary surface ice has a
140-tick restoration timer. The server waits for unloaded chunks and skips positions where another
block has replaced the ice.

### Uralte Zauber

With Uralte Zauber installed, Frostmaw's breath, ice balls and the Ice Crystal turn players and
mobs into its Ice Statues. The freeze still lasts `freezeDuration` ticks by default. Uralte Zauber
handles the ice skin, movement, buoyancy and hits that chip away the ice. Fire, logout and dimension
changes can end a Mob Rewind freeze early. These rules leave other ice and stone spells alone.

Without Uralte Zauber, Mob Rewind uses its own freeze controller, ice layer and HUD icon.

## Camera shake

Install AnExtraTouch on the client to enable positional shakes. Its Camera Overhaul and sound
shakes settings must both be on. The encounter also works without AnExtraTouch. The add-on
does not change your camera configuration.

| Sound | Origin | Radius | Duration |
| --- | --- | ---: | ---: |
| `mobrewindmm:frostmaw.roar` | Boss | 45 blocks | 4 s |
| `mobrewindmm:frostmaw.step` | Footfall | 20 blocks | 0.5 s |
| `mobrewindmm:frostmaw.slam` | Impact | 30 blocks | 1 s |

AnExtraTouch controls the noise, falloff and maximum intensity. This gives the roar its own
decay curve in place of the modern three-second hold and one-second fade. A custom
`cameraSoundShakes` entry for a full sound ID or its path takes precedence. Normal landings and
the death animation use a separate sound event and do not trigger the slam shake.

## Generation and configuration

The `frostmaw` category in `config/mobrewindmm/mobrewindmm.cfg` controls `generate`, `spacing`,
`hasBossBar`, `healsOutOfBattle`, `stealableIceCrystal` and `resetHealthWhenRespawn`. The last
setting heals living Frostmaws within 40 blocks of the respawn point. Crystal settings include
`durability` (600), `breakable` (off, enabling this disables recharge) and `freezeDuration` (50 ticks).

The generator uses 25-chunk triangular spacing with eight chunks of separation. It reads the
rotated entity offset and crystal state from the pinned spawn template through Dep Ensurer.
The 1.7.10 terrain checks use snowy BiomeDictionary entries at Y 50 through 100, excluding oceans,
rivers, beaches, forests and conifers. The generator checks vanilla village candidates, nearby
villages, villagers, bosses and clearance. A blocked site is skipped. Dimension data records
successful placements even after the boss dies.

## Model checks

The runtime reader handles 85 parts, 59 boxes, 79 parent links and 14 animation tracks including
both directions of each swipe. A separate comparison checked pivots, orientations, UVs and mirror
flags, then sampled 1,652 poses. The largest absolute difference across 140,420 keyed transforms
was 0.000004. These measurements cover the authored tracks. Procedural movement, terrain response
and rendering are separate in-game checks.

## Verification

The client draws Frostmaw's mist, rings and snowflakes together after water, from back to front.
An isolated pond test with a stone pillar checked both the stationary cloud and moving breath.
With shaders off and with Complementary Reimagined r5.10 plus Euphoria Patches 1.11.2, the water
remained visible through the mist and the pillar hid the particles behind it.

The dedicated server suite passed 52 checks with legacy MM 1.2.99 and 52 without it.
Twenty external Frostmaw checks cover waking and healing, damage resistance, theft with
a full or free inventory, the reward after theft, the rain condition, delayed drops and XP,
both swipe hits, dodge, slam, ice ball impact, breath roar timing, interruption and recovery, crystal drain
and recharge, full freeze, thawing, logout, dimension changes, respawn and site persistence.
The site test supplies a snowy surface in an isolated world, then saves and restores the world
data to exercise duplicate prevention. Natural distribution across a modded world remains unmeasured.

An isolated 1.7.10 client with legacy MM, Angelica and Supernova exercised sleeping, wakeup,
theft and reload, both hands, breath, the ice ball, slam, death, the boss bar, freeze icon and
Petiole in a jukebox. The audio check reads active sound events with a null audio device.
AnExtraTouch at `df39d6c` produced one shake per tested cue and nonzero offsets on all three axes.
Disabling either camera setting suppressed the shake. Both custom rule formats took priority.
A second run without AnExtraTouch exercised the same roar and slam. The sound shake handler loads
only when AnExtraTouch is installed.

During an ice breath test with AnExtraTouch enabled, the player stayed at the same fractional
coordinates and view angles through 111 mouse updates while frozen. Held movement, jump and mouse
input resumed after thaw. The server alone corrects horizontal drift so the client cannot repeatedly
add eye height to the player position.

An isolated client with Uralte Zauber and AnExtraTouch held eye height and view angles steady
through 270 mouse updates across a direct Ice Statue freeze and Frostmaw's breath. Neither created
a second freeze controller. Server checks covered shattering, interaction locks, early thaw and
unrelated ice and stone statues.

Check roll separately from player yaw and pitch. Vanilla applies damage tilt in the camera transform
after reading the player's facing. For both ice breath and ice ball, the Uralte Zauber player fix
eliminated a repeating 12.35-degree tilt. With AnExtraTouch enabled, damage tilt remained at zero
through 223 frozen frames and still played on ordinary hits.

The 1.7.10 port uses sword blocking in place of modern shields and Forge achievements for advancements.
The ice layer on custom third-party renderers, camera shake with
a live shader pack, Sound Physics occlusion and a full Adventura Arcana session remain unverified.
