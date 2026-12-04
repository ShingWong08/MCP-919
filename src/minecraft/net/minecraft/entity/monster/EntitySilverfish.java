package net.minecraft.entity.monster;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSilverfish;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class EntitySilverfish extends EntityMob
{
    private EntitySilverfish.AISummonSilverfish summonSilverfish;

    public EntitySilverfish(World worldIn)
    {
        super(worldIn);
        this.setSize(0.4F, 0.3F);
        this.tasks.addTask(1, new EntityAISwimming(this));
        this.tasks.addTask(3, this.summonSilverfish = new EntitySilverfish.AISummonSilverfish(this));
        this.tasks.addTask(4, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.0, false));
        this.tasks.addTask(5, new EntitySilverfish.AIHideInStone(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
    }

    @Override
    public double getYOffset()
    {
        return 0.2;
    }

    @Override
    public float getEyeHeight()
    {
        return 0.1F;
    }

    @Override
    protected void applyEntityAttributes()
    {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8.0);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1.0);
    }

    @Override
    protected boolean canTriggerWalking()
    {
        return false;
    }

    @Override
    protected String getLivingSound()
    {
        return "mob.silverfish.say";
    }

    @Override
    protected String getHurtSound()
    {
        return "mob.silverfish.hit";
    }

    @Override
    protected String getDeathSound()
    {
        return "mob.silverfish.kill";
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.isEntityInvulnerable(source))
        {
            return false;
        }

        if (source instanceof EntityDamageSource || source == DamageSource.magic)
        {
            this.summonSilverfish.notifyHurt();
        }

        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected void playStepSound(BlockPos pos, Block blockIn)
    {
        this.playSound("mob.silverfish.step", 0.15F, 1.0F);
    }

    @Override
    protected Item getDropItem()
    {
        return null;
    }

    @Override
    public void onUpdate()
    {
        this.renderYawOffset = this.rotationYaw;
        super.onUpdate();
    }

    @Override
    public float getBlockPathWeight(BlockPos pos)
    {
        return this.worldObj.getBlockState(pos.down()).getBlock() == Blocks.stone ? 10.0F : super.getBlockPathWeight(pos);
    }

    @Override
    protected boolean isValidLightLevel()
    {
        return true;
    }

    @Override
    public boolean getCanSpawnHere()
    {
        if (super.getCanSpawnHere())
        {
            EntityPlayer closestPlayerToEntity = this.worldObj.getClosestPlayerToEntity(this, 5.0);
            return closestPlayerToEntity == null;
        }
        else
        {
            return false;
        }
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute()
    {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    static class AIHideInStone extends EntityAIWander
    {
        private final EntitySilverfish silverfish;
        private EnumFacing facing;
        private boolean doMerge;

        public AIHideInStone(EntitySilverfish silverfishIn)
        {
            super(silverfishIn, 1.0, 10);
            this.silverfish = silverfishIn;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute()
        {
            if (this.silverfish.getAttackTarget() != null)
            {
                return false;
            }

            if (!this.silverfish.getNavigator().noPath())
            {
                return false;
            }

            Random rng = this.silverfish.getRNG();

            if (rng.nextInt(10) == 0)
            {
                this.facing = EnumFacing.random(rng);
                BlockPos blockPos = new BlockPos(this.silverfish.posX, this.silverfish.posY + 0.5, this.silverfish.posZ)
                .offset(this.facing);
                IBlockState blockState = this.silverfish.worldObj.getBlockState(blockPos);

                if (BlockSilverfish.canContainSilverfish(blockState))
                {
                    this.doMerge = true;
                    return true;
                }
            }

            this.doMerge = false;
            return super.shouldExecute();
        }

        @Override
        public boolean continueExecuting()
        {
            return this.doMerge ? false : super.continueExecuting();
        }

        @Override
        public void startExecuting()
        {
            if (!this.doMerge)
            {
                super.startExecuting();
            }
            else
            {
                World worldObj = this.silverfish.worldObj;
                BlockPos blockPos = new BlockPos(this.silverfish.posX, this.silverfish.posY + 0.5, this.silverfish.posZ)
                .offset(this.facing);
                IBlockState blockState = worldObj.getBlockState(blockPos);

                if (BlockSilverfish.canContainSilverfish(blockState))
                {
                    worldObj.setBlockState(
                        blockPos,
                        Blocks.monster_egg.getDefaultState().withProperty(BlockSilverfish.VARIANT, BlockSilverfish.EnumType.forModelBlock(blockState)),
                        3
                    );
                    this.silverfish.spawnExplosionParticle();
                    this.silverfish.setDead();
                }
            }
        }
    }

    static class AISummonSilverfish extends EntityAIBase
    {
        private EntitySilverfish silverfish;
        private int lookForFriends;

        public AISummonSilverfish(EntitySilverfish silverfishIn)
        {
            this.silverfish = silverfishIn;
        }

        public void notifyHurt()
        {
            if (this.lookForFriends == 0)
            {
                this.lookForFriends = 20;
            }
        }

        @Override
        public boolean shouldExecute()
        {
            return this.lookForFriends > 0;
        }

        @Override
        public void updateTask()
        {
            this.lookForFriends--;

            if (this.lookForFriends <= 0)
            {
                World worldObj = this.silverfish.worldObj;
                Random rng = this.silverfish.getRNG();
                BlockPos blockPos = new BlockPos(this.silverfish);

                for (int index = 0; index <= 5 && index >= -5; index = index <= 0 ? 1 - index : 0 - index)
                {
                    for (int offsetX = 0; offsetX <= 10 && offsetX >= -10; offsetX = offsetX <= 0 ? 1 - offsetX : 0 - offsetX)
                    {
                        for (int offsetZ = 0; offsetZ <= 10 && offsetZ >= -10; offsetZ = offsetZ <= 0 ? 1 - offsetZ : 0 - offsetZ)
                        {
                            BlockPos nearbyPos = blockPos.add(offsetX, index, offsetZ);
                            IBlockState blockState = worldObj.getBlockState(nearbyPos);

                            if (blockState.getBlock() == Blocks.monster_egg)
                            {
                                if (worldObj.getGameRules().getBoolean("mobGriefing"))
                                {
                                    worldObj.destroyBlock(nearbyPos, true);
                                }
                                else
                                {
                                    worldObj.setBlockState(nearbyPos, blockState.getValue(BlockSilverfish.VARIANT).getModelBlock(), 3);
                                }

                                if (rng.nextBoolean())
                                {
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
