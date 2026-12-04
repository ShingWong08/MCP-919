package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeColorHelper;

public abstract class BlockLiquid extends Block
{
    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 15);

    protected BlockLiquid(Material materialIn)
    {
        super(materialIn);
        this.setDefaultState(this.blockState.getBaseState().withProperty(LEVEL, 0));
        this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        this.setTickRandomly(true);
    }

    @Override
    public boolean isPassable(IBlockAccess worldIn, BlockPos pos)
    {
        return this.blockMaterial != Material.lava;
    }

    @Override
    public int colorMultiplier(IBlockAccess worldIn, BlockPos pos, int renderPass)
    {
        return this.blockMaterial == Material.water ? BiomeColorHelper.getWaterColorAtPos(worldIn, pos) : 16777215;
    }

    public static float getLiquidHeightPercent(int meta)
    {
        if (meta >= 8)
        {
            meta = 0;
        }

        return (meta + 1) / 9.0F;
    }

    protected int getLevel(IBlockAccess worldIn, BlockPos pos)
    {
        return worldIn.getBlockState(pos).getBlock().getMaterial() == this.blockMaterial
               ? worldIn.getBlockState(pos).getValue(LEVEL)
               : -1;
    }

    protected int getEffectiveFlowDecay(IBlockAccess worldIn, BlockPos pos)
    {
        int level = this.getLevel(worldIn, pos);
        return level >= 8 ? 0 : level;
    }

    @Override
    public boolean isFullCube()
    {
        return false;
    }

    @Override
    public boolean isOpaqueCube()
    {
        return false;
    }

    @Override
    public boolean canCollideCheck(IBlockState state, boolean hitIfLiquid)
    {
        return hitIfLiquid && state.getValue(LEVEL) == 0;
    }

    @Override
    public boolean isBlockSolid(IBlockAccess worldIn, BlockPos pos, EnumFacing side)
    {
        Material material = worldIn.getBlockState(pos).getBlock().getMaterial();

        if (material == this.blockMaterial)
        {
            return false;
        }
        else if (side == EnumFacing.UP)
        {
            return true;
        }
        else
        {
            return material == Material.ice ? false : super.isBlockSolid(worldIn, pos, side);
        }
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess worldIn, BlockPos pos, EnumFacing side)
    {
        if (worldIn.getBlockState(pos).getBlock().getMaterial() == this.blockMaterial)
        {
            return false;
        }
        else
        {
            return side == EnumFacing.UP ? true : super.shouldSideBeRendered(worldIn, pos, side);
        }
    }

    public boolean shouldRenderSides(IBlockAccess blockAccess, BlockPos pos)
    {
        for (int index = -1; index <= 1; index++)
        {
            for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
            {
                IBlockState blockState = blockAccess.getBlockState(pos.add(index, 0, offsetZ));
                Block block = blockState.getBlock();
                Material material = block.getMaterial();

                if (material != this.blockMaterial && !block.isFullBlock())
                {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state)
    {
        return null;
    }

    @Override
    public int getRenderType()
    {
        return 1;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune)
    {
        return null;
    }

    @Override
    public int quantityDropped(Random random)
    {
        return 0;
    }

    protected Vec3 getFlowVector(IBlockAccess worldIn, BlockPos pos)
    {
        Vec3 vec3 = new Vec3(0.0, 0.0, 0.0);
        int effectiveFlowDecay = this.getEffectiveFlowDecay(worldIn, pos);

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
        {
            BlockPos blockPos = pos.offset(facing);
            int neighborFlowDecay = this.getEffectiveFlowDecay(worldIn, blockPos);

            if (neighborFlowDecay < 0)
            {
                if (!worldIn.getBlockState(blockPos).getBlock().getMaterial().blocksMovement())
                {
                    neighborFlowDecay = this.getEffectiveFlowDecay(worldIn, blockPos.down());

                    if (neighborFlowDecay >= 0)
                    {
                        int dropFlowStrength = neighborFlowDecay - (effectiveFlowDecay - 8);
                        vec3 = vec3.addVector(
                                   (blockPos.getX() - pos.getX()) * dropFlowStrength,
                                   (blockPos.getY() - pos.getY()) * dropFlowStrength,
                                   (blockPos.getZ() - pos.getZ()) * dropFlowStrength
                               );
                    }
                }
            }
            else if (neighborFlowDecay >= 0)
            {
                int flowStrength = neighborFlowDecay - effectiveFlowDecay;
                vec3 = vec3.addVector(
                           (blockPos.getX() - pos.getX()) * flowStrength,
                           (blockPos.getY() - pos.getY()) * flowStrength,
                           (blockPos.getZ() - pos.getZ()) * flowStrength
                       );
            }
        }

        if (worldIn.getBlockState(pos).getValue(LEVEL) >= 8)
        {
            for (EnumFacing sideFacing : EnumFacing.Plane.HORIZONTAL)
            {
                BlockPos sidePos = pos.offset(sideFacing);

                if (this.isBlockSolid(worldIn, sidePos, sideFacing) || this.isBlockSolid(worldIn, sidePos.up(), sideFacing))
                {
                    vec3 = vec3.normalize().addVector(0.0, -6.0, 0.0);
                    break;
                }
            }
        }

        return vec3.normalize();
    }

    @Override
    public Vec3 modifyAcceleration(World worldIn, BlockPos pos, Entity entityIn, Vec3 motion)
    {
        return motion.add(this.getFlowVector(worldIn, pos));
    }

    @Override
    public int tickRate(World worldIn)
    {
        if (this.blockMaterial == Material.water)
        {
            return 5;
        }
        else if (this.blockMaterial == Material.lava)
        {
            return worldIn.provider.getHasNoSky() ? 10 : 30;
        }
        else
        {
            return 0;
        }
    }

    @Override
    public int getMixedBrightnessForBlock(IBlockAccess worldIn, BlockPos pos)
    {
        int combinedLight = worldIn.getCombinedLight(pos, 0);
        int combinedLightAbove = worldIn.getCombinedLight(pos.up(), 0);
        int blockLight = combinedLight & 0xFF;
        int blockLightAbove = combinedLightAbove & 0xFF;
        int skyLight = combinedLight >> 16 & 0xFF;
        int skyLightAbove = combinedLightAbove >> 16 & 0xFF;
        return (blockLight > blockLightAbove ? blockLight : blockLightAbove) | (skyLight > skyLightAbove ? skyLight : skyLightAbove) << 16;
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return this.blockMaterial == Material.water ? EnumWorldBlockLayer.TRANSLUCENT : EnumWorldBlockLayer.SOLID;
    }

    @Override
    public void randomDisplayTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        double x = pos.getX();
        double y = pos.getY();
        double z = pos.getZ();

        if (this.blockMaterial == Material.water)
        {
            int value = state.getValue(LEVEL);

            if (value > 0 && value < 8)
            {
                if (rand.nextInt(64) == 0)
                {
                    worldIn.playSound(
                        x + 0.5, y + 0.5, z + 0.5, "liquid.water", rand.nextFloat() * 0.25F + 0.75F, rand.nextFloat() * 1.0F + 0.5F, false
                    );
                }
            }
            else if (rand.nextInt(10) == 0)
            {
                worldIn.spawnParticle(
                    EnumParticleTypes.SUSPENDED, x + rand.nextFloat(), y + rand.nextFloat(), z + rand.nextFloat(), 0.0, 0.0, 0.0
                );
            }
        }

        if (this.blockMaterial == Material.lava
                && worldIn.getBlockState(pos.up()).getBlock().getMaterial() == Material.air
                && !worldIn.getBlockState(pos.up()).getBlock().isOpaqueCube())
        {
            if (rand.nextInt(100) == 0)
            {
                double xCoord = x + rand.nextFloat();
                double yCoord = y + this.maxY;
                double zCoord = z + rand.nextFloat();
                worldIn.spawnParticle(EnumParticleTypes.LAVA, xCoord, yCoord, zCoord, 0.0, 0.0, 0.0);
                worldIn.playSound(xCoord, yCoord, zCoord, "liquid.lavapop", 0.2F + rand.nextFloat() * 0.2F, 0.9F + rand.nextFloat() * 0.15F, false);
            }

            if (rand.nextInt(200) == 0)
            {
                worldIn.playSound(x, y, z, "liquid.lava", 0.2F + rand.nextFloat() * 0.2F, 0.9F + rand.nextFloat() * 0.15F, false);
            }
        }

        if (rand.nextInt(10) == 0 && World.doesBlockHaveSolidTopSurface(worldIn, pos.down()))
        {
            Material material = worldIn.getBlockState(pos.down(2)).getBlock().getMaterial();

            if (!material.blocksMovement() && !material.isLiquid())
            {
                double dripX = x + rand.nextFloat();
                double dripY = y - 1.05;
                double dripZ = z + rand.nextFloat();

                if (this.blockMaterial == Material.water)
                {
                    worldIn.spawnParticle(EnumParticleTypes.DRIP_WATER, dripX, dripY, dripZ, 0.0, 0.0, 0.0);
                }
                else
                {
                    worldIn.spawnParticle(EnumParticleTypes.DRIP_LAVA, dripX, dripY, dripZ, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    public static double getFlowDirection(IBlockAccess worldIn, BlockPos pos, Material materialIn)
    {
        Vec3 vec3 = getFlowingBlock(materialIn).getFlowVector(worldIn, pos);
        return vec3.xCoord == 0.0 && vec3.zCoord == 0.0
               ? -1000.0
               : MathHelper.atan2(vec3.zCoord, vec3.xCoord) - (Math.PI / 2);
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        this.checkForMixing(worldIn, pos, state);
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        this.checkForMixing(worldIn, pos, state);
    }

    public boolean checkForMixing(World worldIn, BlockPos pos, IBlockState state)
    {
        if (this.blockMaterial == Material.lava)
        {
            boolean isTouchingWater = false;

            for (EnumFacing facing : EnumFacing.values())
            {
                if (facing != EnumFacing.DOWN
                        && worldIn.getBlockState(pos.offset(facing)).getBlock().getMaterial() == Material.water)
                {
                    isTouchingWater = true;
                    break;
                }
            }

            if (isTouchingWater)
            {
                Integer value = state.getValue(LEVEL);

                if (value == 0)
                {
                    worldIn.setBlockState(pos, Blocks.obsidian.getDefaultState());
                    this.triggerMixEffects(worldIn, pos);
                    return true;
                }

                if (value <= 4)
                {
                    worldIn.setBlockState(pos, Blocks.cobblestone.getDefaultState());
                    this.triggerMixEffects(worldIn, pos);
                    return true;
                }
            }
        }

        return false;
    }

    protected void triggerMixEffects(World worldIn, BlockPos pos)
    {
        double x = pos.getX();
        double y = pos.getY();
        double z = pos.getZ();
        worldIn.playSoundEffect(
            x + 0.5, y + 0.5, z + 0.5, "random.fizz", 0.5F, 2.6F + (worldIn.rand.nextFloat() - worldIn.rand.nextFloat()) * 0.8F
        );

        for (int index = 0; index < 8; index++)
        {
            worldIn.spawnParticle(EnumParticleTypes.SMOKE_LARGE, x + Math.random(), y + 1.2, z + Math.random(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(LEVEL, meta);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return state.getValue(LEVEL);
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(this, LEVEL);
    }

    public static BlockDynamicLiquid getFlowingBlock(Material materialIn)
    {
        if (materialIn == Material.water)
        {
            return Blocks.flowing_water;
        }
        else if (materialIn == Material.lava)
        {
            return Blocks.flowing_lava;
        }
        else
        {
            throw new IllegalArgumentException("Invalid material");
        }
    }

    public static BlockStaticLiquid getStaticBlock(Material materialIn)
    {
        if (materialIn == Material.water)
        {
            return Blocks.water;
        }
        else if (materialIn == Material.lava)
        {
            return Blocks.lava;
        }
        else
        {
            throw new IllegalArgumentException("Invalid material");
        }
    }
}
