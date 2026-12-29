# Grottol

The second encounter in the [backport plan](Backport.md) follows
[Forge 1.8.2 for Minecraft 1.20.1](https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs/files/7815705).

## Finding one

Search dark Overworld caves at least 48 blocks below the local surface. Grottols spawn alone
on stone, deepslate or [compatible rock](Integration.md#spawn-floors). They need cover, zero block light, a clear space and no other Grottol within
20 blocks. They use the monster cap and skip mushroom biomes. Natural spawns and eggs more than eight blocks
deeper than the minimum use the darker skin. With a surface at Y 64, spawns start at Y 16
and the dark skin appears below Y 8.

The `grottol` section of `config/mobrewindmm/mobrewindmm.cfg` sets `minimumDepth` (48) and
`spawnWeight` (2). To allow other dimensions, set [dimensions](Integration.md#spawn-modes)
and include their biomes in `spawning.grottolBiomes`. Set the weight to 0 and restart to disable built-in spawning.
[External mode](Integration.md#spawn-modes) delegates spawning to JAS or RiftFlux even at weight 0.
For a quick look, use a spawn egg or summon either appearance.

```text
/summon mobrewindmm.grottol ~ ~ ~
/summon mobrewindmm.grottol ~ ~ ~ {deepslate:1b}
```

## Mining and capture

A Grottol has 20 health and resists knockback. Close in with a suitable tool before it burrows.

| Hit with | Result | Achievement |
| --- | --- | --- |
| Bare hand, sword or weak pick | The hit bounces off. | None |
| Tool that can harvest diamond ore | One diamond. | Rock Hound |
| Same tool with any level of Fortune | Two diamonds. | Double or Nothing |
| Silk Touch | One live Captured Grottol. | Pet Rock |

The first successful mine or capture unlocks Rock Hound, including when using an enchanted tool.
The Grottol flips onto its back and bounces. Its legs and claws keep moving through tick 29,
slow down over the next 12 ticks, then settle for 12 more. Diamonds and XP appear on tick 53.
The diamonds drop straight down from the center of the overturned body, even after a chunk reload.
The reference declares 73 ticks, but its base entity subtracts 20 when scheduling removal.
A burrow gives no drops.

Use Captured Grottol on the top or side of a block with enough dry space. It keeps its health,
name and skin, gets a fresh identity and stays in the world. An anvil name takes precedence.
A blocked placement leaves the item intact. Smelting the item in a furnace gives one diamond.
Vanilla 1.7.10 has no separate blasting recipe.

The 1.8.2 jar includes old Grottol block files, but its block registry has no Grottol entry.
The usable item releases a live mob.

## Chase and minecarts

* While undisturbed, the Grottol wanders or performs a 47-tick display. Its claws snap on ticks 28 and 33.
* A visible survival player within 16 blocks and four blocks vertically interrupts the display.
  Behavioral steers away from obstacles and increases speed inside seven blocks.
* After two ticks of flight the Grottol can head for an empty rideable minecart on rails within
  eight blocks horizontally and four vertically. It boards within 1.45 blocks. Vanilla handles
  collisions and track speed limits. The rail music unlocks a pink crystal variant on either skin.
* After 55 ticks of flight or five blocked steering attempts the Grottol can dig into soft ground
  or rock. Bedrock and obsidian stop it. Burrowing takes 20 ticks. Losing sight of the player for
  50 ticks resets the chase timer.

## Model and movement

At client startup, Dep Ensurer opens the pinned jar's `ModelGrottol.class` as data. The reader
uses the box sizes, texture coordinates, pivots, angles, mirror flags, hierarchy and keyframes
stored there. It never defines or runs the modern class. Changing the pinned version requires
checking the reader against the new data layout.

The 1.7.10 renderer resets the pose before every pass. It blends idle, burrow and death
keyframes and applies head tracking and the walk cycle separately. During death, the leg
and claw motion uses elapsed time so it continues even at zero walking speed. Each digging
stroke throws eight particles in front of the claws. Crystal sparkles last 13 ticks.

## Verification

A client test before the depth change found a natural Grottol at Y 12. At Y 5 the egg produced the
deepslate skin and the captured item retained its original skin. A pink Grottol reloaded
mid-burrow and finished digging on both sides. For this check, use a decimal Y coordinate
such as `5.0` above a floor at Y 4. The 1.7.10 summon command places `5` at Y 5.5,
which starts the Grottol in the air.

An external comparison checked 44 parts, 35 visible boxes, 42 parent links and 132 sampled
poses against the pinned model. It compared local transforms before world placement and lighting.
The client check covered the flip, moving legs and claws, final pose and removal.

With and without legacy MM, all ten external Grottol checks and the eight existing server
checks passed. The Grottol checks cover weak tools, iron, Fortune I and III, simultaneous
Silk Touch attempts, blocked and successful releases, smelting, flight on foot, digging, habitat,
cart boarding, reconstruction of a moving cart with its rider and a reload during death with
Fortune loot and XP due on tick 53. The rail sequence check feeds
turns through the tracker and reloads it between steps. A complete in-world track and the audio
still need a playthrough.
