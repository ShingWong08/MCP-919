package net.minecraft.command.server;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.MinecraftException;
import net.minecraft.world.WorldServer;

public class CommandSaveAll extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "save-all";
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.save.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        MinecraftServer server = MinecraftServer.getServer();
        sender.addChatMessage(new ChatComponentTranslation("commands.save.start"));

        if (server.getConfigurationManager() != null)
        {
            server.getConfigurationManager().saveAllPlayerData();
        }

        try
        {
            for (int index = 0; index < server.worldServers.length; index++)
            {
                if (server.worldServers[index] != null)
                {
                    WorldServer worldServer = server.worldServers[index];
                    boolean disableLevelSaving = worldServer.disableLevelSaving;
                    worldServer.disableLevelSaving = false;
                    worldServer.saveAllChunks(true, null);
                    worldServer.disableLevelSaving = disableLevelSaving;
                }
            }

            if (args.length > 0 && "flush".equals(args[0]))
            {
                sender.addChatMessage(new ChatComponentTranslation("commands.save.flushStart"));

                for (int flushWorldIndex = 0; flushWorldIndex < server.worldServers.length; flushWorldIndex++)
                {
                    if (server.worldServers[flushWorldIndex] != null)
                    {
                        WorldServer flushWorld = server.worldServers[flushWorldIndex];
                        boolean wasSavingDisabled = flushWorld.disableLevelSaving;
                        flushWorld.disableLevelSaving = false;
                        flushWorld.saveChunkData();
                        flushWorld.disableLevelSaving = wasSavingDisabled;
                    }
                }

                sender.addChatMessage(new ChatComponentTranslation("commands.save.flushEnd"));
            }
        }
        catch (MinecraftException minecraftException)
        {
            notifyOperators(sender, this, "commands.save.failed", minecraftException.getMessage());
            return;
        }

        notifyOperators(sender, this, "commands.save.success");
    }
}
