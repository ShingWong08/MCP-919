package net.minecraft.item;

import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.stats.StatList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class ItemBoat extends Item
{
    public ItemBoat()
    {
        this.maxStackSize = 1;
        this.setCreativeTab(CreativeTabs.tabTransport);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack itemStackIn, World worldIn, EntityPlayer playerIn)
    {
        float partialTicks = 1.0F;
        float pitch = playerIn.prevRotationPitch + (playerIn.rotationPitch - playerIn.prevRotationPitch) * partialTicks;
        float yaw = playerIn.prevRotationYaw + (playerIn.rotationYaw - playerIn.prevRotationYaw) * partialTicks;
        double x = playerIn.prevPosX + (playerIn.posX - playerIn.prevPosX) * partialTicks;
        double y = playerIn.prevPosY + (playerIn.posY - playerIn.prevPosY) * partialTicks + playerIn.getEyeHeight();
        double z = playerIn.prevPosZ + (playerIn.posZ - playerIn.prevPosZ) * partialTicks;
        Vec3 vec3 = new Vec3(x, y, z);
        float yawCos = MathHelper.cos(-yaw * (float)(Math.PI / 180.0) - (float) Math.PI);
        float yawSin = MathHelper.sin(-yaw * (float)(Math.PI / 180.0) - (float) Math.PI);
        float horizontalScale = -MathHelper.cos(-pitch * (float)(Math.PI / 180.0));
        float pitchSin = MathHelper.sin(-pitch * (float)(Math.PI / 180.0));
        float lookX = yawSin * horizontalScale;
        float lookY = pitchSin;
        float lookZ = yawCos * horizontalScale;
        double reachDistance = 5.0;
        Vec3 vec31 = vec3.addVector(lookX * reachDistance, lookY * reachDistance, lookZ * reachDistance);
        MovingObjectPosition movingObjectPosition = worldIn.rayTraceBlocks(vec3, vec31, true);

        if (movingObjectPosition == null)
        {
            return itemStackIn;
        }

        Vec3 vec32 = playerIn.getLook(partialTicks);
        boolean isEyeInsideEntity = false;
        float searchExpansion = 1.0F;
        List<Entity> entities = worldIn.getEntitiesWithinAABBExcludingEntity(
                                playerIn,
                                playerIn.getEntityBoundingBox().addCoord(vec32.xCoord * reachDistance, vec32.yCoord * reachDistance, vec32.zCoord * reachDistance).expand(searchExpansion, searchExpansion, searchExpansion)
                            );

        for (int index = 0; index < entities.size(); index++)
        {
            Entity entity = entities.get(index);

            if (entity.canBeCollidedWith())
            {
                float collisionBorderSize = entity.getCollisionBorderSize();
                AxisAlignedBB axisAlignedBB = entity.getEntityBoundingBox().expand(collisionBorderSize, collisionBorderSize, collisionBorderSize);

                if (axisAlignedBB.isVecInside(vec3))
                {
                    isEyeInsideEntity = true;
                }
            }
        }

        if (isEyeInsideEntity)
        {
            return itemStackIn;
        }

        if (movingObjectPosition.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)
        {
            BlockPos blockPos = movingObjectPosition.getBlockPos();

            if (worldIn.getBlockState(blockPos).getBlock() == Blocks.snow_layer)
            {
                blockPos = blockPos.down();
            }

            EntityBoat entityBoat = new EntityBoat(worldIn, blockPos.getX() + 0.5F, blockPos.getY() + 1.0F, blockPos.getZ() + 0.5F);
            entityBoat.rotationYaw = ((MathHelper.floor_double(playerIn.rotationYaw * 4.0F / 360.0F + 0.5) & 3) - 1) * 90;

            if (!worldIn.getCollidingBoundingBoxes(entityBoat, entityBoat.getEntityBoundingBox().expand(-0.1, -0.1, -0.1)).isEmpty())
            {
                return itemStackIn;
            }

            if (!worldIn.isRemote)
            {
                worldIn.spawnEntityInWorld(entityBoat);
            }

            if (!playerIn.capabilities.isCreativeMode)
            {
                itemStackIn.stackSize--;
            }

            playerIn.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(this)]);
        }

        return itemStackIn;
    }
}
