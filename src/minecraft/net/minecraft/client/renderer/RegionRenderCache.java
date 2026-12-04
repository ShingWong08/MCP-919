package net.minecraft.client.renderer;

import java.util.Arrays;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3i;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public class RegionRenderCache extends ChunkCache
{
    private static final IBlockState DEFAULT_STATE = Blocks.air.getDefaultState();
    private final BlockPos position;
    private int[] combinedLights;
    private IBlockState[] blockStates;

    public RegionRenderCache(World worldIn, BlockPos posFromIn, BlockPos posToIn, int subIn)
    {
        super(worldIn, posFromIn, posToIn, subIn);
        this.position = posFromIn.subtract(new Vec3i(subIn, subIn, subIn));
        int cacheSize = 8000;
        this.combinedLights = new int[8000];
        Arrays.fill(this.combinedLights, -1);
        this.blockStates = new IBlockState[8000];
    }

    @Override
    public TileEntity getTileEntity(BlockPos pos)
    {
        int chunkIndexX = (pos.getX() >> 4) - this.chunkX;
        int chunkIndexZ = (pos.getZ() >> 4) - this.chunkZ;
        return this.chunkArray[chunkIndexX][chunkIndexZ].getTileEntity(pos, Chunk.EnumCreateEntityType.QUEUED);
    }

    @Override
    public int getCombinedLight(BlockPos pos, int lightValue)
    {
        int positionIndex = this.getPositionIndex(pos);
        int combinedLight = this.combinedLights[positionIndex];

        if (combinedLight == -1)
        {
            combinedLight = super.getCombinedLight(pos, lightValue);
            this.combinedLights[positionIndex] = combinedLight;
        }

        return combinedLight;
    }

    @Override
    public IBlockState getBlockState(BlockPos pos)
    {
        int positionIndex = this.getPositionIndex(pos);
        IBlockState blockState = this.blockStates[positionIndex];

        if (blockState == null)
        {
            blockState = this.getBlockStateRaw(pos);
            this.blockStates[positionIndex] = blockState;
        }

        return blockState;
    }

    private IBlockState getBlockStateRaw(BlockPos pos)
    {
        if (pos.getY() >= 0 && pos.getY() < 256)
        {
            int chunkIndexX = (pos.getX() >> 4) - this.chunkX;
            int chunkIndexZ = (pos.getZ() >> 4) - this.chunkZ;
            return this.chunkArray[chunkIndexX][chunkIndexZ].getBlockState(pos);
        }
        else
        {
            return DEFAULT_STATE;
        }
    }

    private int getPositionIndex(BlockPos blockPos)
    {
        int relativeX = blockPos.getX() - this.position.getX();
        int relativeY = blockPos.getY() - this.position.getY();
        int relativeZ = blockPos.getZ() - this.position.getZ();
        return relativeX * 400 + relativeZ * 20 + relativeY;
    }
}
