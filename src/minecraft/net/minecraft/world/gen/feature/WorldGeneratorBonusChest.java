package net.minecraft.world.gen.feature;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.BlockPos;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;

public class WorldGeneratorBonusChest extends WorldGenerator
{
    private final List<WeightedRandomChestContent> chestItems;
    private final int itemsToGenerateInBonusChest;

    public WorldGeneratorBonusChest(List<WeightedRandomChestContent> list, int itemsToGenerateInBonusChest)
    {
        this.chestItems = list;
        this.itemsToGenerateInBonusChest = itemsToGenerateInBonusChest;
    }

    @Override
    public boolean generate(World worldIn, Random rand, BlockPos position)
    {
        Block block;

        while (
            (
                (block = worldIn.getBlockState(position).getBlock()).getMaterial() == Material.air
                || block.getMaterial() == Material.leaves
            )
            && position.getY() > 1
        )
        {
            position = position.down();
        }

        if (position.getY() < 1)
        {
            return false;
        }

        position = position.up();

        for (int index = 0; index < 4; index++)
        {
            BlockPos blockPos = position.add(
                                    rand.nextInt(4) - rand.nextInt(4), rand.nextInt(3) - rand.nextInt(3), rand.nextInt(4) - rand.nextInt(4)
                                );

            if (worldIn.isAirBlock(blockPos) && World.doesBlockHaveSolidTopSurface(worldIn, blockPos.down()))
            {
                worldIn.setBlockState(blockPos, Blocks.chest.getDefaultState(), 2);
                TileEntity tileEntity = worldIn.getTileEntity(blockPos);

                if (tileEntity instanceof TileEntityChest)
                {
                    WeightedRandomChestContent.generateChestContents(rand, this.chestItems, (TileEntityChest)tileEntity, this.itemsToGenerateInBonusChest);
                }

                BlockPos eastPos = blockPos.east();
                BlockPos westPos = blockPos.west();
                BlockPos northPos = blockPos.north();
                BlockPos southPos = blockPos.south();

                if (worldIn.isAirBlock(westPos) && World.doesBlockHaveSolidTopSurface(worldIn, westPos.down()))
                {
                    worldIn.setBlockState(westPos, Blocks.torch.getDefaultState(), 2);
                }

                if (worldIn.isAirBlock(eastPos) && World.doesBlockHaveSolidTopSurface(worldIn, eastPos.down()))
                {
                    worldIn.setBlockState(eastPos, Blocks.torch.getDefaultState(), 2);
                }

                if (worldIn.isAirBlock(northPos) && World.doesBlockHaveSolidTopSurface(worldIn, northPos.down()))
                {
                    worldIn.setBlockState(northPos, Blocks.torch.getDefaultState(), 2);
                }

                if (worldIn.isAirBlock(southPos) && World.doesBlockHaveSolidTopSurface(worldIn, southPos.down()))
                {
                    worldIn.setBlockState(southPos, Blocks.torch.getDefaultState(), 2);
                }

                return true;
            }
        }

        return false;
    }
}
