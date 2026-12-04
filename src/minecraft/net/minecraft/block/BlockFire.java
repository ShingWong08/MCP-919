package net.minecraft.block;

import com.google.common.collect.Maps;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderEnd;

public class BlockFire extends Block
{
    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 15);
    public static final PropertyBool FLIP = PropertyBool.create("flip");
    public static final PropertyBool ALT = PropertyBool.create("alt");
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyInteger UPPER = PropertyInteger.create("upper", 0, 2);
    private final Map<Block, Integer> encouragements = Maps.newIdentityHashMap();
    private final Map<Block, Integer> flammabilities = Maps.newIdentityHashMap();

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos)
    {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();

        if (!World.doesBlockHaveSolidTopSurface(worldIn, pos.down()) && !Blocks.fire.canCatchFire(worldIn, pos.down()))
        {
            boolean value = (x + y + z & 1) == 1;
            boolean isFlipped = (x / 2 + y / 2 + z / 2 & 1) == 1;
            int upperValue = 0;

            if (this.canCatchFire(worldIn, pos.up()))
            {
                upperValue = value ? 1 : 2;
            }

            return state.withProperty(NORTH, this.canCatchFire(worldIn, pos.north()))
                   .withProperty(EAST, this.canCatchFire(worldIn, pos.east()))
                   .withProperty(SOUTH, this.canCatchFire(worldIn, pos.south()))
                   .withProperty(WEST, this.canCatchFire(worldIn, pos.west()))
                   .withProperty(UPPER, upperValue)
                   .withProperty(FLIP, isFlipped)
                   .withProperty(ALT, value);
        }
        else
        {
            return this.getDefaultState();
        }
    }

    protected BlockFire()
    {
        super(Material.fire);
        this.setDefaultState(
            this.blockState
            .getBaseState()
            .withProperty(AGE, 0)
            .withProperty(FLIP, false)
            .withProperty(ALT, false)
            .withProperty(NORTH, false)
            .withProperty(EAST, false)
            .withProperty(SOUTH, false)
            .withProperty(WEST, false)
            .withProperty(UPPER, 0)
        );
        this.setTickRandomly(true);
    }

    public static void init()
    {
        Blocks.fire.setFireInfo(Blocks.planks, 5, 20);
        Blocks.fire.setFireInfo(Blocks.double_wooden_slab, 5, 20);
        Blocks.fire.setFireInfo(Blocks.wooden_slab, 5, 20);
        Blocks.fire.setFireInfo(Blocks.oak_fence_gate, 5, 20);
        Blocks.fire.setFireInfo(Blocks.spruce_fence_gate, 5, 20);
        Blocks.fire.setFireInfo(Blocks.birch_fence_gate, 5, 20);
        Blocks.fire.setFireInfo(Blocks.jungle_fence_gate, 5, 20);
        Blocks.fire.setFireInfo(Blocks.dark_oak_fence_gate, 5, 20);
        Blocks.fire.setFireInfo(Blocks.acacia_fence_gate, 5, 20);
        Blocks.fire.setFireInfo(Blocks.oak_fence, 5, 20);
        Blocks.fire.setFireInfo(Blocks.spruce_fence, 5, 20);
        Blocks.fire.setFireInfo(Blocks.birch_fence, 5, 20);
        Blocks.fire.setFireInfo(Blocks.jungle_fence, 5, 20);
        Blocks.fire.setFireInfo(Blocks.dark_oak_fence, 5, 20);
        Blocks.fire.setFireInfo(Blocks.acacia_fence, 5, 20);
        Blocks.fire.setFireInfo(Blocks.oak_stairs, 5, 20);
        Blocks.fire.setFireInfo(Blocks.birch_stairs, 5, 20);
        Blocks.fire.setFireInfo(Blocks.spruce_stairs, 5, 20);
        Blocks.fire.setFireInfo(Blocks.jungle_stairs, 5, 20);
        Blocks.fire.setFireInfo(Blocks.log, 5, 5);
        Blocks.fire.setFireInfo(Blocks.log2, 5, 5);
        Blocks.fire.setFireInfo(Blocks.leaves, 30, 60);
        Blocks.fire.setFireInfo(Blocks.leaves2, 30, 60);
        Blocks.fire.setFireInfo(Blocks.bookshelf, 30, 20);
        Blocks.fire.setFireInfo(Blocks.tnt, 15, 100);
        Blocks.fire.setFireInfo(Blocks.tallgrass, 60, 100);
        Blocks.fire.setFireInfo(Blocks.double_plant, 60, 100);
        Blocks.fire.setFireInfo(Blocks.yellow_flower, 60, 100);
        Blocks.fire.setFireInfo(Blocks.red_flower, 60, 100);
        Blocks.fire.setFireInfo(Blocks.deadbush, 60, 100);
        Blocks.fire.setFireInfo(Blocks.wool, 30, 60);
        Blocks.fire.setFireInfo(Blocks.vine, 15, 100);
        Blocks.fire.setFireInfo(Blocks.coal_block, 5, 5);
        Blocks.fire.setFireInfo(Blocks.hay_block, 60, 20);
        Blocks.fire.setFireInfo(Blocks.carpet, 60, 20);
    }

    public void setFireInfo(Block blockIn, int encouragement, int flammability)
    {
        this.encouragements.put(blockIn, encouragement);
        this.flammabilities.put(blockIn, flammability);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state)
    {
        return null;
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
    public int quantityDropped(Random random)
    {
        return 0;
    }

    @Override
    public int tickRate(World worldIn)
    {
        return 30;
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (worldIn.getGameRules().getBoolean("doFireTick"))
        {
            if (!this.canPlaceBlockAt(worldIn, pos))
            {
                worldIn.setBlockToAir(pos);
            }

            Block block = worldIn.getBlockState(pos.down()).getBlock();
            boolean burnsForever = block == Blocks.netherrack;

            if (worldIn.provider instanceof WorldProviderEnd && block == Blocks.bedrock)
            {
                burnsForever = true;
            }

            if (!burnsForever && worldIn.isRaining() && this.canDie(worldIn, pos))
            {
                worldIn.setBlockToAir(pos);
            }
            else
            {
                int value = state.getValue(AGE);

                if (value < 15)
                {
                    state = state.withProperty(AGE, value + rand.nextInt(3) / 2);
                    worldIn.setBlockState(pos, state, 4);
                }

                worldIn.scheduleUpdate(pos, this, this.tickRate(worldIn) + rand.nextInt(10));

                if (!burnsForever)
                {
                    if (!this.canNeighborCatchFire(worldIn, pos))
                    {
                        if (!World.doesBlockHaveSolidTopSurface(worldIn, pos.down()) || value > 3)
                        {
                            worldIn.setBlockToAir(pos);
                        }

                        return;
                    }

                    if (!this.canCatchFire(worldIn, pos.down()) && value == 15 && rand.nextInt(4) == 0)
                    {
                        worldIn.setBlockToAir(pos);
                        return;
                    }
                }

                boolean isBlockinHighHumidity = worldIn.isBlockinHighHumidity(pos);
                int humidityPenalty = 0;

                if (isBlockinHighHumidity)
                {
                    humidityPenalty = -50;
                }

                this.catchOnFire(worldIn, pos.east(), 300 + humidityPenalty, rand, value);
                this.catchOnFire(worldIn, pos.west(), 300 + humidityPenalty, rand, value);
                this.catchOnFire(worldIn, pos.down(), 250 + humidityPenalty, rand, value);
                this.catchOnFire(worldIn, pos.up(), 250 + humidityPenalty, rand, value);
                this.catchOnFire(worldIn, pos.north(), 300 + humidityPenalty, rand, value);
                this.catchOnFire(worldIn, pos.south(), 300 + humidityPenalty, rand, value);

                for (int index = -1; index <= 1; index++)
                {
                    for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
                    {
                        for (int offsetY = -1; offsetY <= 4; offsetY++)
                        {
                            if (index != 0 || offsetY != 0 || offsetZ != 0)
                            {
                                int spreadDifficulty = 100;

                                if (offsetY > 1)
                                {
                                    spreadDifficulty += (offsetY - 1) * 100;
                                }

                                BlockPos blockPos = pos.add(index, offsetY, offsetZ);
                                int neighborEncouragement = this.getNeighborEncouragement(worldIn, blockPos);

                                if (neighborEncouragement > 0)
                                {
                                    int spreadChance = (neighborEncouragement + 40 + worldIn.getDifficulty().getDifficultyId() * 7) / (value + 30);

                                    if (isBlockinHighHumidity)
                                    {
                                        spreadChance /= 2;
                                    }

                                    if (spreadChance > 0 && rand.nextInt(spreadDifficulty) <= spreadChance && (!worldIn.isRaining() || !this.canDie(worldIn, blockPos)))
                                    {
                                        int newAge = value + rand.nextInt(5) / 4;

                                        if (newAge > 15)
                                        {
                                            newAge = 15;
                                        }

                                        worldIn.setBlockState(blockPos, state.withProperty(AGE, newAge), 3);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    protected boolean canDie(World worldIn, BlockPos pos)
    {
        return worldIn.isRainingAt(pos)
               || worldIn.isRainingAt(pos.west())
               || worldIn.isRainingAt(pos.east())
               || worldIn.isRainingAt(pos.north())
               || worldIn.isRainingAt(pos.south());
    }

    @Override
    public boolean requiresUpdates()
    {
        return false;
    }

    private int getFlammability(Block blockIn)
    {
        Integer integer = this.flammabilities.get(blockIn);
        return integer == null ? 0 : integer;
    }

    private int getEncouragement(Block blockIn)
    {
        Integer integer = this.encouragements.get(blockIn);
        return integer == null ? 0 : integer;
    }

    private void catchOnFire(World worldIn, BlockPos pos, int chance, Random random, int age)
    {
        int flammability = this.getFlammability(worldIn.getBlockState(pos).getBlock());

        if (random.nextInt(chance) < flammability)
        {
            IBlockState blockState = worldIn.getBlockState(pos);

            if (random.nextInt(age + 10) < 5 && !worldIn.isRainingAt(pos))
            {
                int value = age + random.nextInt(5) / 4;

                if (value > 15)
                {
                    value = 15;
                }

                worldIn.setBlockState(pos, this.getDefaultState().withProperty(AGE, value), 3);
            }
            else
            {
                worldIn.setBlockToAir(pos);
            }

            if (blockState.getBlock() == Blocks.tnt)
            {
                Blocks.tnt.onBlockDestroyedByPlayer(worldIn, pos, blockState.withProperty(BlockTNT.EXPLODE, true));
            }
        }
    }

    private boolean canNeighborCatchFire(World worldIn, BlockPos pos)
    {
        for (EnumFacing facing : EnumFacing.values())
        {
            if (this.canCatchFire(worldIn, pos.offset(facing)))
            {
                return true;
            }
        }

        return false;
    }

    private int getNeighborEncouragement(World worldIn, BlockPos pos)
    {
        if (!worldIn.isAirBlock(pos))
        {
            return 0;
        }

        int maxEncouragement = 0;

        for (EnumFacing facing : EnumFacing.values())
        {
            maxEncouragement = Math.max(this.getEncouragement(worldIn.getBlockState(pos.offset(facing)).getBlock()), maxEncouragement);
        }

        return maxEncouragement;
    }

    @Override
    public boolean isCollidable()
    {
        return false;
    }

    public boolean canCatchFire(IBlockAccess worldIn, BlockPos pos)
    {
        return this.getEncouragement(worldIn.getBlockState(pos).getBlock()) > 0;
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos)
    {
        return World.doesBlockHaveSolidTopSurface(worldIn, pos.down()) || this.canNeighborCatchFire(worldIn, pos);
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
    {
        if (!World.doesBlockHaveSolidTopSurface(worldIn, pos.down()) && !this.canNeighborCatchFire(worldIn, pos))
        {
            worldIn.setBlockToAir(pos);
        }
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state)
    {
        if (worldIn.provider.getDimensionId() > 0 || !Blocks.portal.trySpawnPortal(worldIn, pos))
        {
            if (!World.doesBlockHaveSolidTopSurface(worldIn, pos.down()) && !this.canNeighborCatchFire(worldIn, pos))
            {
                worldIn.setBlockToAir(pos);
            }
            else
            {
                worldIn.scheduleUpdate(pos, this, this.tickRate(worldIn) + worldIn.rand.nextInt(10));
            }
        }
    }

    @Override
    public void randomDisplayTick(World worldIn, BlockPos pos, IBlockState state, Random rand)
    {
        if (rand.nextInt(24) == 0)
        {
            worldIn.playSound(
                pos.getX() + 0.5F,
                pos.getY() + 0.5F,
                pos.getZ() + 0.5F,
                "fire.fire",
                1.0F + rand.nextFloat(),
                rand.nextFloat() * 0.7F + 0.3F,
                false
            );
        }

        if (!World.doesBlockHaveSolidTopSurface(worldIn, pos.down()) && !Blocks.fire.canCatchFire(worldIn, pos.down()))
        {
            if (Blocks.fire.canCatchFire(worldIn, pos.west()))
            {
                for (int index = 0; index < 2; index++)
                {
                    double xCoord = pos.getX() + rand.nextDouble() * 0.1F;
                    double yCoord = pos.getY() + rand.nextDouble();
                    double zCoord = pos.getZ() + rand.nextDouble();
                    worldIn.spawnParticle(EnumParticleTypes.SMOKE_LARGE, xCoord, yCoord, zCoord, 0.0, 0.0, 0.0);
                }
            }

            if (Blocks.fire.canCatchFire(worldIn, pos.east()))
            {
                for (int eastSmokeIndex = 0; eastSmokeIndex < 2; eastSmokeIndex++)
                {
                    double eastSmokeX = pos.getX() + 1 - rand.nextDouble() * 0.1F;
                    double eastSmokeY = pos.getY() + rand.nextDouble();
                    double eastSmokeZ = pos.getZ() + rand.nextDouble();
                    worldIn.spawnParticle(EnumParticleTypes.SMOKE_LARGE, eastSmokeX, eastSmokeY, eastSmokeZ, 0.0, 0.0, 0.0);
                }
            }

            if (Blocks.fire.canCatchFire(worldIn, pos.north()))
            {
                for (int northSmokeIndex = 0; northSmokeIndex < 2; northSmokeIndex++)
                {
                    double northSmokeX = pos.getX() + rand.nextDouble();
                    double northSmokeY = pos.getY() + rand.nextDouble();
                    double northSmokeZ = pos.getZ() + rand.nextDouble() * 0.1F;
                    worldIn.spawnParticle(EnumParticleTypes.SMOKE_LARGE, northSmokeX, northSmokeY, northSmokeZ, 0.0, 0.0, 0.0);
                }
            }

            if (Blocks.fire.canCatchFire(worldIn, pos.south()))
            {
                for (int southSmokeIndex = 0; southSmokeIndex < 2; southSmokeIndex++)
                {
                    double southSmokeX = pos.getX() + rand.nextDouble();
                    double southSmokeY = pos.getY() + rand.nextDouble();
                    double southSmokeZ = pos.getZ() + 1 - rand.nextDouble() * 0.1F;
                    worldIn.spawnParticle(EnumParticleTypes.SMOKE_LARGE, southSmokeX, southSmokeY, southSmokeZ, 0.0, 0.0, 0.0);
                }
            }

            if (Blocks.fire.canCatchFire(worldIn, pos.up()))
            {
                for (int topSmokeIndex = 0; topSmokeIndex < 2; topSmokeIndex++)
                {
                    double topSmokeX = pos.getX() + rand.nextDouble();
                    double topSmokeY = pos.getY() + 1 - rand.nextDouble() * 0.1F;
                    double topSmokeZ = pos.getZ() + rand.nextDouble();
                    worldIn.spawnParticle(EnumParticleTypes.SMOKE_LARGE, topSmokeX, topSmokeY, topSmokeZ, 0.0, 0.0, 0.0);
                }
            }
        }
        else
        {
            for (int groundSmokeIndex = 0; groundSmokeIndex < 3; groundSmokeIndex++)
            {
                double groundSmokeX = pos.getX() + rand.nextDouble();
                double groundSmokeY = pos.getY() + rand.nextDouble() * 0.5 + 0.5;
                double groundSmokeZ = pos.getZ() + rand.nextDouble();
                worldIn.spawnParticle(EnumParticleTypes.SMOKE_LARGE, groundSmokeX, groundSmokeY, groundSmokeZ, 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public MapColor getMapColor(IBlockState state)
    {
        return MapColor.tntColor;
    }

    @Override
    public EnumWorldBlockLayer getBlockLayer()
    {
        return EnumWorldBlockLayer.CUTOUT;
    }

    @Override
    public IBlockState getStateFromMeta(int meta)
    {
        return this.getDefaultState().withProperty(AGE, meta);
    }

    @Override
    public int getMetaFromState(IBlockState state)
    {
        return state.getValue(AGE);
    }

    @Override
    protected BlockState createBlockState()
    {
        return new BlockState(
                   this, AGE, NORTH, EAST, SOUTH, WEST, UPPER, FLIP, ALT
               );
    }
}
