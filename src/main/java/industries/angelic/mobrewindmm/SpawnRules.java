package industries.angelic.mobrewindmm;

import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

import cpw.mods.fml.common.registry.EntityRegistry;
import industries.angelic.mobrewindmm.common.entity.EntityElokosaHowler;
import industries.angelic.mobrewindmm.common.entity.EntityGrottol;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;
import industries.angelic.mobrewindmm.common.entity.EntityNaga;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;

/** Bind Behavioral's optional spawn API once. Older snapshots keep the original spawn rules. */
public final class SpawnRules {

    private static Function<Class<?>, Predicate<EntityLiving>> overrides = type -> null;

    private static BiPredicate<EntityLiving, Boolean> dimensions = (mob, original) -> original;

    private SpawnRules() {}

    @SuppressWarnings("unchecked")
    public static void load() {
        try {
            Class<?> api = Class.forName("industries.angelic.behavioral.entity.NaturalSpawns");
            overrides = (Function<Class<?>, Predicate<EntityLiving>>) api
                .getMethod("configure", String.class, Class[].class, Class[].class, Class[].class)
                .invoke(
                    null,
                    "mobrewindmm",
                    new Class<?>[] { EntityElokosaHowler.class, EntityNaga.class, EntityLantern.class,
                        EntityGrottol.class, Umvuthana.Raptor.class },
                    new Class<?>[] {},
                    new Class<?>[] {});
            try {
                dimensions = (BiPredicate<EntityLiving, Boolean>) api.getMethod("dimensionRule")
                    .invoke(null);
            } catch (NoSuchMethodException older) {
                // Height-only profiles retain the original dimension checks.
            }
        } catch (ClassNotFoundException older) {
            // Behavioral releases predating spawn profiles.
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot configure mobrewindmm natural spawning", e);
        }
    }

    public static boolean builtin(Class<?> type) {
        return overrides.apply(type) == null;
    }

    public static boolean allowsDimension(EntityLiving mob, boolean original) {
        return dimensions.test(mob, original);
    }

    public static boolean accepts(EntityLiving mob) {
        return overrides.apply(mob.getClass())
            .test(mob);
    }

    public static void addSpawn(Class<? extends EntityLiving> type, int weight, int min, int max, EnumCreatureType kind,
        BiomeGenBase... biomes) {
        if (builtin(type)) EntityRegistry.addSpawn(type, weight, min, max, kind, biomes);
    }
}
