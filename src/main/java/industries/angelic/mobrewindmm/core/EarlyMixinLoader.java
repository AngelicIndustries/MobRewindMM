package industries.angelic.mobrewindmm.core;

import java.util.ArrayList;
import java.util.Arrays;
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
        List<String> mixins = new ArrayList<>();
        mixins.add("minecraft.MixinPotionEffects");
        if (FMLLaunchHandler.side()
            .isClient())
            mixins.addAll(
                Arrays.asList(
                    "minecraft.client.MixinFrozenLook",
                    "minecraft.client.MixinAxePose",
                    "minecraft.client.MixinIceCrystalSlot",
                    "minecraft.client.MixinFrozenMovement"));
        return mixins;
    }
}
