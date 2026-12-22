package industries.angelic.mobrewindmm.common.item;

import java.util.function.Function;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.behavioral.entity.ItemMobSpawnEgg;
import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.DisabledMobs;

/** MM controls availability and translation keys. Behavioral handles spawning and dispensing. */
public final class MMSpawnEgg extends ItemMobSpawnEgg {

    private final String species;

    public MMSpawnEgg(String species, int shell, int spots, Function<World, ? extends EntityLiving> factory) {
        super(MobRewindMM.MODID, species, shell, spots, factory, () -> available(species));
        this.species = species;
        setUnlocalizedName(MobRewindMM.MODID + ".spawn_egg_" + species);
    }

    public void register() {
        GameRegistry.registerItem(this, "spawn_egg_" + species);
        registerDispenserBehavior();
    }

    private static boolean available(String species) {
        Class<?> type = (Class<?>) EntityList.stringToClassMapping.get(MobRewindMM.MODID + "." + species);
        return type != null && !DisabledMobs.blocksModern(type) && DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182");
    }
}
