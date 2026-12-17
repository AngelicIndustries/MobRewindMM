package industries.angelic.mobrewindmm.compat;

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

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.mobrewindmm.MobRewindMM;

/** Keep the four legacy registrations intact so worlds remain readable with either setting. */
public final class LegacyBarakoa {

    private final Item egg = GameRegistry.findItem("mowziesmobs", "spawnEgg");
    private final Set<Integer> eggIds = new HashSet<>();
    private final Set<Class<?>> types = new HashSet<>();
    private final Map<Chunk, List<NBTTagCompound>> saved = new WeakHashMap<>();

    private LegacyBarakoa() {}

    public static void install() {
        LegacyBarakoa filter = new LegacyBarakoa();
        for (String name : new String[] { "TribesmanHunter", "TribesmanElite", "TribesmanVillager", "TribeLeader" }) {
            Class<?> type = (Class<?>) EntityList.stringToClassMapping.get("mowziesmobs." + name);
            if (type == null) {
                MobRewindMM.LOG.warn("Missing legacy entity mowziesmobs.{}", name);
                continue;
            }
            filter.types.add(type);
            EntityRegistry.EntityRegistration entry = EntityRegistry.instance()
                .lookupModSpawn(type.asSubclass(Entity.class), false);
            if (entry != null) filter.eggIds.add(entry.getModEntityId());
        }
        if (filter.types.isEmpty()) return;
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (biome == null) continue;
            List<BiomeGenBase.SpawnListEntry> monsters = biome.getSpawnableList(EnumCreatureType.monster);
            if (monsters != null) monsters.removeIf(entry -> filter.types.contains(entry.entityClass));
        }
        MinecraftForge.EVENT_BUS.register(filter);
        MobRewindMM.LOG.info("Disabled {} legacy Barakoa types", filter.types.size());
    }

    // The legacy egg consumes itself even if the server cancels the join.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onUseEgg(PlayerInteractEvent event) {
        if (event.world.isRemote || event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) return;
        ItemStack held = event.entityPlayer.getHeldItem();
        if (held != null && held.getItem() == egg && eggIds.contains(held.getItemDamage())) event.setCanceled(true);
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
