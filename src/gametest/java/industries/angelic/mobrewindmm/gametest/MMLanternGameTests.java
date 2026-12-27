package industries.angelic.mobrewindmm.gametest;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.biome.BiomeGenBase;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.config.LanternConfig;
import industries.angelic.mobrewindmm.config.MobConfig;

public final class MMLanternGameTests {

    private MMLanternGameTests() {}

    @GameTest(description = "The Lantern rises once at tick seven, then glides after a reload")
    public static void impulse(TestContext t) {
        EntityLantern mob = t.spawn(EntityLantern::new, 0, 0);
        double floor = mob.posY;
        t.check("mobrewindmm.lantern".equals(EntityList.getEntityString(mob)), "wrong registry id");
        t.check(mob.getHealth() == 4 && mob.width == 1 && mob.height == 1, "wrong size or health");
        t.sequence()
            .waitUntil("inflates", () -> mob.puffTick() == 6, 15)
            .then(() -> t.check(mob.posY == floor, "early launch"))
            .waitTicks(1)
            .then(() -> {
                t.check(mob.puffTick() == 7 && mob.motionY > 0.3 && mob.posY > floor, "missing launch");
                NBTTagCompound tag = new NBTTagCompound();
                mob.writeToNBT(tag);
                mob.setDead();
                EntityLantern loaded = t.spawn(EntityLantern::new, 0, 0);
                loaded.readFromNBT(tag);
                t.check(loaded.puffTick() == 7, "lost puff phase");
                double velocity = loaded.motionY;
                t.always(
                    "no repeated launch or lost brain",
                    () -> loaded.motionY < velocity + 0.001 && !t.brain(loaded)
                        .hasFailed());
            })
            .waitTicks(12)
            .succeed();
    }

    @GameTest(description = "A hurt Lantern recovers under a low roof and never clips through it")
    public static void canopy(TestContext t) {
        t.fill(-7, 4, -7, 7, 4, 7, Blocks.log);
        t.fill(-7, 0, -7, -7, 3, 7, Blocks.log);
        t.fill(7, 0, -7, 7, 3, 7, Blocks.log);
        t.fill(-7, 0, -7, 7, 3, -7, Blocks.log);
        t.fill(-7, 0, 7, 7, 3, 7, Blocks.log);
        EntityLantern mob = t.spawn(EntityLantern::new, 0, 0);
        t.always(
            "inside canopy",
            () -> mob.boundingBox.maxY <= t.y(4) + 0.001 && mob.posY >= t.y(0) - 0.001
                && !mob.isEntityInsideOpaqueBlock());
        t.sequence()
            .waitTicks(10)
            .then(() -> t.check(mob.attackEntityFrom(DamageSource.generic, 1), "hurt rejected"))
            .waitTicks(2)
            .then(() -> t.check(mob.puffTick() == 0 && mob.getHealth() == 3, "hurt did not interrupt"))
            .waitUntil("resumes flight", () -> mob.puffTick() == 7, 50)
            .waitTicks(300)
            .then(() -> {
                t.check(
                    mob.isEntityAlive() && mob.limbSwingAmount == 0 && mob.prevLimbSwingAmount == 0,
                    "hurt changed gait");
                t.check(
                    !t.brain(mob)
                        .hasFailed()
                        && t.brain(mob)
                            .foreignWrites() == 0,
                    "motion conflict");
            })
            .succeed();
    }

    @GameTest(description = "A high Lantern drifts down without fall damage")
    public static void highFlight(TestContext t) {
        EntityLantern mob = t.spawnAt(EntityLantern::new, 0, 23, 0, false);
        t.sequence()
            .waitTicks(32)
            .then(() -> t.check(mob.posY < t.y(22) && mob.puffTick() == 0, "hovered or puffed too high"))
            .waitUntil("puffs near ground", () -> mob.puffTick() == 7, 330)
            .then(() -> t.check(mob.getHealth() == 4, "fall damage"))
            .succeed();
    }

