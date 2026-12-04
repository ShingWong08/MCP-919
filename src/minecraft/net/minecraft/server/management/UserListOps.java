package net.minecraft.server.management;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.File;

public class UserListOps extends UserList<GameProfile, UserListOpsEntry>
{
    public UserListOps(File saveFile)
    {
        super(saveFile);
    }

    @Override
    protected UserListEntry<GameProfile> createEntry(JsonObject entryData)
    {
        return new UserListOpsEntry(entryData);
    }

    @Override
    public String[] getKeys()
    {
        String[] strings = new String[this.getValues().size()];
        int nameIndex = 0;

        for (UserListOpsEntry userListOpsEntry : this.getValues().values())
        {
            strings[nameIndex++] = userListOpsEntry.getValue().name();
        }

        return strings;
    }

    public boolean bypassesPlayerLimit(GameProfile profile)
    {
        UserListOpsEntry entry = this.getEntry(profile);
        return entry != null ? entry.bypassesPlayerLimit() : false;
    }

    protected String getObjectKey(GameProfile obj)
    {
        return obj.id().toString();
    }

    public GameProfile getGameProfileFromName(String username)
    {
        for (UserListOpsEntry userListOpsEntry : this.getValues().values())
        {
            if (username.equalsIgnoreCase(userListOpsEntry.getValue().name()))
            {
                return userListOpsEntry.getValue();
            }
        }

        return null;
    }
}
