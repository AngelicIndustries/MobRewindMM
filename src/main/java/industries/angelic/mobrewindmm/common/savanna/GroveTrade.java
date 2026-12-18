package industries.angelic.mobrewindmm.common.savanna;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.IGuiHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.item.MoonPaw;
import industries.angelic.mobrewindmm.config.MMConfig;

public final class GroveTrade extends Container {

    public final Umvuthana trader;
    public final ItemStack price, reward;
    public final boolean chief, refill;
    private final InventoryBasic deposit = new InventoryBasic("mobrewindmm.offer", false, 1);
    private final int quote;
    private boolean closed;

    static void open(Umvuthana mob, EntityPlayer p) {
        if (mob.customer != null || mob.action() != Umvuthana.Act.IDLE) return;
        if (mob.resident() && Trades.get(mob.offer) == null) Trades.roll(mob);
        int quote = mob instanceof Umvuthi boss ? (boss.paid(p) ? 0 : MMConfig.goldBlocks) : mob.offer;
        p.openGui(MobRewindMM.instance, 0, mob.worldObj, mob.getEntityId(), quote, 0);
    }

    public static final class Handler implements IGuiHandler {

        @Override
        public Object getServerGuiElement(int id, EntityPlayer p, World w, int entity, int quote, int ignored) {
            if (id != 0 || !(w.getEntityByID(entity) instanceof Umvuthana u)
                || u.customer != null
                || (!u.resident() && !u.boss())) return null;
            GroveTrade deal = new GroveTrade(p, u, quote);
            if (!deal.canInteractWith(p)) return null;
            u.customer = p;
            return deal;
        }

        @Override
        public Object getClientGuiElement(int id, EntityPlayer p, World w, int entity, int quote, int ignored) {
            if (id != 0 || !(w.getEntityByID(entity) instanceof Umvuthana u)) return null;
            return new industries.angelic.mobrewindmm.client.GroveScreen(new GroveTrade(p, u, quote));
        }
    }

    GroveTrade(EntityPlayer p, Umvuthana u, int quote) {
        this.quote = quote;
        trader = u;
        chief = u.boss();
        refill = chief && quote == 0;
        if (chief) {
            price = refill ? null : new ItemStack(Blocks.gold_block, quote);
            reward = new ItemStack(GameRegistry.findItem("mobrewindmm", "grant_suns_blessing"));
        } else {
            Trades.Offer offer = Trades.get(quote);
            price = offer == null ? null : offer.cost.copy();
            reward = offer == null ? null : offer.reward.copy();
        }
        if (!refill) addSlotToContainer(new Slot(deposit, 0, chief ? 69 : 80, 54) {

            @Override
            public boolean isItemValid(ItemStack s) {
                return price != null && price.isItemEqual(s);
            }
        });
        for (int i = 0; i < 36; i++) addSlotToContainer(
            new Slot(p.inventory, (9 + i) % 36, 8 + 18 * (i % 9), i >= 27 ? 142 : 84 + 18 * (i / 9)));
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (closed || p.worldObj != trader.worldObj
            || !p.isEntityAlive()
            || !trader.isEntityAlive()
            || trader.getDistanceSqToEntity(p) > 64
            || !Masks.disguised(p)
            || trader.getAttackTarget() != null
            || trader.action() != Umvuthana.Act.IDLE
            || !trader.canEntityBeSeen(p)) return false;
        if (trader.worldObj.isRemote) return true;
        if (trader.customer != null && trader.customer != p) return false;
        if (trader instanceof Umvuthi boss)
            return !Blessing.legacy(p) && !MoonPaw.eclipsed(p) && quote == (boss.paid(p) ? 0 : MMConfig.goldBlocks);
        return trader.resident() && reward != null && trader.offer == quote;
    }

    public boolean funded() {
        ItemStack stack = deposit.getStackInSlot(0);
        return refill
            || stack != null && price != null && price.isItemEqual(stack) && stack.stackSize >= price.stackSize;
    }

    // The vanilla container button packet identifies the player's active window.
    @Override
    public boolean enchantItem(EntityPlayer p, int button) {
        if (button != 0 || p.worldObj.isRemote
            || trader.customer != p
            || p.openContainer != this
            || !canInteractWith(p)
            || !funded()) return false;
        if (!refill) deposit.decrStackSize(0, price.stackSize);
        if (trader instanceof Umvuthi boss) boss.bless(p);
        else {
            ItemStack result = reward.copy();
            if (!p.inventory.addItemStackToInventory(result)) p.dropPlayerItemWithRandomChoice(result, false);
            trader.playSound("random.orb", .6F, 1);
        }
        detectAndSendChanges();
        return true;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int i) {
        if (refill || i < 0 || i >= inventorySlots.size()) return null;
        Slot slot = getSlot(i);
        if (!slot.getHasStack()) return null;
        ItemStack s = slot.getStack(), original = s.copy();
        if (i == 0) {
            if (!mergeItemStack(s, 1, inventorySlots.size(), true)) return null;
        } else if (!getSlot(0).isItemValid(s) || !mergeItemStack(s, 0, 1, false)) return null;
        if (s.stackSize == 0) slot.putStack(null);
        else slot.onSlotChanged();
        return original;
    }

    @Override
    public void onContainerClosed(EntityPlayer p) {
        super.onContainerClosed(p);
        if (closed) return;
        closed = true;
        if (trader.customer == p) trader.customer = null;
        if (!p.worldObj.isRemote) {
            ItemStack rest = deposit.getStackInSlotOnClosing(0);
            if (rest != null && !p.inventory.addItemStackToInventory(rest))
                p.dropPlayerItemWithRandomChoice(rest, false);
        }
    }
}
