package industries.angelic.mobrewindmm.common.item;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewindmm.common.PawUse;
import industries.angelic.mobrewindmm.config.ElokosaConfig;

public final class MoonPaw extends Item {

    private static final String HELD = "mobrewindmm.EclipsedEffects", READY = "mobrewindmm.PawsReady";
    private static final String[] NAMES = { "full", "gibbous", "half", "crescent", "new" };
    private static final MoonPaw[] PAWS = new MoonPaw[5];
    private static Potion eclipse, fragility;
    private final int phase;
    private final Potion effect;
    @SideOnly(Side.CLIENT)
    private IIcon closed;

    public static void register() {
        fragility = new Curse(ElokosaConfig.fragilityPotionId, 10874950, "fragility");
        eclipse = new Curse(ElokosaConfig.eclipsePotionId, 0xf0f0f0, "eclipsed");
        Potion[] effects = { Potion.weakness, Potion.moveSlowdown, Potion.digSlowdown, fragility, eclipse };
        for (int i = 0; i < effects.length; i++) {
            PAWS[i] = new MoonPaw(i, effects[i]);
            GameRegistry.registerItem(PAWS[i], "elokosa_paw_" + NAMES[i]);
        }
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    private static final class Curse extends Potion {

        private static int available(int id) {
            if (id >= potionTypes.length || potionTypes[id] != null) throw new IllegalStateException(
                "Potion " + id + " unavailable. Change the Elokosa potion IDs in mobrewindmm.cfg.");
            return id;
        }

        Curse(int id, int color, String key) {
            super(available(id), true, color);
            setPotionName("potion.mobrewindmm." + key);
        }
    }

    private MoonPaw(int phase, Potion effect) {
        this.phase = phase;
        this.effect = effect;
        setUnlocalizedName("mobrewindmm.elokosa_paw_" + NAMES[phase]);
        setTextureName("mobrewindmm:monkey_paw_" + NAMES[phase]);
        setCreativeTab(CreativeTabs.tabCombat);
        setMaxStackSize(1);
        setMaxDamage(ElokosaConfig.numberOfUses);
    }

    public static MoonPaw drop(boolean night, int moon) {
        if (!night) return PAWS[4];
        return moon == 4 ? null : PAWS[Math.min(moon, 8 - moon)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister icons) {
        super.registerIcons(icons);
        closed = icons.registerIcon("mobrewindmm:monkey_paw_" + (phase == 4 ? "new_" : "") + "closed");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        EntityPlayer p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        return p != null && cooling(p) ? closed : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer p, List<String> lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal(effect.getName()));
        if (phase >= 3) lines.add(StatCollector.translateToLocal(effect.getName() + ".tip"));
    }

    private static boolean cooling(EntityPlayer p) {
        return !p.capabilities.isCreativeMode && p.worldObj.getTotalWorldTime() < p.getEntityData()
            .getLong(READY);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (cooling(player)) return stack;
        if (!player.capabilities.isCreativeMode) player.getEntityData()
            .setLong(READY, world.getTotalWorldTime() + ElokosaConfig.cooldown);
        if (world.isRemote) return stack;
        PawUse.send(player, phase);
        world.playSoundAtEntity(player, "mobrewindmm:elokosa.paw", 1, 1.15F - .06F * phase);
        for (EntityLivingBase e : world
            .getEntitiesWithinAABB(EntityLivingBase.class, player.boundingBox.expand(10, 10, 10))) {
            if (e != player && e.isEntityAlive() && player.getDistanceSqToEntity(e) <= 100)
                e.addPotionEffect(new PotionEffect(effect.id, ElokosaConfig.effectDuration));
        }
        if (!player.capabilities.isCreativeMode) {
            if (stack.getItemDamage() + 1 >= stack.getMaxDamage()) {
                player.renderBrokenItemStack(stack);
                stack.stackSize--;
            } else stack.damageItem(1, player);
        }
        return stack;
    }

    public static boolean eclipsed(EntityLivingBase e) {
        return eclipse != null && e.isPotionActive(eclipse);
    }

    /** Keep original effect compounds so modded fields and full durations survive a save. */
    public static boolean suppress(EntityLivingBase e, PotionEffect incoming) {
        if (eclipse == null || e.worldObj == null || e.worldObj.isRemote) return false;
        if (incoming.getPotionID() != eclipse.id) return eclipsed(e) && e.getActivePotionEffect(eclipse)
            .getDuration() > 1;
        if (eclipsed(e) || !e.isPotionApplicable(incoming)) return false;
        NBTTagList held = e.getEntityData()
            .getTagList(HELD, 10);
        for (PotionEffect active : new ArrayList<PotionEffect>(e.getActivePotionEffects())) {
            held.appendTag(active.writeCustomPotionEffectToNBT(new NBTTagCompound()));
            e.removePotionEffect(active.getPotionID());
        }
        if (held.tagCount() > 0) e.getEntityData()
            .setTag(HELD, held);
        return false;
    }

    public static final class Events {

        @SubscribeEvent
        public void restore(LivingEvent.LivingUpdateEvent event) {
            EntityLivingBase e = event.entityLiving;
            if (e.worldObj.isRemote || !e.getEntityData()
                .hasKey(HELD) || eclipsed(e) || !e.isEntityAlive()) return;
            NBTTagList effects = e.getEntityData()
                .getTagList(HELD, 10);
            e.getEntityData()
                .removeTag(HELD);
            for (int i = 0; i < effects.tagCount(); i++) {
                PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(effects.getCompoundTagAt(i));
                if (effect != null) e.addPotionEffect(effect);
            }
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent event) {
            PotionEffect curse = event.entityLiving.getActivePotionEffect(fragility);
            if (curse != null && event.source != DamageSource.outOfWorld)
                event.ammount *= 1 + .2F * (curse.getAmplifier() + 1);
        }
    }
}
