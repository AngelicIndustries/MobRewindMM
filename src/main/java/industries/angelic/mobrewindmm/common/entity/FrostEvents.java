package industries.angelic.mobrewindmm.common.entity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;
import net.minecraftforge.event.world.BlockEvent;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewindmm.compat.UralteZauberStatues;
import industries.angelic.mobrewindmm.config.FrostmawConfig;

public final class FrostEvents {

    private static final String COLD = "mobrewindmm.Chill", UNTIL = "mobrewindmm.Decay", KEY = "mobrewindmm_ice";
    private static final boolean STATUES = Loader.isModLoaded("uraltezauber");

    public static boolean frozen(EntityLivingBase entity) {
        return STATUES ? UralteZauberStatues.frozen(entity) : ownFreeze(entity);
    }

    public static boolean ownFreeze(EntityLivingBase entity) {
        return !STATUES && EntityFrozen.find(entity) != null;
    }

    static void chill(EntityLivingBase entity, float damage, float amount) {
        if (entity instanceof EntityFrostmaw || entity instanceof EntityDragon
            || entity instanceof EntitySnowman
            || STATUES && frozen(entity)) return;
        if (!entity.attackEntityFrom(new DamageSource("mobrewindmm.freeze").setDamageBypassesArmor(), damage)
            || !entity.isEntityAlive()
            || frozen(entity)
            || entity.isBurning()) return;
        NBTTagCompound tag = entity.getEntityData();
        float cold = tag.getFloat(COLD) + amount;
        if (cold >= 1) {
            clear(entity);
            if (STATUES) UralteZauberStatues.freeze(entity);
            else EntityFrozen.apply(entity);
        } else {
            tag.setFloat(COLD, cold);
            tag.setLong(UNTIL, entity.worldObj.getTotalWorldTime() + 10);
        }
    }

    private static void clear(EntityLivingBase entity) {
        if (STATUES) UralteZauberStatues.thaw(entity);
        else {
            EntityFrozen existing = EntityFrozen.find(entity);
            if (existing != null) existing.setDead();
        }
        entity.getEntityData()
            .removeTag(COLD);
        entity.getEntityData()
            .removeTag(UNTIL);
    }

    @SubscribeEvent
    public void tick(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.entityLiving;
        if (entity.worldObj.isRemote) return;
        NBTTagCompound tag = entity.getEntityData();
        float cold = tag.getFloat(COLD);
        if (cold > 0) {
            if (entity.worldObj.getTotalWorldTime() > tag.getLong(UNTIL)) cold -= 0.1F;
            if (cold <= 0 || entity.isBurning()) clear(entity);
            else {
                tag.setFloat(COLD, cold);
                entity.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 9, (int) (cold * 5 + 1), true));
            }
        }
    }

    // UZ cancels incoming damage to statues before normal attack handlers run.
    @SubscribeEvent(receiveCanceled = true)
    public void fire(LivingAttackEvent e) {
        if (e.source.isFireDamage() && (!e.isCanceled() || STATUES)) clear(e.entityLiving);
    }

    @SubscribeEvent
    public void attack(LivingAttackEvent e) {
        if (e.source.getSourceOfDamage() instanceof EntityLivingBase
            && ownFreeze((EntityLivingBase) e.source.getSourceOfDamage())) e.setCanceled(true);
    }

    @SubscribeEvent
    public void click(PlayerInteractEvent e) {
        if (ownFreeze(e.entityPlayer)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void interact(EntityInteractEvent e) {
        if (ownFreeze(e.entityPlayer)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent e) {
        if (ownFreeze(e.entityPlayer)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void use(PlayerUseItemEvent.Start e) {
        if (ownFreeze(e.entityPlayer)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void dig(BlockEvent.BreakEvent e) {
        if (e.getPlayer() != null && ownFreeze(e.getPlayer())) e.setCanceled(true);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        clear(e.player);
    }

    @SubscribeEvent
    public void travel(PlayerEvent.PlayerChangedDimensionEvent e) {
        clear(e.player);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        EntityPlayer player = e.player;
        clear(player);
        if (player.worldObj.isRemote || !FrostmawConfig.resetHealthWhenRespawn) return;
        for (EntityFrostmaw boss : player.worldObj
            .getEntitiesWithinAABB(EntityFrostmaw.class, player.boundingBox.expand(40, 40, 40))) {
            if (boss.isEntityAlive() && boss.getDistanceSqToEntity(player) <= 1600) boss.setHealth(boss.getMaxHealth());
        }
    }

    // Keep thaw deadlines in dimension data. Never load a chunk or overwrite a replacement block.
    public static final class Thaws extends WorldSavedData {

        private final List<NBTTagCompound> entries = new ArrayList<>();

        public Thaws(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            NBTTagList list = tag.getTagList("Thaws", 10);
            for (int i = 0; i < list.tagCount(); i++) entries.add(list.getCompoundTagAt(i));
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            NBTTagList list = new NBTTagList();
            for (NBTTagCompound entry : entries) list.appendTag(entry);
            tag.setTag("Thaws", list);
        }
    }

    private static Thaws thaws(World world) {
        Thaws thaws = (Thaws) world.perWorldStorage.loadData(Thaws.class, KEY);
        if (thaws == null) {
            thaws = new Thaws(KEY);
            world.perWorldStorage.setData(KEY, thaws);
        }
        return thaws;
    }

    static void ice(World world, int x, int y, int z) {
        if (world.isRemote) return;
        net.minecraft.block.Block block = world.getBlock(x, y, z);
        if (block != Blocks.water && block != Blocks.flowing_water) return;
        Thaws thaws = thaws(world);
        NBTTagCompound entry = new NBTTagCompound();
        entry.setBoolean("Flow", block == Blocks.flowing_water);
        entry.setIntArray("Pos", new int[] { x, y, z, world.getBlockMetadata(x, y, z) });
        entry.setLong("At", world.getTotalWorldTime() + 140);
        if (world.setBlock(x, y, z, Blocks.ice, 0, 3)) {
            thaws.entries.add(entry);
            thaws.markDirty();
        }
    }

    @SubscribeEvent
    public void thaw(TickEvent.WorldTickEvent e) {
        World world = e.world;
        if (world.isRemote || e.phase != TickEvent.Phase.END) return;
        Thaws thaws = thaws(world);
        Iterator<NBTTagCompound> iterator = thaws.entries.iterator();
        while (iterator.hasNext()) {
            NBTTagCompound entry = iterator.next();
            if (world.getTotalWorldTime() < entry.getLong("At")) continue;
            int[] p = entry.getIntArray("Pos");
            if (!world.blockExists(p[0], p[1], p[2])) continue;
            if (world.getBlock(p[0], p[1], p[2]) == Blocks.ice) world
                .setBlock(p[0], p[1], p[2], entry.getBoolean("Flow") ? Blocks.flowing_water : Blocks.water, p[3], 3);
            iterator.remove();
            thaws.markDirty();
        }
    }
}
