package net.minecraft.command.server;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.PlayerNotFoundException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.IPBanEntry;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IChatComponent;

public class CommandBanIp extends CommandBase
{
    /** A regex that matches ip addresses */
    public static final Pattern IP_PATTERN = Pattern.compile(
            "^([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])$"
        );

    @Override
    public String getCommandName()
    {
        return "ban-ip";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 3;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender)
    {
        return MinecraftServer.getServer().getConfigurationManager().getBannedIPs().isLanServer() && super.canCommandSenderUseCommand(sender);
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.banip.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length >= 1 && args[0].length() > 1)
        {
            IChatComponent chatComponent = args.length >= 2 ? getChatComponentFromNthArg(sender, args, 1) : null;
            Matcher matcher = IP_PATTERN.matcher(args[0]);

            if (matcher.matches())
            {
                this.banIp(sender, args[0], chatComponent == null ? null : chatComponent.getUnformattedText());
            }
            else
            {
                EntityPlayerMP player = MinecraftServer.getServer().getConfigurationManager().getPlayerByUsername(args[0]);

                if (player == null)
                {
                    throw new PlayerNotFoundException("commands.banip.invalid");
                }

                this.banIp(sender, player.getPlayerIP(), chatComponent == null ? null : chatComponent.getUnformattedText());
            }
        }
        else
        {
            throw new WrongUsageException("commands.banip.usage");
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames()) : null;
    }

    /**
     * Adds an IP ban entry for the address, kicks every player connected from it and notifies operators.
     */
    protected void banIp(ICommandSender sender, String address, String reason)
    {
        IPBanEntry ipBanEntry = new IPBanEntry(address, null, sender.getName(), null, reason);
        MinecraftServer.getServer().getConfigurationManager().getBannedIPs().addEntry(ipBanEntry);
        List<EntityPlayerMP> playersMatchingAddress = MinecraftServer.getServer().getConfigurationManager().getPlayersMatchingAddress(address);
        String[] strings = new String[playersMatchingAddress.size()];
        int nameIndex = 0;

        for (EntityPlayerMP entityPlayerMP : playersMatchingAddress)
        {
            entityPlayerMP.playerNetServerHandler.kickPlayerFromServer("You have been IP banned.");
            strings[nameIndex++] = entityPlayerMP.getName();
        }

        if (playersMatchingAddress.isEmpty())
        {
            notifyOperators(sender, this, "commands.banip.success", address);
        }
        else
        {
            notifyOperators(sender, this, "commands.banip.success.players", address, joinNiceString(strings));
        }
    }
}
