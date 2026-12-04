package net.minecraft.util;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.CorruptedFrameException;
import java.util.List;
import net.minecraft.network.PacketBuffer;

public class MessageDeserializer2 extends ByteToMessageDecoder
{
    @Override
    protected void decode(ChannelHandlerContext p_decode_1_, ByteBuf p_decode_2_, List<Object> p_decode_3_) throws Exception
    {
        p_decode_2_.markReaderIndex();
        byte[] bytes = new byte[3];

        for (int index = 0; index < bytes.length; index++)
        {
            if (!p_decode_2_.isReadable())
            {
                p_decode_2_.resetReaderIndex();
                return;
            }

            bytes[index] = p_decode_2_.readByte();

            if (bytes[index] >= 0)
            {
                PacketBuffer packetBuffer = new PacketBuffer(Unpooled.wrappedBuffer(bytes));

                try
                {
                    int packetLength = packetBuffer.readVarIntFromBuffer();

                    if (p_decode_2_.readableBytes() >= packetLength)
                    {
                        p_decode_3_.add(p_decode_2_.readBytes(packetLength));
                        return;
                    }

                    p_decode_2_.resetReaderIndex();
                }
                finally
                {
                    packetBuffer.release();
                }

                return;
            }
        }

        throw new CorruptedFrameException("length wider than 21-bit");
    }
}
