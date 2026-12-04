package net.minecraft.command.server;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class CommandTestForBlock extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "testforblock";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.testforblock.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 4)
        {
            throw new WrongUsageException("commands.testforblock.usage");
        }

        sender.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, 0);
        BlockPos blockPos = parseBlockPos(sender, args, 0, false);
        Block block = Block.getBlockFromName(args[3]);

        if (block == null)
        {
            throw new NumberInvalidException("commands.setblock.notFound", args[3]);
        }

        int objects = -1;

        if (args.length >= 5)
        {
            objects = parseInt(args[4], -1, 15);
        }

        World entityWorld = sender.getEntityWorld();

        if (!entityWorld.isBlockLoaded(blockPos))
        {
            throw new CommandException("commands.testforblock.outOfWorld");
        }

        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        boolean hasCustomTag = false;

        if (args.length >= 6 && block.hasTileEntity())
        {
            String unformattedText = getChatComponentFromNthArg(sender, args, 5).getUnformattedText();

            try
            {
                nbtTagCompound = JsonToNBT.getTagFromJson(unformattedText);
                hasCustomTag = true;
            }
            catch (NBTException nbtException)
            {
                throw new CommandException("commands.setblock.tagError", nbtException.getMessage());
            }
        }

        IBlockState blockState = entityWorld.getBlockState(blockPos);
        Block actualBlock = blockState.getBlock();

        if (actualBlock != block)
        {
            throw new CommandException(
                "commands.testforblock.failed.tile",
                blockPos.getX(),
                blockPos.getY(),
                blockPos.getZ(),
                actualBlock.getLocalizedName(),
                block.getLocalizedName()
            );
        }

        if (objects > -1)
        {
            int meta = blockState.getBlock().getMetaFromState(blockState);

            if (meta != objects)
            {
                throw new CommandException("commands.testforblock.failed.data", blockPos.getX(), blockPos.getY(), blockPos.getZ(), meta, objects);
            }
        }

        if (hasCustomTag)
        {
            TileEntity tileEntity = entityWorld.getTileEntity(blockPos);

            if (tileEntity == null)
            {
                throw new CommandException("commands.testforblock.failed.tileEntity", blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }

            NBTTagCompound tileEntityTag = new NBTTagCompound();
            tileEntity.writeToNBT(tileEntityTag);

            if (!NBTUtil.areNBTEquals(nbtTagCompound, tileEntityTag, true))
            {
                throw new CommandException("commands.testforblock.failed.nbt", blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }
        }

        sender.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, 1);
        notifyOperators(sender, this, "commands.testforblock.success", blockPos.getX(), blockPos.getY(), blockPos.getZ());
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length > 0 && args.length <= 3)
        {
            return getTabCompletionCoordinate(args, 0, pos);
        }
        else
        {
            return args.length == 4 ? getListOfStringsMatchingLastWord(args, Block.blockRegistry.getKeys()) : null;
        }
    }
}
