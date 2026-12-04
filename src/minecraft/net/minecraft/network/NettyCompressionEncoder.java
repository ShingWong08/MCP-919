package net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import java.util.zip.Deflater;

public class NettyCompressionEncoder extends MessageToByteEncoder<ByteBuf>
{
    private final byte[] buffer = new byte[8192];
    private final Deflater deflater;
    private int treshold;

    public NettyCompressionEncoder(int treshold)
    {
        this.treshold = treshold;
        this.deflater = new Deflater();
    }

    protected void encode(ChannelHandlerContext p_encode_1_, ByteBuf p_encode_2_, ByteBuf p_encode_3_) throws Exception
    {
        int uncompressedLength = p_encode_2_.readableBytes();
        PacketBuffer packetBuffer = new PacketBuffer(p_encode_3_);

        if (uncompressedLength < this.treshold)
        {
            packetBuffer.writeVarIntToBuffer(0);
            packetBuffer.writeBytes(p_encode_2_);
        }
        else
        {
            byte[] bytes = new byte[uncompressedLength];
            p_encode_2_.readBytes(bytes);
            packetBuffer.writeVarIntToBuffer(bytes.length);
            this.deflater.setInput(bytes, 0, uncompressedLength);
            this.deflater.finish();

            while (!this.deflater.finished())
            {
                int p_writeBytes_3_ = this.deflater.deflate(this.buffer);
                packetBuffer.writeBytes(this.buffer, 0, p_writeBytes_3_);
            }

            this.deflater.reset();
        }
    }

    public void setCompressionTreshold(int treshold)
    {
        this.treshold = treshold;
    }
}
