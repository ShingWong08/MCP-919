package net.minecraft.world.gen;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;

public class ChunkProviderDebug implements IChunkProvider
{
    private static final List<IBlockState> ALL_VALID_STATES = Lists.newArrayList();
    private static final int GRID_WIDTH;
    private static final int GRID_HEIGHT;
    private final World world;

    public ChunkProviderDebug(World worldIn)
    {
        this.world = worldIn;
    }

    @Override
    public Chunk provideChunk(int x, int z)
    {
        ChunkPrimer chunkPrimer = new ChunkPrimer();

        for (int index = 0; index < 16; index++)
        {
            for (int localZ = 0; localZ < 16; localZ++)
            {
                int blockX = x * 16 + index;
                int blockZ = z * 16 + localZ;
                chunkPrimer.setBlockState(index, 60, localZ, Blocks.barrier.getDefaultState());
                IBlockState blockState = getBlockStateFor(blockX, blockZ);

                if (blockState != null)
                {
                    chunkPrimer.setBlockState(index, 70, localZ, blockState);
                }
            }
        }

        Chunk chunk = new Chunk(this.world, chunkPrimer, x, z);
        chunk.generateSkylightMap();
        BiomeGenBase[] biomeGenBases = this.world.getWorldChunkManager().loadBlockGeneratorData(null, x * 16, z * 16, 16, 16);
        byte[] biomeArray = chunk.getBiomeArray();

        for (int biomeIndex = 0; biomeIndex < biomeArray.length; biomeIndex++)
        {
            biomeArray[biomeIndex] = (byte)biomeGenBases[biomeIndex].biomeID;
        }

        chunk.generateSkylightMap();
        return chunk;
    }

    public static IBlockState getBlockStateFor(int blockX, int blockZ)
    {
        IBlockState blockState = null;

        if (blockX > 0 && blockZ > 0 && blockX % 2 != 0 && blockZ % 2 != 0)
        {
            blockX /= 2;
            blockZ /= 2;

            if (blockX <= GRID_WIDTH && blockZ <= GRID_HEIGHT)
            {
                int stateIndex = MathHelper.abs_int(blockX * GRID_WIDTH + blockZ);

                if (stateIndex < ALL_VALID_STATES.size())
                {
                    blockState = ALL_VALID_STATES.get(stateIndex);
                }
            }
        }

        return blockState;
    }

    @Override
    public boolean chunkExists(int x, int z)
    {
        return true;
    }

    @Override
    public void populate(IChunkProvider chunkProvider, int x, int z)
    {
    }

    @Override
    public boolean populateChunk(IChunkProvider chunkProvider, Chunk chunkIn, int x, int z)
    {
        return false;
    }

    @Override
    public boolean saveChunks(boolean saveAllChunks, IProgressUpdate progressCallback)
    {
        return true;
    }

    @Override
    public void saveExtraData()
    {
    }

    @Override
    public boolean unloadQueuedChunks()
    {
        return false;
    }

    @Override
    public boolean canSave()
    {
        return true;
    }

    @Override
    public String makeString()
    {
        return "DebugLevelSource";
    }

    @Override
    public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos)
    {
        BiomeGenBase biomeGen = this.world.getBiomeGenForCoords(pos);
        return biomeGen.getSpawnableList(creatureType);
    }

    @Override
    public BlockPos getStrongholdGen(World worldIn, String structureName, BlockPos position)
    {
        return null;
    }

    @Override
    public int getLoadedChunkCount()
    {
        return 0;
    }

    @Override
    public void recreateStructures(Chunk chunkIn, int x, int z)
    {
    }

    @Override
    public Chunk provideChunk(BlockPos blockPosIn)
    {
        return this.provideChunk(blockPosIn.getX() >> 4, blockPosIn.getZ() >> 4);
    }

    static
    {
        for (Block block : Block.blockRegistry)
        {
            ALL_VALID_STATES.addAll(block.getBlockState().getValidStates());
        }

        GRID_WIDTH = MathHelper.ceiling_float_int(MathHelper.sqrt_float(ALL_VALID_STATES.size()));
        GRID_HEIGHT = MathHelper.ceiling_float_int((float)ALL_VALID_STATES.size() / GRID_WIDTH);
    }
}
