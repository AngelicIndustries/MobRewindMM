package industries.angelic.mobrewindmm.common.savanna;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.client.MaskArmor;
import industries.angelic.mobrewindmm.config.MMConfig;
import industries.angelic.mobrewindmm.config.MobConfig;

public final class Masks extends com.geckolib.animatable.GeoArmorItem {

    public static final String[] NAMES = { "fury", "fear", "rage", "bliss", "misery", "faith" };
    private static final Potion[] POWERS = { Potion.damageBoost, Potion.moveSpeed, Potion.digSpeed, Potion.jump,
        Potion.resistance, Potion.potionTypes[21] };
    public static final Masks[] ITEMS = new Masks[6];
    public static final Masks VISAGE = new Masks(-1);
    private static final Map<Item, Integer> LEGACY = new IdentityHashMap<>();
    public final int kind;

    private Masks(int kind) {
        super(kind < 0 ? ArmorMaterial.GOLD : ArmorMaterial.CLOTH, 0, 0);
        this.kind = kind;
        String id = kind < 0 ? "sol_visage" : "umvuthana_mask_" + NAMES[kind];
        setUnlocalizedName("mobrewindmm." + id);
        setTextureName("mobrewindmm:" + id + (kind < 0 ? "" : "_icon"));
        setCreativeTab(CreativeTabs.tabCombat);
    }

    @SideOnly(Side.CLIENT)
    private MaskArmor armor;

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase wearer, ItemStack stack, int slot) {
        ModelBiped model = super.getArmorModel(wearer, stack, slot);
        if (model == null) return null;
        if (armor == null) armor = new MaskArmor(model);
        return armor;
    }

    @Override
    public int getColor(ItemStack stack) {
        return -1;
    }

    @Override
    public boolean hasColor(ItemStack stack) {
        return false;
    }

    static void register() {
        GameRegistry.registerItem(VISAGE, "sol_visage");
        for (int i = 0; i < 6; i++) GameRegistry.registerItem(ITEMS[i] = new Masks(i), "umvuthana_mask_" + NAMES[i]);
        MinecraftForge.EVENT_BUS.register(VISAGE);
    }

    static void legacy() {
        for (int i = 0; i < 5; i++) {
            Item item = GameRegistry.findItem("mowziesmobs", "barakoaMask" + (i + 1));
            if (item != null) LEGACY.put(item, i);
        }
    }

    public static boolean disguised(EntityPlayer p) {
        ItemStack hat = p.getCurrentArmor(3);
        return hat != null && (hat.getItem() instanceof Masks || LEGACY.containsKey(hat.getItem()));
    }

    @Override
    public void onArmorTick(World w, EntityPlayer p, ItemStack stack) {
        if (w.isRemote || kind < 0) return;
        PotionEffect current = p.getActivePotionEffect(POWERS[kind]);
        if (current == null || current.getDuration() < 10)
            p.addPotionEffect(new PotionEffect(POWERS[kind].id, 40, 0, true));
    }

    @Override
    public void registerControllers(com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar registrar) {}

    private static boolean wearingVisage(EntityPlayer p) {
        return p.getCurrentArmor(3) != null && p.getCurrentArmor(3)
            .getItem() == VISAGE;
    }

    @SubscribeEvent
    public void useOldMask(PlayerInteractEvent ev) {
        // Cancel only on the server. Cancelling the client event suppresses the vanilla use packet.
        if (ev.world.isRemote || ev.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR
            || !ev.entityPlayer.isEntityAlive()
            || !wearingVisage(ev.entityPlayer)) return;
        ItemStack stack = ev.entityPlayer.getHeldItem();
        if (stack == null) return;
        Integer type = LEGACY.get(stack.getItem());
        if (type != null) {
            ev.setCanceled(true);
            summon(ev.entityPlayer, stack, type);
        }
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (kind < 0 || !wearingVisage(p)) return super.onItemRightClick(s, w, p);
        if (!w.isRemote) summon(p, s, kind);
        return s;
    }

    static void summon(EntityPlayer p, ItemStack stack, int type) {
        if (!MobConfig.umvuthana) return;
        World w = p.worldObj;
        Roster roster = Roster.get(w);
        if (roster.count(p.getUniqueID()) >= MMConfig.followerLimit) {
            p.addChatMessage(new ChatComponentTranslation("mobrewindmm.followers.full"));
            return;
        }
        Umvuthana e = type == 5 ? new Umvuthana.Healer(w) : new Umvuthana.Companion(w);
        e.owner = p.getUniqueID();
        e.mask(type);
        e.stored = stack.copy();
        e.stored.stackSize = 1;
        e.consumed = !p.capabilities.isCreativeMode;
        e.ranged = type != 0 && type != 5 && w.rand.nextInt(3) == 0;
        e.setHealth(
            Math.max(.1F, e.getMaxHealth() * (1 - stack.getItemDamage() / (float) Math.max(1, stack.getMaxDamage()))));
        if (stack.hasDisplayName()) e.setCustomNameTag(stack.getDisplayName());
        double angle = Math.toRadians(p.rotationYaw), dx = -Math.sin(angle), dz = Math.cos(angle);
        e.setLocationAndAngles(p.posX + dx, p.posY + 1.5, p.posZ + dz, p.rotationYaw, 0);
        e.motionX = dx * .5;
        e.motionY = .5;
        e.motionZ = dz * .5;
        e.begin(Umvuthana.Act.EMERGE);
        if (!w.spawnEntityInWorld(e)) return;
        roster.add(e);
        if (e.consumed) {
            p.getCurrentArmor(3)
                .damageItem(2, p);
            if (p.getCurrentArmor(3) != null && p.getCurrentArmor(3).stackSize <= 0)
                p.inventory.armorInventory[3] = null;
            if (--stack.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        }
        p.playSound("mobrewindmm:umvuthi.belly", 1.5F, 1);
        p.playSound("mobrewindmm:umvuthana.blowdart", 1.5F, .5F);
    }

    // World-wide roster counts unloaded followers too. Retiring a UUID consumes its recall once.
    public static final class Roster extends WorldSavedData {

        private static final String KEY = "mobrewindmm_followers";
        private NBTTagCompound owners = new NBTTagCompound();

        public Roster(String name) {
            super(name);
        }

        static Roster get(World w) {
            Roster data = (Roster) w.mapStorage.loadData(Roster.class, KEY);
            if (data == null) {
                data = new Roster(KEY);
                w.mapStorage.setData(KEY, data);
            }
            return data;
        }

        int count(UUID player) {
            return owners.getCompoundTag(player.toString())
                .func_150296_c()
                .size();
        }

        void add(Umvuthana mob) {
            String owner = mob.owner.toString();
            NBTTagCompound group = owners.getCompoundTag(owner);
            group.setBoolean(
                mob.getUniqueID()
                    .toString(),
                true);
            owners.setTag(owner, group);
            markDirty();
        }

        boolean retire(Umvuthana mob) {
            String owner = mob.owner.toString(), id = mob.getUniqueID()
                .toString();
            NBTTagCompound group = owners.getCompoundTag(owner);
            if (!group.hasKey(id)) return false;
            group.removeTag(id);
            if (group.hasNoTags()) owners.removeTag(owner);
            markDirty();
            return true;
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            owners = n.getCompoundTag("Owners");
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            n.setTag("Owners", owners);
        }
    }
}