    @GameTest(description = "A dark Roofed Forest log is valid. Stone, light, rock cover and disabled spawns are not.")
    public static void habitat(TestContext t) {
        int registrations = 0;
        for (BiomeGenBase.SpawnListEntry entry : BiomeGenBase.roofedForest.getSpawnableList(EnumCreatureType.ambient)) {
            if (entry.entityClass != EntityLantern.class) continue;
            registrations++;
            t.check(
                entry.itemWeight == LanternConfig.spawnWeight && entry.minGroupCount == 2 && entry.maxGroupCount == 4,
                "bad spawn entry");
        }
        t.check(registrations == (LanternConfig.spawnWeight == 0 ? 0 : 1), "registration count " + registrations);
        t.check(
            !EntityLantern.habitat(BiomeGenBase.plains) && !EntityLantern.habitat(BiomeGenBase.coldTaiga),
            "invalid forest");
        int x = MathHelper.floor_double(t.x(0)), z = MathHelper.floor_double(t.z(0));
        byte[] biomes = t.world()
            .getChunkFromBlockCoords(x, z)
            .getBiomeArray();
        int index = (x & 15) + 16 * (z & 15);
        byte previous = biomes[index];
        int weight = LanternConfig.spawnWeight;
        boolean recheck = MobConfig.recheckSpawnBiomes;
        t.onEnd(() -> {
            biomes[index] = previous;
            LanternConfig.spawnWeight = weight;
            MobConfig.recheckSpawnBiomes = recheck;
        });
        biomes[index] = (byte) BiomeGenBase.roofedForest.biomeID;
        LanternConfig.spawnWeight = 5;
        MobConfig.recheckSpawnBiomes = true;
        t.fill(-1, 0, -1, 1, 3, 1, Blocks.stone);
        t.fill(0, 1, 0, 0, 2, 0, Blocks.air);
        t.setBlock(0, 0, 0, Blocks.log);
        EntityLantern mob = new EntityLantern(t.world());
        mob.setPosition(t.x(0), t.y(1), t.z(0));
        t.check(!mob.getCanSpawnHere(), "spawned in a cave");
        t.setBlock(0, 3, 0, Blocks.log);
        t.check(
            SpawnerAnimals.canCreatureTypeSpawnAtLocation(EnumCreatureType.ambient, t.world(), x, (int) t.y(1), z),
            "vanilla rejected log");
        t.check(mob.getCanSpawnHere(), "rejected dark log");
        biomes[index] = (byte) BiomeGenBase.plains.biomeID;
        t.check(!mob.getCanSpawnHere(), "ignored forest check");
        MobConfig.recheckSpawnBiomes = false;
        t.check(mob.getCanSpawnHere(), "rejected spawner biome");
        LanternConfig.spawnWeight = 0;
        t.check(!mob.getCanSpawnHere(), "weight zero");
        LanternConfig.spawnWeight = 5;
        t.setBlock(0, 0, 0, Blocks.stone);
        t.check(!mob.getCanSpawnHere(), "spawned on stone");
        t.setBlock(0, 0, 0, Blocks.grass);
        t.check(mob.getCanSpawnHere(), "rejected dark grass");
        t.setBlock(1, 1, 0, Blocks.glowstone);
        t.check(!mob.getCanSpawnHere(), "spawned next to light");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "Lantern drops and eating Luminous Jelly")
    public static void jelly(TestContext t) {
        EntityPlayer player = t.player("Forager", 0, 0)
            .entity();
        ItemStack sword = new ItemStack(Items.diamond_sword);
        player.inventory.mainInventory[player.inventory.currentItem] = sword;
        t.check(dropResults(t, player, 2) == 7, "missing 0, 1 or 2 jelly result");
        sword.addEnchantment(Enchantment.looting, 3);
        t.check(dropResults(t, player, 5) > 7, "Looting III never increased the maximum");
        ItemStack stack = new ItemStack(MMItems.LUMINOUS_JELLY, 2);
        player.getFoodStats()
            .addStats(-5, 0F);
        MMItems.LUMINOUS_JELLY.onEaten(stack, t.world(), player);
        PotionEffect effect = player.getActivePotionEffect(Potion.nightVision);
        t.check(
            stack.stackSize == 1 && player.getFoodStats()
                .getFoodLevel() == 16,
            "hunger");
        t.check(effect != null && effect.getDuration() == 1200 && effect.getAmplifier() == 0, "night vision");
        t.sequence()
            .succeed();
    }

    private static int dropResults(TestContext t, EntityPlayer player, int maximum) {
        int seen = 0;
        for (int i = 0; i < 20; i++) {
            EntityLantern mob = new EntityLantern(t.world());
            mob.setPosition(t.x(3), t.y(1), t.z(0));
            mob.getRNG()
                .setSeed(i * 317L);
            mob.attackEntityFrom(DamageSource.causePlayerDamage(player), 10);
            int count = 0;
            for (EntityItem item : mob.capturedDrops) {
                t.check(
                    item.getEntityItem()
                        .getItem() == MMItems.LUMINOUS_JELLY,
                    "wrong drop");
                count += item.getEntityItem().stackSize;
                item.setDead();
            }
            t.check(count <= maximum, "too much jelly");
            seen |= 1 << count;
        }
        return seen;
    }
}
