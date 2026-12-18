package industries.angelic.mobrewindmm.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import industries.angelic.angellib.core.AngelEarlyMixinLoader;

@IFMLLoadingPlugin.MCVersion("1.7.10")
public final class EarlyMixinLoader extends AngelEarlyMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.mobrewindmm.early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        if (!FMLLaunchHandler.side()
            .isClient()) return Collections.singletonList("minecraft.MixinEclipse");
        return Arrays.asList(
            "minecraft.MixinEclipse",
            "minecraft.client.MixinFrozenLook",
            "minecraft.client.MixinAxePose",
            "minecraft.client.MixinFrozenMovement");
    }
}
