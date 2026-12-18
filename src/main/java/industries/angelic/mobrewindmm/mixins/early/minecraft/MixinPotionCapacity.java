package industries.angelic.mobrewindmm.mixins.early.minecraft;

import java.util.Arrays;

import net.minecraft.potion.Potion;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Potion.class)
public abstract class MixinPotionCapacity {

    @Shadow
    @Mutable
    @Final
    public static Potion[] potionTypes;

    // The configurable MM effects use IDs up to 127. Larger tables belong to other mods.
    @Inject(method = "<clinit>", at = @At("TAIL"), require = 1)
    private static void mobrewindmm$expandTable(CallbackInfo ci) {
        if (potionTypes.length < 128) potionTypes = Arrays.copyOf(potionTypes, 128);
    }
}
