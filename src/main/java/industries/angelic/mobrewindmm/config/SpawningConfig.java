package industries.angelic.mobrewindmm.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "spawning", configSubDirectory = MobRewindMM.MODID)
public final class SpawningConfig {

    @Config.Ignore
    private static final String HELP = " One biome name per line. Keep @default to add to the normal biomes or remove it to replace them.";

    @Config.Comment("Biomes for Lanterns." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] lanternBiomes = { "@default" };

    @Config.Comment("Biomes for Grottols." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] grottolBiomes = { "@default" };

    @Config.Comment("Biomes for Nagas." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] nagaBiomes = { "@default" };

    @Config.Comment("Biomes for Elokosa Howlers." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] elokosaBiomes = { "@default" };

    @Config.Comment("Biomes for Umvuthana patrols." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] patrolBiomes = { "@default" };

    @Config.LangKey("mobrewindmm.config.spawning.groveBiomes")
    @Config.Comment("Biomes for Umvuthana groves in new chunks. The default is SAVANNA." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] groveBiomes = { "@default" };

    @Config.Comment("Biomes for Frostmaw sites in new chunks." + HELP)
    @Config.DefaultStringList({ "@default" })
    @Config.RequiresMcRestart
    public static String[] frostmawBiomes = { "@default" };

    private SpawningConfig() {}

    // Run on the shared Forge config before GTNHLib reads the spawning category.
    public static void migrateGroveBiomes(Configuration config) {
        if (!config.hasKey("savanna", "extraGroveBiomes")) return;
        Property extra = config.getCategory("savanna")
            .remove("extraGroveBiomes");
        Property current = config.get("spawning", "groveBiomes", new String[] { "@default" });
        List<String> biomes = new ArrayList<>(Arrays.asList(current.getStringList()));
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String biome : biomes) names.add(biome.trim());
        // The legacy extras were part of @default, so a strict list already excluded them.
        if (!names.contains("@default")) return;
        for (String biome : extra.getStringList()) {
            String name = biome.trim();
            if (!name.isEmpty() && names.add(name)) biomes.add(name);
        }
        current.setValues(biomes.toArray(new String[0]));
    }
}
