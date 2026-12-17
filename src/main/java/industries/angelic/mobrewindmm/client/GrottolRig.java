package industries.angelic.mobrewindmm.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.MathHelper;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.common.io.ByteStreams;

import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewindmm.MobRewindMM;

/**
 * The pinned jar stores this model in a class instead of a geometry file. Read literal model data
 * once, without defining the class, linking modern Minecraft or executing any of its instructions.
 */
final class GrottolRig {

    private static final String ENTRY = "com/bobmowzie/mowziesmobs/client/model/entity/ModelGrottol.class";
    private final Map<String, Bone> bones = new HashMap<>();
    private final List<Bone> all = new ArrayList<>();
    final Clip idle = new Clip();
    final Clip death = new Clip();
    final Clip burrow = new Clip();

    GrottolRig(ModelBase model) {
        try (InputStream input = DepEnsurerAPI.open(MobRewindMM.MODID, "mm182", ENTRY)) {
            if (input == null) throw new IOException("Missing " + ENTRY);
            byte[] data = ByteStreams.toByteArray(input);
            // Forge's ASM 5 rejects Java 17's header. This model uses only Java 8 constant pool tags.
            data[7] = Opcodes.V1_8;
            ClassNode node = new ClassNode();
            new ClassReader(data).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            for (MethodNode method : node.methods) {
                if ("<init>".equals(method.name)) readBones(model, method);
                if ("animate".equals(method.name) && (method.access & Opcodes.ACC_BRIDGE) == 0) readClips(method);
            }
            if (bones.size() != 44 || idle.end != 47 || death.end != 53 || burrow.end != 60)
                throw new IllegalStateException("Unexpected Grottol skeleton or animation lengths");
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read Grottol model data from Mowzie's Mobs 1.8.2", e);
        }
    }

    Bone bone(String name) {
        Bone part = bones.get(name);
        if (part == null) throw new IllegalStateException("Unknown Grottol bone " + name);
        return part;
    }

    void reset() {
        for (int i = 0; i < all.size(); i++) all.get(i)
            .reset();
    }

    private void readBones(ModelBase model, MethodNode method) {
        int links = 0, boxes = 0;
        for (AbstractInsnNode op : method.instructions.toArray()) {
            if (op.getOpcode() == Opcodes.PUTFIELD) {
                FieldInsnNode field = (FieldInsnNode) op;
                if (field.desc.endsWith("/AdvancedModelRenderer;")) {
                    AbstractInsnNode constructor = op.getPrevious();
                    Bone part = new Bone(model, (int) number(constructor, 2), (int) number(constructor, 1));
                    bones.put(field.name, part);
                    all.add(part);
                } else if ("mirror".equals(field.name)) {
                    bone(field(op, 2)).mirror = number(op, 1) != 0;
                }
            }
            if (!(op instanceof MethodInsnNode)) continue;
            switch (((MethodInsnNode) op).name) {
                case "setRotationPoint" -> bone(field(op, 4))
                    .setRotationPoint(number(op, 3), number(op, 2), number(op, 1));
                case "setRotateAngle" -> {
                    Bone part = bone(field(op, 4));
                    part.rx = number(op, 3);
                    part.ry = number(op, 2);
                    part.rz = number(op, 1);
                }
                case "addBox" -> {
                    int w = (int) number(op, 4), h = (int) number(op, 3), d = (int) number(op, 2);
                    if (w > 0 && h > 0 && d > 0) {
                        bone(field(op, 8)).addBox(number(op, 7), number(op, 6), number(op, 5), w, h, d, number(op, 1));
                        boxes++;
                    }
                }
                case "addChild" -> {
                    bone(field(op, 3)).addChild(bone(field(op, 1)));
                    links++;
                }
            }
        }
        if (links != 42 || boxes != 35) throw new IllegalStateException("Incomplete Grottol geometry");
        for (Bone part : all) {
            part.x = part.rotationPointX;
            part.y = part.rotationPointY;
            part.z = part.rotationPointZ;
        }
    }

