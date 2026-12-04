package net.minecraft.world.gen.structure;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemDoor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;

public abstract class StructureComponent
{
    protected StructureBoundingBox boundingBox;
    protected EnumFacing coordBaseMode;
    protected int componentType;

    public StructureComponent()
    {
    }

    protected StructureComponent(int type)
    {
        this.componentType = type;
    }

    public NBTTagCompound createStructureBaseNBT()
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        nbtTagCompound.setString("id", MapGenStructureIO.getStructureComponentName(this));
        nbtTagCompound.setTag("BB", this.boundingBox.toNBTTagIntArray());
        nbtTagCompound.setInteger("O", this.coordBaseMode == null ? -1 : this.coordBaseMode.getHorizontalIndex());
        nbtTagCompound.setInteger("GD", this.componentType);
        this.writeStructureToNBT(nbtTagCompound);
        return nbtTagCompound;
    }

    protected abstract void writeStructureToNBT(NBTTagCompound tagCompound);

    public void readStructureBaseNBT(World worldIn, NBTTagCompound tagCompound)
    {
        if (tagCompound.hasKey("BB"))
        {
            this.boundingBox = new StructureBoundingBox(tagCompound.getIntArray("BB"));
        }

        int integer = tagCompound.getInteger("O");
        this.coordBaseMode = integer == -1 ? null : EnumFacing.getHorizontal(integer);
        this.componentType = tagCompound.getInteger("GD");
        this.readStructureFromNBT(tagCompound);
    }

    protected abstract void readStructureFromNBT(NBTTagCompound tagCompound);

    public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
    {
    }

    public abstract boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn);

    public StructureBoundingBox getBoundingBox()
    {
        return this.boundingBox;
    }

    public int getComponentType()
    {
        return this.componentType;
    }

    public static StructureComponent findIntersecting(List<StructureComponent> listIn, StructureBoundingBox boundingboxIn)
    {
        for (StructureComponent structureComponent : listIn)
        {
            if (structureComponent.getBoundingBox() != null && structureComponent.getBoundingBox().intersectsWith(boundingboxIn))
            {
                return structureComponent;
            }
        }

        return null;
    }

    public BlockPos getBoundingBoxCenter()
    {
        return new BlockPos(this.boundingBox.getCenter());
    }

    protected boolean isLiquidInStructureBoundingBox(World worldIn, StructureBoundingBox boundingboxIn)
    {
        int xIn = Math.max(this.boundingBox.minX - 1, boundingboxIn.minX);
        int yIn = Math.max(this.boundingBox.minY - 1, boundingboxIn.minY);
        int zIn = Math.max(this.boundingBox.minZ - 1, boundingboxIn.minZ);
        int maxX = Math.min(this.boundingBox.maxX + 1, boundingboxIn.maxX);
        int maxY = Math.min(this.boundingBox.maxY + 1, boundingboxIn.maxY);
        int maxZ = Math.min(this.boundingBox.maxZ + 1, boundingboxIn.maxZ);
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = xIn; index <= maxX; index++)
        {
            for (int topBottomZ = zIn; topBottomZ <= maxZ; topBottomZ++)
            {
                if (worldIn.getBlockState(blockpos$mutableblockpos.set(index, yIn, topBottomZ)).getBlock().getMaterial().isLiquid())
                {
                    return true;
                }

                if (worldIn.getBlockState(blockpos$mutableblockpos.set(index, maxY, topBottomZ)).getBlock().getMaterial().isLiquid())
                {
                    return true;
                }
            }
        }

        for (int northSouthX = xIn; northSouthX <= maxX; northSouthX++)
        {
            for (int northSouthY = yIn; northSouthY <= maxY; northSouthY++)
            {
                if (worldIn.getBlockState(blockpos$mutableblockpos.set(northSouthX, northSouthY, zIn)).getBlock().getMaterial().isLiquid())
                {
                    return true;
                }

                if (worldIn.getBlockState(blockpos$mutableblockpos.set(northSouthX, northSouthY, maxZ)).getBlock().getMaterial().isLiquid())
                {
                    return true;
                }
            }
        }

        for (int eastWestZ = zIn; eastWestZ <= maxZ; eastWestZ++)
        {
            for (int eastWestY = yIn; eastWestY <= maxY; eastWestY++)
            {
                if (worldIn.getBlockState(blockpos$mutableblockpos.set(xIn, eastWestY, eastWestZ)).getBlock().getMaterial().isLiquid())
                {
                    return true;
                }

                if (worldIn.getBlockState(blockpos$mutableblockpos.set(maxX, eastWestY, eastWestZ)).getBlock().getMaterial().isLiquid())
                {
                    return true;
                }
            }
        }

        return false;
    }

    protected int getXWithOffset(int x, int z)
    {
        if (this.coordBaseMode == null)
        {
            return x;
        }

        switch (this.coordBaseMode)
        {
            case NORTH:
            case SOUTH:
                return this.boundingBox.minX + x;

            case WEST:
                return this.boundingBox.maxX - z;

            case EAST:
                return this.boundingBox.minX + z;

            default:
                return x;
        }
    }

    protected int getYWithOffset(int y)
    {
        return this.coordBaseMode == null ? y : y + this.boundingBox.minY;
    }

    protected int getZWithOffset(int x, int z)
    {
        if (this.coordBaseMode == null)
        {
            return z;
        }

        switch (this.coordBaseMode)
        {
            case NORTH:
                return this.boundingBox.maxZ - z;

            case SOUTH:
                return this.boundingBox.minZ + z;

            case WEST:
            case EAST:
                return this.boundingBox.minZ + x;

            default:
                return z;
        }
    }

    protected int getMetadataWithOffset(Block blockIn, int meta)
    {
        if (blockIn == Blocks.rail)
        {
            if (this.coordBaseMode == EnumFacing.WEST || this.coordBaseMode == EnumFacing.EAST)
            {
                if (meta == 1)
                {
                    return 0;
                }

                return 1;
            }
        }
        else if (blockIn instanceof BlockDoor)
        {
            if (this.coordBaseMode == EnumFacing.SOUTH)
            {
                if (meta == 0)
                {
                    return 2;
                }

                if (meta == 2)
                {
                    return 0;
                }
            }
            else
            {
                if (this.coordBaseMode == EnumFacing.WEST)
                {
                    return meta + 1 & 3;
                }

                if (this.coordBaseMode == EnumFacing.EAST)
                {
                    return meta + 3 & 3;
                }
            }
        }
        else if (blockIn != Blocks.stone_stairs
                 && blockIn != Blocks.oak_stairs
                 && blockIn != Blocks.nether_brick_stairs
                 && blockIn != Blocks.stone_brick_stairs
                 && blockIn != Blocks.sandstone_stairs)
        {
            if (blockIn == Blocks.ladder)
            {
                if (this.coordBaseMode == EnumFacing.SOUTH)
                {
                    if (meta == EnumFacing.NORTH.getIndex())
                    {
                        return EnumFacing.SOUTH.getIndex();
                    }

                    if (meta == EnumFacing.SOUTH.getIndex())
                    {
                        return EnumFacing.NORTH.getIndex();
                    }
                }
                else if (this.coordBaseMode == EnumFacing.WEST)
                {
                    if (meta == EnumFacing.NORTH.getIndex())
                    {
                        return EnumFacing.WEST.getIndex();
                    }

                    if (meta == EnumFacing.SOUTH.getIndex())
                    {
                        return EnumFacing.EAST.getIndex();
                    }

                    if (meta == EnumFacing.WEST.getIndex())
                    {
                        return EnumFacing.NORTH.getIndex();
                    }

                    if (meta == EnumFacing.EAST.getIndex())
                    {
                        return EnumFacing.SOUTH.getIndex();
                    }
                }
                else if (this.coordBaseMode == EnumFacing.EAST)
                {
                    if (meta == EnumFacing.NORTH.getIndex())
                    {
                        return EnumFacing.EAST.getIndex();
                    }

                    if (meta == EnumFacing.SOUTH.getIndex())
                    {
                        return EnumFacing.WEST.getIndex();
                    }

                    if (meta == EnumFacing.WEST.getIndex())
                    {
                        return EnumFacing.NORTH.getIndex();
                    }

                    if (meta == EnumFacing.EAST.getIndex())
                    {
                        return EnumFacing.SOUTH.getIndex();
                    }
                }
            }
            else if (blockIn == Blocks.stone_button)
            {
                if (this.coordBaseMode == EnumFacing.SOUTH)
                {
                    if (meta == 3)
                    {
                        return 4;
                    }

                    if (meta == 4)
                    {
                        return 3;
                    }
                }
                else if (this.coordBaseMode == EnumFacing.WEST)
                {
                    if (meta == 3)
                    {
                        return 1;
                    }

                    if (meta == 4)
                    {
                        return 2;
                    }

                    if (meta == 2)
                    {
                        return 3;
                    }

                    if (meta == 1)
                    {
                        return 4;
                    }
                }
                else if (this.coordBaseMode == EnumFacing.EAST)
                {
                    if (meta == 3)
                    {
                        return 2;
                    }

                    if (meta == 4)
                    {
                        return 1;
                    }

                    if (meta == 2)
                    {
                        return 3;
                    }

                    if (meta == 1)
                    {
                        return 4;
                    }
                }
            }
            else if (blockIn == Blocks.tripwire_hook || blockIn instanceof BlockDirectional)
            {
                EnumFacing horizontal = EnumFacing.getHorizontal(meta);

                if (this.coordBaseMode == EnumFacing.SOUTH)
                {
                    if (horizontal == EnumFacing.SOUTH || horizontal == EnumFacing.NORTH)
                    {
                        return horizontal.getOpposite().getHorizontalIndex();
                    }
                }
                else if (this.coordBaseMode == EnumFacing.WEST)
                {
                    if (horizontal == EnumFacing.NORTH)
                    {
                        return EnumFacing.WEST.getHorizontalIndex();
                    }

                    if (horizontal == EnumFacing.SOUTH)
                    {
                        return EnumFacing.EAST.getHorizontalIndex();
                    }

                    if (horizontal == EnumFacing.WEST)
                    {
                        return EnumFacing.NORTH.getHorizontalIndex();
                    }

                    if (horizontal == EnumFacing.EAST)
                    {
                        return EnumFacing.SOUTH.getHorizontalIndex();
                    }
                }
                else if (this.coordBaseMode == EnumFacing.EAST)
                {
                    if (horizontal == EnumFacing.NORTH)
                    {
                        return EnumFacing.EAST.getHorizontalIndex();
                    }

                    if (horizontal == EnumFacing.SOUTH)
                    {
                        return EnumFacing.WEST.getHorizontalIndex();
                    }

                    if (horizontal == EnumFacing.WEST)
                    {
                        return EnumFacing.NORTH.getHorizontalIndex();
                    }

                    if (horizontal == EnumFacing.EAST)
                    {
                        return EnumFacing.SOUTH.getHorizontalIndex();
                    }
                }
            }
            else if (blockIn == Blocks.piston
                     || blockIn == Blocks.sticky_piston
                     || blockIn == Blocks.lever
                     || blockIn == Blocks.dispenser)
            {
                if (this.coordBaseMode == EnumFacing.SOUTH)
                {
                    if (meta == EnumFacing.NORTH.getIndex() || meta == EnumFacing.SOUTH.getIndex())
                    {
                        return EnumFacing.getFront(meta).getOpposite().getIndex();
                    }
                }
                else if (this.coordBaseMode == EnumFacing.WEST)
                {
                    if (meta == EnumFacing.NORTH.getIndex())
                    {
                        return EnumFacing.WEST.getIndex();
                    }

                    if (meta == EnumFacing.SOUTH.getIndex())
                    {
                        return EnumFacing.EAST.getIndex();
                    }

                    if (meta == EnumFacing.WEST.getIndex())
                    {
                        return EnumFacing.NORTH.getIndex();
                    }

                    if (meta == EnumFacing.EAST.getIndex())
                    {
                        return EnumFacing.SOUTH.getIndex();
                    }
                }
                else if (this.coordBaseMode == EnumFacing.EAST)
                {
                    if (meta == EnumFacing.NORTH.getIndex())
                    {
                        return EnumFacing.EAST.getIndex();
                    }

                    if (meta == EnumFacing.SOUTH.getIndex())
                    {
                        return EnumFacing.WEST.getIndex();
                    }

                    if (meta == EnumFacing.WEST.getIndex())
                    {
                        return EnumFacing.NORTH.getIndex();
                    }

                    if (meta == EnumFacing.EAST.getIndex())
                    {
                        return EnumFacing.SOUTH.getIndex();
                    }
                }
            }
        }
        else if (this.coordBaseMode == EnumFacing.SOUTH)
        {
            if (meta == 2)
            {
                return 3;
            }

            if (meta == 3)
            {
                return 2;
            }
        }
        else if (this.coordBaseMode == EnumFacing.WEST)
        {
            if (meta == 0)
            {
                return 2;
            }

            if (meta == 1)
            {
                return 3;
            }

            if (meta == 2)
            {
                return 0;
            }

            if (meta == 3)
            {
                return 1;
            }
        }
        else if (this.coordBaseMode == EnumFacing.EAST)
        {
            if (meta == 0)
            {
                return 2;
            }

            if (meta == 1)
            {
                return 3;
            }

            if (meta == 2)
            {
                return 1;
            }

            if (meta == 3)
            {
                return 0;
            }
        }

        return meta;
    }

    protected void setBlockState(World worldIn, IBlockState blockstateIn, int x, int y, int z, StructureBoundingBox boundingboxIn)
    {
        BlockPos blockPos = new BlockPos(this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z));

        if (boundingboxIn.isVecInside(blockPos))
        {
            worldIn.setBlockState(blockPos, blockstateIn, 2);
        }
    }

    protected IBlockState getBlockStateFromPos(World worldIn, int x, int y, int z, StructureBoundingBox boundingboxIn)
    {
        int worldX = this.getXWithOffset(x, z);
        int worldY = this.getYWithOffset(y);
        int worldZ = this.getZWithOffset(x, z);
        BlockPos blockPos = new BlockPos(worldX, worldY, worldZ);
        return !boundingboxIn.isVecInside(blockPos) ? Blocks.air.getDefaultState() : worldIn.getBlockState(blockPos);
    }

    protected void fillWithAir(
        World worldIn, StructureBoundingBox structurebb, int minX, int minY, int minZ, int maxX, int maxY, int maxZ
    )
    {
        for (int index = minY; index <= maxY; index++)
        {
            for (int localX = minX; localX <= maxX; localX++)
            {
                for (int localZ = minZ; localZ <= maxZ; localZ++)
                {
                    this.setBlockState(worldIn, Blocks.air.getDefaultState(), localX, index, localZ, structurebb);
                }
            }
        }
    }

    protected void fillWithBlocks(
        World worldIn,
        StructureBoundingBox boundingboxIn,
        int xMin,
        int yMin,
        int zMin,
        int xMax,
        int yMax,
        int zMax,
        IBlockState boundaryBlockState,
        IBlockState insideBlockState,
        boolean existingOnly
    )
    {
        for (int index = yMin; index <= yMax; index++)
        {
            for (int localX = xMin; localX <= xMax; localX++)
            {
                for (int localZ = zMin; localZ <= zMax; localZ++)
                {
                    if (!existingOnly || this.getBlockStateFromPos(worldIn, localX, index, localZ, boundingboxIn).getBlock().getMaterial() != Material.air)
                    {
                        if (index != yMin && index != yMax && localX != xMin && localX != xMax && localZ != zMin && localZ != zMax)
                        {
                            this.setBlockState(worldIn, insideBlockState, localX, index, localZ, boundingboxIn);
                        }
                        else
                        {
                            this.setBlockState(worldIn, boundaryBlockState, localX, index, localZ, boundingboxIn);
                        }
                    }
                }
            }
        }
    }

    protected void fillWithRandomizedBlocks(
        World worldIn,
        StructureBoundingBox boundingboxIn,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ,
        boolean alwaysReplace,
        Random rand,
        StructureComponent.BlockSelector blockselector
    )
    {
        for (int index = minY; index <= maxY; index++)
        {
            for (int localX = minX; localX <= maxX; localX++)
            {
                for (int localZ = minZ; localZ <= maxZ; localZ++)
                {
                    if (!alwaysReplace || this.getBlockStateFromPos(worldIn, localX, index, localZ, boundingboxIn).getBlock().getMaterial() != Material.air)
                    {
                        blockselector.selectBlocks(
                            rand, localX, index, localZ, index == minY || index == maxY || localX == minX || localX == maxX || localZ == minZ || localZ == maxZ
                        );
                        this.setBlockState(worldIn, blockselector.getBlockState(), localX, index, localZ, boundingboxIn);
                    }
                }
            }
        }
    }

    /**
     * Fills a box with blocks where each position is placed only with the given chance, using one state for the
     * boundary and another for the inside, optionally only over non-air blocks.
     */
    protected void randomlyFillWithBlocks(
        World worldIn,
        StructureBoundingBox boundingboxIn,
        Random rand,
        float chance,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ,
        IBlockState blockstate1,
        IBlockState blockstate2,
        boolean existingOnly
    )
    {
        for (int index = minY; index <= maxY; index++)
        {
            for (int localX = minX; localX <= maxX; localX++)
            {
                for (int localZ = minZ; localZ <= maxZ; localZ++)
                {
                    if (!(rand.nextFloat() > chance)
                            && (!existingOnly || this.getBlockStateFromPos(worldIn, localX, index, localZ, boundingboxIn).getBlock().getMaterial() != Material.air))
                    {
                        if (index != minY && index != maxY && localX != minX && localX != maxX && localZ != minZ && localZ != maxZ)
                        {
                            this.setBlockState(worldIn, blockstate2, localX, index, localZ, boundingboxIn);
                        }
                        else
                        {
                            this.setBlockState(worldIn, blockstate1, localX, index, localZ, boundingboxIn);
                        }
                    }
                }
            }
        }
    }

    protected void randomlyPlaceBlock(
        World worldIn,
        StructureBoundingBox boundingboxIn,
        Random rand,
        float chance,
        int x,
        int y,
        int z,
        IBlockState blockstateIn
    )
    {
        if (rand.nextFloat() < chance)
        {
            this.setBlockState(worldIn, blockstateIn, x, y, z, boundingboxIn);
        }
    }

    protected void randomlyRareFillWithBlocks(
        World worldIn,
        StructureBoundingBox boundingboxIn,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ,
        IBlockState blockstateIn,
        boolean excludeAir
    )
    {
        float sizeX = maxX - minX + 1;
        float sizeY = maxY - minY + 1;
        float sizeZ = maxZ - minZ + 1;
        float centerX = minX + sizeX / 2.0F;
        float centerZ = minZ + sizeZ / 2.0F;

        for (int index = minY; index <= maxY; index++)
        {
            float relativeY = (index - minY) / sizeY;

            for (int localX = minX; localX <= maxX; localX++)
            {
                float relativeX = (localX - centerX) / (sizeX * 0.5F);

                for (int localZ = minZ; localZ <= maxZ; localZ++)
                {
                    float relativeZ = (localZ - centerZ) / (sizeZ * 0.5F);

                    if (!excludeAir || this.getBlockStateFromPos(worldIn, localX, index, localZ, boundingboxIn).getBlock().getMaterial() != Material.air)
                    {
                        float distanceSq = relativeX * relativeX + relativeY * relativeY + relativeZ * relativeZ;

                        if (distanceSq <= 1.05F)
                        {
                            this.setBlockState(worldIn, blockstateIn, localX, index, localZ, boundingboxIn);
                        }
                    }
                }
            }
        }
    }

    protected void clearCurrentPositionBlocksUpwards(World worldIn, int x, int y, int z, StructureBoundingBox structurebb)
    {
        BlockPos blockPos = new BlockPos(this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z));

        if (structurebb.isVecInside(blockPos))
        {
            while (!worldIn.isAirBlock(blockPos) && blockPos.getY() < 255)
            {
                worldIn.setBlockState(blockPos, Blocks.air.getDefaultState(), 2);
                blockPos = blockPos.up();
            }
        }
    }

    protected void replaceAirAndLiquidDownwards(World worldIn, IBlockState blockstateIn, int x, int y, int z, StructureBoundingBox boundingboxIn)
    {
        int worldX = this.getXWithOffset(x, z);
        int worldY = this.getYWithOffset(y);
        int worldZ = this.getZWithOffset(x, z);

        if (boundingboxIn.isVecInside(new BlockPos(worldX, worldY, worldZ)))
        {
            while (
                (
                    worldIn.isAirBlock(new BlockPos(worldX, worldY, worldZ))
                    || worldIn.getBlockState(new BlockPos(worldX, worldY, worldZ)).getBlock().getMaterial().isLiquid()
                )
                && worldY > 1
            )
            {
                worldIn.setBlockState(new BlockPos(worldX, worldY, worldZ), blockstateIn, 2);
                worldY--;
            }
        }
    }

    protected boolean generateChestContents(
        World worldIn,
        StructureBoundingBox boundingBoxIn,
        Random rand,
        int x,
        int y,
        int z,
        List<WeightedRandomChestContent> listIn,
        int max
    )
    {
        BlockPos blockPos = new BlockPos(this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z));

        if (boundingBoxIn.isVecInside(blockPos) && worldIn.getBlockState(blockPos).getBlock() != Blocks.chest)
        {
            IBlockState defaultState = Blocks.chest.getDefaultState();
            worldIn.setBlockState(blockPos, Blocks.chest.correctFacing(worldIn, blockPos, defaultState), 2);
            TileEntity tileEntity = worldIn.getTileEntity(blockPos);

            if (tileEntity instanceof TileEntityChest)
            {
                WeightedRandomChestContent.generateChestContents(rand, listIn, (TileEntityChest)tileEntity, max);
            }

            return true;
        }
        else
        {
            return false;
        }
    }

    protected boolean generateDispenserContents(
        World worldIn,
        StructureBoundingBox boundingBoxIn,
        Random rand,
        int x,
        int y,
        int z,
        int meta,
        List<WeightedRandomChestContent> listIn,
        int max
    )
    {
        BlockPos blockPos = new BlockPos(this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z));

        if (boundingBoxIn.isVecInside(blockPos) && worldIn.getBlockState(blockPos).getBlock() != Blocks.dispenser)
        {
            worldIn.setBlockState(blockPos, Blocks.dispenser.getStateFromMeta(this.getMetadataWithOffset(Blocks.dispenser, meta)), 2);
            TileEntity tileEntity = worldIn.getTileEntity(blockPos);

            if (tileEntity instanceof TileEntityDispenser)
            {
                WeightedRandomChestContent.generateDispenserContents(rand, listIn, (TileEntityDispenser)tileEntity, max);
            }

            return true;
        }
        else
        {
            return false;
        }
    }

    protected void placeDoorCurrentPosition(
        World worldIn, StructureBoundingBox boundingBoxIn, Random rand, int x, int y, int z, EnumFacing facing
    )
    {
        BlockPos blockPos = new BlockPos(this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z));

        if (boundingBoxIn.isVecInside(blockPos))
        {
            ItemDoor.placeDoor(worldIn, blockPos, facing.rotateYCCW(), Blocks.oak_door);
        }
    }

    public void offset(int x, int y, int z)
    {
        this.boundingBox.offset(x, y, z);
    }

    public abstract static class BlockSelector
    {
        protected IBlockState blockstate = Blocks.air.getDefaultState();

        protected BlockSelector()
        {
        }

        public abstract void selectBlocks(Random rand, int x, int y, int z, boolean wall);

        public IBlockState getBlockState()
        {
            return this.blockstate;
        }
    }
}
