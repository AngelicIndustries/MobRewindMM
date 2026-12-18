package industries.angelic.mobrewindmm.client;

import static industries.angelic.mobrewindmm.client.ModelRig.number;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class WroughtHelmet extends ModelBiped {

    private static final WroughtHelmet HELM = new WroughtHelmet();

    public static ModelBiped wornBy(EntityLivingBase wearer) {
        HELM.isChild = wearer.isChild();
        HELM.isSneak = wearer.isSneaking();
        HELM.isRiding = wearer.isRiding();
        return HELM;
    }

    private WroughtHelmet() {
        bipedHead.cubeList.clear();
        bipedBody.isHidden = bipedHeadwear.isHidden = bipedRightArm.isHidden = bipedLeftArm.isHidden = bipedLeftLeg.isHidden = bipedRightLeg.isHidden = true;
        try {
            ClassNode model = ModelRig.readClass("com/bobmowzie/mowziesmobs/client/model/armor/WroughtHelmModel.class");
            for (MethodNode method : model.methods)
                if ("createArmorLayer".equals(method.name) && readLayer(method) == 9) return;
            throw new IllegalStateException("Missing Wrought Helm parts");
        } catch (IOException e) {
            throw new IllegalStateException("Missing Wrought Helm", e);
        }
    }

    // Track the mesh builder's local PartDefinition slots to attach each cube to its own pivot.
    private int readLayer(MethodNode method) {
        Map<Integer, ModelRenderer> slots = new HashMap<>();
        ModelRenderer parent = null, part = null;
        for (AbstractInsnNode op : method.instructions.toArray()) {
            if (op.getOpcode() == Opcodes.ALOAD) parent = slots.get(((VarInsnNode) op).var);
            if (!(op instanceof MethodInsnNode call)) continue;
            switch (call.name) {
                case "m_171597_" -> slots.put(((VarInsnNode) op.getNext()).var, bipedHead);
                case "m_171514_" -> part = new ModelRenderer(this, (int) number(op, 2), (int) number(op, 1));
                case "m_171480_" -> part.mirror = true;
                case "m_171488_" -> part.addBox(
                    number(op, 10),
                    number(op, 9),
                    number(op, 8),
                    (int) number(op, 7),
                    (int) number(op, 6),
                    (int) number(op, 5),
                    number(op, 2));
                case "m_171423_" -> {
                    part.setRotationPoint(number(op, 6), number(op, 5), number(op, 4));
                    part.rotateAngleX = number(op, 3);
                    part.rotateAngleY = number(op, 2);
                    part.rotateAngleZ = number(op, 1);
                }
                case "m_171419_" -> part.setRotationPoint(number(op, 3), number(op, 2), number(op, 1));
                case "m_171599_" -> {
                    parent.addChild(part);
                    slots.put(((VarInsnNode) op.getNext()).var, part);
                }
            }
        }
        return slots.size() - 1;
    }
}
