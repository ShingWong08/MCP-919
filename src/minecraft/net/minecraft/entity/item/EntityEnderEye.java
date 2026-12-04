package net.minecraft.entity.item;

import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityEnderEye extends Entity
{
    private double targetX;
    private double targetY;
    private double targetZ;
    private int despawnTimer;
    private boolean shatterOrDrop;

    public EntityEnderEye(World worldIn)
    {
        super(worldIn);
        this.setSize(0.25F, 0.25F);
    }

    @Override
    protected void entityInit()
    {
    }

    @Override
    public boolean isInRangeToRenderDist(double distance)
    {
        double maxDistance = this.getEntityBoundingBox().getAverageEdgeLength() * 4.0;

        if (Double.isNaN(maxDistance))
        {
            maxDistance = 4.0;
        }

        maxDistance *= 64.0;
        return distance < maxDistance * maxDistance;
    }

    public EntityEnderEye(World worldIn, double x, double y, double z)
    {
        super(worldIn);
        this.despawnTimer = 0;
        this.setSize(0.25F, 0.25F);
        this.setPosition(x, y, z);
    }

    public void moveTowards(BlockPos pos)
    {
        double x = pos.getX();
        int y = pos.getY();
        double z = pos.getZ();
        double deltaX = x - this.posX;
        double deltaZ = z - this.posZ;
        float horizontalDistance = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ);

        if (horizontalDistance > 12.0F)
        {
            this.targetX = this.posX + deltaX / horizontalDistance * 12.0;
            this.targetZ = this.posZ + deltaZ / horizontalDistance * 12.0;
            this.targetY = this.posY + 8.0;
        }
        else
        {
            this.targetX = x;
            this.targetY = y;
            this.targetZ = z;
        }

        this.despawnTimer = 0;
        this.shatterOrDrop = this.rand.nextInt(5) > 0;
    }

    @Override
    public void setVelocity(double x, double y, double z)
    {
        this.motionX = x;
        this.motionY = y;
        this.motionZ = z;

        if (this.prevRotationPitch == 0.0F && this.prevRotationYaw == 0.0F)
        {
            float horizontalSpeed = MathHelper.sqrt_double(x * x + z * z);
            this.prevRotationYaw = this.rotationYaw = (float)(MathHelper.atan2(x, z) * 180.0 / (float) Math.PI);
            this.prevRotationPitch = this.rotationPitch = (float)(MathHelper.atan2(y, horizontalSpeed) * 180.0 / (float) Math.PI);
        }
    }

    @Override
    public void onUpdate()
    {
        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;
        super.onUpdate();
        this.posX = this.posX + this.motionX;
        this.posY = this.posY + this.motionY;
        this.posZ = this.posZ + this.motionZ;
        float horizontalSpeed = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.rotationYaw = (float)(MathHelper.atan2(this.motionX, this.motionZ) * 180.0 / (float) Math.PI);
        this.rotationPitch = (float)(MathHelper.atan2(this.motionY, horizontalSpeed) * 180.0 / (float) Math.PI);

        while (this.rotationPitch - this.prevRotationPitch < -180.0F)
        {
            this.prevRotationPitch -= 360.0F;
        }

        while (this.rotationPitch - this.prevRotationPitch >= 180.0F)
        {
            this.prevRotationPitch += 360.0F;
        }

        while (this.rotationYaw - this.prevRotationYaw < -180.0F)
        {
            this.prevRotationYaw -= 360.0F;
        }

        while (this.rotationYaw - this.prevRotationYaw >= 180.0F)
        {
            this.prevRotationYaw += 360.0F;
        }

        this.rotationPitch = this.prevRotationPitch + (this.rotationPitch - this.prevRotationPitch) * 0.2F;
        this.rotationYaw = this.prevRotationYaw + (this.rotationYaw - this.prevRotationYaw) * 0.2F;

        if (!this.worldObj.isRemote)
        {
            double targetDeltaX = this.targetX - this.posX;
            double targetDeltaZ = this.targetZ - this.posZ;
            float targetDistance = (float)Math.sqrt(targetDeltaX * targetDeltaX + targetDeltaZ * targetDeltaZ);
            float targetAngle = (float)MathHelper.atan2(targetDeltaZ, targetDeltaX);
            double newHorizontalSpeed = horizontalSpeed + (targetDistance - horizontalSpeed) * 0.0025;

            if (targetDistance < 1.0F)
            {
                newHorizontalSpeed *= 0.8;
                this.motionY *= 0.8;
            }

            this.motionX = Math.cos(targetAngle) * newHorizontalSpeed;
            this.motionZ = Math.sin(targetAngle) * newHorizontalSpeed;

            if (this.posY < this.targetY)
            {
                this.motionY = this.motionY + (1.0 - this.motionY) * 0.015F;
            }
            else
            {
                this.motionY = this.motionY + (-1.0 - this.motionY) * 0.015F;
            }
        }

        float trailOffsetScale = 0.25F;

        if (this.isInWater())
        {
            for (int index = 0; index < 4; index++)
            {
                this.worldObj
                .spawnParticle(
                    EnumParticleTypes.WATER_BUBBLE,
                    this.posX - this.motionX * trailOffsetScale,
                    this.posY - this.motionY * trailOffsetScale,
                    this.posZ - this.motionZ * trailOffsetScale,
                    this.motionX,
                    this.motionY,
                    this.motionZ
                );
            }
        }
        else
        {
            this.worldObj
            .spawnParticle(
                EnumParticleTypes.PORTAL,
                this.posX - this.motionX * trailOffsetScale + this.rand.nextDouble() * 0.6 - 0.3,
                this.posY - this.motionY * trailOffsetScale - 0.5,
                this.posZ - this.motionZ * trailOffsetScale + this.rand.nextDouble() * 0.6 - 0.3,
                this.motionX,
                this.motionY,
                this.motionZ
            );
        }

        if (!this.worldObj.isRemote)
        {
            this.setPosition(this.posX, this.posY, this.posZ);
            this.despawnTimer++;

            if (this.despawnTimer > 80 && !this.worldObj.isRemote)
            {
                this.setDead();

                if (this.shatterOrDrop)
                {
                    this.worldObj
                    .spawnEntityInWorld(
                        new EntityItem(this.worldObj, this.posX, this.posY, this.posZ, new ItemStack(Items.ender_eye))
                    );
                }
                else
                {
                    this.worldObj.playAuxSFX(2003, new BlockPos(this), 0);
                }
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
    }

    @Override
    public float getBrightness(float partialTicks)
    {
        return 1.0F;
    }

    @Override
    public int getBrightnessForRender(float partialTicks)
    {
        return 15728880;
    }

    @Override
    public boolean canAttackWithItem()
    {
        return false;
    }
}
