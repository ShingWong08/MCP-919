package net.minecraft.command;

import com.google.common.collect.Lists;
import java.util.LinkedList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.NextTickListEntry;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;

public class CommandClone extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "clone";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.clone.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 9)
        {
            throw new WrongUsageException("commands.clone.usage");
        }

        sender.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, 0);
        BlockPos blockPos = parseBlockPos(sender, args, 0, false);
        BlockPos sourceEnd = parseBlockPos(sender, args, 3, false);
        BlockPos destinationStart = parseBlockPos(sender, args, 6, false);
        StructureBoundingBox structureBoundingBox = new StructureBoundingBox(blockPos, sourceEnd);
        StructureBoundingBox destinationBox = new StructureBoundingBox(destinationStart, destinationStart.add(structureBoundingBox.getLength()));
        int objects = structureBoundingBox.getXSize() * structureBoundingBox.getYSize() * structureBoundingBox.getZSize();

        if (objects > 32768)
        {
            throw new CommandException("commands.clone.tooManyBlocks", objects, 32768);
        }

        boolean isMove = false;
        Block block = null;
        int filterMeta = -1;

        if ((args.length < 11 || !args[10].equals("force") && !args[10].equals("move"))
                && structureBoundingBox.intersectsWith(destinationBox))
        {
            throw new CommandException("commands.clone.noOverlap");
        }

        if (args.length >= 11 && args[10].equals("move"))
        {
            isMove = true;
        }

        if (structureBoundingBox.minY >= 0
                && structureBoundingBox.maxY < 256
                && destinationBox.minY >= 0
                && destinationBox.maxY < 256)
        {
            World entityWorld = sender.getEntityWorld();

            if (entityWorld.isAreaLoaded(structureBoundingBox) && entityWorld.isAreaLoaded(destinationBox))
            {
                boolean isMasked = false;

                if (args.length >= 10)
                {
                    if (args[9].equals("masked"))
                    {
                        isMasked = true;
                    }
                    else if (args[9].equals("filtered"))
                    {
                        if (args.length < 12)
                        {
                            throw new WrongUsageException("commands.clone.usage");
                        }

                        block = getBlockByText(sender, args[11]);

                        if (args.length >= 13)
                        {
                            filterMeta = parseInt(args[12], 0, 15);
                        }
                    }
                }

                List<CommandClone.StaticCloneData> list = Lists.newArrayList();
                List<CommandClone.StaticCloneData> tileEntityClones = Lists.newArrayList();
                List<CommandClone.StaticCloneData> nonFullClones = Lists.newArrayList();
                LinkedList<BlockPos> linkedList = Lists.newLinkedList();
                BlockPos offset = new BlockPos(
                    destinationBox.minX - structureBoundingBox.minX,
                    destinationBox.minY - structureBoundingBox.minY,
                    destinationBox.minZ - structureBoundingBox.minZ
                );

                for (int index = structureBoundingBox.minZ; index <= structureBoundingBox.maxZ; index++)
                {
                    for (int blockY = structureBoundingBox.minY; blockY <= structureBoundingBox.maxY; blockY++)
                    {
                        for (int blockX = structureBoundingBox.minX; blockX <= structureBoundingBox.maxX; blockX++)
                        {
                            BlockPos sourcePos = new BlockPos(blockX, blockY, index);
                            BlockPos targetPos = sourcePos.add(offset);
                            IBlockState blockState = entityWorld.getBlockState(sourcePos);

                            if ((!isMasked || blockState.getBlock() != Blocks.air)
                                    && (block == null || blockState.getBlock() == block && (filterMeta < 0 || blockState.getBlock().getMetaFromState(blockState) == filterMeta)))
                            {
                                TileEntity tileEntity = entityWorld.getTileEntity(sourcePos);

                                if (tileEntity != null)
                                {
                                    NBTTagCompound nbtTagCompound = new NBTTagCompound();
                                    tileEntity.writeToNBT(nbtTagCompound);
                                    tileEntityClones.add(new CommandClone.StaticCloneData(targetPos, blockState, nbtTagCompound));
                                    linkedList.addLast(sourcePos);
                                }
                                else if (!blockState.getBlock().isFullBlock() && !blockState.getBlock().isFullCube())
                                {
                                    nonFullClones.add(new CommandClone.StaticCloneData(targetPos, blockState, null));
                                    linkedList.addFirst(sourcePos);
                                }
                                else
                                {
                                    list.add(new CommandClone.StaticCloneData(targetPos, blockState, null));
                                    linkedList.addLast(sourcePos);
                                }
                            }
                        }
                    }
                }

                if (isMove)
                {
                    for (BlockPos movedSourcePos : linkedList)
                    {
                        TileEntity sourceTileEntity = entityWorld.getTileEntity(movedSourcePos);

                        if (sourceTileEntity instanceof IInventory)
                        {
                            ((IInventory)sourceTileEntity).clear();
                        }

                        entityWorld.setBlockState(movedSourcePos, Blocks.barrier.getDefaultState(), 2);
                    }

                    for (BlockPos vacatedPos : linkedList)
                    {
                        entityWorld.setBlockState(vacatedPos, Blocks.air.getDefaultState(), 3);
                    }
                }

                List<CommandClone.StaticCloneData> allClones = Lists.newArrayList();
                allClones.addAll(list);
                allClones.addAll(tileEntityClones);
                allClones.addAll(nonFullClones);
                List<CommandClone.StaticCloneData> reversedClones = Lists.reverse(allClones);

                for (CommandClone.StaticCloneData commandclone$staticclonedata : reversedClones)
                {
                    TileEntity existingTileEntity = entityWorld.getTileEntity(commandclone$staticclonedata.pos);

                    if (existingTileEntity instanceof IInventory)
                    {
                        ((IInventory)existingTileEntity).clear();
                    }

                    entityWorld.setBlockState(commandclone$staticclonedata.pos, Blocks.barrier.getDefaultState(), 2);
                }

                objects = 0;

                for (CommandClone.StaticCloneData commandclone$staticclonedata1 : allClones)
                {
                    if (entityWorld.setBlockState(commandclone$staticclonedata1.pos, commandclone$staticclonedata1.blockState, 2))
                    {
                        objects++;
                    }
                }

                for (CommandClone.StaticCloneData commandclone$staticclonedata2 : tileEntityClones)
                {
                    TileEntity targetTileEntity = entityWorld.getTileEntity(commandclone$staticclonedata2.pos);

                    if (commandclone$staticclonedata2.compound != null && targetTileEntity != null)
                    {
                        commandclone$staticclonedata2.compound.setInteger("x", commandclone$staticclonedata2.pos.getX());
                        commandclone$staticclonedata2.compound.setInteger("y", commandclone$staticclonedata2.pos.getY());
                        commandclone$staticclonedata2.compound.setInteger("z", commandclone$staticclonedata2.pos.getZ());
                        targetTileEntity.readFromNBT(commandclone$staticclonedata2.compound);
                        targetTileEntity.markDirty();
                    }

                    entityWorld.setBlockState(commandclone$staticclonedata2.pos, commandclone$staticclonedata2.blockState, 2);
                }

                for (CommandClone.StaticCloneData commandclone$staticclonedata3 : reversedClones)
                {
                    entityWorld.notifyNeighborsRespectDebug(commandclone$staticclonedata3.pos, commandclone$staticclonedata3.blockState.getBlock());
                }

                List<NextTickListEntry> pendingBlockUpdatesInBox = entityWorld.getPendingBlockUpdatesInBox(structureBoundingBox, false);

                if (pendingBlockUpdatesInBox != null)
                {
                    for (NextTickListEntry nextTickListEntry : pendingBlockUpdatesInBox)
                    {
                        if (structureBoundingBox.isVecInside(nextTickListEntry.position))
                        {
                            BlockPos scheduledPos = nextTickListEntry.position.add(offset);
                            entityWorld.scheduleBlockUpdate(
                                scheduledPos,
                                nextTickListEntry.getBlock(),
                                (int)(nextTickListEntry.scheduledTime - entityWorld.getWorldInfo().getWorldTotalTime()),
                                nextTickListEntry.priority
                            );
                        }
                    }
                }

                if (objects <= 0)
                {
                    throw new CommandException("commands.clone.failed");
                }

                sender.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, objects);
                notifyOperators(sender, this, "commands.clone.success", objects);
            }
            else
            {
                throw new CommandException("commands.clone.outOfWorld");
            }
        }
        else
        {
            throw new CommandException("commands.clone.outOfWorld");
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
        else if (args.length > 6 && args.length <= 9)
        {
            return getTabCompletionCoordinate(args, 6, pos);
        }
        else if (args.length == 10)
        {
            return getListOfStringsMatchingLastWord(args, "replace", "masked", "filtered");
        }
        else if (args.length == 11)
        {
            return getListOfStringsMatchingLastWord(args, "normal", "force", "move");
        }
        else
        {
            return args.length == 12 && "filtered".equals(args[9]) ? getListOfStringsMatchingLastWord(args, Block.blockRegistry.getKeys()) : null;
        }
    }

    static class StaticCloneData
    {
        public final BlockPos pos;
        public final IBlockState blockState;
        public final NBTTagCompound compound;

        public StaticCloneData(BlockPos posIn, IBlockState stateIn, NBTTagCompound compoundIn)
        {
            this.pos = posIn;
            this.blockState = stateIn;
            this.compound = compoundIn;
        }
    }
}
