package industries.angelic.mobrewindmm.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewindmm.common.entity.EntityLantern;

final class LanternModel extends ModelBase {

    private final ModelRenderer small;
    private final ModelRenderer large;
    private final ModelRenderer stem;
    private final ModelRenderer lobe;
    private final ModelRenderer core;
    private final ModelRenderer gel;

    private final boolean emissive;

    LanternModel(boolean emissive) {
        this.emissive = emissive;
        textureHeight = textureWidth = 64;
        small = cube(0, 0, 3);
        large = cube(0, 7, 4);
        core = cube(40, 51, 6);
        gel = cube(1, 0, 15);
        stem = new ModelRenderer(this, 40, 42);
        stem.addBox(-3, -3, -3, 6, 3, 6);
        lobe = new ModelRenderer(this, 46, 0);
        lobe.addBox(-2, 0, -2, 4, 7, 4);
    }

    private ModelRenderer cube(int u, int v, int side) {
        ModelRenderer box = new ModelRenderer(this, u, v);
        float corner = -side / 2F;
        box.addBox(corner, corner, corner, side, side, side);
        return box;
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float yaw, float pitch, float scale) {
        EntityLantern mob = (EntityLantern) entity;
        if (mob.deathTime >= 6) return;
        float partial = age - entity.ticksExisted;
        float phase = AnimationClock.sample(mob, "puff", mob.deathTime > 0 ? -1 : mob.puffTick() - 1, partial);
        // Two overlapping envelopes keep the crown anchored while the bell squashes and extends.
        float inflate = ramp(phase, 0, 7) - ramp(phase, 7, 10);
        float jet = ramp(phase, 7, 10) - ramp(phase, 10, 17);
        float death = mob.deathTime == 0 ? 0 : mob.deathTime - 1 + partial;
        float burst = -0.5F * ramp(death, 0, 3) + 1.8F * ramp(death, 3, 6);
        float width = 1 + 0.4F * inflate - 0.45F * jet + burst;
        float height = 1 - 0.4F * inflate + 0.6F * jet + burst;

        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            GL11.glScalef(scale, scale, scale);
            GL11.glTranslatef(0, 11 + 7.5F * (height - 1 - burst), 0);
            GL11.glDisable(GL11.GL_LIGHTING);
            if (emissive) {
                GL11.glScalef(width, height, width);
                GL11.glEnable(GL11.GL_CULL_FACE);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                GL11.glDepthMask(false);
                GL11.glColor4f(0.62F, 0.88F, 0.28F, 0.21F);
                gel.render(1);
                return;
            }
            GL11.glDisable(GL11.GL_CULL_FACE);
            crown(height, 15 + 11.5F * inflate - 17F * jet);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            foot(height, 60 - 51.5F * jet);
            GL11.glScalef(width, height, width);
            bubbles();
            // Draw the inner and outer translucent skins around the opaque bubbles.
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glColor4f(0.72F, 0.77F, 0.5F, 0.5F);
            GL11.glPushMatrix();
            GL11.glScalef(2, 2, 2);
            core.render(1);
            GL11.glPopMatrix();
            GL11.glColor4f(0.3F, 0.35F, 0.26F, 0.6F);
            gel.render(1);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static float ramp(float tick, float start, float end) {
        return MathHelper.sin(MathHelper.clamp_float((tick - start) / (end - start), 0, 1) * (float) Math.PI / 2);
    }

    private void crown(float height, float tilt) {
        GL11.glPushMatrix();
        GL11.glTranslatef(0, -7.5F * height - 0.01F, 0);
        GL11.glRotatef(45, 0, 1, 0);
        GL11.glColor4f(0.48F, 0.51F, 0.4F, 1);
        stem.render(1);
        GL11.glPushMatrix();
        GL11.glRotatef(45, 0, 1, 0);
        GL11.glTranslatef(0, -13, 0);
        GL11.glRotatef(90, 0, 0, 1);
        panel(10, 30, 10, 10, 10, 10, true);
        GL11.glPopMatrix();
        for (int i = 0; i < 4; i++) {
            GL11.glPushMatrix();
            GL11.glRotatef(90 * i, 0, 1, 0);
            GL11.glTranslatef(2, 0, 0.5F);
            GL11.glRotatef(-tilt, 0, 0, 1);
            if ((i & 1) == 0) panel(36, 30, 16, 12, 16, 12, false);
            else panel(12, 42, 12, 16, 16, 12, true);
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
    }

    // The two pairs of leaf faces occupy perpendicular islands on the 64 by 64 skin.
    private static void panel(int u, int v, int w, int h, float length, float width, boolean transpose) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int i = 0; i < 4; i++) {
            int along = i == 1 || i == 2 ? 1 : 0;
            int across = i > 1 ? 1 : 0;
            double s = (u + w * (transpose ? across : along)) / 64D;
            double r = (v + h * (transpose ? along : across)) / 64D;
            t.addVertexWithUV(length * along, 0, width * (across - 0.5), s, r);
        }
        t.draw();
    }

    private void foot(float height, float angle) {
        GL11.glPushMatrix();
        GL11.glTranslatef(0, height * 7.5F, 0);
        GL11.glRotatef(45, 0, 1, 0);
        GL11.glColor4f(0.42F, 0.49F, 0.38F, 0.7F);
        for (int i = 0; i < 4; i++) {
            GL11.glPushMatrix();
            GL11.glRotatef(90 * i, 0, 1, 0);
            GL11.glRotatef(angle, 1, 0, 0);
            lobe.render(1);
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
    }

    private void bubbles() {
        GL11.glColor4f(1, 1, 1, 1);
        bubble(large, 2.6F, 2.5F, 2.8F, 16, 39, 31);
        bubble(large, -2.8F, -3F, 1.8F, 76, 86, 31);
        bubble(small, -2F, 4F, -2.9F, -5, 102, 23);
        bubble(small, 3F, -1.8F, -2.4F, -44, 8, 23);
    }

    private static void bubble(ModelRenderer mesh, float x, float y, float z, float pitch, float yaw, float roll) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, z);
        GL11.glRotatef(roll, 0, 0, 1);
        GL11.glRotatef(yaw, 0, 1, 0);
        GL11.glRotatef(pitch, 1, 0, 0);
        mesh.render(1);
        GL11.glPopMatrix();
    }
}
