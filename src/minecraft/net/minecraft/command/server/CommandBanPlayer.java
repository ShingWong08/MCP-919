package net.minecraft.command.server;

import com.mojang.authlib.GameProfile;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.UserListBansEntry;
import net.minecraft.util.BlockPos;

public class CommandBanPlayer extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "ban";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 3;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.ban.usage";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender)
    {
        return MinecraftServer.getServer().getConfigurationManager().getBannedPlayers().isLanServer() && super.canCommandSenderUseCommand(sender);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length >= 1 && args[0].length() > 0)
        {
            MinecraftServer server = MinecraftServer.getServer();
            GameProfile gameProfile = server.getPlayerProfileCache().getGameProfileForUsername(args[0]);

            if (gameProfile == null)
            {
                throw new CommandException("commands.ban.failed", args[0]);
            }

            String banReason = null;

            if (args.length >= 2)
            {
                banReason = getChatComponentFromNthArg(sender, args, 1).getUnformattedText();
            }

            UserListBansEntry userListBansEntry = new UserListBansEntry(gameProfile, null, sender.getName(), null, banReason);
            server.getConfigurationManager().getBannedPlayers().addEntry(userListBansEntry);
            EntityPlayerMP player = server.getConfigurationManager().getPlayerByUsername(args[0]);

            if (player != null)
            {
                player.playerNetServerHandler.kickPlayerFromServer("You are banned from this server.");
            }

            notifyOperators(sender, this, "commands.ban.success", args[0]);
        }
        else
        {
            throw new WrongUsageException("commands.ban.usage");
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        return args.length >= 1 ? getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames()) : null;
    }
}
