package industries.angelic.mobrewindmm.client;

import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.entity.EntityFrostmaw;
import industries.angelic.mobrewindmm.common.entity.FrostEvents;
import industries.angelic.mobrewindmm.common.savanna.Umvuthi;
import industries.angelic.mobrewindmm.config.FrostmawConfig;
import industries.angelic.mobrewindmm.config.WroughtConfig;

public final class FrostEffects extends Render {

    private static final ResourceLocation BAR = texture("gui/boss_bar/frostmaw_bar_base");
    private static final ResourceLocation FRAME = texture("gui/boss_bar/frostmaw_bar_overlay");
    private static final ResourceLocation ICON = texture("mob_effect/frozen");
    private static final ResourceLocation ICE = texture("entity/frozen");
    private static final ResourceLocation IRON_BAR = texture("gui/boss_bar/wroughtnaut_bar_base");
    private static final ResourceLocation IRON_FRAME = texture("gui/boss_bar/wroughtnaut_bar_overlay");
    static Predicate<EntityLivingBase> wrought = e -> false;
    private static final int BOSS_GRACE_TICKS = 60;
    private EntityLivingBase boss;
    private int unseenTicks;
    private boolean iron, showBar;
    private Loop theme;
    private ISound background;

    private static ResourceLocation texture(String path) {
        return new ResourceLocation(MobRewindMM.MODID, "textures/" + path + ".png");
    }

    @SubscribeEvent
    public void particles(RenderWorldLastEvent event) {
        FrostParticle.drawBatch(event.partialTicks);
    }

