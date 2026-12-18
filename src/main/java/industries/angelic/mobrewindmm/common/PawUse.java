package industries.angelic.mobrewindmm.common;

import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import industries.angelic.mobrewindmm.MobRewindMM;
import io.netty.buffer.ByteBuf;

/** Only the server broadcasts successful uses. Range and potion application stay server-side. */
public final class PawUse implements IMessage {

    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("mobrewindmm:paw");
    private int caster, phase;

    public PawUse() {}

    public static void register() {
        CHANNEL.registerMessage(Handler.class, PawUse.class, 0, Side.CLIENT);
    }

    public static void send(EntityPlayer player, int phase) {
        PawUse message = new PawUse();
        message.caster = player.getEntityId();
        message.phase = phase;
        CHANNEL.sendToAllAround(
            message,
            new NetworkRegistry.TargetPoint(player.dimension, player.posX, player.posY, player.posZ, 64));
    }

    @Override
    public void fromBytes(ByteBuf b) {
        caster = b.readInt();
        phase = b.readUnsignedByte();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(caster);
        b.writeByte(phase);
    }

    public static final class Handler implements IMessageHandler<PawUse, IMessage> {

        @Override
        public IMessage onMessage(PawUse message, MessageContext context) {
            if (message.phase < 5) MobRewindMM.proxy.paw(message.caster, message.phase);
            return null;
        }
    }
}
