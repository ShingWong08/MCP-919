package net.minecraft.entity.passive;

import com.google.common.base.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAIRunAroundLikeCrazy;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.AnimalChest;
import net.minecraft.inventory.IInvBasic;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.potion.Potion;
import net.minecraft.server.management.PreYggdrasilConverter;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;

public class EntityHorse extends EntityAnimal implements IInvBasic
{
    private static final Predicate<Entity> horseBreedingSelector = new Predicate<Entity>()
    {
        public boolean apply(Entity p_apply_1_)
        {
            return p_apply_1_ instanceof EntityHorse && ((EntityHorse)p_apply_1_).isBreeding();
        }
    };
    private static final IAttribute horseJumpStrength = new RangedAttribute(null, "horse.jumpStrength", 0.7, 0.0, 2.0)
    .setDescription("Jump Strength")
    .setShouldWatch(true);
    private static final String[] horseArmorTextures = new String[]
    {
        null,
        "textures/entity/horse/armor/horse_armor_iron.png",
        "textures/entity/horse/armor/horse_armor_gold.png",
        "textures/entity/horse/armor/horse_armor_diamond.png"
    };
    private static final String[] HORSE_ARMOR_TEXTURES_ABBR = new String[] {"", "meo", "goo", "dio"};
    private static final int[] armorValues = new int[] {0, 5, 7, 11};
    private static final String[] horseTextures = new String[]
    {
        "textures/entity/horse/horse_white.png",
        "textures/entity/horse/horse_creamy.png",
        "textures/entity/horse/horse_chestnut.png",
        "textures/entity/horse/horse_brown.png",
        "textures/entity/horse/horse_black.png",
        "textures/entity/horse/horse_gray.png",
        "textures/entity/horse/horse_darkbrown.png"
    };
    private static final String[] HORSE_TEXTURES_ABBR = new String[] {"hwh", "hcr", "hch", "hbr", "hbl", "hgr", "hdb"};
    private static final String[] horseMarkingTextures = new String[]
    {
        null,
        "textures/entity/horse/horse_markings_white.png",
        "textures/entity/horse/horse_markings_whitefield.png",
        "textures/entity/horse/horse_markings_whitedots.png",
        "textures/entity/horse/horse_markings_blackdots.png"
    };
    private static final String[] HORSE_MARKING_TEXTURES_ABBR = new String[] {"", "wo_", "wmo", "wdo", "bdo"};
    private int eatingHaystackCounter;
    private int openMouthCounter;
    private int jumpRearingCounter;
    public int tailCounter;
    public int sprintCounter;
    protected boolean horseJumping;
    private AnimalChest horseChest;
    private boolean hasReproduced;
    protected int temper;
    protected float jumpPower;
    private boolean allowStandSliding;
    private float headLean;
    private float prevHeadLean;
    private float rearingAmount;
    private float prevRearingAmount;
    private float mouthOpenness;
    private float prevMouthOpenness;
    private int gallopTime;
    private String texturePrefix;
    private String[] horseTexturesArray = new String[3];

    /**
     * Whether the last rebuild of the layered texture paths found valid color, marking and armor indices.
     */
    private boolean hasValidTextures = false;

