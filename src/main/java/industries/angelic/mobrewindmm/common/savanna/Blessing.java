package industries.angelic.mobrewindmm.common.savanna;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import industries.angelic.mobrewindmm.common.item.MoonPaw;
import industries.angelic.mobrewindmm.config.MMConfig;
import io.netty.buffer.ByteBuf;

public final class Blessing extends Item {

    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("mobrewindmm:sun");
    private static final Map<UUID, Integer> REQUESTS = new ConcurrentHashMap<>();
    private static final String READY = "mobrewindmm.sunReady";
    private static Potion power, sunblock;

    private static final class SolarPotion extends Potion {

        private static int slot(int id) {
            if (id >= potionTypes.length || potionTypes[id] != null) throw new IllegalStateException(
                "Potion " + id + " unavailable. Change the savanna IDs in mobrewindmm.cfg.");
            return id;
        }

        SolarPotion(int id, String key) {
            super(slot(id), false, 0xffcd39);
            setPotionName("potion.mobrewindmm." + key);
        }
    }

    Blessing() {
        power = new SolarPotion(MMConfig.blessingPotionId, "suns_blessing");
        sunblock = new SolarPotion(MMConfig.sunblockPotionId, "sunblock");
        CHANNEL.registerMessage(Receive.class, Request.class, 0, Side.SERVER);
        setUnlocalizedName("mobrewindmm.grant_suns_blessing");
        setTextureName("mobrewindmm:grant_suns_blessing");
        setCreativeTab(CreativeTabs.tabCombat);
        GameRegistry.registerItem(this, "grant_suns_blessing");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (!w.isRemote && !legacy(p) && !MoonPaw.eclipsed(p)) {
            grant(p);
            if (!p.capabilities.isCreativeMode) stack.stackSize--;
        }
        return stack;
    }

    static boolean legacy(EntityPlayer p) {
        for (PotionEffect effect : p.getActivePotionEffects())
            if ("potion.sunsBlessing".equals(effect.getEffectName())) return true;
        return false;
    }

    static void grant(EntityPlayer p) {
        p.addPotionEffect(new PotionEffect(power.id, Integer.MAX_VALUE, 0, true));
        p.addChatMessage(new ChatComponentTranslation("mobrewindmm.blessed", MMConfig.blessingMinutes));
    }

    static void shield(EntityLivingBase e) {
        if (!shielded(e) || e.getActivePotionEffect(sunblock)
            .getDuration() < 15) e.addPotionEffect(new PotionEffect(sunblock.id, 20, 0, true));
        if (shielded(e)) {
            if (e.ticksExisted % 50 == 0) e.heal(1);
            if (e instanceof Umvuthi && e.ticksExisted % 20 == 0) e.heal(.15F);
        }
    }

    static boolean shielded(EntityLivingBase e) {
        return e.isPotionActive(sunblock);
    }

    @SubscribeEvent
    public void resist(LivingHurtEvent event) {
        if (!event.source.isDamageAbsolute() && shielded(event.entityLiving)) event.ammount *= .8F;
    }

    public static boolean ready(EntityPlayer p) {
        return p.isEntityAlive() && p.getHeldItem() == null && p.isPotionActive(power) && !legacy(p);
    }

    public static void request(int buttons) {
        Request r = new Request();
        r.buttons = buttons;
        CHANNEL.sendToServer(r);
    }

    public static final class Request implements IMessage {

        int buttons;

        @Override
        public void fromBytes(ByteBuf b) {
            buttons = b.readUnsignedByte();
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeByte(buttons);
        }
    }

    public static final class Receive implements IMessageHandler<Request, IMessage> {

        @Override
        public IMessage onMessage(Request r, MessageContext context) {
            if (r.buttons > 0 && r.buttons <= 3)
                REQUESTS.put(context.getServerHandler().playerEntity.getUniqueID(), r.buttons);
            return null;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != Side.SERVER) return;
        EntityPlayer p = event.player;
        Integer input = REQUESTS.remove(p.getUniqueID());
        if (input != null) cast(p, input);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent ev) {
        REQUESTS.remove(ev.player.getUniqueID());
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent ev) {
        EntityPlayer p = ev.player;
        for (Umvuthi boss : p.worldObj.getEntitiesWithinAABB(Umvuthi.class, p.boundingBox.expand(40, 40, 40)))
            if (boss.isEntityAlive()) {
                boss.setHealth(boss.getMaxHealth());
                boss.lost = 0;
            }
    }

    static boolean cast(EntityPlayer p, int input) {
        long now = p.worldObj.getTotalWorldTime();
        if (p.worldObj.isRemote || !ready(p)
            || now < p.getEntityData()
                .getLong(READY))
            return false;
        int recovery, cost = 0;
        if (!p.isSneaking()) {
            if (input != 2) return false;
            Vec3 eye = SolarEffect.eye(p), look = p.getLookVec();
            MovingObjectPosition hit = p.worldObj
                .rayTraceBlocks(eye, eye.addVector(look.xCoord * 15, look.yCoord * 15, look.zCoord * 15));
            if (hit == null || hit.sideHit != 1
                || !SolarEffect.strike(p, hit.blockX + .5, hit.blockY + 1, hit.blockZ + .5)) return false;
            recovery = 15;
        } else {
            int type;
            if (input == 3) {
                type = SolarEffect.NOVA;
                cost = MMConfig.novaCost;
                recovery = 100;
            } else if (input == 2) {
                type = SolarEffect.BEAM;
                cost = MMConfig.beamCost;
                recovery = 95;
            } else if (input == 1) {
                type = SolarEffect.FLARE;
                recovery = 30;
            } else return false;
            if (!SolarEffect.cast(p, type)) return false;
        }
        int remaining = p.getActivePotionEffect(power)
            .getDuration();
        if (remaining > 1440 * 1200) remaining = MMConfig.blessingMinutes * 1200;
        remaining -= cost * 1200;
        p.removePotionEffect(power.id);
        if (remaining > 0) p.addPotionEffect(new PotionEffect(power.id, remaining, 0, true));
        p.getEntityData()
            .setLong(READY, now + recovery);
        return true;
    }
}
