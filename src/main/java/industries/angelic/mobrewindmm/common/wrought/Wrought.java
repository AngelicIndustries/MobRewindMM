package industries.angelic.mobrewindmm.common.wrought;

import static com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut.*;

import java.util.UUID;

import net.ilexiconn.llibrary.server.animation.Animation;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

import com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut;
import com.bobmowzie.mowziesmobs.server.item.ItemWroughtAxe;
import com.bobmowzie.mowziesmobs.server.item.ItemWroughtHelm;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import industries.angelic.behavioral.host.Replacements;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.config.WroughtConfig;

/** Loaded only alongside 1.2.99. Its entity type, rest position, damage gate and loot remain authoritative. */
public final class Wrought {

    public interface State {

        void mm$equipSword();

        int mm$spinDelay();

        void mm$spinDelay(int ticks);

        boolean mm$alwaysActive();

        int mm$previousWalk();
    }

    public static final int POSE = 27;
    private static final int ENGAGED = 1 << 16;
    public static final Animation SECOND = Animation.create(36), THIRD = Animation.create(59);
    private static final Animation[] ACTIONS = { NO_ANIMATION, ACTIVATE_ANIMATION, DEACTIVATE_ANIMATION,
        ATTACK_ANIMATION, SECOND, THIRD, VERTICAL_ATTACK_ANIMATION, STOMP_ATTACK_ANIMATION, HURT_ANIMATION,
        DIE_ANIMATION };
    private static final String[] TRACKS = { "", "ACTIVATE", "DEACTIVATE", "ATTACK", "ATTACK_TWICE", "ATTACK_THRICE",
        "VERTICAL_ATTACK", "STOMP_ATTACK", "HURT", "DIE" };

    public static String track(Animation a) {
        return TRACKS[code(a)];
    }

    private static int code(Animation a) {
        for (int i = 1; i < ACTIONS.length; i++) if (ACTIONS[i] == a) return i;
        return 0;
    }

    private static final AttributeModifier HELM = new AttributeModifier(
        UUID.fromString("3c7da19f-b98c-4a87-a2e1-f19672a97492"),
        "Wrought Helm",
        .1,
        0).setSaved(false);

    public static void register() {
        Replacements.own("mobrewindmm.wroughtnaut", EntityWroughtnaut.class, WroughtBrain.behavior());
        EntityRegistry.registerModEntity(AxeAttack.class, "wrought_effect", 18, MobRewindMM.instance, 96, 1, false);
        Wrought events = new Wrought();
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance()
            .bus()
            .register(events);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent event) {
        if (!event.world.isRemote && event.entity instanceof EntityWroughtnaut boss) ((State) boss).mm$equipSword();
    }

