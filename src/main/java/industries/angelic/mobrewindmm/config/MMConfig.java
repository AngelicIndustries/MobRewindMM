package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "savanna", configSubDirectory = MobRewindMM.MODID)
public final class MMConfig {

    @Config.Comment("Disable legacy Barakoa hunters, elites, villagers and Barako, including eggs and summons. Saved mobs return when re-enabled. Leaves masks and modern mobs alone.")
    @Config.DefaultBoolean(false)
    @Config.RequiresMcRestart
    public static boolean disableBarakoa;

    private MMConfig() {}
}
