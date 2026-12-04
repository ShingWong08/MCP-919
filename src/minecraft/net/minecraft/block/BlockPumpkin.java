package net.minecraft.block;

import com.google.common.base.Predicate;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.BlockWorldState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.block.state.pattern.BlockStateHelper;
import net.minecraft.block.state.pattern.FactoryBlockPattern;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

public class BlockPumpkin extends BlockDirectional
{
    private BlockPattern snowmanBasePattern;
    private BlockPattern snowmanPattern;
    private BlockPattern golemBasePattern;
    private BlockPattern golemPattern;
    private static final Predicate<IBlockState> IS_PUMPKIN = new Predicate<IBlockState>()
    {
        public boolean apply(IBlockState p_apply_1_)
        {
            return p_apply_1_ != null && (p_apply_1_.getBlock() == Blocks.pumpkin || p_apply_1_.getBlock() == Blocks.lit_pumpkin);
        }
    };

    protected BlockPumpkin()
    {
        super(Material.gourd, MapColor.adobeColor);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        this.setTickRandomly(true);
        this.setCreativeTab(CreativeTabs.tabBlock);
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        super.onBlockAdded(worldIn, pos, state);
        this.trySpawnGolem(worldIn, pos);
    }

    public boolean canDispenserPlace(World worldIn, BlockPos pos)
    {
        return this.getSnowmanBasePattern().match(worldIn, pos) != null || this.getGolemBasePattern().match(worldIn, pos) != null;
    }

    private void trySpawnGolem(World worldIn, BlockPos pos)
    {
        BlockPattern.PatternHelper blockpattern$patternhelper;

        if ((blockpattern$patternhelper = this.getSnowmanPattern().match(worldIn, pos)) != null)
        {
            for (int index = 0; index < this.getSnowmanPattern().getThumbLength(); index++)
            {
                BlockWorldState blockWorldState = blockpattern$patternhelper.translateOffset(0, index, 0);
                worldIn.setBlockState(blockWorldState.getPos(), Blocks.air.getDefaultState(), 2);
            }

            EntitySnowman entitySnowman = new EntitySnowman(worldIn);
            BlockPos snowmanPos = blockpattern$patternhelper.translateOffset(0, 2, 0).getPos();
            entitySnowman.setLocationAndAngles(snowmanPos.getX() + 0.5, snowmanPos.getY() + 0.05, snowmanPos.getZ() + 0.5, 0.0F, 0.0F);
            worldIn.spawnEntityInWorld(entitySnowman);

            for (int snowParticleIndex = 0; snowParticleIndex < 120; snowParticleIndex++)
            {
                worldIn.spawnParticle(
                    EnumParticleTypes.SNOW_SHOVEL,
                    snowmanPos.getX() + worldIn.rand.nextDouble(),
                    snowmanPos.getY() + worldIn.rand.nextDouble() * 2.5,
                    snowmanPos.getZ() + worldIn.rand.nextDouble(),
                    0.0,
                    0.0,
                    0.0
                );
            }

            for (int snowmanNotifyRow = 0; snowmanNotifyRow < this.getSnowmanPattern().getThumbLength(); snowmanNotifyRow++)
            {
                BlockWorldState notifiedSnowmanBlock = blockpattern$patternhelper.translateOffset(0, snowmanNotifyRow, 0);
                worldIn.notifyNeighborsRespectDebug(notifiedSnowmanBlock.getPos(), Blocks.air);
            }
        }
        else if ((blockpattern$patternhelper = this.getGolemPattern().match(worldIn, pos)) != null)
        {
            for (int golemClearColumn = 0; golemClearColumn < this.getGolemPattern().getPalmLength(); golemClearColumn++)
            {
                for (int golemClearRow = 0; golemClearRow < this.getGolemPattern().getThumbLength(); golemClearRow++)
                {
                    worldIn.setBlockState(blockpattern$patternhelper.translateOffset(golemClearColumn, golemClearRow, 0).getPos(), Blocks.air.getDefaultState(), 2);
                }
            }

            BlockPos golemPos = blockpattern$patternhelper.translateOffset(1, 2, 0).getPos();
            EntityIronGolem entityIronGolem = new EntityIronGolem(worldIn);
            entityIronGolem.setPlayerCreated(true);
            entityIronGolem.setLocationAndAngles(golemPos.getX() + 0.5, golemPos.getY() + 0.05, golemPos.getZ() + 0.5, 0.0F, 0.0F);
            worldIn.spawnEntityInWorld(entityIronGolem);

            for (int golemParticleIndex = 0; golemParticleIndex < 120; golemParticleIndex++)
            {
                worldIn.spawnParticle(
                    EnumParticleTypes.SNOWBALL,
                    golemPos.getX() + worldIn.rand.nextDouble(),
                    golemPos.getY() + worldIn.rand.nextDouble() * 3.9,
                    golemPos.getZ() + worldIn.rand.nextDouble(),
                    0.0,
                    0.0,
                    0.0
                );
            }

            for (int golemNotifyColumn = 0; golemNotifyColumn < this.getGolemPattern().getPalmLength(); golemNotifyColumn++)
            {
                for (int golemNotifyRow = 0; golemNotifyRow < this.getGolemPattern().getThumbLength(); golemNotifyRow++)
                {
                    BlockWorldState notifiedGolemBlock = blockpattern$patternhelper.translateOffset(golemNotifyColumn, golemNotifyRow, 0);
                    worldIn.notifyNeighborsRespectDebug(notifiedGolemBlock.getPos(), Blocks.air);
                }
            }
        }
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        return worldIn.getBlockState(pos).getBlock().blockMaterial.isReplaceable()
               && World.doesBlockHaveSolidTopSurface(worldIn, pos.down());
    }

