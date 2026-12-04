package net.minecraft.entity;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.google.common.collect.Maps;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.ServersideAttributeMap;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.network.play.server.S04PacketEntityEquipment;
import net.minecraft.network.play.server.S0BPacketAnimation;
import net.minecraft.network.play.server.S0DPacketCollectItem;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.CombatTracker;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public abstract class EntityLivingBase extends Entity
{
    private static final UUID sprintingSpeedBoostModifierUUID = UUID.fromString("662A6B8D-DA3E-4C1C-8813-96EA6097278D");
    private static final AttributeModifier sprintingSpeedBoostModifier = new AttributeModifier(sprintingSpeedBoostModifierUUID, "Sprinting speed boost", 0.3F, 2).setSaved(false);
    private BaseAttributeMap attributeMap;
    private final CombatTracker _combatTracker = new CombatTracker(this);
    private final Map<Integer, PotionEffect> activePotionsMap = Maps.newHashMap();
    private final ItemStack[] previousEquipment = new ItemStack[5];
    public boolean isSwingInProgress;
    public int swingProgressInt;
    public int arrowHitTimer;
    public int hurtTime;
    public int maxHurtTime;
    public float attackedAtYaw;
    public int deathTime;
    public float prevSwingProgress;
    public float swingProgress;
    public float prevLimbSwingAmount;
    public float limbSwingAmount;
    public float limbSwing;
    public int maxHurtResistantTime = 20;
    public float prevCameraPitch;
    public float cameraPitch;
    public float randomUnused2;
    public float randomUnused1;
    public float renderYawOffset;
    public float prevRenderYawOffset;
    public float rotationYawHead;
    public float prevRotationYawHead;
    public float jumpMovementFactor = 0.02F;
    protected EntityPlayer attackingPlayer;
    protected int recentlyHit;
    protected boolean dead;
    protected int entityAge;
    protected float prevOnGroundSpeedFactor;
    protected float onGroundSpeedFactor;
    protected float movedDistance;
    protected float prevMovedDistance;
    protected float unused180;
    protected int scoreValue;
    protected float lastDamage;
    protected boolean isJumping;
    public float moveStrafing;
    public float moveForward;
    protected float randomYawVelocity;
    protected int newPosRotationIncrements;
    protected double newPosX;
    protected double newPosY;
    protected double newPosZ;
    protected double newRotationYaw;
    protected double newRotationPitch;
    private boolean potionsNeedUpdate = true;
    private EntityLivingBase entityLivingToAttack;
    private int revengeTimer;
    private EntityLivingBase lastAttacker;
    private int lastAttackerTime;
    private float landMovementFactor;
    private int jumpTicks;
    private float absorptionAmount;

    @Override
    public void onKillCommand()
    {
        this.attackEntityFrom(DamageSource.outOfWorld, Float.MAX_VALUE);
    }

    public EntityLivingBase(World worldIn)
    {
        super(worldIn);
        this.applyEntityAttributes();
        this.setHealth(this.getMaxHealth());
        this.preventEntitySpawning = true;
        this.randomUnused1 = (float)((Math.random() + 1.0) * 0.01F);
        this.setPosition(this.posX, this.posY, this.posZ);
        this.randomUnused2 = (float)Math.random() * 12398.0F;
        this.rotationYaw = (float)(Math.random() * (float) Math.PI * 2.0);
        this.rotationYawHead = this.rotationYaw;
        this.stepHeight = 0.6F;
    }

    @Override
    protected void entityInit()
    {
        this.dataWatcher.addObject(7, 0);
        this.dataWatcher.addObject(8, (byte)0);
        this.dataWatcher.addObject(9, (byte)0);
        this.dataWatcher.addObject(6, 1.0F);
    }

    protected void applyEntityAttributes()
    {
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.maxHealth);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.knockbackResistance);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.movementSpeed);
    }

    @Override
    protected void updateFallState(double y, boolean onGroundIn, Block blockIn, BlockPos pos)
    {
        if (!this.isInWater())
        {
            this.handleWaterMovement();
        }

        if (!this.worldObj.isRemote && this.fallDistance > 3.0F && onGroundIn)
        {
            IBlockState blockState = this.worldObj.getBlockState(pos);
            Block block = blockState.getBlock();
            float extraFallDistance = MathHelper.ceiling_float_int(this.fallDistance - 3.0F);

            if (block.getMaterial() != Material.air)
            {
                double particleIntensity = Math.min(0.2F + extraFallDistance / 15.0F, 10.0F);

                if (particleIntensity > 2.5)
                {
                    particleIntensity = 2.5;
                }

                int numberOfParticles = (int)(150.0 * particleIntensity);
                ((WorldServer)this.worldObj)
                .spawnParticle(
                    EnumParticleTypes.BLOCK_DUST,
                    this.posX,
                    this.posY,
                    this.posZ,
                    numberOfParticles,
                    0.0,
                    0.0,
                    0.0,
                    0.15F,
                    Block.getStateId(blockState)
                );
            }
        }

        super.updateFallState(y, onGroundIn, blockIn, pos);
    }

    public boolean canBreatheUnderwater()
    {
        return false;
    }

    @Override
    public void onEntityUpdate()
    {
        this.prevSwingProgress = this.swingProgress;
        super.onEntityUpdate();
        this.worldObj.theProfiler.startSection("livingEntityBaseTick");
        boolean isPlayer = this instanceof EntityPlayer;

        if (this.isEntityAlive())
        {
            if (this.isEntityInsideOpaqueBlock())
            {
                this.attackEntityFrom(DamageSource.inWall, 1.0F);
            }
            else if (isPlayer && !this.worldObj.getWorldBorder().contains(this.getEntityBoundingBox()))
            {
                double remainingBuffer = this.worldObj.getWorldBorder().getClosestDistance(this) + this.worldObj.getWorldBorder().getDamageBuffer();

                if (remainingBuffer < 0.0)
                {
                    this.attackEntityFrom(DamageSource.inWall, Math.max(1, MathHelper.floor_double(-remainingBuffer * this.worldObj.getWorldBorder().getDamageAmount())));
                }
            }
        }

        if (this.isImmuneToFire() || this.worldObj.isRemote)
        {
            this.extinguish();
        }

        boolean hasDamageDisabled = isPlayer && ((EntityPlayer)this).capabilities.disableDamage;

        if (this.isEntityAlive())
        {
            if (this.isInsideOfMaterial(Material.water))
            {
                if (!this.canBreatheUnderwater() && !this.isPotionActive(Potion.waterBreathing.id) && !hasDamageDisabled)
                {
                    this.setAir(this.decreaseAirSupply(this.getAir()));

                    if (this.getAir() == -20)
                    {
                        this.setAir(0);

                        for (int index = 0; index < 8; index++)
                        {
                            float bubbleOffsetX = this.rand.nextFloat() - this.rand.nextFloat();
                            float bubbleOffsetY = this.rand.nextFloat() - this.rand.nextFloat();
                            float bubbleOffsetZ = this.rand.nextFloat() - this.rand.nextFloat();
                            this.worldObj
                            .spawnParticle(
                                EnumParticleTypes.WATER_BUBBLE,
                                this.posX + bubbleOffsetX,
                                this.posY + bubbleOffsetY,
                                this.posZ + bubbleOffsetZ,
                                this.motionX,
                                this.motionY,
                                this.motionZ
                            );
                        }

                        this.attackEntityFrom(DamageSource.drown, 2.0F);
                    }
                }

                if (!this.worldObj.isRemote && this.isRiding() && this.ridingEntity instanceof EntityLivingBase)
                {
                    this.mountEntity(null);
                }
            }
            else
            {
                this.setAir(300);
            }
        }

        if (this.isEntityAlive() && this.isWet())
        {
            this.extinguish();
        }

        this.prevCameraPitch = this.cameraPitch;

        if (this.hurtTime > 0)
        {
            this.hurtTime--;
        }

        if (this.hurtResistantTime > 0 && !(this instanceof EntityPlayerMP))
        {
            this.hurtResistantTime--;
        }

        if (this.getHealth() <= 0.0F)
        {
            this.onDeathUpdate();
        }

        if (this.recentlyHit > 0)
        {
            this.recentlyHit--;
        }
        else
        {
            this.attackingPlayer = null;
        }

        if (this.lastAttacker != null && !this.lastAttacker.isEntityAlive())
        {
            this.lastAttacker = null;
        }

        if (this.entityLivingToAttack != null)
        {
            if (!this.entityLivingToAttack.isEntityAlive())
            {
                this.setRevengeTarget(null);
            }
            else if (this.ticksExisted - this.revengeTimer > 100)
            {
                this.setRevengeTarget(null);
            }
        }

        this.updatePotionEffects();
        this.prevMovedDistance = this.movedDistance;
        this.prevRenderYawOffset = this.renderYawOffset;
        this.prevRotationYawHead = this.rotationYawHead;
        this.prevRotationYaw = this.rotationYaw;
        this.prevRotationPitch = this.rotationPitch;
        this.worldObj.theProfiler.endSection();
    }

    public boolean isChild()
    {
        return false;
    }

    protected void onDeathUpdate()
    {
        this.deathTime++;

        if (this.deathTime == 20)
        {
            if (!this.worldObj.isRemote
                    && (this.recentlyHit > 0 || this.isPlayer())
                    && this.canDropLoot()
                    && this.worldObj.getGameRules().getBoolean("doMobLoot"))
            {
                int experiencePoints = this.getExperiencePoints(this.attackingPlayer);

                while (experiencePoints > 0)
                {
                    int xpSplit = EntityXPOrb.getXPSplit(experiencePoints);
                    experiencePoints -= xpSplit;
                    this.worldObj.spawnEntityInWorld(new EntityXPOrb(this.worldObj, this.posX, this.posY, this.posZ, xpSplit));
                }
            }

            this.setDead();

            for (int index = 0; index < 20; index++)
            {
                double xOffset = this.rand.nextGaussian() * 0.02;
                double yOffset = this.rand.nextGaussian() * 0.02;
                double zOffset = this.rand.nextGaussian() * 0.02;
                this.worldObj
                .spawnParticle(
                    EnumParticleTypes.EXPLOSION_NORMAL,
                    this.posX + this.rand.nextFloat() * this.width * 2.0F - this.width,
                    this.posY + this.rand.nextFloat() * this.height,
                    this.posZ + this.rand.nextFloat() * this.width * 2.0F - this.width,
                    xOffset,
                    yOffset,
                    zOffset
                );
            }
        }
    }

    protected boolean canDropLoot()
    {
        return !this.isChild();
    }

    protected int decreaseAirSupply(int air)
    {
        int respiration = EnchantmentHelper.getRespiration(this);
        return respiration > 0 && this.rand.nextInt(respiration + 1) > 0 ? air : air - 1;
    }

    protected int getExperiencePoints(EntityPlayer player)
    {
        return 0;
    }

    protected boolean isPlayer()
    {
        return false;
    }

    public Random getRNG()
    {
        return this.rand;
    }

    public EntityLivingBase getAITarget()
    {
        return this.entityLivingToAttack;
    }

    public int getRevengeTimer()
    {
        return this.revengeTimer;
    }

    public void setRevengeTarget(EntityLivingBase livingBase)
    {
        this.entityLivingToAttack = livingBase;
        this.revengeTimer = this.ticksExisted;
    }

    public EntityLivingBase getLastAttacker()
    {
        return this.lastAttacker;
    }

    public int getLastAttackerTime()
    {
        return this.lastAttackerTime;
    }

    public void setLastAttacker(Entity entityIn)
    {
        if (entityIn instanceof EntityLivingBase)
        {
            this.lastAttacker = (EntityLivingBase)entityIn;
        }
        else
        {
            this.lastAttacker = null;
        }

        this.lastAttackerTime = this.ticksExisted;
    }

    public int getAge()
    {
        return this.entityAge;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        tagCompound.setFloat("HealF", this.getHealth());
        tagCompound.setShort("Health", (short)Math.ceil(this.getHealth()));
        tagCompound.setShort("HurtTime", (short)this.hurtTime);
        tagCompound.setInteger("HurtByTimestamp", this.revengeTimer);
        tagCompound.setShort("DeathTime", (short)this.deathTime);
        tagCompound.setFloat("AbsorptionAmount", this.getAbsorptionAmount());

        for (ItemStack itemStack : this.getInventory())
        {
            if (itemStack != null)
            {
                this.attributeMap.removeAttributeModifiers(itemStack.getAttributeModifiers());
            }
        }

        tagCompound.setTag("Attributes", SharedMonsterAttributes.writeBaseAttributeMapToNBT(this.getAttributeMap()));

        for (ItemStack reappliedStack : this.getInventory())
        {
            if (reappliedStack != null)
            {
                this.attributeMap.applyAttributeModifiers(reappliedStack.getAttributeModifiers());
            }
        }

        if (!this.activePotionsMap.isEmpty())
        {
            NBTTagList nbtTagList = new NBTTagList();

            for (PotionEffect potionEffect : this.activePotionsMap.values())
            {
                nbtTagList.appendTag(potionEffect.writeCustomPotionEffectToNBT(new NBTTagCompound()));
            }

            tagCompound.setTag("ActiveEffects", nbtTagList);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        this.setAbsorptionAmount(tagCompund.getFloat("AbsorptionAmount"));

        if (tagCompund.hasKey("Attributes", 9) && this.worldObj != null && !this.worldObj.isRemote)
        {
            SharedMonsterAttributes.setAttributeModifiers(this.getAttributeMap(), tagCompund.getTagList("Attributes", 10));
        }

        if (tagCompund.hasKey("ActiveEffects", 9))
        {
            NBTTagList tagList = tagCompund.getTagList("ActiveEffects", 10);

            for (int index = 0; index < tagList.tagCount(); index++)
            {
                NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
                PotionEffect potionEffect = PotionEffect.readCustomPotionEffectFromNBT(compoundTagAt);

                if (potionEffect != null)
                {
                    this.activePotionsMap.put(potionEffect.getPotionID(), potionEffect);
                }
            }
        }

        if (tagCompund.hasKey("HealF", 99))
        {
            this.setHealth(tagCompund.getFloat("HealF"));
        }
        else
        {
            NBTBase tag = tagCompund.getTag("Health");

            if (tag == null)
            {
                this.setHealth(this.getMaxHealth());
            }
            else if (tag.getId() == 5)
            {
                this.setHealth(((NBTTagFloat)tag).getFloat());
            }
            else if (tag.getId() == 2)
            {
                this.setHealth(((NBTTagShort)tag).getShort());
            }
        }

        this.hurtTime = tagCompund.getShort("HurtTime");
        this.deathTime = tagCompund.getShort("DeathTime");
        this.revengeTimer = tagCompund.getInteger("HurtByTimestamp");
    }

    protected void updatePotionEffects()
    {
        Iterator<Integer> iterator = this.activePotionsMap.keySet().iterator();

        while (iterator.hasNext())
        {
            Integer integer = iterator.next();
            PotionEffect potionEffect = this.activePotionsMap.get(integer);

            if (!potionEffect.onUpdate(this))
            {
                if (!this.worldObj.isRemote)
                {
                    iterator.remove();
                    this.onFinishedPotionEffect(potionEffect);
                }
            }
            else if (potionEffect.getDuration() % 600 == 0)
            {
                this.onChangedPotionEffect(potionEffect, false);
            }
        }

        if (this.potionsNeedUpdate)
        {
            if (!this.worldObj.isRemote)
            {
                this.updatePotionMetadata();
            }

            this.potionsNeedUpdate = false;
        }

        int watchableObjectInt = this.dataWatcher.getWatchableObjectInt(7);
        boolean isAmbient = this.dataWatcher.getWatchableObjectByte(8) > 0;

        if (watchableObjectInt > 0)
        {
            boolean shouldSpawnParticle = false;

            if (!this.isInvisible())
            {
                shouldSpawnParticle = this.rand.nextBoolean();
            }
            else
            {
                shouldSpawnParticle = this.rand.nextInt(15) == 0;
            }

            if (isAmbient)
            {
                shouldSpawnParticle &= this.rand.nextInt(5) == 0;
            }

            if (shouldSpawnParticle && watchableObjectInt > 0)
            {
                double xOffset = (watchableObjectInt >> 16 & 0xFF) / 255.0;
                double yOffset = (watchableObjectInt >> 8 & 0xFF) / 255.0;
                double zOffset = (watchableObjectInt >> 0 & 0xFF) / 255.0;
                this.worldObj
                .spawnParticle(
                    isAmbient ? EnumParticleTypes.SPELL_MOB_AMBIENT : EnumParticleTypes.SPELL_MOB,
                    this.posX + (this.rand.nextDouble() - 0.5) * this.width,
                    this.posY + this.rand.nextDouble() * this.height,
                    this.posZ + (this.rand.nextDouble() - 0.5) * this.width,
                    xOffset,
                    yOffset,
                    zOffset
                );
            }
        }
    }

    protected void updatePotionMetadata()
    {
        if (this.activePotionsMap.isEmpty())
        {
            this.resetPotionEffectMetadata();
            this.setInvisible(false);
        }
        else
        {
            int newData = PotionHelper.calcPotionLiquidColor(this.activePotionsMap.values());
            this.dataWatcher.updateObject(8, Byte.valueOf((byte)(PotionHelper.getAreAmbient(this.activePotionsMap.values()) ? 1 : 0)));
            this.dataWatcher.updateObject(7, newData);
            this.setInvisible(this.isPotionActive(Potion.invisibility.id));
        }
    }

    protected void resetPotionEffectMetadata()
    {
        this.dataWatcher.updateObject(8, (byte)0);
        this.dataWatcher.updateObject(7, 0);
    }

    public void clearActivePotions()
    {
        Iterator<Integer> iterator = this.activePotionsMap.keySet().iterator();

        while (iterator.hasNext())
        {
            Integer integer = iterator.next();
            PotionEffect potionEffect = this.activePotionsMap.get(integer);

            if (!this.worldObj.isRemote)
            {
                iterator.remove();
                this.onFinishedPotionEffect(potionEffect);
            }
        }
    }

    public Collection<PotionEffect> getActivePotionEffects()
    {
        return this.activePotionsMap.values();
    }

    public boolean isPotionActive(int potionId)
    {
        return this.activePotionsMap.containsKey(potionId);
    }

    public boolean isPotionActive(Potion potionIn)
    {
        return this.activePotionsMap.containsKey(potionIn.id);
    }

    public PotionEffect getActivePotionEffect(Potion potionIn)
    {
        return this.activePotionsMap.get(potionIn.id);
    }

    public void addPotionEffect(PotionEffect potioneffectIn)
    {
        if (this.isPotionApplicable(potioneffectIn))
        {
            if (this.activePotionsMap.containsKey(potioneffectIn.getPotionID()))
            {
                this.activePotionsMap.get(potioneffectIn.getPotionID()).combine(potioneffectIn);
                this.onChangedPotionEffect(this.activePotionsMap.get(potioneffectIn.getPotionID()), true);
            }
            else
            {
                this.activePotionsMap.put(potioneffectIn.getPotionID(), potioneffectIn);
                this.onNewPotionEffect(potioneffectIn);
            }
        }
    }

    public boolean isPotionApplicable(PotionEffect potioneffectIn)
    {
        if (this.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD)
        {
            int potionID = potioneffectIn.getPotionID();

            if (potionID == Potion.regeneration.id || potionID == Potion.poison.id)
            {
                return false;
            }
        }

        return true;
    }

    public boolean isEntityUndead()
    {
        return this.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD;
    }

    public void removePotionEffectClient(int potionId)
    {
        this.activePotionsMap.remove(potionId);
    }

    public void removePotionEffect(int potionId)
    {
        PotionEffect potionEffect = this.activePotionsMap.remove(potionId);

        if (potionEffect != null)
        {
            this.onFinishedPotionEffect(potionEffect);
        }
    }

    protected void onNewPotionEffect(PotionEffect id)
    {
        this.potionsNeedUpdate = true;

        if (!this.worldObj.isRemote)
        {
            Potion.potionTypes[id.getPotionID()].applyAttributesModifiersToEntity(this, this.getAttributeMap(), id.getAmplifier());
        }
    }

    protected void onChangedPotionEffect(PotionEffect id, boolean reapply)
    {
        this.potionsNeedUpdate = true;

        if (reapply && !this.worldObj.isRemote)
        {
            Potion.potionTypes[id.getPotionID()].removeAttributesModifiersFromEntity(this, this.getAttributeMap(), id.getAmplifier());
            Potion.potionTypes[id.getPotionID()].applyAttributesModifiersToEntity(this, this.getAttributeMap(), id.getAmplifier());
        }
    }

    protected void onFinishedPotionEffect(PotionEffect effect)
    {
        this.potionsNeedUpdate = true;

        if (!this.worldObj.isRemote)
        {
            Potion.potionTypes[effect.getPotionID()].removeAttributesModifiersFromEntity(this, this.getAttributeMap(), effect.getAmplifier());
        }
    }

    public void heal(float healAmount)
    {
        float health = this.getHealth();

        if (health > 0.0F)
        {
            this.setHealth(health + healAmount);
        }
    }

    public final float getHealth()
    {
        return this.dataWatcher.getWatchableObjectFloat(6);
    }

    public void setHealth(float health)
    {
        this.dataWatcher.updateObject(6, MathHelper.clamp_float(health, 0.0F, this.getMaxHealth()));
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.isEntityInvulnerable(source))
        {
            return false;
        }

        if (this.worldObj.isRemote)
        {
            return false;
        }

        this.entityAge = 0;

        if (this.getHealth() <= 0.0F)
        {
            return false;
        }

        if (source.isFireDamage() && this.isPotionActive(Potion.fireResistance))
        {
            return false;
        }

        if ((source == DamageSource.anvil || source == DamageSource.fallingBlock) && this.getEquipmentInSlot(4) != null)
        {
            this.getEquipmentInSlot(4).damageItem((int)(amount * 4.0F + this.rand.nextFloat() * amount * 2.0F), this);
            amount *= 0.75F;
        }

        this.limbSwingAmount = 1.5F;
        boolean isNewHit = true;

        if (this.hurtResistantTime > this.maxHurtResistantTime / 2.0F)
        {
            if (amount <= this.lastDamage)
            {
                return false;
            }

            this.damageEntity(source, amount - this.lastDamage);
            this.lastDamage = amount;
            isNewHit = false;
        }
        else
        {
            this.lastDamage = amount;
            this.hurtResistantTime = this.maxHurtResistantTime;
            this.damageEntity(source, amount);
            this.hurtTime = this.maxHurtTime = 10;
        }

        this.attackedAtYaw = 0.0F;
        Entity entity = source.getEntity();

        if (entity != null)
        {
            if (entity instanceof EntityLivingBase)
            {
                this.setRevengeTarget((EntityLivingBase)entity);
            }

            if (entity instanceof EntityPlayer)
            {
                this.recentlyHit = 100;
                this.attackingPlayer = (EntityPlayer)entity;
            }
            else if (entity instanceof EntityWolf)
            {
                EntityWolf entityWolf = (EntityWolf)entity;

                if (entityWolf.isTamed())
                {
                    this.recentlyHit = 100;
                    this.attackingPlayer = null;
                }
            }
        }

        if (isNewHit)
        {
            this.worldObj.setEntityState(this, (byte)2);

            if (source != DamageSource.drown)
            {
                this.setBeenAttacked();
            }

            if (entity != null)
            {
                double xRatio = entity.posX - this.posX;
                double zRatio;

                for (zRatio = entity.posZ - this.posZ; xRatio * xRatio + zRatio * zRatio < 1.0E-4; zRatio = (Math.random() - Math.random()) * 0.01)
                {
                    xRatio = (Math.random() - Math.random()) * 0.01;
                }

                this.attackedAtYaw = (float)(MathHelper.atan2(zRatio, xRatio) * 180.0 / (float) Math.PI - this.rotationYaw);
                this.knockBack(entity, amount, xRatio, zRatio);
            }
            else
            {
                this.attackedAtYaw = (int)(Math.random() * 2.0) * 180;
            }
        }

        if (this.getHealth() <= 0.0F)
        {
            String deathSound = this.getDeathSound();

            if (isNewHit && deathSound != null)
            {
                this.playSound(deathSound, this.getSoundVolume(), this.getSoundPitch());
            }

            this.onDeath(source);
        }
        else
        {
            String hurtSound = this.getHurtSound();

            if (isNewHit && hurtSound != null)
            {
                this.playSound(hurtSound, this.getSoundVolume(), this.getSoundPitch());
            }
        }

        return true;
    }

    public void renderBrokenItemStack(ItemStack stack)
    {
        this.playSound("random.break", 0.8F, 0.8F + this.worldObj.rand.nextFloat() * 0.4F);

        for (int index = 0; index < 5; index++)
        {
            Vec3 vec3 = new Vec3((this.rand.nextFloat() - 0.5) * 0.1, Math.random() * 0.1 + 0.1, 0.0);
            vec3 = vec3.rotatePitch(-this.rotationPitch * (float) Math.PI / 180.0F);
            vec3 = vec3.rotateYaw(-this.rotationYaw * (float) Math.PI / 180.0F);
            double y = -this.rand.nextFloat() * 0.6 - 0.3;
            Vec3 vec31 = new Vec3((this.rand.nextFloat() - 0.5) * 0.3, y, 0.6);
            vec31 = vec31.rotatePitch(-this.rotationPitch * (float) Math.PI / 180.0F);
            vec31 = vec31.rotateYaw(-this.rotationYaw * (float) Math.PI / 180.0F);
            vec31 = vec31.addVector(this.posX, this.posY + this.getEyeHeight(), this.posZ);
            this.worldObj
            .spawnParticle(
                EnumParticleTypes.ITEM_CRACK,
                vec31.xCoord,
                vec31.yCoord,
                vec31.zCoord,
                vec3.xCoord,
                vec3.yCoord + 0.05,
                vec3.zCoord,
                Item.getIdFromItem(stack.getItem())
            );
        }
    }

    public void onDeath(DamageSource cause)
    {
        Entity entity = cause.getEntity();
        EntityLivingBase attackingEntity = this.getAttackingEntity();

        if (this.scoreValue >= 0 && attackingEntity != null)
        {
            attackingEntity.addToPlayerScore(this, this.scoreValue);
        }

        if (entity != null)
        {
            entity.onKillEntity(this);
        }

        this.dead = true;
        this.getCombatTracker().reset();

        if (!this.worldObj.isRemote)
        {
            int lootingModifier = 0;

            if (entity instanceof EntityPlayer)
            {
                lootingModifier = EnchantmentHelper.getLootingModifier((EntityLivingBase)entity);
            }

            if (this.canDropLoot() && this.worldObj.getGameRules().getBoolean("doMobLoot"))
            {
                this.dropFewItems(this.recentlyHit > 0, lootingModifier);
                this.dropEquipment(this.recentlyHit > 0, lootingModifier);

                if (this.recentlyHit > 0 && this.rand.nextFloat() < 0.025F + lootingModifier * 0.01F)
                {
                    this.addRandomDrop();
                }
            }
        }

        this.worldObj.setEntityState(this, (byte)3);
    }

    protected void dropEquipment(boolean wasRecentlyHit, int lootingModifier)
    {
    }

    public void knockBack(Entity entityIn, float strength, double xRatio, double zRatio)
    {
        if (!(this.rand.nextDouble() < this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue()))
        {
            this.isAirBorne = true;
            float ratioLength = MathHelper.sqrt_double(xRatio * xRatio + zRatio * zRatio);
            float knockbackSpeed = 0.4F;
            this.motionX /= 2.0;
            this.motionY /= 2.0;
            this.motionZ /= 2.0;
            this.motionX -= xRatio / ratioLength * knockbackSpeed;
            this.motionY += knockbackSpeed;
            this.motionZ -= zRatio / ratioLength * knockbackSpeed;

            if (this.motionY > 0.4F)
            {
                this.motionY = 0.4F;
            }
        }
    }

    protected String getHurtSound()
    {
        return "game.neutral.hurt";
    }

    protected String getDeathSound()
    {
        return "game.neutral.die";
    }

    protected void addRandomDrop()
    {
    }

    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier)
    {
    }

    public boolean isOnLadder()
    {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.getEntityBoundingBox().minY);
        int z = MathHelper.floor_double(this.posZ);
        Block block = this.worldObj.getBlockState(new BlockPos(x, y, z)).getBlock();
        return (block == Blocks.ladder || block == Blocks.vine) && (!(this instanceof EntityPlayer) || !((EntityPlayer)this).isSpectator());
    }

    @Override
    public boolean isEntityAlive()
    {
        return !this.isDead && this.getHealth() > 0.0F;
    }

    @Override
    public void fall(float distance, float damageMultiplier)
    {
        super.fall(distance, damageMultiplier);
        PotionEffect activePotionEffect = this.getActivePotionEffect(Potion.jump);
        float jumpBoostReduction = activePotionEffect != null ? activePotionEffect.getAmplifier() + 1 : 0.0F;
        int damageValue = MathHelper.ceiling_float_int((distance - 3.0F - jumpBoostReduction) * damageMultiplier);

        if (damageValue > 0)
        {
            this.playSound(this.getFallSoundString(damageValue), 1.0F, 1.0F);
            this.attackEntityFrom(DamageSource.fall, damageValue);
            int x = MathHelper.floor_double(this.posX);
            int y = MathHelper.floor_double(this.posY - 0.2F);
            int z = MathHelper.floor_double(this.posZ);
            Block block = this.worldObj.getBlockState(new BlockPos(x, y, z)).getBlock();

            if (block.getMaterial() != Material.air)
            {
                Block.SoundType block$soundtype = block.stepSound;
                this.playSound(block$soundtype.getStepSound(), block$soundtype.getVolume() * 0.5F, block$soundtype.getFrequency() * 0.75F);
            }
        }
    }

    protected String getFallSoundString(int damageValue)
    {
        return damageValue > 4 ? "game.neutral.hurt.fall.big" : "game.neutral.hurt.fall.small";
    }

    @Override
    public void performHurtAnimation()
    {
        this.hurtTime = this.maxHurtTime = 10;
        this.attackedAtYaw = 0.0F;
    }

    public int getTotalArmorValue()
    {
        int totalArmor = 0;

        for (ItemStack itemStack : this.getInventory())
        {
            if (itemStack != null && itemStack.getItem() instanceof ItemArmor)
            {
                int damageReduceAmount = ((ItemArmor)itemStack.getItem()).damageReduceAmount;
                totalArmor += damageReduceAmount;
            }
        }

        return totalArmor;
    }

    protected void damageArmor(float damage)
    {
    }

    protected float applyArmorCalculations(DamageSource source, float damage)
    {
        if (!source.isUnblockable())
        {
            int armorDamageFactor = 25 - this.getTotalArmorValue();
            float scaledDamage = damage * armorDamageFactor;
            this.damageArmor(damage);
            damage = scaledDamage / 25.0F;
        }

        return damage;
    }

    protected float applyPotionDamageCalculations(DamageSource source, float damage)
    {
        if (source.isDamageAbsolute())
        {
            return damage;
        }

        if (this.isPotionActive(Potion.resistance) && source != DamageSource.outOfWorld)
        {
            int resistanceReduction = (this.getActivePotionEffect(Potion.resistance).getAmplifier() + 1) * 5;
            int resistanceFactor = 25 - resistanceReduction;
            float resistedDamage = damage * resistanceFactor;
            damage = resistedDamage / 25.0F;
        }

        if (damage <= 0.0F)
        {
            return 0.0F;
        }

        int enchantmentModifierDamage = EnchantmentHelper.getEnchantmentModifierDamage(this.getInventory(), source);

        if (enchantmentModifierDamage > 20)
        {
            enchantmentModifierDamage = 20;
        }

        if (enchantmentModifierDamage > 0 && enchantmentModifierDamage <= 20)
        {
            int enchantmentFactor = 25 - enchantmentModifierDamage;
            float enchantmentReducedDamage = damage * enchantmentFactor;
            damage = enchantmentReducedDamage / 25.0F;
        }

        return damage;
    }

    protected void damageEntity(DamageSource damageSrc, float damageAmount)
    {
        if (!this.isEntityInvulnerable(damageSrc))
        {
            damageAmount = this.applyArmorCalculations(damageSrc, damageAmount);
            damageAmount = this.applyPotionDamageCalculations(damageSrc, damageAmount);
            float damageBeforeAbsorption = damageAmount;
            damageAmount = Math.max(damageAmount - this.getAbsorptionAmount(), 0.0F);
            this.setAbsorptionAmount(this.getAbsorptionAmount() - (damageBeforeAbsorption - damageAmount));

            if (damageAmount != 0.0F)
            {
                float health = this.getHealth();
                this.setHealth(health - damageAmount);
                this.getCombatTracker().trackDamage(damageSrc, health, damageAmount);
                this.setAbsorptionAmount(this.getAbsorptionAmount() - damageAmount);
            }
        }
    }

    public CombatTracker getCombatTracker()
    {
        return this._combatTracker;
    }

    public EntityLivingBase getAttackingEntity()
    {
        if (this._combatTracker.getBestAttacker() != null)
        {
            return this._combatTracker.getBestAttacker();
        }
        else if (this.attackingPlayer != null)
        {
            return this.attackingPlayer;
        }
        else
        {
            return this.entityLivingToAttack != null ? this.entityLivingToAttack : null;
        }
    }

    public final float getMaxHealth()
    {
        return (float)this.getEntityAttribute(SharedMonsterAttributes.maxHealth).getAttributeValue();
    }

    public final int getArrowCountInEntity()
    {
        return this.dataWatcher.getWatchableObjectByte(9);
    }

    public final void setArrowCountInEntity(int count)
    {
        this.dataWatcher.updateObject(9, (byte)count);
    }

    private int getArmSwingAnimationEnd()
    {
        if (this.isPotionActive(Potion.digSpeed))
        {
            return 6 - (1 + this.getActivePotionEffect(Potion.digSpeed).getAmplifier()) * 1;
        }
        else
        {
            return this.isPotionActive(Potion.digSlowdown) ? 6 + (1 + this.getActivePotionEffect(Potion.digSlowdown).getAmplifier()) * 2 : 6;
        }
    }

    public void swingItem()
    {
        if (!this.isSwingInProgress || this.swingProgressInt >= this.getArmSwingAnimationEnd() / 2 || this.swingProgressInt < 0)
        {
            this.swingProgressInt = -1;
            this.isSwingInProgress = true;

            if (this.worldObj instanceof WorldServer)
            {
                ((WorldServer)this.worldObj).getEntityTracker().sendToAllTrackingEntity(this, new S0BPacketAnimation(this, 0));
            }
        }
    }

    @Override
    public void handleStatusUpdate(byte id)
    {
        if (id == 2)
        {
            this.limbSwingAmount = 1.5F;
            this.hurtResistantTime = this.maxHurtResistantTime;
            this.hurtTime = this.maxHurtTime = 10;
            this.attackedAtYaw = 0.0F;
            String hurtSound = this.getHurtSound();

            if (hurtSound != null)
            {
                this.playSound(this.getHurtSound(), this.getSoundVolume(), (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F);
            }

            this.attackEntityFrom(DamageSource.generic, 0.0F);
        }
        else if (id == 3)
        {
            String deathSound = this.getDeathSound();

            if (deathSound != null)
            {
                this.playSound(this.getDeathSound(), this.getSoundVolume(), (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F);
            }

            this.setHealth(0.0F);
            this.onDeath(DamageSource.generic);
        }
        else
        {
            super.handleStatusUpdate(id);
        }
    }

    @Override
    protected void kill()
    {
        this.attackEntityFrom(DamageSource.outOfWorld, 4.0F);
    }

    protected void updateArmSwingProgress()
    {
        int armSwingAnimationEnd = this.getArmSwingAnimationEnd();

        if (this.isSwingInProgress)
        {
            this.swingProgressInt++;

            if (this.swingProgressInt >= armSwingAnimationEnd)
            {
                this.swingProgressInt = 0;
                this.isSwingInProgress = false;
            }
        }
        else
        {
            this.swingProgressInt = 0;
        }

        this.swingProgress = (float)this.swingProgressInt / armSwingAnimationEnd;
    }

    public IAttributeInstance getEntityAttribute(IAttribute attribute)
    {
        return this.getAttributeMap().getAttributeInstance(attribute);
    }

    public BaseAttributeMap getAttributeMap()
    {
        if (this.attributeMap == null)
        {
            this.attributeMap = new ServersideAttributeMap();
        }

        return this.attributeMap;
    }

    public EnumCreatureAttribute getCreatureAttribute()
    {
        return EnumCreatureAttribute.UNDEFINED;
    }

    public abstract ItemStack getHeldItem();

    public abstract ItemStack getEquipmentInSlot(int slotIn);

    public abstract ItemStack getCurrentArmor(int slotIn);

    @Override
    public abstract void setCurrentItemOrArmor(int slotIn, ItemStack stack);

    @Override
    public void setSprinting(boolean sprinting)
    {
        super.setSprinting(sprinting);
        IAttributeInstance entityAttribute = this.getEntityAttribute(SharedMonsterAttributes.movementSpeed);

        if (entityAttribute.getModifier(sprintingSpeedBoostModifierUUID) != null)
        {
            entityAttribute.removeModifier(sprintingSpeedBoostModifier);
        }

        if (sprinting)
        {
            entityAttribute.applyModifier(sprintingSpeedBoostModifier);
        }
    }

    @Override
    public abstract ItemStack[] getInventory();

    protected float getSoundVolume()
    {
        return 1.0F;
    }

    protected float getSoundPitch()
    {
        return this.isChild()
               ? (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.5F
               : (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F;
    }

    protected boolean isMovementBlocked()
    {
        return this.getHealth() <= 0.0F;
    }

    public void dismountEntity(Entity entityIn)
    {
        double posX = entityIn.posX;
        double y = entityIn.getEntityBoundingBox().minY + entityIn.height;
        double posZ = entityIn.posZ;
        int searchRadius = 1;

        for (int index = -searchRadius; index <= searchRadius; index++)
        {
            for (int offsetZ = -searchRadius; offsetZ < searchRadius; offsetZ++)
            {
                if (index != 0 || offsetZ != 0)
                {
                    int x = (int)(this.posX + index);
                    int z = (int)(this.posZ + offsetZ);
                    AxisAlignedBB axisAlignedBB = this.getEntityBoundingBox().offset(index, 1.0, offsetZ);

                    if (this.worldObj.getCollisionBoxes(axisAlignedBB).isEmpty())
                    {
                        if (World.doesBlockHaveSolidTopSurface(this.worldObj, new BlockPos(x, (int)this.posY, z)))
                        {
                            this.setPositionAndUpdate(this.posX + index, this.posY + 1.0, this.posZ + offsetZ);
                            return;
                        }

                        if (World.doesBlockHaveSolidTopSurface(this.worldObj, new BlockPos(x, (int)this.posY - 1, z))
                                || this.worldObj.getBlockState(new BlockPos(x, (int)this.posY - 1, z)).getBlock().getMaterial()
                                == Material.water)
                        {
                            posX = this.posX + index;
                            y = this.posY + 1.0;
                            posZ = this.posZ + offsetZ;
                        }
                    }
                }
            }
        }

        this.setPositionAndUpdate(posX, y, posZ);
    }

    @Override
    public boolean getAlwaysRenderNameTagForRender()
    {
        return false;
    }

    protected float getJumpUpwardsMotion()
    {
        return 0.42F;
    }

    protected void jump()
    {
        this.motionY = this.getJumpUpwardsMotion();

        if (this.isPotionActive(Potion.jump))
        {
            this.motionY = this.motionY + (this.getActivePotionEffect(Potion.jump).getAmplifier() + 1) * 0.1F;
        }

        if (this.isSprinting())
        {
            float yawRadians = this.rotationYaw * (float)(Math.PI / 180.0);
            this.motionX = this.motionX - MathHelper.sin(yawRadians) * 0.2F;
            this.motionZ = this.motionZ + MathHelper.cos(yawRadians) * 0.2F;
        }

        this.isAirBorne = true;
    }

    protected void updateAITick()
    {
        this.motionY += 0.04F;
    }

    protected void handleJumpLava()
    {
        this.motionY += 0.04F;
    }

    public void moveEntityWithHeading(float strafe, float forward)
    {
        if (this.isServerWorld())
        {
            if (!this.isInWater() || this instanceof EntityPlayer && ((EntityPlayer)this).capabilities.isFlying)
            {
                if (!this.isInLava() || this instanceof EntityPlayer && ((EntityPlayer)this).capabilities.isFlying)
                {
                    float slipperinessFactor = 0.91F;

                    if (this.onGround)
                    {
                        slipperinessFactor = this.worldObj
                             .getBlockState(
                                 new BlockPos(
                                     MathHelper.floor_double(this.posX),
                                     MathHelper.floor_double(this.getEntityBoundingBox().minY) - 1,
                                     MathHelper.floor_double(this.posZ)
                                 )
                             )
                             .getBlock()
                             .slipperiness
                             * 0.91F;
                    }

                    float accelerationFactor = 0.16277136F / (slipperinessFactor * slipperinessFactor * slipperinessFactor);
                    float friction;

                    if (this.onGround)
                    {
                        friction = this.getAIMoveSpeed() * accelerationFactor;
                    }
                    else
                    {
                        friction = this.jumpMovementFactor;
                    }

                    this.moveFlying(strafe, forward, friction);
                    slipperinessFactor = 0.91F;

                    if (this.onGround)
                    {
                        slipperinessFactor = this.worldObj
                             .getBlockState(
                                 new BlockPos(
                                     MathHelper.floor_double(this.posX),
                                     MathHelper.floor_double(this.getEntityBoundingBox().minY) - 1,
                                     MathHelper.floor_double(this.posZ)
                                 )
                             )
                             .getBlock()
                             .slipperiness
                             * 0.91F;
                    }

                    if (this.isOnLadder())
                    {
                        float maxLadderSpeed = 0.15F;
                        this.motionX = MathHelper.clamp_double(this.motionX, -maxLadderSpeed, maxLadderSpeed);
                        this.motionZ = MathHelper.clamp_double(this.motionZ, -maxLadderSpeed, maxLadderSpeed);
                        this.fallDistance = 0.0F;

                        if (this.motionY < -0.15)
                        {
                            this.motionY = -0.15;
                        }

                        boolean isSneakingOnLadder = this.isSneaking() && this instanceof EntityPlayer;

                        if (isSneakingOnLadder && this.motionY < 0.0)
                        {
                            this.motionY = 0.0;
                        }
                    }

                    this.moveEntity(this.motionX, this.motionY, this.motionZ);

                    if (this.isCollidedHorizontally && this.isOnLadder())
                    {
                        this.motionY = 0.2;
                    }

                    if (this.worldObj.isRemote
                            && (
                                !this.worldObj.isBlockLoaded(new BlockPos((int)this.posX, 0, (int)this.posZ))
                                || !this.worldObj.getChunkFromBlockCoords(new BlockPos((int)this.posX, 0, (int)this.posZ)).isLoaded()
                            ))
                    {
                        if (this.posY > 0.0)
                        {
                            this.motionY = -0.1;
                        }
                        else
                        {
                            this.motionY = 0.0;
                        }
                    }
                    else
                    {
                        this.motionY -= 0.08;
                    }

                    this.motionY *= 0.98F;
                    this.motionX *= slipperinessFactor;
                    this.motionZ *= slipperinessFactor;
                }
                else
                {
                    double posY = this.posY;
                    this.moveFlying(strafe, forward, 0.02F);
                    this.moveEntity(this.motionX, this.motionY, this.motionZ);
                    this.motionX *= 0.5;
                    this.motionY *= 0.5;
                    this.motionZ *= 0.5;
                    this.motionY -= 0.02;

                    if (this.isCollidedHorizontally && this.isOffsetPositionInLiquid(this.motionX, this.motionY + 0.6F - this.posY + posY, this.motionZ))
                    {
                        this.motionY = 0.3F;
                    }
                }
            }
            else
            {
                double waterStartPosY = this.posY;
                float waterSlowdown = 0.8F;
                float waterFriction = 0.02F;
                float depthStriderModifier = EnchantmentHelper.getDepthStriderModifier(this);

                if (depthStriderModifier > 3.0F)
                {
                    depthStriderModifier = 3.0F;
                }

                if (!this.onGround)
                {
                    depthStriderModifier *= 0.5F;
                }

                if (depthStriderModifier > 0.0F)
                {
                    waterSlowdown += (0.54600006F - waterSlowdown) * depthStriderModifier / 3.0F;
                    waterFriction += (this.getAIMoveSpeed() * 1.0F - waterFriction) * depthStriderModifier / 3.0F;
                }

                this.moveFlying(strafe, forward, waterFriction);
                this.moveEntity(this.motionX, this.motionY, this.motionZ);
                this.motionX *= waterSlowdown;
                this.motionY *= 0.8F;
                this.motionZ *= waterSlowdown;
                this.motionY -= 0.02;

                if (this.isCollidedHorizontally && this.isOffsetPositionInLiquid(this.motionX, this.motionY + 0.6F - this.posY + waterStartPosY, this.motionZ))
                {
                    this.motionY = 0.3F;
                }
            }
        }

        this.prevLimbSwingAmount = this.limbSwingAmount;
        double movedX = this.posX - this.prevPosX;
        double movedZ = this.posZ - this.prevPosZ;
        float limbSwingTarget = MathHelper.sqrt_double(movedX * movedX + movedZ * movedZ) * 4.0F;

        if (limbSwingTarget > 1.0F)
        {
            limbSwingTarget = 1.0F;
        }

        this.limbSwingAmount = this.limbSwingAmount + (limbSwingTarget - this.limbSwingAmount) * 0.4F;
        this.limbSwing = this.limbSwing + this.limbSwingAmount;
    }

    public float getAIMoveSpeed()
    {
        return this.landMovementFactor;
    }

    public void setAIMoveSpeed(float speedIn)
    {
        this.landMovementFactor = speedIn;
    }

    public boolean attackEntityAsMob(Entity entityIn)
    {
        this.setLastAttacker(entityIn);
        return false;
    }

    public boolean isPlayerSleeping()
    {
        return false;
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (!this.worldObj.isRemote)
        {
            int arrowCountInEntity = this.getArrowCountInEntity();

            if (arrowCountInEntity > 0)
            {
                if (this.arrowHitTimer <= 0)
                {
                    this.arrowHitTimer = 20 * (30 - arrowCountInEntity);
                }

                this.arrowHitTimer--;

                if (this.arrowHitTimer <= 0)
                {
                    this.setArrowCountInEntity(arrowCountInEntity - 1);
                }
            }

            for (int index = 0; index < 5; index++)
            {
                ItemStack itemStack = this.previousEquipment[index];
                ItemStack equipmentInSlot = this.getEquipmentInSlot(index);

                if (!ItemStack.areItemStacksEqual(equipmentInSlot, itemStack))
                {
                    ((WorldServer)this.worldObj).getEntityTracker().sendToAllTrackingEntity(this, new S04PacketEntityEquipment(this.getEntityId(), index, equipmentInSlot));

                    if (itemStack != null)
                    {
                        this.attributeMap.removeAttributeModifiers(itemStack.getAttributeModifiers());
                    }

                    if (equipmentInSlot != null)
                    {
                        this.attributeMap.applyAttributeModifiers(equipmentInSlot.getAttributeModifiers());
                    }

                    this.previousEquipment[index] = equipmentInSlot == null ? null : equipmentInSlot.copy();
                }
            }

            if (this.ticksExisted % 20 == 0)
            {
                this.getCombatTracker().reset();
            }
        }

        this.onLivingUpdate();
        double movedX = this.posX - this.prevPosX;
        double movedZ = this.posZ - this.prevPosZ;
        float horizontalMoveSq = (float)(movedX * movedX + movedZ * movedZ);
        float renderYawOffset = this.renderYawOffset;
        float walkDistance = 0.0F;
        this.prevOnGroundSpeedFactor = this.onGroundSpeedFactor;
        float groundSpeedTarget = 0.0F;

        if (horizontalMoveSq > 0.0025000002F)
        {
            groundSpeedTarget = 1.0F;
            walkDistance = (float)Math.sqrt(horizontalMoveSq) * 3.0F;
            renderYawOffset = (float)MathHelper.atan2(movedZ, movedX) * 180.0F / (float) Math.PI - 90.0F;
        }

        if (this.swingProgress > 0.0F)
        {
            renderYawOffset = this.rotationYaw;
        }

        if (!this.onGround)
        {
            groundSpeedTarget = 0.0F;
        }

        this.onGroundSpeedFactor = this.onGroundSpeedFactor + (groundSpeedTarget - this.onGroundSpeedFactor) * 0.3F;
        this.worldObj.theProfiler.startSection("headTurn");
        walkDistance = this.updateDistance(renderYawOffset, walkDistance);
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("rangeChecks");

        while (this.rotationYaw - this.prevRotationYaw < -180.0F)
        {
            this.prevRotationYaw -= 360.0F;
        }

        while (this.rotationYaw - this.prevRotationYaw >= 180.0F)
        {
            this.prevRotationYaw += 360.0F;
        }

        while (this.renderYawOffset - this.prevRenderYawOffset < -180.0F)
        {
            this.prevRenderYawOffset -= 360.0F;
        }

        while (this.renderYawOffset - this.prevRenderYawOffset >= 180.0F)
        {
            this.prevRenderYawOffset += 360.0F;
        }

        while (this.rotationPitch - this.prevRotationPitch < -180.0F)
        {
            this.prevRotationPitch -= 360.0F;
        }

        while (this.rotationPitch - this.prevRotationPitch >= 180.0F)
        {
            this.prevRotationPitch += 360.0F;
        }

        while (this.rotationYawHead - this.prevRotationYawHead < -180.0F)
        {
            this.prevRotationYawHead -= 360.0F;
        }

        while (this.rotationYawHead - this.prevRotationYawHead >= 180.0F)
        {
            this.prevRotationYawHead += 360.0F;
        }

        this.worldObj.theProfiler.endSection();
        this.movedDistance += walkDistance;
    }

    protected float updateDistance(float movementYaw, float walkDistance)
    {
        float yawOffsetChange = MathHelper.wrapAngleTo180_float(movementYaw - this.renderYawOffset);
        this.renderYawOffset += yawOffsetChange * 0.3F;
        float headBodyDifference = MathHelper.wrapAngleTo180_float(this.rotationYaw - this.renderYawOffset);
        boolean isWalkingBackwards = headBodyDifference < -90.0F || headBodyDifference >= 90.0F;

        if (headBodyDifference < -75.0F)
        {
            headBodyDifference = -75.0F;
        }

        if (headBodyDifference >= 75.0F)
        {
            headBodyDifference = 75.0F;
        }

        this.renderYawOffset = this.rotationYaw - headBodyDifference;

        if (headBodyDifference * headBodyDifference > 2500.0F)
        {
            this.renderYawOffset += headBodyDifference * 0.2F;
        }

        if (isWalkingBackwards)
        {
            walkDistance *= -1.0F;
        }

        return walkDistance;
    }

    public void onLivingUpdate()
    {
        if (this.jumpTicks > 0)
        {
            this.jumpTicks--;
        }

        if (this.newPosRotationIncrements > 0)
        {
            double x = this.posX + (this.newPosX - this.posX) / this.newPosRotationIncrements;
            double y = this.posY + (this.newPosY - this.posY) / this.newPosRotationIncrements;
            double z = this.posZ + (this.newPosZ - this.posZ) / this.newPosRotationIncrements;
            double yawChange = MathHelper.wrapAngleTo180_double(this.newRotationYaw - this.rotationYaw);
            this.rotationYaw = (float)(this.rotationYaw + yawChange / this.newPosRotationIncrements);
            this.rotationPitch = (float)(this.rotationPitch + (this.newRotationPitch - this.rotationPitch) / this.newPosRotationIncrements);
            this.newPosRotationIncrements--;
            this.setPosition(x, y, z);
            this.setRotation(this.rotationYaw, this.rotationPitch);
        }
        else if (!this.isServerWorld())
        {
            this.motionX *= 0.98;
            this.motionY *= 0.98;
            this.motionZ *= 0.98;
        }

        if (Math.abs(this.motionX) < 0.005)
        {
            this.motionX = 0.0;
        }

        if (Math.abs(this.motionY) < 0.005)
        {
            this.motionY = 0.0;
        }

        if (Math.abs(this.motionZ) < 0.005)
        {
            this.motionZ = 0.0;
        }

        this.worldObj.theProfiler.startSection("ai");

        if (this.isMovementBlocked())
        {
            this.isJumping = false;
            this.moveStrafing = 0.0F;
            this.moveForward = 0.0F;
            this.randomYawVelocity = 0.0F;
        }
        else if (this.isServerWorld())
        {
            this.worldObj.theProfiler.startSection("newAi");
            this.updateEntityActionState();
            this.worldObj.theProfiler.endSection();
        }

        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("jump");

        if (this.isJumping)
        {
            if (this.isInWater())
            {
                this.updateAITick();
            }
            else if (this.isInLava())
            {
                this.handleJumpLava();
            }
            else if (this.onGround && this.jumpTicks == 0)
            {
                this.jump();
                this.jumpTicks = 10;
            }
        }
        else
        {
            this.jumpTicks = 0;
        }

        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("travel");
        this.moveStrafing *= 0.98F;
        this.moveForward *= 0.98F;
        this.randomYawVelocity *= 0.9F;
        this.moveEntityWithHeading(this.moveStrafing, this.moveForward);
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("push");

        if (!this.worldObj.isRemote)
        {
            this.collideWithNearbyEntities();
        }

        this.worldObj.theProfiler.endSection();
    }

    protected void updateEntityActionState()
    {
    }

    protected void collideWithNearbyEntities()
    {
        List<Entity> entitiesInAABBexcluding = this.worldObj
                            .getEntitiesInAABBexcluding(this, this.getEntityBoundingBox().expand(0.2F, 0.0, 0.2F), Predicates.and(EntitySelectors.NOT_SPECTATING, new Predicate<Entity>()
                            {
                                public boolean apply(Entity p_apply_1_)
                                {
                                    return p_apply_1_.canBePushed();
                                }
                            }));

        if (!entitiesInAABBexcluding.isEmpty())
        {
            for (int index = 0; index < entitiesInAABBexcluding.size(); index++)
            {
                Entity entity = entitiesInAABBexcluding.get(index);
                this.collideWithEntity(entity);
            }
        }
    }

    protected void collideWithEntity(Entity entityIn)
    {
        entityIn.applyEntityCollision(this);
    }

    @Override
    public void mountEntity(Entity entityIn)
    {
        if (this.ridingEntity != null && entityIn == null)
        {
            if (!this.worldObj.isRemote)
            {
                this.dismountEntity(this.ridingEntity);
            }

            if (this.ridingEntity != null)
            {
                this.ridingEntity.riddenByEntity = null;
            }

            this.ridingEntity = null;
        }
        else
        {
            super.mountEntity(entityIn);
        }
    }

    @Override
    public void updateRidden()
    {
        super.updateRidden();
        this.prevOnGroundSpeedFactor = this.onGroundSpeedFactor;
        this.onGroundSpeedFactor = 0.0F;
        this.fallDistance = 0.0F;
    }

    @Override
    public void setPositionAndRotation2(
        double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport
    )
    {
        this.newPosX = x;
        this.newPosY = y;
        this.newPosZ = z;
        this.newRotationYaw = yaw;
        this.newRotationPitch = pitch;
        this.newPosRotationIncrements = posRotationIncrements;
    }

    public void setJumping(boolean jumping)
    {
        this.isJumping = jumping;
    }

    public void onItemPickup(Entity entityIn, int quantity)
    {
        if (!entityIn.isDead && !this.worldObj.isRemote)
        {
            EntityTracker entityTracker = ((WorldServer)this.worldObj).getEntityTracker();

            if (entityIn instanceof EntityItem)
            {
                entityTracker.sendToAllTrackingEntity(entityIn, new S0DPacketCollectItem(entityIn.getEntityId(), this.getEntityId()));
            }

            if (entityIn instanceof EntityArrow)
            {
                entityTracker.sendToAllTrackingEntity(entityIn, new S0DPacketCollectItem(entityIn.getEntityId(), this.getEntityId()));
            }

            if (entityIn instanceof EntityXPOrb)
            {
                entityTracker.sendToAllTrackingEntity(entityIn, new S0DPacketCollectItem(entityIn.getEntityId(), this.getEntityId()));
            }
        }
    }

    public boolean canEntityBeSeen(Entity entityIn)
    {
        return this.worldObj
               .rayTraceBlocks(
                   new Vec3(this.posX, this.posY + this.getEyeHeight(), this.posZ),
                   new Vec3(entityIn.posX, entityIn.posY + entityIn.getEyeHeight(), entityIn.posZ)
               )
               == null;
    }

    @Override
    public Vec3 getLookVec()
    {
        return this.getLook(1.0F);
    }

    @Override
    public Vec3 getLook(float partialTicks)
    {
        if (partialTicks == 1.0F)
        {
            return this.getVectorForRotation(this.rotationPitch, this.rotationYawHead);
        }

        float pitch = this.prevRotationPitch + (this.rotationPitch - this.prevRotationPitch) * partialTicks;
        float yaw = this.prevRotationYawHead + (this.rotationYawHead - this.prevRotationYawHead) * partialTicks;
        return this.getVectorForRotation(pitch, yaw);
    }

    public float getSwingProgress(float partialTickTime)
    {
        float swingDelta = this.swingProgress - this.prevSwingProgress;

        if (swingDelta < 0.0F)
        {
            swingDelta++;
        }

        return this.prevSwingProgress + swingDelta * partialTickTime;
    }

    public boolean isServerWorld()
    {
        return !this.worldObj.isRemote;
    }

    @Override
    public boolean canBeCollidedWith()
    {
        return !this.isDead;
    }

    @Override
    public boolean canBePushed()
    {
        return !this.isDead;
    }

    @Override
    protected void setBeenAttacked()
    {
        this.velocityChanged = this.rand.nextDouble() >= this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue();
    }

    @Override
    public float getRotationYawHead()
    {
        return this.rotationYawHead;
    }

    @Override
    public void setRotationYawHead(float rotation)
    {
        this.rotationYawHead = rotation;
    }

    @Override
    public void setRenderYawOffset(float offset)
    {
        this.renderYawOffset = offset;
    }

    public float getAbsorptionAmount()
    {
        return this.absorptionAmount;
    }

    public void setAbsorptionAmount(float amount)
    {
        if (amount < 0.0F)
        {
            amount = 0.0F;
        }

        this.absorptionAmount = amount;
    }

    public Team getTeam()
    {
        return this.worldObj.getScoreboard().getPlayersTeam(this.getUniqueID().toString());
    }

    public boolean isOnSameTeam(EntityLivingBase otherEntity)
    {
        return this.isOnTeam(otherEntity.getTeam());
    }

    public boolean isOnTeam(Team teamIn)
    {
        return this.getTeam() != null ? this.getTeam().isSameTeam(teamIn) : false;
    }

    public void sendEnterCombat()
    {
    }

    public void sendEndCombat()
    {
    }

    protected void markPotionsDirty()
    {
        this.potionsNeedUpdate = true;
    }
}
