package net.minecraft.command;

import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldServer;

public class CommandTime extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "time";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.time.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length > 1)
        {
            if (args[0].equals("set"))
            {
                int time;

                if (args[1].equals("day"))
                {
                    time = 1000;
                }
                else if (args[1].equals("night"))
                {
                    time = 13000;
                }
                else
                {
                    time = parseInt(args[1], 0);
                }

                this.setTime(sender, time);
                notifyOperators(sender, this, "commands.time.set", time);
                return;
            }

            if (args[0].equals("add"))
            {
                int timeToAdd = parseInt(args[1], 0);
                this.addTime(sender, timeToAdd);
                notifyOperators(sender, this, "commands.time.added", timeToAdd);
                return;
            }

            if (args[0].equals("query"))
            {
                if (args[1].equals("daytime"))
                {
                    int amount = (int)(sender.getEntityWorld().getWorldTime() % 2147483647L);
                    sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, amount);
                    notifyOperators(sender, this, "commands.time.query", amount);
                    return;
                }

                if (args[1].equals("gametime"))
                {
                    int gameTime = (int)(sender.getEntityWorld().getTotalWorldTime() % 2147483647L);
                    sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, gameTime);
                    notifyOperators(sender, this, "commands.time.query", gameTime);
                    return;
                }
            }
        }

        throw new WrongUsageException("commands.time.usage");
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, "set", "add", "query");
        }
        else if (args.length == 2 && args[0].equals("set"))
        {
            return getListOfStringsMatchingLastWord(args, "day", "night");
        }
        else
        {
            return args.length == 2 && args[0].equals("query") ? getListOfStringsMatchingLastWord(args, "daytime", "gametime") : null;
        }
    }

    protected void setTime(ICommandSender sender, int time)
    {
        for (int index = 0; index < MinecraftServer.getServer().worldServers.length; index++)
        {
            MinecraftServer.getServer().worldServers[index].setWorldTime(time);
        }
    }

    protected void addTime(ICommandSender sender, int time)
    {
        for (int index = 0; index < MinecraftServer.getServer().worldServers.length; index++)
        {
            WorldServer worldServer = MinecraftServer.getServer().worldServers[index];
            worldServer.setWorldTime(worldServer.getWorldTime() + time);
        }
    }
}
