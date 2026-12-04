package net.minecraft.entity.monster;

import java.util.Random;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFindEntityNearestPlayer;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.AchievementList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

public class EntityGhast extends EntityFlying implements IMob
{
    private int explosionStrength = 1;

    public EntityGhast(World worldIn)
    {
        super(worldIn);
        this.setSize(4.0F, 4.0F);
        this.isImmuneToFire = true;
        this.experienceValue = 5;
        this.moveHelper = new EntityGhast.GhastMoveHelper(this);
        this.tasks.addTask(5, new EntityGhast.AIRandomFly(this));
        this.tasks.addTask(7, new EntityGhast.AILookAround(this));
        this.tasks.addTask(7, new EntityGhast.AIFireballAttack(this));
        this.targetTasks.addTask(1, new EntityAIFindEntityNearestPlayer(this));
    }

    public boolean isAttacking()
    {
        return this.dataWatcher.getWatchableObjectByte(16) != 0;
    }

    public void setAttacking(boolean attacking)
    {
        this.dataWatcher.updateObject(16, Byte.valueOf((byte)(attacking ? 1 : 0)));
    }

    public int getFireballStrength()
    {
        return this.explosionStrength;
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (!this.worldObj.isRemote && this.worldObj.getDifficulty() == EnumDifficulty.PEACEFUL)
        {
            this.setDead();
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.isEntityInvulnerable(source))
        {
            return false;
        }
        else if ("fireball".equals(source.getDamageType()) && source.getEntity() instanceof EntityPlayer)
        {
            super.attackEntityFrom(source, 1000.0F);
            ((EntityPlayer)source.getEntity()).triggerAchievement(AchievementList.ghast);
            return true;
        }
        else
        {
            return super.attackEntityFrom(source, amount);
        }
    }

    @Override
    protected void entityInit()
    {
        super.entityInit();
        this.dataWatcher.addObject(16, (byte)0);
    }

