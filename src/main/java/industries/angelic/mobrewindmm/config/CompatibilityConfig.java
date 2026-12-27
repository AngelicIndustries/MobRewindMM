package industries.angelic.mobrewindmm.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewindmm.MobRewindMM;

@Config(modid = MobRewindMM.MODID, category = "compatibility", configSubDirectory = MobRewindMM.MODID)
public final class CompatibilityConfig {

    @Config.Comment("Treat Solar Beam hits on Thaumic Concilium's Quicksilver Elementals as fire damage.")
    @Config.DefaultBoolean(true)
    public static boolean solarBeamQuicksilver = true;

    private CompatibilityConfig() {}
}
