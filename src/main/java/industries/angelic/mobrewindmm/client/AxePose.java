package industries.angelic.mobrewindmm.client;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.loading.loader.GeckoLibGsonLoader;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.wrought.AxeAttack;

/** Convert the player's animated waist and clavicle hierarchy to the flat 1.7 biped. */
public final class AxePose {

    private static final Map<Integer, AxeAttack> attacks = new HashMap<>();
    private static BakedAnimations firstPerson, thirdPerson;
    private static float partial;

    static void clear() {
        firstPerson = thirdPerson = null;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        attacks.clear();
        var world = Minecraft.getMinecraft().theWorld;
        if (world != null) for (Object e : world.loadedEntityList)
            if (e instanceof AxeAttack a && a.user() != 0 && !a.isDead) attacks.put(a.user(), a);
    }

    @SubscribeEvent
    public void render(TickEvent.RenderTickEvent event) {
        partial = event.renderTickTime;
    }

    public static boolean active(Entity e) {
        if (attacks.isEmpty() || !(e instanceof EntityPlayer)) return false;
        AxeAttack a = attacks.get(e.getEntityId());
        return a != null && e.worldObj == a.worldObj;
    }

    private static BakedAnimations load(String file) {
        ResourceLocation key = new ResourceLocation(MobRewindMM.MODID, "animations/" + file + ".animation.json");
        try (Reader reader = new InputStreamReader(
            Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(key)
                .getInputStream(),
            StandardCharsets.UTF_8)) {
            return new GeckoLibGsonLoader().loadAnimations(reader);
        } catch (IOException e) {
            throw new IllegalStateException("Missing axe animation", e);
        }
    }

    private static Map<String, BoneSnapshot> sample(Entity entity, boolean first) {
        AxeAttack attack = attacks.get(entity.getEntityId());
        if (first && firstPerson == null) firstPerson = load("animated_player_first_person");
        if (!first && thirdPerson == null) thirdPerson = load("animated_player");
        String track = attack.vertical() ? "axe_swing_vertical" : first ? "axe_swing_start" : "axe_swing_start_right";
        double t = (attack.ticksExisted + partial) / 20D;
        return AnimationProcessor.evaluate(
            (first ? firstPerson : thirdPerson).getAnimation(track),
            t,
            v -> v.equals("query.anim_time") ? t : 0);
    }

    static void held(Entity owner, boolean first) {
        if (!active(owner)) return;
        BoneSnapshot bone = sample(owner, first).get(first ? "RightArm" : "RightHeldItem");
        if (bone == null) return;
        GL11.glTranslatef(-bone.getTranslateX(), bone.getTranslateY(), bone.getTranslateZ());
        GL11.glRotatef((float) Math.toDegrees(bone.getRotZ()), 0, 0, 1);
        GL11.glRotatef((float) Math.toDegrees(bone.getRotY()), 0, 1, 0);
        GL11.glRotatef((float) Math.toDegrees(bone.getRotX()), 1, 0, 0);
    }

    private static Matrix4f joint(Matrix4f parent, BoneSnapshot b, float x, float y) {
        Matrix4f m = new Matrix4f(parent).translate(x, y, 0);
        if (b != null) m.translate(b.getTranslateX(), -b.getTranslateY(), b.getTranslateZ())
            .rotateZYX(b.getRotZ(), -b.getRotY(), -b.getRotX());
        return m;
    }

    public static Runnable apply(ModelBiped model, Entity entity) {
        var pose = sample(entity, false);
        ModelRenderer[] bones = { model.bipedBody, model.bipedHead, model.bipedHeadwear, model.bipedRightArm,
            model.bipedLeftArm, model.bipedRightLeg, model.bipedLeftLeg };
        float[] base = new float[bones.length * 6];
        int i = 0;
        for (ModelRenderer b : bones) {
            base[i++] = b.rotationPointX;
            base[i++] = b.rotationPointY;
            base[i++] = b.rotationPointZ;
            base[i++] = b.rotateAngleX;
            base[i++] = b.rotateAngleY;
            base[i++] = b.rotateAngleZ;
        }
        Matrix4f root = joint(new Matrix4f(), pose.get("Root"), 0, 24);
        Matrix4f waist = joint(root, pose.get("Waist"), 0, -12);
        Matrix4f body = joint(waist, pose.get("Body"), 0, 0);
        place(model.bipedBody, new Matrix4f(body).translate(0, -12, 0));
        Matrix4f head = joint(body, pose.get("Neck"), 0, -12);
        place(model.bipedHead, head);
        place(model.bipedHeadwear, head);
        for (int s = -1; s <= 1; s += 2) {
            String side = s < 0 ? "Right" : "Left";
            Matrix4f shoulder = joint(body, pose.get(side + "Clavicle"), 2 * s, -10);
            Matrix4f arm = joint(shoulder, pose.get(side + "Arm"), 4 * s, 0);
            place(s < 0 ? model.bipedRightArm : model.bipedLeftArm, arm.translate(-s, 0, 0));
            Matrix4f hip = joint(waist, pose.get(side + "Hip"), 1.9F * s, 0);
            place(s < 0 ? model.bipedRightLeg : model.bipedLeftLeg, joint(hip, pose.get(side + "Leg"), 0, 0));
        }
        return () -> {
            int k = 0;
            for (ModelRenderer b : bones) {
                b.setRotationPoint(base[k++], base[k++], base[k++]);
                b.rotateAngleX = base[k++];
                b.rotateAngleY = base[k++];
                b.rotateAngleZ = base[k++];
            }
        };
    }

    private static void place(ModelRenderer b, Matrix4f m) {
        b.setRotationPoint(m.m30(), m.m31(), m.m32());
        Vector3f angles = m.getEulerAnglesZYX(new Vector3f());
        b.rotateAngleX = angles.x;
        b.rotateAngleY = angles.y;
        b.rotateAngleZ = angles.z;
    }
}
