package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockDragonEgg extends Block
{
    public BlockDragonEgg()
    {
        super(Material.dragonEgg, MapColor.blackColor);
        this.setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 1.0F, 0.9375F);
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        worldIn.scheduleUpdate(pos, this, this.tickRate(worldIn));
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        worldIn.scheduleUpdate(pos, this, this.tickRate(worldIn));
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        this.checkFall(worldIn, pos);
    }

    private void checkFall(World worldIn, BlockPos pos)
    {
        if (BlockFalling.canFallInto(worldIn, pos.down()) && pos.getY() >= 0)
        {
            int x = 32;

            if (!BlockFalling.fallInstantly && worldIn.isAreaLoaded(pos.add(-x, -x, -x), pos.add(x, x, x)))
            {
                worldIn.spawnEntityInWorld(
                    new EntityFallingBlock(
                        worldIn, pos.getX() + 0.5F, pos.getY(), pos.getZ() + 0.5F, this.getDefaultState()
                    )
                );
            }
            else
            {
                worldIn.setBlockToAir(pos);
                BlockPos blockPos = pos;

                while (BlockFalling.canFallInto(worldIn, blockPos) && blockPos.getY() > 0)
                {
                    blockPos = blockPos.down();
                }

                if (blockPos.getY() > 0)
                {
                    worldIn.setBlockState(blockPos, this.getDefaultState(), 2);
                }
            }
        }
    }

    @Override
    public boolean onBlockActivated(
        World worldIn,
        BlockPos pos,
        IBlockState state,
        EntityPlayer playerIn,
        EnumFacing side,
        float hitX,
        float hitY,
        float hitZ
    )
    {
        this.teleport(worldIn, pos);
        return true;
    }

    @Override
    public void onBlockClicked(World worldIn, BlockPos pos, EntityPlayer playerIn)
    {
        this.teleport(worldIn, pos);
    }

    private void teleport(World worldIn, BlockPos pos)
    {
        IBlockState blockState = worldIn.getBlockState(pos);

        if (blockState.getBlock() == this)
        {
            for (int index = 0; index < 1000; index++)
            {
                BlockPos blockPos = pos.add(
                                        worldIn.rand.nextInt(16) - worldIn.rand.nextInt(16),
                                        worldIn.rand.nextInt(8) - worldIn.rand.nextInt(8),
                                        worldIn.rand.nextInt(16) - worldIn.rand.nextInt(16)
                                    );

                if (worldIn.getBlockState(blockPos).getBlock().blockMaterial == Material.air)
                {
                    if (worldIn.isRemote)
                    {
                        for (int particleIndex = 0; particleIndex < 128; particleIndex++)
                        {
                            double pathProgress = worldIn.rand.nextDouble();
                            float xOffset = (worldIn.rand.nextFloat() - 0.5F) * 0.2F;
                            float yOffset = (worldIn.rand.nextFloat() - 0.5F) * 0.2F;
                            float zOffset = (worldIn.rand.nextFloat() - 0.5F) * 0.2F;
                            double xCoord = blockPos.getX()
                                        + (pos.getX() - blockPos.getX()) * pathProgress
                                        + (worldIn.rand.nextDouble() - 0.5) * 1.0
                                        + 0.5;
                            double yCoord = blockPos.getY()
                                        + (pos.getY() - blockPos.getY()) * pathProgress
                                        + worldIn.rand.nextDouble() * 1.0
                                        - 0.5;
                            double zCoord = blockPos.getZ()
                                        + (pos.getZ() - blockPos.getZ()) * pathProgress
                                        + (worldIn.rand.nextDouble() - 0.5) * 1.0
                                        + 0.5;
                            worldIn.spawnParticle(EnumParticleTypes.PORTAL, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset);
                        }
                    }
                    else
                    {
                        worldIn.setBlockState(blockPos, blockState, 2);
                        worldIn.setBlockToAir(pos);
                    }

                    return;
                }
            }
        }
    }

    @Override
    public int tickRate(World worldIn)
    {
        return 5;
    }

    @Override
    public boolean isOpaqueCube()
    {
        return false;
    }

    @Override
    public boolean isFullCube()
    {
        return false;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess worldIn, BlockPos pos, EnumFacing side)
    {
        return true;
    }

    @Override
    public Item getItem(World worldIn, BlockPos pos)
    {
        return null;
    }
}
