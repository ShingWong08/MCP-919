package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.ColorizerFoliage;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeColorHelper;

public abstract class BlockLeaves extends BlockLeavesBase
{
    public static final PropertyBool DECAYABLE = PropertyBool.create("decayable");
    public static final PropertyBool CHECK_DECAY = PropertyBool.create("check_decay");
    int[] surroundings;
    protected int iconIndex;
    protected boolean isTransparent;

    public BlockLeaves()
    {
        super(Material.leaves, false);
        this.setTickRandomly(true);
        this.setCreativeTab(CreativeTabs.tabDecorations);
        this.setHardness(0.2F);
        this.setLightOpacity(1);
        this.setStepSound(soundTypeGrass);
    }

    @Override
    public int getBlockColor()
    {
        return ColorizerFoliage.getFoliageColor(0.5, 1.0);
    }

    @Override
    public int getRenderColor(IBlockState state)
    {
        return ColorizerFoliage.getFoliageColorBasic();
    }

    @Override
    public int colorMultiplier(IBlockAccess worldIn, BlockPos pos, int renderPass)
    {
        return BiomeColorHelper.getFoliageColorAtPos(worldIn, pos);
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state)
    {
        int radius = 1;
        int loadRadius = radius + 1;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        if (worldIn.isAreaLoaded(new BlockPos(x - loadRadius, y - loadRadius, z - loadRadius), new BlockPos(x + loadRadius, y + loadRadius, z + loadRadius)))
        {
            for (int index = -radius; index <= radius; index++)
            {
                for (int offsetY = -radius; offsetY <= radius; offsetY++)
                {
                    for (int offsetZ = -radius; offsetZ <= radius; offsetZ++)
                    {
                        BlockPos blockPos = pos.add(index, offsetY, offsetZ);
                        IBlockState blockState = worldIn.getBlockState(blockPos);

                        if (blockState.getBlock().getMaterial() == Material.leaves && !blockState.getValue(CHECK_DECAY))
                        {
                            worldIn.setBlockState(blockPos, blockState.withProperty(CHECK_DECAY, true), 4);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (!worldIn.isRemote)
        {
            if (state.getValue(CHECK_DECAY) && state.getValue(DECAYABLE))
            {
                int decayRadius = 4;
                int loadRadius = decayRadius + 1;
                int x = pos.getX();
                int y = pos.getY();
                int z = pos.getZ();
                int gridSize = 32;
                int gridLayerSize = gridSize * gridSize;
                int gridCenter = gridSize / 2;

                if (this.surroundings == null)
                {
                    this.surroundings = new int[gridSize * gridSize * gridSize];
                }

                if (worldIn.isAreaLoaded(new BlockPos(x - loadRadius, y - loadRadius, z - loadRadius), new BlockPos(x + loadRadius, y + loadRadius, z + loadRadius)))
                {
                    BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

                    for (int index = -decayRadius; index <= decayRadius; index++)
                    {
                        for (int offsetY = -decayRadius; offsetY <= decayRadius; offsetY++)
                        {
                            for (int offsetZ = -decayRadius; offsetZ <= decayRadius; offsetZ++)
                            {
                                Block block = worldIn.getBlockState(blockpos$mutableblockpos.set(x + index, y + offsetY, z + offsetZ)).getBlock();

                                if (block != Blocks.log && block != Blocks.log2)
                                {
                                    if (block.getMaterial() == Material.leaves)
                                    {
                                        this.surroundings[(index + gridCenter) * gridLayerSize + (offsetY + gridCenter) * gridSize + offsetZ + gridCenter] = -2;
                                    }
                                    else
                                    {
                                        this.surroundings[(index + gridCenter) * gridLayerSize + (offsetY + gridCenter) * gridSize + offsetZ + gridCenter] = -1;
                                    }
                                }
                                else
                                {
                                    this.surroundings[(index + gridCenter) * gridLayerSize + (offsetY + gridCenter) * gridSize + offsetZ + gridCenter] = 0;
                                }
                            }
                        }
                    }

                    for (int logDistance = 1; logDistance <= 4; logDistance++)
                    {
                        for (int scanOffsetX = -decayRadius; scanOffsetX <= decayRadius; scanOffsetX++)
                        {
                            for (int scanOffsetY = -decayRadius; scanOffsetY <= decayRadius; scanOffsetY++)
                            {
                                for (int scanOffsetZ = -decayRadius; scanOffsetZ <= decayRadius; scanOffsetZ++)
                                {
                                    if (this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + scanOffsetZ + gridCenter] == logDistance - 1)
                                    {
                                        if (this.surroundings[(scanOffsetX + gridCenter - 1) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + scanOffsetZ + gridCenter] == -2)
                                        {
                                            this.surroundings[(scanOffsetX + gridCenter - 1) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + scanOffsetZ + gridCenter] = logDistance;
                                        }

                                        if (this.surroundings[(scanOffsetX + gridCenter + 1) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + scanOffsetZ + gridCenter] == -2)
                                        {
                                            this.surroundings[(scanOffsetX + gridCenter + 1) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + scanOffsetZ + gridCenter] = logDistance;
                                        }

                                        if (this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter - 1) * gridSize + scanOffsetZ + gridCenter] == -2)
                                        {
                                            this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter - 1) * gridSize + scanOffsetZ + gridCenter] = logDistance;
                                        }

                                        if (this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter + 1) * gridSize + scanOffsetZ + gridCenter] == -2)
                                        {
                                            this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter + 1) * gridSize + scanOffsetZ + gridCenter] = logDistance;
                                        }

                                        if (this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + (scanOffsetZ + gridCenter - 1)] == -2)
                                        {
                                            this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + (scanOffsetZ + gridCenter - 1)] = logDistance;
                                        }

                                        if (this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + scanOffsetZ + gridCenter + 1] == -2)
                                        {
                                            this.surroundings[(scanOffsetX + gridCenter) * gridLayerSize + (scanOffsetY + gridCenter) * gridSize + scanOffsetZ + gridCenter + 1] = logDistance;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                int centerDistance = this.surroundings[gridCenter * gridLayerSize + gridCenter * gridSize + gridCenter];

                if (centerDistance >= 0)
                {
                    worldIn.setBlockState(pos, state.withProperty(CHECK_DECAY, false), 4);
                }
                else
                {
                    this.destroy(worldIn, pos);
                }
            }
        }
    }