    @SubscribeEvent
    public void equipment(LivingEvent.LivingUpdateEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer player) || player.worldObj.isRemote) return;
        var resistance = player.getEntityAttribute(SharedMonsterAttributes.knockbackResistance);
        ItemStack hat = player.getCurrentArmor(3);
        boolean wearing = hat != null && hat.getItem() instanceof ItemWroughtHelm;
        if (wearing && resistance.getModifier(HELM.getID()) == null) resistance.applyModifier(HELM);
        if (!wearing && resistance.getModifier(HELM.getID()) != null) resistance.removeModifier(HELM);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
        EntityPlayer player = event.player;
        if (!WroughtConfig.resetHealthWhenRespawn || player.worldObj.isRemote) return;
        for (EntityWroughtnaut boss : player.worldObj
            .getEntitiesWithinAABB(EntityWroughtnaut.class, player.boundingBox.expand(40, 40, 40))) {
            if (boss.isEntityAlive() && player.getDistanceSqToEntity(boss) <= 1600) boss.setHealth(boss.getMaxHealth());
        }
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        ItemStack held = event.entityPlayer.getHeldItem();
        if (held == null || !(held.getItem() instanceof ItemWroughtAxe)) return;
        if (AxeAttack.busy(event.entityPlayer)) event.setCanceled(true);
        else if (!event.entityPlayer.worldObj.isRemote) AxeAttack.melee(event.entityPlayer);
    }

    static void wake(EntityWroughtnaut boss) {
        if (boss.isActive()) return;
        boss.setActive(true);
        start(boss, ACTIVATE_ANIMATION);
    }

    static void start(EntityWroughtnaut b, Animation action) {
        b.setAnimation(action);
        b.setAnimationTick(0);
        b.vulnerable = false;
        if (action == ATTACK_ANIMATION) {
            b.swingDirection = b.getRNG()
                .nextBoolean();
            sound(b, "pre_swing1", 1.5F, 1);
        } else if (action == VERTICAL_ATTACK_ANIMATION) sound(b, "pre_swing2", 1.5F, 1);
    }

    public static void hurt(EntityWroughtnaut b) {
        start(b, b.isEntityAlive() ? HURT_ANIMATION : DIE_ANIMATION);
    }

    public static boolean engaged(EntityWroughtnaut b) {
        return b.isActive() && (b.getDataWatcher()
            .getWatchableObjectInt(POSE) & ENGAGED) != 0;
    }

    public static void tick(EntityWroughtnaut b) {
        if (b.worldObj.isRemote) {
            int pose = b.getDataWatcher()
                .getWatchableObjectInt(POSE);
            b.swingDirection = (pose & 128) != 0;
            b.setAnimation(ACTIONS[pose & 127]);
            b.setAnimationTick(pose >>> 8 & 255);
        } else {
            if (!b.isEntityAlive()) {
                b.setAnimation(DIE_ANIMATION);
                b.setAnimationTick(b.deathTime);
            }
            if (b.isEntityAlive()) {
                Animation a = b.getAnimation();
                if (a != NO_ANIMATION && b.getAnimationTick() >= a.getDuration()) start(b, NO_ANIMATION);
                else combat(b, a, b.getAnimationTick());
                if (!b.isActive() && WroughtConfig.healsOutOfBattle && b.getHealth() < b.getMaxHealth()) b.heal(.3F);
            }
            int code = code(b.getAnimation());
            int pose = code | (b.swingDirection ? 128 : 0) | (code == 0 ? 0 : b.getAnimationTick() << 8);
            if (b.getAttackTarget() != null) pose |= ENGAGED;
            b.getDataWatcher()
                .updateObject(POSE, pose);
        }
        b.active = b.isActive();
        if (!b.active) {
            b.motionX = b.motionZ = 0;
            b.rotationYaw = b.prevRotationYaw;
        }
        b.renderYawOffset = b.rotationYaw;
        double x = b.posX - b.prevPosX, z = b.posZ - b.prevPosZ;
        if (x * x + z * z <= .0001) b.walkAnim.decreaseTimer();
        else if (b.getAnimation() == NO_ANIMATION) b.walkAnim.increaseTimer();
        if (b.getAnimation() != NO_ANIMATION) b.walkAnim.decreaseTimer(2);
        if (!b.worldObj.isRemote && b.active
            && b.getAnimation() == NO_ANIMATION
            && b.frame % 20 == 1
            && x * x + z * z > .0009) sound(b, "step", .5F, .5F);
    }

    private static void combat(EntityWroughtnaut b, Animation a, int t) {
        b.vulnerable = a == VERTICAL_ATTACK_ANIMATION && t >= 27 && t < 85;
        if (a == ACTIVATE_ANIMATION) {
            if (t == 1) sound(b, "grunt2", 1, 1);
            if (t == 27 || t == 44) sound(b, "step", .5F, .5F);
        } else if (a == STOMP_ATTACK_ANIMATION) {
            if (t == 6) sound(b, "shout2", 1, 1);
            if (t == 10) sound(
                b,
                "step",
                1.2F,
                .5F + .1F * b.getRNG()
                    .nextFloat());
            if (t == 12) sound(b, "stomp", 2, 1);
            if (t >= 10 && t <= 16 && t % 2 == 0)
                Impact.wave(b, b.posX, b.boundingBox.minY, b.posZ, b.renderYawOffset, t / 2 - 2, true);
        } else if (a == VERTICAL_ATTACK_ANIMATION) {
            if (t == 6 || t == 75) sound(b, "creak", .5F, 1);
            if (t == 25) sound(b, "whoosh", 1.2F, 1);
            if (t == 27) {
                sound(b, "swing2", 1.5F, 1);
                Impact.strike(b, 5, 40, 45, 1);
            }
            if (t == 28) sound(b, "axe_land", 1, .5F);
            if (t == 44 || t == 83) sound(b, t == 44 ? "pull1" : "pull5", 1, 1);
        } else if (a == ATTACK_ANIMATION || a == SECOND || a == THIRD) {
            boolean first = a == ATTACK_ANIMATION, last = a == THIRD;
            if (first && t == 6) sound(b, "creak", .5F, 1);
            if (last && t == 1) sound(b, "pre_swing3", 1.2F, 1);
            if (t == (first ? 25 : last ? 20 : 10)) sound(b, "whoosh", 1.2F, last ? .9F : 1);
            if (t == (first ? 27 : last ? 24 : 12)) {
                sound(b, first ? "swing1" : last ? "grunt3" : "swing3", 1.5F, last ? 1.13F : 1);
                if (last) {
                    double yaw = Math.toRadians(b.rotationYaw);
                    b.moveEntity(-Math.sin(yaw), 0, Math.cos(yaw));
                }
                if (Impact.strike(b, first ? 5 : last ? 5.2F : 4.7F, last ? 360 : 100, 30, 4))
                    sound(b, "axe_hit", 1, .5F);
            }
            if (first && t == 37 || a == SECOND && t == 23) follow(b, first);
        }
    }

    private static void follow(EntityWroughtnaut b, boolean first) {
        if (((State) b).mm$spinDelay() > 0) return;
        EntityLivingBase target = b.getAttackTarget();
        if (target == null || !target.isEntityAlive() || b.getHealth() > b.getMaxHealth() * (first ? .9F : .6F)) return;
        double dx = b.posX - target.posX, dz = b.posZ - target.posZ;
        boolean closing = dx * target.motionX + dz * target.motionZ + (b.posY - target.posY) * target.motionY > 0;
        double range = (first ? 7.5 : 8.5) + (closing ? 5 : 0);
        if (dx * dx + dz * dz < range * range && b.getRNG()
            .nextFloat() < .6F) start(b, first ? SECOND : THIRD);
    }

    static void sound(EntityLivingBase entity, String cue, float volume, float pitch) {
        entity.worldObj
            .playSoundEffect(entity.posX, entity.posY, entity.posZ, "mobrewindmm:wroughtnaut." + cue, volume, pitch);
    }
}
