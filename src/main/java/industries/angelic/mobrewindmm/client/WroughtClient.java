package industries.angelic.mobrewindmm.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.MinecraftForgeClient;

import org.lwjgl.opengl.GL11;

import com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut;
import com.bobmowzie.mowziesmobs.server.item.ItemHandler;

import cpw.mods.fml.client.registry.RenderingRegistry;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.wrought.AxeAttack;
import industries.angelic.mobrewindmm.common.wrought.Wrought;

public final class WroughtClient extends RenderLiving {

    private static final ResourceLocation METAL = new ResourceLocation(
        MobRewindMM.MODID,
        "textures/entity/wroughtnaut.png");

    public static void register() {
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new AxePose());
        MinecraftForgeClient.registerItemRenderer(ItemHandler.INSTANCE.wrought_helmet, null);
        MinecraftForgeClient.registerItemRenderer(ItemHandler.INSTANCE.wrought_axe, new WroughtAxe());
        RenderingRegistry.registerEntityRenderingHandler(EntityWroughtnaut.class, new WroughtClient());
        RenderingRegistry.registerEntityRenderingHandler(AxeAttack.class, new Debris());
        FrostEffects.wrought = entity -> entity instanceof EntityWroughtnaut boss && Wrought.engaged(boss);
    }

    private WroughtClient() {
        super(new WroughtModel(), 1);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return METAL;
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase mob) {
        return 0;
    }

    private static final class Debris extends Render {

        private final RenderBlocks blocks = new RenderBlocks();

        @Override
        protected ResourceLocation getEntityTexture(Entity e) {
            return TextureMap.locationBlocksTexture;
        }

        @Override
        public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
            AxeAttack effect = (AxeAttack) e;
            if (effect.user() != 0 || effect.data() == 0) return;
            Block block = Block.getBlockById(effect.data() >>> 4);
            GL11.glPushMatrix();
            GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT);
            try {
                GL11.glTranslated(x, y - .5, z);
                bindEntityTexture(e);
                blocks.renderBlockAsItem(block, effect.data() & 15, e.getBrightness(partial));
            } finally {
                GL11.glPopAttrib();
                GL11.glPopMatrix();
            }
        }
    }
}
