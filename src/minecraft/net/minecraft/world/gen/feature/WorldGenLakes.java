package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

public class WorldGenLakes extends WorldGenerator
{
    private Block block;

    public WorldGenLakes(Block blockIn)
    {
        this.block = blockIn;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        position = position.add(-8, 0, -8);

        while (position.getY() > 5 && worldIn.isAirBlock(position))
        {
            position = position.down();
        }

        if (position.getY() <= 4)
        {
            return false;
        }

        position = position.down(4);
        boolean[] booleans = new boolean[2048];
        int blobCount = rand.nextInt(4) + 4;

        for (int index = 0; index < blobCount; index++)
        {
            double blobSizeX = rand.nextDouble() * 6.0 + 3.0;
            double blobSizeY = rand.nextDouble() * 4.0 + 2.0;
            double blobSizeZ = rand.nextDouble() * 6.0 + 3.0;
            double blobCenterX = rand.nextDouble() * (16.0 - blobSizeX - 2.0) + 1.0 + blobSizeX / 2.0;
            double blobCenterY = rand.nextDouble() * (8.0 - blobSizeY - 4.0) + 2.0 + blobSizeY / 2.0;
            double blobCenterZ = rand.nextDouble() * (16.0 - blobSizeZ - 2.0) + 1.0 + blobSizeZ / 2.0;

            for (int cellX = 1; cellX < 15; cellX++)
            {
                for (int cellZ = 1; cellZ < 15; cellZ++)
                {
                    for (int cellY = 1; cellY < 7; cellY++)
                    {
                        double normalizedX = (cellX - blobCenterX) / (blobSizeX / 2.0);
                        double normalizedY = (cellY - blobCenterY) / (blobSizeY / 2.0);
                        double normalizedZ = (cellZ - blobCenterZ) / (blobSizeZ / 2.0);
                        double distanceSquared = normalizedX * normalizedX + normalizedY * normalizedY + normalizedZ * normalizedZ;

                        if (distanceSquared < 1.0)
                        {
                            booleans[(cellX * 16 + cellZ) * 8 + cellY] = true;
                        }
                    }
                }
            }
        }

        for (int checkX = 0; checkX < 16; checkX++)
        {
            for (int checkZ = 0; checkZ < 16; checkZ++)
            {
                for (int checkY = 0; checkY < 8; checkY++)
                {
                    boolean isLakeEdge = !booleans[(checkX * 16 + checkZ) * 8 + checkY]
                                   && (
                                       checkX < 15 && booleans[((checkX + 1) * 16 + checkZ) * 8 + checkY]
                                       || checkX > 0 && booleans[((checkX - 1) * 16 + checkZ) * 8 + checkY]
                                       || checkZ < 15 && booleans[(checkX * 16 + checkZ + 1) * 8 + checkY]
                                       || checkZ > 0 && booleans[(checkX * 16 + (checkZ - 1)) * 8 + checkY]
                                       || checkY < 7 && booleans[(checkX * 16 + checkZ) * 8 + checkY + 1]
                                       || checkY > 0 && booleans[(checkX * 16 + checkZ) * 8 + (checkY - 1)]
                                   );

                    if (isLakeEdge)
                    {
                        Material material = worldIn.getBlockState(position.add(checkX, checkY, checkZ)).getBlock().getMaterial();

                        if (checkY >= 4 && material.isLiquid())
                        {
                            return false;
                        }

                        if (checkY < 4
                                && !material.isSolid()
                                && worldIn.getBlockState(position.add(checkX, checkY, checkZ)).getBlock() != this.block)
                        {
                            return false;
                        }
                    }
                }
            }
        }

        for (int fillX = 0; fillX < 16; fillX++)
        {
            for (int fillZ = 0; fillZ < 16; fillZ++)
            {
                for (int fillY = 0; fillY < 8; fillY++)
                {
                    if (booleans[(fillX * 16 + fillZ) * 8 + fillY])
                    {
                        worldIn.setBlockState(
                            position.add(fillX, fillY, fillZ), fillY >= 4 ? Blocks.air.getDefaultState() : this.block.getDefaultState(), 2
                        );
                    }
                }
            }
        }

        for (int grassX = 0; grassX < 16; grassX++)
        {
            for (int grassZ = 0; grassZ < 16; grassZ++)
            {
                for (int grassY = 4; grassY < 8; grassY++)
                {
                    if (booleans[(grassX * 16 + grassZ) * 8 + grassY])
                    {
                        BlockPos blockPos = position.add(grassX, grassY - 1, grassZ);

                        if (worldIn.getBlockState(blockPos).getBlock() == Blocks.dirt
                                && worldIn.getLightFor(EnumSkyBlock.SKY, position.add(grassX, grassY, grassZ)) > 0)
                        {
                            BiomeGenBase biomeGen = worldIn.getBiomeGenForCoords(blockPos);

                            if (biomeGen.topBlock.getBlock() == Blocks.mycelium)
                            {
                                worldIn.setBlockState(blockPos, Blocks.mycelium.getDefaultState(), 2);
                            }
                            else
                            {
                                worldIn.setBlockState(blockPos, Blocks.grass.getDefaultState(), 2);
                            }
                        }
                    }
                }
            }
        }

        if (this.block.getMaterial() == Material.lava)
        {
            for (int rimX = 0; rimX < 16; rimX++)
            {
                for (int rimZ = 0; rimZ < 16; rimZ++)
                {
                    for (int rimY = 0; rimY < 8; rimY++)
                    {
                        boolean isLavaEdge = !booleans[(rimX * 16 + rimZ) * 8 + rimY]
                                        && (
                                            rimX < 15 && booleans[((rimX + 1) * 16 + rimZ) * 8 + rimY]
                                            || rimX > 0 && booleans[((rimX - 1) * 16 + rimZ) * 8 + rimY]
                                            || rimZ < 15 && booleans[(rimX * 16 + rimZ + 1) * 8 + rimY]
                                            || rimZ > 0 && booleans[(rimX * 16 + (rimZ - 1)) * 8 + rimY]
                                            || rimY < 7 && booleans[(rimX * 16 + rimZ) * 8 + rimY + 1]
                                            || rimY > 0 && booleans[(rimX * 16 + rimZ) * 8 + (rimY - 1)]
                                        );

                        if (isLavaEdge
                                && (rimY < 4 || rand.nextInt(2) != 0)
                                && worldIn.getBlockState(position.add(rimX, rimY, rimZ)).getBlock().getMaterial().isSolid())
                        {
                            worldIn.setBlockState(position.add(rimX, rimY, rimZ), Blocks.stone.getDefaultState(), 2);
                        }
                    }
                }
            }
        }

        if (this.block.getMaterial() == Material.water)
        {
            for (int iceX = 0; iceX < 16; iceX++)
            {
                for (int iceZ = 0; iceZ < 16; iceZ++)
                {
                    int y = 4;

                    if (worldIn.canBlockFreezeWater(position.add(iceX, y, iceZ)))
                    {
                        worldIn.setBlockState(position.add(iceX, y, iceZ), Blocks.ice.getDefaultState(), 2);
                    }
                }
            }
        }

        return true;
    }
}
