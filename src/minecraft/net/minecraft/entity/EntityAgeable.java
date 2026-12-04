package net.minecraft.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public abstract class EntityAgeable extends EntityCreature
{
    protected int growingAge;
    protected int forcedAge;
    protected int forcedAgeTimer;
    private float ageWidth = -1.0F;
    private float ageHeight;

    public EntityAgeable(World worldIn)
    {
        super(worldIn);
    }

    public abstract EntityAgeable createChild(EntityAgeable ageable);

    @Override
    public boolean interact(EntityPlayer player)
    {
        ItemStack currentItem = player.inventory.getCurrentItem();

        if (currentItem != null && currentItem.getItem() == Items.spawn_egg)
        {
            if (!this.worldObj.isRemote)
            {
                Class<? extends Entity> oclass = EntityList.getClassFromID(currentItem.getMetadata());

                if (oclass != null && this.getClass() == oclass)
                {
                    EntityAgeable entityAgeable = this.createChild(this);

                    if (entityAgeable != null)
                    {
                        entityAgeable.setGrowingAge(-24000);
                        entityAgeable.setLocationAndAngles(this.posX, this.posY, this.posZ, 0.0F, 0.0F);
                        this.worldObj.spawnEntityInWorld(entityAgeable);

                        if (currentItem.hasDisplayName())
                        {
                            entityAgeable.setCustomNameTag(currentItem.getDisplayName());
                        }

                        if (!player.capabilities.isCreativeMode)
                        {
                            currentItem.stackSize--;

                            if (currentItem.stackSize <= 0)
                            {
                                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                            }
                        }
                    }
                }
            }

            return true;
        }
        else
        {
            return false;
        }
    }

    @Override
    protected void entityInit()
    {
        super.entityInit();
        this.dataWatcher.addObject(12, (byte)0);
    }

    public int getGrowingAge()
    {
        return this.worldObj.isRemote ? this.dataWatcher.getWatchableObjectByte(12) : this.growingAge;
    }

    /**
     * Increases this entity's age, optionally updating {@link #forcedAge}. If the entity is an adult (if the entity's
     * age is greater than or equal to 0) then the entity's age will be set to {@link #forcedAge}.
     *  
     * @param growthSeconds Number of seconds to grow this entity by. The entity's age will be increased by 20 times
     * this number (i.e. this number converted to ticks).
     * @param updateForcedAge If true, updates {@link #forcedAge} and {@link #forcedAgeTimer}
     */
    public void ageUp(int growthSeconds, boolean updateForcedAge)
    {
        int growingAge = this.getGrowingAge();
        int previousAge = growingAge;
        growingAge += growthSeconds * 20;

        if (growingAge > 0)
        {
            growingAge = 0;

            if (previousAge < 0)
            {
                this.onGrowingAdult();
            }
        }

        int ageIncrease = growingAge - previousAge;
        this.setGrowingAge(growingAge);

        if (updateForcedAge)
        {
            this.forcedAge += ageIncrease;

            if (this.forcedAgeTimer == 0)
            {
                this.forcedAgeTimer = 40;
            }
        }

        if (this.getGrowingAge() == 0)
        {
            this.setGrowingAge(this.forcedAge);
        }
    }

    public void addGrowth(int growth)
    {
        this.ageUp(growth, false);
    }

    public void setGrowingAge(int age)
    {
        this.dataWatcher.updateObject(12, (byte)MathHelper.clamp_int(age, -1, 1));
        this.growingAge = age;
        this.setScaleForAge(this.isChild());
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        super.writeEntityToNBT(tagCompound);
        tagCompound.setInteger("Age", this.getGrowingAge());
        tagCompound.setInteger("ForcedAge", this.forcedAge);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        super.readEntityFromNBT(tagCompund);
        this.setGrowingAge(tagCompund.getInteger("Age"));
        this.forcedAge = tagCompund.getInteger("ForcedAge");
    }

    @Override
    public void onLivingUpdate()
    {
        super.onLivingUpdate();

        if (this.worldObj.isRemote)
        {
            if (this.forcedAgeTimer > 0)
            {
                if (this.forcedAgeTimer % 4 == 0)
                {
                    this.worldObj
                    .spawnParticle(
                        EnumParticleTypes.VILLAGER_HAPPY,
                        this.posX + this.rand.nextFloat() * this.width * 2.0F - this.width,
                        this.posY + 0.5 + this.rand.nextFloat() * this.height,
                        this.posZ + this.rand.nextFloat() * this.width * 2.0F - this.width,
                        0.0,
                        0.0,
                        0.0
                    );
                }

                this.forcedAgeTimer--;
            }

            this.setScaleForAge(this.isChild());
        }
        else
        {
            int growingAge = this.getGrowingAge();

            if (growingAge < 0)
            {
                this.setGrowingAge(++growingAge);

                if (growingAge == 0)
                {
                    this.onGrowingAdult();
                }
            }
            else if (growingAge > 0)
            {
                this.setGrowingAge(--growingAge);
            }
        }
    }

    protected void onGrowingAdult()
    {
    }

    @Override
    public boolean isChild()
    {
        return this.getGrowingAge() < 0;
    }

    public void setScaleForAge(boolean child)
    {
        this.setScale(child ? 0.5F : 1.0F);
    }

    @Override
    protected final void setSize(float width, float height)
    {
        boolean wasSizeSet = this.ageWidth > 0.0F;
        this.ageWidth = width;
        this.ageHeight = height;

        if (!wasSizeSet)
        {
            this.setScale(1.0F);
        }
    }

    protected final void setScale(float scale)
    {
        super.setSize(this.ageWidth * scale, this.ageHeight * scale);
    }
}
