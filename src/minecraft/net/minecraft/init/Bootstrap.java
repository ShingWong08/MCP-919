package net.minecraft.init;

import com.mojang.authlib.GameProfile;
import java.io.PrintStream;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockPumpkin;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockTNT;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityExpBottle;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.LoggingPrintStream;
import net.minecraft.util.StringUtils;
import net.minecraft.util.Util;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Bootstrap
{
    private static final PrintStream SYSOUT = System.out;
    private static boolean alreadyRegistered = false;
    private static final Logger LOGGER = LogManager.getLogger();

    public static boolean isRegistered()
    {
        return alreadyRegistered;
    }

    static void registerDispenserBehaviors()
    {
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.arrow, new BehaviorProjectileDispense()
        {
            @Override
            protected IProjectile getProjectileEntity(World worldIn, IPosition position)
            {
                EntityArrow entityArrow = new EntityArrow(worldIn, position.getX(), position.getY(), position.getZ());
                entityArrow.canBePickedUp = 1;
                return entityArrow;
            }
        });
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.egg, new BehaviorProjectileDispense()
        {
            @Override
            protected IProjectile getProjectileEntity(World worldIn, IPosition position)
            {
                return new EntityEgg(worldIn, position.getX(), position.getY(), position.getZ());
            }
        });
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.snowball, new BehaviorProjectileDispense()
        {
            @Override
            protected IProjectile getProjectileEntity(World worldIn, IPosition position)
            {
                return new EntitySnowball(worldIn, position.getX(), position.getY(), position.getZ());
            }
        });
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.experience_bottle, new BehaviorProjectileDispense()
        {
            @Override
            protected IProjectile getProjectileEntity(World worldIn, IPosition position)
            {
                return new EntityExpBottle(worldIn, position.getX(), position.getY(), position.getZ());
            }
            @Override
            protected float getProjectileInaccuracy()
            {
                return super.getProjectileInaccuracy() * 0.5F;
            }
            @Override
            protected float getProjectileVelocity()
            {
                return super.getProjectileVelocity() * 1.25F;
            }
        });
        BlockDispenser.dispenseBehaviorRegistry
        .putObject(
            Items.potionitem,
            new IBehaviorDispenseItem()
            {
                private final BehaviorDefaultDispenseItem defaultBehavior = new BehaviorDefaultDispenseItem();
                @Override
                public ItemStack dispense(IBlockSource source, final ItemStack stack)
                {
                    return ItemPotion.isSplash(stack.getMetadata())
                           ? (new BehaviorProjectileDispense()
                           {
                               @Override
                               protected IProjectile getProjectileEntity(World worldIn, IPosition position)
                               {
                                   return new EntityPotion(
                                              worldIn, position.getX(), position.getY(), position.getZ(), stack.copy()
                                          );
                               }
                               @Override
                               protected float getProjectileInaccuracy()
                               {
                                   return super.getProjectileInaccuracy() * 0.5F;
                               }
                               @Override
                               protected float getProjectileVelocity()
                               {
                                   return super.getProjectileVelocity() * 1.25F;
                               }
                           })
                           .dispense(source, stack)
                           : this.defaultBehavior.dispense(source, stack);
                }
            }
        );
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.spawn_egg, new BehaviorDefaultDispenseItem()
        {
            @Override
            public ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                EnumFacing facing = BlockDispenser.getFacing(source.getBlockMetadata());
                double x = source.getX() + facing.getFrontOffsetX();
                double y = source.getBlockPos().getY() + 0.2F;
                double z = source.getZ() + facing.getFrontOffsetZ();
                Entity entity = ItemMonsterPlacer.spawnCreature(source.getWorld(), stack.getMetadata(), x, y, z);

                if (entity instanceof EntityLivingBase && stack.hasDisplayName())
                {
                    ((EntityLiving)entity).setCustomNameTag(stack.getDisplayName());
                }

                stack.splitStack(1);
                return stack;
            }
        });
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.fireworks, new BehaviorDefaultDispenseItem()
        {
            @Override
            public ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                EnumFacing rocketFacing = BlockDispenser.getFacing(source.getBlockMetadata());
                double rocketX = source.getX() + rocketFacing.getFrontOffsetX();
                double rocketY = source.getBlockPos().getY() + 0.2F;
                double rocketZ = source.getZ() + rocketFacing.getFrontOffsetZ();
                EntityFireworkRocket entityFireworkRocket = new EntityFireworkRocket(source.getWorld(), rocketX, rocketY, rocketZ, stack);
                source.getWorld().spawnEntityInWorld(entityFireworkRocket);
                stack.splitStack(1);
                return stack;
            }
            @Override
            protected void playDispenseSound(IBlockSource source)
            {
                source.getWorld().playAuxSFX(1002, source.getBlockPos(), 0);
            }
        });
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.fire_charge, new BehaviorDefaultDispenseItem()
        {
            @Override
            public ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                EnumFacing fireballFacing = BlockDispenser.getFacing(source.getBlockMetadata());
                IPosition dispensePosition = BlockDispenser.getDispensePosition(source);
                double fireballX = dispensePosition.getX() + fireballFacing.getFrontOffsetX() * 0.3F;
                double fireballY = dispensePosition.getY() + fireballFacing.getFrontOffsetY() * 0.3F;
                double fireballZ = dispensePosition.getZ() + fireballFacing.getFrontOffsetZ() * 0.3F;
                World world = source.getWorld();
                Random rand = world.rand;
                double accelX = rand.nextGaussian() * 0.05 + fireballFacing.getFrontOffsetX();
                double accelY = rand.nextGaussian() * 0.05 + fireballFacing.getFrontOffsetY();
                double accelZ = rand.nextGaussian() * 0.05 + fireballFacing.getFrontOffsetZ();
                world.spawnEntityInWorld(new EntitySmallFireball(world, fireballX, fireballY, fireballZ, accelX, accelY, accelZ));
                stack.splitStack(1);
                return stack;
            }
            @Override
            protected void playDispenseSound(IBlockSource source)
            {
                source.getWorld().playAuxSFX(1009, source.getBlockPos(), 0);
            }
        });
        BlockDispenser.dispenseBehaviorRegistry
        .putObject(
            Items.boat,
            new BehaviorDefaultDispenseItem()
            {
                private final BehaviorDefaultDispenseItem defaultBehavior = new BehaviorDefaultDispenseItem();
                @Override
                public ItemStack dispenseStack(IBlockSource source, ItemStack stack)
                {
                    EnumFacing boatFacing = BlockDispenser.getFacing(source.getBlockMetadata());
                    World world = source.getWorld();
                    double boatX = source.getX() + boatFacing.getFrontOffsetX() * 1.125F;
                    double boatY = source.getY() + boatFacing.getFrontOffsetY() * 1.125F;
                    double boatZ = source.getZ() + boatFacing.getFrontOffsetZ() * 1.125F;
                    BlockPos blockPos = source.getBlockPos().offset(boatFacing);
                    Material material = world.getBlockState(blockPos).getBlock().getMaterial();
                    double boatYOffset;

                    if (Material.water.equals(material))
                    {
                        boatYOffset = 1.0;
                    }
                    else
                    {
                        if (!Material.air.equals(material)
                            || !Material.water.equals(world.getBlockState(blockPos.down()).getBlock().getMaterial()))
                        {
                            return this.defaultBehavior.dispense(source, stack);
                        }

                        boatYOffset = 0.0;
                    }

                    EntityBoat entityBoat = new EntityBoat(world, boatX, boatY + boatYOffset, boatZ);
                    world.spawnEntityInWorld(entityBoat);
                    stack.splitStack(1);
                    return stack;
                }
                @Override
                protected void playDispenseSound(IBlockSource source)
                {
                    source.getWorld().playAuxSFX(1000, source.getBlockPos(), 0);
                }
            }
        );
        IBehaviorDispenseItem behaviorDispenseItem = new BehaviorDefaultDispenseItem()
        {
            private final BehaviorDefaultDispenseItem defaultBehavior = new BehaviorDefaultDispenseItem();
            @Override
            public ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                ItemBucket itemBucket = (ItemBucket)stack.getItem();
                BlockPos liquidPos = source.getBlockPos().offset(BlockDispenser.getFacing(source.getBlockMetadata()));

                if (itemBucket.tryPlaceContainedLiquid(source.getWorld(), liquidPos))
                {
                    stack.setItem(Items.bucket);
                    stack.stackSize = 1;
                    return stack;
                }
                else
                {
                    return this.defaultBehavior.dispense(source, stack);
                }
            }
        };
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.lava_bucket, behaviorDispenseItem);
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.water_bucket, behaviorDispenseItem);
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.bucket, new BehaviorDefaultDispenseItem()
        {
            private final BehaviorDefaultDispenseItem defaultBehavior = new BehaviorDefaultDispenseItem();
            @Override
            public ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                World world = source.getWorld();
                BlockPos liquidSourcePos = source.getBlockPos().offset(BlockDispenser.getFacing(source.getBlockMetadata()));
                IBlockState blockState = world.getBlockState(liquidSourcePos);
                Block block = blockState.getBlock();
                Material material = block.getMaterial();
                Item item;

                if (Material.water.equals(material) && block instanceof BlockLiquid && blockState.getValue(BlockLiquid.LEVEL) == 0)
                {
                    item = Items.water_bucket;
                }
                else
                {
                    if (!Material.lava.equals(material) || !(block instanceof BlockLiquid) || blockState.getValue(BlockLiquid.LEVEL) != 0)
                    {
                        return super.dispenseStack(source, stack);
                    }

                    item = Items.lava_bucket;
                }

                world.setBlockToAir(liquidSourcePos);

                if (--stack.stackSize == 0)
                {
                    stack.setItem(item);
                    stack.stackSize = 1;
                }
                else if (source.<TileEntityDispenser>getBlockTileEntity().addItemStack(new ItemStack(item)) < 0)
                {
                    this.defaultBehavior.dispense(source, new ItemStack(item));
                }

                return stack;
            }
        });
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.flint_and_steel, new BehaviorDefaultDispenseItem()
        {
            private boolean isSuccessful = true;
            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                World world = source.getWorld();
                BlockPos firePos = source.getBlockPos().offset(BlockDispenser.getFacing(source.getBlockMetadata()));

                if (world.isAirBlock(firePos))
                {
                    world.setBlockState(firePos, Blocks.fire.getDefaultState());

                    if (stack.attemptDamageItem(1, world.rand))
                    {
                        stack.stackSize = 0;
                    }
                }
                else if (world.getBlockState(firePos).getBlock() == Blocks.tnt)
                {
                    Blocks.tnt.onBlockDestroyedByPlayer(world, firePos, Blocks.tnt.getDefaultState().withProperty(BlockTNT.EXPLODE, true));
                    world.setBlockToAir(firePos);
                }
                else
                {
                    this.isSuccessful = false;
                }

                return stack;
            }
            @Override
            protected void playDispenseSound(IBlockSource source)
            {
                if (this.isSuccessful)
                {
                    source.getWorld().playAuxSFX(1000, source.getBlockPos(), 0);
                }
                else
                {
                    source.getWorld().playAuxSFX(1001, source.getBlockPos(), 0);
                }
            }
        });
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.dye, new BehaviorDefaultDispenseItem()
        {
            private boolean isSuccessful = true;
            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                if (EnumDyeColor.WHITE == EnumDyeColor.byDyeDamage(stack.getMetadata()))
                {
                    World world = source.getWorld();
                    BlockPos bonemealPos = source.getBlockPos().offset(BlockDispenser.getFacing(source.getBlockMetadata()));

                    if (ItemDye.applyBonemeal(stack, world, bonemealPos))
                    {
                        if (!world.isRemote)
                        {
                            world.playAuxSFX(2005, bonemealPos, 0);
                        }
                    }
                    else
                    {
                        this.isSuccessful = false;
                    }

                    return stack;
                }
                else
                {
                    return super.dispenseStack(source, stack);
                }
            }
            @Override
            protected void playDispenseSound(IBlockSource source)
            {
                if (this.isSuccessful)
                {
                    source.getWorld().playAuxSFX(1000, source.getBlockPos(), 0);
                }
                else
                {
                    source.getWorld().playAuxSFX(1001, source.getBlockPos(), 0);
                }
            }
        });
        BlockDispenser.dispenseBehaviorRegistry
        .putObject(
            Item.getItemFromBlock(Blocks.tnt),
            new BehaviorDefaultDispenseItem()
            {
                @Override
                protected ItemStack dispenseStack(IBlockSource source, ItemStack stack)
                {
                    World world = source.getWorld();
                    BlockPos tntPos = source.getBlockPos().offset(BlockDispenser.getFacing(source.getBlockMetadata()));
                    EntityTNTPrimed entityTNTPrimed = new EntityTNTPrimed(
                    world, tntPos.getX() + 0.5, tntPos.getY(), tntPos.getZ() + 0.5, null
                );
                    world.spawnEntityInWorld(entityTNTPrimed);
                    world.playSoundAtEntity(entityTNTPrimed, "game.tnt.primed", 1.0F, 1.0F);
                    stack.stackSize--;
                    return stack;
                }
            }
        );
        BlockDispenser.dispenseBehaviorRegistry.putObject(Items.skull, new BehaviorDefaultDispenseItem()
        {
            private boolean isSuccessful = true;
            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                World world = source.getWorld();
                EnumFacing skullFacing = BlockDispenser.getFacing(source.getBlockMetadata());
                BlockPos skullPos = source.getBlockPos().offset(skullFacing);
                BlockSkull skull = Blocks.skull;

                if (!world.isAirBlock(skullPos) || !skull.canDispenserPlace(world, skullPos, stack))
                {
                    this.isSuccessful = false;
                }
                else if (!world.isRemote)
                {
                    world.setBlockState(skullPos, skull.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP), 3);
                    TileEntity tileEntity = world.getTileEntity(skullPos);

                    if (tileEntity instanceof TileEntitySkull)
                    {
                        if (stack.getMetadata() == 3)
                        {
                            GameProfile gameProfile = null;

                            if (stack.hasTagCompound())
                            {
                                NBTTagCompound tagCompound = stack.getTagCompound();

                                if (tagCompound.hasKey("SkullOwner", 10))
                                {
                                    gameProfile = NBTUtil.readGameProfileFromNBT(tagCompound.getCompoundTag("SkullOwner"));
                                }
                                else if (tagCompound.hasKey("SkullOwner", 8))
                                {
                                    String string = tagCompound.getString("SkullOwner");

                                    if (!StringUtils.isNullOrEmpty(string))
                                    {
                                        gameProfile = new GameProfile(Util.NIL_UUID, string);
                                    }
                                }
                            }

                            ((TileEntitySkull)tileEntity).setPlayerProfile(gameProfile);
                        }
                        else
                        {
                            ((TileEntitySkull)tileEntity).setType(stack.getMetadata());
                        }

                        ((TileEntitySkull)tileEntity).setSkullRotation(skullFacing.getOpposite().getHorizontalIndex() * 4);
                        Blocks.skull.checkWitherSpawn(world, skullPos, (TileEntitySkull)tileEntity);
                    }

                    stack.stackSize--;
                }

                return stack;
            }
            @Override
            protected void playDispenseSound(IBlockSource source)
            {
                if (this.isSuccessful)
                {
                    source.getWorld().playAuxSFX(1000, source.getBlockPos(), 0);
                }
                else
                {
                    source.getWorld().playAuxSFX(1001, source.getBlockPos(), 0);
                }
            }
        });
        BlockDispenser.dispenseBehaviorRegistry.putObject(Item.getItemFromBlock(Blocks.pumpkin), new BehaviorDefaultDispenseItem()
        {
            private boolean isSuccessful = true;
            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack)
            {
                World world = source.getWorld();
                BlockPos pumpkinPos = source.getBlockPos().offset(BlockDispenser.getFacing(source.getBlockMetadata()));
                BlockPumpkin blockPumpkin = (BlockPumpkin)Blocks.pumpkin;

                if (world.isAirBlock(pumpkinPos) && blockPumpkin.canDispenserPlace(world, pumpkinPos))
                {
                    if (!world.isRemote)
                    {
                        world.setBlockState(pumpkinPos, blockPumpkin.getDefaultState(), 3);
                    }

                    stack.stackSize--;
                }
                else
                {
                    this.isSuccessful = false;
                }

                return stack;
            }
            @Override
            protected void playDispenseSound(IBlockSource source)
            {
                if (this.isSuccessful)
                {
                    source.getWorld().playAuxSFX(1000, source.getBlockPos(), 0);
                }
                else
                {
                    source.getWorld().playAuxSFX(1001, source.getBlockPos(), 0);
                }
            }
        });
    }

    public static void register()
    {
        if (!alreadyRegistered)
        {
            alreadyRegistered = true;

            if (LOGGER.isDebugEnabled())
            {
                redirectOutputToLog();
            }

            Block.registerBlocks();
            BlockFire.init();
            Item.registerItems();
            StatList.init();
            registerDispenserBehaviors();
        }
    }

    private static void redirectOutputToLog()
    {
        System.setErr(new LoggingPrintStream("STDERR", System.err));
        System.setOut(new LoggingPrintStream("STDOUT", SYSOUT));
    }

    public static void printToSYSOUT(String string)
    {
        SYSOUT.println(string);
    }
}
