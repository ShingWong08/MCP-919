package net.minecraft.server.management;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.File;

public class UserListBans extends UserList<GameProfile, UserListBansEntry>
{
    public UserListBans(File bansFile)
    {
        super(bansFile);
    }

    @Override
    protected UserListEntry<GameProfile> createEntry(JsonObject entryData)
    {
        return new UserListBansEntry(entryData);
    }

    public boolean isBanned(GameProfile profile)
    {
        return this.hasEntry(profile);
    }

    @Override
    public String[] getKeys()
    {
        String[] strings = new String[this.getValues().size()];
        int nameIndex = 0;

        for (UserListBansEntry userListBansEntry : this.getValues().values())
        {
            strings[nameIndex++] = userListBansEntry.getValue().name();
        }

        return strings;
    }

    protected String getObjectKey(GameProfile obj)
    {
        return obj.id().toString();
    }

    public GameProfile isUsernameBanned(String username)
    {
        for (UserListBansEntry userListBansEntry : this.getValues().values())
        {
            if (username.equalsIgnoreCase(userListBansEntry.getValue().name()))
            {
                return userListBansEntry.getValue();
            }
        }

        return null;
    }
}
