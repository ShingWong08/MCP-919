package net.minecraft.entity;

import java.util.UUID;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.ai.EntityJumpHelper;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.ai.EntitySenses;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.S1BPacketEntityAttach;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.stats.AchievementList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public abstract class EntityLiving extends EntityLivingBase
{
    public int livingSoundTime;
    protected int experienceValue;
    private EntityLookHelper lookHelper;
    protected EntityMoveHelper moveHelper;
    protected EntityJumpHelper jumpHelper;
    private EntityBodyHelper bodyHelper;
    protected PathNavigate navigator;
    protected final EntityAITasks tasks;
    protected final EntityAITasks targetTasks;
    private EntityLivingBase attackTarget;
    private EntitySenses senses;
    private ItemStack[] equipment = new ItemStack[5];
    protected float[] equipmentDropChances = new float[5];
    private boolean canPickUpLoot;
    private boolean persistenceRequired;
    private boolean isLeashed;
    private Entity leashedToEntity;
    private NBTTagCompound leashNBTTag;

    public EntityLiving(World worldIn)
    {
        super(worldIn);
        this.tasks = new EntityAITasks(worldIn != null && worldIn.theProfiler != null ? worldIn.theProfiler : null);
        this.targetTasks = new EntityAITasks(worldIn != null && worldIn.theProfiler != null ? worldIn.theProfiler : null);
        this.lookHelper = new EntityLookHelper(this);
        this.moveHelper = new EntityMoveHelper(this);
        this.jumpHelper = new EntityJumpHelper(this);
        this.bodyHelper = new EntityBodyHelper(this);
        this.navigator = this.getNewNavigator(worldIn);
        this.senses = new EntitySenses(this);

        for (int index = 0; index < this.equipmentDropChances.length; index++)
        {
            this.equipmentDropChances[index] = 0.085F;
        }
    }

    @Override
    protected void applyEntityAttributes()
    {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0);
    }

    protected PathNavigate getNewNavigator(World worldIn)
    {
        return new PathNavigateGround(this, worldIn);
    }

    public EntityLookHelper getLookHelper()
    {
        return this.lookHelper;
    }

    public EntityMoveHelper getMoveHelper()
    {
        return this.moveHelper;
    }

    public EntityJumpHelper getJumpHelper()
    {
        return this.jumpHelper;
    }

    public PathNavigate getNavigator()
    {
        return this.navigator;
    }

    public EntitySenses getEntitySenses()
    {
        return this.senses;
    }

    public EntityLivingBase getAttackTarget()
    {
        return this.attackTarget;
    }

    public void setAttackTarget(EntityLivingBase entitylivingbaseIn)
    {
        this.attackTarget = entitylivingbaseIn;
    }

    public boolean canAttackClass(Class<? extends EntityLivingBase> cls)
    {
        return cls != EntityGhast.class;
    }

    public void eatGrassBonus()
    {
    }

    @Override
    protected void entityInit()
    {
        super.entityInit();
        this.dataWatcher.addObject(15, (byte)0);
    }

    public int getTalkInterval()
    {
        return 80;
    }

    public void playLivingSound()
    {
        String livingSound = this.getLivingSound();

        if (livingSound != null)
        {
            this.playSound(livingSound, this.getSoundVolume(), this.getSoundPitch());
        }
    }

    @Override
    public void onEntityUpdate()
    {
        super.onEntityUpdate();
        this.worldObj.theProfiler.startSection("mobBaseTick");

        if (this.isEntityAlive() && this.rand.nextInt(1000) < this.livingSoundTime++)
        {
            this.livingSoundTime = -this.getTalkInterval();
            this.playLivingSound();
        }

        this.worldObj.theProfiler.endSection();
    }

    @Override
    protected int getExperiencePoints(EntityPlayer player)
    {
        if (this.experienceValue > 0)
        {
            int experienceValue = this.experienceValue;
            ItemStack[] inventory = this.getInventory();

            for (int index = 0; index < inventory.length; index++)
            {
                if (inventory[index] != null && this.equipmentDropChances[index] <= 1.0F)
                {
                    experienceValue += 1 + this.rand.nextInt(3);
                }
            }

            return experienceValue;
        }
        else
        {
            return this.experienceValue;
        }
    }

    public void spawnExplosionParticle()
    {
        if (this.worldObj.isRemote)
        {
            for (int index = 0; index < 20; index++)
            {
                double xOffset = this.rand.nextGaussian() * 0.02;
                double yOffset = this.rand.nextGaussian() * 0.02;
                double zOffset = this.rand.nextGaussian() * 0.02;
                double offsetScale = 10.0;
                this.worldObj
                .spawnParticle(
                    EnumParticleTypes.EXPLOSION_NORMAL,
                    this.posX + this.rand.nextFloat() * this.width * 2.0F - this.width - xOffset * offsetScale,
                    this.posY + this.rand.nextFloat() * this.height - yOffset * offsetScale,
                    this.posZ + this.rand.nextFloat() * this.width * 2.0F - this.width - zOffset * offsetScale,
                    xOffset,
                    yOffset,
                    zOffset
                );
            }
        }
        else
        {
            this.worldObj.setEntityState(this, (byte)20);
        }
    }

    @Override
    public void handleStatusUpdate(byte id)
    {
        if (id == 20)
        {
            this.spawnExplosionParticle();
        }
        else
        {
            super.handleStatusUpdate(id);
        }
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (!this.worldObj.isRemote)
        {
            this.updateLeashedState();
        }
    }

    @Override
    protected float updateDistance(float movementYaw, float walkDistance)
    {
        this.bodyHelper.updateRenderAngles();
        return walkDistance;
    }

    protected String getLivingSound()
    {
        return null;
    }

    protected Item getDropItem()
    {
        return null;
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier)
    {
        Item dropItem = this.getDropItem();

        if (dropItem != null)
        {
            int dropCount = this.rand.nextInt(3);

            if (lootingModifier > 0)
            {
                dropCount += this.rand.nextInt(lootingModifier + 1);
            }

            for (int index = 0; index < dropCount; index++)
            {
                this.dropItem(dropItem, 1);
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        super.writeEntityToNBT(tagCompound);
        tagCompound.setBoolean("CanPickUpLoot", this.canPickUpLoot());
        tagCompound.setBoolean("PersistenceRequired", this.persistenceRequired);
        NBTTagList nbtTagList = new NBTTagList();

        for (int index = 0; index < this.equipment.length; index++)
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();

            if (this.equipment[index] != null)
            {
                this.equipment[index].writeToNBT(nbtTagCompound);
            }

            nbtTagList.appendTag(nbtTagCompound);
        }

        tagCompound.setTag("Equipment", nbtTagList);
        NBTTagList dropChanceList = new NBTTagList();

        for (int dropChanceSlot = 0; dropChanceSlot < this.equipmentDropChances.length; dropChanceSlot++)
        {
            dropChanceList.appendTag(new NBTTagFloat(this.equipmentDropChances[dropChanceSlot]));
        }

        tagCompound.setTag("DropChances", dropChanceList);
        tagCompound.setBoolean("Leashed", this.isLeashed);

        if (this.leashedToEntity != null)
        {
            NBTTagCompound leashTag = new NBTTagCompound();

            if (this.leashedToEntity instanceof EntityLivingBase)
            {
                leashTag.setLong("UUIDMost", this.leashedToEntity.getUniqueID().getMostSignificantBits());
                leashTag.setLong("UUIDLeast", this.leashedToEntity.getUniqueID().getLeastSignificantBits());
            }
            else if (this.leashedToEntity instanceof EntityHanging)
            {
                BlockPos hangingPosition = ((EntityHanging)this.leashedToEntity).getHangingPosition();
                leashTag.setInteger("X", hangingPosition.getX());
                leashTag.setInteger("Y", hangingPosition.getY());
                leashTag.setInteger("Z", hangingPosition.getZ());
            }

            tagCompound.setTag("Leash", leashTag);
        }

        if (this.isAIDisabled())
        {
            tagCompound.setBoolean("NoAI", this.isAIDisabled());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        super.readEntityFromNBT(tagCompund);

        if (tagCompund.hasKey("CanPickUpLoot", 1))
        {
            this.setCanPickUpLoot(tagCompund.getBoolean("CanPickUpLoot"));
        }

        this.persistenceRequired = tagCompund.getBoolean("PersistenceRequired");

        if (tagCompund.hasKey("Equipment", 9))
        {
            NBTTagList tagList = tagCompund.getTagList("Equipment", 10);

            for (int index = 0; index < this.equipment.length; index++)
            {
                this.equipment[index] = ItemStack.loadItemStackFromNBT(tagList.getCompoundTagAt(index));
            }
        }

        if (tagCompund.hasKey("DropChances", 9))
        {
            NBTTagList dropChanceList = tagCompund.getTagList("DropChances", 5);

            for (int dropChanceSlot = 0; dropChanceSlot < dropChanceList.tagCount(); dropChanceSlot++)
            {
                this.equipmentDropChances[dropChanceSlot] = dropChanceList.getFloatAt(dropChanceSlot);
            }
        }

        this.isLeashed = tagCompund.getBoolean("Leashed");

        if (this.isLeashed && tagCompund.hasKey("Leash", 10))
        {
            this.leashNBTTag = tagCompund.getCompoundTag("Leash");
        }

        this.setNoAI(tagCompund.getBoolean("NoAI"));
    }

    public void setMoveForward(float amount)
    {
        this.moveForward = amount;
    }

    @Override
    public void setAIMoveSpeed(float speedIn)
    {
        super.setAIMoveSpeed(speedIn);
        this.setMoveForward(speedIn);
    }

    @Override
    public void onLivingUpdate()
    {
        super.onLivingUpdate();
        this.worldObj.theProfiler.startSection("looting");

        if (!this.worldObj.isRemote && this.canPickUpLoot() && !this.dead && this.worldObj.getGameRules().getBoolean("mobGriefing"))
        {
            for (EntityItem entityItem : this.worldObj.getEntitiesWithinAABB(EntityItem.class, this.getEntityBoundingBox().expand(1.0, 0.0, 1.0)))
            {
                if (!entityItem.isDead && entityItem.getEntityItem() != null && !entityItem.cannotPickup())
                {
                    this.updateEquipmentIfNeeded(entityItem);
                }
            }
        }

        this.worldObj.theProfiler.endSection();
    }

    protected void updateEquipmentIfNeeded(EntityItem itemEntity)
    {
        ItemStack entityItem = itemEntity.getEntityItem();
        int armorPosition = getArmorPosition(entityItem);

        if (armorPosition > -1)
        {
            boolean shouldEquip = true;
            ItemStack equipmentInSlot = this.getEquipmentInSlot(armorPosition);

            if (equipmentInSlot != null)
            {
                if (armorPosition == 0)
                {
                    if (entityItem.getItem() instanceof ItemSword && !(equipmentInSlot.getItem() instanceof ItemSword))
                    {
                        shouldEquip = true;
                    }
                    else if (entityItem.getItem() instanceof ItemSword && equipmentInSlot.getItem() instanceof ItemSword)
                    {
                        ItemSword itemSword = (ItemSword)entityItem.getItem();
                        ItemSword equippedSword = (ItemSword)equipmentInSlot.getItem();

                        if (itemSword.getDamageVsEntity() != equippedSword.getDamageVsEntity())
                        {
                            shouldEquip = itemSword.getDamageVsEntity() > equippedSword.getDamageVsEntity();
                        }
                        else
                        {
                            shouldEquip = entityItem.getMetadata() > equipmentInSlot.getMetadata() || entityItem.hasTagCompound() && !equipmentInSlot.hasTagCompound();
                        }
                    }
                    else if (entityItem.getItem() instanceof ItemBow && equipmentInSlot.getItem() instanceof ItemBow)
                    {
                        shouldEquip = entityItem.hasTagCompound() && !equipmentInSlot.hasTagCompound();
                    }
                    else
                    {
                        shouldEquip = false;
                    }
                }
                else if (entityItem.getItem() instanceof ItemArmor && !(equipmentInSlot.getItem() instanceof ItemArmor))
                {
                    shouldEquip = true;
                }
                else if (entityItem.getItem() instanceof ItemArmor && equipmentInSlot.getItem() instanceof ItemArmor)
                {
                    ItemArmor itemArmor = (ItemArmor)entityItem.getItem();
                    ItemArmor equippedArmor = (ItemArmor)equipmentInSlot.getItem();

                    if (itemArmor.damageReduceAmount != equippedArmor.damageReduceAmount)
                    {
                        shouldEquip = itemArmor.damageReduceAmount > equippedArmor.damageReduceAmount;
                    }
                    else
                    {
                        shouldEquip = entityItem.getMetadata() > equipmentInSlot.getMetadata() || entityItem.hasTagCompound() && !equipmentInSlot.hasTagCompound();
                    }
                }
                else
                {
                    shouldEquip = false;
                }
            }

            if (shouldEquip && this.canEquipItem(entityItem))
            {
                if (equipmentInSlot != null && this.rand.nextFloat() - 0.1F < this.equipmentDropChances[armorPosition])
                {
                    this.entityDropItem(equipmentInSlot, 0.0F);
                }

                if (entityItem.getItem() == Items.diamond && itemEntity.getThrower() != null)
                {
                    EntityPlayer playerEntity = this.worldObj.getPlayerEntityByName(itemEntity.getThrower());

                    if (playerEntity != null)
                    {
                        playerEntity.triggerAchievement(AchievementList.diamondsToYou);
                    }
                }

                this.setCurrentItemOrArmor(armorPosition, entityItem);
                this.equipmentDropChances[armorPosition] = 2.0F;
                this.persistenceRequired = true;
                this.onItemPickup(itemEntity, 1);
                itemEntity.setDead();
            }
        }
    }

    protected boolean canEquipItem(ItemStack stack)
    {
        return true;
    }

    protected boolean canDespawn()
    {
        return true;
    }

    protected void despawnEntity()
    {
        if (this.persistenceRequired)
        {
            this.entityAge = 0;
        }
        else
        {
            Entity closestPlayerToEntity = this.worldObj.getClosestPlayerToEntity(this, -1.0);

            if (closestPlayerToEntity != null)
            {
                double deltaX = closestPlayerToEntity.posX - this.posX;
                double deltaY = closestPlayerToEntity.posY - this.posY;
                double deltaZ = closestPlayerToEntity.posZ - this.posZ;
                double distanceSq = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;

                if (this.canDespawn() && distanceSq > 16384.0)
                {
                    this.setDead();
                }

                if (this.entityAge > 600 && this.rand.nextInt(800) == 0 && distanceSq > 1024.0 && this.canDespawn())
                {
                    this.setDead();
                }
                else if (distanceSq < 1024.0)
                {
                    this.entityAge = 0;
                }
            }
        }
    }

    @Override
    protected final void updateEntityActionState()
    {
        this.entityAge++;
        this.worldObj.theProfiler.startSection("checkDespawn");
        this.despawnEntity();
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("sensing");
        this.senses.clearSensingCache();
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("targetSelector");
        this.targetTasks.onUpdateTasks();
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("goalSelector");
        this.tasks.onUpdateTasks();
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("navigation");
        this.navigator.onUpdateNavigation();
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("mob tick");
        this.updateAITasks();
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.startSection("controls");
        this.worldObj.theProfiler.startSection("move");
        this.moveHelper.onUpdateMoveHelper();
        this.worldObj.theProfiler.endStartSection("look");
        this.lookHelper.onUpdateLook();
        this.worldObj.theProfiler.endStartSection("jump");
        this.jumpHelper.doJump();
        this.worldObj.theProfiler.endSection();
        this.worldObj.theProfiler.endSection();
    }

    protected void updateAITasks()
    {
    }

    public int getVerticalFaceSpeed()
    {
        return 40;
    }

    public void faceEntity(Entity entityIn, float maxYawIncrease, float maxPitchIncrease)
    {
        double deltaX = entityIn.posX - this.posX;
        double deltaZ = entityIn.posZ - this.posZ;
        double deltaY;

        if (entityIn instanceof EntityLivingBase)
        {
            EntityLivingBase entityLivingBase = (EntityLivingBase)entityIn;
            deltaY = entityLivingBase.posY + entityLivingBase.getEyeHeight() - (this.posY + this.getEyeHeight());
        }
        else
        {
            deltaY = (entityIn.getEntityBoundingBox().minY + entityIn.getEntityBoundingBox().maxY) / 2.0 - (this.posY + this.getEyeHeight());
        }

        double horizontalDistance = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ);
        float targetAngle = (float)(MathHelper.atan2(deltaZ, deltaX) * 180.0 / (float) Math.PI) - 90.0F;
        float targetPitch = (float)(-(MathHelper.atan2(deltaY, horizontalDistance) * 180.0 / (float) Math.PI));
        this.rotationPitch = this.updateRotation(this.rotationPitch, targetPitch, maxPitchIncrease);
        this.rotationYaw = this.updateRotation(this.rotationYaw, targetAngle, maxYawIncrease);
    }

    private float updateRotation(float angle, float targetAngle, float maxIncrease)
    {
        float angleChange = MathHelper.wrapAngleTo180_float(targetAngle - angle);

        if (angleChange > maxIncrease)
        {
            angleChange = maxIncrease;
        }

        if (angleChange < -maxIncrease)
        {
            angleChange = -maxIncrease;
        }

        return angle + angleChange;
    }

    public boolean getCanSpawnHere()
    {
        return true;
    }

    public boolean isNotColliding()
    {
        return this.worldObj.checkNoEntityCollision(this.getEntityBoundingBox(), this)
               && this.worldObj.getCollidingBoundingBoxes(this, this.getEntityBoundingBox()).isEmpty()
               && !this.worldObj.isAnyLiquid(this.getEntityBoundingBox());
    }

    public float getRenderSizeModifier()
    {
        return 1.0F;
    }

    public int getMaxSpawnedInChunk()
    {
        return 4;
    }

    @Override
    public int getMaxFallHeight()
    {
        if (this.getAttackTarget() == null)
        {
            return 3;
        }

        int extraFallHeight = (int)(this.getHealth() - this.getMaxHealth() * 0.33F);
        extraFallHeight -= (3 - this.worldObj.getDifficulty().getDifficultyId()) * 4;

        if (extraFallHeight < 0)
        {
            extraFallHeight = 0;
        }

        return extraFallHeight + 3;
    }

    @Override
    public ItemStack getHeldItem()
    {
        return this.equipment[0];
    }

    @Override
    public ItemStack getEquipmentInSlot(int slotIn)
    {
        return this.equipment[slotIn];
    }

    @Override
    public ItemStack getCurrentArmor(int slotIn)
    {
        return this.equipment[slotIn + 1];
    }

    @Override
    public void setCurrentItemOrArmor(int slotIn, ItemStack stack)
    {
        this.equipment[slotIn] = stack;
    }

    @Override
    public ItemStack[] getInventory()
    {
        return this.equipment;
    }

    @Override
    protected void dropEquipment(boolean wasRecentlyHit, int lootingModifier)
    {
        for (int index = 0; index < this.getInventory().length; index++)
        {
            ItemStack equipmentInSlot = this.getEquipmentInSlot(index);
            boolean isGuaranteedDrop = this.equipmentDropChances[index] > 1.0F;

            if (equipmentInSlot != null && (wasRecentlyHit || isGuaranteedDrop) && this.rand.nextFloat() - lootingModifier * 0.01F < this.equipmentDropChances[index])
            {
                if (!isGuaranteedDrop && equipmentInSlot.isItemStackDamageable())
                {
                    int maxDropDamage = Math.max(equipmentInSlot.getMaxDamage() - 25, 1);
                    int meta = equipmentInSlot.getMaxDamage() - this.rand.nextInt(this.rand.nextInt(maxDropDamage) + 1);

                    if (meta > maxDropDamage)
                    {
                        meta = maxDropDamage;
                    }

                    if (meta < 1)
                    {
                        meta = 1;
                    }

                    equipmentInSlot.setItemDamage(meta);
                }

                this.entityDropItem(equipmentInSlot, 0.0F);
            }
        }
    }

    protected void setEquipmentBasedOnDifficulty(DifficultyInstance difficulty)
    {
        if (this.rand.nextFloat() < 0.15F * difficulty.getClampedAdditionalDifficulty())
        {
            int itemTier = this.rand.nextInt(2);
            float stopChance = this.worldObj.getDifficulty() == EnumDifficulty.HARD ? 0.1F : 0.25F;

            if (this.rand.nextFloat() < 0.095F)
            {
                itemTier++;
            }

            if (this.rand.nextFloat() < 0.095F)
            {
                itemTier++;
            }

            if (this.rand.nextFloat() < 0.095F)
            {
                itemTier++;
            }

            for (int index = 3; index >= 0; index--)
            {
                ItemStack currentArmor = this.getCurrentArmor(index);

                if (index < 3 && this.rand.nextFloat() < stopChance)
                {
                    break;
                }

                if (currentArmor == null)
                {
                    Item armorItem = getArmorItemForSlot(index + 1, itemTier);

                    if (armorItem != null)
                    {
                        this.setCurrentItemOrArmor(index + 1, new ItemStack(armorItem));
                    }
                }
            }
        }
    }

    public static int getArmorPosition(ItemStack stack)
    {
        if (stack.getItem() == Item.getItemFromBlock(Blocks.pumpkin) || stack.getItem() == Items.skull)
        {
            return 4;
        }

        if (stack.getItem() instanceof ItemArmor)
        {
            switch (((ItemArmor)stack.getItem()).armorType)
            {
                case 0:
                    return 4;

                case 1:
                    return 3;

                case 2:
                    return 2;

                case 3:
                    return 1;
            }
        }

        return 0;
    }

    public static Item getArmorItemForSlot(int armorSlot, int itemTier)
    {
        switch (armorSlot)
        {
            case 4:
                if (itemTier == 0)
                {
                    return Items.leather_helmet;
                }
                else if (itemTier == 1)
                {
                    return Items.golden_helmet;
                }
                else if (itemTier == 2)
                {
                    return Items.chainmail_helmet;
                }
                else if (itemTier == 3)
                {
                    return Items.iron_helmet;
                }
                else if (itemTier == 4)
                {
                    return Items.diamond_helmet;
                }

            case 3:
                if (itemTier == 0)
                {
                    return Items.leather_chestplate;
                }
                else if (itemTier == 1)
                {
                    return Items.golden_chestplate;
                }
                else if (itemTier == 2)
                {
                    return Items.chainmail_chestplate;
                }
                else if (itemTier == 3)
                {
                    return Items.iron_chestplate;
                }
                else if (itemTier == 4)
                {
                    return Items.diamond_chestplate;
                }

            case 2:
                if (itemTier == 0)
                {
                    return Items.leather_leggings;
                }
                else if (itemTier == 1)
                {
                    return Items.golden_leggings;
                }
                else if (itemTier == 2)
                {
                    return Items.chainmail_leggings;
                }
                else if (itemTier == 3)
                {
                    return Items.iron_leggings;
                }
                else if (itemTier == 4)
                {
                    return Items.diamond_leggings;
                }

            case 1:
                if (itemTier == 0)
                {
                    return Items.leather_boots;
                }
                else if (itemTier == 1)
                {
                    return Items.golden_boots;
                }
                else if (itemTier == 2)
                {
                    return Items.chainmail_boots;
                }
                else if (itemTier == 3)
                {
                    return Items.iron_boots;
                }
                else if (itemTier == 4)
                {
                    return Items.diamond_boots;
                }

            default:
                return null;
        }
    }

    protected void setEnchantmentBasedOnDifficulty(DifficultyInstance difficulty)
    {
        float clampedAdditionalDifficulty = difficulty.getClampedAdditionalDifficulty();

        if (this.getHeldItem() != null && this.rand.nextFloat() < 0.25F * clampedAdditionalDifficulty)
        {
            EnchantmentHelper.addRandomEnchantment(this.rand, this.getHeldItem(), (int)(5.0F + clampedAdditionalDifficulty * this.rand.nextInt(18)));
        }

        for (int index = 0; index < 4; index++)
        {
            ItemStack currentArmor = this.getCurrentArmor(index);

            if (currentArmor != null && this.rand.nextFloat() < 0.5F * clampedAdditionalDifficulty)
            {
                EnchantmentHelper.addRandomEnchantment(this.rand, currentArmor, (int)(5.0F + clampedAdditionalDifficulty * this.rand.nextInt(18)));
            }
        }
    }

    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, IEntityLivingData livingdata)
    {
        this.getEntityAttribute(SharedMonsterAttributes.followRange)
        .applyModifier(new AttributeModifier("Random spawn bonus", this.rand.nextGaussian() * 0.05, 1));
        return livingdata;
    }

    public boolean canBeSteered()
    {
        return false;
    }

    public void enablePersistence()
    {
        this.persistenceRequired = true;
    }

    public void setEquipmentDropChance(int slotIn, float chance)
    {
        this.equipmentDropChances[slotIn] = chance;
    }

    public boolean canPickUpLoot()
    {
        return this.canPickUpLoot;
    }

    public void setCanPickUpLoot(boolean canPickup)
    {
        this.canPickUpLoot = canPickup;
    }

    public boolean isNoDespawnRequired()
    {
        return this.persistenceRequired;
    }

    @Override
    public final boolean interactFirst(EntityPlayer playerIn)
    {
        if (this.getLeashed() && this.getLeashedToEntity() == playerIn)
        {
            this.clearLeashed(true, !playerIn.capabilities.isCreativeMode);
            return true;
        }

        ItemStack currentItem = playerIn.inventory.getCurrentItem();

        if (currentItem != null && currentItem.getItem() == Items.lead && this.allowLeashing())
        {
            if (!(this instanceof EntityTameable) || !((EntityTameable)this).isTamed())
            {
                this.setLeashedToEntity(playerIn, true);
                currentItem.stackSize--;
                return true;
            }

            if (((EntityTameable)this).isOwner(playerIn))
            {
                this.setLeashedToEntity(playerIn, true);
                currentItem.stackSize--;
                return true;
            }
        }

        return this.interact(playerIn) ? true : super.interactFirst(playerIn);
    }

    protected boolean interact(EntityPlayer player)
    {
        return false;
    }

    protected void updateLeashedState()
    {
        if (this.leashNBTTag != null)
        {
            this.recreateLeash();
        }

        if (this.isLeashed)
        {
            if (!this.isEntityAlive())
            {
                this.clearLeashed(true, true);
            }

            if (this.leashedToEntity == null || this.leashedToEntity.isDead)
            {
                this.clearLeashed(true, true);
            }
        }
    }

    public void clearLeashed(boolean sendPacket, boolean dropLead)
    {
        if (this.isLeashed)
        {
            this.isLeashed = false;
            this.leashedToEntity = null;

            if (!this.worldObj.isRemote && dropLead)
            {
                this.dropItem(Items.lead, 1);
            }

            if (!this.worldObj.isRemote && sendPacket && this.worldObj instanceof WorldServer)
            {
                ((WorldServer)this.worldObj).getEntityTracker().sendToAllTrackingEntity(this, new S1BPacketEntityAttach(1, this, null));
            }
        }
    }

    public boolean allowLeashing()
    {
        return !this.getLeashed() && !(this instanceof IMob);
    }

    public boolean getLeashed()
    {
        return this.isLeashed;
    }

    public Entity getLeashedToEntity()
    {
        return this.leashedToEntity;
    }

    public void setLeashedToEntity(Entity entityIn, boolean sendAttachNotification)
    {
        this.isLeashed = true;
        this.leashedToEntity = entityIn;

        if (!this.worldObj.isRemote && sendAttachNotification && this.worldObj instanceof WorldServer)
        {
            ((WorldServer)this.worldObj).getEntityTracker().sendToAllTrackingEntity(this, new S1BPacketEntityAttach(1, this, this.leashedToEntity));
        }
    }

    private void recreateLeash()
    {
        if (this.isLeashed && this.leashNBTTag != null)
        {
            if (this.leashNBTTag.hasKey("UUIDMost", 4) && this.leashNBTTag.hasKey("UUIDLeast", 4))
            {
                UUID uuid = new UUID(this.leashNBTTag.getLong("UUIDMost"), this.leashNBTTag.getLong("UUIDLeast"));

                for (EntityLivingBase entityLivingBase : this.worldObj
                        .getEntitiesWithinAABB(EntityLivingBase.class, this.getEntityBoundingBox().expand(10.0, 10.0, 10.0)))
                {
                    if (entityLivingBase.getUniqueID().equals(uuid))
                    {
                        this.leashedToEntity = entityLivingBase;
                        break;
                    }
                }
            }
            else if (this.leashNBTTag.hasKey("X", 99) && this.leashNBTTag.hasKey("Y", 99) && this.leashNBTTag.hasKey("Z", 99))
            {
                BlockPos blockPos = new BlockPos(
                    this.leashNBTTag.getInteger("X"), this.leashNBTTag.getInteger("Y"), this.leashNBTTag.getInteger("Z")
                );
                EntityLeashKnot knot = EntityLeashKnot.getKnotForPosition(this.worldObj, blockPos);

                if (knot == null)
                {
                    knot = EntityLeashKnot.createKnot(this.worldObj, blockPos);
                }

                this.leashedToEntity = knot;
            }
            else
            {
                this.clearLeashed(false, true);
            }
        }

        this.leashNBTTag = null;
    }

    @Override
    public boolean replaceItemInInventory(int inventorySlot, ItemStack itemStackIn)
    {
        int slotIn;

        if (inventorySlot == 99)
        {
            slotIn = 0;
        }
        else
        {
            slotIn = inventorySlot - 100 + 1;

            if (slotIn < 0 || slotIn >= this.equipment.length)
            {
                return false;
            }
        }

        if (itemStackIn != null && getArmorPosition(itemStackIn) != slotIn && (slotIn != 4 || !(itemStackIn.getItem() instanceof ItemBlock)))
        {
            return false;
        }

        this.setCurrentItemOrArmor(slotIn, itemStackIn);
        return true;
    }

    @Override
    public boolean isServerWorld()
    {
        return super.isServerWorld() && !this.isAIDisabled();
    }

    public void setNoAI(boolean disable)
    {
        this.dataWatcher.updateObject(15, Byte.valueOf((byte)(disable ? 1 : 0)));
    }

    public boolean isAIDisabled()
    {
        return this.dataWatcher.getWatchableObjectByte(15) != 0;
    }

    public enum SpawnPlacementType
    {
        ON_GROUND,
        IN_AIR,
        IN_WATER;
    }
}
