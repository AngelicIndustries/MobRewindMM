package industries.angelic.mobrewindmm.client;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.google.gson.Gson;

import industries.angelic.mobrewindmm.MobRewindMM;

/** Read the held axe as a block model. Its inventory sprite is registered on the item atlas. */
final class WroughtAxe implements IItemRenderer, IResourceManagerReloadListener {

    private static final ResourceLocation MODEL = new ResourceLocation(
        MobRewindMM.MODID,
        "models/item/wrought_axe_in_hand.json");
    private static final ResourceLocation SKIN = new ResourceLocation(
        MobRewindMM.MODID,
        "textures/item/wrought_axe.png");
    private Model model;

    WroughtAxe() {
        ((IReloadableResourceManager) Minecraft.getMinecraft()
            .getResourceManager()).registerReloadListener(this);
    }

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        model = null;
        AxePose.clear();
    }

    private Model model() {
        if (model == null) {
            try (Reader reader = new InputStreamReader(
                Minecraft.getMinecraft()
                    .getResourceManager()
                    .getResource(MODEL)
                    .getInputStream(),
                StandardCharsets.UTF_8)) {
                model = new Gson().fromJson(reader, Model.class);
            } catch (IOException e) {
                throw new IllegalStateException("Missing held axe model", e);
            }
        }
        return model;
    }

    @Override
    public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
        return type == ItemRenderType.EQUIPPED_FIRST_PERSON && helper == ItemRendererHelper.EQUIPPED_BLOCK;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        Model mesh = model();
        boolean first = type == ItemRenderType.EQUIPPED_FIRST_PERSON;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT);
        try {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(SKIN);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glColor4f(1, 1, 1, 1);
            if (first) {
                GL11.glTranslatef(.5F, .5F, .5F);
                GL11.glRotatef(-45, 0, 1, 0);
                GL11.glScalef(2.5F, 2.5F, 2.5F);
            } else {
                // Undo ForgeHooksClient's flat sprite and RenderPlayer's sword transforms.
                GL11.glTranslatef(.9375F, .0625F, 0);
                GL11.glRotatef(25, 0, 0, 1);
                GL11.glRotatef(-50, 0, 1, 0);
                GL11.glScalef(2F / 3, 2F / 3, 2F / 3);
                GL11.glTranslatef(0, .3F, 0);
                GL11.glRotatef(-45, 0, 1, 0);
                GL11.glRotatef(100, 1, 0, 0);
                GL11.glScalef(1.6F, -1.6F, 1.6F);
                GL11.glTranslatef(0, -.1875F, 0);
                GL11.glRotatef(-90, 1, 0, 0);
                GL11.glRotatef(180, 0, 1, 0);
            }
            GL11.glScalef(.0625F, .0625F, .0625F);
            if (data.length > 1 && data[1] instanceof EntityLivingBase owner) AxePose.held(owner, first);
            Transform display = mesh.display.get(first ? "firstperson_righthand" : "thirdperson_righthand");
            display.apply();
            GL11.glTranslatef(-8, -8, -8);
            for (Element cube : mesh.elements) cube.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static final class Model {

        Element[] elements;
        Map<String, Transform> display;
    }

    private static final class Transform {

        float[] rotation, translation, scale;

        void apply() {
            if (translation != null) GL11.glTranslatef(translation[0], translation[1], translation[2]);
            if (rotation != null) {
                GL11.glRotatef(rotation[0], 1, 0, 0);
                GL11.glRotatef(rotation[1], 0, 1, 0);
                GL11.glRotatef(rotation[2], 0, 0, 1);
            }
            if (scale != null) GL11.glScalef(scale[0], scale[1], scale[2]);
        }
    }

    private static final class Rotation {

        float angle;
        String axis;
        float[] origin;
    }

    private static final class Face {

        float[] uv;
        int rotation;
    }

    private static final class Element {

        float[] from, to;
        Rotation rotation;
        Map<String, Face> faces;
        // Corner indices use X, Y and Z as bits zero through two, in UV order.
        private static final String[] SIDES = { "north", "south", "east", "west", "up", "down" };
        private static final int[][] CORNERS = { { 3, 1, 0, 2 }, { 6, 4, 5, 7 }, { 7, 5, 1, 3 }, { 2, 0, 4, 6 },
            { 2, 6, 7, 3 }, { 4, 0, 1, 5 } };

        void draw() {
            GL11.glPushMatrix();
            try {
                if (rotation != null && rotation.angle != 0) {
                    float[] o = rotation.origin;
                    GL11.glTranslatef(o[0], o[1], o[2]);
                    GL11.glRotatef(
                        rotation.angle,
                        rotation.axis.equals("x") ? 1 : 0,
                        rotation.axis.equals("y") ? 1 : 0,
                        rotation.axis.equals("z") ? 1 : 0);
                    GL11.glTranslatef(-o[0], -o[1], -o[2]);
                }
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                for (int i = 0; i < 6; i++) {
                    Face f = faces.get(SIDES[i]);
                    if (f == null) continue;
                    t.setNormal(
                        i == 2 ? 1 : i == 3 ? -1 : 0,
                        i == 4 ? 1 : i == 5 ? -1 : 0,
                        i == 0 ? -1 : i == 1 ? 1 : 0);
                    for (int k = 0; k < 4; k++) {
                        int c = CORNERS[i][k], uv = (k + f.rotation / 90) & 3;
                        t.addVertexWithUV(
                            (c & 1) == 0 ? from[0] : to[0],
                            (c & 2) == 0 ? from[1] : to[1],
                            (c & 4) == 0 ? from[2] : to[2],
                            f.uv[uv < 2 ? 0 : 2] / 16,
                            f.uv[uv == 0 || uv == 3 ? 1 : 3] / 16);
                    }
                }
                t.draw();
            } finally {
                GL11.glPopMatrix();
            }
        }
    }
}
