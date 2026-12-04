package net.minecraft.network;

import com.google.common.base.Charsets;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.net.InetSocketAddress;
import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class PingResponseHandler extends ChannelInboundHandlerAdapter
{
    private static final Logger logger = LogManager.getLogger();
    private NetworkSystem networkSystem;

    public PingResponseHandler(NetworkSystem networkSystemIn)
    {
        this.networkSystem = networkSystemIn;
    }

    @Override
    public void channelRead(ChannelHandlerContext p_channelRead_1_, Object p_channelRead_2_) throws Exception
    {
        ByteBuf byteBuf = (ByteBuf)p_channelRead_2_;
        byteBuf.markReaderIndex();
        boolean shouldPassThrough = true;

        try
        {
            try
            {
                if (byteBuf.readUnsignedByte() != 254)
                {
                    return;
                }

                InetSocketAddress inetSocketAddress = (InetSocketAddress)p_channelRead_1_.channel().remoteAddress();
                MinecraftServer server = this.networkSystem.getServer();
                int remainingBytes = byteBuf.readableBytes();

                switch (remainingBytes)
                {
                    case 0:
                        logger.debug("Ping: (<1.3.x) from {}:{}", inetSocketAddress.getAddress(), inetSocketAddress.getPort());
                        String string = String.format(
                                        "%s\u00a7%d\u00a7%d", server.getMOTD(), server.getCurrentPlayerCount(), server.getMaxPlayers()
                                    );
                        this.writeAndFlush(p_channelRead_1_, this.getStringBuffer(string));
                        break;

                    case 1:
                        if (byteBuf.readUnsignedByte() != 1)
                        {
                            return;
                        }

                        logger.debug("Ping: (1.4-1.5.x) from {}:{}", inetSocketAddress.getAddress(), inetSocketAddress.getPort());
                        String versionedResponse = String.format(
                                        "\u00a71\u0000%d\u0000%s\u0000%s\u0000%d\u0000%d",
                                        127,
                                        server.getMinecraftVersion(),
                                        server.getMOTD(),
                                        server.getCurrentPlayerCount(),
                                        server.getMaxPlayers()
                                    );
                        this.writeAndFlush(p_channelRead_1_, this.getStringBuffer(versionedResponse));
                        break;

                    default:
                        boolean isValidPingHost = byteBuf.readUnsignedByte() == 1;
                        isValidPingHost &= byteBuf.readUnsignedByte() == 250;
                        isValidPingHost &= "MC|PingHost".equals(byteBuf.readCharSequence(byteBuf.readShort() * 2, Charsets.UTF_16BE).toString());
                        int hostDataLength = byteBuf.readUnsignedShort();
                        isValidPingHost &= byteBuf.readUnsignedByte() >= 73;
                        int hostByteCount = byteBuf.readShort() * 2;
                        byteBuf.skipBytes(hostByteCount);
                        isValidPingHost &= 3 + hostByteCount + 4 == hostDataLength;
                        isValidPingHost &= byteBuf.readInt() <= 65535;
                        isValidPingHost &= byteBuf.readableBytes() == 0;

                        if (!isValidPingHost)
                        {
                            return;
                        }

                        logger.debug("Ping: (1.6) from {}:{}", inetSocketAddress.getAddress(), inetSocketAddress.getPort());
                        String pingHostResponse = String.format(
                                       "\u00a71\u0000%d\u0000%s\u0000%s\u0000%d\u0000%d",
                                       127,
                                       server.getMinecraftVersion(),
                                       server.getMOTD(),
                                       server.getCurrentPlayerCount(),
                                       server.getMaxPlayers()
                                   );
                        ByteBuf stringBuffer = this.getStringBuffer(pingHostResponse);

                        try
                        {
                            this.writeAndFlush(p_channelRead_1_, stringBuffer);
                        }
                        finally
                        {
                            stringBuffer.release();
                        }
                }

                byteBuf.release();
                shouldPassThrough = false;
            }
            catch (RuntimeException runtimeException)
            {
            }
        }
        finally
        {
            if (shouldPassThrough)
            {
                byteBuf.resetReaderIndex();
                p_channelRead_1_.channel().pipeline().remove("legacy_query");
                p_channelRead_1_.fireChannelRead(p_channelRead_2_);
            }
        }
    }

    private void writeAndFlush(ChannelHandlerContext ctx, ByteBuf data)
    {
        ctx.pipeline().firstContext().writeAndFlush(data).addListener(ChannelFutureListener.CLOSE);
    }

    private ByteBuf getStringBuffer(String string)
    {
        ByteBuf byteBuf = Unpooled.buffer();
        byteBuf.writeByte(255);
        char[] chars = string.toCharArray();
        byteBuf.writeShort(chars.length);

        for (char character : chars)
        {
            byteBuf.writeChar(character);
        }

        return byteBuf;
    }
}
