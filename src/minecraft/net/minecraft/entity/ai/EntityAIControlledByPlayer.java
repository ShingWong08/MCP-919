package net.minecraft.entity.ai;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.pathfinder.WalkNodeProcessor;

public class EntityAIControlledByPlayer extends EntityAIBase
{
    private final EntityLiving thisEntity;
    private final float maxSpeed;
    private float currentSpeed;
    private boolean speedBoosted;
    private int speedBoostTime;
    private int maxSpeedBoostTime;

    public EntityAIControlledByPlayer(EntityLiving entitylivingIn, float maxspeed)
    {
        this.thisEntity = entitylivingIn;
        this.maxSpeed = maxspeed;
        this.setMutexBits(7);
    }

    @Override
    public void startExecuting()
    {
        this.currentSpeed = 0.0F;
    }

    @Override
    public void resetTask()
    {
        this.speedBoosted = false;
        this.currentSpeed = 0.0F;
    }

    @Override
    public boolean shouldExecute()
    {
        return this.thisEntity.isEntityAlive()
               && this.thisEntity.riddenByEntity != null
               && this.thisEntity.riddenByEntity instanceof EntityPlayer
               && (this.speedBoosted || this.thisEntity.canBeSteered());
    }

    @Override
    public void updateTask()
    {
        EntityPlayer entityPlayer = (EntityPlayer)this.thisEntity.riddenByEntity;
        EntityCreature entityCreature = (EntityCreature)this.thisEntity;
        float yawChange = MathHelper.wrapAngleTo180_float(entityPlayer.rotationYaw - this.thisEntity.rotationYaw) * 0.5F;

        if (yawChange > 5.0F)
        {
            yawChange = 5.0F;
        }

        if (yawChange < -5.0F)
        {
            yawChange = -5.0F;
        }

        this.thisEntity.rotationYaw = MathHelper.wrapAngleTo180_float(this.thisEntity.rotationYaw + yawChange);

        if (this.currentSpeed < this.maxSpeed)
        {
            this.currentSpeed = this.currentSpeed + (this.maxSpeed - this.currentSpeed) * 0.01F;
        }

        if (this.currentSpeed > this.maxSpeed)
        {
            this.currentSpeed = this.maxSpeed;
        }

        int x = MathHelper.floor_double(this.thisEntity.posX);
        int y = MathHelper.floor_double(this.thisEntity.posY);
        int z = MathHelper.floor_double(this.thisEntity.posZ);
        float currentSpeed = this.currentSpeed;

        if (this.speedBoosted)
        {
            if (this.speedBoostTime++ > this.maxSpeedBoostTime)
            {
                this.speedBoosted = false;
            }

            currentSpeed += currentSpeed * 1.15F * MathHelper.sin((float)this.speedBoostTime / this.maxSpeedBoostTime * (float) Math.PI);
        }

        float friction = 0.91F;

        if (this.thisEntity.onGround)
        {
            friction = this.thisEntity
                 .worldObj
                 .getBlockState(new BlockPos(MathHelper.floor_float(x), MathHelper.floor_float(y) - 1, MathHelper.floor_float(z)))
                 .getBlock()
                 .slipperiness
                 * 0.91F;
        }

        float frictionFactor = 0.16277136F / (friction * friction * friction);
        float sinYaw = MathHelper.sin(entityCreature.rotationYaw * (float) Math.PI / 180.0F);
        float cosYaw = MathHelper.cos(entityCreature.rotationYaw * (float) Math.PI / 180.0F);
        float aiMoveSpeed = entityCreature.getAIMoveSpeed() * frictionFactor;
        float speedScale = Math.max(currentSpeed, 1.0F);
        speedScale = aiMoveSpeed / speedScale;
        float scaledSpeed = currentSpeed * speedScale;
        float stepOffsetX = -(scaledSpeed * sinYaw);
        float stepOffsetZ = scaledSpeed * cosYaw;

        if (MathHelper.abs(stepOffsetX) > MathHelper.abs(stepOffsetZ))
        {
            if (stepOffsetX < 0.0F)
            {
                stepOffsetX -= this.thisEntity.width / 2.0F;
            }

            if (stepOffsetX > 0.0F)
            {
                stepOffsetX += this.thisEntity.width / 2.0F;
            }

            stepOffsetZ = 0.0F;
        }
        else
        {
            stepOffsetX = 0.0F;

            if (stepOffsetZ < 0.0F)
            {
                stepOffsetZ -= this.thisEntity.width / 2.0F;
            }

            if (stepOffsetZ > 0.0F)
            {
                stepOffsetZ += this.thisEntity.width / 2.0F;
            }
        }

        int nextBlockX = MathHelper.floor_double(this.thisEntity.posX + stepOffsetX);
        int nextBlockZ = MathHelper.floor_double(this.thisEntity.posZ + stepOffsetZ);
        int sizeX = MathHelper.floor_float(this.thisEntity.width + 1.0F);
        int sizeY = MathHelper.floor_float(this.thisEntity.height + entityPlayer.height + 1.0F);
        int sizeZ = MathHelper.floor_float(this.thisEntity.width + 1.0F);

        if (x != nextBlockX || z != nextBlockZ)
        {
            Block block = this.thisEntity.worldObj.getBlockState(new BlockPos(x, y, z)).getBlock();
            boolean isNotOnStairOrSlab = !this.isStairOrSlab(block)
                           && (
                               block.getMaterial() != Material.air
                               || !this.isStairOrSlab(this.thisEntity.worldObj.getBlockState(new BlockPos(x, y - 1, z)).getBlock())
                           );

            if (isNotOnStairOrSlab
                    && 0 == WalkNodeProcessor.getPassability(this.thisEntity.worldObj, this.thisEntity, nextBlockX, y, nextBlockZ, sizeX, sizeY, sizeZ, false, false, true)
                    && 1 == WalkNodeProcessor.getPassability(this.thisEntity.worldObj, this.thisEntity, x, y + 1, z, sizeX, sizeY, sizeZ, false, false, true)
                    && 1 == WalkNodeProcessor.getPassability(this.thisEntity.worldObj, this.thisEntity, nextBlockX, y + 1, nextBlockZ, sizeX, sizeY, sizeZ, false, false, true))
            {
                entityCreature.getJumpHelper().setJumping();
            }
        }

        if (!entityPlayer.capabilities.isCreativeMode
                && this.currentSpeed >= this.maxSpeed * 0.5F
                && this.thisEntity.getRNG().nextFloat() < 0.006F
                && !this.speedBoosted)
        {
            ItemStack heldItem = entityPlayer.getHeldItem();

            if (heldItem != null && heldItem.getItem() == Items.carrot_on_a_stick)
            {
                heldItem.damageItem(1, entityPlayer);

                if (heldItem.stackSize == 0)
                {
                    ItemStack itemStack = new ItemStack(Items.fishing_rod);
                    itemStack.setTagCompound(heldItem.getTagCompound());
                    entityPlayer.inventory.mainInventory[entityPlayer.inventory.currentItem] = itemStack;
                }
            }
        }

        this.thisEntity.moveEntityWithHeading(0.0F, currentSpeed);
    }

    private boolean isStairOrSlab(Block blockIn)
    {
        return blockIn instanceof BlockStairs || blockIn instanceof BlockSlab;
    }

    public boolean isSpeedBoosted()
    {
        return this.speedBoosted;
    }

    public void boostSpeed()
    {
        this.speedBoosted = true;
        this.speedBoostTime = 0;
        this.maxSpeedBoostTime = this.thisEntity.getRNG().nextInt(841) + 140;
    }

    public boolean isControlledByPlayer()
    {
        return !this.isSpeedBoosted() && this.currentSpeed > this.maxSpeed * 0.3F;
    }
}
