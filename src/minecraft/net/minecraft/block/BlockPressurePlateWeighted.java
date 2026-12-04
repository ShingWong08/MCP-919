package net.minecraft.block;

import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class BlockPressurePlateWeighted extends BlockBasePressurePlate
{
    public static final PropertyInteger POWER = PropertyInteger.create("power", 0, 15);
    private final int maxWeight;

    protected BlockPressurePlateWeighted(Material materialIn, int maxWeight)
    {
        this(materialIn, maxWeight, materialIn.getMaterialMapColor());
    }

    protected BlockPressurePlateWeighted(Material materialIn, int maxWeight, MapColor color)
    {
        super(materialIn, color);
        this.setDefaultState(this.blockState.getBaseState().withProperty(POWER, 0));
        this.maxWeight = maxWeight;
    }

    @Override
    protected int computeRedstoneStrength(World worldIn, BlockPos pos)
    {
        int entityCount = Math.min(worldIn.getEntitiesWithinAABB(Entity.class, this.getSensitiveAABB(pos)).size(), this.maxWeight);

        if (entityCount > 0)
        {
            float weightRatio = (float)Math.min(this.maxWeight, entityCount) / this.maxWeight;
            return MathHelper.ceiling_float_int(weightRatio * 15.0F);
        }
        else
        {
            return 0;
        }
    }

    @Override
    protected int getRedstoneStrength(IBlockState state)
    {
        return state.getValue(POWER);
    }

    @Override
    protected IBlockState setRedstoneStrength(IBlockState state, int strength)
    {
        return state.withProperty(POWER, strength);
    }

    @Override
    public int tickRate(World worldIn)
    {
        return 10;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(POWER, meta);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return state.getValue(POWER);
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, POWER);
    }
}
