package industries.angelic.mobrewindmm.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@LateMixin
@IFMLLoadingPlugin.MCVersion("1.7.10")
public final class LateMixinLoader implements ILateMixinLoader {

    public String getMixinConfig() {
        return "mixins.mobrewindmm.late.json";
    }

    public List<String> getMixins(Set<String> mods) {
        if (!mods.contains("mowziesmobs")) return Collections.emptyList();
        List<String> mixins = new ArrayList<>(
            Arrays.asList(
                "wrought.MixinWroughtChamber",
                "wrought.MixinWroughtnaut",
                "wrought.MixinAxe",
                "wrought.MixinHelm"));
        if (FMLLaunchHandler.side()
            .isClient()) mixins.addAll(Arrays.asList("wrought.MixinHelmClient", "wrought.MixinGearIcons"));
        return mixins;
    }
}
