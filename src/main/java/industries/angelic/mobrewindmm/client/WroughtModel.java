package industries.angelic.mobrewindmm.client;

import static com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut.*;
import static net.minecraft.util.MathHelper.*;

import net.ilexiconn.llibrary.server.animation.Animation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;

import org.lwjgl.opengl.GL11;

import com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut;

import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.client.ModelRig.Bone;
import industries.angelic.mobrewindmm.common.wrought.BackSword;
import industries.angelic.mobrewindmm.common.wrought.Wrought;

final class WroughtModel extends ModelBase {

    private final ModelRig rig;
    private static final float STEP = (float) Math.PI / 20;

    WroughtModel() {
        textureWidth = textureHeight = 128;
        rig = new ModelRig(this, ModelRig.Source.WROUGHTNAUT);
        part("groin").ry -= (float) Math.PI / 4;
        Bone left = part("eyeLeft"), right = part("eyeRight");
        left.x += 7.2F;
        left.z -= 4;
        left.ry -= (float) Math.PI / 2;
        right.x -= 4;
        right.z -= 7.2F;
        left.y--;
        right.y--;
    }

    private Bone part(String name) {
        return rig.bone(name);
    }

    private void turn(String name, float x, float y, float z) {
        Bone b = part(name);
        b.rotateAngleX += x;
        b.rotateAngleY += y;
        b.rotateAngleZ += z;
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float yaw, float pitch, float unit) {
        EntityWroughtnaut boss = (EntityWroughtnaut) entity;
        Animation a = boss.getAnimation();
        float delta = age - boss.ticksExisted;
        rig.reset();
        if (a != ACTIVATE_ANIMATION && a != DEACTIVATE_ANIMATION) {
            if (boss.isActive() || a == DIE_ANIMATION) ready(yaw, pitch);
            else rest();
        }
        float frame = boss.frame + delta;
        int previous = ((Wrought.State) boss).mm$previousWalk();
        float stride = sin(STEP * (previous + (boss.walkAnim.getTimer() - previous) * delta));
        if (stride > 0) walk(frame, stride * stride);
        part("swordJoint").rotationPointX += 2;
        part("swordJoint").rotationPointZ -= 3;
        turn("swordJoint", -.5F, 1.3F, -.5F);
        Bone sword = part("sword");
        sword.rotationPointX -= 8;
        sword.rotationPointY -= 5;
        sword.rotationPointZ -= 5.5F;

        if (a != NO_ANIMATION) animate(boss, a, frame, delta);
        else AnimationClock.reset(boss);
        part("eyeLeft").showModel = part("eyeRight").showModel = false;
        part("rootBox").render(unit);
        if (boss.isActive()) {
            float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
            try {
                GL11.glDisable(GL11.GL_LIGHTING);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
                GL11.glColor4f(1, 1, 1, 1);
                eye(part("eyeLeft"), unit);
                eye(part("eyeRight"), unit);
            } finally {
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
                GL11.glPopAttrib();
            }
        }
        blade(sword, unit, boss);
    }

