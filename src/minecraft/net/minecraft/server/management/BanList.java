package net.minecraft.server.management;

import com.google.gson.JsonObject;
import java.io.File;
import java.net.SocketAddress;

public class BanList extends UserList<String, IPBanEntry>
{
    public BanList(File bansFile)
    {
        super(bansFile);
    }

    @Override
    protected UserListEntry<String> createEntry(JsonObject entryData)
    {
        return new IPBanEntry(entryData);
    }

    public boolean isBanned(SocketAddress address)
    {
        String entry = this.addressToString(address);
        return this.hasEntry(entry);
    }

    public IPBanEntry getBanEntry(SocketAddress address)
    {
        String obj = this.addressToString(address);
        return this.getEntry(obj);
    }

    private String addressToString(SocketAddress address)
    {
        String string = address.toString();

        if (string.contains("/"))
        {
            string = string.substring(string.indexOf(47) + 1);
        }

        if (string.contains(":"))
        {
            string = string.substring(0, string.indexOf(58));
        }

        return string;
    }
}
