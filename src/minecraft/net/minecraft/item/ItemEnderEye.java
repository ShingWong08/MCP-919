package net.minecraft.item;

import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityEnderEye;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.stats.StatList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

public class ItemEnderEye extends Item
{
    public ItemEnderEye()
    {
        this.setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public boolean onItemUse(
        ItemStack stack,
        EntityPlayer playerIn,
        World worldIn,
        BlockPos pos,
        EnumFacing side,
        float hitX,
        float hitY,
        float hitZ
    )
    {
        IBlockState blockState = worldIn.getBlockState(pos);

        if (!playerIn.canPlayerEdit(pos.offset(side), side, stack)
                || blockState.getBlock() != Blocks.end_portal_frame
                || blockState.getValue(BlockEndPortalFrame.EYE))
        {
            return false;
        }

        if (worldIn.isRemote)
        {
            return true;
        }

        worldIn.setBlockState(pos, blockState.withProperty(BlockEndPortalFrame.EYE, true), 2);
        worldIn.updateComparatorOutputLevel(pos, Blocks.end_portal_frame);
        stack.stackSize--;

        for (int index = 0; index < 16; index++)
        {
            double xCoord = pos.getX() + (5.0F + itemRand.nextFloat() * 6.0F) / 16.0F;
            double yCoord = pos.getY() + 0.8125F;
            double zCoord = pos.getZ() + (5.0F + itemRand.nextFloat() * 6.0F) / 16.0F;
            double xOffset = 0.0;
            double yOffset = 0.0;
            double zOffset = 0.0;
            worldIn.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, xCoord, yCoord, zCoord, xOffset, yOffset, zOffset);
        }

        EnumFacing value = blockState.getValue(BlockEndPortalFrame.FACING);
        int firstFrameOffset = 0;
        int lastFrameOffset = 0;
        boolean foundFirstFrame = false;
        boolean isPortalComplete = true;
        EnumFacing facing = value.rotateY();

        for (int rowOffset = -2; rowOffset <= 2; rowOffset++)
        {
            BlockPos blockPos = pos.offset(facing, rowOffset);
            IBlockState frameState = worldIn.getBlockState(blockPos);

            if (frameState.getBlock() == Blocks.end_portal_frame)
            {
                if (!frameState.getValue(BlockEndPortalFrame.EYE))
                {
                    isPortalComplete = false;
                    break;
                }

                lastFrameOffset = rowOffset;

                if (!foundFirstFrame)
                {
                    firstFrameOffset = rowOffset;
                    foundFirstFrame = true;
                }
            }
        }

        if (isPortalComplete && lastFrameOffset == firstFrameOffset + 2)
        {
            BlockPos basePos = pos.offset(value, 4);

            for (int farRowOffset = firstFrameOffset; farRowOffset <= lastFrameOffset; farRowOffset++)
            {
                BlockPos farFramePos = basePos.offset(facing, farRowOffset);
                IBlockState farFrameState = worldIn.getBlockState(farFramePos);

                if (farFrameState.getBlock() != Blocks.end_portal_frame || !farFrameState.getValue(BlockEndPortalFrame.EYE))
                {
                    isPortalComplete = false;
                    break;
                }
            }

            for (int sideOffset = firstFrameOffset - 1; sideOffset <= lastFrameOffset + 1; sideOffset += 4)
            {
                basePos = pos.offset(facing, sideOffset);

                for (int sideDepth = 1; sideDepth <= 3; sideDepth++)
                {
                    BlockPos sideFramePos = basePos.offset(value, sideDepth);
                    IBlockState sideFrameState = worldIn.getBlockState(sideFramePos);

                    if (sideFrameState.getBlock() != Blocks.end_portal_frame || !sideFrameState.getValue(BlockEndPortalFrame.EYE))
                    {
                        isPortalComplete = false;
                        break;
                    }
                }
            }

            if (isPortalComplete)
            {
                for (int columnOffset = firstFrameOffset; columnOffset <= lastFrameOffset; columnOffset++)
                {
                    basePos = pos.offset(facing, columnOffset);

                    for (int portalDepth = 1; portalDepth <= 3; portalDepth++)
                    {
                        BlockPos portalPos = basePos.offset(value, portalDepth);
                        worldIn.setBlockState(portalPos, Blocks.end_portal.getDefaultState(), 2);
                    }
                }
            }
        }

        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack itemStackIn, World worldIn, EntityPlayer playerIn)
    {
        MovingObjectPosition movingObjectPosition = this.getMovingObjectPositionFromPlayer(worldIn, playerIn, false);

        if (movingObjectPosition != null
                && movingObjectPosition.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && worldIn.getBlockState(movingObjectPosition.getBlockPos()).getBlock() == Blocks.end_portal_frame)
        {
            return itemStackIn;
        }

        if (!worldIn.isRemote)
        {
            BlockPos strongholdPos = worldIn.getStrongholdPos("Stronghold", new BlockPos(playerIn));

            if (strongholdPos != null)
            {
                EntityEnderEye entityEnderEye = new EntityEnderEye(worldIn, playerIn.posX, playerIn.posY, playerIn.posZ);
                entityEnderEye.moveTowards(strongholdPos);
                worldIn.spawnEntityInWorld(entityEnderEye);
                worldIn.playSoundAtEntity(playerIn, "random.bow", 0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
                worldIn.playAuxSFXAtEntity(null, 1002, new BlockPos(playerIn), 0);

                if (!playerIn.capabilities.isCreativeMode)
                {
                    itemStackIn.stackSize--;
                }

                playerIn.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(this)]);
            }
        }

        return itemStackIn;
    }
}
