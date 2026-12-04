package net.minecraft.server.management;

import com.mojang.authlib.GameProfile;
import java.io.File;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class PreYggdrasilConverter
{
    private static final Logger LOGGER = LogManager.getLogger();
    public static final File OLD_IPBAN_FILE = new File("banned-ips.txt");
    public static final File OLD_PLAYERBAN_FILE = new File("banned-players.txt");
    public static final File OLD_OPS_FILE = new File("ops.txt");
    public static final File OLD_WHITELIST_FILE = new File("white-list.txt");

    /**
     * Turns a player name saved by an old version (a pet's owner, say) into that player's UUID.
     * The profile cache looks the name up on a miss; offline and singleplayer servers fall back to the
     * offline UUID.
     *
     * Parameters:
     *     Mandatory:
     *         - string (String): A player name, or something that is already a UUID.
     * Returns:
     *     String: The UUID; the input itself when it is empty or longer than a name; "" when an
     *     online-mode dedicated server cannot find the player.
     */
    public static String getStringUUIDFromName(String string)
    {
        if (StringUtils.isNullOrEmpty(string) || string.length() > 16)
        {
            return string;
        }

        MinecraftServer server = MinecraftServer.getServer();
        GameProfile gameProfile = server.getPlayerProfileCache().getGameProfileForUsername(string);

        if (gameProfile != null)
        {
            return gameProfile.id().toString();
        }

        if (!server.isSinglePlayer() && server.isServerInOnlineMode())
        {
            LOGGER.warn("Could not lookup user whitelist entry for " + string);
            return "";
        }

        return EntityPlayer.getOfflineUUID(string).toString();
    }
}
