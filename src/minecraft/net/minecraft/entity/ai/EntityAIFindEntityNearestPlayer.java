package net.minecraft.entity.ai;

import com.google.common.base.Predicate;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.Team;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class EntityAIFindEntityNearestPlayer extends EntityAIBase
{
    private static final Logger LOGGER = LogManager.getLogger();
    private EntityLiving entityLiving;
    private final Predicate<Entity> predicate;
    private final EntityAINearestAttackableTarget.Sorter sorter;
    private EntityLivingBase entityTarget;

    public EntityAIFindEntityNearestPlayer(EntityLiving entityLivingIn)
    {
        this.entityLiving = entityLivingIn;

        if (entityLivingIn instanceof EntityCreature)
        {
            LOGGER.warn("Use NearestAttackableTargetGoal.class for PathfinerMob mobs!");
        }

        this.predicate = new Predicate<Entity>()
        {
            public boolean apply(Entity p_apply_1_)
            {
                if (!(p_apply_1_ instanceof EntityPlayer))
                {
                    return false;
                }

                if (((EntityPlayer)p_apply_1_).capabilities.disableDamage)
                {
                    return false;
                }

                double targetRange = EntityAIFindEntityNearestPlayer.this.maxTargetRange();

                if (p_apply_1_.isSneaking())
                {
                    targetRange *= 0.8F;
                }

                if (p_apply_1_.isInvisible())
                {
                    float armorVisibility = ((EntityPlayer)p_apply_1_).getArmorVisibility();

                    if (armorVisibility < 0.1F)
                    {
                        armorVisibility = 0.1F;
                    }

                    targetRange *= 0.7F * armorVisibility;
                }

                return p_apply_1_.getDistanceToEntity(EntityAIFindEntityNearestPlayer.this.entityLiving) > targetRange
                       ? false
                       : EntityAITarget.isSuitableTarget(EntityAIFindEntityNearestPlayer.this.entityLiving, (EntityLivingBase)p_apply_1_, false, true);
            }
        };
        this.sorter = new EntityAINearestAttackableTarget.Sorter(entityLivingIn);
    }

    @Override
    public boolean shouldExecute()
    {
        double x = this.maxTargetRange();
        List<EntityPlayer> entities = this.entityLiving
                                  .worldObj
                                  .getEntitiesWithinAABB(EntityPlayer.class, this.entityLiving.getEntityBoundingBox().expand(x, 4.0, x), this.predicate);
        Collections.sort(entities, this.sorter);

        if (entities.isEmpty())
        {
            return false;
        }

        this.entityTarget = entities.get(0);
        return true;
    }

    @Override
    public boolean continueExecuting()
    {
        EntityLivingBase attackTarget = this.entityLiving.getAttackTarget();

        if (attackTarget == null)
        {
            return false;
        }

        if (!attackTarget.isEntityAlive())
        {
            return false;
        }

        if (attackTarget instanceof EntityPlayer && ((EntityPlayer)attackTarget).capabilities.disableDamage)
        {
            return false;
        }

        Team team = this.entityLiving.getTeam();
        Team targetTeam = attackTarget.getTeam();

        if (team != null && targetTeam == team)
        {
            return false;
        }

        double targetRange = this.maxTargetRange();
        return this.entityLiving.getDistanceSqToEntity(attackTarget) > targetRange * targetRange
               ? false
               : !(attackTarget instanceof EntityPlayerMP) || !((EntityPlayerMP)attackTarget).theItemInWorldManager.isCreative();
    }

    @Override
    public void startExecuting()
    {
        this.entityLiving.setAttackTarget(this.entityTarget);
        super.startExecuting();
    }

    @Override
    public void resetTask()
    {
        this.entityLiving.setAttackTarget(null);
        super.startExecuting();
    }

    protected double maxTargetRange()
    {
        IAttributeInstance entityAttribute = this.entityLiving.getEntityAttribute(SharedMonsterAttributes.followRange);
        return entityAttribute == null ? 16.0 : entityAttribute.getAttributeValue();
    }
}
