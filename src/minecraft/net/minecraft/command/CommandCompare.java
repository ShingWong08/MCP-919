package net.minecraft.command;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;

public class CommandCompare extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "testforblocks";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.compare.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 9)
        {
            throw new WrongUsageException("commands.compare.usage");
        }

        sender.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, 0);
        BlockPos blockPos = parseBlockPos(sender, args, 0, false);
        BlockPos sourceEnd = parseBlockPos(sender, args, 3, false);
        BlockPos destinationStart = parseBlockPos(sender, args, 6, false);
        StructureBoundingBox structureBoundingBox = new StructureBoundingBox(blockPos, sourceEnd);
        StructureBoundingBox destinationBox = new StructureBoundingBox(destinationStart, destinationStart.add(structureBoundingBox.getLength()));
        int objects = structureBoundingBox.getXSize() * structureBoundingBox.getYSize() * structureBoundingBox.getZSize();

        if (objects > 524288)
        {
            throw new CommandException("commands.compare.tooManyBlocks", objects, 524288);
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

                if (args.length > 9 && args[9].equals("masked"))
                {
                    isMasked = true;
                }

                objects = 0;
                BlockPos offset = new BlockPos(
                    destinationBox.minX - structureBoundingBox.minX,
                    destinationBox.minY - structureBoundingBox.minY,
                    destinationBox.minZ - structureBoundingBox.minZ
                );
                BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();
                BlockPos.MutableBlockPos blockpos$mutableblockpos1 = new BlockPos.MutableBlockPos();

                for (int index = structureBoundingBox.minZ; index <= structureBoundingBox.maxZ; index++)
                {
                    for (int blockY = structureBoundingBox.minY; blockY <= structureBoundingBox.maxY; blockY++)
                    {
                        for (int blockX = structureBoundingBox.minX; blockX <= structureBoundingBox.maxX; blockX++)
                        {
                            blockpos$mutableblockpos.set(blockX, blockY, index);
                            blockpos$mutableblockpos1.set(blockX + offset.getX(), blockY + offset.getY(), index + offset.getZ());
                            boolean isDifferent = false;
                            IBlockState blockState = entityWorld.getBlockState(blockpos$mutableblockpos);

                            if (!isMasked || blockState.getBlock() != Blocks.air)
                            {
                                if (blockState == entityWorld.getBlockState(blockpos$mutableblockpos1))
                                {
                                    TileEntity tileEntity = entityWorld.getTileEntity(blockpos$mutableblockpos);
                                    TileEntity destinationTileEntity = entityWorld.getTileEntity(blockpos$mutableblockpos1);

                                    if (tileEntity != null && destinationTileEntity != null)
                                    {
                                        NBTTagCompound nbtTagCompound = new NBTTagCompound();
                                        tileEntity.writeToNBT(nbtTagCompound);
                                        nbtTagCompound.removeTag("x");
                                        nbtTagCompound.removeTag("y");
                                        nbtTagCompound.removeTag("z");
                                        NBTTagCompound destinationTag = new NBTTagCompound();
                                        destinationTileEntity.writeToNBT(destinationTag);
                                        destinationTag.removeTag("x");
                                        destinationTag.removeTag("y");
                                        destinationTag.removeTag("z");

                                        if (!nbtTagCompound.equals(destinationTag))
                                        {
                                            isDifferent = true;
                                        }
                                    }
                                    else if (tileEntity != null)
                                    {
                                        isDifferent = true;
                                    }
                                }
                                else
                                {
                                    isDifferent = true;
                                }

                                objects++;

                                if (isDifferent)
                                {
                                    throw new CommandException("commands.compare.failed");
                                }
                            }
                        }
                    }
                }

                sender.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, objects);
                notifyOperators(sender, this, "commands.compare.success", objects);
            }
            else
            {
                throw new CommandException("commands.compare.outOfWorld");
            }
        }
        else
        {
            throw new CommandException("commands.compare.outOfWorld");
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
        else
        {
            return args.length == 10 ? getListOfStringsMatchingLastWord(args, "masked", "all") : null;
        }
    }
}
