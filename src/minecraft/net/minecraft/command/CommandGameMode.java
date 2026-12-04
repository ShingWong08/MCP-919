package net.minecraft.command;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldSettings;

public class CommandGameMode extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "gamemode";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.gamemode.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length <= 0)
        {
            throw new WrongUsageException("commands.gamemode.usage");
        }

        WorldSettings.GameType worldsettings$gametype = this.getGameModeFromCommand(sender, args[0]);
        EntityPlayer entityPlayer = args.length >= 2 ? getPlayer(sender, args[1]) : getCommandSenderAsPlayer(sender);
        entityPlayer.setGameType(worldsettings$gametype);
        entityPlayer.fallDistance = 0.0F;

        if (sender.getEntityWorld().getGameRules().getBoolean("sendCommandFeedback"))
        {
            entityPlayer.addChatMessage(new ChatComponentTranslation("gameMode.changed"));
        }

        IChatComponent chatComponent = new ChatComponentTranslation("gameMode." + worldsettings$gametype.getName());

        if (entityPlayer != sender)
        {
            notifyOperators(sender, this, 1, "commands.gamemode.success.other", entityPlayer.getName(), chatComponent);
        }
        else
        {
            notifyOperators(sender, this, 1, "commands.gamemode.success.self", chatComponent);
        }
    }

    protected WorldSettings.GameType getGameModeFromCommand(ICommandSender sender, String gameModeString) throws CommandException, NumberInvalidException
    {
        if (gameModeString.equalsIgnoreCase(WorldSettings.GameType.SURVIVAL.getName()) || gameModeString.equalsIgnoreCase("s"))
        {
            return WorldSettings.GameType.SURVIVAL;
        }
        else if (gameModeString.equalsIgnoreCase(WorldSettings.GameType.CREATIVE.getName()) || gameModeString.equalsIgnoreCase("c"))
        {
            return WorldSettings.GameType.CREATIVE;
        }
        else if (gameModeString.equalsIgnoreCase(WorldSettings.GameType.ADVENTURE.getName()) || gameModeString.equalsIgnoreCase("a"))
        {
            return WorldSettings.GameType.ADVENTURE;
        }
        else
        {
            return !gameModeString.equalsIgnoreCase(WorldSettings.GameType.SPECTATOR.getName()) && !gameModeString.equalsIgnoreCase("sp")
                   ? WorldSettings.getGameTypeById(parseInt(gameModeString, 0, WorldSettings.GameType.values().length - 2))
                   : WorldSettings.GameType.SPECTATOR;
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, "survival", "creative", "adventure", "spectator");
        }
        else
        {
            return args.length == 2 ? getListOfStringsMatchingLastWord(args, this.getListOfPlayerUsernames()) : null;
        }
    }

    protected String[] getListOfPlayerUsernames()
    {
        return MinecraftServer.getServer().getAllUsernames();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return index == 1;
    }
}
