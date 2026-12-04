package net.minecraft.command;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class CommandFill extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "fill";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.fill.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 7)
        {
            throw new WrongUsageException("commands.fill.usage");
        }

        sender.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, 0);
        BlockPos blockPos = parseBlockPos(sender, args, 0, false);
        BlockPos oppositeCorner = parseBlockPos(sender, args, 3, false);
        Block block = CommandBase.getBlockByText(sender, args[6]);
        int meta = 0;

        if (args.length >= 8)
        {
            meta = parseInt(args[7], 0, 15);
        }

        BlockPos minPos = new BlockPos(
            Math.min(blockPos.getX(), oppositeCorner.getX()),
            Math.min(blockPos.getY(), oppositeCorner.getY()),
            Math.min(blockPos.getZ(), oppositeCorner.getZ())
        );
        BlockPos maxPos = new BlockPos(
            Math.max(blockPos.getX(), oppositeCorner.getX()),
            Math.max(blockPos.getY(), oppositeCorner.getY()),
            Math.max(blockPos.getZ(), oppositeCorner.getZ())
        );
        int objects = (maxPos.getX() - minPos.getX() + 1)
                * (maxPos.getY() - minPos.getY() + 1)
                * (maxPos.getZ() - minPos.getZ() + 1);

        if (objects > 32768)
        {
            throw new CommandException("commands.fill.tooManyBlocks", objects, 32768);
        }

        if (minPos.getY() >= 0 && maxPos.getY() < 256)
        {
            World entityWorld = sender.getEntityWorld();

            for (int index = minPos.getZ(); index < maxPos.getZ() + 16; index += 16)
            {
                for (int loadCheckX = minPos.getX(); loadCheckX < maxPos.getX() + 16; loadCheckX += 16)
                {
                    if (!entityWorld.isBlockLoaded(new BlockPos(loadCheckX, maxPos.getY() - minPos.getY(), index)))
                    {
                        throw new CommandException("commands.fill.outOfWorld");
                    }
                }
            }

            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            boolean hasTileData = false;

            if (args.length >= 10 && block.hasTileEntity())
            {
                String unformattedText = getChatComponentFromNthArg(sender, args, 9).getUnformattedText();

                try
                {
                    nbtTagCompound = JsonToNBT.getTagFromJson(unformattedText);
                    hasTileData = true;
                }
                catch (NBTException nbtException)
                {
                    throw new CommandException("commands.fill.tagError", nbtException.getMessage());
                }
            }

            List<BlockPos> list = Lists.newArrayList();
            objects = 0;

            for (int blockZ = minPos.getZ(); blockZ <= maxPos.getZ(); blockZ++)
            {
                for (int blockY = minPos.getY(); blockY <= maxPos.getY(); blockY++)
                {
                    for (int blockX = minPos.getX(); blockX <= maxPos.getX(); blockX++)
                    {
                        BlockPos fillPos = new BlockPos(blockX, blockY, blockZ);

                        if (args.length >= 9)
                        {
                            if (!args[8].equals("outline") && !args[8].equals("hollow"))
                            {
                                if (args[8].equals("destroy"))
                                {
                                    entityWorld.destroyBlock(fillPos, true);
                                }
                                else if (args[8].equals("keep"))
                                {
                                    if (!entityWorld.isAirBlock(fillPos))
                                    {
                                        continue;
                                    }
                                }
                                else if (args[8].equals("replace") && !block.hasTileEntity())
                                {
                                    if (args.length > 9)
                                    {
                                        Block replaceBlock = CommandBase.getBlockByText(sender, args[9]);

                                        if (entityWorld.getBlockState(fillPos).getBlock() != replaceBlock)
                                        {
                                            continue;
                                        }
                                    }

                                    if (args.length > 10)
                                    {
                                        int replaceMeta = CommandBase.parseInt(args[10]);
                                        IBlockState blockState = entityWorld.getBlockState(fillPos);

                                        if (blockState.getBlock().getMetaFromState(blockState) != replaceMeta)
                                        {
                                            continue;
                                        }
                                    }
                                }
                            }
                            else if (blockX != minPos.getX()
                                     && blockX != maxPos.getX()
                                     && blockY != minPos.getY()
                                     && blockY != maxPos.getY()
                                     && blockZ != minPos.getZ()
                                     && blockZ != maxPos.getZ())
                            {
                                if (args[8].equals("hollow"))
                                {
                                    entityWorld.setBlockState(fillPos, Blocks.air.getDefaultState(), 2);
                                    list.add(fillPos);
                                }

                                continue;
                            }
                        }

                        TileEntity tileEntity = entityWorld.getTileEntity(fillPos);

                        if (tileEntity != null)
                        {
                            if (tileEntity instanceof IInventory)
                            {
                                ((IInventory)tileEntity).clear();
                            }

                            entityWorld.setBlockState(fillPos, Blocks.barrier.getDefaultState(), block == Blocks.barrier ? 2 : 4);
                        }

                        IBlockState state = block.getStateFromMeta(meta);

                        if (entityWorld.setBlockState(fillPos, state, 2))
                        {
                            list.add(fillPos);
                            objects++;

                            if (hasTileData)
                            {
                                TileEntity placedTileEntity = entityWorld.getTileEntity(fillPos);

                                if (placedTileEntity != null)
                                {
                                    nbtTagCompound.setInteger("x", fillPos.getX());
                                    nbtTagCompound.setInteger("y", fillPos.getY());
                                    nbtTagCompound.setInteger("z", fillPos.getZ());
                                    placedTileEntity.readFromNBT(nbtTagCompound);
                                }
                            }
                        }
                    }
                }
            }

            for (BlockPos changedPos : list)
            {
                Block changedBlock = entityWorld.getBlockState(changedPos).getBlock();
                entityWorld.notifyNeighborsRespectDebug(changedPos, changedBlock);
            }

            if (objects <= 0)
            {
                throw new CommandException("commands.fill.failed");
            }

            sender.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, objects);
            notifyOperators(sender, this, "commands.fill.success", objects);
        }
        else
        {
            throw new CommandException("commands.fill.outOfWorld");
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length > 0 && args.length <= 3)
        {
            return getTabCompletionCoordinate(args, 0, pos);
        }
        else if (args.length > 3 && args.length <= 6)
        {
            return getTabCompletionCoordinate(args, 3, pos);
        }
        else if (args.length == 7)
        {
            return getListOfStringsMatchingLastWord(args, Block.blockRegistry.getKeys());
        }
        else if (args.length == 9)
        {
            return getListOfStringsMatchingLastWord(args, "replace", "destroy", "keep", "hollow", "outline");
        }
        else
        {
            return args.length == 10 && "replace".equals(args[8]) ? getListOfStringsMatchingLastWord(args, Block.blockRegistry.getKeys()) : null;
        }
    }
}
