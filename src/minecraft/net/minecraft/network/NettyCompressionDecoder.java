package net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

public class NettyCompressionDecoder extends ByteToMessageDecoder
{
    private final Inflater inflater;
    private int treshold;

    public NettyCompressionDecoder(int treshold)
    {
        this.treshold = treshold;
        this.inflater = new Inflater();
    }

    @Override
    protected void decode(ChannelHandlerContext p_decode_1_, ByteBuf p_decode_2_, List<Object> p_decode_3_) throws Exception, DataFormatException
    {
        if (p_decode_2_.readableBytes() != 0)
        {
            PacketBuffer packetBuffer = new PacketBuffer(p_decode_2_);
            int uncompressedLength = packetBuffer.readVarIntFromBuffer();

            if (uncompressedLength == 0)
            {
                p_decode_3_.add(packetBuffer.readBytes(packetBuffer.readableBytes()));
            }
            else
            {
                if (uncompressedLength < this.treshold)
                {
                    throw new DecoderException("Badly compressed packet - size of " + uncompressedLength + " is below server threshold of " + this.treshold);
                }

                if (uncompressedLength > 2097152)
                {
                    throw new DecoderException("Badly compressed packet - size of " + uncompressedLength + " is larger than protocol maximum of " + 2097152);
                }

                byte[] bytes = new byte[packetBuffer.readableBytes()];
                packetBuffer.readBytes(bytes);
                this.inflater.setInput(bytes);
                byte[] inflatedBytes = new byte[uncompressedLength];
                this.inflater.inflate(inflatedBytes);
                p_decode_3_.add(Unpooled.wrappedBuffer(inflatedBytes));
                this.inflater.reset();
            }
        }
    }

    public void setCompressionTreshold(int treshold)
    {
        this.treshold = treshold;
    }
}
