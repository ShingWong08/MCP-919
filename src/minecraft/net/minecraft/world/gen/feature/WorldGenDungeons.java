package net.minecraft.world.gen.feature;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class WorldGenDungeons extends WorldGenerator
{
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String[] SPAWNERTYPES = new String[] {"Skeleton", "Zombie", "Zombie", "Spider"};
    private static final List<WeightedRandomChestContent> CHESTCONTENT = Lists.newArrayList(
            new WeightedRandomChestContent(Items.saddle, 0, 1, 1, 10),
            new WeightedRandomChestContent(Items.iron_ingot, 0, 1, 4, 10),
            new WeightedRandomChestContent(Items.bread, 0, 1, 1, 10),
            new WeightedRandomChestContent(Items.wheat, 0, 1, 4, 10),
            new WeightedRandomChestContent(Items.gunpowder, 0, 1, 4, 10),
            new WeightedRandomChestContent(Items.string, 0, 1, 4, 10),
            new WeightedRandomChestContent(Items.bucket, 0, 1, 1, 10),
            new WeightedRandomChestContent(Items.golden_apple, 0, 1, 1, 1),
            new WeightedRandomChestContent(Items.redstone, 0, 1, 4, 10),
            new WeightedRandomChestContent(Items.record_13, 0, 1, 1, 4),
            new WeightedRandomChestContent(Items.record_cat, 0, 1, 1, 4),
            new WeightedRandomChestContent(Items.name_tag, 0, 1, 1, 10),
            new WeightedRandomChestContent(Items.golden_horse_armor, 0, 1, 1, 2),
            new WeightedRandomChestContent(Items.iron_horse_armor, 0, 1, 1, 5),
            new WeightedRandomChestContent(Items.diamond_horse_armor, 0, 1, 1, 1)
        );

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        int roomHeight = 3;
        int radiusX = rand.nextInt(2) + 2;
        int minOffsetX = -radiusX - 1;
        int maxOffsetX = radiusX + 1;
        int floorOffsetY = -1;
        int ceilingOffsetY = 4;
        int radiusZ = rand.nextInt(2) + 2;
        int minOffsetZ = -radiusZ - 1;
        int maxOffsetZ = radiusZ + 1;
        int wallOpeningCount = 0;

        for (int index = minOffsetX; index <= maxOffsetX; index++)
        {
            for (int checkOffsetY = -1; checkOffsetY <= 4; checkOffsetY++)
            {
                for (int checkOffsetZ = minOffsetZ; checkOffsetZ <= maxOffsetZ; checkOffsetZ++)
                {
                    BlockPos blockPos = position.add(index, checkOffsetY, checkOffsetZ);
                    Material material = worldIn.getBlockState(blockPos).getBlock().getMaterial();
                    boolean isSolid = material.isSolid();

                    if (checkOffsetY == -1 && !isSolid)
                    {
                        return false;
                    }

                    if (checkOffsetY == 4 && !isSolid)
                    {
                        return false;
                    }

                    if ((index == minOffsetX || index == maxOffsetX || checkOffsetZ == minOffsetZ || checkOffsetZ == maxOffsetZ)
                            && checkOffsetY == 0
                            && worldIn.isAirBlock(blockPos)
                            && worldIn.isAirBlock(blockPos.up()))
                    {
                        wallOpeningCount++;
                    }
                }
            }
        }

        if (wallOpeningCount >= 1 && wallOpeningCount <= 5)
        {
            for (int buildOffsetX = minOffsetX; buildOffsetX <= maxOffsetX; buildOffsetX++)
            {
                for (int buildOffsetY = 3; buildOffsetY >= -1; buildOffsetY--)
                {
                    for (int buildOffsetZ = minOffsetZ; buildOffsetZ <= maxOffsetZ; buildOffsetZ++)
                    {
                        BlockPos roomPos = position.add(buildOffsetX, buildOffsetY, buildOffsetZ);

                        if (buildOffsetX != minOffsetX && buildOffsetY != -1 && buildOffsetZ != minOffsetZ && buildOffsetX != maxOffsetX && buildOffsetY != 4 && buildOffsetZ != maxOffsetZ)
                        {
                            if (worldIn.getBlockState(roomPos).getBlock() != Blocks.chest)
                            {
                                worldIn.setBlockToAir(roomPos);
                            }
                        }
                        else if (roomPos.getY() >= 0
                                 && !worldIn.getBlockState(roomPos.down()).getBlock().getMaterial().isSolid())
                        {
                            worldIn.setBlockToAir(roomPos);
                        }
                        else if (worldIn.getBlockState(roomPos).getBlock().getMaterial().isSolid()
                                 && worldIn.getBlockState(roomPos).getBlock() != Blocks.chest)
                        {
                            if (buildOffsetY == -1 && rand.nextInt(4) != 0)
                            {
                                worldIn.setBlockState(roomPos, Blocks.mossy_cobblestone.getDefaultState(), 2);
                            }
                            else
                            {
                                worldIn.setBlockState(roomPos, Blocks.cobblestone.getDefaultState(), 2);
                            }
                        }
                    }
                }
            }

            for (int chestIndex = 0; chestIndex < 2; chestIndex++)
            {
                for (int placementAttempt = 0; placementAttempt < 3; placementAttempt++)
                {
                    int x = position.getX() + rand.nextInt(radiusX * 2 + 1) - radiusX;
                    int y = position.getY();
                    int z = position.getZ() + rand.nextInt(radiusZ * 2 + 1) - radiusZ;
                    BlockPos chestPos = new BlockPos(x, y, z);

                    if (worldIn.isAirBlock(chestPos))
                    {
                        int adjacentSolidCount = 0;

                        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
                        {
                            if (worldIn.getBlockState(chestPos.offset(facing)).getBlock().getMaterial().isSolid())
                            {
                                adjacentSolidCount++;
                            }
                        }

                        if (adjacentSolidCount == 1)
                        {
                            worldIn.setBlockState(
                                chestPos, Blocks.chest.correctFacing(worldIn, chestPos, Blocks.chest.getDefaultState()), 2
                            );
                            List<WeightedRandomChestContent> list = WeightedRandomChestContent.copyAndAppend(
                                    CHESTCONTENT, Items.enchanted_book.getRandom(rand)
                                                                    );
                            TileEntity tileEntity = worldIn.getTileEntity(chestPos);

                            if (tileEntity instanceof TileEntityChest)
                            {
                                WeightedRandomChestContent.generateChestContents(rand, list, (TileEntityChest)tileEntity, 8);
                            }

                            break;
                        }
                    }
                }
            }

            worldIn.setBlockState(position, Blocks.mob_spawner.getDefaultState(), 2);
            TileEntity spawnerTileEntity = worldIn.getTileEntity(position);

            if (spawnerTileEntity instanceof TileEntityMobSpawner)
            {
                ((TileEntityMobSpawner)spawnerTileEntity).getSpawnerBaseLogic().setEntityName(this.pickMobSpawner(rand));
            }
            else
            {
                LOGGER.error(
                    "Failed to fetch mob spawner entity at ("
                    + position.getX()
                    + ", "
                    + position.getY()
                    + ", "
                    + position.getZ()
                    + ")"
                );
            }

            return true;
        }
        else
        {
            return false;
        }
    }

    private String pickMobSpawner(Random rand)
    {
        return SPAWNERTYPES[rand.nextInt(SPAWNERTYPES.length)];
    }
}
