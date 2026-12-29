package industries.angelic.mobrewindmm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.ModelPose;
import com.geckolib.cache.animation.Animation;
import com.geckolib.constant.ArmorRenderSlot;
import com.geckolib.loading.math.MolangContext;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.common.savanna.Blessing;
import industries.angelic.mobrewindmm.common.savanna.Masks;
import industries.angelic.mobrewindmm.common.savanna.SolarEffect;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana;
import industries.angelic.mobrewindmm.common.savanna.Umvuthana.Act;
import industries.angelic.mobrewindmm.common.savanna.Umvuthi;

public final class RenderGrove extends GeoEntityRenderer<Umvuthana> {

    private static final ResourceLocation CHIEF = texture("entity/umvuthi"), BIRD = texture("entity/umvuthana"),
        ELITE = texture("entity/umvuthana_elite"), SUNBLOCK = texture("entity/sunblock_glow");
    private static final java.util.Map<Masks, GeoObjectRenderer<Masks, Umvuthana>> MASKS = new java.util.IdentityHashMap<>();

    private static ResourceLocation texture(String s) {
        return new ResourceLocation("mobrewindmm", "textures/" + s + ".png");
    }

    public static void register() {
        for (Masks mask : Masks.ITEMS) mask(mask);
        mask(Masks.VISAGE);
        RenderGrove birds = new RenderGrove("umvuthana");
        for (Class<? extends Umvuthana> species : java.util.Arrays.<Class<? extends Umvuthana>>asList(
            Umvuthana.class,
            Umvuthana.Raptor.class,
            Umvuthana.Crane.class,
            Umvuthana.Hunter.class,
            Umvuthana.Companion.class,
            Umvuthana.Healer.class)) RenderingRegistry.registerEntityRenderingHandler(species, birds);
        RenderingRegistry.registerEntityRenderingHandler(Umvuthi.class, new RenderGrove("umvuthi"));
        GroveLights.register();
        RenderSolar solar = new RenderSolar();
        RenderingRegistry.registerEntityRenderingHandler(SolarEffect.class, solar);
        FMLCommonHandler.instance()
            .bus()
            .register(new Input());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(solar);
    }

    private static void mask(Masks item) {
        boolean visor = item == Masks.VISAGE;
        String name = visor ? "sol_visage" : "mask_" + Masks.NAMES[item.kind];
        ResourceLocation skin = visor ? CHIEF : texture("items/umvuthana_" + name);
        RuntimeModel<Masks> asset = new RuntimeModel<Masks>(name, visor ? name : "umvuthana_mask", m -> skin)
            .twoSided(skin);
        GeoArmorRenderer.registerArmorRenderer(item, new GeoArmorRenderer<Masks>(asset) {

            @Override
            protected void applyRenderPose(Masks m, ItemStack s, EntityLivingBase e, ArmorRenderSlot slot,
                ModelPose pose, float partial) {
                sample(pose, asset.getBakedAnimation(m, visor ? "default" : "player"), 0, false);
            }
        });
        if (!visor) MASKS.put(item, new GeoObjectRenderer<Masks, Umvuthana>(asset) {

            @Override
            protected boolean shouldCullFaces(Masks mask, Umvuthana mob) {
                return false;
            }

            @Override
            protected void applyRenderTransform(Masks mask, Umvuthana mob, float partial) {
                GL11.glScalef(1.511F, 1.511F, 1.511F);
                GL11.glTranslatef(0, -1.75F, .25F);
            }

            @Override
            protected void applyRenderPose(Masks m, Umvuthana e, long id, ModelPose pose, float partial) {
                sample(pose, asset.getBakedAnimation(m, "umvuthana"), 0, false);
            }
        });
    }

    private RenderGrove(String key) {
        super(
            new RuntimeModel<Umvuthana>(key, key, e -> e.boss() ? CHIEF : e.mask() == 0 || e.mask() == 5 ? ELITE : BIRD)
                .twoSided(key.equals("umvuthi") ? CHIEF : ELITE),
            key.equals("umvuthi") ? 1.5F : .5F);
        addRenderLayer(new GeoRenderLayer<Umvuthana>(this) {

            @Override
            public void render(RenderPassInfo<Umvuthana> pass) {
                Umvuthana e = pass.animatable();
                float age = e.ticksExisted + pass.partialTick();
                if (e.sunblock()) sunblock(pass, age);
                if (e.sunVisible()) GroveLights.render(pass, age);
                if (e.boss()) return;
                Masks mask = Masks.ITEMS[e.mask()];
                pass.runAtBone(
                    inHand(pass.pose()) ? "maskHand" : "maskTwitcher",
                    () -> MASKS.get(mask)
                        .render(mask, e, e.getBrightnessForRender(pass.partialTick()), pass.partialTick()));
            }
        });
    }

