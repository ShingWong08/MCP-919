package net.minecraft.command.server;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

public class CommandSaveOff extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "save-off";
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.save-off.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        MinecraftServer server = MinecraftServer.getServer();
        boolean anyWorldChanged = false;

        for (int index = 0; index < server.worldServers.length; index++)
        {
            if (server.worldServers[index] != null)
            {
                WorldServer worldServer = server.worldServers[index];

                if (!worldServer.disableLevelSaving)
                {
                    worldServer.disableLevelSaving = true;
                    anyWorldChanged = true;
                }
            }
        }

        if (anyWorldChanged)
        {
            notifyOperators(sender, this, "commands.save.disabled");
        }
        else
        {
            throw new CommandException("commands.save-off.alreadyOff");
        }
    }
}