    @Override
    protected void applyEntityAttributes()
    {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10.0);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(100.0);
    }

    @Override
    protected String getLivingSound()
    {
        return "mob.ghast.moan";
    }

    @Override
    protected String getHurtSound()
    {
        return "mob.ghast.scream";
    }

    @Override
    protected String getDeathSound()
    {
        return "mob.ghast.death";
    }

    @Override
    protected Item getDropItem()
    {
        return Items.gunpowder;
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier)
    {
        int dropCount = this.rand.nextInt(2) + this.rand.nextInt(1 + lootingModifier);

        for (int index = 0; index < dropCount; index++)
        {
            this.dropItem(Items.ghast_tear, 1);
        }

        dropCount = this.rand.nextInt(3) + this.rand.nextInt(1 + lootingModifier);

        for (int gunpowderIndex = 0; gunpowderIndex < dropCount; gunpowderIndex++)
        {
            this.dropItem(Items.gunpowder, 1);
        }
    }

    @Override
    protected float getSoundVolume()
    {
        return 10.0F;
    }

    @Override
    public boolean getCanSpawnHere()
    {
        return this.rand.nextInt(20) == 0 && super.getCanSpawnHere() && this.worldObj.getDifficulty() != EnumDifficulty.PEACEFUL;
    }

    @Override
    public int getMaxSpawnedInChunk()
    {
        return 1;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        super.writeEntityToNBT(tagCompound);
        tagCompound.setInteger("ExplosionPower", this.explosionStrength);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        super.readEntityFromNBT(tagCompund);

        if (tagCompund.hasKey("ExplosionPower", 99))
        {
            this.explosionStrength = tagCompund.getInteger("ExplosionPower");
        }
    }

    @Override
    public float getEyeHeight()
    {
        return 2.6F;
    }

    static class AIFireballAttack extends EntityAIBase
    {
        private EntityGhast parentEntity;
        public int attackTimer;

        public AIFireballAttack(EntityGhast ghast)
        {
            this.parentEntity = ghast;
        }

        @Override
        public boolean shouldExecute()
        {
            return this.parentEntity.getAttackTarget() != null;
        }

        @Override
        public void startExecuting()
        {
            this.attackTimer = 0;
        }

        @Override
        public void resetTask()
        {
            this.parentEntity.setAttacking(false);
        }

        @Override
        public void updateTask()
        {
            EntityLivingBase attackTarget = this.parentEntity.getAttackTarget();
            double attackRange = 64.0;

            if (attackTarget.getDistanceSqToEntity(this.parentEntity) < attackRange * attackRange && this.parentEntity.canEntityBeSeen(attackTarget))
            {
                World worldObj = this.parentEntity.worldObj;
                this.attackTimer++;

                if (this.attackTimer == 10)
                {
                    worldObj.playAuxSFXAtEntity(null, 1007, new BlockPos(this.parentEntity), 0);
                }

                if (this.attackTimer == 20)
                {
                    double spawnOffset = 4.0;
                    Vec3 vec3 = this.parentEntity.getLook(1.0F);
                    double accelX = attackTarget.posX - (this.parentEntity.posX + vec3.xCoord * spawnOffset);
                    double accelY = attackTarget.getEntityBoundingBox().minY
                                + attackTarget.height / 2.0F
                                - (0.5 + this.parentEntity.posY + this.parentEntity.height / 2.0F);
                    double accelZ = attackTarget.posZ - (this.parentEntity.posZ + vec3.zCoord * spawnOffset);
                    worldObj.playAuxSFXAtEntity(null, 1008, new BlockPos(this.parentEntity), 0);
                    EntityLargeFireball entityLargeFireball = new EntityLargeFireball(worldObj, this.parentEntity, accelX, accelY, accelZ);
                    entityLargeFireball.explosionPower = this.parentEntity.getFireballStrength();
                    entityLargeFireball.posX = this.parentEntity.posX + vec3.xCoord * spawnOffset;
                    entityLargeFireball.posY = this.parentEntity.posY + this.parentEntity.height / 2.0F + 0.5;
                    entityLargeFireball.posZ = this.parentEntity.posZ + vec3.zCoord * spawnOffset;
                    worldObj.spawnEntityInWorld(entityLargeFireball);
                    this.attackTimer = -40;
                }
            }
            else if (this.attackTimer > 0)
            {
                this.attackTimer--;
            }

            this.parentEntity.setAttacking(this.attackTimer > 10);
        }
    }

    static class AILookAround extends EntityAIBase
    {
        private EntityGhast parentEntity;

        public AILookAround(EntityGhast ghast)
        {
            this.parentEntity = ghast;
            this.setMutexBits(2);
        }

        @Override
        public boolean shouldExecute()
        {
            return true;
        }

        @Override
        public void updateTask()
        {
            if (this.parentEntity.getAttackTarget() == null)
            {
                this.parentEntity.renderYawOffset = this.parentEntity.rotationYaw = -(
                        (float)MathHelper.atan2(this.parentEntity.motionX, this.parentEntity.motionZ)
                    )
                    * 180.0F
                    / (float) Math.PI;
            }
            else
            {
                EntityLivingBase attackTarget = this.parentEntity.getAttackTarget();
                double lookRange = 64.0;

                if (attackTarget.getDistanceSqToEntity(this.parentEntity) < lookRange * lookRange)
                {
                    double targetDeltaX = attackTarget.posX - this.parentEntity.posX;
                    double targetDeltaZ = attackTarget.posZ - this.parentEntity.posZ;
                    this.parentEntity.renderYawOffset = this.parentEntity.rotationYaw = -((float)MathHelper.atan2(targetDeltaX, targetDeltaZ)) * 180.0F / (float) Math.PI;
                }
            }
        }
    }

    static class AIRandomFly extends EntityAIBase
    {
        private EntityGhast parentEntity;

        public AIRandomFly(EntityGhast ghast)
        {
            this.parentEntity = ghast;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute()
        {
            EntityMoveHelper moveHelper = this.parentEntity.getMoveHelper();

            if (!moveHelper.isUpdating())
            {
                return true;
            }

            double deltaX = moveHelper.getX() - this.parentEntity.posX;
            double deltaY = moveHelper.getY() - this.parentEntity.posY;
            double deltaZ = moveHelper.getZ() - this.parentEntity.posZ;
            double distanceSq = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
            return distanceSq < 1.0 || distanceSq > 3600.0;
        }

        @Override
        public boolean continueExecuting()
        {
            return false;
        }

        @Override
        public void startExecuting()
        {
            Random rng = this.parentEntity.getRNG();
            double x = this.parentEntity.posX + (rng.nextFloat() * 2.0F - 1.0F) * 16.0F;
            double y = this.parentEntity.posY + (rng.nextFloat() * 2.0F - 1.0F) * 16.0F;
            double z = this.parentEntity.posZ + (rng.nextFloat() * 2.0F - 1.0F) * 16.0F;
            this.parentEntity.getMoveHelper().setMoveTo(x, y, z, 1.0);
        }
    }

    static class GhastMoveHelper extends EntityMoveHelper
    {
        private EntityGhast parentEntity;
        private int courseChangeCooldown;

        public GhastMoveHelper(EntityGhast ghast)
        {
            super(ghast);
            this.parentEntity = ghast;
        }

        @Override
        public void onUpdateMoveHelper()
        {
            if (this.update)
            {
                double deltaX = this.posX - this.parentEntity.posX;
                double deltaY = this.posY - this.parentEntity.posY;
                double deltaZ = this.posZ - this.parentEntity.posZ;
                double distance = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;

                if (this.courseChangeCooldown-- <= 0)
                {
                    this.courseChangeCooldown = this.courseChangeCooldown + this.parentEntity.getRNG().nextInt(5) + 2;
                    distance = MathHelper.sqrt_double(distance);

                    if (this.isNotColliding(this.posX, this.posY, this.posZ, distance))
                    {
                        this.parentEntity.motionX += deltaX / distance * 0.1;
                        this.parentEntity.motionY += deltaY / distance * 0.1;
                        this.parentEntity.motionZ += deltaZ / distance * 0.1;
                    }
                    else
                    {
                        this.update = false;
                    }
                }
            }
        }

        private boolean isNotColliding(double x, double y, double z, double distance)
        {
            double stepX = (x - this.parentEntity.posX) / distance;
            double stepY = (y - this.parentEntity.posY) / distance;
            double stepZ = (z - this.parentEntity.posZ) / distance;
            AxisAlignedBB entityBoundingBox = this.parentEntity.getEntityBoundingBox();

            for (int index = 1; index < distance; index++)
            {
                entityBoundingBox = entityBoundingBox.offset(stepX, stepY, stepZ);

                if (!this.parentEntity.worldObj.getCollidingBoundingBoxes(this.parentEntity, entityBoundingBox).isEmpty())
                {
                    return false;
                }
            }

            return true;
        }
    }
}
