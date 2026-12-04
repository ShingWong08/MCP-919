package net.minecraft.client.network;

import com.google.common.base.Charsets;
import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelException;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.nio.NioSocketChannel;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerAddress;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.EnumConnectionState;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.ServerStatusResponse;
import net.minecraft.network.handshake.client.C00Handshake;
import net.minecraft.network.status.INetHandlerStatusClient;
import net.minecraft.network.status.client.C00PacketServerQuery;
import net.minecraft.network.status.client.C01PacketPing;
import net.minecraft.network.status.server.S00PacketServerInfo;
import net.minecraft.network.status.server.S01PacketPong;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class OldServerPinger
{
    private static final Splitter PING_RESPONSE_SPLITTER = Splitter.on('\u0000').limit(6);
    private static final Logger logger = LogManager.getLogger();
    private final List<NetworkManager> pingDestinations = Collections.synchronizedList(Lists.newArrayList());

    public void ping(final ServerData server) throws UnknownHostException
    {
        ServerAddress serverAddress = ServerAddress.fromString(server.serverIP);
        final NetworkManager networkManager = NetworkManager.createNetworkManagerAndConnect(
                InetAddress.getByName(serverAddress.getIP()), serverAddress.getPort(), false
                                              );
        this.pingDestinations.add(networkManager);
        server.serverMOTD = "Pinging...";
        server.pingToServer = -1L;
        server.playerList = null;
        networkManager.setNetHandler(
            new INetHandlerStatusClient()
            {
                private boolean isSuccessful = false;
                private boolean hasReceivedStatus = false;
                private long pingSentTime = 0L;
                @Override
                public void handleServerInfo(S00PacketServerInfo packetIn)
                {
                    if (this.hasReceivedStatus)
                    {
                        networkManager.closeChannel(new ChatComponentText("Received unrequested status"));
                    }
                    else
                    {
                        this.hasReceivedStatus = true;
                        ServerStatusResponse response = packetIn.getResponse();

                        if (response.getServerDescription() != null)
                        {
                            server.serverMOTD = response.getServerDescription().getFormattedText();
                        }
                        else
                        {
                            server.serverMOTD = "";
                        }

                        if (response.getProtocolVersionInfo() != null)
                        {
                            server.gameVersion = response.getProtocolVersionInfo().getName();
                            server.version = response.getProtocolVersionInfo().getProtocol();
                        }
                        else
                        {
                            server.gameVersion = "Old";
                            server.version = 0;
                        }

                        if (response.getPlayerCountData() != null)
                        {
                            server.populationInfo = EnumChatFormatting.GRAY
                                                        + ""
                                                        + response.getPlayerCountData().getOnlinePlayerCount()
                                                        + ""
                                                        + EnumChatFormatting.DARK_GRAY
                                                        + "/"
                                                        + EnumChatFormatting.GRAY
                                                        + response.getPlayerCountData().getMaxPlayers();

                            if (ArrayUtils.isNotEmpty(response.getPlayerCountData().getPlayers()))
                            {
                                StringBuilder stringBuilder = new StringBuilder();

                                for (GameProfile gameProfile : response.getPlayerCountData().getPlayers())
                                {
                                    if (stringBuilder.length() > 0)
                                    {
                                        stringBuilder.append("\n");
                                    }

                                    stringBuilder.append(gameProfile.name());
                                }

                                if (response.getPlayerCountData().getPlayers().length < response.getPlayerCountData().getOnlinePlayerCount())
                                {
                                    if (stringBuilder.length() > 0)
                                    {
                                        stringBuilder.append("\n");
                                    }

                                    stringBuilder.append("... and ")
                                    .append(response.getPlayerCountData().getOnlinePlayerCount() - response.getPlayerCountData().getPlayers().length)
                                    .append(" more ...");
                                }

                                server.playerList = stringBuilder.toString();
                            }
                        }
                        else
                        {
                            server.populationInfo = EnumChatFormatting.DARK_GRAY + "???";
                        }

                        if (response.getFavicon() != null)
                        {
                            String favicon = response.getFavicon();

                            if (favicon.startsWith("data:image/png;base64,"))
                            {
                                server.setBase64EncodedIconData(favicon.substring("data:image/png;base64,".length()));
                            }
                            else
                            {
                                OldServerPinger.logger.error("Invalid server icon (unknown format)");
                            }
                        }
                        else
                        {
                            server.setBase64EncodedIconData(null);
                        }

                        this.pingSentTime = Minecraft.getSystemTime();
                        networkManager.sendPacket(new C01PacketPing(this.pingSentTime));
                        this.isSuccessful = true;
                    }
                }
                @Override
                public void handlePong(S01PacketPong packetIn)
                {
                    long sentTime = this.pingSentTime;
                    long systemTime = Minecraft.getSystemTime();
                    server.pingToServer = systemTime - sentTime;
                    networkManager.closeChannel(new ChatComponentText("Finished"));
                }
                @Override
                public void onDisconnect(IChatComponent reason)
                {
                    if (!this.isSuccessful)
                    {
                        OldServerPinger.logger.error("Can't ping " + server.serverIP + ": " + reason.getUnformattedText());
                        server.serverMOTD = EnumChatFormatting.DARK_RED + "Can't connect to server.";
                        server.populationInfo = "";
                        OldServerPinger.this.tryCompatibilityPing(server);
                    }
                }
            }
        );

        try
        {
            networkManager.sendPacket(new C00Handshake(47, serverAddress.getIP(), serverAddress.getPort(), EnumConnectionState.STATUS));
            networkManager.sendPacket(new C00PacketServerQuery());
        }
        catch (Throwable throwable)
        {
            logger.error(throwable);
        }
    }

    private void tryCompatibilityPing(final ServerData server)
    {
        final ServerAddress serverAddress = ServerAddress.fromString(server.serverIP);
        new Bootstrap().group(NetworkManager.CLIENT_NIO_EVENTLOOP.getValue()).handler(new ChannelInitializer<Channel>()
        {
            @Override
            protected void initChannel(Channel p_initChannel_1_) throws Exception
            {
                try
                {
                    p_initChannel_1_.config().setOption(ChannelOption.TCP_NODELAY, true);
                }
                catch (ChannelException channelException)
                {
                }

                p_initChannel_1_.pipeline().addLast(new SimpleChannelInboundHandler<ByteBuf>()
                {
                    @Override
                    public void channelActive(ChannelHandlerContext p_channelActive_1_) throws Exception
                    {
                        super.channelActive(p_channelActive_1_);
                        ByteBuf byteBuf = Unpooled.buffer();

                        try
                        {
                            byteBuf.writeByte(254);
                            byteBuf.writeByte(1);
                            byteBuf.writeByte(250);
                            char[] chars = "MC|PingHost".toCharArray();
                            byteBuf.writeShort(chars.length);

                            for (char channelNameChar : chars)
                            {
                                byteBuf.writeChar(channelNameChar);
                            }

                            byteBuf.writeShort(7 + 2 * serverAddress.getIP().length());
                            byteBuf.writeByte(127);
                            chars = serverAddress.getIP().toCharArray();
                            byteBuf.writeShort(chars.length);

                            for (char hostChar : chars)
                            {
                                byteBuf.writeChar(hostChar);
                            }

                            byteBuf.writeInt(serverAddress.getPort());
                            p_channelActive_1_.channel().writeAndFlush(byteBuf).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
                        }
                        finally
                        {
                            byteBuf.release();
                        }
                    }
                    protected void channelRead0(ChannelHandlerContext p_channelRead0_1_, ByteBuf p_channelRead0_2_) throws Exception
                    {
                        short packetId = p_channelRead0_2_.readUnsignedByte();

                        if (packetId == 255)
                        {
                            String string = p_channelRead0_2_.readCharSequence(p_channelRead0_2_.readShort() * 2, Charsets.UTF_16BE).toString();
                            String[] strings = Iterables.toArray(OldServerPinger.PING_RESPONSE_SPLITTER.split(string), String.class);

                            if ("\u00a71".equals(strings[0]))
                            {
                                int protocolVersion = MathHelper.parseIntWithDefault(strings[1], 0);
                                String gameVersion = strings[2];
                                String serverMOTD = strings[3];
                                int onlinePlayers = MathHelper.parseIntWithDefault(strings[4], -1);
                                int maxPlayers = MathHelper.parseIntWithDefault(strings[5], -1);
                                server.version = -1;
                                server.gameVersion = gameVersion;
                                server.serverMOTD = serverMOTD;
                                server.populationInfo = EnumChatFormatting.GRAY + "" + onlinePlayers + "" + EnumChatFormatting.DARK_GRAY + "/" + EnumChatFormatting.GRAY + maxPlayers;
                            }
                        }

                        p_channelRead0_1_.close();
                    }
                    @Override
                    public void exceptionCaught(ChannelHandlerContext p_exceptionCaught_1_, Throwable p_exceptionCaught_2_) throws Exception
                    {
                        p_exceptionCaught_1_.close();
                    }
                });
            }
        }).channel(NioSocketChannel.class).connect(serverAddress.getIP(), serverAddress.getPort());
    }

    public void pingPendingNetworks()
    {
        synchronized (this.pingDestinations)
        {
            Iterator<NetworkManager> iterator = this.pingDestinations.iterator();

            while (iterator.hasNext())
            {
                NetworkManager networkManager = iterator.next();

                if (networkManager.isChannelOpen())
                {
                    networkManager.processReceivedPackets();
                }
                else
                {
                    iterator.remove();
                    networkManager.checkDisconnected();
                }
            }
        }
    }

    public void clearPendingNetworks()
    {
        synchronized (this.pingDestinations)
        {
            Iterator<NetworkManager> iterator = this.pingDestinations.iterator();

            while (iterator.hasNext())
            {
                NetworkManager networkManager = iterator.next();

                if (networkManager.isChannelOpen())
                {
                    iterator.remove();
                    networkManager.closeChannel(new ChatComponentText("Cancelled"));
                }
            }
        }
    }
}
