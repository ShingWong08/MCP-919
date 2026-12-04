package net.minecraft.client.multiplayer;

import java.net.IDN;
import java.util.Hashtable;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;

public class ServerAddress
{
    private final String ipAddress;
    private final int serverPort;

    private ServerAddress(String address, int port)
    {
        this.ipAddress = address;
        this.serverPort = port;
    }

    public String getIP()
    {
        return IDN.toASCII(this.ipAddress);
    }

    public int getPort()
    {
        return this.serverPort;
    }

    public static ServerAddress fromString(String addrString)
    {
        if (addrString == null)
        {
            return null;
        }

        String[] strings = addrString.split(":");

        if (addrString.startsWith("["))
        {
            int closingBracketIndex = addrString.indexOf("]");

            if (closingBracketIndex > 0)
            {
                String string = addrString.substring(1, closingBracketIndex);
                String portPart = addrString.substring(closingBracketIndex + 1).trim();

                if (portPart.startsWith(":") && portPart.length() > 0)
                {
                    portPart = portPart.substring(1);
                    strings = new String[] {string, portPart};
                }
                else
                {
                    strings = new String[] {string};
                }
            }
        }

        if (strings.length > 2)
        {
            strings = new String[] {addrString};
        }

        String address = strings[0];
        int port = strings.length > 1 ? parseIntWithDefault(strings[1], 25565) : 25565;

        if (port == 25565)
        {
            String[] serverAddress = getServerAddress(address);
            address = serverAddress[0];
            port = parseIntWithDefault(serverAddress[1], 25565);
        }

        return new ServerAddress(address, port);
    }

    private static String[] getServerAddress(String string)
    {
        try
        {
            String dnsFactoryClass = "com.sun.jndi.dns.DnsContextFactory";
            Class.forName("com.sun.jndi.dns.DnsContextFactory");
            Hashtable hashtable = new Hashtable();
            hashtable.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            hashtable.put("java.naming.provider.url", "dns:");
            hashtable.put("com.sun.jndi.dns.timeout.retries", "1");
            DirContext dirContext = new InitialDirContext(hashtable);
            Attributes attributes = dirContext.getAttributes("_minecraft._tcp." + string, new String[] {"SRV"});
            String[] strings = attributes.get("srv").get().toString().split(" ", 4);
            return new String[] {strings[3], strings[2]};
        }
        catch (Throwable throwable)
        {
            return new String[] {string, Integer.toString(25565)};
        }
    }

    private static int parseIntWithDefault(String value, int defaultValue)
    {
        try
        {
            return Integer.parseInt(value.trim());
        }
        catch (Exception exception)
        {
            return defaultValue;
        }
    }
}
