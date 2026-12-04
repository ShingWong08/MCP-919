package net.minecraft.client.network;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.net.SocketTimeoutException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ThreadLanServerPing;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LanServerDetector
{
    private static final AtomicInteger ATOMIC_COUNTER = new AtomicInteger(0);
    private static final Logger logger = LogManager.getLogger();

    public static class LanServer
    {
        private String lanServerMotd;
        private String lanServerIpPort;
        private long timeLastSeen;

        public LanServer(String motd, String address)
        {
            this.lanServerMotd = motd;
            this.lanServerIpPort = address;
            this.timeLastSeen = Minecraft.getSystemTime();
        }

        public String getServerMotd()
        {
            return this.lanServerMotd;
        }

        public String getServerIpPort()
        {
            return this.lanServerIpPort;
        }

        public void updateLastSeen()
        {
            this.timeLastSeen = Minecraft.getSystemTime();
        }
    }

    public static class LanServerList
    {
        private List<LanServerDetector.LanServer> listOfLanServers = Lists.newArrayList();
        boolean wasUpdated;

        public synchronized boolean getWasUpdated()
        {
            return this.wasUpdated;
        }

        public synchronized void setWasNotUpdated()
        {
            this.wasUpdated = false;
        }

        public synchronized List<LanServerDetector.LanServer> getLanServers()
        {
            return Collections.unmodifiableList(this.listOfLanServers);
        }

        public synchronized void addServer(String pingResponse, InetAddress ipAddress)
        {
            String motd = ThreadLanServerPing.getMotdFromPingResponse(pingResponse);
            String ad = ThreadLanServerPing.getAdFromPingResponse(pingResponse);

            if (ad != null)
            {
                ad = ipAddress.getHostAddress() + ":" + ad;
                boolean isKnownServer = false;

                for (LanServerDetector.LanServer lanserverdetector$lanserver : this.listOfLanServers)
                {
                    if (lanserverdetector$lanserver.getServerIpPort().equals(ad))
                    {
                        lanserverdetector$lanserver.updateLastSeen();
                        isKnownServer = true;
                        break;
                    }
                }

                if (!isKnownServer)
                {
                    this.listOfLanServers.add(new LanServerDetector.LanServer(motd, ad));
                    this.wasUpdated = true;
                }
            }
        }
    }

    public static class ThreadLanServerFind extends Thread
    {
        private final LanServerDetector.LanServerList localServerList;
        private final InetAddress broadcastAddress;
        private final MulticastSocket socket;

        public ThreadLanServerFind(LanServerDetector.LanServerList list) throws IOException
        {
            super("LanServerDetector #" + LanServerDetector.ATOMIC_COUNTER.incrementAndGet());
            this.localServerList = list;
            this.setDaemon(true);
            this.socket = new MulticastSocket(4445);
            this.broadcastAddress = InetAddress.getByName("224.0.2.60");
            this.socket.setSoTimeout(5000);
            this.socket.joinGroup(this.broadcastAddress);
        }

        @Override
        public void run()
        {
            byte[] bytes = new byte[1024];

            while (!this.isInterrupted())
            {
                DatagramPacket datagramPacket = new DatagramPacket(bytes, bytes.length);

                try
                {
                    this.socket.receive(datagramPacket);
                }
                catch (SocketTimeoutException socketTimeoutException)
                {
                    continue;
                }
                catch (IOException ioException)
                {
                    LanServerDetector.logger.error("Couldn't ping server", ioException);
                    break;
                }

                String pingResponse = new String(datagramPacket.getData(), datagramPacket.getOffset(), datagramPacket.getLength());
                LanServerDetector.logger.debug(datagramPacket.getAddress() + ": " + pingResponse);
                this.localServerList.addServer(pingResponse, datagramPacket.getAddress());
            }

            try
            {
                this.socket.leaveGroup(this.broadcastAddress);
            }
            catch (IOException leaveGroupException)
            {
            }

            this.socket.close();
        }
    }
}