    public EntityHorse(World worldIn)
    {
        super(worldIn);
        this.setSize(1.4F, 1.6F);
        this.isImmuneToFire = false;
        this.setChested(false);
        ((PathNavigateGround)this.getNavigator()).setAvoidsWater(true);
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIPanic(this, 1.2));
        this.tasks.addTask(1, new EntityAIRunAroundLikeCrazy(this, 1.2));
        this.tasks.addTask(2, new EntityAIMate(this, 1.0));
        this.tasks.addTask(4, new EntityAIFollowParent(this, 1.0));
        this.tasks.addTask(6, new EntityAIWander(this, 0.7));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.initHorseChest();
    }

    @Override
    protected void entityInit()
    {
        super.entityInit();
        this.dataWatcher.addObject(16, 0);
        this.dataWatcher.addObject(19, (byte)0);
        this.dataWatcher.addObject(20, 0);
        this.dataWatcher.addObject(21, String.valueOf(""));
        this.dataWatcher.addObject(22, 0);
    }

    public void setHorseType(int type)
    {
        this.dataWatcher.updateObject(19, (byte)type);
        this.resetTexturePrefix();
    }

    public int getHorseType()
    {
        return this.dataWatcher.getWatchableObjectByte(19);
    }

    public void setHorseVariant(int variant)
    {
        this.dataWatcher.updateObject(20, variant);
        this.resetTexturePrefix();
    }

    public int getHorseVariant()
    {
        return this.dataWatcher.getWatchableObjectInt(20);
    }

    @Override
    public String getName()
    {
        if (this.hasCustomName())
        {
            return this.getCustomNameTag();
        }

        int horseType = this.getHorseType();

        switch (horseType)
        {
            case 0:
            default:
                return StatCollector.translateToLocal("entity.horse.name");

            case 1:
                return StatCollector.translateToLocal("entity.donkey.name");

            case 2:
                return StatCollector.translateToLocal("entity.mule.name");

            case 3:
                return StatCollector.translateToLocal("entity.zombiehorse.name");

            case 4:
                return StatCollector.translateToLocal("entity.skeletonhorse.name");
        }
    }

    private boolean getHorseWatchableBoolean(int flagMask)
    {
        return (this.dataWatcher.getWatchableObjectInt(16) & flagMask) != 0;
    }

    private void setHorseWatchableBoolean(int flagMask, boolean flagValue)
    {
        int watchableObjectInt = this.dataWatcher.getWatchableObjectInt(16);

        if (flagValue)
        {
            this.dataWatcher.updateObject(16, watchableObjectInt | flagMask);
        }
        else
        {
            this.dataWatcher.updateObject(16, watchableObjectInt & ~flagMask);
        }
    }

    public boolean isAdultHorse()
    {
        return !this.isChild();
    }

    public boolean isTame()
    {
        return this.getHorseWatchableBoolean(2);
    }

    /**
     * Returns whether the horse is grown enough to be saddled and mounted, which is true for adults.
     */
    public boolean canBeRidden()
    {
        return this.isAdultHorse();
    }

    public String getOwnerId()
    {
        return this.dataWatcher.getWatchableObjectString(21);
    }

    public void setOwnerId(String id)
    {
        this.dataWatcher.updateObject(21, id);
    }

    public float getHorseSize()
    {
        return 0.5F;
    }

    @Override
    public void setScaleForAge(boolean child)
    {
        if (child)
        {
            this.setScale(this.getHorseSize());
        }
        else
        {
            this.setScale(1.0F);
        }
    }

    public boolean isHorseJumping()
    {
        return this.horseJumping;
    }

    public void setHorseTamed(boolean tamed)
    {
        this.setHorseWatchableBoolean(2, tamed);
    }

    public void setHorseJumping(boolean jumping)
    {
        this.horseJumping = jumping;
    }

    @Override
    public boolean allowLeashing()
    {
        return !this.isUndead() && super.allowLeashing();
    }

    @Override
    protected void onLeashDistance(float distance)
    {
        if (distance > 6.0F && this.isEatingHaystack())
        {
            this.setEatingHaystack(false);
        }
    }

    public boolean isChested()
    {
        return this.getHorseWatchableBoolean(8);
    }

    public int getHorseArmorIndexSynced()
    {
        return this.dataWatcher.getWatchableObjectInt(22);
    }

    private int getHorseArmorIndex(ItemStack itemStackIn)
    {
        if (itemStackIn == null)
        {
            return 0;
        }
        else
        {
            Item item = itemStackIn.getItem();

            if (item == Items.iron_horse_armor)
            {
                return 1;
            }
            else if (item == Items.golden_horse_armor)
            {
                return 2;
            }
            else
            {
                return item == Items.diamond_horse_armor ? 3 : 0;
            }
        }
    }

    public boolean isEatingHaystack()
    {
        return this.getHorseWatchableBoolean(32);
    }

    public boolean isRearing()
    {
        return this.getHorseWatchableBoolean(64);
    }

    public boolean isBreeding()
    {
        return this.getHorseWatchableBoolean(16);
    }

    public boolean getHasReproduced()
    {
        return this.hasReproduced;
    }

    public void setHorseArmorStack(ItemStack itemStackIn)
    {
        this.dataWatcher.updateObject(22, this.getHorseArmorIndex(itemStackIn));
        this.resetTexturePrefix();
    }

    public void setBreeding(boolean breeding)
    {
        this.setHorseWatchableBoolean(16, breeding);
    }

    public void setChested(boolean chested)
    {
        this.setHorseWatchableBoolean(8, chested);
    }

    public void setHasReproduced(boolean hasReproducedIn)
    {
        this.hasReproduced = hasReproducedIn;
    }

    public void setHorseSaddled(boolean saddled)
    {
        this.setHorseWatchableBoolean(4, saddled);
    }

    public int getTemper()
    {
        return this.temper;
    }

    public void setTemper(int temperIn)
    {
        this.temper = temperIn;
    }

    public int increaseTemper(int temperIncrease)
    {
        int temperIn = MathHelper.clamp_int(this.getTemper() + temperIncrease, 0, this.getMaxTemper());
        this.setTemper(temperIn);
        return temperIn;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        Entity entity = source.getEntity();
        return this.riddenByEntity != null && this.riddenByEntity.equals(entity) ? false : super.attackEntityFrom(source, amount);
    }

    @Override
    public int getTotalArmorValue()
    {
        return armorValues[this.getHorseArmorIndexSynced()];
    }

    @Override
    public boolean canBePushed()
    {
        return this.riddenByEntity == null;
    }

    public boolean prepareChunkForSpawn()
    {
        int x = MathHelper.floor_double(this.posX);
        int z = MathHelper.floor_double(this.posZ);
        this.worldObj.getBiomeGenForCoords(new BlockPos(x, 0, z));
        return true;
    }

    public void dropChests()
    {
        if (!this.worldObj.isRemote && this.isChested())
        {
            this.dropItem(Item.getItemFromBlock(Blocks.chest), 1);
            this.setChested(false);
        }
    }

    private void eatingHorse()
    {
        this.openHorseMouth();

        if (!this.isSilent())
        {
            this.worldObj.playSoundAtEntity(this, "eating", 1.0F, 1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F);
        }
    }

    @Override
    public void fall(float distance, float damageMultiplier)
    {
        if (distance > 1.0F)
        {
            this.playSound("mob.horse.land", 0.4F, 1.0F);
        }

        int amount = MathHelper.ceiling_float_int((distance * 0.5F - 3.0F) * damageMultiplier);

        if (amount > 0)
        {
            this.attackEntityFrom(DamageSource.fall, amount);

            if (this.riddenByEntity != null)
            {
                this.riddenByEntity.attackEntityFrom(DamageSource.fall, amount);
            }

            Block block = this.worldObj
                          .getBlockState(new BlockPos(this.posX, this.posY - 0.2 - this.prevRotationYaw, this.posZ))
                          .getBlock();

            if (block.getMaterial() != Material.air && !this.isSilent())
            {
                Block.SoundType block$soundtype = block.stepSound;
                this.worldObj
                .playSoundAtEntity(this, block$soundtype.getStepSound(), block$soundtype.getVolume() * 0.5F, block$soundtype.getFrequency() * 0.75F);
            }
        }
    }

    private int getChestSize()
    {
        int horseType = this.getHorseType();
        return !this.isChested() || horseType != 1 && horseType != 2 ? 2 : 17;
    }

    private void initHorseChest()
    {
        AnimalChest horseChest = this.horseChest;
        this.horseChest = new AnimalChest("HorseChest", this.getChestSize());
        this.horseChest.setCustomName(this.getName());

        if (horseChest != null)
        {
            horseChest.removeInventoryChangeListener(this);
            int sharedSlotCount = Math.min(horseChest.getSizeInventory(), this.horseChest.getSizeInventory());

            for (int index = 0; index < sharedSlotCount; index++)
            {
                ItemStack stackInSlot = horseChest.getStackInSlot(index);

                if (stackInSlot != null)
                {
                    this.horseChest.setInventorySlotContents(index, stackInSlot.copy());
                }
            }
        }

        this.horseChest.addInventoryChangeListener(this);
        this.updateHorseSlots();
    }

    private void updateHorseSlots()
    {
        if (!this.worldObj.isRemote)
        {
            this.setHorseSaddled(this.horseChest.getStackInSlot(0) != null);

            if (this.canWearArmor())
            {
                this.setHorseArmorStack(this.horseChest.getStackInSlot(1));
            }
        }
    }

    @Override
    public void onInventoryChanged(InventoryBasic invBasic)
    {
        int horseArmorIndexSynced = this.getHorseArmorIndexSynced();
        boolean isHorseSaddled = this.isHorseSaddled();
        this.updateHorseSlots();

        if (this.ticksExisted > 20)
        {
            if (horseArmorIndexSynced == 0 && horseArmorIndexSynced != this.getHorseArmorIndexSynced())
            {
                this.playSound("mob.horse.armor", 0.5F, 1.0F);
            }
            else if (horseArmorIndexSynced != this.getHorseArmorIndexSynced())
            {
                this.playSound("mob.horse.armor", 0.5F, 1.0F);
            }

            if (!isHorseSaddled && this.isHorseSaddled())
            {
                this.playSound("mob.horse.leather", 0.5F, 1.0F);
            }
        }
    }

    @Override
    public boolean getCanSpawnHere()
    {
        this.prepareChunkForSpawn();
        return super.getCanSpawnHere();
    }

    protected EntityHorse getClosestHorse(Entity entityIn, double distance)
    {
        double closestDistanceSq = Double.MAX_VALUE;
        Entity entity = null;

        for (Entity candidateHorse : this.worldObj
                .getEntitiesInAABBexcluding(entityIn, entityIn.getEntityBoundingBox().addCoord(distance, distance, distance), horseBreedingSelector))
        {
            double distanceSq = candidateHorse.getDistanceSq(entityIn.posX, entityIn.posY, entityIn.posZ);

            if (distanceSq < closestDistanceSq)
            {
                entity = candidateHorse;
                closestDistanceSq = distanceSq;
            }
        }

        return (EntityHorse)entity;
    }

    public double getHorseJumpStrength()
    {
        return this.getEntityAttribute(horseJumpStrength).getAttributeValue();
    }

    @Override
    protected String getDeathSound()
    {
        this.openHorseMouth();
        int horseType = this.getHorseType();

        if (horseType == 3)
        {
            return "mob.horse.zombie.death";
        }
        else if (horseType == 4)
        {
            return "mob.horse.skeleton.death";
        }
        else
        {
            return horseType != 1 && horseType != 2 ? "mob.horse.death" : "mob.horse.donkey.death";
        }
    }

    @Override
    protected Item getDropItem()
    {
        boolean skipFleshDrop = this.rand.nextInt(4) == 0;
        int horseType = this.getHorseType();

        if (horseType == 4)
        {
            return Items.bone;
        }
        else if (horseType == 3)
        {
            return skipFleshDrop ? null : Items.rotten_flesh;
        }
        else
        {
            return Items.leather;
        }
    }

    @Override
    protected String getHurtSound()
    {
        this.openHorseMouth();

        if (this.rand.nextInt(3) == 0)
        {
            this.makeHorseRear();
        }

        int horseType = this.getHorseType();

        if (horseType == 3)
        {
            return "mob.horse.zombie.hit";
        }
        else if (horseType == 4)
        {
            return "mob.horse.skeleton.hit";
        }
        else
        {
            return horseType != 1 && horseType != 2 ? "mob.horse.hit" : "mob.horse.donkey.hit";
        }
    }

    public boolean isHorseSaddled()
    {
        return this.getHorseWatchableBoolean(4);
    }

    @Override
    protected String getLivingSound()
    {
        this.openHorseMouth();

        if (this.rand.nextInt(10) == 0 && !this.isMovementBlocked())
        {
            this.makeHorseRear();
        }

        int horseType = this.getHorseType();

        if (horseType == 3)
        {
            return "mob.horse.zombie.idle";
        }
        else if (horseType == 4)
        {
            return "mob.horse.skeleton.idle";
        }
        else
        {
            return horseType != 1 && horseType != 2 ? "mob.horse.idle" : "mob.horse.donkey.idle";
        }
    }

    protected String getAngrySoundName()
    {
        this.openHorseMouth();
        this.makeHorseRear();
        int horseType = this.getHorseType();

        if (horseType == 3 || horseType == 4)
        {
            return null;
        }
        else
        {
            return horseType != 1 && horseType != 2 ? "mob.horse.angry" : "mob.horse.donkey.angry";
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, Block blockIn)
    {
        Block.SoundType block$soundtype = blockIn.stepSound;

        if (this.worldObj.getBlockState(pos.up()).getBlock() == Blocks.snow_layer)
        {
            block$soundtype = Blocks.snow_layer.stepSound;
        }

        if (!blockIn.getMaterial().isLiquid())
        {
            int horseType = this.getHorseType();

            if (this.riddenByEntity != null && horseType != 1 && horseType != 2)
            {
                this.gallopTime++;

                if (this.gallopTime > 5 && this.gallopTime % 3 == 0)
                {
                    this.playSound("mob.horse.gallop", block$soundtype.getVolume() * 0.15F, block$soundtype.getFrequency());

                    if (horseType == 0 && this.rand.nextInt(10) == 0)
                    {
                        this.playSound("mob.horse.breathe", block$soundtype.getVolume() * 0.6F, block$soundtype.getFrequency());
                    }
                }
                else if (this.gallopTime <= 5)
                {
                    this.playSound("mob.horse.wood", block$soundtype.getVolume() * 0.15F, block$soundtype.getFrequency());
                }
            }
            else if (block$soundtype == Block.soundTypeWood)
            {
                this.playSound("mob.horse.wood", block$soundtype.getVolume() * 0.15F, block$soundtype.getFrequency());
            }
            else
            {
                this.playSound("mob.horse.soft", block$soundtype.getVolume() * 0.15F, block$soundtype.getFrequency());
            }
        }
    }

    @Override
    protected void applyEntityAttributes()
    {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(horseJumpStrength);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(53.0);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.225F);
    }

    @Override
    public int getMaxSpawnedInChunk()
    {
        return 6;
    }

    public int getMaxTemper()
    {
        return 100;
    }

    @Override
    protected float getSoundVolume()
    {
        return 0.8F;
    }

    @Override
    public int getTalkInterval()
    {
        return 400;
    }

    /**
     * Returns whether the horse is drawn with a layered texture, which is true for a normal horse or any horse wearing
     * armor.
     */
    public boolean hasLayeredTextures()
    {
        return this.getHorseType() == 0 || this.getHorseArmorIndexSynced() > 0;
    }

    private void resetTexturePrefix()
    {
        this.texturePrefix = null;
    }

    /**
     * Returns whether the layered texture paths built by setHorseTexturePaths are valid.
     */
    public boolean areTexturesValid()
    {
        return this.hasValidTextures;
    }

    private void setHorseTexturePaths()
    {
        this.texturePrefix = "horse/";
        this.horseTexturesArray[0] = null;
        this.horseTexturesArray[1] = null;
        this.horseTexturesArray[2] = null;
        int horseType = this.getHorseType();
        int horseVariant = this.getHorseVariant();

        if (horseType == 0)
        {
            int colorIndex = horseVariant & 0xFF;
            int markingIndex = (horseVariant & 0xFF00) >> 8;

            if (colorIndex >= horseTextures.length)
            {
                this.hasValidTextures = false;
                return;
            }

            this.horseTexturesArray[0] = horseTextures[colorIndex];
            this.texturePrefix = this.texturePrefix + HORSE_TEXTURES_ABBR[colorIndex];

            if (markingIndex >= horseMarkingTextures.length)
            {
                this.hasValidTextures = false;
                return;
            }

            this.horseTexturesArray[1] = horseMarkingTextures[markingIndex];
            this.texturePrefix = this.texturePrefix + HORSE_MARKING_TEXTURES_ABBR[markingIndex];
        }
        else
        {
            this.horseTexturesArray[0] = "";
            this.texturePrefix = this.texturePrefix + "_" + horseType + "_";
        }

        int horseArmorIndexSynced = this.getHorseArmorIndexSynced();

        if (horseArmorIndexSynced >= horseArmorTextures.length)
        {
            this.hasValidTextures = false;
        }
        else
        {
            this.horseTexturesArray[2] = horseArmorTextures[horseArmorIndexSynced];
            this.texturePrefix = this.texturePrefix + HORSE_ARMOR_TEXTURES_ABBR[horseArmorIndexSynced];
            this.hasValidTextures = true;
        }
    }

    public String getHorseTexture()
    {
        if (this.texturePrefix == null)
        {
            this.setHorseTexturePaths();
        }

        return this.texturePrefix;
    }

    public String[] getVariantTexturePaths()
    {
        if (this.texturePrefix == null)
        {
            this.setHorseTexturePaths();
        }

        return this.horseTexturesArray;
    }

    public void openGUI(EntityPlayer playerEntity)
    {
        if (!this.worldObj.isRemote && (this.riddenByEntity == null || this.riddenByEntity == playerEntity) && this.isTame())
        {
            this.horseChest.setCustomName(this.getName());
            playerEntity.displayGUIHorse(this, this.horseChest);
        }
    }

    @Override
    public boolean interact(EntityPlayer player)
    {
        ItemStack currentItem = player.inventory.getCurrentItem();

        if (currentItem != null && currentItem.getItem() == Items.spawn_egg)
        {
            return super.interact(player);
        }

        if (!this.isTame() && this.isUndead())
        {
            return false;
        }

        if (this.isTame() && this.isAdultHorse() && player.isSneaking())
        {
            this.openGUI(player);
            return true;
        }

        if (this.canBeRidden() && this.riddenByEntity != null)
        {
            return super.interact(player);
        }

        if (currentItem != null)
        {
            boolean itemUsed = false;

            if (this.canWearArmor())
            {
                int armorIndex = -1;

                if (currentItem.getItem() == Items.iron_horse_armor)
                {
                    armorIndex = 1;
                }
                else if (currentItem.getItem() == Items.golden_horse_armor)
                {
                    armorIndex = 2;
                }
                else if (currentItem.getItem() == Items.diamond_horse_armor)
                {
                    armorIndex = 3;
                }

                if (armorIndex >= 0)
                {
                    if (!this.isTame())
                    {
                        this.makeHorseRearWithSound();
                        return true;
                    }

                    this.openGUI(player);
                    return true;
                }
            }

            if (!itemUsed && !this.isUndead())
            {
                float healAmount = 0.0F;
                int growth = 0;
                int temperIncrease = 0;

                if (currentItem.getItem() == Items.wheat)
                {
                    healAmount = 2.0F;
                    growth = 20;
                    temperIncrease = 3;
                }
                else if (currentItem.getItem() == Items.sugar)
                {
                    healAmount = 1.0F;
                    growth = 30;
                    temperIncrease = 3;
                }
                else if (Block.getBlockFromItem(currentItem.getItem()) == Blocks.hay_block)
                {
                    healAmount = 20.0F;
                    growth = 180;
                }
                else if (currentItem.getItem() == Items.apple)
                {
                    healAmount = 3.0F;
                    growth = 60;
                    temperIncrease = 3;
                }
                else if (currentItem.getItem() == Items.golden_carrot)
                {
                    healAmount = 4.0F;
                    growth = 60;
                    temperIncrease = 5;

                    if (this.isTame() && this.getGrowingAge() == 0)
                    {
                        itemUsed = true;
                        this.setInLove(player);
                    }
                }
                else if (currentItem.getItem() == Items.golden_apple)
                {
                    healAmount = 10.0F;
                    growth = 240;
                    temperIncrease = 10;

                    if (this.isTame() && this.getGrowingAge() == 0)
                    {
                        itemUsed = true;
                        this.setInLove(player);
                    }
                }

                if (this.getHealth() < this.getMaxHealth() && healAmount > 0.0F)
                {
                    this.heal(healAmount);
                    itemUsed = true;
                }

                if (!this.isAdultHorse() && growth > 0)
                {
                    this.addGrowth(growth);
                    itemUsed = true;
                }

                if (temperIncrease > 0 && (itemUsed || !this.isTame()) && temperIncrease < this.getMaxTemper())
                {
                    itemUsed = true;
                    this.increaseTemper(temperIncrease);
                }

                if (itemUsed)
                {
                    this.eatingHorse();
                }
            }

            if (!this.isTame() && !itemUsed)
            {
                if (currentItem != null && currentItem.interactWithEntity(player, this))
                {
                    return true;
                }

                this.makeHorseRearWithSound();
                return true;
            }

            if (!itemUsed && this.canCarryChest() && !this.isChested() && currentItem.getItem() == Item.getItemFromBlock(Blocks.chest))
            {
                this.setChested(true);
                this.playSound("mob.chickenplop", 1.0F, (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F);
                itemUsed = true;
                this.initHorseChest();
            }

            if (!itemUsed && this.canBeRidden() && !this.isHorseSaddled() && currentItem.getItem() == Items.saddle)
            {
                this.openGUI(player);
                return true;
            }

            if (itemUsed)
            {
                if (!player.capabilities.isCreativeMode && --currentItem.stackSize == 0)
                {
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                }

                return true;
            }
        }

        if (!this.canBeRidden() || this.riddenByEntity != null)
        {
            return super.interact(player);
        }

        if (currentItem != null && currentItem.interactWithEntity(player, this))
        {
            return true;
        }

        this.mountTo(player);
        return true;
    }

    private void mountTo(EntityPlayer player)
    {
        player.rotationYaw = this.rotationYaw;
        player.rotationPitch = this.rotationPitch;
        this.setEatingHaystack(false);
        this.setRearing(false);

        if (!this.worldObj.isRemote)
        {
            player.mountEntity(this);
        }
    }

    public boolean canWearArmor()
    {
        return this.getHorseType() == 0;
    }

    public boolean canCarryChest()
    {
        int horseType = this.getHorseType();
        return horseType == 2 || horseType == 1;
    }

    @Override
    protected boolean isMovementBlocked()
    {
        return this.riddenByEntity != null && this.isHorseSaddled() ? true : this.isEatingHaystack() || this.isRearing();
    }

    public boolean isUndead()
    {
        int horseType = this.getHorseType();
        return horseType == 3 || horseType == 4;
    }

    public boolean isSterile()
    {
        return this.isUndead() || this.getHorseType() == 2;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack)
    {
        return false;
    }

    private void moveTail()
    {
        this.tailCounter = 1;
    }

    @Override
    public void onDeath(DamageSource cause)
    {
        super.onDeath(cause);

        if (!this.worldObj.isRemote)
        {
            this.dropChestItems();
        }
    }

    @Override
    public void onLivingUpdate()
    {
        if (this.rand.nextInt(200) == 0)
        {
            this.moveTail();
        }

        super.onLivingUpdate();

        if (!this.worldObj.isRemote)
        {
            if (this.rand.nextInt(900) == 0 && this.deathTime == 0)
            {
                this.heal(1.0F);
            }

            if (!this.isEatingHaystack()
                    && this.riddenByEntity == null
                    && this.rand.nextInt(300) == 0
                    && this.worldObj
                    .getBlockState(
                        new BlockPos(
                            MathHelper.floor_double(this.posX),
                            MathHelper.floor_double(this.posY) - 1,
                            MathHelper.floor_double(this.posZ)
                        )
                    )
                    .getBlock()
                    == Blocks.grass)
            {
                this.setEatingHaystack(true);
            }

            if (this.isEatingHaystack() && ++this.eatingHaystackCounter > 50)
            {
                this.eatingHaystackCounter = 0;
                this.setEatingHaystack(false);
            }

            if (this.isBreeding() && !this.isAdultHorse() && !this.isEatingHaystack())
            {
                EntityHorse closestHorse = this.getClosestHorse(this, 16.0);

                if (closestHorse != null && this.getDistanceSqToEntity(closestHorse) > 4.0)
                {
                    this.navigator.getPathToEntityLiving(closestHorse);
                }
            }
        }
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();

        if (this.worldObj.isRemote && this.dataWatcher.hasObjectChanged())
        {
            this.dataWatcher.clearObjectChanged();
            this.resetTexturePrefix();
        }

        if (this.openMouthCounter > 0 && ++this.openMouthCounter > 30)
        {
            this.openMouthCounter = 0;
            this.setHorseWatchableBoolean(128, false);
        }

        if (!this.worldObj.isRemote && this.jumpRearingCounter > 0 && ++this.jumpRearingCounter > 20)
        {
            this.jumpRearingCounter = 0;
            this.setRearing(false);
        }

        if (this.tailCounter > 0 && ++this.tailCounter > 8)
        {
            this.tailCounter = 0;
        }

        if (this.sprintCounter > 0)
        {
            this.sprintCounter++;

            if (this.sprintCounter > 300)
            {
                this.sprintCounter = 0;
            }
        }

        this.prevHeadLean = this.headLean;

        if (this.isEatingHaystack())
        {
            this.headLean = this.headLean + ((1.0F - this.headLean) * 0.4F + 0.05F);

            if (this.headLean > 1.0F)
            {
                this.headLean = 1.0F;
            }
        }
        else
        {
            this.headLean = this.headLean + ((0.0F - this.headLean) * 0.4F - 0.05F);

            if (this.headLean < 0.0F)
            {
                this.headLean = 0.0F;
            }
        }

        this.prevRearingAmount = this.rearingAmount;

        if (this.isRearing())
        {
            this.prevHeadLean = this.headLean = 0.0F;
            this.rearingAmount = this.rearingAmount + ((1.0F - this.rearingAmount) * 0.4F + 0.05F);

            if (this.rearingAmount > 1.0F)
            {
                this.rearingAmount = 1.0F;
            }
        }
        else
        {
            this.allowStandSliding = false;
            this.rearingAmount = this.rearingAmount
                                   + ((0.8F * this.rearingAmount * this.rearingAmount * this.rearingAmount - this.rearingAmount) * 0.6F - 0.05F);

            if (this.rearingAmount < 0.0F)
            {
                this.rearingAmount = 0.0F;
            }
        }

        this.prevMouthOpenness = this.mouthOpenness;

        if (this.getHorseWatchableBoolean(128))
        {
            this.mouthOpenness = this.mouthOpenness + ((1.0F - this.mouthOpenness) * 0.7F + 0.05F);

            if (this.mouthOpenness > 1.0F)
            {
                this.mouthOpenness = 1.0F;
            }
        }
        else
        {
            this.mouthOpenness = this.mouthOpenness + ((0.0F - this.mouthOpenness) * 0.7F - 0.05F);

            if (this.mouthOpenness < 0.0F)
            {
                this.mouthOpenness = 0.0F;
            }
        }
    }

    private void openHorseMouth()
    {
        if (!this.worldObj.isRemote)
        {
            this.openMouthCounter = 1;
            this.setHorseWatchableBoolean(128, true);
        }
    }

    private boolean canMate()
    {
        return this.riddenByEntity == null
               && this.ridingEntity == null
               && this.isTame()
               && this.isAdultHorse()
               && !this.isSterile()
               && this.getHealth() >= this.getMaxHealth()
               && this.isInLove();
    }

    @Override
    public void setEating(boolean eating)
    {
        this.setHorseWatchableBoolean(32, eating);
    }

    public void setEatingHaystack(boolean eating)
    {
        this.setEating(eating);
    }

    public void setRearing(boolean rearing)
    {
        if (rearing)
        {
            this.setEatingHaystack(false);
        }

        this.setHorseWatchableBoolean(64, rearing);
    }

    private void makeHorseRear()
    {
        if (!this.worldObj.isRemote)
        {
            this.jumpRearingCounter = 1;
            this.setRearing(true);
        }
    }

    public void makeHorseRearWithSound()
    {
        this.makeHorseRear();
        String angrySoundName = this.getAngrySoundName();

        if (angrySoundName != null)
        {
            this.playSound(angrySoundName, this.getSoundVolume(), this.getSoundPitch());
        }
    }

    public void dropChestItems()
    {
        this.dropItemsInChest(this, this.horseChest);
        this.dropChests();
    }

    private void dropItemsInChest(Entity entityIn, AnimalChest animalChestIn)
    {
        if (animalChestIn != null && !this.worldObj.isRemote)
        {
            for (int index = 0; index < animalChestIn.getSizeInventory(); index++)
            {
                ItemStack stackInSlot = animalChestIn.getStackInSlot(index);

                if (stackInSlot != null)
                {
                    this.entityDropItem(stackInSlot, 0.0F);
                }
            }
        }
    }

    public boolean setTamedBy(EntityPlayer player)
    {
        this.setOwnerId(player.getUniqueID().toString());
        this.setHorseTamed(true);
        return true;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward)
    {
        if (this.riddenByEntity != null && this.riddenByEntity instanceof EntityLivingBase && this.isHorseSaddled())
        {
            this.prevRotationYaw = this.rotationYaw = this.riddenByEntity.rotationYaw;
            this.rotationPitch = this.riddenByEntity.rotationPitch * 0.5F;
            this.setRotation(this.rotationYaw, this.rotationPitch);
            this.rotationYawHead = this.renderYawOffset = this.rotationYaw;
            strafe = ((EntityLivingBase)this.riddenByEntity).moveStrafing * 0.5F;
            forward = ((EntityLivingBase)this.riddenByEntity).moveForward;

            if (forward <= 0.0F)
            {
                forward *= 0.25F;
                this.gallopTime = 0;
            }

            if (this.onGround && this.jumpPower == 0.0F && this.isRearing() && !this.allowStandSliding)
            {
                strafe = 0.0F;
                forward = 0.0F;
            }

            if (this.jumpPower > 0.0F && !this.isHorseJumping() && this.onGround)
            {
                this.motionY = this.getHorseJumpStrength() * this.jumpPower;

                if (this.isPotionActive(Potion.jump))
                {
                    this.motionY = this.motionY + (this.getActivePotionEffect(Potion.jump).getAmplifier() + 1) * 0.1F;
                }

                this.setHorseJumping(true);
                this.isAirBorne = true;

                if (forward > 0.0F)
                {
                    float sinYaw = MathHelper.sin(this.rotationYaw * (float) Math.PI / 180.0F);
                    float cosYaw = MathHelper.cos(this.rotationYaw * (float) Math.PI / 180.0F);
                    this.motionX = this.motionX + -0.4F * sinYaw * this.jumpPower;
                    this.motionZ = this.motionZ + 0.4F * cosYaw * this.jumpPower;
                    this.playSound("mob.horse.jump", 0.4F, 1.0F);
                }

                this.jumpPower = 0.0F;
            }

            this.stepHeight = 1.0F;
            this.jumpMovementFactor = this.getAIMoveSpeed() * 0.1F;

            if (!this.worldObj.isRemote)
            {
                this.setAIMoveSpeed((float)this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
                super.moveEntityWithHeading(strafe, forward);
            }

            if (this.onGround)
            {
                this.jumpPower = 0.0F;
                this.setHorseJumping(false);
            }

            this.prevLimbSwingAmount = this.limbSwingAmount;
            double deltaX = this.posX - this.prevPosX;
            double deltaZ = this.posZ - this.prevPosZ;
            float limbSwingTarget = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ) * 4.0F;

            if (limbSwingTarget > 1.0F)
            {
                limbSwingTarget = 1.0F;
            }

            this.limbSwingAmount = this.limbSwingAmount + (limbSwingTarget - this.limbSwingAmount) * 0.4F;
            this.limbSwing = this.limbSwing + this.limbSwingAmount;
        }
        else
        {
            this.stepHeight = 0.5F;
            this.jumpMovementFactor = 0.02F;
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        super.writeEntityToNBT(tagCompound);
        tagCompound.setBoolean("EatingHaystack", this.isEatingHaystack());
        tagCompound.setBoolean("ChestedHorse", this.isChested());
        tagCompound.setBoolean("HasReproduced", this.getHasReproduced());
        tagCompound.setBoolean("Bred", this.isBreeding());
        tagCompound.setInteger("Type", this.getHorseType());
        tagCompound.setInteger("Variant", this.getHorseVariant());
        tagCompound.setInteger("Temper", this.getTemper());
        tagCompound.setBoolean("Tame", this.isTame());
        tagCompound.setString("OwnerUUID", this.getOwnerId());

        if (this.isChested())
        {
            NBTTagList nbtTagList = new NBTTagList();

            for (int index = 2; index < this.horseChest.getSizeInventory(); index++)
            {
                ItemStack stackInSlot = this.horseChest.getStackInSlot(index);

                if (stackInSlot != null)
                {
                    NBTTagCompound nbtTagCompound = new NBTTagCompound();
                    nbtTagCompound.setByte("Slot", (byte)index);
                    stackInSlot.writeToNBT(nbtTagCompound);
                    nbtTagList.appendTag(nbtTagCompound);
                }
            }

            tagCompound.setTag("Items", nbtTagList);
        }

        if (this.horseChest.getStackInSlot(1) != null)
        {
            tagCompound.setTag("ArmorItem", this.horseChest.getStackInSlot(1).writeToNBT(new NBTTagCompound()));
        }

        if (this.horseChest.getStackInSlot(0) != null)
        {
            tagCompound.setTag("SaddleItem", this.horseChest.getStackInSlot(0).writeToNBT(new NBTTagCompound()));
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        super.readEntityFromNBT(tagCompund);
        this.setEatingHaystack(tagCompund.getBoolean("EatingHaystack"));
        this.setBreeding(tagCompund.getBoolean("Bred"));
        this.setChested(tagCompund.getBoolean("ChestedHorse"));
        this.setHasReproduced(tagCompund.getBoolean("HasReproduced"));
        this.setHorseType(tagCompund.getInteger("Type"));
        this.setHorseVariant(tagCompund.getInteger("Variant"));
        this.setTemper(tagCompund.getInteger("Temper"));
        this.setHorseTamed(tagCompund.getBoolean("Tame"));
        String id = "";

        if (tagCompund.hasKey("OwnerUUID", 8))
        {
            id = tagCompund.getString("OwnerUUID");
        }
        else
        {
            String string = tagCompund.getString("Owner");
            id = PreYggdrasilConverter.getStringUUIDFromName(string);
        }

        if (id.length() > 0)
        {
            this.setOwnerId(id);
        }

        IAttributeInstance attributeInstance = this.getAttributeMap().getAttributeInstanceByName("Speed");

        if (attributeInstance != null)
        {
            this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(attributeInstance.getBaseValue() * 0.25);
        }

        if (this.isChested())
        {
            NBTTagList tagList = tagCompund.getTagList("Items", 10);
            this.initHorseChest();

            for (int index = 0; index < tagList.tagCount(); index++)
            {
                NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
                int slotIndex = compoundTagAt.getByte("Slot") & 255;

                if (slotIndex >= 2 && slotIndex < this.horseChest.getSizeInventory())
                {
                    this.horseChest.setInventorySlotContents(slotIndex, ItemStack.loadItemStackFromNBT(compoundTagAt));
                }
            }
        }

        if (tagCompund.hasKey("ArmorItem", 10))
        {
            ItemStack itemStack = ItemStack.loadItemStackFromNBT(tagCompund.getCompoundTag("ArmorItem"));

            if (itemStack != null && isArmorItem(itemStack.getItem()))
            {
                this.horseChest.setInventorySlotContents(1, itemStack);
            }
        }

        if (tagCompund.hasKey("SaddleItem", 10))
        {
            ItemStack saddleStack = ItemStack.loadItemStackFromNBT(tagCompund.getCompoundTag("SaddleItem"));

            if (saddleStack != null && saddleStack.getItem() == Items.saddle)
            {
                this.horseChest.setInventorySlotContents(0, saddleStack);
            }
        }
        else if (tagCompund.getBoolean("Saddle"))
        {
            this.horseChest.setInventorySlotContents(0, new ItemStack(Items.saddle));
        }

        this.updateHorseSlots();
    }

    @Override
    public boolean canMateWith(EntityAnimal otherAnimal)
    {
        if (otherAnimal == this)
        {
            return false;
        }
        else if (otherAnimal.getClass() != this.getClass())
        {
            return false;
        }
        else
        {
            EntityHorse entityHorse = (EntityHorse)otherAnimal;

            if (this.canMate() && entityHorse.canMate())
            {
                int horseType = this.getHorseType();
                int otherHorseType = entityHorse.getHorseType();
                return horseType == otherHorseType || horseType == 0 && otherHorseType == 1 || horseType == 1 && otherHorseType == 0;
            }
            else
            {
                return false;
            }
        }
    }

    @Override
    public EntityAgeable createChild(EntityAgeable ageable)
    {
        EntityHorse entityHorse = (EntityHorse)ageable;
        EntityHorse childHorse = new EntityHorse(this.worldObj);
        int horseType = this.getHorseType();
        int otherHorseType = entityHorse.getHorseType();
        int type = 0;

        if (horseType == otherHorseType)
        {
            type = horseType;
        }
        else if (horseType == 0 && otherHorseType == 1 || horseType == 1 && otherHorseType == 0)
        {
            type = 2;
        }

        if (type == 0)
        {
            int colorRoll = this.rand.nextInt(9);
            int variant;

            if (colorRoll < 4)
            {
                variant = this.getHorseVariant() & 0xFF;
            }
            else if (colorRoll < 8)
            {
                variant = entityHorse.getHorseVariant() & 0xFF;
            }
            else
            {
                variant = this.rand.nextInt(7);
            }

            int markingRoll = this.rand.nextInt(5);

            if (markingRoll < 2)
            {
                variant |= this.getHorseVariant() & 0xFF00;
            }
            else if (markingRoll < 4)
            {
                variant |= entityHorse.getHorseVariant() & 0xFF00;
            }
            else
            {
                variant |= this.rand.nextInt(5) << 8 & 0xFF00;
            }

            childHorse.setHorseVariant(variant);
        }

        childHorse.setHorseType(type);
        double maxHealthSum = this.getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue()
                    + ageable.getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue()
                    + this.getModifiedMaxHealth();
        childHorse.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(maxHealthSum / 3.0);
        double jumpStrengthSum = this.getEntityAttribute(horseJumpStrength).getBaseValue() + ageable.getEntityAttribute(horseJumpStrength).getBaseValue() + this.getModifiedJumpStrength();
        childHorse.getEntityAttribute(horseJumpStrength).setBaseValue(jumpStrengthSum / 3.0);
        double movementSpeedSum = this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getBaseValue()
                    + ageable.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getBaseValue()
                    + this.getModifiedMovementSpeed();
        childHorse.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(movementSpeedSum / 3.0);
        return childHorse;
    }

    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, IEntityLivingData livingdata)
    {
        livingdata = super.onInitialSpawn(difficulty, livingdata);
        int type = 0;
        int variant = 0;

        if (livingdata instanceof EntityHorse.GroupData)
        {
            type = ((EntityHorse.GroupData)livingdata).horseType;
            variant = ((EntityHorse.GroupData)livingdata).horseVariant & 0xFF | this.rand.nextInt(5) << 8;
        }
        else
        {
            if (this.rand.nextInt(10) == 0)
            {
                type = 1;
            }
            else
            {
                int colorIndex = this.rand.nextInt(7);
                int markingIndex = this.rand.nextInt(5);
                type = 0;
                variant = colorIndex | markingIndex << 8;
            }

            livingdata = new EntityHorse.GroupData(type, variant);
        }

        this.setHorseType(type);
        this.setHorseVariant(variant);

        if (this.rand.nextInt(5) == 0)
        {
            this.setGrowingAge(-24000);
        }

        if (type != 4 && type != 3)
        {
            this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(this.getModifiedMaxHealth());

            if (type == 0)
            {
                this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(this.getModifiedMovementSpeed());
            }
            else
            {
                this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.175F);
            }
        }
        else
        {
            this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(15.0);
            this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.2F);
        }

        if (type != 2 && type != 1)
        {
            this.getEntityAttribute(horseJumpStrength).setBaseValue(this.getModifiedJumpStrength());
        }
        else
        {
            this.getEntityAttribute(horseJumpStrength).setBaseValue(0.5);
        }

        this.setHealth(this.getMaxHealth());
        return livingdata;
    }

    public float getGrassEatingAmount(float partialTicks)
    {
        return this.prevHeadLean + (this.headLean - this.prevHeadLean) * partialTicks;
    }

    public float getRearingAmount(float partialTicks)
    {
        return this.prevRearingAmount + (this.rearingAmount - this.prevRearingAmount) * partialTicks;
    }

    public float getMouthOpennessAngle(float partialTicks)
    {
        return this.prevMouthOpenness + (this.mouthOpenness - this.prevMouthOpenness) * partialTicks;
    }

    public void setJumpPower(int jumpPowerIn)
    {
        if (this.isHorseSaddled())
        {
            if (jumpPowerIn < 0)
            {
                jumpPowerIn = 0;
            }
            else
            {
                this.allowStandSliding = true;
                this.makeHorseRear();
            }

            if (jumpPowerIn >= 90)
            {
                this.jumpPower = 1.0F;
            }
            else
            {
                this.jumpPower = 0.4F + 0.4F * jumpPowerIn / 90.0F;
            }
        }
    }

    protected void spawnHorseParticles(boolean showHearts)
    {
        EnumParticleTypes particleTypes = showHearts ? EnumParticleTypes.HEART : EnumParticleTypes.SMOKE_NORMAL;

        for (int index = 0; index < 7; index++)
        {
            double xOffset = this.rand.nextGaussian() * 0.02;
            double yOffset = this.rand.nextGaussian() * 0.02;
            double zOffset = this.rand.nextGaussian() * 0.02;
            this.worldObj
            .spawnParticle(
                particleTypes,
                this.posX + this.rand.nextFloat() * this.width * 2.0F - this.width,
                this.posY + 0.5 + this.rand.nextFloat() * this.height,
                this.posZ + this.rand.nextFloat() * this.width * 2.0F - this.width,
                xOffset,
                yOffset,
                zOffset
            );
        }
    }

    @Override
    public void handleStatusUpdate(byte id)
    {
        if (id == 7)
        {
            this.spawnHorseParticles(true);
        }
        else if (id == 6)
        {
            this.spawnHorseParticles(false);
        }
        else
        {
            super.handleStatusUpdate(id);
        }
    }

    @Override
    public void updateRiderPosition()
    {
        super.updateRiderPosition();

        if (this.prevRearingAmount > 0.0F)
        {
            float sinYaw = MathHelper.sin(this.renderYawOffset * (float) Math.PI / 180.0F);
            float cosYaw = MathHelper.cos(this.renderYawOffset * (float) Math.PI / 180.0F);
            float forwardOffset = 0.7F * this.prevRearingAmount;
            float heightOffset = 0.15F * this.prevRearingAmount;
            this.riddenByEntity
            .setPosition(
                this.posX + forwardOffset * sinYaw, this.posY + this.getMountedYOffset() + this.riddenByEntity.getYOffset() + heightOffset, this.posZ - forwardOffset * cosYaw
            );

            if (this.riddenByEntity instanceof EntityLivingBase)
            {
                ((EntityLivingBase)this.riddenByEntity).renderYawOffset = this.renderYawOffset;
            }
        }
    }

    private float getModifiedMaxHealth()
    {
        return 15.0F + this.rand.nextInt(8) + this.rand.nextInt(9);
    }

    private double getModifiedJumpStrength()
    {
        return 0.4F + this.rand.nextDouble() * 0.2 + this.rand.nextDouble() * 0.2 + this.rand.nextDouble() * 0.2;
    }

    private double getModifiedMovementSpeed()
    {
        return (0.45F + this.rand.nextDouble() * 0.3 + this.rand.nextDouble() * 0.3 + this.rand.nextDouble() * 0.3) * 0.25;
    }

    public static boolean isArmorItem(Item item)
    {
        return item == Items.iron_horse_armor || item == Items.golden_horse_armor || item == Items.diamond_horse_armor;
    }

    @Override
    public boolean isOnLadder()
    {
        return false;
    }

    @Override
    public float getEyeHeight()
    {
        return this.height;
    }

    @Override
    public boolean replaceItemInInventory(int inventorySlot, ItemStack itemStackIn)
    {
        if (inventorySlot == 499 && this.canCarryChest())
        {
            if (itemStackIn == null && this.isChested())
            {
                this.setChested(false);
                this.initHorseChest();
                return true;
            }

            if (itemStackIn != null && itemStackIn.getItem() == Item.getItemFromBlock(Blocks.chest) && !this.isChested())
            {
                this.setChested(true);
                this.initHorseChest();
                return true;
            }
        }

        int index = inventorySlot - 400;

        if (index >= 0 && index < 2 && index < this.horseChest.getSizeInventory())
        {
            if (index == 0 && itemStackIn != null && itemStackIn.getItem() != Items.saddle)
            {
                return false;
            }
            else if (index != 1 || (itemStackIn == null || isArmorItem(itemStackIn.getItem())) && this.canWearArmor())
            {
                this.horseChest.setInventorySlotContents(index, itemStackIn);
                this.updateHorseSlots();
                return true;
            }
            else
            {
                return false;
            }
        }
        else
        {
            int chestSlot = inventorySlot - 500 + 2;

            if (chestSlot >= 2 && chestSlot < this.horseChest.getSizeInventory())
            {
                this.horseChest.setInventorySlotContents(chestSlot, itemStackIn);
                return true;
            }
            else
            {
                return false;
            }
        }
    }

    public static class GroupData implements IEntityLivingData
    {
        public int horseType;
        public int horseVariant;

        public GroupData(int type, int variant)
        {
            this.horseType = type;
            this.horseVariant = variant;
        }
    }
}