    private void readClips(MethodNode method) {
        Clip clip = null;
        List<Offset> pose = null;
        for (AbstractInsnNode op : method.instructions.toArray()) {
            if (!(op instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) op;
            if (!call.owner.endsWith("/MMModelAnimator")) continue;
            switch (call.name) {
                case "setAnimation" -> {
                    String name = field(op, 1);
                    if ("IDLE_ANIMATION".equals(name)) clip = idle;
                    else if ("DIE_ANIMATION".equals(name)) clip = death;
                    else if ("BURROW_ANIMATION".equals(name)) clip = burrow;
                    else throw new IllegalStateException("Unknown Grottol animation " + name);
                }
                case "startKeyframe", "resetKeyframe" -> {
                    pose = new ArrayList<>();
                    clip.add((int) number(op, 1), pose);
                }
                case "setStaticKeyframe" -> clip.add((int) number(op, 1), pose);
                case "rotate", "move" -> pose.add(
                    new Offset(
                        bone(field(op, 4)),
                        "move".equals(call.name),
                        number(op, 3),
                        number(op, 2),
                        number(op, 1)));
            }
        }
    }

    // Operands are literal pushes immediately before a field write or a model builder call.
    private static AbstractInsnNode before(AbstractInsnNode op, int count) {
        while (count-- > 0) op = op.getPrevious();
        return op;
    }

    private static String field(AbstractInsnNode op, int index) {
        return ((FieldInsnNode) before(op, index)).name;
    }

    private static float number(AbstractInsnNode op, int index) {
        AbstractInsnNode arg = before(op, index);
        if (arg instanceof LdcInsnNode) return ((Number) ((LdcInsnNode) arg).cst).floatValue();
        if (arg instanceof IntInsnNode) return ((IntInsnNode) arg).operand;
        int code = arg.getOpcode();
        if (code >= Opcodes.FCONST_0 && code <= Opcodes.FCONST_2) return code - Opcodes.FCONST_0;
        if (code >= Opcodes.ICONST_M1 && code <= Opcodes.ICONST_5) return code - Opcodes.ICONST_0;
        throw new IllegalStateException("Expected a model constant at opcode " + code);
    }

    static final class Bone extends ModelRenderer {

        private float x, y, z, rx, ry, rz;

        Bone(ModelBase model, int u, int v) {
            super(model, u, v);
        }

        void reset() {
            setRotationPoint(x, y, z);
            rotateAngleX = rx;
            rotateAngleY = ry;
            rotateAngleZ = rz;
        }
    }

    private static final class Offset {

        final Bone part;
        final boolean move;
        final float x, y, z;

        Offset(Bone part, boolean move, float x, float y, float z) {
            this.part = part;
            this.move = move;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        void apply(float weight) {
            if (move) {
                part.rotationPointX += weight * x;
                part.rotationPointY += weight * y;
                part.rotationPointZ += weight * z;
            } else {
                part.rotateAngleX += weight * x;
                part.rotateAngleY += weight * y;
                part.rotateAngleZ += weight * z;
            }
        }
    }

    private static final class Frame {

        final int end;
        final List<Offset> pose;

        Frame(int end, List<Offset> pose) {
            this.end = end;
            this.pose = pose;
        }

        void apply(float weight) {
            for (int i = 0; i < pose.size(); i++) pose.get(i)
                .apply(weight);
        }
    }

    static final class Clip {

        private final List<Frame> frames = new ArrayList<>();
        private int end;

        void add(int duration, List<Offset> pose) {
            end += duration;
            frames.add(new Frame(end, pose));
        }

        void apply(float tick) {
            Frame previous = null;
            for (int i = 0; i < frames.size(); i++) {
                Frame next = frames.get(i);
                if (tick < next.end) {
                    if (previous != null && previous.pose == next.pose) next.apply(1);
                    else {
                        int start = previous == null ? 0 : previous.end;
                        float progress = (tick - start) / (next.end - start);
                        float weight = MathHelper.sin((float) (progress * Math.PI / 2));
                        if (previous != null) previous.apply(1 - weight);
                        next.apply(weight);
                    }
                    return;
                }
                previous = next;
            }
            if (previous != null) previous.apply(1);
        }
    }
}
