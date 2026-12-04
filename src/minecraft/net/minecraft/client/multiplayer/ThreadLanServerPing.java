package net.minecraft.client.multiplayer;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ThreadLanServerPing extends Thread
{
    private static final AtomicInteger UNIQUE_THREAD_ID = new AtomicInteger(0);
    private static final Logger logger = LogManager.getLogger();
    private final String motd;
    private final DatagramSocket socket;
    private boolean isStopping = true;
    private final String address;

    public ThreadLanServerPing(String motd, String address) throws IOException
    {
        super("LanServerPinger #" + UNIQUE_THREAD_ID.incrementAndGet());
        this.motd = motd;
        this.address = address;
        this.setDaemon(true);
        this.socket = new DatagramSocket();
    }

    @Override
    public void run()
    {
        String pingResponse = getPingResponse(this.motd, this.address);
        byte[] bytes = pingResponse.getBytes();

        while (!this.isInterrupted() && this.isStopping)
        {
            try
            {
                InetAddress byName = InetAddress.getByName("224.0.2.60");
                DatagramPacket datagramPacket = new DatagramPacket(bytes, bytes.length, byName, 4445);
                this.socket.send(datagramPacket);
            }
            catch (IOException ioException)
            {
                logger.warn("LanServerPinger: " + ioException.getMessage());
                break;
            }

            try
            {
                sleep(1500L);
            }
            catch (InterruptedException interruptedException)
            {
            }
        }
    }

    @Override
    public void interrupt()
    {
        super.interrupt();
        this.isStopping = false;
    }

    public static String getPingResponse(String motdMessage, String adMessage)
    {
        return "[MOTD]" + motdMessage + "[/MOTD][AD]" + adMessage + "[/AD]";
    }

    public static String getMotdFromPingResponse(String pingResponse)
    {
        int motdStartIndex = pingResponse.indexOf("[MOTD]");

        if (motdStartIndex < 0)
        {
            return "missing no";
        }

        int motdEndIndex = pingResponse.indexOf("[/MOTD]", motdStartIndex + "[MOTD]".length());
        return motdEndIndex < motdStartIndex ? "missing no" : pingResponse.substring(motdStartIndex + "[MOTD]".length(), motdEndIndex);
    }

    public static String getAdFromPingResponse(String pingResponse)
    {
        int motdEndIndex = pingResponse.indexOf("[/MOTD]");

        if (motdEndIndex < 0)
        {
            return null;
        }

        int extraMotdEndIndex = pingResponse.indexOf("[/MOTD]", motdEndIndex + "[/MOTD]".length());

        if (extraMotdEndIndex >= 0)
        {
            return null;
        }

        int adStartIndex = pingResponse.indexOf("[AD]", motdEndIndex + "[/MOTD]".length());

        if (adStartIndex < 0)
        {
            return null;
        }

        int adEndIndex = pingResponse.indexOf("[/AD]", adStartIndex + "[AD]".length());
        return adEndIndex < adStartIndex ? null : pingResponse.substring(adStartIndex + "[AD]".length(), adEndIndex);
    }
}
