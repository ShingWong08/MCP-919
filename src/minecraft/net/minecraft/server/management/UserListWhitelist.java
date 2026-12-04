package net.minecraft.server.management;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.File;

public class UserListWhitelist extends UserList<GameProfile, UserListWhitelistEntry>
{
    public UserListWhitelist(File file)
    {
        super(file);
    }

    @Override
    protected UserListEntry<GameProfile> createEntry(JsonObject entryData)
    {
        return new UserListWhitelistEntry(entryData);
    }

    @Override
    public String[] getKeys()
    {
        String[] strings = new String[this.getValues().size()];
        int nameIndex = 0;

        for (UserListWhitelistEntry userListWhitelistEntry : this.getValues().values())
        {
            strings[nameIndex++] = userListWhitelistEntry.getValue().name();
        }

        return strings;
    }

    protected String getObjectKey(GameProfile obj)
    {
        return obj.id().toString();
    }

    public GameProfile getBannedProfile(String name)
    {
        for (UserListWhitelistEntry userListWhitelistEntry : this.getValues().values())
        {
            if (name.equalsIgnoreCase(userListWhitelistEntry.getValue().name()))
            {
                return userListWhitelistEntry.getValue();
            }
        }

        return null;
    }
}
