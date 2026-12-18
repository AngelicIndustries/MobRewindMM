package industries.angelic.mobrewindmm.common;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityElokosa;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;
import industries.angelic.mobrewindmm.config.MMConfig;
import industries.angelic.mobrewindmm.config.MobConfig;

/** Keep registrations intact so saves and inventories remain readable with any combination of switches. */
public final class DisabledMobs {

    private final Item egg = GameRegistry.findItem("mowziesmobs", "spawnEgg");
    private final Item seed = GameRegistry.findItem("mowziesmobs", "foliaathseed");
    private final Set<Integer> eggIds = new HashSet<>();
    private final Set<Class<?>> types = new HashSet<>();
    private final Map<Chunk, List<NBTTagCompound>> saved = new WeakHashMap<>();

    private DisabledMobs() {}

    public static boolean blocksModern(Class<?> type) {
        if (type == EntityLantern.class) return !MobConfig.lantern;
        if (type == EntityGrottol.class) return !MobConfig.grottol;
        if (type == EntityNaga.class) return !MobConfig.naga;
        if (type == EntityFrostmaw.class) return !MobConfig.frostmaw;
        if (EntityElokosa.class.isAssignableFrom(type)) return !MobConfig.elokosa;
        return Umvuthana.class.isAssignableFrom(type) && !MobConfig.umvuthana;
    }

    public static void install() {
        DisabledMobs filter = new DisabledMobs();
        // Include subclasses such as the Howler and every kind of mask follower.
        for (Object value : EntityList.stringToClassMapping.values()) {
            Class<?> type = (Class<?>) value;
            if (type != null && blocksModern(type)) filter.types.add(type);
        }
        if (Loader.isModLoaded("mowziesmobs")) {
            if (MMConfig.disableBarakoa)
                filter.legacy("TribesmanHunter", "TribesmanElite", "TribesmanVillager", "TribeLeader");
            if (!MobConfig.foliaath) filter.legacy("Foliaath", "BabyFoliaath");
            if (!MobConfig.wroughtnaut) filter.legacy("FerrousWroughtnaut");
        }
        if (filter.types.isEmpty()) return;
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (biome == null) continue;
            for (EnumCreatureType kind : EnumCreatureType.values()) {
                List<BiomeGenBase.SpawnListEntry> entries = biome.getSpawnableList(kind);
                if (entries == null) continue;
                // Some biomes return read-only lists for unused creature types.
                Iterator<BiomeGenBase.SpawnListEntry> it = entries.iterator();
                while (it.hasNext()) if (filter.types.contains(it.next().entityClass)) it.remove();
            }
        }
        MinecraftForge.EVENT_BUS.register(filter);
        MobRewindMM.LOG.info("Disabled {} mob types", filter.types.size());
    }

    private void legacy(String... names) {
        for (String name : names) {
            Class<?> type = (Class<?>) EntityList.stringToClassMapping.get("mowziesmobs." + name);
            if (type == null) {
                MobRewindMM.LOG.warn("Missing legacy entity mowziesmobs.{}", name);
                continue;
            }
            types.add(type);
            EntityRegistry.EntityRegistration entry = EntityRegistry.instance()
                .lookupModSpawn(type.asSubclass(Entity.class), false);
            if (entry != null) eggIds.add(entry.getModEntityId());
        }
    }

    // Legacy eggs and seeds consume themselves even if the server cancels the join.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onUseItem(PlayerInteractEvent event) {
        if (event.world.isRemote || event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) return;
        ItemStack held = event.entityPlayer.getHeldItem();
        if (held == null) return;
        if (held.getItem() == egg && eggIds.contains(held.getItemDamage())
            || held.getItem() == seed && !MobConfig.foliaath) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (!event.world.isRemote && types.contains(event.entity.getClass())) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onJoin(EntityJoinWorldEvent event) {
        if (event.world.isRemote || !types.contains(event.entity.getClass())) return;
        event.setCanceled(true);
        // World.spawnEntityInWorld ignores cancellation for forced spawns.
        if (event.entity.forceSpawn && !event.entity.addedToChunk) event.entity.setDead();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onLoad(ChunkEvent.Load event) {
        if (event.world.isRemote) return;
        Chunk chunk = event.getChunk();
        // Forge still leaves cancelled joins in the chunk's collision lists. Keep the NBT instead.
        for (List<?> section : chunk.entityLists) {
            Iterator<?> it = section.iterator();
            while (it.hasNext()) {
                Entity mob = (Entity) it.next();
                if (!types.contains(mob.getClass())) continue;
                NBTTagCompound tag = new NBTTagCompound();
                if (mob.writeMountToNBT(tag)) {
                    // Riders and mounts are saved separately by the chunk once detached.
                    tag.removeTag("Riding");
                    if (mob.ridingEntity != null) mob.mountEntity(null);
                    if (mob.riddenByEntity != null) mob.riddenByEntity.mountEntity(null);
                    saved.computeIfAbsent(chunk, key -> new ArrayList<>())
                        .add(tag);
                }
                mob.addedToChunk = false;
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public void onSave(ChunkDataEvent.Save event) {
        if (event.world.isRemote) return;
        List<NBTTagCompound> parked = saved.get(event.getChunk());
        if (parked == null) return;
        // Vanilla creates a fresh Level.Entities list on every save, including the final unload save.
        NBTTagCompound level = event.getData()
            .getCompoundTag("Level");
        NBTTagList entities = level.getTagList("Entities", 10);
        for (NBTTagCompound tag : parked) entities.appendTag(tag.copy());
        level.setTag("Entities", entities);
    }
}
