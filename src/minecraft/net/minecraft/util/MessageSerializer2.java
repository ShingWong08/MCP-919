package net.minecraft.util;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import net.minecraft.network.PacketBuffer;

public class MessageSerializer2 extends MessageToByteEncoder<ByteBuf>
{
    protected void encode(ChannelHandlerContext p_encode_1_, ByteBuf p_encode_2_, ByteBuf p_encode_3_) throws Exception
    {
        int input = p_encode_2_.readableBytes();
        int varIntSize = PacketBuffer.getVarIntSize(input);

        if (varIntSize > 3)
        {
            throw new IllegalArgumentException("unable to fit " + input + " into " + 3);
        }

        PacketBuffer packetBuffer = new PacketBuffer(p_encode_3_);
        packetBuffer.ensureWritable(varIntSize + input);
        packetBuffer.writeVarIntToBuffer(input);
        packetBuffer.writeBytes(p_encode_2_, p_encode_2_.readerIndex(), input);
    }
}