    // The weak point is a separate ground-display item layer. The sword bone has no cubes.
    private void blade(Bone socket, float unit, EntityWroughtnaut boss) {
        ItemStack stack = BackSword.get(boss);
        if (stack == null) return;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT | GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        try {
            pivot(socket, unit);
            GL11.glScalef(1.7F, 1.7F, 1.7F);
            GL11.glTranslatef(0, 2 * unit, 0);
            GL11.glScalef(.5F, .5F, .5F);
            // Legacy sprite extrusion reverses U relative to the generated ground model.
            GL11.glRotatef(180, 0, 1, 0);
            if (MinecraftForgeClient.getItemRenderer(stack, IItemRenderer.ItemRenderType.EQUIPPED) != null) {
                RenderManager.instance.itemRenderer.renderItem(boss, stack, 0);
                return;
            }
            GL11.glTranslatef(-.5F, -.5F, .03125F);
            var textures = Minecraft.getMinecraft()
                .getTextureManager();
            textures.bindTexture(textures.getResourceLocation(stack.getItemSpriteNumber()));
            int passes = stack.getItem()
                .getRenderPasses(stack.getItemDamage());
            for (int pass = 0; pass < passes; pass++) {
                IIcon icon = stack.getItem()
                    .getIcon(stack, pass);
                if (icon == null) continue;
                int color = stack.getItem()
                    .getColorFromItemStack(stack, pass);
                GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
                ItemRenderer.renderItemIn2D(
                    Tessellator.instance,
                    icon.getMaxU(),
                    icon.getMinV(),
                    icon.getMinU(),
                    icon.getMaxV(),
                    icon.getIconWidth(),
                    icon.getIconHeight(),
                    .0625F);
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private void pivot(Bone bone, float unit) {
        if (bone.parent != null) pivot(bone.parent, unit);
        bone.postRender(unit);
    }

    private void eye(Bone eye, float unit) {
        GL11.glPushMatrix();
        try {
            pivot(eye.parent, unit);
            eye.showModel = true;
            eye.render(unit);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void ready(float yaw, float pitch) {
        turn("head", 0, (float) Math.toRadians(clamp_float(wrapAngleTo180_float(yaw), -45, 45)), 0);
        turn("neck", (float) Math.toRadians(pitch * (pitch > 0 ? 1.4F : 1)), 0, 0);
        turn("shoulderLeft", 0, -.3F, -.4F);
        turn("shoulderRight", 0, .2F, .35F);
        turn("upperArmLeft", 0, -.5F, .5F);
        turn("upperArmRight", 0, .3F, .5F);
        turn("lowerArmLeft", 0, .3F, 1.5F);
        turn("lowerArmRight", 0, .7F, -1.3F);
        turn("handRight", -.2F, 0, .3F);
        turn("handLeftJoint", 1.6F, 0, -.5F);
        turn("axeHandle", 0, .8F, 0);
    }

    private void rest() {
        for (int s = -1; s <= 1; s += 2) {
            String side = s == 1 ? "Right" : "Left";
            turn("shoulder" + side, 0, .4F * s, .4F * s);
            turn("upperArm" + side, 0, .5F * s, .5F);
            turn("lowerArm" + side, 0, 1, -1.5F * s);
            turn("thigh" + side + "Joint", .35F, .5F * s, 0);
            turn("calf" + side + "Joint", -.6F, 0, 0);
            turn("foot" + side, .25F, 0, 0);
        }
        part("rootBox").rotationPointY -= 5;
        part("axeBase").rotationPointY += 30;
        part("axeBase").rotationPointZ += 3.5F;
        turn("axeBase", 0, .35F, 0);
        turn("handRight", -.9F, 0, 0);
        turn("handRightJoint", -.2F, 0, -.88F);
        turn("handLeftJoint", .8F, -.3F, 0);
        turn("neck", .5F, 0, 0);
    }

    private void walk(float frame, float weight) {
        float phase = (frame - 1.75F) * STEP - .375F * sin(2 * STEP * (frame - 9));
        float sway = weight * cos(phase), bob = weight * cos(2 * phase - .5F), lift = sin(STEP * (frame - 13));
        part("waist").rotationPointZ -= 3 * weight * lift * lift;
        part("waist").rotationPointY += 2 * weight * (sin(2 * phase) - 1);
        turn("waist", 0, .24F * sway, 0);
        turn("stomachJoint", 0, -.48F * sway, 0);
        turn("head", 0, .24F * sway, 0);
        for (int s = -1; s <= 1; s += 2) {
            String side = s == 1 ? "Left" : "Right";
            turn("thigh" + side + "Joint", .32F * sway * s + .24F * weight, -.32F * sway - .5F * s * weight, 0);
            turn("calf" + side + "Joint", weight * (.4F * s * cos(phase - 2.2F) + .08F), 0, 0);
            turn("foot" + side + "Joint", weight * (.32F * s * cos(phase - 2.1F) + .208F), 0, 0);
            turn("shoulder" + side, 0, .3F * weight - .08F * sway, .04F * s * bob);
            turn("upperArm" + side + "Joint", 0, 0, -.04F * weight * cos(2 * phase - 1));
        }
        turn("groinFront", -.16F * bob - .1F * weight, 0, 0);
        turn("groinBack", .16F * bob + .1F * weight, 0, 0);
        turn("neck", -.08F * bob - .1F * weight, 0, 0);
        turn("handLeft", .2F * bob + .6F * weight, 0, .2F * bob + .5F * weight);
        turn("lowerArmLeftJoint", -.1F * bob, -.65F * weight, 0);
    }

    private void animate(EntityWroughtnaut boss, Animation a, float frame, float partial) {
        String track = Wrought.track(a);
        if (boss.swingDirection && track.startsWith("ATTACK")) track += "_OTHER";
        float time = AnimationClock.sample(boss, track, boss.getAnimationTick(), partial);
        rig.clip(track)
            .apply(time);
        int tick = (int) time;
        float x = part("waistBendController").rotationPointX;
        if (a == ACTIVATE_ANIMATION) {
            boolean right = tick < 28;
            float step = .01F * (x - 13) * (right ? x : x - 26);
            turn(right ? "thighRightJoint" : "thighLeftJoint", step, 0, 0);
            turn(right ? "calfRightJoint" : "calfLeftJoint", -2 * step, 0, 0);
            turn("rootBox", 0, 0, -x * (x - 13) * (x - 26) / 16900);
        } else if (a == VERTICAL_ATTACK_ANIMATION) {
            turn("neck", .1F * x * sin(frame * 2), 0, 0);
        } else if (a == DIE_ANIMATION) {
            float tremor = x * cos(frame * 1.5F);
            turn("stomachJoint", 0, .2F * x * cos(frame * .5F), 0);
            turn("neck", .1F * tremor, 0, 0);
            turn("shoulderRight", 0, -.05F * tremor, 0);
            turn("shoulderLeft", 0, .05F * tremor, 0);
        } else if (a == ATTACK_ANIMATION && tick <= 33 || a == Wrought.SECOND && tick >= 12 && tick < 18
            || a == Wrought.THIRD && tick >= 15 && tick < 33) {
                float lean = (a == Wrought.THIRD ? .05F : .06F) * x * (7 - x);
                turn("stomachJoint", lean, 0, 0);
                turn("neck", -lean, 0, 0);
            }
    }
}
