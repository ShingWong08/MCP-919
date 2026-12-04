package net.minecraft.entity.projectile;

import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public abstract class EntityThrowable extends Entity implements IProjectile
{
    private int xTile = -1;
    private int yTile = -1;
    private int zTile = -1;
    private Block inTile;
    protected boolean inGround;
    public int throwableShake;
    private EntityLivingBase thrower;
    private String throwerName;
    private int ticksInGround;
    private int ticksInAir;

    public EntityThrowable(World worldIn)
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
        double maxRenderDistance = this.getEntityBoundingBox().getAverageEdgeLength() * 4.0;

        if (Double.isNaN(maxRenderDistance))
        {
            maxRenderDistance = 4.0;
        }

        maxRenderDistance *= 64.0;
        return distance < maxRenderDistance * maxRenderDistance;
    }

    public EntityThrowable(World worldIn, EntityLivingBase throwerIn)
    {
        super(worldIn);
        this.thrower = throwerIn;
        this.setSize(0.25F, 0.25F);
        this.setLocationAndAngles(
            throwerIn.posX,
            throwerIn.posY + throwerIn.getEyeHeight(),
            throwerIn.posZ,
            throwerIn.rotationYaw,
            throwerIn.rotationPitch
        );
        this.posX = this.posX - MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F;
        this.posY -= 0.1F;
        this.posZ = this.posZ - MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F;
        this.setPosition(this.posX, this.posY, this.posZ);
        float initialSpeed = 0.4F;
        this.motionX = -MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI)
                             * MathHelper.cos(this.rotationPitch / 180.0F * (float) Math.PI)
                             * initialSpeed;
        this.motionZ = MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI)
                             * MathHelper.cos(this.rotationPitch / 180.0F * (float) Math.PI)
                             * initialSpeed;
        this.motionY = -MathHelper.sin((this.rotationPitch + this.getInaccuracy()) / 180.0F * (float) Math.PI) * initialSpeed;
        this.setThrowableHeading(this.motionX, this.motionY, this.motionZ, this.getVelocity(), 1.0F);
    }

    public EntityThrowable(World worldIn, double x, double y, double z)
    {
        super(worldIn);
        this.ticksInGround = 0;
        this.setSize(0.25F, 0.25F);
        this.setPosition(x, y, z);
    }

    protected float getVelocity()
    {
        return 1.5F;
    }

    protected float getInaccuracy()
    {
        return 0.0F;
    }

    @Override
    public void setThrowableHeading(double x, double y, double z, float velocity, float inaccuracy)
    {
        float motionLength = MathHelper.sqrt_double(x * x + y * y + z * z);
        x /= motionLength;
        y /= motionLength;
        z /= motionLength;
        x += this.rand.nextGaussian() * 0.0075F * inaccuracy;
        y += this.rand.nextGaussian() * 0.0075F * inaccuracy;
        z += this.rand.nextGaussian() * 0.0075F * inaccuracy;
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

        if (this.throwableShake > 0)
        {
            this.throwableShake--;
        }

        if (this.inGround)
        {
            if (this.worldObj.getBlockState(new BlockPos(this.xTile, this.yTile, this.zTile)).getBlock()
                    == this.inTile)
            {
                this.ticksInGround++;

                if (this.ticksInGround == 1200)
                {
                    this.setDead();
                }

                return;
            }

            this.inGround = false;
            this.motionX = this.motionX * (this.rand.nextFloat() * 0.2F);
            this.motionY = this.motionY * (this.rand.nextFloat() * 0.2F);
            this.motionZ = this.motionZ * (this.rand.nextFloat() * 0.2F);
            this.ticksInGround = 0;
            this.ticksInAir = 0;
        }
        else
        {
            this.ticksInAir++;
        }

        Vec3 vec3 = new Vec3(this.posX, this.posY, this.posZ);
        Vec3 vec31 = new Vec3(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        MovingObjectPosition movingObjectPosition = this.worldObj.rayTraceBlocks(vec3, vec31);
        vec3 = new Vec3(this.posX, this.posY, this.posZ);
        vec31 = new Vec3(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);

        if (movingObjectPosition != null)
        {
            vec31 = new Vec3(
                movingObjectPosition.hitVec.xCoord,
                movingObjectPosition.hitVec.yCoord,
                movingObjectPosition.hitVec.zCoord
            );
        }

        if (!this.worldObj.isRemote)
        {
            Entity entity = null;
            List<Entity> entities = this.worldObj
                                .getEntitiesWithinAABBExcludingEntity(this, this.getEntityBoundingBox().addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0, 1.0, 1.0));
            double closestDistanceSq = 0.0;
            EntityLivingBase thrower = this.getThrower();

            for (int index = 0; index < entities.size(); index++)
            {
                Entity candidateEntity = entities.get(index);

                if (candidateEntity.canBeCollidedWith() && (candidateEntity != thrower || this.ticksInAir >= 5))
                {
                    float x = 0.3F;
                    AxisAlignedBB axisAlignedBB = candidateEntity.getEntityBoundingBox().expand(x, x, x);
                    MovingObjectPosition entityIntercept = axisAlignedBB.calculateIntercept(vec3, vec31);

                    if (entityIntercept != null)
                    {
                        double hitDistanceSq = vec3.squareDistanceTo(entityIntercept.hitVec);

                        if (hitDistanceSq < closestDistanceSq || closestDistanceSq == 0.0)
                        {
                            entity = candidateEntity;
                            closestDistanceSq = hitDistanceSq;
                        }
                    }
                }
            }

            if (entity != null)
            {
                movingObjectPosition = new MovingObjectPosition(entity);
            }
        }

        if (movingObjectPosition != null)
        {
            if (movingObjectPosition.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                    && this.worldObj.getBlockState(movingObjectPosition.getBlockPos()).getBlock() == Blocks.portal)
            {
                this.setPortal(movingObjectPosition.getBlockPos());
            }
            else
            {
                this.onImpact(movingObjectPosition);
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
        float motionMultiplier = 0.99F;
        float gravityVelocity = this.getGravityVelocity();

        if (this.isInWater())
        {
            for (int bubble = 0; bubble < 4; bubble++)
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

            motionMultiplier = 0.8F;
        }

        this.motionX *= motionMultiplier;
        this.motionY *= motionMultiplier;
        this.motionZ *= motionMultiplier;
        this.motionY -= gravityVelocity;
        this.setPosition(this.posX, this.posY, this.posZ);
    }

    protected float getGravityVelocity()
    {
        return 0.03F;
    }

    protected abstract void onImpact(MovingObjectPosition result);

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        tagCompound.setShort("xTile", (short)this.xTile);
        tagCompound.setShort("yTile", (short)this.yTile);
        tagCompound.setShort("zTile", (short)this.zTile);
        ResourceLocation name = Block.blockRegistry.getNameForObject(this.inTile);
        tagCompound.setString("inTile", name == null ? "" : name.toString());
        tagCompound.setByte("shake", (byte)this.throwableShake);
        tagCompound.setByte("inGround", (byte)(this.inGround ? 1 : 0));

        if ((this.throwerName == null || this.throwerName.length() == 0) && this.thrower instanceof EntityPlayer)
        {
            this.throwerName = this.thrower.getName();
        }

        tagCompound.setString("ownerName", this.throwerName == null ? "" : this.throwerName);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        this.xTile = tagCompund.getShort("xTile");
        this.yTile = tagCompund.getShort("yTile");
        this.zTile = tagCompund.getShort("zTile");

        if (tagCompund.hasKey("inTile", 8))
        {
            this.inTile = Block.getBlockFromName(tagCompund.getString("inTile"));
        }
        else
        {
            this.inTile = Block.getBlockById(tagCompund.getByte("inTile") & 255);
        }

        this.throwableShake = tagCompund.getByte("shake") & 255;
        this.inGround = tagCompund.getByte("inGround") == 1;
        this.thrower = null;
        this.throwerName = tagCompund.getString("ownerName");

        if (this.throwerName != null && this.throwerName.length() == 0)
        {
            this.throwerName = null;
        }

        this.thrower = this.getThrower();
    }

    public EntityLivingBase getThrower()
    {
        if (this.thrower == null && this.throwerName != null && this.throwerName.length() > 0)
        {
            this.thrower = this.worldObj.getPlayerEntityByName(this.throwerName);

            if (this.thrower == null && this.worldObj instanceof WorldServer)
            {
                try
                {
                    Entity entity = ((WorldServer)this.worldObj).getEntityFromUuid(UUID.fromString(this.throwerName));

                    if (entity instanceof EntityLivingBase)
                    {
                        this.thrower = (EntityLivingBase)entity;
                    }
                }
                catch (Throwable throwable)
                {
                    this.thrower = null;
                }
            }
        }

        return this.thrower;
    }
}
