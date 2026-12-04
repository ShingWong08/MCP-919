package net.minecraft.command;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class CommandExecuteAt extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "execute";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.execute.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 5)
        {
            throw new WrongUsageException("commands.execute.usage");
        }

        final Entity entity = getEntity(sender, args[0], Entity.class);
        final double x = parseDouble(entity.posX, args[1], false);
        final double y = parseDouble(entity.posY, args[2], false);
        final double z = parseDouble(entity.posZ, args[3], false);
        final BlockPos blockPos = new BlockPos(x, y, z);
        int startPos = 4;

        if ("detect".equals(args[4]) && args.length > 10)
        {
            World entityWorld = entity.getEntityWorld();
            double detectX = parseDouble(x, args[5], false);
            double detectY = parseDouble(y, args[6], false);
            double detectZ = parseDouble(z, args[7], false);
            Block block = getBlockByText(sender, args[8]);
            int detectMeta = parseInt(args[9], -1, 15);
            BlockPos detectPos = new BlockPos(detectX, detectY, detectZ);
            IBlockState blockState = entityWorld.getBlockState(detectPos);

            if (blockState.getBlock() != block || detectMeta >= 0 && blockState.getBlock().getMetaFromState(blockState) != detectMeta)
            {
                throw new CommandException("commands.execute.failed", "detect", entity.getName());
            }

            startPos = 10;
        }

        String rawCommand = buildString(args, startPos);
        final ICommandSender commandSender = sender;
        ICommandSender entitySender = new ICommandSender()
        {
            @Override
            public String getName()
            {
                return entity.getName();
            }
            @Override
            public IChatComponent getDisplayName()
            {
                return entity.getDisplayName();
            }
            @Override
            public void addChatMessage(IChatComponent component)
            {
                commandSender.addChatMessage(component);
            }
            @Override
            public boolean canCommandSenderUseCommand(int permLevel, String commandName)
            {
                return commandSender.canCommandSenderUseCommand(permLevel, commandName);
            }
            @Override
            public BlockPos getPosition()
            {
                return blockPos;
            }
            @Override
            public Vec3 getPositionVector()
            {
                return new Vec3(x, y, z);
            }
            @Override
            public World getEntityWorld()
            {
                return entity.worldObj;
            }
            @Override
            public Entity getCommandSenderEntity()
            {
                return entity;
            }
            @Override
            public boolean sendCommandFeedback()
            {
                MinecraftServer server = MinecraftServer.getServer();
                return server == null || server.worldServers[0].getGameRules().getBoolean("commandBlockOutput");
            }
            @Override
            public void setCommandStat(CommandResultStats.Type type, int amount)
            {
                entity.setCommandStat(type, amount);
            }
        };
        ICommandManager commandManager = MinecraftServer.getServer().getCommandManager();

        try
        {
            int successCount = commandManager.executeCommand(entitySender, rawCommand);

            if (successCount < 1)
            {
                throw new CommandException("commands.execute.allInvocationsFailed", rawCommand);
            }
        }
        catch (Throwable throwable)
        {
            throw new CommandException("commands.execute.failed", rawCommand, entity.getName());
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
        }
        else if (args.length > 1 && args.length <= 4)
        {
            return getTabCompletionCoordinate(args, 1, pos);
        }
        else if (args.length > 5 && args.length <= 8 && "detect".equals(args[4]))
        {
            return getTabCompletionCoordinate(args, 5, pos);
        }
        else
        {
            return args.length == 9 && "detect".equals(args[4]) ? getListOfStringsMatchingLastWord(args, Block.blockRegistry.getKeys()) : null;
        }
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return index == 0;
    }
}
