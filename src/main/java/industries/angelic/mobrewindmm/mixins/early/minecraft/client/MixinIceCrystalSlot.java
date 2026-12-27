package industries.angelic.mobrewindmm.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import industries.angelic.mobrewindmm.common.item.IceCrystal;

@Mixin(NetHandlerPlayClient.class)
public abstract class MixinIceCrystalSlot {

    // Both item use and the equip animation track the selected stack by identity.
    @ModifyArg(
        method = "handleSetSlot",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/inventory/Container;putStackInSlot(ILnet/minecraft/item/ItemStack;)V",
            ordinal = 0),
        index = 1)
    private ItemStack mm$syncCharge(int slot, ItemStack update) {
        if (update == null || !(update.getItem() instanceof IceCrystal)) return update;
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (slot != 36 + player.inventory.currentItem) return update;
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != update.getItem()
            || held.stackSize != update.stackSize
            || !ItemStack.areItemStackTagsEqual(held, update)) return update;
        held.setItemDamage(update.getItemDamage());
        return held;
    }
}
