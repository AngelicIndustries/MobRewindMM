package industries.angelic.mobrewindmm.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Put the mask on the actual head part so animated player models can move it independently. */
public final class MaskArmor extends ModelBiped {

    private Entity wearer;
    private float age;

    public MaskArmor(ModelBiped mask) {
        bipedBody.isHidden = bipedHeadwear.isHidden = true;
        bipedLeftArm.isHidden = bipedRightArm.isHidden = true;
        bipedLeftLeg.isHidden = bipedRightLeg.isHidden = true;
        bipedHead.cubeList.clear();
        bipedHead.addChild(new ModelRenderer(this) {

            @Override
            public void render(float scale) {
                // The outer head already supplies pitch, yaw and the sneak offset.
                mask.isSneak = mask.isChild = mask.aimedBow = false;
                mask.render(wearer, 0, 0, age, 0, 0, scale);
            }
        });
    }

    @Override
    public void render(Entity entity, float swing, float amount, float ticks, float yaw, float pitch, float scale) {
        wearer = entity;
        age = ticks;
        isSneak = entity.isSneaking();
        isChild = entity instanceof net.minecraft.entity.EntityLivingBase living && living.isChild();
        super.render(entity, swing, amount, ticks, yaw, pitch, scale);
    }
}
