package net.minecraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import javax.crypto.Cipher;
import javax.crypto.ShortBufferException;

public class NettyEncryptionTranslator
{
    private final Cipher cipher;
    private byte[] inputBuffer = new byte[0];
    private byte[] outputBuffer = new byte[0];

    protected NettyEncryptionTranslator(Cipher cipherIn)
    {
        this.cipher = cipherIn;
    }

    private byte[] bufToBytes(ByteBuf buf)
    {
        int byteCount = buf.readableBytes();

        if (this.inputBuffer.length < byteCount)
        {
            this.inputBuffer = new byte[byteCount];
        }

        buf.readBytes(this.inputBuffer, 0, byteCount);
        return this.inputBuffer;
    }

    protected ByteBuf decipher(ChannelHandlerContext ctx, ByteBuf buffer) throws ShortBufferException
    {
        int byteCount = buffer.readableBytes();
        byte[] bytes = this.bufToBytes(buffer);
        ByteBuf byteBuf = ctx.alloc().heapBuffer(this.cipher.getOutputSize(byteCount));
        byteBuf.writerIndex(this.cipher.update(bytes, 0, byteCount, byteBuf.array(), byteBuf.arrayOffset()));
        return byteBuf;
    }

    protected void cipher(ByteBuf in, ByteBuf out) throws ShortBufferException
    {
        int byteCount = in.readableBytes();
        byte[] bytes = this.bufToBytes(in);
        int outputSize = this.cipher.getOutputSize(byteCount);

        if (this.outputBuffer.length < outputSize)
        {
            this.outputBuffer = new byte[outputSize];
        }

        out.writeBytes(this.outputBuffer, 0, this.cipher.update(bytes, 0, byteCount, this.outputBuffer));
    }
}