    @Override
    public IBlockState onBlockPlaced(
        World worldIn,
        BlockPos pos,
        EnumFacing facing,
        float hitX,
        float hitY,
        float hitZ,
        int meta,
        EntityLivingBase placer
    )
    {
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(FACING, EnumFacing.getHorizontal(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, FACING);
    }

    protected BlockPattern getSnowmanBasePattern()
    {
        if (this.snowmanBasePattern == null)
        {
            this.snowmanBasePattern = FactoryBlockPattern.start()
                                  .aisle(" ", "#", "#")
                                  .where('#', BlockWorldState.hasState(BlockStateHelper.forBlock(Blocks.snow)))
                                  .build();
        }

        return this.snowmanBasePattern;
    }

    protected BlockPattern getSnowmanPattern()
    {
        if (this.snowmanPattern == null)
        {
            this.snowmanPattern = FactoryBlockPattern.start()
                                  .aisle("^", "#", "#")
                                  .where('^', BlockWorldState.hasState(IS_PUMPKIN))
                                  .where('#', BlockWorldState.hasState(BlockStateHelper.forBlock(Blocks.snow)))
                                  .build();
        }

        return this.snowmanPattern;
    }

    protected BlockPattern getGolemBasePattern()
    {
        if (this.golemBasePattern == null)
        {
            this.golemBasePattern = FactoryBlockPattern.start()
                                  .aisle("~ ~", "###", "~#~")
                                  .where('#', BlockWorldState.hasState(BlockStateHelper.forBlock(Blocks.iron_block)))
                                  .where('~', BlockWorldState.hasState(BlockStateHelper.forBlock(Blocks.air)))
                                  .build();
        }

        return this.golemBasePattern;
    }

    protected BlockPattern getGolemPattern()
    {
        if (this.golemPattern == null)
        {
            this.golemPattern = FactoryBlockPattern.start()
                                  .aisle("~^~", "###", "~#~")
                                  .where('^', BlockWorldState.hasState(IS_PUMPKIN))
                                  .where('#', BlockWorldState.hasState(BlockStateHelper.forBlock(Blocks.iron_block)))
                                  .where('~', BlockWorldState.hasState(BlockStateHelper.forBlock(Blocks.air)))
                                  .build();
        }

        return this.golemPattern;
    }
}
