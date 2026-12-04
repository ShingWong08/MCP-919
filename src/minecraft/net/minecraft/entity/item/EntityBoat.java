package net.minecraft.entity.item;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityBoat extends Entity
{
    private boolean isBoatEmpty = true;
    private double speedMultiplier = 0.07;
    private int boatPosRotationIncrements;
    private double boatX;
    private double boatY;
    private double boatZ;
    private double boatYaw;
    private double boatPitch;
    private double velocityX;
    private double velocityY;
    private double velocityZ;

    public EntityBoat(World worldIn)
    {
        super(worldIn);
        this.preventEntitySpawning = true;
        this.setSize(1.5F, 0.6F);
    }

    @Override
    protected boolean canTriggerWalking()
    {
        return false;
    }

    @Override
    protected void entityInit()
    {
        this.dataWatcher.addObject(17, new Integer(0));
        this.dataWatcher.addObject(18, new Integer(1));
        this.dataWatcher.addObject(19, new Float(0.0F));
    }

    @Override
    public AxisAlignedBB getCollisionBox(Entity entityIn)
    {
        return entityIn.getEntityBoundingBox();
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox()
    {
        return this.getEntityBoundingBox();
    }

    @Override
    public boolean canBePushed()
    {
        return true;
    }

    public EntityBoat(World worldIn, double x, double y, double z)
    {
        this(worldIn);
        this.setPosition(x, y, z);
        this.motionX = 0.0;
        this.motionY = 0.0;
        this.motionZ = 0.0;
        this.prevPosX = x;
        this.prevPosY = y;
        this.prevPosZ = z;
    }

    @Override
    public double getMountedYOffset()
    {
        return -0.3;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.isEntityInvulnerable(source))
        {
            return false;
        }

        if (!this.worldObj.isRemote && !this.isDead)
        {
            if (this.riddenByEntity != null && this.riddenByEntity == source.getEntity() && source instanceof EntityDamageSourceIndirect)
            {
                return false;
            }

            this.setForwardDirection(-this.getForwardDirection());
            this.setTimeSinceHit(10);
            this.setDamageTaken(this.getDamageTaken() + amount * 10.0F);
            this.setBeenAttacked();
            boolean isCreativeAttacker = source.getEntity() instanceof EntityPlayer && ((EntityPlayer)source.getEntity()).capabilities.isCreativeMode;

            if (isCreativeAttacker || this.getDamageTaken() > 40.0F)
            {
                if (this.riddenByEntity != null)
                {
                    this.riddenByEntity.mountEntity(this);
                }

                if (!isCreativeAttacker && this.worldObj.getGameRules().getBoolean("doEntityDrops"))
                {
                    this.dropItemWithOffset(Items.boat, 1, 0.0F);
                }

                this.setDead();
            }

            return true;
        }
        else
        {
            return true;
        }
    }

    @Override
    public void performHurtAnimation()
    {
        this.setForwardDirection(-this.getForwardDirection());
        this.setTimeSinceHit(10);
        this.setDamageTaken(this.getDamageTaken() * 11.0F);
    }

    @Override
    public boolean canBeCollidedWith()
    {
        return !this.isDead;
    }

    @Override
    public void setPositionAndRotation2(
        double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport
    )
    {
        if (teleport && this.riddenByEntity != null)
        {
            this.prevPosX = this.posX = x;
            this.prevPosY = this.posY = y;
            this.prevPosZ = this.posZ = z;
            this.rotationYaw = yaw;
            this.rotationPitch = pitch;
            this.boatPosRotationIncrements = 0;
            this.setPosition(x, y, z);
            this.motionX = this.velocityX = 0.0;
            this.motionY = this.velocityY = 0.0;
            this.motionZ = this.velocityZ = 0.0;
        }
        else
        {
            if (this.isBoatEmpty)
            {
                this.boatPosRotationIncrements = posRotationIncrements + 5;
            }
            else
            {
                double deltaX = x - this.posX;
                double deltaY = y - this.posY;
                double deltaZ = z - this.posZ;
                double distanceSq = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;

                if (!(distanceSq > 1.0))
                {
                    return;
                }

                this.boatPosRotationIncrements = 3;
            }

            this.boatX = x;
            this.boatY = y;
            this.boatZ = z;
            this.boatYaw = yaw;
            this.boatPitch = pitch;
            this.motionX = this.velocityX;
            this.motionY = this.velocityY;
            this.motionZ = this.velocityZ;
        }
    }

    @Override
    public void setVelocity(double x, double y, double z)
    {
        this.velocityX = this.motionX = x;
        this.velocityY = this.motionY = y;
        this.velocityZ = this.motionZ = z;
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (this.getTimeSinceHit() > 0)
        {
            this.setTimeSinceHit(this.getTimeSinceHit() - 1);
        }

        if (this.getDamageTaken() > 0.0F)
        {
            this.setDamageTaken(this.getDamageTaken() - 1.0F);
        }

        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        int sliceCount = 5;
        double submergedFraction = 0.0;

        for (int index = 0; index < sliceCount; index++)
        {
            double sliceMinY = this.getEntityBoundingBox().minY + (this.getEntityBoundingBox().maxY - this.getEntityBoundingBox().minY) * (index + 0) / sliceCount - 0.125;
            double sliceMaxY = this.getEntityBoundingBox().minY + (this.getEntityBoundingBox().maxY - this.getEntityBoundingBox().minY) * (index + 1) / sliceCount - 0.125;
            AxisAlignedBB axisAlignedBB = new AxisAlignedBB(
                this.getEntityBoundingBox().minX,
                sliceMinY,
                this.getEntityBoundingBox().minZ,
                this.getEntityBoundingBox().maxX,
                sliceMaxY,
                this.getEntityBoundingBox().maxZ
            );

            if (this.worldObj.isAABBInMaterial(axisAlignedBB, Material.water))
            {
                submergedFraction += 1.0 / sliceCount;
            }
        }

        double initialHorizontalSpeed = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);

        if (initialHorizontalSpeed > 0.2975)
        {
            double yawCos = Math.cos(this.rotationYaw * Math.PI / 180.0);
            double yawSin = Math.sin(this.rotationYaw * Math.PI / 180.0);

            for (int splashIndex = 0; splashIndex < 1.0 + initialHorizontalSpeed * 60.0; splashIndex++)
            {
                double lengthwiseOffset = this.rand.nextFloat() * 2.0F - 1.0F;
                double sidewaysOffset = (this.rand.nextInt(2) * 2 - 1) * 0.7;

                if (this.rand.nextBoolean())
                {
                    double xCoord = this.posX - yawCos * lengthwiseOffset * 0.8 + yawSin * sidewaysOffset;
                    double zCoord = this.posZ - yawSin * lengthwiseOffset * 0.8 - yawCos * sidewaysOffset;
                    this.worldObj
                    .spawnParticle(EnumParticleTypes.WATER_SPLASH, xCoord, this.posY - 0.125, zCoord, this.motionX, this.motionY, this.motionZ);
                }
                else
                {
                    double endSplashX = this.posX + yawCos + yawSin * lengthwiseOffset * 0.7;
                    double endSplashZ = this.posZ + yawSin - yawCos * lengthwiseOffset * 0.7;
                    this.worldObj
                    .spawnParticle(
                        EnumParticleTypes.WATER_SPLASH, endSplashX, this.posY - 0.125, endSplashZ, this.motionX, this.motionY, this.motionZ
                    );
                }
            }
        }

        if (this.worldObj.isRemote && this.isBoatEmpty)
        {
            if (this.boatPosRotationIncrements > 0)
            {
                double x = this.posX + (this.boatX - this.posX) / this.boatPosRotationIncrements;
                double y = this.posY + (this.boatY - this.posY) / this.boatPosRotationIncrements;
                double z = this.posZ + (this.boatZ - this.posZ) / this.boatPosRotationIncrements;
                double yawDifference = MathHelper.wrapAngleTo180_double(this.boatYaw - this.rotationYaw);
                this.rotationYaw = (float)(this.rotationYaw + yawDifference / this.boatPosRotationIncrements);
                this.rotationPitch = (float)(this.rotationPitch + (this.boatPitch - this.rotationPitch) / this.boatPosRotationIncrements);
                this.boatPosRotationIncrements--;
                this.setPosition(x, y, z);
                this.setRotation(this.rotationYaw, this.rotationPitch);
            }
            else
            {
                double nextX = this.posX + this.motionX;
                double nextY = this.posY + this.motionY;
                double nextZ = this.posZ + this.motionZ;
                this.setPosition(nextX, nextY, nextZ);

                if (this.onGround)
                {
                    this.motionX *= 0.5;
                    this.motionY *= 0.5;
                    this.motionZ *= 0.5;
                }

                this.motionX *= 0.99F;
                this.motionY *= 0.95F;
                this.motionZ *= 0.99F;
            }
        }
        else
        {
            if (submergedFraction < 1.0)
            {
                double buoyancyFactor = submergedFraction * 2.0 - 1.0;
                this.motionY += 0.04F * buoyancyFactor;
            }
            else
            {
                if (this.motionY < 0.0)
                {
                    this.motionY /= 2.0;
                }

                this.motionY += 0.007F;
            }

            if (this.riddenByEntity instanceof EntityLivingBase)
            {
                EntityLivingBase entityLivingBase = (EntityLivingBase)this.riddenByEntity;
                float moveYaw = this.riddenByEntity.rotationYaw + -entityLivingBase.moveStrafing * 90.0F;
                this.motionX = this.motionX + -Math.sin(moveYaw * (float) Math.PI / 180.0F) * this.speedMultiplier * entityLivingBase.moveForward * 0.05F;
                this.motionZ = this.motionZ + Math.cos(moveYaw * (float) Math.PI / 180.0F) * this.speedMultiplier * entityLivingBase.moveForward * 0.05F;
            }

            double horizontalSpeed = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);

            if (horizontalSpeed > 0.35)
            {
                double speedScale = 0.35 / horizontalSpeed;
                this.motionX *= speedScale;
                this.motionZ *= speedScale;
                horizontalSpeed = 0.35;
            }

            if (horizontalSpeed > initialHorizontalSpeed && this.speedMultiplier < 0.35)
            {
                this.speedMultiplier = this.speedMultiplier + (0.35 - this.speedMultiplier) / 35.0;

                if (this.speedMultiplier > 0.35)
                {
                    this.speedMultiplier = 0.35;
                }
            }
            else
            {
                this.speedMultiplier = this.speedMultiplier - (this.speedMultiplier - 0.07) / 35.0;

                if (this.speedMultiplier < 0.07)
                {
                    this.speedMultiplier = 0.07;
                }
            }

            for (int cornerIndex = 0; cornerIndex < 4; cornerIndex++)
            {
                int cornerX = MathHelper.floor_double(this.posX + (cornerIndex % 2 - 0.5) * 0.8);
                int cornerZ = MathHelper.floor_double(this.posZ + (cornerIndex / 2 - 0.5) * 0.8);

                for (int heightOffset = 0; heightOffset < 2; heightOffset++)
                {
                    int blockY = MathHelper.floor_double(this.posY) + heightOffset;
                    BlockPos blockPos = new BlockPos(cornerX, blockY, cornerZ);
                    Block block = this.worldObj.getBlockState(blockPos).getBlock();

                    if (block == Blocks.snow_layer)
                    {
                        this.worldObj.setBlockToAir(blockPos);
                        this.isCollidedHorizontally = false;
                    }
                    else if (block == Blocks.waterlily)
                    {
                        this.worldObj.destroyBlock(blockPos, true);
                        this.isCollidedHorizontally = false;
                    }
                }
            }

            if (this.onGround)
            {
                this.motionX *= 0.5;
                this.motionY *= 0.5;
                this.motionZ *= 0.5;
            }

            this.moveEntity(this.motionX, this.motionY, this.motionZ);

            if (!this.isCollidedHorizontally || !(initialHorizontalSpeed > 0.2975))
            {
                this.motionX *= 0.99F;
                this.motionY *= 0.95F;
                this.motionZ *= 0.99F;
            }
            else if (!this.worldObj.isRemote && !this.isDead)
            {
                this.setDead();

                if (this.worldObj.getGameRules().getBoolean("doEntityDrops"))
                {
                    for (int plankIndex = 0; plankIndex < 3; plankIndex++)
                    {
                        this.dropItemWithOffset(Item.getItemFromBlock(Blocks.planks), 1, 0.0F);
                    }

                    for (int stickIndex = 0; stickIndex < 2; stickIndex++)
                    {
                        this.dropItemWithOffset(Items.stick, 1, 0.0F);
                    }
                }
            }

            this.rotationPitch = 0.0F;
            double rotationYaw = this.rotationYaw;
            double deltaX = this.prevPosX - this.posX;
            double deltaZ = this.prevPosZ - this.posZ;

            if (deltaX * deltaX + deltaZ * deltaZ > 0.001)
            {
                rotationYaw = (float)(MathHelper.atan2(deltaZ, deltaX) * 180.0 / Math.PI);
            }

            double yawChange = MathHelper.wrapAngleTo180_double(rotationYaw - this.rotationYaw);

            if (yawChange > 20.0)
            {
                yawChange = 20.0;
            }

            if (yawChange < -20.0)
            {
                yawChange = -20.0;
            }

            this.rotationYaw = (float)(this.rotationYaw + yawChange);
            this.setRotation(this.rotationYaw, this.rotationPitch);

            if (!this.worldObj.isRemote)
            {
                List<Entity> entities = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.getEntityBoundingBox().expand(0.2F, 0.0, 0.2F));

                if (entities != null && !entities.isEmpty())
                {
                    for (int entityIndex = 0; entityIndex < entities.size(); entityIndex++)
                    {
                        Entity entity = entities.get(entityIndex);

                        if (entity != this.riddenByEntity && entity.canBePushed() && entity instanceof EntityBoat)
                        {
                            entity.applyEntityCollision(this);
                        }
                    }
                }

                if (this.riddenByEntity != null && this.riddenByEntity.isDead)
                {
                    this.riddenByEntity = null;
                }
            }
        }
    }

    @Override
    public void updateRiderPosition()
    {
        if (this.riddenByEntity != null)
        {
            double riderOffsetX = Math.cos(this.rotationYaw * Math.PI / 180.0) * 0.4;
            double riderOffsetZ = Math.sin(this.rotationYaw * Math.PI / 180.0) * 0.4;
            this.riddenByEntity
            .setPosition(this.posX + riderOffsetX, this.posY + this.getMountedYOffset() + this.riddenByEntity.getYOffset(), this.posZ + riderOffsetZ);
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tagCompound)
    {
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tagCompund)
    {
    }

    @Override
    public boolean interactFirst(EntityPlayer playerIn)
    {
        if (this.riddenByEntity != null && this.riddenByEntity instanceof EntityPlayer && this.riddenByEntity != playerIn)
        {
            return true;
        }

        if (!this.worldObj.isRemote)
        {
            playerIn.mountEntity(this);
        }

        return true;
    }

    @Override
    protected void updateFallState(double y, boolean onGroundIn, Block blockIn, BlockPos pos)
    {
        if (onGroundIn)
        {
            if (this.fallDistance > 3.0F)
            {
                this.fall(this.fallDistance, 1.0F);

                if (!this.worldObj.isRemote && !this.isDead)
                {
                    this.setDead();

                    if (this.worldObj.getGameRules().getBoolean("doEntityDrops"))
                    {
                        for (int index = 0; index < 3; index++)
                        {
                            this.dropItemWithOffset(Item.getItemFromBlock(Blocks.planks), 1, 0.0F);
                        }

                        for (int stickIndex = 0; stickIndex < 2; stickIndex++)
                        {
                            this.dropItemWithOffset(Items.stick, 1, 0.0F);
                        }
                    }
                }

                this.fallDistance = 0.0F;
            }
        }
        else if (this.worldObj.getBlockState(new BlockPos(this).down()).getBlock().getMaterial() != Material.water
                 && y < 0.0)
        {
            this.fallDistance = (float)(this.fallDistance - y);
        }
    }

    public void setDamageTaken(float damageTaken)
    {
        this.dataWatcher.updateObject(19, damageTaken);
    }

    public float getDamageTaken()
    {
        return this.dataWatcher.getWatchableObjectFloat(19);
    }

    public void setTimeSinceHit(int timeSinceHit)
    {
        this.dataWatcher.updateObject(17, timeSinceHit);
    }

    public int getTimeSinceHit()
    {
        return this.dataWatcher.getWatchableObjectInt(17);
    }

    public void setForwardDirection(int forwardDirection)
    {
        this.dataWatcher.updateObject(18, forwardDirection);
    }

    public int getForwardDirection()
    {
        return this.dataWatcher.getWatchableObjectInt(18);
    }

    public void setIsBoatEmpty(boolean isBoatEmpty)
    {
        this.isBoatEmpty = isBoatEmpty;
    }
}
