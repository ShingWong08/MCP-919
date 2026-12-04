package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHugeMushroom;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class WorldGenBigMushroom extends WorldGenerator
{
    private Block mushroomType;

    public WorldGenBigMushroom(Block block)
    {
        super(true);
        this.mushroomType = block;
    }

    public WorldGenBigMushroom()
    {
        super(false);
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        if (this.mushroomType == null)
        {
            this.mushroomType = rand.nextBoolean() ? Blocks.brown_mushroom_block : Blocks.red_mushroom_block;
        }

        int stemHeight = rand.nextInt(3) + 4;
        boolean hasSpace = true;

        if (position.getY() >= 1 && position.getY() + stemHeight + 1 < 256)
        {
            for (int index = position.getY(); index <= position.getY() + 1 + stemHeight; index++)
            {
                int checkRadius = 3;

                if (index <= position.getY() + 3)
                {
                    checkRadius = 0;
                }

                BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

                for (int checkX = position.getX() - checkRadius; checkX <= position.getX() + checkRadius && hasSpace; checkX++)
                {
                    for (int checkZ = position.getZ() - checkRadius; checkZ <= position.getZ() + checkRadius && hasSpace; checkZ++)
                    {
                        if (index >= 0 && index < 256)
                        {
                            Block block = worldIn.getBlockState(blockpos$mutableblockpos.set(checkX, index, checkZ)).getBlock();

                            if (block.getMaterial() != Material.air && block.getMaterial() != Material.leaves)
                            {
                                hasSpace = false;
                            }
                        }
                        else
                        {
                            hasSpace = false;
                        }
                    }
                }
            }

            if (!hasSpace)
            {
                return false;
            }

            Block groundBlock = worldIn.getBlockState(position.down()).getBlock();

            if (groundBlock != Blocks.dirt && groundBlock != Blocks.grass && groundBlock != Blocks.mycelium)
            {
                return false;
            }

            int capStartY = position.getY() + stemHeight;

            if (this.mushroomType == Blocks.red_mushroom_block)
            {
                capStartY = position.getY() + stemHeight - 3;
            }

            for (int capY = capStartY; capY <= position.getY() + stemHeight; capY++)
            {
                int capRadius = 1;

                if (capY < position.getY() + stemHeight)
                {
                    capRadius++;
                }

                if (this.mushroomType == Blocks.brown_mushroom_block)
                {
                    capRadius = 3;
                }

                int capMinX = position.getX() - capRadius;
                int capMaxX = position.getX() + capRadius;
                int capMinZ = position.getZ() - capRadius;
                int capMaxZ = position.getZ() + capRadius;

                for (int capX = capMinX; capX <= capMaxX; capX++)
                {
                    for (int capZ = capMinZ; capZ <= capMaxZ; capZ++)
                    {
                        int meta = 5;

                        if (capX == capMinX)
                        {
                            meta--;
                        }
                        else if (capX == capMaxX)
                        {
                            meta++;
                        }

                        if (capZ == capMinZ)
                        {
                            meta -= 3;
                        }
                        else if (capZ == capMaxZ)
                        {
                            meta += 3;
                        }

                        BlockHugeMushroom.EnumType blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.byMetadata(meta);

                        if (this.mushroomType == Blocks.brown_mushroom_block || capY < position.getY() + stemHeight)
                        {
                            if ((capX == capMinX || capX == capMaxX) && (capZ == capMinZ || capZ == capMaxZ))
                            {
                                continue;
                            }

                            if (capX == position.getX() - (capRadius - 1) && capZ == capMinZ)
                            {
                                blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.NORTH_WEST;
                            }

                            if (capX == capMinX && capZ == position.getZ() - (capRadius - 1))
                            {
                                blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.NORTH_WEST;
                            }

                            if (capX == position.getX() + (capRadius - 1) && capZ == capMinZ)
                            {
                                blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.NORTH_EAST;
                            }

                            if (capX == capMaxX && capZ == position.getZ() - (capRadius - 1))
                            {
                                blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.NORTH_EAST;
                            }

                            if (capX == position.getX() - (capRadius - 1) && capZ == capMaxZ)
                            {
                                blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.SOUTH_WEST;
                            }

                            if (capX == capMinX && capZ == position.getZ() + (capRadius - 1))
                            {
                                blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.SOUTH_WEST;
                            }

                            if (capX == position.getX() + (capRadius - 1) && capZ == capMaxZ)
                            {
                                blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.SOUTH_EAST;
                            }

                            if (capX == capMaxX && capZ == position.getZ() + (capRadius - 1))
                            {
                                blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.SOUTH_EAST;
                            }
                        }

                        if (blockhugemushroom$enumtype == BlockHugeMushroom.EnumType.CENTER && capY < position.getY() + stemHeight)
                        {
                            blockhugemushroom$enumtype = BlockHugeMushroom.EnumType.ALL_INSIDE;
                        }

                        if (position.getY() >= position.getY() + stemHeight - 1 || blockhugemushroom$enumtype != BlockHugeMushroom.EnumType.ALL_INSIDE
                           )
                        {
                            BlockPos blockPos = new BlockPos(capX, capY, capZ);

                            if (!worldIn.getBlockState(blockPos).getBlock().isFullBlock())
                            {
                                this.setBlockAndNotifyAdequately(
                                    worldIn,
                                    blockPos,
                                    this.mushroomType.getDefaultState().withProperty(BlockHugeMushroom.VARIANT, blockhugemushroom$enumtype)
                                );
                            }
                        }
                    }
                }
            }

            for (int stemLevel = 0; stemLevel < stemHeight; stemLevel++)
            {
                Block stemBlock = worldIn.getBlockState(position.up(stemLevel)).getBlock();

                if (!stemBlock.isFullBlock())
                {
                    this.setBlockAndNotifyAdequately(
                        worldIn,
                        position.up(stemLevel),
                        this.mushroomType.getDefaultState().withProperty(BlockHugeMushroom.VARIANT, BlockHugeMushroom.EnumType.STEM)
                    );
                }
            }

            return true;
        }
        else
        {
            return false;
        }
    }
}
