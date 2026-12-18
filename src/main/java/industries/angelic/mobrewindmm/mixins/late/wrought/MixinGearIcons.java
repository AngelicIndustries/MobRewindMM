package industries.angelic.mobrewindmm.mixins.late.wrought;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.bobmowzie.mowziesmobs.server.item.ItemWroughtAxe;
import com.bobmowzie.mowziesmobs.server.item.ItemWroughtHelm;

@Mixin(value = { ItemWroughtHelm.class, ItemWroughtAxe.class }, remap = false)
public abstract class MixinGearIcons extends Item {

    @Inject(method = { "registerIcons", "func_94581_a" }, at = @At("RETURN"))
    private void mm$icons(IIconRegister registry, CallbackInfo ci) {
        itemIcon = registry.registerIcon(
            (Object) this instanceof ItemWroughtAxe ? "mobrewindmm:wrought_axe_icon"
                : "mobrewindmm:wrought_helmet_icon");
    }
}
