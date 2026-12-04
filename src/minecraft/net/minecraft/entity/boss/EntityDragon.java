package net.minecraft.entity.boss;

import com.google.common.collect.Lists;
import java.util.Iterator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class EntityDragon extends EntityLiving implements IBossDisplayData, IEntityMultiPart, IMob
{
    public double targetX;
    public double targetY;
    public double targetZ;
    public double[][] ringBuffer = new double[64][3];
    public int ringBufferIndex = -1;
    public EntityDragonPart[] dragonPartArray;
    public EntityDragonPart dragonPartHead;
    public EntityDragonPart dragonPartBody;
    public EntityDragonPart dragonPartTail1;
    public EntityDragonPart dragonPartTail2;
    public EntityDragonPart dragonPartTail3;
    public EntityDragonPart dragonPartWing1;
    public EntityDragonPart dragonPartWing2;
    public float prevAnimTime;
    public float animTime;
    public boolean forceNewTarget;
    public boolean slowed;
    private Entity target;
    public int deathTicks;
    public EntityEnderCrystal healingEnderCrystal;

    public EntityDragon(World worldIn)
    {
        super(worldIn);
        this.dragonPartArray = new EntityDragonPart[]
        {
            this.dragonPartHead = new EntityDragonPart(this, "head", 6.0F, 6.0F),
            this.dragonPartBody = new EntityDragonPart(this, "body", 8.0F, 8.0F),
            this.dragonPartTail1 = new EntityDragonPart(this, "tail", 4.0F, 4.0F),
            this.dragonPartTail2 = new EntityDragonPart(this, "tail", 4.0F, 4.0F),
            this.dragonPartTail3 = new EntityDragonPart(this, "tail", 4.0F, 4.0F),
            this.dragonPartWing1 = new EntityDragonPart(this, "wing", 4.0F, 4.0F),
            this.dragonPartWing2 = new EntityDragonPart(this, "wing", 4.0F, 4.0F)
        };
        this.setHealth(this.getMaxHealth());
        this.setSize(16.0F, 8.0F);
        this.noClip = true;
        this.isImmuneToFire = true;
        this.targetY = 100.0;
        this.ignoreFrustumCheck = true;
    }

    @Override
    protected void applyEntityAttributes()
    {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(200.0);
    }

    @Override
    protected void entityInit()
    {
        super.entityInit();
    }

    public double[] getMovementOffsets(int historyOffset, float partialTicks)
    {
        if (this.getHealth() <= 0.0F)
        {
            partialTicks = 0.0F;
        }

        partialTicks = 1.0F - partialTicks;
        int newerIndex = this.ringBufferIndex - historyOffset * 1 & 63;
        int olderIndex = this.ringBufferIndex - historyOffset * 1 - 1 & 63;
        double[] doubles = new double[3];
        double newerValue = this.ringBuffer[newerIndex][0];
        double valueDelta = MathHelper.wrapAngleTo180_double(this.ringBuffer[olderIndex][0] - newerValue);
        doubles[0] = newerValue + valueDelta * partialTicks;
        newerValue = this.ringBuffer[newerIndex][1];
        valueDelta = this.ringBuffer[olderIndex][1] - newerValue;
        doubles[1] = newerValue + valueDelta * partialTicks;
        doubles[2] = this.ringBuffer[newerIndex][2] + (this.ringBuffer[olderIndex][2] - this.ringBuffer[newerIndex][2]) * partialTicks;
        return doubles;
    }

    @Override
    public void onLivingUpdate()
    {
        if (this.worldObj.isRemote)
        {
            float wingCycle = MathHelper.cos(this.animTime * (float) Math.PI * 2.0F);
            float prevWingCycle = MathHelper.cos(this.prevAnimTime * (float) Math.PI * 2.0F);

            if (prevWingCycle <= -0.3F && wingCycle >= -0.3F && !this.isSilent())
            {
                this.worldObj
                .playSound(
                    this.posX,
                    this.posY,
                    this.posZ,
                    "mob.enderdragon.wings",
                    5.0F,
                    0.8F + this.rand.nextFloat() * 0.3F,
                    false
                );
            }
        }

        this.prevAnimTime = this.animTime;

        if (this.getHealth() <= 0.0F)
        {
            float explosionOffsetX = (this.rand.nextFloat() - 0.5F) * 8.0F;
            float explosionOffsetY = (this.rand.nextFloat() - 0.5F) * 4.0F;
            float explosionOffsetZ = (this.rand.nextFloat() - 0.5F) * 8.0F;
            this.worldObj
            .spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, this.posX + explosionOffsetX, this.posY + 2.0 + explosionOffsetY, this.posZ + explosionOffsetZ, 0.0, 0.0, 0.0);
        }
        else
        {
            this.updateDragonEnderCrystal();
            float animSpeed = 0.2F / (MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ) * 10.0F + 1.0F);
            animSpeed *= (float)Math.pow(2.0, this.motionY);

            if (this.slowed)
            {
                this.animTime += animSpeed * 0.5F;
            }
            else
            {
                this.animTime += animSpeed;
            }

            this.rotationYaw = MathHelper.wrapAngleTo180_float(this.rotationYaw);

            if (this.isAIDisabled())
            {
                this.animTime = 0.5F;
            }
            else
            {
                if (this.ringBufferIndex < 0)
                {
                    for (int index = 0; index < this.ringBuffer.length; index++)
                    {
                        this.ringBuffer[index][0] = this.rotationYaw;
                        this.ringBuffer[index][1] = this.posY;
                    }
                }

                if (++this.ringBufferIndex == this.ringBuffer.length)
                {
                    this.ringBufferIndex = 0;
                }

                this.ringBuffer[this.ringBufferIndex][0] = this.rotationYaw;
                this.ringBuffer[this.ringBufferIndex][1] = this.posY;

                if (this.worldObj.isRemote)
                {
                    if (this.newPosRotationIncrements > 0)
                    {
                        double x = this.posX + (this.newPosX - this.posX) / this.newPosRotationIncrements;
                        double y = this.posY + (this.newPosY - this.posY) / this.newPosRotationIncrements;
                        double z = this.posZ + (this.newPosZ - this.posZ) / this.newPosRotationIncrements;
                        double yawDelta = MathHelper.wrapAngleTo180_double(this.newRotationYaw - this.rotationYaw);
                        this.rotationYaw = (float)(this.rotationYaw + yawDelta / this.newPosRotationIncrements);
                        this.rotationPitch = (float)(this.rotationPitch + (this.newRotationPitch - this.rotationPitch) / this.newPosRotationIncrements);
                        this.newPosRotationIncrements--;
                        this.setPosition(x, y, z);
                        this.setRotation(this.rotationYaw, this.rotationPitch);
                    }
                }
                else
                {
                    double targetDeltaX = this.targetX - this.posX;
                    double targetDeltaY = this.targetY - this.posY;
                    double targetDeltaZ = this.targetZ - this.posZ;
                    double targetDistanceSq = targetDeltaX * targetDeltaX + targetDeltaY * targetDeltaY + targetDeltaZ * targetDeltaZ;

                    if (this.target != null)
                    {
                        this.targetX = this.target.posX;
                        this.targetZ = this.target.posZ;
                        double chaseDeltaX = this.targetX - this.posX;
                        double chaseDeltaZ = this.targetZ - this.posZ;
                        double chaseDistance = Math.sqrt(chaseDeltaX * chaseDeltaX + chaseDeltaZ * chaseDeltaZ);
                        double heightAboveTarget = 0.4F + chaseDistance / 80.0 - 1.0;

                        if (heightAboveTarget > 10.0)
                        {
                            heightAboveTarget = 10.0;
                        }

                        this.targetY = this.target.getEntityBoundingBox().minY + heightAboveTarget;
                    }
                    else
                    {
                        this.targetX = this.targetX + this.rand.nextGaussian() * 2.0;
                        this.targetZ = this.targetZ + this.rand.nextGaussian() * 2.0;
                    }

                    if (this.forceNewTarget || targetDistanceSq < 100.0 || targetDistanceSq > 22500.0 || this.isCollidedHorizontally || this.isCollidedVertically)
                    {
                        this.setNewTarget();
                    }

                    targetDeltaY /= MathHelper.sqrt_double(targetDeltaX * targetDeltaX + targetDeltaZ * targetDeltaZ);
                    float maxClimbRate = 0.6F;
                    targetDeltaY = MathHelper.clamp_double(targetDeltaY, -maxClimbRate, maxClimbRate);
                    this.motionY += targetDeltaY * 0.1F;
                    this.rotationYaw = MathHelper.wrapAngleTo180_float(this.rotationYaw);
                    double targetYaw = 180.0 - MathHelper.atan2(targetDeltaX, targetDeltaZ) * 180.0 / (float) Math.PI;
                    double yawDifference = MathHelper.wrapAngleTo180_double(targetYaw - this.rotationYaw);

                    if (yawDifference > 50.0)
                    {
                        yawDifference = 50.0;
                    }

                    if (yawDifference < -50.0)
                    {
                        yawDifference = -50.0;
                    }

                    Vec3 vec3 = new Vec3(this.targetX - this.posX, this.targetY - this.posY, this.targetZ - this.posZ)
                    .normalize();
                    double forwardZ = -MathHelper.cos(this.rotationYaw * (float) Math.PI / 180.0F);
                    Vec3 vec31 = new Vec3(MathHelper.sin(this.rotationYaw * (float) Math.PI / 180.0F), this.motionY, forwardZ).normalize();
                    float headingAlignment = ((float)vec31.dotProduct(vec3) + 0.5F) / 1.5F;

                    if (headingAlignment < 0.0F)
                    {
                        headingAlignment = 0.0F;
                    }

                    this.randomYawVelocity *= 0.8F;
                    float speedFactor = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ) * 1.0F + 1.0F;
                    double cappedSpeedFactor = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ) * 1.0 + 1.0;

                    if (cappedSpeedFactor > 40.0)
                    {
                        cappedSpeedFactor = 40.0;
                    }

                    this.randomYawVelocity = (float)(this.randomYawVelocity + yawDifference * (0.7F / cappedSpeedFactor / speedFactor));
                    this.rotationYaw = this.rotationYaw + this.randomYawVelocity * 0.1F;
                    float alignmentWeight = (float)(2.0 / (cappedSpeedFactor + 1.0));
                    float flySpeed = 0.06F;
                    this.moveFlying(0.0F, -1.0F, flySpeed * (headingAlignment * alignmentWeight + (1.0F - alignmentWeight)));

                    if (this.slowed)
                    {
                        this.moveEntity(this.motionX * 0.8F, this.motionY * 0.8F, this.motionZ * 0.8F);
                    }
                    else
                    {
                        this.moveEntity(this.motionX, this.motionY, this.motionZ);
                    }

                    Vec3 vec32 = new Vec3(this.motionX, this.motionY, this.motionZ).normalize();
                    float motionRetention = ((float)vec32.dotProduct(vec31) + 1.0F) / 2.0F;
                    motionRetention = 0.8F + 0.15F * motionRetention;
                    this.motionX *= motionRetention;
                    this.motionZ *= motionRetention;
                    this.motionY *= 0.91F;
                }

                this.renderYawOffset = this.rotationYaw;
                this.dragonPartHead.width = this.dragonPartHead.height = 3.0F;
                this.dragonPartTail1.width = this.dragonPartTail1.height = 2.0F;
                this.dragonPartTail2.width = this.dragonPartTail2.height = 2.0F;
                this.dragonPartTail3.width = this.dragonPartTail3.height = 2.0F;
                this.dragonPartBody.height = 3.0F;
                this.dragonPartBody.width = 5.0F;
                this.dragonPartWing1.height = 2.0F;
                this.dragonPartWing1.width = 4.0F;
                this.dragonPartWing2.height = 3.0F;
                this.dragonPartWing2.width = 4.0F;
                float bodyPitchRadians = (float)(this.getMovementOffsets(5, 1.0F)[1] - this.getMovementOffsets(10, 1.0F)[1]) * 10.0F / 180.0F * (float) Math.PI;
                float cosBodyPitch = MathHelper.cos(bodyPitchRadians);
                float negSinBodyPitch = -MathHelper.sin(bodyPitchRadians);
                float yawRadians = this.rotationYaw * (float) Math.PI / 180.0F;
                float sinYaw = MathHelper.sin(yawRadians);
                float cosYaw = MathHelper.cos(yawRadians);
                this.dragonPartBody.onUpdate();
                this.dragonPartBody.setLocationAndAngles(this.posX + sinYaw * 0.5F, this.posY, this.posZ - cosYaw * 0.5F, 0.0F, 0.0F);
                this.dragonPartWing1.onUpdate();
                this.dragonPartWing1.setLocationAndAngles(this.posX + cosYaw * 4.5F, this.posY + 2.0, this.posZ + sinYaw * 4.5F, 0.0F, 0.0F);
                this.dragonPartWing2.onUpdate();
                this.dragonPartWing2.setLocationAndAngles(this.posX - cosYaw * 4.5F, this.posY + 2.0, this.posZ - sinYaw * 4.5F, 0.0F, 0.0F);

                if (!this.worldObj.isRemote && this.hurtTime == 0)
                {
                    this.collideWithEntities(
                        this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.dragonPartWing1.getEntityBoundingBox().expand(4.0, 2.0, 4.0).offset(0.0, -2.0, 0.0))
                    );
                    this.collideWithEntities(
                        this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.dragonPartWing2.getEntityBoundingBox().expand(4.0, 2.0, 4.0).offset(0.0, -2.0, 0.0))
                    );
                    this.attackEntitiesInList(this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.dragonPartHead.getEntityBoundingBox().expand(1.0, 1.0, 1.0)));
                }

                double[] movementOffsets = this.getMovementOffsets(5, 1.0F);
                double[] currentOffsets = this.getMovementOffsets(0, 1.0F);
                float headSinYaw = MathHelper.sin(this.rotationYaw * (float) Math.PI / 180.0F - this.randomYawVelocity * 0.01F);
                float headCosYaw = MathHelper.cos(this.rotationYaw * (float) Math.PI / 180.0F - this.randomYawVelocity * 0.01F);
                this.dragonPartHead.onUpdate();
                this.dragonPartHead
                .setLocationAndAngles(
                    this.posX + headSinYaw * 5.5F * cosBodyPitch,
                    this.posY + (currentOffsets[1] - movementOffsets[1]) * 1.0 + negSinBodyPitch * 5.5F,
                    this.posZ - headCosYaw * 5.5F * cosBodyPitch,
                    0.0F,
                    0.0F
                );

                for (int tailSegment = 0; tailSegment < 3; tailSegment++)
                {
                    EntityDragonPart entityDragonPart = null;

                    if (tailSegment == 0)
                    {
                        entityDragonPart = this.dragonPartTail1;
                    }

                    if (tailSegment == 1)
                    {
                        entityDragonPart = this.dragonPartTail2;
                    }

                    if (tailSegment == 2)
                    {
                        entityDragonPart = this.dragonPartTail3;
                    }

                    double[] tailOffsets = this.getMovementOffsets(12 + tailSegment * 2, 1.0F);
                    float tailYawRadians = this.rotationYaw * (float) Math.PI / 180.0F + this.simplifyAngle(tailOffsets[0] - movementOffsets[0]) * (float) Math.PI / 180.0F * 1.0F;
                    float sinTailYaw = MathHelper.sin(tailYawRadians);
                    float cosTailYaw = MathHelper.cos(tailYawRadians);
                    float bodyOffset = 1.5F;
                    float tailDistance = (tailSegment + 1) * 2.0F;
                    entityDragonPart.onUpdate();
                    entityDragonPart.setLocationAndAngles(
                        this.posX - (sinYaw * bodyOffset + sinTailYaw * tailDistance) * cosBodyPitch,
                        this.posY + (tailOffsets[1] - movementOffsets[1]) * 1.0 - (tailDistance + bodyOffset) * negSinBodyPitch + 1.5,
                        this.posZ + (cosYaw * bodyOffset + cosTailYaw * tailDistance) * cosBodyPitch,
                        0.0F,
                        0.0F
                    );
                }

                if (!this.worldObj.isRemote)
                {
                    this.slowed = this.destroyBlocksInAABB(this.dragonPartHead.getEntityBoundingBox()) | this.destroyBlocksInAABB(this.dragonPartBody.getEntityBoundingBox());
                }
            }
        }
    }

    private void updateDragonEnderCrystal()
    {
        if (this.healingEnderCrystal != null)
        {
            if (this.healingEnderCrystal.isDead)
            {
                if (!this.worldObj.isRemote)
                {
                    this.attackEntityFromPart(this.dragonPartHead, DamageSource.setExplosionSource(null), 10.0F);
                }

                this.healingEnderCrystal = null;
            }
            else if (this.ticksExisted % 10 == 0 && this.getHealth() < this.getMaxHealth())
            {
                this.setHealth(this.getHealth() + 1.0F);
            }
        }

        if (this.rand.nextInt(10) == 0)
        {
            float x = 32.0F;
            List<EntityEnderCrystal> entities = this.worldObj.getEntitiesWithinAABB(EntityEnderCrystal.class, this.getEntityBoundingBox().expand(x, x, x));
            EntityEnderCrystal entityEnderCrystal = null;
            double nearestDistanceSq = Double.MAX_VALUE;

            for (EntityEnderCrystal candidateCrystal : entities)
            {
                double distanceSqToEntity = candidateCrystal.getDistanceSqToEntity(this);

                if (distanceSqToEntity < nearestDistanceSq)
                {
                    nearestDistanceSq = distanceSqToEntity;
                    entityEnderCrystal = candidateCrystal;
                }
            }

            this.healingEnderCrystal = entityEnderCrystal;
        }
    }

    private void collideWithEntities(List<Entity> entities)
    {
        double bodyCenterX = (this.dragonPartBody.getEntityBoundingBox().minX + this.dragonPartBody.getEntityBoundingBox().maxX) / 2.0;
        double bodyCenterZ = (this.dragonPartBody.getEntityBoundingBox().minZ + this.dragonPartBody.getEntityBoundingBox().maxZ) / 2.0;

        for (Entity entity : entities)
        {
            if (entity instanceof EntityLivingBase)
            {
                double pushX = entity.posX - bodyCenterX;
                double pushZ = entity.posZ - bodyCenterZ;
                double distanceSq = pushX * pushX + pushZ * pushZ;
                entity.addVelocity(pushX / distanceSq * 4.0, 0.2F, pushZ / distanceSq * 4.0);
            }
        }
    }

    private void attackEntitiesInList(List<Entity> entities)
    {
        for (int index = 0; index < entities.size(); index++)
        {
            Entity entity = entities.get(index);

            if (entity instanceof EntityLivingBase)
            {
                entity.attackEntityFrom(DamageSource.causeMobDamage(this), 10.0F);
                this.applyEnchantments(this, entity);
            }
        }
    }

    private void setNewTarget()
    {
        this.forceNewTarget = false;
        List<EntityPlayer> list = Lists.newArrayList(this.worldObj.playerEntities);
        Iterator<EntityPlayer> iterator = list.iterator();

        while (iterator.hasNext())
        {
            if (iterator.next().isSpectator())
            {
                iterator.remove();
            }
        }

        if (this.rand.nextInt(2) == 0 && !list.isEmpty())
        {
            this.target = list.get(this.rand.nextInt(list.size()));
        }
        else
        {
            boolean isFarEnough;

            do
            {
                this.targetX = 0.0;
                this.targetY = 70.0F + this.rand.nextFloat() * 50.0F;
                this.targetZ = 0.0;
                this.targetX = this.targetX + (this.rand.nextFloat() * 120.0F - 60.0F);
                this.targetZ = this.targetZ + (this.rand.nextFloat() * 120.0F - 60.0F);
                double offsetX = this.posX - this.targetX;
                double offsetY = this.posY - this.targetY;
                double offsetZ = this.posZ - this.targetZ;
                isFarEnough = offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ > 100.0;
            }
            while (!isFarEnough);

            this.target = null;
        }
    }

    private float simplifyAngle(double angle)
    {
        return (float)MathHelper.wrapAngleTo180_double(angle);
    }

    private boolean destroyBlocksInAABB(AxisAlignedBB area)
    {
        int minBlockX = MathHelper.floor_double(area.minX);
        int minBlockY = MathHelper.floor_double(area.minY);
        int minBlockZ = MathHelper.floor_double(area.minZ);
        int maxBlockX = MathHelper.floor_double(area.maxX);
        int maxBlockY = MathHelper.floor_double(area.maxY);
        int maxBlockZ = MathHelper.floor_double(area.maxZ);
        boolean hitHardBlock = false;
        boolean destroyedBlock = false;

        for (int index = minBlockX; index <= maxBlockX; index++)
        {
            for (int blockY = minBlockY; blockY <= maxBlockY; blockY++)
            {
                for (int blockZ = minBlockZ; blockZ <= maxBlockZ; blockZ++)
                {
                    BlockPos blockPos = new BlockPos(index, blockY, blockZ);
                    Block block = this.worldObj.getBlockState(blockPos).getBlock();

                    if (block.getMaterial() != Material.air)
                    {
                        if (block != Blocks.barrier
                                && block != Blocks.obsidian
                                && block != Blocks.end_stone
                                && block != Blocks.bedrock
                                && block != Blocks.command_block
                                && this.worldObj.getGameRules().getBoolean("mobGriefing"))
                        {
                            destroyedBlock = this.worldObj.setBlockToAir(blockPos) || destroyedBlock;
                        }
                        else
                        {
                            hitHardBlock = true;
                        }
                    }
                }
            }
        }

        if (destroyedBlock)
        {
            double xCoord = area.minX + (area.maxX - area.minX) * this.rand.nextFloat();
            double yCoord = area.minY + (area.maxY - area.minY) * this.rand.nextFloat();
            double zCoord = area.minZ + (area.maxZ - area.minZ) * this.rand.nextFloat();
            this.worldObj.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, xCoord, yCoord, zCoord, 0.0, 0.0, 0.0);
        }

        return hitHardBlock;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart dragonPart, DamageSource source, float damage)
    {
        if (dragonPart != this.dragonPartHead)
        {
            damage = damage / 4.0F + 1.0F;
        }

        float yawRadians = this.rotationYaw * (float) Math.PI / 180.0F;
        float sinYaw = MathHelper.sin(yawRadians);
        float cosYaw = MathHelper.cos(yawRadians);
        this.targetX = this.posX + sinYaw * 5.0F + (this.rand.nextFloat() - 0.5F) * 2.0F;
        this.targetY = this.posY + this.rand.nextFloat() * 3.0F + 1.0;
        this.targetZ = this.posZ - cosYaw * 5.0F + (this.rand.nextFloat() - 0.5F) * 2.0F;
        this.target = null;

        if (source.getEntity() instanceof EntityPlayer || source.isExplosion())
        {
            this.attackDragonFrom(source, damage);
        }

        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (source instanceof EntityDamageSource && ((EntityDamageSource)source).getIsThornsDamage())
        {
            this.attackDragonFrom(source, amount);
        }

        return false;
    }

    protected boolean attackDragonFrom(DamageSource source, float amount)
    {
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void onKillCommand()
    {
        this.setDead();
    }

    @Override
    protected void onDeathUpdate()
    {
        this.deathTicks++;

        if (this.deathTicks >= 180 && this.deathTicks <= 200)
        {
            float explosionOffsetX = (this.rand.nextFloat() - 0.5F) * 8.0F;
            float explosionOffsetY = (this.rand.nextFloat() - 0.5F) * 4.0F;
            float explosionOffsetZ = (this.rand.nextFloat() - 0.5F) * 8.0F;
            this.worldObj
            .spawnParticle(EnumParticleTypes.EXPLOSION_HUGE, this.posX + explosionOffsetX, this.posY + 2.0 + explosionOffsetY, this.posZ + explosionOffsetZ, 0.0, 0.0, 0.0);
        }

        boolean shouldDropLoot = this.worldObj.getGameRules().getBoolean("doMobLoot");

        if (!this.worldObj.isRemote)
        {
            if (this.deathTicks > 150 && this.deathTicks % 5 == 0 && shouldDropLoot)
            {
                int expValue = 1000;

                while (expValue > 0)
                {
                    int xpSplit = EntityXPOrb.getXPSplit(expValue);
                    expValue -= xpSplit;
                    this.worldObj.spawnEntityInWorld(new EntityXPOrb(this.worldObj, this.posX, this.posY, this.posZ, xpSplit));
                }
            }

            if (this.deathTicks == 1)
            {
                this.worldObj.playBroadcastSound(1018, new BlockPos(this), 0);
            }
        }

        this.moveEntity(0.0, 0.1F, 0.0);
        this.renderYawOffset = this.rotationYaw += 20.0F;

        if (this.deathTicks == 200 && !this.worldObj.isRemote)
        {
            if (shouldDropLoot)
            {
                int finalExpValue = 2000;

                while (finalExpValue > 0)
                {
                    int finalXpSplit = EntityXPOrb.getXPSplit(finalExpValue);
                    finalExpValue -= finalXpSplit;
                    this.worldObj.spawnEntityInWorld(new EntityXPOrb(this.worldObj, this.posX, this.posY, this.posZ, finalXpSplit));
                }
            }

            this.generatePortal(new BlockPos(this.posX, 64.0, this.posZ));
            this.setDead();
        }
    }

    private void generatePortal(BlockPos pos)
    {
        int portalRadius = 4;
        double outerRadiusSq = 12.25;
        double innerRadiusSq = 6.25;

        for (int index = -1; index <= 32; index++)
        {
            for (int offsetX = -4; offsetX <= 4; offsetX++)
            {
                for (int offsetZ = -4; offsetZ <= 4; offsetZ++)
                {
                    double distanceSq = offsetX * offsetX + offsetZ * offsetZ;

                    if (!(distanceSq > 12.25))
                    {
                        BlockPos blockPos = pos.add(offsetX, index, offsetZ);

                        if (index < 0)
                        {
                            if (distanceSq <= 6.25)
                            {
                                this.worldObj.setBlockState(blockPos, Blocks.bedrock.getDefaultState());
                            }
                        }
                        else if (index > 0)
                        {
                            this.worldObj.setBlockState(blockPos, Blocks.air.getDefaultState());
                        }
                        else if (distanceSq > 6.25)
                        {
                            this.worldObj.setBlockState(blockPos, Blocks.bedrock.getDefaultState());
                        }
                        else
                        {
                            this.worldObj.setBlockState(blockPos, Blocks.end_portal.getDefaultState());
                        }
                    }
                }
            }
        }

        this.worldObj.setBlockState(pos, Blocks.bedrock.getDefaultState());
        this.worldObj.setBlockState(pos.up(), Blocks.bedrock.getDefaultState());
        BlockPos torchPillarPos = pos.up(2);
        this.worldObj.setBlockState(torchPillarPos, Blocks.bedrock.getDefaultState());
        this.worldObj
        .setBlockState(torchPillarPos.west(), Blocks.torch.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.EAST));
        this.worldObj
        .setBlockState(torchPillarPos.east(), Blocks.torch.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.WEST));
        this.worldObj
        .setBlockState(torchPillarPos.north(), Blocks.torch.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.SOUTH));
        this.worldObj
        .setBlockState(torchPillarPos.south(), Blocks.torch.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.NORTH));
        this.worldObj.setBlockState(pos.up(3), Blocks.bedrock.getDefaultState());
        this.worldObj.setBlockState(pos.up(4), Blocks.dragon_egg.getDefaultState());
    }

    @Override
    protected void despawnEntity()
    {
    }

    @Override
    public Entity[] getParts()
    {
        return this.dragonPartArray;
    }

    @Override
    public boolean canBeCollidedWith()
    {
        return false;
    }

    @Override
    public World getWorld()
    {
        return this.worldObj;
    }

    @Override
    protected String getLivingSound()
    {
        return "mob.enderdragon.growl";
    }

    @Override
    protected String getHurtSound()
    {
        return "mob.enderdragon.hit";
    }

    @Override
    protected float getSoundVolume()
    {
        return 5.0F;
    }
}
