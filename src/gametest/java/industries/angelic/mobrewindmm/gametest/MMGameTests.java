package industries.angelic.mobrewindmm.gametest;

import java.io.IOException;
import java.io.InputStream;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.GameTests;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewindmm.common.MMSpawnFloorGameTests;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa;
import industries.angelic.mobrewindmm.common.entity.EntityElokosaHowler;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.common.savanna.MMGroveGameTests;
import industries.angelic.mobrewindmm.common.savanna.MMSolarGameTests;
import industries.angelic.mobrewindmm.common.savanna.MMStructureGameTests;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;
import industries.angelic.mobrewindmm.config.MMConfig;

@Mod(
    modid = "mobrewindmmgametests",
    name = "Mob Rewind: MM game tests",
    version = "1",
    dependencies = "required-after:mobrewindmm")
public final class MMGameTests {

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        GameTests.register(MMGameTests.class);
        GameTests.register(MMLanternGameTests.class);
        GameTests.register(MMSolarGameTests.class);
        // Raised terrain extends outside the arena. Use the disposable server world.
        if (System.getProperty("behavioral.gametest") != null) {
            GameTests.register(MMSpawnGameTests.class);
            GameTests.register(MMSpawnFloorGameTests.class);
            GameTests.register(MMGroveGameTests.class);
            GameTests.register(MMStructureGameTests.class);
        }
    }

    @GameTest(description = "The modern jar supplies resources without loading as a mod")
    public static void resourceSource(TestContext t) throws IOException {
        for (String entry : new String[] { "textures/entity/mmlantern.png", "textures/particle/glow.png",
            "textures/gui/boss_bar/umvuthi_bar_base.png", "textures/gui/boss_bar/umvuthi_bar_overlay.png",
            "geo/elokosa.geo.json", "structures/umvuthana/umvuthi_throne.nbt" }) {
            String prefix = entry.startsWith("structures/") ? "data/" : "assets/";
            try (InputStream stream = DepEnsurerAPI.open("mobrewindmm", "mm182", prefix + "mowziesmobs/" + entry)) {
                t.check(stream != null && stream.read() >= 0, "missing " + entry);
            }
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "Frostmaw combat ends before sleep and leaves the wake animation intact")
    public static void frostmawCombat(TestContext t) {
        EntityFrostmaw boss = t.spawn(EntityFrostmaw::new, 0, 0);
        EntityCow target = t.spawnVanilla(EntityCow::new, 0, 5);
        boss.attackEntityFrom(DamageSource.causeMobDamage(target), 1);
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                t.check(boss.engaged(), "missing combat flag");
                t.check(boss.frame() > 0 && boss.frame() < 10, "combat flag changed the animation tick");
                target.setDead();
            })
            .waitTicks(5)
            .then(
                () -> {
                    t.check(boss.awake() && !boss.engaged(), "awake Frostmaw still in combat after losing its target");
                })
            .succeed();
    }

    @GameTest(description = "Legacy spawns obey the Barakoa switch and preserve non-tribe mobs")
    public static void legacySpawns(TestContext t) {
        if (!Loader.isModLoaded("mowziesmobs")) {
            t.check(
                !EntityList.stringToClassMapping.containsKey("mowziesmobs.TribeLeader"),
                "unexpected legacy registration");
            t.sequence()
                .succeed();
            return;
        }
        boolean disabled = MMConfig.disableBarakoa;
        EntityPlayer player = t.player("EggTester", 3, 3)
            .entity();
        Item egg = GameRegistry.findItem("mowziesmobs", "spawnEgg");
        t.check(egg != null, "legacy spawn egg not registered");
        for (String name : new String[] { "TribesmanHunter", "TribesmanElite", "TribesmanVillager", "TribeLeader",
            "Foliaath", "FerrousWroughtnaut" }) {
            EntityLiving mob = create(t, name);
            boolean blocked = disabled && name.startsWith("Tribe");
            LivingSpawnEvent.CheckSpawn event = new LivingSpawnEvent.CheckSpawn(mob, t.world(), 0, 64, 0);
            MinecraftForge.EVENT_BUS.post(event);
            if (blocked) t.check(event.getResult() == Event.Result.DENY, "spawn check allowed " + name);
            int id = EntityRegistry.instance()
                .lookupModSpawn(mob.getClass(), false)
                .getModEntityId();
            player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(egg, 1, id);
            for (PlayerInteractEvent.Action action : new PlayerInteractEvent.Action[] {
                PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, PlayerInteractEvent.Action.RIGHT_CLICK_AIR }) {
                PlayerInteractEvent use = new PlayerInteractEvent(player, action, 0, 64, 0, 1, t.world());
                t.check(MinecraftForge.EVENT_BUS.post(use) == blocked, "wrong egg handling for " + name + " " + action);
            }
            boolean spawned = t.world()
                .spawnEntityInWorld(mob);
            t.check(spawned != blocked, "wrong join result for " + name);
            if (spawned) mob.setDead();
            if (blocked) {
                EntityLiving forced = create(t, name);
                forced.forceSpawn = true;
                t.world()
                    .spawnEntityInWorld(forced);
                t.check(forced.isDead, "forced spawn survived for " + name);
            }
        }
        Class<?> elite = (Class<?>) EntityList.stringToClassMapping.get("mowziesmobs.TribesmanElite");
        for (BiomeGenBase.SpawnListEntry entry : BiomeGenBase.savanna.getSpawnableList(EnumCreatureType.monster)) {
            t.check(!disabled || entry.entityClass != elite, "elite remains in the biome");
        }
        t.sequence()
            .succeed();
    }

    private static EntityLiving create(TestContext t, String name) {
        Entity mob = EntityList.createEntityByName("mowziesmobs." + name, t.world());
        t.check(mob instanceof EntityLiving, "missing " + name);
        mob.setPosition(t.x(0), t.y(1), t.z(0));
        return (EntityLiving) mob;
    }

    @GameTest(description = "Disabled Barakoa survive repeated chunk saves without collisions or duplicate entities")
    public static void preserveSavedMob(TestContext t) {
        if (MMConfig.disableBarakoa && Loader.isModLoaded("mowziesmobs")) {
            EntityLiving mob = create(t, "TribesmanVillager");
            mob.setCustomNameTag("Saved");
            Chunk chunk = new Chunk(t.world(), ((int) Math.floor(mob.posX)) >> 4, ((int) Math.floor(mob.posZ)) >> 4);
            chunk.addEntity(mob);
            t.world()
                .addLoadedEntities(chunk.entityLists[mob.chunkCoordY]);
            t.check(!t.world().loadedEntityList.contains(mob), "saved mob joined the world");
            MinecraftForge.EVENT_BUS.post(new ChunkEvent.Load(chunk));
            t.check(!chunk.entityLists[mob.chunkCoordY].contains(mob), "ghost collision");
            for (int i = 0; i < 2; i++) {
                NBTTagCompound root = new NBTTagCompound();
                NBTTagCompound level = new NBTTagCompound();
                root.setTag("Level", level);
                NBTTagList entities = new NBTTagList();
                entities.appendTag(new NBTTagCompound());
                level.setTag("Entities", entities);
                MinecraftForge.EVENT_BUS.post(new ChunkDataEvent.Save(chunk, root));
                t.check(entities.tagCount() == 2, "wrong saved entity count");
                Entity restored = EntityList.createEntityFromNBT(entities.getCompoundTagAt(1), t.world());
                t.check(
                    restored instanceof EntityLiving && mob.getUniqueID()
                        .equals(restored.getUniqueID()) && "Saved".equals(((EntityLiving) restored).getCustomNameTag()),
                    "saved villager changed");
            }
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "A pack leader that goes through a portal leaves its pack behind alive")
    public static void packOutlivesPortal(TestContext t) {
        Umvuthana raptor = t.spawn(Umvuthana.Raptor::new, -5, 0);
        EntityElokosaHowler howler = t.spawn(EntityElokosaHowler::new, 5, 0);
        // Without a player nearby the leaderless would despawn.
        t.player("Watcher", 0, 3)
            .undying();
        int[] count = new int[2];
        t.sequence()
            .waitTicks(12)
            .then(() -> {
                count[0] = pack(t, Umvuthana.Hunter.class);
                count[1] = pack(t, EntityElokosa.class) - 1;
                t.check(count[0] >= 4 && count[1] >= 3, "packs of " + count[0] + " and " + count[1]);
                raptor.travelToDimension(1);
                howler.travelToDimension(1);
                t.check(raptor.isDead && howler.isDead, "a leader stayed");
            })
            .waitTicks(15)
            .then(() -> {
                int hunters = pack(t, Umvuthana.Hunter.class), elokosa = pack(t, EntityElokosa.class);
                t.check(
                    hunters == count[0] && elokosa == count[1],
                    "left " + hunters + " of " + count[0] + " and " + elokosa + " of " + count[1]);
            })
            .succeed();
    }

    private static int pack(TestContext t, Class<? extends Entity> type) {
        return t.world()
            .getEntitiesWithinAABB(
                type,
                AxisAlignedBB.getBoundingBox(t.x(-24), t.y(-4), t.z(-24), t.x(24), t.y(12), t.z(24)))
            .size();
    }
}
