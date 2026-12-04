package net.minecraft.entity.projectile;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S2BPacketChangeGameState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class EntityArrow extends Entity implements IProjectile
{
    private int xTile = -1;
    private int yTile = -1;
    private int zTile = -1;
    private Block inTile;
    private int inData;
    private boolean inGround;
    public int canBePickedUp;
    public int arrowShake;
    public Entity shootingEntity;
    private int ticksInGround;
    private int ticksInAir;
    private double damage = 2.0;
    private int knockbackStrength;

    public EntityArrow(World worldIn)
    {
        super(worldIn);
        this.renderDistanceWeight = 10.0;
        this.setSize(0.5F, 0.5F);
    }

    public EntityArrow(World worldIn, double x, double y, double z)
    {
        super(worldIn);
        this.renderDistanceWeight = 10.0;
        this.setSize(0.5F, 0.5F);
        this.setPosition(x, y, z);
    }

    public EntityArrow(World worldIn, EntityLivingBase shooter, EntityLivingBase target, float velocity, float innacuracy)
    {
        super(worldIn);
        this.renderDistanceWeight = 10.0;
        this.shootingEntity = shooter;

        if (shooter instanceof EntityPlayer)
        {
            this.canBePickedUp = 1;
        }

        this.posY = shooter.posY + shooter.getEyeHeight() - 0.1F;
        double x = target.posX - shooter.posX;
        double deltaY = target.getEntityBoundingBox().minY + target.height / 3.0F - this.posY;
        double z = target.posZ - shooter.posZ;
        double horizontalDistance = MathHelper.sqrt_double(x * x + z * z);

        if (!(horizontalDistance < 1.0E-7))
        {
            float yaw = (float)(MathHelper.atan2(z, x) * 180.0 / (float) Math.PI) - 90.0F;
            float pitch = (float)(-(MathHelper.atan2(deltaY, horizontalDistance) * 180.0 / (float) Math.PI));
            double directionX = x / horizontalDistance;
            double directionZ = z / horizontalDistance;
            this.setLocationAndAngles(shooter.posX + directionX, this.posY, shooter.posZ + directionZ, yaw, pitch);
            float arcHeightOffset = (float)(horizontalDistance * 0.2F);
            this.setThrowableHeading(x, deltaY + arcHeightOffset, z, velocity, innacuracy);
        }
    }

    public EntityArrow(World worldIn, EntityLivingBase shooter, float velocity)
    {
        super(worldIn);
        this.renderDistanceWeight = 10.0;
        this.shootingEntity = shooter;

        if (shooter instanceof EntityPlayer)
        {
            this.canBePickedUp = 1;
        }

        this.setSize(0.5F, 0.5F);
        this.setLocationAndAngles(
            shooter.posX,
            shooter.posY + shooter.getEyeHeight(),
            shooter.posZ,
            shooter.rotationYaw,
            shooter.rotationPitch
        );
        this.posX = this.posX - MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F;
        this.posY -= 0.1F;
        this.posZ = this.posZ - MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F;
        this.setPosition(this.posX, this.posY, this.posZ);
        this.motionX = -MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI)
                             * MathHelper.cos(this.rotationPitch / 180.0F * (float) Math.PI);
        this.motionZ = MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI)
                             * MathHelper.cos(this.rotationPitch / 180.0F * (float) Math.PI);
        this.motionY = -MathHelper.sin(this.rotationPitch / 180.0F * (float) Math.PI);
        this.setThrowableHeading(this.motionX, this.motionY, this.motionZ, velocity * 1.5F, 1.0F);
    }

    @Override
    protected void entityInit()
    {
        this.dataWatcher.addObject(16, (byte)0);
    }

    @Override
    public void setThrowableHeading(double x, double y, double z, float velocity, float inaccuracy)
    {
        float vectorLength = MathHelper.sqrt_double(x * x + y * y + z * z);
        x /= vectorLength;
        y /= vectorLength;
        z /= vectorLength;
        x += this.rand.nextGaussian() * (this.rand.nextBoolean() ? -1 : 1) * 0.0075F * inaccuracy;
        y += this.rand.nextGaussian() * (this.rand.nextBoolean() ? -1 : 1) * 0.0075F * inaccuracy;
        z += this.rand.nextGaussian() * (this.rand.nextBoolean() ? -1 : 1) * 0.0075F * inaccuracy;
        x *= velocity;
        y *= velocity;
        z *= velocity;
        this.motionX = x;
        this.motionY = y;
        this.motionZ = z;
        float horizontalSpeed = MathHelper.sqrt_double(x * x + z * z);
        this.prevRotationYaw = this.rotationYaw = (float)(MathHelper.atan2(x, z) * 180.0 / (float) Math.PI);
        this.prevRotationPitch = this.rotationPitch = (float)(MathHelper.atan2(y, horizontalSpeed) * 180.0 / (float) Math.PI);
        this.ticksInGround = 0;
    }

    @Override
    public void setPositionAndRotation2(
        double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport
    )
    {
        this.setPosition(x, y, z);
        this.setRotation(yaw, pitch);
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
            this.prevRotationPitch = this.rotationPitch;
            this.prevRotationYaw = this.rotationYaw;
            this.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, this.rotationPitch);
            this.ticksInGround = 0;
        }
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (this.prevRotationPitch == 0.0F && this.prevRotationYaw == 0.0F)
        {
            float initialHorizontalSpeed = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
            this.prevRotationYaw = this.rotationYaw = (float)(MathHelper.atan2(this.motionX, this.motionZ) * 180.0 / (float) Math.PI);
            this.prevRotationPitch = this.rotationPitch = (float)(MathHelper.atan2(this.motionY, initialHorizontalSpeed) * 180.0 / (float) Math.PI);
        }

        BlockPos blockPos = new BlockPos(this.xTile, this.yTile, this.zTile);
        IBlockState blockState = this.worldObj.getBlockState(blockPos);
        Block block = blockState.getBlock();

        if (block.getMaterial() != Material.air)
        {
            block.setBlockBoundsBasedOnState(this.worldObj, blockPos);
            AxisAlignedBB collisionBoundingBox = block.getCollisionBoundingBox(this.worldObj, blockPos, blockState);

            if (collisionBoundingBox != null && collisionBoundingBox.isVecInside(new Vec3(this.posX, this.posY, this.posZ)))
            {
                this.inGround = true;
            }
        }

        if (this.arrowShake > 0)
        {
            this.arrowShake--;
        }

        if (this.inGround)
        {
            int meta = block.getMetaFromState(blockState);

            if (block == this.inTile && meta == this.inData)
            {
                this.ticksInGround++;

                if (this.ticksInGround >= 1200)
                {
                    this.setDead();
                }
            }
            else
            {
                this.inGround = false;
                this.motionX = this.motionX * (this.rand.nextFloat() * 0.2F);
                this.motionY = this.motionY * (this.rand.nextFloat() * 0.2F);
                this.motionZ = this.motionZ * (this.rand.nextFloat() * 0.2F);
                this.ticksInGround = 0;
                this.ticksInAir = 0;
            }
        }
        else
        {
            this.ticksInAir++;
            Vec3 vec31 = new Vec3(this.posX, this.posY, this.posZ);
            Vec3 vec3 = new Vec3(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
            MovingObjectPosition movingObjectPosition = this.worldObj.rayTraceBlocks(vec31, vec3, false, true, false);
            vec31 = new Vec3(this.posX, this.posY, this.posZ);
            vec3 = new Vec3(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);

            if (movingObjectPosition != null)
            {
                vec3 = new Vec3(
                    movingObjectPosition.hitVec.xCoord,
                    movingObjectPosition.hitVec.yCoord,
                    movingObjectPosition.hitVec.zCoord
                );
            }

            Entity entity = null;
            List<Entity> entities = this.worldObj
                                .getEntitiesWithinAABBExcludingEntity(this, this.getEntityBoundingBox().addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0, 1.0, 1.0));
            double nearestHitDistanceSq = 0.0;

            for (int index = 0; index < entities.size(); index++)
            {
                Entity candidateEntity = entities.get(index);

                if (candidateEntity.canBeCollidedWith() && (candidateEntity != this.shootingEntity || this.ticksInAir >= 5))
                {
                    float x = 0.3F;
                    AxisAlignedBB axisAlignedBB = candidateEntity.getEntityBoundingBox().expand(x, x, x);
                    MovingObjectPosition entityIntercept = axisAlignedBB.calculateIntercept(vec31, vec3);

                    if (entityIntercept != null)
                    {
                        double hitDistanceSq = vec31.squareDistanceTo(entityIntercept.hitVec);

                        if (hitDistanceSq < nearestHitDistanceSq || nearestHitDistanceSq == 0.0)
                        {
                            entity = candidateEntity;
                            nearestHitDistanceSq = hitDistanceSq;
                        }
                    }
                }
            }

            if (entity != null)
            {
                movingObjectPosition = new MovingObjectPosition(entity);
            }

            if (movingObjectPosition != null && movingObjectPosition.entityHit != null && movingObjectPosition.entityHit instanceof EntityPlayer)
            {
                EntityPlayer entityPlayer = (EntityPlayer)movingObjectPosition.entityHit;

                if (entityPlayer.capabilities.disableDamage
                        || this.shootingEntity instanceof EntityPlayer && !((EntityPlayer)this.shootingEntity).canAttackPlayer(entityPlayer))
                {
                    movingObjectPosition = null;
                }
            }

            if (movingObjectPosition != null)
            {
                if (movingObjectPosition.entityHit != null)
                {
                    float velocityMagnitude = MathHelper.sqrt_double(
                                   this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ
                               );
                    int amount = MathHelper.ceiling_double_int(velocityMagnitude * this.damage);

                    if (this.getIsCritical())
                    {
                        amount += this.rand.nextInt(amount / 2 + 2);
                    }

                    DamageSource damageSource;

                    if (this.shootingEntity == null)
                    {
                        damageSource = DamageSource.causeArrowDamage(this, this);
                    }
                    else
                    {
                        damageSource = DamageSource.causeArrowDamage(this, this.shootingEntity);
                    }

                    if (this.isBurning() && !(movingObjectPosition.entityHit instanceof EntityEnderman))
                    {
                        movingObjectPosition.entityHit.setFire(5);
                    }

                    if (movingObjectPosition.entityHit.attackEntityFrom(damageSource, amount))
                    {
                        if (movingObjectPosition.entityHit instanceof EntityLivingBase)
                        {
                            EntityLivingBase entityLivingBase = (EntityLivingBase)movingObjectPosition.entityHit;

                            if (!this.worldObj.isRemote)
                            {
                                entityLivingBase.setArrowCountInEntity(entityLivingBase.getArrowCountInEntity() + 1);
                            }

                            if (this.knockbackStrength > 0)
                            {
                                float knockbackHorizontalSpeed = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);

                                if (knockbackHorizontalSpeed > 0.0F)
                                {
                                    movingObjectPosition.entityHit
                                    .addVelocity(this.motionX * this.knockbackStrength * 0.6F / knockbackHorizontalSpeed, 0.1, this.motionZ * this.knockbackStrength * 0.6F / knockbackHorizontalSpeed);
                                }
                            }

                            if (this.shootingEntity instanceof EntityLivingBase)
                            {
                                EnchantmentHelper.applyThornEnchantments(entityLivingBase, this.shootingEntity);
                                EnchantmentHelper.applyArthropodEnchantments((EntityLivingBase)this.shootingEntity, entityLivingBase);
                            }

                            if (this.shootingEntity != null
                                    && movingObjectPosition.entityHit != this.shootingEntity
                                    && movingObjectPosition.entityHit instanceof EntityPlayer
                                    && this.shootingEntity instanceof EntityPlayerMP)
                            {
                                ((EntityPlayerMP)this.shootingEntity).playerNetServerHandler.sendPacket(new S2BPacketChangeGameState(6, 0.0F));
                            }
                        }

                        this.playSound("random.bowhit", 1.0F, 1.2F / (this.rand.nextFloat() * 0.2F + 0.9F));

                        if (!(movingObjectPosition.entityHit instanceof EntityEnderman))
                        {
                            this.setDead();
                        }
                    }
                    else
                    {
                        this.motionX *= -0.1F;
                        this.motionY *= -0.1F;
                        this.motionZ *= -0.1F;
                        this.rotationYaw += 180.0F;
                        this.prevRotationYaw += 180.0F;
                        this.ticksInAir = 0;
                    }
                }
                else
                {
                    BlockPos hitBlockPos = movingObjectPosition.getBlockPos();
                    this.xTile = hitBlockPos.getX();
                    this.yTile = hitBlockPos.getY();
                    this.zTile = hitBlockPos.getZ();
                    IBlockState hitBlockState = this.worldObj.getBlockState(hitBlockPos);
                    this.inTile = hitBlockState.getBlock();
                    this.inData = this.inTile.getMetaFromState(hitBlockState);
                    this.motionX = (float)(movingObjectPosition.hitVec.xCoord - this.posX);
                    this.motionY = (float)(movingObjectPosition.hitVec.yCoord - this.posY);
                    this.motionZ = (float)(movingObjectPosition.hitVec.zCoord - this.posZ);
                    float motionLength = MathHelper.sqrt_double(
                                   this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ
                               );
                    this.posX = this.posX - this.motionX / motionLength * 0.05F;
                    this.posY = this.posY - this.motionY / motionLength * 0.05F;
                    this.posZ = this.posZ - this.motionZ / motionLength * 0.05F;
                    this.playSound("random.bowhit", 1.0F, 1.2F / (this.rand.nextFloat() * 0.2F + 0.9F));
                    this.inGround = true;
                    this.arrowShake = 7;
                    this.setIsCritical(false);

                    if (this.inTile.getMaterial() != Material.air)
                    {
                        this.inTile.onEntityCollidedWithBlock(this.worldObj, hitBlockPos, hitBlockState, this);
                    }
                }
            }

            if (this.getIsCritical())
            {
                for (int critParticleIndex = 0; critParticleIndex < 4; critParticleIndex++)
                {
                    this.worldObj
                    .spawnParticle(
                        EnumParticleTypes.CRIT,
                        this.posX + this.motionX * critParticleIndex / 4.0,
                        this.posY + this.motionY * critParticleIndex / 4.0,
                        this.posZ + this.motionZ * critParticleIndex / 4.0,
                        -this.motionX,
                        -this.motionY + 0.2,
                        -this.motionZ
                    );
                }
            }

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
            float dragFactor = 0.99F;
            float gravity = 0.05F;

            if (this.isInWater())
            {
                for (int bubbleIndex = 0; bubbleIndex < 4; bubbleIndex++)
                {
                    float bubbleOffset = 0.25F;
                    this.worldObj
                    .spawnParticle(
                        EnumParticleTypes.WATER_BUBBLE,
                        this.posX - this.motionX * bubbleOffset,
                        this.posY - this.motionY * bubbleOffset,
                        this.posZ - this.motionZ * bubbleOffset,
                        this.motionX,
                        this.motionY,
                        this.motionZ
                    );
                }

                dragFactor = 0.6F;
            }

            if (this.isWet())
            {
                this.extinguish();
            }

            this.motionX *= dragFactor;
            this.motionY *= dragFactor;
            this.motionZ *= dragFactor;
            this.motionY -= gravity;
            this.setPosition(this.posX, this.posY, this.posZ);
            this.doBlockCollisions();
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        tagCompound.setShort("xTile", (short)this.xTile);
        tagCompound.setShort("yTile", (short)this.yTile);
        tagCompound.setShort("zTile", (short)this.zTile);
        tagCompound.setShort("life", (short)this.ticksInGround);
        ResourceLocation name = Block.blockRegistry.getNameForObject(this.inTile);
        tagCompound.setString("inTile", name == null ? "" : name.toString());
        tagCompound.setByte("inData", (byte)this.inData);
        tagCompound.setByte("shake", (byte)this.arrowShake);
        tagCompound.setByte("inGround", (byte)(this.inGround ? 1 : 0));
        tagCompound.setByte("pickup", (byte)this.canBePickedUp);
        tagCompound.setDouble("damage", this.damage);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        this.xTile = tagCompund.getShort("xTile");
        this.yTile = tagCompund.getShort("yTile");
        this.zTile = tagCompund.getShort("zTile");
        this.ticksInGround = tagCompund.getShort("life");

        if (tagCompund.hasKey("inTile", 8))
        {
            this.inTile = Block.getBlockFromName(tagCompund.getString("inTile"));
        }
        else
        {
            this.inTile = Block.getBlockById(tagCompund.getByte("inTile") & 255);
        }

        this.inData = tagCompund.getByte("inData") & 255;
        this.arrowShake = tagCompund.getByte("shake") & 255;
        this.inGround = tagCompund.getByte("inGround") == 1;

        if (tagCompund.hasKey("damage", 99))
        {
            this.damage = tagCompund.getDouble("damage");
        }

        if (tagCompund.hasKey("pickup", 99))
        {
            this.canBePickedUp = tagCompund.getByte("pickup");
        }
        else if (tagCompund.hasKey("player", 99))
        {
            this.canBePickedUp = tagCompund.getBoolean("player") ? 1 : 0;
        }
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer entityIn)
    {
        if (!this.worldObj.isRemote && this.inGround && this.arrowShake <= 0)
        {
            boolean canPickUp = this.canBePickedUp == 1 || this.canBePickedUp == 2 && entityIn.capabilities.isCreativeMode;

            if (this.canBePickedUp == 1 && !entityIn.inventory.addItemStackToInventory(new ItemStack(Items.arrow, 1)))
            {
                canPickUp = false;
            }

            if (canPickUp)
            {
                this.playSound("random.pop", 0.2F, ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.7F + 1.0F) * 2.0F);
                entityIn.onItemPickup(this, 1);
                this.setDead();
            }
        }
    }

    @Override
    protected boolean canTriggerWalking()
    {
        return false;
    }

    public void setDamage(double damageIn)
    {
        this.damage = damageIn;
    }

    public double getDamage()
    {
        return this.damage;
    }

    public void setKnockbackStrength(int knockbackStrengthIn)
    {
        this.knockbackStrength = knockbackStrengthIn;
    }

    @Override
    public boolean canAttackWithItem()
    {
        return false;
    }

    @Override
    public float getEyeHeight()
    {
        return 0.0F;
    }

    public void setIsCritical(boolean critical)
    {
        byte watchableObjectByte = this.dataWatcher.getWatchableObjectByte(16);

        if (critical)
        {
            this.dataWatcher.updateObject(16, (byte)(watchableObjectByte | 1));
        }
        else
        {
            this.dataWatcher.updateObject(16, (byte)(watchableObjectByte & -2));
        }
    }

    public boolean getIsCritical()
    {
        byte watchableObjectByte = this.dataWatcher.getWatchableObjectByte(16);
        return (watchableObjectByte & 1) != 0;
    }
}