    @Override
    public void randomDisplayTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (worldIn.isRainingAt(pos.up())
                && !World.doesBlockHaveSolidTopSurface(worldIn, pos.down())
                && rand.nextInt(15) == 1)
        {
            double xCoord = pos.getX() + rand.nextFloat();
            double yCoord = pos.getY() - 0.05;
            double zCoord = pos.getZ() + rand.nextFloat();
            worldIn.spawnParticle(EnumParticleTypes.DRIP_WATER, xCoord, yCoord, zCoord, 0.0, 0.0, 0.0);
        }
    }

    private void destroy(World worldIn, BlockPos pos)
    {
        this.dropBlockAsItem(worldIn, pos, worldIn.getBlockState(pos), 0);
        worldIn.setBlockToAir(pos);
    }

    @Override
    public int quantityDropped(Random random)
    {
        return random.nextInt(20) == 0 ? 1 : 0;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune)
    {
        return Item.getItemFromBlock(Blocks.sapling);
    }

    @Override
    public void dropBlockAsItemWithChance(World worldIn, BlockPos pos, IBlockState state, float chance, int fortune)
    {
        if (!worldIn.isRemote)
        {
            int saplingDropChance = this.getSaplingDropChance(state);

            if (fortune > 0)
            {
                saplingDropChance -= 2 << fortune;

                if (saplingDropChance < 10)
                {
                    saplingDropChance = 10;
                }
            }

            if (worldIn.rand.nextInt(saplingDropChance) == 0)
            {
                Item itemDropped = this.getItemDropped(state, worldIn.rand, fortune);
                spawnAsEntity(worldIn, pos, new ItemStack(itemDropped, 1, this.damageDropped(state)));
            }

            saplingDropChance = 200;

            if (fortune > 0)
            {
                saplingDropChance -= 10 << fortune;

                if (saplingDropChance < 40)
                {
                    saplingDropChance = 40;
                }
            }

            this.dropApple(worldIn, pos, state, saplingDropChance);
        }
    }

    protected void dropApple(World worldIn, BlockPos pos, IBlockState state, int chance)
    {
    }

    protected int getSaplingDropChance(IBlockState state)
    {
        return 20;
    }

    @Override
    public boolean isOpaqueCube()
    {
        return !this.fancyGraphics;
    }

    public void setGraphicsLevel(boolean fancy)
    {
        this.isTransparent = fancy;
        this.fancyGraphics = fancy;
        this.iconIndex = fancy ? 0 : 1;
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return this.isTransparent ? EnumWorldBlockLayer.CUTOUT_MIPPED : EnumWorldBlockLayer.SOLID;
    }

    @Override
    public boolean isVisuallyOpaque()
    {
        return false;
    }

    public abstract BlockPlanks.EnumType getWoodType(int meta);
}
