package net.minecraft.entity.item;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.Rotations;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityArmorStand extends EntityLivingBase
{
    private static final Rotations DEFAULT_HEAD_ROTATION = new Rotations(0.0F, 0.0F, 0.0F);
    private static final Rotations DEFAULT_BODY_ROTATION = new Rotations(0.0F, 0.0F, 0.0F);
    private static final Rotations DEFAULT_LEFTARM_ROTATION = new Rotations(-10.0F, 0.0F, -10.0F);
    private static final Rotations DEFAULT_RIGHTARM_ROTATION = new Rotations(-15.0F, 0.0F, 10.0F);
    private static final Rotations DEFAULT_LEFTLEG_ROTATION = new Rotations(-1.0F, 0.0F, -1.0F);
    private static final Rotations DEFAULT_RIGHTLEG_ROTATION = new Rotations(1.0F, 0.0F, 1.0F);
    private final ItemStack[] contents = new ItemStack[5];
    private boolean canInteract;
    private long punchCooldown;
    private int disabledSlots;
    private boolean wasMarker;
    private Rotations headRotation = DEFAULT_HEAD_ROTATION;
    private Rotations bodyRotation = DEFAULT_BODY_ROTATION;
    private Rotations leftArmRotation = DEFAULT_LEFTARM_ROTATION;
    private Rotations rightArmRotation = DEFAULT_RIGHTARM_ROTATION;
    private Rotations leftLegRotation = DEFAULT_LEFTLEG_ROTATION;
    private Rotations rightLegRotation = DEFAULT_RIGHTLEG_ROTATION;

    public EntityArmorStand(World worldIn)
    {
        super(worldIn);
        this.setSilent(true);
        this.noClip = this.hasNoGravity();
        this.setSize(0.5F, 1.975F);
    }

    public EntityArmorStand(World worldIn, double posX, double posY, double posZ)
    {
        this(worldIn);
        this.setPosition(posX, posY, posZ);
    }

    @Override
    public boolean isServerWorld()
    {
        return super.isServerWorld() && !this.hasNoGravity();
    }

    @Override
    protected void entityInit()
    {
        super.entityInit();
        this.dataWatcher.addObject(10, (byte)0);
        this.dataWatcher.addObject(11, DEFAULT_HEAD_ROTATION);
        this.dataWatcher.addObject(12, DEFAULT_BODY_ROTATION);
        this.dataWatcher.addObject(13, DEFAULT_LEFTARM_ROTATION);
        this.dataWatcher.addObject(14, DEFAULT_RIGHTARM_ROTATION);
        this.dataWatcher.addObject(15, DEFAULT_LEFTLEG_ROTATION);
        this.dataWatcher.addObject(16, DEFAULT_RIGHTLEG_ROTATION);
    }

    @Override
    public ItemStack getHeldItem()
    {
        return this.contents[0];
    }

    @Override
    public ItemStack getEquipmentInSlot(int slotIn)
    {
        return this.contents[slotIn];
    }

    @Override
    public ItemStack getCurrentArmor(int slotIn)
    {
        return this.contents[slotIn + 1];
    }

    @Override
    public void setCurrentItemOrArmor(int slotIn, ItemStack stack)
    {
        this.contents[slotIn] = stack;
    }

    @Override
    public ItemStack[] getInventory()
    {
        return this.contents;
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

            if (slotIn < 0 || slotIn >= this.contents.length)
            {
                return false;
            }
        }

        if (itemStackIn != null && EntityLiving.getArmorPosition(itemStackIn) != slotIn && (slotIn != 4 || !(itemStackIn.getItem() instanceof ItemBlock)))
        {
            return false;
        }

        this.setCurrentItemOrArmor(slotIn, itemStackIn);
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        super.writeEntityToNBT(tagCompound);
        NBTTagList nbtTagList = new NBTTagList();

        for (int index = 0; index < this.contents.length; index++)
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();

            if (this.contents[index] != null)
            {
                this.contents[index].writeToNBT(nbtTagCompound);
            }

            nbtTagList.appendTag(nbtTagCompound);
        }

        tagCompound.setTag("Equipment", nbtTagList);

        if (this.getAlwaysRenderNameTag() && (this.getCustomNameTag() == null || this.getCustomNameTag().length() == 0))
        {
            tagCompound.setBoolean("CustomNameVisible", this.getAlwaysRenderNameTag());
        }

        tagCompound.setBoolean("Invisible", this.isInvisible());
        tagCompound.setBoolean("Small", this.isSmall());
        tagCompound.setBoolean("ShowArms", this.getShowArms());
        tagCompound.setInteger("DisabledSlots", this.disabledSlots);
        tagCompound.setBoolean("NoGravity", this.hasNoGravity());
        tagCompound.setBoolean("NoBasePlate", this.hasNoBasePlate());

        if (this.hasMarker())
        {
            tagCompound.setBoolean("Marker", this.hasMarker());
        }

        tagCompound.setTag("Pose", this.readPoseFromNBT());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        super.readEntityFromNBT(tagCompund);

        if (tagCompund.hasKey("Equipment", 9))
        {
            NBTTagList tagList = tagCompund.getTagList("Equipment", 10);

            for (int index = 0; index < this.contents.length; index++)
            {
                this.contents[index] = ItemStack.loadItemStackFromNBT(tagList.getCompoundTagAt(index));
            }
        }

        this.setInvisible(tagCompund.getBoolean("Invisible"));
        this.setSmall(tagCompund.getBoolean("Small"));
        this.setShowArms(tagCompund.getBoolean("ShowArms"));
        this.disabledSlots = tagCompund.getInteger("DisabledSlots");
        this.setNoGravity(tagCompund.getBoolean("NoGravity"));
        this.setNoBasePlate(tagCompund.getBoolean("NoBasePlate"));
        this.setMarker(tagCompund.getBoolean("Marker"));
        this.wasMarker = !this.hasMarker();
        this.noClip = this.hasNoGravity();
        NBTTagCompound compoundTag = tagCompund.getCompoundTag("Pose");
        this.writePoseToNBT(compoundTag);
    }

    private void writePoseToNBT(NBTTagCompound tagCompound)
    {
        NBTTagList tagList = tagCompound.getTagList("Head", 5);

        if (tagList.tagCount() > 0)
        {
            this.setHeadRotation(new Rotations(tagList));
        }
        else
        {
            this.setHeadRotation(DEFAULT_HEAD_ROTATION);
        }

        NBTTagList bodyTagList = tagCompound.getTagList("Body", 5);

        if (bodyTagList.tagCount() > 0)
        {
            this.setBodyRotation(new Rotations(bodyTagList));
        }
        else
        {
            this.setBodyRotation(DEFAULT_BODY_ROTATION);
        }

        NBTTagList leftArmTagList = tagCompound.getTagList("LeftArm", 5);

        if (leftArmTagList.tagCount() > 0)
        {
            this.setLeftArmRotation(new Rotations(leftArmTagList));
        }
        else
        {
            this.setLeftArmRotation(DEFAULT_LEFTARM_ROTATION);
        }

        NBTTagList rightArmTagList = tagCompound.getTagList("RightArm", 5);

        if (rightArmTagList.tagCount() > 0)
        {
            this.setRightArmRotation(new Rotations(rightArmTagList));
        }
        else
        {
            this.setRightArmRotation(DEFAULT_RIGHTARM_ROTATION);
        }

        NBTTagList leftLegTagList = tagCompound.getTagList("LeftLeg", 5);

        if (leftLegTagList.tagCount() > 0)
        {
            this.setLeftLegRotation(new Rotations(leftLegTagList));
        }
        else
        {
            this.setLeftLegRotation(DEFAULT_LEFTLEG_ROTATION);
        }

        NBTTagList rightLegTagList = tagCompound.getTagList("RightLeg", 5);

        if (rightLegTagList.tagCount() > 0)
        {
            this.setRightLegRotation(new Rotations(rightLegTagList));
        }
        else
        {
            this.setRightLegRotation(DEFAULT_RIGHTLEG_ROTATION);
        }
    }

    private NBTTagCompound readPoseFromNBT()
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();

        if (!DEFAULT_HEAD_ROTATION.equals(this.headRotation))
        {
            nbtTagCompound.setTag("Head", this.headRotation.writeToNBT());
        }

        if (!DEFAULT_BODY_ROTATION.equals(this.bodyRotation))
        {
            nbtTagCompound.setTag("Body", this.bodyRotation.writeToNBT());
        }

        if (!DEFAULT_LEFTARM_ROTATION.equals(this.leftArmRotation))
        {
            nbtTagCompound.setTag("LeftArm", this.leftArmRotation.writeToNBT());
        }

        if (!DEFAULT_RIGHTARM_ROTATION.equals(this.rightArmRotation))
        {
            nbtTagCompound.setTag("RightArm", this.rightArmRotation.writeToNBT());
        }

        if (!DEFAULT_LEFTLEG_ROTATION.equals(this.leftLegRotation))
        {
            nbtTagCompound.setTag("LeftLeg", this.leftLegRotation.writeToNBT());
        }

        if (!DEFAULT_RIGHTLEG_ROTATION.equals(this.rightLegRotation))
        {
            nbtTagCompound.setTag("RightLeg", this.rightLegRotation.writeToNBT());
        }

        return nbtTagCompound;
    }

    @Override
    public boolean canBePushed()
    {
        return false;
    }

    @Override
    protected void collideWithEntity(Entity entityIn)
    {
    }

    @Override
    protected void collideWithNearbyEntities()
    {
        List<Entity> entities = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.getEntityBoundingBox());

        if (entities != null && !entities.isEmpty())
        {
            for (int index = 0; index < entities.size(); index++)
            {
                Entity entity = entities.get(index);

                if (entity instanceof EntityMinecart
                        && ((EntityMinecart)entity).getMinecartType() == EntityMinecart.EnumMinecartType.RIDEABLE
                        && this.getDistanceSqToEntity(entity) <= 0.2)
                {
                    entity.applyEntityCollision(this);
                }
            }
        }
    }

    @Override
    public boolean interactAt(EntityPlayer player, Vec3 targetVec3)
    {
        if (this.hasMarker())
        {
            return false;
        }

        if (!this.worldObj.isRemote && !player.isSpectator())
        {
            int heldItemSlot = 0;
            ItemStack currentEquippedItem = player.getCurrentEquippedItem();
            boolean isHoldingItem = currentEquippedItem != null;

            if (isHoldingItem && currentEquippedItem.getItem() instanceof ItemArmor)
            {
                ItemArmor itemArmor = (ItemArmor)currentEquippedItem.getItem();

                if (itemArmor.armorType == 3)
                {
                    heldItemSlot = 1;
                }
                else if (itemArmor.armorType == 2)
                {
                    heldItemSlot = 2;
                }
                else if (itemArmor.armorType == 1)
                {
                    heldItemSlot = 3;
                }
                else if (itemArmor.armorType == 0)
                {
                    heldItemSlot = 4;
                }
            }

            if (isHoldingItem && (currentEquippedItem.getItem() == Items.skull || currentEquippedItem.getItem() == Item.getItemFromBlock(Blocks.pumpkin)))
            {
                heldItemSlot = 4;
            }

            double feetMinY = 0.1;
            double chestMinY = 0.9;
            double legsMinY = 0.4;
            double headMinY = 1.6;
            int clickedSlot = 0;
            boolean isSmall = this.isSmall();
            double clickedHeight = isSmall ? targetVec3.yCoord * 2.0 : targetVec3.yCoord;

            if (clickedHeight >= 0.1 && clickedHeight < 0.1 + (isSmall ? 0.8 : 0.45) && this.contents[1] != null)
            {
                clickedSlot = 1;
            }
            else if (clickedHeight >= 0.9 + (isSmall ? 0.3 : 0.0) && clickedHeight < 0.9 + (isSmall ? 1.0 : 0.7) && this.contents[3] != null)
            {
                clickedSlot = 3;
            }
            else if (clickedHeight >= 0.4 && clickedHeight < 0.4 + (isSmall ? 1.0 : 0.8) && this.contents[2] != null)
            {
                clickedSlot = 2;
            }
            else if (clickedHeight >= 1.6 && this.contents[4] != null)
            {
                clickedSlot = 4;
            }

            boolean hasClickedItem = this.contents[clickedSlot] != null;

            if ((this.disabledSlots & 1 << clickedSlot) != 0 || (this.disabledSlots & 1 << heldItemSlot) != 0)
            {
                clickedSlot = heldItemSlot;

                if ((this.disabledSlots & 1 << clickedSlot) != 0)
                {
                    if ((this.disabledSlots & 1) != 0)
                    {
                        return true;
                    }

                    clickedSlot = 0;
                }
            }

            if (isHoldingItem && heldItemSlot == 0 && !this.getShowArms())
            {
                return true;
            }

            if (isHoldingItem)
            {
                this.swapItem(player, heldItemSlot);
            }
            else if (hasClickedItem)
            {
                this.swapItem(player, clickedSlot);
            }

            return true;
        }
        else
        {
            return true;
        }
    }

    /**
     * Swaps or places the player's held item into the given armor stand equipment slot, respecting the stand's
     * disabled-slot flags.
     */
    private void swapItem(EntityPlayer entityPlayer, int slotIn)
    {
        ItemStack itemStack = this.contents[slotIn];

        if (itemStack == null || (this.disabledSlots & 1 << slotIn + 8) == 0)
        {
            if (itemStack != null || (this.disabledSlots & 1 << slotIn + 16) == 0)
            {
                int currentItem = entityPlayer.inventory.currentItem;
                ItemStack stackInSlot = entityPlayer.inventory.getStackInSlot(currentItem);

                if (entityPlayer.capabilities.isCreativeMode
                        && (itemStack == null || itemStack.getItem() == Item.getItemFromBlock(Blocks.air))
                        && stackInSlot != null)
                {
                    ItemStack creativeStack = stackInSlot.copy();
                    creativeStack.stackSize = 1;
                    this.setCurrentItemOrArmor(slotIn, creativeStack);
                }
                else if (stackInSlot == null || stackInSlot.stackSize <= 1)
                {
                    this.setCurrentItemOrArmor(slotIn, stackInSlot);
                    entityPlayer.inventory.setInventorySlotContents(currentItem, itemStack);
                }
                else if (itemStack == null)
                {
                    ItemStack placedStack = stackInSlot.copy();
                    placedStack.stackSize = 1;
                    this.setCurrentItemOrArmor(slotIn, placedStack);
                    stackInSlot.stackSize--;
                }
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.worldObj.isRemote)
        {
            return false;
        }

        if (DamageSource.outOfWorld.equals(source))
        {
            this.setDead();
            return false;
        }

        if (this.isEntityInvulnerable(source) || this.canInteract || this.hasMarker())
        {
            return false;
        }

        if (source.isExplosion())
        {
            this.dropContents();
            this.setDead();
            return false;
        }

        if (DamageSource.inFire.equals(source))
        {
            if (!this.isBurning())
            {
                this.setFire(5);
            }
            else
            {
                this.damageArmorStand(0.15F);
            }

            return false;
        }
        else
        {
            if (DamageSource.onFire.equals(source) && this.getHealth() > 0.5F)
            {
                this.damageArmorStand(4.0F);
                return false;
            }

            boolean isArrowDamage = "arrow".equals(source.getDamageType());
            boolean isPlayerDamage = "player".equals(source.getDamageType());

            if (!isPlayerDamage && !isArrowDamage)
            {
                return false;
            }

            if (source.getSourceOfDamage() instanceof EntityArrow)
            {
                source.getSourceOfDamage().setDead();
            }

            if (source.getEntity() instanceof EntityPlayer && !((EntityPlayer)source.getEntity()).capabilities.allowEdit)
            {
                return false;
            }

            if (source.isCreativePlayer())
            {
                this.playParticles();
                this.setDead();
                return false;
            }

            long totalWorldTime = this.worldObj.getTotalWorldTime();

            if (totalWorldTime - this.punchCooldown > 5L && !isArrowDamage)
            {
                this.punchCooldown = totalWorldTime;
            }
            else
            {
                this.dropBlock();
                this.playParticles();
                this.setDead();
            }

            return false;
        }
    }

    @Override
    public boolean isInRangeToRenderDist(double distance)
    {
        double maxRenderDistance = this.getEntityBoundingBox().getAverageEdgeLength() * 4.0;

        if (Double.isNaN(maxRenderDistance) || maxRenderDistance == 0.0)
        {
            maxRenderDistance = 4.0;
        }

        maxRenderDistance *= 64.0;
        return distance < maxRenderDistance * maxRenderDistance;
    }

    private void playParticles()
    {
        if (this.worldObj instanceof WorldServer)
        {
            ((WorldServer)this.worldObj)
            .spawnParticle(
                EnumParticleTypes.BLOCK_DUST,
                this.posX,
                this.posY + this.height / 1.5,
                this.posZ,
                10,
                this.width / 4.0F,
                this.height / 4.0F,
                this.width / 4.0F,
                0.05,
                Block.getStateId(Blocks.planks.getDefaultState())
            );
        }
    }

    private void damageArmorStand(float damage)
    {
        float health = this.getHealth();
        health -= damage;

        if (health <= 0.5F)
        {
            this.dropContents();
            this.setDead();
        }
        else
        {
            this.setHealth(health);
        }
    }

    private void dropBlock()
    {
        Block.spawnAsEntity(this.worldObj, new BlockPos(this), new ItemStack(Items.armor_stand));
        this.dropContents();
    }

    private void dropContents()
    {
        for (int index = 0; index < this.contents.length; index++)
        {
            if (this.contents[index] != null && this.contents[index].stackSize > 0)
            {
                if (this.contents[index] != null)
                {
                    Block.spawnAsEntity(this.worldObj, new BlockPos(this).up(), this.contents[index]);
                }

                this.contents[index] = null;
            }
        }
    }

    @Override
    protected float updateDistance(float movementYaw, float walkDistance)
    {
        this.prevRenderYawOffset = this.prevRotationYaw;
        this.renderYawOffset = this.rotationYaw;
        return 0.0F;
    }

    @Override
    public float getEyeHeight()
    {
        return this.isChild() ? this.height * 0.5F : this.height * 0.9F;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward)
    {
        if (!this.hasNoGravity())
        {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();
        Rotations watchableObjectRotations = this.dataWatcher.getWatchableObjectRotations(11);

        if (!this.headRotation.equals(watchableObjectRotations))
        {
            this.setHeadRotation(watchableObjectRotations);
        }

        Rotations watchedBodyRotation = this.dataWatcher.getWatchableObjectRotations(12);

        if (!this.bodyRotation.equals(watchedBodyRotation))
        {
            this.setBodyRotation(watchedBodyRotation);
        }

        Rotations watchedLeftArmRotation = this.dataWatcher.getWatchableObjectRotations(13);

        if (!this.leftArmRotation.equals(watchedLeftArmRotation))
        {
            this.setLeftArmRotation(watchedLeftArmRotation);
        }

        Rotations watchedRightArmRotation = this.dataWatcher.getWatchableObjectRotations(14);

        if (!this.rightArmRotation.equals(watchedRightArmRotation))
        {
            this.setRightArmRotation(watchedRightArmRotation);
        }

        Rotations watchedLeftLegRotation = this.dataWatcher.getWatchableObjectRotations(15);

        if (!this.leftLegRotation.equals(watchedLeftLegRotation))
        {
            this.setLeftLegRotation(watchedLeftLegRotation);
        }

        Rotations watchedRightLegRotation = this.dataWatcher.getWatchableObjectRotations(16);

        if (!this.rightLegRotation.equals(watchedRightLegRotation))
        {
            this.setRightLegRotation(watchedRightLegRotation);
        }

        boolean hasMarker = this.hasMarker();

        if (!this.wasMarker && hasMarker)
        {
            this.updateBoundingBox(false);
        }
        else
        {
            if (!this.wasMarker || hasMarker)
            {
                return;
            }

            this.updateBoundingBox(true);
        }

        this.wasMarker = hasMarker;
    }

    private void updateBoundingBox(boolean isFullSize)
    {
        double posX = this.posX;
        double posY = this.posY;
        double posZ = this.posZ;

        if (isFullSize)
        {
            this.setSize(0.5F, 1.975F);
        }
        else
        {
            this.setSize(0.0F, 0.0F);
        }

        this.setPosition(posX, posY, posZ);
    }

    @Override
    protected void updatePotionMetadata()
    {
        this.setInvisible(this.canInteract);
    }

    @Override
    public void setInvisible(boolean invisible)
    {
        this.canInteract = invisible;
        super.setInvisible(invisible);
    }

    @Override
    public boolean isChild()
    {
        return this.isSmall();
    }

    @Override
    public void onKillCommand()
    {
        this.setDead();
    }

    @Override
    public boolean isImmuneToExplosions()
    {
        return this.isInvisible();
    }

    private void setSmall(boolean small)
    {
        byte watchableObjectByte = this.dataWatcher.getWatchableObjectByte(10);

        if (small)
        {
            watchableObjectByte = (byte)(watchableObjectByte | 1);
        }
        else
        {
            watchableObjectByte = (byte)(watchableObjectByte & -2);
        }

        this.dataWatcher.updateObject(10, watchableObjectByte);
    }

    public boolean isSmall()
    {
        return (this.dataWatcher.getWatchableObjectByte(10) & 1) != 0;
    }

    private void setNoGravity(boolean noGravity)
    {
        byte watchableObjectByte = this.dataWatcher.getWatchableObjectByte(10);

        if (noGravity)
        {
            watchableObjectByte = (byte)(watchableObjectByte | 2);
        }
        else
        {
            watchableObjectByte = (byte)(watchableObjectByte & -3);
        }

        this.dataWatcher.updateObject(10, watchableObjectByte);
    }

    public boolean hasNoGravity()
    {
        return (this.dataWatcher.getWatchableObjectByte(10) & 2) != 0;
    }

    private void setShowArms(boolean showArms)
    {
        byte watchableObjectByte = this.dataWatcher.getWatchableObjectByte(10);

        if (showArms)
        {
            watchableObjectByte = (byte)(watchableObjectByte | 4);
        }
        else
        {
            watchableObjectByte = (byte)(watchableObjectByte & -5);
        }

        this.dataWatcher.updateObject(10, watchableObjectByte);
    }

    public boolean getShowArms()
    {
        return (this.dataWatcher.getWatchableObjectByte(10) & 4) != 0;
    }

    private void setNoBasePlate(boolean noBasePlate)
    {
        byte watchableObjectByte = this.dataWatcher.getWatchableObjectByte(10);

        if (noBasePlate)
        {
            watchableObjectByte = (byte)(watchableObjectByte | 8);
        }
        else
        {
            watchableObjectByte = (byte)(watchableObjectByte & -9);
        }

        this.dataWatcher.updateObject(10, watchableObjectByte);
    }

    public boolean hasNoBasePlate()
    {
        return (this.dataWatcher.getWatchableObjectByte(10) & 8) != 0;
    }

    private void setMarker(boolean marker)
    {
        byte watchableObjectByte = this.dataWatcher.getWatchableObjectByte(10);

        if (marker)
        {
            watchableObjectByte = (byte)(watchableObjectByte | 16);
        }
        else
        {
            watchableObjectByte = (byte)(watchableObjectByte & -17);
        }

        this.dataWatcher.updateObject(10, watchableObjectByte);
    }

    public boolean hasMarker()
    {
        return (this.dataWatcher.getWatchableObjectByte(10) & 16) != 0;
    }

    public void setHeadRotation(Rotations vec)
    {
        this.headRotation = vec;
        this.dataWatcher.updateObject(11, vec);
    }

    public void setBodyRotation(Rotations vec)
    {
        this.bodyRotation = vec;
        this.dataWatcher.updateObject(12, vec);
    }

    public void setLeftArmRotation(Rotations vec)
    {
        this.leftArmRotation = vec;
        this.dataWatcher.updateObject(13, vec);
    }

    public void setRightArmRotation(Rotations vec)
    {
        this.rightArmRotation = vec;
        this.dataWatcher.updateObject(14, vec);
    }

    public void setLeftLegRotation(Rotations vec)
    {
        this.leftLegRotation = vec;
        this.dataWatcher.updateObject(15, vec);
    }

    public void setRightLegRotation(Rotations vec)
    {
        this.rightLegRotation = vec;
        this.dataWatcher.updateObject(16, vec);
    }

    public Rotations getHeadRotation()
    {
        return this.headRotation;
    }

    public Rotations getBodyRotation()
    {
        return this.bodyRotation;
    }

    public Rotations getLeftArmRotation()
    {
        return this.leftArmRotation;
    }

    public Rotations getRightArmRotation()
    {
        return this.rightArmRotation;
    }

    public Rotations getLeftLegRotation()
    {
        return this.leftLegRotation;
    }

    public Rotations getRightLegRotation()
    {
        return this.rightLegRotation;
    }

    @Override
    public boolean canBeCollidedWith()
    {
        return super.canBeCollidedWith() && !this.hasMarker();
    }
}
