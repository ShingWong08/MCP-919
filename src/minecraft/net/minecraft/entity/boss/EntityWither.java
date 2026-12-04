package net.minecraft.entity.boss;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.potion.PotionEffect;
import net.minecraft.stats.AchievementList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

public class EntityWither extends EntityMob implements IBossDisplayData, IRangedAttackMob
{
    private float[] xRotationHeads = new float[2];
    private float[] yRotationHeads = new float[2];
    private float[] xRotOHeads = new float[2];
    private float[] yRotOHeads = new float[2];
    private int[] nextHeadUpdate = new int[2];
    private int[] idleHeadUpdates = new int[2];
    private int blockBreakCounter;
    private static final Predicate<Entity> attackEntitySelector = new Predicate<Entity>()
    {
        public boolean apply(Entity p_apply_1_)
        {
            return p_apply_1_ instanceof EntityLivingBase && ((EntityLivingBase)p_apply_1_).getCreatureAttribute() != EnumCreatureAttribute.UNDEAD;
        }
    };

    public EntityWither(World worldIn)
    {
        super(worldIn);
        this.setHealth(this.getMaxHealth());
        this.setSize(0.9F, 3.5F);
        this.isImmuneToFire = true;
        ((PathNavigateGround)this.getNavigator()).setCanSwim(true);
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIArrowAttack(this, 1.0, 40, 20.0F));
        this.tasks.addTask(5, new EntityAIWander(this, 1.0));
        this.tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(7, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityLiving.class, 0, false, false, attackEntitySelector));
        this.experienceValue = 50;
    }

    @Override
    protected void entityInit()
    {
        super.entityInit();
        this.dataWatcher.addObject(17, new Integer(0));
        this.dataWatcher.addObject(18, new Integer(0));
        this.dataWatcher.addObject(19, new Integer(0));
        this.dataWatcher.addObject(20, new Integer(0));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        super.writeEntityToNBT(tagCompound);
        tagCompound.setInteger("Invul", this.getInvulTime());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        super.readEntityFromNBT(tagCompund);
        this.setInvulTime(tagCompund.getInteger("Invul"));
    }

    @Override
    protected String getLivingSound()
    {
        return "mob.wither.idle";
    }

    @Override
    protected String getHurtSound()
    {
        return "mob.wither.hurt";
    }

    @Override
    protected String getDeathSound()
    {
        return "mob.wither.death";
    }

    @Override
    public void onLivingUpdate()
    {
        this.motionY *= 0.6F;

        if (!this.worldObj.isRemote && this.getWatchedTargetId(0) > 0)
        {
            Entity entity = this.worldObj.getEntityByID(this.getWatchedTargetId(0));

            if (entity != null)
            {
                if (this.posY < entity.posY || !this.isArmored() && this.posY < entity.posY + 5.0)
                {
                    if (this.motionY < 0.0)
                    {
                        this.motionY = 0.0;
                    }

                    this.motionY = this.motionY + (0.5 - this.motionY) * 0.6F;
                }

                double targetDeltaX = entity.posX - this.posX;
                double targetDeltaZ = entity.posZ - this.posZ;
                double targetDistanceSq = targetDeltaX * targetDeltaX + targetDeltaZ * targetDeltaZ;

                if (targetDistanceSq > 9.0)
                {
                    double targetDistance = MathHelper.sqrt_double(targetDistanceSq);
                    this.motionX = this.motionX + (targetDeltaX / targetDistance * 0.5 - this.motionX) * 0.6F;
                    this.motionZ = this.motionZ + (targetDeltaZ / targetDistance * 0.5 - this.motionZ) * 0.6F;
                }
            }
        }

        if (this.motionX * this.motionX + this.motionZ * this.motionZ > 0.05F)
        {
            this.rotationYaw = (float)MathHelper.atan2(this.motionZ, this.motionX) * (180.0F / (float)Math.PI) - 90.0F;
        }

        super.onLivingUpdate();

        for (int index = 0; index < 2; index++)
        {
            this.yRotOHeads[index] = this.yRotationHeads[index];
            this.xRotOHeads[index] = this.xRotationHeads[index];
        }

        for (int sideHeadIndex = 0; sideHeadIndex < 2; sideHeadIndex++)
        {
            int watchedTargetId = this.getWatchedTargetId(sideHeadIndex + 1);
            Entity headTarget = null;

            if (watchedTargetId > 0)
            {
                headTarget = this.worldObj.getEntityByID(watchedTargetId);
            }

            if (headTarget != null)
            {
                double headX = this.getHeadX(sideHeadIndex + 1);
                double headY = this.getHeadY(sideHeadIndex + 1);
                double headZ = this.getHeadZ(sideHeadIndex + 1);
                double lookDeltaX = headTarget.posX - headX;
                double lookDeltaY = headTarget.posY + headTarget.getEyeHeight() - headY;
                double lookDeltaZ = headTarget.posZ - headZ;
                double lookHorizontalDistance = MathHelper.sqrt_double(lookDeltaX * lookDeltaX + lookDeltaZ * lookDeltaZ);
                float targetHeadYaw = (float)(MathHelper.atan2(lookDeltaZ, lookDeltaX) * 180.0 / (float) Math.PI) - 90.0F;
                float targetHeadPitch = (float)(-(MathHelper.atan2(lookDeltaY, lookHorizontalDistance) * 180.0 / (float) Math.PI));
                this.xRotationHeads[sideHeadIndex] = this.rotlerp(this.xRotationHeads[sideHeadIndex], targetHeadPitch, 40.0F);
                this.yRotationHeads[sideHeadIndex] = this.rotlerp(this.yRotationHeads[sideHeadIndex], targetHeadYaw, 10.0F);
            }
            else
            {
                this.yRotationHeads[sideHeadIndex] = this.rotlerp(this.yRotationHeads[sideHeadIndex], this.renderYawOffset, 10.0F);
            }
        }

        boolean isArmored = this.isArmored();

        for (int headIndex = 0; headIndex < 3; headIndex++)
        {
            double particleHeadX = this.getHeadX(headIndex);
            double particleHeadY = this.getHeadY(headIndex);
            double particleHeadZ = this.getHeadZ(headIndex);
            this.worldObj
            .spawnParticle(
                EnumParticleTypes.SMOKE_NORMAL,
                particleHeadX + this.rand.nextGaussian() * 0.3F,
                particleHeadY + this.rand.nextGaussian() * 0.3F,
                particleHeadZ + this.rand.nextGaussian() * 0.3F,
                0.0,
                0.0,
                0.0
            );

            if (isArmored && this.worldObj.rand.nextInt(4) == 0)
            {
                this.worldObj
                .spawnParticle(
                    EnumParticleTypes.SPELL_MOB,
                    particleHeadX + this.rand.nextGaussian() * 0.3F,
                    particleHeadY + this.rand.nextGaussian() * 0.3F,
                    particleHeadZ + this.rand.nextGaussian() * 0.3F,
                    0.7F,
                    0.7F,
                    0.5
                );
            }
        }

        if (this.getInvulTime() > 0)
        {
            for (int particleIndex = 0; particleIndex < 3; particleIndex++)
            {
                this.worldObj
                .spawnParticle(
                    EnumParticleTypes.SPELL_MOB,
                    this.posX + this.rand.nextGaussian() * 1.0,
                    this.posY + this.rand.nextFloat() * 3.3F,
                    this.posZ + this.rand.nextGaussian() * 1.0,
                    0.7F,
                    0.7F,
                    0.9F
                );
            }
        }
    }

    @Override
    protected void updateAITasks()
    {
        if (this.getInvulTime() > 0)
        {
            int time = this.getInvulTime() - 1;

            if (time <= 0)
            {
                this.worldObj
                .newExplosion(
                    this,
                    this.posX,
                    this.posY + this.getEyeHeight(),
                    this.posZ,
                    7.0F,
                    false,
                    this.worldObj.getGameRules().getBoolean("mobGriefing")
                );
                this.worldObj.playBroadcastSound(1013, new BlockPos(this), 0);
            }

            this.setInvulTime(time);

            if (this.ticksExisted % 10 == 0)
            {
                this.heal(10.0F);
            }
        }
        else
        {
            super.updateAITasks();

            for (int index = 1; index < 3; index++)
            {
                if (this.ticksExisted >= this.nextHeadUpdate[index - 1])
                {
                    this.nextHeadUpdate[index - 1] = this.ticksExisted + 10 + this.rand.nextInt(10);

                    if ((this.worldObj.getDifficulty() == EnumDifficulty.NORMAL || this.worldObj.getDifficulty() == EnumDifficulty.HARD)
                            && this.idleHeadUpdates[index - 1]++ > 15)
                    {
                        float horizontalSpread = 10.0F;
                        float verticalSpread = 5.0F;
                        double randomDoubleInRange = MathHelper.getRandomDoubleInRange(this.rand, this.posX - horizontalSpread, this.posX + horizontalSpread);
                        double randomTargetY = MathHelper.getRandomDoubleInRange(this.rand, this.posY - verticalSpread, this.posY + verticalSpread);
                        double randomTargetZ = MathHelper.getRandomDoubleInRange(this.rand, this.posZ - horizontalSpread, this.posZ + horizontalSpread);
                        this.launchWitherSkullToCoords(index + 1, randomDoubleInRange, randomTargetY, randomTargetZ, true);
                        this.idleHeadUpdates[index - 1] = 0;
                    }

                    int watchedTargetId = this.getWatchedTargetId(index);

                    if (watchedTargetId > 0)
                    {
                        Entity entity = this.worldObj.getEntityByID(watchedTargetId);

                        if (entity == null || !entity.isEntityAlive() || this.getDistanceSqToEntity(entity) > 900.0 || !this.canEntityBeSeen(entity))
                        {
                            this.updateWatchedTargetId(index, 0);
                        }
                        else if (entity instanceof EntityPlayer && ((EntityPlayer)entity).capabilities.disableDamage)
                        {
                            this.updateWatchedTargetId(index, 0);
                        }
                        else
                        {
                            this.launchWitherSkullToEntity(index + 1, (EntityLivingBase)entity);
                            this.nextHeadUpdate[index - 1] = this.ticksExisted + 40 + this.rand.nextInt(20);
                            this.idleHeadUpdates[index - 1] = 0;
                        }
                    }
                    else
                    {
                        List<EntityLivingBase> entities = this.worldObj
                                                      .getEntitiesWithinAABB(
                                                          EntityLivingBase.class,
                                                          this.getEntityBoundingBox().expand(20.0, 8.0, 20.0),
                                                          Predicates.and(attackEntitySelector, EntitySelectors.NOT_SPECTATING)
                                                      );

                        for (int attempt = 0; attempt < 10 && !entities.isEmpty(); attempt++)
                        {
                            EntityLivingBase entityLivingBase = entities.get(this.rand.nextInt(entities.size()));

                            if (entityLivingBase != this && entityLivingBase.isEntityAlive() && this.canEntityBeSeen(entityLivingBase))
                            {
                                if (entityLivingBase instanceof EntityPlayer)
                                {
                                    if (!((EntityPlayer)entityLivingBase).capabilities.disableDamage)
                                    {
                                        this.updateWatchedTargetId(index, entityLivingBase.getEntityId());
                                    }
                                }
                                else
                                {
                                    this.updateWatchedTargetId(index, entityLivingBase.getEntityId());
                                }

                                break;
                            }

                            entities.remove(entityLivingBase);
                        }
                    }
                }
            }

            if (this.getAttackTarget() != null)
            {
                this.updateWatchedTargetId(0, this.getAttackTarget().getEntityId());
            }
            else
            {
                this.updateWatchedTargetId(0, 0);
            }

            if (this.blockBreakCounter > 0)
            {
                this.blockBreakCounter--;

                if (this.blockBreakCounter == 0 && this.worldObj.getGameRules().getBoolean("mobGriefing"))
                {
                    int baseY = MathHelper.floor_double(this.posY);
                    int baseX = MathHelper.floor_double(this.posX);
                    int baseZ = MathHelper.floor_double(this.posZ);
                    boolean destroyedAnyBlock = false;

                    for (int offsetX = -1; offsetX <= 1; offsetX++)
                    {
                        for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
                        {
                            for (int offsetY = 0; offsetY <= 3; offsetY++)
                            {
                                int x = baseX + offsetX;
                                int y = baseY + offsetY;
                                int z = baseZ + offsetZ;
                                BlockPos blockPos = new BlockPos(x, y, z);
                                Block block = this.worldObj.getBlockState(blockPos).getBlock();

                                if (block.getMaterial() != Material.air && canDestroyBlock(block))
                                {
                                    destroyedAnyBlock = this.worldObj.destroyBlock(blockPos, true) || destroyedAnyBlock;
                                }
                            }
                        }
                    }

                    if (destroyedAnyBlock)
                    {
                        this.worldObj.playAuxSFXAtEntity(null, 1012, new BlockPos(this), 0);
                    }
                }
            }

            if (this.ticksExisted % 20 == 0)
            {
                this.heal(1.0F);
            }
        }
    }

    public static boolean canDestroyBlock(Block blockIn)
    {
        return blockIn != Blocks.bedrock
               && blockIn != Blocks.end_portal
               && blockIn != Blocks.end_portal_frame
               && blockIn != Blocks.command_block
               && blockIn != Blocks.barrier;
    }

    /**
     * Initializes this Wither's explosion sequence and makes it invulnerable. Called immediately after spawning.
     */
    public void ignite()
    {
        this.setInvulTime(220);
        this.setHealth(this.getMaxHealth() / 3.0F);
    }

    @Override
    public void setInWeb()
    {
    }

    @Override
    public int getTotalArmorValue()
    {
        return 4;
    }

    private double getHeadX(int head)
    {
        if (head <= 0)
        {
            return this.posX;
        }

        float headAngle = (this.renderYawOffset + 180 * (head - 1)) / 180.0F * (float) Math.PI;
        float cosHeadAngle = MathHelper.cos(headAngle);
        return this.posX + cosHeadAngle * 1.3;
    }

    private double getHeadY(int head)
    {
        return head <= 0 ? this.posY + 3.0 : this.posY + 2.2;
    }

    private double getHeadZ(int head)
    {
        if (head <= 0)
        {
            return this.posZ;
        }

        float headAngle = (this.renderYawOffset + 180 * (head - 1)) / 180.0F * (float) Math.PI;
        float sinHeadAngle = MathHelper.sin(headAngle);
        return this.posZ + sinHeadAngle * 1.3;
    }

    private float rotlerp(float currentAngle, float targetAngle, float maxIncrement)
    {
        float angleChange = MathHelper.wrapAngleTo180_float(targetAngle - currentAngle);

        if (angleChange > maxIncrement)
        {
            angleChange = maxIncrement;
        }

        if (angleChange < -maxIncrement)
        {
            angleChange = -maxIncrement;
        }

        return currentAngle + angleChange;
    }

    private void launchWitherSkullToEntity(int head, EntityLivingBase target)
    {
        this.launchWitherSkullToCoords(
            head,
            target.posX,
            target.posY + target.getEyeHeight() * 0.5,
            target.posZ,
            head == 0 && this.rand.nextFloat() < 0.001F
        );
    }

    private void launchWitherSkullToCoords(int head, double x, double y, double z, boolean invulnerable)
    {
        this.worldObj.playAuxSFXAtEntity(null, 1014, new BlockPos(this), 0);
        double headX = this.getHeadX(head);
        double headY = this.getHeadY(head);
        double headZ = this.getHeadZ(head);
        double accelX = x - headX;
        double accelY = y - headY;
        double accelZ = z - headZ;
        EntityWitherSkull entityWitherSkull = new EntityWitherSkull(this.worldObj, this, accelX, accelY, accelZ);

        if (invulnerable)
        {
            entityWitherSkull.setInvulnerable(true);
        }

        entityWitherSkull.posY = headY;
        entityWitherSkull.posX = headX;
        entityWitherSkull.posZ = headZ;
        this.worldObj.spawnEntityInWorld(entityWitherSkull);
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor)
    {
        this.launchWitherSkullToEntity(0, target);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.isEntityInvulnerable(source))
        {
            return false;
        }

        if (source == DamageSource.drown || source.getEntity() instanceof EntityWither)
        {
            return false;
        }

        if (this.getInvulTime() > 0 && source != DamageSource.outOfWorld)
        {
            return false;
        }

        if (this.isArmored())
        {
            Entity sourceOfDamage = source.getSourceOfDamage();

            if (sourceOfDamage instanceof EntityArrow)
            {
                return false;
            }
        }

        Entity damageDealer = source.getEntity();

        if (damageDealer != null
                && !(damageDealer instanceof EntityPlayer)
                && damageDealer instanceof EntityLivingBase
                && ((EntityLivingBase)damageDealer).getCreatureAttribute() == this.getCreatureAttribute())
        {
            return false;
        }

        if (this.blockBreakCounter <= 0)
        {
            this.blockBreakCounter = 20;
        }

        for (int index = 0; index < this.idleHeadUpdates.length; index++)
        {
            this.idleHeadUpdates[index] = this.idleHeadUpdates[index] + 3;
        }

        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier)
    {
        EntityItem entityItem = this.dropItem(Items.nether_star, 1);

        if (entityItem != null)
        {
            entityItem.setNoDespawn();
        }

        if (!this.worldObj.isRemote)
        {
            for (EntityPlayer entityPlayer : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.getEntityBoundingBox().expand(50.0, 100.0, 50.0)))
            {
                entityPlayer.triggerAchievement(AchievementList.killWither);
            }
        }
    }

    @Override
    protected void despawnEntity()
    {
        this.entityAge = 0;
    }

    @Override
    public int getBrightnessForRender(float partialTicks)
    {
        return 15728880;
    }

    @Override
    public void fall(float distance, float damageMultiplier)
    {
    }

    @Override
    public void addPotionEffect(PotionEffect potioneffectIn)
    {
    }

    @Override
    protected void applyEntityAttributes()
    {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(300.0);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.6F);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40.0);
    }

    /**
     * Returns the current yaw of the given side head of the Wither.
     */
    public float getHeadYRotation(int headIndex)
    {
        return this.yRotationHeads[headIndex];
    }

    /**
     * Returns the current pitch of the given side head of the Wither.
     */
    public float getHeadXRotation(int headIndex)
    {
        return this.xRotationHeads[headIndex];
    }

    public int getInvulTime()
    {
        return this.dataWatcher.getWatchableObjectInt(20);
    }

    public void setInvulTime(int time)
    {
        this.dataWatcher.updateObject(20, time);
    }

    public int getWatchedTargetId(int head)
    {
        return this.dataWatcher.getWatchableObjectInt(17 + head);
    }

    public void updateWatchedTargetId(int targetOffset, int newId)
    {
        this.dataWatcher.updateObject(17 + targetOffset, newId);
    }

    public boolean isArmored()
    {
        return this.getHealth() <= this.getMaxHealth() / 2.0F;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute()
    {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    public void mountEntity(Entity entityIn)
    {
        this.ridingEntity = null;
    }
}
