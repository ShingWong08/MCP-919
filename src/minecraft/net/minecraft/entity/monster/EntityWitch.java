package net.minecraft.entity.monster;

import java.util.List;
import java.util.UUID;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class EntityWitch extends EntityMob implements IRangedAttackMob
{
    private static final UUID MODIFIER_UUID = UUID.fromString("5CD17E52-A79A-43D3-A529-90FDE04B181E");
    private static final AttributeModifier MODIFIER = new AttributeModifier(MODIFIER_UUID, "Drinking speed penalty", -0.25, 0).setSaved(false);
    private static final Item[] witchDrops = new Item[]
    {
        Items.glowstone_dust,
        Items.sugar,
        Items.redstone,
        Items.spider_eye,
        Items.glass_bottle,
        Items.gunpowder,
        Items.stick,
        Items.stick
    };
    private int witchAttackTimer;

    public EntityWitch(World worldIn)
    {
        super(worldIn);
        this.setSize(0.6F, 1.95F);
        this.tasks.addTask(1, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIArrowAttack(this, 1.0, 60, 10.0F));
        this.tasks.addTask(2, new EntityAIWander(this, 1.0));
        this.tasks.addTask(3, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(3, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
    }

    @Override
    protected void entityInit()
    {
        super.entityInit();
        this.getDataWatcher().addObject(21, (byte)0);
    }

    @Override
    protected String getLivingSound()
    {
        return null;
    }

    @Override
    protected String getHurtSound()
    {
        return null;
    }

    @Override
    protected String getDeathSound()
    {
        return null;
    }

    public void setAggressive(boolean aggressive)
    {
        this.getDataWatcher().updateObject(21, Byte.valueOf((byte)(aggressive ? 1 : 0)));
    }

    public boolean getAggressive()
    {
        return this.getDataWatcher().getWatchableObjectByte(21) == 1;
    }

    @Override
    protected void applyEntityAttributes()
    {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(26.0);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25);
    }

    @Override
    public void onLivingUpdate()
    {
        if (!this.worldObj.isRemote)
        {
            if (this.getAggressive())
            {
                if (this.witchAttackTimer-- <= 0)
                {
                    this.setAggressive(false);
                    ItemStack heldItem = this.getHeldItem();
                    this.setCurrentItemOrArmor(0, null);

                    if (heldItem != null && heldItem.getItem() == Items.potionitem)
                    {
                        List<PotionEffect> effects = Items.potionitem.getEffects(heldItem);

                        if (effects != null)
                        {
                            for (PotionEffect potionEffect : effects)
                            {
                                this.addPotionEffect(new PotionEffect(potionEffect));
                            }
                        }
                    }

                    this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).removeModifier(MODIFIER);
                }
            }
            else
            {
                int meta = -1;

                if (this.rand.nextFloat() < 0.15F && this.isInsideOfMaterial(Material.water) && !this.isPotionActive(Potion.waterBreathing))
                {
                    meta = 8237;
                }
                else if (this.rand.nextFloat() < 0.15F && this.isBurning() && !this.isPotionActive(Potion.fireResistance))
                {
                    meta = 16307;
                }
                else if (this.rand.nextFloat() < 0.05F && this.getHealth() < this.getMaxHealth())
                {
                    meta = 16341;
                }
                else if (this.rand.nextFloat() < 0.25F
                         && this.getAttackTarget() != null
                         && !this.isPotionActive(Potion.moveSpeed)
                         && this.getAttackTarget().getDistanceSqToEntity(this) > 121.0)
                {
                    meta = 16274;
                }
                else if (this.rand.nextFloat() < 0.25F
                         && this.getAttackTarget() != null
                         && !this.isPotionActive(Potion.moveSpeed)
                         && this.getAttackTarget().getDistanceSqToEntity(this) > 121.0)
                {
                    meta = 16274;
                }

                if (meta > -1)
                {
                    this.setCurrentItemOrArmor(0, new ItemStack(Items.potionitem, 1, meta));
                    this.witchAttackTimer = this.getHeldItem().getMaxItemUseDuration();
                    this.setAggressive(true);
                    IAttributeInstance entityAttribute = this.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
                    entityAttribute.removeModifier(MODIFIER);
                    entityAttribute.applyModifier(MODIFIER);
                }
            }

            if (this.rand.nextFloat() < 7.5E-4F)
            {
                this.worldObj.setEntityState(this, (byte)15);
            }
        }

        super.onLivingUpdate();
    }

    @Override
    public void handleStatusUpdate(byte id)
    {
        if (id == 15)
        {
            for (int index = 0; index < this.rand.nextInt(35) + 10; index++)
            {
                this.worldObj
                .spawnParticle(
                    EnumParticleTypes.SPELL_WITCH,
                    this.posX + this.rand.nextGaussian() * 0.13F,
                    this.getEntityBoundingBox().maxY + 0.5 + this.rand.nextGaussian() * 0.13F,
                    this.posZ + this.rand.nextGaussian() * 0.13F,
                    0.0,
                    0.0,
                    0.0
                );
            }
        }
        else
        {
            super.handleStatusUpdate(id);
        }
    }

    @Override
    protected float applyPotionDamageCalculations(DamageSource source, float damage)
    {
        damage = super.applyPotionDamageCalculations(source, damage);

        if (source.getEntity() == this)
        {
            damage = 0.0F;
        }

        if (source.isMagicDamage())
        {
            damage = (float)(damage * 0.15);
        }

        return damage;
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier)
    {
        int dropTypeCount = this.rand.nextInt(3) + 1;

        for (int index = 0; index < dropTypeCount; index++)
        {
            int itemCount = this.rand.nextInt(3);
            Item item = witchDrops[this.rand.nextInt(witchDrops.length)];

            if (lootingModifier > 0)
            {
                itemCount += this.rand.nextInt(lootingModifier + 1);
            }

            for (int droppedCount = 0; droppedCount < itemCount; droppedCount++)
            {
                this.dropItem(item, 1);
            }
        }
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor)
    {
        if (!this.getAggressive())
        {
            EntityPotion entityPotion = new EntityPotion(this.worldObj, this, 32732);
            double targetEyeY = target.posY + target.getEyeHeight() - 1.1F;
            entityPotion.rotationPitch -= -20.0F;
            double x = target.posX + target.motionX - this.posX;
            double deltaY = targetEyeY - this.posY;
            double z = target.posZ + target.motionZ - this.posZ;
            float horizontalDistance = MathHelper.sqrt_double(x * x + z * z);

            if (horizontalDistance >= 8.0F && !target.isPotionActive(Potion.moveSlowdown))
            {
                entityPotion.setPotionDamage(32698);
            }
            else if (target.getHealth() >= 8.0F && !target.isPotionActive(Potion.poison))
            {
                entityPotion.setPotionDamage(32660);
            }
            else if (horizontalDistance <= 3.0F && !target.isPotionActive(Potion.weakness) && this.rand.nextFloat() < 0.25F)
            {
                entityPotion.setPotionDamage(32696);
            }

            entityPotion.setThrowableHeading(x, deltaY + horizontalDistance * 0.2F, z, 0.75F, 8.0F);
            this.worldObj.spawnEntityInWorld(entityPotion);
        }
    }

    @Override
    public float getEyeHeight()
    {
        return 1.62F;
    }
}