    // The two controllers have no geometry. Their effects follow the tracked host.
    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {}

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return null;
    }

    public static void ball(Entity e) {
        wind(e);
        FrostParticle.ball(e);
    }

    public static void breath(Entity e) {
        wind(e);
        FrostParticle.breath(e);
    }

    public static void shatter(Entity e) {
        FrostParticle.shatter(e);
    }

    private static void wind(Entity e) {
        if (e.ticksExisted == 1) Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(new Loop(e, "frostmaw.icebreath"));
    }

    private static final class Loop extends MovingSound {

        final Entity source;

        Loop(Entity host, String cue) {
            super(new ResourceLocation(MobRewindMM.MODID, cue));
            source = host;
            repeat = true;
            update();
        }

        @Override
        public void update() {
            if (source.isDead || Minecraft.getMinecraft().theWorld != source.worldObj) {
                stop();
                return;
            }
            xPosF = (float) source.posX;
            yPosF = (float) source.posY;
            zPosF = (float) source.posZ;
        }

        void stop() {
            donePlaying = true;
            repeat = false;
        }
    }

    // Keep records and other mods' music independent of vanilla's background music ticker.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void music(PlaySoundEvent17 event) {
        if (event.category != SoundCategory.MUSIC || event.result == null) return;
        ResourceLocation id = event.result.getPositionedSoundLocation();
        if (!"minecraft".equals(id.getResourceDomain()) || !id.getResourcePath()
            .startsWith("music.game")) return;
        if (theme != null && Minecraft.getMinecraft().theWorld == theme.source.worldObj) event.result = null;
        else background = event.result;
    }

    private static boolean active(EntityLivingBase candidate) {
        if (!candidate.isEntityAlive()) return false;
        if (candidate instanceof EntityFrostmaw frost) return frost.awake();
        if (candidate instanceof Umvuthi chief) return chief.hostile();
        return wrought.test(candidate);
    }

    private EntityLivingBase selectBoss(Minecraft mc) {
        if (mc.theWorld == null || mc.thePlayer == null || !mc.thePlayer.isEntityAlive()) return null;
        double rangeSq = 50 * 50;
        if (boss != null && mc.theWorld.getEntityByID(boss.getEntityId()) == boss && active(boss)) {
            if (boss.getDistanceSqToEntity(mc.thePlayer) < rangeSq && mc.thePlayer.canEntityBeSeen(boss)) {
                unseenTicks = 0;
                return boss;
            }
            if (++unseenTicks <= BOSS_GRACE_TICKS) return boss;
        }
        unseenTicks = 0;
        EntityLivingBase nearest = null;
        for (Object object : mc.theWorld.loadedEntityList) {
            if (!(object instanceof EntityLivingBase candidate) || !active(candidate)) continue;
            double distance = candidate.getDistanceSqToEntity(mc.thePlayer);
            if (distance < rangeSq && mc.thePlayer.canEntityBeSeen(candidate)) {
                rangeSq = distance;
                nearest = candidate;
            }
        }
        return nearest;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        boss = selectBoss(mc);
        // Umvuthi already uses the vanilla boss bar in RenderGrove.
        boolean chief = boss instanceof Umvuthi;
        iron = boss != null && !chief && !(boss instanceof EntityFrostmaw);
        showBar = iron ? WroughtConfig.bossBar : boss instanceof EntityFrostmaw && FrostmawConfig.hasBossBar;
        boolean play = boss != null && (!iron || WroughtConfig.music);
        String cue = chief ? "umvuthi.theme" : iron ? "wroughtnaut.theme" : "frostmaw.theme";
        if (theme != null && (!play || !cue.equals(
            theme.getPositionedSoundLocation()
                .getResourcePath())
            || theme.source != mc.thePlayer
            || theme.isDonePlaying())) {
            theme.stop();
            mc.getSoundHandler()
                .stopSound(theme);
            theme = null;
        }
        if (theme == null && play) {
            if (background != null) {
                mc.getSoundHandler()
                    .stopSound(background);
                background = null;
            }
            theme = new Loop(mc.thePlayer, cue);
            mc.getSoundHandler()
                .playSound(theme);
        }
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.gameSettings.hideGUI) return;
        int width = event.resolution.getScaledWidth();
        boolean frozen = FrostEvents.ownFreeze(mc.thePlayer);
        if (!frozen && (!showBar)) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 1);
            if (frozen) {
                mc.getTextureManager()
                    .bindTexture(ICON);
                Gui.func_146110_a(width - 22, 4, 0, 0, 18, 18, 18, 18);
            }
            if (!showBar) return;
            int x = width / 2 - 91, y = 14;
            int h = iron ? 4 : 10, sheet = iron ? 8 : 32;
            mc.getTextureManager()
                .bindTexture(iron ? IRON_BAR : BAR);
            Gui.func_146110_a(x, y, 0, 0, 182, h, 256, sheet);
            Gui.func_146110_a(
                x,
                y,
                0,
                h,
                Math.min(182, (int) (183 * boss.getHealth() / boss.getMaxHealth())),
                h,
                256,
                sheet);
            mc.getTextureManager()
                .bindTexture(iron ? IRON_FRAME : FRAME);
            if (iron) Gui.func_146110_a(x - 5, y - 6, 0, 0, 192, 16, 256, 16);
            else Gui.func_146110_a(x - 3, y - 3, 0, 0, 256, 32, 256, 32);
            String name = boss.getCommandSenderName();
            mc.fontRenderer.drawStringWithShadow(name, (width - mc.fontRenderer.getStringWidth(name)) / 2, 3, 0xffffff);
        } finally {
            GL11.glPopAttrib();
        }
    }

    @SubscribeEvent
    public void layer(RenderLivingEvent.Post event) {
        EntityLivingBase host = event.entity;
        if (!FrostEvents.ownFreeze(host) || host.isInvisible()) return;
        ModelBase model = ReflectionHelper
            .getPrivateValue(RendererLivingEntity.class, event.renderer, "mainModel", "field_77045_g");
        if (model == null) return;
        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_POLYGON_BIT);
        try {
            GL11.glTranslated(event.x, event.y, event.z);
            GL11.glRotatef(180 - host.renderYawOffset, 0, 1, 0);
            GL11.glScalef(-1, -1, 1);
            GL11.glTranslatef(0, -1.5078125F, 0);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-1, -1);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 1);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(ICE);
            model.render(
                host,
                host.limbSwing,
                host.limbSwingAmount,
                host.ticksExisted,
                host.rotationYawHead - host.renderYawOffset,
                host.rotationPitch,
                0.0625F);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