    private static void sunblock(RenderPassInfo<Umvuthana> pass, float age) {
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(age * .02F % 1, age * .01F % 1, 0);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            pass.reRender(SUNBLOCK, 1, 1, .1F, 1);
        } finally {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopAttrib();
        }
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase e) {
        return 0;
    }

    private static void sample(ModelPose pose, Animation clip, double ticks, boolean loop) {
        if (clip == null) return;
        double length = Math.max(.001, clip.length());
        pose.apply(
            AnimationProcessor
                .evaluate(clip, loop ? ticks / 20 % length : Math.min(ticks / 20, length), MolangContext.EMPTY),
            false);
    }

    private static boolean inHand(ModelPose p) {
        return p.get("maskPlacementSwitchController")
            .map(b -> Math.abs(b.getTranslateX()) > .99)
            .orElse(false);
    }

    private static void hide(ModelPose pose, String key, boolean hide) {
        pose.get(key)
            .ifPresent(
                b -> b.skipRender(hide)
                    .skipChildrenRender(hide));
    }

    @Override
    protected void applyRenderPose(Umvuthana e, ModelPose pose, float swing, float amount, float yaw, float pitch,
        float partial) {
        Act a = e.action();
        String clip = a.clip;
        boolean loop = a == Act.IDLE;
        if (loop) AnimationClock.reset(e);
        double ticks = loop ? e.ticksExisted + partial : AnimationClock.sample(e, a.name(), e.frame(), partial);
        if (e instanceof Umvuthi) {
            if (loop) clip = "idle";
            if (a == Act.GUARDS || a == Act.CRANES) ticks %= 17;
        } else {
            if (loop) clip = (amount > .015F ? "walk_" : "idle_") + (e.hostile() ? "aggressive" : "neutral");
            if (a == Act.HURT && e.hostile()) clip = "hurt_right_aggressive";
            if (a == Act.HEAL) {
                if (ticks < 18) clip = "heal_start";
                else {
                    ticks -= 18;
                    loop = true;
                }
            }
            if (a == Act.TELEPORT) {
                if (ticks >= 14) {
                    clip = "teleport_end";
                    ticks -= 14;
                } else if (ticks >= 7) {
                    clip = "teleport_loop";
                    ticks -= 7;
                    loop = true;
                }
            }
        }
        sample(pose, model.getBakedAnimation(e, clip), ticks, loop);
        if (!e.boss()) {
            boolean fury = e.mask() == 0, elite = fury || e.mask() == 5;
            for (String crest : new String[] { "crestRight", "crestLeft", "crest1" }) hide(pose, crest, !elite);
            for (String side : new String[] { "left", "right" }) {
                hide(pose, side + "IndexTalon", !fury);
                hide(pose, side + "IndexClaw", fury);
            }
            float size = e.modelScale();
            pose.get("root")
                .ifPresent(b -> b.setScale(b.getScaleX() * size, b.getScaleY() * size, b.getScaleZ() * size));
            hide(pose, "maskHand", !inHand(pose));
            hide(pose, "maskTwitcher", inHand(pose));
            pose.get("hips")
                .ifPresent(
                    h -> pose.get("mask")
                        .ifPresent(
                            b -> b.setScale(inverse(h.getScaleX()), inverse(h.getScaleY()), inverse(h.getScaleZ()))));
            if (amount > .015F) stride(pose, swing, amount);
        }
        if (e.boss()) chiefPose(pose, e.ticksExisted + partial, pitch, yaw);
        if (loop || e.boss() && e.isEntityAlive()) {
            int n = e.boss() ? 3 : 2;
            for (String bone : e.boss() ? new String[] { "head", "neck", "neck2" } : new String[] { "head", "neck" })
                pose.get(bone)
                    .ifPresent(b -> {
                        b.setRotY(b.getRotY() + (float) Math.toRadians(Math.min(140, Math.max(-140, yaw)) / n));
                        b.setRotX(b.getRotX() + (float) Math.toRadians(pitch / n));
                    });
        }
    }

    private static float controller(ModelPose pose, String key) {
        return pose.get(key + "Controller")
            .map(b -> Math.abs(b.getTranslateX()))
            .orElse(0F);
    }

    private static void chiefPose(ModelPose pose, float time, float tilt, float yaw) {
        float bounce = .1F * controller(pose, "bellyBounce") * (float) Math.cos(2.5 * time);
        pose.get("stomach")
            .ifPresent(b -> b.setScale(b.getScaleX() + bounce, b.getScaleY() + bounce, b.getScaleZ() + bounce));
        pose.get("chest")
            .ifPresent(b -> b.setTranslateY(b.getTranslateY() + 3 * bounce));
        pose.get("leftThigh")
            .ifPresent(b -> b.setTranslateX(b.getTranslateX() - 5 * bounce));
        pose.get("rightThigh")
            .ifPresent(b -> b.setTranslateX(b.getTranslateX() + 5 * bounce));
        pose.get("tail")
            .ifPresent(b -> b.setTranslateZ(b.getTranslateZ() + 4 * bounce));
        pose.get("body")
            .ifPresent(
                body -> pose.get("mask")
                    .ifPresent(
                        m -> m.setScale(
                            inverse(body.getScaleX()),
                            inverse(body.getScaleY()),
                            inverse(body.getScaleZ()))));
        float aim = controller(pose, "armAim");
        pose.get("leftArmJoint")
            .ifPresent(b -> {
                b.setRotX(b.getRotX() + aim * (float) Math.toRadians(tilt));
                b.setRotY(b.getRotY() + aim * (float) Math.toRadians(yaw));
            });
        float lift = controller(pose, "featherRaise"), shake = .13F * controller(pose, "featherShake");
        if (lift == 0 && shake == 0) return;
        pose.bones()
            .forEach((name, b) -> {
                boolean neck = name.startsWith("neckFeathers"), drape = name.startsWith("chestDrapery");
                if (!neck && !drape && !name.startsWith("bellyFeathers") && !name.startsWith("chestFeathers")) return;
                boolean side = (neck || drape) && (name.contains("Left") || name.contains("Right"));
                boolean flip = ((neck || drape) && (name.contains("Left") || name.contains("Back")))
                    || name.equals("bellyFeathersFront2")
                    || name.equals("bellyFeathersLeft3")
                    || name.equals("bellyFeathersRight3");
                float angle = lift + shake * (float) Math.cos(
                    1.4 * time - .15 * b.getBone()
                        .pivotY()
                        - .1 * b.getBone()
                            .pivotZ());
                if (flip) angle = -angle;
                if (side) b.setRotZ(b.getRotZ() + angle);
                else b.setRotX(b.getRotX() + angle);
            });
    }

    private static float inverse(float value) {
        return 1 / Math.max(.001F, value);
    }

    private static void stride(ModelPose pose, float swing, float amount) {
        boolean run = amount > .9F;
        double phase = 1.4 * swing * (run ? .8 : 1);
        float weight = Math.min(.7F, amount * 2) * pose.get("locomotionAnimController")
            .map(b -> Math.abs(b.getTranslateX()))
            .orElse(0F);
        if (weight == 0) return;
        float bob = (float) (run ? 6 + 3 * Math.cos(phase - 1.7) : 2.25 * Math.cos(phase));
        pose.get("hips")
            .ifPresent(b -> b.setTranslateY(b.getTranslateY() + weight * bob));
        for (int i = 0; i < 2; i++) {
            String side = i == 0 ? "left" : "right";
            double angle = phase * .5 + i * Math.PI;
            double degree = weight * (run ? 1.7 : 1.5);
            double hip = .55 * degree * Math.cos(angle + 1.5),
                knee = -.7 * degree * Math.cos(angle + (run ? 2.5 : 2.4));
            pitch(pose, side + "Thigh", hip);
            pitch(pose, side + "Shin", knee);
            pitch(pose, side + "Ankle", -hip - knee);
            pitch(pose, side + "Shoulder", -hip);
        }
    }

    private static void pitch(ModelPose p, String key, double angle) {
        p.get(key)
            .ifPresent(b -> b.setRotX(b.getRotX() + (float) angle));
    }

    public static final class Input {

        private int pending, wait, previous;

        @SubscribeEvent
        public void input(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.currentScreen != null || mc.thePlayer == null || !Blessing.ready(mc.thePlayer)) {
                pending = previous = wait = 0;
                return;
            }
            int down = (mc.gameSettings.keyBindAttack.getIsKeyPressed() ? 1 : 0)
                | (mc.gameSettings.keyBindUseItem.getIsKeyPressed() ? 2 : 0);
            int pressed = down & ~previous;
            previous = down;
            if (pressed != 0) {
                if (pending == 0) wait = 2;
                pending |= pressed;
            }
            if (pending != 0 && (pending == 3 || wait-- == 0)) {
                Blessing.request(pending);
                pending = 0;
            }
        }
    }
}
