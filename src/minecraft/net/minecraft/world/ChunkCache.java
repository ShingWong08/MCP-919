package net.minecraft.world;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

public class ChunkCache implements IBlockAccess
{
    protected int chunkX;
    protected int chunkZ;
    protected Chunk[][] chunkArray;
    protected boolean hasExtendedLevels;
    protected World worldObj;

    public ChunkCache(World worldIn, BlockPos posFromIn, BlockPos posToIn, int subIn)
    {
        this.worldObj = worldIn;
        this.chunkX = posFromIn.getX() - subIn >> 4;
        this.chunkZ = posFromIn.getZ() - subIn >> 4;
        int maxChunkX = posToIn.getX() + subIn >> 4;
        int maxChunkZ = posToIn.getZ() + subIn >> 4;
        this.chunkArray = new Chunk[maxChunkX - this.chunkX + 1][maxChunkZ - this.chunkZ + 1];
        this.hasExtendedLevels = true;

        for (int index = this.chunkX; index <= maxChunkX; index++)
        {
            for (int currentChunkZ = this.chunkZ; currentChunkZ <= maxChunkZ; currentChunkZ++)
            {
                this.chunkArray[index - this.chunkX][currentChunkZ - this.chunkZ] = worldIn.getChunkFromChunkCoords(index, currentChunkZ);
            }
        }

        for (int innerChunkX = posFromIn.getX() >> 4; innerChunkX <= posToIn.getX() >> 4; innerChunkX++)
        {
            for (int innerChunkZ = posFromIn.getZ() >> 4; innerChunkZ <= posToIn.getZ() >> 4; innerChunkZ++)
            {
                Chunk chunk = this.chunkArray[innerChunkX - this.chunkX][innerChunkZ - this.chunkZ];

                if (chunk != null && !chunk.getAreLevelsEmpty(posFromIn.getY(), posToIn.getY()))
                {
                    this.hasExtendedLevels = false;
                }
            }
        }
    }

    @Override
    public boolean extendedLevelsInChunkCache()
    {
        return this.hasExtendedLevels;
    }

    @Override
    public TileEntity getTileEntity(BlockPos pos)
    {
        int relativeChunkX = (pos.getX() >> 4) - this.chunkX;
        int relativeChunkZ = (pos.getZ() >> 4) - this.chunkZ;
        return this.chunkArray[relativeChunkX][relativeChunkZ].getTileEntity(pos, Chunk.EnumCreateEntityType.IMMEDIATE);
    }

    @Override
    public int getCombinedLight(BlockPos pos, int lightValue)
    {
        int light = this.getLightForExt(EnumSkyBlock.SKY, pos);
        int blockLight = this.getLightForExt(EnumSkyBlock.BLOCK, pos);

        if (blockLight < lightValue)
        {
            blockLight = lightValue;
        }

        return light << 20 | blockLight << 4;
    }

    @Override
    public IBlockState getBlockState(BlockPos pos)
    {
        if (pos.getY() >= 0 && pos.getY() < 256)
        {
            int relativeChunkX = (pos.getX() >> 4) - this.chunkX;
            int relativeChunkZ = (pos.getZ() >> 4) - this.chunkZ;

            if (relativeChunkX >= 0 && relativeChunkX < this.chunkArray.length && relativeChunkZ >= 0 && relativeChunkZ < this.chunkArray[relativeChunkX].length)
            {
                Chunk chunk = this.chunkArray[relativeChunkX][relativeChunkZ];

                if (chunk != null)
                {
                    return chunk.getBlockState(pos);
                }
            }
        }

        return Blocks.air.getDefaultState();
    }

    @Override
    public BiomeGenBase getBiomeGenForCoords(BlockPos pos)
    {
        return this.worldObj.getBiomeGenForCoords(pos);
    }

    private int getLightForExt(EnumSkyBlock skyBlock, BlockPos pos)
    {
        if (skyBlock == EnumSkyBlock.SKY && this.worldObj.provider.getHasNoSky())
        {
            return 0;
        }

        if (pos.getY() >= 0 && pos.getY() < 256)
        {
            if (this.getBlockState(pos).getBlock().getUseNeighborBrightness())
            {
                int maxNeighborLight = 0;

                for (EnumFacing facing : EnumFacing.values())
                {
                    int light = this.getLightFor(skyBlock, pos.offset(facing));

                    if (light > maxNeighborLight)
                    {
                        maxNeighborLight = light;
                    }

                    if (maxNeighborLight >= 15)
                    {
                        return maxNeighborLight;
                    }
                }

                return maxNeighborLight;
            }
            else
            {
                int relativeChunkX = (pos.getX() >> 4) - this.chunkX;
                int relativeChunkZ = (pos.getZ() >> 4) - this.chunkZ;
                return this.chunkArray[relativeChunkX][relativeChunkZ].getLightFor(skyBlock, pos);
            }
        }
        else
        {
            return skyBlock.defaultLightValue;
        }
    }

    @Override
    public boolean isAirBlock(BlockPos pos)
    {
        return this.getBlockState(pos).getBlock().getMaterial() == Material.air;
    }

    public int getLightFor(EnumSkyBlock skyBlock, BlockPos pos)
    {
        if (pos.getY() >= 0 && pos.getY() < 256)
        {
            int relativeChunkX = (pos.getX() >> 4) - this.chunkX;
            int relativeChunkZ = (pos.getZ() >> 4) - this.chunkZ;
            return this.chunkArray[relativeChunkX][relativeChunkZ].getLightFor(skyBlock, pos);
        }
        else
        {
            return skyBlock.defaultLightValue;
        }
    }

    @Override
    public int getStrongPower(BlockPos pos, EnumFacing direction)
    {
        IBlockState blockState = this.getBlockState(pos);
        return blockState.getBlock().getStrongPower(this, pos, blockState, direction);
    }

    @Override
    public WorldType getWorldType()
    {
        return this.worldObj.getWorldType();
    }
}
