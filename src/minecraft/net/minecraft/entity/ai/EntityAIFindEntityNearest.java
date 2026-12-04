package net.minecraft.entity.ai;

import com.google.common.base.Predicate;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class EntityAIFindEntityNearest extends EntityAIBase
{
    private static final Logger LOGGER = LogManager.getLogger();
    private EntityLiving mob;
    private final Predicate<EntityLivingBase> predicate;
    private final EntityAINearestAttackableTarget.Sorter sorter;
    private EntityLivingBase target;
    private Class<? extends EntityLivingBase> classToCheck;

    public EntityAIFindEntityNearest(EntityLiving mobIn, Class<? extends EntityLivingBase> targetClass)
    {
        this.mob = mobIn;
        this.classToCheck = targetClass;

        if (mobIn instanceof EntityCreature)
        {
            LOGGER.warn("Use NearestAttackableTargetGoal.class for PathfinerMob mobs!");
        }

        this.predicate = new Predicate<EntityLivingBase>()
        {
            public boolean apply(EntityLivingBase p_apply_1_)
            {
                double followRange = EntityAIFindEntityNearest.this.getFollowRange();

                if (p_apply_1_.isSneaking())
                {
                    followRange *= 0.8F;
                }

                if (p_apply_1_.isInvisible())
                {
                    return false;
                }
                else
                {
                    return p_apply_1_.getDistanceToEntity(EntityAIFindEntityNearest.this.mob) > followRange
                           ? false
                           : EntityAITarget.isSuitableTarget(EntityAIFindEntityNearest.this.mob, p_apply_1_, false, true);
                }
            }
        };
        this.sorter = new EntityAINearestAttackableTarget.Sorter(mobIn);
    }

    @Override
    public boolean shouldExecute()
    {
        double followRange = this.getFollowRange();
        List<EntityLivingBase> entities = this.mob
                                      .worldObj
                                      .getEntitiesWithinAABB(this.classToCheck, this.mob.getEntityBoundingBox().expand(followRange, 4.0, followRange), this.predicate);
        Collections.sort(entities, this.sorter);

        if (entities.isEmpty())
        {
            return false;
        }

        this.target = entities.get(0);
        return true;
    }

    @Override
    public boolean continueExecuting()
    {
        EntityLivingBase attackTarget = this.mob.getAttackTarget();

        if (attackTarget == null)
        {
            return false;
        }

        if (!attackTarget.isEntityAlive())
        {
            return false;
        }

        double followRange = this.getFollowRange();
        return this.mob.getDistanceSqToEntity(attackTarget) > followRange * followRange
               ? false
               : !(attackTarget instanceof EntityPlayerMP) || !((EntityPlayerMP)attackTarget).theItemInWorldManager.isCreative();
    }

    @Override
    public void startExecuting()
    {
        this.mob.setAttackTarget(this.target);
        super.startExecuting();
    }

    @Override
    public void resetTask()
    {
        this.mob.setAttackTarget(null);
        super.startExecuting();
    }

    protected double getFollowRange()
    {
        IAttributeInstance entityAttribute = this.mob.getEntityAttribute(SharedMonsterAttributes.followRange);
        return entityAttribute == null ? 16.0 : entityAttribute.getAttributeValue();
    }
}
