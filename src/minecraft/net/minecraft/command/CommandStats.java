package net.minecraft.command;

import com.google.common.collect.Lists;
import java.util.Collection;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityCommandBlock;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class CommandStats extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "stats";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.stats.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 1)
        {
            throw new WrongUsageException("commands.stats.usage");
        }

        boolean isBlockTarget;

        if (args[0].equals("entity"))
        {
            isBlockTarget = false;
        }
        else
        {
            if (!args[0].equals("block"))
            {
                throw new WrongUsageException("commands.stats.usage");
            }

            isBlockTarget = true;
        }

        int argIndex;

        if (isBlockTarget)
        {
            if (args.length < 5)
            {
                throw new WrongUsageException("commands.stats.block.usage");
            }

            argIndex = 4;
        }
        else
        {
            if (args.length < 3)
            {
                throw new WrongUsageException("commands.stats.entity.usage");
            }

            argIndex = 2;
        }

        String string = args[argIndex++];

        if ("set".equals(string))
        {
            if (args.length < argIndex + 3)
            {
                if (argIndex == 5)
                {
                    throw new WrongUsageException("commands.stats.block.set.usage");
                }

                throw new WrongUsageException("commands.stats.entity.set.usage");
            }
        }
        else
        {
            if (!"clear".equals(string))
            {
                throw new WrongUsageException("commands.stats.usage");
            }

            if (args.length < argIndex + 1)
            {
                if (argIndex == 5)
                {
                    throw new WrongUsageException("commands.stats.block.clear.usage");
                }

                throw new WrongUsageException("commands.stats.entity.clear.usage");
            }
        }

        CommandResultStats.Type commandresultstats$type = CommandResultStats.Type.getTypeByName(args[argIndex++]);

        if (commandresultstats$type == null)
        {
            throw new CommandException("commands.stats.failed");
        }

        World entityWorld = sender.getEntityWorld();
        CommandResultStats commandResultStats;

        if (isBlockTarget)
        {
            BlockPos blockPos = parseBlockPos(sender, args, 1, false);
            TileEntity tileEntity = entityWorld.getTileEntity(blockPos);

            if (tileEntity == null)
            {
                throw new CommandException("commands.stats.noCompatibleBlock", blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }

            if (tileEntity instanceof TileEntityCommandBlock)
            {
                commandResultStats = ((TileEntityCommandBlock)tileEntity).getCommandResultStats();
            }
            else
            {
                if (!(tileEntity instanceof TileEntitySign))
                {
                    throw new CommandException("commands.stats.noCompatibleBlock", blockPos.getX(), blockPos.getY(), blockPos.getZ());
                }

                commandResultStats = ((TileEntitySign)tileEntity).getStats();
            }
        }
        else
        {
            Entity entity = getEntity(sender, args[1]);
            commandResultStats = entity.getCommandStats();
        }

        if ("set".equals(string))
        {
            String entityID = args[argIndex++];
            String objectiveName = args[argIndex];

            if (entityID.length() == 0 || objectiveName.length() == 0)
            {
                throw new CommandException("commands.stats.failed");
            }

            CommandResultStats.setScoreBoardStat(commandResultStats, commandresultstats$type, entityID, objectiveName);
            notifyOperators(sender, this, "commands.stats.success", commandresultstats$type.getTypeName(), objectiveName, entityID);
        }
        else if ("clear".equals(string))
        {
            CommandResultStats.setScoreBoardStat(commandResultStats, commandresultstats$type, null, null);
            notifyOperators(sender, this, "commands.stats.cleared", commandresultstats$type.getTypeName());
        }

        if (isBlockTarget)
        {
            BlockPos targetBlockPos = parseBlockPos(sender, args, 1, false);
            TileEntity targetTileEntity = entityWorld.getTileEntity(targetBlockPos);
            targetTileEntity.markDirty();
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, "entity", "block");
        }

        if (args.length == 2 && args[0].equals("entity"))
        {
            return getListOfStringsMatchingLastWord(args, this.getUsernames());
        }

        if (args.length >= 2 && args.length <= 4 && args[0].equals("block"))
        {
            return getTabCompletionCoordinate(args, 1, pos);
        }

        if ((args.length != 3 || !args[0].equals("entity")) && (args.length != 5 || !args[0].equals("block")))
        {
            if ((args.length != 4 || !args[0].equals("entity")) && (args.length != 6 || !args[0].equals("block")))
            {
                return (args.length != 6 || !args[0].equals("entity")) && (args.length != 8 || !args[0].equals("block"))
                       ? null
                       : getListOfStringsMatchingLastWord(args, this.getWritableObjectiveNames());
            }
            else
            {
                return getListOfStringsMatchingLastWord(args, CommandResultStats.Type.getTypeNames());
            }
        }
        else
        {
            return getListOfStringsMatchingLastWord(args, "set", "clear");
        }
    }

    /**
     * Returns the names of all players online on the server, for tab completion of the entity argument.
     */
    protected String[] getUsernames()
    {
        return MinecraftServer.getServer().getAllUsernames();
    }

    protected List<String> getWritableObjectiveNames()
    {
        Collection<ScoreObjective> scoreObjectives = MinecraftServer.getServer().worldServerForDimension(0).getScoreboard().getScoreObjectives();
        List<String> list = Lists.newArrayList();

        for (ScoreObjective scoreObjective : scoreObjectives)
        {
            if (!scoreObjective.getCriteria().isReadOnly())
            {
                list.add(scoreObjective.getName());
            }
        }

        return list;
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return args.length > 0 && args[0].equals("entity") && index == 1;
    }
}
